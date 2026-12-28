package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * The Midwife (0.170.0): a boss of the boss nights. Tall, veiled, in a long dark dress and a stained apron. She will not
 * fight: she keeps her distance from whoever comes for her, choosing the way out that leaves her furthest from everyone,
 * and only strikes when she is cornered. Every so often she sets down a sack (midwifeSackEvery), at most midwifeSacks at
 * once. A sack swells, and unless somebody bursts it first it births midwifeBrood crawlers (midwifeSackTicks): zombies
 * without legs, dragging themselves at the players (with gore off, slow zombies). So the players choose, again and
 * again: chase her down, or clear the sacks. When she dies the sacks she left wither.
 */
final class Midwife {
    private Midwife() {}

    static final String NAME = "Midwife";

    static final RegistryObject<EntityType<Boss>> TYPE = ModMobs.ENTITIES.register("midwife",
            () -> EntityType.Builder.<Boss>of(Boss::new, MobCategory.MONSTER).sized(0.7F, 2.4F).clientTrackingRange(10)
                    .build("nightblock:midwife"));
    static final RegistryObject<EntityType<Sack>> SACK = ModMobs.ENTITIES.register("midwife_sack",
            () -> EntityType.Builder.<Sack>of(Sack::new, MobCategory.MONSTER).sized(0.8F, 0.9F).clientTrackingRange(8)
                    .build("nightblock:midwife_sack"));
    /** Only a picture: what a sack looks like (MidwifeClient draws it with this item's model). */
    static final RegistryObject<Item> SACK_LOOK = ModContent.ITEMS.register("midwife_sack", () -> new Item(new Item.Properties()));

    static final String OWNER = "NbMidwife";
    private static final DustParticleOptions PALE = new DustParticleOptions(new Vector3f(0.82F, 0.74F, 0.70F), 1.2F);
    private static final DustParticleOptions DARK = new DustParticleOptions(new Vector3f(0.35F, 0.18F, 0.16F), 1.0F);

    static void init() {
        ModMobs.egg("midwife", TYPE, 0x2A2626, 0xD8CFC4);
    }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 90.0).add(Attributes.ATTACK_DAMAGE, 6.0).add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6).add(Attributes.FOLLOW_RANGE, 64.0);
    }

    static AttributeSupplier.Builder sackAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 10.0).add(Attributes.MOVEMENT_SPEED, 0.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    // ------------------------------------------------------------------ herself

    static final class Boss extends Monster {
        private int sackIn = 80, strikeIn, think, humIn = 60;

        Boss(EntityType<? extends Boss> type, Level level) {
            super(type, level);
            setMaxUpStep(1.1F);
            xpReward = 20;
        }

        @Override
        protected void registerGoals() {
            goalSelector.addGoal(0, new FloatGoal(this));
            goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 24.0F));
            goalSelector.addGoal(8, new RandomLookAroundGoal(this));
            targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, false));
        }

        @Override
        protected void customServerAiStep() {
            super.customServerAiStep();
            if (!(level() instanceof ServerLevel level) || !isAlive()) return;
            NbConfig.Settings s = NbConfig.settings;
            if (tickCount == 5) meet(level);
            LivingEntity t = getTarget();
            if (t != null && (!t.isAlive() || t.isSpectator())) t = null;
            double d = t == null ? 99 : distanceTo(t);
            if (strikeIn > 0) strikeIn--;
            if (t != null) {
                getLookControl().setLookAt(t, 30, 30);
                // Cornered: she strikes.
                if (d < 2.4 && strikeIn <= 0 && hasLineOfSight(t)) {
                    swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    doHurtTarget(t);
                    strikeIn = 30;
                }
            }
            if (--think <= 0) {
                think = 10;
                if (t != null && nearest(level) < s.midwifeFlee) flee(level);
                else if (t != null && d > s.midwifeKeep) getNavigation().moveTo(t, 1.0);
                else if (t != null && d < s.midwifeKeep - 4) getNavigation().stop();
            }
            if (--sackIn <= 0) {
                sackIn = Math.max(20, s.midwifeSackEvery);
                lay(level);
            }
            if (--humIn <= 0) {
                humIn = 90 + random.nextInt(90);
                level.playSound(null, getX(), getY() + 2, getZ(), SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, SoundSource.HOSTILE, 1.4F, 0.45F + random.nextFloat() * 0.1F);
            }
        }

        /** How near the nearest player is. */
        private double nearest(ServerLevel level) {
            double best = 99;
            for (ServerPlayer p : level.players()) if (p.isAlive() && !p.isSpectator() && !p.isCreative()) best = Math.min(best, distanceTo(p));
            return best;
        }

        /** The way out that leaves her furthest from everyone, where there is ground to stand on and a way to get there. */
        private void flee(ServerLevel level) {
            Vec3 best = null;
            double score = -1;
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6 + random.nextDouble() * 0.3;
                Vec3 to = position().add(Math.cos(a) * 8, 0, Math.sin(a) * 8);
                BlockPos at = ground(level, BlockPos.containing(to.x, getY() + 2, to.z));
                if (at == null) continue;
                Vec3 c = Vec3.atBottomCenterOf(at);
                double worst = 99;
                for (ServerPlayer p : level.players()) if (p.isAlive() && !p.isSpectator() && !p.isCreative()) worst = Math.min(worst, p.position().distanceTo(c));
                if (worst <= score) continue;
                Path path = getNavigation().createPath(at, 1);
                if (path == null || !path.canReach()) continue;
                score = worst;
                best = c;
            }
            if (best != null) getNavigation().moveTo(best.x, best.y, best.z, 1.3);
        }

        /** A sack at her feet, if she has fewer than she may. */
        private void lay(ServerLevel level) {
            NbConfig.Settings s = NbConfig.settings;
            int mine = level.getEntitiesOfClass(Sack.class, getBoundingBox().inflate(64), k -> getUUID().equals(k.mother)).size();
            if (mine >= s.midwifeSacks) return;
            BlockPos at = ground(level, blockPosition().above());
            if (at == null) return;
            Sack k = SACK.get().create(level);
            if (k == null) return;
            k.moveTo(getX(), at.getY(), getZ(), random.nextFloat() * 360, 0);
            k.mother = getUUID();
            k.setPersistenceRequired();
            CompoundTag d = k.getPersistentData();
            d.putBoolean(Game.WAVE, true);
            d.putInt(Game.EMERALDS, 1);
            k.addTag(Game.WAVE_TAG);
            AttributeInstance hp = k.getAttribute(Attributes.MAX_HEALTH);
            if (hp != null) hp.setBaseValue(Math.max(4, s.midwifeSackHealth * (1 + s.healthPerRound * GameState.get(level).round)));
            k.setHealth(k.getMaxHealth());
            level.addFreshEntity(k);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.HONEY_BLOCK_PLACE, SoundSource.HOSTILE, 1.5F, 0.5F);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 1.2F, 0.5F);
            level.sendParticles(PALE, getX(), getY() + 0.6, getZ(), 12, 0.3, 0.3, 0.3, 0);
        }

        private void meet(ServerLevel level) {
            GameState gs = GameState.get(level);
            if (!getPersistentData().getBoolean(Game.WAVE) || !gs.met.add(NAME + " explained")) return;
            gs.setDirty();
            Notices.all(level, Notices.card(ModMobs.egg("midwife"), ChatFormatting.GOLD, NAME, "She runs, and leaves sacks. Burst them, or catch her.",
                    "The Midwife will not fight: she keeps away from you, and every few seconds she leaves a sack. A sack hatches crawlers unless "
                            + "you burst it first. Chase her down, or clear the sacks, and when she dies the sacks she left wither.").danger());
        }

        @Override
        public void die(DamageSource src) {
            super.die(src);
            if (level() instanceof ServerLevel level) {
                for (Sack k : level.getEntitiesOfClass(Sack.class, getBoundingBox().inflate(96), k -> getUUID().equals(k.mother))) k.wither(level);
            }
        }

        @Override
        protected SoundEvent getAmbientSound() {
            return null;
        }

        @Override
        protected SoundEvent getHurtSound(DamageSource src) {
            return SoundEvents.WITCH_HURT;
        }

        @Override
        protected SoundEvent getDeathSound() {
            return SoundEvents.WITCH_DEATH;
        }

        @Override
        public float getVoicePitch() {
            return 0.6F + random.nextFloat() * 0.1F;
        }

        @Override
        public boolean removeWhenFarAway(double d) {
            return false;
        }
    }

    /** Solid ground at or below this spot (within 4), with room to stand on it: the block above it; null: none. */
    @Nullable
    static BlockPos ground(ServerLevel level, BlockPos from) {
        BlockPos.MutableBlockPos m = from.mutable();
        for (int k = 0; k < 6; k++, m.move(0, -1, 0)) {
            if (!level.isLoaded(m)) return null;
            if (!level.getBlockState(m).getCollisionShape(level, m).isEmpty()) {
                BlockPos up = m.above();
                return level.getBlockState(up).getCollisionShape(level, up).isEmpty() && level.getBlockState(up.above()).getCollisionShape(level, up.above()).isEmpty()
                        ? up.immutable() : null;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ her sacks

    static final class Sack extends Mob {
        /** How far along, 0 to 1, for the picture. */
        private static final EntityDataAccessor<Float> AGE = SynchedEntityData.defineId(Sack.class, EntityDataSerializers.FLOAT);
        @Nullable
        UUID mother;
        private int age;

        Sack(EntityType<? extends Sack> type, Level level) {
            super(type, level);
            setNoAi(true);
        }

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(AGE, 0F);
        }

        float age() {
            return entityData.get(AGE);
        }

        @Override
        public void tick() {
            super.tick();
            if (!(level() instanceof ServerLevel level) || !isAlive()) return;
            NbConfig.Settings s = NbConfig.settings;
            int need = Math.max(40, s.midwifeSackTicks);
            age++;
            entityData.set(AGE, Math.min(1F, age / (float) need));
            if (age % 20 == 0) {
                Entity m = mother == null ? null : level.getEntity(mother);
                if (!(m instanceof Boss b) || !b.isAlive()) {
                    wither(level);
                    return;
                }
                float p = age / (float) need;
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.SLIME_SQUISH_SMALL, SoundSource.HOSTILE, 0.6F + p, 0.5F + p * 0.4F);
            }
            if (age >= need) hatch(level);
        }

        /** Nobody burst it in time: the crawlers come out. */
        private void hatch(ServerLevel level) {
            NbConfig.Settings s = NbConfig.settings;
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.TURTLE_EGG_HATCH, SoundSource.HOSTILE, 2.0F, 0.5F);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.SLIME_BLOCK_BREAK, SoundSource.HOSTILE, 1.6F, 0.6F);
            level.sendParticles(PALE, getX(), getY() + 0.5, getZ(), 30, 0.4, 0.4, 0.4, 0);
            level.sendParticles(DARK, getX(), getY() + 0.3, getZ(), 15, 0.4, 0.2, 0.4, 0);
            double nightHealth = 1 + s.healthPerRound * GameState.get(level).round, turn = random.nextDouble() * Math.PI * 2;
            Player near = level.getNearestPlayer(this, 48);
            boolean gore = !"off".equalsIgnoreCase(s.gore);
            for (int i = 0; i < Math.max(0, s.midwifeBrood); i++) {
                Zombie z = EntityType.ZOMBIE.create(level);
                if (z == null) break;
                double a = turn + i * Math.PI * 2 / Math.max(1, s.midwifeBrood);
                z.moveTo(getX() + Math.cos(a) * 0.4, getY() + 0.2, getZ() + Math.sin(a) * 0.4, (float) Math.toDegrees(a) - 90, 0);
                AttributeInstance hp = z.getAttribute(Attributes.MAX_HEALTH), hit = z.getAttribute(Attributes.ATTACK_DAMAGE), far = z.getAttribute(Attributes.FOLLOW_RANGE);
                if (hp != null) hp.setBaseValue(Math.max(2.0, hp.getBaseValue() * s.midwifeCrawlerHealth * nightHealth));
                if (hit != null) hit.setBaseValue(hit.getBaseValue() * Game.nightDamage(level));
                if (far != null) far.setBaseValue(64.0);
                z.setHealth(z.getMaxHealth());
                z.setPersistenceRequired();
                z.setCanPickUpLoot(false);
                CompoundTag d = z.getPersistentData();
                d.putBoolean(Game.WAVE, true);
                d.putInt(Game.EMERALDS, 1);
                z.addTag(Game.WAVE_TAG);
                z.setCustomName(Component.literal("Crawler").withStyle(ChatFormatting.GRAY));
                z.setDeltaMovement(Math.cos(a) * 0.12, 0.2, Math.sin(a) * 0.12);
                level.addFreshEntity(z);
                if (gore) Limbs.sever(z, Limbs.LEGS, Vec3.ZERO, null);
                AttributeInstance speed = z.getAttribute(Attributes.MOVEMENT_SPEED);
                if (speed != null) speed.setBaseValue(speed.getBaseValue() * (1 - Math.max(0, Math.min(0.9, s.limbCrawlSlow))));
                if (gore) z.refreshDimensions();
                if (near != null) z.setTarget(near);
            }
            discard();
        }

        /** Its mother is gone: it shrivels, and nothing comes out. */
        void wither(ServerLevel level) {
            level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.4, getZ(), 15, 0.3, 0.3, 0.3, 0.02);
            level.sendParticles(DARK, getX(), getY() + 0.4, getZ(), 10, 0.3, 0.2, 0.3, 0);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.SLIME_DEATH_SMALL, SoundSource.HOSTILE, 1.0F, 0.5F);
            discard();
        }

        @Override
        public void die(DamageSource src) {
            if (level() instanceof ServerLevel level) {
                level.sendParticles(PALE, getX(), getY() + 0.4, getZ(), 20, 0.3, 0.3, 0.3, 0);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.SLIME_BLOCK_BREAK, SoundSource.HOSTILE, 1.4F, 0.8F);
            }
            super.die(src);
        }

        @Override
        protected SoundEvent getHurtSound(DamageSource src) {
            return SoundEvents.SLIME_SQUISH;
        }

        @Override
        protected SoundEvent getDeathSound() {
            return SoundEvents.SLIME_DEATH;
        }

        @Override
        public boolean isPushable() {
            return false;
        }

        @Override
        public boolean removeWhenFarAway(double d) {
            return false;
        }

        @Override
        public void addAdditionalSaveData(CompoundTag t) {
            super.addAdditionalSaveData(t);
            if (mother != null) t.putUUID(OWNER, mother);
            t.putInt("SackAge", age);
        }

        @Override
        public void readAdditionalSaveData(CompoundTag t) {
            super.readAdditionalSaveData(t);
            if (t.hasUUID(OWNER)) mother = t.getUUID(OWNER);
            age = t.getInt("SackAge");
        }
    }
}
