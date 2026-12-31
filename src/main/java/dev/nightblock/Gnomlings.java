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
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Gnomlings (0.186.0). Little forest gnomes that turn up on grassy ground in the day, in twos and threes, only where
 * they belong: the Sunken Garden (and the Fairy Forest once it exists, see HOMES). They bounce
 * about, follow players, giggle and wave, and now and then one leaves a gift (berries, rarely an emerald). Hit one and it
 * runs off squealing.
 *
 * As night comes (settings gnomeDuskSeconds before it) they all stop and look up at the sky, then scatter, and one after
 * another they go up in a puff of smoke. A Gnomling that is beside a player when its turn comes turns to them with red
 * eyes for two seconds (gnomeWarnTicks): step away and it puffs off like the rest; stay, and it leaps at their face
 * (GnomeScareClient). It does no harm, and each player is leapt at no more than once a night. settings.json: gnomes,
 * gnomeScares, gnomeScareChance and the rest of the gnome* settings.
 */
final class Gnomlings {
    private Gnomlings() {}

    /** The biomes Gnomlings live in. "fairy_forest" waits for that zone (reference art: fairyforest). */
    static final java.util.Set<String> HOMES = java.util.Set.of("sunken_garden", "fairy_forest");

    static boolean home(ServerLevel level, BlockPos at) {
        return level.getBiome(at).unwrapKey().map(k -> k.location().getNamespace().equals(Nightblock.MODID)
                && HOMES.contains(k.location().getPath())).orElse(false);
    }

    static final RegistryObject<EntityType<Gnomling>> TYPE = ModMobs.ENTITIES.register("gnomling",
            () -> EntityType.Builder.<Gnomling>of(Gnomling::new, MobCategory.CREATURE).sized(0.5F, 1.0F).clientTrackingRange(8)
                    .build("nightblock:gnomling"));

    static final byte DAY = 0, DUSK = 1, FLEE = 2, WARN = 3, LEAP = 4;
    static final int VARIANTS = 4;

    /** Worked out every few ticks: night is here (no gnome stays), or dusk (they leave). */
    private static boolean night, dusk, duskWas;
    /** Who has been leapt at, and on which night (gs.round). */
    private static final Map<UUID, Integer> scared = new HashMap<>();
    private static int round;

    static void init() {
        ModMobs.egg("gnomling", TYPE, 0xC42834, 0x2E68B2);
    }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0).add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.FOLLOW_RANGE, 20.0);
    }

    static void tick(ServerLevel level, GameState gs) {
        long gt = level.getGameTime();
        if (gt % 5 != 0) return;
        NbConfig.Settings s = NbConfig.settings;
        long dayTime = level.getDayTime() % 24000L;
        night = gs.roundActive || gs.over || dayTime >= s.nightStartTime;
        long ticksLeft = s.nightStartTime - dayTime;
        dusk = !night && ticksLeft <= s.gnomeDuskSeconds * 20L;
        round = gs.round;
        List<? extends Gnomling> all = level.getEntities(TYPE.get(), Gnomling::isAlive);
        if (dusk && !duskWas && !all.isEmpty() && gs.round < 3) {
            for (ServerPlayer p : level.players())
                if (all.stream().anyMatch(g -> g.distanceToSqr(p) < 48 * 48))
                    p.displayClientMessage(Component.literal("The Gnomlings are running from the dark. Don't be the one beside them.")
                            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
        }
        duskWas = dusk;
        // far from everybody: gone without a word
        for (Gnomling g : all)
            if (level.getNearestPlayer(g, 96) == null) g.discard();
        if (!s.gnomes || night || dusk || ticksLeft <= (s.gnomeDuskSeconds + 20) * 20L || gt % 100 != 0) return;
        int total = all.size();
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || total >= s.gnomeMax) continue;
            long near = all.stream().filter(g -> g.distanceToSqr(p) < 48 * 48).count();
            if (near >= s.gnomeGroupMax || level.random.nextDouble() >= s.gnomeSpawnChance) continue;
            total += spawnGroup(level, p, Math.min(s.gnomeGroupMax - (int) near, 1 + level.random.nextInt(3)));
        }
    }

    /** A few Gnomlings on grassy ground 8 to 20 blocks from the player, each arriving in a puff. Returns how many came. */
    static int spawnGroup(ServerLevel level, Player p, int n) {
        return spawnGroup(level, p, n, false);
    }

    /** anywhere: the test command, which brings them outside their homes too. */
    static int spawnGroup(ServerLevel level, Player p, int n, boolean anywhere) {
        for (int tries = 0; tries < 20; tries++) {
            double a = level.random.nextDouble() * Math.PI * 2, r = 8 + level.random.nextDouble() * 12;
            int x = Mth.floor(p.getX() + Math.cos(a) * r), z = Mth.floor(p.getZ() + Math.sin(a) * r);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos at = new BlockPos(x, y, z);
            if (Math.abs(y - p.getY()) > 8 || !anywhere && !home(level, at) || !level.getBlockState(at.below()).is(BlockTags.DIRT)
                    || !level.getBlockState(at).isAir() || !level.getBlockState(at.above()).isAir()) continue;
            int made = 0;
            for (int i = 0; i < n; i++) {
                Gnomling g = TYPE.get().create(level);
                if (g == null) break;
                g.moveTo(x + 0.5 + (level.random.nextDouble() - 0.5) * 1.5, y, z + 0.5 + (level.random.nextDouble() - 0.5) * 1.5, level.random.nextFloat() * 360, 0);
                g.setVariant(level.random.nextInt(VARIANTS));
                level.addFreshEntity(g);
                g.puff(false);
                made++;
            }
            return made;
        }
        return 0;
    }

    static boolean mayScare(ServerPlayer p) {
        Integer when = scared.get(p.getUUID());
        return NbConfig.settings.gnomeScares && !p.isSpectator() && p.isAlive() && (when == null || when != round);
    }

    /** /nb debug gnomescare: the leap at a player's face, without a gnome. */
    static void scare(ServerPlayer p, int variant) {
        scared.put(p.getUUID(), round);
        Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Net.GnomeScare(variant));
    }

    /** /nb debug gnomedusk: every Gnomling about starts leaving now, as at dusk. */
    static void forceDusk(ServerLevel level) {
        for (Gnomling g : level.getEntities(TYPE.get(), Gnomling::isAlive))
            g.startDusk(true);
    }

    static final class Gnomling extends PathfinderMob {
        private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(Gnomling.class, EntityDataSerializers.BYTE);
        private static final EntityDataAccessor<Boolean> WAVE = SynchedEntityData.defineId(Gnomling.class, EntityDataSerializers.BOOLEAN);
        private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(Gnomling.class, EntityDataSerializers.INT);

        private long stateAt, vanishAt = -1;
        private int waveTicks;
        private boolean gave;
        @Nullable private UUID target;

        Gnomling(EntityType<? extends Gnomling> type, Level level) {
            super(type, level);
            setPersistenceRequired();
        }

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(STATE, DAY);
            entityData.define(WAVE, false);
            entityData.define(VARIANT, 0);
        }

        byte state() { return entityData.get(STATE); }
        boolean waving() { return entityData.get(WAVE); }
        int variant() { return Math.floorMod(entityData.get(VARIANT), VARIANTS); }
        void setVariant(int v) { entityData.set(VARIANT, v); }

        private void setState(byte s) {
            entityData.set(STATE, s);
            stateAt = level().getGameTime();
        }

        @Override
        protected void registerGoals() {
            goalSelector.addGoal(0, new FloatGoal(this));
            goalSelector.addGoal(1, new PanicGoal(this, 1.8));
            goalSelector.addGoal(2, new Follow());
            goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.9) {
                @Override public boolean canUse() { return state() == DAY && super.canUse(); }
            });
            goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8));
            goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        }

        /** In the day: tags along after a player, keeping a couple of blocks off. */
        private final class Follow extends Goal {
            @Nullable private Player who;

            Follow() { setFlags(EnumSet.of(Flag.MOVE)); }

            @Override
            public boolean canUse() {
                if (state() != DAY || random.nextInt(40) != 0) return false;
                who = level().getNearestPlayer(Gnomling.this, 14);
                return who != null && !who.isSpectator() && distanceToSqr(who) > 9;
            }

            @Override
            public boolean canContinueToUse() {
                return state() == DAY && who != null && who.isAlive() && distanceToSqr(who) > 5 && distanceToSqr(who) < 20 * 20;
            }

            @Override
            public void tick() {
                if (who != null && level().getGameTime() % 10 == 0) getNavigation().moveTo(who, 1.0);
            }

            @Override
            public void stop() {
                getNavigation().stop();
                who = null;
            }
        }

        @Override
        public void tick() {
            super.tick();
            if (level().isClientSide) return;
            long now = level().getGameTime();
            byte st = state();
            if (night && st != WARN && st != LEAP) { puff(true); return; }
            if (dusk && st == DAY) startDusk(false);
            switch (st) {
                case DAY -> day(now);
                case DUSK -> {
                    hold();
                    if (now - stateAt >= 40) setState(FLEE);
                }
                case FLEE -> {
                    Player by = level().getNearestPlayer(this, NbConfig.settings.gnomeScareRange);
                    if (by instanceof ServerPlayer sp && mayScare(sp)) {
                        hold();                                  // the one beside you stays, trembling, until its turn
                        face(sp);
                    } else if (now % 30 == 0) {                  // the rest scurry about looking for somewhere to hide
                        Vec3 to = DefaultRandomPos.getPos(this, 6, 3);
                        if (to != null) getNavigation().moveTo(to.x, to.y, to.z, 1.5);
                    }
                    if (now >= vanishAt) turnOrGo();
                }
                case WARN -> {
                    hold();
                    ServerPlayer t = targetPlayer();
                    if (t != null) face(t);
                    if (now - stateAt >= NbConfig.settings.gnomeWarnTicks) {
                        if (t != null && t.isAlive() && distanceTo(t) <= NbConfig.settings.gnomeScareRange + 1.5) {
                            setState(LEAP);
                            Vec3 d = t.getEyePosition().subtract(position()).normalize();
                            setDeltaMovement(d.x * 0.7, 0.45, d.z * 0.7);
                            Sfx.at((ServerLevel) level(), getX(), getY(), getZ(), "gnome_leap", 1.0F, 1.0F);
                        } else {
                            Sfx.at((ServerLevel) level(), getX(), getY(), getZ(), "gnome_squeal", 0.7F, 0.7F);   // dodged
                            puff(true);
                        }
                    }
                }
                case LEAP -> {
                    ServerPlayer t = targetPlayer();
                    if (now - stateAt >= 5 || t != null && distanceTo(t) < 1.2) {
                        if (t != null) scare(t, variant());
                        puff(true);
                    }
                }
                default -> {}
            }
        }

        private void day(long now) {
            if (onGround() && (random.nextInt(30) == 0 || getNavigation().isInProgress() && random.nextInt(8) == 0)) jumpFromGround();
            if (waveTicks > 0 && --waveTicks == 0) entityData.set(WAVE, false);
            Player near = level().getNearestPlayer(this, 5);
            if (near == null || near.isSpectator()) return;
            if (waveTicks == 0 && random.nextInt(120) == 0) {
                waveTicks = 40;
                entityData.set(WAVE, true);
            }
            if (!gave && distanceTo(near) < 2.5 && random.nextInt(200) == 0) {
                gave = true;
                if (random.nextDouble() < NbConfig.settings.gnomeGiftChance) {
                    ItemStack gift = random.nextDouble() < 0.15 ? new ItemStack(Items.EMERALD) : new ItemStack(Items.SWEET_BERRIES, 1 + random.nextInt(3));
                    ItemEntity it = new ItemEntity(level(), getX(), getY() + 0.5, getZ(), gift);
                    it.setDeltaMovement((near.getX() - getX()) * 0.08, 0.25, (near.getZ() - getZ()) * 0.08);
                    level().addFreshEntity(it);
                    playSound(Sfx.event("gnome_giggle"), 1.0F, 1.3F);
                }
            }
        }

        void startDusk(boolean now) {
            if (state() != DAY) return;
            setState(DUSK);
            int window = Math.max(20, NbConfig.settings.gnomeDuskSeconds * 20 - 100);
            vanishAt = level().getGameTime() + 40 + (now ? 20 + random.nextInt(60) : random.nextInt(window));
            entityData.set(WAVE, false);
            getNavigation().stop();
        }

        /** Its turn to go: beside a player it may turn on them first. */
        private void turnOrGo() {
            NbConfig.Settings s = NbConfig.settings;
            Player p = level().getNearestPlayer(this, s.gnomeScareRange);
            if (p instanceof ServerPlayer sp && mayScare(sp) && random.nextDouble() < s.gnomeScareChance
                    && !((ServerLevel) level()).getEntities(TYPE.get(), getBoundingBox().inflate(16), g -> g != this && g.state() >= WARN && sp.getUUID().equals(g.target)).iterator().hasNext()) {
                target = sp.getUUID();
                setState(WARN);
                Sfx.at((ServerLevel) level(), getX(), getY(), getZ(), "gnome_warn", 0.9F, 1.0F);
            } else puff(true);
        }

        @Nullable
        private ServerPlayer targetPlayer() {
            return target == null || level().getServer() == null ? null : level().getServer().getPlayerList().getPlayer(target);
        }

        /** Turns its whole body to someone and stares. */
        private void face(Player p) {
            float yaw = (float) (Mth.atan2(p.getZ() - getZ(), p.getX() - getX()) * Mth.RAD_TO_DEG) - 90F;
            setYRot(yaw);
            yBodyRot = yaw;
            yHeadRot = yaw;
            getLookControl().setLookAt(p, 90, 90);
        }

        private void hold() {
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
        }

        /** Smoke and a pop. leaving: it goes; otherwise it has just come. */
        void puff(boolean leaving) {
            if (level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.5, getZ(), 14, 0.25, 0.35, 0.25, 0.02);
                sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.4, getZ(), 3, 0.15, 0.2, 0.15, 0.01);
                Sfx.at(sl, getX(), getY(), getZ(), "gnome_poof", 0.8F, 0.9F + random.nextFloat() * 0.3F);
            }
            if (leaving) discard();
        }

        @Override
        public boolean hurt(DamageSource src, float amount) {
            if (state() == WARN || state() == LEAP) return false;      // too late for that
            return super.hurt(src, amount);
        }

        @Override
        public void die(DamageSource src) {
            puff(true);
        }

        @Override
        public int getExperienceReward() { return 0; }

        @Override
        public boolean removeWhenFarAway(double d) { return false; }

        @Nullable
        @Override
        protected SoundEvent getAmbientSound() { return state() == DAY ? Sfx.event("gnome_giggle") : null; }

        @Override
        public int getAmbientSoundInterval() { return 220; }

        @Override
        protected SoundEvent getHurtSound(DamageSource src) { return Sfx.event("gnome_squeal"); }

        @Override
        protected float getSoundVolume() { return 0.7F; }

        @Override
        public void addAdditionalSaveData(CompoundTag tag) {
            super.addAdditionalSaveData(tag);
            tag.putInt("Variant", variant());
            tag.putBoolean("Gave", gave);
        }

        @Override
        public void readAdditionalSaveData(CompoundTag tag) {
            super.readAdditionalSaveData(tag);
            setVariant(tag.getInt("Variant"));
            gave = tag.getBoolean("Gave");
        }
    }
}
