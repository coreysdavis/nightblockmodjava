package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * A lightning bolt you can actually see (0.65.0): the Arc Plate and the Storm Singer used to show only a dust of tiny
 * sparks. The server sends the two ends (Net.bolt); each client draws a jagged, glowing bolt between them for a few
 * frames, re-jagging it every tick so it flickers, with a branch or two, then lets it die away.
 */
public final class Bolts {
    private Bolts() {}

    // ---- client ----
    private static final int LIFE = 10;
    private static final List<Bolt> bolts = new ArrayList<>();
    private static boolean registered;

    private static final class Bolt {
        final Vec3 a, b;
        int age;
        long seed;
        /** The colour of a straight streak; 0: lightning. */
        final int straight;
        Bolt(Vec3 a, Vec3 b, long seed, int straight) { this.a = a; this.b = b; this.seed = seed; this.straight = straight; }
    }

    static void add(float ax, float ay, float az, float bx, float by, float bz, int straight) {
        if (!registered) {
            registered = true;
            MinecraftForge.EVENT_BUS.register(Bolts.class);
        }
        if (bolts.size() < 64) bolts.add(new Bolt(new Vec3(ax, ay, az), new Vec3(bx, by, bz), RandomSource.create().nextLong(), straight));
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || Minecraft.getInstance().isPaused()) return;
        for (Iterator<Bolt> it = bolts.iterator(); it.hasNext(); ) {
            Bolt b = it.next();
            b.seed = b.seed * 6364136223846793005L + 1442695040888963407L;   // new zigzag each tick: it flickers
            if (++b.age > LIFE) it.remove();
        }
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || bolts.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = e.getCamera().getPosition();
        PoseStack pose = e.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = pose.last().pose();
        for (Bolt b : bolts) {
            float fade = 1.0F - b.age / (float) (LIFE + 1);
            if (b.straight != 0) {
                float cr = (b.straight >> 16 & 255) / 255F, cg = (b.straight >> 8 & 255) / 255F, cb = (b.straight & 255) / 255F;
                streak(vc, m, cam, b, 0.13F * fade + 0.02F, cr, cg, cb, 0.45F * fade);
                streak(vc, m, cam, b, 0.022F * fade + 0.008F, 0.82F, 0.93F, 1.0F, 0.9F * fade);
                continue;
            }
            RandomSource r = RandomSource.create(b.seed);
            List<Vec3> pts = zigzag(b.a, b.b, r, 0.35);
            strip(vc, m, cam, pts, 0.22F * fade + 0.06F, 0.55F, 0.70F, 1.00F, 0.55F * fade);   // glow
            strip(vc, m, cam, pts, 0.07F, 0.92F, 0.96F, 1.00F, 0.95F * fade);                 // core
            for (int k = 1; k < pts.size() - 1; k++) {
                if (r.nextFloat() > 0.22F) continue;                                            // a branch now and then
                Vec3 from = pts.get(k);
                Vec3 to = from.add((r.nextDouble() - 0.5) * 1.4, (r.nextDouble() - 0.7) * 1.0, (r.nextDouble() - 0.5) * 1.4);
                strip(vc, m, cam, zigzag(from, to, r, 0.18), 0.03F, 0.75F, 0.85F, 1.00F, 0.7F * fade);
            }
        }
        pose.popPose();
        buffers.endBatch(RenderType.lightning());
    }

    private static List<Vec3> zigzag(Vec3 a, Vec3 b, RandomSource r, double jitter) {
        int n = Math.max(3, (int) (a.distanceTo(b) * 2.5));
        List<Vec3> pts = new ArrayList<>(n + 1);
        for (int i = 0; i <= n; i++) {
            Vec3 p = a.lerp(b, i / (double) n);
            if (i > 0 && i < n) p = p.add((r.nextDouble() - 0.5) * jitter * 2, (r.nextDouble() - 0.5) * jitter * 2, (r.nextDouble() - 0.5) * jitter * 2);
            pts.add(p);
        }
        return pts;
    }

    /** A straight line that is never thick on the screen, however close to the eye it starts. */
    private static void streak(VertexConsumer vc, Matrix4f m, Vec3 cam, Bolt b, float w, float cr, float cg, float cb, float ca) {
        int n = 10;
        Vec3 along = b.b.subtract(b.a);
        for (int i = 0; i < n; i++) {
            Vec3 p = b.a.add(along.scale(i * i / (double) (n * n))), q = b.a.add(along.scale((i + 1) * (i + 1) / (double) (n * n)));
            Vec3 sp = along.cross(p.subtract(cam)).normalize().scale(Math.min(w, 0.012 * p.distanceTo(cam)));
            Vec3 sq = along.cross(q.subtract(cam)).normalize().scale(Math.min(w, 0.012 * q.distanceTo(cam)));
            vert(vc, m, p.add(sp), cr, cg, cb, ca);
            vert(vc, m, p.subtract(sp), cr, cg, cb, ca);
            vert(vc, m, q.subtract(sq), cr, cg, cb, ca);
            vert(vc, m, q.add(sq), cr, cg, cb, ca);
        }
    }

    /** A ribbon through the points, turned to face the camera. */
    private static void strip(VertexConsumer vc, Matrix4f m, Vec3 cam, List<Vec3> pts, float w, float cr, float cg, float cb, float ca) {
        for (int i = 0; i < pts.size() - 1; i++) {
            Vec3 p = pts.get(i), q = pts.get(i + 1);
            Vec3 side = q.subtract(p).cross(p.subtract(cam)).normalize().scale(w);
            vert(vc, m, p.add(side), cr, cg, cb, ca);
            vert(vc, m, p.subtract(side), cr, cg, cb, ca);
            vert(vc, m, q.subtract(side), cr, cg, cb, ca);
            vert(vc, m, q.add(side), cr, cg, cb, ca);
        }
    }

    private static void vert(VertexConsumer vc, Matrix4f m, Vec3 p, float r, float g, float b, float a) {
        vc.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(r, g, b, a).endVertex();
    }
}
