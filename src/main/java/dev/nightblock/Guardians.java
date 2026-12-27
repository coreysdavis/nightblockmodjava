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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The structure guardians that have a body of their own (0.140.0, see Arena). The first is the Tollkeeper, who keeps the
 * Toll Bridge: a tall, gaunt toll-taker in a long coat and an iron hat, a tarnished coin for a face with a slot for a
 * mouth, an iron toll box on his chest, a striped toll pole in one hand and a chain with a padlock on the other arm.
 *
 * Every move has a wind-up and a mark on the ground before it lands, so it can be seen coming and stepped out of:
 * the chain sweep (an arc in front of him), the pole slam (a ring where it will come down) and the charge (a lane
 * along the bridge). Ringing a toll bell makes him turn and stamp towards it, and while he does his back is open
 * (he takes more harm). At half health he roars, and from then on he is quicker and sweeps twice.
 * The moves are run here on the server; the client only hears which one began (an entity event) and plays its pose.
 */
final class Guardians {
    private Guardians() {}

    public static final RegistryObject<EntityType<Tollkeeper>> TOLLKEEPER = ModMobs.ENTITIES.register("tollkeeper",
            () -> EntityType.Builder.<Tollkeeper>of(Tollkeeper::new, MobCategory.MONSTER).sized(1.2F, 3.1F).clientTrackingRange(12).build("nightblock:tollkeeper"));

    static {
        ModMobs.egg("tollkeeper", TOLLKEEPER, 0x2A2C36, 0xB89A4A);
    }

    /** Loads the class, which registers the entity: called from ModMobs while the registers are being filled. */
    static void init() {}

    static void attributes(EntityAttributeCreationEvent e) {
        e.put(TOLLKEEPER.get(), Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 400.0).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ARMOR, 6.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.FOLLOW_RANGE, 48.0).build());
    }

    // Entity events: which pose to play.
    static final byte SWEEP = 70, SLAM = 71, CHARGE = 72, ROAR = 73, STAMP = 74;

    private static final DustParticleOptions WARN = new DustParticleOptions(new Vector3f(1.0F, 0.42F, 0.08F), 1.6F);
    static DustParticleOptions warn() {
        return WARN;
    }

    private static final DustParticleOptions WARN_HOT = new DustParticleOptions(new Vector3f(1.0F, 0.15F, 0.1F), 2.0F);

    public static class Tollkeeper extends Monster {
        /** Not yet woken: he stands still at his gate and nothing hurts him (Arena). */
        boolean asleep = true;
        boolean phaseTwo;
        // The move under way (one of the entity events above, 0 for none), how far into it, and its aim.
        private byte move;
        private int moveTick, cooldown = 40, retarget;
        private Vec3 aim = Vec3.ZERO, dir = Vec3.ZERO;
        private final Set<UUID> struck = new HashSet<>();
        // A toll bell rang: he goes to it, whatever else he was doing.
        @Nullable
        private Vec3 lure;
        private int lureTicks;
        // On the client: the pose playing and how long it has left.
        private byte anim;
        private int animTicks;

        public Tollkeeper(EntityType<? extends Monster> type, Level level) {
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
            if (lure != null) amount *= (float) NbConfig.settings.arenaLuredDamageMult;
            return super.hurt(src, amount);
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

        /** Arena: half health. A roar, and from now on he is quicker. */
        void enterPhaseTwo() {
            phaseTwo = true;
            lure = null;
            startMove(ROAR);
            getNavigation().stop();
            playSound(SoundEvents.RAVAGER_ROAR, 3.0F, 0.55F);
        }

        /** Arena: put back to sleep at his gate (the team fell back). */
        void sleep(Vec3 at, float yaw) {
            asleep = true;
            phaseTwo = false;
            move = 0;
            lure = null;
            cooldown = 40;
            getNavigation().stop();
            setTarget(null);
            moveTo(at.x, at.y, at.z, yaw, 0);
            setYHeadRot(yaw);
            setYBodyRot(yaw);
            setDeltaMovement(Vec3.ZERO);
            setHealth(getMaxHealth());
        }

        private static int hitTick(byte m) {
            return switch (m) {
                case SWEEP -> 16;
                case SLAM -> 20;
                case CHARGE -> 20;
                default -> 0;
            };
        }

        private static int length(byte m) {
            return switch (m) {
                case SWEEP -> 26;
                case SLAM -> 32;
                case CHARGE -> 54;
                case ROAR -> 40;
                case STAMP -> 12;
                default -> 0;
            };
        }

        private void startMove(byte m) {
            move = m;
            moveTick = 0;
            struck.clear();
            level().broadcastEntityEvent(this, m);
        }

        private void endMove(int rest) {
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
            // Everyone gets his attention in turn, so nobody (the smallest player least of all) is left out or picked on.
            if (tgt == null || --retarget <= 0) {
                if (!fighters.isEmpty()) {
                    ServerPlayer pick = fighters.get(random.nextInt(fighters.size()));
                    if (fighters.size() > 1 && pick == tgt) pick = fighters.get((fighters.indexOf(pick) + 1) % fighters.size());
                    tgt = pick;
                } else tgt = null;
                retarget = NbConfig.settings.arenaRetargetSeconds * 20;
                setTarget(tgt);
            }

            if (move != 0) {
                tickMove(level, tgt);
                return;
            }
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
            dir = new Vec3(to.x, 0, to.z);
            dir = dir.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, getYRot()) : dir.normalize();
            float yaw = (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90F;
            setYRot(yaw);
            setYHeadRot(yaw);
            setYBodyRot(yaw);
            switch (move) {
                case SLAM -> {
                    double reach = Math.min(4.0, Math.max(2.0, to.horizontalDistance()));
                    aim = position().add(dir.scale(reach));
                }
                case CHARGE -> aim = Arena.keepOnDeck(this, position().add(dir.scale(NbConfig.settings.tollChargeLength)));
                default -> aim = position();
            }
        }

        private void tickMove(ServerLevel level, @Nullable LivingEntity tgt) {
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
                        for (ServerPlayer p : Arena.fighters(this)) {
                            Vec3 to = p.position().subtract(position());
                            Vec3 flat = new Vec3(to.x, 0, to.z);
                            if (flat.length() > 5.5 || flat.length() < 0.01) continue;
                            double ang = Math.toDegrees(Math.acos(Mth.clamp(flat.normalize().dot(dir), -1, 1)));
                            if (ang > 75) continue;
                            hit(p, s.tollSweepDamage, flat.normalize().scale(0.6), 0.25);
                        }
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
                        if (t % 3 == 1) lane(level, position(), aim, t > 12);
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
                case ROAR -> {
                    if (t % 4 == 0) level.sendParticles(ParticleTypes.SONIC_BOOM, getX(), getY() + 2.4, getZ(), 1, 0, 0, 0, 0);
                }
                default -> {}
            }
            if (t >= length(move)) endMove(move == CHARGE ? 50 : move == ROAR ? 20 : 30 + random.nextInt(20));
        }

        private boolean phaseTwoSecond;

        private void hit(ServerPlayer p, double damage, Vec3 push, double up) {
            if (!struck.add(p.getUUID())) return;
            if (p.hurt(damageSources().mobAttack(this), (float) damage)) {
                p.push(push.x, up, push.z);
                p.hurtMarked = true;
            }
        }

        // ------------------------------------------------------------ the marks on the ground

        private void arc(ServerLevel level, double r, double halfAngle) {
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

        private static void lane(ServerLevel level, Vec3 from, Vec3 to, boolean hot) {
            Vec3 d = new Vec3(to.x - from.x, 0, to.z - from.z);
            double len = d.length();
            if (len < 0.5) return;
            Vec3 u = d.normalize(), side = new Vec3(-u.z, 0, u.x);
            for (double k = 1; k <= len; k += 0.7) {
                for (double w : new double[]{-1.2, 1.2}) {
                    Vec3 p = from.add(u.scale(k)).add(side.scale(w));
                    level.sendParticles(hot ? WARN_HOT : WARN, p.x, from.y + 0.15, p.z, 1, 0, 0, 0, 0);
                }
            }
        }

        // ------------------------------------------------------------ the client's poses

        @Override
        public void handleEntityEvent(byte id) {
            if (id >= SWEEP && id <= STAMP) {
                anim = id;
                animTicks = length(id);
                if (id == SWEEP) animTicks = 20;
            } else super.handleEntityEvent(id);
        }

        @Override
        public void aiStep() {
            super.aiStep();
            if (level().isClientSide) {
                if (animTicks > 0 && --animTicks == 0) anim = 0;
                if (tickCount % 5 == 0) {
                    // A little cold light falls from the slot in his face.
                    level().addParticle(ParticleTypes.SMALL_FLAME, getX() - Math.sin(Math.toRadians(yBodyRot)) * 0.45, getY() + 2.55,
                            getZ() + Math.cos(Math.toRadians(yBodyRot)) * 0.45, 0, -0.01, 0);
                }
            }
        }

        /** Which pose, and how far into it (0 at its start, 1 at its end). */
        byte anim() {
            return anim;
        }

        float animProgress(float partial) {
            int len = anim == SWEEP ? 20 : length(anim);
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

        @Override
        public SoundSource getSoundSource() {
            return SoundSource.HOSTILE;
        }
    }
}
