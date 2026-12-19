package dev.nightblock;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The Coil's bite, up close (0.45.0; its own modelled head since 0.51.0, the same one that stares from the sky): the
 * head comes up snout first from under the clouds below the marked ground, jaws wide, snaps shut round it - pale
 * jagged lips, needle teeth, white-ringed eyes, dagger blades down its neck - and sinks away again. Drawn by each player's computer in the world, where the ground was; the server does the eating.
 * Never loaded on a dedicated server.
 */
public final class DevourFx {
    private DevourFx() {}

    private static BlockPos centre;
    private static int radius, bottom, top;
    private static int age = -1;

    static void init() {
        MinecraftForge.EVENT_BUS.register(DevourFx.class);
    }

    static String debugState() {
        return centre == null ? "bite=none" : "bite=" + centre.getX() + "," + centre.getY() + "," + centre.getZ() + " r" + radius + " y" + bottom + ".." + top + " age " + age;
    }

    static void bite(BlockPos c, int r, int b, int t) {
        centre = c;
        radius = Math.max(8, r);
        bottom = b;
        top = t;
        age = 0;
        // Side on to whoever watches: the hinge's axis points at them, so the jaws open left and right.
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double dx = c.getX() + 0.5 - cam.x, dz = c.getZ() + 0.5 - cam.z, l = Math.sqrt(dx * dx + dz * dz);
        faceX = l > 1 ? (float) (-dz / l) : 1;
        faceZ = l > 1 ? (float) (dx / l) : 0;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        age = -1;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || age < 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            age = -1;
            return;
        }
        if (mc.isPaused()) return;
        if (++age > Devour.GONE + 40) age = -1;
    }

    private static BufferBuilder bb;
    /** Which way its head faces: sideways to whoever watches when the bite starts, so they see the jaws side on. */
    private static float faceX = 1, faceZ = 0;

    // Its colours up close: a dark head, pale lips and teeth, a red mouth.
    private static final float[][] PALETTE = {
            {0.27F, 0.20F, 0.18F}, {0.34F, 0.26F, 0.23F}, {0.95F, 0.93F, 0.88F}, {0.90F, 0.88F, 0.80F},
            {0.36F, 0.06F, 0.07F}, {0.96F, 0.95F, 0.90F}, {0.02F, 0.015F, 0.015F}, {0.31F, 0.24F, 0.21F}};
    private static final Vector3f LIGHT = new Vector3f(0.35F, 1.0F, 0.25F).normalize();
    private static final float[] NO_HAZE = {0, 0, 0};

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || age < 0 || centre == null || !CoilHead.ready()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float t = age + (mc.isPaused() ? 0 : e.getPartialTick());
        Vec3 cam = e.getCamera().getPosition();

        // The same head as on the sky (CoilHead), its mouth about twice as long as the marked ground is wide; a little
        // deeper and broader than on the sky so that the ground fits between its jaws.
        float size = Math.max(56, 3.4F * radius + 24), deep = 1.3F;
        float mid = (bottom + top) * 0.5F;
        float snap = Devour.SNAP, gone = Devour.GONE, wide = 90;
        float rise, open;
        if (t < snap - 12) {
            float u = t / (snap - 12);
            rise = Mth.lerp(1 - (1 - u) * (1 - u), -(size * 0.9F + 70), 0);     // up out of the clouds, slowing
            open = wide;
        } else if (t < snap) {
            float u = (t - (snap - 12)) / 12;
            rise = 0;
            open = wide * (1 - u * u * u);                                      // and shut, hard
        } else if (t < snap + 22) {
            rise = size / 50 * Mth.sin((t - snap) * 1.3F) * Math.max(0, 1 - (t - snap) / 22);   // it shudders, swallowing
            open = 0;
        } else {
            float u = Mth.clamp((t - snap - 22) / (gone + 40 - snap - 22), 0, 1);
            rise = -(size * 1.6F + 140) * u * u;                               // and goes back down
            open = 10 * u;
        }

        // Snout to the sky, the top of its skull towards face, the hinge below the ground, the ground in its mouth.
        Quaternionf turn = CoilHead.frame(new Vector3f(0, 1, 0), new Vector3f(faceX, 0, faceZ));
        Vector3f inMouth = new Vector3f(0.55F, 0.02F, 0);
        Matrix4f base = new Matrix4f()
                .translate((float) (centre.getX() + 0.5 - cam.x), (float) (mid + rise - cam.y), (float) (centre.getZ() + 0.5 - cam.z))
                .rotate(turn).scale(size, size * deep, size * deep);
        Matrix4f neck = new Matrix4f(base).translate(-inMouth.x, -inMouth.y, -inMouth.z);
        // Open, the skull tips back a little and the jaw drops a lot, both about the hinge.
        Matrix4f skull = new Matrix4f(neck).translate(CoilHead.HINGE).rotateZ(open * 0.4F * Mth.DEG_TO_RAD).translate(-CoilHead.HINGE.x, -CoilHead.HINGE.y, -CoilHead.HINGE.z);
        Matrix4f jaw = CoilHead.jaw(skull, open);

        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        CoilHead.draw(bb, e.getPoseStack().last().pose(), skull, jaw, neck, PALETTE, LIGHT, 0.5F, NO_HAZE, 1);
        BufferUploader.drawWithShader(bb.end());
        RenderSystem.enableCull();
        bb = null;
    }
}
