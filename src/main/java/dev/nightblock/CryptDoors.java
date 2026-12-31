package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;

/**
 * The Crypt's doors (0.172.0): big props (Props, UndercroftList) whose frame stands still while what is in it moves.
 * The skull door opens to a Skull Key (KeyForge.door; before 0.187.0 at a touch): the jaw drops, something lights behind its eyes, and both leaves swing inward. The
 * barred arch opens only when the game says so (open()): its bars grind down into the floor. The occupied arch never
 * opens, but the arm hanging out of it snatches back when somebody comes near, and creeps out again when they have gone.
 *
 * A door opens once and stays open: one that could be shut again would make the room behind it a place no monster can
 * reach. A new run builds it anew, shut. No part of one can be broken, like bedrock. The moving parts are drawn by CryptDoorsClient.
 */
final class CryptDoors {
    private CryptDoors() {}

    static final String SKULL = "skull_door", BARRED = "barred_arch", HELD = "held_arch";
    private static final List<String> NAMES = List.of(SKULL, BARRED, HELD);
    /** Shut; just begun; under way; open, and there is a way through. */
    static final IntegerProperty PHASE = IntegerProperty.create("phase", 0, 3);
    static final int SHUT = 0, OPEN = 3;
    /** Block event: this one was opened with a key, to be seen in its teeth. */
    static final int KEYED = 1;

    static final RegistryObject<BlockEntityType<Works>> TILE = ZoneGate.TILES.register("crypt_door", () ->
            BlockEntityType.Builder.of(Works::new, NAMES.stream().map(Props::block).toArray(Block[]::new)).build(null));

    static void init() {}

    static boolean is(String name) {
        return NAMES.contains(name);
    }

    /** Sets a shut door opening; any block of it will do. False when there is none there, it is open, or it never opens. */
    static boolean open(ServerLevel level, BlockPos any) {
        BlockPos m = Props.masterOf(level, any);
        if (m == null || !(level.getBlockState(m).getBlock() instanceof Door d) || d.name.equals(HELD)) return false;
        BlockState st = level.getBlockState(m);
        if (st.getValue(PHASE) != SHUT) return false;
        level.setBlock(m, st.setValue(PHASE, 1), 3);
        GameState gs = GameState.get(level);
        if (gs.hallDoor == m.asLong()) {
            gs.hallOpen = true;
            gs.setDirty();
        }
        level.scheduleTick(m, d, 14);
        if (d.name.equals(SKULL)) level.playSound(null, m.above(), SoundEvents.BONE_BLOCK_BREAK, SoundSource.BLOCKS, 1.6F, 0.5F);
        else level.playSound(null, m.above(), SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 1.8F, 0.5F);
        return true;
    }

    /** Whether a monster may plan its way through that cell (blocks from the master): the middle of an open door. */
    static boolean way(BlockState st, BlockPos cell) {
        boolean across = st.getValue(Props.PropBlock.FACING).getAxis() == Direction.Axis.Z;
        return st.getValue(PHASE) == OPEN && cell.getY() < 2 && (across ? cell.getX() : cell.getZ()) == 0;
    }

    static final class Door extends Props.BigProp implements EntityBlock {
        /** What still stands in the way once it is open: the posts, and the arch above. */
        private static final float[][] FRAME = {{-16, 0, 3, -9, 48, 15}, {25, 0, 3, 32, 48, 15}, {-9, 34, 3, -4, 48, 15}, {20, 34, 3, 25, 48, 15}, {-4, 41, 3, 20, 48, 15}};
        private final List<Map<Long, VoxelShape>> open;

        Door(BlockBehaviour.Properties p, int[][] cells, float[][] boxes, int[][] pieces, String name) {
            super(p, cells, boxes, pieces, name);
            open = cut(cells, FRAME);
            registerDefaultState(defaultBlockState().setValue(PHASE, SHUT));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(PHASE);
        }

        @Override
        VoxelShape cellShape(BlockState st, int x, int y, int z) {
            return st.getValue(PHASE) == OPEN ? in(open, st.getValue(FACING), x, y, z) : super.cellShape(st, x, y, z);
        }

        @Override
        @SuppressWarnings("deprecation")
        public boolean isPathfindable(BlockState st, BlockGetter level, BlockPos pos, PathComputationType type) {
            return way(st, BlockPos.ZERO);
        }

        @Override
        public InteractionResult use(BlockState st, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (st.getValue(PHASE) != SHUT || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (level instanceof ServerLevel sl) {
                BlockPos m = Props.masterOf(sl, pos);
                if (name.equals(SKULL)) {
                    if (m != null && player instanceof net.minecraft.server.level.ServerPlayer sp) KeyForge.door(sp, m, sl.getBlockState(m));
                }
                else level.playSound(null, pos.above(), SoundEvents.CHAIN_HIT, SoundSource.BLOCKS, 1.0F, 0.6F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        @SuppressWarnings("deprecation")
        public void tick(BlockState st, ServerLevel level, BlockPos pos, RandomSource rng) {
            int phase = st.getValue(PHASE);
            if (phase != 1 && phase != 2) return;
            level.setBlock(pos, st.setValue(PHASE, phase + 1), 3);
            boolean skull = name.equals(SKULL);
            if (phase == 1) {
                level.scheduleTick(pos, this, skull ? 24 : 38);
                level.playSound(null, pos.above(), skull ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.8F, 0.5F);
            } else level.playSound(null, pos.above(), skull ? SoundEvents.WOODEN_DOOR_OPEN : SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, skull ? 1.4F : 0.6F, 0.5F);
            // Dust shaken out of the arch.
            level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, CryptBlocks.STONE.get().defaultBlockState()),
                    pos.getX() + 0.5, pos.getY() + 2.6, pos.getZ() + 0.5, 24, 0.7, 0.2, 0.7, 0);
        }

        @Override
        @SuppressWarnings("deprecation")
        public boolean triggerEvent(BlockState st, Level level, BlockPos pos, int id, int data) {
            if (id != KEYED) return super.triggerEvent(st, level, pos, id, data);
            if (level.getBlockEntity(pos) instanceof Works w) w.keyed = true;
            return true;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
            return new Works(pos, st);
        }

        @Nullable
        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState st, BlockEntityType<T> type) {
            return level.isClientSide && type == TILE.get() ? (l, p, s, be) -> ((Works) be).tick() : null;
        }
    }

    /** How far a door has got, worked out by each client. Nothing is saved. */
    static final class Works extends BlockEntity {
        /** Ticks the whole opening takes to look at; there is a way through a little before (Door.tick). */
        static final int TIME = 62;
        private int since = -1;
        boolean keyed;
        /** The occupied arch's arm: 0 hanging out, 1 gone; and how long nobody has been near. */
        private float hide, hideWas;
        private int alone;

        Works(BlockPos pos, BlockState st) {
            super(TILE.get(), pos, st);
        }

        String name() {
            return getBlockState().getBlock() instanceof Door d ? d.name : "";
        }

        void tick() {
            int phase = getBlockState().getValue(PHASE);
            // Open when it came into view: it does not open again.
            if (since < 0) since = phase == OPEN ? TIME : 0;
            else if (phase == SHUT) since = 0;
            else if (since < TIME) since++;
            if (level == null || !name().equals(HELD)) return;
            hideWas = hide;
            boolean near = level.getNearestPlayer(worldPosition.getX() + 0.5, worldPosition.getY() + 1, worldPosition.getZ() + 0.5, 3.4, false) != null;
            if (near) {
                if (hide == 0) level.playLocalSound(worldPosition.above(), SoundEvents.CHAIN_HIT, SoundSource.BLOCKS, 1.2F, 0.7F, false);
                alone = 0;
                hide = Math.min(1, hide + 0.16F);
            } else if (++alone > 80) hide = Math.max(0, hide - 0.012F);
        }

        /** Ticks into the opening, 0 shut. */
        float since(float partial) {
            if (since < 0) return getBlockState().getValue(PHASE) == OPEN ? TIME : 0;
            return since == 0 || since == TIME ? since : since + partial;
        }

        float hide(float partial) {
            return hideWas + (hide - hideWas) * partial;
        }

        @Override
        public AABB getRenderBoundingBox() {
            return new AABB(worldPosition).inflate(2.5, 0, 2.5).expandTowards(0, 2, 0);
        }
    }
}
