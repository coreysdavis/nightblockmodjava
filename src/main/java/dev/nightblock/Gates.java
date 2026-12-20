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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Road barricades (0.63.0, gates step 2). Monsters come in at the far ends of the roads (Game.findSpawn, road
 * arrivals); on some of those arms a wall of boards stands across the road between them and the players
 * (Grid.barricadeSpots). It is two blocks high, verge to verge, three boards a block.
 * <ul>
 * <li>Monsters at it pull a board off now and then (barricadeTearTicks each); a block with none left lets them by.
 * While one is pulling at it, it is not sent round or past it (Claw, Game.tend).</li>
 * <li>Bullets fly through it (the block is in TaCZ's bullet_ignore tag): a barricade is a place to shoot from.</li>
 * <li>Right-click a block to nail a board back (barricadeBoardCost emeralds); sneak + right-click to pull one off.</li>
 * <li>It comes down when the map grows on past it (the arm no longer runs off into the sky).</li>
 * </ul>
 */
final class Gates {
    private Gates() {}

    static final IntegerProperty BOARDS = IntegerProperty.create("boards", 0, 3);
    static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

    /** Keep the barricades in step with the map: build the new ones, take down those the map has grown past. */
    static void sync(ServerLevel level, GameState gs) {
        if (!gs.grid) return;
        Map<String, Grid.Spot> want = new HashMap<>();
        for (Grid.Spot s : Grid.barricadeSpots(gs, NbConfig.settings.barricadeChance)) want.put(s.key(), s);
        Set<String> have = new HashSet<>(gs.barricades.values());
        boolean changed = false;
        // Gone: the arm is joined to something now, or barricades were turned off.
        var it = gs.barricades.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            if (want.containsKey(e.getValue())) continue;
            if (level.isLoaded(e.getKey()) && level.getBlockState(e.getKey()).is(ModContent.BARRICADE.get())) {
                level.removeBlock(e.getKey(), false);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SPRUCE_PLANKS.defaultBlockState()),
                        e.getKey().getX() + 0.5, e.getKey().getY() + 0.5, e.getKey().getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.05);
            }
            it.remove();
            changed = true;
        }
        for (Grid.Spot s : want.values()) {
            if (have.contains(s.key())) continue;
            if (!level.isLoaded(s.columns().get(0))) continue;
            Direction.Axis axis = s.side() % 2 == 0 ? Direction.Axis.X : Direction.Axis.Z;
            BlockState board = ModContent.BARRICADE.get().defaultBlockState().setValue(AXIS, axis).setValue(BOARDS, 3);
            for (BlockPos top : s.columns()) {
                BlockPos foot = ground(level, top);
                if (foot == null) continue;
                for (int dy = 0; dy < 2; dy++) {
                    BlockPos p = foot.above(dy);
                    if (!level.getBlockState(p).canBeReplaced()) continue;
                    level.setBlock(p, board, 3);
                    gs.barricades.put(p.immutable(), s.key());
                }
            }
            Nightblock.LOG.info("Barricade across road arm {} at {}", s.key(), s.columns().get(s.columns().size() / 2).toShortString());
            // Even with nothing built (no ground there), the arm counts as done.
            if (!gs.barricades.containsValue(s.key())) gs.barricades.put(BlockPos.ZERO.below(4096), s.key());
            changed = true;
        }
        if (changed) gs.setDirty();
    }

    /** The first open block over the ground near the road's top there. */
    private static BlockPos ground(ServerLevel level, BlockPos top) {
        for (int dy = 3; dy >= -3; dy--) {
            BlockPos p = top.above(dy);
            BlockState below = level.getBlockState(p.below());
            if (!below.getCollisionShape(level, p.below()).isEmpty() && !below.is(ModContent.BARRICADE.get())
                    && level.getBlockState(p).canBeReplaced()) return p;
        }
        return null;
    }

    /** A monster with a whole board within reach: it is at the barricade. */
    static boolean held(ServerLevel level, GameState gs, Mob m) {
        return board(level, gs, m) != null;
    }

    private static BlockPos board(ServerLevel level, GameState gs, Mob m) {
        if (gs.barricades.isEmpty()) return null;
        BlockPos best = null;
        double bestSq = 2.2 * 2.2;
        for (BlockPos p : gs.barricades.keySet()) {
            double dx = p.getX() + 0.5 - m.getX(), dz = p.getZ() + 0.5 - m.getZ(), dy = p.getY() - m.getY();
            if (dy < -1 || dy > 2) continue;
            double d = dx * dx + dz * dz;
            if (d >= bestSq) continue;
            BlockState st = level.getBlockState(p);
            if (!st.is(ModContent.BARRICADE.get()) || st.getValue(BOARDS) == 0) continue;
            best = p;
            bestSq = d;
        }
        return best;
    }

    /** Monsters at a barricade pull at it. */
    static void tear(ServerLevel level, GameState gs, List<? extends Mob> wave) {
        if (gs.barricades.isEmpty()) return;
        long gt = level.getGameTime();
        int every = Math.max(10, NbConfig.settings.barricadeTearTicks);
        for (Mob m : wave) {
            if (!m.isAlive()) continue;
            BlockPos p = board(level, gs, m);
            if (p == null) continue;
            var data = m.getPersistentData();
            if (gt - data.getLong("NbTearAt") < every) continue;
            data.putLong("NbTearAt", gt);
            // Pull from the top block first, then the one below.
            BlockPos up = p.above();
            BlockState stUp = level.getBlockState(up);
            if (stUp.is(ModContent.BARRICADE.get()) && stUp.getValue(BOARDS) > 0) p = up;
            BlockState st = level.getBlockState(p);
            level.setBlock(p, st.setValue(BOARDS, st.getValue(BOARDS) - 1), 3);
            m.swing(InteractionHand.MAIN_HAND);
            m.getLookControl().setLookAt(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5);
            level.playSound(null, p, st.getValue(BOARDS) == 1 ? SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR : SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR,
                    SoundSource.HOSTILE, 0.8F, 0.9F + level.random.nextFloat() * 0.2F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SPRUCE_PLANKS.defaultBlockState()),
                    p.getX() + 0.5, p.getY() + 0.6, p.getZ() + 0.5, 10, 0.3, 0.2, 0.3, 0.08);
        }
    }

    private static final class Blocks {
        static final Block SPRUCE_PLANKS = net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS;
    }

    // ---------------------------------------------------------------- the block

    public static class Barricade extends Block {
        private static final VoxelShape SILL_X = Block.box(0, 0, 6, 16, 1, 10), SILL_Z = Block.box(6, 0, 0, 10, 1, 16);
        private static final VoxelShape[] X = new VoxelShape[4], Z = new VoxelShape[4];

        static {
            for (int n = 0; n <= 3; n++) {
                VoxelShape x = SILL_X, z = SILL_Z;
                // Boards from the bottom: 2-5, 7-10, 12-15 high, gaps between to shoot through.
                for (int b = 0; b < n; b++) {
                    x = Shapes.or(x, Block.box(0, 2 + b * 5, 6, 16, 5 + b * 5, 10));
                    z = Shapes.or(z, Block.box(6, 2 + b * 5, 0, 10, 5 + b * 5, 16));
                }
                X[n] = x;
                Z[n] = z;
            }
        }

        public Barricade(BlockBehaviour.Properties props) {
            super(props);
            registerDefaultState(stateDefinition.any().setValue(BOARDS, 3).setValue(AXIS, Direction.Axis.X));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(BOARDS, AXIS);
        }

        @Override
        public VoxelShape getShape(BlockState st, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return (st.getValue(AXIS) == Direction.Axis.X ? X : Z)[st.getValue(BOARDS)];
        }

        @Override
        public VoxelShape getCollisionShape(BlockState st, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            // While any board is left it is a wall to walk into (a full block, so nothing squeezes by or hops over).
            return st.getValue(BOARDS) > 0 ? Shapes.block() : Shapes.empty();
        }

        @Override
        public boolean isPathfindable(BlockState st, BlockGetter level, BlockPos pos, PathComputationType type) {
            return st.getValue(BOARDS) == 0;
        }

        @Override
        public InteractionResult use(BlockState st, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            int n = st.getValue(BOARDS);
            if (p.isShiftKeyDown()) {
                if (n == 0) return InteractionResult.CONSUME;
                level.setBlock(pos, st.setValue(BOARDS, n - 1), 3);
                level.playSound(null, pos, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.BLOCKS, 0.6F, 1.2F);
                return InteractionResult.CONSUME;
            }
            if (n >= 3) {
                p.displayClientMessage(Component.literal("Barricade: every board is on. Monsters pull them off; right-click to nail one back ("
                        + NbConfig.settings.barricadeBoardCost + " emerald). Bullets go through."), true);
                return InteractionResult.CONSUME;
            }
            int cost = Math.max(0, NbConfig.settings.barricadeBoardCost);
            if (cost > 0 && !p.isCreative() && !Game.pay(p, cost)) {
                p.displayClientMessage(Component.literal("A board costs " + cost + " emerald" + (cost == 1 ? "" : "s") + ".").withStyle(ChatFormatting.RED), true);
                return InteractionResult.CONSUME;
            }
            level.setBlock(pos, st.setValue(BOARDS, n + 1), 3);
            level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
            level.playSound(null, pos, SoundEvents.ANVIL_HIT, SoundSource.BLOCKS, 0.25F, 1.9F);
            return InteractionResult.CONSUME;
        }
    }
}
