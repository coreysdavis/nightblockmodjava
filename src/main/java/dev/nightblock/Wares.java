package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.MossBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * What only one shop sells (0.145.0): each of a zone's shops has one thing of its own. Food, supplies and tools; nothing here
 * makes a gun or a player hit harder. The first eight are the Cemetery's, the next eight the Sunken Garden's (0.147.0),
 * the next eight the Foundry's (0.148.0), the last eight the Old Road's (0.151.0). The Crypt's are in CryptWares.
 */
final class Wares {
    private Wares() {}

    static final int FED_TICKS = 12000, EMBALMED_TICKS = 3600, MASK_TICKS = 400, CHAIN = 24;
    private static final String MASK = "nbMaskUntil", FED = "nbFedUntil", EMBALMED = "nbEmbalmedUntil";
    static final List<RegistryObject<Item>> ALL = new ArrayList<>();

    static final RegistryObject<Block> GIBBET_CHAIN = ModContent.BLOCKS.register("gibbet_chain", () -> new ChainBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(0.4F, 6.0F).sound(SoundType.CHAIN).noCollission().noOcclusion().noLootTable().pushReaction(PushReaction.DESTROY)));

    static final RegistryObject<Item> FUNERAL_LOAF = ware("funeral_loaf", () -> new Ware(new Item.Properties().stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(20).saturationMod(0.5F).alwaysEat().build()), "Eat it: for ten minutes, being hit", "does not stop you healing.") {
        @Override
        public ItemStack finishUsingItem(ItemStack st, Level level, LivingEntity e) {
            if (!level.isClientSide) e.getPersistentData().putLong(FED, level.getGameTime() + FED_TICKS);
            return super.finishUsingItem(st, level, e);
        }
    });
    static final RegistryObject<Item> CORPSE_MEAL = ware("corpse_meal", () -> new CorpseMeal());
    static final RegistryObject<Item> BURIAL_WALL = ware("burial_wall", () -> new BurialWall());
    static final RegistryObject<Item> CHAIN_ITEM = ware("gibbet_chain", () -> new Chain());
    static final RegistryObject<Item> DEATH_MASK = ware("death_mask", () -> new DeathMask());
    static final RegistryObject<Item> COFFIN_NAILS = ware("coffin_nails", () -> new CoffinNails());
    static final RegistryObject<Item> EMBALMING_FLUID = ware("embalming_fluid", () -> new Fluid());
    static final RegistryObject<Item> ROBBERS_SPADE = ware("robbers_spade", () -> new ShovelItem(Tiers.IRON, 1.5F, -3.0F, new Item.Properties().durability(60)) {
        @Override
        public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            say(lines, "Break graves, urns and old bones with it:", "there is always something under them.", "Something may still climb out.");
        }

        @Override
        public boolean mineBlock(ItemStack st, Level level, BlockState s, BlockPos pos, LivingEntity e) {
            if (!level.isClientSide) st.hurtAndBreak(1, e, x -> x.broadcastBreakEvent(InteractionHand.MAIN_HAND));
            return true;
        }
    });

    // ---- the Sunken Garden's

    static final int RISEN_TICKS = 1800, REED_TICKS = 1200, STILL_TICKS = 20, LOUD_TICKS = 80, SOLES_TICKS = 6000, ROOTS_TICKS = 900, FEAR_TICKS = 120, FEAR_RANGE = 10, JELLY_RANGE = 12, NET_RANGE = 48;
    private static final String REED = "nbReedUntil", SOLES = "nbSolesUntil";

    static final RegistryObject<Block> SNARE_ROOTS = ModContent.BLOCKS.register("snare_roots", () -> new SnareRoots(BlockBehaviour.Properties.of()
            .mapColor(MapColor.PLANT).strength(0.2F).sound(SoundType.ROOTS).noCollission().noOcclusion().noLootTable().pushReaction(PushReaction.DESTROY)));

    static final RegistryObject<Item> RISING_BUN = ware("rising_bun", () -> new Ware(new Item.Properties().stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(5).saturationMod(0.6F).alwaysEat()
                    .effect(() -> new MobEffectInstance(MobEffects.JUMP, RISEN_TICKS, 2), 1).effect(() -> new MobEffectInstance(MobEffects.SLOW_FALLING, RISEN_TICKS), 1).build()),
            "It is still rising. So will you: for ninety seconds", "you jump three blocks high and come down slowly."));
    static final RegistryObject<Item> SNARE_SEED = ware("snare_seed", () -> new SnareSeed());
    static final RegistryObject<Item> BOTTOMLESS_BUCKET = ware("bottomless_bucket", () -> new Bottomless());
    static final RegistryObject<Item> PATIENT_REED = ware("patient_reed", () -> new Reed());
    static final RegistryObject<Item> EYESPOT_FAN = ware("eyespot_fan", () -> new Fan());
    static final RegistryObject<Item> BARNACLE_SOLES = ware("barnacle_soles", () -> new Soles());
    static final RegistryObject<Item> ROYAL_JELLY = ware("royal_jelly", () -> new Jelly());
    static final RegistryObject<Item> DREDGE_NET = ware("dredge_net", () -> new DredgeNet());

    // ---- the Foundry's

    static final int GIRDER = 16, PAINTED_TICKS = 200, OVERTIME_TICKS = 6000, CARD_TICKS = 2400;
    static final RegistryObject<Item> LUNCH_TIN = ware("lunch_tin", () -> new LunchTin());
    static final RegistryObject<Item> SLAG_SAPLING = ware("slag_sapling", () -> new SlagSapling());
    static final RegistryObject<Item> GIRDER_ITEM = ware("girder", () -> new Girder());
    static final RegistryObject<Item> HOMING_RIVET = ware("homing_rivet", () -> new Rivet());
    static final RegistryObject<Item> HIVIS_PAINT = ware("hivis_paint", () -> new Paint());
    static final RegistryObject<Item> POCKET_CRUCIBLE = ware("pocket_crucible", () -> new Crucible());
    static final RegistryObject<Item> OVERTIME_TONIC = ware("overtime_tonic", () -> new Overtime());
    static final RegistryObject<Item> TIME_CARD = ware("time_card", () -> new TimeCard());

    // The Old Road's (0.151.0).
    static final RegistryObject<Item> SHARED_PIE = ware("shared_pie", () -> new SharedPie());
    static final RegistryObject<Item> SEED_BED = ware("seed_bed", () -> new SeedBed());
    static final RegistryObject<Item> ROLLED_ROAD = ware("rolled_road", () -> new RolledRoad());
    static final RegistryObject<Item> GOOSE_FEATHER = ware("goose_feather", () -> new GooseFeather());
    static final RegistryObject<Item> WANTED_POSTER = ware("wanted_poster", () -> new Poster());
    static final RegistryObject<Item> HOBNAILS = ware("hobnails", () -> new Hobnails());
    static final RegistryObject<Item> CURE_ALL = ware("cure_all", () -> new CureAll());
    static final RegistryObject<Item> LOST_PARCEL = ware("lost_parcel", () -> new Parcel());

    static RegistryObject<Item> ware(String id, java.util.function.Supplier<Item> s) {
        RegistryObject<Item> r = ModContent.ITEMS.register(id, s);
        ALL.add(r);
        return r;
    }

    /** From ModContent, while things are being registered. */
    static void register() {
        CryptWares.register();
        Shafts.register();
        MinecraftForge.EVENT_BUS.addListener(Wares::tick);
        MinecraftForge.EVENT_BUS.addListener(Wares::player);
        MinecraftForge.EVENT_BUS.addListener(Wares::effect);
        MinecraftForge.EVENT_BUS.addListener(Wares::target);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.living.LivingKnockBackEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && running(p, SOLES, SOLES_TICKS)) e.setCanceled(true);
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.living.LivingAttackEvent e) -> {
            if (e.getSource().getEntity() instanceof ServerPlayer p) stirred(p);
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.server.ServerStoppedEvent e) -> {
            RISING.clear();
            AFRAID.clear();
            STILL.clear();
            STOOD.clear();
            LAYING.clear();
            PAINTED.clear();
        });
    }

    static boolean spade(ServerPlayer p) {
        return p.getMainHandItem().is(ROBBERS_SPADE.get());
    }

    static void say(List<Component> to, String... lines) {
        for (String l : lines) to.add(Component.literal(l).withStyle(ChatFormatting.GRAY));
    }

    static void tell(Player p, String s) {
        p.displayClientMessage(Component.literal(s).withStyle(ChatFormatting.GRAY), true);
    }

    static void used(Player p, ItemStack st) {
        if (!p.getAbilities().instabuild) st.shrink(1);
    }

    static void sound(Level level, BlockPos pos, SoundEvent s, float volume, float pitch) {
        level.playSound(null, pos, s, SoundSource.PLAYERS, volume, pitch);
    }

    static class Ware extends Item {
        private final String[] lines;

        Ware(Properties p, String... lines) {
            super(p);
            this.lines = lines;
        }

        @Override
        public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> to, TooltipFlag flag) {
            say(to, lines);
        }
    }

    // ---------------------------------------------------------------- the player's two

    private static void player(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.level().isClientSide) return;
        if (e.player instanceof ServerPlayer p && p.getPersistentData().contains(REED)) reed(p);
        if (e.player instanceof ServerPlayer p && p.getPersistentData().contains(MASK)) mask(p);
        if (e.player instanceof ServerPlayer p) onTheRoad(p);
        if (e.player.tickCount % 20 != 0) return;
        long now = e.player.level().getGameTime(), until = e.player.getPersistentData().getLong(FED);
        if (until == 0) return;
        if (now >= until || until > now + FED_TICKS) e.player.getPersistentData().remove(FED);
    }

    /** Whether a Funeral Loaf still holds: their healing does not wait. */
    static boolean fed(Player p) {
        long until = p.getPersistentData().getLong(FED), now = p.level().getGameTime();
        return now < until && until <= now + FED_TICKS;
    }

    private static final Set<MobEffect> ROT = Set.of(MobEffects.POISON, MobEffects.WITHER, MobEffects.HUNGER, MobEffects.WEAKNESS, MobEffects.MOVEMENT_SLOWDOWN,
            MobEffects.CONFUSION, MobEffects.BLINDNESS, MobEffects.DARKNESS);

    private static void effect(MobEffectEvent.Applicable e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !ROT.contains(e.getEffectInstance().getEffect())) return;
        long until = p.getPersistentData().getLong(EMBALMED), now = p.level().getGameTime();
        if (now < until && until <= now + EMBALMED_TICKS) e.setResult(Event.Result.DENY);
    }

    static final class Fluid extends Ware {
        Fluid() {
            super(new Properties().stacksTo(8), "Drink it: poison, wither, slowness and the like", "leave you, and stay away for three minutes.");
        }

        @Override
        public UseAnim getUseAnimation(ItemStack st) {
            return UseAnim.DRINK;
        }

        @Override
        public int getUseDuration(ItemStack st) {
            return 32;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            return net.minecraft.world.item.ItemUtils.startUsingInstantly(level, p, hand);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack st, Level level, LivingEntity e) {
            if (level.isClientSide || !(e instanceof Player p)) return st;
            ROT.forEach(p::removeEffect);
            p.getPersistentData().putLong(EMBALMED, level.getGameTime() + EMBALMED_TICKS);
            ((ServerLevel) level).sendParticles(ParticleTypes.SOUL, p.getX(), p.getY() + 1, p.getZ(), 12, 0.3, 0.6, 0.3, 0.02);
            sound(level, p.blockPosition(), SoundEvents.HONEY_DRINK, 0.7F, 0.6F);
            used(p, st);
            return st;
        }
    }

    // ---------------------------------------------------------------- used on the ground

    static final class CorpseMeal extends Ware {
        CorpseMeal() {
            super(new Properties().stacksTo(16), "Everything planted within three blocks", "is ripe at once.");
        }

        @Override
        public InteractionResult useOn(UseOnContext c) {
            if (!(c.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
            int n = 0;
            for (BlockPos at : BlockPos.betweenClosed(c.getClickedPos().offset(-3, -1, -3), c.getClickedPos().offset(3, 2, 3))) if (ripen(level, at.immutable())) n++;
            Player p = c.getPlayer();
            if (n == 0) {
                if (p != null) tell(p, "Nothing is planted here.");
                return InteractionResult.FAIL;
            }
            sound(level, c.getClickedPos(), SoundEvents.BONE_MEAL_USE, 1.0F, 0.6F);
            sound(level, c.getClickedPos(), SoundEvents.SOUL_ESCAPE, 1.0F, 0.8F);
            if (p != null) used(p, c.getItemInHand());
            return InteractionResult.CONSUME;
        }

        private static boolean ripen(ServerLevel level, BlockPos at) {
            BlockState s = level.getBlockState(at);
            boolean did = false;
            if (s.getBlock() instanceof CropBlock crop) {
                if (crop.isMaxAge(s)) return false;
                level.setBlock(at, crop.getStateForAge(crop.getMaxAge()), 2);
                did = true;
            } else if (s.is(Blocks.NETHER_WART)) {
                if (s.getValue(net.minecraft.world.level.block.NetherWartBlock.AGE) >= 3) return false;
                level.setBlock(at, s.setValue(net.minecraft.world.level.block.NetherWartBlock.AGE, 3), 2);
                did = true;
            } else if (s.getBlock() instanceof BonemealableBlock && !(s.getBlock() instanceof GrassBlock) && !(s.getBlock() instanceof MossBlock) && !s.canBeReplaced()) {
                Block was = s.getBlock();                       // stems, berries, saplings: as if by hand, until there is no more to be had
                for (int i = 0; i < 12; i++) {
                    BlockState t = level.getBlockState(at);
                    if (t.getBlock() != was || !((BonemealableBlock) was).isValidBonemealTarget(level, at, t, false)) break;
                    ((BonemealableBlock) was).performBonemeal(level, level.random, at, t);
                    did = true;
                }
            }
            if (did) level.sendParticles(ParticleTypes.SOUL, at.getX() + 0.5, at.getY() + 0.4, at.getZ() + 0.5, 2, 0.2, 0.2, 0.2, 0.02);
            return did;
        }
    }

    private record Rising(net.minecraft.resources.ResourceKey<Level> where, BlockPos at, long when, BlockState what) {}

    private static final List<Rising> RISING = new ArrayList<>();

    /** The wall comes up a row at a time, and never through anybody. */
    private static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (!PAINTED.isEmpty()) wet();
        if (!AFRAID.isEmpty()) flee(e.getServer().getTickCount());
        for (Iterator<Rising> i = RISING.iterator(); i.hasNext(); ) {
            Rising r = i.next();
            ServerLevel level = e.getServer().getLevel(r.where);
            if (level != null && level.getGameTime() < r.when) continue;
            i.remove();
            if (level == null || !level.getBlockState(r.at).canBeReplaced() || !level.getEntitiesOfClass(LivingEntity.class, new AABB(r.at)).isEmpty()) continue;
            BlockState b = r.what;
            level.setBlock(r.at, b, 3);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, b), r.at.getX() + 0.5, r.at.getY() + 0.1, r.at.getZ() + 0.5, 6, 0.4, 0.1, 0.4, 0.05);
            level.playSound(null, r.at, b.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 0.7F, 0.6F);
        }
    }

    static final class BurialWall extends Ware {
        BurialWall() {
            super(new Properties().stacksTo(8), "Use it on the ground: a wall of deepslate brick", "comes up across your way, five wide and three high.");
        }

        @Override
        public InteractionResult useOn(UseOnContext c) {
            Player p = c.getPlayer();
            if (!(c.getLevel() instanceof ServerLevel level) || p == null) return InteractionResult.SUCCESS;
            BlockPos foot = c.getLevel().getBlockState(c.getClickedPos()).canBeReplaced() ? c.getClickedPos() : c.getClickedPos().relative(c.getClickedFace());
            Direction across = c.getHorizontalDirection().getClockWise();
            int n = 0;
            for (int y = 0; y < 3; y++) {
                for (int i = -2; i <= 2; i++) {
                    BlockPos at = foot.relative(across, i).above(y);
                    if (!level.getBlockState(at).canBeReplaced() || !level.mayInteract(p, at)) continue;
                    RISING.add(new Rising(level.dimension(), at, level.getGameTime() + 1 + y * 4L + Math.abs(i), Blocks.DEEPSLATE_BRICKS.defaultBlockState()));
                    n++;
                }
            }
            if (n == 0) return InteractionResult.FAIL;
            sound(level, foot, SoundEvents.GRINDSTONE_USE, 0.9F, 0.5F);
            used(p, c.getItemInHand());
            return InteractionResult.CONSUME;
        }
    }

    // ---------------------------------------------------------------- the chain

    static final class Chain extends Ware {
        Chain() {
            super(new Properties().stacksTo(16), "Use it at an edge: it hangs down up to " + CHAIN + " blocks,", "and can be climbed. Break it anywhere and", "what hangs below falls away.");
        }

        @Override
        public InteractionResult useOn(UseOnContext c) {
            Player p = c.getPlayer();
            if (!(c.getLevel() instanceof ServerLevel level) || p == null) return InteractionResult.SUCCESS;
            // Off the side or the underside of a block; on top of one, over the edge ahead.
            BlockPos at = c.getClickedFace() == Direction.UP ? c.getClickedPos().relative(c.getHorizontalDirection()) : c.getClickedPos().relative(c.getClickedFace());
            int n = 0;
            while (n < CHAIN && level.isInWorldBounds(at) && level.mayInteract(p, at) && level.getBlockState(at).canBeReplaced() && level.getFluidState(at).isEmpty()) {
                level.setBlock(at, GIBBET_CHAIN.get().defaultBlockState(), 2);
                at = at.below();
                n++;
            }
            if (n < 2) {
                for (int i = 0; i < n; i++) level.removeBlock(at = at.above(), false);
                tell(p, "It has to hang over an edge.");
                return InteractionResult.FAIL;
            }
            sound(level, c.getClickedPos(), SoundEvents.CHAIN_PLACE, 1.0F, 0.6F);
            sound(level, at.above(), SoundEvents.CHAIN_FALL, 1.0F, 0.6F);
            used(p, c.getItemInHand());
            return InteractionResult.CONSUME;
        }
    }

    static final class ChainBlock extends Block {
        private static final VoxelShape SHAPE = box(5, 0, 5, 11, 16, 11);

        ChainBlock(Properties p) {
            super(p);
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos pos, CollisionContext c) {
            return SHAPE;
        }

        @Override
        @SuppressWarnings("deprecation")
        public void onRemove(BlockState s, Level level, BlockPos pos, BlockState now, boolean moving) {
            super.onRemove(s, level, pos, now, moving);
            if (!now.is(this) && level.getBlockState(pos.below()).is(this)) level.destroyBlock(pos.below(), false);
        }
    }

    // ---------------------------------------------------------------- the mask and the nails

    static final class DeathMask extends Ware {
        DeathMask() {
            super(new Properties().stacksTo(8), "Put on a dead man's face: for " + MASK_TICKS / 20 + " seconds monsters take you", "for one of their own. Hit or shoot, and it falls off.", "Guardians are not fooled.");
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            if (!(level instanceof ServerLevel sl)) return InteractionResultHolder.success(st);
            if (masked(p)) return InteractionResultHolder.fail(st);
            p.getPersistentData().putLong(MASK, level.getGameTime() + MASK_TICKS);
            sound(level, p.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER, 1.2F, 0.5F);
            sound(level, p.blockPosition(), SoundEvents.SOUL_ESCAPE, 1.5F, 0.5F);
            sl.sendParticles(ParticleTypes.SCULK_SOUL, p.getX(), p.getEyeY(), p.getZ(), 10, 0.4, 0.3, 0.4, 0.03);
            used(p, st);
            return InteractionResultHolder.consume(st);
        }
    }

    /** Under a Death Mask: also what everybody else sees on their face (Gear.tellAll). */
    static boolean masked(Player p) {
        return running(p, MASK, MASK_TICKS);
    }

    private static void mask(ServerPlayer p) {
        long now = p.level().getGameTime(), left = p.getPersistentData().getLong(MASK) - now;
        if (!masked(p)) {
            p.getPersistentData().remove(MASK);
            sound(p.level(), p.blockPosition(), SoundEvents.DECORATED_POT_SHATTER, 0.9F, 0.7F);
            tell(p, "The mask is gone. They know you.");
            return;
        }
        if (now % 10 == 0) tell(p, "They take you for one of them: " + (left + 19) / 20);
        if (now % 5 == 0) for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(64), x -> x.getTarget() == p && !big(x))) m.setTarget(null);
    }

    private static boolean anyMask() {
        for (ServerPlayer p : net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayers()) if (p.getPersistentData().contains(MASK)) return true;
        return false;
    }

    static final class CoffinNails extends Ware {
        CoffinNails() {
            super(new Properties().stacksTo(8), "Mends all the armour, shields and tools you carry,", "as good as new. Not guns.");
        }

        private static boolean mends(ItemStack s) {
            Item i = s.getItem();
            return s.isDamaged() && (i instanceof ArmorItem || i instanceof TieredItem || i instanceof ShieldItem || i instanceof ProjectileWeaponItem || i instanceof ShearsItem || i instanceof FishingRodItem);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            if (level.isClientSide) return InteractionResultHolder.success(st);
            Inventory inv = p.getInventory();
            int n = 0;
            for (int i = 0; i < inv.getContainerSize(); i++) {
                if (!mends(inv.getItem(i))) continue;
                inv.getItem(i).setDamageValue(0);
                n++;
            }
            if (n == 0) {
                tell(p, "Nothing you carry needs mending.");
                return InteractionResultHolder.fail(st);
            }
            sound(level, p.blockPosition(), SoundEvents.ANVIL_USE, 0.6F, 0.7F);
            tell(p, n == 1 ? "Mended." : "Mended " + n + " things.");
            used(p, st);
            return InteractionResultHolder.consume(st);
        }
    }

    // ================================================================ the Sunken Garden's

    /** Whether something with an end written on the player is still going on (a clock set back ends it). */
    private static boolean running(Player p, String key, int longest) {
        long until = p.getPersistentData().getLong(key), now = p.level().getGameTime();
        return until > now && until <= now + longest;
    }

    /** One of the big ones, which none of this fools or frightens. */
    static boolean big(Entity m) {
        return m.getPersistentData().getBoolean(Game.BOSS) || m.getPersistentData().contains(Arena.BOSS) || m instanceof net.minecraft.world.entity.boss.wither.WitherBoss;
    }

    static boolean monster(Entity e) {
        return e instanceof Mob && (e instanceof Enemy || e.getPersistentData().getBoolean(Game.WAVE));
    }

    // ---------------------------------------------------------------- not being seen, and being seen too well

    private record Stood(double x, double y, double z, long since) {}

    private static final Map<UUID, Stood> STILL = new HashMap<>();

    private static final class Fright {
        final Mob m;
        final Vec3 from;
        final int until;
        /** Called there (the Bone Whistle), not frightened off. */
        boolean to;

        Fright(Mob m, Vec3 from, int until) {
            this.m = m;
            this.from = from;
            this.until = until;
        }
    }

    private static final Map<Integer, Fright> AFRAID = new HashMap<>();

    /** The player gave themself away: a shot (WonderForms hears it), a blow. */
    static void stirred(ServerPlayer p) {
        Tarot.stirred(p);
        if (masked(p)) p.getPersistentData().putLong(MASK, 1);        // it falls off (mask)
        Stood s = STILL.get(p.getUUID());
        if (s != null) STILL.put(p.getUUID(), new Stood(s.x, s.y, s.z, p.level().getGameTime() + LOUD_TICKS));
    }

    private static void reed(ServerPlayer p) {
        if (!running(p, REED, REED_TICKS)) {
            p.getPersistentData().remove(REED);
            STILL.remove(p.getUUID());
            tell(p, "The reed has withered. They can see you.");
            return;
        }
        long now = p.level().getGameTime();
        Stood was = STILL.get(p.getUUID());
        if (was == null || p.distanceToSqr(was.x, was.y, was.z) > 0.01) {
            if (was != null && hidden(p)) tell(p, "You moved.");
            STILL.put(p.getUUID(), new Stood(p.getX(), p.getY(), p.getZ(), was == null ? now : Math.max(now, was.since)));
            return;
        }
        if (now - was.since == STILL_TICKS) tell(p, "Nothing sees you. Keep still.");
        if (now - was.since < STILL_TICKS || now % 5 != 0) return;
        for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(64), x -> x.getTarget() == p && !big(x))) m.setTarget(null);
    }

    static boolean hidden(ServerPlayer p) {
        if (Tarot.hidden(p) || CryptWares.stone(p) || masked(p)) return true;
        Stood s = STILL.get(p.getUUID());
        return s != null && running(p, REED, REED_TICKS) && p.level().getGameTime() - s.since >= STILL_TICKS && p.distanceToSqr(s.x, s.y, s.z) <= 0.01;
    }

    private static boolean afraid(Entity m) {
        Fright f = AFRAID.get(m.getId());
        return f != null && f.m == m;
    }

    /** Which of these players this night monster can go for (Game.tend). */
    static List<ServerPlayer> seen(Mob m, List<ServerPlayer> targets) {
        if (Shafts.helpless(m) || painted(m)) return List.of();
        if (AFRAID.isEmpty() && STILL.isEmpty() && !Tarot.anyHidden() && !CryptWares.anyStone() && !anyMask() || big(m)) return targets;
        if (afraid(m)) return List.of();
        List<ServerPlayer> l = new ArrayList<>(targets);
        l.removeIf(Wares::hidden);
        return l;
    }

    private static void target(LivingChangeTargetEvent e) {
        if (!(e.getNewTarget() instanceof ServerPlayer p)) return;
        if (Shafts.helpless(e.getEntity()) || painted(e.getEntity())) {
            e.setNewTarget(null);
            return;
        }
        if (!PAINTED.isEmpty() && e.getEntity() instanceof Mob m && paintable(m)) {
            Mob to = paintedNear(m);
            if (to != null) {
                e.setNewTarget(to);
                return;
            }
        }
        if (AFRAID.isEmpty() && STILL.isEmpty() && !Tarot.anyHidden() && !CryptWares.anyStone() && !anyMask() || big(e.getEntity())) return;
        if (afraid(e.getEntity()) || hidden(p)) e.setNewTarget(null);
    }

    /** This one forgets its player for so long, and goes there. */
    static void call(Mob m, Vec3 there, int ticks) {
        Fright f = new Fright(m, there, m.getServer().getTickCount() + ticks);
        f.to = true;
        AFRAID.put(m.getId(), f);
        m.setTarget(null);
        m.getNavigation().moveTo(there.x, there.y, there.z, 1.25);
    }

    private static void flee(int now) {
        for (Iterator<Fright> i = AFRAID.values().iterator(); i.hasNext(); ) {
            Fright f = i.next();
            if (now >= f.until || !f.m.isAlive() || f.m.isRemoved()) {
                i.remove();
                continue;
            }
            if (f.to) {
                if (now % 10 == 0 && f.m.position().distanceToSqr(f.from) > 4) f.m.getNavigation().moveTo(f.from.x, f.from.y, f.from.z, 1.25);
                continue;
            }
            if (now % 10 != 0 || !(f.m instanceof PathfinderMob pm) || !pm.getNavigation().isDone() && f.until - now < FEAR_TICKS - 12) continue;
            Vec3 away = DefaultRandomPos.getPosAway(pm, 16, 6, f.from);
            if (away != null) pm.getNavigation().moveTo(away.x, away.y, away.z, 1.35);
        }
    }

    static final class Reed extends Ware {
        Reed() {
            super(new Properties().stacksTo(8), "For a minute nothing sees you while you stand still.", "Move, and it does until you stand still again;", "hit or shoot, and it does for five seconds.", "Guardians are not fooled.");
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            if (level.isClientSide) return InteractionResultHolder.success(st);
            p.getPersistentData().putLong(REED, level.getGameTime() + REED_TICKS);
            STILL.remove(p.getUUID());
            sound(level, p.blockPosition(), SoundEvents.BAMBOO_WOOD_PLACE, 0.8F, 0.6F);
            tell(p, "Stand still.");
            used(p, st);
            return InteractionResultHolder.consume(st);
        }
    }

    static final class Fan extends Ware {
        Fan() {
            super(new Properties().durability(16), "Snap it open: monsters within " + FEAR_RANGE + " blocks in front of you", "run from what looks back at them. Sixteen times.", "Guardians do not scare.");
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            if (!(level instanceof ServerLevel sl)) return InteractionResultHolder.success(st);
            Vec3 eye = p.getEyePosition(), look = p.getLookAngle().multiply(1, 0, 1).normalize();
            List<Mob> l = sl.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(FEAR_RANGE), m -> {
                Vec3 to = m.position().subtract(p.position()).multiply(1, 0, 1);
                return m.isAlive() && monster(m) && !big(m) && to.length() <= FEAR_RANGE && (to.length() < 1.5 || to.normalize().dot(look) > 0.3) && m.hasLineOfSight(p);
            });
            if (l.isEmpty()) {
                tell(p, "There is nobody in front of you to frighten.");
                return InteractionResultHolder.fail(st);
            }
            for (Mob m : l) {
                AFRAID.put(m.getId(), new Fright(m, p.position(), sl.getServer().getTickCount() + FEAR_TICKS));
                m.setTarget(null);
                m.getNavigation().stop();
            }
            Vec3 at = eye.add(look.scale(2.2));
            sl.sendParticles(ParticleTypes.CRIT, at.x, at.y - 0.4, at.z, 10, 0.6, 0.3, 0.6, 0.2);
            sound(level, p.blockPosition(), SoundEvents.PHANTOM_FLAP, 1.2F, 0.7F);
            sound(level, p.blockPosition(), SoundEvents.PHANTOM_AMBIENT, 0.8F, 1.5F);
            p.getCooldowns().addCooldown(this, 200);
            st.hurtAndBreak(1, p, x -> x.broadcastBreakEvent(hand));
            return InteractionResultHolder.consume(st);
        }
    }

    // ---------------------------------------------------------------- the roots

    static final class SnareSeed extends Ware {
        SnareSeed() {
            super(new Properties().stacksTo(16), "Plant it on any floor: roots come up, five blocks", "across, and hold whatever walks in, for 45 seconds.", "They let players through.");
        }

        @Override
        public InteractionResult useOn(UseOnContext c) {
            if (!(c.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
            BlockPos foot = level.getBlockState(c.getClickedPos()).canBeReplaced() ? c.getClickedPos() : c.getClickedPos().relative(c.getClickedFace());
            Player p = c.getPlayer();
            int n = 0;
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    if (Math.abs(x) + Math.abs(z) == 4) continue;
                    for (int y = 1; y >= -1; y--) {
                        BlockPos at = foot.offset(x, y, z);
                        BlockState s = level.getBlockState(at);
                        if (!s.canBeReplaced() || !s.getFluidState().isEmpty() || s.is(SNARE_ROOTS.get()) || !SNARE_ROOTS.get().defaultBlockState().canSurvive(level, at) || p != null && !level.mayInteract(p, at)) continue;
                        level.setBlock(at, SNARE_ROOTS.get().defaultBlockState(), 3);
                        level.scheduleTick(at, SNARE_ROOTS.get(), ROOTS_TICKS + level.random.nextInt(20));
                        n++;
                        break;
                    }
                }
            }
            if (n == 0) return InteractionResult.FAIL;
            sound(level, foot, SoundEvents.ROOTS_PLACE, 1.4F, 0.5F);
            sound(level, foot, SoundEvents.CAVE_VINES_PLACE, 1.4F, 0.5F);
            if (p != null) used(p, c.getItemInHand());
            return InteractionResult.CONSUME;
        }
    }

    static final class SnareRoots extends Block {
        private static final VoxelShape SHAPE = box(1, 0, 1, 15, 9, 15);

        SnareRoots(Properties p) {
            super(p);
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos pos, CollisionContext c) {
            return SHAPE;
        }

        @Override
        @SuppressWarnings("deprecation")
        public boolean canSurvive(BlockState s, LevelReader level, BlockPos pos) {
            return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
        }

        @Override
        @SuppressWarnings("deprecation")
        public BlockState updateShape(BlockState s, Direction d, BlockState o, net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos other) {
            return d == Direction.DOWN && !canSurvive(s, level, pos) ? Blocks.AIR.defaultBlockState() : s;
        }

        @Override
        @SuppressWarnings("deprecation")
        public void tick(BlockState s, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
            level.destroyBlock(pos, false);
        }

        @Override
        @SuppressWarnings("deprecation")
        public void entityInside(BlockState s, Level level, BlockPos pos, Entity e) {
            if (monster(e) && !big(e)) e.makeStuckInBlock(s, new Vec3(0.04, 0.05, 0.04));
        }
    }

    // ---------------------------------------------------------------- the rest

    static final class Bottomless extends BucketItem {
        Bottomless() {
            super(() -> net.minecraft.world.level.material.Fluids.WATER, new Properties().stacksTo(1));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            return new InteractionResultHolder<>(super.use(level, p, hand).getResult(), st);      // poured, and as full as before
        }

        @Override
        public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> to, TooltipFlag flag) {
            say(to, "Pour out as much water as you like.", "Something down there keeps filling it.");
        }
    }

    static final class Soles extends Ware {
        Soles() {
            super(new Properties().stacksTo(8), "They grow onto your boots: for five minutes", "no blow can push you, not even off an edge.");
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            if (level.isClientSide) return InteractionResultHolder.success(st);
            if (p.getPersistentData().getLong(SOLES) - level.getGameTime() > SOLES_TICKS - 100 && running(p, SOLES, SOLES_TICKS)) return InteractionResultHolder.fail(st);
            p.getPersistentData().putLong(SOLES, level.getGameTime() + SOLES_TICKS);
            sound(level, p.blockPosition(), SoundEvents.DRIPSTONE_BLOCK_PLACE, 1.0F, 0.6F);
            sound(level, p.blockPosition(), SoundEvents.HONEY_BLOCK_STEP, 1.0F, 0.5F);
            tell(p, "You are not going anywhere.");
            used(p, st);
            return InteractionResultHolder.consume(st);
        }
    }

    static final class Jelly extends Ware {
        Jelly() {
            super(new Properties().stacksTo(8), "Eat it: you and everybody within " + JELLY_RANGE + " blocks", "are healed completely. It gets nobody back up.");
        }

        private static List<ServerPlayer> hurt(ServerLevel level, Player by) {
            GameState gs = GameState.get(level.getServer());
            return level.getEntitiesOfClass(ServerPlayer.class, by.getBoundingBox().inflate(JELLY_RANGE), p -> {
                GameState.RunPlayer rp = gs.players.get(p.getUUID());
                return p.isAlive() && !p.isSpectator() && (rp == null || !rp.downed) && p.getHealth() < p.getMaxHealth();
            });
        }

        @Override
        public UseAnim getUseAnimation(ItemStack st) {
            return UseAnim.EAT;
        }

        @Override
        public int getUseDuration(ItemStack st) {
            return 24;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            return net.minecraft.world.item.ItemUtils.startUsingInstantly(level, p, hand);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack st, Level level, LivingEntity e) {
            if (!(level instanceof ServerLevel sl) || !(e instanceof Player p)) return st;
            List<ServerPlayer> l = hurt(sl, p);
            if (l.isEmpty()) {
                tell(p, "Nobody here is hurt.");
                return st;
            }
            for (ServerPlayer o : l) {
                o.heal(o.getMaxHealth());
                sl.sendParticles(ParticleTypes.FALLING_HONEY, o.getX(), o.getY() + 1.4, o.getZ(), 14, 0.35, 0.5, 0.35, 0);
                sl.sendParticles(ParticleTypes.HEART, o.getX(), o.getY() + 2.1, o.getZ(), 3, 0.3, 0.2, 0.3, 0);
            }
            sound(level, p.blockPosition(), SoundEvents.HONEY_DRINK, 0.8F, 0.9F);
            sound(level, p.blockPosition(), SoundEvents.BEEHIVE_WORK, 1.0F, 0.8F);
            used(p, st);
            return st;
        }
    }

    static final class DredgeNet extends Ware {
        DredgeNet() {
            super(new Properties().durability(24), "Everything lying about within " + NET_RANGE + " blocks comes to you:", "dropped things, what hangs over the void, and", "experience. Twenty-four hauls.");
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            if (!(level instanceof ServerLevel sl)) return InteractionResultHolder.success(st);
            // Not the power-ups: those have to be fetched. And nothing that hangs in the air because it is part of a machine.
            List<Entity> l = sl.getEntities(p, p.getBoundingBox().inflate(NET_RANGE), x -> x.isAlive() && (!x.isNoGravity() || x.getPersistentData().getBoolean(Game.FLOATING)) && !x.isPassenger() && x.distanceToSqr(p) > 4
                    && (x instanceof ExperienceOrb || x instanceof ItemEntity i && !(i.getItem().hasTag() && i.getItem().getTag().contains(Powerups.TAG))));
            if (l.isEmpty()) {
                tell(p, "The net comes back empty.");
                return InteractionResultHolder.fail(st);
            }
            for (Entity x : l) {
                x.teleportTo(p.getX(), p.getY() + 0.3, p.getZ());
                x.setDeltaMovement(Vec3.ZERO);
                if (x.getPersistentData().getBoolean(Game.FLOATING)) {          // it was hanging over the void, waiting to be fetched
                    x.setNoGravity(false);
                    x.getPersistentData().remove(Game.FLOATING);
                }
            }
            sl.sendParticles(ParticleTypes.SPLASH, p.getX(), p.getY() + 0.4, p.getZ(), 30, 0.7, 0.2, 0.7, 0.1);
            sound(level, p.blockPosition(), SoundEvents.FISHING_BOBBER_RETRIEVE, 1.0F, 0.6F);
            sound(level, p.blockPosition(), SoundEvents.PLAYER_SPLASH, 0.7F, 0.8F);
            p.getCooldowns().addCooldown(this, 40);
            st.hurtAndBreak(1, p, x -> x.broadcastBreakEvent(hand));
            return InteractionResultHolder.consume(st);
        }
    }

    // ================================================================ the Foundry's

    static final class LunchTin extends Ware {
        LunchTin() {
            super(new Properties().stacksTo(1), "A meal, once a day, for as long as you have it.", "A different one each day. Nobody has seen who packs it.");
        }

        private static int today(ServerLevel level) {
            return GameState.get(level.getServer()).round + 1;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack st) {
            return UseAnim.EAT;
        }

        @Override
        public int getUseDuration(ItemStack st) {
            return 32;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            if (level instanceof ServerLevel sl) {
                if (st.hasTag() && st.getTag().getInt("NbDay") == today(sl)) {
                    tell(p, "Empty. It is packed again after the night.");
                    return InteractionResultHolder.fail(st);
                }
            }
            return net.minecraft.world.item.ItemUtils.startUsingInstantly(level, p, hand);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack st, Level level, LivingEntity e) {
            if (level instanceof ServerLevel sl && e instanceof ServerPlayer p) {
                Meals.Meal m = Meals.Meal.values()[Math.floorMod(today(sl) * 3 + (int) sl.getSeed(), 4)];
                Meals.snack(p);
                Meals.give(p, m);
                st.getOrCreateTag().putInt("NbDay", today(sl));
                sound(level, p.blockPosition(), SoundEvents.PLAYER_BURP, 0.5F, 0.9F);
            }
            return st;
        }
    }

    static final class SlagSapling extends Ware {
        SlagSapling() {
            super(new Properties().stacksTo(16), "Plant it: up comes a tree with ore in its crown,", "iron, copper, coal and a little gold.", "Bring a pickaxe.");
        }

        private static final int[][] CROWN = {{1, 3, 0}, {-1, 3, 0}, {0, 3, 1}, {0, 3, -1}, {1, 4, 0}, {-1, 4, 0}, {0, 4, 1}, {0, 4, -1}, {1, 3, 1}, {-1, 3, -1}, {0, 5, 0}};

        @Override
        public InteractionResult useOn(UseOnContext c) {
            if (!(c.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
            Player p = c.getPlayer();
            BlockPos foot = level.getBlockState(c.getClickedPos()).canBeReplaced() ? c.getClickedPos() : c.getClickedPos().relative(c.getClickedFace());
            boolean room = level.getBlockState(foot.below()).isFaceSturdy(level, foot.below(), Direction.UP);
            for (int y = 0; y < 5; y++) room &= level.getBlockState(foot.above(y)).canBeReplaced() && (p == null || level.mayInteract(p, foot.above(y)));
            for (int[] o : CROWN) room &= level.getBlockState(foot.offset(o[0], o[1], o[2])).canBeReplaced();
            if (!room) {
                if (p != null) tell(p, "It needs a floor, and six blocks of room above it.");
                return InteractionResult.FAIL;
            }
            long now = level.getGameTime();
            for (int y = 0; y < 5; y++) RISING.add(new Rising(level.dimension(), foot.above(y), now + 2 + y * 5L, Blocks.POLISHED_BASALT.defaultBlockState()));
            Block[] ores = {Blocks.IRON_ORE, Blocks.IRON_ORE, Blocks.IRON_ORE, Blocks.COPPER_ORE, Blocks.COPPER_ORE, Blocks.COAL_ORE, Blocks.COAL_ORE, Blocks.COAL_ORE, Blocks.IRON_ORE, Blocks.COAL_ORE, Blocks.GOLD_ORE};
            for (int i = 0; i < CROWN.length; i++) RISING.add(new Rising(level.dimension(), foot.offset(CROWN[i][0], CROWN[i][1], CROWN[i][2]), now + 26 + i * 3L, ores[i].defaultBlockState()));
            sound(level, foot, SoundEvents.BASALT_BREAK, 1.2F, 0.5F);
            if (p != null) used(p, c.getItemInHand());
            return InteractionResult.CONSUME;
        }
    }

    static final class Girder extends Ware {
        Girder() {
            super(new Properties().stacksTo(16), "Use it at an edge: a steel deck runs out ahead of you,", "two wide and up to " + GIRDER + " blocks long, or until it meets something.");
        }

        @Override
        public InteractionResult useOn(UseOnContext c) {
            Player p = c.getPlayer();
            if (!(c.getLevel() instanceof ServerLevel level) || p == null) return InteractionResult.SUCCESS;
            Direction out = c.getHorizontalDirection(), beside = out.getClockWise();
            BlockPos from = c.getClickedPos();
            int n = 0;
            for (int i = 1; i <= GIRDER; i++) {
                BlockPos at = from.relative(out, i);
                if (!level.getBlockState(at).canBeReplaced() || !level.mayInteract(p, at)) break;
                for (BlockPos q : new BlockPos[]{at, at.relative(beside)}) {
                    if (level.getBlockState(q).canBeReplaced() && level.mayInteract(p, q)) RISING.add(new Rising(level.dimension(), q, level.getGameTime() + i * 2L, Blocks.WAXED_WEATHERED_CUT_COPPER.defaultBlockState()));
                }
                n++;
            }
            if (n == 0) {
                tell(p, "It has to start at an edge.");
                return InteractionResult.FAIL;
            }
            sound(level, from, SoundEvents.PISTON_EXTEND, 1.2F, 0.5F);
            sound(level, from, SoundEvents.ANVIL_LAND, 0.4F, 0.6F);
            used(p, c.getItemInHand());
            return InteractionResult.CONSUME;
        }
    }

    static final class Rivet extends Ware {
        Rivet() {
            super(new Properties().stacksTo(1), "Use it once to mark where you stand.", "Use it again, from anywhere, and it pulls you back.", "Then it is spent.");
        }

        @Override
        public boolean isFoil(ItemStack st) {
            return st.hasTag() && st.getTag().contains("NbX");
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            if (!(p instanceof ServerPlayer sp)) return InteractionResultHolder.success(st);
            if (!isFoil(st)) {
                if (!sp.onGround()) {
                    tell(p, "Stand on something first.");
                    return InteractionResultHolder.fail(st);
                }
                net.minecraft.nbt.CompoundTag t = st.getOrCreateTag();
                t.putDouble("NbX", p.getX());
                t.putDouble("NbY", p.getY());
                t.putDouble("NbZ", p.getZ());
                t.putString("NbWhere", level.dimension().location().toString());
                sound(level, p.blockPosition(), SoundEvents.ANVIL_PLACE, 0.5F, 1.5F);
                tell(p, "Marked. Use it again to come back here.");
                p.getCooldowns().addCooldown(this, 20);
                return InteractionResultHolder.consume(st);
            }
            net.minecraft.nbt.CompoundTag t = st.getTag();
            if (!level.dimension().location().toString().equals(t.getString("NbWhere"))) {
                tell(p, "It cannot find the way from here.");
                return InteractionResultHolder.fail(st);
            }
            double x = t.getDouble("NbX"), y = t.getDouble("NbY"), z = t.getDouble("NbZ");
            BlockPos at = BlockPos.containing(x, y, z);
            level.getChunk(at);
            if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty() || !level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()
                    || level.getBlockState(BlockPos.containing(x, y - 0.2, z)).getCollisionShape(level, BlockPos.containing(x, y - 0.2, z)).isEmpty()) {
                tell(p, "There is nowhere to stand there any more.");
                return InteractionResultHolder.fail(st);
            }
            sound(level, p.blockPosition(), SoundEvents.CHAIN_BREAK, 1.0F, 0.6F);
            p.stopRiding();
            sp.teleportTo(x, y, z);
            p.setDeltaMovement(Vec3.ZERO);
            p.resetFallDistance();
            ((ServerLevel) level).sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y + 1, z, 20, 0.3, 0.6, 0.3, 0.1);
            sound(level, at, SoundEvents.ANVIL_LAND, 0.6F, 1.2F);
            used(p, st);
            return InteractionResultHolder.consume(st);
        }
    }

    static final class Paint extends Ware {
        Paint() {
            super(new Properties().stacksTo(8), "Throw it at a monster: for " + PAINTED_TICKS / 20 + " seconds all the others", "near it go for that one, and leave you alone.", "It does not take on guardians.");
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            if (!level.isClientSide) {
                Can c = new Can(CAN.get(), p, level);
                c.setItem(new ItemStack(this));
                c.shootFromRotation(p, p.getXRot(), p.getYRot(), -4F, 1.1F, 0.6F);
                level.addFreshEntity(c);
                sound(level, p.blockPosition(), SoundEvents.SPLASH_POTION_THROW, 0.8F, 0.6F);
                used(p, st);
            }
            return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
        }
    }

    static final RegistryObject<EntityType<Can>> CAN = ModMobs.ENTITIES.register("paint_can", () -> EntityType.Builder.<Can>of(Can::new, net.minecraft.world.entity.MobCategory.MISC)
            .sized(0.35F, 0.35F).clientTrackingRange(6).updateInterval(5).noSave().build("nightblock:paint_can"));

    static final class Can extends net.minecraft.world.entity.projectile.ThrowableItemProjectile {
        Can(EntityType<? extends Can> type, Level level) {
            super(type, level);
        }

        Can(EntityType<? extends Can> type, LivingEntity by, Level level) {
            super(type, by, level);
        }

        @Override
        protected Item getDefaultItem() {
            return HIVIS_PAINT.get();
        }

        @Override
        protected boolean canHitEntity(Entity e) {
            return super.canHitEntity(e) && !(e instanceof Player);
        }

        /** On the one it hits, or the nearest to where it bursts. */
        @Override
        protected void onHit(net.minecraft.world.phys.HitResult hit) {
            super.onHit(hit);
            if (!(level() instanceof ServerLevel sl) || isRemoved()) return;
            Vec3 at = hit.getLocation();
            Entity on = hit instanceof net.minecraft.world.phys.EntityHitResult eh ? eh.getEntity() : null;
            if (!paintable(on)) on = sl.getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(2.5), Wares::paintable).stream()
                    .min(java.util.Comparator.comparingDouble(m -> m.distanceToSqr(at))).orElse(null);
            splash(sl, at, 40, 0.5);
            sound(sl, BlockPos.containing(at), SoundEvents.SLIME_BLOCK_BREAK, 1.4F, 0.7F);
            sound(sl, BlockPos.containing(at), SoundEvents.METAL_BREAK, 1F, 0.8F);
            if (on instanceof Mob m) {
                PAINTED.put(m.getId(), new Painted(m, getOwner() instanceof ServerPlayer p ? p : null, sl.getGameTime() + PAINTED_TICKS));
                m.setTarget(null);                  // it is in its eyes as well: it goes for nobody, so the rest catch up with it
                m.getNavigation().stop();
            }
            else if (getOwner() instanceof ServerPlayer p) tell(p, "Nobody wears it. It has to land on a monster.");
            discard();
        }
    }

    private record Painted(Mob m, @Nullable ServerPlayer by, long until) {}

    private static final Map<Integer, Painted> PAINTED = new HashMap<>();
    private static final double PAINT_REACH = 20;

    private static void splash(ServerLevel sl, Vec3 at, int n, double r) {
        sl.sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1F, 0.86F, 0.05F), 1.6F), at.x, at.y, at.z, n, r, r, r, 0);
    }

    private static boolean paintable(@Nullable Entity e) {
        return e instanceof Mob m && m.isAlive() && monster(m) && !big(m) && !WonderTricks.turned(m);
    }

    /** The one in paint that the others are after. */
    static boolean painted(@Nullable Entity e) {
        if (PAINTED.isEmpty() || e == null) return false;
        Painted x = PAINTED.get(e.getId());
        return x != null && x.m == e && e.isAlive() && e.level().getGameTime() < x.until;
    }

    @Nullable
    private static Mob paintedNear(Mob m) {
        for (Painted x : PAINTED.values()) if (x.m != m && painted(x.m) && x.m.level() == m.level() && x.m.distanceToSqr(m) < PAINT_REACH * PAINT_REACH) return x.m;
        return null;
    }

    private static void wet() {
        for (Iterator<Painted> i = PAINTED.values().iterator(); i.hasNext(); ) {
            Painted x = i.next();
            if (x.m.isRemoved() || !painted(x.m)) {
                i.remove();
                if (x.m.level() instanceof ServerLevel sl) for (Mob m : sl.getEntitiesOfClass(Mob.class, x.m.getBoundingBox().inflate(PAINT_REACH + 8), o -> o.getTarget() == x.m)) m.setTarget(null);
                continue;
            }
            if (!(x.m.level() instanceof ServerLevel sl)) continue;
            if (sl.getGameTime() % 3 == 0) splash(sl, x.m.getBoundingBox().getCenter(), 5, x.m.getBbWidth() * 0.4);
            if (sl.getGameTime() % 10 != 0) continue;
            if (x.by != null) x.m.setLastHurtByPlayer(x.by);        // what they do to it counts as the thrower's
            for (Mob m : sl.getEntitiesOfClass(Mob.class, x.m.getBoundingBox().inflate(PAINT_REACH), o -> o != x.m && paintable(o) && !painted(o) && !painted(o.getTarget()) && !Shafts.helpless(o)))
                m.setTarget(x.m);
        }
    }

    static final class Crucible extends Ware {
        Crucible() {
            super(new Properties().durability(8), "Smelts all the ore and cooks all the food", "you carry, at once. Eight times.");
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            if (!(level instanceof ServerLevel sl)) return InteractionResultHolder.success(st);
            Inventory inv = p.getInventory();
            int n = 0;
            for (int i = 0; i < inv.items.size(); i++) {
                ItemStack in = inv.items.get(i);
                boolean ore = in.is(net.minecraftforge.common.Tags.Items.RAW_MATERIALS) || in.is(net.minecraftforge.common.Tags.Items.ORES);
                if (in.isEmpty() || !ore && !in.isEdible()) continue;
                ItemStack out = sl.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING, new net.minecraft.world.SimpleContainer(in.copyWithCount(1)), sl)
                        .map(r -> r.getResultItem(sl.registryAccess()).copy()).orElse(ItemStack.EMPTY);
                if (out.isEmpty() || !ore && !out.isEdible()) continue;
                out.setCount(Math.min(out.getMaxStackSize(), out.getCount() * in.getCount()));
                n += in.getCount();
                inv.items.set(i, out);
            }
            if (n == 0) {
                tell(p, "You carry no ore and nothing raw.");
                return InteractionResultHolder.fail(st);
            }
            sl.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 1, p.getZ(), 12, 0.3, 0.3, 0.3, 0.02);
            sound(level, p.blockPosition(), SoundEvents.BLASTFURNACE_FIRE_CRACKLE, 1.4F, 0.8F);
            sound(level, p.blockPosition(), SoundEvents.LAVA_EXTINGUISH, 0.5F, 1.2F);
            p.getCooldowns().addCooldown(this, 20);
            st.hurtAndBreak(1, p, x -> x.broadcastBreakEvent(hand));
            return InteractionResultHolder.consume(st);
        }
    }

    static final class Overtime extends Ware {
        Overtime() {
            super(new Properties().stacksTo(8), "Drink it: the good potion effects you have now", "last five minutes longer. Not strength or resistance.");
        }

        private static List<MobEffectInstance> stretch(LivingEntity e) {
            List<MobEffectInstance> l = new ArrayList<>();
            for (MobEffectInstance i : e.getActiveEffects()) {
                MobEffect m = i.getEffect();
                if (m.isBeneficial() && !m.isInstantenous() && !i.isInfiniteDuration() && !i.isAmbient() && i.getDuration() > 40
                        && m != MobEffects.DAMAGE_BOOST && m != MobEffects.DAMAGE_RESISTANCE && m != MobEffects.ABSORPTION) l.add(i);
            }
            return l;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack st) {
            return UseAnim.DRINK;
        }

        @Override
        public int getUseDuration(ItemStack st) {
            return 32;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            return net.minecraft.world.item.ItemUtils.startUsingInstantly(level, p, hand);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack st, Level level, LivingEntity e) {
            if (level.isClientSide || !(e instanceof Player p)) return st;
            List<MobEffectInstance> l = stretch(p);
            if (l.isEmpty()) {
                tell(p, "Nothing is working in you that could work longer.");
                return st;
            }
            for (MobEffectInstance i : l) p.addEffect(new MobEffectInstance(i.getEffect(), i.getDuration() + OVERTIME_TICKS, i.getAmplifier(), false, i.isVisible(), i.showIcon()));
            sound(level, p.blockPosition(), SoundEvents.BREWING_STAND_BREW, 1.0F, 0.8F);
            used(p, st);
            return st;
        }
    }

    static final class TimeCard extends Ware {
        private static String punched = "";

        TimeCard() {
            super(new Properties().stacksTo(8), "Punch it by day: the night comes two minutes later.", "Once a day, for everybody.");
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            if (!(level instanceof ServerLevel sl)) return InteractionResultHolder.success(st);
            GameState gs = GameState.get(sl.getServer());
            ServerLevel over = sl.getServer().overworld();
            long t = over.getDayTime(), day = t % 24000L, spent = day - Game.morning();
            String today = gs.origin.asLong() + "/" + gs.round;
            String no = gs.roundActive || day >= NbConfig.settings.nightStartTime ? "Too late. The night shift is on." : today.equals(punched) ? "Already punched today."
                    : spent < CARD_TICKS ? "The day has hardly begun. Keep it for later." : null;
            if (no != null) {
                tell(p, no);
                return InteractionResultHolder.fail(st);
            }
            punched = today;
            over.setDayTime(t - CARD_TICKS);
            for (ServerPlayer o : sl.getServer().getPlayerList().getPlayers()) {
                tell(o, "Two more minutes of daylight.");
                sound(o.level(), o.blockPosition(), SoundEvents.BELL_BLOCK, 0.8F, 0.8F);
            }
            sound(level, p.blockPosition(), SoundEvents.UI_STONECUTTER_TAKE_RESULT, 1.0F, 0.7F);
            used(p, st);
            return InteractionResultHolder.consume(st);
        }
    }

    // ================================================================ the Old Road's

    static final int PIE_RANGE = 24, ROAD_TICKS = 1200, ROAD_STONES = 60, BOUNTY = 20, NAIL_TICKS = 12000, CURE_TICKS = 6000;
    private static final String NAILS = "nbHobnailsUntil", POSTER = "nbPoster";
    private static final UUID NAILS_ID = UUID.fromString("7d0c5a52-6a0e-4c55-9d5e-0f4c1b7a9e31");
    /** Where each player last stood on something, for the Goose Feather. */
    private static final Map<UUID, BlockPos> STOOD = new HashMap<>();

    private static final class Laying {
        final long until;
        int left = ROAD_STONES, y;
        double x, z;

        Laying(Player p) {
            until = p.level().getGameTime() + ROAD_TICKS;
            x = p.getX();
            z = p.getZ();
            y = p.blockPosition().getY() - 1;
        }
    }

    private static final Map<UUID, Laying> LAYING = new HashMap<>();

    /** Every tick, for each player: the road under their feet, where they last stood, and the nails in their boots. */
    private static void onTheRoad(ServerPlayer p) {
        Laying r = LAYING.get(p.getUUID());
        if (r != null) lay(p, r);
        if (p.tickCount % 10 != 0) return;
        if (p.onGround() && !p.isSpectator() && p.level() == p.server.overworld() && stands(p.serverLevel(), p.blockPosition())) STOOD.put(p.getUUID(), p.blockPosition());
        net.minecraft.world.entity.ai.attributes.AttributeInstance step = p.getAttribute(net.minecraftforge.common.ForgeMod.STEP_HEIGHT_ADDITION.get());
        if (step == null) return;
        boolean on = running(p, NAILS, NAIL_TICKS), has = step.getModifier(NAILS_ID) != null;
        if (on && !has) step.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(NAILS_ID, "Hobnails", 0.6, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION));
        if (!on && has) {
            step.removeModifier(NAILS_ID);
            tell(p, "The hobnails have worn down.");
        }
    }

    private static boolean stands(ServerLevel level, BlockPos at) {
        return level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP) && level.getBlockState(at).getCollisionShape(level, at).isEmpty()
                && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty();
    }

    private static void lay(ServerPlayer p, Laying r) {
        ServerLevel level = p.serverLevel();
        if (level.getGameTime() > r.until || r.left <= 0 || !p.isAlive() || p.isSpectator()) {
            LAYING.remove(p.getUUID());
            tell(p, "That is the end of the road.");
            return;
        }
        double dx = p.getX() - r.x, dz = p.getZ() - r.z, d = Math.sqrt(dx * dx + dz * dz);
        r.x = p.getX();
        r.z = p.getZ();
        if (p.onGround()) r.y = BlockPos.containing(p.getX(), p.getY() - 0.2, p.getZ()).getY();
        if (d < 0.02 || d > 3 || p.getY() < r.y + 0.5 || p.getY() > r.y + 2.6 || p.isPassenger()) return;
        for (double ahead = 0; ahead <= 2.4 && r.left > 0; ahead += 0.6) {
            BlockPos at = BlockPos.containing(p.getX() + dx / d * ahead, r.y + 0.5, p.getZ() + dz / d * ahead);
            if (!level.getBlockState(at).canBeReplaced() || !level.mayInteract(p, at)) continue;
            BlockState b = (level.random.nextInt(4) == 0 ? Blocks.MOSSY_COBBLESTONE : level.random.nextInt(3) == 0 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState();
            level.setBlock(at, b, 3);
            level.playSound(null, at, b.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 0.6F, 0.8F);
            r.left--;
        }
    }

    /**
     * 0.187.0: where somebody who fell by day climbs back up (Game.voidCheck): where they last stood, or, when that is gone, the
     * nearest ground to it. Never the ground nearest to the fall itself: a jump would carry them over a gap they have not bridged.
     */
    static BlockPos climb(ServerPlayer p, ServerLevel level, GameState gs) {
        BlockPos was = STOOD.get(p.getUUID());
        // Another run's ground (they lie thousands of blocks apart), or none since the server started: what is nearest to the fall.
        if (was == null || Math.abs(was.getX() - p.getBlockX()) > 200 || Math.abs(was.getZ() - p.getBlockZ()) > 200)
            was = new BlockPos(p.getBlockX(), gs.origin.getY() + 1, p.getBlockZ());
        BlockPos best = null;
        double least = Double.MAX_VALUE;
        for (int r = 0; r <= 24 && (best == null || r * r < least); r++) for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            if (Math.max(Math.abs(x), Math.abs(z)) != r) continue;
            for (int y = -8; y <= 8; y++) {
                BlockPos q = was.offset(x, y, z);
                double d = q.distSqr(was);
                if (d < least && stands(level, q) && level.getFluidState(q).isEmpty() && level.getFluidState(q.above()).isEmpty()
                        && !level.getBlockState(q).is(net.minecraft.tags.BlockTags.FIRE)) {
                    least = d;
                    best = q;
                }
            }
        }
        return best;
    }

    /** Somebody has fallen into the void: with a feather on them, it carries them back (Game.voidCheck). */
    static boolean feather(ServerPlayer p, ServerLevel level, GameState gs) {
        GameState.RunPlayer rp = gs.players.get(p.getUUID());
        if (rp != null && rp.downed) return false;
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (!st.is(GOOSE_FEATHER.get())) continue;
            st.shrink(1);
            BlockPos at = STOOD.get(p.getUUID());
            p.stopRiding();
            if (at != null && stands(level, at)) p.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            else Game.toIsland(p, level, gs);
            p.setDeltaMovement(Vec3.ZERO);
            p.hurtMarked = true;
            p.resetFallDistance();
            level.sendParticles(new net.minecraft.core.particles.ItemParticleOption(ParticleTypes.ITEM, new ItemStack(net.minecraft.world.item.Items.FEATHER)), p.getX(), p.getY() + 1, p.getZ(), 30, 0.4, 0.7, 0.4, 0.05);
            sound(level, p.blockPosition(), SoundEvents.PHANTOM_FLAP, 1.0F, 1.4F);
            tell(p, "The feather carries you back.");
            return true;
        }
        return false;
    }

    /** This player killed a night monster: what the poster pays (Events.onMobDeath). */
    static void bounty(ServerPlayer p) {
        int left = p.getPersistentData().getInt(POSTER);
        if (left <= 0) return;
        ItemStack pay = new ItemStack(net.minecraft.world.item.Items.EMERALD);
        if (!p.getInventory().add(pay)) p.drop(pay, false);
        p.getPersistentData().putInt(POSTER, left - 1);
        p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5F, 0.7F);
        if (left == 1) tell(p, "The poster is paid off.");
    }

    /** They went down: nobody pays a bounty to somebody lying on the floor (Game.down). */
    static void torn(ServerPlayer p) {
        if (p.getPersistentData().getInt(POSTER) <= 0) return;
        p.getPersistentData().remove(POSTER);
        sound(p.level(), p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, 1.0F, 0.5F);
    }

    static final class SharedPie extends Ware {
        SharedPie() {
            super(new Properties().stacksTo(8), "Eat it: everybody within " + PIE_RANGE + " blocks heals faster until dawn.", "Friends keep a meal of their own.");
        }

        @Override
        public UseAnim getUseAnimation(ItemStack st) {
            return UseAnim.EAT;
        }

        @Override
        public int getUseDuration(ItemStack st) {
            return 32;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            return net.minecraft.world.item.ItemUtils.startUsingInstantly(level, p, hand);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack st, Level level, LivingEntity e) {
            if (!(level instanceof ServerLevel) || !(e instanceof ServerPlayer p)) return st;
            Meals.snack(p);
            Meals.pie(p, PIE_RANGE);
            sound(level, p.blockPosition(), SoundEvents.PARROT_FLY, 1.0F, 0.7F);
            used(p, st);
            return st;
        }
    }

    static final class SeedBed extends Ware {
        SeedBed() {
            super(new Properties().stacksTo(8), "Lay it on flat ground: a vegetable plot,", "five by five, watered and half grown.");
        }

        @Override
        public InteractionResult useOn(UseOnContext c) {
            Player p = c.getPlayer();
            if (!(c.getLevel() instanceof ServerLevel level) || p == null) return InteractionResult.SUCCESS;
            BlockPos foot = level.getBlockState(c.getClickedPos()).canBeReplaced() ? c.getClickedPos() : c.getClickedPos().relative(c.getClickedFace());
            BlockPos mid = foot.relative(c.getHorizontalDirection(), 2);
            String no = null;
            for (BlockPos at : BlockPos.betweenClosed(mid.offset(-2, 0, -2), mid.offset(2, 0, 2))) {
                if (!level.getBlockState(at).canBeReplaced() || !level.getBlockState(at.above()).canBeReplaced() || !level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP) || !level.mayInteract(p, at)) no = "It needs five by five blocks of flat, empty ground ahead of you.";
            }
            if (no == null && !level.getEntitiesOfClass(LivingEntity.class, new AABB(mid.offset(-2, 0, -2), mid.offset(3, 2, 3))).isEmpty()) no = "Somebody is standing in it.";
            if (no != null) {
                tell(p, no);
                return InteractionResult.FAIL;
            }
            Block[] rows = {Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES, Blocks.CARROTS, Blocks.WHEAT};
            BlockState soil = Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7);
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) if (x != 0 || z != 0) level.setBlock(mid.offset(x, 0, z), soil, 3);
            level.setBlock(mid, Blocks.WATER.defaultBlockState(), 3);
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) if (x != 0 || z != 0) level.setBlock(mid.offset(x, 1, z), ((CropBlock) rows[x + 2]).getStateForAge(4), 3);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, mid.getX() + 0.5, mid.getY() + 1.5, mid.getZ() + 0.5, 24, 1.6, 0.3, 1.6, 0);
            sound(level, mid, SoundEvents.ROOTED_DIRT_PLACE, 1.2F, 0.7F);
            sound(level, mid, SoundEvents.BONE_MEAL_USE, 1.0F, 0.8F);
            used(p, c.getItemInHand());
            return InteractionResult.CONSUME;
        }
    }

    static final class RolledRoad extends Ware {
        RolledRoad() {
            super(new Properties().stacksTo(8), "For a minute the road lays itself under your feet", "wherever you walk, up to " + ROAD_STONES + " stones.");
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            if (level.isClientSide) return InteractionResultHolder.success(st);
            if (LAYING.containsKey(p.getUUID()) || !p.onGround()) {
                tell(p, p.onGround() ? "The last one has not run out." : "Stand on something first.");
                return InteractionResultHolder.fail(st);
            }
            LAYING.put(p.getUUID(), new Laying(p));
            sound(level, p.blockPosition(), SoundEvents.GRAVEL_PLACE, 1.2F, 0.5F);
            tell(p, "Walk. It will keep up.");
            used(p, st);
            return InteractionResultHolder.consume(st);
        }
    }

    static final class GooseFeather extends Ware {
        GooseFeather() {
            super(new Properties().stacksTo(4), "Carry it. Fall into the void, and it sets you back", "where you last stood. One feather, one fall.");
        }
    }

    static final class Poster extends Ware {
        Poster() {
            super(new Properties().stacksTo(8), "Put it up: the next " + BOUNTY + " night monsters you kill", "pay you an emerald more each.", "Go down, and it is torn up.");
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            if (level.isClientSide) return InteractionResultHolder.success(st);
            int left = p.getPersistentData().getInt(POSTER);
            if (left > 0) {
                tell(p, "Yours is still up: " + left + " to go.");
                return InteractionResultHolder.fail(st);
            }
            p.getPersistentData().putInt(POSTER, BOUNTY);
            sound(level, p.blockPosition(), SoundEvents.PAINTING_PLACE, 1.0F, 0.8F);
            tell(p, "Wanted: " + BOUNTY + " of them, dead.");
            used(p, st);
            return InteractionResultHolder.consume(st);
        }
    }

    static final class Hobnails extends Ware {
        Hobnails() {
            super(new Properties().stacksTo(8), "For ten minutes your boots walk up", "whole blocks without a jump.");
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            if (level.isClientSide) return InteractionResultHolder.success(st);
            if (running(p, NAILS, NAIL_TICKS) && p.getPersistentData().getLong(NAILS) - level.getGameTime() > NAIL_TICKS - 100) return InteractionResultHolder.fail(st);
            p.getPersistentData().putLong(NAILS, level.getGameTime() + NAIL_TICKS);
            for (float f : new float[]{0.9F, 1.1F}) sound(level, p.blockPosition(), SoundEvents.SMITHING_TABLE_USE, 0.8F, f);
            tell(p, "They will climb anything one block high.");
            used(p, st);
            return InteractionResultHolder.consume(st);
        }
    }

    static final class CureAll extends Ware {
        private static final MobEffect[] CURES = {MobEffects.MOVEMENT_SPEED, MobEffects.REGENERATION, MobEffects.FIRE_RESISTANCE, MobEffects.JUMP, MobEffects.NIGHT_VISION,
                MobEffects.SLOW_FALLING, MobEffects.WATER_BREATHING, MobEffects.DIG_SPEED, MobEffects.INVISIBILITY};

        CureAll() {
            super(new Properties().stacksTo(8), "It does something good for five minutes.", "Nobody can say what.");
        }

        @Override
        public UseAnim getUseAnimation(ItemStack st) {
            return UseAnim.DRINK;
        }

        @Override
        public int getUseDuration(ItemStack st) {
            return 32;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            return net.minecraft.world.item.ItemUtils.startUsingInstantly(level, p, hand);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack st, Level level, LivingEntity e) {
            if (level.isClientSide || !(e instanceof Player p)) return st;
            List<MobEffect> l = new ArrayList<>(List.of(CURES));
            l.removeIf(p::hasEffect);                                             // something new, while there is anything left
            MobEffect m = l.isEmpty() ? CURES[level.random.nextInt(CURES.length)] : l.get(level.random.nextInt(l.size()));
            p.addEffect(new MobEffectInstance(m, CURE_TICKS, 0));
            p.displayClientMessage(Component.literal("It was ").append(m.getDisplayName()).append(".").withStyle(ChatFormatting.GRAY), true);
            sound(level, p.blockPosition(), SoundEvents.WITCH_DRINK, 1.0F, 0.8F);
            used(p, st);
            return st;
        }
    }

    static final class Parcel extends Ware {
        Parcel() {
            super(new Properties().stacksTo(8), "It was never delivered. In it is one of the things", "only a shop in another zone sells.");
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            if (level.isClientSide) return InteractionResultHolder.success(st);
            List<RegistryObject<Item>> others = new ArrayList<>(ALL);
            others.subList(ALL.indexOf(SHARED_PIE), ALL.indexOf(LOST_PARCEL) + 1).clear();       // not the Old Road's own
            ItemStack in = new ItemStack(others.get(level.random.nextInt(others.size())).get());
            p.displayClientMessage(Component.literal("Inside: ").append(in.getHoverName()).append(".").withStyle(ChatFormatting.GRAY), true);
            sound(level, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, 1.2F, 0.6F);
            sound(level, p.blockPosition(), SoundEvents.CHEST_OPEN, 0.5F, 1.4F);
            used(p, st);
            if (!p.getInventory().add(in)) p.drop(in, false);
            return InteractionResultHolder.consume(st);
        }
    }
}
