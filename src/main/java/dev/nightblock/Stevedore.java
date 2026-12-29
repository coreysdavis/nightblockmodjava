package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * The Stevedore (0.177.0): a boss of the boss nights. All shoulders, and over them a beam with bodies hung on hooks. He
 * throws them: whoever of the night stands within his reach, or else one off the beam, in a high arc over any wall. By
 * turns he picks a machine, something the players built and a player, and never the same kind twice running while there
 * is another. Where it will come down is marked from the moment he lifts it. What is thrown does there what it does: a
 * Bomber goes off, a Rotgut bursts, a Broodmother opens, a Wailer screams, and the plain ones get up again with part of
 * their life. The one in his hand can be shot out of it, and either arm can be shot off him; with both gone he only
 * butts. Close to he does not throw but brings both fists down.
 */
final class Stevedore {
    private Stevedore() {}

    static final String NAME = "Stevedore", ID = "nightblock:stevedore";

    static final RegistryObject<EntityType<Boss>> TYPE = ModMobs.ENTITIES.register("stevedore",
            () -> EntityType.Builder.<Boss>of(Boss::new, MobCategory.MONSTER).sized(1.98F, 3.0F).clientTrackingRange(10).updateInterval(2).build(ID));

    static final int WALKING = 0, LIFTING = 1, AIMING = 2, THROWN = 3, SMASHING = 4, REELING = 5, STATES = 6;
    static final int RIGHT = 1, LEFT = 2, BODIES = 4;
    private static final int LIFT = 14, FOLLOW = 12;
    private static final int MACHINE = 0, BUILT = 1, PLAYER = 2;
    private static final DustParticleOptions MARK = new DustParticleOptions(new Vector3f(1.0F, 0.42F, 0.10F), 1.6F);

    static void init() {
        ModMobs.egg("stevedore", TYPE, 0x8D948C, 0x3B3029);
    }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 130.0).add(Attributes.ATTACK_DAMAGE, 6.0).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 64.0);
    }

    // ------------------------------------------------------------------ what is in the air

    private static final class Flight {
        final Mob mob;
        final Vec3 from, to;
        final double high;
        final int ticks;
        int t;

        Flight(Mob mob, Vec3 from, Vec3 to, double high, int ticks) {
            this.mob = mob;
            this.from = from;
            this.to = to;
            this.high = high;
            this.ticks = ticks;
        }

        /** Where it is after that many ticks; past the end it goes on down the same curve. */
        Vec3 at(int n) {
            double u = n / (double) ticks;
            return from.add(to.subtract(from).multiply(u, u, u)).add(0, 4 * high * u * (1 - u), 0);
        }
    }

    private static final List<Flight> FLIGHTS = new ArrayList<>();
    @Nullable
    private static Method livingFlag;

    static void reset() {
        FLIGHTS.clear();
    }

    /** In his hand or on its way: nothing else is to move it. */
    static boolean carried(Mob m) {
        if (m.getVehicle() instanceof Boss) return true;
        for (Flight f : FLIGHTS) if (f.mob == m) return true;
        return false;
    }

    /** It goes head first and turns about itself, as a riptide does (that is synched already). */
    private static void spin(LivingEntity m, boolean on) {
        try {
            if (livingFlag == null) livingFlag = ObfuscationReflectionHelper.findMethod(LivingEntity.class, "m_21155_", int.class, boolean.class);
            livingFlag.invoke(m, 4, on);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Only a matter of looks.
        }
    }

    /** Every tick, after Movement has had its say. */
    static void tick(ServerLevel level) {
        for (Iterator<Flight> it = FLIGHTS.iterator(); it.hasNext(); ) {
            Flight f = it.next();
            Mob m = f.mob;
            if (m.level() != level || !m.isAlive() || m.isRemoved() || m.isPassenger()) {
                it.remove();
                spin(m, false);
                continue;
            }
            m.fallDistance = 0;
            m.getNavigation().stop();
            boolean hit = f.t > 1 && (m.horizontalCollision || m.verticalCollision || m.onGround());
            if (!hit && f.t > 3) for (ServerPlayer p : Game.targets(level, GameState.get(level))) hit |= p.getBoundingBox().inflate(0.35).intersects(m.getBoundingBox());
            if (hit) {
                it.remove();
                if (DebugBot.enabled()) Nightblock.LOG.info("STEVEDORE {} came down {} from its mark after {} of {}", m.getType().toShortString(), String.format("%.1f", m.position().distanceTo(f.to)), f.t, f.ticks);
                land(level, m);
                continue;
            }
            if (f.t % 2 == 0) {
                mark(level, f.to, f.t);
                level.sendParticles(ParticleTypes.CLOUD, m.getX(), m.getY() + 0.8, m.getZ(), 1, 0.15, 0.15, 0.15, 0.0);
            }
            f.t++;
            if (f.t > f.ticks + 60) {                                              // past the edge of everything
                it.remove();
                spin(m, false);
                continue;
            }
            m.setDeltaMovement(f.at(f.t).subtract(m.position()));
            m.hasImpulse = true;
            m.hurtMarked = true;
        }
    }

    /** A ring on the ground, and sparks going up from it, so that whoever stands in the middle sees it without looking down. */
    private static void mark(ServerLevel level, Vec3 at, int t) {
        for (int i = 0; i < 8; i++) {
            double a = (i + (t % 12) / 12.0) * Math.PI / 4, x = at.x + Math.cos(a) * 2.3, z = at.z + Math.sin(a) * 2.3;
            level.sendParticles(MARK, x, at.y + 0.15, z, 1, 0, 0, 0, 0);
            if (i % 2 == t / 2 % 2) level.sendParticles(MARK, x, at.y + 0.6 + (t % 8) * 0.1, z, 1, 0, 0, 0, 0);
        }
    }

    private static DamageSource blow(ServerLevel level, @Nullable Entity by) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MOB_ATTACK), null, by);
    }

    /** It comes down: on whoever is there, through a little of what is there, and then what it is shows. */
    private static void land(ServerLevel level, Mob m) {
        NbConfig.Settings s = NbConfig.settings;
        spin(m, false);
        m.setDeltaMovement(0, 0.1, 0);
        m.hurtMarked = true;
        m.fallDistance = 0;
        Vec3 c = m.position();
        level.playSound(null, c.x, c.y, c.z, SoundEvents.BONE_BLOCK_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.PLAYER_BIG_FALL, SoundSource.HOSTILE, 2.0F, 0.5F);
        BlockState under = level.getBlockState(BlockPos.containing(c.x, c.y - 0.3, c.z));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under.isAir() ? Blocks.COARSE_DIRT.defaultBlockState() : under), c.x, c.y + 0.2, c.z, 40, 0.8, 0.1, 0.8, 0.1);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x, c.y + 0.2, c.z, 8, 0.6, 0.1, 0.6, 0.02);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, m.getBoundingBox().inflate(1.5), x -> x.isAlive() && x != m)) {
            if (e instanceof ServerPlayer p) {
                if (p.isCreative() || p.isSpectator()) continue;
                p.hurt(blow(level, m), (float) (s.stevedoreImpact * Game.nightDamage(level)));
                if (Worn.steady(p)) continue;
                Vec3 push = p.position().subtract(c).multiply(1, 0, 1);
                push = push.lengthSqr() < 1.0E-3 ? new Vec3(1, 0, 0) : push.normalize();
                p.push(push.x * 0.55, 0.3, push.z * 0.55);
                p.hurtMarked = true;
            } else if (Siege.machine(e)) Wardens.hitWithoutShove(e, blow(level, m), (float) (s.stevedoreImpact * s.stevedoreMachineMult));
        }
        smash(level, m, c, s.stevedoreBlocks);
        if (Specials.landed(level, m)) return;                                      // it went off, or burst
        boolean sure = m.getType() == ModMobs.NIGHT_HOUND.get() || m.getType() == ModMobs.LEAPER.get();      // lands on its feet
        if (!sure) {
            m.setHealth(Math.max(1, (float) (m.getHealth() * s.stevedoreLanded)));
            m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 24, 5, false, false));
        }
    }

    /** The players' blocks nearest to where it struck, a few; they drop, as clawed ones do. */
    private static void smash(ServerLevel level, Mob m, Vec3 c, int most) {
        GameState gs = GameState.get(level);
        if (most <= 0 || gs.placedBlocks.isEmpty()) return;
        List<BlockPos> hit = new ArrayList<>();
        BlockPos o = BlockPos.containing(c);
        for (BlockPos p : BlockPos.betweenClosed(o.offset(-2, -1, -2), o.offset(2, 2, 2))) if (breaks(level, gs, p) && p.distToCenterSqr(c.x, c.y + 0.4, c.z) < 4.4) hit.add(p.immutable());
        hit.sort(java.util.Comparator.comparingDouble(p -> p.distToCenterSqr(c.x, c.y + 0.4, c.z)));
        if (DebugBot.enabled()) Nightblock.LOG.info("STEVEDORE {} of {} blocks go", Math.min(most, hit.size()), hit.size());
        for (int i = 0; i < Math.min(most, hit.size()); i++) {
            gs.placedBlocks.remove(hit.get(i).asLong());
            level.destroyBlock(hit.get(i), true, m);
        }
        if (!hit.isEmpty()) gs.setDirty();
    }

    private static boolean breaks(ServerLevel level, GameState gs, BlockPos p) {
        if (!gs.placedBlocks.contains(p.asLong())) return false;
        BlockState st = level.getBlockState(p);
        ResourceLocation key = ForgeRegistries.BLOCKS.getKey(st.getBlock());
        return !st.isAir() && st.getDestroySpeed(level, p) >= 0 && st.getBlock().getExplosionResistance() < 100 && !Areas.isProtected(level, p)
                && (key == null || !key.getNamespace().equals(Nightblock.MODID));
    }

    /** One of the night that he can lift: walks, is no bigger than a big man, and is nobody's boss. */
    private static boolean lifts(Mob m) {
        CompoundTag d = m.getPersistentData();
        return m.isAlive() && d.getBoolean(Game.WAVE) && !d.getBoolean(Game.BOSS) && !(m instanceof FlyingMob) && !m.isNoGravity() && !m.isPassenger() && !m.isVehicle()
                && m.getBbWidth() <= 1.5F && m.getBbHeight() <= 2.6F && !(m instanceof Midwife.Sack) && !(m instanceof Crucified.Walker) && !(m instanceof EyeBats.EyeBat)
                && m.getType() != ModMobs.COFFINWRIGHT.get() && !WonderTricks.turned(m) && !Limbs.headless(m) && !carried(m);
    }

    // ------------------------------------------------------------------ himself

    static final class Boss extends Monster {
        private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(Boss.class, EntityDataSerializers.BYTE);
        private static final EntityDataAccessor<Byte> GONE = SynchedEntityData.defineId(Boss.class, EntityDataSerializers.BYTE);
        private static final EntityDataAccessor<Byte> LOAD = SynchedEntityData.defineId(Boss.class, EntityDataSerializers.BYTE);
        /** For the picture: how far each pose is on, now and a tick ago. */
        final float[] pose = {-1, 0, 0, 0, 0, 0}, poseO = new float[STATES];
        private int left, throwIn = 70, smashIn = 30, think, last = -1, groanIn = 60;
        /** Ticks he still comes closer for, after he could not throw. */
        private int barred;
        @Nullable
        private Vec3 spot;
        @Nullable
        private LivingEntity aim;
        private final float[] arm = new float[2];

        Boss(EntityType<? extends Boss> type, Level level) {
            super(type, level);
            setMaxUpStep(1.1F);
            xpReward = 25;
        }

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(STATE, (byte) WALKING);
            entityData.define(GONE, (byte) 0);
            entityData.define(LOAD, (byte) BODIES);
        }

        int state() {
            return entityData.get(STATE);
        }

        /** Which arms are off. */
        int gone() {
            return entityData.get(GONE);
        }

        /** How many still hang on the beam. */
        int load() {
            return entityData.get(LOAD);
        }

        private void state(int s, int ticks) {
            entityData.set(STATE, (byte) s);
            left = ticks;
        }

        /** The arm he throws with: the right one while he has it. */
        boolean leftHanded() {
            return (gone() & RIGHT) != 0;
        }

        /** Standing off to throw: he is not stuck. */
        boolean busy() {
            LivingEntity t = getTarget();
            return state() != WALKING || t != null && gone() != 3 && distanceTo(t) < reach() && (load() > 0 || throwIn > 0);
        }

        private double reach() {
            return NbConfig.settings.stevedoreRange * (gone() == 0 ? 1 : 0.65);
        }

        @Override
        protected void registerGoals() {
            goalSelector.addGoal(0, new FloatGoal(this));
        }

        @Override
        public boolean isPushable() {
            return false;
        }

        @Override
        public boolean shouldRiderSit() {
            return false;
        }

        /** Over his head in the flat of his hand; while he lifts it, on its way up from the beam. */
        private Vec3 hand() {
            double a = yBodyRot * Mth.DEG_TO_RAD, side = leftHanded() ? -1 : 1, up = state() == LIFTING ? 1 - Mth.clamp(left / (double) LIFT, 0, 1) : 1;
            Vec3 right = new Vec3(-Math.cos(a), 0, -Math.sin(a)), front = new Vec3(-Math.sin(a), 0, Math.cos(a));
            return position().add(right.scale(side * 1.0)).add(front.scale(-0.9 + 0.7 * up)).add(0, 3.0 + 1.75 * up, 0);
        }

        @Override
        protected void positionRider(Entity e, MoveFunction move) {
            Vec3 h = hand();
            move.accept(e, h.x, h.y, h.z);
            e.fallDistance = 0;
        }

        @Override
        public void tick() {
            super.tick();
            if (!level().isClientSide) return;
            int s = state();
            boolean first = pose[0] < 0;
            for (int i = 0; i < STATES; i++) {
                float to = i == s ? 1 : 0;
                poseO[i] = first ? to : pose[i];
                pose[i] = first ? to : Mth.approach(pose[i], to, i == THROWN ? 0.34F : 0.12F);
            }
            if (s == LIFTING) left = Math.max(0, (left <= 0 ? LIFT : left) - 1);
            else left = 0;
        }

        @Override
        protected void customServerAiStep() {
            super.customServerAiStep();
            if (!(level() instanceof ServerLevel level) || !isAlive()) return;
            if (tickCount == 5) meet(level);
            if (throwIn > 0) throwIn--;
            if (barred > 0) barred--;
            if (smashIn > 0) smashIn--;
            if (--groanIn <= 0) {
                groanIn = 110 + random.nextInt(80);
                level.playSound(null, getX(), getY() + 3, getZ(), SoundEvents.CHAIN_STEP, SoundSource.HOSTILE, 2.0F, 0.5F);
                level.playSound(null, getX(), getY() + 3, getZ(), SoundEvents.RAVAGER_AMBIENT, SoundSource.HOSTILE, 1.8F, 0.5F);
            }
            switch (state()) {
                case LIFTING, AIMING -> aim(level);
                case SMASHING -> {
                    getNavigation().stop();
                    if (--left <= 0) fists(level);
                }
                case THROWN, REELING -> {
                    getNavigation().stop();
                    if (--left <= 0) state(WALKING, 0);
                }
                default -> walk(level);
            }
        }

        private void walk(ServerLevel level) {
            if (isVehicle()) ejectPassengers();
            LivingEntity t = getTarget();
            if (t == null || !t.isAlive() || t.isSpectator()) return;
            getLookControl().setLookAt(t, 30, 30);
            double d = distanceTo(t);
            if (smashIn <= 0) for (ServerPlayer p : Game.targets(level, GameState.get(level))) {
                if (distanceToSqr(p) > 3.6 * 3.6 || Math.abs(p.getY() - getY()) > 3 || !hasLineOfSight(p)) continue;
                getLookControl().setLookAt(p, 60, 30);
                turn(p.position());
                state(SMASHING, Math.max(6, NbConfig.settings.stevedoreSmashTicks));
                level.playSound(null, getX(), getY() + 2, getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.8F, 0.55F);
                return;
            }
            if (throwIn <= 0 && gone() != 3 && d > 5) {
                if (lift(level)) return;
                throwIn = 20;
                barred = 60;
            }
            if (--think > 0) return;
            think = 10;
            // He stands off while he has something to throw, and wades in when he has not, or cannot throw it from here (a low roof).
            if (barred <= 0 && load() > 0 && gone() != 3 && d < reach() * 0.6 && d > 6 && hasLineOfSight(t)) getNavigation().stop();
            else getNavigation().moveTo(t, 1.0);
        }

        private void turn(Vec3 to) {
            float yaw = (float) (Mth.atan2(to.z - getZ(), to.x - getX()) * Mth.RAD_TO_DEG) - 90;
            setYRot(Mth.approachDegrees(getYRot(), yaw, 12));
            yBodyRot = getYRot();
        }

        // -------------------------------------------------------------- the throw

        /** Picks where it is to go, then what: one of the night within his reach, or one off the beam. */
        private boolean lift(ServerLevel level) {
            // Only under an open sky, or a high enough roof.
            Vec3 top = position().add(0, 7.5, 0);
            if (level.clip(new ClipContext(position().add(0, 2.8, 0), top, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) return false;
            if (!choose(level)) return false;
            Mob body = null;
            double near = NbConfig.settings.stevedoreGrab * NbConfig.settings.stevedoreGrab;
            for (Mob m : Game.waveMobs(level)) {
                double q = m.distanceToSqr(this);
                if (q >= near || !lifts(m) || !hasLineOfSight(m)) continue;
                near = q;
                body = m;
            }
            if (body == null && load() > 0) body = unhook(level);
            if (body == null || !body.startRiding(this, true)) return false;
            state(LIFTING, LIFT);
            getNavigation().stop();
            level.playSound(null, getX(), getY() + 3, getZ(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 2.0F, 0.6F);
            level.playSound(null, getX(), getY() + 3, getZ(), SoundEvents.ZOMBIE_HURT, SoundSource.HOSTILE, 1.6F, 0.7F);
            return true;
        }

        /** What hung there: a plain one, or by the night something worse. It is one of tonight's when there are any to come. */
        @Nullable
        private Mob unhook(ServerLevel level) {
            GameState gs = GameState.get(level);
            List<ServerPlayer> targets = Game.targets(level, gs);
            if (targets.isEmpty()) return null;
            int night = gs.round + 1;
            NbConfig.MobEntry e = null;
            if (random.nextDouble() < NbConfig.settings.stevedoreSpecials) {
                List<NbConfig.MobEntry> l = new ArrayList<>();
                for (String id : new String[]{"nightblock:bomber", "nightblock:bomber", "nightblock:rotgut", "nightblock:wailer", "nightblock:broodmother"}) {
                    NbConfig.MobEntry x = Game.entryByName(id);
                    if (x != null && x.weight > 0 && x.minRound <= night) l.add(x);
                }
                if (!l.isEmpty()) e = l.get(random.nextInt(l.size()));
            }
            for (int i = 0; e == null && i < 8; i++) {
                NbConfig.MobEntry x = Game.ordinary(night, targets.get(0));
                if (x != null && !x.pack && x.entity.matches("minecraft:(zombie|husk|drowned)|nightblock:(hollow|grave_knight|risen)")) e = x;
            }
            if (e == null) e = Game.entryByName("minecraft:zombie");
            if (e == null || !Game.spawnEntry(level, gs, targets, e, false, targets.get(0), BlockPos.containing(hand()))) return null;
            Mob m = Game.lastMade;
            if (m == null) return null;
            if (!lifts(m)) {
                m.discard();
                return null;
            }
            if (gs.toSpawn > 0) {
                gs.toSpawn--;
                gs.setDirty();
            } else m.getPersistentData().putInt(Game.EMERALDS, 0);
            entityData.set(LOAD, (byte) (load() - 1));
            return m;
        }

        private boolean choose(ServerLevel level) {
            GameState gs = GameState.get(level);
            double far = reach(), close = 6;
            List<LivingEntity> machines = new ArrayList<>(), players = new ArrayList<>();
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(far), x -> x.isAlive() && Siege.machine(x))) if (within(e.position(), close, far)) machines.add(e);
            for (ServerPlayer p : Game.targets(level, gs)) if (within(p.position(), close, far)) players.add(p);
            List<BlockPos> built = new ArrayList<>();
            for (long k : gs.placedBlocks) {
                BlockPos p = BlockPos.of(k);
                if (within(Vec3.atCenterOf(p), close, far) && breaks(level, gs, p) && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) built.add(p);
            }
            List<Integer> kinds = new ArrayList<>();
            if (!machines.isEmpty()) kinds.add(MACHINE);
            if (built.size() >= 6) kinds.add(BUILT);
            if (!players.isEmpty()) kinds.add(PLAYER);
            if (kinds.size() > 1) kinds.remove((Integer) last);
            if (kinds.isEmpty()) return false;
            last = kinds.get(random.nextInt(kinds.size()));
            aim = last == MACHINE ? machines.get(random.nextInt(machines.size())) : last == PLAYER ? players.get(random.nextInt(players.size())) : null;
            if (DebugBot.enabled()) Nightblock.LOG.info("STEVEDORE aims at kind {} of {}", last, kinds);
            spot = aim != null ? aim.position() : Vec3.atBottomCenterOf(built.get(random.nextInt(built.size())).above());
            return true;
        }

        private boolean within(Vec3 p, double close, double far) {
            double q = p.subtract(position()).multiply(1, 0, 1).lengthSqr();
            return q >= close * close && q <= far * far && Math.abs(p.y - getY()) < 20;
        }

        private void aim(ServerLevel level) {
            getNavigation().stop();
            Mob body = getFirstPassenger() instanceof Mob m ? m : null;
            if (body == null || !body.isAlive() || spot == null) {
                fumble(level, body);
                return;
            }
            turn(spot);
            left--;
            if (state() == LIFTING) {
                if (left <= 0) state(AIMING, (int) Math.max(10, NbConfig.settings.stevedoreAimTicks * (gone() == 0 ? 1 : 1.4)));
                return;
            }
            // The mark goes with whoever it is meant for at first, and then it stays.
            if (left > NbConfig.settings.stevedoreAimTicks / 2 && aim != null && aim.isAlive() && within(aim.position(), 4, reach() + 4)) spot = ground(level, aim.position());
            if (left % 2 == 0) mark(level, spot, left);
            if (left % 10 == 0) level.playSound(null, spot.x, spot.y, spot.z, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.HOSTILE, 1.4F, 0.6F);
            if (left > 0) return;
            Vec3 from = hand();
            body.stopRiding();
            body.moveTo(from.x, from.y, from.z, getYRot(), 0);
            double d = from.subtract(spot).multiply(1, 0, 1).length();
            int ticks = (int) (Mth.clamp(16 + d * 0.8, 22, 42) * (gone() == 0 ? 1 : 1.25));
            FLIGHTS.add(new Flight(body, from, spot, Mth.clamp(d * 0.28, 4, 9), ticks));
            spin(body, true);
            state(THROWN, FOLLOW);
            throwIn = Math.max(20, NbConfig.settings.stevedoreEvery);
            swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            level.playSound(null, getX(), getY() + 3, getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 2.4F, 0.4F);
            level.playSound(null, getX(), getY() + 3, getZ(), SoundEvents.RAVAGER_ATTACK, SoundSource.HOSTILE, 2.0F, 0.6F);
        }

        /** The floor under somebody who is off the ground. */
        private Vec3 ground(ServerLevel level, Vec3 p) {
            BlockPos.MutableBlockPos q = BlockPos.containing(p.x, p.y + 0.1, p.z).mutable();
            for (int i = 0; i < 5; i++) {
                if (!level.getBlockState(q.below()).getCollisionShape(level, q.below()).isEmpty()) return new Vec3(p.x, i == 0 ? p.y : q.getY(), p.z);
                q.move(0, -1, 0);
            }
            return p;
        }

        /** It was shot out of his hand. A Bomber goes off up there of its own accord (Specials.onDeath), next to his head. */
        private void fumble(ServerLevel level, @Nullable Mob body) {
            if (DebugBot.enabled()) Nightblock.LOG.info("STEVEDORE fumbles {} at {}", body, getHealth());
            boolean bomb = body != null && body.getPersistentData().getString(Specials.ABILITY).contains("bomber");
            LivingEntity by = body == null ? null : body.getKillCredit();
            ejectPassengers();
            state(REELING, bomb ? 50 : 26);
            throwIn = Math.max(20, NbConfig.settings.stevedoreEvery);
            level.playSound(null, getX(), getY() + 2, getZ(), SoundEvents.RAVAGER_STUNNED, SoundSource.HOSTILE, 2.0F, 0.6F);
            if (!bomb) return;
            invulnerableTime = 0;
            hurt(by instanceof ServerPlayer p ? level.damageSources().playerAttack(p) : level.damageSources().generic(), (float) (getMaxHealth() * NbConfig.settings.stevedoreBackfire));
        }

        // -------------------------------------------------------------- close to

        private void fists(ServerLevel level) {
            NbConfig.Settings s = NbConfig.settings;
            Vec3 c = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(1.6));
            double r = gone() == 3 ? 1.8 : 3.2, power = gone() == 0 ? 1 : gone() == 3 ? 0.5 : 0.7;
            level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.2F, 0.6F);
            BlockState under = level.getBlockState(BlockPos.containing(c.x, c.y - 0.3, c.z));
            if (!under.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), c.x, c.y + 0.2, c.z, 60, r * 0.4, 0.1, r * 0.4, 0.15);
            for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, new AABB(c, c).inflate(r, 2, r), x -> x.isAlive() && !x.isSpectator() && !x.isCreative())) {
                if (p.position().distanceTo(c) > r + 0.4) continue;
                p.hurt(blow(level, this), (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * power));
                Vec3 push = p.position().subtract(position()).multiply(1, 0, 1);
                push = push.lengthSqr() < 1.0E-3 ? new Vec3(1, 0, 0) : push.normalize();
                if (!Worn.steady(p)) p.push(push.x * 0.9 * power, 0.4, push.z * 0.9 * power);
                p.hurtMarked = true;
            }
            smashIn = Math.max(10, s.stevedoreSmashEvery);
            state(THROWN, 10);
        }

        // -------------------------------------------------------------- his arms

        /** Which arm that shot goes through (RIGHT, LEFT), or 0. */
        private int struck(ServerPlayer p) {
            Vec3 eye = p.getEyePosition(), dir = p.getLookAngle();
            double a = yBodyRot * Mth.DEG_TO_RAD;
            Vec3 right = new Vec3(-Math.cos(a), 0, -Math.sin(a));
            int best = 0;
            double near = 1.0E9;
            boolean up = state() == LIFTING || state() == AIMING || state() == SMASHING;
            for (int i = 0; i < 2; i++) {
                int bit = i == 0 ? RIGHT : LEFT;
                if ((gone() & bit) != 0) continue;
                boolean raised = up && (state() == SMASHING || (i == 1) == leftHanded());
                Vec3 mid = position().add(right.scale(i == 0 ? 1.05 : -1.05));
                AABB box = new AABB(mid.x - 0.45, raised ? getY() + 2.0 : getY() + 0.1, mid.z - 0.45, mid.x + 0.45, raised ? getY() + 4.7 : getY() + 3.1, mid.z + 0.45);
                Vec3 in = box.clip(eye, eye.add(dir.scale(80))).orElse(null);
                if (in == null || in.distanceToSqr(eye) >= near) continue;
                near = in.distanceToSqr(eye);
                best = bit;
            }
            return best;
        }

        @Override
        public boolean hurt(DamageSource src, float amount) {
            int bit = isAlive() && src.getEntity() instanceof ServerPlayer p && !src.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION) ? struck(p) : 0;
            float was = getHealth();
            boolean ok = super.hurt(src, amount);
            float took = was - getHealth();
            if (ok && bit != 0 && took > 0 && isAlive() && level() instanceof ServerLevel level) {
                int i = bit == RIGHT ? 0 : 1;
                arm[i] += took;
                if (arm[i] >= getMaxHealth() * NbConfig.settings.stevedoreArm) lose(level, bit);
            }
            return ok;
        }

        private void lose(ServerLevel level, int bit) {
            boolean threw = (bit == RIGHT) != leftHanded() && isVehicle();
            if (DebugBot.enabled()) Nightblock.LOG.info("STEVEDORE loses arm {} throwing {}", bit, threw);
            entityData.set(GONE, (byte) (gone() | bit));
            double a = yBodyRot * Mth.DEG_TO_RAD, side = bit == RIGHT ? 1.2 : -1.2;
            double x = getX() - Math.cos(a) * side, z = getZ() - Math.sin(a) * side;
            level.playSound(null, x, getY() + 2, z, SoundEvents.BONE_BLOCK_BREAK, SoundSource.HOSTILE, 2.0F, 0.45F);
            level.playSound(null, x, getY() + 2, z, SoundEvents.RAVAGER_HURT, SoundSource.HOSTILE, 2.0F, 0.5F);
            if (!"off".equalsIgnoreCase(NbConfig.settings.gore))
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()), x, getY() + 2.2, z, 40, 0.3, 0.5, 0.3, 0.12);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()), x, getY() + 1.6, z, 20, 0.3, 0.8, 0.3, 0.08);
            if (threw) ejectPassengers();                                          // alive still, and at his feet
            state(REELING, 34);
            throwIn = Math.max(throwIn, 40);
        }

        private void meet(ServerLevel level) {
            GameState gs = GameState.get(level);
            if (!getPersistentData().getBoolean(Game.WAVE) || !gs.met.add(NAME + " explained")) return;
            gs.setDirty();
            Notices.all(level, Notices.card(ModMobs.egg("stevedore"), ChatFormatting.GOLD, NAME, "He throws the others at you. Shoot them out of his hand!",
                    "The Stevedore throws zombies: at your machines, at what you have built and at you. A ring shows where the next one lands. "
                            + "Shoot it out of his hand and he staggers (a Bomber goes off in his face), or shoot his arms off. Close to, he uses his fists.").danger());
        }

        @Override
        public void die(DamageSource src) {
            if (level() instanceof ServerLevel level && !dead) {
                ejectPassengers();
                level.playSound(null, getX(), getY() + 3, getZ(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
            }
            super.die(src);
        }

        @Override
        protected void playStepSound(BlockPos pos, BlockState st) {
            playSound(SoundEvents.RAVAGER_STEP, 1.0F, 0.55F);
            playSound(SoundEvents.CHAIN_STEP, 0.8F, 0.6F + random.nextFloat() * 0.1F);
        }

        @Override
        protected SoundEvent getHurtSound(DamageSource src) {
            return SoundEvents.RAVAGER_HURT;
        }

        @Override
        protected SoundEvent getDeathSound() {
            return SoundEvents.RAVAGER_DEATH;
        }

        @Override
        public float getVoicePitch() {
            return 0.55F + random.nextFloat() * 0.08F;
        }

        @Override
        public boolean removeWhenFarAway(double d) {
            return false;
        }

        @Override
        public void addAdditionalSaveData(CompoundTag t) {
            super.addAdditionalSaveData(t);
            t.putInt("Load", load());
            t.putInt("Gone", gone());
            t.putInt("Doing", state());                                             // only to be read (/data get)
        }

        @Override
        public void readAdditionalSaveData(CompoundTag t) {
            super.readAdditionalSaveData(t);
            if (t.contains("Load")) entityData.set(LOAD, (byte) Mth.clamp(t.getInt("Load"), 0, BODIES));
            entityData.set(GONE, (byte) (t.getInt("Gone") & 3));
        }
    }
}
