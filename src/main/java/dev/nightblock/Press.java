package dev.nightblock;

import dev.nightblock.NbConfig.WeaponDef;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Cartridge Presses (0.183.0): ingots in, ammo out. Copper's stands in one corner room of the Crypt, iron's in the
 * Foundry's Casting Hall, gold's by the Cemetery's Chapel of Rest, diamond's at the Sunken Garden's Pump House (markers
 * in their maps); the dearer the metal, the more a stamp gives. They are one machine, painted for its zone. One animated model three
 * blocks by three (made in Blender, tools/press), built the way the Foundry's Grinder is: a model block in the middle of
 * the bottom row and invisible solid parts round it. Hold F at it with a gun in your hands (that gun is fed) or with
 * copper in them (the emptiest gun you carry is): the screw winds the ram up, the skull's eyes light, it slams down, and
 * rounds roll out into the coffin. Each stamp takes its Metal's cost, from anywhere in the pack, and gives its share
 * of a full reserve. Keep holding and it keeps stamping. It works day and night: metal is what it costs.
 */
final class Press {
    private Press() {}

    static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    /** What a press eats. The settings hold what a stamp takes, and the share of a full reserve it gives. */
    enum Metal implements StringRepresentable {
        COPPER("copper", "copper ingot", Items.COPPER_INGOT, Items.RAW_COPPER),
        IRON("iron", "iron ingot", Items.IRON_INGOT, Items.RAW_IRON),
        GOLD("gold", "gold ingot", Items.GOLD_INGOT, Items.RAW_GOLD),
        DIAMOND("diamond", "diamond", Items.DIAMOND, null);

        final String id, one;
        final Item item;
        @Nullable
        final Item raw;

        Metal(String id, String one, Item item, @Nullable Item raw) {
            this.id = id;
            this.one = one;
            this.item = item;
            this.raw = raw;
        }

        @Override
        public String getSerializedName() {
            return id;
        }

        /** How many one stamp takes. */
        int per() {
            var s = NbConfig.settings;
            return Math.max(1, switch (this) {
                case COPPER -> s.pressCopper;
                case IRON -> s.pressIron;
                case GOLD -> s.pressGold;
                case DIAMOND -> s.pressDiamond;
            });
        }

        double share() {
            var s = NbConfig.settings;
            return Math.max(0.01, Math.min(1, switch (this) {
                case COPPER -> s.pressShare;
                case IRON -> s.pressIronShare;
                case GOLD -> s.pressGoldShare;
                case DIAMOND -> s.pressDiamondShare;
            }));
        }

        String count(int n) {
            return n + " " + one + (n == 1 ? "" : "s");
        }

        static Metal of(String id) {
            for (Metal m : values()) if (m.id.equalsIgnoreCase(id)) return m;
            return COPPER;
        }
    }

    static final EnumProperty<Metal> METAL = EnumProperty.create("metal", Metal.class);

    // ------------------------------------------------------------------ its blocks

    /** The middle block of the bottom row: it carries the animated model (GeckoLib). */
    public static class Machine extends BaseEntityBlock {
        Machine(Properties props) {
            super(props);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(METAL, Metal.COPPER));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, METAL);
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

        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState st, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            return press(level, pos, player);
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
            return press(level, pos, player);
        }
    }

    static boolean is(BlockState st) {
        return st.getBlock() instanceof Machine || st.getBlock() instanceof Part;
    }

    /** Touch the class so its block entity type is registered (with ZoneGate's). */
    static void init() {}

    static final RegistryObject<BlockEntityType<Tile>> TILE = ZoneGate.TILES.register("press",
            () -> BlockEntityType.Builder.of(Tile::new, ModContent.PRESS.get()).build(null));

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.press.idle");
    private static final RawAnimation WIND = RawAnimation.begin().thenPlay("animation.press.wind");
    private static final RawAnimation SLAM = RawAnimation.begin().thenPlay("animation.press.slam");
    private static final RawAnimation EMPTY = RawAnimation.begin().thenLoop("animation.press.empty");
    private static final RawAnimation ROLL = RawAnimation.begin().thenPlay("animation.press.roll");

    /** Two controllers, so that rounds still roll out while the ram is already winding up for the next stamp. */
    public static class Tile extends BlockEntity implements GeoBlockEntity {
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

        Tile(BlockPos pos, BlockState st) {
            super(TILE.get(), pos, st);
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            controllers.add(new AnimationController<>(this, "ram", 2, state -> state.setAndContinue(IDLE))
                    .triggerableAnim("wind", WIND).triggerableAnim("slam", SLAM));
            controllers.add(new AnimationController<>(this, "rounds", 0, state -> state.setAndContinue(EMPTY)).triggerableAnim("roll", ROLL));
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

    private static InteractionResult press(Level level, BlockPos pos, Player player) {
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            // Every part of it is one machine: a hold goes on when the eye slides from one block of it to the next.
            BlockPos m = machineOf(sp.serverLevel(), pos);
            if (m != null && level.getGameTime() >= REST.getOrDefault(sp.getUUID(), 0L) && Hold.press(sp, m)) {
                use(sp, m);
                Hold.after(sp);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    // ------------------------------------------------------------------ the build

    /** Puts it up round at (the middle of its three by three, at floor level), its front facing f. It is four blocks high. */
    static void build(ServerLevel level, GameState gs, BlockPos at, Direction f, String place, Metal metal) {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = 0; y <= 2; y++) {
            boolean model = x == 0 && y == 0 && z == 0;
            level.setBlock(at.offset(x, y, z), model ? ModContent.PRESS.get().defaultBlockState().setValue(FACING, f).setValue(METAL, metal)
                    : ModContent.PRESS_PART.get().defaultBlockState(), 3);
        }
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {                     // its top stands above: keep it clear
            if (!level.getBlockState(at.offset(x, 3, z)).isAir()) level.setBlock(at.offset(x, 3, z), Blocks.AIR.defaultBlockState(), 3);
            if (level.getBlockState(at.offset(x, -1, z)).isAir()) level.setBlock(at.offset(x, -1, z), Blocks.STONE_BRICKS.defaultBlockState(), 3);
        }
        Areas.addRun(level.getServer(), place + " cartridge press", at.offset(-1, 0, -1), at.offset(1, 3, 1));
        gs.presses.add(at.asLong());
        gs.setDirty();
        Nightblock.LOG.info("Nightblock: the Cartridge Press ({}) built at {} in {}, facing {}", metal.id, at.toShortString(), place, f);
    }

    /** The news that one has come, marked on the map. where: "in a side room of the Crypt". */
    static void news(ServerLevel level, BlockPos at, Metal m, String where) {
        Notices.all(level, Notices.card(m.item, ChatFormatting.GOLD, Character.toUpperCase(m.id.charAt(0)) + m.id.substring(1) + " Cartridge Press", "It turns " + m.one + "s into ammo.",
                "A Cartridge Press stands " + where + ". Hold F at it: " + m.count(m.per()) + " a stamp, and rounds for your gun.").map().at(at));
    }

    /** Whether one for this metal still stands: the Coil can eat the piece of the Crypt it was in, and then the next piece gets another. */
    static boolean stands(ServerLevel level, GameState gs, Metal metal) {
        if (gs.presses.removeIf(l -> !(level.getBlockState(BlockPos.of(l)).getBlock() instanceof Machine))) gs.setDirty();
        return gs.presses.stream().anyMatch(l -> metalAt(level, BlockPos.of(l)) == metal);
    }

    private static Metal metalAt(ServerLevel level, BlockPos m) {
        BlockState st = level.getBlockState(m);
        return st.getBlock() instanceof Machine ? st.getValue(METAL) : Metal.COPPER;
    }

    /** The model block of the press this block belongs to, or null. */
    @Nullable
    private static BlockPos machineOf(ServerLevel level, BlockPos pos) {
        for (BlockPos q : BlockPos.betweenClosed(pos.offset(-1, -2, -1), pos.offset(1, 0, 1)))
            if (level.getBlockState(q).getBlock() instanceof Machine) return q.immutable();
        return null;
    }

    // ------------------------------------------------------------------ using it

    /** A stamp still to be heard: the ram lands a moment after it is let go, and the rounds rattle out after that. */
    private record Beat(BlockPos at, Direction f, Metal metal, long due, int part) {}

    private static final List<Beat> BEATS = new ArrayList<>();
    private static final int LANDS = 3, ROUNDS = 4;
    /** Until when F does nothing for a player who has just stamped: the ram lands and lifts before it winds up again. */
    private static final Map<UUID, Long> REST = new HashMap<>();
    private static final int LIFTS = 12;

    static void reset() {
        BEATS.clear();
        REST.clear();
    }

    private static int have(ServerPlayer p, Metal m) {
        return p.getInventory().countItem(m.item);
    }

    private static boolean gun(ItemStack st) {
        WeaponDef def = Weapons.of(st);
        return def != null && def.reserveAmmo > 0 && st.getTag() != null && !st.getTag().getBoolean(Weapons.TAG_FALLBACK)
                && def.ammoTag != null && !def.ammoTag.isEmpty() && most(st, def) > 0;
    }

    private static int most(ItemStack st, WeaponDef def) {
        return GunMods.reserve(st, def);
    }

    private static int room(ItemStack st) {
        WeaponDef def = Weapons.of(st);
        return Math.max(0, most(st, def) - st.getTag().getInt(def.ammoTag));
    }

    /** The gun it feeds: the one in hand, or else the emptiest one carried. Empty: no gun at all. */
    private static ItemStack fed(ServerPlayer p) {
        ItemStack held = p.getMainHandItem();
        if (gun(held)) return held;
        ItemStack best = ItemStack.EMPTY;
        double least = 2;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (!gun(st)) continue;
            double full = 1 - room(st) / (double) most(st, Weapons.of(st));
            if (full < least) {
                least = full;
                best = st;
            }
        }
        return best;
    }

    /** Rounds one stamp gives this gun. */
    private static int stamp(ItemStack st, Metal m) {
        return Math.min(room(st), Math.max(1, (int) Math.ceil(most(st, Weapons.of(st)) * m.share())));
    }

    /** Why it will not stamp for this player now, or null when it will. */
    @Nullable
    private static String refusal(ServerPlayer p, ItemStack to, Metal m) {
        if (to.isEmpty()) return "The Cartridge Press makes ammo for guns, and you carry none.";
        if (room(to) == 0) return to == p.getMainHandItem() ? "Your " + Weapons.displayName(to) + " is full." : "Every gun you carry is full.";
        int have = have(p, m);
        if (have < m.per() && !p.isCreative()) return have == 0 && m.raw != null && p.getInventory().countItem(m.raw) > 0
                ? "This Cartridge Press wants " + m.one + "s. Smelt that raw " + m.id + " first."
                : "This Cartridge Press wants " + m.count(m.per()) + " a stamp. You have " + have + ".";
        return null;
    }

    private static void use(ServerPlayer p, BlockPos m) {
        ServerLevel level = p.serverLevel();
        GameState.RunPlayer rp = GameState.get(level).players.get(p.getUUID());
        if (p.isSpectator() || rp != null && rp.downed) return;
        ItemStack to = fed(p);
        Metal metal = metalAt(level, m);
        String no = refusal(p, to, metal);
        if (no != null) {
            Machines.refuse(p, no);
            return;
        }
        Tile tile = level.getBlockEntity(m) instanceof Tile t ? t : null;
        int need = NbConfig.settings.holdToBuyTicks;
        if (need > 0 && Hold.progress(p, need) == 0) {                                // the hold has just begun
            if (tile != null) tile.triggerAnim("ram", "wind");
            level.playSound(null, m, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.8F, 0.6F);
        }
        if (!Hold.ready(p, new ItemStack(ModContent.AMMO_CACHE.get()))) return;
        if (!p.isCreative()) ContainerHelper.clearOrCountMatchingItems(p.getInventory(), st -> st.is(metal.item), metal.per(), false);
        WeaponDef def = Weapons.of(to);
        CompoundTag t = to.getTag();
        int give = stamp(to, metal), most = most(to, def);
        Weapons.belt(to);
        t.putInt(def.ammoTag, t.getInt(def.ammoTag) + give);
        if (def.maxAmmoTag != null && !def.maxAmmoTag.isEmpty()) t.putInt(def.maxAmmoTag, most);
        if (tile != null) {
            tile.triggerAnim("ram", "slam");
            tile.triggerAnim("rounds", "roll");
        }
        Direction f = level.getBlockState(m).getValue(FACING);
        long now = level.getGameTime();
        BEATS.add(new Beat(m, f, metal, now + LANDS, 0));
        for (int i = 1; i <= ROUNDS; i++) BEATS.add(new Beat(m, f, metal, now + LANDS + 3 + i * 3, i));
        boolean full = room(to) == 0;
        Game.tell(p, Weapons.displayName(to) + ": +" + give + " rounds" + (full ? ", full." : " (" + t.getInt(def.ammoTag) + " of " + most + ")."),
                full ? ChatFormatting.GREEN : ChatFormatting.GOLD);
        REST.put(p.getUUID(), now + LIFTS);
        if (refusal(p, fed(p), metal) == null) Hold.forget(p);                               // still held: it winds up again
    }

    /** Every tick: the thump when the ram lands, then the rounds rattling down the chute. */
    static void tick(ServerLevel level) {
        if (BEATS.isEmpty()) return;
        long now = level.getGameTime();
        BEATS.removeIf(b -> {
            if (now < b.due) return false;
            if (now - b.due > 40) return true;
            Vec3 c = Vec3.atBottomCenterOf(b.at);
            if (b.part == 0) {
                level.playSound(null, b.at, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.7F, 0.55F);
                level.playSound(null, b.at, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.9F, 0.6F);
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(b.metal.item)), c.x, c.y + 1.45, c.z, 14, 0.35, 0.05, 0.35, 0.09);
                level.sendParticles(ParticleTypes.LAVA, c.x, c.y + 1.45, c.z, 5, 0.3, 0, 0.3, 0);
                level.sendParticles(ParticleTypes.CLOUD, c.x, c.y + 1.4, c.z, 8, 0.5, 0.05, 0.5, 0.03);
            } else {
                level.playSound(null, b.at, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 0.7F, 1.3F + 0.12F * b.part);
                level.sendParticles(ParticleTypes.WAX_ON, c.x + b.f.getStepX() * 1.1, c.y + 0.8, c.z + b.f.getStepZ() * 1.1, 2, 0.3, 0.1, 0.3, 0.1);
            }
            return true;
        });
    }

    // ------------------------------------------------------------------ what it says when looked at

    private static Metal looked(ServerPlayer p, BlockPos pos) {
        BlockPos m = machineOf(p.serverLevel(), pos);
        return m == null ? Metal.COPPER : metalAt(p.serverLevel(), m);
    }

    static String hint(ServerPlayer p, BlockPos pos) {
        Metal m = looked(p, pos);
        ItemStack to = fed(p);
        if (to.isEmpty()) return "Cartridge Press: " + m.one + "s into ammo. Bring a gun";
        String name = Weapons.displayName(to);
        if (room(to) == 0) return "Cartridge Press: your " + name + " is full";
        int have = have(p, m);
        if (have < m.per() && !p.isCreative()) return "Cartridge Press: " + m.count(m.per()) + " a stamp, you have " + have;
        return "Cartridge Press: " + m.per() + " of your " + m.count(have) + " -> " + stamp(to, m) + " rounds for your " + name + ": hold F";
    }

    static void ring(ServerPlayer p, BlockPos pos) {
        Metal m = looked(p, pos);
        ItemStack to = fed(p);
        if (!to.isEmpty() && room(to) > 0) Hold.look(p, new ItemStack(ModContent.AMMO_CACHE.get()), have(p, m) >= m.per());
    }
}
