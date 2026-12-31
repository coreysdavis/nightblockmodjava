package dev.nightblock;

import dev.nightblock.Arena.Fight;
import dev.nightblock.GameState.Structure;
import dev.nightblock.Guardians.Guardian;
import dev.nightblock.Guardians.Sexton;
import dev.nightblock.NbConfig.Settings;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static dev.nightblock.Arena.at;
import static dev.nightblock.Arena.centre;
import static dev.nightblock.Arena.pick;
import static dev.nightblock.Arena.set;

/**
 * The Sunken Nave (0.141.0), the Hollow Chapel's arena: past the porch's mist, a buried cathedral nave, dim and huge.
 * Rows of tall pillars (two broken off), a few pews by the door, open coffins standing in niches along the walls,
 * barred windows high up with the realm's red dusk behind them, a smashed altar on a dais at the far end under a
 * round window, and over the middle of it all a giant bronze bell, hanging on rotten chains. Old graves are set in
 * the floor. The Sexton (Guardians) waits before the altar.
 *
 * The job: four candle stands along the walls. Lighting all four (right-click each) drives back his risen dead: they
 * crumble, he cowers from the light for a few seconds (hits count for more), and he can raise no more until the
 * candles gutter out. At half health he cuts the bell down: its shadow spreads on the floor for three seconds, then
 * it crashes down and stays there as a great piece of cover, the candles go out, and the lamps die, so the nave is
 * dark but for the candles you light again.
 *
 * 0.188.0, finished to the guardians' plan: his guard is a cold light that only the four candles break (the second time
 * each burns for so long only); wax chandeliers over the middle can be shot down on him and leave pools of light; a
 * Snuffer comes for the lit candles; and in the last third his own lantern goes out, and he shows only in candlelight.
 */
final class SunkenNave extends Arena.Kind {
    static final String ID = "sunken_nave";
    static final SunkenNave KIND = new SunkenNave();

    private SunkenNave() {}

    /** The nave's floor runs along u from 0 to L - 1; its walls are at |v| = WALL, the niches go one deeper. Its ceiling's height over the floor. */
    private static final int L = 36, WALL = 10, IN = WALL - 1, CEIL = 17;
    private static final int BELL_U = 18, BELL_BOTTOM = 9, BELL_DROP = 8;
    private static final int HOME_U = L - 9, DAIS_U = L - 6;
    private static final int[] PILLAR_U = {4, 10, 16, 22, 28};
    /** The candle stands, {u, v}, against the walls. */
    private static final int[][] CANDLES = {{9, -IN}, {9, IN}, {27, -IN}, {27, IN}};
    /** The graves in the floor, {u, v} of the head stone (the foot stone is at u + 1). */
    private static final int[][] GRAVES = {{6, -8}, {12, 8}, {12, -8}, {24, 8}, {24, -8}, {30, -8}, {30, 8}, {11, 2}, {25, -2}, {29, 2}};
    private static final int[] NICHE_U = {7, 13, 19, 25, 31};
    /** 0.188.0: the chandeliers, down the middle, clear of the bell; how high over the floor their rings hang; how far wax reaches. */
    private static final int[] CHANDELIER_U = {6, 12, 24, 29};
    private static final int CHANDELIER_Y = 8;
    private static final double WAX_R = 2.7;
    private static final String SNUFFER = "nb_snuffer";

    private static final Block[] FLOOR = {Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES,
            Blocks.DEEPSLATE_BRICKS, Blocks.POLISHED_DEEPSLATE};
    private static final DustParticleOptions SHADOW = new DustParticleOptions(new Vector3f(0.02F, 0.01F, 0.03F), 2.4F);

    /** One fight's state: the candles, the bell and the dark. */
    private static final class State {
        final boolean[] lit = new boolean[4];
        /** While the light holds (all four candles lit), until this tick; 0 for not. */
        long lightUntil;
        long sparkleAt;
        /** The bell: 0 hanging, 1 its shadow spreading, 2 falling, 3 down. */
        int bell;
        long bellAt;
        int bellY;
        // 0.188.0: when each lit candle gutters out; each chandelier (0 full, 1 tearing loose, 2 poured) and when that
        // changes; the pools of burning wax ({u, until}) and the floor under them; the next Snuffer; whether he guarded.
        final long[] burn = new long[4];
        final int[] wax = new int[CHANDELIER_U.length];
        final long[] waxAt = new long[CHANDELIER_U.length];
        final List<long[]> pools = new ArrayList<>();
        final java.util.Map<BlockPos, BlockState> under = new java.util.HashMap<>();
        long nextSnuffer;
        boolean guarded, rites;
    }

    /** Is he in some light: near a burning candle stand or in a pool of burning wax (the last rites)? */
    static boolean inLight(Mob boss) {
        Structure s = Arena.structureOf(boss);
        Fight f = s == null ? null : Arena.fightIn(s);
        if (f == null || !(f.st instanceof State st)) return true;
        double[] l = Arena.local(s, boss.getX(), boss.getZ());
        for (int i = 0; i < 4; i++) if (st.lit[i] && Math.hypot(l[0] - CANDLES[i][0], l[1] - CANDLES[i][1]) <= 7.5) return true;
        for (long[] p : st.pools) if (Math.hypot(l[0] - p[0], l[1]) <= WAX_R + 1.0) return true;
        return false;
    }

    @Override
    String id() {
        return ID;
    }

    @Override
    String title() {
        return "The Sunken Nave";
    }

    @Override
    String subtitle() {
        return "Sexton of the Sunken Nave";
    }

    @Override
    String defaultName() {
        return "The Sexton";
    }

    @Override
    String music() {
        return "guardian_sexton";
    }

    @Override
    EntityType<? extends Guardian> boss() {
        return Guardians.SEXTON.get();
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
        return "waits by his altar";
    }

    @Override
    String guardHint() {
        return "light all four candles";
    }

    @Override
    String hint() {
        return "A stair winds down into the dark. Far below, a great bell sways on its chains...";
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

    // ---------------------------------------------------------------- building

    @Override
    void build(ServerLevel realm, Structure s) {
        Random rng = new Random(s.center.asLong() * 31 + 17);
        int d = s.deck;
        // The shell: floor, walls with niches and windows, the front wall over the porch, the back wall with its round window, the ceiling.
        for (int u = -1; u <= L; u++) for (int v = -WALL - 1; v <= WALL + 1; v++) {
            int av = Math.abs(v);
            set(realm, at(s, u, v, d - 1), pick(Arena.DARK, rng));
            if (u >= 0 && u < L && av <= IN) continue;   // inside: mend's
            boolean front = u == -1, back = u == L;
            for (int y = d; y <= d + CEIL; y++) {
                if (front && av <= Arena.PORCH_HALF && y <= d + 7) continue;   // the porch is there
                BlockPos p = at(s, u, v, y);
                Block b = pick(Arena.DARK, rng);
                if (av == WALL + 1 || back || front) {
                    set(realm, p, b);
                    continue;
                }
                // The side walls (|v| = WALL): a niche between each pair of pillars, a window over it.
                int niche = nicheAt(u);
                if (niche >= 0 && y >= d + 1 && y <= d + 3) continue;   // the niche itself, filled in below
                if (niche >= 0 && y >= d + 10 && y <= d + 13) {
                    set(realm, p, y == d + 10 || y == d + 13 ? Blocks.IRON_BARS : Blocks.RED_STAINED_GLASS_PANE);
                    continue;
                }
                set(realm, p, y == d + 4 && niche >= 0 ? Blocks.CHISELED_DEEPSLATE : b);
            }
        }
        // The niches: an open coffin standing in each, its lid gone, cobwebs and a skull.
        for (int u : NICHE_U) for (int side : new int[]{-1, 1}) {
            for (int y = d + 1; y <= d + 3; y++) {
                set(realm, at(s, u, side * (WALL + 1), y), y == d + 3 ? Blocks.DARK_OAK_SLAB.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP)
                        : Blocks.DARK_OAK_PLANKS.defaultBlockState());
                set(realm, at(s, u, side * WALL, y), Blocks.AIR);
            }
            set(realm, at(s, u, side * (WALL + 1), d + 3), Blocks.DARK_OAK_PLANKS);
            set(realm, at(s, u, side * WALL, d), Blocks.DARK_OAK_PLANKS);
            set(realm, at(s, u, side * WALL, d + 3), Blocks.COBWEB);
            if (rng.nextInt(3) > 0) set(realm, at(s, u, side * WALL, d + 1), Blocks.SKELETON_SKULL.defaultBlockState()
                    .setValue(SkullBlock.ROTATION, rng.nextInt(16)));
        }
        // The round window behind the altar: red glass in an iron frame.
        int cy = d + 11;
        for (int v = -5; v <= 5; v++) for (int y = cy - 5; y <= cy + 5; y++) {
            double r = Math.sqrt(v * v + (y - cy) * (y - cy));
            BlockPos p = at(s, L, v, y);
            if (r <= 2.2) set(realm, p, Blocks.BLACK_STAINED_GLASS_PANE);
            else if (r <= 4.0) set(realm, p, (v == 0 || y == cy || Math.abs(v) == Math.abs(y - cy)) ? Blocks.IRON_BARS : Blocks.RED_STAINED_GLASS_PANE);
            else if (r <= 4.9) set(realm, p, Blocks.POLISHED_DEEPSLATE);
        }
        // The ceiling.
        for (int u = -1; u <= L; u++) for (int v = -WALL; v <= WALL; v++) set(realm, at(s, u, v, d + CEIL), Blocks.DEEPSLATE_TILES);
        mend(realm, s);
        for (int u = -1; u <= L; u++) for (int v = -WALL - 1; v <= WALL + 1; v++) for (int y = d + 1; y <= d + CEIL; y++) {
            if (Math.abs(v) >= WALL || u == L || u == -1) Arena.fit(realm, at(s, u, v, y));
        }
    }

    private static int nicheAt(int u) {
        for (int i = 0; i < NICHE_U.length; i++) if (NICHE_U[i] == u) return i;
        return -1;
    }

    /**
     * Everything inside the walls, always built the same for a structure: so after a fight it puts the bell back up,
     * clears its wreck away and lights the lamps again.
     */
    @Override
    void mend(ServerLevel level, Structure s) {
        Random rng = new Random(s.center.asLong() * 23 + 5);
        int d = s.deck;
        for (int u = 0; u < L; u++) for (int v = -IN; v <= IN; v++) {
            set(level, at(s, u, v, d), Math.abs(v) <= 1 && u < DAIS_U ? (u % 3 == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_TILES) : pick(FLOOR, rng));
            for (int y = d + 1; y < d + CEIL; y++) {
                BlockPos p = at(s, u, v, y);
                if (!level.getBlockState(p).is(Blocks.CHEST)) set(level, p, Blocks.AIR);   // the prize chest stays
            }
        }
        // A worn black funeral runner down the middle to the dais, with holes in it (dark, so the guardian's warnings show on it).
        for (int u = 0; u < DAIS_U; u++) for (int v = -1; v <= 1; v++) {
            if (rng.nextInt(6) == 0) continue;
            set(level, at(s, u, v, d + 1), Math.abs(v) == 1 && rng.nextInt(3) == 0 ? Blocks.GRAY_CARPET : Blocks.BLACK_CARPET);
        }
        // The pillars: two rows of square columns up to the vault, with an arcade between them; two are broken off.
        for (int pu : PILLAR_U) for (int side : new int[]{-1, 1}) {
            boolean broken = (pu == 10 && side < 0) || (pu == 28 && side > 0);
            int top = broken ? d + 7 + rng.nextInt(3) : d + CEIL - 1;
            for (int du = 0; du <= 1; du++) for (int dv = 5; dv <= 6; dv++) for (int y = d + 1; y <= top; y++) {
                Block b = y == d + 1 ? Blocks.POLISHED_BLACKSTONE_BRICKS : y == d + 12 ? Blocks.CHISELED_DEEPSLATE : Blocks.POLISHED_DEEPSLATE;
                if (broken && y == top && rng.nextBoolean()) b = Blocks.COBBLED_DEEPSLATE_SLAB;
                set(level, at(s, pu + du, side * dv, y), b);
            }
            if (broken) {
                // Its fallen top, lying in the aisle.
                for (int k = 0; k < 4; k++) set(level, at(s, pu - 1 + rng.nextInt(4), side * (7 + rng.nextInt(2)), d + 1),
                        rng.nextBoolean() ? Blocks.COBBLED_DEEPSLATE_SLAB : Blocks.POLISHED_DEEPSLATE);
            }
            // Ribs across the vault from each pillar, and the arcade along the rows.
            if (!broken) for (int v = -IN; v <= IN; v++) set(level, at(s, pu, v, d + CEIL - 1), Blocks.POLISHED_DEEPSLATE);
        }
        for (int side : new int[]{-1, 1}) for (int u = PILLAR_U[0]; u <= PILLAR_U[PILLAR_U.length - 1] + 1; u++) for (int dv = 5; dv <= 6; dv++) {
            for (int y = d + 14; y < d + CEIL; y++) {
                BlockPos p = at(s, u, side * dv, y);
                if (level.getBlockState(p).isAir()) set(level, p, y == d + 14 ? Blocks.DEEPSLATE_BRICK_SLAB.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP)
                        : Blocks.DEEPSLATE_BRICKS.defaultBlockState());
            }
        }
        // A few rows of pews by the door, facing the altar, one fallen over.
        for (int u = 2; u <= 6; u += 2) for (int side : new int[]{-1, 1}) for (int v = 2; v <= 4; v++) {
            if (u == 4 && side > 0 && v == 4) continue;
            set(level, at(s, u, side * v, d + 1), Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Arena.along().getOpposite()));
        }
        set(level, at(s, 5, 4, d + 1), Blocks.DARK_OAK_SLAB);
        // The dais and its smashed altar, candles knocked over.
        for (int u = DAIS_U; u < L; u++) for (int v = -6; v <= 6; v++) {
            boolean edge = u == DAIS_U;
            set(level, at(s, u, v, d + 1), edge ? Blocks.POLISHED_DEEPSLATE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Arena.along())
                    : Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        }
        for (int v = -2; v <= 2; v++) {
            set(level, at(s, L - 3, v, d + 2), v == 1 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICKS);
            if (v != 2 && v != 0) set(level, at(s, L - 3, v, d + 3), Blocks.POLISHED_BLACKSTONE_SLAB);
        }
        set(level, at(s, L - 5, 3, d + 2), Blocks.POLISHED_BLACKSTONE_SLAB);
        set(level, at(s, L - 4, -3, d + 2), Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 2));
        set(level, at(s, L - 3, -2, d + 3), Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3));
        // The graves in the floor: a carved head stone and a plain foot stone, some cracked.
        for (int[] g : GRAVES) {
            set(level, at(s, g[0], g[1], d), Blocks.CHISELED_POLISHED_BLACKSTONE);
            set(level, at(s, g[0] + 1, g[1], d), rng.nextInt(3) == 0 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : Blocks.POLISHED_BLACKSTONE);
            set(level, at(s, g[0], g[1], d + 1), Blocks.AIR);
            set(level, at(s, g[0] + 1, g[1], d + 1), Blocks.AIR);
        }
        // The candle stands, unlit.
        for (int[] c : CANDLES) {
            set(level, at(s, c[0], c[1], d + 1), Blocks.POLISHED_BLACKSTONE);
            set(level, at(s, c[0], c[1], d + 2), Blocks.POLISHED_BLACKSTONE_WALL);
            set(level, at(s, c[0], c[1], d + 3), candle(false));
        }
        hangBell(level, s);
        for (int cu : CHANDELIER_U) chandelier(level, s, cu, 3);
        lamps(level, s, true);
        for (int u = 0; u < L; u++) for (int v = -IN; v <= IN; v++) for (int y = d + 1; y <= d + 3; y++) Arena.fit(level, at(s, u, v, y));
    }

    /** One wax chandelier on its chain: an iron-dark cross of timber with candles on its arms (how many on each burn; 0: none). */
    private static void chandelier(ServerLevel level, Structure s, int u, int burning) {
        int y = s.deck + CHANDELIER_Y;
        for (int k = y + 1; k < s.deck + CEIL - 1; k++) set(level, at(s, u, 0, k), Blocks.CHAIN);
        set(level, at(s, u, 0, y), Blocks.STRIPPED_DARK_OAK_WOOD);
        BlockState c = Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, burning == 0 ? 1 : burning).setValue(CandleBlock.LIT, burning > 0);
        for (int[] r : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            set(level, at(s, u + r[0], r[1], y), Blocks.DARK_OAK_PLANKS);
            set(level, at(s, u + 2 * r[0], 2 * r[1], y), Blocks.DARK_OAK_PLANKS);
            // Old wax hangs from the ends of its arms, for as long as there is any.
            set(level, at(s, u + 2 * r[0], 2 * r[1], y - 1), burning == 0 ? Blocks.AIR.defaultBlockState() : Blocks.POINTED_DRIPSTONE.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.PointedDripstoneBlock.TIP_DIRECTION, net.minecraft.core.Direction.DOWN));
            set(level, at(s, u + 2 * r[0], 2 * r[1], y + 1), c);
            set(level, at(s, u + r[0], r[1], y + 1), burning == 0 ? Blocks.AIR.defaultBlockState() : c);
        }
    }

    /** How many candles burn on each arm of the full chandeliers: fewer once the bell is down, only an ember of heat in the last rites. */
    private static int glow(State st) {
        return st.rites || st.bell >= 3 ? 1 : 3;
    }

    private static int chandelierAt(Structure s, BlockPos pos) {
        for (int i = 0; i < CHANDELIER_U.length; i++) for (int y = -1; y <= 1; y++) for (int k = -2; k <= 2; k++) {
            if (pos.equals(at(s, CHANDELIER_U[i] + k, 0, s.deck + CHANDELIER_Y + y)) || pos.equals(at(s, CHANDELIER_U[i], k, s.deck + CHANDELIER_Y + y))) return i;
        }
        return -1;
    }

    private static BlockState candle(boolean lit) {
        return Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 4).setValue(CandleBlock.LIT, lit);
    }

    /** The lamps: soul lanterns on long chains, and a little hidden light, bright enough to fight by; or, after the bell falls, only a glimmer. */
    private static void lamps(ServerLevel level, Structure s, boolean on) {
        int d = s.deck;
        for (int u : new int[]{7, 13, 23, 29}) for (int v : new int[]{-3, 3}) {
            for (int y = d + 10; y < d + CEIL - 1; y++) set(level, at(s, u, v, y), on ? Blocks.CHAIN : Blocks.AIR);
            if (!on && level.getBlockState(at(s, u, v, d + 9)).is(Blocks.SOUL_LANTERN)) {
                Vec3 c = centre(s, u, v, d + 9);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y + 0.4, c.z, 6, 0.15, 0.2, 0.15, 0.01);
            }
            set(level, at(s, u, v, d + 9), on ? Arena.hanging(Blocks.SOUL_LANTERN) : Blocks.AIR.defaultBlockState());
        }
        for (int u = 2; u < L; u += 6) for (int v : new int[]{-8, 0, 8}) {
            BlockPos p = at(s, u, v, d + 3);
            BlockState st = level.getBlockState(p);
            if (st.isAir() || st.is(Blocks.LIGHT)) set(level, p, Arena.light(on ? 10 : 3));
        }
    }

    /** The bell's blocks, bottom up, as {du, dv, dy}, with what each is made of. */
    private static List<int[]> bellShape() {
        List<int[]> out = new ArrayList<>();
        // A flared lip, a narrower waist, round shoulders and a crown on top.
        int[] radius = {3, 2, 2, 2, 2, 1, 0};
        for (int dy = 0; dy < radius.length; dy++) {
            int r = radius[dy];
            for (int du = -r; du <= r; du++) for (int dv = -r; dv <= r; dv++) {
                if (Math.abs(du) + Math.abs(dv) > r + (r >= 1 ? 1 : 0)) continue;
                out.add(new int[]{du, dv, dy});
            }
        }
        return out;
    }

    private static Block bellBlock(int dy, int du, int dv) {
        // Old bronze, dark and streaked green, with a band of verdigris round its waist.
        return switch (dy) {
            case 0 -> Blocks.WAXED_EXPOSED_CUT_COPPER;
            case 2 -> Blocks.WAXED_OXIDIZED_CUT_COPPER;
            case 6 -> Blocks.POLISHED_BLACKSTONE;
            default -> (du * 3 + dv * 5 + dy) % 4 == 0 ? Blocks.WAXED_OXIDIZED_COPPER : Blocks.WAXED_WEATHERED_COPPER;
        };
    }

    private static final List<int[]> BELL = bellShape();

    private static void hangBell(ServerLevel level, Structure s) {
        int d = s.deck;
        placeBell(level, s, d + BELL_BOTTOM);
        // The chains it hangs from: the crown's, and four rotten ones from its shoulders.
        int top = d + BELL_BOTTOM + 6;
        for (int y = top + 1; y < d + CEIL; y++) set(level, at(s, BELL_U, 0, y), Blocks.CHAIN);
        for (int[] r : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) for (int y = top; y < d + CEIL; y++) {
            set(level, at(s, BELL_U + r[0], r[1], y), Blocks.CHAIN);
        }
    }

    private static void placeBell(ServerLevel level, Structure s, int bottom) {
        for (int[] b : BELL) set(level, at(s, BELL_U + b[0], b[1], bottom + b[2]), bellBlock(b[2], b[0], b[1]));
    }

    private static void clearBell(ServerLevel level, Structure s, int bottom) {
        for (int[] b : BELL) set(level, at(s, BELL_U + b[0], b[1], bottom + b[2]), Blocks.AIR);
    }

    // ---------------------------------------------------------------- the fight

    @Override
    void start(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here, String name) {
        State st = (State) f.st;
        st.nextSnuffer = level.getGameTime() + 20L * 10;
        Notices.all(level, Notices.card(Items.CANDLE, ChatFormatting.GOLD, name + " wakes",
                "Light all four candle stands: his dead crumble!",
                name + " wakes in the Sunken Nave. Right-click the four candle stands along the walls: when all four burn, his risen dead crumble, "
                        + "he cowers from the light (hits count for more), and he cannot raise more until they gutter out. "
                        + (Guardian.guards() ? "When he guards, only the four candles break it. Shoot his lantern while he swings it, shoot a chandelier to pour burning wax on him, "
                        + "and stop the Snuffers before they reach a lit candle. In his last third he shows only in candlelight. " : "")
                        + "If everyone inside goes down, the team falls back and he waits by his altar, whole again.").logOnly().type(Notices.GUARDIAN));
        for (ServerPlayer p : here) if (!p.isSpectator()) Notices.to(p, Notices.card(Items.CANDLE, ChatFormatting.GOLD, "Light the four candles",
                "Right-click each candle stand by the walls!", "").type(Notices.GUARDIAN));
    }

    @Override
    void phaseTwo(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here) {
        State st = (State) f.st;
        // He goes back to his altar in a swirl of grave dust, and cuts the bell down from there.
        level.sendParticles(ParticleTypes.LARGE_SMOKE, boss.getX(), boss.getY() + 1.5, boss.getZ(), 30, 0.5, 1.0, 0.5, 0.02);
        Vec3 h = home(s);
        boss.teleportTo(h.x, h.y, h.z);
        boss.setYRot(Arena.yawAlong(s) + 180F);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, h.x, h.y + 1.5, h.z, 30, 0.5, 1.0, 0.5, 0.02);
        st.bell = 1;
        st.bellAt = level.getGameTime();
        level.playSound(null, at(s, BELL_U, 0, s.deck + CEIL - 2), SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 3.0F, 0.5F);
        for (ServerPlayer p : here) if (!p.isSpectator()) {
            Game.title(p, Component.empty(), Component.literal("The bell is falling! Get clear!").withStyle(ChatFormatting.RED));
        }
    }

    /** The last third, the last rites: his lantern goes out, and with it every light but the candles and burning wax. */
    @Override
    void phaseThree(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here) {
        State st = (State) f.st;
        st.rites = true;
        snuff(level, s, st);
        for (int u = 2; u < L; u += 6) for (int v : new int[]{-8, 0, 8}) {
            BlockPos p = at(s, u, v, s.deck + 3);
            if (level.getBlockState(p).is(Blocks.LIGHT)) set(level, p, Arena.light(1));
        }
        level.playSound(null, boss.blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.HOSTILE, 3.0F, 0.5F);
        for (ServerPlayer p : here) if (!p.isSpectator()) {
            Game.title(p, Component.literal("The last rites").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.BOLD),
                    Component.literal("He shows only in candlelight!").withStyle(ChatFormatting.GOLD));
        }
    }

    /** Whoever stands under a chandelier that tears loose: {@link #shot}, a moment's warning, then the wax. */
    private static void wax(ServerLevel level, Structure s, State st, long gt, Guardian boss, List<ServerPlayer> here) {
        Settings set = NbConfig.settings;
        int d = s.deck;
        for (int i = 0; i < CHANDELIER_U.length; i++) {
            Vec3 floor = centre(s, CHANDELIER_U[i], 0, d + 1), up = floor.add(0, CHANDELIER_Y - 1, 0);
            if (st.wax[i] == 1) {
                if (gt % 3 == 0) Guardian.ring(level, floor, WAX_R, gt + 7 >= st.waxAt[i]);
                level.sendParticles(ParticleTypes.FALLING_HONEY, up.x, up.y, up.z, 4, 1.0, 0.0, 1.0, 0);
                if (gt < st.waxAt[i]) continue;
                st.wax[i] = 2;
                st.waxAt[i] = gt + set.sextonWaxRearmSeconds * 20L;
                chandelier(level, s, CHANDELIER_U[i], 0);
                pour(level, s, st, i, gt, boss, here, floor);
            } else if (st.wax[i] == 2) {
                if (gt < st.waxAt[i]) continue;
                st.wax[i] = 0;
                chandelier(level, s, CHANDELIER_U[i], glow(st));
                level.playSound(null, BlockPos.containing(up), SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.5F, 0.7F);
            } else if (gt % 20 == i * 5L) {
                level.sendParticles(ParticleTypes.WAX_ON, up.x, up.y + 0.3, up.z, 3, 1.1, 0.3, 1.1, 0);
                level.sendParticles(ParticleTypes.DRIPPING_HONEY, up.x, up.y - 0.1, up.z, 1, 1.0, 0, 1.0, 0);
            }
        }
        // The pools: they burn (light, and none of his dead can stand in it), then go cold and the floor is as it was.
        for (java.util.Iterator<long[]> it = st.pools.iterator(); it.hasNext(); ) {
            long[] pool = it.next();
            Vec3 c = centre(s, (int) pool[0], 0, d + 1);
            if (gt % 4 == 0) level.sendParticles(ParticleTypes.SMALL_FLAME, c.x, c.y + 0.1, c.z, 5, 1.1, 0.05, 1.1, 0.005);
            if (gt % 10 == 0) for (Mob m : level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(c.add(-WAX_R, -1, -WAX_R), c.add(WAX_R, 2, WAX_R)),
                    m -> m.isAlive() && m.getTags().contains(Arena.HELPER))) crumble(level, m);
            if (gt < pool[1]) continue;
            it.remove();
            for (int[] p : poolShape((int) pool[0])) for (int y = d + 1; y >= d; y--) {
                BlockPos b = at(s, p[0], p[1], y);
                BlockState was = st.under.remove(b);
                if (was != null) set(level, b, was);
            }
            level.playSound(null, BlockPos.containing(c), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.6F);
        }
    }

    private static List<int[]> poolShape(int u0) {
        List<int[]> out = new ArrayList<>();
        for (int du = -2; du <= 2; du++) for (int dv = -2; dv <= 2; dv++) if (du * du + dv * dv <= 5) out.add(new int[]{u0 + du, dv});
        return out;
    }

    private static void pour(ServerLevel level, Structure s, State st, int i, long gt, Guardian boss, List<ServerPlayer> here, Vec3 floor) {
        Settings set = NbConfig.settings;
        int d = s.deck, u0 = CHANDELIER_U[i];
        level.playSound(null, BlockPos.containing(floor), SoundEvents.HONEY_BLOCK_BREAK, SoundSource.BLOCKS, 3.0F, 0.5F);
        level.playSound(null, BlockPos.containing(floor), SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 2.5F, 0.6F);
        for (int y = 1; y < CHANDELIER_Y; y++) level.sendParticles(ParticleTypes.FLAME, floor.x, floor.y + y, floor.z, 10, 0.9, 0.4, 0.9, 0.01);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.HONEYCOMB_BLOCK.defaultBlockState()), floor.x, floor.y + 0.4, floor.z, 70, 1.4, 0.3, 1.4, 0.15);
        level.sendParticles(ParticleTypes.LAVA, floor.x, floor.y + 0.2, floor.z, 14, 1.2, 0.1, 1.2, 0);
        for (int[] p : poolShape(u0)) {
            BlockPos on = at(s, p[0], p[1], d + 1), fl = on.below();
            BlockState above = level.getBlockState(on);
            boolean carpet = above.is(net.minecraft.tags.BlockTags.WOOL_CARPETS);
            if (!above.isAir() && !carpet) continue;
            if (carpet) {
                st.under.putIfAbsent(on, above);
                set(level, on, Blocks.AIR);
            }
            st.under.putIfAbsent(fl, level.getBlockState(fl));
            int du = p[0] - u0;
            set(level, fl, du * du + p[1] * p[1] <= 1 ? Blocks.OCHRE_FROGLIGHT : Blocks.HONEYCOMB_BLOCK);
        }
        st.pools.add(new long[]{u0, gt + set.sextonPoolSeconds * 20L});
        for (ServerPlayer p : Arena.fighters(s, here)) {
            if (Math.hypot(p.getX() - floor.x, p.getZ() - floor.z) > WAX_R) continue;
            p.hurt(level.damageSources().inFire(), (float) set.sextonWaxDamage);
            p.setSecondsOnFire(2);
        }
        if (Math.hypot(boss.getX() - floor.x, boss.getZ() - floor.z) <= WAX_R + 0.9 && boss.propHit(set.sextonWaxShare, set.sextonWaxStagger * 20)) {
            level.sendParticles(ParticleTypes.FLAME, boss.getX(), boss.getY() + 1.8, boss.getZ(), 40, 0.5, 1.0, 0.5, 0.03);
            for (ServerPlayer p : here) p.displayClientMessage(Component.literal("Burning wax came down on him!").withStyle(ChatFormatting.GOLD), true);
        }
    }

    /** A chandelier shot: it creaks, its wax runs, and a moment later it pours. */
    @Override
    void shot(ServerLevel level, Structure s, Fight f, ServerPlayer p, BlockPos pos) {
        if (!(f.st instanceof State st) || !Guardian.guards()) return;
        int i = chandelierAt(s, pos);
        if (i < 0 || st.wax[i] != 0) return;
        st.wax[i] = 1;
        st.waxAt[i] = level.getGameTime() + 14;
        level.playSound(null, pos, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 2.5F, 0.8F);
        level.playSound(null, pos, SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.BLOCKS, 2.5F, 0.5F);
    }

    /**
     * Snuffers: now and then one slips out of a coffin while a candle burns, and goes to put it out, a bell-shaped
     * snuffer in its hand. It fights nobody.
     */
    private static void snuffers(ServerLevel level, Structure s, State st, long gt, Guardian boss, List<ServerPlayer> here) {
        List<Mob> about = level.getEntitiesOfClass(Mob.class, Arena.box(s), m -> m.isAlive() && m.getTags().contains(SNUFFER));
        for (Mob m : about) {
            m.setTarget(null);
            if (gt % 6 == 0) level.sendParticles(ParticleTypes.SMOKE, m.getX(), m.getY() + 1.9, m.getZ(), 2, 0.15, 0.15, 0.15, 0.005);
            int best = -1;
            double near = 1e9;
            for (int i = 0; i < 4; i++) if (st.lit[i]) {
                double q = m.position().distanceTo(centre(s, CANDLES[i][0], CANDLES[i][1], s.deck + 1));
                if (q < near) {
                    near = q;
                    best = i;
                }
            }
            if (best < 0) {
                m.getNavigation().stop();
                m.getPersistentData().putInt("NbSnuff", 0);
                continue;
            }
            Vec3 c = centre(s, CANDLES[best][0], CANDLES[best][1], s.deck + 3);
            if (near < 2.3) {
                // It reaches up with the snuffer: a second and a bit to stop it.
                m.getNavigation().stop();
                m.getLookControl().setLookAt(c.x, c.y + 0.5, c.z);
                int k = m.getPersistentData().getInt("NbSnuff") + 1;
                m.getPersistentData().putInt("NbSnuff", k);
                if (k % 5 == 0) {
                    m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y + 0.6, c.z, 2, 0.1, 0.1, 0.1, 0.005);
                }
                if (k < 30) continue;
                m.getPersistentData().putInt("NbSnuff", 0);
                putOut(level, s, st, best);
                for (ServerPlayer p : here) p.displayClientMessage(Component.literal("A Snuffer put a candle out!").withStyle(ChatFormatting.RED), true);
                continue;
            }
            m.getPersistentData().putInt("NbSnuff", 0);
            if (gt % 10 == 0) {
                Vec3 to = centre(s, CANDLES[best][0], CANDLES[best][1] > 0 ? CANDLES[best][1] - 1 : CANDLES[best][1] + 1, s.deck + 1);
                m.getNavigation().moveTo(to.x, to.y, to.z, 1.0);
            }
        }
        if (gt < st.nextSnuffer || st.lightUntil > 0 || boss.staggerTicks > 0) return;
        boolean any = false;
        for (boolean b : st.lit) any |= b;
        if (!any || about.size() >= (boss.tier >= 2 ? 2 : 1)) return;
        st.nextSnuffer = gt + NbConfig.settings.sextonSnufferSeconds * 20L;
        // Out of a coffin a fair way from every candle that burns.
        List<Vec3> from = new ArrayList<>();
        for (int u : NICHE_U) for (int side : new int[]{-1, 1}) {
            Vec3 at = centre(s, u, side * IN, s.deck + 1);
            boolean far = true;
            for (int i = 0; i < 4; i++) if (st.lit[i] && at.distanceTo(centre(s, CANDLES[i][0], CANDLES[i][1], s.deck + 1)) < 7) far = false;
            if (far && level.getBlockState(BlockPos.containing(at)).isAir()) from.add(at);
        }
        if (from.isEmpty()) return;
        Vec3 at = from.get(level.random.nextInt(from.size()));
        net.minecraft.world.entity.monster.Stray m = EntityType.STRAY.create(level);
        if (m == null) return;
        m.moveTo(at.x, at.y, at.z, 0, 0);
        m.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), net.minecraft.world.entity.MobSpawnType.EVENT, null, null);
        m.goalSelector.removeAllGoals(g -> true);
        m.targetSelector.removeAllGoals(g -> true);
        net.minecraft.world.item.ItemStack hood = new net.minecraft.world.item.ItemStack(Items.LEATHER_HELMET), robe = new net.minecraft.world.item.ItemStack(Items.LEATHER_CHESTPLATE);
        ((net.minecraft.world.item.DyeableLeatherItem) Items.LEATHER_HELMET).setColor(hood, 0x15121A);
        ((net.minecraft.world.item.DyeableLeatherItem) Items.LEATHER_CHESTPLATE).setColor(robe, 0x15121A);
        m.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(Items.BELL));
        m.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, net.minecraft.world.item.ItemStack.EMPTY);
        m.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, hood);
        m.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, robe);
        for (net.minecraft.world.entity.EquipmentSlot e : net.minecraft.world.entity.EquipmentSlot.values()) m.setDropChance(e, 0F);
        m.setCustomName(Component.literal("Snuffer").withStyle(ChatFormatting.AQUA));
        m.setGlowingTag(true);
        m.setPersistenceRequired();
        Structures.sunproof(m);
        m.addTag(Arena.HELPER);
        m.addTag(SNUFFER);
        m.getPersistentData().putString(Structures.OF, s.name);
        m.getPersistentData().putBoolean(Game.WAVE, true);
        m.getPersistentData().putInt(Game.EMERALDS, 3);
        level.addFreshEntity(m);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 1, at.z, 14, 0.3, 0.6, 0.3, 0.01);
        for (ServerPlayer p : here) {
            p.playNotifySound(SoundEvents.CANDLE_EXTINGUISH, SoundSource.HOSTILE, 1.6F, 0.5F);
            p.playNotifySound(SoundEvents.STRAY_AMBIENT, SoundSource.HOSTILE, 1.2F, 0.6F);
            p.displayClientMessage(Component.literal("A Snuffer creeps out to put your candles out: stop it!").withStyle(ChatFormatting.AQUA), true);
        }
    }

    /** One candle out: it guttered, or was snuffed. */
    private static void putOut(ServerLevel level, Structure s, State st, int i) {
        BlockPos p = at(s, CANDLES[i][0], CANDLES[i][1], s.deck + 3);
        st.lit[i] = false;
        st.burn[i] = 0;
        set(level, p, candle(false));
        level.sendParticles(ParticleTypes.SMOKE, p.getX() + 0.5, p.getY() + 0.6, p.getZ() + 0.5, 8, 0.1, 0.15, 0.1, 0.01);
        level.playSound(null, p, SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 2.0F, 0.7F);
    }

    /** 0.188.0, each tick: his guard's cold light, candles guttering, the chandeliers and the Snuffers. */
    private static void later(ServerLevel level, Structure s, State st, long gt, Guardian boss, List<ServerPlayer> here) {
        if (boss.guarded != st.guarded) {
            st.guarded = boss.guarded;
            if (boss.guarded) {
                // The cold light goes out from him over the whole nave, and puts out whatever burns.
                snuff(level, s, st);
                level.sendParticles(ParticleTypes.SNOWFLAKE, boss.getX(), boss.getY() + 1.5, boss.getZ(), 120, 4.0, 1.0, 4.0, 0.08);
                level.playSound(null, boss.blockPosition(), SoundEvents.POWDER_SNOW_BREAK, SoundSource.HOSTILE, 3.0F, 0.5F);
                if (boss.guardBreaks >= 1) for (ServerPlayer p : here) if (!p.isSpectator()) {
                    Game.title(p, Component.empty(), Component.literal("Quick! They gutter out now!").withStyle(ChatFormatting.GOLD));
                }
            }
        }
        if (st.lightUntil <= 0) for (int i = 0; i < 4; i++) if (st.lit[i] && st.burn[i] > 0) {
            long left = st.burn[i] - gt;
            if (left <= 0) putOut(level, s, st, i);
            else if (left < 80 && gt % 8 == 0) {
                Vec3 c = centre(s, CANDLES[i][0], CANDLES[i][1], s.deck + 3);
                level.sendParticles(ParticleTypes.SMOKE, c.x, c.y + 0.6, c.z, 3, 0.1, 0.1, 0.1, 0.01);
                level.playSound(null, BlockPos.containing(c), SoundEvents.CANDLE_AMBIENT, SoundSource.BLOCKS, 2.0F, 0.6F);
            }
        }
        wax(level, s, st, gt, boss, here);
        snuffers(level, s, st, gt, boss, here);
    }

    @Override
    void tick(ServerLevel level, GameState gs, Structure s, Fight f, Guardian boss, List<ServerPlayer> here) {
        State st = (State) f.st;
        long gt = level.getGameTime();
        int d = s.deck;
        bell(level, s, f, st, gt, here);
        if (Guardian.guards()) later(level, s, st, gt, boss, here);
        // The light runs out: the candles gutter, all at once.
        if (st.lightUntil > 0 && gt >= st.lightUntil) {
            snuff(level, s, st);
            for (ServerPlayer p : here) p.displayClientMessage(Component.literal("The candles gutter out. Light them again!").withStyle(ChatFormatting.GRAY), true);
        }
        // Unlit candles twinkle now and then, so nobody forgets them.
        if (gt >= st.sparkleAt) {
            st.sparkleAt = gt + 30;
            for (int i = 0; i < 4; i++) if (!st.lit[i]) {
                Vec3 c = centre(s, CANDLES[i][0], CANDLES[i][1], d + 3);
                level.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 0.6, c.z, 2, 0.15, 0.15, 0.15, 0.01);
            }
        }
        // The light holds: his dead cannot stand in it.
        if (st.lightUntil > 0 && gt % 10 == 0) {
            for (Mob m : level.getEntitiesOfClass(Mob.class, Arena.box(s), m -> m.isAlive() && m.getTags().contains(Arena.HELPER))) crumble(level, m);
        }
    }

    /** The bell coming down: its shadow on the floor, growing darker; then the drop, a block a tick; then the crash, and the dark. */
    private static void bell(ServerLevel level, Structure s, Fight f, State st, long gt, List<ServerPlayer> here) {
        int d = s.deck;
        if (st.bell == 1) {
            long t = gt - st.bellAt;
            if (t % 3 == 0) {
                Vec3 c = centre(s, BELL_U, 0, d + 1);
                Guardians.Guardian.ring(level, c, 3.8, t > 40);
                level.sendParticles(SHADOW, c.x, c.y + 0.1, c.z, 10 + (int) t / 2, 1.6, 0.0, 1.6, 0);
                if (t % 12 == 0) level.playSound(null, at(s, BELL_U, 0, d + CEIL - 2), SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 3.0F, 0.4F);
            }
            if (t >= 60) {
                st.bell = 2;
                st.bellY = d + BELL_BOTTOM;
                for (int y = st.bellY + 6; y < d + CEIL; y++) for (int[] r : new int[][]{{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    BlockPos p = at(s, BELL_U + r[0], r[1], y);
                    if (level.getBlockState(p).is(Blocks.CHAIN)) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CHAIN.defaultBlockState()), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 4, 0.2, 0.2, 0.2, 0);
                    }
                }
                level.playSound(null, at(s, BELL_U, 0, d + CEIL - 2), SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 3.0F, 0.6F);
            }
            return;
        }
        if (st.bell != 2) return;
        clearBell(level, s, st.bellY);
        st.bellY = Math.max(d + 1, st.bellY - 1);
        placeBell(level, s, st.bellY);
        if (st.bellY > d + 1) return;
        // Down. Anyone under it is struck and thrown clear; the dead under it are gone.
        st.bell = 3;
        Vec3 c = centre(s, BELL_U, 0, d + 1);
        level.playSound(null, BlockPos.containing(c), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 4.0F, 0.3F);
        level.playSound(null, BlockPos.containing(c), SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 3.0F, 0.4F);
        level.playSound(null, BlockPos.containing(c), SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 2.0F, 0.5F);
        level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + 0.5, c.z, 6, 2.5, 0.3, 2.5, 0);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE_TILES.defaultBlockState()), c.x, c.y + 0.3, c.z, 80, 3.5, 0.2, 3.5, 0.1);
        for (ServerPlayer p : here) {
            Vec3 off = new Vec3(p.getX() - c.x, 0, p.getZ() - c.z);
            if (off.length() > 4.2 || p.getY() > d + 8 || p.isSpectator()) continue;
            Vec3 out = off.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : off.normalize();
            p.hurt(level.damageSources().fallingBlock(null), (float) NbConfig.settings.sextonBellDamage);
            Vec3 to = c.add(out.scale(5.0));
            p.teleportTo(to.x, d + 1, to.z);
            p.setDeltaMovement(out.x * 0.4, 0.3, out.z * 0.4);
            p.hurtMarked = true;
        }
        for (Mob m : level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(c.add(-4, -1, -4), c.add(4, 8, 4)),
                m -> m.getTags().contains(Arena.HELPER))) crumble(level, m);
        // The lamps go out, and the candles with them.
        lamps(level, s, false);
        for (int i = 0; i < CHANDELIER_U.length; i++) if (st.wax[i] == 0) chandelier(level, s, CHANDELIER_U[i], glow(st));
        snuff(level, s, st);
        level.playSound(null, BlockPos.containing(c), SoundEvents.SOUL_ESCAPE, SoundSource.AMBIENT, 3.0F, 0.5F);
        for (ServerPlayer p : here) if (!p.isSpectator()) {
            Game.title(p, Component.empty(), Component.literal("Dark! Light the candles again!").withStyle(ChatFormatting.GOLD));
        }
    }

    private static void snuff(ServerLevel level, Structure s, State st) {
        st.lightUntil = 0;
        for (int i = 0; i < 4; i++) {
            BlockPos p = at(s, CANDLES[i][0], CANDLES[i][1], s.deck + 3);
            if (st.lit[i]) level.sendParticles(ParticleTypes.SMOKE, p.getX() + 0.5, p.getY() + 0.6, p.getZ() + 0.5, 6, 0.1, 0.1, 0.1, 0.01);
            st.lit[i] = false;
            st.burn[i] = 0;
            set(level, p, candle(false));
        }
        level.playSound(null, at(s, L / 2, 0, s.deck + 2), SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 2.0F, 0.6F);
    }

    private static void crumble(ServerLevel level, Mob m) {
        level.sendParticles(ParticleTypes.SOUL, m.getX(), m.getY() + 1, m.getZ(), 8, 0.3, 0.6, 0.3, 0.02);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()), m.getX(), m.getY() + 1, m.getZ(), 16, 0.3, 0.6, 0.3, 0.1);
        level.playSound(null, m.blockPosition(), SoundEvents.SKELETON_DEATH, SoundSource.HOSTILE, 1.0F, 0.7F);
        m.discard();
    }

    /** His helpers: the dead he raises from the graves in the floor, if the candles' light does not hold them down. */
    @Override
    void helpers(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here, int n) {
        State st = (State) f.st;
        if (st.lightUntil > 0) return;
        List<int[]> graves = new ArrayList<>(List.of(GRAVES));
        java.util.Collections.shuffle(graves, new Random(level.getGameTime()));
        List<Vec3> at = new ArrayList<>();
        for (int[] g : graves) {
            if (at.size() >= n) break;
            if (st.bell == 3 && Math.abs(g[0] - BELL_U) <= 4 && Math.abs(g[1]) <= 4) continue;   // under the bell now
            at.add(centre(s, g[0], g[1], s.deck + 1).add(Arena.along().getStepX() * 0.5, 0, Arena.along().getStepZ() * 0.5));
        }
        if (boss instanceof Sexton sx) sx.raise(at);
        else Arena.risen(boss, at);
    }

    /** A candle stand lit: when all four burn, the light drives his dead back. */
    @Override
    boolean use(ServerLevel level, Structure s, Fight f, ServerPlayer p, BlockPos pos) {
        State st = (State) f.st;
        if (st == null) return false;
        int i = -1;
        for (int k = 0; k < 4; k++) if (at(s, CANDLES[k][0], CANDLES[k][1], s.deck + 3).equals(pos)) i = k;
        if (i < 0) return level.getBlockState(pos).getBlock() instanceof CandleBlock;   // the altar's own: nothing, and no lighting or snuffing them
        if (st.lit[i]) {
            p.displayClientMessage(Component.literal("This one is burning. Light the others!").withStyle(ChatFormatting.GRAY), true);
            return true;
        }
        st.lit[i] = true;
        // Once his guard has been broken, a candle burns only so long before it gutters: all four within that.
        boolean gutters = Guardian.guards() && Arena.bossOf(level, f) instanceof Sexton b && b.guardBreaks >= 1;
        st.burn[i] = gutters ? level.getGameTime() + NbConfig.settings.sextonGutterSeconds * 20L : 0;
        set(level, pos, candle(true));
        level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 6, 0.15, 0.1, 0.15, 0.01);
        int n = 0;
        for (boolean b : st.lit) if (b) n++;
        List<ServerPlayer> here = Arena.here(level, s);
        if (n < 4) {
            for (ServerPlayer q : here) q.displayClientMessage(Component.literal(p.getGameProfile().getName() + " lit a candle: " + n + " of 4." + (gutters ? " Quickly!" : "")).withStyle(ChatFormatting.GOLD), true);
            return true;
        }
        // All four: the light holds for a while.
        st.lightUntil = level.getGameTime() + NbConfig.settings.sextonCandleSeconds * 20L;
        level.playSound(null, at(s, L / 2, 0, s.deck + 2), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 3.0F, 0.7F);
        for (int k = 0; k < 4; k++) {
            Vec3 c = centre(s, CANDLES[k][0], CANDLES[k][1], s.deck + 3);
            level.sendParticles(ParticleTypes.FLAME, c.x, c.y + 0.6, c.z, 20, 0.3, 0.4, 0.3, 0.03);
        }
        for (Mob m : level.getEntitiesOfClass(Mob.class, Arena.box(s), m -> m.isAlive() && m.getTags().contains(Arena.HELPER))) crumble(level, m);
        if (Arena.bossOf(level, f) instanceof Sexton sx) sx.cower(NbConfig.settings.sextonCowerSeconds * 20);
        for (ServerPlayer q : here) {
            q.displayClientMessage(Component.literal("All four candles burn! His dead crumble and he cowers: hit him now!").withStyle(ChatFormatting.GOLD), true);
        }
        return true;
    }

}
