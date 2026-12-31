package dev.nightblock;

import dev.nightblock.Arena.Fight;
import dev.nightblock.GameState.Structure;
import dev.nightblock.Guardians.Bellringer;
import dev.nightblock.Guardians.Guardian;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static dev.nightblock.Arena.at;
import static dev.nightblock.Arena.centre;
import static dev.nightblock.Arena.pick;
import static dev.nightblock.Arena.set;

/**
 * The Belfry (0.141.0), the Wayside Chapel's arena: past the porch's mist, the top of a bell tower far bigger than the
 * chapel above, its floor of old timber, great open arches on three sides looking out over nothing (railed with iron
 * bars two high: you can see the drop, but not fall), the wind blowing ash in through them, and a great bronze bell
 * hanging from the beams high overhead. Four smaller bells stand on posts in the corners. The Bellringer (Guardians)
 * waits under the great bell.
 *
 * The corner bells answer him, ringing by themselves. The job: wrap them (right-click each): when all four are wrapped
 * at once the silence is more than he can bear, and he staggers with his hands over his bell of a head (hits count for
 * more). A wrapping slips off after a while. At half health the great bell begins to toll by itself: each toll sends a
 * wave of sound rolling out across the floor from under it, which knocks down whoever it catches on the ground (jump it).
 */
final class Belfry extends Arena.Kind {
    static final String ID = "belfry";
    static final Belfry KIND = new Belfry();

    private Belfry() {}

    private static final int L = 34, WALL = 15, IN = WALL - 1, BEAM = 22, ROOF = 24;
    /** The great bell, centred over (BELL_U, 0): its rim this high over the floor. */
    private static final int BELL_U = 17, RIM = 13, HOME_U = 21;
    /** The corner bells, {u, v}. */
    private static final int[][] BELLS = {{6, -10}, {6, 10}, {27, -10}, {27, 10}};
    /** The arches in the side walls (u from, u to), and in the back wall (|v| up to). */
    private static final int[][] ARCHES = {{3, 8}, {13, 20}, {25, 30}};
    private static final int BACK_ARCH = 5, ARCH_TOP = 10;
    private static final double WAVE_SPEED = 0.45, WAVE_MAX = 24;
    private static final DustParticleOptions WAVE = new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.45F), 1.8F);

    private static final Block[] STONE = {Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS,
            Blocks.ANDESITE, Blocks.TUFF};
    private static final Block[] BOARDS = {Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.SPRUCE_PLANKS};

    /** One fight's state: the wrappings, the fallen bells, and the great bell's toll. */
    private static final class State {
        /** Each corner bell wrapped until this tick (0: not wrapped). */
        final long[] wrapped = new long[BELLS.length];
        /** The silence has made him stagger since the last time a wrapping slipped. */
        boolean silenced;
        long nextChime, nextWind;
        /** Fallen bells: where, and when they are cleared away. */
        final Map<Long, Long> fallen = new HashMap<>();
        /** Phase two: the next toll; the wave rolling out (its start, -1 for none) and who it has caught. */
        long nextToll, waveFrom = -1;
        final Set<UUID> caught = new HashSet<>();
    }

    @Override
    String id() {
        return ID;
    }

    @Override
    String title() {
        return "The Belfry";
    }

    @Override
    String subtitle() {
        return "Ringer of the Belfry";
    }

    @Override
    String defaultName() {
        return "The Bellringer";
    }

    @Override
    String music() {
        return "guardian_bellringer";
    }

    @Override
    EntityType<? extends Guardian> boss() {
        return Guardians.BELLRINGER.get();
    }

    @Override
    int far() {
        return L + 1;
    }

    @Override
    int half() {
        return WALL + 1;
    }

    @Override
    Vec3 home(Structure s) {
        return centre(s, HOME_U, 0, s.deck + 1);
    }

    @Override
    String waits() {
        return "waits under his bell";
    }

    @Override
    String guardHint() {
        return "wrap all four corner bells";
    }

    @Override
    String hint() {
        return "A stair winds down, and down. Far below, wind moans through open arches, and a great bell hums...";
    }

    @Override
    Object state() {
        return new State();
    }

    @Override
    boolean strayed(Structure s, double u, double v, double y) {
        return y < s.deck - 4 || u < 0 || u > L || Math.abs(v) > IN + 0.5;
    }

    @Override
    double[] floor(Structure s, boolean phaseTwo) {
        return new double[]{1, L - 2, IN - 1};
    }

    private static boolean sideArch(int u, int y, int d) {
        for (int[] a : ARCHES) {
            if (u < a[0] || u > a[1]) continue;
            int mid2 = a[0] + a[1], top = ARCH_TOP - (Math.abs(2 * u - mid2) * 2 >= (a[1] - a[0]) ? 1 : 0);
            return y >= d + 1 && y <= d + top;
        }
        return false;
    }

    private static boolean backArch(int v, int y, int d) {
        int top = ARCH_TOP - (Math.abs(v) >= BACK_ARCH - 1 ? 1 : 0);
        return Math.abs(v) <= BACK_ARCH && y >= d + 1 && y <= d + top;
    }

    // ---------------------------------------------------------------- building

    @Override
    void build(ServerLevel realm, Structure s) {
        Random rng = new Random(s.center.asLong() * 43 + 29);
        int d = s.deck;
        for (int u = -1; u <= L + 1; u++) for (int v = -WALL - 1; v <= WALL + 1; v++) {
            int av = Math.abs(v);
            boolean inside = u >= 0 && u < L && av <= IN;
            // The tower's foot: stone, going down into the haze, with a broken edge.
            for (int y = d - 3; y <= d - 1; y++) if (y >= d - 1 || rng.nextInt(3) > 0) set(realm, at(s, u, v, y), pick(STONE, rng));
            if (inside) continue;
            for (int y = d; y <= d + ROOF; y++) {
                if (u == -1 && av <= Arena.PORCH_HALF && y <= d + 7) continue;   // the porch is there
                boolean open = (av >= WALL && u >= 0 && u < L && sideArch(u, y, d)) || (u >= L && backArch(v, y, d));
                set(realm, at(s, u, v, y), open ? Blocks.AIR.defaultBlockState() : pick(STONE, rng).defaultBlockState());
            }
        }
        // The roof: dark boards over the beams.
        for (int u = -1; u <= L + 1; u++) for (int v = -WALL - 1; v <= WALL + 1; v++) set(realm, at(s, u, v, d + ROOF), Blocks.DARK_OAK_PLANKS);
        mend(realm, s);
        for (int u = -1; u <= L + 1; u++) for (int v = -WALL - 1; v <= WALL + 1; v++) for (int y = d + 1; y <= d + 3; y++) {
            if (Math.abs(v) >= WALL || u >= L || u == -1) Arena.fit(realm, at(s, u, v, y));
        }
    }

    /** Everything inside the walls, always built the same: the floor, the railings, the corner bells unwrapped, the fallen bells gone. */
    @Override
    void mend(ServerLevel level, Structure s) {
        Random rng = new Random(s.center.asLong() * 17 + 3);
        int d = s.deck;
        Direction along = Arena.along();
        for (int u = 0; u < L; u++) for (int v = -IN; v <= IN; v++) {
            // Boards, with a beam every few, and a ring of stone under the great bell.
            double r = Math.hypot(u - BELL_U, v);
            BlockState f;
            if (r <= 4.5) f = (r > 3.5 ? Blocks.POLISHED_ANDESITE : Blocks.CHISELED_STONE_BRICKS).defaultBlockState();
            else if (u % 6 == 0) f = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Arena.sideways(1).getAxis());
            else f = pick(BOARDS, rng).defaultBlockState();
            set(level, at(s, u, v, d), f);
            for (int y = d + 1; y < d + ROOF; y++) {
                BlockPos p = at(s, u, v, y);
                if (!level.getBlockState(p).is(Blocks.CHEST)) set(level, p, Blocks.AIR);   // the prize chest stays
            }
        }
        // The railings across the arches, two high: the drop can be seen, never fallen down.
        for (int u = 0; u < L; u++) for (int side : new int[]{-1, 1}) if (sideArch(u, d + 1, d)) {
            for (int y = d + 1; y <= d + 2; y++) set(level, at(s, u, side * WALL, y), Blocks.IRON_BARS);
        }
        for (int v = -BACK_ARCH; v <= BACK_ARCH; v++) for (int y = d + 1; y <= d + 2; y++) set(level, at(s, L, v, y), Blocks.IRON_BARS);
        // The beams, the great bell on its chains, and its clapper.
        for (int u = 1; u < L - 1; u++) set(level, at(s, u, 0, d + BEAM), Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, along.getAxis()));
        for (int u : new int[]{BELL_U - 6, BELL_U, BELL_U + 6}) for (int v = -IN; v <= IN; v++) {
            set(level, at(s, u, v, d + BEAM), Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Arena.sideways(1).getAxis()));
        }
        greatBell(level, s, false);
        // The corner bells on their posts.
        for (int i = 0; i < BELLS.length; i++) cornerBell(level, s, i, false);
        // Ropes (chains) hanging from the beams, lanterns on the walls, old benches and crates in the corners, bird bones.
        for (int[] r : new int[][]{{9, -4}, {12, 5}, {24, -6}, {22, 4}}) {
            for (int y = d + 8 + (r[0] % 3); y < d + BEAM; y++) set(level, at(s, r[0], r[1], y), Blocks.CHAIN);
        }
        for (int u = 2; u < L - 1; u += 5) for (int side : new int[]{-1, 1}) {
            if (sideArch(u, d + 5, d)) continue;
            set(level, at(s, u, side * IN, d + 5), Blocks.LANTERN);
            set(level, at(s, u, side * IN, d + 4), Blocks.SPRUCE_FENCE);
        }
        for (int[] c : new int[][]{{1, -IN}, {1, IN}, {2, -IN}, {L - 1, -IN}, {L - 1, IN}, {L - 2, IN}}) set(level, at(s, c[0], c[1], d + 1), Blocks.BARREL);
        for (int[] c : new int[][]{{3, -IN}, {L - 2, -IN}, {10, IN}, {23, -IN}}) set(level, at(s, c[0], c[1], d + 1), Blocks.COBWEB);
        for (int[] c : new int[][]{{11, -IN}, {20, IN}, {31, 3}}) set(level, at(s, c[0], c[1], d + 1), Blocks.BONE_BLOCK);
        for (int u = 2; u < L; u += 6) for (int v : new int[]{-8, 0, 8}) {
            BlockPos p = at(s, u, v, d + 3);
            if (level.getBlockState(p).isAir()) set(level, p, Arena.light(7));
        }
        for (int u = 0; u <= L; u++) for (int v = -WALL; v <= WALL; v++) for (int y = d + 1; y <= d + 4; y++) Arena.fit(level, at(s, u, v, y));
    }

    /** The great bronze bell: a dome of copper, old and stained, its rim at RIM; glowing at the rim while it is about to toll. */
    private static void greatBell(ServerLevel level, Structure s, boolean hot) {
        int d = s.deck;
        for (int du = -4; du <= 4; du++) for (int dv = -4; dv <= 4; dv++) {
            double r = Math.hypot(du, dv);
            for (int k = 0; k <= 7; k++) {
                // Wider at the bottom: the rim 3.6, the shoulders 2.6, the crown 1.5.
                double outer = k <= 1 ? 3.6 : k <= 4 ? 3.1 : k <= 6 ? 2.4 : 1.5;
                boolean wall = r <= outer && (r > outer - 1.2 || k == 7);
                if (!wall) continue;
                Block b = k == 0 ? (hot ? Blocks.SHROOMLIGHT : Blocks.WAXED_EXPOSED_COPPER)
                        : (du * 3 + dv * 5 + k) % 7 == 0 ? Blocks.WAXED_OXIDIZED_COPPER : (k == 3 ? Blocks.WAXED_CUT_COPPER : Blocks.WAXED_WEATHERED_COPPER);
                set(level, at(s, BELL_U + du, dv, d + RIM + k), b);
            }
        }
        for (int y = d + RIM + 8; y < d + BEAM; y++) set(level, at(s, BELL_U, 0, y), Blocks.CHAIN);
        for (int y = d + RIM; y <= d + RIM + 6; y++) set(level, at(s, BELL_U, 0, y), Blocks.CHAIN);
        set(level, at(s, BELL_U, 0, d + RIM - 1), Blocks.RAW_IRON_BLOCK);   // the clapper, hanging out under the rim
    }

    private static BlockPos bellAt(Structure s, int i) {
        return at(s, BELLS[i][0], BELLS[i][1], s.deck + 2);
    }

    /** A corner bell on its post: bare, or wrapped in grey cloth. */
    private static void cornerBell(ServerLevel level, Structure s, int i, boolean wrapped) {
        int d = s.deck;
        set(level, at(s, BELLS[i][0], BELLS[i][1], d + 1), Blocks.STRIPPED_DARK_OAK_LOG);
        set(level, bellAt(s, i), wrapped ? Blocks.LIGHT_GRAY_WOOL.defaultBlockState()
                : Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.FLOOR).setValue(BellBlock.FACING, Arena.along()));
    }

    // ---------------------------------------------------------------- the fight

    @Override
    void start(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here, String name) {
        State st = (State) f.st;
        st.nextChime = level.getGameTime() + 40;
        Notices.all(level, Notices.card(Items.WHITE_WOOL, ChatFormatting.GOLD, name + " wakes",
                "Wrap the four corner bells: the silence hurts him!",
                name + " wakes in the Belfry. The four bells in the corners answer him: right-click each to wrap it in cloth. "
                        + "When all four are wrapped at once the silence makes him stagger (hits count for more). "
                        + "If everyone inside goes down, the team falls back and he waits under his bell, whole again.").logOnly().type(Notices.GUARDIAN));
        for (ServerPlayer p : here) if (!p.isSpectator()) Notices.to(p, Notices.card(Items.WHITE_WOOL, ChatFormatting.GOLD, "Wrap the four bells",
                "Right-click the bells in the corners!", "").type(Notices.GUARDIAN));
    }

    @Override
    void phaseTwo(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here) {
        State st = (State) f.st;
        st.nextToll = level.getGameTime() + 60;
        level.playSound(null, at(s, BELL_U, 0, s.deck + RIM), SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 4.0F, 0.5F);
        for (ServerPlayer p : here) if (!p.isSpectator()) {
            Game.title(p, Component.empty(), Component.literal("The great bell wakes! When it tolls, jump the wave!").withStyle(ChatFormatting.RED));
        }
    }

    @Override
    void tick(ServerLevel level, GameState gs, Structure s, Fight f, Guardian boss, List<ServerPlayer> here) {
        State st = (State) f.st;
        long gt = level.getGameTime();
        int d = s.deck;
        NbConfig.Settings set = NbConfig.settings;
        // Wrappings slip off in their time.
        for (int i = 0; i < BELLS.length; i++) if (st.wrapped[i] > 0 && gt >= st.wrapped[i]) {
            st.wrapped[i] = 0;
            st.silenced = false;
            cornerBell(level, s, i, false);
            level.playSound(null, bellAt(s, i), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2.0F, 0.7F);
            for (ServerPlayer p : here) p.displayClientMessage(Component.literal("A bell's cloth slips off, and it rings again. Wrap it!").withStyle(ChatFormatting.GRAY), true);
        }
        // The bare corner bells answer him, one after another.
        if (gt >= st.nextChime) {
            st.nextChime = gt + 30 + level.random.nextInt(30);
            int i = level.random.nextInt(BELLS.length);
            if (st.wrapped[i] == 0) {
                BlockPos p = bellAt(s, i);
                level.playSound(null, p, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.5F, 0.5F + 0.15F * i);
                level.blockEvent(p, Blocks.BELL, 1, Arena.along().get3DDataValue());   // it swings
                level.sendParticles(ParticleTypes.NOTE, p.getX() + 0.5, p.getY() + 1.2, p.getZ() + 0.5, 3, 0.4, 0.2, 0.4, 0.5);
            }
        }
        if (gt % 15 == 0) for (int i = 0; i < BELLS.length; i++) if (st.wrapped[i] == 0) {
            BlockPos p = bellAt(s, i);
            level.sendParticles(ParticleTypes.END_ROD, p.getX() + 0.5, p.getY() + 0.8, p.getZ() + 0.5, 1, 0.2, 0.2, 0.2, 0.01);
        }
        // The wind through the arches.
        if (gt >= st.nextWind) {
            st.nextWind = gt + 3;
            int side = level.random.nextBoolean() ? 1 : -1;
            Vec3 c = centre(s, 2 + level.random.nextInt(L - 4), side * IN, d + 1 + level.random.nextInt(8));
            Vec3 in = Vec3.atLowerCornerOf(Arena.sideways(-side).getNormal()).scale(0.25);
            level.sendParticles(ParticleTypes.WHITE_ASH, c.x, c.y, c.z, 4, 0.5, 0.5, 0.5, 0.01);
            level.sendParticles(ParticleTypes.CLOUD, c.x, c.y, c.z, 0, in.x, 0.0, in.z, 1.0);
            if (gt % 120 == 0) level.playSound(null, BlockPos.containing(c), SoundEvents.ELYTRA_FLYING, SoundSource.AMBIENT, 0.5F, 0.4F);
        }
        // Fallen bells are cleared away.
        st.fallen.entrySet().removeIf(e -> {
            if (gt < e.getValue()) return false;
            BlockPos p = BlockPos.of(e.getKey());
            if (level.getBlockState(p).is(Blocks.BELL)) {
                set(level, p, Blocks.AIR);
                level.sendParticles(ParticleTypes.POOF, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.02);
            }
            return true;
        });
        if (f.phaseTwo) toll(level, s, st, gt, boss, here, set);
    }

    /** Phase two: the great bell tolls, and a wave of sound rolls out over the floor from under it. */
    private static void toll(ServerLevel level, Structure s, State st, long gt, Guardian boss, List<ServerPlayer> here, NbConfig.Settings set) {
        int d = s.deck;
        Vec3 c = centre(s, BELL_U, 0, d + 1);
        if (st.waveFrom < 0) {
            long left = st.nextToll - gt;
            if (left == 30) {
                greatBell(level, s, true);
                level.playSound(null, at(s, BELL_U, 0, d + RIM), SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 3.0F, 0.6F);
                for (ServerPlayer p : here) if (!p.isSpectator()) p.displayClientMessage(Component.literal("The great bell is going to toll! Get ready to jump!").withStyle(ChatFormatting.GOLD), true);
            }
            if (left <= 30 && left > 0 && gt % 3 == 0) {
                level.sendParticles(ParticleTypes.END_ROD, c.x, d + RIM, c.z, 8, 2.5, 0.2, 2.5, 0.02);
                Guardians.Guardian.ring(level, c, 4.0, left < 12);
            }
            if (left > 0) return;
            st.waveFrom = gt;
            st.caught.clear();
            greatBell(level, s, false);
            level.playSound(null, at(s, BELL_U, 0, d + RIM), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 5.0F, 0.3F);
            level.playSound(null, at(s, BELL_U, 0, d + RIM), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 1.5F, 0.6F);
        }
        double r = (gt - st.waveFrom) * WAVE_SPEED + 1.0;
        if (r > WAVE_MAX) {
            st.waveFrom = -1;
            st.nextToll = gt + 20L * set.bellTollSeconds;
            return;
        }
        if (gt % 2 == 0) {
            int n = (int) (r * 6);
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n;
                Vec3 p = c.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                double[] l = Arena.local(s, p.x, p.z);
                if (l[0] < 0 || l[0] > L || Math.abs(l[1]) > IN + 0.5) continue;
                level.sendParticles(WAVE, p.x, d + 1.15, p.z, 1, 0, 0.05, 0, 0);
            }
        }
        for (ServerPlayer p : Arena.fighters(s, here)) {
            double pr = Math.hypot(p.getX() - c.x, p.getZ() - c.z);
            if (Math.abs(pr - r) > 0.7 || p.getY() > d + 1.4 || st.caught.contains(p.getUUID())) continue;
            st.caught.add(p.getUUID());
            if (boss != null && p.hurt(boss.damageSources().sonicBoom(boss), (float) set.bellWaveDamage)) {
                Vec3 out = new Vec3(p.getX() - c.x, 0, p.getZ() - c.z);
                out = out.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : out.normalize();
                if (!Worn.steady(p)) p.push(out.x * 0.6, 0.35, out.z * 0.6);
                p.hurtMarked = true;
            }
        }
    }

    // ---------------------------------------------------------------- what the Bellringer asks of his tower

    /** A small bell he brings down lands here: it stays on the floor a while, in the way (cover, for either side). */
    static void fallen(Mob boss, Vec3 at) {
        Structure s = Arena.structureOf(boss);
        Fight f = s == null || !(Arena.kind(s.arena) instanceof Belfry) ? null : Arena.fightIn(s);
        if (f == null || !(boss.level() instanceof ServerLevel level)) return;
        State st = (State) f.st;
        int d = s.deck;
        double[] l = Arena.local(s, at.x, at.z);
        int u = (int) Math.round(l[0]), v = (int) Math.round(l[1]);
        if (u < 1 || u >= L - 1 || Math.abs(v) > IN - 1) return;
        BlockPos p = BlockPos.containing(at.x, d + 1, at.z);
        if (!level.getBlockState(p).isAir() || !level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(p)).isEmpty()) return;
        set(level, p, Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.FLOOR).setValue(BellBlock.FACING, Arena.along()));
        st.fallen.put(p.asLong(), level.getGameTime() + 20L * NbConfig.settings.bellFallenSeconds);
    }

    /** His helpers: climbing in over the railings of the arches. */
    @Override
    void helpers(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here, int n) {
        for (int i = 0; i < n; i++) {
            int[] a = ARCHES[level.random.nextInt(ARCHES.length)];
            int side = level.random.nextBoolean() ? 1 : -1;
            Vec3 at = centre(s, (a[0] + a[1]) / 2, side * (IN - 1), s.deck + 1);
            level.sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y + 1, at.z, 20, 0.5, 0.8, 0.5, 0.02);
            Arena.helper(level, s, at, here);
        }
    }

    /** 0.186.0: elsewhere a shot rings a bell that matters. Here ringing them is his doing: say what to do instead. */
    @Override
    void shot(ServerLevel level, Structure s, Fight f, ServerPlayer p, BlockPos pos) {
        for (int k = 0; k < BELLS.length; k++) if (bellAt(s, k).equals(pos) && level.getBlockState(pos).is(Blocks.BELL))
            p.displayClientMessage(Component.literal("He likes them ringing! Go and wrap this one in cloth to hush it.").withStyle(ChatFormatting.GOLD), true);
    }

    /** A corner bell wrapped: all four wrapped at once, and the silence makes him stagger. */
    @Override
    boolean use(ServerLevel level, Structure s, Fight f, ServerPlayer p, BlockPos pos) {
        State st = (State) f.st;
        if (st == null) return false;
        int i = -1;
        for (int k = 0; k < BELLS.length; k++) if (bellAt(s, k).equals(pos)) i = k;
        if (i < 0) return level.getBlockState(pos).is(Blocks.BELL);   // the fallen ones ring for nobody
        if (st.wrapped[i] > 0) {
            p.displayClientMessage(Component.literal("This one is wrapped. Wrap the others!").withStyle(ChatFormatting.GRAY), true);
            return true;
        }
        long gt = level.getGameTime();
        NbConfig.Settings set = NbConfig.settings;
        st.wrapped[i] = gt + set.bellWrapSeconds * 20L;
        cornerBell(level, s, i, true);
        level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1.5F, 0.8F);
        int n = 0;
        for (long w : st.wrapped) if (w > 0) n++;
        List<ServerPlayer> here = Arena.here(level, s);
        if (n < BELLS.length) {
            for (ServerPlayer q : here) q.displayClientMessage(Component.literal(p.getGameProfile().getName() + " wrapped a bell: " + n + " of " + BELLS.length + " quiet.").withStyle(ChatFormatting.GOLD), true);
            return true;
        }
        if (st.silenced) return true;
        st.silenced = true;
        level.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 0.6F, 0.4F);
        if (Arena.bossOf(level, f) instanceof Bellringer b) b.deafen(set.bellStaggerSeconds * 20);
        for (ServerPlayer q : here) {
            q.displayClientMessage(Component.literal("All four bells are quiet! The silence hurts him: hit him now!").withStyle(ChatFormatting.GOLD), true);
        }
        return true;
    }
}
