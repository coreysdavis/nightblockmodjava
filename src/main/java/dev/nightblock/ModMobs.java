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
    // 0.118.0
    public static final RegistryObject<EntityType<SpecialZombie>> SPITTER = zombie("spitter", 0.65F, 1.95F, 0x7E6A92, 0xC85CFF, Zombie::createAttributes);
    public static final RegistryObject<EntityType<SpecialZombie>> BROODMOTHER = zombie("broodmother", 1.0F, 2.5F, 0x8C6A62, 0xE8B7A0, Zombie::createAttributes);
    public static final RegistryObject<EntityType<SpecialZombie>> BROODLING = zombie("broodling", 0.6F, 1.95F, 0xB98E84, 0xFFD0A8, Zombie::createAttributes);
    public static final RegistryObject<EntityType<SpecialZombie>> LANTERNJAW = zombie("lanternjaw", 0.65F, 2.4F, 0x1E2A2E, 0xFFC24A, Zombie::createAttributes);
    public static final RegistryObject<EntityType<SpecialZombie>> HOLLOW = zombie("hollow", 0.6F, 1.95F, 0x8A7A58, 0xE8E2CC, Zombie::createAttributes);
    public static final RegistryObject<EntityType<SpecialZombie>> GRAVE_KNIGHT = zombie("grave_knight", 0.65F, 2.05F, 0x4C5560, 0x7A2430, Zombie::createAttributes);
    public static final RegistryObject<EntityType<BoneArcher>> RATTLER = archer("rattler", 0.6F, 1.85F, 0xCFC6AE, 0x5E4A3A);
    public static final RegistryObject<EntityType<BoneArcher>> GRAVEBOW = archer("gravebow", 0.6F, 2.25F, 0x26303C, 0xD8D2BE);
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
            () -> EntityType.Builder.<Sentry>of(Sentry::new, MobCategory.MISC).sized(0.8F, 1.6F).clientTrackingRange(10).build("nightblock:sentry"));
    public static final RegistryObject<EntityType<Balloons.SkyBalloon>> SKY_BALLOON = ENTITIES.register("sky_balloon",
            () -> EntityType.Builder.<Balloons.SkyBalloon>of(Balloons.SkyBalloon::new, MobCategory.MISC).sized(1.2F, 1.2F)
                    .clientTrackingRange(10).updateInterval(20).fireImmune().build("nightblock:sky_balloon"));
    public static final RegistryObject<EntityType<Coffinwright>> COFFINWRIGHT = ENTITIES.register("coffinwright",
            () -> EntityType.Builder.<Coffinwright>of(Coffinwright::new, MobCategory.MONSTER).sized(0.8F, 2.0F).clientTrackingRange(10)
                    .fireImmune().build("nightblock:coffinwright"));
    /** 0.137.0: a cluster of winged eyeballs (EyeBats). */
    public static final RegistryObject<EntityType<EyeBats.EyeBat>> EYE_BAT = ENTITIES.register("eye_bat",
            () -> EntityType.Builder.<EyeBats.EyeBat>of(EyeBats.EyeBat::new, MobCategory.MONSTER).sized(0.6F, 0.6F).clientTrackingRange(8)
                    .updateInterval(2).build("nightblock:eye_bat"));
    public static final RegistryObject<Item> SENTRY_KIT = ModContent.ITEMS.register("sentry_kit", () -> new SentryKit(new Item.Properties().stacksTo(4)));

    static {
        egg("night_hound", NIGHT_HOUND, 0x28262C, 0xCE541E);
        egg("leaper", LEAPER, 0xCEC4AA, 0x8C1E1E);
        egg("coffinwright", COFFINWRIGHT, 0xC9C6BC, 0x1A1820);
        egg("eye_bat", EYE_BAT, 0xE8DECD, 0x7A1C28);
        Wardens.init();
        NightTrap.init();
        Grenades.init();
        Goo.init();
    }

    private static RegistryObject<EntityType<SpecialZombie>> zombie(String name, float w, float h, int eggA, int eggB, Supplier<AttributeSupplier.Builder> attrs) {
        RegistryObject<EntityType<SpecialZombie>> type = ENTITIES.register(name,
                () -> EntityType.Builder.<SpecialZombie>of(SpecialZombie::new, MobCategory.MONSTER).sized(w, h).clientTrackingRange(10).build("nightblock:" + name));
        egg(name, type, eggA, eggB);
        ATTRIBUTES.add(() -> attributeEvent.put(type.get(), attrs.get().build()));
        return type;
    }

    private static RegistryObject<EntityType<BoneArcher>> archer(String name, float w, float h, int eggA, int eggB) {
        RegistryObject<EntityType<BoneArcher>> type = ENTITIES.register(name,
                () -> EntityType.Builder.<BoneArcher>of(BoneArcher::new, MobCategory.MONSTER).sized(w, h).clientTrackingRange(10).build("nightblock:" + name));
        egg(name, type, eggA, eggB);
        ATTRIBUTES.add(() -> attributeEvent.put(type.get(), net.minecraft.world.entity.monster.AbstractSkeleton.createAttributes().build()));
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
        e.put(COFFINWRIGHT.get(), Coffinwright.attributes().build());
        e.put(EYE_BAT.get(), EyeBats.attributes().build());
        e.put(KEEPER.get(), Keepers.Keeper.attributes().build());
        e.put(SENTRY.get(), Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 80.0).add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 20.0).build());
        e.put(Grenades.DISCO_HEN.get(), Grenades.DiscoHen.attributes().build());
        Wardens.attributes(e);
    }

    static void creativeTab(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            for (RegistryObject<Item> egg : EGGS) e.accept(egg);
        }
        if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            e.accept(SENTRY_KIT);
            for (RegistryObject<Item> kit : NightTrap.KITS) e.accept(kit);
            e.accept(Grenades.FRAG);
            e.accept(Grenades.HEN);
        }
    }

    /** A zombie that keeps its hands empty, ignores daylight and water, and can wear plates that the client draws. */
    public static class SpecialZombie extends Zombie {
        /** Its own sound names, so a player can give this creature alone their own sounds (see Voices). */
        @Override
        public void playSound(net.minecraft.sounds.SoundEvent s, float volume, float pitch) {
            super.playSound(Voices.voice(this, s), volume, pitch);
        }

        private static final EntityDataAccessor<Boolean> PLATED = SynchedEntityData.defineId(SpecialZombie.class, EntityDataSerializers.BOOLEAN);

        private static final EntityDataAccessor<Byte> BEAM = SynchedEntityData.defineId(SpecialZombie.class, EntityDataSerializers.BYTE);
        private static final EntityDataAccessor<org.joml.Vector3f> AIM = SynchedEntityData.defineId(SpecialZombie.class, EntityDataSerializers.VECTOR3);

        public SpecialZombie(EntityType<? extends Zombie> type, Level level) {
            super(type, level);
        }

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            this.entityData.define(PLATED, false);
            this.entityData.define(BEAM, (byte) 0);
            this.entityData.define(AIM, new org.joml.Vector3f());
        }

        /** A Lanternjaw's light (0.118.0): 0 none, 1 following somebody, 2 held still, 3 burning; and where it ends, from its feet. */
        void beam(int stage, Vec3 end) {
            if (end != null) this.entityData.set(AIM, end.subtract(position()).toVector3f());
            this.entityData.set(BEAM, (byte) stage);
        }

        int beam() {
            return this.entityData.get(BEAM);
        }

        /** Client only: the light's end as it is drawn, gliding after the real one. */
        @Nullable
        Vec3 shone, shoneBefore;

        @Override
        public void tick() {
            super.tick();
            if (!level().isClientSide) return;
            shoneBefore = shone;
            if (beam() == 0) {
                shone = null;
                return;
            }
            Vec3 goal = position().add(new Vec3(this.entityData.get(AIM)));
            shone = shone == null ? goal : shone.lerp(goal, beam() == 1 ? 0.3 : 1.0);
            if (shoneBefore == null) shoneBefore = shone;
        }

        @Override
        protected void customServerAiStep() {
            super.customServerAiStep();
            if (!Siege.holds(this)) return;
            getNavigation().stop();
            getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0);
            getLookControl().setLookAt(getTarget());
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
                    : t == RISEN.get() ? 0.8F : t == BROODMOTHER.get() ? 0.5F : t == SPITTER.get() ? 1.3F : t == BROODLING.get() ? 1.6F : t == GRAVE_KNIGHT.get() ? 0.7F
                    : t == LANTERNJAW.get() ? 0.6F : t == GRAVECALLER.get() ? 0.7F : 1.0F;
            return base + (this.random.nextFloat() - this.random.nextFloat()) * 0.1F;
        }
    }

    /**
     * A wolf that was never anyone's pet: hostile to players, cannot be fed or bred. Only a Night Bone tames one (see
     * NightBone), and then it becomes a TamedHound.
     */
    public static class NightHound extends Wolf implements Enemy {
        /** Its own sound names, so a player can give this creature alone their own sounds (see Voices). */
        @Override
        public void playSound(net.minecraft.sounds.SoundEvent s, float volume, float pitch) {
            super.playSound(Voices.voice(this, s), volume, pitch);
        }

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
        /** Its own sound names, so a player can give this creature alone their own sounds (see Voices). */
        @Override
        public void playSound(net.minecraft.sounds.SoundEvent s, float volume, float pitch) {
            super.playSound(Voices.voice(this, s), volume, pitch);
        }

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
     * its owner's, so they pay out like any other. Since 0.42.0 it needs looking after: it runs out of ammo, monsters
     * go for it while it fires, and it can be mended and upgraded (see the sentry* settings). Right-click with emeralds
     * refills it, with iron ingots mends it, empty-handed opens its panel; sneak + right-click packs it up, upgrades and all.
     */
    public static class Sentry extends AbstractGolem {
        private static final EntityDataAccessor<Byte> AMMO_PCT = SynchedEntityData.defineId(Sentry.class, EntityDataSerializers.BYTE);
        /** Sent to watching clients on every shot, for the recoil. */
        static final byte SHOT_EVENT = 101;
        static final String DRAWN_BY = "NbSentryDrawnBy";
        static final String DRAWN_UNTIL = "NbSentryDrawnUntil";
        static final String[] UPGRADES = {"range", "rate", "frost", "drum", "heavy"};
        static final String[] UPGRADE_NAMES = {"Long Barrel", "Quick Feed", "Frost Rounds", "Bigger Drum", "Heavy Rounds"};

        /** Its own sound names, so a player can give this creature alone their own sounds (see Voices). */
        @Override
        public void playSound(net.minecraft.sounds.SoundEvent s, float volume, float pitch) {
            super.playSound(Voices.voice(this, s), volume, pitch);
        }

        @Nullable
        private UUID owner;
        private int cooldown;
        /** Ticks left with a Spitter's goo in the works. */
        private int clogged;
        private int ammo = -1;
        private final int[] levels = new int[UPGRADES.length];
        private boolean warnedEmpty;
        private int dryClick;
        /** Client only: when the last shot was fired (tickCount), for the recoil. */
        private float shotAt = -100.0F;

        public Sentry(EntityType<? extends AbstractGolem> type, Level level) {
            super(type, level);
            setPersistenceRequired();
        }

        static double damage(int nights) {
            NbConfig.Settings s = NbConfig.settings;
            double d = s.sentryDamage + s.sentryDamagePerNight * Math.max(0, nights);
            return (s.sentryDamageMax > 0 ? Math.min(d, Math.max(s.sentryDamage, s.sentryDamageMax)) : d) * Game.keepUpNow();
        }

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(AMMO_PCT, (byte) 100);
        }

        @Nullable
        public UUID owner() {
            return owner;
        }

        public void setOwner(@Nullable UUID owner) {
            this.owner = owner;
        }

        int level(int i) {
            return levels[i];
        }

        int maxAmmo() {
            return Math.max(1, NbConfig.settings.sentryAmmo + levels[3] * NbConfig.settings.sentryAmmoPerDrum);
        }

        int ammo() {
            if (ammo < 0) ammo = maxAmmo();
            return ammo;
        }

        void setAmmo(int a) {
            ammo = Math.max(0, Math.min(maxAmmo(), a));
            if (ammo > 0) warnedEmpty = false;
            entityData.set(AMMO_PCT, (byte) Math.round(100.0 * ammo / maxAmmo()));
            label();
        }

        double range() {
            return NbConfig.settings.sentryRange + levels[0] * NbConfig.settings.sentryRangePerLevel;
        }

        /** Client: how full the drum is, 0..1, for the gauges. */
        public float ammoFraction() {
            return entityData.get(AMMO_PCT) / 100.0F;
        }

        /** Client: how far into its kick the head is, 1 just after a shot down to 0. */
        public float recoil(float ageInTicks) {
            float t = ageInTicks - shotAt;
            if (t < 0.0F || t > 6.0F) return 0.0F;
            return t < 1.0F ? t : 1.0F - (t - 1.0F) / 5.0F;
        }

        @Override
        public void handleEntityEvent(byte id) {
            if (id == SHOT_EVENT) shotAt = tickCount;
            else super.handleEntityEvent(id);
        }

        /** The name shows who it belongs to, its ammo and its health. */
        void label() {
            if (level().isClientSide) return;
            String who = getPersistentData().getString("NbOwnerName");
            int a = ammo();
            ChatFormatting ammoColour = a == 0 ? ChatFormatting.RED : a * 4 < maxAmmo() ? ChatFormatting.GOLD : ChatFormatting.GRAY;
            setCustomName(Component.literal((who.isEmpty() ? "" : who + "'s ") + "Sentry").withStyle(ChatFormatting.AQUA)
                    .append(Component.literal("  " + (a == 0 ? "NO AMMO" : a + " ammo")).withStyle(ammoColour))
                    .append(Component.literal("  " + (int) Math.ceil(getHealth()) + "/" + (int) getMaxHealth() + " hp").withStyle(ChatFormatting.GRAY)));
        }

        @Override
        public void setHealth(float h) {
            float before = getHealth();
            super.setHealth(h);
            if (levels != null && ammo >= 0 && (int) Math.ceil(before) != (int) Math.ceil(getHealth())) label();
        }

        @Override
        protected void registerGoals() {
            this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Mob.class, 5, true, false,
                    m -> m.isAlive() && m.getPersistentData().getBoolean(Game.WAVE)));
        }

        void clog(int ticks) {
            clogged = Math.max(clogged, ticks);
        }

        @Override
        protected void customServerAiStep() {
            super.customServerAiStep();
            if (cooldown > 0) cooldown--;
            if (clogged > 0 && clogged-- % 4 == 0 && level() instanceof ServerLevel sl)
                sl.sendParticles(new net.minecraft.core.particles.DustParticleOptions(Goo.VIOLET, 1.0F), getX(), getY() + 1.2, getZ(), 2, 0.2, 0.2, 0.2, 0.0);
            LivingEntity t = getTarget();
            if (t == null || !t.isAlive()) return;
            double range = range();
            if (distanceToSqr(t) > range * range || !hasLineOfSight(t)) return;
            getLookControl().setLookAt(t, 60.0F, 60.0F);
            if (cooldown > 0 || !(level() instanceof ServerLevel level)) return;
            if (ammo() <= 0) {
                outOfAmmo(level);
                return;
            }
            NbConfig.Settings s = NbConfig.settings;
            cooldown = Math.max(2, s.sentryIntervalTicks - levels[1] * s.sentryIntervalPerLevel);
            if (clogged > 0) cooldown = (int) Math.round(cooldown * Math.max(1, s.gooSentrySlow));
            setAmmo(ammo() - 1);
            ServerPlayer shooter = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
            DamageSource src = shooter != null ? level.damageSources().playerAttack(shooter) : level.damageSources().mobAttack(this);
            Vec3 motion = t.getDeltaMovement();   // shots do not shove the target around
            t.invulnerableTime = 0;
            int nights = GameState.get(level.getServer()).round;
            t.hurt(src, (float) (damage(nights) + levels[4] * s.sentryDamagePerLevel));
            t.setDeltaMovement(motion);
            if (levels[2] > 0 && t.isAlive()) {
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, levels[2] * s.sentryFrostTicksPerLevel, levels[2] - 1, false, true));
            }
            level.broadcastEntityEvent(this, SHOT_EVENT);
            Vec3 from = position().add(0, 1.3, 0);
            Vec3 to = t.position().add(0, t.getBbHeight() * 0.6, 0);
            Vec3 step = to.subtract(from);
            int n = Math.max(2, (int) (step.length() * 1.5));
            for (int i = 1; i <= n; i++) {
                Vec3 p = from.add(step.scale(i / (double) n));
                level.sendParticles(levels[2] > 0 ? ParticleTypes.SNOWFLAKE : ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
            Vec3 muzzle = from.add(step.normalize().scale(0.7));
            level.sendParticles(ParticleTypes.SMOKE, muzzle.x, muzzle.y, muzzle.z, 2, 0.05, 0.05, 0.05, 0.01);
            level.playSound(null, getX(), getY(), getZ(), Voices.voice(this, SoundEvents.FIREWORK_ROCKET_BLAST), SoundSource.NEUTRAL, 0.6F, 1.5F);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_GOLEM_STEP, SoundSource.NEUTRAL, 0.35F, 1.8F);
            if (tickCount % Math.max(1, s.sentryDrawTicks) < cooldown + 1) draw(level);
        }

        /** Calls a few nearby monsters onto itself: a firing turret is noticed. */
        private void draw(ServerLevel level) {
            NbConfig.Settings s = NbConfig.settings;
            if (s.sentryDrawCount <= 0 || s.sentryDrawRadius <= 0) return;
            long now = level.getGameTime();
            List<Mob> near = level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(s.sentryDrawRadius),
                    m -> m.isAlive() && m.getPersistentData().getBoolean(Game.WAVE) && !m.getPersistentData().getBoolean(Game.BOSS));
            int already = 0;
            for (Mob m : near) if (drawnTo(m, this)) already++;
            near.sort(java.util.Comparator.comparingDouble(this::distanceToSqr));
            for (Mob m : near) {
                if (already >= s.sentryDrawCount) break;
                if (m.getTarget() instanceof Sentry other && drawnTo(m, other)) continue;
                m.getPersistentData().putUUID(DRAWN_BY, getUUID());
                m.getPersistentData().putLong(DRAWN_UNTIL, now + s.sentryDrawSeconds * 20L);
                m.setTarget(this);
                already++;
            }
        }

        /** True while a monster is set on this Sentry (Game.tend leaves it be). */
        static boolean drawnTo(Mob m, @Nullable LivingEntity target) {
            if (!(target instanceof Sentry st) || !st.isAlive()) return false;
            var d = m.getPersistentData();
            return d.hasUUID(DRAWN_BY) && d.getUUID(DRAWN_BY).equals(st.getUUID()) && m.level().getGameTime() <= d.getLong(DRAWN_UNTIL);
        }

        private void outOfAmmo(ServerLevel level) {
            if (++dryClick % 30 == 1) {
                level.playSound(null, getX(), getY(), getZ(), Voices.voice(this, SoundEvents.DISPENSER_FAIL), SoundSource.NEUTRAL, 0.8F, 1.2F);
                level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 1.4, getZ(), 4, 0.15, 0.1, 0.15, 0.01);
            }
            if (!warnedEmpty) {
                warnedEmpty = true;
                ServerPlayer p = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
                if (p != null) p.displayClientMessage(Component.literal("Your Sentry is out of ammo! Right-click it with emeralds to refill it.")
                        .withStyle(ChatFormatting.GOLD), true);
            }
        }

        int refillCost() {
            int missing = maxAmmo() - ammo();
            if (missing <= 0) return 0;
            return Math.max(1, (int) Math.ceil(NbConfig.settings.sentryRefillCost * (double) missing / NbConfig.settings.sentryAmmo));
        }

        int repairCost() {
            float missing = getMaxHealth() - getHealth();
            if (missing < 0.5F) return 0;
            return Math.max(1, (int) Math.ceil(NbConfig.settings.sentryRepairCost * missing / getMaxHealth()));
        }

        boolean refill(ServerPlayer p) {
            int cost = refillCost();
            if (cost == 0) {
                p.displayClientMessage(Component.literal("This Sentry's drum is already full."), true);
                return false;
            }
            if (!Game.pay(p, cost)) {
                p.displayClientMessage(Component.literal("Refilling it costs " + cost + " emeralds.").withStyle(ChatFormatting.RED), true);
                return false;
            }
            setAmmo(maxAmmo());
            level().playSound(null, getX(), getY(), getZ(), Voices.voice(this, SoundEvents.ARMOR_EQUIP_CHAIN), SoundSource.NEUTRAL, 1.0F, 0.8F);
            p.displayClientMessage(Component.literal("Refilled: " + maxAmmo() + " shots, " + cost + " emeralds.").withStyle(ChatFormatting.GREEN), true);
            return true;
        }

        boolean repair(ServerPlayer p) {
            int cost = repairCost();
            if (cost == 0) {
                p.displayClientMessage(Component.literal("This Sentry is in one piece."), true);
                return false;
            }
            if (!Game.pay(p, cost)) {
                p.displayClientMessage(Component.literal("Mending it costs " + cost + " emeralds (or iron ingots).").withStyle(ChatFormatting.RED), true);
                return false;
            }
            setHealth(getMaxHealth());
            level().playSound(null, getX(), getY(), getZ(), Voices.voice(this, SoundEvents.IRON_GOLEM_REPAIR), SoundSource.NEUTRAL, 1.0F, 1.2F);
            return true;
        }

        /** How many levels upgrade i has (Heavy Rounds has its own price list). */
        static int upgradeLevels(int i) {
            return (i == 4 ? NbConfig.settings.sentryHeavyCosts : NbConfig.settings.sentryUpgradeCosts).size();
        }

        int upgradeCost(int i) {
            List<Integer> costs = i == 4 ? NbConfig.settings.sentryHeavyCosts : NbConfig.settings.sentryUpgradeCosts;
            return levels[i] < costs.size() ? costs.get(levels[i]) : -1;
        }

        boolean upgrade(ServerPlayer p, int i) {
            int cost = upgradeCost(i);
            if (cost < 0) return false;
            if (!Game.pay(p, cost)) {
                p.displayClientMessage(Component.literal(UPGRADE_NAMES[i] + " costs " + cost + " emeralds.").withStyle(ChatFormatting.RED), true);
                return false;
            }
            int before = maxAmmo(), a = ammo();
            levels[i]++;
            if (i == 3) a += maxAmmo() - before;   // the bigger drum comes loaded
            setAmmo(a);
            level().playSound(null, getX(), getY(), getZ(), Voices.voice(this, SoundEvents.SMITHING_TABLE_USE), SoundSource.NEUTRAL, 1.0F, 1.0F);
            return true;
        }

        @Override
        protected InteractionResult mobInteract(Player player, InteractionHand hand) {
            if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            ItemStack held = player.getMainHandItem();
            if (player.isShiftKeyDown()) {
                ItemHandlerHelper.giveItemToPlayer(player, packed());
                level().playSound(null, getX(), getY(), getZ(), Voices.voice(this, SoundEvents.IRON_GOLEM_REPAIR), SoundSource.NEUTRAL, 0.8F, 1.4F);
                discard();
            } else if (held.is(net.minecraft.world.item.Items.IRON_INGOT)) {
                if (getHealth() >= getMaxHealth()) {
                    p.displayClientMessage(Component.literal("This Sentry is in one piece."), true);
                } else {
                    heal((float) NbConfig.settings.sentryRepairPerIngot);
                    if (!p.isCreative()) held.shrink(1);
                    level().playSound(null, getX(), getY(), getZ(), Voices.voice(this, SoundEvents.IRON_GOLEM_REPAIR), SoundSource.NEUTRAL, 1.0F, 1.2F);
                    label();
                }
            } else if (held.is(net.minecraft.world.item.Items.EMERALD) || held.is(net.minecraft.world.item.Items.EMERALD_BLOCK)) {
                refill(p);
            } else if (held.isEmpty()) {
                SentryPanel.open(p, this);
            } else {
                return InteractionResult.PASS;
            }
            return InteractionResult.CONSUME;
        }

        /** Its kit, carrying its upgrades, ammo and health, for packing it up. */
        ItemStack packed() {
            ItemStack kit = new ItemStack(SENTRY_KIT.get());
            CompoundTag t = new CompoundTag();
            t.putIntArray("Levels", levels.clone());
            t.putInt("Ammo", ammo());
            t.putFloat("Health", getHealth());
            boolean plain = ammo() >= maxAmmo() && getHealth() >= getMaxHealth() && java.util.Arrays.stream(levels).allMatch(l -> l == 0);
            if (!plain) {
                kit.getOrCreateTag().put("NbSentry", t);
                List<String> parts = new ArrayList<>();
                for (int i = 0; i < UPGRADES.length; i++) if (levels[i] > 0) parts.add(UPGRADE_NAMES[i] + " " + levels[i]);
                kit.setHoverName(Component.literal("Sentry Gun" + (parts.isEmpty() ? "" : " (" + String.join(", ", parts) + ")"))
                        .withStyle(net.minecraft.network.chat.Style.EMPTY.withItalic(false).withColor(ChatFormatting.AQUA)));
            }
            return kit;
        }

        void unpack(@Nullable CompoundTag t) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(NbConfig.settings.sentryHealth);
            setHealth(getMaxHealth());
            if (t != null) {
                int[] l = t.getIntArray("Levels");
                for (int i = 0; i < Math.min(l.length, levels.length); i++) levels[i] = l[i];
                if (t.contains("Health")) setHealth(Math.max(1.0F, Math.min(getMaxHealth(), t.getFloat("Health"))));
            }
            setAmmo(t != null && t.contains("Ammo") ? t.getInt("Ammo") : maxAmmo());
        }

        @Override
        public void die(DamageSource cause) {
            super.die(cause);
            if (level() instanceof ServerLevel level && owner != null) {
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(owner);
                if (p != null) p.displayClientMessage(Component.literal("Your Sentry Gun was torn down!").withStyle(ChatFormatting.RED), true);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.8, getZ(), 12, 0.3, 0.4, 0.3, 0.02);
            }
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            // Teammates cannot shoot their own turret to bits by accident; their helpers neither.
            Entity by = source.getEntity();
            if (by instanceof Player || by instanceof Sentry || by instanceof NightBone.TamedHound || by instanceof Wardens.Warden) return false;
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
            tag.putInt("NbAmmo", ammo());
            tag.putIntArray("NbLevels", levels.clone());
        }

        @Override
        public void readAdditionalSaveData(CompoundTag tag) {
            super.readAdditionalSaveData(tag);
            owner = tag.hasUUID("NbOwner") ? tag.getUUID("NbOwner") : null;
            int[] l = tag.getIntArray("NbLevels");
            for (int i = 0; i < Math.min(l.length, levels.length); i++) levels[i] = l[i];
            if (!tag.contains("NbAmmo")) {
                // A Sentry from before 0.42.0: full drum, and the new health.
                getAttribute(Attributes.MAX_HEALTH).setBaseValue(NbConfig.settings.sentryHealth);
                setHealth(getMaxHealth());
            }
            setAmmo(tag.contains("NbAmmo") ? tag.getInt("NbAmmo") : maxAmmo());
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
            sentry.setYHeadRot(player.getYRot());
            sentry.setOwner(player.getUUID());
            sentry.getPersistentData().putString("NbOwnerName", player.getGameProfile().getName());
            ItemStack kit = ctx.getItemInHand();
            sentry.unpack(kit.getTag() != null && kit.getTag().contains("NbSentry") ? kit.getTag().getCompound("NbSentry") : null);
            level.addFreshEntity(sentry);
            level.playSound(null, at, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.6F, 1.5F);
            kit.shrink(1);
            return InteractionResult.CONSUME;
        }
    }
}
