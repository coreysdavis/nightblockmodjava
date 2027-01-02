package dev.nightblock;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Quickhands (0.190.0), the reload perk: every reload a player with it starts takes settings "quickhandsReloadTime" of
 * its usual time - magazines, shell-by-shell shotguns and any gun pack's own reload script alike.
 * <p>
 * TaCZ 1.1.6 has no reload-speed modifier, so two mixins (mixin.tacz, loaded only with TaCZ) run the reload faster:
 * <ul>
 * <li>the server's reload clock: every reload, TaCZ's default one and the Lua scripts, reads how far it has got from
 * ModernKineticGunScriptAPI.getReloadTime(), which now runs {@link #speed} times as fast for this shooter;</li>
 * <li>the hands: the client plays the gun's "reload..." animations {@link #clientSpeed} times as fast, and a reload
 * sound that is one clip (most magazine guns) at the same pitch, so it ends as the hands do.</li>
 * </ul>
 * Both take the same number from the server (Net.Stars), so hands and gun keep the timing they have without the perk
 * (TaCZ's own shotgun hands play one loop more than shells go in, and trail the gun a little either way).
 */
public final class Quickhands {
    private Quickhands() {}

    public static final String ID = "quickhands";

    /** This client's own reload speed, from the server (Net.Stars): 1 without the perk. */
    public static volatile float clientSpeed = 1F;

    /** How many times as fast p reloads: 1 / quickhandsReloadTime with the perk, else 1. */
    public static float speed(ServerPlayer p) {
        GameState.RunPlayer rp = GameState.get(p.server).players.get(p.getUUID());
        if (rp == null || !rp.perks.contains(ID)) return 1F;
        double t = NbConfig.settings.quickhandsReloadTime;
        if (!(t > 0)) return 1F;
        return (float) (1.0 / Math.max(0.2, Math.min(1.0, t)));
    }

    /** The reload clock's speed for any shooter: on the server from the run, on a client its own (others reload as usual). */
    public static float speed(LivingEntity shooter) {
        if (shooter instanceof ServerPlayer p) return speed(p);
        if (shooter != null && shooter.level().isClientSide && shooter instanceof net.minecraft.world.entity.player.Player pl && pl.isLocalPlayer()) return clientSpeed;
        return 1F;
    }
}
