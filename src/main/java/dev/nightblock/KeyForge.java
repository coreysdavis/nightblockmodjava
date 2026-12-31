package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.Set;
import java.util.UUID;

/**
 * The Crypt's key machine, the Skull Key Crucible (0.187.0), in the hall at the foot of the stairs: a steel skull like the
 * ones on the skull doors, its crown sawn off to melt copper in. Hold F: it opens its jaw and pours a Skull Key into the
 * mould below. Nine copper ingots a key, or one block of copper however green it has gone; the first of a run is free, the
 * copper already molten when somebody first comes down.
 *
 * And what the skull doors ask (door): a key each, in a Crypt with one of these standing in it. In a Crypt begun before
 * 0.187.0, or while the Coil has eaten the machine, they open at a touch as they did. From behind, a door always opens.
 */
final class KeyForge {
    private KeyForge() {}

    static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** The run's free key is still in it, molten. */
    static final BooleanProperty LOADED = BooleanProperty.create("loaded");
    /** Ticks from the lever to the key in the hand (tools/keyforge/keyforge_spec.py, "cast"). */
    private static final int CAST = 112;

    private static final Set<Item> BLOCK = Set.of(Items.COPPER_BLOCK, Items.EXPOSED_COPPER, Items.WEATHERED_COPPER, Items.OXIDIZED_COPPER,
            Items.WAXED_COPPER_BLOCK, Items.WAXED_EXPOSED_COPPER, Items.WAXED_WEATHERED_COPPER, Items.WAXED_OXIDIZED_COPPER);

    // ------------------------------------------------------------------ its blocks

    /** The middle block of the bottom row: it carries the animated model (GeckoLib). */
    public static class Machine extends BaseEntityBlock {
        Machine(Properties props) {
            super(props);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LOADED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, LOADED);
        }

        @Override
        @SuppressWarnings("deprecation")
        public RenderShape getRenderShape(BlockState st) {
            return RenderShape.ENTITYBLOCK_ANIMATED;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
            return new Tile(pos, st);
        }

        @Nullable
        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState st, BlockEntityType<T> type) {
            return !level.isClientSide && type == TILE.get() ? (l, p, s, be) -> ((Tile) be).tick((ServerLevel) l) : null;
        }

        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState st, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            return pull(level, pos, player, hand);
        }
    }

    /** The rest of its three by three by three: invisible and solid. */
    public static class Part extends Block {
        Part(Properties props) {
            super(props);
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

        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState st, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            return pull(level, pos, player, hand);
        }
    }

    static boolean is(BlockState st) {
        return st.getBlock() instanceof Machine || st.getBlock() instanceof Part;
    }

    /** Touch the class so its block entity type is registered (with ZoneGate's). */
    static void init() {}

    static final RegistryObject<BlockEntityType<Tile>> TILE = ZoneGate.TILES.register("key_forge",
            () -> BlockEntityType.Builder.of(Tile::new, ModContent.KEY_FORGE.get()).build(null));

    private static final RawAnimation FULL = RawAnimation.begin().thenLoop("animation.key_forge.full");
    private static final RawAnimation EMPTY = RawAnimation.begin().thenLoop("animation.key_forge.empty");
    private static final RawAnimation POUR = RawAnimation.begin().thenPlay("animation.key_forge.cast");
    private static final RawAnimation PAID = RawAnimation.begin().thenPlay("animation.key_forge.cast_paid");

    /** It keeps a key that is being poured through a restart: the copper is gone already. */
    public static class Tile extends BlockEntity implements GeoBlockEntity {
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
        private int left;
        private boolean paid;
        @Nullable
        private UUID who;

        Tile(BlockPos pos, BlockState st) {
            super(TILE.get(), pos, st);
        }

        boolean busy() {
            return left > 0;
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            controllers.add(new AnimationController<>(this, "work", 0, state -> state.setAndContinue(getBlockState().getValue(LOADED) ? FULL : EMPTY))
                    .triggerableAnim("cast", POUR).triggerableAnim("cast_paid", PAID));
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return cache;
        }

        @Override
        public AABB getRenderBoundingBox() {
            return new AABB(worldPosition).inflate(2, 0, 2).expandTowards(0, 4, 0);
        }

        @Override
        protected void saveAdditional(CompoundTag t) {
            super.saveAdditional(t);
            if (left <= 0) return;
            t.putInt("left", left);
            t.putBoolean("paid", paid);
            if (who != null) t.putUUID("who", who);
        }

        @Override
        public void load(CompoundTag t) {
            super.load(t);
            left = t.getInt("left");
            paid = t.getBoolean("paid");
            who = t.hasUUID("who") ? t.getUUID("who") : null;
        }

        void start(ServerPlayer p, boolean pays) {
            left = CAST;
            paid = pays;
            who = p.getUUID();
            setChanged();
            triggerAnim("work", pays ? "cast_paid" : "cast");
        }

        void tick(ServerLevel level) {
            if (left <= 0) return;
            left--;
            setChanged();
            int t = CAST - left;
            Direction f = getBlockState().getValue(FACING);
            Vec3 c = Vec3.atBottomCenterOf(worldPosition), mould = c.add(f.getStepX() * 0.72, 1.2, f.getStepZ() * 0.72);
            switch (t) {
                case 2 -> {
                    sound(level, SoundEvents.LEVER_CLICK, 1.0F, 0.6F);
                    sound(level, SoundEvents.CHAIN_PLACE, 1.0F, 0.6F);
                }
                case 10, 13, 17 -> {
                    if (paid) sound(level, SoundEvents.COPPER_HIT, 1.2F, 0.6F + t * 0.02F);
                }
                case 24 -> sound(level, SoundEvents.BUCKET_FILL_LAVA, 0.9F, 0.7F);
                case 31 -> {
                    sound(level, SoundEvents.IRON_DOOR_OPEN, 1.2F, 0.5F);
                    sound(level, SoundEvents.WITHER_SKELETON_AMBIENT, 1.2F, 0.5F);
                }
                case 38 -> sound(level, SoundEvents.BUCKET_EMPTY_LAVA, 1.2F, 0.6F);
                case 68 -> {
                    sound(level, SoundEvents.BONE_BLOCK_BREAK, 1.2F, 0.6F);
                    sound(level, SoundEvents.LAVA_EXTINGUISH, 0.8F, 0.8F);
                }
                case 90 -> sound(level, SoundEvents.ANVIL_LAND, 0.4F, 1.5F);
                default -> {}
            }
            if (t >= 38 && t < 66) {
                if (t % 4 == 0) level.sendParticles(ParticleTypes.LAVA, mould.x, mould.y, mould.z, 1, 0.15, 0, 0.15, 0);
                if (t % 9 == 0) sound(level, SoundEvents.LAVA_POP, 0.9F, 0.7F);
            }
            if (t >= 66 && t < 90 && t % 2 == 0) level.sendParticles(ParticleTypes.CLOUD, mould.x, mould.y, mould.z, 2, 0.3, 0.05, 0.15, 0.02);
            if (left > 0) return;
            // Theirs who pulled the lever, if they stayed; else it lies before the machine for anybody.
            ItemStack key = new ItemStack(ModContent.SKULL_KEY.get());
            ServerPlayer p = who == null ? null : level.getServer().getPlayerList().getPlayer(who);
            boolean near = p != null && p.serverLevel() == level && p.isAlive() && !p.isSpectator() && p.distanceToSqr(c) < 12 * 12;
            if (near) level.playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6F, 0.8F);
            if (near && p.getInventory().add(key)) {
                Game.tell(p, "A Skull Key. It opens one skull door.", ChatFormatting.GOLD);
                return;
            }
            Vec3 out = c.add(f.getStepX() * 2.0, 0.6, f.getStepZ() * 2.0);
            ItemEntity it = new ItemEntity(level, out.x, out.y, out.z, key, 0, 0.1, 0);
            it.setUnlimitedLifetime();
            level.addFreshEntity(it);
        }

        private void sound(ServerLevel level, SoundEvent s, float volume, float pitch) {
            level.playSound(null, worldPosition.above(), s, SoundSource.BLOCKS, volume, pitch);
        }
    }

    // ------------------------------------------------------------------ the build

    /** Puts it up round at (the middle of its three by three, at floor level), its front facing f. A bit over three blocks high. */
    static void build(ServerLevel level, GameState gs, BlockPos at, Direction f, String place) {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = 0; y <= 2; y++) {
            boolean model = x == 0 && y == 0 && z == 0;
            level.setBlock(at.offset(x, y, z), model ? ModContent.KEY_FORGE.get().defaultBlockState().setValue(FACING, f).setValue(LOADED, !gs.keyMade)
                    : ModContent.KEY_FORGE_PART.get().defaultBlockState(), 3);
        }
        Areas.addRun(level.getServer(), place + " key machine", at.offset(-1, 0, -1), at.offset(1, 3, 1));
        gs.keyForge = at.asLong();
        gs.setDirty();
        Nightblock.LOG.info("Nightblock: the Skull Key Crucible built at {} in {}, facing {}, {}", at.toShortString(), place, f, gs.keyMade ? "empty" : "loaded");
    }

    /** Whether this run has one that still stands. */
    static boolean stands(ServerLevel level, GameState gs) {
        return gs.keyForge != 0 && level.getBlockState(BlockPos.of(gs.keyForge)).getBlock() instanceof Machine;
    }

    @Nullable
    private static BlockPos machineOf(Level level, BlockPos pos) {
        for (BlockPos q : BlockPos.betweenClosed(pos.offset(-1, -2, -1), pos.offset(1, 0, 1)))
            if (level.getBlockState(q).getBlock() instanceof Machine) return q.immutable();
        return null;
    }

    // ------------------------------------------------------------------ using it

    private static int ingots() {
        return Math.max(1, NbConfig.settings.keyCopper);
    }

    private static boolean pays(Player p) {
        return p.isCreative() || p.getInventory().countItem(Items.COPPER_INGOT) >= ingots() || p.getInventory().hasAnyOf(BLOCK);
    }

    private static InteractionResult pull(Level level, BlockPos pos, Player player, InteractionHand hand) {
        if (!level.isClientSide && hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer sp) {
            BlockPos m = machineOf(level, pos);
            if (m != null && level.getBlockEntity(m) instanceof Tile t && !t.busy() && Hold.press(sp, m)) {
                use(sp, m, t);
                Hold.after(sp);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void use(ServerPlayer p, BlockPos m, Tile tile) {
        ServerLevel level = p.serverLevel();
        GameState gs = GameState.get(level);
        GameState.RunPlayer rp = gs.players.get(p.getUUID());
        if (p.isSpectator() || rp != null && rp.downed) return;
        BlockState st = level.getBlockState(m);
        boolean free = st.getValue(LOADED);
        if (!free && !pays(p)) {
            Machines.refuse(p, "A Skull Key takes " + ingots() + " copper ingots, or a block of copper." + short_(p));
            return;
        }
        if (!Hold.ready(p, new ItemStack(ModContent.SKULL_KEY.get()))) return;
        if (free) {
            gs.keyMade = true;
            gs.setDirty();
            level.setBlock(m, st.setValue(LOADED, false), 3);
        } else if (!p.isCreative()) take(p);
        Vec3 c = Vec3.atBottomCenterOf(m);
        if (!free) level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.COPPER_INGOT)), c.x, c.y + 2.9, c.z, 10, 0.3, 0.1, 0.3, 0.05);
        tile.start(p, !free);
    }

    private static String short_(ServerPlayer p) {
        int n = p.getInventory().countItem(Items.COPPER_INGOT);
        return n == 0 && p.getInventory().countItem(Items.RAW_COPPER) > 0 ? " Smelt that raw copper first." : " You have " + n + " ingot" + (n == 1 ? "." : "s.");
    }

    /** Ingots first, unless it is a block they hold out to it. */
    private static void take(ServerPlayer p) {
        ItemStack held = p.getMainHandItem();
        if (BLOCK.contains(held.getItem())) held.shrink(1);
        else if (p.getInventory().countItem(Items.COPPER_INGOT) >= ingots())
            net.minecraft.world.ContainerHelper.clearOrCountMatchingItems(p.getInventory(), st -> st.is(Items.COPPER_INGOT), ingots(), false);
        else net.minecraft.world.ContainerHelper.clearOrCountMatchingItems(p.getInventory(), st -> BLOCK.contains(st.getItem()), 1, false);
        p.inventoryMenu.broadcastChanges();
    }

    // ------------------------------------------------------------------ what it says when looked at

    static String hint(ServerPlayer p, BlockPos pos) {
        BlockPos m = machineOf(p.level(), pos);
        if (m == null) return "Skull Key Crucible";
        if (p.level().getBlockEntity(m) instanceof Tile t && t.busy()) return "The Skull Key is being poured...";
        if (p.level().getBlockState(m).getValue(LOADED)) return "The copper is already molten: hold F to pour a Skull Key";
        return "Skull Key: " + ingots() + " copper ingots or a copper block" + (pays(p) ? ": hold F" : "." + short_(p));
    }

    static void ring(ServerPlayer p, BlockPos pos) {
        BlockPos m = machineOf(p.level(), pos);
        if (m == null || p.level().getBlockEntity(m) instanceof Tile t && t.busy()) return;
        Hold.look(p, new ItemStack(ModContent.SKULL_KEY.get()), p.level().getBlockState(m).getValue(LOADED) || pays(p));
    }

    // ------------------------------------------------------------------ the doors

    /** Whether the door at m keeps this player out until they have a key: not from behind, so nobody is ever shut in. */
    private static boolean locked(ServerPlayer p, BlockPos m, BlockState st) {
        GameState gs = GameState.get(p.serverLevel());
        if (!NbConfig.settings.keyForge || !Dungeon.under(gs, m) || !stands(p.serverLevel(), gs)) return false;
        Direction f = st.getValue(Props.PropBlock.FACING);
        return (p.getX() - m.getX() - 0.5) * f.getStepX() + (p.getZ() - m.getZ() - 0.5) * f.getStepZ() > 0;
    }

    /** Somebody tries a shut skull door. */
    static void door(ServerPlayer p, BlockPos m, BlockState st) {
        ServerLevel level = p.serverLevel();
        GameState.RunPlayer rp = GameState.get(level).players.get(p.getUUID());
        if (p.isSpectator() || rp != null && rp.downed) return;
        boolean key = locked(p, m, st);
        if (key && !p.isCreative() && !p.getInventory().hasAnyOf(Set.of(ModContent.SKULL_KEY.get()))) {
            level.playSound(null, m.above(), SoundEvents.CHAIN_HIT, SoundSource.BLOCKS, 1.0F, 0.6F);
            Machines.refuse(p, wants(p));
            return;
        }
        if (!CryptDoors.open(level, m) || !key) return;
        if (!p.isCreative()) net.minecraft.world.ContainerHelper.clearOrCountMatchingItems(p.getInventory(), s -> s.is(ModContent.SKULL_KEY.get()), 1, false);
        level.blockEvent(m, st.getBlock(), CryptDoors.KEYED, 0);
        level.playSound(null, m.above(), SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 1.4F, 0.6F);
    }

    private static String wants(ServerPlayer p) {
        GameState gs = GameState.get(p.serverLevel());
        return "This skull door wants a Skull Key. " + (gs.keyMade ? "The crucible in the entrance hall makes one from " + ingots() + " copper ingots or a block of copper."
                : "The crucible in the entrance hall has the copper in it already: hold F at it.");
    }

    /** What a shut skull door says when looked at, or null for anything else. */
    @Nullable
    static String doorHint(ServerPlayer p, BlockPos pos) {
        BlockPos m = Props.masterOf(p.serverLevel(), pos);
        if (m == null) return null;
        BlockState st = p.level().getBlockState(m);
        if (!(st.getBlock() instanceof CryptDoors.Door d) || !d.name.equals(CryptDoors.SKULL) || st.getValue(CryptDoors.PHASE) != CryptDoors.SHUT) return null;
        if (!locked(p, m, st)) return "Skull door: press F to open it";
        return p.isCreative() || p.getInventory().hasAnyOf(Set.of(ModContent.SKULL_KEY.get())) ? "Skull door: press F to use your Skull Key" : "Locked. Pour a Skull Key at the crucible in the entrance hall";
    }
}
