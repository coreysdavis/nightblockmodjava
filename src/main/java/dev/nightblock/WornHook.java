package dev.nightblock;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** What PushMixin asks (it sits in another package, so this is public). */
public final class WornHook {
    private WornHook() {}

    /** The player's own game: do I wear Heavy Boots? (GearClient) */
    static volatile boolean mine;

    public static boolean planted(Player p) {
        return p instanceof ServerPlayer sp ? Worn.has(sp, Gear.Kind.BOOTS) : mine && p.isLocalPlayer();
    }
}
