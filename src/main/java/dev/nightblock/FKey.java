package dev.nightblock;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Client (0.51.0): TaCZ's interact key (F in Nightblock, see ClientHooks.interactToF) is how you use things with a gun in
 * your hands, since right-click aims. Without a gun in the main hand TaCZ does nothing with it - so here it is the Use
 * key: tap it to open, place, eat, press; hold it to keep using. Whoever gets used to F with a gun is not thrown off when
 * they put the gun away.
 */
public final class FKey {
    private FKey() {}

    private static KeyMapping interact;
    private static boolean holding, looked;

    static void init() {
        MinecraftForge.EVENT_BUS.register(FKey.class);
    }

    /** The Use key is down only because F is. */
    static boolean holding() {
        return holding;
    }

    static boolean gunInHand(Minecraft mc) {
        ItemStack st = mc.player.getMainHandItem();
        if (st.isEmpty()) return false;
        var key = ForgeRegistries.ITEMS.getKey(st.getItem());
        return key != null && "tacz".equals(key.getNamespace()) && key.getPath().contains("gun");
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.START) return;
        Minecraft mc = Minecraft.getInstance();
        if (!looked) {
            looked = true;
            for (KeyMapping k : mc.options.keyMappings) if (k.getName().equals("key.tacz.interact.desc")) interact = k;
        }
        KeyMapping use = mc.options.keyUse;
        boolean down = interact != null && !interact.isUnbound() && interact.isDown() && !interact.same(use)
                && mc.player != null && mc.screen == null && !gunInHand(mc);
        if (down && !holding) {
            KeyMapping.click(use.getKey());   // one press of Use, exactly as the mouse button would give it
            use.setDown(true);
            holding = true;
        } else if (!down && holding) {
            use.setDown(false);
            holding = false;
        }
    }
}
