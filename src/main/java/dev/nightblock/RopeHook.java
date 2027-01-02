package dev.nightblock;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * 0.190.0: while a rope pulls a player (the grapple, or a zipline), a cobweb does not hold them. The client pulls them at
 * full speed; the server replays each step with the web's slow on it, finds them far from where it made them, and sends
 * them back: the rubber-banding through webs. Webs still slow monsters, and players who are walking, as ever.
 */
public final class RopeHook {
    private RopeHook() {}

    /** Client: this player's own game has them on a rope now (set by GearClient each tick). */
    static volatile boolean clientOn;

    public static boolean onRope(Entity e) {
        if (e instanceof ServerPlayer p) return Gear.onRope(p);
        return e.level().isClientSide && clientOn && e instanceof net.minecraft.world.entity.player.Player pl && pl.isLocalPlayer();
    }
}
