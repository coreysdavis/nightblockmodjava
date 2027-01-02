package dev.nightblock;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;

/**
 * Bows and crossbows as strong a second as the M4A1 (0.189.0). They shoot no faster than before: each arrow hits harder
 * and goes through monsters instead. The same for every bow and crossbow a player shoots, on every map: plain, amplified,
 * Eclipse, the special arrows, and the bow and crossbow that stand in for guns when TaCZ is missing.
 * <p>
 * When a player's arrow comes into the world, what it will do is worked out once and kept on it: a crossbow's bolt does
 * crossbowBoltDamage; a bow's arrow does bowArrowDamage times how far the bow was drawn, to the power bowDrawCurve. A Power
 * enchantment adds to both as it does to a plain arrow. It is also given arrowPierce. When it hits a monster,
 * {@link #hit} puts that damage in place of vanilla's (which goes by the arrow's speed and adds a random critical), before
 * assist, the weapon's level, Deadeye, insta-kill and the bosses' own rules (Events.onHurt, Game.damageDealtMult).
 * <p>
 * The Amplifier (for tools) multiplies it by bowAmpDamage or crossbowAmpDamage for its level, besides the faster draw or Quick Charge
 * it gives. An arrow is not stopped by a monster's moment of being hurt (as a bullet is not), but the arrows of one
 * volley (the Sinew's fan, a Multishot crossbow) hurt each monster once: more monsters for one arrow, not more harm.
 */
final class Archery {
    private Archery() {}

    /** The damage a player's arrow will do to a monster, kept on the arrow (0 or missing: vanilla). */
    static final String DAMAGE = "nb_arrow_damage";
    /** The volley an arrow was loosed in (the game time and its shooter), and on a monster the last volley that hurt it. */
    static final String VOLLEY = "nb_arrow_volley";

    static void init() {
        MinecraftForge.EVENT_BUS.addListener(Archery::joined);
        MinecraftForge.EVENT_BUS.addListener(Archery::impact);
    }

    private static void joined(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide || !(e.getEntity() instanceof AbstractArrow a) || !(a.getOwner() instanceof ServerPlayer p)) return;
        if (a.getPersistentData().contains(DAMAGE)) return;          // loaded again from the world: already worked out
        NbConfig.Settings s = NbConfig.settings;
        double dmg;
        ItemStack from;
        if (a.shotFromCrossbow()) {
            dmg = s.crossbowBoltDamage;
            from = p.getMainHandItem().getItem() instanceof CrossbowItem ? p.getMainHandItem() : p.getOffhandItem();
        } else if (p.isUsingItem() && p.getUseItem().getItem() instanceof BowItem) {
            from = p.getUseItem();
            // Still drawing while the bow looses it (Sinew's other two as well), so the draw is the player's own.
            float drawn = BowItem.getPowerForTime(p.getTicksUsingItem());
            dmg = s.bowArrowDamage * Math.pow(Mth.clamp(drawn, 0F, 1F), Math.max(0.0, s.bowDrawCurve));
        } else {
            return;                                                  // an arrow a player did not shoot from a bow or crossbow
        }
        int amp = ToolAmp.level(from);
        double ampMult = ampMult(a.shotFromCrossbow() ? s.crossbowAmpDamage : s.bowAmpDamage, amp);
        if (dmg > 0) a.getPersistentData().putFloat(DAMAGE, (float) (dmg * ampMult * Math.max(1.0, a.getBaseDamage() / 2.0)));   // 2: a plain arrow's
        else a.getPersistentData().putFloat(DAMAGE, 0F);
        a.getPersistentData().putLong(VOLLEY, a.level().getGameTime() * 4096L + (p.getId() & 4095));
        if (s.arrowPierce > a.getPierceLevel()) a.setPierceLevel((byte) Mth.clamp(s.arrowPierce, 0, 127));
    }

    /** The Amplifier's multiplier at this level, from bowAmpDamage or crossbowAmpDamage (1 if missing). */
    static double ampMult(double[] m, int level) {
        return m == null || m.length == 0 ? 1.0 : Math.max(0.0, m[Mth.clamp(level, 0, m.length - 1)]);
    }

    /** Just before one of these arrows strikes a monster: its moment of being hurt does not turn the arrow away. */
    private static void impact(ProjectileImpactEvent e) {
        if (e.getProjectile().level().isClientSide || !(e.getProjectile() instanceof AbstractArrow a) || a.getPersistentData().getFloat(DAMAGE) <= 0) return;
        if (e.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity le && !(le instanceof Player)) le.invulnerableTime = 0;
    }

    /** What an arrow does to this one: Archery's damage in place of vanilla's, for a monster (a player is hurt as before). */
    static float hit(DamageSource src, LivingEntity target, float amount) {
        if (target instanceof Player || !(src.getDirectEntity() instanceof AbstractArrow a)) return amount;
        float d = a.getPersistentData().getFloat(DAMAGE);
        if (d <= 0) return amount;
        long volley = a.getPersistentData().getLong(VOLLEY);
        if (volley != 0 && target.getPersistentData().getLong(VOLLEY) == volley) return 0F;   // another arrow of the same volley got here first
        target.getPersistentData().putLong(VOLLEY, volley);
        return d;
    }
}
