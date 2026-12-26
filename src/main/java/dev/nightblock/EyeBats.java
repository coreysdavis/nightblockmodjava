package dev.nightblock;

import dev.nightblock.NbConfig.MobEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * Eyeball Bats (0.137.0). A cluster of winged eyeballs that flies as one tight ball: a shotgun takes a handful of it at
 * a time, a Sentry Gun only ever one. They go for Sentry Guns first, then for wardens, and for players when there are
 * neither. Once the ball is there, every bat keeps its own time: it hangs back, draws itself up and slams its eyeball
 * into the target, then drops back to do it again.
 *
 * The cluster is one of the night's monsters: it takes one place in the count and pays as one (NbConfig "bat*" settings,
 * mobs.json "Eyeball Bats", ability "swarm"). Their health is the same every night, so one pellet is always enough.
 */
public final class EyeBats {
    private EyeBats() {}

    static final String SWARM = "NbSwarm";

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 3.0).add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FLYING_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 64.0);
    }

    static boolean swarms(@Nullable MobEntry e) {
        return e != null && e.ability != null && e.ability.contains("swarm");
    }

    /** The first bat has arrived as any monster does; the rest of its cluster comes with it. */
    static void gather(ServerLevel level, Mob first, MobEntry e, int players) {
        NbConfig.Settings s = NbConfig.settings;
        UUID swarm = UUID.randomUUID();
        int lo = Math.max(1, s.batsMin), hi = Math.max(lo, s.batsMax);
        int n = lo + Game.RNG.nextInt(hi - lo + 1) + Math.max(0, s.batsPerPlayer) * Math.max(0, players - 1);
        settle(first, swarm);
        first.getPersistentData().putInt(Game.EMERALDS, Math.min(1, e.emeralds));
        for (int i = 1; i < n; i++) {
            if (!(first.getType().create(level) instanceof Mob m)) return;
            Vec3 at = first.position().add((Game.RNG.nextDouble() - 0.5) * 2, (Game.RNG.nextDouble() - 0.5) * 1.4, (Game.RNG.nextDouble() - 0.5) * 2);
            if (!level.getBlockState(BlockPos.containing(at)).isAir()) at = first.position();
            m.moveTo(at.x, at.y, at.z, first.getYRot(), 0);
            m.finalizeSpawn(level, level.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.EVENT, null, null);
            for (var a : List.of(Attributes.ATTACK_DAMAGE, Attributes.MOVEMENT_SPEED, Attributes.FOLLOW_RANGE)) {
                AttributeInstance from = first.getAttribute(a), to = m.getAttribute(a);
                if (from != null && to != null) to.setBaseValue(from.getBaseValue());
            }
            CompoundTag d = m.getPersistentData();
            d.merge(first.getPersistentData());
            // One of the night's specials, not ten of them; and the pay of one, spread over the first few that fall.
            d.putBoolean(Game.SPECIAL, false);
            d.putInt(Game.EMERALDS, i < e.emeralds ? 1 : 0);
            m.addTag(Game.WAVE_TAG);
            m.setPersistenceRequired();
            m.setCanPickUpLoot(false);
            if (first.getCustomName() != null) m.setCustomName(first.getCustomName());
            settle(m, swarm);
            level.addFreshEntity(m);
            m.setTarget(first.getTarget());
        }
    }

    private static void settle(Mob m, UUID swarm) {
        m.getPersistentData().putUUID(SWARM, swarm);
        AttributeInstance hp = m.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(Math.max(1, NbConfig.settings.batHealth));
        m.setHealth(m.getMaxHealth());
    }

    /** How many monsters that is for the night's count: a cluster is one. */
    static int count(List<? extends Mob> wave) {
        java.util.Set<UUID> swarms = null;
        int n = 0;
        for (Mob m : wave) {
            if (m instanceof EyeBat && m.getPersistentData().hasUUID(SWARM)) {
                if (swarms == null) swarms = new java.util.HashSet<>();
                if (!swarms.add(m.getPersistentData().getUUID(SWARM))) continue;
            }
            n++;
        }
        return n;
    }

    /** True for a bat that fell without pay: no power-up or anything else is rolled for it (Game.onWaveMobDeath). */
    static boolean unpaid(Mob m) {
        return m instanceof EyeBat && m.getPersistentData().getInt(Game.EMERALDS) <= 0;
    }

    public static final class EyeBat extends FlyingMob implements Enemy {
        /** 0 flying, 1 drawing itself up, 2 in its dash. */
        private static final EntityDataAccessor<Byte> MOOD = SynchedEntityData.defineId(EyeBat.class, EntityDataSerializers.BYTE);

        /** Leader only: where the middle of the ball is, and the way it is taking round what is in the way. */
        private Vec3 core;
        @Nullable
        private Path path;
        private long pathAt;
        @Nullable
        private EyeBat leader;
        /** Leader only: when it last had a clear way to its target, and those it has given up on (walled in whole), until when. */
        private long clearAt = -1;
        private final java.util.Map<Integer, Long> shunned = new java.util.HashMap<>();
        private long nextLook, strikeAt = -1, moodUntil;
        private Vec3 back = Vec3.ZERO;
        /** Its place in the ball. */
        private final double spin, tilt, out;
        /** Client: how open the wings are and how far drawn up it is, smoothed. */
        public float drawn, drawnO;

        public EyeBat(EntityType<? extends EyeBat> type, Level level) {
            super(type, level);
            setNoGravity(true);
            spin = random.nextDouble() * Math.PI * 2;
            tilt = random.nextDouble() * 2 - 1;
            out = 0.55 + random.nextDouble() * 0.75;
            nextLook = random.nextInt(5);
        }

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(MOOD, (byte) 0);
        }

        public int mood() {
            return entityData.get(MOOD);
        }

        private void mood(int m) {
            if (entityData.get(MOOD) != m) entityData.set(MOOD, (byte) m);
        }

        @Override
        protected PathNavigation createNavigation(Level level) {
            FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
            nav.setCanOpenDoors(false);
            nav.setCanFloat(true);
            return nav;
        }

        @Override
        public void tick() {
            super.tick();
            if (!level().isClientSide) return;
            drawnO = drawn;
            drawn += ((mood() == 1 ? 1F : mood() == 2 ? -0.6F : 0F) - drawn) * 0.35F;
        }

        // ------------------------------------------------------------ who it goes for

        /** Set on something by the game or by a player's trick: a Disco Hen, a Stonewarden's call, a bat that changed sides. */
        private boolean called() {
            LivingEntity t = getTarget();
            return t != null && t.isAlive() && (Grenades.lured(this, t) || Wardens.taunted(this, t) || WonderTricks.turned(this) || WonderTricks.turned(t));
        }

        static boolean machine(@Nullable LivingEntity t) {
            return t instanceof ModMobs.Sentry || t instanceof Wardens.Warden;
        }

        private void look(ServerLevel level) {
            if (called()) return;
            NbConfig.Settings s = NbConfig.settings;
            Vec3 from = core == null ? position() : core;
            double r = Math.max(4, s.batMachineRange);
            LivingEntity best = null;
            double least = Double.MAX_VALUE;
            for (LivingEntity x : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, from).inflate(r), x -> x.isAlive() && machine(x))) {
                double d = x.distanceToSqr(from);
                if (d > r * r || shunned.getOrDefault(x.getId(), 0L) > level.getGameTime()) continue;
                if (x instanceof Wardens.Warden) d += 1.0E6;      // any Sentry before any warden
                if (d < least) {
                    least = d;
                    best = x;
                }
            }
            if (best == null) {
                LivingEntity t = getTarget();
                if (t instanceof ServerPlayer p && p.isAlive() && !p.isSpectator() && !p.isCreative() && !machine(t)) return;
                for (ServerPlayer p : Game.targets(level, GameState.get(level))) {
                    double d = p.distanceToSqr(from);
                    if (d < least) {
                        least = d;
                        best = p;
                    }
                }
            }
            if (best != getTarget()) {
                setTarget(best);
                clearAt = level.getGameTime();
            }
        }

        // ------------------------------------------------------------ the ball

        @Nullable
        private UUID swarm() {
            return getPersistentData().hasUUID(SWARM) ? getPersistentData().getUUID(SWARM) : null;
        }

        /** The oldest bat of the cluster leads it. One that has been turned, or is alone, leads itself. */
        private EyeBat lead(ServerLevel level) {
            UUID id = swarm();
            if (id == null || WonderTricks.turned(this)) return this;
            EyeBat best = this;
            for (EyeBat b : level.getEntitiesOfClass(EyeBat.class, getBoundingBox().inflate(40), b -> b.isAlive() && id.equals(b.swarm()) && !WonderTricks.turned(b)))
                if (b.getId() < best.getId()) best = b;
            return best;
        }

        private double pace() {
            AttributeInstance a = getAttribute(Attributes.MOVEMENT_SPEED);
            double slowed = a == null || a.getBaseValue() <= 0 ? 1 : a.getValue() / a.getBaseValue();
            return Math.max(0.02, NbConfig.settings.batSpeed * slowed);
        }

        private static Vec3 middle(Entity e) {
            return e.position().add(0, e.getBbHeight() * 0.6, 0);
        }

        private boolean open(Vec3 a, Vec3 b) {
            return level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
        }

        /** Leader: carries the middle of the ball on towards the target, round walls when it must. */
        private void carry(LivingEntity t, long now) {
            if (core == null || core.distanceToSqr(position()) > 36) core = position();
            // In place: a little above the target and a few blocks short of it, so there is a run-up for the dash.
            Vec3 goal = middle(t).add(0, 1.4, 0);
            Vec3 flat = new Vec3(core.x - goal.x, 0, core.z - goal.z);
            double dist = flat.length();
            Vec3 spot = dist < 0.1 ? goal.add(2.5, 0, 0) : goal.add(flat.scale(2.5 / dist));
            Vec3 to = spot;
            if (!open(core, middle(t))) {
                if (clearAt < 0) clearAt = now;
                if (machine(t) && now - clearAt > 240) {
                    shunned.put(t.getId(), now + 900);
                    clearAt = now;
                }
                if (path == null || path.isDone() || now >= pathAt) {
                    path = getNavigation().createPath(t.blockPosition().above(), 1);
                    pathAt = now + 30;
                }
                if (path != null && !path.isDone()) {
                    Vec3 node = Vec3.atCenterOf(path.getNextNodePos());
                    if (core.distanceToSqr(node) < 0.8) {
                        path.advance();
                        if (!path.isDone()) node = Vec3.atCenterOf(path.getNextNodePos());
                    }
                    to = node;
                }
            } else {
                path = null;
                clearAt = now;
            }
            Vec3 step = to.subtract(core);
            double len = step.length(), v = pace();
            Vec3 next = len <= v ? to : core.add(step.scale(v / len));
            // The leader itself must be able to keep up, or the ball would leave its own bats behind a wall.
            if (next.distanceToSqr(position()) < 9 || len <= v) core = next;
        }

        private Vec3 place(long now) {
            double a = spin + now * 0.09;
            double flat = Math.sqrt(Math.max(0, 1 - tilt * tilt));
            return new Vec3(Math.cos(a) * flat * out, tilt * out * 0.8 + Math.sin(now * 0.23 + spin) * 0.12, Math.sin(a) * flat * out);
        }

        private void steer(Vec3 to, double top, double grip) {
            Vec3 want = to.subtract(position());
            double len = want.length();
            if (len > top) want = want.scale(top / len);
            setDeltaMovement(getDeltaMovement().scale(1 - grip).add(want.scale(grip)));
        }

        private void face(Vec3 at) {
            Vec3 d = at.subtract(getEyePosition());
            float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90F;
            setYRot(Mth.approachDegrees(getYRot(), yaw, 25F));
            yBodyRot = yHeadRot = getYRot();
            setXRot((float) Mth.clamp(-Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG, -80, 80));
        }

        @Override
        protected void customServerAiStep() {
            super.customServerAiStep();
            if (!(level() instanceof ServerLevel level)) return;
            long now = level.getGameTime();
            if (now >= nextLook) {
                nextLook = now + 5;
                leader = lead(level);
                if (leader == this) look(level);
                else if (!called() && leader.getTarget() != getTarget()) setTarget(leader.getTarget());
            }
            EyeBat l = leader == null || !leader.isAlive() ? this : leader;
            LivingEntity t = getTarget();
            if (t == null || !t.isAlive()) {
                mood(0);
                strikeAt = -1;
                if (l == this && core == null) core = position();
                if (l.core != null) steer(l.core.add(place(now)), pace(), 0.2);
                return;
            }
            if (l == this) carry(t, now);
            Vec3 aim = middle(t);
            switch (mood()) {
                case 1 -> {          // draws itself up and back
                    steer(back, pace() * 0.8, 0.35);
                    face(aim);
                    if (now >= moodUntil) {
                        mood(2);
                        moodUntil = now + 12;
                        Vec3 go = aim.subtract(position());
                        setDeltaMovement(go.normalize().scale(Math.max(0.55, Math.min(1.1, go.length() / 4))));
                        playSound(SoundEvents.BAT_TAKEOFF, 0.5F, 0.7F + random.nextFloat() * 0.3F);
                    }
                }
                case 2 -> {          // eyeball first
                    face(aim);
                    Vec3 go = aim.subtract(position());
                    setDeltaMovement(getDeltaMovement().scale(0.6).add(go.normalize().scale(0.3)));
                    if (getBoundingBox().inflate(0.35).intersects(t.getBoundingBox())) bash(level, t, now);
                    else if (now >= moodUntil) rest(now);
                }
                default -> {
                    Vec3 mid = l.core == null ? position() : l.core;
                    // Flying it is held tight; stragglers may hurry to catch up.
                    double off = mid.distanceTo(position());
                    steer(mid.add(place(now)), pace() * (off > 3 ? 1.7 : 1.35), 0.4);
                    face(aim);
                    boolean near = distanceToSqr(aim) < 25 && open(position(), aim);
                    if (!near) strikeAt = -1;
                    // Each in its own time: the first time soon after arriving, then as it is ready again.
                    else if (strikeAt < 0) strikeAt = now + random.nextInt(Math.max(1, NbConfig.settings.batStrikeTicks));
                    else if (now >= strikeAt) {
                        mood(1);
                        moodUntil = now + Math.max(4, NbConfig.settings.batWindupTicks);
                        Vec3 away = position().subtract(aim);
                        back = position().add(new Vec3(away.x, Math.abs(away.y) * 0.5, away.z).normalize().scale(1.3)).add(0, 0.4, 0);
                        playSound(SoundEvents.BAT_AMBIENT, 0.6F, 0.6F + random.nextFloat() * 0.2F);
                    }
                }
            }
        }

        private void rest(long now) {
            mood(0);
            int gap = Math.max(4, NbConfig.settings.batStrikeTicks);
            strikeAt = now + gap / 2 + random.nextInt(gap);
        }

        private void bash(ServerLevel level, LivingEntity t, long now) {
            float d = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
            DamageSource src = damageSources().mobAttack(this);
            if (machine(t)) {
                Wardens.hitWithoutShove(t, src, (float) (d * NbConfig.settings.batMachineDamage));
            } else {
                // It drew itself up in plain sight already: no second wind-up on top (Movement).
                Movement.direct(() -> t.hurt(src, d));
            }
            Vec3 off = position().subtract(middle(t)).normalize();
            setDeltaMovement(off.scale(0.45).add(0, 0.18, 0));
            playSound(SoundEvents.SLIME_ATTACK, 0.8F, 1.3F + random.nextFloat() * 0.4F);
            level.sendParticles(machine(t) ? ParticleTypes.CRIT : ParticleTypes.DAMAGE_INDICATOR, getX(), getY() + 0.3, getZ(), machine(t) ? 6 : 1, 0.15, 0.15, 0.15, 0.1);
            rest(now);
        }

        // ------------------------------------------------------------ the rest

        @Override
        public void travel(Vec3 v) {
            // Only the steering moves it: no gravity, and what pushes it wears off.
            if (isControlledByLocalInstance()) {
                move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
                setDeltaMovement(getDeltaMovement().scale(0.96));
            }
            calculateEntityAnimation(true);
        }

        @Override
        protected void checkFallDamage(double y, boolean ground, BlockState st, BlockPos pos) {}

        @Override
        public boolean isPushable() {
            return false;
        }

        @Override
        protected void doPush(Entity e) {}

        @Override
        public boolean canBeCollidedWith() {
            return false;
        }

        @Override
        public boolean removeWhenFarAway(double d) {
            return false;
        }

        @Override
        protected boolean shouldDespawnInPeaceful() {
            return true;
        }

        @Override
        public void playSound(SoundEvent s, float volume, float pitch) {
            super.playSound(Voices.voice(this, s), volume, pitch);
        }

        @Override
        protected SoundEvent getAmbientSound() {
            return random.nextInt(3) == 0 ? SoundEvents.BAT_AMBIENT : null;
        }

        @Override
        protected SoundEvent getHurtSound(DamageSource src) {
            return SoundEvents.BAT_HURT;
        }

        @Override
        protected SoundEvent getDeathSound() {
            return SoundEvents.BAT_DEATH;
        }

        @Override
        protected float getSoundVolume() {
            return 0.5F;
        }

        @Override
        public float getVoicePitch() {
            return 0.65F + random.nextFloat() * 0.25F;
        }

        @Override
        public void addAdditionalSaveData(CompoundTag tag) {
            super.addAdditionalSaveData(tag);
        }
    }
}
