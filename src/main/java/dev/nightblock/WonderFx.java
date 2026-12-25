package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Client: what WonderMore's weapons leave in the world, drawn (0.103.0). One message (Net.Wfx) says which of these it is. */
final class WonderFx {
    private WonderFx() {}

    /** a: tenths of a point of cover left */
    static final int SHIELD = 1, SHIELD_HIT = 2;
    /** at: the bullet's way, from one bounce to the next */
    static final int RABBIT = 3;
    /** a: how many circle `who`; and one of them that goes for monster a */
    static final int SWARM = 4, LOCUST = 5;
    /** a: colour, b: ticks, size: how wide it gets */
    static final int RING = 6;
    /** at: where from, which way; a: ticks until it fires, b: how often */
    static final int ECHO = 7;
    /** at: from, to; a: colour, b: ticks, size: strength */
    static final int ECHO_SHOT = 8;

    static final double HOPS = 1.1, HASTE = 1.2;
    static final int LOCUST_FLIES = 7;

    private static final class Mark {
        final int kind, who, a, b;
        final float size;
        final List<Vec3> at;
        int age;
        Mark(Net.Wfx m) {
            kind = m.kind();
            who = m.who();
            a = m.a();
            b = m.b();
            size = m.size();
            at = m.at().stream().map(Vec3::new).toList();
        }
    }

    private static final List<Mark> marks = new ArrayList<>();
    private static final Map<Integer, Integer> shields = new HashMap<>(), swarms = new HashMap<>();
    private static final Map<Integer, Float> flashes = new HashMap<>();
    /** What of each player's guns shows of all this, see WonderLooks. */
    static float lastRing = -1000;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            Minecraft mc = Minecraft.getInstance();
            if (e.phase != TickEvent.Phase.END || mc.isPaused()) return;
            if (mc.level == null) {
                clear();
                return;
            }
            marks.removeIf(m -> ++m.age > life(m));
        });
        MinecraftForge.EVENT_BUS.addListener(WonderFx::render);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> clear());
    }

    private static void clear() {
        marks.clear();
        shields.clear();
        swarms.clear();
        flashes.clear();
    }

    private static int life(Mark m) {
        return switch (m.kind) {
            case RABBIT -> (int) legs(m) + 14;
            case LOCUST -> LOCUST_FLIES;
            case ECHO -> m.a * m.b;
            default -> m.b;
        };
    }

    static void on(Net.Wfx m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (m.kind() >= WonderFinalsFx.SEED) {
            WonderFinalsFx.on(m);
            return;
        }
        if (m.kind() >= WonderActsFx.GLASS) {
            WonderActsFx.on(m);
            return;
        }
        if (m.kind() >= WonderTricksFx.TURN) {
            WonderTricksFx.on(m);
            return;
        }
        if (m.kind() >= WonderFeatsFx.POST) {
            WonderFeatsFx.on(m);
            return;
        }
        if (m.kind() >= WonderWorksFx.HOWL) {
            WonderWorksFx.on(m);
            return;
        }
        switch (m.kind()) {
            case SHIELD -> {
                if (m.a() <= 0) shields.remove(m.who());
                else shields.put(m.who(), m.a());
            }
            case SHIELD_HIT -> flashes.put(m.who(), WonderParts.time());
            case SWARM -> {
                if (m.a() <= 0) swarms.remove(m.who());
                else swarms.put(m.who(), m.a());
            }
            default -> {
                if (marks.size() > 160) marks.remove(0);
                marks.add(new Mark(m));
            }
        }
    }

    static int shield(int who) {
        return shields.getOrDefault(who, 0);
    }

    static int swarm(int who) {
        return swarms.getOrDefault(who, 0);
    }

    static float struck(int who) {
        float since = WonderParts.time() - flashes.getOrDefault(who, -1000F);
        return since < 0 ? 1000 : since;
    }

    /** How long until this player's next echo, 0 to 1; -1: none on its way. */
    static float echo(int who) {
        float best = -1;
        for (Mark m : marks) if (m.kind == ECHO && m.who == who) best = Math.max(best, m.age % m.a / (float) m.a);
        return best;
    }

    // ------------------------------------------------------------------ drawing

    private static final int CARROT = 0xFF8A2A, BLUSH = 0xFF9CC8, SKY = 0x7FC4FF, GOLD = 0xFFD98A, VIOLET = 0x9C7CFF, HUSK = 0xB8E04A;

    private static double legs(Mark m) {
        double t = 0, speed = HOPS;
        for (int i = 1; i < m.at.size(); i++) {
            t += m.at.get(i - 1).distanceTo(m.at.get(i)) / speed;
            speed *= HASTE;
        }
        return t;
    }

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || marks.isEmpty() && shields.isEmpty() && swarms.isEmpty()) return;
        Vec3 eye = e.getCamera().getPosition();
        ShotFx.eye(eye);
        float part = e.getPartialTick(), time = WonderParts.time();
        Vec3 up = new Vec3(e.getCamera().getUpVector()), left = new Vec3(e.getCamera().getLeftVector());
        PoseStack pose = e.getPoseStack();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(-eye.x, -eye.y, -eye.z);
        Matrix4f m = pose.last().pose();

        VertexConsumer v = buf.getBuffer(RenderType.lightning());
        for (Mark k : marks) {
            float age = k.age + part;
            switch (k.kind) {
                case RABBIT -> rabbitTrail(v, m, k, age);
                case RING -> {
                    float t = Math.min(1, age / k.b);
                    ring(v, m, k.at.get(0), left, up, k.size * (0.25F + 0.75F * Mth.sqrt(t)), 0.10F * (1 - t) + 0.02F, k.a, 0.9F * (1 - t));
                    ring(v, m, k.at.get(0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), k.size * 1.3F * Mth.sqrt(t), 0.06F, k.a, 0.7F * (1 - t));
                }
                case ECHO -> echo(v, m, k, age);
                case ECHO_SHOT -> {
                    float t = 1 - age / k.b;
                    if (t <= 0) continue;
                    Vec3 a = k.at.get(0), b = k.at.get(1), dir = b.subtract(a).normalize(), x = across(dir), y = x.cross(dir);
                    ShotFx.line(v, m, a, b, 0.11F * k.size, k.a, 0.5F * t, 0.35F * t);
                    ShotFx.line(v, m, a, b, 0.03F, 0xFFFFFF, 0.9F * t, 0.6F * t);
                    double far = a.distanceTo(b);
                    // the sound itself, rings running down the line
                    for (int i = 0; i < 4; i++) {
                        double at = (1 - t) * 14 + i * 2.2;
                        if (at < far) ring(v, m, a.add(dir.scale(at)), x, y, 0.30F + 0.10F * i, 0.03F, k.a, 0.7F * t);
                    }
                }
                default -> { }
            }
        }
        for (var s : shields.entrySet()) dome(v, m, mc, s.getKey(), s.getValue(), part, time);
        buf.endBatch(RenderType.lightning());

        VertexConsumer g = buf.getBuffer(WonderParts.GLOW);
        for (Mark k : marks) {
            float age = k.age + part;
            if (k.kind == RABBIT) rabbit(g, m, k, age, left, up);
            else if (k.kind == ECHO_SHOT) ShotFx.spot(g, m, k.at.get(0), left, up, 0.9F * k.size * Math.max(0, 1 - age / k.b), 0, k.a, 0.8F);
            else if (k.kind == ECHO) {
                float t = age % k.a / k.a;
                ShotFx.spot(g, m, k.at.get(0).add(k.at.get(1).scale(0.7)), left, up, 0.16F + 0.3F * t * t, 0, VIOLET, 0.35F + 0.5F * t * t);
            }
        }
        buf.endBatch(WonderParts.GLOW);

        for (Mark k : marks) if (k.kind == ECHO) ghost(pose, buf, k, k.age + part);
        for (var s : swarms.entrySet()) {
            Entity who = mc.level.getEntity(s.getKey());
            if (who == null) continue;
            for (int i = 0; i < s.getValue(); i++) {
                Vec3 at = orbit(who.getPosition(part).add(0, who.getBbHeight() * 0.62, 0), i, s.getValue(), time);
                Vec3 to = orbit(who.getPosition(part).add(0, who.getBbHeight() * 0.62, 0), i, s.getValue(), time + 1);
                locust(pose, buf, mc, at, to.subtract(at), time + i * 1.7F);
            }
        }
        for (Mark k : marks) if (k.kind == LOCUST) {
            Entity who = mc.level.getEntity(k.who), to = mc.level.getEntity(k.a);
            if (who == null || to == null) continue;
            float t = Math.min(1, (k.age + part) / LOCUST_FLIES);
            Vec3 a = orbit(who.getPosition(part).add(0, who.getBbHeight() * 0.62, 0), k.a % 7, 7, time), b = to.getPosition(part).add(0, to.getBbHeight() * 0.6, 0);
            locust(pose, buf, mc, a.lerp(b, t * t).add(0, 0.5 * Math.sin(t * Math.PI), 0), b.subtract(a), time);
        }
        buf.endBatch(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        buf.endBatch(RenderType.entityTranslucentEmissive(InventoryMenu.BLOCK_ATLAS));
        pose.popPose();
    }

    static Vec3 across(Vec3 dir) {
        Vec3 x = dir.cross(new Vec3(0, 1, 0));
        return x.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : x.normalize();
    }

    static void ring(VertexConsumer v, Matrix4f m, Vec3 at, Vec3 x, Vec3 y, float r, float wide, int color, float strength) {
        int n = 20;
        Vec3 was = at.add(x.scale(r));
        for (int i = 1; i <= n; i++) {
            double a = i * 2 * Math.PI / n;
            Vec3 p = at.add(x.scale(Math.cos(a) * r)).add(y.scale(Math.sin(a) * r));
            ShotFx.line(v, m, was, p, wide, color, strength, strength);
            was = p;
        }
    }

    // --- Ricochet Rabbit: a streak from bounce to bounce, a rabbit's face and ears at the head of it

    private static void rabbitTrail(VertexConsumer v, Matrix4f m, Mark k, float age) {
        double t = 0, speed = HOPS;
        for (int i = 1; i < k.at.size(); i++) {
            Vec3 a = k.at.get(i - 1), b = k.at.get(i);
            double long_ = a.distanceTo(b) / speed, on = Mth.clamp((age - t) / Math.max(0.01, long_), 0, 1);
            speed *= HASTE;
            if (age >= t) {
                float fade = (float) Mth.clamp(1 - (age - t - long_) / 9, 0, 1), hop = age - (float) t;
                Vec3 dir = b.subtract(a), x = dir.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : across(dir.normalize());
                if (dir.lengthSqr() > 1.0E-4) {
                    ShotFx.line(v, m, a, a.add(dir.scale(on)), 0.10F + 0.02F * i, 0xFF6A10, 0.25F * fade, 0.95F * fade);
                    ShotFx.line(v, m, a, a.add(dir.scale(on)), 0.03F, 0xFFC890, 0.2F * fade, 0.9F * fade);
                }
                if (hop < 8) ring(v, m, a, x, new Vec3(0, 1, 0).subtract(x.scale(x.y)).normalize(), 0.12F + 0.06F * hop, 0.035F, BLUSH, 0.9F * (1 - hop / 8));
            }
            t += long_;
        }
    }

    private static void rabbit(VertexConsumer g, Matrix4f m, Mark k, float age, Vec3 left, Vec3 up) {
        double t = 0, speed = HOPS;
        for (int i = 1; i < k.at.size(); i++) {
            Vec3 a = k.at.get(i - 1), b = k.at.get(i);
            double long_ = a.distanceTo(b) / speed;
            speed *= HASTE;
            if (age >= t && age < t + long_) {
                Vec3 at = a.lerp(b, (age - t) / long_);
                ShotFx.spot(g, m, at, left, up, 0.4F + 0.05F * i, 0, CARROT, 0.8F);
                ShotFx.spot(g, m, at, left, up, 0.2F, 0, 0xFFFFFF, 1);
                float flap = 0.25F + 0.12F * Mth.sin(age * 2.4F);
                for (int s = -1; s <= 1; s += 2) {
                    Vec3 ear = up.scale(Math.cos(flap)).add(left.scale(Math.sin(flap) * s));
                    ShotFx.quad(g, m, at.add(ear.scale(0.42)), ear.cross(left.cross(up)).normalize().scale(0.1), ear.scale(0.36), 0xFFFFFF, 0.9F);
                    ShotFx.quad(g, m, at.add(ear.scale(0.42)), ear.cross(left.cross(up)).normalize().scale(0.055), ear.scale(0.27), BLUSH, 0.9F);
                }
            }
            t += long_;
        }
    }

    // --- Life Insurance: an umbrella of light over whoever is covered

    private static void dome(VertexConsumer v, Matrix4f m, Minecraft mc, int id, int tenths, float part, float time) {
        Entity who = mc.level.getEntity(id);
        if (who == null) return;
        float hit = struck(id), flash = hit < 8 ? 1 - hit / 8 : 0;
        boolean me = who == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
        if (me && flash <= 0) return;                   // in one's own eyes only when it holds something off
        float on = (0.18F + 0.4F * Math.min(1, tenths / 100F)) + 0.5F * flash;
        Vec3 foot = who.getPosition(part);
        int ribs = 8;
        double r = 1.05 + 0.1 * flash, top = who.getBbHeight() + 0.55, rim = who.getBbHeight() * 0.62;
        for (int i = 0; i < ribs; i++) {
            double a = i * 2 * Math.PI / ribs + time * 0.015, b = a + 2 * Math.PI / ribs;
            Vec3 was = null;
            for (int s = 0; s <= 6; s++) {
                double q = s / 6.0 * Math.PI / 2;
                Vec3 p = foot.add(Math.cos(a) * Math.sin(q) * r, rim + (top - rim) * Math.cos(q), Math.sin(a) * Math.sin(q) * r);
                if (was != null) ShotFx.line(v, m, was, p, 0.022F, GOLD, on, on);
                was = p;
            }
            // the cloth hangs in arcs between the ribs
            Vec3 e0 = foot.add(Math.cos(a) * r, rim, Math.sin(a) * r), e1 = foot.add(Math.cos(b) * r, rim, Math.sin(b) * r), mid = e0.lerp(e1, 0.5).add(0, 0.14, 0);
            ShotFx.line(v, m, e0, mid, 0.03F, SKY, on, on);
            ShotFx.line(v, m, mid, e1, 0.03F, SKY, on, on);
            Vec3 p0 = foot.add(0, top, 0);
            for (Vec3[] f : new Vec3[][] {{p0, e0, mid, mid}, {p0, mid, e1, e1}}) for (Vec3 p : f) ShotFx.vert(v, m, p, i % 2 == 0 ? SKY : 0x4A86D8, 0.12F * on + 0.22F * flash);
        }
    }

    // --- Locust

    private static Vec3 orbit(Vec3 mid, int i, int n, float time) {
        double a = time * 0.16 + i * 2 * Math.PI / Math.max(1, n), r = 1.55 + 0.2 * Math.sin(time * 0.11 + i * 2.3);
        return mid.add(Math.cos(a) * r, 0.35 * Math.sin(time * 0.21 + i * 1.9), Math.sin(a) * r);
    }

    private static void locust(PoseStack pose, MultiBufferSource buf, Minecraft mc, Vec3 at, Vec3 going, float time) {
        int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(at));
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(-going.x, -going.z)));
        pose.scale(1.5F, 1.5F, 1.5F);
        WonderParts.part("locust/insect", pose, buf, light, false);
        WonderParts.part("locust/insect_glow", pose, buf, light, true);
        float flap = 38 * Mth.sin(time * 3.1F);
        for (int s = -1; s <= 1; s += 2) {
            pose.pushPose();
            pose.translate(0, 0.9F / 16, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(s * (18 + flap)));
            WonderParts.part(s < 0 ? "locust/wing_l" : "locust/wing_r", pose, buf, light, true);
            pose.popPose();
        }
        pose.popPose();
    }

    // --- Echo Chamber: the gun itself, still standing where it was fired

    private static void echo(VertexConsumer v, Matrix4f m, Mark k, float age) {
        Vec3 at = k.at.get(0), dir = k.at.get(1), x = across(dir), y = x.cross(dir);
        float t = age % k.a / k.a, last = age >= k.a ? 0.6F : 1;
        // rings drawn together until it fires
        for (int i = 0; i < 3; i++) {
            float q = (t + i / 3F) % 1;
            ring(v, m, at.add(dir.scale(0.7)), x, y, 0.08F + 0.75F * (1 - q), 0.02F, VIOLET, 0.65F * q * last);
        }
    }

    private static void ghost(PoseStack pose, MultiBufferSource buf, Mark k, float age) {
        Vec3 at = k.at.get(0), dir = k.at.get(1);
        float t = age % k.a / k.a, a = t * t, dim = age >= k.a ? 0.75F : 1;
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(-dir.x, -dir.z)));
        pose.mulPose(Axis.XP.rotation((float) Math.asin(Mth.clamp(dir.y, -1, 1))));
        pose.translate(0, -0.12F, 0);
        WonderParts.part("echo_chamber/ghost", pose, buf, 0, RenderType.entityTranslucentEmissive(InventoryMenu.BLOCK_ATLAS), (0.72F + 0.28F * a) * dim, (0.6F + 0.3F * a) * dim, dim, true);
        pose.popPose();
    }
}
