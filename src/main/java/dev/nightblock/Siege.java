package dev.nightblock;

import dev.nightblock.NbConfig.Settings;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Spitters and Lanternjaws against machines (0.138.0): they pick out a Sentry Gun they can see, or else a warden, stop
 * some way off and spit or burn from there. A player who comes close has their attention instead.
 */
final class Siege {
    private Siege() {}

    private static final String UNTIL = "NbSiegeUntil";
    /** How long it stays on a machine it has lost sight of. */
    private static final int LOST_TICKS = 160;

    static boolean machine(@Nullable LivingEntity t) {
        return EyeBats.EyeBat.machine(t);
    }

    /** True while it is set on a machine of its own accord (Game.tend leaves it be). */
    static boolean busy(Mob m, @Nullable LivingEntity t) {
        return machine(t) && t.isAlive() && m.level().getGameTime() < m.getPersistentData().getLong(UNTIL);
    }

    /** Twice a second, between two shots. */
    static void look(ServerLevel level, Mob m, List<ServerPlayer> players) {
        Settings s = NbConfig.settings;
        LivingEntity t = m.getTarget();
        if (s.siegeRange <= 0 || WonderTricks.turned(m) || WonderTricks.turned(t) || Wardens.taunted(m, t) || Grenades.lured(m, t)) return;
        CompoundTag d = m.getPersistentData();
        long now = level.getGameTime();
        double near = s.siegePlayerNear * s.siegePlayerNear;
        ServerPlayer close = null;
        for (ServerPlayer p : players) {
            double q = p.distanceToSqr(m);
            if (q < near && m.hasLineOfSight(p)) {
                near = q;
                close = p;
            }
        }
        if (close != null) {
            if (machine(t)) {
                d.remove(UNTIL);
                m.setTarget(close);
            }
            return;
        }
        LivingEntity best = null;
        double least = Double.MAX_VALUE;
        for (LivingEntity x : level.getEntitiesOfClass(LivingEntity.class, m.getBoundingBox().inflate(s.siegeRange), x -> x.isAlive() && machine(x))) {
            double q = x.distanceToSqr(m);
            if (q > s.siegeRange * s.siegeRange) continue;
            if (x instanceof Wardens.Warden) q += 1.0E6;      // any Sentry before any warden
            if (q < least && m.hasLineOfSight(x)) {
                least = q;
                best = x;
            }
        }
        if (best == null) return;       // the one it had, if any, stays until LOST_TICKS run out
        d.putLong(UNTIL, now + LOST_TICKS);
        if (best != t) m.setTarget(best);
    }

    /** Near enough to a machine to shoot at it: it comes no closer. */
    static boolean holds(Mob m) {
        LivingEntity t = m.getTarget();
        if (!busy(m, t)) return false;
        Settings s = NbConfig.settings;
        String a = m.getPersistentData().getString(Specials.ABILITY);
        double far = (a.contains("beam") ? s.beamRange : s.spitMaxRange) * s.siegeHold;
        return m.distanceToSqr(t) <= far * far && m.hasLineOfSight(t);
    }
}
