package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Relic pets (0.190.0). Bought once, with stars, on the Relic Shrine's Pets page, and then theirs for good; called with
 * emeralds, each run anew, at a shrine that stands in the world (not from /nb menu). One at a time each. Each has one job
 * and none of them fights (that is the Night Hound, NightBone): the Blind Dog smells out the next special monster or boss
 * before anyone sees it, the Hand fetches what lies about, the Lantern Moth hangs over a friend who is down or a powerup,
 * and the Pallid Hen lays eggs. The German Shepherd and the Tuxedo Pit Bull are only good dogs, and meant to be sweet
 * (user 2027-01-02, for their child): the one place here where nothing is wrong. They are company first: nothing here decides a night.
 *
 * What is called is kept with the player (their persistent data), not in the world: the creature itself is never saved,
 * and is made anew beside its owner whenever it is missing (they logged in, or went somewhere else).
 */
final class Pets {
    private Pets() {}

    enum Kind {
        DOG("blind_dog", "The Blind Dog", "It has no eyes, and does not need them. It growls toward the nearest special monster or boss until you have seen it."),
        HAND("hand", "The Hand", "Somebody's left hand, wedding ring and all. It fetches emeralds and whatever lies about, but leaves powerups to you."),
        MOTH("lantern_moth", "The Lantern Moth", "It has a face, and the face is asleep. It hangs its light over a friend who is down, or a powerup that lies about."),
        HEN("pallid_hen", "The Pallid Hen", "Somebody opened it, put something in, and sewed it shut. It still lays eggs."),
        SHEPHERD("german_shepherd", "German Shepherd", "A good dog, with nothing wrong with it at all. It comes along, sits when told, and loves to be petted."),
        PIT_BULL("pit_bull", "Tuxedo Pit Bull", "A good dog in its best black and white. It comes along, sits when told, and loves to be petted.");

        final String id, title, about;

        Kind(String id, String title, String about) {
            this.id = id;
            this.title = title;
            this.about = about;
        }

        int stars() {
            NbConfig.Settings s = NbConfig.settings;
            return switch (this) {
                case DOG -> s.petDogStars;
                case HAND -> s.petHandStars;
                case MOTH -> s.petMothStars;
                case HEN -> s.petHenStars;
                case SHEPHERD -> s.petShepherdStars;
                case PIT_BULL -> s.petPitBullStars;
            };
        }

        /** In a sentence. */
        String called() {
            return title.startsWith("The ") ? title : "Your " + title;
        }

        static Kind of(String id) {
            for (Kind k : values()) if (k.id.equals(id)) return k;
            return null;
        }
    }

    static final RegistryObject<EntityType<BlindDog>> DOG = ModMobs.ENTITIES.register("blind_dog",
            () -> EntityType.Builder.<BlindDog>of(BlindDog::new, MobCategory.MISC).sized(0.7F, 0.95F).clientTrackingRange(8).noSave().build("nightblock:blind_dog"));
    static final RegistryObject<EntityType<CrawlingHand>> HAND = ModMobs.ENTITIES.register("crawling_hand",
            () -> EntityType.Builder.<CrawlingHand>of(CrawlingHand::new, MobCategory.MISC).sized(0.6F, 0.6F).clientTrackingRange(8).noSave().build("nightblock:crawling_hand"));
    static final RegistryObject<EntityType<LanternMoth>> MOTH = ModMobs.ENTITIES.register("lantern_moth",
            () -> EntityType.Builder.<LanternMoth>of(LanternMoth::new, MobCategory.MISC).sized(0.6F, 0.6F).clientTrackingRange(8).noSave().build("nightblock:lantern_moth"));
    static final RegistryObject<EntityType<PallidHen>> HEN = ModMobs.ENTITIES.register("pallid_hen",
            () -> EntityType.Builder.<PallidHen>of(PallidHen::new, MobCategory.MISC).sized(0.6F, 0.9F).clientTrackingRange(8).noSave().build("nightblock:pallid_hen"));
    static final RegistryObject<EntityType<GoodDog>> SHEPHERD = ModMobs.ENTITIES.register("german_shepherd",
            () -> EntityType.Builder.<GoodDog>of(GoodDog::new, MobCategory.MISC).fireImmune().sized(0.7F, 1.0F).clientTrackingRange(8).noSave().build("nightblock:german_shepherd"));
    static final RegistryObject<EntityType<GoodDog>> PIT_BULL = ModMobs.ENTITIES.register("pit_bull",
            () -> EntityType.Builder.<GoodDog>of(GoodDog::new, MobCategory.MISC).fireImmune().sized(0.7F, 0.85F).clientTrackingRange(8).noSave().build("nightblock:pit_bull"));
    /** Their pictures for the shrine's list. */
    static final Map<Kind, RegistryObject<Item>> ICONS = new java.util.EnumMap<>(Kind.class);

    /** Loaded with ModMobs, so that the types above are registered in time. */
    static void init() {
        for (Kind k : Kind.values()) ICONS.put(k, ModContent.ITEMS.register("pet_" + k.id, () -> new Item(new Item.Properties().stacksTo(1))));
    }

    static AttributeSupplier.Builder attributes(double speed) {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30.0).add(Attributes.MOVEMENT_SPEED, speed).add(Attributes.FOLLOW_RANGE, 40.0);
    }

    static EntityType<? extends Pet> type(Kind k) {
        return switch (k) {
            case DOG -> DOG.get();
            case HAND -> HAND.get();
            case MOTH -> MOTH.get();
            case HEN -> HEN.get();
            case SHEPHERD -> SHEPHERD.get();
            case PIT_BULL -> PIT_BULL.get();
        };
    }

    // ---------------------------------------------------------------- whose is out

    private static final String TAG = "NbPet";
    private static final Map<UUID, Pet> OUT = new HashMap<>();

    static void reset() {
        OUT.clear();
    }

    private static CompoundTag data(ServerPlayer p) {
        CompoundTag all = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        return all.getCompound(TAG);
    }

    private static void keep(ServerPlayer p, CompoundTag t) {
        CompoundTag all = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        all.put(TAG, t);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, all);
    }

    private static long day(MinecraftServer server) {
        return server.overworld().getDayTime() / 24000L;
    }

    /** The pet this player has called this run, if it lives. */
    @Nullable
    static Kind out(ServerPlayer p, GameState gs) {
        CompoundTag t = data(p);
        return t.getInt("run") == gs.run && !t.contains("died") ? Kind.of(t.getString("kind")) : null;
    }

    /** Lost today: nothing comes when called before the next morning. */
    static boolean mourning(ServerPlayer p, GameState gs) {
        CompoundTag t = data(p);
        return t.getInt("run") == gs.run && t.contains("died") && day(p.server) <= t.getLong("died");
    }

    static void call(ServerPlayer p, GameState gs, Kind k) {
        CompoundTag t = new CompoundTag();
        t.putString("kind", k.id);
        t.putInt("run", gs.run);
        keep(p, t);
        dismiss(p.getUUID(), true);
        bring(p, k);
    }

    /** /nb debug pet off. */
    static void send(ServerPlayer p) {
        keep(p, new CompoundTag());
        dismiss(p.getUUID(), true);
    }

    private static void dismiss(UUID id, boolean puff) {
        Pet pet = OUT.remove(id);
        if (pet == null || pet.isRemoved()) return;
        if (puff) pet.puff();
        pet.discard();
    }

    /** They leave (or the server stops): what the Hand has in it goes into their pockets, before those are saved. */
    static void forget(ServerPlayer p) {
        Pet pet = OUT.get(p.getUUID());
        if (pet instanceof CrawlingHand h) h.emptyInto(p);
        if (pet != null && !pet.isRemoved()) remember(p, pet);
        dismiss(p.getUUID(), false);
    }

    static void stopping(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) forget(p);
    }

    private static void remember(ServerPlayer p, Pet pet) {
        CompoundTag t = data(p);
        t.putFloat("hp", pet.getHealth());
        t.putBoolean("stay", pet.staying());
        keep(p, t);
    }

    static void tick(MinecraftServer server, GameState gs) {
        if (server.overworld().getGameTime() % 10 != 0) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Kind k = gs.over || p.isSpectator() || !p.isAlive() ? null : out(p, gs);
            Pet pet = OUT.get(p.getUUID());
            if (k == null) {
                if (pet != null) dismiss(p.getUUID(), true);
                continue;
            }
            if (pet != null && !pet.isRemoved() && pet.isAlive() && pet.level() == p.level() && pet.kind() == k) {
                if (pet.distanceToSqr(p) > (pet.staying() ? 64 * 64 : pet.reach() * pet.reach())) pet.home(p);
                continue;
            }
            if (pet != null) {
                if (!pet.isRemoved()) remember(p, pet);
                dismiss(p.getUUID(), false);
            }
            bring(p, k);
        }
        OUT.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null && gone(id));
    }

    private static boolean gone(UUID id) {
        Pet pet = OUT.get(id);
        if (pet != null && !pet.isRemoved()) pet.discard();
        return true;
    }

    private static void bring(ServerPlayer p, Kind k) {
        Vec3 at = beside(p);
        if (at == null) return;                         // in the air, on a line: in a moment
        Pet pet = type(k).create(p.serverLevel());
        if (pet == null) return;
        CompoundTag t = data(p);
        pet.belong(p.getUUID());
        AttributeInstance hp = pet.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(Math.max(1, NbConfig.settings.petHealth));
        pet.setHealth(t.contains("hp") ? Mth.clamp(t.getFloat("hp"), 1, pet.getMaxHealth()) : pet.getMaxHealth());
        pet.stay(t.getBoolean("stay"));
        pet.moveTo(at.x, at.y, at.z, p.getYRot(), 0);
        pet.setYHeadRot(p.getYRot());
        p.serverLevel().addFreshEntity(pet);
        OUT.put(p.getUUID(), pet);
        pet.puff();
        pet.hello();
    }

    /** Somewhere to stand next to this player; null while there is none. */
    @Nullable
    static Vec3 beside(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        BlockPos c = p.blockPosition();
        for (int r = 1; r <= 3; r++) for (int i = 0; i < 12; i++) {
            BlockPos at = c.offset(level.random.nextInt(r * 2 + 1) - r, 0, level.random.nextInt(r * 2 + 1) - r);
            for (int dy : new int[]{0, 1, -1}) {
                BlockPos q = at.above(dy);
                if (!q.equals(c) && stands(level, q)) return Vec3.atBottomCenterOf(q);
            }
        }
        return p.onGround() ? p.position() : null;
    }

    private static boolean stands(ServerLevel level, BlockPos q) {
        BlockState under = level.getBlockState(q.below());
        return under.isFaceSturdy(level, q.below(), net.minecraft.core.Direction.UP) && level.getFluidState(q).isEmpty()
                && level.getBlockState(q).getCollisionShape(level, q).isEmpty() && level.getBlockState(q.above()).getCollisionShape(level, q.above()).isEmpty();
    }

    // ---------------------------------------------------------------- any of them

    abstract static class Pet extends PathfinderMob {
        private static final EntityDataAccessor<Boolean> STAY = SynchedEntityData.defineId(Pet.class, EntityDataSerializers.BOOLEAN);

        @Nullable protected UUID owner;

        Pet(EntityType<? extends Pet> type, Level level) {
            super(type, level);
            setPersistenceRequired();
            setMaxUpStep(1.0F);
        }

        abstract Kind kind();

        /** How far off it may be before it is brought back. */
        double reach() {
            return 20;
        }

        abstract void hello();

        void belong(UUID id) {
            owner = id;
        }

        @Nullable
        ServerPlayer owner() {
            return owner == null || !(level() instanceof ServerLevel sl) ? null : sl.getServer().getPlayerList().getPlayer(owner);
        }

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(STAY, false);
        }

        boolean staying() {
            return entityData.get(STAY);
        }

        void stay(boolean on) {
            entityData.set(STAY, on);
        }

        void puff() {
            if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.SOUL, getX(), getY() + 0.3, getZ(), 8, 0.25, 0.15, 0.25, 0.01);
        }

        void home(ServerPlayer p) {
            Vec3 at = beside(p);
            if (at == null) return;
            getNavigation().stop();
            setDeltaMovement(Vec3.ZERO);
            fallDistance = 0;
            moveTo(at.x, at.y, at.z, getYRot(), 0);
        }

        @Override
        protected void registerGoals() {
            goalSelector.addGoal(0, new FloatGoal(this));
            goalSelector.addGoal(5, new Follow(this));
        }

        @Override
        protected InteractionResult mobInteract(Player player, InteractionHand hand) {
            if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (level().isClientSide) return InteractionResult.SUCCESS;
            if (!player.getUUID().equals(owner)) return InteractionResult.PASS;
            stay(!staying());
            getNavigation().stop();
            player.displayClientMessage(Component.literal(kind().called() + (staying() ? " waits here." : " comes with you.")).withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }

        /** Nobody's shot stops in it: only the player's own hand finds it, and that is worked out on their side. */
        @Override
        public boolean isPickable() {
            return level().isClientSide && super.isPickable();
        }

        @Override
        public boolean isPushable() {
            return false;
        }

        @Override
        protected void pushEntities() {}

        @Override
        public boolean hurt(DamageSource source, float amount) {
            if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
            if (source.getEntity() instanceof Player || source.getEntity() instanceof ModMobs.Sentry || source.getEntity() instanceof Wardens.Warden) return false;
            if (source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)) return false;
            return super.hurt(source, amount);
        }

        @Override
        protected void onBelowWorld() {
            ServerPlayer p = owner();
            if (p != null && p.level() == level() && beside(p) != null) home(p);
            else discard();                             // it comes back beside them
        }

        @Override
        public boolean causeFallDamage(float distance, float mult, DamageSource source) {
            return false;
        }

        @Override
        public void die(DamageSource source) {
            super.die(source);
            ServerPlayer p = owner();
            if (p == null) return;
            CompoundTag t = data(p);
            t.putLong("died", day(p.server));
            t.remove("hp");
            keep(p, t);
            OUT.remove(p.getUUID());
            p.displayClientMessage(Component.literal(kind().called() + " is gone until morning.").withStyle(ChatFormatting.DARK_RED), true);
        }

        @Override
        public boolean shouldDropExperience() {
            return false;
        }

        @Override
        public boolean removeWhenFarAway(double distance) {
            return false;
        }

        @Override
        public boolean canBeLeashed(Player player) {
            return false;
        }

        /** Turns the whole of it to a place. */
        protected void face(double x, double z) {
            float yaw = (float) (Mth.atan2(z - getZ(), x - getX()) * Mth.RAD_TO_DEG) - 90F;
            float now = Mth.approachDegrees(getYRot(), yaw, 18);
            setYRot(now);
            yBodyRot = now;
            setYHeadRot(now);
        }
    }

    /** Keeps near its owner, without standing on their heels. */
    private static final class Follow extends Goal {
        private final Pet pet;

        Follow(Pet pet) {
            this.pet = pet;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            ServerPlayer p = pet.owner();
            return p != null && !pet.staying() && p.level() == pet.level() && pet.distanceToSqr(p) > 20;
        }

        @Override
        public boolean canContinueToUse() {
            ServerPlayer p = pet.owner();
            return p != null && !pet.staying() && p.level() == pet.level() && pet.distanceToSqr(p) > 7;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ServerPlayer p = pet.owner();
            if (p == null) return;
            pet.getLookControl().setLookAt(p, 20, 20);
            if (pet.tickCount % 8 == 0) pet.getNavigation().moveTo(p, pet.distanceToSqr(p) > 90 ? 1.45 : 1.1);
        }

        @Override
        public void stop() {
            pet.getNavigation().stop();
        }
    }

    // ---------------------------------------------------------------- the Blind Dog

    static final class BlindDog extends Pet {
        static final byte CALM = 0, POINT = 1, SNARL = 2;
        private static final EntityDataAccessor<Byte> SCENT = SynchedEntityData.defineId(BlindDog.class, EntityDataSerializers.BYTE);

        /** What it smells now, and everything its owner has already seen for themselves. */
        @Nullable private Mob prey;
        private final java.util.Set<UUID> seen = new java.util.HashSet<>();
        private long growlAt;
        private int growls;

        BlindDog(EntityType<? extends BlindDog> type, Level level) {
            super(type, level);
        }

        @Override
        Kind kind() {
            return Kind.DOG;
        }

        @Override
        void hello() {
            playSound(Sfx.event("pet_dog_sniff"), 1.0F, 1.0F);
        }

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(SCENT, CALM);
        }

        byte scent() {
            return entityData.get(SCENT);
        }

        @Override
        protected void registerGoals() {
            super.registerGoals();
            goalSelector.addGoal(2, new Point());
        }

        /** The nearest special monster or boss to its owner that they have not looked at yet. */
        private void sniff() {
            ServerPlayer p = owner();
            prey = null;
            if (p == null || p.level() != level()) return;
            double r = NbConfig.settings.petDogRange, best = r * r;
            List<Mob> about = level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(r), m -> m.isAlive()
                    && (m.getPersistentData().getBoolean(Game.SPECIAL) || m.getPersistentData().getBoolean(Game.BOSS)));
            if (about.isEmpty()) {
                seen.clear();
                return;
            }
            Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
            for (Mob m : about) {
                if (seen.contains(m.getUUID())) continue;
                double d = m.distanceToSqr(p);
                if (d < 18 * 18 && look.dot(m.getEyePosition().subtract(eye).normalize()) > 0.6 && p.hasLineOfSight(m)) {
                    seen.add(m.getUUID());
                    continue;
                }
                if (d < best) {
                    best = d;
                    prey = m;
                }
            }
        }

        @Override
        public void customServerAiStep() {
            super.customServerAiStep();
            if (tickCount % 10 != 0) return;
            Mob had = prey;
            sniff();
            if (prey != had) {
                growls = 0;
                if (prey != null) growlAt = level().getGameTime() + 10;
            }
            if (prey == null) {
                entityData.set(SCENT, CALM);
                if (random.nextInt(50) == 0) playSound(Sfx.event("pet_dog_sniff"), 0.5F, 0.95F + random.nextFloat() * 0.1F);
            }
        }

        /** Goes a few steps ahead of its owner on that side, stands stiff and growls: the sound comes from where to look. */
        private final class Point extends Goal {
            Point() {
                setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
            }

            @Override
            public boolean canUse() {
                return prey != null && prey.isAlive() && owner() != null && distanceToSqr(owner()) < 14 * 14;
            }

            @Override
            public boolean requiresUpdateEveryTick() {
                return true;
            }

            @Override
            public void tick() {
                ServerPlayer p = owner();
                if (p == null || prey == null) return;
                long now = level().getGameTime();
                Vec3 way = prey.position().subtract(p.position()).multiply(1, 0, 1).normalize();
                // To one side of the line, the side it is on already: never between their gun and what comes.
                Vec3 side = new Vec3(-way.z, 0, way.x);
                if (side.dot(position().subtract(p.position())) < 0) side = side.scale(-1);
                Vec3 spot = p.position().add(way.scale(3)).add(side.scale(2));
                double off = Math.hypot(spot.x - getX(), spot.z - getZ());
                if (!staying() && off > 1.5 && now % 10 == 0) getNavigation().moveTo(spot.x, spot.y, spot.z, 1.35);
                else if (off < 1.0) getNavigation().stop();
                if (getNavigation().isInProgress()) return;
                face(prey.getX(), prey.getZ());
                boolean near = prey.distanceToSqr(p) < 16 * 16;
                entityData.set(SCENT, near ? SNARL : POINT);
                if (now < growlAt) return;
                playSound(Sfx.event(near ? "pet_dog_snarl" : "pet_dog_growl"), near ? 1.6F : 1.2F, 0.94F + random.nextFloat() * 0.1F);
                growlAt = now + (near ? 45 : 75) * (++growls > 6 ? 2 : 1);      // it does not go on for ever about the same one
            }

            @Override
            public void stop() {
                entityData.set(SCENT, CALM);
                getNavigation().stop();
            }
        }

        @Override
        protected SoundEvent getHurtSound(DamageSource source) {
            return Sfx.event("pet_dog_dies");
        }

        @Override
        protected SoundEvent getDeathSound() {
            return Sfx.event("pet_dog_dies");
        }
    }

    // ---------------------------------------------------------------- the Hand

    static final class CrawlingHand extends Pet {
        private static final EntityDataAccessor<ItemStack> HELD = SynchedEntityData.defineId(CrawlingHand.class, EntityDataSerializers.ITEM_STACK);

        @Nullable private ItemEntity goal;
        private long giveUpAt, lookAt;
        /** Could not be reached: not tried again before this time. */
        private final Map<UUID, Long> not = new HashMap<>();

        CrawlingHand(EntityType<? extends CrawlingHand> type, Level level) {
            super(type, level);
        }

        @Override
        Kind kind() {
            return Kind.HAND;
        }

        @Override
        double reach() {
            return NbConfig.settings.petHandRange + 12;
        }

        @Override
        void hello() {
            playSound(Sfx.event("pet_hand_tap"), 1.0F, 1.0F);
        }

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(HELD, ItemStack.EMPTY);
        }

        ItemStack held() {
            return entityData.get(HELD);
        }

        private void hold(ItemStack st) {
            entityData.set(HELD, st);
        }

        @Override
        protected void registerGoals() {
            super.registerGoals();
            goalSelector.addGoal(2, new Fetch());
        }

        /** Worth the walk: left lying, not thrown down by somebody, not a powerup, and not at another player's feet. */
        private boolean wants(ItemEntity it, ServerPlayer p) {
            if (!it.isAlive() || it.hasPickUpDelay() || it.getAge() < 20 || it.getOwner() != null || it.getItem().isEmpty()) return false;
            if (it.getItem().hasTag() && it.getItem().getTag().contains(Powerups.TAG)) return false;
            double r = NbConfig.settings.petHandRange, d = it.distanceToSqr(p);
            if (d > r * r || d < 9 || not.getOrDefault(it.getUUID(), 0L) > level().getGameTime()) return false;
            for (Player o : level().players())
                if (o != p && !o.isSpectator() && o.distanceToSqr(it) < 36 && o.distanceToSqr(it) < d) return false;
            return true;
        }

        @Nullable
        private ItemEntity find(ServerPlayer p) {
            List<ItemEntity> all = level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(NbConfig.settings.petHandRange), it -> wants(it, p));
            // Emeralds first, then whatever is nearest.
            all.sort(java.util.Comparator.<ItemEntity>comparingInt(it -> it.getItem().is(net.minecraft.world.item.Items.EMERALD) ? 0 : 1).thenComparingDouble(this::distanceToSqr));
            for (int i = 0; i < all.size() && i < 4; i++) {
                ItemEntity it = all.get(i);
                Path way = getNavigation().createPath(it, 1);
                if (way != null && way.canReach()) return it;
                not.put(it.getUUID(), level().getGameTime() + 400);
            }
            return null;
        }

        private void grab(ItemEntity first) {
            ItemStack st = first.getItem().copy();
            first.discard();
            for (ItemEntity it : level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(2.5), x -> x != first && x.isAlive() && !x.hasPickUpDelay() && x.getOwner() == null)) {
                if (st.getCount() >= st.getMaxStackSize()) break;
                if (!ItemStack.isSameItemSameTags(st, it.getItem())) continue;
                int n = Math.min(st.getMaxStackSize() - st.getCount(), it.getItem().getCount());
                st.grow(n);
                ItemStack rest = it.getItem().copy();
                rest.shrink(n);
                if (rest.isEmpty()) it.discard();
                else it.setItem(rest);
            }
            hold(st);
            playSound(Sfx.event("pet_hand_grab"), 0.8F, 0.95F + random.nextFloat() * 0.1F);
        }

        /** At its owner's feet, to be picked up in the usual way (so that a purse, or a full pocket, works as ever). */
        private void give(Vec3 at) {
            ItemStack st = held();
            if (st.isEmpty()) return;
            hold(ItemStack.EMPTY);
            ItemEntity it = new ItemEntity(level(), at.x, at.y + 0.2, at.z, st.copy());
            it.setDeltaMovement(Vec3.ZERO);
            it.setNoPickUpDelay();
            level().addFreshEntity(it);
        }

        void emptyInto(ServerPlayer p) {
            ItemStack st = held();
            if (st.isEmpty()) return;
            hold(ItemStack.EMPTY);
            net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(p, st.copy());
        }

        /** Whatever takes it out of the world, what it held is not lost. */
        @Override
        public void remove(RemovalReason reason) {
            if (!level().isClientSide && !held().isEmpty()) {
                ServerPlayer p = owner();
                if (p != null && p.isAlive()) emptyInto(p);
                else if (reason == RemovalReason.KILLED || reason == RemovalReason.DISCARDED) give(position());
            }
            super.remove(reason);
        }

        private final class Fetch extends Goal {
            Fetch() {
                setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
            }

            @Override
            public boolean canUse() {
                ServerPlayer p = owner();
                if (p == null || p.level() != level()) return false;
                if (!held().isEmpty()) return true;
                if (staying() || level().getGameTime() < lookAt) return false;     // goals are only asked every other tick: no tickCount % n here
                lookAt = level().getGameTime() + 10;
                goal = find(p);
                giveUpAt = level().getGameTime() + 200;
                return goal != null;
            }

            @Override
            public boolean canContinueToUse() {
                ServerPlayer p = owner();
                if (p == null || p.level() != level()) return false;
                return !held().isEmpty() || !staying() && goal != null && wants(goal, p);
            }

            @Override
            public boolean requiresUpdateEveryTick() {
                return true;
            }

            @Override
            public void tick() {
                ServerPlayer p = owner();
                if (p == null) return;
                if (!held().isEmpty()) {
                    getLookControl().setLookAt(p, 30, 30);
                    if (distanceToSqr(p) < 5) give(p.position());
                    else if (tickCount % 8 == 0) getNavigation().moveTo(p, 1.3);
                    return;
                }
                if (goal == null) return;
                if (level().getGameTime() > giveUpAt) {
                    not.put(goal.getUUID(), level().getGameTime() + 400);
                    goal = null;
                    return;
                }
                getLookControl().setLookAt(goal, 30, 30);
                if (distanceToSqr(goal) < 2.0) grab(goal);
                else if (distanceToSqr(goal) < 9 && getNavigation().isDone()) getMoveControl().setWantedPosition(goal.getX(), goal.getY(), goal.getZ(), 1.3);   // a path ends a block short
                else if (tickCount % 8 == 0) getNavigation().moveTo(goal, 1.3);
            }

            @Override
            public void stop() {
                goal = null;
                getNavigation().stop();
                if (not.size() > 60) not.clear();
            }
        }

        @Override
        protected void playStepSound(BlockPos pos, BlockState state) {
            if (random.nextInt(2) == 0) playSound(Sfx.event("pet_hand_tap"), 0.25F, 1.1F + random.nextFloat() * 0.25F);
        }

        @Override
        protected SoundEvent getHurtSound(DamageSource source) {
            return Sfx.event("pet_hand_dies");
        }

        @Override
        protected SoundEvent getDeathSound() {
            return Sfx.event("pet_hand_dies");
        }
    }

    // ---------------------------------------------------------------- the Lantern Moth

    /** It flies, and nothing is in its way. */
    static final class LanternMoth extends Pet {
        static final byte ASLEEP = 0, MARKS = 1, AWAKE = 2;
        private static final EntityDataAccessor<Byte> MOOD = SynchedEntityData.defineId(LanternMoth.class, EntityDataSerializers.BYTE);

        /** Where it hangs: over the marker of somebody who is down, or a powerup. */
        @Nullable private Vec3 over;
        private long callAt;

        LanternMoth(EntityType<? extends LanternMoth> type, Level level) {
            super(type, level);
            setNoGravity(true);
            noPhysics = true;
        }

        @Override
        Kind kind() {
            return Kind.MOTH;
        }

        @Override
        double reach() {
            return NbConfig.settings.petMothRange + 12;
        }

        @Override
        void hello() {
            playSound(Sfx.event("pet_moth_flutter"), 1.0F, 1.0F);
        }

        @Override
        protected void registerGoals() {}

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(MOOD, ASLEEP);
        }

        byte mood() {
            return entityData.get(MOOD);
        }

        /** The nearest marker of somebody who is down (they themselves only watch, and fly about), else the nearest powerup. */
        private void look(ServerPlayer p) {
            over = null;
            GameState gs = GameState.get(p.server);
            double r = NbConfig.settings.petMothRange, best = r * r;
            for (GameState.RunPlayer rp : gs.players.values()) {
                if (!rp.downed || rp.downPos == null || Game.downLevel(p.server, rp) != level()) continue;
                Vec3 at = Vec3.atBottomCenterOf(rp.downPos);
                double d = at.distanceToSqr(p.position());
                if (d >= best) continue;
                best = d;
                over = at.add(0, 2.3, 0);
            }
            byte mood = AWAKE;
            if (over == null) {
                mood = MARKS;
                for (ItemEntity it : level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(r), x -> x.isAlive() && x.getItem().hasTag() && x.getItem().getTag().contains(Powerups.TAG))) {
                    double d = it.distanceToSqr(p);
                    if (d >= best) continue;
                    best = d;
                    over = it.position().add(0, 1.3, 0);
                }
            }
            entityData.set(MOOD, over == null ? ASLEEP : mood);
        }

        @Override
        public void customServerAiStep() {
            super.customServerAiStep();
            ServerPlayer p = owner();
            if (p == null || p.level() != level()) return;
            if (tickCount % 10 == 0) look(p);
            Vec3 to;
            if (over != null) to = over;
            else if (staying()) to = position();
            else {
                // Behind a shoulder, where it hides nothing from them.
                Vec3 ahead = Vec3.directionFromRotation(0, p.getYRot()), side = new Vec3(-ahead.z, 0, ahead.x);
                double sway = Math.sin(tickCount * 0.03);
                to = p.position().add(ahead.scale(-1.1)).add(side.scale(1.1 * sway)).add(0, 1.9, 0);
            }
            to = to.add(0, Math.sin(tickCount * 0.11) * 0.12, 0);
            Vec3 way = to.subtract(position());
            double far = way.length(), pace = Math.min(far * 0.14, over != null ? 0.6 : 0.45);
            Vec3 go = far < 0.02 ? Vec3.ZERO : way.normalize().scale(pace);
            setDeltaMovement(getDeltaMovement().scale(0.6).add(go.scale(0.4)));
            if (far > 2) face(to.x, to.z);
            else face(p.getX(), p.getZ());                       // it is turned to them, asleep or not
            long now = level().getGameTime();
            if (now < callAt) return;
            if (mood() == AWAKE) {
                playSound(Sfx.event("pet_moth_call"), 1.3F, 0.97F + random.nextFloat() * 0.06F);
                callAt = now + 70;
            } else {
                playSound(Sfx.event("pet_moth_flutter"), 0.35F, 0.9F + random.nextFloat() * 0.2F);
                callAt = now + 120 + random.nextInt(160);
            }
        }

        @Override
        public void travel(Vec3 input) {
            move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
        }

        @Override
        protected SoundEvent getHurtSound(DamageSource source) {
            return Sfx.event("pet_moth_dies");
        }

        @Override
        protected SoundEvent getDeathSound() {
            return Sfx.event("pet_moth_dies");
        }
    }

    // ---------------------------------------------------------------- the Pallid Hen

    static final class PallidHen extends Pet {
        private int eggIn = gap();

        PallidHen(EntityType<? extends PallidHen> type, Level level) {
            super(type, level);
        }

        @Override
        Kind kind() {
            return Kind.HEN;
        }

        @Override
        void hello() {
            playSound(Sfx.event("pet_hen_cluck"), 1.0F, 1.0F);
        }

        @Override
        protected void registerGoals() {
            super.registerGoals();
            goalSelector.addGoal(7, new net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal(this, 0.7) {
                @Override
                public boolean canUse() {
                    return !staying() && super.canUse();
                }
            });
            goalSelector.addGoal(8, new net.minecraft.world.entity.ai.goal.LookAtPlayerGoal(this, Player.class, 6));
        }

        /** As often as any hen: between one time and twice that. */
        private int gap() {
            int n = Math.max(1, NbConfig.settings.petHenEggSeconds) * 20;
            return n + random.nextInt(n);
        }

        /** /nb debug petegg. */
        void soon() {
            eggIn = 20;
        }

        @Override
        public void customServerAiStep() {
            super.customServerAiStep();
            if (random.nextInt(260) == 0) playSound(Sfx.event(random.nextInt(3) == 0 ? "pet_hen_inside" : "pet_hen_cluck"), 0.5F, 0.95F + random.nextFloat() * 0.1F);
            if (--eggIn > 0) return;
            eggIn = gap();
            playSound(Sfx.event("pet_hen_egg"), 0.9F, 0.95F + random.nextFloat() * 0.1F);
            spawnAtLocation(net.minecraft.world.item.Items.EGG);
        }

        @Override
        protected SoundEvent getHurtSound(DamageSource source) {
            return Sfx.event("pet_hen_dies");
        }

        @Override
        protected SoundEvent getDeathSound() {
            return Sfx.event("pet_hen_dies");
        }
    }

    // ---------------------------------------------------------------- the good dogs

    /** The German Shepherd and the Tuxedo Pit Bull: nothing but company. */
    static final class GoodDog extends Pet {
        private static final EntityDataAccessor<Boolean> SIT = SynchedEntityData.defineId(GoodDog.class, EntityDataSerializers.BOOLEAN);
        private static final byte PETTED = 101;

        /** On the player's side: how far down it sits, and until when it is beside itself with joy. */
        float sit, sitO;
        int happyUntil;
        private int still;

        GoodDog(EntityType<? extends GoodDog> type, Level level) {
            super(type, level);
        }

        @Override
        Kind kind() {
            return getType() == PIT_BULL.get() ? Kind.PIT_BULL : Kind.SHEPHERD;
        }

        /** Nothing hurts a good dog (user 2027-01-02); only /kill is let through. */
        @Override
        public boolean hurt(DamageSource source, float amount) {
            return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
        }

        @Override
        public boolean canDrownInFluidType(net.minecraftforge.fluids.FluidType type) {
            return false;
        }

        private float voice() {
            return (kind() == Kind.PIT_BULL ? 0.82F : 0.95F) + random.nextFloat() * 0.08F;
        }

        @Override
        void hello() {
            playSound(net.minecraft.sounds.SoundEvents.WOLF_AMBIENT, 0.8F, voice());
        }

        @Override
        void puff() {
            if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.1, getZ(), 4, 0.25, 0.05, 0.25, 0.005);
        }

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(SIT, false);
        }

        @Override
        protected void registerGoals() {
            super.registerGoals();
            goalSelector.addGoal(8, new net.minecraft.world.entity.ai.goal.LookAtPlayerGoal(this, Player.class, 8, 0.1F));
        }

        /** Anybody may pet it; its owner's hand also tells it to sit or to come. */
        @Override
        protected InteractionResult mobInteract(Player player, InteractionHand hand) {
            if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (level().isClientSide) return InteractionResult.SUCCESS;
            level().broadcastEntityEvent(this, PETTED);
            playSound(net.minecraft.sounds.SoundEvents.WOLF_PANT, 0.8F, voice());
            still = 0;
            super.mobInteract(player, hand);
            return InteractionResult.CONSUME;
        }

        @Override
        public void handleEntityEvent(byte id) {
            if (id != PETTED) {
                super.handleEntityEvent(id);
                return;
            }
            happyUntil = tickCount + 80;
            for (int i = 0; i < 6; i++)
                level().addParticle(ParticleTypes.HEART, getRandomX(0.9), getY() + 0.7 + random.nextDouble() * 0.5, getRandomZ(0.9), 0, 0.03, 0);
        }

        @Override
        public void customServerAiStep() {
            super.customServerAiStep();
            // It sits when told to, and by itself when nobody has gone anywhere for a while.
            still = getNavigation().isInProgress() ? 0 : still + 1;
            boolean down = staying() ? onGround() : still > 160;
            if (down != entityData.get(SIT)) entityData.set(SIT, down);
            if (random.nextInt(700) == 0) playSound(random.nextInt(3) == 0 ? net.minecraft.sounds.SoundEvents.WOLF_AMBIENT : net.minecraft.sounds.SoundEvents.WOLF_PANT, 0.4F, voice());
        }

        @Override
        public void tick() {
            super.tick();
            if (!level().isClientSide) return;
            sitO = sit;
            sit = Mth.approach(sit, entityData.get(SIT) ? 1 : 0, 0.12F);
        }

        @Override
        protected SoundEvent getHurtSound(DamageSource source) {
            return net.minecraft.sounds.SoundEvents.WOLF_HURT;
        }

        @Override
        protected SoundEvent getDeathSound() {
            return net.minecraft.sounds.SoundEvents.WOLF_WHINE;
        }

        @Override
        public float getVoicePitch() {
            return voice();
        }
    }
}
