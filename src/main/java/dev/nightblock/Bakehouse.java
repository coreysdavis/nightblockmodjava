package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.RegistryObject;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The Bakehouse (0.182.0), the Old Road baker's place and the pilot for walk-in shops: a brick house you step into
 * through a heavy door, the baker behind his counter, and at the back of the room the great bread oven (made in Blender,
 * tools/bakehouse). The oven door is down and the fire shows while the shop is open; the front door stands open inwards.
 * When the shop shuts, the oven door comes up, the front door swings to, and anybody still inside is put out on the step
 * (so nobody waits out a night in there). Through the shut door's grille the baker still sells medicine.
 * <p>
 * The door runs it all: its block entity watches the keeper behind the counter (Keepers.Keeper.shut) twice a second, so
 * nothing else has to know the place is there. Laid out in the keeper's frame by Shopfronts.baker: the oven's block at f -3,
 * the door at f 4, the step at f 5.
 */
final class Bakehouse {
    private Bakehouse() {}

    static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    static final BooleanProperty UPPER = BooleanProperty.create("upper");

    /** Where things are, forward of the keeper. */
    static final int OVEN_F = -3, DOOR_F = 4, STEP_F = 5;

    // ------------------------------------------------------------------ blocks

    /** The oven's own block, in the middle of its three by three: carries the model and whether its door is down. */
    public static class Oven extends BaseEntityBlock {
        Oven(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, OPEN);
        }

        @Override
        @SuppressWarnings("deprecation")
        public RenderShape getRenderShape(BlockState st) {
            return RenderShape.ENTITYBLOCK_ANIMATED;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
            return new OvenTile(pos, st);
        }
    }

    /** The rest of the oven: invisible and solid. */
    public static class Part extends Block {
        Part(Properties p) {
            super(p);
        }

        @Override
        @SuppressWarnings("deprecation")
        public RenderShape getRenderShape(BlockState st) {
            return RenderShape.INVISIBLE;
        }

        @Override
        @SuppressWarnings("deprecation")
        public float getShadeBrightness(BlockState st, BlockGetter level, BlockPos pos) {
            return 1.0F;
        }

        @Override
        public boolean propagatesSkylightDown(BlockState st, BlockGetter level, BlockPos pos) {
            return true;
        }
    }

    private static final VoxelShape DOOR_NS = Block.box(0, 0, 6, 16, 16, 10), DOOR_EW = Block.box(6, 0, 0, 10, 16, 16);

    /** The front door, two blocks high: the lower carries the model, the upper only fills the doorway. Solid only when shut. */
    public static class Door extends BaseEntityBlock {
        Door(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, true).setValue(UPPER, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, OPEN, UPPER);
        }

        @Override
        @SuppressWarnings("deprecation")
        public RenderShape getRenderShape(BlockState st) {
            return st.getValue(UPPER) ? RenderShape.INVISIBLE : RenderShape.ENTITYBLOCK_ANIMATED;
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState st, BlockGetter level, BlockPos pos, CollisionContext c) {
            if (st.getValue(OPEN)) return Shapes.empty();
            return st.getValue(FACING).getAxis() == Direction.Axis.Z ? DOOR_NS : DOOR_EW;
        }

        @Override
        public boolean propagatesSkylightDown(BlockState st, BlockGetter level, BlockPos pos) {
            return true;
        }

        @Nullable
        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
            return st.getValue(UPPER) ? null : new DoorTile(pos, st);
        }

        @Nullable
        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState st, BlockEntityType<T> type) {
            return level.isClientSide || st.getValue(UPPER) ? null : createTickerHelper(type, DOOR_TILE.get(), Bakehouse::tick);
        }

        /** Knocking on the shut door: the baker comes to the grille, with medicine if there is any. */
        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState st, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (st.getValue(OPEN) || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (player instanceof ServerPlayer sp) {
                BlockPos lower = st.getValue(UPPER) ? pos.below() : pos;
                Keepers.Keeper k = keeper((ServerLevel) level, keeperSpot(lower, st.getValue(FACING)));
                if (k != null) Shutters.tried(k, sp, Islands.selling(sp, k.island));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    // ------------------------------------------------------------------ the animated models

    static void init() {}

    static final RegistryObject<BlockEntityType<OvenTile>> OVEN_TILE = ZoneGate.TILES.register("bakehouse_oven",
            () -> BlockEntityType.Builder.of(OvenTile::new, ModContent.BAKEHOUSE_OVEN.get()).build(null));
    static final RegistryObject<BlockEntityType<DoorTile>> DOOR_TILE = ZoneGate.TILES.register("bakehouse_door",
            () -> BlockEntityType.Builder.of(DoorTile::new, ModContent.BAKEHOUSE_DOOR.get()).build(null));

    private static final RawAnimation OVEN_OPEN = RawAnimation.begin().thenPlayAndHold("animation.bakehouse_oven.open");
    private static final RawAnimation OVEN_SHUT = RawAnimation.begin().thenPlayAndHold("animation.bakehouse_oven.shut");
    private static final RawAnimation DOOR_OPEN = RawAnimation.begin().thenPlayAndHold("animation.bakehouse_door.open");
    private static final RawAnimation DOOR_SHUT = RawAnimation.begin().thenPlayAndHold("animation.bakehouse_door.shut");

    public static class OvenTile extends BlockEntity implements GeoBlockEntity {
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

        OvenTile(BlockPos pos, BlockState st) {
            super(OVEN_TILE.get(), pos, st);
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar c) {
            c.add(new AnimationController<>(this, "oven", 0, s -> s.setAndContinue(getBlockState().getValue(OPEN) ? OVEN_OPEN : OVEN_SHUT)));
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return cache;
        }

        @Override
        public AABB getRenderBoundingBox() {
            return new AABB(worldPosition).inflate(2, 0, 2).expandTowards(0, 4, 0);
        }
    }

    public static class DoorTile extends BlockEntity implements GeoBlockEntity {
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

        DoorTile(BlockPos pos, BlockState st) {
            super(DOOR_TILE.get(), pos, st);
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar c) {
            c.add(new AnimationController<>(this, "door", 0, s -> s.setAndContinue(getBlockState().getValue(OPEN) ? DOOR_OPEN : DOOR_SHUT)));
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return cache;
        }

        @Override
        public AABB getRenderBoundingBox() {
            return new AABB(worldPosition).inflate(1, 0, 1).expandTowards(0, 2, 0);
        }
    }

    // ------------------------------------------------------------------ opening, shutting, putting out

    static BlockPos keeperSpot(BlockPos door, Direction front) {
        return door.relative(front.getOpposite(), DOOR_F);
    }

    @Nullable
    static Keepers.Keeper keeper(ServerLevel level, BlockPos s) {
        List<Keepers.Keeper> l = level.getEntitiesOfClass(Keepers.Keeper.class, new AABB(s).inflate(1.5, 1, 1.5));
        return l.isEmpty() ? null : l.get(0);
    }

    /** Twice a second, on the server: the door follows its keeper's hours. */
    private static void tick(Level level, BlockPos pos, BlockState st, DoorTile t) {
        if (!(level instanceof ServerLevel sl) || level.getGameTime() % 10 != 3) return;
        Direction front = st.getValue(FACING);
        BlockPos s = keeperSpot(pos, front);
        Keepers.Keeper k = keeper(sl, s);
        if (k == null) return;
        boolean open = k.shut() != Shutters.SHUT;
        if (open != st.getValue(OPEN)) {
            set(sl, pos, front, open);
            double x = pos.getX() + 0.5, y = pos.getY() + 1, z = pos.getZ() + 0.5;
            if (open) {
                sl.playSound(null, x, y, z, SoundEvents.WOODEN_DOOR_OPEN, SoundSource.BLOCKS, 0.9F, 0.7F);
            } else {
                sl.playSound(null, x, y, z, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.BLOCKS, 0.8F, 0.6F);
                sl.playSound(null, x, y, z, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1.0F, 0.55F);
            }
        }
        if (!open) putOut(sl, s, front, k);
    }

    private static void set(ServerLevel level, BlockPos door, Direction front, boolean open) {
        for (BlockPos q : new BlockPos[]{door, door.above()}) {
            BlockState st = level.getBlockState(q);
            if (st.is(ModContent.BAKEHOUSE_DOOR.get())) level.setBlock(q, st.setValue(OPEN, open), 3);
        }
        BlockPos oven = keeperSpot(door, front).relative(front, OVEN_F);
        BlockState st = level.getBlockState(oven);
        if (st.is(ModContent.BAKEHOUSE_OVEN.get())) level.setBlock(oven, st.setValue(OPEN, open), 3);
    }

    /** Anybody inside the shut bakehouse is put out on the step, facing away, with a word from the baker. */
    private static void putOut(ServerLevel level, BlockPos s, Direction front, Keepers.Keeper k) {
        BlockPos a = Shopfronts.at(s, front, -2, 0, -3), b = Shopfronts.at(s, front, 2, 7, DOOR_F - 1);
        AABB inside = new AABB(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()) + 1, b.getY() + 1, Math.max(a.getZ(), b.getZ()) + 1);
        BlockPos step = Shopfronts.at(s, front, 0, 0, STEP_F), beyond = Shopfronts.at(s, front, 0, -1, STEP_F + 1);
        // A nudge on down the path, but only if there is ground past the step to land on.
        double push = level.getBlockState(beyond).getCollisionShape(level, beyond).isEmpty() ? 0 : 0.45;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || p.isCreative() || !inside.contains(p.position())) continue;
            p.stopRiding();
            p.teleportTo(level, step.getX() + 0.5, step.getY(), step.getZ() + 0.5, front.toYRot(), p.getXRot());
            p.setDeltaMovement(front.getStepX() * push, push > 0 ? 0.25 : 0, front.getStepZ() * push);
            p.resetFallDistance();
            p.hurtMarked = true;
            p.displayClientMessage(Component.literal(k.island + ": ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(Shutters.evicted(k.look())).withStyle(ChatFormatting.WHITE)), true);
            level.playSound(null, step, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.BLOCKS, 0.5F, 0.8F);
        }
    }

    /** Client: whether this keeper stands in a place whose door does the shutting, so no shutter is drawn. */
    static boolean ownShutter(Keepers.Keeper k) {
        if (!"baker".equals(k.look())) return false;
        BlockPos s = k.blockPosition();
        for (Direction d : Direction.Plane.HORIZONTAL) if (k.level().getBlockState(s.relative(d, DOOR_F)).is(ModContent.BAKEHOUSE_DOOR.get())) return true;
        return false;
    }
}
