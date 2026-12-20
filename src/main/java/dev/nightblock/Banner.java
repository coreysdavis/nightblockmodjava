package dev.nightblock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Client only: the name of a place, across the middle of the screen, the way old dark-fantasy games announce an area.
 * A dark band fades in behind large, pale, widely spaced letters with a thin rule under them; it holds, then fades.
 * A zone gets a low bell far off; a structure a deeper one. ZoneBanner (server) says when.
 * A zone's name is set in the title face (blackletter, as one word-shape, no extra spacing); a structure's in the
 * heading face (Roman capitals, set a little apart). With fancyFonts off both are the game's font, set apart.
 */
public final class Banner {
    private Banner() {}

    private static final int IN = 14, HOLD = 60, OUT = 26, LIFE = IN + HOLD + OUT;
    private static String text = "";
    private static int kind, age = LIFE;

    static void init() {
        MinecraftForge.EVENT_BUS.register(Banner.class);
    }

    public static String debugState() {
        return age < LIFE ? "banner=\"" + text + "\" age " + age : "banner=none";
    }

    public static void show(int k, String name) {
        Minecraft mc = Minecraft.getInstance();
        if (!NbConfig.settings.zoneBanners || name == null || name.isEmpty()) return;
        text = name;
        kind = k;
        age = 0;
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BELL_RESONATE, k == ZoneBanner.STRUCTURE ? 0.5F : 0.7F, 0.35F));
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase == TickEvent.Phase.END && age < LIFE && !Minecraft.getInstance().isPaused()) age++;
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (age >= LIFE || mc.options.hideGui || mc.player == null) return;
        float t = age + (mc.isPaused() ? 0 : e.getPartialTick());
        float a = t < IN ? t / IN : t < IN + HOLD ? 1 : 1 - (t - IN - HOLD) / OUT;
        a = Mth.clamp(a, 0, 1);
        a = a * a * (3 - 2 * a);
        if (a <= 0.01F) return;
        GuiGraphics g = e.getGuiGraphics();
        Font font = mc.font;
        int w = g.guiWidth(), h = g.guiHeight();
        boolean zone = kind != ZoneBanner.STRUCTURE;
        Style style = Fonts.style(zone ? Fonts.TITLE : Fonts.HEADING);
        int gap = Fonts.on() ? -1 : GAP;     // -1: drawn whole (the typefaces carry their own spacing)
        int tw = width(font, text, style, gap);
        float scale = Math.min(kind == ZoneBanner.STRUCTURE ? 2.0F : 2.5F, (w * 0.8F) / Math.max(1, tw));
        int cy = (int) (h * 0.23F);   // 0.65.0: up near the top, under the night bar, out of the way (was 0.36)
        int bandH = (int) (font.lineHeight * scale) + 22;

        // The band: darkest in the middle, fading out to the sides and to its top and bottom edges. Columns of whole
        // pixels that neither overlap nor leave gaps, so the fade is smooth.
        int cols = Math.max(1, w / 2);
        for (int i = 0; i < cols; i++) {
            int x0 = i * w / cols, x1 = (i + 1) * w / cols;
            float mid = Math.abs((i + 0.5F) / cols - 0.5F) * 2;
            float side = 1 - mid * mid;
            int core = (int) (side * 0.6F * a * 255);
            if (core <= 2) continue;
            // Top and bottom fade in eight steps; each step a strip of its own, not stacked.
            int half = bandH / 2, steps = 8;
            for (int j = 0; j < steps; j++) {
                int y0 = half * j / steps, y1 = half * (j + 1) / steps;
                float edge = 1 - (j + 0.5F) / steps;            // 1 at the middle row, 0 at the edge
                int alpha = (int) (core * smooth(edge));
                if (alpha <= 1) continue;
                g.fill(x0, cy - y1, x1, cy - y0, alpha << 24);
                g.fill(x0, cy + y0, x1, cy + y1, alpha << 24);
            }
        }

        // The name.
        int alpha = Math.max(4, (int) (a * 255));
        int colour = kind == ZoneBanner.STRUCTURE ? 0xD9C9A0 : 0xE6DDC8;
        g.pose().pushPose();
        g.pose().translate(w / 2F, cy - font.lineHeight * scale / 2F + 1, 0);
        g.pose().scale(scale, scale, 1);
        int x = -tw / 2;
        if (gap < 0) {
            Component c = Component.literal(text).withStyle(style);
            // A shadow half as far off as the pixel font's: the typefaces' strokes are thinner.
            g.pose().pushPose();
            g.pose().translate(0.5F, 0.5F, 0);
            g.drawString(font, c, x, 0, (alpha << 24), false);
            g.pose().popPose();
            g.drawString(font, c, x, 0, (alpha << 24) | colour, false);
        } else for (int i = 0; i < text.length(); i++) {
            Component ch = Component.literal(String.valueOf(text.charAt(i))).withStyle(style);
            g.drawString(font, ch, x + 1, 1, (alpha << 24), false);
            g.drawString(font, ch, x, 0, (alpha << 24) | colour, false);
            x += font.width(ch) + gap + (text.charAt(i) == ' ' ? 3 : 0);
        }
        g.pose().popPose();

        // The rule under it, brightest in the middle.
        int ruleY = cy + (int) (font.lineHeight * scale / 2F) + 5;
        int half = (int) Math.min(w * 0.36F, tw * scale * 0.62F + 20);
        for (int rx = -half; rx < half; rx += 2) {
            float f = 1 - Math.abs(rx) / (float) half;
            int ra = (int) (alpha * f * f * 0.8F);
            if (ra > 3) g.fill(w / 2 + rx, ruleY, w / 2 + rx + 2, ruleY + 1, (ra << 24) | colour);
        }
    }

    /** 0 at the band's edge to 1 at its middle, eased. */
    private static float smooth(float t) {
        t = Mth.clamp(t * 1.6F, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** The letters are set a little apart (GAP more than usual), and a space wider still. */
    private static final int GAP = 1;

    private static int width(Font font, String s, Style style, int gap) {
        if (gap < 0) return font.width(Component.literal(s).withStyle(style));
        int x = 0;
        for (int i = 0; i < s.length(); i++)
            x += font.width(Component.literal(String.valueOf(s.charAt(i))).withStyle(style)) + gap + (s.charAt(i) == ' ' ? 3 : 0);
        return Math.max(0, x - gap);
    }
}
