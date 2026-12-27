package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.RegistryObject;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The structure guardians that have a body of their own (0.140.0, see Arena). Every move has a wind-up and a mark on
 * the ground before it lands, so it can be seen coming and stepped out of. The moves are run here on the server; the
 * client only hears which one began (an entity event) and plays its pose.
 *
 * The Tollkeeper keeps the Toll Bridge: a tall, gaunt toll-taker in a long coat and an iron hat, a tarnished coin for
 * a face with a slot for a mouth, an iron toll box on his chest, a striped toll pole in one hand and a chain with a
 * padlock on the other arm. The chain sweep (an arc in front of him), the pole slam (a ring where it will come down)
 * and the charge (a lane along the bridge). Ringing a toll bell makes him turn and stamp towards it, and while he does
 * his back is open (he takes more harm). At half health he roars, and from then on he is quicker and sweeps twice.
 *
 * The Sexton (0.141.0) keeps the Sunken Nave: hunched and long-armed in a ragged black cassock, a pale long face in a
 * hood, candle stubs burning on his shoulders, a grave-digger's spade in one hand and a lantern in the other. The spade
 * sweep (an arc), the grave light (a lane on the floor, then a cold light rolls slowly along it) and the raising (he
 * drives his spade into the floor and the graves he calls glow, then his dead climb out). When all four candles burn
 * he cowers from the light (hits count for more). At half health he cuts the nave's bell down; after that he is
 * quicker and his grave light comes in pairs.
 */
final class Guardians {
    private Guardians() {}

    public static final RegistryObject<EntityType<Tollkeeper>> TOLLKEEPER = ModMobs.ENTITIES.register("tollkeeper",
            () -> EntityType.Builder.<Tollkeeper>of(Tollkeeper::new, MobCategory.MONSTER).sized(1.2F, 3.1F).clientTrackingRange(12).build("nightblock:tollkeeper"));
    public static final RegistryObject<EntityType<Sexton>> SEXTON = ModMobs.ENTITIES.register("sexton",
            () -> EntityType.Builder.<Sexton>of(Sexton::new, MobCategory.MONSTER).sized(1.2F, 3.0F).clientTrackingRange(12).build("nightblock:sexton"));

    static {
        ModMobs.egg("tollkeeper", TOLLKEEPER, 0x2A2C36, 0xB89A4A);
        ModMobs.egg("sexton", SEXTON, 0x17151A, 0xD8CFAE);
    }

    /** Loads the class, which registers the entities: called from ModMobs while the registers are being filled. */
    static void init() {}

    static void attributes(EntityAttributeCreationEvent e) {
        e.put(TOLLKEEPER.get(), Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 400.0).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ARMOR, 6.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.FOLLOW_RANGE, 48.0).build());
        e.put(SEXTON.get(), Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 400.0).add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.ARMOR, 4.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.FOLLOW_RANGE, 48.0).build());
    }

    // Entity events: which pose to play. The roar is everyone's; the rest are each guardian's own.
    static final byte ROAR = 73;
    static final byte SWEEP = 70, SLAM = 71, CHARGE = 72, STAMP = 74;
    static final byte SPADE = 75, BEAM = 76, RAISE = 77, COWER = 78, REST = 79;

    private static final DustParticleOptions WARN = new DustParticleOptions(new Vector3f(1.0F, 0.42F, 0.08F), 1.6F);
    private static final DustParticleOptions WARN_HOT = new DustParticleOptions(new Vector3f(1.0F, 0.15F, 0.1F), 2.0F);
    /** The Sexton's grave light gets a cold blue lane: it is a different danger (it rolls along), and it shows on the nave's red runner. */
    private static final DustParticleOptions COLD = new DustParticleOptions(new Vector3f(0.45F, 0.8F, 1.0F), 1.6F);
    private static final DustParticleOptions COLD_HOT = new DustParticleOptions(new Vector3f(0.85F, 0.97F, 1.0F), 2.0F);

    static DustParticleOptions warn() {
        return WARN;
    }

    /**
     * What every guardian shares: asleep in its place until the fight, nothing hurts it then or while it roars, its
     * attention passed round everyone in turn, one move at a time (with a pose for the client), and the marks on the
     * ground that warn of a move.
     */
    public abstract static class Guardian extends Monster {
        /** Not yet woken: it stands still in its place and nothing hurts it (Arena). */
        boolean asleep = true;
        boolean phaseTwo;
        // The move under way (one of the entity events above, 0 for none), how far into it, and its aim.
        protected byte move;
        protected int moveTick, cooldown = 40, retarget;
        protected Vec3 aim = Vec3.ZERO, dir = Vec3.ZERO;
        protected final Set<UUID> struck = new HashSet<>();
        // On the client: the pose playing and how long it has left.
        private byte anim;
        private int animTicks;

        protected Guardian(EntityType<? extends Monster> type, Level level) {
            super(type, level);
            setPersistenceRequired();
            xpReward = 0;
            setMaxUpStep(1.0F);
        }

        @Override
        protected void registerGoals() {}

        @Override
        public boolean removeWhenFarAway(double d) {
            return false;
        }

        @Override
        public boolean isPushable() {
            return false;
        }

        @Override
        public boolean fireImmune() {
            return true;
        }

        @Override
        public boolean hurt(DamageSource src, float amount) {
            if (src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(src, amount);
            if (asleep || move == ROAR || src.is(net.minecraft.tags.DamageTypeTags.IS_FALL)) return false;
            return super.hurt(src, (float) (amount * damageMult()));
        }

        /** How much more a hit counts just now (his back to you, cowering). */
        protected double damageMult() {
            return 1.0;
        }

        /** Arena: the fight starts. */
        void wake() {
            asleep = false;
            phaseTwo = false;
        }

        /** Arena: half health. A roar, and from now on it is quicker. */
        void enterPhaseTwo() {
            phaseTwo = true;
            onPhaseTwo();
            startMove(ROAR);
            getNavigation().stop();
            playSound(SoundEvents.RAVAGER_ROAR, 3.0F, 0.55F);
        }

        protected void onPhaseTwo() {}

        /** Arena: put back to sleep in its place (the team fell back). */
        void sleep(Vec3 at, float yaw) {
            asleep = true;
            phaseTwo = false;
            move = 0;
            cooldown = 40;
            onSleep();
            getNavigation().stop();
            setTarget(null);
            moveTo(at.x, at.y, at.z, yaw, 0);
            setYHeadRot(yaw);
            setYBodyRot(yaw);
            setDeltaMovement(Vec3.ZERO);
            setHealth(getMaxHealth());
        }

        protected void onSleep() {}

        /** When a move lands (so a lure or a fright can still stop it before then). */
        protected abstract int hitTick(byte m);

        /** How long a move lasts on the server. */
        protected abstract int length(byte m);

        /** How long its pose lasts on the client. */
        protected int animLength(byte m) {
            return length(m);
        }

        /** True for this guardian's own entity events. */
        protected abstract boolean isPose(byte id);

        protected void startMove(byte m) {
            move = m;
            moveTick = 0;
            struck.clear();
            level().broadcastEntityEvent(this, m);
        }

        protected void endMove(int rest) {
            move = 0;
            double k = phaseTwo ? 0.65 : 1.0;
            cooldown = (int) (rest * k);
        }

        @Override
        protected void customServerAiStep() {
            super.customServerAiStep();
            if (!(level() instanceof ServerLevel level)) return;
            if (asleep) {
                getNavigation().stop();
                setDeltaMovement(0, getDeltaMovement().y, 0);
                return;
            }
            List<ServerPlayer> fighters = Arena.fighters(this);
            LivingEntity tgt = getTarget();
            if (tgt != null && (!tgt.isAlive() || !fighters.contains(tgt))) tgt = null;
            // Everyone gets its attention in turn, so nobody (the smallest player least of all) is left out or picked on.
            if (tgt == null || --retarget <= 0) {
                if (!fighters.isEmpty()) {
                    ServerPlayer pick = fighters.get(random.nextInt(fighters.size()));
                    if (fighters.size() > 1 && pick == tgt) pick = fighters.get((fighters.indexOf(pick) + 1) % fighters.size());
                    tgt = pick;
                } else tgt = null;
                retarget = NbConfig.settings.arenaRetargetSeconds * 20;
                setTarget(tgt);
            }
            if (move == ROAR) {
                setYHeadRot(getYRot());
                setYBodyRot(getYRot());
                if (++moveTick % 4 == 0) level.sendParticles(ParticleTypes.SONIC_BOOM, getX(), getY() + 2.4, getZ(), 1, 0, 0, 0, 0);
                if (moveTick >= length(ROAR)) endMove(20);
                return;
            }
            if (move != 0) {
                tickMove(level, tgt);
                return;
            }
            act(level, tgt);
        }

        /** No move under way: walk, aim, pick the next one. */
        protected abstract void act(ServerLevel level, @Nullable LivingEntity tgt);

        /** A move under way (not the roar, which is shared). */
        protected abstract void tickMove(ServerLevel level, @Nullable LivingEntity tgt);

        /** Turns to face the way the move goes, fixing dir. */
        protected void face(Vec3 to) {
            dir = new Vec3(to.x, 0, to.z);
            dir = dir.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, getYRot()) : dir.normalize();
            float yaw = (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90F;
            setYRot(yaw);
            setYHeadRot(yaw);
            setYBodyRot(yaw);
        }

        protected void hit(ServerPlayer p, double damage, Vec3 push, double up) {
            if (!struck.add(p.getUUID())) return;
            if (p.hurt(damageSources().mobAttack(this), (float) damage)) {
                p.push(push.x, up, push.z);
                p.hurtMarked = true;
            }
        }

        /** The players an arc of radius r in front (within halfAngle degrees of dir) would catch: each struck once. */
        protected void arcHit(double r, double halfAngle, double damage) {
            for (ServerPlayer p : Arena.fighters(this)) {
                Vec3 to = p.position().subtract(position());
                Vec3 flat = new Vec3(to.x, 0, to.z);
                if (flat.length() > r || flat.length() < 0.01) continue;
                double ang = Math.toDegrees(Math.acos(Mth.clamp(flat.normalize().dot(dir), -1, 1)));
                if (ang > halfAngle) continue;
                hit(p, damage, flat.normalize().scale(0.6), 0.25);
            }
        }

        // ------------------------------------------------------------ the marks on the ground

        protected void arc(ServerLevel level, double r, double halfAngle) {
            double base = Math.atan2(dir.z, dir.x);
            for (double rr = 1.5; rr <= r; rr += 1.0) {
                int n = (int) (rr * 3);
                for (int i = 0; i <= n; i++) {
                    double a = base + Math.toRadians(-halfAngle + 2 * halfAngle * i / n);
                    level.sendParticles(rr >= r - 0.6 ? WARN_HOT : WARN, getX() + Math.cos(a) * rr, getY() + 0.15, getZ() + Math.sin(a) * rr, 1, 0, 0, 0, 0);
                }
            }
        }

        static void ring(ServerLevel level, Vec3 at, double r, boolean hot) {
            int n = (int) (r * 10);
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n;
                level.sendParticles(hot ? WARN_HOT : WARN, at.x + Math.cos(a) * r, at.y + 0.15, at.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
            }
            level.sendParticles(WARN, at.x, at.y + 0.15, at.z, (int) (r * 4), r * 0.4, 0, r * 0.4, 0);
        }

        static void lane(ServerLevel level, Vec3 from, Vec3 to, double halfWidth, boolean hot) {
            lane(level, from, to, halfWidth, hot ? WARN_HOT : WARN);
        }

        static void lane(ServerLevel level, Vec3 from, Vec3 to, double halfWidth, DustParticleOptions mark) {
            Vec3 d = new Vec3(to.x - from.x, 0, to.z - from.z);
            double len = d.length();
            if (len < 0.5) return;
            Vec3 u = d.normalize(), side = new Vec3(-u.z, 0, u.x);
            for (double k = 1; k <= len; k += 0.7) {
                for (double w : new double[]{-halfWidth, halfWidth}) {
                    Vec3 p = from.add(u.scale(k)).add(side.scale(w));
                    level.sendParticles(mark, p.x, from.y + 0.15, p.z, 1, 0, 0, 0, 0);
                }
            }
        }

        // ------------------------------------------------------------ the client's poses

        @Override
        public void handleEntityEvent(byte id) {
            if (id == ROAR || isPose(id)) {
                anim = id;
                animTicks = animLength(id);
            } else super.handleEntityEvent(id);
        }

        @Override
        public void aiStep() {
            super.aiStep();
            if (level().isClientSide) {
                if (animTicks > 0 && --animTicks == 0) anim = 0;
                clientTick();
            }
        }

        /** On the client, each tick: little lights and motes. */
        protected void clientTick() {}

        /** Which pose, and how far into it (0 at its start, 1 at its end). */
        byte anim() {
            return anim;
        }

        float animProgress(float partial) {
            int len = animLength(anim);
            return len <= 0 ? 0 : Mth.clamp((len - animTicks + partial) / len, 0, 1);
        }

        @Override
        public void addAdditionalSaveData(CompoundTag tag) {
            super.addAdditionalSaveData(tag);
            tag.putBoolean("NbAsleep", asleep);
        }

        @Override
        public void readAdditionalSaveData(CompoundTag tag) {
            super.readAdditionalSaveData(tag);
            asleep = !tag.contains("NbAsleep") || tag.getBoolean("NbAsleep");
        }

        @Override
        public SoundSource getSoundSource() {
            return SoundSource.HOSTILE;
        }
    }

    // ================================================================ the Tollkeeper

    public static class Tollkeeper extends Guardian {
        // A toll bell rang: he goes to it, whatever else he was doing.
        @Nullable
        private Vec3 lure;
        private int lureTicks;
        private boolean phaseTwoSecond;

        public Tollkeeper(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        protected double damageMult() {
            return lure != null ? NbConfig.settings.arenaLuredDamageMult : 1.0;
        }

        /** Arena: a toll bell rang there. He turns and stamps towards it, and drops what he was doing unless it was about to land. */
        void lure(Vec3 at) {
            if (asleep || move == ROAR) return;
            lure = at;
            lureTicks = 100;
            if (move != 0 && moveTick < hitTick(move) - 4) endMove(10);
            level().broadcastEntityEvent(this, STAMP);
            playSound(SoundEvents.RAVAGER_STUNNED, 2.0F, 0.6F);
        }

        boolean lured() {
            return lure != null;
        }

        @Override
        protected void onPhaseTwo() {
            lure = null;
        }

        @Override
        protected void onSleep() {
            lure = null;
        }

        @Override
        protected boolean isPose(byte id) {
            return id >= SWEEP && id <= STAMP;
        }

        @Override
        protected int hitTick(byte m) {
            return switch (m) {
                case SWEEP -> 16;
                case SLAM -> 20;
                case CHARGE -> 20;
                default -> 0;
            };
        }

        @Override
        protected int length(byte m) {
            return switch (m) {
                case SWEEP -> 26;
                case SLAM -> 32;
                case CHARGE -> 54;
                case ROAR -> 40;
                case STAMP -> 12;
                default -> 0;
            };
        }

        @Override
        protected int animLength(byte m) {
            return m == SWEEP ? 20 : length(m);
        }

        @Override
        protected void act(ServerLevel level, @Nullable LivingEntity tgt) {
            if (lure != null) {
                if (--lureTicks <= 0 || position().distanceToSqr(lure) < 6.0) {
                    lure = null;
                    cooldown = 20;
                    startMove(STAMP);
                    playSound(SoundEvents.RAVAGER_STEP, 2.0F, 0.5F);
                } else {
                    getNavigation().moveTo(lure.x, lure.y, lure.z, 1.35);
                    getLookControl().setLookAt(lure.x, lure.y + 1, lure.z);
                }
                return;
            }
            if (tgt == null) {
                getNavigation().stop();
                return;
            }
            getLookControl().setLookAt(tgt, 30F, 30F);
            double d = distanceTo(tgt);
            if (--cooldown <= 0) {
                if (d < 4.5) {
                    startMove(random.nextInt(5) < 3 ? SWEEP : SLAM);
                } else if (d < 7.5) {
                    startMove(SLAM);
                } else if (d < 20 && random.nextInt(3) == 0) {
                    startMove(CHARGE);
                }
                if (move != 0) {
                    getNavigation().stop();
                    aimAt(tgt);
                    return;
                }
                cooldown = 10;
            }
            getNavigation().moveTo(tgt, 1.0);
        }

        /** Fixes where the move will land, at its start, so a player who moves out of the mark is safe. */
        private void aimAt(LivingEntity tgt) {
            Vec3 to = tgt.position().subtract(position());
            face(to);
            switch (move) {
                case SLAM -> {
                    double reach = Math.min(4.0, Math.max(2.0, to.horizontalDistance()));
                    aim = position().add(dir.scale(reach));
                }
                case CHARGE -> aim = Arena.keepOnDeck(this, position().add(dir.scale(NbConfig.settings.tollChargeLength)));
                default -> aim = position();
            }
        }

        @Override
        protected void tickMove(ServerLevel level, @Nullable LivingEntity tgt) {
            int t = ++moveTick;
            setYHeadRot(getYRot());
            setYBodyRot(getYRot());
            NbConfig.Settings s = NbConfig.settings;
            switch (move) {
                case SWEEP -> {
                    if (t < 16 && t % 3 == 1) arc(level, 5.5, 75);
                    if (t == 14) playSound(SoundEvents.CHAIN_FALL, 2.0F, 0.6F);
                    if (t == 16) {
                        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.5F);
                        playSound(SoundEvents.CHAIN_BREAK, 1.5F, 0.5F);
                        arcHit(5.5, 75, s.tollSweepDamage);
                    }
                    // In the second phase the chain comes back the other way.
                    if (phaseTwo && t == 20) {
                        move = SWEEP;
                        moveTick = 4;
                        struck.clear();
                        phaseTwoSecond = !phaseTwoSecond;
                        if (!phaseTwoSecond) endMove(45);
                        else level.broadcastEntityEvent(this, SWEEP);
                        return;
                    }
                }
                case SLAM -> {
                    if (t < 20 && t % 3 == 1) ring(level, aim, s.tollSlamRadius, t > 12);
                    if (t == 8) playSound(SoundEvents.CHAIN_PLACE, 2.0F, 0.5F);
                    if (t == 20) {
                        playSound(SoundEvents.ANVIL_LAND, 2.0F, 0.45F);
                        playSound(SoundEvents.GENERIC_EXPLODE, 1.0F, 0.6F);
                        level.sendParticles(ParticleTypes.EXPLOSION, aim.x, aim.y + 0.2, aim.z, 3, 1.0, 0.1, 1.0, 0);
                        level.sendParticles(ParticleTypes.LARGE_SMOKE, aim.x, aim.y + 0.2, aim.z, 30, 1.6, 0.1, 1.6, 0.04);
                        for (ServerPlayer p : Arena.fighters(this)) {
                            if (p.position().distanceTo(aim) <= s.tollSlamRadius) hit(p, s.tollSlamDamage, Vec3.ZERO, 0.55);
                        }
                    }
                }
                case CHARGE -> {
                    if (t < 20) {
                        if (t % 3 == 1) lane(level, position(), aim, 1.2, t > 12);
                        if (t == 2) playSound(SoundEvents.RAVAGER_ROAR, 1.5F, 0.8F);
                        if (t % 6 == 0) playSound(SoundEvents.RAVAGER_STEP, 1.5F, 0.6F);
                    } else if (t < 40) {
                        Vec3 to = aim.subtract(position());
                        Vec3 flat = new Vec3(to.x, 0, to.z);
                        if (flat.length() < 1.0) {
                            moveTick = 40;
                        } else {
                            Vec3 step = flat.normalize().scale(Math.min(flat.length(), s.tollChargeSpeed));
                            move(MoverType.SELF, new Vec3(step.x, -0.08, step.z));
                            if (t % 2 == 0) level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.2, getZ(), 3, 0.4, 0.1, 0.4, 0.02);
                            if (t % 4 == 0) playSound(SoundEvents.RAVAGER_STEP, 2.0F, 0.7F);
                            for (ServerPlayer p : Arena.fighters(this)) {
                                if (p.distanceTo(this) > 1.9 || struck.contains(p.getUUID())) continue;
                                // Thrown aside, not along: off the lane rather than down the whole bridge.
                                Vec3 side = new Vec3(-dir.z, 0, dir.x);
                                if (side.dot(p.position().subtract(position())) < 0) side = side.scale(-1);
                                hit(p, s.tollChargeDamage, side.scale(0.7), 0.3);
                            }
                        }
                    }
                    // After the charge he stands winded for a moment: the time to hit back.
                    if (t == 40) playSound(SoundEvents.RAVAGER_STUNNED, 2.0F, 0.7F);
                }
                default -> {}
            }
            if (t >= length(move)) endMove(move == CHARGE ? 50 : 30 + random.nextInt(20));
        }

        @Override
        protected void clientTick() {
            if (tickCount % 5 == 0) {
                // A little cold light falls from the slot in his face.
                level().addParticle(ParticleTypes.SMALL_FLAME, getX() - Math.sin(Math.toRadians(yBodyRot)) * 0.45, getY() + 2.55,
                        getZ() + Math.cos(Math.toRadians(yBodyRot)) * 0.45, 0, -0.01, 0);
            }
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getAmbientSound() {
            return asleep ? null : SoundEvents.CHAIN_STEP;
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource src) {
            return SoundEvents.IRON_GOLEM_HURT;
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getDeathSound() {
            return SoundEvents.RAVAGER_DEATH;
        }

        @Override
        protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
            playSound(SoundEvents.RAVAGER_STEP, 0.6F, 0.7F);
        }
    }

    // ================================================================ the Sexton

    public static class Sexton extends Guardian {
        /** The graves he has been asked to call his dead from (Arena), done at his next chance. */
        private final List<Vec3> graves = new ArrayList<>();
        private final List<Vec3> raising = new ArrayList<>();
        /** The grave light's lanes, end points, while a BEAM is under way. */
        private final List<Vec3> beams = new ArrayList<>();
        private int cowerTicks;

        public Sexton(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        protected double damageMult() {
            return move == COWER ? NbConfig.settings.arenaLuredDamageMult : 1.0;
        }

        /** Arena (SunkenNave): call up the dead from these graves, at his next chance. */
        void raise(List<Vec3> at) {
            if (asleep || at.isEmpty()) return;
            graves.clear();
            graves.addAll(at);
        }

        /** Arena (SunkenNave): all four candles burn. He shrinks from the light, dropping whatever he was doing. */
        void cower(int ticks) {
            if (asleep || move == ROAR) return;
            graves.clear();
            raising.clear();
            cowerTicks = Math.max(20, ticks);
            getNavigation().stop();
            startMove(COWER);
            playSound(SoundEvents.WITHER_SKELETON_HURT, 2.0F, 0.5F);
        }

        @Override
        protected void onSleep() {
            graves.clear();
            raising.clear();
            beams.clear();
        }

        @Override
        protected void onPhaseTwo() {
            graves.clear();
        }

        @Override
        protected boolean isPose(byte id) {
            return id >= SPADE && id <= REST;
        }

        @Override
        protected int hitTick(byte m) {
            return switch (m) {
                case SPADE -> 18;
                case BEAM -> 24;
                case RAISE -> 30;
                default -> 0;
            };
        }

        @Override
        protected int length(byte m) {
            return switch (m) {
                case SPADE -> 30;
                case BEAM -> 24 + (int) Math.ceil(NbConfig.settings.sextonBeamLength / Math.max(0.1, NbConfig.settings.sextonBeamSpeed)) + 6;
                case RAISE -> 44;
                case COWER -> cowerTicks > 0 ? cowerTicks : 80;
                case REST -> 1;
                case ROAR -> 40;
                default -> 0;
            };
        }

        @Override
        protected int animLength(byte m) {
            // The client does not know how long his cowering lasts: it holds the pose and lets it go when told (the next pose, or none).
            return m == COWER ? NbConfig.settings.sextonCowerSeconds * 20 : length(m);
        }

        @Override
        protected void act(ServerLevel level, @Nullable LivingEntity tgt) {
            if (tgt == null) {
                getNavigation().stop();
                return;
            }
            getLookControl().setLookAt(tgt, 30F, 30F);
            double d = distanceTo(tgt);
            if (--cooldown <= 0) {
                if (!graves.isEmpty()) {
                    raising.clear();
                    raising.addAll(graves);
                    graves.clear();
                    startMove(RAISE);
                } else if (d < 4.5) {
                    startMove(random.nextInt(3) < 2 ? SPADE : BEAM);
                } else if (d < NbConfig.settings.sextonBeamLength + 2 && random.nextInt(2) == 0) {
                    startMove(BEAM);
                }
                if (move != 0) {
                    getNavigation().stop();
                    aimAt(tgt);
                    return;
                }
                cooldown = 10;
            }
            getNavigation().moveTo(tgt, 1.0);
        }

        private void aimAt(LivingEntity tgt) {
            face(tgt.position().subtract(position()));
            aim = position();
            beams.clear();
            if (move == BEAM) {
                double len = NbConfig.settings.sextonBeamLength;
                double[] turns = phaseTwo ? new double[]{-22, 22} : new double[]{0};
                for (double a : turns) {
                    double r = Math.toRadians(a);
                    Vec3 d = new Vec3(dir.x * Math.cos(r) - dir.z * Math.sin(r), 0, dir.x * Math.sin(r) + dir.z * Math.cos(r));
                    beams.add(blocked(Arena.keepOnDeck(this, position().add(d.scale(len)))));
                }
            }
        }

        /** The grave light stops at the first thing in its way at chest height (a pillar, the fallen bell): they are cover. */
        private Vec3 blocked(Vec3 end) {
            Vec3 run = new Vec3(end.x - getX(), 0, end.z - getZ());
            double len = run.length();
            if (len < 0.5) return end;
            Vec3 u = run.normalize();
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (double k = 1.0; k <= len; k += 0.4) {
                m.set(getX() + u.x * k, getY() + 1.2, getZ() + u.z * k);
                if (!level().getBlockState(m).getCollisionShape(level(), m).isEmpty()) return position().add(u.scale(Math.max(0.5, k - 0.6)));
            }
            return end;
        }

        @Override
        protected void tickMove(ServerLevel level, @Nullable LivingEntity tgt) {
            int t = ++moveTick;
            setYHeadRot(getYRot());
            setYBodyRot(getYRot());
            NbConfig.Settings s = NbConfig.settings;
            switch (move) {
                case SPADE -> {
                    if (t < 18 && t % 3 == 1) arc(level, 5.0, 70);
                    if (t == 10) playSound(SoundEvents.SHOVEL_FLATTEN, 2.0F, 0.5F);
                    if (t == 18) {
                        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.6F);
                        playSound(SoundEvents.ROOTED_DIRT_BREAK, 2.0F, 0.6F);
                        arcHit(5.0, 70, s.sextonSpadeDamage);
                    }
                }
                case BEAM -> {
                    if (t < 24) {
                        if (t % 3 == 1) for (Vec3 b : beams) lane(level, aim, b, 1.3, t > 14 ? COLD_HOT : COLD);
                        if (t == 2) playSound(SoundEvents.SOUL_ESCAPE, 2.5F, 0.5F);
                    } else {
                        // The light rolls out along each lane; anyone it passes over is struck and slowed.
                        double front = (t - 24) * s.sextonBeamSpeed;
                        if (t == 24) playSound(SoundEvents.BEACON_POWER_SELECT, 2.0F, 0.5F);
                        boolean any = false;
                        for (Vec3 b : beams) {
                            Vec3 run = new Vec3(b.x - aim.x, 0, b.z - aim.z);
                            double len = run.length();
                            if (len < 0.5 || front > len + 1) continue;
                            any = true;
                            Vec3 u = run.normalize(), side = new Vec3(-u.z, 0, u.x);
                            double at = Math.min(front, len);
                            for (double w = -1.2; w <= 1.21; w += 0.6) {
                                Vec3 p = aim.add(u.scale(at)).add(side.scale(w));
                                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.x, aim.y + 0.3, p.z, 1, 0.05, 0.2, 0.05, 0.01);
                                level.sendParticles(ParticleTypes.END_ROD, p.x, aim.y + 0.6, p.z, 1, 0.05, 0.3, 0.05, 0.01);
                            }
                            for (ServerPlayer p : Arena.fighters(this)) {
                                Vec3 rel = new Vec3(p.getX() - aim.x, 0, p.getZ() - aim.z);
                                double along = rel.dot(u), across = Math.abs(rel.dot(side));
                                if (across > 1.4 || Math.abs(along - at) > 1.0) continue;
                                if (!struck.contains(p.getUUID())) {
                                    hit(p, s.sextonBeamDamage, Vec3.ZERO, 0.1);
                                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                                }
                            }
                        }
                        if (!any) moveTick = length(BEAM);   // every lane run out (or stopped short at cover): done
                    }
                }
                case RAISE -> {
                    if (t == 4) playSound(SoundEvents.SHOVEL_FLATTEN, 2.0F, 0.4F);
                    if (t < 30 && t % 3 == 1) for (Vec3 g : raising) {
                        ring(level, g, 0.9, t > 20);
                        level.sendParticles(ParticleTypes.SOUL, g.x, g.y + 0.2, g.z, 2, 0.3, 0.05, 0.3, 0.01);
                    }
                    if (t == 20) for (Vec3 g : raising) level.playSound(null, BlockPos.containing(g), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 1.5F, 0.5F);
                    if (t == 30) {
                        playSound(SoundEvents.ZOMBIE_VILLAGER_CURE, 1.2F, 0.5F);
                        for (Vec3 g : raising) level.sendParticles(ParticleTypes.LARGE_SMOKE, g.x, g.y + 0.5, g.z, 12, 0.4, 0.4, 0.4, 0.02);
                        Arena.risen(this, raising);
                        raising.clear();
                    }
                }
                case COWER -> {
                    if (t % 5 == 0) level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 2.4, getZ(), 4, 0.4, 0.3, 0.4, 0.01);
                    if (t >= length(COWER)) {
                        cowerTicks = 0;
                        endMove(20);
                        level.broadcastEntityEvent(this, REST);   // the client lets go of the pose
                        return;
                    }
                }
                default -> {}
            }
            if (move != COWER && t >= length(move)) endMove(move == BEAM ? 40 : move == RAISE ? 30 : 30 + random.nextInt(20));
        }

        @Override
        protected void clientTick() {
            if (tickCount % 4 == 0) {
                // The candle stubs on his shoulders, and the lantern in his hand.
                double yr = Math.toRadians(yBodyRot), cos = Math.cos(yr), sin = Math.sin(yr);
                for (int side : new int[]{-1, 1}) {
                    double x = side * 0.62, z = 0.1;
                    level().addParticle(ParticleTypes.SMALL_FLAME, getX() + x * cos - z * sin, getY() + 2.75, getZ() + x * sin + z * cos, 0, 0.005, 0);
                }
                if (tickCount % 8 == 0) {
                    double x = 0.95, z = -0.4;
                    level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getX() + x * cos - z * sin, getY() + 0.9, getZ() + x * sin + z * cos, 0, 0.01, 0);
                }
            }
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getAmbientSound() {
            return asleep ? null : SoundEvents.SKELETON_AMBIENT;
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource src) {
            return SoundEvents.WITHER_SKELETON_HURT;
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getDeathSound() {
            return SoundEvents.WITHER_SKELETON_DEATH;
        }

        @Override
        protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
            playSound(SoundEvents.WOOD_STEP, 0.5F, 0.5F);
        }

        @Override
        public float getVoicePitch() {
            return 0.6F;
        }
    }
}
