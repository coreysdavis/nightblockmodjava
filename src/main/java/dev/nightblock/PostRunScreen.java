package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** The look back after a run (0.49.0): everybody's numbers over a slow fly-by of the map, and Ready. */
public final class PostRunScreen extends Screen {
    private Button readyButton;

    public PostRunScreen() {
        super(Component.literal("The run is over"));
    }

    @Override
    protected void init() {
        readyButton = addRenderableWidget(Button.builder(label(), b -> {
            PostRunClient.setReady(!PostRunClient.ready);
            b.setMessage(label());
        }).bounds(width / 2 - 60, height - 30, 120, 20).build());
    }

    private static Component label() {
        return PostRunClient.ready ? Component.literal("Ready!").withStyle(ChatFormatting.GREEN) : Component.literal("Ready");
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            PostRunClient.pause(minecraft);
            return true;
        }
        if (minecraft.options.keyChat.matches(key, scan)) {
            minecraft.setScreen(new ChatScreen(""));
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        Net.PostRun d = PostRunClient.data;
        float fade = PostRunClient.fade(partial);
        if (fade > 0) g.fill(0, 0, width, height, ((int) (fade * 255) << 24));
        // Letterbox bars.
        g.fill(0, 0, width, 22, 0xC0000000);
        if (d == null) {
            super.render(g, mx, my, partial);
            return;
        }
        g.drawCenteredString(font, Component.literal(!d.title().isEmpty() ? d.title() : d.won() ? "THE RUN IS WON" : "THE RUN IS OVER").withStyle(d.won() ? ChatFormatting.GOLD : ChatFormatting.DARK_RED, ChatFormatting.BOLD), width / 2, 7, 0xFFFFFF);

        int rows = d.rows().size();
        int pw = Math.min(360, width - 20), ph = 56 + rows * 12;
        int px = width / 2 - pw / 2, py = height - 40 - ph;
        g.fill(px - 6, py - 6, px + pw + 6, py + ph, 0xD0000000);
        String nights = !d.line().isEmpty() ? d.line() : d.won() ? "Every guardian beaten, in " + d.nights() + (d.nights() == 1 ? " night" : " nights")
                : "You held out for " + d.nights() + (d.nights() == 1 ? " night" : " nights");
        g.drawCenteredString(font, nights, width / 2, py, 0xE0D6C0);
        g.drawCenteredString(font, Component.literal(d.blocks() + " blocks from the one block  -  " + d.tiles() + " tiles opened")
                .withStyle(ChatFormatting.GRAY), width / 2, py + 11, 0xAAAAAA);

        int[] col = {px + (int) (pw * 0.40), px + (int) (pw * 0.53), px + (int) (pw * 0.66), px + (int) (pw * 0.80), px + pw - 4};
        String[] head = {"Kills", "Downs", "Revives", "Emeralds"};
        int y = py + 27;
        g.drawString(font, Component.literal("Player").withStyle(ChatFormatting.GRAY, ChatFormatting.UNDERLINE), px, y, 0xAAAAAA);
        for (int i = 0; i < head.length; i++) {
            Component h = Component.literal(head[i]).withStyle(ChatFormatting.GRAY, ChatFormatting.UNDERLINE);
            g.drawString(font, h, col[i] - font.width(h) / 2, y, 0xAAAAAA);
        }
        int bestKills = 0, bestRev = 0, bestEm = 0;
        for (Net.PostRunRow r : d.rows()) {
            bestKills = Math.max(bestKills, r.kills());
            bestRev = Math.max(bestRev, r.revives());
            bestEm = Math.max(bestEm, r.emeralds());
        }
        String me = minecraft.player == null ? "" : minecraft.player.getGameProfile().getName();
        for (Net.PostRunRow r : d.rows()) {
            y += 12;
            int colour = r.name().equals(me) ? 0xFFE080 : 0xFFFFFF;
            String award = rows > 1 && r.kills() == bestKills && bestKills > 0 ? " Slayer"
                    : rows > 1 && r.revives() == bestRev && bestRev > 0 ? " Lifeline"
                    : rows > 1 && r.emeralds() == bestEm && bestEm > 0 ? " Magpie" : "";
            g.drawString(font, (r.ready() ? "✔ " : "   ") + r.name(), px, y, r.ready() ? 0x80FF80 : colour);
            if (!award.isEmpty()) g.drawString(font, Component.literal(award).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC),
                    px + font.width("   " + r.name()) + 2, y, 0xFFAA00);
            int[] v = {r.kills(), r.downs(), r.revives(), r.emeralds()};
            for (int i = 0; i < v.length; i++) {
                String s = String.valueOf(v[i]);
                g.drawString(font, s, col[i] - font.width(s) / 2, y, colour);
            }
        }
        int sec = d.seconds();
        g.drawCenteredString(font, Component.literal(String.format("Next run in %d:%02d, or when everyone is ready", sec / 60, sec % 60))
                .withStyle(ChatFormatting.GRAY), width / 2, py + ph - 12, 0xAAAAAA);
        Component chat = Component.literal("T: chat").withStyle(ChatFormatting.DARK_GRAY);
        g.drawString(font, chat, width - font.width(chat) - 6, height - 13, 0x777777);
        if (readyButton != null) readyButton.setMessage(label());
        super.render(g, mx, my, partial);
    }
}
