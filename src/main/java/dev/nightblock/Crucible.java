package dev.nightblock;

import dev.nightblock.Arena.Fight;
import dev.nightblock.GameState.Structure;
import dev.nightblock.Guardians.FurnaceMaster;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.Half;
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
 * The Crucible (0.141.0), the Great Furnace's arena: past the porch's mist, a deep foundry hall round a pit of molten
 * iron behind an iron rail, a great ladle hanging over it from a crane that runs on rails along the walls. The floor
 * is stone walkways and iron grating, crossed by channels of smooth basalt: now and then one glows (sparks and a hiss,
 * two and a half seconds), fills with molten iron for four seconds, and cools to safe floor again. Furnaces glow in
 * the walls, and molten iron runs down behind barred windows. The Furnace Master (Guardians) waits beyond the pit.
 *
 * His ladle: he kicks the crane's post and the ladle runs out over someone, a ring on the floor under it, and pours.
 * The job: two big valves on the side walls. Close both at once and steam bursts out: the channels cool and stay cool
 * for a while, the ladle runs back over the pit where it can do no harm, and he staggers in the steam for a few seconds
 * (hits count for more). At half health the crane's chain snaps and the ladle falls into the pit (its shadow first): a
 * wave of heat, the channels fill more often, and from then on he glows white-hot every so often, when hits on him
 * count for more but he burns whoever is close.
 */
final class Crucible extends Arena.Kind {
    static final String ID = "crucible";
    static final Crucible KIND = new Crucible();

    private Crucible() {}

    private static final int L = 40, WALL = 12, IN = WALL - 1, CEIL = 20;
    /** The pit, round (PIT_U, 0): within PIT_R it is molten; its rail at the edge. */
    private static final int PIT_U = 20, HOME_U = 28;
    private static final double PIT_R = 4.2;
    /** The crane: its beam and rails this high over the floor; the ladle's rim and bottom. */
    private static final int BEAM_Y = 16, RIM_Y = 11, BOTTOM_Y = 8;
    /** The two valves' levers, {u, v}. */
    private static final int[][] VALVES = {{20, -IN}, {20, IN}};
    /** The channels in the floor, each a list of cells {u, v}. */
    private static final List<List<int[]>> CHANNELS = channels();

    private static final Block[] WALK = {Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS,
            Blocks.POLISHED_BLACKSTONE, Blocks.POLISHED_BASALT};
    private static final Block[] FLOOR = {Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES, Blocks.POLISHED_DEEPSLATE,
            Blocks.BLACKSTONE, Blocks.DEEPSLATE_BRICKS};
    private static final Block[] SOOT = {Blocks.BLACKSTONE, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS,
            Blocks.BASALT, Blocks.BLACKSTONE};

    private static List<List<int[]>> channels() {
        List<List<int[]>> out = new ArrayList<>();
        for (int cu : new int[]{8, 32}) {           // two across the hall
            List<int[]> c = new ArrayList<>();
            for (int u = cu; u <= cu + 1; u++) for (int v = -IN + 1; v <= IN - 1; v++) c.add(new int[]{u, v});
            out.add(c);
        }
        for (int cv : new int[]{-8, 7}) {          // two along it, between the pit and the valves
            List<int[]> c = new ArrayList<>();
            for (int u = 12; u <= 28; u++) for (int v = cv; v <= cv + 1; v++) c.add(new int[]{u, v});
            out.add(c);
        }
        return out;
    }

    /** One fight's state: the valves, the channels, the ladle and the puddles of molten iron. */
    private static final class State {
        final long[] closed = new long[2];
        /** The valves' steam holds the channels cool, and the ladle at home, until this tick. */
        long coolUntil, sparkleAt, nextChannel;
        /** Each channel: 0 cool, 1 glowing, 2 molten; and until when. */
        final int[] phase = new int[CHANNELS.size()];
        final long[] phaseUntil = new long[CHANNELS.size()];
        /** The ladle's place over the floor, where it is going, and what it is doing: 0 still, 1 going to pour, 2 pouring, 3 going home, 4 its shadow (phase two), 5 falling, 6 gone. */
        int lu = PIT_U, lv, tu = PIT_U, tv, ladle;
        long ladleAt;
        int ladleY = BOTTOM_Y;
        /** Molten puddles: the block, what it was, and when it cools. */
        final Map<Long, BlockState> was = new HashMap<>();
        final Map<Long, Long> coolAt = new HashMap<>();
    }

    @Override
    String id() {
        return ID;
    }

    @Override
    String title() {
        return "The Crucible";
    }

    @Override
    String subtitle() {
        return "Master of the Crucible";
    }

    @Override
    String defaultName() {
        return "The Furnace Master";
    }

    @Override
    String music() {
        return "guardian_furnace";
    }

    @Override
    EntityType<? extends Guardian> boss() {
        return Guardians.FURNACE_MASTER.get();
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
        return "waits by his furnace";
    }

    @Override
    String guardHint() {
        return "shut both valves";
    }

    @Override
    String hint() {
        return "A stair winds down into the heat. Far below, iron rings on iron, slow as a heartbeat...";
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

    private static boolean pit(int u, int v) {
        return Math.hypot(u - PIT_U, v) <= PIT_R;
    }

    /** The rail: every cell beside the pit, corners too, so the bars close up with no gap a child could slip through. */
    private static boolean railAt(int u, int v) {
        if (pit(u, v)) return false;
        for (int du = -1; du <= 1; du++) for (int dv = -1; dv <= 1; dv++) if (pit(u + du, v + dv)) return true;
        return false;
    }

    // ---------------------------------------------------------------- building

    @Override
    void build(ServerLevel realm, Structure s) {
        Random rng = new Random(s.center.asLong() * 41 + 23);
        int d = s.deck;
        for (int u = -1; u <= L; u++) for (int v = -WALL - 1; v <= WALL + 1; v++) {
            int av = Math.abs(v);
            set(realm, at(s, u, v, d - 1), Blocks.BLACKSTONE);
            if (pit(u, v)) {
                set(realm, at(s, u, v, d - 2), Blocks.BLACKSTONE);
                set(realm, at(s, u, v, d - 1), Blocks.LAVA);
            }
            if (u >= 0 && u < L && av <= IN) continue;   // inside: mend's
            for (int y = d; y <= d + CEIL; y++) {
                if (u == -1 && av <= Arena.PORCH_HALF && y <= d + 7) continue;   // the porch is there
                set(realm, at(s, u, v, y), pick(SOOT, rng));
            }
        }
        // The walls' furnaces, glowing, and barred windows with molten iron running down behind them.
        for (int u = 3; u < L - 2; u += 6) for (int side : new int[]{-1, 1}) {
            if (u == 21) continue;   // the valves are there
            Direction out = Arena.sideways(-side);
            set(realm, at(s, u, side * WALL, d + 1), Blocks.BLAST_FURNACE.defaultBlockState()
                    .setValue(AbstractFurnaceBlock.FACING, out).setValue(AbstractFurnaceBlock.LIT, true));
            set(realm, at(s, u + 1, side * WALL, d + 1), Blocks.FURNACE.defaultBlockState()
                    .setValue(AbstractFurnaceBlock.FACING, out).setValue(AbstractFurnaceBlock.LIT, true));
            for (int y = d + 7; y <= d + 11; y++) {
                set(realm, at(s, u + 1, side * WALL, y), Blocks.IRON_BARS);
                set(realm, at(s, u + 1, side * (WALL + 1), y), Blocks.LAVA);   // molten iron in the slot behind the bars
            }
        }
        // The roof, sooty, with the crane's rails along the walls under it.
        for (int u = -1; u <= L; u++) for (int v = -WALL; v <= WALL; v++) set(realm, at(s, u, v, d + CEIL), pick(SOOT, rng));
        mend(realm, s);
        for (int u = -1; u <= L; u++) for (int v = -WALL - 1; v <= WALL + 1; v++) for (int y = d + 1; y <= d + 13; y++) {
            if (Math.abs(v) >= WALL || u == L || u == -1) Arena.fit(realm, at(s, u, v, y));
        }
    }

    /** Everything inside the walls, always built the same: the floor and channels cool, the puddles gone, the ladle back on its chains over the pit. */
    @Override
    void mend(ServerLevel level, Structure s) {
        Random rng = new Random(s.center.asLong() * 13 + 7);
        int d = s.deck;
        for (int u = 0; u < L; u++) for (int v = -IN; v <= IN; v++) {
            BlockPos f = at(s, u, v, d);
            double r = Math.hypot(u - PIT_U, v);
            if (pit(u, v)) set(level, f, Blocks.LAVA);
            else if (r <= PIT_R + 3.5) set(level, f, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP)
                    .setValue(TrapDoorBlock.OPEN, false));   // a catwalk of iron grating round the pit
            else if (Math.abs(v) <= 2) set(level, f, pick(WALK, rng));
            else set(level, f, pick(FLOOR, rng));
            for (int y = d + 1; y < d + CEIL; y++) {
                BlockPos p = at(s, u, v, y);
                if (!level.getBlockState(p).is(Blocks.CHEST)) set(level, p, Blocks.AIR);   // the prize chest stays
            }
        }
        for (List<int[]> c : CHANNELS) for (int[] cell : c) if (!pit(cell[0], cell[1])) set(level, at(s, cell[0], cell[1], d), Blocks.SMOOTH_BASALT);
        // The rail round the pit.
        for (int u = PIT_U - 6; u <= PIT_U + 6; u++) for (int v = -6; v <= 6; v++) {
            if (!railAt(u, v)) continue;
            set(level, at(s, u, v, d), Blocks.POLISHED_BLACKSTONE_BRICKS);
            set(level, at(s, u, v, d + 1), Blocks.IRON_BARS);
            set(level, at(s, u, v, d + 2), Blocks.IRON_BARS);   // too high to hop over into the pit
        }
        // The crane's rails along the walls.
        for (int u = 1; u < L - 1; u++) for (int v : new int[]{-IN, IN}) set(level, at(s, u, v, d + BEAM_Y), Blocks.POLISHED_BLACKSTONE_BRICKS);
        // Anvils, chains, cold moulds and barrels round the edges; a great furnace door behind his place.
        for (int[] a : new int[][]{{4, -IN + 1}, {35, IN - 1}, {12, IN}, {29, -IN}}) set(level, at(s, a[0], a[1], d + 1), Blocks.ANVIL);
        for (int[] b : new int[][]{{2, IN}, {3, IN}, {2, -IN}, {37, -IN}, {37, IN}}) set(level, at(s, b[0], b[1], d + 1), Blocks.BARREL);
        for (int[] c : new int[][]{{5, IN}, {36, -IN + 1}, {14, -IN}}) set(level, at(s, c[0], c[1], d + 1), Blocks.CAULDRON);
        for (int u = 6; u < L - 4; u += 8) for (int v : new int[]{-10, 10}) {   // out of the ladle's way
            for (int y = d + 9; y < d + BEAM_Y; y++) set(level, at(s, u, v, y), Blocks.CHAIN);
            set(level, at(s, u, v, d + 8), Arena.hanging(Blocks.LANTERN));
        }
        for (int v = -3; v <= 3; v++) for (int y = d + 1; y <= d + 6; y++) {
            boolean edge = Math.abs(v) == 3 || y == d + 6;
            set(level, at(s, L - 1, v, y), edge ? Blocks.POLISHED_BLACKSTONE_BRICKS : y <= d + 2 ? Blocks.MAGMA_BLOCK : Blocks.IRON_BARS);
        }
        for (int i = 0; i < 2; i++) valve(level, s, i, false);
        drawLadle(level, s, PIT_U, 0, d + BOTTOM_Y, true);
        for (int u = 2; u < L; u += 6) for (int v : new int[]{-8, 0, 8}) {
            BlockPos p = at(s, u, v, d + 3);
            if (level.getBlockState(p).isAir()) set(level, p, Arena.light(6));
        }
        for (int u = 0; u < L; u++) for (int v = -IN; v <= IN; v++) for (int y = d + 1; y <= d + 3; y++) Arena.fit(level, at(s, u, v, y));
    }

    private static BlockPos lever(Structure s, int i) {
        return at(s, VALVES[i][0], VALVES[i][1], s.deck + 2);
    }

    /** A valve: its lever on an iron plate in the wall, a wheel of bars round it, and fat pipes into the floor. */
    private static void valve(ServerLevel level, Structure s, int i, boolean shut) {
        int d = s.deck, u0 = VALVES[i][0], v0 = VALVES[i][1], side = v0 > 0 ? 1 : -1;
        Direction out = Arena.sideways(-side);
        set(level, lever(s, i), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL)
                .setValue(LeverBlock.FACING, out).setValue(LeverBlock.POWERED, shut));
        for (int du = -1; du <= 1; du++) for (int y = d + 1; y <= d + 3; y++) {
            set(level, at(s, u0 + du, side * WALL, y), du == 0 && y == d + 2 ? Blocks.IRON_BLOCK : Blocks.WAXED_OXIDIZED_CUT_COPPER);
        }
        for (int[] r : new int[][]{{-1, 1}, {1, 1}, {-1, 3}, {1, 3}}) set(level, at(s, u0 + r[0], v0, d + r[1]), Blocks.IRON_BARS);
        for (int y = d + 4; y <= d + 9; y++) for (int du : new int[]{-1, 1}) set(level, at(s, u0 + du, v0, y), Blocks.WAXED_EXPOSED_COPPER);
    }

    /** The ladle's blocks round (lu, lv) with its bottom at y, and the crane above it: drawn, or cleared. */
    private static void drawLadle(ServerLevel level, Structure s, int lu, int lv, int bottom, boolean draw) {
        int d = s.deck;
        BlockState air = Blocks.AIR.defaultBlockState();
        // The beam across the hall, at the ladle's u, and its trolley.
        for (int v = -IN + 1; v <= IN - 1; v++) set(level, at(s, lu, v, d + BEAM_Y), draw ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState() : air);
        for (int dv = -2; dv <= 2; dv++) set(level, at(s, lu, lv + dv, d + BEAM_Y - 1), draw ? Blocks.POLISHED_BLACKSTONE.defaultBlockState() : air);
        // Its two chains, down to the rim.
        for (int y = bottom + 4; y < d + BEAM_Y - 1; y++) for (int dv : new int[]{-2, 2}) {
            set(level, at(s, lu, lv + dv, y), draw ? Blocks.CHAIN.defaultBlockState() : air);
        }
        ladleBody(level, s, lu, lv, bottom, draw);
    }

    private static void ladleBody(ServerLevel level, Structure s, int lu, int lv, int bottom, boolean draw) {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int du = -2; du <= 2; du++) for (int dv = -2; dv <= 2; dv++) {
            boolean corner = Math.abs(du) == 2 && Math.abs(dv) == 2, inner = Math.abs(du) <= 1 && Math.abs(dv) <= 1;
            if (corner) continue;
            for (int k = 0; k <= 3; k++) {
                Block b;
                if (k == 0) b = inner ? Blocks.POLISHED_BLACKSTONE : null;
                else if (!inner) b = k == 2 ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS;
                else b = k == 1 ? Blocks.MAGMA_BLOCK : k == 2 ? Blocks.SHROOMLIGHT : null;   // the molten iron in it, glowing
                if (b == null) continue;
                set(level, at(s, lu + du, lv + dv, bottom + k), draw ? b.defaultBlockState() : air);
            }
        }
    }

    // ---------------------------------------------------------------- the fight

    @Override
    void start(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here, String name) {
        State st = (State) f.st;
        st.nextChannel = level.getGameTime() + 100;
        Notices.all(level, Notices.card(Items.LEVER, ChatFormatting.GOLD, name + " wakes",
                "Close both valves together: the steam cools the floor!",
                name + " wakes in the Crucible. Keep off the channels in the floor when they glow: they fill with molten iron. "
                        + "Right-click the two valve levers on the side walls: when both are shut at once, the steam cools the channels, "
                        + "sends his ladle back over the pit and makes him stagger (hits count for more). "
                        + "If everyone inside goes down, the team falls back and he waits by his furnace, whole again.").logOnly().type(Notices.GUARDIAN));
        for (ServerPlayer p : here) if (!p.isSpectator()) Notices.to(p, Notices.card(Items.LEVER, ChatFormatting.GOLD, "Close both valves",
                "Right-click the valve levers on both side walls!", "").type(Notices.GUARDIAN));
    }

    @Override
    void phaseTwo(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here) {
        State st = (State) f.st;
        // The ladle runs home over the pit (dropping whatever it was pouring), then the chain gives.
        st.ladle = 3;
        st.tu = PIT_U;
        st.tv = 0;
        st.ladleAt = level.getGameTime();
        level.playSound(null, at(s, PIT_U, 0, s.deck + BEAM_Y), SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 3.0F, 0.5F);
        for (ServerPlayer p : here) if (!p.isSpectator()) {
            Game.title(p, Component.empty(), Component.literal("The crane's chain is snapping! Keep back from the pit!").withStyle(ChatFormatting.RED));
        }
    }

    @Override
    void tick(ServerLevel level, GameState gs, Structure s, Fight f, Guardian boss, List<ServerPlayer> here) {
        State st = (State) f.st;
        long gt = level.getGameTime();
        int d = s.deck;
        boolean cool = gt < st.coolUntil;
        NbConfig.Settings set = NbConfig.settings;
        // The valves spring open again in their time.
        for (int i = 0; i < 2; i++) if (st.closed[i] > 0 && gt >= st.closed[i]) {
            st.closed[i] = 0;
            valve(level, s, i, false);
            level.playSound(null, lever(s, i), SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 1.5F, 0.6F);
            for (ServerPlayer p : here) p.displayClientMessage(Component.literal("A valve springs open with a hiss. Shut it again!").withStyle(ChatFormatting.GRAY), true);
        }
        if (gt >= st.sparkleAt) {
            st.sparkleAt = gt + 30;
            for (int i = 0; i < 2; i++) if (st.closed[i] == 0) {
                BlockPos p = lever(s, i);
                level.sendParticles(ParticleTypes.END_ROD, p.getX() + 0.5, p.getY() + 0.6, p.getZ() + 0.5, 2, 0.15, 0.15, 0.15, 0.01);
            }
        }
        if (cool && gt % 4 == 0) {
            // Steam drifting over the cooled floor.
            for (int i = 0; i < 6; i++) {
                Vec3 c = centre(s, 1 + level.random.nextInt(L - 2), level.random.nextInt(2 * IN + 1) - IN, d + 1);
                level.sendParticles(ParticleTypes.CLOUD, c.x, c.y + 0.3, c.z, 1, 0.3, 0.1, 0.3, 0.01);
            }
        }
        channels(level, s, f, st, gt, cool, here);
        ladle(level, s, f, st, gt, boss, here);
        // Molten puddles cool back to floor.
        st.coolAt.entrySet().removeIf(e -> {
            if (gt < e.getValue() && !cool) return false;
            BlockPos p = BlockPos.of(e.getKey());
            BlockState back = st.was.remove(e.getKey());
            if (back != null) set(level, p, back);
            level.sendParticles(ParticleTypes.SMOKE, p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.5, 2, 0.2, 0.1, 0.2, 0.01);
            return true;
        });
        // Anyone standing on molten iron catches fire (the iron's own heat does the rest).
        if (gt % 10 == 0) for (ServerPlayer p : Arena.fighters(s, here)) {
            BlockPos under = BlockPos.containing(p.getX(), d, p.getZ());
            if (p.getY() < d + 1.4 && level.getBlockState(under).is(Blocks.MAGMA_BLOCK)) p.setSecondsOnFire(2);
        }
    }

    /** The channels: one at a time glows, then fills, then cools; more often after the ladle falls; never while the steam holds. */
    private static void channels(ServerLevel level, Structure s, Fight f, State st, long gt, boolean cool, List<ServerPlayer> here) {
        int d = s.deck;
        NbConfig.Settings set = NbConfig.settings;
        for (int i = 0; i < CHANNELS.size(); i++) {
            if (st.phase[i] == 0) continue;
            if (cool) {
                fill(level, s, i, false);
                st.phase[i] = 0;
                continue;
            }
            if (st.phase[i] == 1) {
                if (gt % 3 == 0) for (int[] c : CHANNELS.get(i)) {
                    if (level.random.nextInt(3) != 0) continue;
                    Vec3 p = centre(s, c[0], c[1], d + 1);
                    level.sendParticles(Guardians.warn(), p.x, p.y + 0.1, p.z, 1, 0.3, 0, 0.3, 0);
                    if (level.random.nextInt(4) == 0) level.sendParticles(ParticleTypes.LAVA, p.x, p.y, p.z, 1, 0.2, 0, 0.2, 0);
                }
                if (gt % 15 == 0) {
                    int[] c = CHANNELS.get(i).get(CHANNELS.get(i).size() / 2);
                    level.playSound(null, at(s, c[0], c[1], d + 1), SoundEvents.LAVA_AMBIENT, SoundSource.BLOCKS, 2.5F, 0.8F);
                }
                if (gt >= st.phaseUntil[i]) {
                    st.phase[i] = 2;
                    st.phaseUntil[i] = gt + 80;
                    fill(level, s, i, true);
                    int[] c = CHANNELS.get(i).get(CHANNELS.get(i).size() / 2);
                    level.playSound(null, at(s, c[0], c[1], d + 1), SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 3.0F, 0.6F);
                }
            } else if (gt >= st.phaseUntil[i]) {
                st.phase[i] = 0;
                fill(level, s, i, false);
            } else if (gt % 5 == 0) {
                for (int[] c : CHANNELS.get(i)) if (level.random.nextInt(8) == 0) {
                    Vec3 p = centre(s, c[0], c[1], d + 1);
                    level.sendParticles(ParticleTypes.LAVA, p.x, p.y, p.z, 1, 0.2, 0, 0.2, 0);
                }
            }
        }
        if (cool || gt < st.nextChannel) return;
        st.nextChannel = gt + 20L * (f.phaseTwo ? set.furnaceChannelSecondsPhaseTwo : set.furnaceChannelSeconds);
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < CHANNELS.size(); i++) if (st.phase[i] == 0) free.add(i);
        if (free.isEmpty()) return;
        int i = free.get(level.random.nextInt(free.size()));
        st.phase[i] = 1;
        st.phaseUntil[i] = gt + 50;
        for (ServerPlayer p : here) if (!p.isSpectator()) p.displayClientMessage(Component.literal("A channel glows! Keep off it!").withStyle(ChatFormatting.RED), true);
    }

    private static void fill(ServerLevel level, Structure s, int i, boolean molten) {
        int d = s.deck;
        for (int[] c : CHANNELS.get(i)) {
            BlockPos p = at(s, c[0], c[1], d);
            if (pit(c[0], c[1])) continue;
            set(level, p, molten ? Blocks.MAGMA_BLOCK : Blocks.SMOOTH_BASALT);
            if (!molten) level.sendParticles(ParticleTypes.SMOKE, p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.5, 2, 0.2, 0.1, 0.2, 0.01);
        }
    }

    /** The ladle: running out to pour, pouring, running home; in phase two its shadow, its fall into the pit. */
    private static void ladle(ServerLevel level, Structure s, Fight f, State st, long gt, Guardian boss, List<ServerPlayer> here) {
        int d = s.deck;
        long t = gt - st.ladleAt;
        switch (st.ladle) {
            case 1, 3 -> {
                if (st.ladle == 1) {
                    Vec3 c = centre(s, st.tu, st.tv, d + 1);
                    if (gt % 3 == 0) Guardians.Guardian.ring(level, c, 2.6, st.lu == st.tu && st.lv == st.tv);
                }
                int every = st.ladle == 3 && f.phaseTwo ? 1 : 2;
                if (t % every == 0 && (st.lu != st.tu || st.lv != st.tv)) {
                    drawLadle(level, s, st.lu, st.lv, d + BOTTOM_Y, false);
                    st.lu += Integer.signum(st.tu - st.lu);
                    st.lv += Integer.signum(st.tv - st.lv);
                    drawLadle(level, s, st.lu, st.lv, d + BOTTOM_Y, true);
                    if (t % 8 == 0) level.playSound(null, at(s, st.lu, st.lv, d + BEAM_Y), SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 2.5F, 0.6F);
                }
                if (st.lu == st.tu && st.lv == st.tv) {
                    if (st.ladle == 1) {
                        st.ladle = 2;
                        st.ladleAt = gt + 20;   // a second over the mark before it tips
                    } else if (f.phaseTwo) {
                        st.ladle = 4;
                        st.ladleAt = gt;
                    } else st.ladle = 0;
                }
            }
            case 2 -> {
                Vec3 c = centre(s, st.lu, st.lv, d + 1);
                if (t < 0) {
                    if (gt % 3 == 0) Guardians.Guardian.ring(level, c, 2.6, true);
                    return;
                }
                if (t == 0) {
                    level.playSound(null, BlockPos.containing(c), SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 3.0F, 0.5F);
                    for (ServerPlayer p : Arena.fighters(s, here)) {
                        if (Math.hypot(p.getX() - c.x, p.getZ() - c.z) > 2.6 || p.getY() > d + 4) continue;
                        if (boss != null && p.hurt(boss.damageSources().mobAttack(boss), (float) NbConfig.settings.furnacePourDamage)) p.setSecondsOnFire(4);
                    }
                    puddle(level, s, st, c, 2.3, gt + 200);
                }
                for (int k = 0; k < 3; k++) {
                    level.sendParticles(ParticleTypes.FALLING_LAVA, c.x, d + BOTTOM_Y - 0.2, c.z, 4, 0.3, 0.1, 0.3, 0);
                    level.sendParticles(ParticleTypes.FLAME, c.x, d + 1 + level.random.nextDouble() * (BOTTOM_Y - 1), c.z, 2, 0.25, 0.3, 0.25, 0.01);
                }
                level.sendParticles(ParticleTypes.LAVA, c.x, d + 1.1, c.z, 3, 1.2, 0.1, 1.2, 0);
                if (t >= 40) {
                    st.ladle = 3;
                    st.tu = PIT_U;
                    st.tv = 0;
                    st.ladleAt = gt;
                }
            }
            case 4 -> {
                // Its shadow on the pit; the chain creaking; then it goes.
                Vec3 c = centre(s, PIT_U, 0, d + 1);
                if (gt % 3 == 0) Guardians.Guardian.ring(level, c, PIT_R + 2.5, t > 40);
                if (t % 12 == 0) level.playSound(null, at(s, PIT_U, 0, d + BEAM_Y), SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 3.0F, 0.4F);
                if (t >= 60) {
                    for (int y = d + BOTTOM_Y + 4; y < d + BEAM_Y - 1; y++) for (int dv : new int[]{-2, 2}) set(level, at(s, PIT_U, dv, y), Blocks.AIR);
                    level.playSound(null, at(s, PIT_U, 0, d + BEAM_Y), SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 3.0F, 0.6F);
                    st.ladle = 5;
                    st.ladleY = d + BOTTOM_Y;
                }
            }
            case 5 -> {
                ladleBody(level, s, PIT_U, 0, st.ladleY, false);
                st.ladleY--;
                if (st.ladleY > d) {
                    ladleBody(level, s, PIT_U, 0, st.ladleY, true);
                    return;
                }
                // Into the pit: a great splash and a wave of heat.
                st.ladle = 6;
                Vec3 c = centre(s, PIT_U, 0, d + 1);
                level.playSound(null, BlockPos.containing(c), SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 3.0F, 0.5F);
                level.playSound(null, BlockPos.containing(c), SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 3.0F, 0.4F);
                level.sendParticles(ParticleTypes.LAVA, c.x, c.y, c.z, 80, 3.0, 0.5, 3.0, 0);
                level.sendParticles(ParticleTypes.FLAME, c.x, c.y + 1, c.z, 60, 4.0, 1.0, 4.0, 0.05);
                for (ServerPlayer p : Arena.fighters(s, here)) {
                    Vec3 off = new Vec3(p.getX() - c.x, 0, p.getZ() - c.z);
                    if (off.length() > PIT_R + 2.5) continue;
                    Vec3 out = off.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : off.normalize();
                    if (boss != null) p.hurt(boss.damageSources().mobAttack(boss), (float) NbConfig.settings.furnacePourDamage);
                    p.setSecondsOnFire(3);
                    p.push(out.x * 1.0, 0.4, out.z * 1.0);
                    p.hurtMarked = true;
                }
                for (ServerPlayer p : here) if (!p.isSpectator()) {
                    Game.title(p, Component.empty(), Component.literal("A wave of heat! The channels fill faster, and he glows white-hot!").withStyle(ChatFormatting.GOLD));
                }
            }
            default -> {}
        }
    }

    /** Molten iron spread on the floor round c, for a while (a pour, a gob of slag). */
    private static void puddle(ServerLevel level, Structure s, State st, Vec3 c, double r, long until) {
        int d = s.deck;
        int ri = (int) Math.ceil(r);
        BlockPos mid = BlockPos.containing(c.x, d, c.z);
        for (int dx = -ri; dx <= ri; dx++) for (int dz = -ri; dz <= ri; dz++) {
            if (Math.hypot(dx, dz) > r) continue;
            BlockPos p = mid.offset(dx, 0, dz);
            double[] l = Arena.local(s, p.getX() + 0.5, p.getZ() + 0.5);
            int u = (int) Math.round(l[0]), v = (int) Math.round(l[1]);
            if (u < 0 || u >= L || Math.abs(v) > IN || pit(u, v) || railAt(u, v)) continue;
            if (!level.getBlockState(p.above()).isAir() && !level.getBlockState(p.above()).is(Blocks.FIRE)) continue;
            BlockState now = level.getBlockState(p);
            if (now.is(Blocks.MAGMA_BLOCK)) {
                if (st.coolAt.containsKey(p.asLong())) st.coolAt.put(p.asLong(), Math.max(st.coolAt.get(p.asLong()), until));
                continue;   // a molten channel, or already a puddle
            }
            st.was.put(p.asLong(), now);
            st.coolAt.put(p.asLong(), until);
            set(level, p, Blocks.MAGMA_BLOCK);
        }
    }

    // ---------------------------------------------------------------- what the Furnace Master asks of his hall

    private static State stateOf(Mob boss) {
        Structure s = Arena.structureOf(boss);
        Fight f = s == null || !(Arena.kind(s.arena) instanceof Crucible) ? null : Arena.fightIn(s);
        return f == null ? null : (State) f.st;
    }

    /** Whether his ladle is free to pour: hanging still, not held home by the steam, not fallen. */
    static boolean canPour(Mob boss) {
        State st = stateOf(boss);
        return st != null && st.ladle == 0 && boss.level().getGameTime() >= st.coolUntil;
    }

    /** He kicks the crane: the ladle runs out over this point and pours. */
    static void pour(Mob boss, Vec3 at) {
        State st = stateOf(boss);
        Structure s = Arena.structureOf(boss);
        if (st == null || s == null || st.ladle != 0) return;
        double[] l = Arena.local(s, at.x, at.z);
        st.tu = Math.max(3, Math.min(L - 4, (int) Math.round(l[0])));
        st.tv = Math.max(-IN + 4, Math.min(IN - 4, (int) Math.round(l[1])));
        if (pit(st.tu, st.tv)) return;   // it would pour into the pit: no harm, and no point
        st.ladle = 1;
        st.ladleAt = boss.level().getGameTime();
    }

    /** A gob of his slag lands: a little molten iron where it hit. */
    static void slag(Mob boss, Vec3 at) {
        State st = stateOf(boss);
        Structure s = Arena.structureOf(boss);
        if (st == null || s == null || !(boss.level() instanceof ServerLevel level)) return;
        puddle(level, s, st, at, 1.0, level.getGameTime() + 120);
    }

    /** His helpers: out of the great furnace door behind his place, and the side doors. */
    @Override
    void helpers(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here, int n) {
        for (int i = 0; i < n; i++) {
            int pick = level.random.nextInt(3);
            Vec3 at = pick == 0 ? centre(s, L - 3, 0, s.deck + 1) : centre(s, L - 4, pick == 1 ? -IN + 2 : IN - 2, s.deck + 1);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 1, at.z, 20, 0.4, 0.6, 0.4, 0.02);
            Arena.helper(level, s, at, here);
        }
    }

    /** A valve shut: both shut at once fill the hall with steam. */
    @Override
    boolean use(ServerLevel level, Structure s, Fight f, ServerPlayer p, BlockPos pos) {
        State st = (State) f.st;
        if (st == null) return false;
        int i = -1;
        for (int k = 0; k < 2; k++) if (lever(s, k).equals(pos)) i = k;
        if (i < 0) return level.getBlockState(pos).is(Blocks.LEVER);
        if (st.closed[i] > 0) {
            p.displayClientMessage(Component.literal("This one is shut. Shut the other one too!").withStyle(ChatFormatting.GRAY), true);
            return true;
        }
        long gt = level.getGameTime();
        NbConfig.Settings set = NbConfig.settings;
        st.closed[i] = gt + set.furnaceValveSeconds * 20L;
        valve(level, s, i, true);
        level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 1.0F, 0.6F);
        level.playSound(null, pos, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1.5F, 0.5F);
        List<ServerPlayer> here = Arena.here(level, s);
        if (st.closed[1 - i] == 0) {
            for (ServerPlayer q : here) q.displayClientMessage(Component.literal(p.getGameProfile().getName() + " shut a valve: 1 of 2. Shut the other!").withStyle(ChatFormatting.GOLD), true);
            return true;
        }
        if (gt < st.coolUntil) return true;
        // Both shut: steam bursts out over the floor.
        st.coolUntil = gt + set.furnaceCoolSeconds * 20L;
        level.playSound(null, at(s, L / 2, 0, s.deck + 3), SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 3.0F, 0.5F);
        level.playSound(null, at(s, L / 2, 0, s.deck + 3), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 3.0F, 0.5F);
        for (int k = 0; k < 2; k++) {
            Vec3 c = centre(s, VALVES[k][0], VALVES[k][1], s.deck + 2);
            level.sendParticles(ParticleTypes.CLOUD, c.x, c.y, c.z, 60, 1.5, 1.5, 1.5, 0.08);
        }
        if (st.ladle == 1 || st.ladle == 2) {
            st.ladle = 3;
            st.tu = PIT_U;
            st.tv = 0;
            st.ladleAt = gt;
        }
        if (Arena.bossOf(level, f) instanceof FurnaceMaster fm) fm.steam(set.furnaceSteamSeconds * 20);
        for (ServerPlayer q : here) {
            q.displayClientMessage(Component.literal("Both valves shut! Steam cools the floor and he staggers: hit him now!").withStyle(ChatFormatting.GOLD), true);
        }
        return true;
    }
}
