package dev.nightblock;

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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Road barricades (0.63.0, gates step 2; one frame since 0.84.0). Monsters come in at the far ends of the roads
 * (Game.findSpawn, road arrivals); on some of those arms a timber frame stands across the road between them and the
 * players (Grid.barricadeSpots), verge to verge, boarded up with six planks as long as the road is wide.
 * <ul>
 * <li>The frame is one thing made of many blocks: every block of it carries the same count of planks (BOARDS), and what
 * is done to one is done to all (set). The other properties only say which slice of the model a block shows.</li>
 * <li>Monsters at it pull a plank off the whole frame now and then (barricadeTearTicks for one of them, up to twice as
 * fast for a crowd). It holds until the last plank is gone. While one is pulling at it, it is not sent round or past it
 * (Claw, Game.tend).</li>
 * <li>Bullets fly through it (the block is in TaCZ's bullet_ignore tag): a barricade is a place to shoot from.</li>
 * <li>F or right-click on any part of it nails a plank back (barricadeBoardCost emeralds; without a gun, hold it to go on); sneak +
 * right-click pulls one off. The empty frame stays standing with a sign and a label that say so.</li>
 * <li>It comes down when the map grows on past it (the arm no longer runs off into the sky).</li>
 * </ul>
 */
final class Gates {
    private Gates() {}

    /** Planks on a whole frame. */
    static final int PLANKS = 6;
    static final IntegerProperty BOARDS = IntegerProperty.create("boards", 0, PLANKS);
    static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    /** How far up the frame (3: the footing under it where the verge is lower than the road). */
    static final IntegerProperty ROW = IntegerProperty.create("row", 0, 3);
    static final int FOOTING = 3;
    /** 0 the left end, 1 between, 2 the middle, 3 the right end. */
    static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);
    /** Its place in the planks' pattern, which comes round every four blocks. */
    static final IntegerProperty COL = IntegerProperty.create("col", 0, 3);

    private static final String TAG = "nb_barricade";
    /** What stands for an arm where nothing could be built (no ground there): the arm counts as done. */
    private static final BlockPos NOTHING = BlockPos.ZERO.below(4096);
    /** Per arm: how far the monsters are with the next plank, in ticks of one monster's work. */
    private static final Map<String, Double> pulled = new HashMap<>();
    /** Per arm: when the last plank was nailed on. */
    private static final Map<String, Long> nailed = new HashMap<>();
    private static final int NAIL_TICKS = 8;

    private static boolean is(BlockState st) {
        return st.is(ModContent.BARRICADE.get());
    }

    // ---------------------------------------------------------------- building and taking down

    /** Keep the barricades in step with the map: build the new ones, take down those the map has grown past. */
    static void sync(ServerLevel level, GameState gs) {
        if (!gs.grid) return;
        boolean changed = clearOld(level, gs);
        Map<String, Grid.Spot> want = new HashMap<>();
        for (Grid.Spot s : Grid.barricadeSpots(gs, NbConfig.settings.barricadeChance)) want.put(s.key(), s);
        for (String arm : new HashSet<>(gs.barricades.values())) {
            List<BlockPos> cells = cells(gs, arm);
            boolean built = !cells.get(0).equals(NOTHING);
            // Only where its blocks and its label can be got at: otherwise it waits until somebody is near.
            if (built && !level.isPositionEntityTicking(middle(level, cells))) continue;
            if (want.containsKey(arm)) {
                if (built) label(level, cells, boards(level, cells));
                continue;
            }
            // The arm is joined to something now, or barricades were turned off.
            if (built) {
                label(level, cells, PLANKS);
                for (BlockPos p : cells) {
                    if (!is(level.getBlockState(p))) continue;
                    level.removeBlock(p, false);
                    chips(level, p, 8);
                }
                Nightblock.LOG.info("Barricade across road arm {} comes down", arm);
            }
            gs.barricades.values().removeIf(arm::equals);
            pulled.remove(arm);
            nailed.remove(arm);
            changed = true;
        }
        Set<String> have = new HashSet<>(gs.barricades.values());
        have.addAll(gs.oldBarricades.values());
        for (Grid.Spot s : want.values()) {
            if (have.contains(s.key())) continue;
            if (!level.isLoaded(s.columns().get(0)) || !level.isLoaded(s.columns().get(s.columns().size() - 1))) continue;
            int n = build(level, gs, s);
            Nightblock.LOG.info("Barricade across road arm {} at {}: {} blocks", s.key(), s.columns().get(s.columns().size() / 2).toShortString(), n);
            if (n == 0) gs.barricades.put(NOTHING.below(gs.barricades.size()), s.key());
            changed = true;
        }
        if (changed) gs.setDirty();
    }

    /** Barricades from before 0.84.0, each block with boards of its own: gone, and sync puts a whole frame up instead. */
    private static boolean clearOld(ServerLevel level, GameState gs) {
        if (gs.oldBarricades.isEmpty()) return false;
        return gs.oldBarricades.keySet().removeIf(p -> {
            if (level.isOutsideBuildHeight(p)) return true;
            if (!level.isLoaded(p)) return false;
            if (is(level.getBlockState(p))) level.removeBlock(p, false);
            return true;
        });
    }

    private static int build(ServerLevel level, GameState gs, Grid.Spot s) {
        // The whole frame stands level, on the road; it is as wide as there is room for, from the middle out.
        List<BlockPos> cols = s.columns();
        int mid = cols.size() / 2;
        BlockPos on = ground(level, cols.get(mid));
        if (on == null) return 0;
        int lo = mid, hi = mid;
        while (lo > 0 && room(level, cols.get(lo - 1), on.getY())) lo--;
        while (hi < cols.size() - 1 && room(level, cols.get(hi + 1), on.getY())) hi++;
        if (hi - lo < 2) return 0;
        Direction.Axis axis = s.side() % 2 == 0 ? Direction.Axis.X : Direction.Axis.Z;
        BlockState st = ModContent.BARRICADE.get().defaultBlockState().setValue(AXIS, axis).setValue(BOARDS, PLANKS);
        int built = 0;
        for (int i = lo; i <= hi; i++) {
            BlockState here = st.setValue(COL, (i - lo) % 4).setValue(PART, i == lo ? 0 : i == hi ? 3 : i == (lo + hi) / 2 ? 2 : 1);
            BlockPos foot = cols.get(i).atY(on.getY());
            for (int row = 0; row < 3; row++) built += put(level, gs, foot.above(row), here.setValue(ROW, row), s.key());
            // A verge lower than the road: timbers down to it, so nothing gets in under the sill.
            for (int d = 1; d <= 3 && ground(level, foot) != null && level.getBlockState(foot.below(d)).canBeReplaced(); d++) {
                built += put(level, gs, foot.below(d), here.setValue(ROW, FOOTING), s.key());
            }
        }
        return built;
    }

    /** For the test map: a frame across these columns with that many planks on, part of no run. */
    static void sample(ServerLevel level, GameState scratch, List<BlockPos> cols, int planks) {
        build(level, scratch, new Grid.Spot("testmap", 0, cols));
        set(level, new ArrayList<>(scratch.barricades.keySet()), planks);
    }

    private static int put(ServerLevel level, GameState gs, BlockPos p, BlockState st, String arm) {
        if (!level.getBlockState(p).canBeReplaced()) return 0;
        level.setBlock(p, st, 3);
        gs.barricades.put(p.immutable(), arm);
        return 1;
    }

    /** Is there room for a slice of the frame here, and ground not far under it? */
    private static boolean room(ServerLevel level, BlockPos col, int y) {
        BlockPos foot = col.atY(y);
        return level.getBlockState(foot.above()).canBeReplaced() && ground(level, foot) != null;
    }

    /** The first open block over the ground near the road's top there. */
    private static BlockPos ground(ServerLevel level, BlockPos top) {
        for (int dy = 3; dy >= -3; dy--) {
            BlockPos p = top.above(dy);
            BlockState below = level.getBlockState(p.below());
            if (!below.getCollisionShape(level, p.below()).isEmpty() && !is(below)
                    && level.getBlockState(p).canBeReplaced()) return p;
        }
        return null;
    }

    // ---------------------------------------------------------------- the frame as one thing

    /** The blocks of an arm's frame (or the one mark that says there is none). */
    private static List<BlockPos> cells(GameState gs, String arm) {
        List<BlockPos> out = new ArrayList<>();
        for (Map.Entry<BlockPos, String> e : gs.barricades.entrySet()) if (e.getValue().equals(arm)) out.add(e.getKey());
        return out;
    }

    /** The bottom of its middle. */
    private static BlockPos middle(ServerLevel level, List<BlockPos> cells) {
        for (BlockPos p : cells) {
            if (!level.isLoaded(p)) return p;
            BlockState st = level.getBlockState(p);
            if (is(st) && st.getValue(PART) == 2 && st.getValue(ROW) == 0) return p;
        }
        return cells.get(0);
    }

    /** Planks still on it. */
    private static int boards(ServerLevel level, List<BlockPos> cells) {
        for (BlockPos p : cells) {
            BlockState st = level.getBlockState(p);
            if (is(st)) return st.getValue(BOARDS);
        }
        return PLANKS;
    }

    /** Puts the same count of planks on every block of a frame. */
    private static void set(ServerLevel level, List<BlockPos> cells, int n) {
        for (BlockPos p : cells) {
            BlockState st = level.getBlockState(p);
            if (is(st)) level.setBlock(p, st.setValue(BOARDS, n), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        label(level, cells, n);
    }

    /** Over an empty frame it says what it is and how to get it back; over any other, nothing. */
    private static void label(ServerLevel level, List<BlockPos> cells, int boards) {
        BlockPos at = middle(level, cells).above(3);
        List<ArmorStand> there = level.getEntitiesOfClass(ArmorStand.class, new AABB(at).inflate(1.5), a -> a.getTags().contains(TAG));
        if (boards > 0) {
            for (ArmorStand a : there) a.discard();
        } else if (there.isEmpty()) {
            Structures.label(level, at.above(), "Broken barricade", ChatFormatting.RED, true, TAG);
            Structures.label(level, at, "Press F on the frame: " + price(1) + " a plank, " + PLANKS + " to rebuild it", ChatFormatting.YELLOW, false, TAG);
        }
    }

    private static int cost() {
        return Math.max(0, NbConfig.settings.barricadeBoardCost);
    }

    private static String price(int planks) {
        int n = cost() * planks;
        return n == 0 ? "free" : n + " emerald" + (n == 1 ? "" : "s");
    }

    /** What using this block would do (the action-bar hint, Machines.hints). */
    static String hint(ServerLevel level, GameState gs, BlockPos pos, String have) {
        String arm = gs.barricades.get(pos);
        if (arm == null) return null;
        List<BlockPos> cells = cells(gs, arm);
        int n = boards(level, cells);
        if (n >= PLANKS) return "Barricade: every plank is on. Bullets go through it";
        if (n == 0 && blocked(level, cells)) return "Broken barricade: something is standing in it";
        if (n == 0) return "Broken barricade: press F to nail on a plank, " + price(1) + have;
        return "Barricade " + n + "/" + PLANKS + ": press F for a plank, " + price(1) + have;
    }

    /** Somebody stands in the opening: a plank would shut them in. */
    private static boolean blocked(ServerLevel level, List<BlockPos> cells) {
        AABB all = null;
        for (BlockPos p : cells) {
            BlockState st = level.getBlockState(p);
            if (is(st) && st.getValue(ROW) < 3) all = all == null ? new AABB(p) : all.minmax(new AABB(p));
        }
        return all != null && !level.getEntitiesOfClass(LivingEntity.class, all.deflate(0.01), e -> e.isAlive() && !(e instanceof ArmorStand) && !e.isSpectator()).isEmpty();
    }

    private static void chips(ServerLevel level, BlockPos p, int n) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SPRUCE_PLANKS.defaultBlockState()),
                p.getX() + 0.5, p.getY() + 0.6, p.getZ() + 0.5, n, 0.3, 0.2, 0.3, 0.08);
    }

    // ---------------------------------------------------------------- monsters

    /** A monster at a barricade that still has planks on, with what it is after on the other side. */
    static boolean held(ServerLevel level, GameState gs, Mob m) {
        return at(level, gs, m) != null;
    }

    /** The block of a frame it is pulling at, or null. */
    private static BlockPos at(ServerLevel level, GameState gs, Mob m) {
        if (gs.barricades.isEmpty()) return null;
        BlockPos best = null;
        double bestSq = 2.2 * 2.2;
        for (BlockPos p : gs.barricades.keySet()) {
            double dx = p.getX() + 0.5 - m.getX(), dz = p.getZ() + 0.5 - m.getZ(), dy = p.getY() - m.getY();
            if (dy < -1 || dy > 2) continue;
            double d = dx * dx + dz * dz;
            if (d >= bestSq) continue;
            BlockState st = level.getBlockState(p);
            if (!is(st) || st.getValue(BOARDS) == 0) continue;
            LivingEntity t = m.getTarget();
            if (t != null) {
                // Already on the same side as whoever it is after: the frame is not in its way.
                double a = st.getValue(AXIS) == Direction.Axis.X ? -dz : -dx;
                double b = st.getValue(AXIS) == Direction.Axis.X ? t.getZ() - p.getZ() - 0.5 : t.getX() - p.getX() - 0.5;
                if (a * b > 0) continue;
            }
            best = p;
            bestSq = d;
        }
        return best;
    }

    /** Monsters at a barricade pull at it (every 10 ticks). */
    static void tear(ServerLevel level, GameState gs, List<? extends Mob> wave) {
        if (gs.barricades.isEmpty()) return;
        long gt = level.getGameTime();
        int every = Math.max(10, NbConfig.settings.barricadeTearTicks);
        if (Tarot.cursed(gs, Tarot.Card.TOWER)) every = Math.max(10, every / 2);
        Tarot.mend(level, arm -> {
            List<BlockPos> cells = cells(gs, arm);
            if (cells.isEmpty() || boards(level, cells) > 0) return true;       // gone, or somebody was quicker
            if (blocked(level, cells)) return false;
            set(level, cells, PLANKS);
            BlockPos at = middle(level, cells);
            level.playSound(null, at, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.6F, 0.6F);
            level.playSound(null, at, SoundEvents.ANVIL_HIT, SoundSource.BLOCKS, 0.5F, 1.4F);
            return true;
        });
        Map<String, List<BlockPos>> pullers = new HashMap<>();
        for (Mob m : wave) {
            if (!m.isAlive()) continue;
            BlockPos p = at(level, gs, m);
            if (p == null) continue;
            pullers.computeIfAbsent(gs.barricades.get(p), k -> new ArrayList<>()).add(p);
            m.getLookControl().setLookAt(p.getX() + 0.5, p.getY() + 1.0, p.getZ() + 0.5);
            var data = m.getPersistentData();
            if (gt - data.getLong("NbTearAt") < 20 + m.getId() % 3 * 10) continue;
            data.putLong("NbTearAt", gt);
            m.swing(InteractionHand.MAIN_HAND);
            level.playSound(null, p, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.HOSTILE, 0.35F, 0.8F + level.random.nextFloat() * 0.2F);
            chips(level, p, 3);
        }
        pulled.keySet().retainAll(pullers.keySet());   // left alone, a loosened plank holds again
        for (Map.Entry<String, List<BlockPos>> e : pullers.entrySet()) {
            double work = pulled.getOrDefault(e.getKey(), 0.0) + 10 * Math.min(2.0, 0.75 + 0.25 * e.getValue().size());
            if (work < every) {
                pulled.put(e.getKey(), work);
                continue;
            }
            pulled.put(e.getKey(), work - every);
            List<BlockPos> cells = cells(gs, e.getKey());
            int n = boards(level, cells) - 1;
            set(level, cells, n);
            crack(level, cells, e.getValue().get(0), n == 0);
            if (n == 0) Tarot.torn(level, gs, e.getKey());
        }
    }

    /** A plank comes off: heard at the spot, seen all along the frame. */
    private static void crack(ServerLevel level, List<BlockPos> cells, BlockPos at, boolean open) {
        level.playSound(null, at, open ? SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR : SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR,
                SoundSource.HOSTILE, open ? 1.2F : 0.9F, 0.9F + level.random.nextFloat() * 0.2F);
        for (BlockPos p : cells) if (level.getBlockState(p).getValue(ROW) == 1) chips(level, p, open ? 12 : 6);
    }

    // ---------------------------------------------------------------- for checking

    /** /nb debug barricade: every frame of this run, and with n >= 0 that many planks on each. */
    static String debug(ServerLevel level, GameState gs, int n) {
        StringBuilder sb = new StringBuilder("Barricades: " + new HashSet<>(gs.barricades.values()).size() + ", old blocks left: " + gs.oldBarricades.size());
        for (String arm : new java.util.TreeSet<>(gs.barricades.values())) {
            List<BlockPos> cells = cells(gs, arm);
            if (cells.get(0).getY() < level.getMinBuildHeight()) {
                sb.append("\n  ").append(arm).append(": nothing built");
                continue;
            }
            BlockPos mid = middle(level, cells);
            if (n >= 0) set(level, cells, n);
            int feet = 0, wide = 0;
            Set<Integer> counts = new HashSet<>();
            for (BlockPos p : cells) {
                BlockState st = level.getBlockState(p);
                if (!is(st)) continue;
                counts.add(st.getValue(BOARDS));
                if (st.getValue(ROW) == 2) wide++;
                if (st.getValue(ROW) == FOOTING) feet++;
            }
            sb.append("\n  ").append(arm).append(" middle ").append(mid.toShortString()).append(" axis ").append(is(level.getBlockState(mid)) ? level.getBlockState(mid).getValue(AXIS) : "?")
                    .append(" wide ").append(wide).append(" blocks ").append(cells.size()).append(" footings ").append(feet).append(" planks ").append(counts);
        }
        return sb.toString();
    }

    private static final class Blocks {
        static final Block SPRUCE_PLANKS = net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS;
    }

    // ---------------------------------------------------------------- the block

    public static class Barricade extends Block {
        /** Outline by planks, row and part (along x), and the same turned along z. */
        private static final VoxelShape[][][] X = new VoxelShape[PLANKS + 1][4][4], Z = new VoxelShape[PLANKS + 1][4][4];

        static {
            // The planks as tools/make_barricade.py draws them: row, from, to, how many must be on for it to be there.
            double[][] planks = {{0, 2.6, 7.2, 1}, {0, 7.8, 12.4, 2}, {0, 13, 16, 4}, {1, 0, 1.6, 4}, {1, 2.4, 7, 3}, {1, 8.2, 12.8, 5}};
            for (int n = 0; n <= PLANKS; n++) for (int row = 0; row < 4; row++) for (int part = 0; part < 4; part++) {
                List<double[]> boxes = new ArrayList<>();
                if (row == FOOTING) boxes.add(new double[]{0, 0, 3, 16, 16, 13});
                if (row == 0) boxes.add(new double[]{0, 0, 4, 16, 2, 12});
                if (row == 2) boxes.add(new double[]{0, 2, 5.5, 16, 8, 10.5});
                if (row == 2 && part == 2 && n == 0) boxes.add(new double[]{1, 0, 7, 15, 2, 9});
                if (row == 1 && part == 2 && n == 0) boxes.add(new double[]{1, 6, 7, 15, 16, 9});
                if (row != FOOTING && part % 3 == 0) boxes.add(new double[]{part == 0 ? 2 : 8, 0, 5, part == 0 ? 8 : 14, row == 2 ? 12.5 : 16, 11});
                for (double[] b : planks) if (b[0] == row && n >= b[3]) boxes.add(new double[]{0, b[1], 3, 16, b[2], 13});
                VoxelShape x = Shapes.empty(), z = Shapes.empty();
                for (double[] b : boxes) {
                    x = Shapes.or(x, Block.box(b[0], b[1], b[2], b[3], b[4], b[5]));
                    z = Shapes.or(z, Block.box(b[2], b[1], b[0], b[5], b[4], b[3]));
                }
                X[n][row][part] = x;
                Z[n][row][part] = z;
            }
        }

        public Barricade(BlockBehaviour.Properties props) {
            super(props);
            registerDefaultState(stateDefinition.any().setValue(BOARDS, PLANKS).setValue(AXIS, Direction.Axis.X)
                    .setValue(ROW, 0).setValue(PART, 1).setValue(COL, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(BOARDS, AXIS, ROW, PART, COL);
        }

        @Override
        public VoxelShape getShape(BlockState st, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return (st.getValue(AXIS) == Direction.Axis.X ? X : Z)[st.getValue(BOARDS)][st.getValue(ROW)][st.getValue(PART)];
        }

        @Override
        public VoxelShape getCollisionShape(BlockState st, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            // While any plank is left it is a wall to walk into (a full block, so nothing squeezes by or hops over).
            return st.getValue(BOARDS) > 0 || st.getValue(ROW) == FOOTING ? Shapes.block() : Shapes.empty();
        }

        @Override
        public float getShadeBrightness(BlockState st, BlockGetter level, BlockPos pos) {
            return 1.0F;
        }

        @Override
        public boolean propagatesSkylightDown(BlockState st, BlockGetter level, BlockPos pos) {
            return true;
        }

        @Override
        public boolean isPathfindable(BlockState st, BlockGetter level, BlockPos pos, PathComputationType type) {
            return st.getValue(BOARDS) == 0 && st.getValue(ROW) != FOOTING;
        }

        /** A piece no frame knows of (left behind by an older version or a run that is over) goes by itself. */
        @Override
        public boolean isRandomlyTicking(BlockState st) {
            return true;
        }

        @Override
        public void randomTick(BlockState st, ServerLevel level, BlockPos pos, RandomSource rng) {
            GameState gs = GameState.get(level);
            if (!gs.barricades.containsKey(pos) && !gs.oldBarricades.containsKey(pos)) level.removeBlock(pos, false);
        }

        @Override
        public InteractionResult use(BlockState st, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (!(player instanceof ServerPlayer p) || !(world instanceof ServerLevel level)) return InteractionResult.SUCCESS;
            GameState gs = GameState.get(level);
            String arm = gs.barricades.get(pos);
            if (arm == null) return InteractionResult.CONSUME;
            List<BlockPos> cells = cells(gs, arm);
            int n = boards(level, cells);
            if (p.isShiftKeyDown()) {
                if (n == 0) return InteractionResult.CONSUME;
                set(level, cells, n - 1);
                crack(level, cells, pos, n == 1);
                return InteractionResult.CONSUME;
            }
            // Held down, the click comes again and again: a plank each time there has been time to nail one.
            long gt = level.getGameTime(), since = gt - nailed.getOrDefault(arm, -100L);
            if (n >= PLANKS || since >= 0 && since < NAIL_TICKS) return InteractionResult.CONSUME;
            if (n == 0 && blocked(level, cells)) return InteractionResult.CONSUME;
            if (!Game.pay(p, cost())) {
                Machines.refuse(p, "A plank costs " + price(1) + ".");
                return InteractionResult.CONSUME;
            }
            nailed.put(arm, gt);
            pulled.remove(arm);
            set(level, cells, n + 1);
            level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
            level.playSound(null, pos, SoundEvents.ANVIL_HIT, SoundSource.BLOCKS, 0.25F, 1.9F);
            return InteractionResult.CONSUME;
        }
    }
}
