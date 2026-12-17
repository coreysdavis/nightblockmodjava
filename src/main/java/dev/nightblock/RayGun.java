package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;

/**
 * Nightblock's own beam weapons, the specials that supply balloons bring (TaCZ has no energy weapons).
 * Right-click fires a beam. Each shot uses one charge, kept in the same reserve tag the bench refills for guns,
 * and the bench's upgrade levels add damage like they do for guns. Beams only ever hurt monsters.
 */
public class RayGun extends Item {
    public enum Kind { SPARK, FROST }

    private final Kind kind;

    public RayGun(Kind kind, Properties props) {
        super(props.stacksTo(1));
        this.kind = kind;
    }

    private static final double RANGE = 32.0;
    private static final String AMMO = "DummyAmmo", MAX = "MaxDummyAmmo";

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        CompoundTag tag = stack.getTag();
        boolean metered = tag != null && tag.contains(MAX);
        if (metered && tag.getInt(AMMO) <= 0) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.literal("Out of charge - refill it at the Arsenal Bench.").withStyle(ChatFormatting.RED), true);
                level.playSound(null, player, SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.6F, 1.4F);
            }
            return InteractionResultHolder.fail(stack);
        }
        player.getCooldowns().addCooldown(this, kind == Kind.SPARK ? 8 : 14);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            if (metered) tag.putInt(AMMO, tag.getInt(AMMO) - 1);
            fire((ServerLevel) level, sp);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static boolean foe(LivingEntity e) {
        return e.isAlive() && (e instanceof Enemy || e.getPersistentData().getBoolean(Game.WAVE)) && !e.getTags().contains(Game.GUARD_TAG);
    }

    private void fire(ServerLevel level, ServerPlayer p) {
        Vec3 eye = p.getEyePosition();
        Vec3 dir = p.getLookAngle();
        Vec3 end = eye.add(dir.scale(RANGE));
        var block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();
        final Vec3 stop = end;
        List<LivingEntity> hits = level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, stop).inflate(1.0),
                e -> e != p && foe(e) && e.getBoundingBox().inflate(0.3).clip(eye, stop).isPresent());
        hits.sort(Comparator.comparingDouble(e -> e.distanceToSqr(eye)));

        Vec3 impact = stop;
        if (kind == Kind.SPARK) {
            // Goes through up to three monsters.
            for (int i = 0; i < Math.min(3, hits.size()); i++) zap(level, p, hits.get(i), 8.0F);
            level.playSound(null, p, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.8F, 1.7F);
            level.playSound(null, p, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.8F);
        } else {
            // One target, then everything near the impact is slowed to a crawl for a few seconds.
            if (!hits.isEmpty()) {
                LivingEntity first = hits.get(0);
                impact = first.position().add(0, first.getBbHeight() / 2, 0);
                zap(level, p, first, 5.0F);
            }
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(impact, impact).inflate(3.0), RayGun::foe)) {
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
            }
            level.sendParticles(ParticleTypes.SNOWFLAKE, impact.x, impact.y, impact.z, 40, 1.2, 0.6, 1.2, 0.02);
            level.playSound(null, p, SoundEvents.POWDER_SNOW_BREAK, SoundSource.PLAYERS, 1.0F, 0.6F);
            level.playSound(null, impact.x, impact.y, impact.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 0.7F);
        }
        trail(level, eye.add(0, -0.15, 0).add(dir.scale(0.8)), kind == Kind.SPARK ? stop : impact);
    }

    private static void zap(ServerLevel level, ServerPlayer p, LivingEntity e, float damage) {
        e.invulnerableTime = 0;
        e.hurt(level.damageSources().playerAttack(p), damage);
    }

    private void trail(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        int steps = Mth.clamp((int) (d.length() * 3), 1, 120);
        ParticleOptions main = kind == Kind.SPARK ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.SNOWFLAKE;
        ParticleOptions glow = kind == Kind.SPARK ? ParticleTypes.END_ROD : ParticleTypes.ITEM_SNOWBALL;
        for (int i = 0; i <= steps; i++) {
            Vec3 at = from.add(d.scale(i / (double) steps));
            level.sendParticles(main, at.x, at.y, at.z, 1, 0.02, 0.02, 0.02, 0.0);
            if (i % 3 == 0) level.sendParticles(glow, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    // ---- the charge bar under the item, and the tooltip

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getInt(MAX) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        CompoundTag t = stack.getTag();
        int max = t == null ? 0 : t.getInt(MAX);
        return max <= 0 ? 13 : Math.round(13.0F * Mth.clamp(t.getInt(AMMO), 0, max) / max);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return kind == Kind.SPARK ? 0xFFE04A : 0x8FE3FF;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal(kind == Kind.SPARK ? "A zap that goes through three monsters." : "Freezes monsters around what it hits.")
                .withStyle(ChatFormatting.GRAY));
        CompoundTag t = stack.getTag();
        if (t != null && t.getInt(MAX) > 0) {
            lines.add(Component.literal("Charges: " + t.getInt(AMMO) + " / " + t.getInt(MAX)).withStyle(ChatFormatting.AQUA));
        }
    }
}
