package dev.nightblock;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Client: what WonderFeats's weapons leave in the world, drawn (0.120.0). Comes in by the same message as WonderFx's. */
final class WonderFeatsFx {
    private WonderFeatsFx() {}

    /** who: the call box, a: whose, b: ticks (0: taken down); at: its foot, where it came from. CALL who: the box, a: whose; at: from, to */
    static final int POST = 40, CALL = 41;
    /** who, a: hundredths of heat, b: 1 it fires, size: how far */
    static final int HEAT = 42;
    /** who, a: how many joints (0: gone); at: the head */
    static final int CRAWL = 43;
    /** who, a: how many drops, b: ticks, size: how wide; at: the place, the cloud, the gun. DROP at: from, to; b: ticks */
    static final int RAIN = 44, DROP = 45;
    /** who: the monster, a: the statue, b: ticks; at: where it stands, where it died. SHATTER who: the statue, a: 0 it crumbles, 1 it bursts */
    static final int GILD = 46, SHATTER = 47, GILDED = 48;
    /** who, a: the row, b: 0 beside the beat, 1 on it, 2 reloaded on it, 3 the row runs out. CHORD at: where, a: the row, b: ticks, size: how wide */
    static final int BEAT = 49, CHORD = 50;

    private static final class Mark {
        final Net.Wfx m;
        final List<Vec3> at;
        int age;
        Mark(Net.Wfx m) {
            this.m = m;
            at = m.at().stream().map(Vec3::new).toList();
        }
        float left(float part) {
            return Mth.clamp(1 - (age + part) / Math.max(1, m.b()), 0, 1);
        }
    }

    private static final class Box {
        final int owner;
        final Vec3 at, from;
        int left, age;
        float turn, want, rang = -1000;
        Box(Net.Wfx m) {
            owner = m.a();
            at = new Vec3(m.at().get(0));
            from = new Vec3(m.at().get(1));
            left = m.b();
            turn = want = (float) Math.atan2(at.x - from.x, at.z - from.z);
        }
    }

    private static final class Heat {
        int heat, quiet;
        float shown, range;
        boolean firing;
    }

    private static final class Worm {
        final List<Vec3> trail = new ArrayList<>();
        int size, quiet;
        float grown;
    }

    private static final class Statue {
        final Entity of;
        final Vec3 stands, died;
        final float yaw;
        int left, age;
        Statue(Entity of, Net.Wfx m) {
            this.of = of;
            stands = new Vec3(m.at().get(0));
            died = new Vec3(m.at().get(1));
            left = m.b();
            yaw = of.getYRot();
        }
    }

    /** A bit of gold on its way through the air. */
    private static final class Shard {
        Vec3 at, was, going;
        final float size, spin;
        int age;
        boolean down;
        Shard(Vec3 at, Vec3 going, float size, float spin) { this.at = was = at; this.going = going; this.size = size; this.spin = spin; }
    }

    private static final List<Mark> marks = new ArrayList<>();
    private static final Map<Integer, Box> boxes = new HashMap<>();
    private static final Map<Integer, Heat> heats = new HashMap<>();
    private static final Map<Integer, Worm> worms = new HashMap<>();
    private static final Map<Integer, Statue> statues = new HashMap<>();
    private static final List<Shard> shards = new ArrayList<>();
    private static final Map<Integer, Integer> rows = new HashMap<>();
    private static final Map<Integer, Float> struck = new HashMap<>(), missed = new HashMap<>(), gilded = new HashMap<>(), called = new HashMap<>();

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            Minecraft mc = Minecraft.getInstance();
            if (e.phase == TickEvent.Phase.END && !mc.isPaused()) tick(mc);
        });
        MinecraftForge.EVENT_BUS.addListener(WonderFeatsFx::render);
        MinecraftForge.EVENT_BUS.addListener(WonderFeatsFx::hud);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> clear());
    }

    private static void clear() {
        marks.clear();
        shards.clear();
        for (Map<?, ?> m : List.of(boxes, heats, worms, statues, rows, struck, missed, gilded, called)) m.clear();
    }

    static void on(Net.Wfx m) {
        Minecraft mc = Minecraft.getInstance();
        switch (m.kind()) {
            case POST -> {
                if (m.b() <= 0) boxes.remove(m.who());
                else boxes.put(m.who(), new Box(m));
            }
            case CALL -> {
                Box b = boxes.get(m.who());
                if (b != null) {
                    b.rang = WonderParts.time();
                    b.want = (float) Math.atan2(b.at.x - m.at().get(1).x, b.at.z - m.at().get(1).z);
                }
                called.put(m.a(), WonderParts.time());
                add(m);
            }
            case HEAT -> {
                Heat h = heats.computeIfAbsent(m.who(), k -> new Heat());
                h.heat = m.a();
                h.firing = m.b() == 1;
                h.range = m.size();
                h.quiet = 0;
            }
            case CRAWL -> {
                if (m.a() <= 0) {
                    worms.remove(m.who());
                    return;
                }
                Worm w = worms.computeIfAbsent(m.who(), k -> new Worm());
                w.size = m.a();
                w.quiet = 0;
                w.trail.add(0, new Vec3(m.at().get(0)));
                while (w.trail.size() > 40) w.trail.remove(w.trail.size() - 1);
            }
            case GILD -> {
                Entity of = mc.level.getEntity(m.who());
                if (of == null) return;
                statues.put(m.a(), new Statue(of, m));
                burst(new Vec3(m.at().get(1)).add(0, of.getBbHeight() * 0.5, 0), 8, 0.12, 0.35F);
            }
            case GILDED -> gilded.put(m.who(), WonderParts.time());
            case SHATTER -> {
                Statue s = statues.remove(m.who());
                Vec3 at = new Vec3(m.at().get(0));
                burst(at, m.a() == 0 ? 14 : 34, m.a() == 0 ? 0.09 : 0.42, m.a() == 0 ? 0.5F : 0.9F);
                if (m.a() == 1) add(m);
            }
            case BEAT -> {
                rows.put(m.who(), m.a());
                if (m.b() == 1 || m.b() == 2) struck.put(m.who(), WonderParts.time());
                if (m.b() == 0) missed.put(m.who(), WonderParts.time());
                if (mc.player != null && m.who() == mc.player.getId() && m.b() < 3) play(mc, m.b() == 0 ? "wonder_offbeat" : "wonder_onbeat", m.b() == 0 ? 0.35F : 0.5F, step(m.a()));
            }
            default -> add(m);
        }
    }

    private static void add(Net.Wfx m) {
        if (marks.size() > 200) marks.remove(0);
        marks.add(new Mark(m));
    }

    private static void burst(Vec3 at, int n, double hard, float size) {
        var r = Minecraft.getInstance().level.random;
        for (int i = 0; i < n && shards.size() < 300; i++) {
            Vec3 way = new Vec3(r.nextGaussian(), Math.abs(r.nextGaussian()) * 0.7 + 0.1, r.nextGaussian()).scale(hard * (0.4 + 0.6 * r.nextDouble()));
            shards.add(new Shard(at.add(r.nextGaussian() * 0.25, r.nextGaussian() * 0.35, r.nextGaussian() * 0.25), way, size * (0.4F + 0.7F * r.nextFloat()), r.nextFloat() * 40 - 20));
        }
    }

    // ------------------------------------------------------------------ what the guns show (WonderFeatsLooks)

    private static float since(Map<Integer, Float> of, int who) {
        float s = WonderParts.time() - of.getOrDefault(who, -1000F);
        return s < 0 ? 1000 : s;
    }

    static int boxes(int who) {
        int n = 0;
        for (Box b : boxes.values()) if (b.owner == who) n++;
        return n;
    }

    static float called(int who) {
        return since(called, who);
    }

    /** 0 cold, 1 a stream. */
    static float heat(int who) {
        Heat h = heats.get(who);
        return h == null ? 0 : h.shown;
    }

    static int worm(int who) {
        Worm w = worms.get(who);
        return w == null ? 0 : w.size;
    }

    static int statues() {
        return statues.size();
    }

    static float gilded(int who) {
        return since(gilded, who);
    }

    static int row(int who) {
        return rows.getOrDefault(who, 0);
    }

    static float struck(int who) {
        return since(struck, who);
    }

    /** Beats gone by, with the part of the next. */
    static float beats() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : (mc.level.getGameTime() % (WonderFeats.BEAT * 4096L) + mc.getFrameTime()) / WonderFeats.BEAT;
    }

    // ------------------------------------------------------------------ each tick

    private static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            clear();
            return;
        }
        marks.removeIf(k -> ++k.age > (k.m.kind() == SHATTER ? 10 : k.m.kind() == DROP ? k.m.b() + 8 : k.m.b()));
        boxes.values().removeIf(b -> {
            b.age++;
            return --b.left < -40;
        });
        heats.values().removeIf(h -> {
            h.shown += (h.heat / 100F - h.shown) * 0.5F;
            return ++h.quiet > 6;
        });
        worms.values().removeIf(w -> {
            w.grown += (w.size - w.grown) * 0.3F;
            return ++w.quiet > 6;
        });
        statues.values().removeIf(s -> {
            s.age++;
            return --s.left < -40;
        });
        shards.removeIf(s -> {
            s.was = s.at;
            if (!s.down) {
                Vec3 to = s.at.add(s.going);
                var hit = mc.level.clip(new ClipContext(s.at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
                if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
                    Vec3 n = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
                    to = hit.getLocation().add(n.scale(0.03));
                    s.going = s.going.subtract(n.scale(1.4 * s.going.dot(n))).scale(0.5);
                    if (s.going.lengthSqr() < 0.006) s.down = true;
                }
                s.at = to;
                s.going = s.going.add(0, -0.045, 0).scale(0.97);
            }
            return ++s.age > 46;
        });
        play(mc);
    }

    /** The beat, heard by the one who holds the Metronome; the longer the row, the more plays along. */
    private static void play(Minecraft mc) {
        if (!holding(mc, "metronome") || mc.level.getGameTime() % 5 != 0) return;
        long half = mc.level.getGameTime() / 5, beat = half / 2;
        int row = row(mc.player.getId());
        if (half % 2 == 1) {
            if (row >= 2) play(mc, "wonder_hat", 0.22F, 1);
            if (row >= 6 && beat % 2 == 1) play(mc, "wonder_bass", 0.4F, BASS[(int) (beat / 2 % BASS.length)]);
            return;
        }
        play(mc, "wonder_beat", 0.45F, beat % 4 == 0 ? 1.335F : 1);
        if (row >= 4) play(mc, "wonder_kick", 0.45F, 1);
        if (row >= 6 && beat % 2 == 0) play(mc, "wonder_bass", 0.45F, BASS[(int) (beat / 2 % BASS.length)]);
    }

    private static final float[] BASS = {1, 1, 1.189F, 1.335F, 1, 1, 0.891F, 0.891F}, STEPS = {1, 1.189F, 1.335F, 1.498F, 1.782F, 2};

    private static float step(int row) {
        return STEPS[Mth.clamp(row - 1, 0, STEPS.length - 1)];
    }

    private static void play(Minecraft mc, String key, float volume, float pitch) {
        var se = Sfx.event(key);
        if (se != null) mc.getSoundManager().play(SimpleSoundInstance.forUI(se, pitch, volume));
    }

    private static boolean holding(Minecraft mc, String id) {
        var held = mc.player.getMainHandItem();
        return held.hasTag() && ("nightblock:" + id).equals(held.getTag().getString("GunId"));
    }

    // ------------------------------------------------------------------ the beat on the screen

    private static void hud(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || mc.screen != null || !mc.options.getCameraType().isFirstPerson() || !holding(mc, "metronome")) return;
        GuiGraphics g = e.getGuiGraphics();
        int W = g.guiWidth(), H = g.guiHeight(), who = mc.player.getId(), row = row(who);
        float beat = beats(), to = beat % 1, hit = Math.max(0, 1 - struck(who) / 6), miss = Math.max(0, 1 - since(missed, who) / 6);
        int color = miss > 0 ? 0xFF6A5A : row >= 4 ? 0xFFD24A : 0xF4E6C0;
        // two bars that meet round the crosshair on the beat, and stay lit while a shot still counts
        boolean open = to <= 0.21F || to >= 0.79F;
        float far = 9 + 34 * (1 - to);
        for (int s = -1; s <= 1; s += 2) {
            bar(g, W / 2F + s * far, H / 2F, 7, color, 0.25F + 0.6F * to);
            bar(g, W / 2F + s * (far + 34), H / 2F, 5, color, 0.22F * to);
            bar(g, W / 2F + s * 9, H / 2F, 9, open ? 0xFFFFFF : color, (open ? 0.85F : 0.25F) + hit);
        }
        // the row: a pip for each, under it
        int most = 8, x = W / 2 - most * 5 / 2;
        for (int i = 0; i < most; i++) g.fill(x + i * 5, H / 2 + 15, x + i * 5 + 3, H / 2 + (i < row ? 18 : 16), i < row ? i >= 3 ? 0xF0FFD24A : 0xE0F4E6C0 : 0x50F4E6C0);
    }

    private static void bar(GuiGraphics g, float x, float y, int half, int color, float strength) {
        int a = Math.round(255 * Mth.clamp(strength, 0, 1));
        if (a < 8) return;
        g.fill(Math.round(x), Math.round(y) - half, Math.round(x) + 1, Math.round(y) + half + 1, a << 24 | color);
    }

    // ------------------------------------------------------------------ in the world

    private static final int LINE = 0x5CFF8A, BRASS = 0xFFC060, TEAL = 0x38D8E8, STORM = 0x7AB8FF, GOLD = 0xFFC840, PALE = 0xFFF2B8;
    static final int[] CORDS = {0xFF4A3C, 0x5CFF8A, 0x4AA8FF};
    private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);
    private static final RenderType GILT = RenderType.entityCutoutNoCull(new ResourceLocation(Nightblock.MODID, "textures/misc/wonder_gilt.png"));

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (marks.isEmpty() && boxes.isEmpty() && heats.isEmpty() && worms.isEmpty() && statues.isEmpty() && shards.isEmpty()) return;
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

        // solid things first
        for (Box b : boxes.values()) box(pose, buf, mc, b, part);
        for (Worm w : worms.values()) worm(pose, buf, mc, w, part, time);
        for (Shard s : shards) shard(pose, buf, mc, s, part);
        buf.endBatch(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        buf.endBatch(RenderType.entityTranslucentEmissive(InventoryMenu.BLOCK_ATLAS));
        for (Statue s : statues.values()) statue(pose, buf, mc, s, part);
        buf.endBatch(GILT);

        VertexConsumer smoke = buf.getBuffer(WonderParts.SMOKE);
        for (Mark k : marks) if (k.m.kind() == RAIN) cloud(smoke, m, k, part, left, up);
        buf.endBatch(WonderParts.SMOKE);

        VertexConsumer v = buf.getBuffer(RenderType.lightning());
        for (Mark k : marks) {
            float l = k.left(part), t = 1 - l, r = k.m.size();
            Vec3 at = k.at.get(0);
            switch (k.m.kind()) {
                case CALL -> {
                    Vec3 to = k.at.get(1);
                    ShotFx.line(v, m, at, to, 0.05F, LINE, 0.9F * l, 0.5F * l);
                    ShotFx.line(v, m, at, to, 0.016F, 0xFFFFFF, l, l);
                    Vec3 way = to.subtract(at).normalize(), x = WonderFx.across(way), y = x.cross(way);
                    for (int i = 0; i < 3; i++) WonderFx.ring(v, m, at.add(way.scale(0.2 + i * 0.35)), x, y, 0.12F + 0.5F * t + 0.1F * i, 0.03F, LINE, 0.7F * l);
                }
                case RAIN -> place(v, m, k, part);
                case DROP -> {
                    Vec3 to = k.at.get(1);
                    float q = (k.age + part) / Math.max(1, k.m.b());
                    if (q < 1) {
                        Vec3 now = at.lerp(to, q * (0.55 + 0.45 * q));
                        ShotFx.line(v, m, now.add(0, 1.3, 0), now, 0.07F, STORM, 0, 0.9F);
                        ShotFx.line(v, m, now.add(0, 0.4, 0), now, 0.03F, 0xFFFFFF, 0, 1);
                    } else {
                        float s = Math.min(1, (k.age + part - k.m.b()) / 8);
                        Vec3 low = to.add(0, 0.06, 0);
                        WonderFx.ring(v, m, low, X, Z, r * Mth.sqrt(s), 0.09F * (1 - s) + 0.01F, TEAL, 1 - s);
                        WonderFx.ring(v, m, low, X, Z, r * 0.55F * Mth.sqrt(s), 0.05F, 0xFFFFFF, 0.7F * (1 - s));
                        // a crown of water
                        for (int i = 0; i < 9; i++) {
                            double a = i * 2 * Math.PI / 9 + to.x;
                            Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a));
                            double h = 1.1 * Math.sin(Math.PI * Math.min(1, s * 1.1));
                            ShotFx.line(v, m, low.add(d.scale(0.25 + 0.6 * s)), low.add(d.scale(0.4 + 1.0 * s)).add(0, h, 0), 0.05F, STORM, 0.8F * (1 - s), 0.2F * (1 - s));
                        }
                    }
                }
                case SHATTER -> {
                    float s = Mth.sqrt(Math.min(1, (k.age + part) / 10)), f = 1 - s;
                    WonderFx.ring(v, m, at, left, up, 3.2F * s, 0.12F * f + 0.02F, GOLD, f);
                    for (int i = 0; i < 14; i++) {
                        double a = i * 2.4, h = 0.9 * Math.sin(i * 1.7);
                        Vec3 d = new Vec3(Math.cos(a), h, Math.sin(a)).normalize();
                        ShotFx.line(v, m, at.add(d.scale(3.4 * s - 0.6)), at.add(d.scale(3.4 * s)), 0.05F, i % 3 == 0 ? 0xFFFFFF : GOLD, 0, f);
                    }
                }
                case CHORD -> {
                    // rings one inside the other like a struck string's, and notes that fly up
                    for (int i = 0; i < 3; i++) {
                        float q = Mth.clamp(t * 1.4F - i * 0.18F, 0, 1);
                        if (q > 0) WonderFx.ring(v, m, at, X, Z, r * q, 0.06F, i == 0 ? GOLD : i == 1 ? 0xFF7ABF : 0x7AD0FF, l);
                    }
                    for (int i = 0; i < 5; i++) {
                        double a = i * 1.257 + k.m.a(), q = r * 0.75 * t;
                        note(v, m, at.add(Math.cos(a) * q, 0.4 + 1.5 * t + 0.2 * Math.sin(i * 3), Math.sin(a) * q), left, up, 0.32F, i % 2 == 0 ? GOLD : 0xFF7ABF, l);
                    }
                }
                default -> { }
            }
        }
        for (Box b : boxes.values()) cord(v, m, mc, b, part, time);
        for (Map.Entry<Integer, Heat> h : heats.entrySet()) stream(v, m, mc, h.getKey(), h.getValue(), part, time);
        for (Statue s : statues.values()) if (s.age < 14) {
            // the gold climbs up it
            float q = (s.age + part) / 14, w = s.of.getBbWidth() * 0.75F;
            WonderFx.ring(v, m, s.stands.add(0, s.of.getBbHeight() * q, 0), X, Z, w, 0.07F, PALE, 1 - q * q);
            WonderFx.ring(v, m, s.stands.add(0, s.of.getBbHeight() * q * 0.7, 0), X, Z, w * 1.15F, 0.04F, GOLD, 1 - q);
        }
        buf.endBatch(RenderType.lightning());

        VertexConsumer g = buf.getBuffer(WonderParts.GLOW);
        for (Mark k : marks) {
            float l = k.left(part), t = 1 - l;
            Vec3 at = k.at.get(0);
            switch (k.m.kind()) {
                case CALL -> {
                    ShotFx.spot(g, m, at, left, up, 0.35F + 0.3F * l, 0, LINE, l);
                    ShotFx.spot(g, m, k.at.get(1), left, up, 0.4F * l, 0, LINE, 0.8F * l);
                }
                case RAIN -> {
                    float q = (k.age + part) / WonderFeats.CLOUD;
                    if (q < 1) {
                        // the shot goes up in a bow and comes to nothing where the cloud will be
                        for (int i = 0; i < 4; i++) ShotFx.spot(g, m, lob(k, Math.max(0, q - i * 0.05F)), left, up, 0.32F - 0.06F * i, 0, i == 0 ? 0xFFFFFF : STORM, 0.9F - 0.2F * i);
                    }
                    int flick = (k.age * 7 + (int) at.x) % 13;
                    if (q > 0.8F && flick < 2) ShotFx.spot(g, m, k.at.get(1).add(Math.sin(k.age * 2.1), 0, Math.cos(k.age * 1.7)), left, up, 1.7F, 0, 0xBFE4FF, 0.8F);
                }
                case DROP -> {
                    float q = (k.age + part) / Math.max(1, k.m.b());
                    if (q < 1) ShotFx.spot(g, m, at.lerp(k.at.get(1), q * (0.55 + 0.45 * q)), left, up, 0.3F, 0, TEAL, 0.9F);
                    else ShotFx.spot(g, m, k.at.get(1).add(0, 0.25, 0), left, up, 1.3F, 0, STORM, 0.8F * Math.max(0, 1 - (q - 1) * k.m.b() / 5));
                }
                case SHATTER -> ShotFx.spot(g, m, at, left, up, 1.9F, 0, GOLD, Math.max(0, 1 - (k.age + part) / 6));
                case CHORD -> ShotFx.spot(g, m, at, left, up, 1.4F * l, 0, GOLD, 0.8F * l);
                default -> { }
            }
        }
        for (Box b : boxes.values()) {
            float ring = Math.max(0, 1 - Math.max(0, time - b.rang) / 6);
            ShotFx.spot(g, m, b.at.add(0, 1.62, 0), left, up, 0.2F + 0.2F * ring, 0, b.left < 100 && b.age / 5 % 2 == 0 ? 0xFF5A3C : LINE, 0.6F + 0.4F * ring);
        }
        for (Statue s : statues.values()) {
            // it glints
            float q = (time * 0.05F + s.stands.toVector3f().x * 0.37F) % 1;
            if (q < 0) q += 1;
            double a = Math.floor(time * 0.05F) * 2.4 + s.stands.z;
            Vec3 at = s.stands.add(Math.cos(a) * s.of.getBbWidth() * 0.5, s.of.getBbHeight() * (0.35 + 0.5 * Math.abs(Math.sin(a * 1.3))), Math.sin(a) * s.of.getBbWidth() * 0.5);
            float k = (float) Math.sin(Math.PI * q);
            ShotFx.quad(g, m, at, left.scale(0.42 * k), up.scale(0.05), PALE, k);
            ShotFx.quad(g, m, at, left.scale(0.05), up.scale(0.42 * k), PALE, k);
        }
        for (Map.Entry<Integer, Heat> h : heats.entrySet()) flare(g, m, mc, h.getKey(), h.getValue(), part, time, left, up);
        for (Worm w : worms.values()) {
            Vec3 at = along(w, part, 0);
            ShotFx.spot(g, m, at, left, up, 0.55F, 0, 0xFF5A20, 0.4F);
        }
        buf.endBatch(WonderParts.GLOW);
        pose.popPose();
    }

    // --- Switchboard

    private static void box(PoseStack pose, MultiBufferSource buf, Minecraft mc, Box b, float part) {
        float age = b.age + part, born = Math.min(1, age / 5), gone = Mth.clamp((b.left - part) / 8, 0, 1), ring = WonderParts.time() - b.rang;
        float d = Mth.wrapDegrees((b.want - b.turn) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
        b.turn += d * 0.2F;
        int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(b.at.add(0, 0.6, 0)));
        pose.pushPose();
        pose.translate(b.at.x, b.at.y, b.at.z);
        float s = (born + 0.25F * Mth.sin(born * Mth.PI)) * gone;
        pose.scale(s, s, s);
        pose.mulPose(Axis.YP.rotation(b.turn));
        WonderParts.part("switchboard/post", pose, buf, light, false);
        pose.pushPose();
        pose.translate(0, 1.28, 0);
        if (ring >= 0 && ring < 8) pose.mulPose(Axis.XP.rotationDegrees(-7 * (float) Math.exp(-ring / 2)));
        WonderParts.part("switchboard/horn", pose, buf, light, false);
        pose.popPose();
        for (int i = -1; i <= 1; i += 2) {
            pose.pushPose();
            pose.translate(i * 3.2 / 16, 24.2 / 16, 0);
            if (ring >= 0 && ring < 12) pose.mulPose(Axis.ZP.rotationDegrees(16 * Mth.sin(ring * 4) * (float) Math.exp(-ring / 5)));
            WonderParts.part("switchboard/bell", pose, buf, light, false);
            pose.popPose();
        }
        pose.popPose();
    }

    /** Where someone's gun is, near enough. */
    private static Vec3 gun(Minecraft mc, Entity who, float part, double ahead) {
        Vec3 look = who.getViewVector(part), side = WonderFx.across(look);
        boolean me = who == mc.player && mc.options.getCameraType().isFirstPerson();
        return who.getEyePosition(part).add(look.scale(ahead)).add(side.scale(me ? 0.22 : 0.3)).add(0, me ? -0.2 : -0.35, 0);
    }

    /** The cord from the gun to a box: it hangs, and every shot runs along it. */
    private static void cord(VertexConsumer v, Matrix4f m, Minecraft mc, Box b, float part, float time) {
        Entity who = mc.level.getEntity(b.owner);
        if (who == null || who instanceof LivingEntity l && !(l.getMainHandItem().hasTag() && "nightblock:switchboard".equals(l.getMainHandItem().getTag().getString("GunId")))) return;
        Vec3 from = gun(mc, who, part, 0.9), to = b.at.add(0, 0.55, 0);
        double far = from.distanceTo(to), sag = Math.min(1.4, far * 0.12);
        int n = 14, color = CORDS[Math.floorMod(b.owner + (int) Math.round(b.at.x * 7 + b.at.z * 3), 3)];
        float ring = time - b.rang, fade = Math.min(1, (b.age + part) / 6) * Mth.clamp((b.left - part) / 8, 0, 1);
        Vec3 was = from;
        for (int i = 1; i <= n; i++) {
            double q = i / (double) n;
            Vec3 p = from.lerp(to, q).add(0, -sag * 4 * q * (1 - q), 0);
            ShotFx.line(v, m, was, p, 0.028F, color, 0.45F * fade, 0.45F * fade);
            if (ring >= 0 && ring < 5) {
                float near = Math.max(0, 1 - Math.abs((float) q - ring / 4) * 5);
                if (near > 0) ShotFx.line(v, m, was, p, 0.07F, 0xFFFFFF, near, near);
            }
            was = p;
        }
    }

    // --- Overclock

    private static final int[] HOT = {0x2AA8FF, 0x8A5CFF, 0xFF4AC0, 0xFFF4FF};

    /** From blue through violet and pink to white. */
    static int hot(float k) {
        float f = Mth.clamp(k, 0, 1) * (HOT.length - 1);
        int i = Math.min(HOT.length - 2, (int) f), a = HOT[i], b = HOT[i + 1], out = 0;
        for (int sh = 16; sh >= 0; sh -= 8) out |= Math.round(Mth.lerp(f - i, a >> sh & 255, b >> sh & 255)) << sh;
        return out;
    }

    private static Vec3[] line(Minecraft mc, Entity who, Heat h, float part) {
        Vec3 eye = who.getEyePosition(part), look = who.getViewVector(part);
        Vec3 end = mc.level.clip(new ClipContext(eye, eye.add(look.scale(h.range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who)).getLocation();
        return new Vec3[] {gun(mc, who, part, 1.35), end};
    }

    private static void stream(VertexConsumer v, Matrix4f m, Minecraft mc, int id, Heat h, float part, float time) {
        Entity who = mc.level.getEntity(id);
        float k = Mth.clamp((h.shown - 0.25F) / 0.75F, 0, 1);
        if (who == null || !h.firing || k <= 0) return;
        Vec3[] l = line(mc, who, h, part);
        Vec3 way = l[1].subtract(l[0]);
        double far = way.length();
        if (far < 0.2) return;
        way = way.scale(1 / far);
        Vec3 x = WonderFx.across(way), y = x.cross(way);
        int color = hot(k * 0.9F);
        float beat = 0.85F + 0.15F * Mth.sin(time * 2.7F);
        if (k < 0.5F) {
            // not yet one: dashes that crowd closer
            double step = 5 - 7 * k, run = time * 2.6 % step;
            for (double s = run; s < far; s += step) ShotFx.line(v, m, l[0].add(way.scale(s)), l[0].add(way.scale(Math.min(far, s + 1 + 4 * k))), 0.04F + 0.05F * k, color, 0.2F, 0.95F);
        }
        float body = Mth.clamp((k - 0.25F) * 1.6F, 0, 1);
        ShotFx.line(v, m, l[0], l[1], 0.05F + 0.13F * k * beat, color, 0.55F * body, 0.75F * body);
        ShotFx.line(v, m, l[0], l[1], 0.015F + 0.05F * k * beat, 0xFFFFFF, body, body);
        // coils that run along it, tighter the hotter
        for (int c = 0; c < 2; c++) {
            Vec3 was = null;
            for (int i = 0; i <= 46; i++) {
                double s = i * Math.min(far, 14) / 46, a = s * (1.6 + 1.6 * k) - time * (0.8 + 1.4 * k) + c * Math.PI, r = (0.05 + 0.13 * k) * Math.min(1, s * 0.9);
                Vec3 p = l[0].add(way.scale(s)).add(x.scale(Math.cos(a) * r)).add(y.scale(Math.sin(a) * r));
                if (was != null) ShotFx.line(v, m, was, p, 0.018F, hot(k * 0.9F + 0.15F * c), 0.8F * k, 0.8F * k * (1 - i / 60F));
                was = p;
            }
        }
        for (int i = 0; i < 7; i++) {
            double a = i * 2.4 + Math.floor(time) * 1.7;
            Vec3 d = x.scale(Math.cos(a)).add(y.scale(Math.sin(a))).subtract(way.scale(0.7));
            ShotFx.line(v, m, l[1], l[1].add(d.scale(0.3 + 0.7 * k * ((i * 0.37 + time * 0.31) % 1))), 0.03F, i % 2 == 0 ? 0xFFFFFF : color, k, 0);
        }
    }

    private static void flare(VertexConsumer g, Matrix4f m, Minecraft mc, int id, Heat h, float part, float time, Vec3 left, Vec3 up) {
        Entity who = mc.level.getEntity(id);
        float k = Mth.clamp((h.shown - 0.25F) / 0.75F, 0, 1);
        if (who == null || !h.firing || k <= 0) return;
        Vec3[] l = line(mc, who, h, part);
        ShotFx.spot(g, m, l[1].lerp(l[0], 0.01), left, up, 0.35F + 0.9F * k + 0.1F * Mth.sin(time * 3), 0, hot(k * 0.8F), 0.9F * k);
        ShotFx.spot(g, m, l[0], left, up, 0.08F + 0.12F * k, 0, hot(k), 0.8F * k);
    }

    // --- Centipede

    /** A place on it, so far behind the head. */
    private static Vec3 along(Worm w, float part, double back) {
        List<Vec3> t = w.trail;
        if (t.size() < 2) return t.get(0);
        back += t.get(0).distanceTo(t.get(1)) * (1 - Math.min(1, part + w.quiet - 1 < 0 ? part : part + w.quiet - 1));
        for (int i = 0; i + 1 < t.size(); i++) {
            double d = t.get(i).distanceTo(t.get(i + 1));
            if (back <= d) return d < 1.0E-4 ? t.get(i) : t.get(i).lerp(t.get(i + 1), back / d);
            back -= d;
        }
        return t.get(t.size() - 1);
    }

    private static void worm(PoseStack pose, MultiBufferSource buf, Minecraft mc, Worm w, float part, float time) {
        double length = 0;
        for (int i = 0; i + 1 < w.trail.size(); i++) length += w.trail.get(i).distanceTo(w.trail.get(i + 1));
        int n = (int) Math.min(w.grown + 0.99F, length / WonderFeats.GAP);
        for (int i = 0; i <= n; i++) {
            double back = i * WonderFeats.GAP;
            Vec3 at = along(w, part, back), ahead = along(w, part, Math.max(0, back - 0.35)), behind = along(w, part, back + 0.35), way = ahead.subtract(behind);
            if (way.lengthSqr() < 1.0E-6) continue;
            way = way.normalize();
            // it grows thinner towards the tail
            float size = i == 0 ? 1.1F : (1 - 0.45F * i / Math.max(6, n)) * (i % 2 == 0 ? 1 : 0.94F);
            int light = Math.max(LevelRenderer.getLightColor(mc.level, BlockPos.containing(at)), LightTexture.pack(8, 0));
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(-way.x, -way.z)));
            pose.mulPose(Axis.XP.rotation((float) Math.asin(Mth.clamp(way.y, -1, 1))));
            pose.scale(size, size, size);
            if (i == 0) {
                WonderParts.part("centipede/head", pose, buf, light, false);
                WonderParts.part("centipede/head_eyes", pose, buf, light, true);
                for (int s = -1; s <= 1; s += 2) {
                    pose.pushPose();
                    pose.translate(s * 2.2 / 16, -0.6 / 16, -4.6 / 16);
                    pose.mulPose(Axis.YP.rotationDegrees(s * (12 + 22 * Math.abs(Mth.sin(time * 0.9F)))));
                    pose.scale(s, 1, 1);
                    WonderParts.part("centipede/jaw", pose, buf, light, RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS), 1, 1, 1, false);
                    pose.popPose();
                }
            } else {
                WonderParts.part("centipede/joint", pose, buf, light, false);
                if (i % 3 == 1) WonderParts.part("centipede/joint_glow", pose, buf, light, true);
                for (int s = -1; s <= 1; s += 2) {
                    pose.pushPose();
                    pose.translate(s * 2.6 / 16, -0.8 / 16, 0);
                    pose.mulPose(Axis.YP.rotationDegrees(26 * Mth.sin(time * 1.5F - i * 0.9F + (s > 0 ? Mth.PI : 0))));
                    pose.scale(s, 1, 1);
                    WonderParts.part("centipede/leg", pose, buf, light, RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS), 1, 1, 1, false);
                    pose.popPose();
                }
            }
            pose.popPose();
        }
    }

    // --- Rainmaker

    private static Vec3 lob(Mark k, float q) {
        Vec3 from = k.at.get(2), to = k.at.get(1);
        return from.lerp(to, q).add(0, 3.5 * 4 * q * (1 - q) * 0.6, 0);
    }

    private static void cloud(VertexConsumer v, Matrix4f m, Mark k, float part, Vec3 left, Vec3 up) {
        float age = k.age + part, in = Mth.clamp((age - WonderFeats.CLOUD + 8) / 8, 0, 1), out = Mth.clamp((k.m.b() - age) / 8, 0, 1), on = in * out, r = k.m.size();
        if (on <= 0) return;
        Vec3 c = k.at.get(1);
        for (int i = 0; i < 13; i++) {
            double a = i * 2.4 + age * 0.02, q = r * 0.95 * Math.sqrt(i / 13.0) * (0.4 + 0.6 * in);
            Vec3 at = c.add(Math.cos(a) * q, 0.2 * Math.sin(i * 1.9) + 0.35 * (1 - i / 13.0), Math.sin(a) * q);
            float s = (1.5F - 0.5F * i / 13F) * (0.5F + 0.5F * in), shade = 0.30F + 0.16F * (i % 3);
            Vec3 x = left.scale(s), y = up.scale(s * 0.8);
            for (int j = 0; j < 4; j++) {
                int u = j == 1 || j == 2 ? 1 : 0, w = j >= 2 ? 1 : 0;
                Vec3 p = at.add(x.scale(1 - u * 2)).add(y.scale(w * 2 - 1));
                v.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(shade * 0.85F, shade * 0.95F, shade * 1.2F, 0.85F * on).uv(u, 1 - w).overlayCoords(OverlayTexture.NO_OVERLAY)
                        .uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
            }
        }
    }

    private static void place(VertexConsumer v, Matrix4f m, Mark k, float part) {
        float age = k.age + part, q = Math.min(1, age / WonderFeats.CLOUD), fade = Mth.clamp((k.m.b() - age) / 8, 0, 1), r = k.m.size();
        Vec3 c = k.at.get(0).add(0, 0.05, 0);
        WonderFx.ring(v, m, c, X, Z, r, 0.05F, STORM, 0.75F * fade);
        // a ring that closes until it starts
        if (q < 1) WonderFx.ring(v, m, c, X, Z, r * (1 - q) + 0.05F, 0.05F, 0xFFFFFF, 0.8F * q);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + age * 0.03;
            Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a));
            ShotFx.line(v, m, c.add(d.scale(r * 0.86)), c.add(d.scale(r * 1.1)), 0.05F, TEAL, 0.8F * fade, 0.8F * fade);
        }
        // thin rain all the while
        if (q < 1) return;
        double tall = k.at.get(1).y - c.y;
        for (int i = 0; i < 34; i++) {
            double a = i * 2.4, w = r * Math.sqrt((i + 0.5) / 34), s = ((age * 0.13 + i * 0.37) % 1);
            Vec3 p = c.add(Math.cos(a) * w, tall * (1 - s), Math.sin(a) * w);
            ShotFx.line(v, m, p.add(0, 0.7, 0), p, 0.014F, 0xBFE0FF, 0, 0.5F * fade);
        }
    }

    // --- Midas Touch

    private static void statue(PoseStack pose, MultiBufferSource buf, Minecraft mc, Statue s, float part) {
        double fall = Math.max(0, s.died.y - s.stands.y - 0.04 * (s.age + part) * (s.age + part));
        Entity of = s.of;
        // as it was when it died, for good
        of.setYRot(s.yaw);
        if (of instanceof LivingEntity l) {
            l.deathTime = 0;
            l.hurtTime = 0;
            l.yBodyRotO = l.yBodyRot;
            l.yHeadRotO = l.yHeadRot;
            l.xRotO = l.getXRot();
        }
        var all = mc.getEntityRenderDispatcher();
        int light = Math.max(LevelRenderer.getLightColor(mc.level, BlockPos.containing(s.stands.add(0, 0.8, 0))), LightTexture.pack(9, 0));
        // about to go: it trembles
        double shake = s.left < 40 ? 0.02 * Math.sin((s.age + part) * 3.1) : 0;
        MultiBufferSource gilt = type -> type.format() == DefaultVertexFormat.NEW_ENTITY ? new Gilt(buf.getBuffer(GILT)) : NOTHING;
        all.setRenderShadow(false);
        try {
            all.render(of, s.stands.x + shake, s.stands.y + fall, s.stands.z, s.yaw, 1, pose, gilt, light);
        } catch (RuntimeException e) {
            s.left = -100;        // some other mod's monster that cannot be drawn like this
        } finally {
            all.setRenderShadow(!mc.options.entityShadows().get() ? false : true);
        }
    }

    /** Whatever is drawn into it comes out of gold. */
    private record Gilt(VertexConsumer to) implements VertexConsumer {
        @Override public VertexConsumer vertex(double x, double y, double z) { to.vertex(x, y, z); return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) { to.color(255, 255, 255, 255); return this; }
        @Override public VertexConsumer uv(float u, float v) { to.uv(u, v); return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { to.overlayCoords(0, 10); return this; }
        @Override public VertexConsumer uv2(int u, int v) { to.uv2(u, v); return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { to.normal(x, y, z); return this; }
        @Override public void endVertex() { to.endVertex(); }
        @Override public void defaultColor(int r, int g, int b, int a) { }
        @Override public void unsetDefaultColor() { }
    }

    private static final VertexConsumer NOTHING = new VertexConsumer() {
        @Override public VertexConsumer vertex(double x, double y, double z) { return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer uv(float u, float v) { return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
        @Override public VertexConsumer uv2(int u, int v) { return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { return this; }
        @Override public void endVertex() { }
        @Override public void defaultColor(int r, int g, int b, int a) { }
        @Override public void unsetDefaultColor() { }
    };

    private static void shard(PoseStack pose, MultiBufferSource buf, Minecraft mc, Shard s, float part) {
        Vec3 at = s.was.lerp(s.at, part);
        float k = s.size * Math.min(1, (46 - s.age - part) / 10);
        if (k <= 0) return;
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        float turn = s.down ? 0 : (s.age + part) * s.spin;
        pose.mulPose(Axis.YP.rotationDegrees(turn + s.spin * 9));
        pose.mulPose(Axis.XP.rotationDegrees(turn * 1.3F + s.spin * 5));
        pose.scale(k, k, k);
        WonderParts.part("midas_touch/shard", pose, buf, Math.max(LevelRenderer.getLightColor(mc.level, BlockPos.containing(at)), LightTexture.pack(10, 0)), false);
        pose.popPose();
    }

    // --- Metronome

    /** An eighth note, facing whoever looks. */
    private static void note(VertexConsumer v, Matrix4f m, Vec3 at, Vec3 left, Vec3 up, float s, int color, float strength) {
        Vec3 r = left.scale(-1);
        ShotFx.line(v, m, at.add(r.scale(-0.35 * s)), at.add(r.scale(0.12 * s)).add(up.scale(0.12 * s)), 0.16F * s, color, strength, strength);
        ShotFx.line(v, m, at.add(r.scale(0.12 * s)), at.add(r.scale(0.12 * s)).add(up.scale(s)), 0.04F * s + 0.005F, color, strength, strength);
        ShotFx.line(v, m, at.add(r.scale(0.12 * s)).add(up.scale(s)), at.add(r.scale(0.5 * s)).add(up.scale(0.62 * s)), 0.08F * s, color, strength, 0.4F * strength);
    }
}
