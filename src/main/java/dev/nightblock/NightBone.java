package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Night Bones (0.39.0): offer one to a Night Hound and it may become your pet. A wild hound swallows the bone and stays
 * wild most of the time; worn-down hounds give in more easily. A tamed hound is a different creature from then on (see
 * TamedHound): it is no monster, so the night does not wait for it, Sentry Guns, beams and golems leave it alone, and no
 * wave count includes it. Chances, the cap per player and the pet's strength are in settings.json.
 */
public final class NightBone {
    private NightBone() {}

    /** A wild Night Hound a player killed (or their Sentry did) may leave a Night Bone behind. */
    static void maybeDrop(Mob mob, DamageSource src) {
        if (mob.getType() != ModMobs.NIGHT_HOUND.get() || !(mob.level() instanceof ServerLevel level)) return;
        boolean byPlayer = src.getEntity() instanceof Player || mob.getKillCredit() instanceof Player;
        if (!byPlayer || Game.RNG.nextDouble() >= NbConfig.settings.nightBoneDropChance) return;
        ItemEntity it = new ItemEntity(level, mob.getX(), mob.getY() + 0.5, mob.getZ(), new ItemStack(ModContent.NIGHT_BONE.get()));
        it.setDefaultPickUpDelay();
        level.addFreshEntity(it);
        level.sendParticles(ParticleTypes.END_ROD, mob.getX(), mob.getY() + 0.6, mob.getZ(), 10, 0.2, 0.3, 0.2, 0.02);
    }

    /** The tamed hounds this player has in the world right now (loaded ones). */
    static int owned(ServerLevel level, Player player) {
        return level.getEntities(ModMobs.TAMED_HOUND.get(), h -> h.isAlive() && player.getUUID().equals(h.getOwnerUUID())).size();
    }

    /** The chance one bone tames this hound: the base chance, plus more the more hurt the hound is. */
    static double chance(LivingEntity hound) {
        NbConfig.Settings s = NbConfig.settings;
        double hurt = 1.0 - hound.getHealth() / Math.max(1.0F, hound.getMaxHealth());
        return Math.max(0.0, Math.min(1.0, s.nightBoneTameChance + s.nightBoneHurtBonus * Math.max(0.0, hurt)));
    }

    static InteractionResult offer(ItemStack stack, ServerPlayer player, ModMobs.NightHound hound) {
        ServerLevel level = player.serverLevel();
        int cap = NbConfig.settings.maxTamedHounds;
        if (cap <= 0) {
            player.displayClientMessage(Component.literal("Night Hounds cannot be tamed on this server.").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        if (owned(level, player) >= cap) {
            player.displayClientMessage(Component.literal("You already have " + cap + (cap == 1 ? " hound" : " hounds") + " - that is a full pack!")
                    .withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        boolean tamed = Game.RNG.nextDouble() < chance(hound);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        if (!tamed) {
            level.sendParticles(ParticleTypes.SMOKE, hound.getX(), hound.getY() + 0.8, hound.getZ(), 10, 0.3, 0.3, 0.3, 0.02);
            level.playSound(null, hound.getX(), hound.getY(), hound.getZ(), SoundEvents.WOLF_GROWL, SoundSource.NEUTRAL, 1.0F, 0.7F);
            player.displayClientMessage(Component.literal("The hound gulps the bone, but it is still wild. Tired hounds give in more easily!")
                    .withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }
        TamedHound pet = hound.convertTo(ModMobs.TAMED_HOUND.get(), false);
        if (pet == null) return InteractionResult.FAIL;
        pet.tame(player);
        pet.setOrderedToSit(false);
        pet.setTarget(null);
        pet.getNavigation().stop();
        pet.setCustomName(Component.literal(player.getGameProfile().getName() + "'s Hound").withStyle(ChatFormatting.AQUA));
        pet.setCustomNameVisible(false);
        level.broadcastEntityEvent(pet, (byte) 7);   // hearts
        level.sendParticles(ParticleTypes.END_ROD, pet.getX(), pet.getY() + 0.8, pet.getZ(), 16, 0.3, 0.4, 0.3, 0.03);
        level.playSound(null, pet.getX(), pet.getY(), pet.getZ(), SoundEvents.WOLF_AMBIENT, SoundSource.NEUTRAL, 1.0F, 1.0F);
        level.playSound(null, pet.getX(), pet.getY(), pet.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
        player.displayClientMessage(Component.literal("The Night Hound is your friend now!").withStyle(ChatFormatting.GOLD), true);
        return InteractionResult.CONSUME;
    }

    /** The bone itself: use it on a Night Hound. */
    public static class BoneItem extends Item {
        public BoneItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
            if (!(target instanceof ModMobs.NightHound hound) || !hound.isAlive()) return InteractionResult.PASS;
            if (!(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
            return offer(stack, sp, hound);
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("Offer it to a Night Hound (right-click).").withStyle(ChatFormatting.GRAY));
            lines.add(Component.literal("It might become your pet!").withStyle(ChatFormatting.GRAY));
        }
    }

    /**
     * A Night Hound that has been tamed: a wolf underneath, so it follows, sits when told (right-click it), heals on meat
     * and wears a collar that dye recolours. It also goes after the night's monsters near its owner, slowly heals itself,
     * and players cannot hurt it. It never breeds.
     */
    public static class TamedHound extends Wolf {
        /** Its own sound names, so a player can give this creature alone their own sounds (see Voices). */
        @Override
        public void playSound(net.minecraft.sounds.SoundEvent s, float volume, float pitch) {
            super.playSound(Voices.voice(this, s), volume, pitch);
        }

        public TamedHound(EntityType<? extends Wolf> type, Level level) {
            super(type, level);
            setPersistenceRequired();
        }

        @Override
        protected void registerGoals() {
            super.registerGoals();
            this.targetSelector.addGoal(5, new NearestAttackableTargetGoal<>(this, Mob.class, 5, true, false, this::guards));
        }

        /** A night monster close to its owner, while the hound has not been told to sit. */
        private boolean guards(LivingEntity m) {
            if (!m.getPersistentData().getBoolean(Game.WAVE) || m instanceof Creeper || !isTame() || isOrderedToSit()) return false;
            LivingEntity owner = getOwner();
            double r = NbConfig.settings.tamedHoundGuardRange;
            return owner != null && m.distanceToSqr(owner) < r * r;
        }

        @Override
        public void setTame(boolean tame) {
            super.setTame(tame);
            if (!tame) return;
            NbConfig.Settings s = NbConfig.settings;
            set(Attributes.MAX_HEALTH, Math.max(1.0, s.tamedHoundHealth));
            set(Attributes.ATTACK_DAMAGE, Math.max(0.0, s.tamedHoundDamage));
            set(Attributes.MOVEMENT_SPEED, 0.3);
            setHealth(getMaxHealth());
        }

        private void set(net.minecraft.world.entity.ai.attributes.Attribute a, double v) {
            AttributeInstance inst = getAttribute(a);
            if (inst != null) inst.setBaseValue(v);
        }

        @Override
        public void aiStep() {
            super.aiStep();
            int every = NbConfig.settings.tamedHoundRegenSeconds * 20;
            if (!level().isClientSide && every > 0 && isAlive() && tickCount % every == 0 && getHealth() < getMaxHealth()) heal(1.0F);
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            // Nobody's stray shot (or rocket) hurts a pet.
            if (source.getEntity() instanceof Player) return false;
            return super.hurt(source, amount);
        }

        @Override
        public boolean canMate(Animal other) {
            return false;
        }

        @Override
        public boolean canFallInLove() {
            return false;
        }

        @Override
        public boolean removeWhenFarAway(double distance) {
            return false;
        }

        @Override
        public float getVoicePitch() {
            return 0.85F + (this.random.nextFloat() - this.random.nextFloat()) * 0.1F;
        }
    }
}
