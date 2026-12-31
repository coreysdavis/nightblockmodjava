package dev.nightblock;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.opengl.GL11;

import java.util.Random;

/**
 * A Gnomling leaping at your face (0.185.0, Gnomlings). A model of its own (GnomeScareModel) is drawn in 3D right in front
 * of the camera, over everything: it rushes in from a few blocks off, its jaw drops open on two rows of teeth, its arms
 * come up from below and the fingers curl in to grab you, the beard swings and everything shakes; then it bursts into
 * smoke and the view stays dim for a moment. The hand and the HUD are hidden while it is there.
 */
final class GnomeScareClient {
    private GnomeScareClient() {}

    /** Ticks: rushing in, holding on (jaw open, shaking), going up in smoke; then the dim afterwards. */
    private static final float IN = 4, HOLD = 22, SMOKE = 8, DIM = 24;
    private static final ResourceLocation[] SKINS = new ResourceLocation[Gnomlings.VARIANTS];

    static {
        for (int i = 0; i < SKINS.length; i++) SKINS[i] = new ResourceLocation(Nightblock.MODID, "textures/entity/gnomling_scare_" + i + ".png");
    }

    private static long startTick = -1;
    private static int seed, variant;
    private static GnomeScareModel model;

    static void init() {
        MinecraftForge.EVENT_BUS.register(GnomeScareClient.class);
    }

    static void start(int v) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        startTick = mc.level.getGameTime();
        seed = mc.level.random.nextInt();
        variant = Math.floorMod(v, Gnomlings.VARIANTS);
        mc.getSoundManager().play(SimpleSoundInstance.forUI(Sfx.event("gnome_shriek"), 1.0F, 1.0F));
    }

    private static float elapsed(float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (startTick < 0 || mc.level == null) return -1;
        float t = mc.level.getGameTime() - startTick + partial;
        if (t > IN + HOLD + SMOKE + DIM || t < 0) { startTick = -1; return -1; }
        return t;
    }

    private static boolean faceUp() {
        float t = elapsed(Minecraft.getInstance().getFrameTime());
        return t >= 0 && t < IN + HOLD + SMOKE;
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
    public static void onHand(RenderHandEvent e) {
        if (faceUp()) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Pre e) {
        if (faceUp()) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLevel(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        float t = elapsed(e.getPartialTick());
        if (t < 0 || t >= IN + HOLD + SMOKE) return;
        Minecraft mc = Minecraft.getInstance();
        if (model == null) model = new GnomeScareModel(mc.getEntityModels().bakeLayer(GnomeScareModel.LAYER));
        float end = IN + HOLD;
        Random r = new Random(seed + (int) (t * 3));
        float grow = t < IN ? (float) Math.pow(t / IN, 2) : 1;
        float fade = t > end ? 1 - (t - end) / SMOKE : 1;
        float shake = t > IN && t < end ? 1 : 0;
        float hold = Mth.clamp((t - IN) / HOLD, 0, 1);
        float dist = Mth.lerp(grow, 7.0F, 1.15F) - hold * 0.2F;     // blocks in front of the eye

        pose(t, shake);
        PoseStack pose = new PoseStack();                           // view space: the camera looks down -z
        pose.translate((r.nextFloat() - 0.5F) * 0.02F * shake, -0.04F + (r.nextFloat() - 0.5F) * 0.015F * shake, -dist);
        pose.mulPose(Axis.ZP.rotation(Mth.sin(t * 0.9F) * 0.08F));
        float u = 0.5F;                                             // a model pixel is 1/16 of a block before this
        pose.scale(u, -u, -u);                                      // model pixels, y down, its face toward you

        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);   // nothing in the world gets in front of it
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        ResourceLocation skin = SKINS[variant];
        float lit = 0.9F;
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucent(skin));
        model.eyeL.visible = model.eyeR.visible = false;
        model.root.render(pose, vc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, lit, lit, lit, fade);
        buf.endBatch();
        // the eyes, glowing (and flickering) on their own
        model.eyeL.visible = model.eyeR.visible = true;
        float glow = (0.75F + 0.25F * (r.nextFloat() > 0.15F ? 1 : 0)) * fade;
        VertexConsumer eyes = buf.getBuffer(RenderType.eyes(skin));
        pose.pushPose();
        model.root.translateAndRotate(pose);
        model.head.translateAndRotate(pose);
        model.eyeL.render(pose, eyes, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, glow, glow, glow, 1);
        model.eyeR.render(pose, eyes, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, glow, glow, glow, 1);
        pose.popPose();
        buf.endBatch();
    }

    /** Where every part is at time t (ticks). */
    private static void pose(float t, float shake) {
        GnomeScareModel m = model;
        m.root.getAllParts().forEach(ModelPart::resetPose);
        float jaw = Mth.clamp((t - IN) / 4F, 0, 1);
        m.head.xRot = 0.12F - jaw * 0.12F;                          // it lunges a little as the mouth opens
        m.head.yRot = Mth.sin(t * 0.55F) * 0.1F;
        m.jaw.xRot = jaw * 0.95F + Mth.sin(t * 2.4F) * 0.06F * shake;   // chattering
        m.beard1.xRot = -jaw * 0.5F + Mth.sin(t * 0.8F) * 0.1F;
        m.beard2.xRot = Mth.sin(t * 0.8F + 0.6F) * 0.16F;
        m.beard3.xRot = Mth.sin(t * 0.8F + 1.2F) * 0.22F;
        float flop = Mth.sin(t * 0.7F) * 0.12F;
        m.hat2.zRot = flop;
        m.hat3.zRot = flop * 1.5F;
        m.tip.zRot = flop * 2.2F;
        // the arms come up from below and spread to take hold of you; the fingers curl in
        float raise = Mth.clamp((t - 1) / (IN + 2), 0, 1);
        float grab = Mth.clamp((t - IN - 1) / 4F, 0, 1);
        ModelPart[] arms = {m.armL, m.armR};
        ModelPart[] hands = {m.handL, m.handR};
        for (int h = 0; h < 2; h++) {
            float side = h == 0 ? 1 : -1;
            arms[h].xRot = 0.9F - 1.35F * raise + Mth.sin(t * 1.9F + h) * 0.04F * shake;
            arms[h].yRot = side * (0.15F - 0.32F * raise);             // reaching for the corners of the view
            arms[h].zRot = side * 0.15F * raise;
            hands[h].xRot = -0.2F - 0.5F * raise;
            hands[h].zRot = side * (0.25F + 0.15F * grab);
            hands[h].xScale = hands[h].yScale = hands[h].zScale = 0.85F;
            for (int f = 0; f < 4; f++) {
                float curl = 0.15F + grab * (0.55F + 0.12F * f) + Mth.sin(t * 2.2F + f + h * 2) * 0.08F * shake;
                m.fingers[h][f * 2].xRot = curl;
                m.fingers[h][f * 2 + 1].xRot = curl * 1.1F;
                m.fingers[h][f * 2].zRot = (f - 1.5F) * -0.12F;
            }
            m.thumbs[h].xRot = 0.3F + grab * 0.7F;
        }
    }

    /** Over everything else on screen: the smoke it goes up in, and the dim after. */
    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Post e) {
        float t = elapsed(e.getPartialTick());
        if (t < 0) return;
        GuiGraphics g = e.getGuiGraphics();
        int sw = e.getWindow().getGuiScaledWidth(), sh = e.getWindow().getGuiScaledHeight();
        float end = IN + HOLD;
        if (t >= end + SMOKE) {
            float k = 1 - (t - end - SMOKE) / DIM;
            g.fill(0, 0, sw, sh, ((int) (k * 150) << 24));
            return;
        }
        if (t <= end) return;
        float k = (t - end) / SMOKE;
        Random puff = new Random(seed);
        RenderSystem.enableBlend();
        for (int i = 0; i < 40; i++) {
            float px = puff.nextFloat() * sw, py = puff.nextFloat() * sh, size = (10 + puff.nextFloat() * 40) * (0.4F + k);
            int grey = 150 + puff.nextInt(70), a = (int) (Math.sin(k * Math.PI) * 200);
            g.fill((int) (px - size / 2), (int) (py - size / 2), (int) (px + size / 2), (int) (py + size / 2),
                    (a << 24) | (grey << 16) | (grey << 8) | grey);
        }
        RenderSystem.disableBlend();
    }
}
