package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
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
 * The keeper runs it (Closings, 0.184.0). Laid out in the keeper's frame by Shopfronts.baker: the oven's block at f -3,
 * the door at f 4, the step at f 5. The other walk-ins have their doors here too, at the same distance: the Brewer's cask
 * lid and the Collector's vault door, round ones that hang outside and swing right back against the front.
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

        /** Knocking on the shut door: the keeper comes to the grille, with medicine if there is any. */
        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState st, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (st.getValue(OPEN) || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (player instanceof ServerPlayer sp) {
                Keepers.Keeper k = keeper((ServerLevel) level, pos.relative(st.getValue(FACING).getOpposite(), DOOR_F));
                if (k != null) Shutters.tried(k, sp, Islands.selling(sp, k.island));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    /** A piece of a shop's place that never moves (the stone roller, the archery butts, the posters), drawn the same way (0.184.0). */
    public static class Still extends Door {
        private final boolean solid;

        Still(Properties p, boolean solid) {
            super(p);
            this.solid = solid;
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState st, BlockGetter level, BlockPos pos, CollisionContext c) {
            return solid ? Shapes.block() : Shapes.empty();
        }

        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState st, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            return InteractionResult.PASS;
        }
    }

    // ------------------------------------------------------------------ the animated models

    static void init() {}

    static final RegistryObject<BlockEntityType<OvenTile>> OVEN_TILE = ZoneGate.TILES.register("bakehouse_oven",
            () -> BlockEntityType.Builder.of(OvenTile::new, ModContent.BAKEHOUSE_OVEN.get()).build(null));
    static final RegistryObject<BlockEntityType<DoorTile>> DOOR_TILE = ZoneGate.TILES.register("bakehouse_door",
            () -> BlockEntityType.Builder.of(DoorTile::new, ModContent.BAKEHOUSE_DOOR.get(), ModContent.CASK_DOOR.get(), ModContent.VAULT_DOOR.get(), ModContent.PIE_DOOR.get(),
                    ModContent.ROAD_BARRIER.get(), ModContent.BLANK_SHEET.get(), ModContent.MANTRAP_JAWS.get(), ModContent.WAGON_SIDE.get(), ModContent.COACH_DOOR.get(),
                    ModContent.STONE_ROLLER.get(), ModContent.ARCHERY_BUTT.get(), ModContent.WALL_POSTERS.get(),
                    ModContent.MUSHROOM_DOOR.get(), ModContent.WAX_DOOR.get(), ModContent.GLASSHOUSE_DOOR.get(), ModContent.BED_LEAVES.get(), ModContent.WELL_LID.get(),
                    ModContent.SHELL_DOOR.get(), ModContent.POOL_JAWS.get(),
                    ModContent.SLAG_DOOR.get(), ModContent.SCRAP_GATE.get(), ModContent.PERSON_MOULD.get(), ModContent.BOILER_HATCH.get(), ModContent.WALL_SHADOWS.get(),
                    ModContent.STEAM_HAMMER.get(), ModContent.STILL_COILS.get(), ModContent.OFFICE_DOOR.get(), ModContent.TOYBOX_LID.get(),
                    ModContent.WAKE_TABLE.get(), ModContent.PLOT_LILIES.get(), ModContent.TOMB_SLAB.get(), ModContent.GIBBET_ARM.get(), ModContent.GALLERY_CURTAIN.get(),
                    ModContent.DEATH_MASKS.get(), ModContent.COFFIN_RING.get(), ModContent.EMBALM_SHEETS.get(), ModContent.DIG_BOARDS.get(), ModContent.MOURNING_VEIL.get(),
                    ModContent.BURIAL_OVENS.get(), ModContent.ROOT_ARCH.get(), ModContent.LAST_BRICKS.get(), ModContent.RIB_ROOM.get(), ModContent.SAINT_SHRINE.get(),
                    ModContent.FIVE_JARS.get(), ModContent.SKULL_WALL.get(), ModContent.LIVERY_DOORS.get(), ModContent.LAST_OX.get(), ModContent.GREAT_CASK.get(),
                    ModContent.PASSING_BELL.get(), ModContent.GRAVE_HILL.get(), ModContent.WAX_ORGAN.get(), ModContent.KEPT_EYE.get(), ModContent.FAMILY_COAT.get(),
                    ModContent.PLANTED_ROW.get(), ModContent.CASTOFF_HUT.get(), ModContent.CLIPPED_GUESTS.get(), ModContent.NIGHT_SLUICE.get(),
                    ModContent.SHIFT_TIN.get(), ModContent.BODY_CRIB.get(), ModContent.CUT_OFFICE.get(), ModContent.IRON_RUNNER.get()).build(null));

    private static final RawAnimation OVEN_OPEN = RawAnimation.begin().thenPlayAndHold("animation.bakehouse_oven.open");
    private static final RawAnimation OVEN_SHUT = RawAnimation.begin().thenPlayAndHold("animation.bakehouse_oven.shut");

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
        /** Which door it is: its block's name, and its model's. */
        final String model;
        /** The steam hammer and the still: their "open" goes round and round while the shop is open. */
        private final boolean works;
        private final RawAnimation open, shut;
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

        DoorTile(BlockPos pos, BlockState st) {
            super(DOOR_TILE.get(), pos, st);
            model = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(st.getBlock()).getPath();
            // The steam hammer thumps and the still steams for as long as the shop is open.
            works = model.equals("steam_hammer") || model.equals("still_coils");
            open = works ? RawAnimation.begin().thenLoop("animation." + model + ".open") : RawAnimation.begin().thenPlayAndHold("animation." + model + ".open");
            shut = RawAnimation.begin().thenPlayAndHold("animation." + model + ".shut");
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar c) {
            c.add(new AnimationController<>(this, "door", 0, s -> {
                boolean now = getBlockState().getValue(OPEN);
                seenOpen |= now;
                if (found == null) found = now;
                moved |= now != found;
                // Come upon already shut (or open), it is so: it does not do it again for you. 0.190.0: but a loop (the
                // hammer, the still, open) is never hurried: at 1000 times the speed the hammer thumped every frame.
                s.getController().setAnimationSpeed(moved || (works && now) ? 1 : 1000);
                return s.setAndContinue(now ? open : shut);
            }).setSoundKeyframeHandler(e -> {
                if (model.equals("steam_hammer")) thump();
                else if (seenOpen) clap(e.getKeyframeData().getSound());
            }));
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return cache;
        }

        /** Client: it has been open while somebody was near. One that comes into sight already shut makes no noise about it. */
        private boolean seenOpen, moved;
        /** Client: how it was when it came into sight. */
        private Boolean found;

        /** 0.185.0: what a destination's shop does as it shuts: the Livery's doors drop, the ox kneels, the cask's end comes round. */
        private void clap(String what) {
            net.minecraft.sounds.SoundEvent sound = switch (what) {
                case "knees", "belly", "chin" -> net.minecraft.sounds.SoundEvents.RAVAGER_STEP;
                case "roll" -> net.minecraft.sounds.SoundEvents.BARREL_OPEN;
                case "knock", "cork" -> net.minecraft.sounds.SoundEvents.BARREL_CLOSE;
                case "lower", "winch" -> net.minecraft.sounds.SoundEvents.CHAIN_STEP;
                case "toll" -> net.minecraft.sounds.SoundEvents.BELL_BLOCK;
                case "haul", "earth" -> net.minecraft.sounds.SoundEvents.ROOTED_DIRT_BREAK;
                case "hush" -> net.minecraft.sounds.SoundEvents.CANDLE_EXTINGUISH;
                case "snap" -> net.minecraft.sounds.SoundEvents.WOOD_BREAK;
                case "lid" -> net.minecraft.sounds.SoundEvents.SLIME_BLOCK_FALL;
                case "cloth" -> net.minecraft.sounds.SoundEvents.WOOL_PLACE;
                case "button" -> net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_GOLD;
                case "bones" -> net.minecraft.sounds.SoundEvents.SKELETON_STEP;
                case "stir" -> net.minecraft.sounds.SoundEvents.CROP_BREAK;
                case "rail" -> net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_CHAIN;
                case "wet" -> net.minecraft.sounds.SoundEvents.SLIME_SQUISH_SMALL;
                case "snip" -> net.minecraft.sounds.SoundEvents.SHEEP_SHEAR;
                case "drop" -> net.minecraft.sounds.SoundEvents.GRASS_FALL;
                case "leaves" -> net.minecraft.sounds.SoundEvents.AZALEA_LEAVES_PLACE;
                case "gate" -> net.minecraft.sounds.SoundEvents.IRON_DOOR_CLOSE;
                case "fill" -> net.minecraft.sounds.SoundEvents.BUCKET_EMPTY;
                case "bubbles" -> net.minecraft.sounds.SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT;
                case "key" -> net.minecraft.sounds.SoundEvents.GRINDSTONE_USE;
                case "lidshut", "signal" -> net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_CLOSE;
                case "bang" -> net.minecraft.sounds.SoundEvents.ZOMBIE_ATTACK_IRON_DOOR;
                case "drawer" -> net.minecraft.sounds.SoundEvents.CHEST_CLOSE;
                case "creak" -> net.minecraft.sounds.SoundEvents.CHEST_OPEN;
                case "shutter" -> net.minecraft.sounds.SoundEvents.PISTON_EXTEND;
                case "train" -> net.minecraft.sounds.SoundEvents.RAVAGER_ROAR;
                case "molten" -> net.minecraft.sounds.SoundEvents.BUCKET_EMPTY_LAVA;
                case "quench" -> net.minecraft.sounds.SoundEvents.LAVA_EXTINGUISH;
                case "groan" -> net.minecraft.sounds.SoundEvents.IRON_GOLEM_DAMAGE;
                default -> net.minecraft.sounds.SoundEvents.WOODEN_TRAPDOOR_CLOSE;
            };
            if (what.startsWith("pipe")) sound = net.minecraft.sounds.SoundEvents.NOTE_BLOCK_DIDGERIDOO.value();   // down the scale, one to a pipe
            float pitch = what.startsWith("pipe") ? 1.2F - 0.1F * (what.charAt(4) - '0') : what.equals("button") || what.equals("snap") ? 1.0F : what.equals("cork") ? 1.3F : what.equals("chin") ? 0.8F : 0.55F;
            if (level != null && level.isClientSide)
                level.playLocalSound(worldPosition.getX() + 0.5, worldPosition.getY() + 1.5, worldPosition.getZ() + 0.5, sound, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, pitch + level.random.nextFloat() * 0.1F, false);
        }

        /** Client: when the hammer last came down. */
        private long thumped = -100;

        /** The hammer comes down on him (0.190.0: twice a second at the most, whatever the animation does). */
        private void thump() {
            if (level == null || !level.isClientSide || level.getGameTime() - thumped < 10) return;
            thumped = level.getGameTime();
            level.playLocalSound(worldPosition.getX() + 0.5, worldPosition.getY() + 2, worldPosition.getZ() + 0.5, net.minecraft.sounds.SoundEvents.ANVIL_LAND, net.minecraft.sounds.SoundSource.BLOCKS, 0.3F, 0.5F, false);
        }

        @Override
        public AABB getRenderBoundingBox() {
            return new AABB(worldPosition).inflate(5, 0, 5).expandTowards(0, model.equals("gallery_curtain") ? -4 : 7, 0);
        }
    }

    @Nullable
    static Keepers.Keeper keeper(ServerLevel level, BlockPos s) {
        List<Keepers.Keeper> l = level.getEntitiesOfClass(Keepers.Keeper.class, new AABB(s).inflate(1.5, 1, 1.5));
        return l.isEmpty() ? null : l.get(0);
    }
}
