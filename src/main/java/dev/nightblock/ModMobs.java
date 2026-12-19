package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Nightblock's own entities. The monsters are vanilla mobs underneath (zombie, wolf, spider) with their own entity id so
 * they can have their own model and skin; what they do at night still comes from their "ability" in mobs.json (see
 * Specials). The Sentry Gun is the players' turret.
 */
public final class ModMobs {
    private ModMobs() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Nightblock.MODID);
    private static final List<RegistryObject<Item>> EGGS = new ArrayList<>();
    private static final List<Runnable> ATTRIBUTES = new ArrayList<>();
    private static EntityAttributeCreationEvent attributeEvent;

    public static final RegistryObject<EntityType<SpecialZombie>> BOMBER = zombie("bomber", 0.6F, 1.95F, 0xB02C24, 0xDECA7C, Zombie::createAttributes);
    public static final RegistryObject<EntityType<SpecialZombie>> ROTGUT = zombie("rotgut", 0.7F, 1.95F, 0x76A848, 0xE2D65C, Zombie::createAttributes);
    public static final RegistryObject<EntityType<SpecialZombie>> WAILER = zombie("wailer", 0.6F, 2.15F, 0xC4C8CC, 0x1C1A22, Zombie::createAttributes);
    public static final RegistryObject<EntityType<SpecialZombie>> BRUTE = zombie("brute", 0.75F, 2.4F, 0x56684A, 0x7A7E84, Zombie::createAttributes);
    public static final RegistryObject<EntityType<SpecialZombie>> GRAVECALLER = zombie("gravecaller", 0.6F, 1.95F, 0x482864, 0xD4AC40, Zombie::createAttributes);
    public static final RegistryObject<EntityType<SpecialZombie>> RISEN = zombie("risen", 0.6F, 1.85F, 0x96C4BE, 0x608080, Zombie::createAttributes);
    /** Boss: a furnace-bellied giant. */
    public static final RegistryObject<EntityType<SpecialZombie>> JUGGERNAUT = zombie("juggernaut", 1.2F, 3.9F, 0x3A3C42, 0xFF7A1E,
            () -> Zombie.createAttributes().add(Attributes.MAX_HEALTH, 100.0).add(Attributes.ATTACK_DAMAGE, 8.0).add(Attributes.MOVEMENT_SPEED, 0.24)
                    .add(Attributes.KNOCKBACK_RESISTANCE, 0.9).add(Attributes.ATTACK_KNOCKBACK, 1.0).add(Attributes.ARMOR, 4.0));
    /** Boss: a crowned skeleton in a robe. */
    public static final RegistryObject<EntityType<SpecialZombie>> REAPER_KING = zombie("reaper_king", 0.9F, 2.95F, 0x16161E, 0xA050FF,
            () -> Zombie.createAttributes().add(Attributes.MAX_HEALTH, 140.0).add(Attributes.ATTACK_DAMAGE, 6.0).add(Attributes.MOVEMENT_SPEED, 0.27)
                    .add(Attributes.KNOCKBACK_RESISTANCE, 0.5));
    public static final RegistryObject<EntityType<NightHound>> NIGHT_HOUND = ENTITIES.register("night_hound",
            () -> EntityType.Builder.<NightHound>of(NightHound::new, MobCategory.MONSTER).sized(0.75F, 1.0F).clientTrackingRange(10).build("nightblock:night_hound"));
    /** A Night Hound someone tamed with a Night Bone (see NightBone): a pet, not a monster. */
    public static final RegistryObject<EntityType<NightBone.TamedHound>> TAMED_HOUND = ENTITIES.register("tamed_night_hound",
            () -> EntityType.Builder.<NightBone.TamedHound>of(NightBone.TamedHound::new, MobCategory.CREATURE).sized(0.75F, 1.0F).clientTrackingRange(10)
                    .build("nightblock:tamed_night_hound"));
    public static final RegistryObject<EntityType<Leaper>> LEAPER = ENTITIES.register("leaper",
            () -> EntityType.Builder.<Leaper>of(Leaper::new, MobCategory.MONSTER).sized(1.4F, 0.9F).clientTrackingRange(8).build("nightblock:leaper"));
    public static final RegistryObject<EntityType<Keepers.Keeper>> KEEPER = ENTITIES.register("keeper",
            () -> EntityType.Builder.<Keepers.Keeper>of(Keepers.Keeper::new, MobCategory.MISC).sized(0.6F, 1.95F).clientTrackingRange(10).build("nightblock:keeper"));
    public static final RegistryObject<EntityType<Sentry>> SENTRY = ENTITIES.register("sentry",
            () -> EntityType.Builder.<Sentry>of(Sentry::new, MobCategory.MISC).sized(0.7F, 1.2F).clientTrackingRange(10).build("nightblock:sentry"));
    public static final RegistryObject<EntityType<Balloons.SkyBalloon>> SKY_BALLOON = ENTITIES.register("sky_balloon",
            () -> EntityType.Builder.<Balloons.SkyBalloon>of(Balloons.SkyBalloon::new, MobCategory.MISC).sized(1.2F, 1.2F)
                    .clientTrackingRange(10).updateInterval(20).fireImmune().build("nightblock:sky_balloon"));
    public static final RegistryObject<Item> SENTRY_KIT = ModContent.ITEMS.register("sentry_kit", () -> new SentryKit(new Item.Properties().stacksTo(4)));

    static {
        egg("night_hound", NIGHT_HOUND, 0x28262C, 0xCE541E);
        egg("leaper", LEAPER, 0xCEC4AA, 0x8C1E1E);
        Wardens.init();
    }

    private static RegistryObject<EntityType<SpecialZombie>> zombie(String name, float w, float h, int eggA, int eggB, Supplier<AttributeSupplier.Builder> attrs) {
        RegistryObject<EntityType<SpecialZombie>> type = ENTITIES.register(name,
                () -> EntityType.Builder.<SpecialZombie>of(SpecialZombie::new, MobCategory.MONSTER).sized(w, h).clientTrackingRange(10).build("nightblock:" + name));
        egg(name, type, eggA, eggB);
        ATTRIBUTES.add(() -> attributeEvent.put(type.get(), attrs.get().build()));
        return type;
    }

    static void egg(String name, RegistryObject<? extends EntityType<? extends Mob>> type, int a, int b) {
        EGGS.add(ModContent.ITEMS.register(name + "_spawn_egg", () -> new ForgeSpawnEggItem(type, a, b, new Item.Properties())));
    }

    static void attributes(EntityAttributeCreationEvent e) {
        attributeEvent = e;
        for (Runnable r : ATTRIBUTES) r.run();
        attributeEvent = null;
        e.put(NIGHT_HOUND.get(), Wolf.createAttributes().build());
        e.put(TAMED_HOUND.get(), Wolf.createAttributes().build());
        e.put(LEAPER.get(), Spider.createAttributes().build());
        e.put(KEEPER.get(), Keepers.Keeper.attributes().build());
        e.put(SENTRY.get(), Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40.0).add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 20.0).build());
        Wardens.attributes(e);
    }

    static void creativeTab(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            for (RegistryObject<Item> egg : EGGS) e.accept(egg);
        }
        if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) e.accept(SENTRY_KIT);
    }

    /** A zombie that keeps its hands empty, ignores daylight and water, and can wear plates that the client draws. */
    public static class SpecialZombie extends Zombie {
        private static final EntityDataAccessor<Boolean> PLATED = SynchedEntityData.defineId(SpecialZombie.class, EntityDataSerializers.BOOLEAN);

        public SpecialZombie(EntityType<? extends Zombie> type, Level level) {
            super(type, level);
        }

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            this.entityData.define(PLATED, false);
        }

        public boolean isPlated() {
            return this.entityData.get(PLATED);
        }

        public void setPlated(boolean plated) {
            this.entityData.set(PLATED, plated);
        }

        @Override
        public void addAdditionalSaveData(CompoundTag tag) {
            super.addAdditionalSaveData(tag);
            tag.putBoolean("NbPlated", isPlated());
        }

        @Override
        public void readAdditionalSaveData(CompoundTag tag) {
            super.readAdditionalSaveData(tag);
            setPlated(tag.getBoolean("NbPlated"));
        }

        @Override
        protected boolean isSunSensitive() {
            return false;
        }

        @Override
        protected boolean convertsInWater() {
            return false;
        }

        @Override
        protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        }

        @Override
        public boolean doHurtTarget(Entity target) {
            boolean hit = super.doHurtTarget(target);
            if (hit && getType() == REAPER_KING.get() && target instanceof LivingEntity le) {
                le.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0), this);
            }
            return hit;
        }

        @Override
        public float getVoicePitch() {
            EntityType<?> t = getType();
            float base = t == JUGGERNAUT.get() ? 0.45F : t == REAPER_KING.get() ? 0.55F : t == BRUTE.get() ? 0.6F : t == WAILER.get() ? 1.5F
                    : t == RISEN.get() ? 0.8F : t == GRAVECALLER.get() ? 0.7F : 1.0F;
            return base + (this.random.nextFloat() - this.random.nextFloat()) * 0.1F;
        }
    }

    /**
     * A wolf that was never anyone's pet: hostile to players, cannot be fed or bred. Only a Night Bone tames one (see
     * NightBone), and then it becomes a TamedHound.
     */
    public static class NightHound extends Wolf implements Enemy {
        public NightHound(EntityType<? extends Wolf> type, Level level) {
            super(type, level);
        }

        @Override
        protected void registerGoals() {
            super.registerGoals();
            this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
        }

        @Override
        public InteractionResult mobInteract(Player player, InteractionHand hand) {
            return InteractionResult.PASS;
        }

        @Override
        public boolean isFood(ItemStack stack) {
            return false;
        }

        @Override
        public boolean canMate(Animal other) {
            return false;
        }

        @Override
        public boolean removeWhenFarAway(double distance) {
            return false;
        }

        @Override
        public float getVoicePitch() {
            return 0.7F + (this.random.nextFloat() - this.random.nextFloat()) * 0.1F;
        }
    }

    /** A spider that never arrives with a rider. */
    public static class Leaper extends Spider {
        public Leaper(EntityType<? extends Spider> type, Level level) {
            super(type, level);
        }

        @Nullable
        @Override
        public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                            @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
            SpawnGroupData out = super.finalizeSpawn(level, difficulty, reason, data, tag);
            for (Entity rider : new ArrayList<>(getPassengers())) {
                rider.stopRiding();
                rider.discard();
            }
            return out;
        }
    }

    /**
     * The players' turret. It stands where it is put and shoots the nearest night monster it can see. Its kills count as
     * its owner's, so they pay out like any other. Sneak and right-click to pack it up again.
     */
    public static class Sentry extends AbstractGolem {
        @Nullable
        private UUID owner;
        private int cooldown;

        public Sentry(EntityType<? extends AbstractGolem> type, Level level) {
            super(type, level);
            setPersistenceRequired();
        }

        static double damage(int nights) {
            NbConfig.Settings s = NbConfig.settings;
            double d = s.sentryDamage + s.sentryDamagePerNight * Math.max(0, nights);
            return s.sentryDamageMax > 0 ? Math.min(d, Math.max(s.sentryDamage, s.sentryDamageMax)) : d;
        }

        @Nullable
        public UUID owner() {
            return owner;
        }

        public void setOwner(@Nullable UUID owner) {
            this.owner = owner;
        }

        @Override
        protected void registerGoals() {
            this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Mob.class, 5, true, false,
                    m -> m.isAlive() && m.getPersistentData().getBoolean(Game.WAVE)));
        }

        @Override
        protected void customServerAiStep() {
            super.customServerAiStep();
            if (cooldown > 0) cooldown--;
            LivingEntity t = getTarget();
            if (t == null || !t.isAlive()) return;
            double range = NbConfig.settings.sentryRange;
            if (distanceToSqr(t) > range * range || !hasLineOfSight(t)) return;
            getLookControl().setLookAt(t, 60.0F, 60.0F);
            if (cooldown > 0 || !(level() instanceof ServerLevel level)) return;
            cooldown = Math.max(2, NbConfig.settings.sentryIntervalTicks);
            ServerPlayer shooter = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
            DamageSource src = shooter != null ? level.damageSources().playerAttack(shooter) : level.damageSources().mobAttack(this);
            Vec3 motion = t.getDeltaMovement();   // shots do not shove the target around
            t.invulnerableTime = 0;
            int nights = GameState.get(level.getServer()).round;
            t.hurt(src, (float) damage(nights));
            t.setDeltaMovement(motion);
            Vec3 from = position().add(0, 1.0, 0);
            Vec3 to = t.position().add(0, t.getBbHeight() * 0.6, 0);
            Vec3 step = to.subtract(from);
            int n = Math.max(2, (int) (step.length() * 1.5));
            for (int i = 1; i <= n; i++) {
                Vec3 p = from.add(step.scale(i / (double) n));
                level.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.NEUTRAL, 0.5F, 1.7F);
        }

        @Override
        protected InteractionResult mobInteract(Player player, InteractionHand hand) {
            if (!player.isShiftKeyDown()) return InteractionResult.PASS;
            if (!level().isClientSide) {
                ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(SENTRY_KIT.get()));
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.NEUTRAL, 0.8F, 1.4F);
                discard();
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            // Teammates cannot shoot their own turret to bits by accident.
            if (source.getEntity() instanceof Player) return false;
            return super.hurt(source, amount);
        }

        @Override
        public boolean isPushable() {
            return false;
        }

        @Override
        public boolean removeWhenFarAway(double distance) {
            return false;
        }

        @Override
        protected SoundEvent getHurtSound(DamageSource source) {
            return SoundEvents.IRON_GOLEM_HURT;
        }

        @Override
        protected SoundEvent getDeathSound() {
            return SoundEvents.IRON_GOLEM_DEATH;
        }

        @Override
        public void addAdditionalSaveData(CompoundTag tag) {
            super.addAdditionalSaveData(tag);
            if (owner != null) tag.putUUID("NbOwner", owner);
        }

        @Override
        public void readAdditionalSaveData(CompoundTag tag) {
            super.readAdditionalSaveData(tag);
            owner = tag.hasUUID("NbOwner") ? tag.getUUID("NbOwner") : null;
        }
    }

    /** Use it on a block to set up a Sentry Gun there. */
    public static class SentryKit extends Item {
        public SentryKit(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult useOn(UseOnContext ctx) {
            if (!(ctx.getLevel() instanceof ServerLevel level) || !(ctx.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
            int cap = NbConfig.settings.maxSentries;
            if (level.getEntities(SENTRY.get(), e -> e.isAlive() && player.getUUID().equals(e.owner())).size() >= cap) {
                player.displayClientMessage(Component.literal("You can have " + cap + " Sentry Guns standing at once. Sneak + right-click one to pack it up.")
                        .withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
            BlockPos at = ctx.getClickedPos().relative(ctx.getClickedFace());
            Sentry sentry = SENTRY.get().create(level);
            if (sentry == null) return InteractionResult.FAIL;
            sentry.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, player.getYRot(), 0);
            sentry.setOwner(player.getUUID());
            sentry.setCustomName(Component.literal(player.getGameProfile().getName() + "'s Sentry").withStyle(ChatFormatting.AQUA));
            level.addFreshEntity(sentry);
            level.playSound(null, at, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.6F, 1.5F);
            ctx.getItemInHand().shrink(1);
            return InteractionResult.CONSUME;
        }
    }
}
