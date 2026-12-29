package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What only the Crypt's shops sell (0.172.0), one thing to a shop. As with Wares, none of it makes a gun or a player hit harder.
 */
final class CryptWares {
    private CryptWares() {}

    static final int CANDLE_RANGE = 16, EYE_RANGE = 16, WHISTLE_RANGE = 32, WHISTLE_TICKS = 160, WHISTLE_REST = 600, STONE_TICKS = 100, BREATH_TICKS = 200;
    private static final String BREAD = "nbGraveBread", BREATH = "nbLastBreathUntil", SKULL_DAY = "nbSkullDay", STATUE = "nbStatue";
    /** A monster is near (the candle), or in sight (the eye). */
    static final BooleanProperty AWAKE = BooleanProperty.create("awake");

    static final RegistryObject<Block> CANDLE = ModContent.BLOCKS.register("corpse_candle", () -> new Candle(BlockBehaviour.Properties.of()
            .mapColor(MapColor.TERRACOTTA_WHITE).strength(0.2F).sound(SoundType.CANDLE).noCollission().noOcclusion().lightLevel(s -> 13).pushReaction(PushReaction.DESTROY)));
    static final RegistryObject<Block> LOOSE_BRICK = ModContent.BLOCKS.register("loose_brick", () -> new Loose(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE).strength(1.5F, 6.0F).sound(SoundType.DEEPSLATE_BRICKS).dynamicShape().isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)));
    static final RegistryObject<Block> SAINTS_EYE = ModContent.BLOCKS.register("saints_eye", () -> new Watcher(BlockBehaviour.Properties.of()
            .mapColor(MapColor.GOLD).strength(0.6F).sound(SoundType.METAL).noCollission().noOcclusion().lightLevel(s -> s.getValue(AWAKE) ? 7 : 0).pushReaction(PushReaction.DESTROY)));
    /** What somebody who uses the Effigy looks like while it lasts. Never placed: only shown (a block display). */
    static final RegistryObject<Block> STATUE_BLOCK = ModContent.BLOCKS.register("effigy_statue", () -> new Statue(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE).strength(-1.0F, 3600000.0F).sound(SoundType.STONE).noOcclusion().noLootTable()));

    static final RegistryObject<Item> GRAVE_BREAD = Wares.ware("grave_bread", () -> new Wares.Ware(new Item.Properties().stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(6).saturationMod(0.6F).alwaysEat().build()), "Eat it: the next thing that hits you", "does nothing. One loaf, one blow.") {
        @Override
        public ItemStack finishUsingItem(ItemStack st, Level level, LivingEntity e) {
            if (!level.isClientSide) e.getPersistentData().putBoolean(BREAD, true);
            return super.finishUsingItem(st, level, e);
        }
    });
    static final RegistryObject<Item> CANDLE_ITEM = Wares.ware("corpse_candle", () -> placed(CANDLE.get(), 64,
            "Plant it anywhere. It burns blue", "while a monster is within " + CANDLE_RANGE + " blocks."));
    static final RegistryObject<Item> BRICK_ITEM = Wares.ware("loose_brick", () -> placed(LOOSE_BRICK.get(), 64,
            "You can walk through it. Nothing else can.", "Monsters can still claw it down."));
    static final RegistryObject<Item> BONE_WHISTLE = Wares.ware("bone_whistle", Whistle::new);
    static final RegistryObject<Item> EYE_ITEM = Wares.ware("saints_eye", () -> placed(SAINTS_EYE.get(), 16,
            "Hang it on a wall. It watches the way it faces:", "monsters it sees within " + EYE_RANGE + " blocks", "can only crawl, and it weeps while it looks."));
    static final RegistryObject<Item> EFFIGY = Wares.ware("effigy", Effigy::new);
    static final RegistryObject<Item> LAST_BREATH = Wares.ware("last_breath", () -> new Wares.Ware(new Item.Properties().stacksTo(4),
            "Carry it: when you would go down at night, you keep", "your feet for ten seconds more, and nothing hurts you.", "Win the night in that time, and you live."));
    static final RegistryObject<Item> BORROWED_SKULL = Wares.ware("borrowed_skull", () -> new Wares.Ware(new Item.Properties().stacksTo(4),
            "Carry it: it pays for the next perk you buy,", "whatever it costs. One perk a day."));

    static void register() {
        MinecraftForge.EVENT_BUS.addListener(CryptWares::player);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, false, LivingAttackEvent.class, CryptWares::struck);
        MinecraftForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickItem e) -> { if (stone(e.getEntity())) e.setCanceled(true); });
        MinecraftForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock e) -> { if (stone(e.getEntity())) e.setCanceled(true); });
        MinecraftForge.EVENT_BUS.addListener((PlayerInteractEvent.LeftClickBlock e) -> { if (stone(e.getEntity())) e.setCanceled(true); });
        MinecraftForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract e) -> { if (stone(e.getEntity())) e.setCanceled(true); });
        MinecraftForge.EVENT_BUS.addListener((AttackEntityEvent e) -> { if (stone(e.getEntity())) e.setCanceled(true); });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) soften(p, false); });
        MinecraftForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (e.loadedFromDisk() && e.getEntity().getTags().contains(STATUE)) e.setCanceled(true);     // the server stopped while it stood
        });
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> TURNED.clear());
    }

    private static BlockItem placed(Block b, int stack, String... lines) {
        return new BlockItem(b, new Item.Properties().stacksTo(stack)) {
            @Override
            public String getDescriptionId() {
                return getOrCreateDescriptionId();
            }

            @Override
            public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> to, TooltipFlag flag) {
                Wares.say(to, lines);
            }
        };
    }

    // ---------------------------------------------------------------- the bread

    private static void struck(LivingAttackEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !p.getPersistentData().getBoolean(BREAD) || e.getAmount() <= 0 || e.getSource().getEntity() == null
                || e.getSource().getEntity() == p || p.isCreative() || p.isInvulnerableTo(e.getSource()) || p.invulnerableTime > 10 || p.isDamageSourceBlocked(e.getSource())) return;
        p.getPersistentData().remove(BREAD);
        e.setCanceled(true);
        p.invulnerableTime = 20;
        Wares.sound(p.level(), p.blockPosition(), SoundEvents.TOTEM_USE, 0.35F, 1.7F);
        Wares.sound(p.level(), p.blockPosition(), SoundEvents.BONE_BLOCK_BREAK, 1.2F, 0.7F);
        p.serverLevel().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()), p.getX(), p.getY() + 1, p.getZ(), 24, 0.3, 0.5, 0.3, 0.1);
        Wares.tell(p, "The bread took that one.");
    }

    // ---------------------------------------------------------------- the candle and the eye

    private static boolean foe(Entity e) {
        return e.isAlive() && Wares.monster(e);
    }

    static final class Candle extends Block {
        private static final VoxelShape SHAPE = box(5, 0, 5, 11, 13, 11);

        Candle(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(AWAKE, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(AWAKE);
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos pos, CollisionContext c) {
            return SHAPE;
        }

        @Override
        @SuppressWarnings("deprecation")
        public boolean canSurvive(BlockState s, LevelReader level, BlockPos pos) {
            return Block.canSupportCenter(level, pos.below(), Direction.UP);
        }

        @Override
        @SuppressWarnings("deprecation")
        public BlockState updateShape(BlockState s, Direction d, BlockState o, LevelAccessor level, BlockPos pos, BlockPos from) {
            return d == Direction.DOWN && !canSurvive(s, level, pos) ? Blocks.AIR.defaultBlockState() : s;
        }

        @Override
        @SuppressWarnings("deprecation")
        public void onPlace(BlockState s, Level level, BlockPos pos, BlockState old, boolean moved) {
            if (!old.is(this)) level.scheduleTick(pos, this, 10);
        }

        @Override
        @SuppressWarnings("deprecation")
        public void tick(BlockState s, ServerLevel level, BlockPos pos, RandomSource r) {
            Vec3 at = Vec3.atCenterOf(pos);
            boolean near = !level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(CANDLE_RANGE), m -> foe(m) && m.position().distanceTo(at) <= CANDLE_RANGE).isEmpty();
            if (near != s.getValue(AWAKE)) {
                level.setBlock(pos, s.setValue(AWAKE, near), 2);
                level.playSound(null, pos, near ? SoundEvents.SOUL_ESCAPE : SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, near ? 1.0F : 0.4F, near ? 0.7F : 1.4F);
            }
            level.scheduleTick(pos, this, 10);
        }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
            boolean blue = s.getValue(AWAKE);
            level.addParticle(blue ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SMALL_FLAME, pos.getX() + 0.5, pos.getY() + 0.80, pos.getZ() + 0.5, 0, blue ? 0.01 : 0, 0);
        }
    }

    /** It hangs on a wall and looks the way it faces. */
    static final class Watcher extends HorizontalDirectionalBlock {
        private static final Map<Direction, VoxelShape> SHAPES = Map.of(Direction.NORTH, box(3, 3, 12, 13, 13, 16), Direction.SOUTH, box(3, 3, 0, 13, 13, 4),
                Direction.WEST, box(12, 3, 3, 16, 13, 13), Direction.EAST, box(0, 3, 3, 4, 13, 13));

        Watcher(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(AWAKE, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, AWAKE);
        }

        @Override
        @Nullable
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            for (Direction d : c.getNearestLookingDirections()) {
                if (d.getAxis().isVertical()) continue;
                BlockState s = defaultBlockState().setValue(FACING, d.getOpposite());
                if (s.canSurvive(c.getLevel(), c.getClickedPos())) return s;
            }
            return null;
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos pos, CollisionContext c) {
            return SHAPES.get(s.getValue(FACING));
        }

        @Override
        @SuppressWarnings("deprecation")
        public boolean canSurvive(BlockState s, LevelReader level, BlockPos pos) {
            Direction f = s.getValue(FACING);
            BlockPos wall = pos.relative(f.getOpposite());
            return level.getBlockState(wall).isFaceSturdy(level, wall, f);
        }

        @Override
        @SuppressWarnings("deprecation")
        public BlockState updateShape(BlockState s, Direction d, BlockState o, LevelAccessor level, BlockPos pos, BlockPos from) {
            return d == s.getValue(FACING).getOpposite() && !canSurvive(s, level, pos) ? Blocks.AIR.defaultBlockState() : s;
        }

        @Override
        @SuppressWarnings("deprecation")
        public void onPlace(BlockState s, Level level, BlockPos pos, BlockState old, boolean moved) {
            if (!old.is(this)) level.scheduleTick(pos, this, 10);
        }

        @Override
        @SuppressWarnings("deprecation")
        public void tick(BlockState s, ServerLevel level, BlockPos pos, RandomSource r) {
            Direction f = s.getValue(FACING);
            Vec3 way = Vec3.atLowerCornerOf(f.getNormal()), at = Vec3.atCenterOf(pos);
            boolean any = false;
            for (Mob m : level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(EYE_RANGE), CryptWares::foe)) {
                Vec3 to = m.getEyePosition().subtract(at);
                if (Wares.big(m) || to.length() > EYE_RANGE || to.normalize().dot(way) < 0.5 || !clear(level, at, m)) continue;
                m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 3, false, false));
                any = true;
            }
            if (any != s.getValue(AWAKE)) {
                level.setBlock(pos, s.setValue(AWAKE, any), 2);
                if (any) level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 0.6F);
            }
            if (any) level.sendParticles(ParticleTypes.FALLING_OBSIDIAN_TEAR, at.x + way.x * 0.05, at.y - 0.12, at.z + way.z * 0.05, 3, 0.12, 0.03, 0.12, 0);
            level.scheduleTick(pos, this, 10);
        }

        private static boolean clear(ServerLevel level, Vec3 from, Mob m) {
            return level.clip(new net.minecraft.world.level.ClipContext(from, m.getEyePosition(), net.minecraft.world.level.ClipContext.Block.VISUAL,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, m)).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
        }
    }

    // ---------------------------------------------------------------- the brick

    static final class Loose extends Block {
        Loose(Properties p) {
            super(p);
        }

        /** Nothing to a player who walks into it, though it holds one who stands on it (sneaking lets them down through it); a wall to all else. */
        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getCollisionShape(BlockState s, BlockGetter g, BlockPos pos, CollisionContext c) {
            if (c instanceof EntityCollisionContext ec && ec.getEntity() instanceof Player)
                return c.isAbove(Shapes.block(), pos, true) && !c.isDescending() ? Shapes.block() : Shapes.empty();
            return Shapes.block();
        }
    }

    // ---------------------------------------------------------------- the whistle

    static final class Whistle extends Wares.Ware {
        Whistle() {
            super(new Properties().durability(8), "Blow it and get away: for eight seconds every monster", "within " + WHISTLE_RANGE + " blocks goes to where it was blown.",
                    "Eight times, half a minute apart. Guardians do not listen.");
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            if (!(level instanceof ServerLevel sl)) return InteractionResultHolder.success(st);
            List<Mob> l = sl.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(WHISTLE_RANGE), m -> foe(m) && !Wares.big(m) && m.distanceTo(p) <= WHISTLE_RANGE);
            Wares.sound(level, p.blockPosition(), SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(3).value(), 1.2F, 1.6F);
            if (l.isEmpty()) {
                Wares.tell(p, "Nothing hears it.");
                return InteractionResultHolder.fail(st);
            }
            for (Mob m : l) Wares.call(m, p.position(), WHISTLE_TICKS);
            sl.sendParticles(ParticleTypes.SCULK_SOUL, p.getX(), p.getY() + 0.3, p.getZ(), 16, 0.5, 0.2, 0.5, 0.02);
            Wares.tell(p, l.size() == 1 ? "It is coming here. Do not be here." : "They are coming here. Do not be here.");
            p.getCooldowns().addCooldown(this, WHISTLE_REST);
            st.hurtAndBreak(1, p, x -> x.broadcastBreakEvent(hand));
            return InteractionResultHolder.consume(st);
        }
    }

    // ---------------------------------------------------------------- the effigy

    private record Turned(Vec3 at, long until, int statue) {}

    private static final Map<UUID, Turned> TURNED = new HashMap<>();

    /** Whether this player is a statue just now. */
    static boolean stone(Player p) {
        return !p.level().isClientSide && TURNED.containsKey(p.getUUID());
    }

    static boolean anyStone() {
        return !TURNED.isEmpty();
    }

    static final class Effigy extends Wares.Ware {
        Effigy() {
            super(new Properties().stacksTo(8), "Turn to stone for five seconds: nothing hurts you,", "nothing hunts you, and you can do nothing.");
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            if (!(p instanceof ServerPlayer sp)) return InteractionResultHolder.success(st);
            if (!p.onGround() || p.isPassenger() || stone(p)) {
                if (!stone(p)) Wares.tell(p, "Stand on something first.");
                return InteractionResultHolder.fail(st);
            }
            ServerLevel sl = sp.serverLevel();
            BlockState look = STATUE_BLOCK.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.fromYRot(p.getYRot()));
            Display.BlockDisplay d = EntityType.BLOCK_DISPLAY.create(sl);
            if (d != null) {
                CompoundTag t = new CompoundTag();
                t.put("block_state", NbtUtils.writeBlockState(look));
                d.load(t);
                d.setPos(p.getX() - 0.5, p.getY(), p.getZ() - 0.5);
                d.addTag(STATUE);
                sl.addFreshEntity(d);
            }
            TURNED.put(p.getUUID(), new Turned(p.position(), sl.getGameTime() + STONE_TICKS, d == null ? -1 : d.getId()));
            Game.invuln(sp, STONE_TICKS);
            p.clearFire();
            for (Mob m : sl.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(64), x -> x.getTarget() == p && !Wares.big(x))) m.setTarget(null);
            Wares.sound(level, p.blockPosition(), SoundEvents.DEEPSLATE_PLACE, 1.4F, 0.5F);
            Wares.sound(level, p.blockPosition(), SoundEvents.GRINDSTONE_USE, 0.7F, 0.6F);
            Wares.used(p, st);
            return InteractionResultHolder.consume(st);
        }
    }

    private static void soften(ServerPlayer p, boolean show) {
        Turned t = TURNED.remove(p.getUUID());
        if (t == null) return;
        Entity d = p.serverLevel().getEntity(t.statue);
        if (d != null) d.discard();
        if (!show) return;
        Wares.sound(p.level(), p.blockPosition(), SoundEvents.DEEPSLATE_BREAK, 1.4F, 0.6F);
        p.serverLevel().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), p.getX(), p.getY() + 1, p.getZ(), 50, 0.35, 0.6, 0.35, 0.1);
    }

    // ---------------------------------------------------------------- the last breath

    /** From Game.handleDeath, before anybody goes down: true when a Last Breath keeps them up a little longer. */
    static boolean breath(ServerPlayer p, GameState gs) {
        GameState.RunPlayer rp = gs.players.get(p.getUUID());
        if (!gs.roundActive || rp == null || rp.downed || rp.selfRevives > 0 || p.getPersistentData().contains(BREATH)) return false;
        int slot = p.getInventory().findSlotMatchingItem(new ItemStack(LAST_BREATH.get()));
        if (slot < 0) return false;
        p.getInventory().removeItem(slot, 1);
        p.getPersistentData().putLong(BREATH, p.level().getGameTime() + BREATH_TICKS);
        p.setHealth(1);
        p.clearFire();
        p.resetFallDistance();
        Game.invuln(p, BREATH_TICKS + 5);
        Wares.sound(p.level(), p.blockPosition(), SoundEvents.SOUL_ESCAPE, 2.0F, 0.5F);
        Wares.sound(p.level(), p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, 1.5F, 1.0F);
        return true;
    }

    private static void breathing(ServerPlayer p) {
        long left = p.getPersistentData().getLong(BREATH) - p.level().getGameTime();
        GameState gs = GameState.get(p.server);
        GameState.RunPlayer rp = gs.players.get(p.getUUID());
        if (rp == null || rp.downed || p.isSpectator() || left > BREATH_TICKS) {
            p.getPersistentData().remove(BREATH);
            return;
        }
        if (!gs.roundActive) {                                                 // the night was won in time
            p.getPersistentData().remove(BREATH);
            p.setHealth(Math.max(p.getHealth(), p.getMaxHealth() / 2));
            Wares.sound(p.level(), p.blockPosition(), SoundEvents.TOTEM_USE, 0.5F, 1.3F);
            Wares.tell(p, "You breathe in again.");
            return;
        }
        if (left <= 0) {
            p.getPersistentData().remove(BREATH);
            p.setHealth(p.getMaxHealth());
            Game.invuln(p, 60);
            Game.down(p, gs);
            return;
        }
        if (p.getHealth() > 1) p.setHealth(1);                                  // borrowed time: nothing mends it
        if (left % 4 == 0) p.serverLevel().sendParticles(ParticleTypes.SOUL, p.getX(), p.getY() + 1.4, p.getZ(), 1, 0.2, 0.2, 0.2, 0.02);
        if (left % 20 != 0) return;
        Wares.sound(p.level(), p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, 1.0F, 1.0F + (BREATH_TICKS - left) / 400F);
        Wares.tell(p, "Last breath: " + left / 20);
    }

    // ---------------------------------------------------------------- the skull

    private static long day(ServerPlayer p) {
        return p.server.overworld().getDayTime() / 24000L;
    }

    /** Whether a Borrowed Skull they carry would pay for a perk now. */
    static boolean skull(ServerPlayer p) {
        return p.getPersistentData().getLong(SKULL_DAY) != day(p) + 1 && p.getInventory().findSlotMatchingItem(new ItemStack(BORROWED_SKULL.get())) >= 0;
    }

    /** Pays for a perk with a skull, if they have one that will. */
    static boolean skullPays(ServerPlayer p) {
        if (p.isCreative() || !skull(p)) return false;
        p.getInventory().removeItem(p.getInventory().findSlotMatchingItem(new ItemStack(BORROWED_SKULL.get())), 1);
        p.getPersistentData().putLong(SKULL_DAY, day(p) + 1);
        Wares.sound(p.level(), p.blockPosition(), SoundEvents.SKELETON_AMBIENT, 1.0F, 0.6F);
        Wares.sound(p.level(), p.blockPosition(), SoundEvents.BONE_BLOCK_BREAK, 1.2F, 0.8F);
        return true;
    }

    // ---------------------------------------------------------------- every tick

    private static void player(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        if (p.getPersistentData().contains(BREATH)) breathing(p);
        Turned t = TURNED.get(p.getUUID());
        if (t == null) return;
        if (p.level().getGameTime() >= t.until || !p.isAlive() || p.isSpectator() || p.position().distanceToSqr(t.at) > 64) {
            soften(p, true);                                                    // done, or taken somewhere else by something bigger
            return;
        }
        p.setDeltaMovement(Vec3.ZERO);
        if (p.position().distanceToSqr(t.at) > 0.002) p.connection.teleport(t.at.x, t.at.y, t.at.z, p.getYRot(), p.getXRot());
    }

    static final class Statue extends HorizontalDirectionalBlock {
        Statue(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }
    }
}
