package dev.nightblock;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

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

    // ---------------------------------------------------------------- what breaks off (0.87.0)

    /** A block falling: only a picture. Those of one lump of ground (BiteShape.lump) fall and turn as one. */
    private static final class Piece {
        BlockState state;
        double x, y, z;                      // the lump's middle, as it falls
        float ox, oy, oz, vx, vy, vz, ax, az, spin;
        int t, life, light;
    }

    private static final List<Piece> pieces = new ArrayList<>();
    private static final int MOST = 600;

    static void crumbs(List<Net.Crumb> list) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        for (Net.Crumb c : list) {
            if (pieces.size() >= MOST) return;
            Piece p = new Piece();
            p.state = Block.stateById(c.state());
            BlockPos at = c.at();
            // As light as the open air over it, not as dark as the rock it came out of.
            p.light = 0;
            for (int i = 1; i < 14 && p.light < 0x300000; i++) p.light = Math.max(p.light, LevelRenderer.getLightColor(mc.level, at.above(i)));
            long lump = BiteShape.lump(at.getX(), at.getZ());
            // Torn off by the teeth each goes its own way; breaking off, the lump holds together.
            RandomSource r = RandomSource.create(c.flung() ? at.asLong() : lump * 31 + at.getY() / 5);
            p.x = c.flung() ? at.getX() + 0.5 : BiteShape.middleX(lump) + 0.5;
            p.y = c.flung() ? at.getY() + 0.5 : Math.floorDiv(at.getY(), 5) * 5 + 2.5;
            p.z = c.flung() ? at.getZ() + 0.5 : BiteShape.middleZ(lump) + 0.5;
            p.ox = (float) (at.getX() + 0.5 - p.x);
            p.oy = (float) (at.getY() + 0.5 - p.y);
            p.oz = (float) (at.getZ() + 0.5 - p.z);
            float a = r.nextFloat() * Mth.TWO_PI, v = c.flung() ? 0.15F + 0.35F * r.nextFloat() : 0.03F * r.nextFloat();
            p.vx = Mth.cos(a) * v;
            p.vz = Mth.sin(a) * v;
            p.vy = c.flung() ? 0.25F + 0.5F * r.nextFloat() : 0;
            float b = r.nextFloat() * Mth.TWO_PI;
            p.ax = Mth.cos(b);
            p.az = Mth.sin(b);
            p.spin = c.flung() ? 0.15F + 0.2F * r.nextFloat() : 0.02F + 0.03F * r.nextFloat();
            p.life = 55 + r.nextInt(15);
            pieces.add(p);
        }
    }

    @SubscribeEvent
    public static void onPieces(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || pieces.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        float pt = mc.isPaused() ? 0 : e.getPartialTick();
        Vec3 cam = e.getCamera().getPosition();
        PoseStack ps = e.getPoseStack();
        MultiBufferSource.BufferSource src = mc.renderBuffers().bufferSource();
        for (Piece p : pieces) {
            double x = p.x + p.vx * pt - cam.x, y = p.y + p.vy * pt - cam.y, z = p.z + p.vz * pt - cam.z;
            float t = p.t + pt, s = Mth.clamp((p.life - t) / 14, 0, 1);
            ps.pushPose();
            ps.translate(x, y, z);
            ps.mulPose(new Quaternionf().rotationAxis(p.spin * t, p.ax, 0, p.az));
            ps.translate(p.ox, p.oy, p.oz);
            ps.scale(s, s, s);
            ps.translate(-0.5, -0.5, -0.5);
            mc.getBlockRenderer().renderSingleBlock(p.state, ps, src, p.light, OverlayTexture.NO_OVERLAY);
            ps.popPose();
        }
        src.endBatch();
    }

    // ---------------------------------------------------------------- the fog it comes out of (0.87.0)

    /**
     * A bank of fog down in the void under the bite: soft clouds, always turned to the eye, round where its neck thins
     * away, so its end is never seen. Well under the marked ground, and only once it rises, so it hides no warning.
     */
    private static void bank(Minecraft mc, RenderLevelStageEvent e, Vec3 cam, float t, float y, float size) {
        float env = Mth.clamp(Math.min(t / 18, (Devour.GONE + 40 - t) / 30), 0, 1);
        if (env <= 0) return;
        float[] fog = Colossus.haze();
        float lift = 1.05F;
        float r = Math.min(1, fog[0] * lift), g = Math.min(1, fog[1] * lift), b = Math.min(1, fog[2] * lift);
        Vector3f left = e.getCamera().getLeftVector(), up = e.getCamera().getUpVector();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, GroundMist.texture(mc));
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        Matrix4f m = e.getPoseStack().last().pose();
        int n = 30;
        for (int i = 0; i < n; i++) {
            float k = (i + 0.5F) / n, a = i * 2.39996F + t * 0.0035F, out = Mth.sqrt(k) * size * 0.95F;
            float x = (float) (centre.getX() + 0.5 - cam.x) + Mth.cos(a) * out, z = (float) (centre.getZ() + 0.5 - cam.z) + Mth.sin(a) * out;
            float h = (float) (y - cam.y) + size * 0.16F * Mth.sin(i * 1.9F + t * 0.02F) - size * 0.2F * k;
            float half = size * (0.42F + 0.16F * Mth.sin(i * 2.7F)), turn = i * 1.3F + t * 0.002F * ((i & 1) * 2 - 1);
            float al = env * (0.95F - 0.35F * k), c = Mth.cos(turn) * half, s = Mth.sin(turn) * half, u = (i & 3) * 0.25F;
            for (int q = 0; q < 4; q++) {
                float qx = q == 0 || q == 3 ? -1 : 1, qy = q < 2 ? -1 : 1, lx = qx * c - qy * s, ly = qx * s + qy * c;
                bb.vertex(m, x + left.x() * lx + up.x() * ly, h + left.y() * lx + up.y() * ly, z + left.z() * lx + up.z() * ly)
                        .uv(u + (qx + 1) * 0.125F, (qy + 1) * 0.25F).color(r, g, b, al).endVertex();
            }
        }
        BufferUploader.drawWithShader(bb.end());
        RenderSystem.depthMask(true);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        age = -1;
        pieces.clear();
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || age < 0 && pieces.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            age = -1;
            pieces.clear();
            return;
        }
        if (mc.isPaused()) return;
        for (Piece p : pieces) {
            p.t++;
            p.x += p.vx;
            p.y += p.vy;
            p.z += p.vz;
            p.vy = (p.vy - 0.04F) * 0.985F;
        }
        pieces.removeIf(p -> p.t >= p.life);
        if (age >= 0 && ++age > Devour.GONE + 40) age = -1;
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
        float snap = Devour.SNAP, wide = 90;
        float rise, open;
        if (t < snap - 12) {
            float u = t / (snap - 12);
            rise = Mth.lerp(1 - (1 - u) * (1 - u), -(size * 0.9F + 70), 0);     // up out of the clouds, slowing
            open = wide;
        } else if (t < snap) {
            float u = (t - (snap - 12)) / 12;
            rise = 0;
            open = wide * (1 - u * u * u);                                      // and shut, hard
        } else if (t < snap + 14) {
            rise = size / 50 * Mth.sin((t - snap) * 1.3F) * Math.max(0, 1 - (t - snap) / 14);   // it shudders, swallowing
            open = 0;
        } else {
            // and goes back down, soon enough that the bite it took is seen before the rest of the ground breaks off
            float u = (t - snap - 14) / 96;
            rise = -(size * 1.6F + 140) * u * u;
            open = 10 * Math.min(1, u);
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
        // Down where the fog is it thins away to nothing, long before the end of its neck.
        float foot = mid - size * 1.45F;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        CoilHead.draw(bb, e.getPoseStack().last().pose(), skull, jaw, neck, PALETTE, LIGHT, 0.5F, NO_HAZE, 1, (float) (foot - cam.y), (float) (foot + size * 0.5F - cam.y), false);
        BufferUploader.drawWithShader(bb.end());
        RenderSystem.depthMask(false);
        bb.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        CoilHead.draw(bb, e.getPoseStack().last().pose(), skull, jaw, neck, PALETTE, LIGHT, 0.5F, NO_HAZE, 1, (float) (foot - cam.y), (float) (foot + size * 0.5F - cam.y), true);
        BufferUploader.drawWithShader(bb.end());
        bank(mc, e, cam, t, foot + size * 0.2F, size);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        bb = null;
    }
}
