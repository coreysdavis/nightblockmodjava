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
    /** 0.188.0: small bells hanging from beams gone rotten, {u, v}: one shot sends the bell down. */
    private static final int[][] HUNG = {{9, -4}, {12, 5}, {24, -6}, {22, 5}, {8, 7}, {27, 3}};
    private static final int HUNG_Y = 9;
    static final String RINGER = "nb_ringer";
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
        /** 0.188.0: the small bells up on their beams: 0 hanging, above 0 falling (how far down), below 0 gone (hung again at -n). */
        final double[] hung = new double[HUNG.length];
        long nextRinger, saidBeam;
        boolean guarded;
        /** The great bell coming down: when it began (0: it hangs), how far it has come, and whether it lies on the floor. */
        long fellAt;
        int fell;
        boolean down;
        /** The waves he sends out by striking it, each from its own moment, and whom each has caught. */
        final Map<Long, Set<UUID>> waves = new HashMap<>();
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
        return "wrap all 4 bells";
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
        greatBell(level, s, false, 0);
        // The corner bells on their posts.
        for (int i = 0; i < BELLS.length; i++) cornerBell(level, s, i, false);
        // Ropes (chains) hanging from the beams, lanterns on the walls, old benches and crates in the corners, bird bones.
        for (int i = 0; i < HUNG.length; i++) hang(level, s, i, true);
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
    private static void greatBell(ServerLevel level, Structure s, boolean hot, int fell) {
        int d = s.deck - fell;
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
        if (fell > 0) {
            // Torn loose: a stump of chain on its crown, no more, and its clapper lost under it.
            set(level, at(s, BELL_U, 0, d + RIM + 8), Blocks.CHAIN);
            return;
        }
        for (int y = d + RIM + 8; y < d + BEAM; y++) set(level, at(s, BELL_U, 0, y), Blocks.CHAIN);
        for (int y = d + RIM; y <= d + RIM + 6; y++) set(level, at(s, BELL_U, 0, y), Blocks.CHAIN);
        set(level, at(s, BELL_U, 0, d + RIM - 1), Blocks.RAW_IRON_BLOCK);   // the clapper, hanging out under the rim
    }

    /** One small bell on its long chain, under a yoke of rotten wood; off: only the frayed end of the chain is left. */
    private static void hang(ServerLevel level, Structure s, int i, boolean on) {
        int u = HUNG[i][0], v = HUNG[i][1], d = s.deck;
        for (int y = d + HUNG_Y + 1; y < d + BEAM; y++) set(level, at(s, u, v, y), !on && y < d + BEAM - 4 ? Blocks.AIR.defaultBlockState()
                : y == d + HUNG_Y + 1 ? Blocks.MANGROVE_ROOTS.defaultBlockState() : Blocks.CHAIN.defaultBlockState());
        set(level, at(s, u, v, d + HUNG_Y), on ? HANGING : Blocks.AIR.defaultBlockState());
    }

    private static final BlockState HANGING = Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING);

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
        // He guards: every wrapping is shaken off, and the second time they will not hold as long.
        if (boss.guarded != st.guarded) {
            st.guarded = boss.guarded;
            if (boss.guarded) {
                st.silenced = false;
                for (int i = 0; i < BELLS.length; i++) {
                    if (st.wrapped[i] > 0) cornerBell(level, s, i, false);
                    st.wrapped[i] = 0;
                    level.playSound(null, bellAt(s, i), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2.5F, 0.6F + 0.1F * i);
                }
                for (ServerPlayer p : here) if (!p.isSpectator()) Game.title(p, Component.empty(), Component.literal(boss.guardBreaks >= 1
                        ? "Wrap all four! The cloth slips faster!" : "Wrap all four bells!").withStyle(ChatFormatting.GOLD));
            }
        }
        for (int i = 0; i < BELLS.length; i++) if (st.wrapped[i] > 0 && gt >= st.wrapped[i]) {
            st.wrapped[i] = 0;
            st.silenced = false;
            cornerBell(level, s, i, false);
            level.playSound(null, bellAt(s, i), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2.0F, 0.7F);
            for (ServerPlayer p : here) p.displayClientMessage(Component.literal("A bell's cloth slips off, and it rings again. Wrap it!").withStyle(ChatFormatting.GRAY), true);
        }
        // The bare corner bells answer him, one after another.
        int beat = boss instanceof Bellringer b ? b.beat() : 26;
        if (Guardian.guards() ? gt % beat == 0 && level.random.nextInt(3) > 0 : gt >= st.nextChime) {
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
        if (Guardian.guards()) {
            hungBells(level, s, st, gt, boss, here);
            ringers(level, s, st, gt, boss, here);
            greatFall(level, s, st, gt, boss, here);
            waves(level, s, st, gt, boss, here, set);
        }
        if (f.phaseTwo && st.fellAt == 0) toll(level, s, st, gt, boss, here, set);
    }

    // ---------------------------------------------------------------- 0.188.0: what the tower can do to him, and he to it

    /** The small bells on their rotten beams: they creak when he is under one, fall when shot, and are hung again in time. */
    private static void hungBells(ServerLevel level, Structure s, State st, long gt, Guardian boss, List<ServerPlayer> here) {
        NbConfig.Settings set = NbConfig.settings;
        int d = s.deck;
        for (int i = 0; i < HUNG.length; i++) {
            Vec3 c = centre(s, HUNG[i][0], HUNG[i][1], d + 1);
            boolean over = Math.hypot(boss.getX() - c.x, boss.getZ() - c.z) <= 2.6;
            if (st.hung[i] == 0) {
                if (!over || boss.guarded) continue;
                if (gt % 4 == 0) level.sendParticles(ParticleTypes.END_ROD, c.x, d + HUNG_Y + 0.5, c.z, 2, 0.35, 0.35, 0.35, 0.01);
                if (gt % 10 == 0) level.playSound(null, at(s, HUNG[i][0], HUNG[i][1], d + HUNG_Y), SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 2.0F, 0.5F);
                if (gt >= st.saidBeam) {
                    st.saidBeam = gt + 600;
                    for (ServerPlayer p : here) p.displayClientMessage(Component.literal("Shoot the bell over his head!").withStyle(ChatFormatting.GOLD), true);
                }
            } else if (st.hung[i] < 0) {
                if (gt < -st.hung[i]) continue;
                st.hung[i] = 0;
                hang(level, s, i, true);
                level.playSound(null, at(s, HUNG[i][0], HUNG[i][1], d + HUNG_Y), SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 2.0F, 0.7F);
            } else {
                int was = d + HUNG_Y - (int) st.hung[i];
                st.hung[i] = st.hung[i] * 1.35 + 0.25;
                int now = Math.max(d + 1, d + HUNG_Y - (int) st.hung[i]);
                BlockPos old = at(s, HUNG[i][0], HUNG[i][1], was), to = at(s, HUNG[i][0], HUNG[i][1], now);
                if (was != now && level.getBlockState(old).is(Blocks.BELL)) set(level, old, Blocks.AIR);
                if (now > d + 1) {
                    if (level.getBlockState(to).isAir()) set(level, to, HANGING);
                    continue;
                }
                st.hung[i] = -(gt + set.bellBeamBackSeconds * 20L);
                if (level.getBlockState(to).is(Blocks.BELL)) set(level, to, Blocks.AIR);
                level.playSound(null, to, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 4.0F, 0.7F);
                level.playSound(null, to, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 2.0F, 0.6F);
                level.sendParticles(ParticleTypes.CRIT, c.x, c.y + 0.4, c.z, 30, 0.8, 0.4, 0.8, 0.3);
                for (ServerPlayer p : Arena.fighters(s, here)) if (Math.hypot(p.getX() - c.x, p.getZ() - c.z) <= 1.3 && p.getY() < d + 3)
                    p.hurt(boss.damageSources().mobAttack(boss), (float) set.bellDropDamage);
                if (over && boss.propHit(set.bellBeamShare, set.bellBeamStagger * 20)) {
                    for (ServerPlayer p : here) p.displayClientMessage(Component.literal("The bell came down on his head!").withStyle(ChatFormatting.GOLD), true);
                } else if (!over) fallen(boss, c);
            }
        }
    }

    /** Ringers: they climb in and make for whichever bell is wrapped, and pull the cloth off. They fight nobody. */
    private static void ringers(ServerLevel level, Structure s, State st, long gt, Guardian boss, List<ServerPlayer> here) {
        NbConfig.Settings set = NbConfig.settings;
        List<Mob> about = level.getEntitiesOfClass(Mob.class, Arena.box(s), m -> m.isAlive() && m.getTags().contains(RINGER));
        for (Mob m : about) {
            m.setTarget(null);
            int best = -1;
            double near = 1.0E9;
            for (int i = 0; i < BELLS.length; i++) {
                if (st.wrapped[i] == 0) continue;
                double far = m.distanceToSqr(Vec3.atCenterOf(bellAt(s, i)));
                if (far < near) {
                    near = far;
                    best = i;
                }
            }
            // Nothing wrapped: it waits by the great bell's edge, head on one side, listening.
            Vec3 to = best < 0 ? centre(s, BELL_U + (m.getId() % 2 == 0 ? 6 : -6), 0, s.deck + 1) : centre(s, BELLS[best][0] + (BELLS[best][0] < BELL_U ? 1 : -1), BELLS[best][1], s.deck + 1);
            if (m.position().distanceTo(to) > 1.5) {
                m.getPersistentData().putInt("NbUnwrap", 0);
                if (gt % 10 == 0) m.getNavigation().moveTo(to.x, to.y, to.z, 1.05);
                continue;
            }
            m.getNavigation().stop();
            if (best < 0) continue;
            BlockPos bell = bellAt(s, best);
            m.getLookControl().setLookAt(Vec3.atCenterOf(bell));
            int k = m.getPersistentData().getInt("NbUnwrap") + 1;
            m.getPersistentData().putInt("NbUnwrap", k);
            if (k % 8 == 0) {
                m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                level.playSound(null, bell, SoundEvents.WOOL_BREAK, SoundSource.HOSTILE, 1.5F, 0.6F);
            }
            if (k < 40) continue;
            m.getPersistentData().putInt("NbUnwrap", 0);
            st.wrapped[best] = 0;
            st.silenced = false;
            cornerBell(level, s, best, false);
            level.playSound(null, bell, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 3.0F, 0.6F);
            for (ServerPlayer p : here) p.displayClientMessage(Component.literal("A Ringer pulled the cloth off a bell!").withStyle(ChatFormatting.RED), true);
        }
        if (st.nextRinger == 0) st.nextRinger = gt + 200;
        if (gt < st.nextRinger || about.size() >= (boss.tier >= 2 ? 2 : 1)) return;
        st.nextRinger = gt + set.bellRingerSeconds * 20L;
        int[] a = ARCHES[level.random.nextInt(ARCHES.length)];
        Vec3 at = centre(s, (a[0] + a[1]) / 2, (level.random.nextBoolean() ? 1 : -1) * (IN - 1), s.deck + 1);
        Mob m = Arena.worker(level, s, EntityType.HUSK, at, "Ringer", ChatFormatting.GOLD, RINGER, 24, new net.minecraft.world.item.ItemStack(Items.BELL), 0x4A4740);
        if (m == null) return;
        level.sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y + 1, at.z, 40, 0.5, 0.9, 0.5, 0.02);
        for (ServerPlayer p : here) {
            p.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.HOSTILE, 2.0F, 0.6F);
            p.displayClientMessage(Component.literal("A Ringer! It will unwrap the bells!").withStyle(ChatFormatting.GOLD), true);
        }
    }

    /** The last third: the great bell tears loose, and comes down. */
    @Override
    void phaseThree(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here) {
        State st = (State) f.st;
        st.fellAt = level.getGameTime();
        st.waveFrom = -1;
        greatBell(level, s, false, 0);
        level.playSound(null, at(s, BELL_U, 0, s.deck + RIM), SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 4.0F, 0.4F);
        for (ServerPlayer p : here) if (!p.isSpectator()) {
            Game.title(p, Component.empty(), Component.literal("The great bell is falling! Get back!").withStyle(ChatFormatting.RED));
        }
    }

    private static final int FALL_AFTER = 50;

    private static void greatFall(ServerLevel level, Structure s, State st, long gt, Guardian boss, List<ServerPlayer> here) {
        if (st.fellAt == 0) return;
        int d = s.deck, t = (int) (gt - st.fellAt);
        Vec3 c = centre(s, BELL_U, 0, d + 1);
        if (!st.down) {
            if (t < FALL_AFTER) {
                if (t % 3 == 0) {
                    Guardian.ring(level, c, 4.6, t > FALL_AFTER - 14);
                    level.sendParticles(ParticleTypes.WHITE_ASH, c.x, d + 8, c.z, 30, 2.0, 4.0, 2.0, 0);
                }
                if (t % 12 == 0) level.playSound(null, at(s, BELL_U, 0, d + RIM), SoundEvents.CHAIN_HIT, SoundSource.BLOCKS, 4.0F, 0.4F);
                return;
            }
            clearOut(s, c, boss, here, true);
            if (t % 2 == 1) return;
            int k = (t - FALL_AFTER) / 2, to = Math.min(RIM - 1, k * k / 2 + k + 1);
            for (int y = d + RIM - st.fell - 1; y <= d + BEAM - 1; y++) for (int du = -4; du <= 4; du++) for (int dv = -4; dv <= 4; dv++) {
                if (y < d + 1 || Math.hypot(du, dv) > 4.1) continue;
                BlockPos p = at(s, BELL_U + du, dv, y);
                if (!level.getBlockState(p).isAir()) set(level, p, Blocks.AIR);
            }
            st.fell = to;
            greatBell(level, s, false, to);
            if (to < RIM - 1) return;
            st.down = true;
            level.playSound(null, BlockPos.containing(c), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 8.0F, 0.25F);
            level.playSound(null, BlockPos.containing(c), SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 4.0F, 0.5F);
            level.playSound(null, BlockPos.containing(c), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.BLOCKS, 2.0F, 0.5F);
            level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + 0.5, c.z, 8, 3.5, 0.3, 3.5, 0);
            level.sendParticles(ParticleTypes.CLOUD, c.x, c.y + 0.3, c.z, 80, 4.0, 0.3, 4.0, 0.08);
            st.waves.put(gt, new HashSet<>());
        }
        clearOut(s, c, boss, here, false);
    }

    /** Nobody is ever left inside the bell: whoever is under it is thrown clear (and hurt, as it comes down). */
    private static void clearOut(Structure s, Vec3 c, Guardian boss, List<ServerPlayer> here, boolean hurt) {
        double r = 4.4;
        List<net.minecraft.world.entity.LivingEntity> all = new java.util.ArrayList<>(boss.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                new net.minecraft.world.phys.AABB(c.x - 4, c.y - 0.5, c.z - 4, c.x + 4, c.y + 6.4, c.z + 4)));
        for (net.minecraft.world.entity.LivingEntity e : all) {
            Vec3 off = new Vec3(e.getX() - c.x, 0, e.getZ() - c.z);
            if (off.length() > (hurt ? 4.2 : 3.0) || e instanceof ServerPlayer p && p.isSpectator()) continue;
            Vec3 out = off.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : off.normalize();
            e.teleportTo(c.x + out.x * (r + e.getBbWidth() * 0.5), c.y, c.z + out.z * (r + e.getBbWidth() * 0.5));
            if (hurt && e instanceof ServerPlayer p) p.hurt(boss.damageSources().mobAttack(boss), (float) NbConfig.settings.bellTollDamage);
        }
    }

    /** Where the fallen great bell lies, once it is down (the floor's height); null while it hangs. */
    @javax.annotation.Nullable
    static Vec3 fallenBell(Mob boss) {
        Structure s = Arena.structureOf(boss);
        Fight f = s == null || !(Arena.kind(s.arena) instanceof Belfry) ? null : Arena.fightIn(s);
        return f != null && f.st instanceof State st && st.down ? centre(s, BELL_U, 0, s.deck + 1) : null;
    }

    /** He struck it: a wave rolls out from under it. */
    static void struck(Mob boss) {
        Structure s = Arena.structureOf(boss);
        Fight f = s == null ? null : Arena.fightIn(s);
        if (f == null || !(f.st instanceof State st) || !st.down || !(boss.level() instanceof ServerLevel level)) return;
        BlockPos p = at(s, BELL_U, 0, s.deck + 3);
        st.waves.put(level.getGameTime(), new HashSet<>());
        level.playSound(null, p, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 6.0F, 0.3F);
        level.playSound(null, p, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 2.0F, 0.4F);
        level.playSound(null, p, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 1.2F, 0.7F);
    }

    private static void waves(ServerLevel level, Structure s, State st, long gt, Guardian boss, List<ServerPlayer> here, NbConfig.Settings set) {
        Vec3 c = centre(s, BELL_U, 0, s.deck + 1);
        st.waves.entrySet().removeIf(e -> {
            double r = (gt - e.getKey()) * WAVE_SPEED + 3.6;
            if (r > WAVE_MAX) return true;
            roll(level, s, c, r, e.getValue(), gt, boss, here, set);
            return false;
        });
    }

    /** Phase two: the great bell tolls, and a wave of sound rolls out over the floor from under it. */
    private static void toll(ServerLevel level, Structure s, State st, long gt, Guardian boss, List<ServerPlayer> here, NbConfig.Settings set) {
        int d = s.deck;
        Vec3 c = centre(s, BELL_U, 0, d + 1);
        if (st.waveFrom < 0) {
            long left = st.nextToll - gt;
            if (left == 30) {
                greatBell(level, s, true, 0);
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
            greatBell(level, s, false, 0);
            level.playSound(null, at(s, BELL_U, 0, d + RIM), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 5.0F, 0.3F);
            level.playSound(null, at(s, BELL_U, 0, d + RIM), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 1.5F, 0.6F);
        }
        double r = (gt - st.waveFrom) * WAVE_SPEED + 1.0;
        if (r > WAVE_MAX) {
            st.waveFrom = -1;
            st.nextToll = gt + 20L * set.bellTollSeconds;
            return;
        }
        roll(level, s, c, r, st.caught, gt, boss, here, set);
    }

    /** One tick of a wave of sound, r from the middle: seen on the floor, and whoever it passes under is knocked down. */
    private static void roll(ServerLevel level, Structure s, Vec3 c, double r, Set<UUID> caught, long gt, Guardian boss, List<ServerPlayer> here, NbConfig.Settings set) {
        int d = s.deck;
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
            if (Math.abs(pr - r) > 0.7 || p.getY() > d + 1.4 || caught.contains(p.getUUID())) continue;
            caught.add(p.getUUID());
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
        // A small bell on a rotten beam (or its chain): down it comes.
        if (f.st instanceof State st && Guardian.guards()) for (int i = 0; i < HUNG.length; i++) {
            BlockPos h = at(s, HUNG[i][0], HUNG[i][1], s.deck + HUNG_Y);
            if (st.hung[i] != 0 || Math.abs(pos.getX() - h.getX()) > 0 || Math.abs(pos.getZ() - h.getZ()) > 0 || pos.getY() < h.getY()) continue;
            hang(level, s, i, false);
            set(level, h, HANGING);
            st.hung[i] = 0.5;
            level.playSound(null, h, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 3.0F, 0.5F);
            level.playSound(null, h, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 3.0F, 0.8F);
            return;
        }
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
        List<ServerPlayer> in = Arena.here(level, s);
        boolean later = Guardian.guards() && Arena.bossOf(level, f) instanceof Bellringer b && b.guarded && b.guardBreaks >= 1;
        st.wrapped[i] = gt + 20L * (!later ? set.bellWrapSeconds : Arena.fighters(s, in).size() > 1 ? set.bellWrapSecondsLater : set.bellWrapSecondsAlone);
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
