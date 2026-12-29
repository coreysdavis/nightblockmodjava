package dev.nightblock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;
import java.util.Optional;

/**
 * An empty gun reloads by itself, on the game of a player the host has switched it on for (0.180.0, /nb assist).
 *
 * TaCZ has a setting that does the same (AutoReload), but in each player's own files; that is left as it is, so nothing
 * of this stays behind when they play elsewhere. TaCZ itself refuses a reload with no ammo left, or while the gun is
 * busy. Like the rest of the assist, the player is not told.
 */
final class AutoReload {
    private AutoReload() {}

    /** From the server (Net.AutoReloadOn). */
    static boolean on;

    private static Method getIGun, ammo, barrel, useInventory, gunId, gunIndex, gunData, bolt, fromLocal, reload;

    static void init() {
        if (!ModList.get().isLoaded("tacz")) return;
        try {
            Class<?> iGun = Class.forName("com.tacz.guns.api.item.IGun");
            getIGun = iGun.getMethod("getIGunOrNull", ItemStack.class);
            ammo = iGun.getMethod("getCurrentAmmoCount", ItemStack.class);
            barrel = iGun.getMethod("hasBulletInBarrel", ItemStack.class);
            useInventory = iGun.getMethod("useInventoryAmmo", ItemStack.class);
            gunId = iGun.getMethod("getGunId", ItemStack.class);
            gunIndex = Class.forName("com.tacz.guns.api.TimelessAPI").getMethod("getCommonGunIndex", ResourceLocation.class);
            gunData = Class.forName("com.tacz.guns.resource.index.CommonGunIndex").getMethod("getGunData");
            bolt = Class.forName("com.tacz.guns.resource.pojo.data.gun.GunData").getMethod("getBolt");
            Class<?> op = Class.forName("com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator");
            fromLocal = op.getMethod("fromLocalPlayer", LocalPlayer.class);
            reload = op.getMethod("reload");
        } catch (ReflectiveOperationException | LinkageError e) {
            Nightblock.LOG.warn("Nightblock: this TaCZ reloads differently; the assist's auto reload does nothing", e);
            return;
        }
        MinecraftForge.EVENT_BUS.addListener(AutoReload::tick);
        MinecraftForge.EVENT_BUS.addListener(AutoReload::logout);
    }

    /** Whether a round in the barrel means anything: a gun with an open bolt (Uzi) may carry the mark, and has none. */
    private static boolean chambers(Object g, ItemStack gun) throws ReflectiveOperationException {
        Optional<?> index = (Optional<?>) gunIndex.invoke(null, gunId.invoke(g, gun));
        return index.isPresent() && !"OPEN_BOLT".equals(((Enum<?>) bolt.invoke(gunData.invoke(index.get()))).name());
    }

    private static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        on = false;
    }

    private static void tick(TickEvent.ClientTickEvent e) {
        if (!on || e.phase != TickEvent.Phase.END) return;
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || p.isSpectator() || !p.isAlive()) return;
        try {
            ItemStack gun = p.getMainHandItem();
            Object g = getIGun.invoke(null, gun);
            if (g == null || (boolean) useInventory.invoke(g, gun) || (int) ammo.invoke(g, gun) > 0) return;
            if ((boolean) barrel.invoke(g, gun) && chambers(g, gun)) return;
            reload.invoke(fromLocal.invoke(null, p));
        } catch (ReflectiveOperationException | RuntimeException x) {
            on = false;
            Nightblock.LOG.warn("Nightblock: the assist's auto reload is off, TaCZ would not reload", x);
        }
    }
}
