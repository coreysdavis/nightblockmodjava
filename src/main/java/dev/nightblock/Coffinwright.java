package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Coffinwright (0.47.0): a ghost that floats over the void after the players and lays coffin boards under itself
 * as it goes, a walkway the rest of the horde follows across gaps it could never otherwise cross. The boards are weak
 * (the horde claws through them in no time, an axe takes them down), they do not burn, and they rot away a few minutes
 * after they are laid. It carries only so many (coffinwrightBoards); after that it is just a cold, grasping thing that
 * drifts after you.
 *
 * Its deck stays level with the ground it left, stepping up or down one block at a time (every other board) towards
 * the floor its target stands on, so walking monsters can follow. Diagonal steps get a corner board, so the walkway is
 * never only joined at its corners.
 */
public class Coffinwright extends Monster {
    /** Entity event: it has just laid a board (the client plays the laying motion). */
    static final byte LAY_EVENT = 61;

    private int deckY = Integer.MIN_VALUE;
    private int boards = -1;
    private int laid;
    private long lastX = Long.MIN_VALUE, lastZ;
    private int touchCooldown;
    /** Client: the tick count it last laid a board, for the animation. */
    public int layTick = -1000;

    public Coffinwright(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setNoGravity(true);
        xpReward = 6;
    }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 18.0).add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FLYING_SPEED, 0.4).add(Attributes.FOLLOW_RANGE, 64.0);
    }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        return nav;
    }

    @Override
    public boolean causeFallDamage(float dist, float mult, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean isSensitiveToWater() {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    // ---------------------------------------------------------------- moving: it flies, nothing pulls it down

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) {
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.82));
        }
        calculateEntityAnimation(false);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (boards < 0) boards = Math.max(0, NbConfig.settings.coffinwrightBoards);
        ServerLevel level = (ServerLevel) level();
        LivingEntity t = getTarget();
        int ground = groundBelow(level, 5);
        if (ground != Integer.MIN_VALUE && (deckY == Integer.MIN_VALUE || Math.abs(ground - deckY) <= 2)) deckY = ground;
        if (deckY == Integer.MIN_VALUE) deckY = Mth.floor(getY()) - 2;
        if (touchCooldown > 0) touchCooldown--;

        Vec3 v = getDeltaMovement();
        double wantY = deckY + 1.4 + 0.25 * Math.sin(tickCount * 0.09);
        double speed = 0.11;
        if (t != null && t.isAlive()) {
            double dx = t.getX() - getX(), dz = t.getZ() - getZ();
            double flat = Math.sqrt(dx * dx + dz * dz);
            lookAt(t, 30, 30);
            if (flat < 2.2) {
                // Up close: it hangs at the player's face and reaches.
                wantY = t.getY() + 0.2;
                speed = 0.04;
                if (touchCooldown == 0 && getBoundingBox().inflate(0.6).intersects(t.getBoundingBox())) {
                    touchCooldown = 25;
                    if (doHurtTarget(t)) t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
                }
            } else if (ground == Integer.MIN_VALUE && boards == 0) {
                // Out of boards over the void: it rises to its target's height and drifts straight there.
                wantY = t.getY() + 1.0;
            }
            if (flat > 0.01) {
                double s = flat < 2.2 ? speed : speed + (ground == Integer.MIN_VALUE && boards > 0 ? 0 : 0.05);
                v = v.add(dx / flat * s * 0.35, 0, dz / flat * s * 0.35);
            }
            // Bridging: over the void with boards left, lay one under itself, level with the deck.
            if (ground == Integer.MIN_VALUE && boards > 0 && flat > 1.5) bridge(level, t);
        }
        double dy = Mth.clamp(wantY - getY(), -0.12, 0.12);
        v = new Vec3(v.x, v.y * 0.5 + dy * 0.5, v.z);
        double h = Math.sqrt(v.x * v.x + v.z * v.z), max = 0.2;
        if (h > max) v = new Vec3(v.x / h * max, v.y, v.z / h * max);
        setDeltaMovement(v);
        if (tickCount % 4 == 0) level.sendParticles(ParticleTypes.SOUL, getX(), getY() + 0.2, getZ(), 1, 0.2, 0.1, 0.2, 0.005);
    }

    /** The top of the ground within reach under it, or MIN_VALUE over the void. */
    private int groundBelow(ServerLevel level, int depth) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(getBlockX(), Mth.floor(getY()), getBlockZ());
        for (int i = 0; i <= depth; i++, m.move(0, -1, 0)) {
            if (!level.getBlockState(m).getCollisionShape(level, m).isEmpty()) return m.getY();
        }
        return Integer.MIN_VALUE;
    }

    private void bridge(ServerLevel level, LivingEntity t) {
        int x = getBlockX(), z = getBlockZ();
        if (lastX == x && lastZ == z) return;
        // Every other board, a step towards the floor its target stands on.
        int floor = Mth.floor(t.getY()) - 1;
        if (laid % 2 == 1 && floor != deckY) deckY += Integer.signum(floor - deckY);
        if (lastX != Long.MIN_VALUE && lastX != x && lastZ != z) lay(level, new BlockPos(x, deckY, (int) lastZ));
        lay(level, new BlockPos(x, deckY, z));
        lastX = x;
        lastZ = z;
    }

    private void lay(ServerLevel level, BlockPos p) {
        if (boards <= 0 || !level.getBlockState(p).isAir() || !level.getBlockState(p.above()).isAir()) return;
        if (Areas.isProtected(level, p)) return;
        level.setBlock(p, ModContent.COFFIN_BOARD.get().defaultBlockState(), 3);
        boards--;
        laid++;
        level.broadcastEntityEvent(this, LAY_EVENT);
        level.playSound(null, p, SoundEvents.WOOD_PLACE, SoundSource.HOSTILE, 1.0F, 0.6F);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX() + 0.5, p.getY() + 1.0, p.getZ() + 0.5, 4, 0.3, 0.05, 0.3, 0.01);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == LAY_EVENT) layTick = tickCount;
        else super.handleEntityEvent(id);
    }

    // ---------------------------------------------------------------- saving, sounds

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("NbBoards", boards);
        tag.putInt("NbDeck", deckY);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("NbBoards")) boards = tag.getInt("NbBoards");
        if (tag.contains("NbDeck")) deckY = tag.getInt("NbDeck");
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VEX_AMBIENT;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VEX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SOUL_ESCAPE;
    }

    @Override
    public float getVoicePitch() {
        return 0.55F + random.nextFloat() * 0.1F;
    }

    @Override
    public void playSound(SoundEvent s, float volume, float pitch) {
        super.playSound(Voices.voice(this, s), volume, pitch);
    }

    // ---------------------------------------------------------------- the board

    /**
     * A coffin board: pale, axe-cut, it will not burn, the horde claws through it in no time, and it rots away
     * coffinBoardLifeTicks after it is laid. Breaking it gives nothing.
     */
    public static class Board extends Block {
        public Board(Properties props) {
            super(props);
        }

        @Override
        public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
            super.onPlace(state, level, pos, old, moving);
            if (!level.isClientSide) level.scheduleTick(pos, this, Math.max(20, NbConfig.settings.coffinBoardLifeTicks));
        }

        @Override
        public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rng) {
            level.sendParticles(ParticleTypes.SOUL, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 4, 0.3, 0.2, 0.3, 0.01);
            level.playSound(null, pos, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 0.6F, 0.6F);
            level.removeBlock(pos, false);
        }
    }
}
