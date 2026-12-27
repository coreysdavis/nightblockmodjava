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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * What only one shop sells (0.145.0): each of a zone's shops has one thing of its own. Food, supplies and tools; nothing here
 * makes a gun or a player hit harder. These eight are the Cemetery's.
 */
final class Wares {
    private Wares() {}

    static final int FED_TICKS = 12000, EMBALMED_TICKS = 3600, SEEN_TICKS = 400, SEEN_RANGE = 48, CHAIN = 24;
    private static final String FED = "nbFedUntil", EMBALMED = "nbEmbalmedUntil";
    static final List<RegistryObject<Item>> ALL = new ArrayList<>();

    static final RegistryObject<Block> GIBBET_CHAIN = ModContent.BLOCKS.register("gibbet_chain", () -> new ChainBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(0.4F, 6.0F).sound(SoundType.CHAIN).noCollission().noOcclusion().noLootTable().pushReaction(PushReaction.DESTROY)));

    static final RegistryObject<Item> FUNERAL_LOAF = ware("funeral_loaf", () -> new Ware(new Item.Properties().stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(20).saturationMod(0.5F).alwaysEat().build()), "Eat it, and you will not be hungry", "again for ten minutes.") {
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

    private static RegistryObject<Item> ware(String id, java.util.function.Supplier<Item> s) {
        RegistryObject<Item> r = ModContent.ITEMS.register(id, s);
        ALL.add(r);
        return r;
    }

    /** From ModContent, while things are being registered. */
    static void register() {
        MinecraftForge.EVENT_BUS.addListener(Wares::tick);
        MinecraftForge.EVENT_BUS.addListener(Wares::player);
        MinecraftForge.EVENT_BUS.addListener(Wares::effect);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.server.ServerStoppedEvent e) -> RISING.clear());
    }

    static boolean spade(ServerPlayer p) {
        return p.getMainHandItem().is(ROBBERS_SPADE.get());
    }

    private static void say(List<Component> to, String... lines) {
        for (String l : lines) to.add(Component.literal(l).withStyle(ChatFormatting.GRAY));
    }

    private static void tell(Player p, String s) {
        p.displayClientMessage(Component.literal(s).withStyle(ChatFormatting.GRAY), true);
    }

    private static void used(Player p, ItemStack st) {
        if (!p.getAbilities().instabuild) st.shrink(1);
    }

    private static void sound(Level level, BlockPos pos, SoundEvent s, float volume, float pitch) {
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
        if (e.phase != TickEvent.Phase.END || e.player.level().isClientSide || e.player.tickCount % 20 != 0) return;
        long now = e.player.level().getGameTime(), until = e.player.getPersistentData().getLong(FED);
        if (until == 0) return;
        if (now >= until || until > now + FED_TICKS) e.player.getPersistentData().remove(FED);
        else if (e.player.getFoodData().getFoodLevel() < 20) e.player.getFoodData().setFoodLevel(20);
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

    private record Rising(net.minecraft.resources.ResourceKey<Level> where, BlockPos at, long when) {}

    private static final List<Rising> RISING = new ArrayList<>();

    /** The wall comes up a row at a time, and never through anybody. */
    private static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || RISING.isEmpty()) return;
        for (Iterator<Rising> i = RISING.iterator(); i.hasNext(); ) {
            Rising r = i.next();
            ServerLevel level = e.getServer().getLevel(r.where);
            if (level != null && level.getGameTime() < r.when) continue;
            i.remove();
            if (level == null || !level.getBlockState(r.at).canBeReplaced() || !level.getEntitiesOfClass(LivingEntity.class, new AABB(r.at)).isEmpty()) continue;
            BlockState b = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
            level.setBlock(r.at, b, 3);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, b), r.at.getX() + 0.5, r.at.getY() + 0.1, r.at.getZ() + 0.5, 6, 0.4, 0.1, 0.4, 0.05);
            level.playSound(null, r.at, SoundEvents.DEEPSLATE_BRICKS_PLACE, SoundSource.BLOCKS, 0.7F, 0.6F);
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
                    RISING.add(new Rising(level.dimension(), at, level.getGameTime() + 1 + y * 4L + Math.abs(i)));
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
            super(new Properties().stacksTo(8), "Look through it once: for twenty seconds every monster", "within " + SEEN_RANGE + " blocks can be seen through walls.", "Your friends see them too.");
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            if (!(level instanceof ServerLevel sl)) return InteractionResultHolder.success(st);
            List<Mob> l = sl.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(SEEN_RANGE), m -> m.isAlive() && (m instanceof Enemy || m.getPersistentData().getBoolean(Game.WAVE)));
            if (l.isEmpty()) {
                tell(p, "Nothing looks back. The mask is still whole.");
                return InteractionResultHolder.fail(st);
            }
            for (Mob m : l) m.addEffect(new MobEffectInstance(MobEffects.GLOWING, SEEN_TICKS, 0, false, false));
            sound(level, p.blockPosition(), SoundEvents.SOUL_ESCAPE, 1.5F, 0.5F);
            sound(level, p.blockPosition(), SoundEvents.DECORATED_POT_SHATTER, 0.8F, 0.7F);
            sl.sendParticles(ParticleTypes.SCULK_SOUL, p.getX(), p.getEyeY(), p.getZ(), 10, 0.4, 0.3, 0.4, 0.03);
            used(p, st);
            return InteractionResultHolder.consume(st);
        }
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
}
