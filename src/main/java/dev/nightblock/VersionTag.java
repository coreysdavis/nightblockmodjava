package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;

/**
 * 0.184.0: which Nightblock a game runs, so friends can check they match. The title screen and the pause menu show it
 * in the top left corner, and on joining a server the game tells the server its version: a player whose version is
 * not the server's gets a red card saying so (the server log notes it too). The network version only refuses a join when the
 * packets changed, so two releases with the same packets could otherwise play together without anyone knowing.
 */
final class VersionTag {
    private VersionTag() {}

    static String version() {
        return ModList.get().getModContainerById(Nightblock.MODID)
                .map(c -> c.getModInfo().getVersion().toString()).orElse("?");
    }

    // --- client ---

    static void initClient() {
        MinecraftForge.EVENT_BUS.register(Client.class);
    }

    static final class Client {
        @SubscribeEvent
        public static void onRender(ScreenEvent.Render.Post e) {
            if (!(e.getScreen() instanceof TitleScreen) && !(e.getScreen() instanceof PauseScreen)) return;
            e.getGuiGraphics().drawString(Minecraft.getInstance().font, "Nightblock " + version(), 4, 4, 0xB0A8A0, true);
        }

        @SubscribeEvent
        public static void onJoin(ClientPlayerNetworkEvent.LoggingIn e) {
            Net.CHANNEL.sendToServer(new Net.Hello(version()));
        }
    }

    // --- server ---

    static void hello(ServerPlayer p, String theirs) {
        String ours = version();
        if (ours.equals(theirs)) return;
        com.mojang.logging.LogUtils.getLogger().warn("Nightblock: {} joined with Nightblock {}; this server runs {}", p.getGameProfile().getName(), theirs, ours);
        Notices.to(p, Notices.card(net.minecraft.world.item.Items.BARRIER, ChatFormatting.RED, "You have " + theirs + ", the server has " + ours,
                "Get the server's version of Nightblock.", "Your Nightblock is " + theirs + ", but this server runs " + ours
                + ". Get the same version as the server, or things will go wrong.").danger());
    }
}
