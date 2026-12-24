package dev.nightblock;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;
import java.util.function.Predicate;

/**
 * V is Nightblock's swipe (0.98.0, MeleeClient), so TaCZ's own bash on the same key is held back on this player's game,
 * and the gun does not fire while the knife is out. A gun with a bayonet keeps TaCZ's stab: that is what it was bought for.
 */
final class TaczMelee {
    private TaczMelee() {}

    static void init() {
        if (ModList.get().isLoaded("tacz")) Hooks.register();
    }

    static boolean bayonet(ItemStack gun) {
        return ModList.get().isLoaded("tacz") && Hooks.bayonet(gun);
    }

    /** By reflection, like the rest of what Nightblock asks of TaCZ: it is not needed to build or to start the mod. */
    private static final class Hooks {
        private static Method getIGun, getAttachmentId;
        private static Object muzzle;

        static void register() {
            try {
                Class<?> iGun = Class.forName("com.tacz.guns.api.item.IGun");
                Class<?> type = Class.forName("com.tacz.guns.api.item.attachment.AttachmentType");
                getIGun = iGun.getMethod("getIGunOrNull", ItemStack.class);
                getAttachmentId = iGun.getMethod("getAttachmentId", ItemStack.class, type);
                for (Object o : type.getEnumConstants()) if ("MUZZLE".equals(((Enum<?>) o).name())) muzzle = o;
                hold("com.tacz.guns.api.event.common.GunMeleeEvent", gun -> !bayonet(gun));
                hold("com.tacz.guns.api.event.common.GunShootEvent", gun -> MeleeClient.quick());
            } catch (ReflectiveOperationException | LinkageError e) {
                Nightblock.LOG.warn("Nightblock: this TaCZ has no melee to hold back; V may do both", e);
            }
        }

        /** Cancels that event of TaCZ's for this player, on this game, when "when" says so of the gun. */
        @SuppressWarnings("unchecked")
        private static void hold(String event, Predicate<ItemStack> when) throws ReflectiveOperationException {
            Class<Event> c = (Class<Event>) Class.forName(event);
            Method shooter = c.getMethod("getShooter"), gun = c.getMethod("getGunItemStack"), side = c.getMethod("getLogicalSide");
            MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, false, c, e -> {
                try {
                    if (side.invoke(e) != LogicalSide.CLIENT || shooter.invoke(e) != Minecraft.getInstance().player) return;
                    if (when.test((ItemStack) gun.invoke(e))) e.setCanceled(true);
                } catch (ReflectiveOperationException ignored) { }
            });
        }

        static boolean bayonet(ItemStack gun) {
            if (getAttachmentId == null || muzzle == null) return false;
            try {
                Object g = getIGun.invoke(null, gun);
                return g != null && String.valueOf(getAttachmentId.invoke(g, gun, muzzle)).contains("bayonet");
            } catch (ReflectiveOperationException e) {
                return false;
            }
        }
    }
}
