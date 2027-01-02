package dev.nightblock;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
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
 */
final class Archery {
    private Archery() {}

    /** The damage a player's arrow will do to a monster, kept on the arrow (0 or missing: vanilla). */
    static final String DAMAGE = "nb_arrow_damage";

    static void init() {
        MinecraftForge.EVENT_BUS.addListener(Archery::joined);
    }

    private static void joined(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide || !(e.getEntity() instanceof AbstractArrow a) || !(a.getOwner() instanceof ServerPlayer p)) return;
        if (a.getPersistentData().contains(DAMAGE)) return;          // loaded again from the world: already worked out
        NbConfig.Settings s = NbConfig.settings;
        double dmg;
        if (a.shotFromCrossbow()) {
            dmg = s.crossbowBoltDamage;
        } else if (p.isUsingItem() && p.getUseItem().getItem() instanceof BowItem) {
            // Still drawing while the bow looses it (Sinew's other two as well), so the draw is the player's own.
            float drawn = BowItem.getPowerForTime(p.getTicksUsingItem());
            dmg = s.bowArrowDamage * Math.pow(Mth.clamp(drawn, 0F, 1F), Math.max(0.0, s.bowDrawCurve));
        } else {
            return;                                                  // an arrow a player did not shoot from a bow or crossbow
        }
        if (dmg > 0) a.getPersistentData().putFloat(DAMAGE, (float) (dmg * Math.max(1.0, a.getBaseDamage() / 2.0)));   // 2: a plain arrow's
        else a.getPersistentData().putFloat(DAMAGE, 0F);
        if (s.arrowPierce > a.getPierceLevel()) a.setPierceLevel((byte) Mth.clamp(s.arrowPierce, 0, 127));
    }

    /** What an arrow does to this one: Archery's damage in place of vanilla's, for a monster (a player is hurt as before). */
    static float hit(DamageSource src, LivingEntity target, float amount) {
        if (target instanceof Player || !(src.getDirectEntity() instanceof AbstractArrow a)) return amount;
        float d = a.getPersistentData().getFloat(DAMAGE);
        return d > 0 ? d : amount;
    }
}
