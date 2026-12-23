package dev.nightblock;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** The map, the client's half (0.92.0): what the server last sent, and the key that opens it (M). */
public final class MapClient {
    private MapClient() {}

    static final KeyMapping KEY = new KeyMapping("key.nightblock.map", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, "key.categories.nightblock");

    static WorldMap.Data data = WorldMap.Data.NONE;
    static List<WorldMap.Mate> mates = List.of();

    static void init() {
        MinecraftForge.EVENT_BUS.register(MapClient.class);
    }

    static void keys(RegisterKeyMappingsEvent e) {
        e.register(KEY);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        boolean pressed = false;
        while (KEY.consumeClick()) pressed = true;
        if (!pressed || mc.player == null || mc.screen != null || PostRunClient.active) return;
        if (data.open()) mc.setScreen(new MapScreen());
        else mc.gui.setOverlayMessage(Component.literal("There is no map of this run."), false);
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut e) {
        data = WorldMap.Data.NONE;
        mates = List.of();
    }
}
