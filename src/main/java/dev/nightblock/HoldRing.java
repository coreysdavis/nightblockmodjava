package dev.nightblock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * What holding F gets you (0.178.0): under the crosshair, a picture of it in a ring, with the key on the ring. The ring is
 * empty while you only look, fills while the key is held, and flashes when the thing is yours. Red: you cannot pay for it.
 * The server says what and how far (Hold.show); between its words the ring runs on by itself, so it moves smoothly.
 */
public final class HoldRing {
    private HoldRing() {}

    static final int LOOK = 0, HELD = 1, DONE = 2, POOR = 3;
    private static final float R0 = 11F, R1 = 14F;

    private static ItemStack icon = ItemStack.EMPTY;
    private static int state;
    private static long at;
    private static float held, need = 1, shown;
    private static long last;

    static void init() {
        MinecraftForge.EVENT_BUS.register(HoldRing.class);
    }

    static void on(Net.HoldState m) {
        long now = net.minecraft.Util.getMillis();
        // The word that you are only looking comes on its own clock: not over a hold, nor over the flash at its end.
        if (m.state() != HELD && m.state() != DONE && (state == HELD && now - at < 450 || state == DONE && now - at < 500)) return;
        state = m.state();
        icon = m.icon();
        held = m.held();
        need = Math.max(1, m.need());
        at = now;
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        long now = net.minecraft.Util.getMillis();
        float dt = Math.min(0.1F, (now - last) / 1000F);
        last = now;
        long age = now - at;
        float alpha = Mth.clamp(1 - (age - 400) / 150F, 0, 1);
        if (icon.isEmpty() || alpha <= 0.02F || mc.player == null || mc.options.hideGui || mc.screen != null) {
            shown = 0;
            return;
        }
        // Held: as far as was said, and on from there. Let go: it runs back.
        float to = state == DONE ? 1 : state == HELD && age < 400 ? Math.min(1, (held + age / 50F) / need) : 0;
        shown = to >= shown ? to : Math.max(to, shown - dt * 5);
        GuiGraphics g = e.getGuiGraphics();
        float cx = g.guiWidth() / 2F, cy = g.guiHeight() / 2F + 29;
        int a = (int) (alpha * 255);
        float swell = state == DONE ? Math.max(0, 1 - age / 350F) * 2.5F : 0;
        g.flush();
        VitalsHud.ring(g, cx, cy, 0.01F, R1 + 1.5F, 1F, (int) (a * 0.62F) << 24 | 0x0B0C12);
        VitalsHud.ring(g, cx, cy, R0, R1, 1F, a << 24 | (state == POOR ? 0x6A2A26 : 0x4A4650));
        if (shown > 0) VitalsHud.ring(g, cx, cy, R0 - swell * 0.3F, R1 + swell, shown, a << 24 | (state == DONE ? 0x9BF07C : 0xF0C050));
        g.renderItem(icon, Math.round(cx) - 8, Math.round(cy) - 8);
        String key = ClientHooks.interactName(mc);
        int w = Math.max(9, mc.font.width(key) + 4);
        g.pose().pushPose();
        g.pose().translate(cx, cy + R1, 200);
        int face = state == POOR ? 0x8A5A54 : 0xE8E2D4, down = shown > 0 && state == HELD ? 1 : 0;
        g.fill(-w / 2 - 1, -5 + down, w - w / 2 + 1, 6, a << 24 | 0x0B0C12);
        g.fill(-w / 2, -4 + down, w - w / 2, 5, a << 24 | face);
        g.drawString(mc.font, key, -mc.font.width(key) / 2, -3 + down, a << 24 | 0x15161C, false);
        g.pose().popPose();
    }
}
