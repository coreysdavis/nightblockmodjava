package dev.nightblock;

import dev.nightblock.NbConfig.Loot;
import dev.nightblock.NbConfig.StructureDef;
import dev.nightblock.NbConfig.ZoneDef;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The grounds of a structure: one or two further cells beside it, joined to it by a neck of land, so that the place
 * takes two or three cells in a row or round a corner. What is on them goes with the building: a graveyard with a
 * crypt behind a chapel, a walled bailey behind a keep, a walled garden behind a glasshouse, a slag yard behind a
 * foundry; a second cell is wild ground with ruins. In zones whose roads climb, the ground is hilly.
 *
 * Coordinates are (a, b, h) as in Structures: a towards the cell it hangs off, b to the right, h up.
 */
final class Grounds {
    private static final int HALF = 8, NONE = -99;
    private static final Block[] FLOWERS = {Blocks.POPPY, Blocks.DANDELION, Blocks.ALLIUM, Blocks.AZURE_BLUET, Blocks.OXEYE_DAISY,
            Blocks.CORNFLOWER, Blocks.LILY_OF_THE_VALLEY, Blocks.PINK_TULIP, Blocks.WHITE_TULIP, Blocks.ORANGE_TULIP};
    private static final Block[] SLAG = {Blocks.BASALT, Blocks.BLACKSTONE, Blocks.TUFF, Blocks.SMOOTH_BASALT, Blocks.BLACKSTONE, Blocks.BASALT};
    private static final Block[] SOIL = {Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.ROOTED_DIRT, Blocks.SOUL_SOIL, Blocks.COARSE_DIRT};

    private final ServerLevel level;
    private final BlockPos c;
    private final int side;
    private final Random rng;
    private final Block[] paving, verge, rock, clutter, wall;
    /** The zone's big props (zones.json "landmarks", 0.71.0). */
    private final List<String> landmarks;
    private final Block post, lamp;
    private final int[][] top = new int[2 * HALF + 1][2 * HALF + 1];
    private final boolean[][] used = new boolean[2 * HALF + 1][2 * HALF + 1];
    private final List<int[]> flats = new ArrayList<>();

    private Grounds(ServerLevel level, BlockPos c, int side, String zone, Random rng) {
        this.level = level;
        this.c = c;
        this.side = side;
        this.rng = rng;
        ZoneDef z = NbConfig.zone(zone);
        paving = Structures.blocks(z == null ? null : z.paving, new Block[]{Blocks.STONE_BRICKS});
        verge = Structures.blocks(z == null ? null : z.verge, new Block[]{Blocks.GRASS_BLOCK});
        rock = Structures.blocks(z == null ? null : z.rock, new Block[]{Blocks.STONE});
        clutter = Props.small(Structures.blocks(z == null ? null : z.clutter, new Block[0]));
        landmarks = Props.landmarks(z);
        wall = paving;
        post = z == null ? Blocks.MOSSY_COBBLESTONE_WALL : IslandDecor.block(z.post, Blocks.MOSSY_COBBLESTONE_WALL);
        lamp = z == null ? Blocks.LANTERN : IslandDecor.block(z.lamp, Blocks.LANTERN);
    }

    /** True when the space a cell of grounds needs is all but empty. */
    static boolean clear(ServerLevel level, BlockPos c) {
        int solid = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = -HALF; x <= HALF; x++) for (int z = -HALF; z <= HALF; z++) for (int y = -5; y <= 10; y++) {
            m.set(c.getX() + x, c.getY() + y, c.getZ() + z);
            if (!level.getBlockState(m).isAir() && ++solid > 12) return false;
        }
        return true;
    }

    /**
     * Builds one cell of grounds with its middle at c. side: the side on which the cell it hangs off lies. index: 0
     * for the first cell (what goes with the building), 1 for a second (wild ground).
     */
    static void build(ServerLevel level, StructureDef sd, String zone, BlockPos c, int side, String name, int index, Random rng) {
        Grounds g = new Grounds(level, c, side, zone, rng);
        ZoneDef z = NbConfig.zone(zone);
        int relief = z == null ? 0 : Mth.clamp(z.relief, 0, 4);
        String kind = "The Ossuary Court".equals(name) ? "crypt" : index > 0 ? "wild" : Structures.kind(sd);
        switch (kind) {
            case "chapel" -> g.graveyard(relief, sd.groundsLoot);
            case "glasshouse" -> g.garden(relief, sd.groundsLoot);
            case "foundry" -> g.slagYard(sd.groundsLoot);
            case "crypt" -> g.ossuaryCourt(sd.groundsLoot);
            case "wild" -> g.wild(relief, sd.groundsLoot);
            default -> g.bailey(sd.groundsLoot);
        }
        g.neck();
        if (name != null && !name.isBlank()) Structures.label(level, Structures.at(c, side, 0, 0, 8), name, ChatFormatting.GOLD, false, Structures.LABEL_TAG);
    }

    // ---------------------------------------------------------------- the ground

    private Block pick(Block[] from) {
        return from[rng.nextInt(from.length)];
    }

    private boolean in(int a, int b) {
        return Math.abs(a) <= HALF && Math.abs(b) <= HALF;
    }

    private int top(int a, int b) {
        return in(a, b) ? top[a + HALF][b + HALF] : NONE;
    }

    private BlockPos at(int a, int b, int h) {
        return Structures.at(c, side, a, b, h);
    }

    private void set(int a, int b, int h, BlockState st) {
        level.setBlock(at(a, b, h), st, 2);
    }

    private void set(int a, int b, int h, Block blk) {
        set(a, b, h, blk.defaultBlockState());
    }

    /** k blocks above the ground there (1: standing on it). Nothing where there is no ground. */
    private void on(int a, int b, int k, BlockState st) {
        int t = top(a, b);
        if (t == NONE) return;
        set(a, b, t + k, st);
        used[a + HALF][b + HALF] = true;
    }

    private void on(int a, int b, int k, Block blk) {
        on(a, b, k, blk.defaultBlockState());
    }

    /** The ground's top block there. */
    private void floor(int a, int b, Block blk) {
        int t = top(a, b);
        if (t != NONE) set(a, b, t, blk);
    }

    private void flat(int a0, int a1, int b0, int b1) {
        flats.add(new int[]{a0, a1, b0, b1});
    }

    /**
     * An eight-sided plate with a ragged rim. With relief, a few hills on it - but level (height 0) on the flats, and
     * climbing no faster than a block a block away from them.
     */
    private void ground(int relief, int hills) {
        flat(5, HALF, -3, 3); // where the neck comes in
        double[][] bumps = new double[relief <= 0 ? 0 : hills][];
        for (int i = 0; i < bumps.length; i++) {
            bumps[i] = new double[]{rng.nextInt(13) - 6, rng.nextInt(13) - 6, 1 + rng.nextInt(Math.min(4, relief + 1)), 2.0 + rng.nextDouble() * 2.5};
        }
        for (int a = -HALF; a <= HALF; a++) for (int b = -HALF; b <= HALF; b++) {
            int sum = Math.abs(a) + Math.abs(b);
            boolean rim = Math.abs(a) == HALF || Math.abs(b) == HALF || sum == 13, door = a >= 7 && Math.abs(b) <= 3;
            if (sum > 13 || (rim && !door && rng.nextInt(4) == 0)) {
                top[a + HALF][b + HALF] = NONE;
                continue;
            }
            double v = 0;
            for (double[] u : bumps) {
                double d2 = (a - u[0]) * (a - u[0]) + (b - u[1]) * (b - u[1]);
                v += u[2] * Math.exp(-d2 / (u[3] * u[3]));
            }
            int h = Math.min(4, (int) Math.round(v));
            for (int[] f : flats) h = Math.min(h, Math.max(0, Math.max(Math.max(f[0] - a, a - f[1]), Math.max(f[2] - b, b - f[3]))));
            top[a + HALF][b + HALF] = h;
            int depth = rim ? 2 + rng.nextInt(2) : 3 + rng.nextInt(3);
            for (int y = h; y > -depth; y--) {
                Block blk = y == h ? (rng.nextInt(3) == 0 ? pick(paving) : pick(verge)) : y == h - 1 && rng.nextInt(3) == 0 ? Blocks.DIRT : pick(rock);
                set(a, b, y, blk);
            }
            if (rng.nextInt(10) == 0) set(a, b, -depth, Blocks.HANGING_ROOTS);
        }
    }

    /** The neck of land to the cell this one hangs off: from this plate's rim to that one's. Only into empty space. */
    private void neck() {
        for (int a = HALF + 1; a <= Grid.cell() - HALF - 1; a++) for (int b = -3; b <= 3; b++) {
            if (Math.abs(b) == 3 && rng.nextInt(5) < 2) continue;
            int depth = Math.abs(b) >= 2 ? 1 + rng.nextInt(2) : 2 + rng.nextInt(2);
            for (int y = 0; y > -depth; y--) {
                BlockPos p = at(a, b, y);
                if (!level.getBlockState(p).isAir()) continue;
                Block blk = y == 0 ? (Math.abs(b) <= 1 || rng.nextInt(3) == 0 ? pick(paving) : pick(verge)) : pick(rock);
                level.setBlock(p, blk.defaultBlockState(), 2);
            }
        }
        // A way through whatever stands on the rim of the place it joins (a curtain wall, a hedge, a fence).
        for (int a = Grid.cell() - HALF - 1; a <= Grid.cell() - HALF + 1; a++) for (int b = -1; b <= 1; b++) for (int h = 1; h <= 4; h++) {
            BlockPos p = at(a, b, h);
            if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        }
        for (int b = -3; b <= 3; b += 6) {
            if (top(HALF - 1, b) != 0 || !level.getBlockState(at(HALF - 1, b, 1)).isAir()) continue;
            set(HALF - 1, b, 1, post);
            set(HALF - 1, b, 2, post);
            set(HALF - 1, b, 3, lamp);
        }
    }

    /** A free spot on the ground, away from the flats; null when none turns up. */
    private int[] spot(int reach) {
        for (int tries = 0; tries < 40; tries++) {
            int a = rng.nextInt(2 * reach + 1) - reach, b = rng.nextInt(2 * reach + 1) - reach;
            if (top(a, b) == NONE || used[a + HALF][b + HALF]) continue;
            boolean onFlat = false;
            for (int[] f : flats) onFlat |= a >= f[0] && a <= f[1] && b >= f[2] && b <= f[3];
            if (!onFlat) return new int[]{a, b};
        }
        return null;
    }

    private void chest(int a, int b, List<Loot> loot) {
        int t = top(a, b);
        if (t == NONE) return;
        List<Loot> what = loot;
        if (what == null || what.isEmpty()) {
            Loot l = new Loot();
            l.item = "minecraft:emerald";
            l.min = 4;
            l.max = 8;
            what = List.of(l);
        }
        Structures.chest(level, at(a, b, t + 1), what);
        used[a + HALF][b + HALF] = true;
    }

    /** A few columns of bare rock, each a different height, some with a thin point: broken teeth. */
    private void crag(int a, int b) {
        int n = 2 + rng.nextInt(3);
        for (int j = 0; j < n; j++) {
            if (in(a, b) && !used[a + HALF][b + HALF]) {
                int t = top(a, b), from = t == NONE ? -4 - rng.nextInt(3) : t + 1, to = Math.max(t, 0) + (j == 0 ? 5 : 2) + rng.nextInt(4);
                for (int y = from; y <= to; y++) set(a, b, y, pick(rock));
                if (rng.nextBoolean()) set(a, b, to + 1, post);
                used[a + HALF][b + HALF] = true;
            }
            int d = rng.nextInt(4);
            a += Grid.DX[d];
            b += Grid.DZ[d];
        }
    }

    private void crags(int n) {
        for (int i = 0; i < n; i++) {
            // On the rim, away from where the neck comes in.
            int a = rng.nextInt(13) - 7, b = rng.nextBoolean() ? -7 + rng.nextInt(2) : 6 + rng.nextInt(2);
            if (rng.nextInt(3) == 0) {
                b = rng.nextInt(13) - 6;
                a = -7 + rng.nextInt(2);
            }
            crag(a, b);
        }
    }

    /** A bare trunk with a broken branch or two. */
    private void deadTree(int a, int b) {
        int t = top(a, b);
        if (t == NONE) return;
        int height = 3 + rng.nextInt(3);
        for (int y = 1; y <= height; y++) set(a, b, t + y, Blocks.DARK_OAK_LOG);
        used[a + HALF][b + HALF] = true;
        for (int k = 0; k < 2; k++) {
            int d = rng.nextInt(4), y = t + height - k - rng.nextInt(2);
            BlockPos p = at(a, b, y).offset(Grid.DX[d], 0, Grid.DZ[d]);
            if (!level.getBlockState(p).isAir()) continue;
            level.setBlock(p, Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, d % 2 == 0 ? Direction.Axis.Z : Direction.Axis.X), 2);
            if (rng.nextBoolean() && level.getBlockState(p.above()).isAir()) level.setBlock(p.above(), Blocks.DARK_OAK_FENCE.defaultBlockState(), 2);
        }
    }

    private static final String[] GRAVES = {"headstone_round", "headstone_round", "headstone_leaning", "headstone_cross", "headstone_broken"};
    private static final Direction[] DIR = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    /** A grave's stone: a prop with its face towards the way in, or now and then a plain wall block. */
    private BlockState headstone() {
        if (rng.nextInt(5) != 0) {
            BlockState st = Props.state(GRAVES[rng.nextInt(GRAVES.length)], DIR[side]);
            if (st != null) return st;
        }
        List<Block> stones = new ArrayList<>(List.of(Blocks.MOSSY_COBBLESTONE_WALL, Blocks.COBBLED_DEEPSLATE_WALL));
        for (Block b : clutter) if (b instanceof WallBlock) stones.add(b);
        if (post instanceof WallBlock) stones.add(post);
        return stones.get(rng.nextInt(stones.size())).defaultBlockState();
    }

    /** A prop on the ground there, facing the way in (turned: 0 as is, 1 a quarter turn clockwise, ...). */
    private void prop(String name, int a, int b, int k, int turned) {
        if (Props.big(name)) {
            int t = top(a, b);
            if (t != NONE && Props.placeBig(level, at(a, b, t + k), name, DIR[(side + turned) & 3])) {
                for (int x = a - 2; x <= a + 2; x++) for (int y = b - 2; y <= b + 2; y++) {
                    if (Math.abs(x) <= HALF && Math.abs(y) <= HALF) used[x + HALF][y + HALF] = true;
                }
            }
            return;
        }
        BlockState st = Props.state(name, DIR[(side + turned) & 3]);
        if (st != null) on(a, b, k, st);
    }

    /**
     * Up to n of the zone's big props (0.71.0), on open ground within reach of the middle, kept off the middle itself.
     * Where one does not fit (uneven ground, something in the way) it is left out.
     */
    private void landmarks(int n, int reach) {
        if (landmarks.isEmpty()) return;
        for (int tries = 0, placed = 0; tries < 16 && placed < n; tries++) {
            int[] s = spot(reach);
            if (s == null || Math.abs(s[0]) < 3 && Math.abs(s[1]) < 3) continue;
            int t = top(s[0], s[1]);
            if (!Props.placeBig(level, at(s[0], s[1], t + 1), landmarks.get(rng.nextInt(landmarks.size())), DIR[(side + rng.nextInt(4)) & 3])) continue;
            placed++;
            for (int a = s[0] - 2; a <= s[0] + 2; a++) for (int b = s[1] - 2; b <= s[1] + 2; b++) {
                if (Math.abs(a) <= HALF && Math.abs(b) <= HALF) used[a + HALF][b + HALF] = true;
            }
        }
    }

    /** A wall, a hedge or a fence along the rim, broken here and there, with a gap where the neck comes in. */
    private void rim(Block[] of, int height, double whole, boolean crenels) {
        for (int a = -HALF; a <= HALF; a++) for (int b = -HALF; b <= HALF; b++) {
            int sum = Math.abs(a) + Math.abs(b);
            if (!(Math.abs(a) == HALF || Math.abs(b) == HALF || sum == 13) || top(a, b) == NONE) continue;
            if ((a >= 7 && Math.abs(b) <= 3) || rng.nextDouble() >= whole) continue;
            int hh = height + (crenels && ((a + b) & 1) == 0 ? 1 : 0) - (rng.nextInt(6) == 0 ? 1 : 0);
            for (int k = 1; k <= hh; k++) {
                BlockState st = pick(of).defaultBlockState();
                if (st.hasProperty(LeavesBlock.PERSISTENT)) st = st.setValue(LeavesBlock.PERSISTENT, true);
                level.setBlock(at(a, b, top(a, b) + k), st, 3);
            }
            used[a + HALF][b + HALF] = true;
        }
    }

    // ---------------------------------------------------------------- what is on it

    /** Behind a chapel: rows of graves either side of a path to a crypt, dead trees, crags on the rim. */
    private void graveyard(int relief, List<Loot> loot) {
        flat(-2, HALF, -1, 1);
        flat(-8, -3, -3, 3);
        ground(relief, 4);
        for (int a = -2; a <= HALF; a++) for (int b = -1; b <= 1; b++) {
            if (rng.nextInt(6) != 0) floor(a, b, pick(paving));
            if (in(a, b)) used[a + HALF][b + HALF] = true;
        }
        // The crypt: five by five, a door towards the path, a stepped roof.
        for (int a = -7; a <= -3; a++) for (int b = -2; b <= 2; b++) {
            boolean shell = a == -7 || a == -3 || Math.abs(b) == 2;
            set(a, b, 0, Blocks.DEEPSLATE_TILES);
            for (int h = 1; h <= 3; h++) {
                boolean door = a == -3 && b == 0 && h <= 2, window = a == -5 && Math.abs(b) == 2 && h == 2;
                set(a, b, h, door || !shell ? Blocks.AIR.defaultBlockState() : window ? Blocks.IRON_BARS.defaultBlockState() : pick(wall).defaultBlockState());
            }
            set(a, b, 4, Blocks.DEEPSLATE_TILES);
            if (a > -7 && a < -3 && Math.abs(b) < 2) set(a, b, 5, Blocks.DEEPSLATE_TILE_SLAB);
            used[a + HALF][b + HALF] = true;
        }
        set(-5, 0, 3, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        set(-6, -1, 3, Blocks.COBWEB);
        set(-4, 1, 3, Blocks.COBWEB);
        // The tomb in the crypt (0.71.0: two blocks long), lying whichever way it fits.
        boolean tomb = false;
        for (int k = 0; k < 4 && !tomb; k++) tomb = Props.placeBig(level, at(-5, 1, 1), "sarcophagus", DIR[(side + k) & 3]);
        if (!tomb) set(-6, 1, 1, Blocks.SKELETON_SKULL.defaultBlockState());
        BlockState bones = Props.state("skull_pile", DIR[side]);
        if (bones != null) set(-4, -1, 1, bones);
        chest(-6, 0, loot);
        // On the roof, either side of the door: gargoyles. Before the door: the mourner, and candles at her feet.
        for (int b = -2; b <= 2; b += 4) {
            BlockState g = Props.state("gargoyle", DIR[side]);
            if (g != null) set(-3, b, 5, g);
        }
        prop("mourner_statue", 1, -4, 1, 1);     // 0.71.0: two blocks square and four tall, so beside the path now
        prop("votive_candles", 1, 1, 1, 0);
        prop("grave_lantern", 4, -1, 1, 1);
        prop("grave_lantern", 4, 1, 1, 3);
        for (int b = -2; b <= 2; b += 4) {
            on(-2, b, 1, post);
            on(-2, b, 2, post);
            on(-2, b, 3, lamp);
        }
        // Graves: a stone, and turned earth in front of it.
        for (int a = -6; a <= 6; a += 3) for (int b = -7; b <= 7; b += 2) {
            if (Math.abs(b) <= 2 || (a <= -2 && Math.abs(b) <= 3) || top(a, b) == NONE || used[a + HALF][b + HALF] || rng.nextInt(5) == 0) continue;
            on(a, b, 1, headstone());
            if (top(a + 1, b) == top(a, b) && !used[a + 1 + HALF][b + HALF]) floor(a + 1, b, pick(SOIL));
        }
        landmarks(1, 6);
        for (int i = 0; i < 3; i++) {
            int[] s = spot(6);
            if (s != null) deadTree(s[0], s[1]);
        }
        crags(4);
        for (String name : new String[]{"coffin", "ribcage", "grasping_hand", "grasping_hand", "briar", "briar", "raven_post", "urn"}) {
            int[] s = spot(7);
            if (s != null) prop(name, s[0], s[1], 1, rng.nextInt(4));
        }
        rim(new Block[]{Blocks.IRON_BARS}, 1, 0.55, false);
    }

    /**
     * Behind a crypt (0.172.0): a paved court of the dead. Grey tiles in a terracotta border, a balustrade round it,
     * a tomb with a stone knight on it, grates in the floor with something pale far below, and candles everywhere.
     */
    private void ossuaryCourt(List<Loot> loot) {
        flat(-HALF, HALF, -HALF, HALF);
        ground(0, 0);
        for (int a = -7; a <= 7; a++) for (int b = -7; b <= 7; b++) {
            if (top(a, b) == NONE) continue;
            boolean border = Math.abs(a) == 7 || Math.abs(b) == 7 || a == 0 || b == 0;
            floor(a, b, border ? (rng.nextInt(5) == 0 ? Blocks.TERRACOTTA : Blocks.BRICKS)
                    : ((a + b) & 1) == 0 ? Blocks.POLISHED_ANDESITE : rng.nextInt(6) == 0 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS);
        }
        // Grates over the pits, two to a side of the middle walk.
        for (int[] g : new int[][]{{-4, -4}, {4, 4}, {-4, 4}}) {
            if (top(g[0], g[1]) == NONE) continue;
            set(g[0], g[1], 0, Blocks.SOUL_SAND);
            prop("floor_grate", g[0], g[1], 1, 0);
        }
        // The knight on his tomb, along one side; candles at the corners of the court.
        for (int tries = 0; tries < 4; tries++) {
            if (Props.placeBig(level, at(-5, 1, 1), "knight_effigy", DIR[(side + tries) & 3])) {
                used[-5 + HALF][1 + HALF] = true;
                used[-5 + HALF][2 + HALF] = true;
                break;
            }
        }
        for (int[] c : new int[][]{{-6, -6}, {6, -6}, {6, 6}, {-6, 6}}) if (top(c[0], c[1]) != NONE) prop("candle_stand", c[0], c[1], 1, 0);
        for (String name : Props.CRYPT) {
            if (name.equals("floor_grate") || name.equals("candle_stand") || rng.nextInt(3) == 0) continue;
            int[] s = spot(6);
            if (s != null) prop(name, s[0], s[1], 1, rng.nextInt(4));
        }
        for (int tries = 0; tries < 10; tries++) {
            int[] s = spot(6);
            if (s == null || Math.abs(s[0]) < 3 && Math.abs(s[1]) < 3) continue;
            String big = rng.nextBoolean() ? "ossuary_wall" : "candelabrum";
            if (Props.placeBig(level, at(s[0], s[1], top(s[0], s[1]) + 1), big, DIR[(side + rng.nextInt(4)) & 3])) {
                used[s[0] + HALF][s[1] + HALF] = true;
                break;
            }
        }
        chest(5, -2, loot);
        rim(new Block[]{Blocks.STONE_BRICK_WALL, Blocks.STONE_BRICK_WALL, Blocks.ANDESITE_WALL}, 1, 0.8, false);
    }

    /** Behind a keep: a walled bailey with corner turrets, a well, tents, a fire, a butt to shoot at. */
    private void bailey(List<Loot> loot) {
        flat(-HALF, HALF, -HALF, HALF);
        ground(0, 0);
        rim(wall, 2, 0.85, true);
        for (int s = -1; s <= 1; s += 2) {
            for (int a = -6; a <= -4; a++) for (int b = 4; b <= 6; b++) {
                boolean shell = a == -6 || a == -4 || b == 4 || b == 6;
                if (top(a, s * b) == NONE) continue;
                for (int h = 1; h <= 5; h++) if (shell) set(a, s * b, h, pick(wall));
                if (shell && ((a + b) & 1) == 0) set(a, s * b, 6, pick(wall));
                used[a + HALF][s * b + HALF] = true;
            }
            set(-5, s * 5, 1, post);
            set(-5, s * 5, 2, lamp);
        }
        // The well.
        for (int a = 0; a <= 2; a++) for (int b = -1; b <= 1; b++) {
            boolean mid = a == 1 && b == 0, corner = a != 1 && b != 0;
            if (mid) set(a, b, 0, Blocks.WATER);
            else on(a, b, 1, Blocks.COBBLESTONE_WALL);
            if (corner) {
                set(a, b, 2, Blocks.SPRUCE_FENCE);
                set(a, b, 3, Blocks.SPRUCE_FENCE);
            }
            set(a, b, 4, Blocks.SPRUCE_SLAB);
            used[a + HALF][b + HALF] = true;
        }
        // Two tents.
        for (int s = -1; s <= 1; s += 2) for (int a = -2; a <= 0; a++) {
            Block cloth = s < 0 ? (a == -1 ? Blocks.WHITE_WOOL : Blocks.RED_WOOL) : (a == -1 ? Blocks.LIGHT_GRAY_WOOL : Blocks.WHITE_WOOL);
            on(a, s * 6, 1, cloth);
            on(a, s * 4, 1, cloth);
            on(a, s * 5, 2, cloth);
            used[a + HALF][s * 5 + HALF] = true;
        }
        on(4, 4, 1, Blocks.CAMPFIRE);
        on(5, 5, 1, Blocks.HAY_BLOCK);
        on(4, 6, 1, Blocks.HAY_BLOCK);
        on(4, -5, 1, Blocks.HAY_BLOCK);
        on(4, -5, 2, Blocks.TARGET);
        on(3, -6, 1, Blocks.BARREL);
        chest(-5, 0, loot);
    }

    /** Behind a glasshouse: a walled garden. Hedges, four flower beds, paths that cross at a fountain, a pergola. */
    private void garden(int relief, List<Loot> loot) {
        flat(-7, HALF, -1, 1);
        flat(-1, 1, -7, 7);
        ground(relief, 3);
        for (int k = -7; k <= HALF; k++) {
            floor(k, 0, pick(paving));
            if (k <= 7) floor(0, k, pick(paving));
        }
        for (int a = -5; a <= 5; a++) for (int b = -5; b <= 5; b++) {
            if (Math.abs(a) < 2 || Math.abs(b) < 2 || top(a, b) == NONE) continue;
            floor(a, b, rng.nextInt(4) == 0 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK);
            if (rng.nextInt(10) < 6) on(a, b, 1, pick(FLOWERS));
        }
        // The fountain.
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
            if (a == 0 && b == 0) continue;
            set(a, b, 0, Blocks.WATER);
            if (rng.nextInt(3) == 0) set(a, b, 1, Blocks.LILY_PAD);
            used[a + HALF][b + HALF] = true;
        }
        set(0, 0, 0, Blocks.PRISMARINE_BRICKS);
        set(0, 0, 1, Blocks.PRISMARINE_WALL);
        set(0, 0, 2, Blocks.SEA_LANTERN);
        // The pergola at the far end, berries hanging from it.
        for (int b = -3; b <= 3; b++) {
            if (Math.abs(b) == 3) for (int h = 1; h <= 3; h++) on(-6, b, h, Blocks.OAK_FENCE);
            if (top(-6, b) != NONE) {
                set(-6, b, top(-6, b) + 4, Blocks.SPRUCE_SLAB);
                if (Math.abs(b) < 3 && b != 0 && rng.nextBoolean()) set(-6, b, top(-6, b) + 3, Blocks.CAVE_VINES.defaultBlockState().setValue(CaveVines.BERRIES, true));
            }
        }
        chest(-6, 0, loot);
        on(-6, -5, 1, Blocks.BEEHIVE);
        // What the garden became (0.66.0): its props among the flowers, and one of its big pieces where there is room.
        for (String name : Props.GARDEN) {
            if (rng.nextInt(3) == 0) continue;
            int[] s = spot(7);
            if (s != null) prop(name, s[0], s[1], 1, rng.nextInt(4));
        }
        for (int tries = 0; tries < 12; tries++) {
            int[] s = spot(6);
            if (s == null || Math.abs(s[0]) < 4 && Math.abs(s[1]) < 4) continue;
            int t = top(s[0], s[1]);
            String big = Props.GARDEN_BIG[1 + rng.nextInt(Props.GARDEN_BIG.length - 1)];   // it has its fountain already
            if (Props.placeBig(level, at(s[0], s[1], t + 1), big, DIR[(side + rng.nextInt(4)) & 3])) {
                used[s[0] + HALF][s[1] + HALF] = true;
                break;
            }
        }
        on(5, 6, 1, Blocks.COMPOSTER);
        rim(new Block[]{Blocks.AZALEA_LEAVES, Blocks.FLOWERING_AZALEA_LEAVES, Blocks.OAK_LEAVES, Blocks.AZALEA_LEAVES}, 2, 0.85, false);
    }

    /** Behind a foundry: a slag yard. Heaps of clinker, a crane, a length of track with ore beside it, cold furnaces. */
    private void slagYard(List<Loot> loot) {
        flat(-HALF, HALF, -HALF, HALF);
        ground(0, 0);
        for (int i = 0; i < 40; i++) {
            int a = rng.nextInt(15) - 7, b = rng.nextInt(15) - 7;
            floor(a, b, rng.nextInt(3) == 0 ? Blocks.GRAVEL : rng.nextBoolean() ? Blocks.COARSE_DIRT : Blocks.TUFF);
        }
        // Track along one side, with what the last cart tipped out.
        boolean alongX = side % 2 == 1;
        for (int a = -6; a <= 5; a++) on(a, 5, 1, Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, alongX ? RailShape.EAST_WEST : RailShape.NORTH_SOUTH));
        on(-7, 5, 1, Blocks.RAW_IRON_BLOCK);
        on(-7, 4, 1, Blocks.RAW_COPPER_BLOCK);
        on(-7, 5, 2, Blocks.RAW_COPPER_BLOCK);
        // The crane.
        on(-5, -5, 1, Blocks.POLISHED_BLACKSTONE_BRICKS);
        for (int h = 2; h <= 6; h++) set(-5, -5, h, Blocks.POLISHED_BLACKSTONE_BRICK_WALL);
        for (int b = -5; b <= -1; b++) set(-5, b, 7, Blocks.POLISHED_BLACKSTONE_BRICKS);
        for (int h = 4; h <= 6; h++) set(-5, -1, h, Blocks.CHAIN);
        set(-5, -1, 3, Blocks.IRON_BLOCK);
        used[-5 + HALF][-1 + HALF] = true;
        for (int b = -1; b <= 1; b++) on(-7, b, 1, Blocks.BLAST_FURNACE);
        on(2, -5, 1, Blocks.LAVA_CAULDRON);
        on(3, -5, 1, Blocks.CAULDRON);
        chest(-6, 2, loot);
        for (int i = 0; i < 3; i++) {
            int[] s = spot(5);
            if (s == null || (s[0] > 3 && Math.abs(s[1]) <= 2)) continue;
            int r = 2 + rng.nextInt(2), tall = 2 + rng.nextInt(3);
            for (int da = -r; da <= r; da++) for (int db = -r; db <= r; db++) {
                int a = s[0] + da, b = s[1] + db;
                if (top(a, b) == NONE || used[a + HALF][b + HALF]) continue;
                int hh = (int) Math.round(tall * (1 - Math.sqrt(da * da + db * db) / (r + 0.5)));
                for (int k = 1; k <= hh; k++) on(a, b, k, rng.nextInt(12) == 0 ? Blocks.MAGMA_BLOCK : rng.nextInt(25) == 0 ? Blocks.COAL_BLOCK : pick(SLAG));
            }
        }
        // What the works left (0.67.0): its props about the yard, and one of its big pieces where there is room.
        for (String name : Props.FOUNDRY) {
            if (rng.nextInt(3) == 0) continue;
            int[] s = spot(7);
            if (s != null) prop(name, s[0], s[1], 1, rng.nextInt(4));
        }
        for (int tries = 0; tries < 12; tries++) {
            int[] s = spot(6);
            if (s == null || Math.abs(s[0]) < 3 && Math.abs(s[1]) < 3) continue;
            int t = top(s[0], s[1]);
            String big = Props.FOUNDRY_BIG[rng.nextInt(Props.FOUNDRY_BIG.length)];
            if (Props.placeBig(level, at(s[0], s[1], t + 1), big, DIR[(side + rng.nextInt(4)) & 3])) {
                used[s[0] + HALF][s[1] + HALF] = true;
                break;
            }
        }
        rim(new Block[]{Blocks.IRON_BARS}, 1, 0.5, false);
    }

    /** A second cell: wild ground. Hills, the stumps of old walls, crags, whatever litters the zone, a chest someone left. */
    private void wild(int relief, List<Loot> loot) {
        ground(Math.max(1, relief) + 1, 5);
        for (int i = 0; i < 3; i++) {
            int[] s = spot(5);
            if (s == null) continue;
            boolean alongA = rng.nextBoolean();
            int len = 3 + rng.nextInt(4);
            for (int j = 0; j < len; j++) {
                int a = s[0] + (alongA ? j : 0), b = s[1] + (alongA ? 0 : j);
                if (top(a, b) == NONE || used[a + HALF][b + HALF]) continue;
                int hh = 1 + rng.nextInt(3);
                for (int k = 1; k <= hh; k++) on(a, b, k, pick(wall));
            }
        }
        crags(5);
        landmarks(1 + rng.nextInt(2), 5);
        int[] t = spot(5);
        if (t != null) deadTree(t[0], t[1]);
        int[] ch = spot(5);
        if (ch != null) chest(ch[0], ch[1], loot);
        // Litter that goes with a place of the dead - where the zone has graves at all (its clutter has the Cemetery's
        // own props; the garden's and the foundry's are props too, but no graves).
        boolean graves = false;
        for (Block b : clutter) graves |= b instanceof Props.PropBlock && Props.GRAVEYARD.contains(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(b).getPath());
        for (String name : graves ? new String[]{"obelisk", "ribcage", "skull_pile", "coffin", "briar", "raven_post", "grasping_hand"} : new String[0]) {
            int[] s = spot(6);
            if (s != null) prop(name, s[0], s[1], 1, rng.nextInt(4));
        }
        for (int i = 0; i < 14 && clutter.length > 0; i++) {
            int[] s = spot(7);
            if (s == null) continue;
            Block thing = pick(clutter);
            BlockState below = level.getBlockState(at(s[0], s[1], top(s[0], s[1])));
            if (thing instanceof BushBlock && !below.is(BlockTags.DIRT) && !below.is(Blocks.MOSS_BLOCK)) continue;
            on(s[0], s[1], 1, thing);
        }
        on(0, 0, 1, post);
        on(0, 0, 2, post);
        on(0, 0, 3, lamp);
    }
}
