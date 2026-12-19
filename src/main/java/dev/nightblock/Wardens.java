package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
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
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * The two defenders bought on the bench's Defences page (0.38.0; they were plain vanilla golems before).
 * <ul>
 * <li>Stonewarden: a hunched guardian of grave-stone and iron. It holds its spot, punches what comes close, slams the
 * ground to throw back a crowd, and calls the monsters around it onto itself so they leave the players alone.</li>
 * <li>Frostwarden: a hooded sentinel of ice with a frost crystal floating before it. It shoots frost bolts that slow
 * what they hit and now and then lets out a chill that slows everything close by.</li>
 * </ul>
 * Right-click one to have it follow you; right-click it again to have it hold the spot where it stands. Their kills pay
 * the team like any helper's (see Game.onWaveMobDeath). All the numbers are in settings.json.
 */
public final class Wardens {
    private Wardens() {}

    /** On a monster a Stonewarden called onto itself: the game time until which it stays on the Stonewarden. */
    static final String TAUNT = "nb_taunt";

    public static final RegistryObject<EntityType<Stonewarden>> STONEWARDEN = ModMobs.ENTITIES.register("stonewarden",
            () -> EntityType.Builder.<Stonewarden>of(Stonewarden::new, MobCategory.MISC).sized(1.3F, 2.3F).clientTrackingRange(10).build("nightblock:stonewarden"));
    public static final RegistryObject<EntityType<Frostwarden>> FROSTWARDEN = ModMobs.ENTITIES.register("frostwarden",
            () -> EntityType.Builder.<Frostwarden>of(Frostwarden::new, MobCategory.MISC).sized(0.8F, 2.1F).clientTrackingRange(10).build("nightblock:frostwarden"));

    static {
        ModMobs.egg("stonewarden", STONEWARDEN, 0x5E5A56, 0xF0A030);
        ModMobs.egg("frostwarden", FROSTWARDEN, 0xA8DCF0, 0x2A4C7A);
    }

    /** Loads the class, which registers the entities: called from ModMobs while the registers are being filled. */
    static void init() {}

    static void attributes(EntityAttributeCreationEvent e) {
        e.put(STONEWARDEN.get(), base(150.0, 0.25).add(Attributes.ARMOR, 10.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ATTACK_DAMAGE, 8.0).build());
        e.put(FROSTWARDEN.get(), base(60.0, 0.24).add(Attributes.KNOCKBACK_RESISTANCE, 0.6).build());
    }

    private static AttributeSupplier.Builder base(double health, double speed) {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.MOVEMENT_SPEED, speed).add(Attributes.FOLLOW_RANGE, 24.0);
    }

    static boolean isMonster(LivingEntity e) {
        return e.isAlive() && e.getPersistentData().getBoolean(Game.WAVE);
    }

    /** True while a monster is on a Stonewarden that called it, so the game does not send it back after a player. */
    static boolean taunted(Mob m, @Nullable LivingEntity target) {
        if (!(target instanceof Stonewarden w) || !w.isAlive()) return false;
        if (m.level().getGameTime() > m.getPersistentData().getLong(TAUNT)) return false;
        double r = NbConfig.settings.stonewardenTauntRadius + 4.0;
        return m.distanceToSqr(w) < r * r;
    }

    static int nights(Level level) {
        return level instanceof ServerLevel sl ? GameState.get(sl.getServer()).round : 0;
    }

    static double scaled(double base, double perNight, double max, int nights) {
        double d = base + perNight * Math.max(0, nights);
        return max > 0 ? Math.min(d, Math.max(base, max)) : d;
    }

    static void hitWithoutShove(LivingEntity t, DamageSource src, float amount) {
        Vec3 motion = t.getDeltaMovement();
        t.invulnerableTime = 0;
        t.hurt(src, amount);
        t.setDeltaMovement(motion);
    }

    /** What the two have in common: a spot to keep, a player to follow, no harm from the team, slow healing. */
    public abstract static class Warden extends AbstractGolem {
        /** Its own sound names, so a player can give this creature alone their own sounds (see Voices). */
        @Override
        public void playSound(net.minecraft.sounds.SoundEvent s, float volume, float pitch) {
            super.playSound(Voices.voice(this, s), volume, pitch);
        }

        @Nullable
        private BlockPos post;
        @Nullable
        private UUID following;

        protected Warden(EntityType<? extends AbstractGolem> type, Level level) {
            super(type, level);
            setPersistenceRequired();
            if (!level.isClientSide) {
                var h = getAttribute(Attributes.MAX_HEALTH);
                if (h != null) h.setBaseValue(Math.max(1.0, configHealth()));
                setHealth(getMaxHealth());
            }
        }

        protected abstract double configHealth();

        /** Bought from the bench: it starts out following whoever paid for it. */
        public void setUp(ServerPlayer buyer) {
            post = buyer.blockPosition();
            following = buyer.getUUID();
            buyer.displayClientMessage(Component.literal("Right-click your " + getName().getString()
                    + " to have it hold a spot; right-click it again and it follows you.").withStyle(ChatFormatting.AQUA), false);
        }

        /** Who bought it (0.45.0: so it can bolt to them when the Coil feeds). */
        @Nullable
        public UUID ownerId() {
            return following;
        }

        @Nullable
        protected Player leader() {
            if (following == null) return null;
            Player p = level().getPlayerByUUID(following);
            return p != null && p.isAlive() && !p.isSpectator() ? p : null;
        }

        /** Where it should be: next to the player it follows, else its post. */
        protected Vec3 anchor() {
            Player p = leader();
            if (p != null) return p.position();
            if (post == null) post = blockPosition();
            return Vec3.atBottomCenterOf(post);
        }

        @Override
        protected void registerGoals() {
            this.goalSelector.addGoal(5, new KeepPost(this));
            this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
            this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        }

        @Override
        protected InteractionResult mobInteract(Player player, InteractionHand hand) {
            if (hand != InteractionHand.MAIN_HAND || !player.getItemInHand(hand).isEmpty()) return InteractionResult.PASS;
            if (!level().isClientSide) {
                String name = getCustomName() != null ? getCustomName().getString() : getName().getString();
                if (player.getUUID().equals(following)) {
                    following = null;
                    post = blockPosition();
                    player.displayClientMessage(Component.literal(name + " holds this spot.").withStyle(ChatFormatting.AQUA), true);
                } else {
                    following = player.getUUID();
                    player.displayClientMessage(Component.literal(name + " follows you. Right-click again to have it hold a spot.")
                            .withStyle(ChatFormatting.AQUA), true);
                }
                getNavigation().stop();
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.ARMOR_EQUIP_IRON, SoundSource.NEUTRAL, 0.8F, 0.8F);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        @Override
        public void aiStep() {
            super.aiStep();
            if (level().isClientSide || tickCount % 20 != 0) return;
            LivingEntity t = getTarget();
            if ((t == null || !t.isAlive()) && getHealth() < getMaxHealth() && NbConfig.settings.wardenRegenPerSecond > 0)
                heal((float) NbConfig.settings.wardenRegenPerSecond);
            // Left far behind by the player it follows (another island, a fall): it catches up.
            Player p = leader();
            if (p != null && p.onGround() && distanceToSqr(p) > 28 * 28) {
                teleportTo(p.getX(), p.getY(), p.getZ());
                getNavigation().stop();
            }
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            Entity by = source.getEntity();
            // Teammates and the other defenders cannot hurt it by accident.
            if (by instanceof Player || by instanceof Warden || by instanceof ModMobs.Sentry) return false;
            // Stone and ice do not choke in a wall (it can be bought in a tight spot); it walks out instead.
            if (source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)) return false;
            return super.hurt(source, amount);
        }

        @Override
        public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
            return false;
        }

        @Override
        public boolean removeWhenFarAway(double distance) {
            return false;
        }

        @Override
        public void addAdditionalSaveData(CompoundTag tag) {
            super.addAdditionalSaveData(tag);
            if (post != null) tag.put("NbPost", NbtUtils.writeBlockPos(post));
            if (following != null) tag.putUUID("NbFollow", following);
        }

        @Override
        public void readAdditionalSaveData(CompoundTag tag) {
            super.readAdditionalSaveData(tag);
            post = tag.contains("NbPost") ? NbtUtils.readBlockPos(tag.getCompound("NbPost")) : null;
            following = tag.hasUUID("NbFollow") ? tag.getUUID("NbFollow") : null;
        }
    }

    /** Out of a fight it walks back to its spot (or after its player). */
    private static final class KeepPost extends Goal {
        private final Warden w;
        private int repath;

        KeepPost(Warden w) {
            this.w = w;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private double slack() {
            return w.leader() != null ? 3.5 : 1.5;
        }

        @Override
        public boolean canUse() {
            LivingEntity t = w.getTarget();
            if (t != null && t.isAlive() && w instanceof Stonewarden) return false;
            return w.position().distanceToSqr(w.anchor()) > slack() * slack();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse() && w.position().distanceToSqr(w.anchor()) > 1.0;
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void stop() {
            w.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (--repath > 0) return;
            repath = 10;
            Vec3 a = w.anchor();
            w.getNavigation().moveTo(a.x, a.y, a.z, w.leader() != null ? 1.15 : 1.0);
        }
    }

    // ------------------------------------------------------------------ Stonewarden

    public static class Stonewarden extends Warden {
        /** Client: ticks left of the punch and of the slam, for the arms. */
        private int punchAnim;
        private int slamAnim;
        /** Server: wind-up before the slam lands, and the wait until the next one. */
        private int slamWindup;
        private int slamCooldown = 40;

        public Stonewarden(EntityType<? extends AbstractGolem> type, Level level) {
            super(type, level);
            if (!level.isClientSide) {
                var a = getAttribute(Attributes.ARMOR);
                if (a != null) a.setBaseValue(NbConfig.settings.stonewardenArmor);
            }
        }

        @Override
        protected double configHealth() {
            return NbConfig.settings.stonewardenHealth;
        }

        @Override
        protected void registerGoals() {
            super.registerGoals();
            this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
            this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Mob.class, 5, false, false,
                    m -> isMonster(m) && m.position().distanceToSqr(anchor()) < guard() * guard()));
        }

        private static double guard() {
            return Math.max(2.0, NbConfig.settings.stonewardenGuardRadius);
        }

        @Override
        protected void customServerAiStep() {
            super.customServerAiStep();
            NbConfig.Settings s = NbConfig.settings;
            LivingEntity t = getTarget();
            // It does not chase a monster far from what it guards.
            double leash = guard() + 4.0;
            if (t != null && (!t.isAlive() || t.position().distanceToSqr(anchor()) > leash * leash)) {
                setTarget(null);
                t = null;
            }
            if (slamCooldown > 0) slamCooldown--;
            if (slamWindup > 0) {
                getNavigation().stop();
                if (--slamWindup == 0) slam();
                return;
            }
            if (tickCount % 40 == 0) taunt();
            if (slamCooldown <= 0 && s.stonewardenSlamTicks > 0 && t != null && distanceToSqr(t) < s.stonewardenSlamRadius * s.stonewardenSlamRadius) {
                slamWindup = 10;
                slamCooldown = Math.max(20, s.stonewardenSlamTicks);
                level().broadcastEntityEvent(this, (byte) 61);
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.NEUTRAL, 1.0F, 0.6F);
            }
        }

        /** Monsters near it turn on it for a while: it keeps them off the players. */
        private void taunt() {
            double r = NbConfig.settings.stonewardenTauntRadius;
            if (r <= 0) return;
            long until = level().getGameTime() + 100;
            for (Mob m : level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(r), Wardens::isMonster)) {
                if (m.distanceToSqr(this) > r * r) continue;
                m.setTarget(this);
                m.getPersistentData().putLong(TAUNT, until);
            }
        }

        private void slam() {
            if (!(level() instanceof ServerLevel level)) return;
            NbConfig.Settings s = NbConfig.settings;
            double r = s.stonewardenSlamRadius;
            float dmg = (float) scaled(s.stonewardenSlamDamage, s.stonewardenDamagePerNight * 0.5, s.stonewardenDamageMax * 0.6, nights(level));
            DamageSource src = level.damageSources().mobAttack(this);
            List<Mob> near = level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(r, 1.5, r), Wardens::isMonster);
            for (Mob m : near) {
                double dx = m.getX() - getX(), dz = m.getZ() - getZ();
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > r) continue;
                m.invulnerableTime = 0;
                m.hurt(src, dmg);
                if (d < 1.0E-3) dx = 1.0;
                m.knockback(1.2, -dx, -dz);
                m.setDeltaMovement(m.getDeltaMovement().add(0, 0.35, 0));
                m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
            }
            BlockState stone = Blocks.COBBLESTONE.defaultBlockState();
            for (int i = 0; i < 36; i++) {
                double a = i * Math.PI * 2 / 36;
                for (double rr = 1.0; rr <= r; rr += 1.0) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, stone), getX() + Math.cos(a) * rr, getY() + 0.1, getZ() + Math.sin(a) * rr,
                            1, 0.05, 0.1, 0.05, 0.1);
                }
            }
            level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.2, getZ(), 1, 0, 0, 0, 0);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.NEUTRAL, 0.6F, 1.4F);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.5F, 0.5F);
        }

        @Override
        public boolean doHurtTarget(Entity target) {
            if (slamWindup > 0 || !(target instanceof LivingEntity t)) return false;
            NbConfig.Settings s = NbConfig.settings;
            float dmg = (float) scaled(s.stonewardenDamage, s.stonewardenDamagePerNight, s.stonewardenDamageMax, nights(level()));
            level().broadcastEntityEvent(this, (byte) 4);
            boolean hit = t.hurt(level().damageSources().mobAttack(this), dmg);
            if (hit) {
                t.knockback(0.8, getX() - t.getX(), getZ() - t.getZ());
                t.setDeltaMovement(t.getDeltaMovement().add(0, 0.2, 0));
                if (t instanceof Mob m && isMonster(m)) {
                    m.setTarget(this);
                    m.getPersistentData().putLong(TAUNT, level().getGameTime() + 100);
                }
            }
            playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.0F, 0.7F);
            return hit;
        }

        @Override
        public void handleEntityEvent(byte id) {
            if (id == 4) punchAnim = 10;
            else if (id == 61) slamAnim = 20;
            else super.handleEntityEvent(id);
        }

        @Override
        public void aiStep() {
            super.aiStep();
            if (punchAnim > 0) punchAnim--;
            if (slamAnim > 0) slamAnim--;
        }

        public float punch(float partial) {
            return punchAnim <= 0 ? 0 : (punchAnim - partial) / 10.0F;
        }

        public float slamTicks(float partial) {
            return slamAnim <= 0 ? 0 : 20 - (slamAnim - partial);
        }

        @Override
        public boolean isPushable() {
            return false;
        }

        @Override
        protected SoundEvent getHurtSound(DamageSource source) {
            return SoundEvents.DEEPSLATE_BREAK;
        }

        @Override
        protected SoundEvent getDeathSound() {
            return SoundEvents.IRON_GOLEM_DEATH;
        }

        @Override
        protected void playStepSound(BlockPos pos, BlockState state) {
            playSound(SoundEvents.IRON_GOLEM_STEP, 0.8F, 0.7F);
        }

        @Override
        public float getVoicePitch() {
            return 0.7F;
        }
    }

    // ------------------------------------------------------------------ Frostwarden

    public static class Frostwarden extends Warden {
        private int boltCooldown;
        private int pulseCooldown = 40;
        /** Client: ticks left of the casting pose. */
        private int castAnim;

        public Frostwarden(EntityType<? extends AbstractGolem> type, Level level) {
            super(type, level);
        }

        @Override
        protected double configHealth() {
            return NbConfig.settings.frostwardenHealth;
        }

        @Override
        protected void registerGoals() {
            super.registerGoals();
            this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Mob.class, 5, true, false,
                    m -> isMonster(m) && m.distanceToSqr(this) < range() * range()));
        }

        private static double range() {
            return Math.max(2.0, NbConfig.settings.frostwardenRange);
        }

        @Override
        protected void customServerAiStep() {
            super.customServerAiStep();
            if (!(level() instanceof ServerLevel level)) return;
            NbConfig.Settings s = NbConfig.settings;
            if (boltCooldown > 0) boltCooldown--;
            if (pulseCooldown > 0) pulseCooldown--;
            if (pulseCooldown <= 0 && s.frostwardenPulseTicks > 0) {
                double r = s.frostwardenPulseRadius;
                List<Mob> near = level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(r, 2, r), m -> isMonster(m) && m.distanceToSqr(this) < r * r);
                if (!near.isEmpty()) {
                    pulseCooldown = Math.max(20, s.frostwardenPulseTicks);
                    pulse(level, near, r);
                }
            }
            LivingEntity t = getTarget();
            if (t == null || !t.isAlive()) return;
            if (distanceToSqr(t) > range() * range()) {
                setTarget(null);
                return;
            }
            if (!hasLineOfSight(t)) return;
            getLookControl().setLookAt(t, 30.0F, 30.0F);
            if (boltCooldown > 0) return;
            boltCooldown = Math.max(5, s.frostwardenBoltTicks);
            bolt(level, t);
        }

        private void chill(LivingEntity m, int seconds, int level) {
            if (seconds <= 0 || level <= 0) return;
            m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, seconds * 20, Mth.clamp(level - 1, 0, 6)));
            m.setTicksFrozen(Math.max(m.getTicksFrozen(), Math.min(130, seconds * 20)));   // the frosty shiver, never the freezing damage
        }

        private void bolt(ServerLevel level, LivingEntity t) {
            NbConfig.Settings s = NbConfig.settings;
            level.broadcastEntityEvent(this, (byte) 62);
            float dmg = (float) scaled(s.frostwardenBoltDamage, s.frostwardenBoltDamagePerNight, s.frostwardenBoltDamageMax, nights(level));
            hitWithoutShove(t, level.damageSources().mobAttack(this), dmg);
            chill(t, s.frostwardenSlowSeconds, s.frostwardenSlowLevel);
            float yaw = yBodyRot * Mth.DEG_TO_RAD;
            Vec3 from = position().add(-Mth.sin(yaw) * 0.7, 1.2, Mth.cos(yaw) * 0.7);
            Vec3 to = t.position().add(0, t.getBbHeight() * 0.6, 0);
            Vec3 step = to.subtract(from);
            int n = Math.max(3, (int) (step.length() * 2.5));
            for (int i = 1; i <= n; i++) {
                Vec3 p = from.add(step.scale(i / (double) n));
                level.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0);
            }
            level.sendParticles(ParticleTypes.ITEM_SNOWBALL, to.x, to.y, to.z, 8, 0.2, 0.3, 0.2, 0.05);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.2F, 1.6F);
            level.playSound(null, t.getX(), t.getY(), t.getZ(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.NEUTRAL, 0.6F, 1.3F);
        }

        private void pulse(ServerLevel level, List<Mob> near, double r) {
            NbConfig.Settings s = NbConfig.settings;
            level.broadcastEntityEvent(this, (byte) 62);
            DamageSource src = level.damageSources().mobAttack(this);
            for (Mob m : near) {
                hitWithoutShove(m, src, (float) s.frostwardenPulseDamage);
                chill(m, s.frostwardenSlowSeconds + 1, s.frostwardenSlowLevel + 1);
            }
            for (int i = 0; i < 48; i++) {
                double a = i * Math.PI * 2 / 48;
                level.sendParticles(ParticleTypes.SNOWFLAKE, getX() + Math.cos(a) * r, getY() + 0.3, getZ() + Math.sin(a) * r, 2, 0.1, 0.2, 0.1, 0.01);
                level.sendParticles(ParticleTypes.SNOWFLAKE, getX() + Math.cos(a) * r * 0.5, getY() + 0.6, getZ() + Math.sin(a) * r * 0.5, 1, 0.1, 0.2, 0.1, 0.01);
            }
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.NEUTRAL, 0.9F, 0.6F);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.POWDER_SNOW_BREAK, SoundSource.NEUTRAL, 1.2F, 0.7F);
        }

        @Override
        public void handleEntityEvent(byte id) {
            if (id == 62) castAnim = 12;
            else super.handleEntityEvent(id);
        }

        @Override
        public void aiStep() {
            super.aiStep();
            if (castAnim > 0) castAnim--;
            if (level().isClientSide && tickCount % 6 == 0) {
                // A little frost drifts off it.
                level().addParticle(ParticleTypes.SNOWFLAKE, getRandomX(0.6), getY() + 0.2 + random.nextDouble() * 1.6, getRandomZ(0.6), 0, -0.02, 0);
            }
        }

        public float cast(float partial) {
            return castAnim <= 0 ? 0 : (castAnim - partial) / 12.0F;
        }

        @Override
        public boolean canFreeze() {
            return false;
        }

        @Override
        protected SoundEvent getHurtSound(DamageSource source) {
            return SoundEvents.AMETHYST_BLOCK_HIT;
        }

        @Override
        protected SoundEvent getDeathSound() {
            return SoundEvents.GLASS_BREAK;
        }

        @Override
        protected void playStepSound(BlockPos pos, BlockState state) {
            playSound(SoundEvents.POWDER_SNOW_STEP, 0.4F, 1.2F);
        }
    }
}
