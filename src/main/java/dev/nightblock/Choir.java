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
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;

/**
 * The Choir (0.169.0): a boss of the boss nights. Five singers sewn into one gown. Every mouth that sings pulls one fallen
 * monster at a time back onto its feet, on a red thread that can be seen; what comes back pays nothing and has less life.
 * A monster that lost its head cannot hear the song and stays down.
 *
 * A mouth is silenced by hitting that head: it is sewn shut, and what it was pulling up falls back for good. While
 * any of them sings the body hardly feels a thing. With all five shut it stands helpless for a moment; then the threads tear.
 * What hits it without an aim (a blast, a turret) reaches one of the mouths at half its strength: it can always be beaten.
 */
final class Choir {
    private Choir() {}

    static final String NAME = "The Choir";
    /** On a monster that was sung awake: it has been paid for already. */
    static final String SUNG = "NbSung";
    static final int HEADS = 5, ALL = (1 << HEADS) - 1;
    /** Where each neck starts and how long it is, as ChoirModel draws them (sixteenths, down is up): x to its left, y, z back. */
    static final float[][] AT = {{0, -8, -4, 4}, {11, -5, -2, 4}, {-11, -5, -3, 5}, {5.7F, -9, 2.5F, 11}, {-5.7F, -7, 2.5F, 11}};

    static final RegistryObject<EntityType<Boss>> TYPE = ModMobs.ENTITIES.register("choir",
            () -> EntityType.Builder.<Boss>of(Boss::new, MobCategory.MONSTER).sized(1.9F, 3.3F).clientTrackingRange(10).fireImmune()
                    .build("nightblock:choir"));

    static void init() {
        ModMobs.egg("choir", TYPE, 0xD6D0C0, 0x78161C);
    }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 140.0).add(Attributes.ATTACK_DAMAGE, 6.0).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 64.0);
    }

    static boolean sung(Mob m) {
        return m.getPersistentData().getBoolean(SUNG);
    }

    /** A night monster has fallen: a Choir near enough to be heard remembers it. */
    static void fallen(Mob m, DamageSource src) {
        if (Game.purging || !(m.level() instanceof ServerLevel level) || m instanceof Boss) return;
        if (!canRise(m)) return;
        if (src.is(DamageTypes.FELL_OUT_OF_WORLD) || src.is(DamageTypes.GENERIC_KILL)) return;
        double r = NbConfig.settings.choirRadius;
        Boss near = null;
        for (Boss b : level.getEntitiesOfClass(Boss.class, m.getBoundingBox().inflate(r), b -> b.isAlive() && b.silent() != ALL && b.distanceToSqr(m) <= r * r)) {
            if (near == null || b.distanceToSqr(m) < near.distanceToSqr(m)) near = b;
        }
        if (near == null) return;
        BlockPos at = ground(level, m.blockPosition());
        if (at == null || HallowLamp.covers(GameState.get(level), at)) return;       // over the void, or by a Hallow Lamp: it stays down
        near.fallen.add(new Fallen(m.getType(), remains(m), at, level.getGameTime()));
    }

    /** One that can get up again (the Death card asks as well, Tarot). */
    static boolean canRise(Mob m) {
        CompoundTag d = m.getPersistentData();
        return !(d.getBoolean(Game.BOSS) || d.getBoolean(Trials.MOB) || EyeBats.unpaid(m) || m instanceof EyeBats.EyeBat || m instanceof Carrier.Bearer || Limbs.headless(m)
                || m instanceof Midwife.Sack || m instanceof Midwife.Boss);     // 0.170.0: a burst sack stays burst
    }

    static CompoundTag remains(Mob m) {
        CompoundTag tag = m.saveWithoutId(new CompoundTag());
        for (String k : new String[]{"UUID", "ActiveEffects", "DeathTime", "HurtTime", "Fire", "Motion", "Passengers", "Leash"}) tag.remove(k);
        return tag;
    }

    /** It gets up, with this much of its life; it has been paid for already. */
    static Mob stand(ServerLevel level, EntityType<?> type, CompoundTag tag, BlockPos at, double health) {
        if (!(type.create(level) instanceof Mob m)) return null;
        m.load(tag);
        Limbs.mend(m);
        Specials.again(m);
        m.deathTime = 0;
        m.moveTo(at.getX() + 0.5, at.getY() + 0.1, at.getZ() + 0.5, level.random.nextFloat() * 360F, 0);
        m.setHealth(Math.max(1, (float) (m.getMaxHealth() * health)));
        m.setDeltaMovement(0, 0.32, 0);            // jerked upright
        CompoundTag d = m.getPersistentData();
        d.putBoolean(SUNG, true);
        d.putInt(Game.EMERALDS, 0);
        if (!level.addFreshEntity(m)) return null;
        level.sendParticles(ParticleTypes.SOUL, m.getX(), m.getY() + 0.8, m.getZ(), 14, 0.3, 0.5, 0.3, 0.03);
        return m;
    }

    /** Where it can stand again: just there, or up to three blocks below. */
    static BlockPos ground(ServerLevel level, BlockPos at) {
        for (int i = 0; i < 4; i++, at = at.below()) {
            if (!level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty()) return at;
        }
        return null;
    }

    private record Fallen(EntityType<?> type, CompoundTag tag, BlockPos at, long when) {}

    // ------------------------------------------------------------------ itself

    static final class Boss extends Monster {
        /** Which mouths are sewn shut, a bit each. */
        private static final EntityDataAccessor<Byte> SILENT = SynchedEntityData.defineId(Boss.class, EntityDataSerializers.BYTE);
        /** 0: walking, 1: the book claps shut on somebody, 2: it draws breath, 3: it shrieks. */
        private static final EntityDataAccessor<Byte> ACT = SynchedEntityData.defineId(Boss.class, EntityDataSerializers.BYTE);
        /** What each mouth is pulling up. */
        @SuppressWarnings("unchecked")
        private static final EntityDataAccessor<Optional<BlockPos>>[] PULL = new EntityDataAccessor[HEADS];

        static {
            for (int i = 0; i < HEADS; i++) PULL[i] = SynchedEntityData.defineId(Boss.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
        }

        /** For the picture: how far each mouth is open, and how far into each act. */
        final float[] open = new float[HEADS], openO = new float[HEADS];
        float clap, clapO, breath, breathO, hushed, hushedO;

        private final List<Fallen> fallen = new ArrayList<>();
        private final Fallen[] pulling = new Fallen[HEADS];
        private final long[] pullEnd = new long[HEADS], rest = new long[HEADS], shutUntil = new long[HEADS];
        private final float[] worn = new float[HEADS];
        private int actLeft, turn;
        private long hushUntil, shriekAt, aimAt = -100, toldAt = -1000;
        private int aimed = -1;

        Boss(EntityType<? extends Boss> type, Level level) {
            super(type, level);
            setMaxUpStep(1.1F);
            xpReward = 20;
            shriekAt = level.getGameTime() + 160;
        }

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(SILENT, (byte) 0);
            entityData.define(ACT, (byte) 0);
            for (int i = 0; i < HEADS; i++) entityData.define(PULL[i], Optional.empty());
        }

        @Override
        public void addAdditionalSaveData(CompoundTag tag) {
            super.addAdditionalSaveData(tag);
            tag.putByte("Shut", (byte) silent());
        }

        @Override
        public void readAdditionalSaveData(CompoundTag tag) {
            super.readAdditionalSaveData(tag);
            int shut = tag.getByte("Shut") & ALL;
            entityData.set(SILENT, (byte) shut);
            long until = level().getGameTime() + (shut == ALL ? NbConfig.settings.choirHushTicks : NbConfig.settings.choirSilentTicks);
            java.util.Arrays.fill(shutUntil, until);
            if (shut == ALL) hushUntil = until;
        }

        int silent() {
            return entityData.get(SILENT);
        }

        boolean sings(int head) {
            return (silent() >> head & 1) == 0;
        }

        int act() {
            return entityData.get(ACT);
        }

        BlockPos pull(int head) {
            return entityData.get(PULL[head]).orElse(null);
        }

        @Override
        protected void registerGoals() {
            goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true) {
                @Override
                public boolean canUse() {
                    return free() && super.canUse();
                }

                @Override
                public boolean canContinueToUse() {
                    return free() && super.canContinueToUse();
                }

                @Override
                protected double getAttackReachSqr(LivingEntity t) {
                    return 2.7 * 2.7 + t.getBbWidth();
                }
            });
            goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
            goalSelector.addGoal(8, new RandomLookAroundGoal(this));
            targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
        }

        /** Not drawing breath, not shrieking, not helpless. */
        private boolean free() {
            return act() < 2 && silent() != ALL;
        }

        /** The middle of that head, as it stands. */
        Vec3 head(int i) {
            double a = yBodyRot * Mth.DEG_TO_RAD, sin = Math.sin(a), cos = Math.cos(a), left = AT[i][0] / 16, front = -(AT[i][2] - 1) / 16;
            return new Vec3(getX() + cos * left - sin * front, getY() + (24 - AT[i][1] + AT[i][3] + 4.5) / 16, getZ() + sin * left + cos * front);
        }

        /** Which head a line meets, or -1. */
        private int met(Vec3 from, Vec3 dir) {
            Vec3 d = dir.normalize();
            int best = -1;
            double least = 0.42 * 0.42;
            for (int i = 0; i < HEADS; i++) {
                Vec3 to = head(i).subtract(from);
                double away = to.subtract(d.scale(to.dot(d))).lengthSqr();
                if (away < least) {
                    least = away;
                    best = i;
                }
            }
            return best;
        }

        /** A bullet or a blade is about to land along this line (Limbs hears of both). */
        void aim(Vec3 from, Vec3 dir) {
            aimed = met(from, dir);
            aimAt = level().getGameTime();
        }

        /** What of a blow gets through, and which mouth it wears on. */
        float struck(DamageSource src, float amount) {
            if (!(level() instanceof ServerLevel level) || amount <= 0 || src.is(DamageTypes.GENERIC_KILL) || src.is(DamageTypes.FELL_OUT_OF_WORLD)) return amount;
            NbConfig.Settings s = NbConfig.settings;
            long now = level.getGameTime();
            if (silent() == ALL) return (float) (amount * s.choirHushMult);
            boolean known = now - aimAt <= 1;
            int head = known ? aimed : -1;
            if (!known && src.getDirectEntity() instanceof Projectile p && p.getDeltaMovement().lengthSqr() > 1.0E-4) {
                known = true;
                head = met(p.position(), p.getDeltaMovement());
            }
            if (!known && src.getDirectEntity() instanceof Player p) {
                known = true;                 // whatever is in their hand
                head = met(p.getEyePosition(), p.getLookAngle());
            }
            if (!known) {
                // Nobody aimed this: it reaches one of the mouths, weakened.
                int skip = random.nextInt(HEADS);
                for (int i = 0; i < HEADS && head < 0; i++) if (sings((skip + i) % HEADS)) head = (skip + i) % HEADS;
                amount *= 0.5F;
            }
            if (head < 0 || !sings(head)) {
                if (src.getEntity() instanceof ServerPlayer p && now - toldAt > 80) {
                    toldAt = now;
                    p.displayClientMessage(Component.literal(head < 0 ? "It feels little while it sings. Shoot the singing heads!" : "That mouth is shut already!").withStyle(ChatFormatting.GOLD), true);
                }
                return (float) (amount * s.choirBodyShare);
            }
            // No more than that head has left: five of them have to be shut, however big the gun.
            float left = (float) (getMaxHealth() * s.choirHeadShare) - worn[head];
            worn[head] += amount;
            if (amount >= left) sew(level, head, now);
            return Math.min(amount, Math.max(1, left));
        }

        private void sew(ServerLevel level, int i, long now) {
            NbConfig.Settings s = NbConfig.settings;
            worn[i] = 0;
            entityData.set(SILENT, (byte) (silent() | 1 << i));
            shutUntil[i] = now + s.choirSilentTicks;
            Vec3 at = head(i);
            if (pulling[i] != null) {
                level.sendParticles(ParticleTypes.LARGE_SMOKE, pulling[i].at.getX() + 0.5, pulling[i].at.getY() + 0.3, pulling[i].at.getZ() + 0.5, 12, 0.3, 0.1, 0.3, 0.01);
                drop(i);       // it falls back, for good
            }
            Sfx.at(level, at.x, at.y, at.z, "choir_silence", 1.8F, 0.95F + random.nextFloat() * 0.1F);
            if (silent() != ALL) return;
            hushUntil = now + s.choirHushTicks;
            for (int k = 0; k < HEADS; k++) shutUntil[k] = hushUntil;
            fallen.clear();
            act(0, 0);
            getNavigation().stop();
        }

        private void drop(int i) {
            pulling[i] = null;
            entityData.set(PULL[i], Optional.empty());
        }

        private void act(int what, int ticks) {
            entityData.set(ACT, (byte) what);
            actLeft = ticks;
        }

        @Override
        protected void customServerAiStep() {
            super.customServerAiStep();
            if (!(level() instanceof ServerLevel level) || !isAlive()) return;
            long now = level.getGameTime();
            if (tickCount == 5) meet(level);
            boolean snapped = false;
            for (int i = 0; i < HEADS; i++) {
                if (sings(i) || now < shutUntil[i]) continue;
                entityData.set(SILENT, (byte) (silent() & ~(1 << i)));
                rest[i] = now + 30;
                Vec3 at = head(i);
                if (!snapped) Sfx.at(level, at.x, at.y, at.z, "choir_snap", 1.8F, 0.95F + random.nextFloat() * 0.1F);
                snapped = true;
            }
            if (snapped && hushUntil > 0 && now >= hushUntil) {
                hushUntil = 0;
                shriekAt = Math.min(shriekAt, now + 20);        // the first thing out of them
            }
            if (silent() == ALL) {
                getNavigation().stop();
                return;
            }
            sing(level, now);
            shriek(level, now);
        }

        /** Every mouth that sings has its own thread, and pulls up the one that fell first. */
        private void sing(ServerLevel level, long now) {
            NbConfig.Settings s = NbConfig.settings;
            fallen.removeIf(f -> now - f.when > s.choirForgetTicks);
            // Not always the same mouth first.
            turn = (turn + 1) % HEADS;
            for (int k = 0; k < HEADS; k++) {
                int i = (turn + k) % HEADS;
                if (!sings(i)) continue;
                Fallen f = pulling[i];
                if (f == null) {
                    if (now < rest[i] || fallen.isEmpty() || now - fallen.get(0).when < 15) continue;       // what died is still falling over
                    pulling[i] = f = fallen.remove(0);
                    pullEnd[i] = now + Math.max(20, s.choirRaiseTicks);
                    entityData.set(PULL[i], Optional.of(f.at));
                    continue;
                }
                long left = pullEnd[i] - now;
                double x = f.at.getX() + 0.5, y = f.at.getY(), z = f.at.getZ() + 0.5;
                if (left == 34 || left == s.choirRaiseTicks - 1 && s.choirRaiseTicks < 35) Sfx.at(level, x, y, z, "choir_rise", 1.5F, 0.92F + random.nextFloat() * 0.16F);
                if (left % 3 == 0) {
                    BlockState under = level.getBlockState(f.at.below());
                    level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, under), x, y + 0.1, z, 4, 0.3, 0.05, 0.3, 0.02);
                    level.sendParticles(ParticleTypes.SOUL, x, y + 0.2, z, 1, 0.25, 0.05, 0.25, 0.02);
                }
                if (left > 0) continue;
                drop(i);
                rest[i] = now + s.choirRestTicks;
                raise(level, f);
            }
        }

        private void raise(ServerLevel level, Fallen f) {
            Mob m = stand(level, f.type, f.tag, f.at, NbConfig.settings.choirRaisedHealth);
            if (m != null) m.setTarget(getTarget());
        }

        /** Now and then they all draw breath, and shriek at whoever is near and in plain sight: the more mouths, the worse. */
        private void shriek(ServerLevel level, long now) {
            NbConfig.Settings s = NbConfig.settings;
            if (actLeft > 0 && --actLeft == 0) {
                if (act() != 2) {
                    act(0, 0);
                    return;
                }
                act(3, 24);
                int mouths = HEADS - Integer.bitCount(silent());
                Sfx.at(level, getX(), getY() + 2.6, getZ(), "choir_shriek", 2.2F, 0.96F + random.nextFloat() * 0.08F);
                for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(s.choirShriekRadius), p -> !p.isSpectator() && p.isAlive())) {
                    if (distanceTo(p) > s.choirShriekRadius || !hasLineOfSight(p)) continue;
                    p.hurt(damageSources().indirectMagic(this, this), (float) (s.choirShriekDamage * mouths / HEADS));
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1, false, false));
                }
                return;
            }
            if (act() == 0 && now >= shriekAt && getTarget() != null && distanceTo(getTarget()) < s.choirShriekRadius && hasLineOfSight(getTarget())) {
                shriekAt = now + s.choirShriekEvery + random.nextInt(60);
                act(2, 28);
                getNavigation().stop();
                Sfx.at(level, getX(), getY() + 2.6, getZ(), "choir_breath", 1.8F, 1);
            }
        }

        private void meet(ServerLevel level) {
            GameState gs = GameState.get(level);
            if (!getPersistentData().getBoolean(Game.WAVE) || !gs.met.add(NAME + " explained")) return;
            gs.setDirty();
            Notices.all(level, Notices.card(ModMobs.egg("choir"), ChatFormatting.GOLD, NAME, "It sings the dead awake. Shoot the singing heads!",
                    "While the Choir sings, monsters that die near it get back up. Each singing head pulls up one at a time on a red thread. Hit a head until its mouth is sewn shut: "
                            + "what it was pulling up falls back for good. A monster that lost its head stays down. With all five heads silent the Choir is helpless for a moment: "
                            + "hit it with everything. When they all draw breath, get behind something.").danger());
        }

        @Override
        public boolean doHurtTarget(Entity target) {
            if (!free()) return false;
            act(1, 10);
            if (level() instanceof ServerLevel sl) Sfx.at(sl, getX(), getY() + 1.6, getZ(), "choir_clap", 1.1F, 0.95F + random.nextFloat() * 0.1F);
            return super.doHurtTarget(target);
        }

        @Override
        public void tick() {
            super.tick();
            if (!level().isClientSide) return;
            if (tickCount == 1) ChoirModel.Song.start(this);
            int act = act();
            clapO = clap;
            breathO = breath;
            hushedO = hushed;
            clap = Mth.approach(clap, act == 1 ? 1 : 0, act == 1 ? 0.34F : 0.12F);
            breath = Mth.approach(breath, act == 2 ? 1 : 0, act == 2 ? 0.045F : 0.2F);
            hushed = Mth.approach(hushed, silent() == ALL || !isAlive() ? 1 : 0, 0.08F);
            for (int i = 0; i < HEADS; i++) {
                openO[i] = open[i];
                float want = !sings(i) || !isAlive() ? 0 : act == 3 ? 1.45F : act == 2 ? 0.25F : 0.95F + 0.2F * Mth.sin((tickCount + i * 17) * 0.11F);
                open[i] = Mth.approach(open[i], want, act == 3 ? 0.4F : 0.12F);
            }
        }

        @Override
        public AABB getBoundingBoxForCulling() {
            AABB box = super.getBoundingBoxForCulling();
            for (int i = 0; i < HEADS; i++) if (pull(i) != null) box = box.minmax(new AABB(pull(i)));
            return box;
        }

        @Override
        protected SoundEvent getAmbientSound() {
            return null;
        }

        @Override
        protected SoundEvent getDeathSound() {
            return null;
        }

        @Override
        protected SoundEvent getHurtSound(DamageSource s) {
            return Sfx.event("choir_hurt");
        }

        @Override
        public void die(DamageSource source) {
            boolean was = dead;
            super.die(source);
            if (was || !(level() instanceof ServerLevel level)) return;
            fallen.clear();
            for (int i = 0; i < HEADS; i++) drop(i);
            Sfx.at(level, getX(), getY() + 2, getZ(), "choir_dies", 2.2F, 1);
            level.sendParticles(ParticleTypes.SOUL, getX(), getY() + 2.4, getZ(), 30, 0.6, 0.5, 0.4, 0.05);
        }

        @Override
        protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
            return 2.6F;          // between the two rows of heads
        }
    }
}
