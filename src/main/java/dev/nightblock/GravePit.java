package dev.nightblock;

import dev.nightblock.Arena.Fight;
import dev.nightblock.GameState.Structure;
import dev.nightblock.Guardians.GraveWarden;
import dev.nightblock.Guardians.Guardian;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static dev.nightblock.Arena.at;
import static dev.nightblock.Arena.centre;
import static dev.nightblock.Arena.pick;
import static dev.nightblock.Arena.set;

/**
 * The Grave Pit (0.141.0), the Warden's Keep's arena: past the porch's mist, a wide pit of graves open to the dark sky,
 * walled in high stone with iron railings along the top: rows of leaning headstones on old earth (cover, all of them),
 * dead trees, lanterns on posts, and in the middle a great iron cage hanging from a timber gantry over a ring of dark
 * stone. The Grave Warden (Guardians) waits beyond it.
 *
 * The job: when he stands in the ring under the cage, pull a lever on the gantry, and the cage drops on him: caught, he
 * rattles the bars for a few seconds while hits count for more. Then it winches up again and takes a while to be ready.
 * At half health the graves start to open: a ring round a grave near someone, then the earth falls in (a hollow one deep,
 * easy to step out of, but it hurts and slows whoever is in it) and his dead climb out, and it closes again after a while.
 */
final class GravePit extends Arena.Kind {
    static final String ID = "grave_pit";
    static final GravePit KIND = new GravePit();

    private GravePit() {}

    private static final int L = 40, WALL = 15, IN = WALL - 1, TOP = 14;
    /** The cage, centred over (CAGE_U, 0): up, its floor this high; the gantry's beam; the ring it is dropped on. */
    private static final int CAGE_U = 20, CAGE_UP = 9, BEAM = 15, POST_V = 5, HOME_U = 30;
    private static final double RING_R = 2.2;
    /** The graves: rows of {u, v}, the headstone at (u, v), the grave itself the two cells before it (u - 1, u - 2). */
    private static final List<int[]> GRAVES = graves();

    private static final Block[] WALLS = {Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_COBBLESTONE,
            Blocks.COBBLESTONE, Blocks.TUFF};
    private static final Block[] EARTH = {Blocks.COARSE_DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.ROOTED_DIRT, Blocks.DIRT, Blocks.MUD};
    private static final Block[] STONES = {Blocks.MOSSY_STONE_BRICKS, Blocks.CHISELED_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_COBBLESTONE};

    private static List<int[]> graves() {
        List<int[]> out = new ArrayList<>();
        for (int u : new int[]{7, 11, 15, 27, 31, 35}) for (int v : new int[]{-11, -8, -5, 5, 8, 11}) {
            if (u >= 27 && Math.abs(v) == 5 && u <= 31) continue;   // clear round his place
            out.add(new int[]{u, v});
        }
        return out;
    }

    /** One fight's state: the cage, the risen headstones, and the open graves. */
    private static final class State {
        /** The cage: 0 up, 1 falling, 2 down, 3 rising; its floor's height now; when it next changes; when it is ready again. */
        int cage, cageY = CAGE_UP;
        long cageAt, readyAt, nagAt;
        boolean caught;
        /** Headstones he raised from the floor, and when they sink again. */
        final Map<Long, Long> stones = new HashMap<>();
        /** Phase two: graves about to open (index, when) and open (index, when they close). */
        final Map<Integer, Long> opening = new HashMap<>();
        final Map<Integer, Long> open = new HashMap<>();
        long nextGrave;
    }

    @Override
    String id() {
        return ID;
    }

    @Override
    String title() {
        return "The Grave Pit";
    }

    @Override
    String subtitle() {
        return "Warden of the Grave Pit";
    }

    @Override
    String defaultName() {
        return "The Grave Warden";
    }

    @Override
    String music() {
        return "guardian_warden";
    }

    @Override
    EntityType<? extends Guardian> boss() {
        return Guardians.GRAVE_WARDEN.get();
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
        return "waits among his graves";
    }

    @Override
    String guardHint() {
        return "drop the cage on him";
    }

    @Override
    String hint() {
        return "A stair winds down into cold earth. Far below, a chain creaks, and something heavy walks between the graves...";
    }

    @Override
    Object state() {
        return new State();
    }

    @Override
    boolean strayed(Structure s, double u, double v, double y) {
        return y < s.deck - 4 || y > s.deck + TOP || u < 0 || u > L || Math.abs(v) > IN + 0.5;
    }

    @Override
    double[] floor(Structure s, boolean phaseTwo) {
        return new double[]{1, L - 2, IN - 1};
    }

    // ---------------------------------------------------------------- building

    @Override
    void build(ServerLevel realm, Structure s) {
        Random rng = new Random(s.center.asLong() * 47 + 31);
        int d = s.deck;
        for (int u = -1; u <= L; u++) for (int v = -WALL - 1; v <= WALL + 1; v++) {
            int av = Math.abs(v);
            for (int y = d - 3; y <= d - 1; y++) set(realm, at(s, u, v, y), y == d - 1 ? pick(EARTH, rng) : Blocks.STONE);
            if (u >= 0 && u < L && av <= IN) continue;
            for (int y = d; y <= d + TOP; y++) {
                if (u == -1 && av <= Arena.PORCH_HALF && y <= d + 7) continue;   // the porch is there
                set(realm, at(s, u, v, y), pick(WALLS, rng));
            }
            // Iron railings along the top, and roots and moss hanging over.
            if (av == WALL || u == L) set(realm, at(s, u, v, d + TOP + 1), Blocks.IRON_BARS);
        }
        mend(realm, s);
        for (int u = -1; u <= L; u++) for (int v = -WALL - 1; v <= WALL + 1; v++) Arena.fit(realm, at(s, u, v, d + TOP + 1));
    }

    /** Everything inside the walls, always built the same: the earth and the graves shut, the cage up, raised headstones gone. */
    @Override
    void mend(ServerLevel level, Structure s) {
        Random rng = new Random(s.center.asLong() * 19 + 5);
        int d = s.deck;
        for (int u = 0; u < L; u++) for (int v = -IN; v <= IN; v++) {
            double r = Math.hypot(u - CAGE_U, v);
            Block f;
            if (r <= RING_R + 0.4) f = Blocks.TUFF;
            else if (r <= RING_R + 1.3) f = Blocks.POLISHED_BLACKSTONE_BRICKS;   // the ring it drops on
            else if (Math.abs(v) <= 1) f = rng.nextInt(4) == 0 ? Blocks.COBBLESTONE : Blocks.GRAVEL;   // the path through the middle
            else f = pick(EARTH, rng);
            set(level, at(s, u, v, d), f);
            for (int y = d + 1; y <= d + TOP + 6; y++) {
                BlockPos p = at(s, u, v, y);
                if (!level.getBlockState(p).is(Blocks.CHEST)) set(level, p, Blocks.AIR);   // the prize chest stays
            }
        }
        for (int i = 0; i < GRAVES.size(); i++) grave(level, s, i, false, rng);
        // The gantry: two great posts and a beam, the cage hanging from it, the two levers on the posts.
        Direction across = Arena.sideways(1);
        for (int side : new int[]{-1, 1}) {
            for (int y = d + 1; y <= d + BEAM; y++) set(level, at(s, CAGE_U, side * POST_V, y), Blocks.DARK_OAK_LOG);
            for (int du : new int[]{-1, 1}) set(level, at(s, CAGE_U + du, side * POST_V, d + 1), Blocks.DARK_OAK_LOG.defaultBlockState()
                    .setValue(RotatedPillarBlock.AXIS, Arena.along().getAxis()));   // feet
            lever(level, s, side, false);
        }
        for (int v = -POST_V; v <= POST_V; v++) set(level, at(s, CAGE_U, v, d + BEAM), Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, across.getAxis()));
        cage(level, s, d + CAGE_UP, true);
        // Dead trees, lantern posts, a broken cart of coffins, an open coffin, bones.
        for (int[] t : new int[][]{{4, -12}, {37, 12}, {23, -12}}) {
            for (int y = d + 1; y <= d + 6; y++) set(level, at(s, t[0], t[1], y), Blocks.STRIPPED_SPRUCE_LOG);
            set(level, at(s, t[0], t[1] + (t[1] > 0 ? -1 : 1), d + 5), Blocks.SPRUCE_FENCE);
            set(level, at(s, t[0] + 1, t[1], d + 6), Blocks.SPRUCE_FENCE);
            set(level, at(s, t[0] + 1, t[1], d + 5), Blocks.SPRUCE_FENCE);
        }
        for (int[] p : new int[][]{{3, -4}, {3, 4}, {13, -2}, {13, 2}, {25, -2}, {25, 2}, {37, -4}, {37, 4}}) {
            set(level, at(s, p[0], p[1], d + 1), Blocks.SPRUCE_FENCE);
            set(level, at(s, p[0], p[1], d + 2), Blocks.SPRUCE_FENCE);
            set(level, at(s, p[0], p[1], d + 3), Blocks.SOUL_LANTERN);
        }
        for (int[] c : new int[][]{{2, -IN}, {2, IN}, {38, -IN + 1}}) set(level, at(s, c[0], c[1], d + 1), Blocks.DARK_OAK_TRAPDOOR);
        for (int[] c : new int[][]{{9, 13}, {33, -13}, {19, 13}}) set(level, at(s, c[0], c[1], d + 1), Blocks.BONE_BLOCK);
        for (int[] c : new int[][]{{1, IN}, {39, IN}, {39, -IN}}) set(level, at(s, c[0], c[1], d + 1), Blocks.COBWEB);
        for (int u = 2; u < L; u += 6) for (int v : new int[]{-9, 0, 9}) {
            BlockPos p = at(s, u, v, d + 4);
            if (level.getBlockState(p).isAir()) set(level, p, Arena.light(6));
        }
        for (int u = 0; u < L; u++) for (int v = -IN; v <= IN; v++) for (int y = d + 1; y <= d + 3; y++) Arena.fit(level, at(s, u, v, y));
    }

    /** A grave: a headstone at its head, its mound of earth, or the hollow when it has opened. */
    private static void grave(ServerLevel level, Structure s, int i, boolean open, Random rng) {
        int d = s.deck, u = GRAVES.get(i)[0], v = GRAVES.get(i)[1];
        if (rng != null) {
            set(level, at(s, u, v, d + 1), pick(STONES, rng));
            if (rng.nextInt(3) == 0) set(level, at(s, u, v, d + 2), Blocks.STONE_BRICK_WALL);   // a taller one
            if (rng.nextInt(4) == 0) set(level, at(s, u - 1, v, d + 1), Blocks.CANDLE.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.CandleBlock.LIT, true));
        }
        for (int k = 1; k <= 2; k++) {
            BlockPos p = at(s, u - k, v, d);
            set(level, p, open ? Blocks.AIR : Blocks.ROOTED_DIRT);
            if (open) {
                set(level, p.below(), Blocks.SOUL_SOIL);   // it slows you, down there
                BlockPos above = p.above();
                if (level.getBlockState(above).is(Blocks.CANDLE)) set(level, above, Blocks.AIR);
            }
        }
        if (!open) for (int k = 1; k <= 2; k++) set(level, at(s, u - k, v, d - 1), pick(EARTH, new Random(u * 31L + v)));
    }

    private static BlockPos leverAt(Structure s, int side) {
        return at(s, CAGE_U, side * (POST_V + 1), s.deck + 2);
    }

    private static void lever(ServerLevel level, Structure s, int side, boolean on) {
        set(level, leverAt(s, side), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL)
                .setValue(LeverBlock.FACING, Arena.sideways(side)).setValue(LeverBlock.POWERED, on));
    }

    /**
     * The cage, its floor at y: corner posts and every other bar round the sides (gaps to shoot through), a frame round
     * the top, a roof of slabs, and the chains up to the beam. Drawn, or cleared.
     */
    private static void cage(ServerLevel level, Structure s, int y, boolean draw) {
        int d = s.deck;
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int du = -2; du <= 2; du++) for (int dv = -2; dv <= 2; dv++) {
            boolean edge = Math.abs(du) == 2 || Math.abs(dv) == 2;
            for (int k = 0; k <= 4; k++) {
                BlockState b = null;
                if (k == 4) b = Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
                else if (edge && (k == 3 || (du + dv) % 2 == 0)) b = Blocks.IRON_BARS.defaultBlockState();
                if (b == null) continue;
                BlockPos p = at(s, CAGE_U + du, dv, y + k);
                if (draw && !level.getBlockState(p).isAir()) continue;   // never over the floor's own things (or a player's head)
                if (!draw && !level.getBlockState(p).is(b.getBlock())) continue;
                set(level, p, draw ? b : air);
            }
        }
        for (int yy = y + 5; yy < d + BEAM; yy++) for (int dv : new int[]{-1, 1}) {
            BlockPos p = at(s, CAGE_U, dv, yy);
            if (draw ? level.getBlockState(p).isAir() : level.getBlockState(p).is(Blocks.CHAIN)) set(level, p, draw ? Blocks.CHAIN.defaultBlockState() : air);
        }
        if (draw) for (int du = -2; du <= 2; du++) for (int dv = -2; dv <= 2; dv++) for (int k = 0; k <= 3; k++) Arena.fit(level, at(s, CAGE_U + du, dv, y + k));
    }

    // ---------------------------------------------------------------- the fight

    @Override
    void start(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here, String name) {
        State st = (State) f.st;
        st.readyAt = level.getGameTime() + 60;
        Notices.all(level, Notices.card(Items.IRON_BARS, ChatFormatting.GOLD, name + " wakes",
                "When he stands in the dark ring, pull a lever: drop the cage on him!",
                name + " wakes in the Grave Pit. When he walks into the dark ring under the hanging cage, pull a lever on the gantry: "
                        + "the cage drops, and while he is caught hits count for more. It takes a while to winch up and be ready again. "
                        + "If everyone inside goes down, the team falls back and he waits among his graves, whole again.").logOnly().type(Notices.GUARDIAN));
        for (ServerPlayer p : here) if (!p.isSpectator()) Notices.to(p, Notices.card(Items.IRON_BARS, ChatFormatting.GOLD, "Drop the cage on him",
                "Lure him into the ring, then pull a lever on the gantry!", "").type(Notices.GUARDIAN));
    }

    @Override
    void phaseTwo(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here) {
        State st = (State) f.st;
        st.nextGrave = level.getGameTime() + 40;
        level.playSound(null, at(s, CAGE_U, 0, s.deck + 1), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 3.0F, 0.4F);
        level.playSound(null, at(s, CAGE_U, 0, s.deck + 1), SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.HOSTILE, 2.0F, 0.4F);
        for (ServerPlayer p : here) if (!p.isSpectator()) {
            Game.title(p, Component.empty(), Component.literal("The graves are opening! Watch the ground!").withStyle(ChatFormatting.RED));
        }
    }

    @Override
    void tick(ServerLevel level, GameState gs, Structure s, Fight f, Guardian boss, List<ServerPlayer> here) {
        State st = (State) f.st;
        long gt = level.getGameTime();
        int d = s.deck;
        NbConfig.Settings set = NbConfig.settings;
        cageTick(level, s, f, st, gt, boss, here, set);
        // Raised headstones sink back into the earth.
        st.stones.entrySet().removeIf(e -> {
            if (gt < e.getValue()) return false;
            BlockPos p = BlockPos.of(e.getKey());
            BlockState now = level.getBlockState(p);
            for (Block b : STONES) if (now.is(b)) {
                set(level, p, Blocks.AIR);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, now), p.getX() + 0.5, p.getY() + 0.3, p.getZ() + 0.5, 8, 0.3, 0.2, 0.3, 0.05);
                break;
            }
            return true;
        });
        // Mist low over the graves.
        if (gt % 6 == 0) {
            Vec3 c = centre(s, 2 + level.random.nextInt(L - 4), level.random.nextInt(2 * IN + 1) - IN, d + 1);
            level.sendParticles(ParticleTypes.ASH, c.x, c.y + 0.3, c.z, 3, 1.0, 0.1, 1.0, 0.0);
        }
        if (f.phaseTwo) graves(level, s, st, gt, boss, here, set);
    }

    private static void cageTick(ServerLevel level, Structure s, Fight f, State st, long gt, Guardian boss, List<ServerPlayer> here, NbConfig.Settings set) {
        int d = s.deck;
        Vec3 c = centre(s, CAGE_U, 0, d + 1);
        switch (st.cage) {
            case 0 -> {
                if (gt < st.readyAt || boss == null) return;
                boolean in = Math.hypot(boss.getX() - c.x, boss.getZ() - c.z) <= RING_R;
                if (gt % 4 == 0) {
                    for (int side : new int[]{-1, 1}) {
                        BlockPos p = leverAt(s, side);
                        level.sendParticles(ParticleTypes.END_ROD, p.getX() + 0.5, p.getY() + 0.6, p.getZ() + 0.5, 1, 0.15, 0.15, 0.15, 0.01);
                    }
                    if (in) Guardians.Guardian.ring(level, c, RING_R, true);
                }
                if (in && gt >= st.nagAt) {
                    st.nagAt = gt + 30;
                    for (ServerPlayer p : here) if (!p.isSpectator()) {
                        p.displayClientMessage(Component.literal("He's in the ring! Pull a lever on the gantry!").withStyle(ChatFormatting.GOLD), true);
                    }
                }
            }
            case 1 -> {
                if (gt % 2 == 0) Guardians.Guardian.ring(level, c, 2.6, true);
                cage(level, s, st.cageY, false);
                st.cageY--;
                if (st.cageY > d + 1) {
                    cage(level, s, st.cageY, true);
                    return;
                }
                st.cageY = d + 1;
                // Down. Anyone else under it is shoved clear first (a knock, nothing worse).
                for (ServerPlayer p : Arena.fighters(s, here)) {
                    if (Math.hypot(p.getX() - c.x, p.getZ() - c.z) > 3.2) continue;
                    Vec3 out = new Vec3(p.getX() - c.x, 0, p.getZ() - c.z);
                    out = out.lengthSqr() < 0.01 ? Vec3.atLowerCornerOf(Arena.sideways(1).getNormal()) : out.normalize();
                    Vec3 to = c.add(out.scale(3.8));
                    p.teleportTo(to.x, d + 1, to.z);
                    p.hurt(level.damageSources().generic(), 2.0F);
                    p.displayClientMessage(Component.literal("Mind your head under the cage!").withStyle(ChatFormatting.GRAY), true);
                }
                cage(level, s, st.cageY, true);
                level.playSound(null, BlockPos.containing(c), SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 3.0F, 0.5F);
                level.playSound(null, BlockPos.containing(c), SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 2.0F, 0.6F);
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x, c.y, c.z, 12, 1.6, 0.1, 1.6, 0.01);
                st.cage = 2;
                st.caught = boss != null && Math.hypot(boss.getX() - c.x, boss.getZ() - c.z) <= RING_R + 0.3;
                st.cageAt = gt + (st.caught ? set.wardenCageSeconds * 20L : 30);
                if (st.caught && boss instanceof GraveWarden w) {
                    w.caged(set.wardenCageSeconds * 20, c);
                    for (ServerPlayer p : here) p.displayClientMessage(Component.literal("Caught! Hit him now, through the bars!").withStyle(ChatFormatting.GOLD), true);
                } else {
                    for (ServerPlayer p : here) p.displayClientMessage(Component.literal("Missed! Wait until he's right in the ring.").withStyle(ChatFormatting.GRAY), true);
                }
            }
            case 2 -> {
                if (st.caught && boss != null && gt % 10 == 0) level.playSound(null, BlockPos.containing(c), SoundEvents.CHAIN_HIT, SoundSource.BLOCKS, 1.5F, 0.5F);
                if (gt < st.cageAt) return;
                st.cage = 3;
                st.caught = false;
                level.playSound(null, BlockPos.containing(c), SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 2.0F, 0.5F);
            }
            case 3 -> {
                if (gt % 3 != 0) return;
                cage(level, s, st.cageY, false);
                st.cageY++;
                cage(level, s, st.cageY, true);
                if (gt % 9 == 0) level.playSound(null, BlockPos.containing(c), SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 1.5F, 0.6F);
                if (st.cageY >= d + CAGE_UP) {
                    st.cage = 0;
                    st.readyAt = gt + set.wardenCageRearmSeconds * 20L;
                    for (int side : new int[]{-1, 1}) lever(level, s, side, false);
                }
            }
            default -> {}
        }
    }

    /** Phase two: a grave near someone is marked, then opens, his dead climb out, and it closes again later. */
    private static void graves(ServerLevel level, Structure s, State st, long gt, Guardian boss, List<ServerPlayer> here, NbConfig.Settings set) {
        int d = s.deck;
        List<ServerPlayer> fs = Arena.fighters(s, here);
        if (gt >= st.nextGrave && !fs.isEmpty()) {
            st.nextGrave = gt + 20L * set.wardenGraveSeconds;
            ServerPlayer who = fs.get(level.random.nextInt(fs.size()));
            int best = -1;
            double bd = 1e9;
            for (int i = 0; i < GRAVES.size(); i++) {
                if (st.open.containsKey(i) || st.opening.containsKey(i)) continue;
                Vec3 g = graveCentre(s, i);
                double dist = Math.hypot(g.x - who.getX(), g.z - who.getZ()) + level.random.nextDouble() * 2;
                if (dist < bd) {
                    bd = dist;
                    best = i;
                }
            }
            if (best >= 0) st.opening.put(best, gt + 30);
        }
        st.opening.entrySet().removeIf(e -> {
            Vec3 g = graveCentre(s, e.getKey());
            if (gt < e.getValue()) {
                if (gt % 3 == 0) Guardians.Guardian.ring(level, g, 1.5, e.getValue() - gt < 12);
                if (gt % 6 == 0) level.sendParticles(ParticleTypes.SOUL, g.x, g.y + 0.1, g.z, 2, 0.4, 0.05, 0.4, 0.01);
                return false;
            }
            grave(level, s, e.getKey(), true, null);
            level.playSound(null, BlockPos.containing(g), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 2.0F, 0.5F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState()), g.x, g.y, g.z, 30, 0.8, 0.2, 0.8, 0.1);
            for (ServerPlayer p : fs) {
                if (Math.hypot(p.getX() - g.x, p.getZ() - g.z) > 1.5 || p.getY() > d + 2) continue;
                if (boss != null) p.hurt(boss.damageSources().mobAttack(boss), (float) set.wardenGraveDamage);
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
            }
            if (boss != null) Arena.risen(boss, List.of(g.add(0, 0, 0)));
            st.open.put(e.getKey(), gt + 20L * set.wardenGraveOpenSeconds);
            return true;
        });
        st.open.entrySet().removeIf(e -> {
            Vec3 g = graveCentre(s, e.getKey());
            if (gt < e.getValue()) {
                if (gt % 8 == 0) level.sendParticles(ParticleTypes.SOUL, g.x, d + 0.3, g.z, 1, 0.4, 0.05, 0.4, 0.01);
                // Whoever is in an open grave is slowed and hurt a little: get out!
                if (gt % 20 == 0) for (ServerPlayer p : fs) {
                    if (Math.hypot(p.getX() - g.x, p.getZ() - g.z) > 1.2 || p.getY() > d + 0.6) continue;
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
                    if (boss != null) p.hurt(boss.damageSources().mobAttack(boss), 1.0F);
                }
                return false;
            }
            // It closes, pushing up whoever is still in it.
            for (ServerPlayer p : fs) if (Math.hypot(p.getX() - g.x, p.getZ() - g.z) <= 1.3 && p.getY() < d + 1) p.teleportTo(p.getX(), d + 1.1, p.getZ());
            grave(level, s, e.getKey(), false, null);
            return true;
        });
    }

    /** The middle of a grave's two cells (between u - 1 and u - 2), on the floor. */
    private static Vec3 graveCentre(Structure s, int i) {
        Vec3 a = centre(s, GRAVES.get(i)[0] - 1, GRAVES.get(i)[1], s.deck + 1), b = centre(s, GRAVES.get(i)[0] - 2, GRAVES.get(i)[1], s.deck + 1);
        return a.add(b).scale(0.5);
    }

    // ---------------------------------------------------------------- what the Grave Warden asks of his pit

    /** A headstone bursting up out of the floor here (his stamp): true when it rose (nothing in the way). */
    static boolean raise(Mob boss, Vec3 at) {
        Structure s = Arena.structureOf(boss);
        Fight f = s == null || !(Arena.kind(s.arena) instanceof GravePit) ? null : Arena.fightIn(s);
        if (f == null || !(boss.level() instanceof ServerLevel level)) return false;
        State st = (State) f.st;
        int d = s.deck;
        double[] l = Arena.local(s, at.x, at.z);
        int u = (int) Math.round(l[0]), v = (int) Math.round(l[1]);
        if (u < 1 || u >= L - 1 || Math.abs(v) > IN - 1 || Math.hypot(u - CAGE_U, v) <= RING_R + 1.5) return false;
        BlockPos p = BlockPos.containing(at.x, d + 1, at.z);
        if (!level.getBlockState(p).isAir() || !level.getBlockState(p.below()).isSolidRender(level, p.below())) return false;
        if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(p)).isEmpty()) return false;
        Block b = STONES[level.random.nextInt(STONES.length)];
        set(level, p, b);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState()), p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 10, 0.3, 0.1, 0.3, 0.1);
        st.stones.put(p.asLong(), level.getGameTime() + 20L * NbConfig.settings.wardenStoneSeconds);
        return true;
    }

    /** His helpers: climbing out of graves (shut ones: the earth heaves). */
    @Override
    void helpers(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here, int n) {
        for (int i = 0; i < n; i++) {
            Vec3 at = graveCentre(s, level.random.nextInt(GRAVES.size()));
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState()), at.x, at.y, at.z, 20, 0.5, 0.2, 0.5, 0.1);
            level.playSound(null, BlockPos.containing(at), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 1.5F, 0.6F);
            Arena.helper(level, s, at.add(0, 0.1, 0), here);
        }
    }

    /** A lever on the gantry: the cage drops (if it is up and ready). */
    @Override
    boolean use(ServerLevel level, Structure s, Fight f, ServerPlayer p, BlockPos pos) {
        State st = (State) f.st;
        if (st == null) return false;
        int side = leverAt(s, -1).equals(pos) ? -1 : leverAt(s, 1).equals(pos) ? 1 : 0;
        if (side == 0) return level.getBlockState(pos).is(Blocks.LEVER);
        long gt = level.getGameTime();
        if (st.cage != 0) {
            p.displayClientMessage(Component.literal("The cage is not up yet.").withStyle(ChatFormatting.GRAY), true);
            return true;
        }
        if (gt < st.readyAt) {
            p.displayClientMessage(Component.literal("The winch is still catching. Wait for the levers to sparkle!").withStyle(ChatFormatting.GRAY), true);
            return true;
        }
        lever(level, s, side, true);
        st.cage = 1;
        st.cageY = s.deck + CAGE_UP;
        level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 1.0F, 0.6F);
        level.playSound(null, at(s, CAGE_U, 0, s.deck + BEAM), SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 2.0F, 0.8F);
        return true;
    }
}
