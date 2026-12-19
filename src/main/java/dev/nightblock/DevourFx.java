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

/**
 * The Coil's bite, up close (0.45.0): two enormous jaws come up from under the clouds below the marked ground, open
 * wide, snap shut over it - pale lips, rows of needle teeth, two white pinprick eyes in the dark head under them - and
 * sink away again. Drawn by each player's computer in the world, where the ground was; the server does the eating.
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

    static void bite(BlockPos c, int r, int b, int t) {
        centre = c;
        radius = Math.max(8, r);
        bottom = b;
        top = t;
        age = 0;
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
    private static Matrix4f mat;
    private static double camX, camY, camZ;

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || age < 0 || centre == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float t = age + (mc.isPaused() ? 0 : e.getPartialTick());
        Vec3 cam = e.getCamera().getPosition();
        camX = cam.x;
        camY = cam.y;
        camZ = cam.z;
        mat = e.getPoseStack().last().pose();

        // Sizes: the jaws close around the whole marked ground.
        float half = radius + 3, thick = 6, wide = radius + 5;
        float len = Math.max(34, top - bottom + 16);
        float shut = top + 5 - len;                      // hinge height with the jaws shut round it
        float snap = Devour.SNAP, gone = Devour.GONE;
        float hinge, open;
        if (t < snap - 12) {
            float u = t / (snap - 12);
            hinge = Mth.lerp(1 - (1 - u) * (1 - u), shut - 110, shut);     // up out of the clouds, slowing
            open = 34;
        } else if (t < snap) {
            float u = (t - (snap - 12)) / 12;
            hinge = shut;
            open = 34 * (1 - u * u * u);                                  // and shut, hard
        } else if (t < snap + 22) {
            hinge = shut + 1.5F * Mth.sin((t - snap) * 1.3F) * Math.max(0, 1 - (t - snap) / 22);   // it shudders, swallowing
            open = 0;
        } else {
            float u = Mth.clamp((t - snap - 22) / (gone + 40 - snap - 22), 0, 1);
            hinge = shut - 140 * u * u;                                   // and goes back down
            open = 12 * u;
        }

        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        float[] body = {0.10F, 0.095F, 0.115F}, belly = {0.16F, 0.13F, 0.14F}, bone = {0.78F, 0.76F, 0.70F}, maw = {0.24F, 0.05F, 0.07F};
        // The head under the hinge, and its eyes.
        float hb = wide + 4;
        box(0, open, hinge, 1, -half - thick - 2, -34, -hb, half + thick + 2, 0, hb, body, true);
        box(0, open, hinge, 1, -half - thick - 2.2F, -16, -hb - 0.4F, -half + 2, -6, hb + 0.4F, belly, true);
        for (int s = -1; s <= 1; s += 2) {
            box(0, open, hinge, 1, -4.5F + s * 9 - 1.2F, -14, -hb - 0.6F, -4.5F + s * 9 + 1.2F, -11.6F, -hb + 0.2F, new float[]{1, 1, 0.97F}, false);
            box(0, open, hinge, 1, -4.5F + s * 9 - 1.2F, -14, hb - 0.2F, -4.5F + s * 9 + 1.2F, -11.6F, hb + 0.6F, new float[]{1, 1, 0.97F}, false);
        }
        // The two jaws, hinged along the middle of the head, opening out to either side.
        for (int side = -1; side <= 1; side += 2) {
            box(side, open, hinge, 1, half, 0, -wide, half + thick, len, wide, body, true);                 // the jaw's wall
            box(side, open, hinge, 1, 0, len - thick, -wide, half + thick, len, wide, body, true);           // its roof, over the island
            box(side, open, hinge, 1, half - 0.6F, 2, -wide + 1, half, len - thick, wide - 1, maw, false);   // the inside of the mouth
            box(side, open, hinge, 1, 0, len - thick - 0.6F, -wide + 1, half, len - thick, wide - 1, maw, false);
            box(side, open, hinge, 1, -0.3F, len - thick - 1.4F, -wide, 1.6F, len + 0.4F, wide, bone, true);  // the pale lip where the jaws meet
            box(side, open, hinge, 1, half + thick - 0.2F, len - 3, -wide - 0.3F, half + thick + 0.4F, len + 0.4F, wide + 0.3F, bone, true);
            // Needle teeth: a row down from the lip, a row in along the wall.
            for (float z = -wide + 2; z <= wide - 2; z += 2.6F) {
                float l = 4.5F + 2.0F * Mth.sin(z * 1.7F + side);
                spike(side, open, hinge, 1.0F, len - thick - 1.2F, z, 0, -l, 0, 0.55F, bone);
                spike(side, open, hinge, half - 0.4F, len - thick - 4 - (z * 0.7F % 3 + 3), z, -l * 0.8F, -0.6F, 0, 0.5F, bone);
            }
        }
        BufferUploader.drawWithShader(bb.end());
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        bb = null;
    }

    /** A jaw-space point (x out from the middle on its side, y up from the hinge) into the world, turned open by deg. */
    private static void put(int side, float deg, float hinge, float x, float y, float z, float r, float g, float b) {
        float c = Mth.cos(deg * Mth.DEG_TO_RAD), s = Mth.sin(deg * Mth.DEG_TO_RAD);
        float xo = side == 0 ? x : x * c + y * s, yo = side == 0 ? y : -x * s + y * c;
        double wx = centre.getX() + 0.5 + (side == 0 ? xo : side * xo), wy = hinge + yo, wz = centre.getZ() + 0.5 + z;
        bb.vertex(mat, (float) (wx - camX), (float) (wy - camY), (float) (wz - camZ)).color(r, g, b, 1.0F).endVertex();
    }

    private static void quad(int side, float deg, float hinge, float[][] q, float[] col, float shade) {
        for (float[] p : q) put(side, deg, hinge, p[0], p[1], p[2], col[0] * shade, col[1] * shade, col[2] * shade);
    }

    /** A box in jaw space (side 0: the head, not turned). shaded: faces darker by which way they look. */
    private static void box(int side, float deg, float hinge, float unused, float x0, float y0, float z0, float x1, float y1, float z1, float[] col, boolean shaded) {
        float top = 1, bot = shaded ? 0.45F : 1, sx = shaded ? 0.72F : 1, sz = shaded ? 0.85F : 1;
        quad(side, deg, hinge, new float[][]{{x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}}, col, top);
        quad(side, deg, hinge, new float[][]{{x0, y0, z0}, {x0, y0, z1}, {x1, y0, z1}, {x1, y0, z0}}, col, bot);
        quad(side, deg, hinge, new float[][]{{x0, y0, z0}, {x0, y1, z0}, {x0, y1, z1}, {x0, y0, z1}}, col, sx);
        quad(side, deg, hinge, new float[][]{{x1, y0, z0}, {x1, y0, z1}, {x1, y1, z1}, {x1, y1, z0}}, col, sx);
        quad(side, deg, hinge, new float[][]{{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}}, col, sz);
        quad(side, deg, hinge, new float[][]{{x0, y0, z1}, {x0, y1, z1}, {x1, y1, z1}, {x1, y0, z1}}, col, sz);
    }

    /** A needle tooth: a thin four-sided spike from (x, y, z) out by (dx, dy, dz). */
    private static void spike(int side, float deg, float hinge, float x, float y, float z, float dx, float dy, float dz, float w, float[] col) {
        float tx = x + dx, ty = y + dy, tz = z + dz;
        float[][] base = Math.abs(dy) > Math.abs(dx)
                ? new float[][]{{x - w, y, z - w}, {x + w, y, z - w}, {x + w, y, z + w}, {x - w, y, z + w}}
                : new float[][]{{x, y - w, z - w}, {x, y + w, z - w}, {x, y + w, z + w}, {x, y - w, z + w}};
        for (int i = 0; i < 4; i++) {
            float[] a = base[i], b = base[(i + 1) % 4];
            float sh = 0.75F + 0.25F * (i % 2);
            quad(side, deg, hinge, new float[][]{a, b, {tx, ty, tz}, {tx, ty, tz}}, col, sh);
        }
    }
}
