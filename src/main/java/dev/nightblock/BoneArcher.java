package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The bone archers (0.118.0). A Rattler is loose in the joints and a poor shot, but there are many of them. A Gravebow
 * is tall and hooded and lets fly a fan of arrows (gravebowArrows, gravebowSpread): step between them.
 */
public class BoneArcher extends AbstractSkeleton {
    public BoneArcher(EntityType<? extends BoneArcher> type, Level level) {
        super(type, level);
    }

    boolean gravebow() {
        return getType() == ModMobs.GRAVEBOW.get();
    }

    @Override
    protected boolean isSunBurnTick() {
        return false;
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        NbConfig.Settings s = NbConfig.settings;
        ItemStack ammo = getProjectile(getItemInHand(ProjectileUtil.getWeaponHoldingHand(this, i -> i instanceof BowItem)));
        int n = gravebow() ? Math.max(1, s.gravebowArrows) : 1;
        double night = level() instanceof net.minecraft.server.level.ServerLevel sl ? Game.nightDamage(sl) : 1;
        double dx = target.getX() - getX(), dz = target.getZ() - getZ(), flat = Math.sqrt(dx * dx + dz * dz);
        for (int i = 0; i < n; i++) {
            AbstractArrow a = getArrow(ammo, power);
            double turn = Math.toRadians((i - (n - 1) / 2.0) * s.gravebowSpread);
            double x = dx * Math.cos(turn) - dz * Math.sin(turn), z = dx * Math.sin(turn) + dz * Math.cos(turn);
            a.shoot(x, target.getY(0.3333) - a.getY() + flat * 0.2, z, 1.6F, gravebow() ? 3 : (float) s.rattlerSpread);
            a.setBaseDamage((gravebow() ? s.gravebowDamage : s.rattlerDamage) * night / 1.6);
            a.setCritArrow(false);
            level().addFreshEntity(a);
        }
        playSound(SoundEvents.SKELETON_SHOOT, 1.0F, gravebow() ? 0.6F : 1.2F);
    }

    @Override
    public void playSound(SoundEvent s, float volume, float pitch) {
        super.playSound(Voices.voice(this, s), volume, pitch);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SKELETON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource src) {
        return SoundEvents.SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SKELETON_DEATH;
    }

    @Override
    protected SoundEvent getStepSound() {
        return SoundEvents.SKELETON_STEP;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState st) {
        playSound(getStepSound(), 0.15F, 1.0F);
    }

    @Override
    public float getVoicePitch() {
        return (gravebow() ? 0.6F : 1.25F) + (random.nextFloat() - random.nextFloat()) * 0.1F;
    }
}
