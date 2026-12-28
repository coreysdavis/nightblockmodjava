package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The Crucified (0.174.0). At night, while somebody is on the land over the Crypt, one of the bodies on the crosses pulls
 * itself loose and comes down (the prop "crucified" becomes "empty_cross" with this in front of it, looking just the
 * same). Which one it will be, nothing shows. It walks with its arms still spread. Whoever it closes them on it carries
 * back to its cross, to hang there in its place; hurt enough, it lets go. It takes the place of one of the night's
 * monsters, one is about at a time, and a cross that was broken by day lets nobody down.
 */
final class Crucified {
    private Crucified() {}

    static final String NAME = "The Crucified", ID = "nightblock:crucified_walker";

    static final RegistryObject<EntityType<Walker>> TYPE = ModMobs.ENTITIES.register("crucified_walker",
            () -> EntityType.Builder.<Walker>of(Walker::new, MobCategory.MONSTER).sized(0.8F, 2.6F).clientTrackingRange(10).build(ID));

    /** How long it takes to pull itself off the cross. */
    static final int LOOSE = 56;
    static final int HANGING = 0, WALKING = 1, REACHING = 2, HOLDING = 3, REELING = 4;

    private static long next;

    static void init() {
        ModMobs.egg("crucified_walker", TYPE, 0x5F7055, 0x3A2A1C);
    }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 45.0).add(Attributes.ATTACK_DAMAGE, 6.0).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.FOLLOW_RANGE, 64.0);
    }

    static void reset() {
        next = 0;
    }

    /** Now and then at night, with somebody up there: one comes down. */
    static void tick(ServerLevel level, GameState gs) {
        long now = level.getGameTime();
        if (now % 100 != 0 || !gs.grid || !gs.roundActive || gs.toSpawn <= 0 || NbConfig.settings.crucifiedEvery <= 0) return;
        if (next == 0 || next - now > NbConfig.settings.crucifiedEvery * 2L) next = now + 200;
        if (now < next) return;
        List<ServerPlayer> up = new ArrayList<>();
        List<ServerPlayer> targets = Game.targets(level, gs);
        for (ServerPlayer p : targets) if (Dungeon.onTop(gs, p)) up.add(p);
        if (up.isEmpty()) return;
        for (var m : Game.waveMobs(level)) if (m instanceof Walker) return;
        if (wake(level, gs, targets, up.get(level.random.nextInt(up.size())))) {
            gs.toSpawn--;
            gs.setDirty();
            next = now + NbConfig.settings.crucifiedEvery;
        }
    }

    /** One of the crosses round that player, none nearer to anybody than monsters may come in. */
    static boolean wake(ServerLevel level, GameState gs, List<ServerPlayer> targets, ServerPlayer near) {
        int r = Math.max(8, NbConfig.settings.crucifiedRange), min = NbConfig.settings.minSpawnDistance;
        List<BlockPos> crosses = new ArrayList<>();
        BlockPos o = near.blockPosition();
        for (BlockPos q : BlockPos.betweenClosed(o.offset(-r, -10, -r), o.offset(r, 10, r))) {
            BlockState st = level.getBlockState(q);
            if (!st.is(Props.block("crucified"))) continue;
            BlockPos f = q.relative(st.getValue(HorizontalDirectionalBlock.FACING));
            boolean fair = !HallowLamp.covers(gs, f) && level.getBlockState(f.below()).isFaceSturdy(level, f.below(), Direction.UP);
            for (int h = 0; h < 3; h++) fair &= level.getBlockState(f.above(h)).getCollisionShape(level, f.above(h)).isEmpty();
            for (ServerPlayer p : targets) fair &= p.distanceToSqr(Vec3.atBottomCenterOf(f)) >= min * min;
            if (fair) crosses.add(q.immutable());
        }
        if (crosses.isEmpty()) return false;
        BlockPos cross = crosses.get(level.random.nextInt(crosses.size()));
        Direction f = level.getBlockState(cross).getValue(HorizontalDirectionalBlock.FACING);
        NbConfig.MobEntry e = Game.entryByName(ID);
        if (e == null || !Game.spawnEntry(level, gs, targets, e, false, near, cross.relative(f)) || !(Game.lastMade instanceof Walker w)) return false;
        level.removeBlock(cross, false);
        Props.placeBig(level, cross, "empty_cross", f);
        w.hang(cross, f);
        return true;
    }

    /** Whether one has them in its arms: off the ground, so the ground does not hurt them as well. */
    static boolean holds(ServerPlayer p) {
        for (Walker w : p.serverLevel().getEntitiesOfClass(Walker.class, p.getBoundingBox().inflate(4))) if (w.state() == HOLDING && p.getUUID().equals(w.held)) return true;
        return false;
    }

    static final class Walker extends Monster {
        private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(Walker.class, EntityDataSerializers.BYTE);
        /** For the picture: how far each pose is on, now and a tick ago. */
        final float[] pose = {-1, 0, 0, 0, 0}, poseO = new float[5];
        @Nullable
        private BlockPos cross;
        private Direction facing = Direction.NORTH;
        @Nullable
        private UUID held;
        private int left, ready = 60, strikeIn, think;
        private float healthAt;

        Walker(EntityType<? extends Walker> type, Level level) {
            super(type, level);
            setMaxUpStep(1.1F);
            xpReward = 12;
        }

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(STATE, (byte) WALKING);
        }

        int state() {
            return entityData.get(STATE);
        }

        private void state(int s, int ticks) {
            entityData.set(STATE, (byte) s);
            left = ticks;
        }

        /** Busy with its own affairs: nothing is to move it nearer to anybody. */
        boolean busy() {
            return state() == HANGING || state() == HOLDING;
        }

        void hang(BlockPos cross, Direction f) {
            this.cross = cross;
            facing = f;
            state(HANGING, LOOSE);
            face(f.toYRot());
        }

        private void face(float yaw) {
            setYRot(yaw);
            yRotO = yaw;
            setYBodyRot(yaw);
            yBodyRotO = yaw;
            setYHeadRot(yaw);
            yHeadRotO = yaw;
        }

        @Override
        protected void registerGoals() {
            goalSelector.addGoal(0, new FloatGoal(this));
        }

        @Override
        protected boolean isImmobile() {
            return super.isImmobile() || state() == HANGING || state() == REELING;
        }

        @Override
        public boolean isPushable() {
            return !busy() && super.isPushable();                             // nor by whoever is in its arms
        }

        @Override
        public void tick() {
            super.tick();
            if (level().isClientSide) {
                int s = state();
                boolean first = pose[0] < 0;
                for (int i = 0; i < pose.length; i++) {
                    float to = i == s ? 1 : 0;
                    poseO[i] = first ? to : pose[i];
                    pose[i] = first ? to : Mth.approach(pose[i], to, i == HOLDING ? 0.25F : i == HANGING ? 0.2F : 0.12F);
                }
                return;
            }
            if (!isAlive() || !(level() instanceof ServerLevel level)) return;
            switch (state()) {
                case HANGING -> loosen(level);
                case HOLDING -> hold(level);
                case REELING -> {
                    if (--left <= 0) state(WALKING, 0);
                }
                default -> { }
            }
        }

        /** Four wrenches, each nail in turn, and then it is on the ground. */
        private void loosen(ServerLevel level) {
            face(facing.toYRot());
            left--;
            int t = LOOSE - left;
            if (t == 12 || t == 26 || t == 38) {
                double side = t == 12 ? -1.2 : t == 26 ? 1.2 : 0;
                Direction r = facing.getClockWise();
                double x = getX() + r.getStepX() * side, y = getY() + (t == 38 ? 0.6 : 2.9), z = getZ() + r.getStepZ() * side;
                level.playSound(null, x, y, z, SoundEvents.LADDER_STEP, SoundSource.HOSTILE, 1.6F, 0.45F);
                level.playSound(null, x, y, z, SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 1.2F, 0.55F);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DARK_OAK_PLANKS.defaultBlockState()), x, y, z, 6, 0.1, 0.1, 0.1, 0.02);
            }
            if (left > 0) return;
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BONE_BLOCK_FALL, SoundSource.HOSTILE, 1.8F, 0.5F);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.SOUL_SOIL_PLACE, SoundSource.HOSTILE, 1.6F, 0.6F);
            state(WALKING, 0);
        }

        @Override
        protected void customServerAiStep() {
            super.customServerAiStep();
            if (!(level() instanceof ServerLevel level) || !isAlive()) return;
            if (ready > 0) ready--;
            if (strikeIn > 0) strikeIn--;
            int s = state();
            if (s == HOLDING) return;
            LivingEntity t = getTarget();
            if (t == null || !t.isAlive() || t.isSpectator()) {
                if (s == REACHING) state(WALKING, 0);
                return;
            }
            double d = distanceTo(t);
            getLookControl().setLookAt(t, 30, 30);
            if (s == REACHING) {
                // Its arms are drawn back: there is this long to get out of them.
                getNavigation().stop();
                if (--left > 0) return;
                if (d < 2.6 && Math.abs(t.getY() - getY()) < 2 && t instanceof ServerPlayer p && ahead(p) && hasLineOfSight(p) && !Worn.steady(p)) seize(level, p);
                else {
                    level.playSound(null, getX(), getY() + 2, getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.2F, 0.5F);
                    ready = 50;
                    state(REELING, 14);
                }
                return;
            }
            if (d < 2.4 && t instanceof ServerPlayer && ready <= 0 && hasLineOfSight(t)) {
                state(REACHING, Math.max(4, NbConfig.settings.crucifiedReachTicks));
                level.playSound(null, getX(), getY() + 2, getZ(), SoundEvents.ZOMBIE_VILLAGER_AMBIENT, SoundSource.HOSTILE, 1.3F, 0.5F);
                return;
            }
            if (d < 2.2 && strikeIn <= 0 && hasLineOfSight(t)) {
                doHurtTarget(t);
                strikeIn = 28;
            }
            if (--think <= 0) {
                think = 8;
                getNavigation().moveTo(t, 1.0);
            }
        }

        private boolean ahead(LivingEntity t) {
            Vec3 to = t.position().subtract(position()).multiply(1, 0, 1);
            return to.lengthSqr() < 0.5 || to.normalize().dot(Vec3.directionFromRotation(0, yBodyRot)) > 0.3;
        }

        private void seize(ServerLevel level, ServerPlayer p) {
            held = p.getUUID();
            healthAt = getHealth();
            state(HOLDING, Math.max(20, NbConfig.settings.crucifiedHoldTicks));
            level.playSound(null, getX(), getY() + 1.5, getZ(), SoundEvents.BONE_BLOCK_BREAK, SoundSource.HOSTILE, 1.8F, 0.5F);
            think = 0;
            GameState gs = GameState.get(level);
            if (!gs.met.add(NAME + " explained")) return;
            gs.setDirty();
            Notices.all(level, Notices.card(ModMobs.egg("crucified_walker"), ChatFormatting.GOLD, NAME, "It wants somebody to hang in its place. Shoot it until it lets go.",
                    "At night one of the crucified over the Crypt comes down, and nothing shows which. When it draws its arms back, get out of "
                            + "them: whoever it catches it carries to its cross. Hurt it enough and it lets go. A cross broken by day lets nobody down.").danger());
        }

        private void hold(ServerLevel level) {
            NbConfig.Settings s = NbConfig.settings;
            ServerPlayer p = held == null ? null : level.getServer().getPlayerList().getPlayer(held);
            GameState.RunPlayer rp = p == null ? null : GameState.get(level).players.get(p.getUUID());
            if (p == null || p.level() != level || !p.isAlive() || p.isSpectator() || p.isCreative() || rp != null && rp.downed || distanceToSqr(p) > 16) {
                letGo(level, 60);
                return;
            }
            left--;
            if (healthAt - getHealth() >= getMaxHealth() * s.crucifiedLetGo) {
                level.playSound(null, getX(), getY() + 2, getZ(), SoundEvents.ZOMBIE_VILLAGER_HURT, SoundSource.HOSTILE, 1.5F, 0.45F);
                letGo(level, 140);
                return;
            }
            boolean way = cross != null && cross.closerToCenterThan(position(), 40) && level.getBlockState(cross).is(Props.block("empty_cross"));
            Vec3 foot = way ? Vec3.atBottomCenterOf(cross.relative(facing)) : null;
            if (way && foot.distanceToSqr(position()) < 2.6) {
                // There: the nails go in.
                p.hurt(grip(level), (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * s.crucifiedNailMult));
                level.playSound(null, getX(), getY() + 2, getZ(), SoundEvents.ANVIL_PLACE, SoundSource.HOSTILE, 0.8F, 1.5F);
                level.playSound(null, getX(), getY() + 2, getZ(), SoundEvents.CHAIN_PLACE, SoundSource.HOSTILE, 1.6F, 0.5F);
                letGo(level, 160);
                p.setDeltaMovement(facing.getStepX() * 0.5, 0.25, facing.getStepZ() * 0.5);
                p.hurtMarked = true;
                return;
            }
            if (left <= 0) {
                letGo(level, 140);
                return;
            }
            if (--think <= 0) {
                think = 8;
                if (way) getNavigation().moveTo(foot.x, foot.y, foot.z, s.crucifiedCarrySpeed);
                else getNavigation().stop();
            }
            // Against its chest, whatever they try; they can still look about and shoot.
            Vec3 at = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(0.85)).add(0, 0.15, 0), pull = at.subtract(p.position()).scale(0.5);
            if (pull.lengthSqr() > 0.64) pull = pull.normalize().scale(0.8);
            p.setDeltaMovement(pull);
            p.hurtMarked = true;
            p.fallDistance = 0;
            if (left % 20 == 0) {
                p.hurt(grip(level), (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * s.crucifiedSqueezeMult));
                level.playSound(null, getX(), getY() + 1.5, getZ(), SoundEvents.LADDER_STEP, SoundSource.HOSTILE, 1.4F, 0.5F);
            }
        }

        /** Its own doing, but no blow that could be stepped back from (Movement). */
        private DamageSource grip(ServerLevel level) {
            return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MOB_ATTACK), null, this);
        }

        private void letGo(ServerLevel level, int rest) {
            held = null;
            ready = rest;
            strikeIn = 30;
            getNavigation().stop();
            state(REELING, 26);
        }

        @Override
        protected void playStepSound(BlockPos pos, BlockState st) {
            playSound(SoundEvents.LADDER_STEP, 0.7F, 0.45F + random.nextFloat() * 0.1F);
        }

        @Override
        protected SoundEvent getHurtSound(DamageSource src) {
            return SoundEvents.BONE_BLOCK_HIT;
        }

        @Override
        protected SoundEvent getDeathSound() {
            return SoundEvents.ZOMBIE_VILLAGER_DEATH;
        }

        @Override
        public float getVoicePitch() {
            return 0.5F + random.nextFloat() * 0.08F;
        }

        @Override
        public boolean removeWhenFarAway(double d) {
            return false;
        }

        @Override
        public void addAdditionalSaveData(CompoundTag t) {
            super.addAdditionalSaveData(t);
            if (cross != null) t.putLong("Cross", cross.asLong());
            t.putInt("CrossFacing", facing.get2DDataValue());
            t.putInt("Loose", state() == HANGING ? left : 0);
            t.putInt("Doing", state());                                             // only to be read (/data get)
        }

        @Override
        public void readAdditionalSaveData(CompoundTag t) {
            super.readAdditionalSaveData(t);
            if (t.contains("Cross")) cross = BlockPos.of(t.getLong("Cross"));
            facing = Direction.from2DDataValue(t.getInt("CrossFacing"));
            if (t.getInt("Loose") > 0) state(HANGING, t.getInt("Loose"));
        }
    }
}
