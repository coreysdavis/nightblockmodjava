package dev.nightblock;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Quickhands (0.190.0), the reload perk: every reload a player with it starts takes settings "quickhandsReloadTime" of
 * its usual time, and a shell-by-shell one "quickhandsShellReloadTime" (user 2027-01-02: the shotgun wanted more; it
 * goes by how a gun reloads, not by a list of guns). Shell by shell means the gun's reload script loads one round per
 * loop: its "script_param" has the per-shell "loop" and "loop_feed" times, as TaCZ's M870 logic and gun packs' copies
 * of it do ({@link #shellByShell}).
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

    /** This client's own reload speeds, from the server (Net.Stars): 1 without the perk. */
    public static volatile float clientSpeed = 1F, clientShellSpeed = 1F;

    /** How many times as fast p reloads (a shell-by-shell reload if shell): 1 / the setting with the perk, else 1. */
    public static float speed(ServerPlayer p, boolean shell) {
        GameState.RunPlayer rp = GameState.get(p.server).players.get(p.getUUID());
        if (rp == null || !rp.perks.contains(ID)) return 1F;
        double t = shell ? NbConfig.settings.quickhandsShellReloadTime : NbConfig.settings.quickhandsReloadTime;
        if (!(t > 0)) return 1F;
        return (float) (1.0 / Math.max(0.2, Math.min(1.0, t)));
    }

    /** The reload clock's speed for any shooter: on the server from the run, on a client its own (others reload as usual). */
    public static float speed(LivingEntity shooter, boolean shell) {
        if (shooter instanceof ServerPlayer p) return speed(p, shell);
        if (shooter != null && shooter.level().isClientSide && shooter instanceof net.minecraft.world.entity.player.Player pl && pl.isLocalPlayer())
            return shell ? clientShellSpeed : clientSpeed;
        return 1F;
    }

    /** This client's speed for a reload of the gun in stack (its own guns only). */
    public static float clientSpeed(net.minecraft.world.item.ItemStack stack) {
        return clientSpeed == 1F && clientShellSpeed == 1F ? 1F : shellByShellClient(stack) ? clientShellSpeed : clientSpeed;
    }

    private static final java.util.Map<Object, Boolean> SHELL = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static volatile boolean broken;

    /** Whether a TaCZ gun index (CommonGunIndex or ClientGunIndex: both have getGunData()) reloads shell by shell. */
    public static boolean shellByShell(Object gunIndex) {
        if (gunIndex == null || broken) return false;
        Boolean known = SHELL.get(gunIndex);
        if (known != null) return known;
        boolean shell = false;
        try {
            Object data = gunIndex.getClass().getMethod("getGunData").invoke(gunIndex);
            Object params = data == null ? null : data.getClass().getMethod("getScriptParam").invoke(data);
            shell = params instanceof java.util.Map<?, ?> m && m.containsKey("loop") && m.containsKey("loop_feed");
        } catch (ReflectiveOperationException | RuntimeException e) {
            broken = true;
            Nightblock.LOG.warn("Quickhands: TaCZ's gun data is not as expected, shell-by-shell reloads get the usual boost ({})", e.toString());
        }
        SHELL.put(gunIndex, shell);
        return shell;
    }

    /** The same for a gun stack on this client (by its GunId, from TaCZ's client gun index). */
    private static boolean shellByShellClient(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || !stack.hasTag() || broken) return false;
        String id = stack.getTag().getString("GunId");
        net.minecraft.resources.ResourceLocation rl = id.isEmpty() ? null : net.minecraft.resources.ResourceLocation.tryParse(id);
        if (rl == null) return false;
        try {
            Object idx = ((java.util.Optional<?>) Class.forName("com.tacz.guns.api.TimelessAPI").getMethod("getClientGunIndex", net.minecraft.resources.ResourceLocation.class).invoke(null, rl)).orElse(null);
            return shellByShell(idx);
        } catch (ReflectiveOperationException | RuntimeException e) {
            broken = true;
            Nightblock.LOG.warn("Quickhands: TaCZ's client gun index is not as expected ({})", e.toString());
            return false;
        }
    }
}
