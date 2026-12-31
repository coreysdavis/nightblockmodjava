package dev.nightblock;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Random;

/**
 * A Gnomling leaping at your face (0.185.0, Gnomlings): for about a second and a half its face fills the screen, the jaw
 * drops open on two rows of teeth, its hands grab the edges of the view and everything shakes; then it bursts into
 * smoke and the view stays dim for a moment. Art: tools/make_gnomlings.py (gnomling_scare.png, 128x128).
 */
final class GnomeScareClient {
    private GnomeScareClient() {}

    private static final ResourceLocation SHEET = new ResourceLocation(Nightblock.MODID, "textures/entity/gnomling_scare.png");
    /** Ticks: rushing in, holding on (jaw open, shaking), going up in smoke; then the dim afterwards. */
    private static final float IN = 4, HOLD = 22, SMOKE = 8, DIM = 24;
    private static long startTick = -1;
    private static int seed;

    static void init() {
        MinecraftForge.EVENT_BUS.register(GnomeScareClient.class);
    }

    static void start(int variant) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        startTick = mc.level.getGameTime();
        seed = mc.level.random.nextInt();
        mc.getSoundManager().play(SimpleSoundInstance.forUI(Sfx.event("gnome_shriek"), 1.0F, 1.0F));
    }

    private static float elapsed(float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (startTick < 0 || mc.level == null) return -1;
        float t = mc.level.getGameTime() - startTick + partial;
        if (t > IN + HOLD + SMOKE + DIM || t < 0) { startTick = -1; return -1; }
        return t;
    }

    /** The view tips about while it holds on. */
    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles e) {
        float t = elapsed((float) e.getPartialTick());
        if (t < 0 || t > IN + HOLD) return;
        float k = t < IN ? t / IN : 1;
        e.setRoll(e.getRoll() + Mth.sin(t * 2.3F) * 4F * k);
        e.setPitch(e.getPitch() + Mth.sin(t * 3.1F) * 1.5F * k);
    }

    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Post e) {
        float t = elapsed(e.getPartialTick());
        if (t < 0) return;
        GuiGraphics g = e.getGuiGraphics();
        int sw = e.getWindow().getGuiScaledWidth(), sh = e.getWindow().getGuiScaledHeight();
        float end = IN + HOLD;
        if (t >= end + SMOKE) {                                           // afterwards: the view stays dim, then clears
            float k = 1 - (t - end - SMOKE) / DIM;
            g.fill(0, 0, sw, sh, ((int) (k * 150) << 24));
            return;
        }
        Random r = new Random(seed + (int) (t * 3));
        float grow = t < IN ? (float) Math.pow(t / IN, 2) : 1;
        float jaw = Mth.clamp((t - IN) / 5F, 0, 1);
        float fade = t > end ? 1 - (t - end) / SMOKE : 1;
        float shake = t > IN && t < end ? 1 : 0;
        float unit = Math.min(sw / 80F, sh / 98F) * (0.3F + 0.78F * grow);   // screen pixels to one pixel of the face
        float cx = sw / 2F + (r.nextFloat() - 0.5F) * 10 * shake, cy = sh / 2F + (r.nextFloat() - 0.5F) * 8 * shake;

        g.fill(0, 0, sw, sh, ((int) (Math.min(1, t / IN) * 120 * fade) << 24));   // the world goes dark behind it
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1, 1, 1, fade);
        var pose = g.pose();
        pose.pushPose();
        pose.translate(cx, cy, 400);
        pose.scale(unit, unit, 1);
        float open = jaw * 18;                                            // how far the jaw has dropped, in face pixels
        float top = -(44 + open + 36) / 2F;
        pose.pushPose();
        pose.translate(0, top, 0);
        // the inside of the mouth, then the jaw, then the face over both
        pose.pushPose();
        pose.translate(-26, 36, 0);
        pose.scale(52 / 32F, (open + 14) / 16F, 1);
        g.blit(SHEET, 0, 0, 32, 16, 72, 40, 32, 16, 128, 128);
        pose.popPose();
        g.blit(SHEET, -32, (int) (44 + open) - 6, 64, 36, 0, 48, 64, 36, 128, 128);
        g.blit(SHEET, -32, 0, 64, 44, 0, 0, 64, 44, 128, 128);
        pose.popPose();
        // the hands, sliding in from the sides and gripping
        float in = (1 - grow) * 40;
        RenderSystem.disableCull();                                       // the left hand is the right one mirrored
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(side * (40 + in), 14 + Mth.sin(t * 1.7F + side) * 1.5F * shake, 0);
            pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(side * -18));
            pose.scale(side, 1, 1);
            g.blit(SHEET, -14, -18, 28, 36, 72, 0, 28, 36, 128, 128);
            pose.popPose();
        }
        RenderSystem.enableCull();
        pose.popPose();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        // the smoke it goes up in: grey squares, thicker as it goes
        if (t > end) {
            float k = (t - end) / SMOKE;
            Random puff = new Random(seed);
            for (int i = 0; i < 40; i++) {
                float px = puff.nextFloat() * sw, py = puff.nextFloat() * sh, size = (10 + puff.nextFloat() * 40) * (0.4F + k);
                int grey = 150 + puff.nextInt(70), a = (int) (Math.sin(k * Math.PI) * 200);
                g.fill((int) (px - size / 2), (int) (py - size / 2), (int) (px + size / 2), (int) (py + size / 2),
                        (a << 24) | (grey << 16) | (grey << 8) | grey);
            }
        }
        RenderSystem.disableBlend();
    }
}
