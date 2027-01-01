package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.RegistryObject;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Night traps (0.59.0): a plate put on the floor that goes off when a monster steps on it, then resets after a
 * cooldown. Animated with GeckoLib: while set, the blades sit sunk in the plate and the lamp pulses; when it goes off
 * the blades shoot up and the lamp goes dark; when it is set again the lamp pops back on with a click.
 * <ul>
 * <li>Gnasher Plate (jaws since 0.60.0): two toothed halves snap shut, hit hard and hold the monster nearly still.</li>
 * <li>Rime Plate: ice bursts out and freezes everything close by, slowing it to a crawl.</li>
 * <li>Arc Plate: two rods spark and the bolt jumps from monster to monster.</li>
 * <li>Cinder Plate: vents breathe fire and set everything close by alight.</li>
 * </ul>
 * Each plate has a number of uses (topped up with emeralds) and is packed up with sneak + right-click.
 * Settings: NbConfig.Settings maxTraps, trapUses ... arcJumps.
 */
public class NightTrap extends Entity implements GeoEntity {
    public enum Kind {
        GNASHER("gnasher_plate", "Gnasher Plate"),
        RIME("rime_plate", "Rime Plate"),
        ARC("arc_plate", "Arc Plate"),
        CINDER("cinder_plate", "Cinder Plate");

        public final String id, title;

        Kind(String id, String title) {
            this.id = id;
            this.title = title;
        }

        int cooldown() {
            NbConfig.Settings s = NbConfig.settings;
            return Math.max(10, switch (this) {
                case GNASHER -> s.gnasherCooldown;
                case RIME -> s.rimeCooldown;
                case ARC -> s.arcCooldown;
                case CINDER -> s.cinderCooldown;
            });
        }
    }

    public static final RegistryObject<EntityType<NightTrap>> TYPE = ModMobs.ENTITIES.register("night_trap",
            () -> EntityType.Builder.<NightTrap>of(NightTrap::new, MobCategory.MISC).sized(0.9F, 0.25F).clientTrackingRange(10)
                    .updateInterval(10).fireImmune().build("nightblock:night_trap"));
    public static final List<RegistryObject<Item>> KITS = new ArrayList<>();

    static {
        for (Kind k : Kind.values()) KITS.add(ModContent.ITEMS.register(k.id, () -> new Kit(k, new Item.Properties().stacksTo(8))));
    }

    /** Touch the class so the registrations above run. */
    static void init() {
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(NightTrap.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SPENT = SynchedEntityData.defineId(NightTrap.class, EntityDataSerializers.BOOLEAN);

    /** Set: the reset click, then the lamp pulsing. Spent: the blades shoot up, linger, sink back; the lamp stays dark. */
    private static final RawAnimation SET = RawAnimation.begin().thenPlay("rearm").thenLoop("armed");
    private static final RawAnimation SPRUNG = RawAnimation.begin().thenPlayAndHold("fire");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int uses;
    private int cooldown;
    @Nullable
    private UUID owner;

    public NightTrap(EntityType<? extends NightTrap> type, Level level) {
        super(type, level);
        uses = NbConfig.settings.trapUses;
    }

    public Kind kind() {
        Kind[] all = Kind.values();
        int i = entityData.get(KIND);
        return all[i >= 0 && i < all.length ? i : 0];
    }

    void setKind(Kind k) {
        entityData.set(KIND, k.ordinal());
    }

    public boolean spent() {
        return entityData.get(SPENT);
    }

    @Nullable
    public UUID owner() {
        return owner;
    }

    static double damage(int nights) {
        NbConfig.Settings s = NbConfig.settings;
        double d = s.trapDamage + s.trapDamagePerNight * Math.max(0, nights);
        return (s.trapDamageMax > 0 ? Math.min(d, Math.max(s.trapDamage, s.trapDamageMax)) : d) * Game.keepUpNow();
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, 0);
        entityData.define(SPENT, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        // The floor under it went: it drops as its kit.
        if (tickCount % 20 == 0 && !level.getBlockState(blockPosition().below()).isFaceSturdy(level, blockPosition().below(), net.minecraft.core.Direction.UP)
                && level.getBlockState(blockPosition()).getCollisionShape(level, blockPosition()).isEmpty()) {
            spawnAtLocation(packed());
            discard();
            return;
        }
        if (cooldown > 0) {
            if (--cooldown == 0) {
                if (uses <= 0) {
                    crumble(level);
                    return;
                }
                entityData.set(SPENT, false);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.BLOCKS, 0.8F, 1.5F);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.CROSSBOW_LOADING_END, SoundSource.BLOCKS, 0.6F, 1.2F);
            }
            return;
        }
        if (tickCount % 2 != 0) return;
        AABB plate = new AABB(getX() - 0.55, getY() - 0.1, getZ() - 0.55, getX() + 0.55, getY() + 0.9, getZ() + 0.55);
        List<LivingEntity> on = level.getEntitiesOfClass(LivingEntity.class, plate, NightTrap::prey);
        if (!on.isEmpty()) spring(level, on);
    }

    static boolean prey(LivingEntity e) {
        return e instanceof Enemy && e.isAlive() && !e.isSpectator();
    }

    private void spring(ServerLevel level, List<LivingEntity> on) {
        Kind k = kind();
        ServerPlayer by = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
        double d = damage(GameState.get(level.getServer()).round);
        Vec3 at = position();
        switch (k) {
            case GNASHER -> {
                for (LivingEntity e : on) {
                    hit(level, e, by, d, false);
                    // the jaws hold it: nearly still until they open again
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 5, false, true));
                    e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
                }
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK.defaultBlockState()),
                        at.x, at.y + 0.6, at.z, 18, 0.3, 0.3, 0.3, 0.1);
                sound(level, SoundEvents.EVOKER_FANGS_ATTACK, 1.0F, 1.3F);
                sound(level, SoundEvents.CHAIN_BREAK, 1.0F, 0.6F);
            }
            case RIME -> {
                for (LivingEntity e : around(level, 2.5)) {
                    hit(level, e, by, d * 0.4, false);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3, false, true));
                    e.setTicksFrozen(Math.max(e.getTicksFrozen(), 300));
                }
                level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y + 0.5, at.z, 60, 1.2, 0.4, 1.2, 0.05);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.PACKED_ICE.defaultBlockState()),
                        at.x, at.y + 0.4, at.z, 30, 0.5, 0.3, 0.5, 0.15);
                sound(level, SoundEvents.GLASS_BREAK, 1.0F, 0.7F);
                sound(level, SoundEvents.POWDER_SNOW_BREAK, 1.0F, 0.6F);
            }
            case ARC -> {
                LivingEntity first = on.get(0);
                hit(level, first, by, d * 1.2, false);
                Vec3 from = at.add(0, 0.6, 0);
                sparks(level, from, first);
                List<LivingEntity> struck = new ArrayList<>(List.of(first));
                LivingEntity last = first;
                for (int i = 0; i < NbConfig.settings.arcJumps; i++) {
                    LivingEntity prev = last;
                    LivingEntity next = level.getEntitiesOfClass(LivingEntity.class, prev.getBoundingBox().inflate(6.0), e -> prey(e) && !struck.contains(e))
                            .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(prev))).orElse(null);
                    if (next == null) break;
                    sparks(level, prev.position().add(0, prev.getBbHeight() * 0.6, 0), next);
                    hit(level, next, by, d * 0.7, false);
                    struck.add(next);
                    last = next;
                }
                sound(level, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.5F, 1.9F);
                sound(level, SoundEvents.BEACON_DEACTIVATE, 0.8F, 2.0F);
            }
            case CINDER -> {
                for (LivingEntity e : around(level, 1.8)) {
                    if (!e.fireImmune()) e.setSecondsOnFire(7);
                    hit(level, e, by, d * 0.5, true);
                }
                for (int i = 0; i < 3; i++) {
                    level.sendParticles(ParticleTypes.FLAME, at.x + (i - 1) * 0.3, at.y + 0.3, at.z, 25, 0.08, 0.6, 0.08, 0.04);
                }
                level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.3, at.z, 6, 0.3, 0.1, 0.3, 0.0);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 1.2, at.z, 8, 0.4, 0.4, 0.4, 0.02);
                sound(level, SoundEvents.BLAZE_SHOOT, 1.0F, 0.8F);
                sound(level, SoundEvents.FIRECHARGE_USE, 0.8F, 0.7F);
            }
        }
        uses--;
        cooldown = k.cooldown();
        entityData.set(SPENT, true);
    }

    private List<LivingEntity> around(ServerLevel level, double r) {
        return level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r, 1.0, r), NightTrap::prey);
    }

    private void hit(ServerLevel level, LivingEntity e, @Nullable ServerPlayer by, double amount, boolean fire) {
        DamageSource src = by != null ? level.damageSources().playerAttack(by) : fire ? level.damageSources().onFire() : level.damageSources().generic();
        e.invulnerableTime = 0;
        e.hurt(src, (float) amount);
    }

    private static void sparks(ServerLevel level, Vec3 from, LivingEntity to) {
        Vec3 end = to.position().add(0, to.getBbHeight() * 0.6, 0);
        Net.bolt(level, from, end);
        level.sendParticles(ParticleTypes.FLASH, end.x, end.y, end.z, 1, 0, 0, 0, 0);
        Vec3 step = end.subtract(from);
        int n = Math.max(4, (int) (step.length() * 4));
        for (int i = 0; i <= n; i++) {
            Vec3 p = from.add(step.scale(i / (double) n));
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 2, 0.06, 0.06, 0.06, 0.0);
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, end.x, end.y, end.z, 14, 0.25, 0.4, 0.25, 0.2);
    }

    private void sound(ServerLevel level, SoundEvent s, float vol, float pitch) {
        level.playSound(null, getX(), getY(), getZ(), s, SoundSource.BLOCKS, vol, pitch);
    }

    private void crumble(ServerLevel level) {
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.2, getZ(), 12, 0.3, 0.1, 0.3, 0.02);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState()),
                getX(), getY() + 0.2, getZ(), 20, 0.3, 0.1, 0.3, 0.1);
        sound(level, SoundEvents.ITEM_BREAK, 1.0F, 0.6F);
        discard();
    }

    ItemStack packed() {
        ItemStack kit = new ItemStack(KITS.get(kind().ordinal()).get());
        kit.getOrCreateTag().putInt("NbTrapUses", uses);
        return kit;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        ItemStack held = p.getMainHandItem();
        int max = NbConfig.settings.trapUses;
        if (p.isShiftKeyDown()) {
            ItemHandlerHelper.giveItemToPlayer(p, packed());
            sound((ServerLevel) level(), SoundEvents.ARMOR_EQUIP_IRON, 0.8F, 1.3F);
            discard();
        } else if ((held.is(Items.EMERALD) || held.is(Items.EMERALD_BLOCK) || held.isEmpty() && Purse.worn(p)) && uses < max) {   // 0.189.0: the purse pays
            int per = Math.max(1, NbConfig.settings.trapUsesPerEmerald);
            int cost = (max - uses + per - 1) / per;
            if (!Game.pay(p, cost)) {
                p.displayClientMessage(Component.literal("Topping it up costs " + cost + " emeralds.").withStyle(ChatFormatting.RED), true);
            } else {
                uses = max;
                sound((ServerLevel) level(), SoundEvents.ARMOR_EQUIP_CHAIN, 1.0F, 0.9F);
                p.displayClientMessage(Component.literal(kind().title + " topped up: " + uses + " uses, " + cost + " emeralds.").withStyle(ChatFormatting.GREEN), true);
            }
        } else {
            String state = spent() ? "resetting" : "set";
            p.displayClientMessage(Component.literal(kind().title + ": " + state + ", " + uses + " of " + max + " uses left."
                    + (uses < max ? " Emeralds top it up." : "") + " Sneak + right-click to pack it up."), true);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        Kind[] all = Kind.values();
        int k = tag.getInt("Kind");
        setKind(all[k >= 0 && k < all.length ? k : 0]);
        uses = tag.contains("Uses") ? tag.getInt("Uses") : NbConfig.settings.trapUses;
        cooldown = tag.getInt("Cooldown");
        entityData.set(SPENT, cooldown > 0);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Kind", kind().ordinal());
        tag.putInt("Uses", uses);
        tag.putInt("Cooldown", cooldown);
        if (owner != null) tag.putUUID("Owner", owner);
    }

    // ---------------------------------------------------------------- GeckoLib

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "trap", 0, state -> state.setAndContinue(spent() ? SPRUNG : SET)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    // ---------------------------------------------------------------- the kit

    public static class Kit extends Item {
        final Kind kind;

        public Kit(Kind kind, Properties props) {
            super(props);
            this.kind = kind;
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
            tip.add(Component.literal(switch (kind) {
                case GNASHER -> "Iron jaws snap shut on what steps in, and hold it.";
                case RIME -> "Freezes everything close by.";
                case ARC -> "The bolt jumps from monster to monster.";
                case CINDER -> "Sets everything close by alight.";
            }).withStyle(ChatFormatting.GRAY));
            int uses = stack.getTag() != null && stack.getTag().contains("NbTrapUses") ? stack.getTag().getInt("NbTrapUses") : NbConfig.settings.trapUses;
            tip.add(Component.literal(uses + " uses. Put it on the floor.").withStyle(ChatFormatting.DARK_GRAY));
        }

        @Override
        public InteractionResult useOn(UseOnContext ctx) {
            if (!(ctx.getLevel() instanceof ServerLevel level) || !(ctx.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
            if (ctx.getClickedFace() != net.minecraft.core.Direction.UP) {
                player.displayClientMessage(Component.literal("Traps go on top of a block.").withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
            BlockPos at = ctx.getClickedPos().above();
            if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty()
                    || !level.getEntitiesOfClass(NightTrap.class, new AABB(at)).isEmpty()) {
                player.displayClientMessage(Component.literal("There is no room for a trap there.").withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
            int cap = NbConfig.settings.maxTraps;
            if (level.getEntities(TYPE.get(), e -> e.isAlive() && player.getUUID().equals(e.owner)).size() >= cap) {
                player.displayClientMessage(Component.literal("You can have " + cap + " traps down at once. Sneak + right-click one to pack it up.")
                        .withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
            NightTrap trap = TYPE.get().create(level);
            if (trap == null) return InteractionResult.FAIL;
            trap.setKind(kind);
            trap.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Math.round(player.getYRot() / 90.0F) * 90.0F, 0);
            trap.owner = player.getUUID();
            ItemStack kit = ctx.getItemInHand();
            if (kit.getTag() != null && kit.getTag().contains("NbTrapUses")) trap.uses = Math.max(1, kit.getTag().getInt("NbTrapUses"));
            level.addFreshEntity(trap);
            level.playSound(null, at, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.5F, 1.6F);
            if (!player.isCreative()) kit.shrink(1);
            return InteractionResult.CONSUME;
        }
    }
}
