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

        // After the concept art (0.45.1): a dark head, the mouth a great V edged with jagged white lips, two small
        // white-ringed eyes at its upper corners.
        float[] body = {0.12F, 0.075F, 0.065F}, lip = {0.95F, 0.93F, 0.88F}, maw = {0.20F, 0.03F, 0.04F}, pupil = {0.02F, 0.015F, 0.015F};
        float hb = wide + 4;
        prism(0, open, hinge, -half - thick - 2, half + thick + 2, -30, 0, hb, hb, body, true);           // the head under the hinge
        prism(0, open, hinge, -half - thick, half + thick, -48, -30, hb - 5, hb, body, true);              // and the neck going down
        float wallTop = len - thick;
        // The inside of the mouth, seen from either side: dark, filling the V while it gapes and the whole face when shut.
        float[] gullet = {0.09F, 0.02F, 0.025F};
        for (int zs = -1; zs <= 1; zs += 2) {
            float z0 = zs * (wz(0, wide, len) + 0.1F), z1 = zs * (wz(wallTop, wide, len) + 0.1F);
            put(-1, open, hinge, half, 0, z0, gullet[0], gullet[1], gullet[2]);
            put(-1, open, hinge, half, wallTop, z1, gullet[0], gullet[1], gullet[2]);
            put(1, open, hinge, half, wallTop, z1, gullet[0], gullet[1], gullet[2]);
            put(1, open, hinge, half, 0, z0, gullet[0], gullet[1], gullet[2]);
        }
        for (int side = -1; side <= 1; side += 2) {
            // The jaw: a wall narrowing towards the snout, and a roof over the island where the two jaws meet.
            prism(side, open, hinge, half, half + thick, 0, wallTop, wz(0, wide, len), wz(wallTop, wide, len), body, true);
            prism(side, open, hinge, 0, half + thick, wallTop, len, wz(wallTop, wide, len), wz(len, wide, len), body, true);
            prism(side, open, hinge, 0, half + thick - 2.5F, len, len + 2.5F, wz(len, wide, len) - 2.5F, wz(len, wide, len) - 3.5F, body, true);   // the crown, rounder
            prism(side, open, hinge, half - 0.6F, half, 2, wallTop, wz(2, wide, len) - 0.8F, wz(wallTop, wide, len) - 0.8F, maw, false);
            prism(side, open, hinge, 0, half, wallTop - 0.6F, wallTop, wz(wallTop, wide, len) - 0.8F, wz(wallTop, wide, len) - 0.8F, maw, false);
            prism(side, open, hinge, -0.3F, 1.8F, wallTop - 1.4F, len + 0.5F, wz(wallTop, wide, len) + 0.2F, wz(len, wide, len) + 0.2F, lip, true);
            for (int zs = -1; zs <= 1; zs += 2) {
                // The white lips down both edges of the V, seen from the side, and the jagged teeth along them.
                plate(side, open, hinge, half - 0.3F, half + 1.7F, 0, wallTop, zs, wide, len, 0.3F, lip);
                plate(side, open, hinge, 0, half + 1.7F, wallTop - 1.5F, wallTop + 0.3F, zs, wide, len, 0.3F, lip);
                for (float y = 1.5F; y < wallTop - 1.5F; y += 1.7F) {
                    float l = 2.2F + 1.4F * Mth.sin(y * 2.3F + side);
                    tri(side, open, hinge, half, y, half, y + 1.6F, half - l, y + 0.8F, zs, wide, len, lip);
                }
                for (float x = 0.6F; x < half - 0.6F; x += 1.7F) {
                    float l = 2.2F + 1.4F * Mth.sin(x * 2.9F - side);
                    tri(side, open, hinge, x, wallTop - 1.0F, x + 1.6F, wallTop - 1.0F, x + 0.8F, wallTop - 1.0F - l, zs, wide, len, lip);
                }
                // An eye at the V's upper corner on this side: a white ring round a black pupil.
                float ex = half + thick * 0.5F, ey = wallTop - 4.5F;
                plate(side, open, hinge, ex - 1.8F, ex + 1.8F, ey - 1.8F, ey + 1.8F, zs, wide, len, 0.45F, lip);
                plate(side, open, hinge, ex - 0.9F, ex + 0.9F, ey - 0.9F, ey + 0.9F, zs, wide, len, 0.6F, pupil);
            }
            // Needle teeth inside: a row down from the roof, a row in along the wall.
            for (float z = -wide + 3; z <= wide - 3; z += 2.6F) {
                float l = 4.5F + 2.0F * Mth.sin(z * 1.7F + side);
                spike(side, open, hinge, 1.0F, wallTop - 1.2F, z * 0.8F, 0, -l, 0, 0.55F, lip);
                spike(side, open, hinge, half - 0.4F, wallTop - 4 - (Math.abs(z) * 0.7F % 3 + 3), z * 0.85F, -l * 0.8F, -0.6F, 0, 0.5F, lip);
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

    /** How wide (half, along z) a jaw is at height y: narrower towards the snout. */
    private static float wz(float y, float wide, float len) {
        return wide * (1 - 0.32F * Mth.clamp(y / len, 0, 1));
    }

    /** A box in jaw space (side 0: the head, not turned) whose half-width along z goes from za at y0 to zb at y1. */
    private static void prism(int side, float deg, float hinge, float x0, float x1, float y0, float y1, float za, float zb, float[] col, boolean shaded) {
        float top = 1, bot = shaded ? 0.45F : 1, sx = shaded ? 0.72F : 1, sz = shaded ? 0.85F : 1;
        quad(side, deg, hinge, new float[][]{{x0, y1, -zb}, {x1, y1, -zb}, {x1, y1, zb}, {x0, y1, zb}}, col, top);
        quad(side, deg, hinge, new float[][]{{x0, y0, -za}, {x0, y0, za}, {x1, y0, za}, {x1, y0, -za}}, col, bot);
        quad(side, deg, hinge, new float[][]{{x0, y0, -za}, {x0, y1, -zb}, {x0, y1, zb}, {x0, y0, za}}, col, sx);
        quad(side, deg, hinge, new float[][]{{x1, y0, -za}, {x1, y0, za}, {x1, y1, zb}, {x1, y1, -zb}}, col, sx);
        quad(side, deg, hinge, new float[][]{{x0, y0, -za}, {x1, y0, -za}, {x1, y1, -zb}, {x0, y1, -zb}}, col, sz);
        quad(side, deg, hinge, new float[][]{{x0, y0, za}, {x0, y1, zb}, {x1, y1, zb}, {x1, y0, za}}, col, sz);
    }

    /** A flat piece lying on the jaw's side face (zs: which side), just proud of it. */
    private static void plate(int side, float deg, float hinge, float x0, float x1, float y0, float y1, int zs, float wide, float len, float out, float[] col) {
        float za = zs * (wz(y0, wide, len) + out), zb = zs * (wz(y1, wide, len) + out);
        quad(side, deg, hinge, new float[][]{{x0, y0, za}, {x1, y0, za}, {x1, y1, zb}, {x0, y1, zb}}, col, 1);
    }

    /** A flat jagged tooth on the jaw's side face. */
    private static void tri(int side, float deg, float hinge, float ax, float ay, float bx, float by, float cx, float cy, int zs, float wide, float len, float[] col) {
        float o = 0.38F;
        float za = zs * (wz(ay, wide, len) + o), zb = zs * (wz(by, wide, len) + o), zc = zs * (wz(cy, wide, len) + o);
        quad(side, deg, hinge, new float[][]{{ax, ay, za}, {bx, by, zb}, {cx, cy, zc}, {cx, cy, zc}}, col, 1);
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
