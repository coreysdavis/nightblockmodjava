package dev.nightblock;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Client side of hold-to-revive. Never loaded on a dedicated server.
 * The revive key is whatever the inventory key is bound to (E by default). While you stand at a downed
 * teammate, holding it revives them and the inventory is kept from opening; everywhere else E is untouched.
 */
public final class ClientHooks {
    private ClientHooks() {}

    private static boolean near;
    private static boolean sentHeld;
    private static int hintTick;

    static void init() {
        MinecraftForge.EVENT_BUS.register(ClientHooks.class);
    }

    static void setNear(boolean value) {
        near = value;
    }

    public static String debugState() {
        return "reviveNear=" + near + " reviveKeySent=" + sentHeld;
    }

    private static boolean keyDown(Minecraft mc) {
        if (mc.options.keyInventory.isDown()) return true;
        InputConstants.Key key = mc.options.keyInventory.getKey();
        if (key.getType() != InputConstants.Type.KEYSYM || key.getValue() < 0) return false;
        return InputConstants.isKeyDown(mc.getWindow().getWindow(), key.getValue());
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getConnection() == null) {
            near = false;
            sentHeld = false;
            return;
        }
        boolean held = near && mc.screen == null && keyDown(mc);
        if (held != sentHeld) {
            sentHeld = held;
            Net.CHANNEL.sendToServer(new Net.ReviveKey(held));
        }
        if (near && !held && mc.screen == null && ++hintTick % 20 == 0) {
            String key = mc.options.keyInventory.getTranslatedKeyMessage().getString().toUpperCase();
            mc.gui.setOverlayMessage(Component.literal("Hold [" + key + "] to revive").withStyle(ChatFormatting.YELLOW), false);
        }
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening e) {
        if (near && e.getNewScreen() instanceof EffectRenderingInventoryScreen<?>) e.setCanceled(true);
    }
}
