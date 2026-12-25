package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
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

/** Client: what WonderWorks's weapons leave in the world, drawn (0.104.0). Comes in by the same message as WonderFx's. */
final class WonderWorksFx {
    private WonderWorksFx() {}

    /** Trinity. at: the middle (CHAINS: the feet of each); b: ticks, size: how wide */
    static final int HOWL = 20, CHAINS = 21, BARK = 22;
    /** who: which clock, b: ticks (0: stopped), size: how wide */
    static final int FIELD = 23;
    /** who: the bullet; SPLASH: where it burst, size: how big it had become */
    static final int SNOW = 24, SPLASH = 25;
    /** who, a: 0 let go, 1 in, 2 out; size: how many (in), or 1: they went out; at: where, which way */
    static final int BREATH = 26;
    static final int PRISM = 27;
    /** who, a: kills in a row; SOUL: from where */
    static final int REAP = 28, SOUL = 29;

    private static final class Mark {
        final Net.Wfx m;
        final List<Vec3> at;
        int age;
        double far;
        Vec3 was;
        Mark(Net.Wfx m) {
            this.m = m;
            at = m.at().stream().map(Vec3::new).toList();
            was = at.get(0);
        }
        float left(float part) {
            return Mth.clamp(1 - (age + part) / Math.max(1, m.b()), 0, 1);
        }
    }

    private static final List<Mark> marks = new ArrayList<>();
    private static final Map<Integer, Integer> streaks = new HashMap<>();
    private static final Map<Integer, Float> reaped = new HashMap<>(), breathed = new HashMap<>();
    private static final Map<Integer, Integer> breath = new HashMap<>();

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            Minecraft mc = Minecraft.getInstance();
            if (e.phase != TickEvent.Phase.END || mc.isPaused()) return;
            if (mc.level == null) {
                clear();
                return;
            }
            for (Mark k : marks) if (k.m.kind() == SNOW) {
                Entity b = mc.level.getEntity(k.m.who());
                if (b == null) {
                    if (k.age > 4) k.age = 1000;
                } else {
                    k.far += b.position().distanceTo(k.was);
                    k.was = b.position();
                }
            }
            marks.removeIf(k -> ++k.age > k.m.b());
        });
        MinecraftForge.EVENT_BUS.addListener(WonderWorksFx::render);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> clear());
    }

    private static void clear() {
        marks.clear();
        streaks.clear();
        reaped.clear();
        breathed.clear();
        breath.clear();
    }

    static void on(Net.Wfx m) {
        switch (m.kind()) {
            case REAP -> {
                streaks.put(m.who(), m.a());
                if (m.a() > 0) reaped.put(m.who(), WonderParts.time());
                return;
            }
            case FIELD -> {
                // the same clock again: wound up, it does not start anew
                Mark old = marks.stream().filter(k -> k.m.kind() == FIELD && k.m.who() == m.who()).findFirst().orElse(null);
                marks.remove(old);
                if (m.b() <= 0) return;
                Mark k = new Mark(m);
                if (old != null) k.far = old.far + old.age;
                marks.add(k);
                return;
            }
            case SPLASH -> marks.removeIf(k -> k.m.kind() == SNOW && k.m.who() == m.who());
            case BREATH -> {
                breath.put(m.who(), m.a());
                breathed.put(m.who(), WonderParts.time());
                marks.removeIf(k -> k.m.kind() == BREATH && k.m.who() == m.who());
                if (m.a() == 0) return;
            }
            default -> { }
        }
        if (marks.size() > 200) marks.remove(0);
        marks.add(new Mark(m));
    }

    static int streak(int who) {
        return streaks.getOrDefault(who, 0);
    }

    private static float since(Map<Integer, Float> of, int who) {
        float s = WonderParts.time() - of.getOrDefault(who, -1000F);
        return s < 0 ? 1000 : s;
    }

    static float reaped(int who) {
        return since(reaped, who);
    }

    /** 0 let go, 1 holding, 2 blown out. */
    static int breath(int who) {
        return breath.getOrDefault(who, 0);
    }

    static float breathed(int who) {
        return since(breathed, who);
    }

    // ------------------------------------------------------------------ drawing

    private static final int BLUE = 0x4AA8FF, GOLD = 0xFFC23C, RED = 0xFF4A2A, IVORY = 0xFFE9B8, TEAL = 0x58E0C8, HARVEST = 0xFFB43C, SOULFIRE = 0x9CFFB0;
    private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || marks.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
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
            float left01 = k.left(part), t = 1 - left01, r = k.m.size();
            Vec3 at = k.at.get(0);
            switch (k.m.kind()) {
                case HOWL -> {
                    // drawn in: rings that close and arms that turn inwards
                    for (int i = 0; i < 3; i++) {
                        float q = (t + i / 3F) % 1;
                        WonderFx.ring(v, m, at, X, Z, r * (1 - q) + 0.1F, 0.05F, BLUE, 0.9F * q * Math.min(1, left01 * 3));
                    }
                    for (int i = 0; i < 6; i++) spiral(v, m, at, i * Math.PI / 3 + t * 5, r * (1 - 0.7F * t), BLUE, 0.8F * left01);
                }
                case BARK -> {
                    float s = Mth.sqrt(t);
                    WonderFx.ring(v, m, at, X, Z, r * s, 0.14F * left01 + 0.02F, RED, left01);
                    WonderFx.ring(v, m, at, left, up, r * 0.8F * s, 0.10F * left01 + 0.02F, GOLD, left01);
                    WonderFx.ring(v, m, at, left, up, r * 0.55F * s, 0.10F * left01 + 0.02F, BLUE, 0.8F * left01);
                    for (int i = 0; i < 12; i++) {
                        double a = i * Math.PI / 6 + 0.3, h = 0.35 + 0.3 * Math.sin(i * 2.4);
                        Vec3 d = new Vec3(Math.cos(a), h, Math.sin(a));
                        ShotFx.line(v, m, at.add(d.scale(r * 0.5 * s)), at.add(d.scale(r * s)), 0.06F, i % 3 == 0 ? BLUE : i % 3 == 1 ? GOLD : RED, 0, left01);
                    }
                }
                case FIELD -> clock(v, m, k, part);
                case SPLASH -> {
                    WonderFx.ring(v, m, at, left, up, (0.4F + 2.2F * r) * Mth.sqrt(t), 0.07F, 0xD8F2FF, 0.8F * left01);
                    WonderFx.ring(v, m, at, X, Z, (0.4F + 2.6F * r) * Mth.sqrt(t), 0.05F, 0x8CD0FF, 0.7F * left01);
                }
                case BREATH -> wind(v, m, mc, k, part);
                case PRISM -> {
                    for (int i = 0; i < 5; i++) {
                        WonderFx.ring(v, m, at, left, up, (r * Mth.sqrt(t)) * (1 - 0.13F * i), 0.07F, WonderWorks.COLOURS[4 - i], left01);
                        for (int j = 0; j < 2; j++) {
                            double a = (i + j * 5) * Math.PI / 5 + t * 0.6;
                            Vec3 d = left.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
                            ShotFx.line(v, m, at, at.add(d.scale(r * 1.3 * Mth.sqrt(t))), 0.10F, WonderWorks.COLOURS[i], 0.9F * left01, 0);
                        }
                    }
                }
                case SOUL -> {
                    Entity who = mc.level.getEntity(k.m.who());
                    if (who == null) continue;
                    Vec3 was = null;
                    for (int i = 0; i < 8; i++) {
                        Vec3 p = soul(at, who, part, Math.max(0, t - i * 0.05F));
                        if (was != null) ShotFx.line(v, m, was, p, 0.10F - 0.011F * i, i % 2 == 0 ? SOULFIRE : HARVEST, 0.8F - 0.1F * i, 0.7F - 0.1F * i);
                        was = p;
                    }
                }
                default -> { }
            }
        }
        buf.endBatch(RenderType.lightning());

        VertexConsumer g = buf.getBuffer(WonderParts.GLOW);
        for (Mark k : marks) {
            float l = k.left(part), t = 1 - l, r = k.m.size();
            Vec3 at = k.at.get(0);
            switch (k.m.kind()) {
                case HOWL -> ShotFx.spot(g, m, at, left, up, 0.4F + 0.8F * t, 0, BLUE, 0.8F * l + 0.2F);
                case BARK -> {
                    ShotFx.spot(g, m, at, left, up, r * (0.5F + 0.6F * t), 0, RED, l);
                    ShotFx.spot(g, m, at, left, up, r * 0.45F * l, 0, 0xFFF2D0, l);
                }
                case PRISM -> ShotFx.spot(g, m, at, left, up, r * (0.4F + 0.6F * t), 0, 0xFFFFFF, 0.9F * l * l);
                case SNOW -> {
                    Entity b = mc.level.getEntity(k.m.who());
                    if (b != null) ShotFx.spot(g, m, b.getPosition(part), left, up, 0.25F + 1.1F * (float) WonderWorks.size(k.far), 0, 0x8CD0FF, 0.45F);
                }
                case SOUL -> {
                    Entity who = mc.level.getEntity(k.m.who());
                    if (who != null) ShotFx.spot(g, m, soul(at, who, part, t), left, up, 0.42F, 0, SOULFIRE, 0.9F * Math.min(1, l * 4));
                }
                case FIELD -> ShotFx.spot(g, m, at.add(0, 0.15, 0), X.scale(1), Z, r * 0.9F, 0, IVORY, 0.12F * Math.min(1, l * 12));
                default -> { }
            }
        }
        buf.endBatch(WonderParts.GLOW);

        for (Mark k : marks) {
            if (k.m.kind() == CHAINS) for (Vec3 at : k.at) chains(pose, buf, mc, at, k, part);
            else if (k.m.kind() == SNOW) ball(pose, buf, mc, k, part, time);
        }
        buf.endBatch(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        buf.endBatch(RenderType.entityTranslucentEmissive(InventoryMenu.BLOCK_ATLAS));
        pose.popPose();
    }

    private static void spiral(VertexConsumer v, Matrix4f m, Vec3 at, double a, double r, int color, float strength) {
        Vec3 was = null;
        for (int i = 0; i <= 7; i++) {
            double q = 1 - i / 7.0, b = a + i * 0.24;
            Vec3 p = at.add(Math.cos(b) * r * q, 0.1 + 0.25 * i / 7.0, Math.sin(b) * r * q);
            if (was != null) ShotFx.line(v, m, was, p, 0.05F, color, strength * (i - 1) / 7F, strength * i / 7F);
            was = p;
        }
    }

    // --- Timekeeper: a clock on the ground, its hands running slower the longer it runs, under a glass of light

    private static void clock(VertexConsumer v, Matrix4f m, Mark k, float part) {
        float age = k.age + part, r = k.m.size(), born = Math.min(1, (age + (float) k.far) / 6), l = Math.min(1, (k.m.b() - age) / 14), on = born * Math.max(0, l);
        Vec3 c = k.at.get(0).add(0, 0.04, 0);
        r *= 0.3F + 0.7F * born;
        WonderFx.ring(v, m, c, X, Z, r, 0.06F, IVORY, 0.9F * on);
        WonderFx.ring(v, m, c, X, Z, r * 0.93F, 0.025F, TEAL, 0.8F * on);
        WonderFx.ring(v, m, c, X, Z, r * 0.12F, 0.04F, GOLD, 0.9F * on);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a));
            ShotFx.line(v, m, c.add(d.scale(r * (i % 3 == 0 ? 0.68 : 0.8))), c.add(d.scale(r * 0.9)), i % 3 == 0 ? 0.08F : 0.045F, i % 3 == 0 ? GOLD : IVORY, 0.9F * on, 0.9F * on);
        }
        // the second hand goes by jerks, one to a tick heard
        float clock = (age + (float) k.far) / 20, jerk = (float) Math.floor(clock) + Math.min(1, (clock % 1) * 7);
        hand(v, m, c, r * 0.84F, jerk * 0.52, 0.03F, 0xFF6A4A, on);
        hand(v, m, c, r * 0.72F, clock * 0.35 + 1, 0.06F, IVORY, on);
        hand(v, m, c, r * 0.48F, clock * 0.06 + 2.4, 0.09F, GOLD, on);
        // the glass: ribs that turn against the hands
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 - clock * 0.15;
            Vec3 was = null;
            for (int s = 0; s <= 6; s++) {
                double q = s / 6.0 * Math.PI / 2;
                Vec3 p = c.add(Math.cos(a) * Math.cos(q) * r, Math.sin(q) * r * 0.8, Math.sin(a) * Math.cos(q) * r);
                if (was != null) ShotFx.line(v, m, was, p, 0.018F, TEAL, 0.35F * on, 0.35F * on);
                was = p;
            }
        }
        // sand hanging in the air
        for (int i = 0; i < 14; i++) {
            double a = i * 2.4, q = r * (0.2 + 0.7 * ((i * 0.37) % 1)), h = 2.1 - (i * 0.29 + clock * 0.12) % 2.1;
            Vec3 p = c.add(Math.cos(a) * q, h, Math.sin(a) * q);
            ShotFx.line(v, m, p, p.add(0, 0.07, 0), 0.03F, GOLD, 0.8F * on, 0.8F * on);
        }
    }

    private static void hand(VertexConsumer v, Matrix4f m, Vec3 c, float r, double a, float wide, int color, float on) {
        Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a));
        ShotFx.line(v, m, c.add(d.scale(-r * 0.15)), c.add(d.scale(r)), wide, color, on, on);
    }

    // --- Inhale / Exhale

    private static void wind(VertexConsumer v, Matrix4f m, Minecraft mc, Mark k, float part) {
        Entity who = mc.level.getEntity(k.m.who());
        if (who == null) return;
        float age = k.age + part;
        if (k.m.a() == 1) {
            Vec3 eye = who.getEyePosition(part), look = who.getViewVector(part), mid = eye.add(look.scale(4.3)), x = WonderFx.across(look), y = x.cross(look);
            float fade = Math.min(1, (k.m.b() - age) / 10);
            // long arms at first, then a whirl round those it holds
            float reach = Math.max(1.5F, 9 - age * 0.55F);
            for (int i = 0; i < 9; i++) {
                double a = i * 2 * Math.PI / 9 + age * 0.28;
                Vec3 was = null;
                for (int s = 0; s <= 6; s++) {
                    double q = s / 6.0, b = a - q * 1.6, r = 0.5 + reach * 0.32 * q;
                    Vec3 p = mid.add(x.scale(Math.cos(b) * r)).add(y.scale(Math.sin(b) * r)).add(look.scale(reach * q * 0.8));
                    if (was != null) ShotFx.line(v, m, was, p, 0.035F, i % 3 == 0 ? 0xFFFFFF : 0x9CD8FF, 0.55F * fade * (float) (1 - q), 0.55F * fade * (float) (1 - q));
                    was = p;
                }
            }
            return;
        }
        Vec3 from = k.at.get(0), look = k.at.get(1).normalize(), x = WonderFx.across(look), y = x.cross(look);
        float l = k.left(part), out = (1 - l) * (k.m.size() > 0 ? 13 : 7);
        for (int i = 0; i < 4; i++) {
            float q = out - i * 1.3F;
            if (q > 0) WonderFx.ring(v, m, from.add(look.scale(q)), x, y, 0.4F + q * 0.24F, 0.09F, i % 2 == 0 ? 0xFFB070 : 0xFFFFFF, 0.85F * l);
        }
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5 + out * 0.12, r = 0.3 + 0.2 * out;
            Vec3 d = x.scale(Math.cos(a)).add(y.scale(Math.sin(a)));
            ShotFx.line(v, m, from.add(look.scale(Math.max(0, out - 3.5))).add(d.scale(r * 0.7)), from.add(look.scale(out)).add(d.scale(r)), 0.05F, 0xFFD0A0, 0, 0.8F * l);
        }
    }

    private static Vec3 soul(Vec3 from, Entity who, float part, float t) {
        Vec3 to = who.getEyePosition(part).add(who.getViewVector(part).scale(0.8)).add(0, -0.35, 0);
        return from.lerp(to, t * t).add(0.25 * Math.sin(t * 9), 1.1 * Math.sin(t * Math.PI), 0.25 * Math.cos(t * 9) - 0.25);
    }

    private static void ball(PoseStack pose, MultiBufferSource buf, Minecraft mc, Mark k, float part, float time) {
        Entity b = mc.level.getEntity(k.m.who());
        if (b == null) return;
        Vec3 at = b.getPosition(part), v = b.getDeltaMovement();
        float s = (float) WonderWorks.size(k.far + b.position().distanceTo(at));
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(-v.x, -v.z)));
        pose.mulPose(Axis.XP.rotation(-time * 0.55F));
        pose.scale(2 * s, 2 * s, 2 * s);           // drawn a block wide, s is half of what it should be
        WonderParts.part("snowball/ball", pose, buf, Math.max(LevelRenderer.getLightColor(mc.level, BlockPos.containing(at)), LightTexture.pack(9, 0)), false);
        pose.popPose();
    }

    private static void chains(PoseStack pose, MultiBufferSource buf, Minecraft mc, Vec3 at, Mark k, float part) {
        float age = k.age + part, up = Math.min(1, age / 3) * Math.min(1, (k.m.b() - age) / 5);
        int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(at.add(0, 0.5, 0)));
        for (int i = 0; i < 4; i++) {
            pose.pushPose();
            pose.translate(at.x, at.y - 1.25 * (1 - up), at.z);
            pose.mulPose(Axis.YP.rotationDegrees(45 + i * 90));
            pose.translate(0, 0, 0.72);
            pose.mulPose(Axis.XP.rotationDegrees(-26));
            WonderParts.part("trinity/chain", pose, buf, light, false);
            WonderParts.part("trinity/chain_glow", pose, buf, light, true);
            pose.popPose();
        }
    }
}
