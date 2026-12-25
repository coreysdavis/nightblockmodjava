package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Client: what WonderActs's weapons leave in the world, drawn. Comes in by the same message as WonderFx's. */
final class WonderActsFx {
    private WonderActsFx() {}

    /** who: the monster, a: who made it so, b: ticks, size: how far it is glass (1: the core shows). CRACK a: cracks; SHATTER size: how wide */
    static final int GLASS = 80, CRACK = 81, SHATTER = 82;
    /** who: the monster, a: whom it owes, b: ticks since the first shot, size: the sum; at: it, (interest a second, shots, 0) */
    static final int BILL = 83;
    /** PAID who, size: the sum; at: where the stamp comes down. HEIR at: from, to */
    static final int PAID = 84, HEIR = 85;
    /** who: the puppet, a: whose, b: ticks (0: cut); at: the spot. JERK who */
    static final int STRINGS = 86, JERK = 87;
    /** who: the box, a: whose, b: ticks (0: it folds), size: rounds; at: where, a point it looks to. VOLLEY a: rounds left; at: from, to */
    static final int BOX = 88, VOLLEY = 89;
    /** who, a: whose; at: where, how fast. WALL b: ticks (0: nothing to stand on); at: each block. POP a: which block, size: how wide */
    static final int LOB = 90, WALL = 91, POP = 92;
    /** who: the monster, a: whose, b: ticks (0: let go, a: 1 by a hit). HUSH who: the shooter, a: how many, size: how wide */
    static final int CELL = 93, HUSH = 94;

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

    private static final class Coat {
        int owner, left, cracks, age;
        float k, shown;
    }

    private static final class Bill {
        int owner, shots, age, fresh;
        float sum, rate;
    }

    private static final class Strung {
        final int owner;
        final Vec3 home;
        int left, age, jerk = 100;
        Strung(int owner, Vec3 home) { this.owner = owner; this.home = home; }
    }

    private static final class Box {
        final int owner;
        final Vec3 at;
        final float yaw;
        int left, age, rounds, shot = 100;
        float aim, was, pitch;
        Box(int owner, Vec3 at, float yaw) { this.owner = owner; this.at = at; this.yaw = aim = was = yaw; }
    }

    private static final class Lob {
        Vec3 at, was, going;
        int age;
        Lob(Vec3 at, Vec3 going) { this.at = was = at; this.going = going; }
    }

    private static final class Wall {
        final int owner;
        final List<Vec3> at;
        final boolean[] gone;
        final float yaw;
        int left, age;
        Wall(int owner, List<Vec3> at, float yaw, int left) { this.owner = owner; this.at = at; this.yaw = yaw; this.left = left; gone = new boolean[at.size()]; }
    }

    private static final class Cell {
        final int owner;
        final Vec3 at;
        int left, age;
        Cell(int owner, Vec3 at, int left) { this.owner = owner; this.at = at; this.left = left; }
    }

    private static final List<Mark> marks = new ArrayList<>();
    private static final Map<Integer, Coat> coats = new HashMap<>();
    private static final Map<Integer, Bill> bills = new HashMap<>();
    private static final Map<Integer, Strung> strung = new HashMap<>();
    private static final Map<Integer, Box> boxes = new HashMap<>();
    private static final Map<Integer, Lob> lobs = new HashMap<>();
    private static final Map<Integer, Wall> walls = new HashMap<>();
    private static final Map<Integer, Cell> cells = new HashMap<>();
    private static final Map<Integer, Float> paid = new HashMap<>(), broke = new HashMap<>(), jerked = new HashMap<>();

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            Minecraft mc = Minecraft.getInstance();
            if (e.phase == TickEvent.Phase.END && !mc.isPaused()) tick(mc);
        });
        MinecraftForge.EVENT_BUS.addListener(WonderActsFx::render);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> clear());
    }

    private static void clear() {
        marks.clear();
        for (Map<?, ?> m : List.of(coats, bills, strung, boxes, lobs, walls, cells, paid, broke, jerked)) m.clear();
    }

    static void on(Net.Wfx m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float now = WonderParts.time();
        Vec3 at = new Vec3(m.at().get(0));
        switch (m.kind()) {
            case GLASS -> {
                Coat c = coats.computeIfAbsent(m.who(), k -> new Coat());
                c.owner = m.a();
                c.left = m.b();
                c.k = m.size();
                Entity of = mc.level.getEntity(m.who());
                Vec3 mid = of == null ? at.add(0, 1.2, 0) : WonderActs.core(of);
                WonderTricksFx.throwBits(mc, mid, 3, 0.12, "glassmaker/splinter", 0.3F);
                if (m.size() >= 1) add(new Net.Wfx(GLASS, m.who(), 0, 12, 1, List.of(mid.toVector3f())));
            }
            case CRACK -> {
                Coat c = coats.get(m.who());
                if (c != null) c.cracks = m.a();
                WonderTricksFx.throwBits(mc, at, 5, 0.16, "glassmaker/splinter", 0.35F);
                add(m);
            }
            case SHATTER -> {
                coats.remove(m.who());
                broke.put(m.a(), now);
                WonderTricksFx.throwBits(mc, at, 26, 0.34, "glassmaker/splinter", 0.6F);
                add(m);
            }
            case BILL -> {
                Bill b = bills.computeIfAbsent(m.who(), k -> new Bill());
                b.owner = m.a();
                b.age = m.b();
                b.sum = m.size();
                b.rate = m.at().get(1).x();
                b.shots = Math.round(m.at().get(1).y());
                b.fresh = 6;
            }
            case PAID -> {
                Bill b = bills.remove(m.who());
                if (b != null) paid.put(b.owner, now);
                WonderTricksFx.throwBits(mc, at, 8, 0.2, "debt_collector/scrap", 0.9F);
                add(m);
            }
            case STRINGS -> {
                if (m.b() <= 0) {
                    Strung s = strung.remove(m.who());
                    if (s != null) add(new Net.Wfx(STRINGS, m.who(), 0, 14, 0, List.of(s.home.toVector3f())));
                    return;
                }
                Strung s = strung.computeIfAbsent(m.who(), k -> new Strung(m.a(), at));
                s.left = m.b();
                jerked.put(m.a(), now);
            }
            case JERK -> {
                Strung s = strung.get(m.who());
                if (s != null) {
                    s.jerk = 0;
                    jerked.put(s.owner, now);
                }
                add(m);
            }
            case BOX -> {
                if (m.b() <= 0) {
                    Box b = boxes.get(m.who());
                    if (b != null) b.left = Math.min(b.left, 14);
                    return;
                }
                Vec3 to = new Vec3(m.at().get(1)).subtract(at);
                Box b = new Box(m.a(), at, (float) Math.atan2(to.x, to.z));
                b.left = m.b() + 20;
                b.rounds = Math.round(m.size());
                boxes.put(m.who(), b);
            }
            case VOLLEY -> {
                Box b = boxes.get(m.who());
                if (b != null) {
                    Vec3 to = new Vec3(m.at().get(1)).subtract(at);
                    b.aim = (float) Math.atan2(to.x, to.z);
                    b.pitch = (float) Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z));
                    b.rounds = m.a();
                    b.shot = 0;
                }
                add(m);
            }
            case LOB -> lobs.put(m.who(), new Lob(at, new Vec3(m.at().get(1))));
            case WALL -> {
                lobs.remove(m.who());
                if (m.b() <= 0) return;
                List<Vec3> l = m.at().stream().map(Vec3::new).toList();
                // their faces to the one who sent them
                Entity by = mc.level.getEntity(m.a());
                Vec3 to = by == null ? new Vec3(0, 0, 1) : by.position().subtract(l.get(l.size() / 2));
                if (l.size() > 1) {
                    Vec3 along = l.get(l.size() - 1).subtract(l.get(0)), face = new Vec3(-along.z, 0, along.x);
                    to = face.dot(to) < 0 ? face.scale(-1) : face;
                }
                walls.put(m.who(), new Wall(m.a(), l, (float) Math.atan2(to.x, to.z), m.b() + 30));
            }
            case POP -> {
                Wall o = walls.get(m.who());
                if (o != null && m.a() < o.gone.length) o.gone[m.a()] = true;
                WonderTricksFx.throwBits(mc, at, 9, 0.3, "block_party/chip" + m.a() % 5, 1.2F);
                WonderTricksFx.throwBits(mc, at, 6, 0.3, "block_party/chip" + (m.a() + 2) % 5, 0.9F);
                add(m);
            }
            case CELL -> {
                Cell had = cells.remove(m.who());
                if (m.b() > 0) cells.put(m.who(), new Cell(m.a(), at, m.b() + 10));
                else if (had != null) add(new Net.Wfx(CELL, m.who(), m.a(), 10, 0, m.at()));
            }
            default -> add(m);
        }
    }

    private static void add(Net.Wfx m) {
        if (marks.size() > 200) marks.remove(0);
        marks.add(new Mark(m));
    }

    // ------------------------------------------------------------------ what the guns show (WonderActsLooks)

    private static float since(Map<Integer, Float> of, int who) {
        float s = WonderParts.time() - of.getOrDefault(who, -1000F);
        return s < 0 ? 1000 : s;
    }

    /** How far the monster is glass that someone works on: the furthest. */
    static float glazed(int who) {
        float k = 0;
        for (Coat c : coats.values()) if (c.owner == who) k = Math.max(k, c.k);
        return k;
    }

    static float broke(int who) {
        return since(broke, who);
    }

    static int owed(int who) {
        int n = 0;
        for (Bill b : bills.values()) if (b.owner == who) n += b.shots;
        return n;
    }

    static float paid(int who) {
        return since(paid, who);
    }

    static int puppets(int who) {
        int n = 0;
        for (Strung s : strung.values()) if (s.owner == who) n++;
        return n;
    }

    static float jerked(int who) {
        return since(jerked, who);
    }

    /** Ticks since the newest box was put up; 1000: none stands. */
    static int posted(int who) {
        int k = 1000;
        for (Box b : boxes.values()) if (b.owner == who && b.left > 14) k = Math.min(k, b.age);
        return k;
    }

    static boolean party(int who) {
        for (Wall o : walls.values()) if (o.owner == who) return true;
        return false;
    }

    static int cells(int who) {
        int n = 0;
        for (Cell c : cells.values()) if (c.owner == who) n++;
        return n;
    }

    // ------------------------------------------------------------------ each tick

    private static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            clear();
            return;
        }
        marks.removeIf(k -> ++k.age > k.m.b());
        coats.entrySet().removeIf(e -> {
            Coat c = e.getValue();
            c.age++;
            c.shown += (c.k - c.shown) * 0.35F;
            return --c.left <= 0 || c.age > 20 && mc.level.getEntity(e.getKey()) == null;
        });
        bills.entrySet().removeIf(e -> {
            Bill b = e.getValue();
            b.age++;
            b.fresh--;
            // it stays on the books, but there is nothing left to pin it to
            return b.age > 40 && mc.level.getEntity(e.getKey()) == null && b.fresh < -40;
        });
        strung.values().removeIf(s -> {
            s.age++;
            s.jerk++;
            return --s.left < -20;
        });
        boxes.values().removeIf(b -> {
            b.age++;
            b.shot++;
            b.was = b.aim;
            return --b.left <= 0;
        });
        lobs.values().removeIf(l -> {
            l.was = l.at;
            Vec3 to = l.at.add(l.going);
            var hit = mc.level.clip(new ClipContext(l.at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
            l.at = hit.getType() == HitResult.Type.MISS ? to : hit.getLocation();
            l.going = l.going.add(0, -WonderActs.FALLS, 0);
            return ++l.age > 100;
        });
        walls.values().removeIf(o -> {
            o.age++;
            for (boolean g : o.gone) if (!g) return --o.left <= 0;
            return true;
        });
        cells.values().removeIf(c -> {
            c.age++;
            return --c.left <= 0;
        });
    }

    // ------------------------------------------------------------------ in the world

    static final int[] STAINED = {0xFF5A78, 0x5A9CFF, 0x5AF0A0, 0xFFC850, 0xD8FBFF};
    static final int[] TOYS = {0xF0424A, 0xFFCE3E, 0x4ACE68, 0x428CF6, 0xB05CEC};
    private static final int ICE = 0x6AF0E6, CORD = 0xFFF0D0, GOLD = 0xFFC850;
    private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (marks.isEmpty() && coats.isEmpty() && bills.isEmpty() && strung.isEmpty() && boxes.isEmpty() && lobs.isEmpty() && walls.isEmpty() && cells.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Camera cam = e.getCamera();
        Vec3 eye = cam.getPosition();
        ShotFx.eye(eye);
        float part = e.getPartialTick(), time = WonderParts.time();
        Vec3 up = new Vec3(cam.getUpVector()), left = new Vec3(cam.getLeftVector());
        PoseStack pose = e.getPoseStack();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(-eye.x, -eye.y, -eye.z);
        Matrix4f m = pose.last().pose();

        for (Strung s : strung.values()) cross(pose, buf, mc, s, part, time);
        for (Box b : boxes.values()) sentry(pose, buf, mc, b, part, time);
        for (Lob l : lobs.values()) {
            Vec3 at = l.was.lerp(l.at, part);
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotationDegrees((l.age + part) * 23));
            pose.mulPose(Axis.XP.rotationDegrees((l.age + part) * 31));
            pose.scale(0.42F, 0.42F, 0.42F);
            pose.translate(0, -0.8, 0);
            WonderTricksFx.both("block_party/block0", pose, buf, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
        for (Wall o : walls.values()) party(pose, buf, mc, o, part);
        for (Map.Entry<Integer, Bill> b : bills.entrySet()) bill(pose, buf, mc, cam, eye, b.getKey(), b.getValue(), part);
        buf.endBatch(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        for (Map.Entry<Integer, Coat> c : coats.entrySet()) coat(pose, buf, mc, eye, c.getKey(), c.getValue(), part, time);
        buf.endBatch(RenderType.entityTranslucentEmissive(InventoryMenu.BLOCK_ATLAS));
        for (Mark k : marks) if (k.m.kind() == PAID) stamp(pose, buf, mc, cam, k, part);
        buf.endBatch();

        VertexConsumer v = buf.getBuffer(RenderType.lightning());
        for (Mark k : marks) mark(v, m, mc, k, part, time, left, up);
        for (Map.Entry<Integer, Coat> c : coats.entrySet()) {
            Vec3 at = shownCore(mc, eye, c.getKey(), c.getValue(), part);
            if (at == null) continue;
            // something to aim at: a ring that closes in on it, and rays
            float beat = (time * 0.07F) % 1;
            WonderFx.ring(v, m, at, left, up, 0.62F - 0.28F * beat, 0.035F, 0xD8FBFF, 0.9F * beat);
            WonderFx.ring(v, m, at, left, up, 0.34F, 0.03F, 0xFFFFFF, 0.8F);
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3 + time * 0.05;
                Vec3 d = left.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
                ShotFx.line(v, m, at.add(d.scale(0.38)), at.add(d.scale(0.62 + 0.08 * Math.sin(time * 0.5 + i * 2))), 0.03F, STAINED[i % 4], 0.9F, 0);
            }
        }
        for (Map.Entry<Integer, Strung> s : strung.entrySet()) cords(v, m, mc, s.getKey(), s.getValue(), part, time);
        for (Map.Entry<Integer, Cell> c : cells.entrySet()) cell(v, m, mc, c.getKey(), c.getValue(), part, time);
        for (Wall o : walls.values()) floor(v, m, o, part);
        for (Box b : boxes.values()) if (b.left > 14) {
            // the ring he guards; the rounds he has left are its beads
            int n = Math.min(24, b.rounds);
            for (int i = 0; i < n; i++) {
                double a = i * Math.PI / 12, c = a + Math.PI / 18;
                Vec3 at = b.at.add(0, 0.05, 0);
                ShotFx.line(v, m, at.add(Math.cos(a) * 0.95, 0, Math.sin(a) * 0.95), at.add(Math.cos(c) * 0.95, 0, Math.sin(c) * 0.95), 0.06F, i % 2 == 0 ? GOLD : 0xFF5A50, 0.8F, 0.8F);
            }
        }
        buf.endBatch(RenderType.lightning());

        VertexConsumer g = buf.getBuffer(WonderParts.GLOW);
        for (Mark k : marks) {
            float l = k.left(part), t = 1 - l;
            Vec3 at = k.at.get(0);
            switch (k.m.kind()) {
                case GLASS -> ShotFx.spot(g, m, at, left, up, 1.6F * l, 0, 0xB0F6FF, l);
                case CRACK -> ShotFx.spot(g, m, at, left, up, 0.8F * l, 0, 0xFFFFFF, l);
                case SHATTER -> {
                    ShotFx.spot(g, m, at, left, up, k.m.size() * (0.5F + 0.5F * t), 0, 0x9AF0FF, l);
                    ShotFx.spot(g, m, at, left, up, 1.4F * l, 0, 0xFFFFFF, l);
                }
                case PAID -> ShotFx.spot(g, m, at.add(0, -0.4, 0), left, up, 1.1F * l, 0, 0xFF4A40, 0.5F * l);
                case VOLLEY -> {
                    Vec3 way = k.at.get(1).subtract(at).normalize();
                    ShotFx.spot(g, m, at.add(way.scale(0.95)), left, up, 0.5F * l, 0, 0xFFE09A, l);
                    ShotFx.spot(g, m, k.at.get(1), left, up, 0.3F * l, 0, GOLD, l);
                }
                case POP -> {
                    ShotFx.spot(g, m, at, left, up, k.m.size() * (0.5F + 0.6F * t), 0, TOYS[k.m.a() % 5], l);
                    ShotFx.spot(g, m, at, left, up, k.m.size() * 0.4F, 0, 0xFFFFFF, l * l);
                }
                case HUSH -> ShotFx.spot(g, m, at, left, up, 1.8F * l, 0, ICE, l);
                case CELL -> ShotFx.spot(g, m, at.add(0, 1, 0), left, up, 1.3F * l, 0, ICE, 0.6F * l);
                default -> { }
            }
        }
        for (Map.Entry<Integer, Coat> c : coats.entrySet()) {
            Vec3 at = shownCore(mc, eye, c.getKey(), c.getValue(), part);
            if (at != null) ShotFx.spot(g, m, at, left, up, 0.62F + 0.1F * Mth.sin(time * 0.5F), 0, 0xA0F4FF, 0.85F);
        }
        for (Lob l : lobs.values()) for (int i = 0; i < 6; i++) {
            Vec3 at = l.was.lerp(l.at, part).subtract(l.going.scale(0.45 * i));
            if (i <= l.age * 2) ShotFx.spot(g, m, at, left, up, 0.4F - 0.05F * i, 0, TOYS[i % 5], 0.8F - 0.12F * i);
        }
        for (Wall o : walls.values()) for (int i = 0; i < o.at.size(); i++) {
            if (o.gone[i]) continue;
            float beat = 1 - ((o.age + part) % WonderActs.BEAT) / WonderActs.BEAT;
            ShotFx.spot(g, m, o.at.get(i).add(0, 1.0, 0), left, up, 1.0F, 0, TOYS[(i + o.age / WonderActs.BEAT) % 5], 0.2F + 0.3F * beat);
        }
        for (Cell c : cells.values()) {
            // motes that hang where they were
            for (int i = 0; i < 7; i++) {
                double a = i * 2.4 + c.at.x, r = 0.35 + 0.09 * i;
                ShotFx.spot(g, m, c.at.add(Math.cos(a) * r, 0.25 + 0.27 * i, Math.sin(a) * r), left, up, 0.07F, 0, i % 2 == 0 ? 0xFFFFFF : ICE, 0.9F * in(c, part));
            }
        }
        buf.endBatch(WonderParts.GLOW);
        pose.popPose();
    }

    private static void mark(VertexConsumer v, Matrix4f m, Minecraft mc, Mark k, float part, float time, Vec3 left, Vec3 up) {
        float l = k.left(part), t = 1 - l;
        Vec3 at = k.at.get(0);
        switch (k.m.kind()) {
            case GLASS -> {
                WonderFx.ring(v, m, at, left, up, 1.3F * Mth.sqrt(t), 0.06F * l, 0xD8FBFF, l);
                WonderFx.ring(v, m, at, left, up, 0.9F * Mth.sqrt(t), 0.04F * l, 0xFFC850, l);
            }
            case CRACK -> {
                for (int i = 0; i < 5; i++) {
                    double a = i * 1.257 + at.x;
                    Vec3 d = left.scale(Math.cos(a)).add(up.scale(Math.sin(a))), e = left.scale(Math.cos(a + 0.5)).add(up.scale(Math.sin(a + 0.5)));
                    ShotFx.line(v, m, at, at.add(d.scale(0.4)), 0.03F, 0xFFFFFF, l, l);
                    ShotFx.line(v, m, at.add(d.scale(0.4)), at.add(d.scale(0.4)).add(e.scale(0.4)), 0.025F, 0xA0F4FF, l, 0);
                }
            }
            case SHATTER -> {
                float r = k.m.size() * Mth.sqrt(t);
                // splinters of every colour, straight out
                for (int i = 0; i < 26; i++) {
                    double a = i * 2.4, b = Math.asin(((i * 0.618) % 1) * 1.6 - 0.6);
                    Vec3 d = new Vec3(Math.cos(a) * Math.cos(b), Math.sin(b), Math.sin(a) * Math.cos(b));
                    ShotFx.line(v, m, at.add(d.scale(r * 0.6)), at.add(d.scale(r)), 0.09F * l + 0.02F, STAINED[i % 5], 0.2F * l, l);
                }
                WonderFx.ring(v, m, at, X, Z, r, 0.08F * l + 0.01F, 0xD8FBFF, l);
            }
            case HEIR -> {
                // the bill flies on
                Vec3 to = k.at.get(1), was = null;
                for (int i = 0; i <= 8; i++) {
                    double q = i / 8.0;
                    Vec3 p = at.lerp(to, q).add(0, 1.6 * q * (1 - q), 0);
                    float on = Mth.clamp(1 - Math.abs((float) q - t * 1.1F) * 3, 0, 1);
                    if (was != null) ShotFx.line(v, m, was, p, 0.07F, 0xFF5A50, on, on);
                    was = p;
                }
            }
            case STRINGS -> {
                // cut: the ends curl up
                for (int i = 0; i < 5; i++) {
                    double a = i * 1.257;
                    Vec3 top = at.add(Math.cos(a) * 0.4, 3.4 + t, Math.sin(a) * 0.4);
                    ShotFx.line(v, m, top, top.add(0.2 * Math.sin(t * 9 + i), -1.4 * l, 0.2 * Math.cos(t * 8 + i)), 0.025F, CORD, l, 0);
                }
            }
            case JERK -> WonderFx.ring(v, m, at, X, Z, 0.4F + 0.7F * t, 0.05F * l, CORD, l);
            case VOLLEY -> {
                Vec3 to = k.at.get(1), way = to.subtract(at);
                double far = way.length();
                if (far < 1) return;
                ShotFx.line(v, m, at.add(way.scale(0.9 / far)), to, 0.045F, GOLD, 0.3F * l, 0.9F * l);
            }
            case POP -> {
                float r = k.m.size() * Mth.sqrt(t);
                int c = TOYS[k.m.a() % 5];
                WonderFx.ring(v, m, at, X, Z, r, 0.1F * l + 0.02F, c, l);
                // confetti
                for (int i = 0; i < 20; i++) {
                    double a = i * 2.4 + k.m.a(), h = 0.3 + (i * 0.618) % 1;
                    Vec3 p = at.add(Math.cos(a) * r * 0.8 * h, h * 2.0 * t - 2.2 * t * t + 0.4 * Math.sin(i + time * 0.4) * t, Math.sin(a) * r * 0.8 * h);
                    ShotFx.line(v, m, p, p.add(0.09 * Math.sin(i + time * 0.7), 0.1, 0.09 * Math.cos(i * 2 + time * 0.6)), 0.05F, TOYS[i % 5], l, l);
                }
            }
            case HUSH -> {
                float r = k.m.size() * Mth.sqrt(Math.min(1, t * 1.6F));
                for (int i = 0; i < 3; i++) hexagon(v, m, at.add(0, (i - 1) * 0.7 * r * 0.4, 0), r * (i == 1 ? 1 : 0.86F), 0, 0.07F * l + 0.02F, i == 1 ? 0xFFFFFF : ICE, l);
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3;
                    ShotFx.line(v, m, at.add(Math.cos(a) * r, 0, Math.sin(a) * r), at.add(Math.cos(a) * r * 0.86, r * 0.28, Math.sin(a) * r * 0.86), 0.04F, ICE, l, l);
                }
            }
            case CELL -> {
                // plates that fly apart
                for (int i = 0; i < 9; i++) {
                    double a = i * 2.4, r = 0.6 + 1.1 * t;
                    Vec3 p = at.add(Math.cos(a) * r, 0.3 + 0.2 * i, Math.sin(a) * r), n = new Vec3(-Math.sin(a), 0, Math.cos(a));
                    float s = 0.24F * l;
                    for (int j = 0; j < 6; j++) {
                        double b = j * Math.PI / 3, c = b + Math.PI / 3;
                        ShotFx.line(v, m, p.add(n.scale(Math.cos(b) * s)).add(0, Math.sin(b) * s, 0), p.add(n.scale(Math.cos(c) * s)).add(0, Math.sin(c) * s, 0), 0.03F, i % 2 == 0 ? 0xFFFFFF : ICE, l, l);
                    }
                }
            }
            default -> { }
        }
    }

    // --- Glassmaker

    private static Vec3 shownCore(Minecraft mc, Vec3 eye, int id, Coat c, float part) {
        Entity of = mc.level.getEntity(id);
        if (c.k < 1 || of == null || !of.isAlive()) return null;
        // it lies within: shown on the side of whoever looks
        Vec3 at = of.getPosition(part).add(0, of.getBbHeight() * 0.62, 0), to = eye.subtract(at);
        return at.add(to.normalize().scale(Math.min(to.length() * 0.5, of.getBbWidth() * 0.5 + 0.3)));
    }

    private static void coat(PoseStack pose, MultiBufferSource buf, Minecraft mc, Vec3 eye, int id, Coat c, float part, float time) {
        Entity of = mc.level.getEntity(id);
        if (of == null || !of.isAlive()) return;
        Vec3 at = of.getPosition(part);
        float yaw = of instanceof LivingEntity l ? Mth.rotLerp(part, l.yBodyRotO, l.yBodyRot) : of.getYRot(), h = of.getBbHeight(), w = of.getBbWidth(), size = Mth.clamp(h / 1.95F, 0.5F, 2.2F);
        int all = 18, n = Math.round(all * c.shown);
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        for (int i = 0; i < n; i++) {
            float grow = Mth.clamp(all * c.shown - i, 0, 1), y = 0.12F + 0.8F * ((i * 0.618F) % 1);
            int col = STAINED[i % 5];
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(i * 137.5F));
            pose.translate(0, y * h, w * 0.34);
            pose.mulPose(Axis.XP.rotationDegrees(62 - 50 * y + 12 * Mth.sin(i * 3)));
            float s = size * grow * (0.8F + 0.45F * ((i * 0.37F) % 1)) * (1 + 0.04F * c.cracks * Mth.sin(time * 2 + i));
            pose.scale(s, s, s);
            WonderParts.part("glassmaker/splinter", pose, buf, LightTexture.FULL_BRIGHT, RenderType.entityTranslucentEmissive(InventoryMenu.BLOCK_ATLAS),
                    (col >> 16 & 255) / 255F, (col >> 8 & 255) / 255F, (col & 255) / 255F, true);
            pose.popPose();
        }
        pose.popPose();
        Vec3 core = shownCore(mc, eye, id, c, part);
        if (core == null) return;
        pose.pushPose();
        pose.translate(core.x, core.y, core.z);
        pose.mulPose(Axis.YP.rotationDegrees(time * 7));
        float s = 1.25F + 0.12F * Mth.sin(time * 0.5F);
        pose.scale(s, s, s);
        WonderParts.part("glassmaker/core", pose, buf, LightTexture.FULL_BRIGHT, true);
        pose.popPose();
    }

    // --- Debt Collector

    /** Text that faces the one who looks; size: blocks to a pixel. */
    private static void text(PoseStack pose, MultiBufferSource buf, Minecraft mc, Camera cam, Vec3 at, String s, float size, float tilt, int color) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(cam.rotation());
        pose.scale(-size, -size, size);
        pose.mulPose(Axis.ZP.rotationDegrees(tilt));
        mc.font.drawInBatch(s, -mc.font.width(s) / 2F, -4, color, false, pose.last().pose(), buf, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    private static void bill(PoseStack pose, MultiBufferSource buf, Minecraft mc, Camera cam, Vec3 eye, int id, Bill b, float part) {
        Entity of = mc.level.getEntity(id);
        if (of == null || !of.isAlive()) return;
        float pop = Math.max(0, b.fresh - part) / 6, size = 1.0F + 0.35F * pop + Math.min(0.5F, b.shots * 0.05F);
        Vec3 at = of.getPosition(part).add(0, of.getBbHeight() + 0.5, 0);
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(cam.rotation());
        pose.scale(size, size, size);
        pose.mulPose(Axis.ZP.rotationDegrees(4 * Mth.sin(WonderParts.time() * 0.12F + id)));
        WonderTricksFx.both("debt_collector/bill", pose, buf, LightTexture.pack(13, 0));
        pose.popPose();
        text(pose, buf, mc, cam, at.add(eye.subtract(at).normalize().scale(0.06)), Integer.toString((int) Math.round(WonderActs.owed(b.sum, b.age, b.rate))), 0.021F * size, 0, 0xFFA01018);
    }

    /** It comes down hard, stays, and goes up. */
    private static void stamp(PoseStack pose, MultiBufferSource buf, Minecraft mc, Camera cam, Mark k, float part) {
        float t = k.age + part, l = k.left(part), size = 0.035F + 0.06F * Math.max(0, 1 - t / 4);
        int a = (int) (255 * Math.min(1, l * 2.5F));
        if (a < 8) return;
        Vec3 at = k.at.get(0).add(0, Math.max(0, t - 8) * 0.03, 0);
        text(pose, buf, mc, cam, at, "PAID", size, -12, a << 24 | 0xFF3028);
        text(pose, buf, mc, cam, at.add(0, -0.34, 0), Integer.toString(Math.round(k.m.size())), size * 0.75F, -12, a << 24 | 0xFFE8D0);
    }

    // --- Marionette

    private static double above(Entity of) {
        return of == null ? 3.6 : of.getBbHeight() + 1.7;
    }

    private static void cross(PoseStack pose, MultiBufferSource buf, Minecraft mc, Strung s, float part, float time) {
        Entity of = null;
        for (Map.Entry<Integer, Strung> e : strung.entrySet()) if (e.getValue() == s) of = mc.level.getEntity(e.getKey());
        float in = Math.min(1, (s.age + part) / 6), jerk = Math.max(0, 1 - (s.jerk + part) / 8);
        pose.pushPose();
        pose.translate(s.home.x, s.home.y + above(of) + 1.2 * (1 - in) + 0.5 * jerk, s.home.z);
        tilt(pose, of, s, part, time);
        pose.scale(in, in, in);
        WonderTricksFx.both("marionette/cross", pose, buf, LightTexture.pack(12, 0));
        pose.popPose();
    }

    private static void tilt(PoseStack pose, Entity of, Strung s, float part, float time) {
        if (of != null) pose.mulPose(Axis.YP.rotationDegrees(-(of instanceof LivingEntity l ? Mth.rotLerp(part, l.yBodyRotO, l.yBodyRot) : of.getYRot())));
        float jerk = Math.max(0, 1 - (s.jerk + part) / 8);
        pose.mulPose(Axis.YP.rotationDegrees(20 * Mth.sin(time * 0.07F + (float) s.home.x)));
        pose.mulPose(Axis.ZP.rotationDegrees(12 * Mth.sin(time * 0.21F) + 25 * jerk * Mth.sin(time * 1.4F)));
        pose.mulPose(Axis.XP.rotationDegrees(10 * Mth.sin(time * 0.16F + 1)));
    }

    /** From the tips of the cross to head, hands and feet. */
    private static void cords(VertexConsumer v, Matrix4f m, Minecraft mc, int id, Strung s, float part, float time) {
        Entity of = mc.level.getEntity(id);
        if (of == null) return;
        PoseStack at = new PoseStack();
        float jerk = Math.max(0, 1 - (s.jerk + part) / 8), in = Math.min(1, (s.age + part) / 6);
        tilt(at, of, s, part, time);
        Vec3 mid = new Vec3(s.home.x, s.home.y + above(of) + 1.2 * (1 - in) + 0.5 * jerk, s.home.z), on = of.getPosition(part);
        float yaw = (of instanceof LivingEntity l ? Mth.rotLerp(part, l.yBodyRotO, l.yBodyRot) : of.getYRot()) * Mth.DEG_TO_RAD, h = of.getBbHeight(), w = of.getBbWidth();
        Vec3 side = new Vec3(Mth.cos(yaw), 0, Mth.sin(yaw)), ahead = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        float[][] tips = {{0.42F, 0, 0}, {-0.42F, 0, 0}, {0, 0, -0.28F}, {0.2F, 0, 0.3F}, {-0.2F, 0, 0.3F}};
        Vec3[] ends = {on.add(side.scale(w * 0.62)).add(ahead.scale(w * 0.8)).add(0, h * 0.7, 0), on.add(side.scale(-w * 0.62)).add(ahead.scale(w * 0.8)).add(0, h * 0.7, 0),
                on.add(0, h * 0.98, 0), on.add(side.scale(w * 0.25)).add(ahead.scale(w * 0.35)).add(0, h * 0.25, 0), on.add(side.scale(-w * 0.25)).add(ahead.scale(w * 0.35)).add(0, h * 0.25, 0)};
        for (int i = 0; i < 5; i++) {
            var t = at.last().pose().transformPosition(new org.joml.Vector3f(tips[i][0], tips[i][1], tips[i][2]));
            Vec3 from = mid.add(t.x, t.y, t.z), to = from.lerp(ends[i], in);
            ShotFx.line(v, m, from, to, 0.022F, i == 2 ? GOLD : CORD, 0.85F, 0.85F);
        }
        // the ring it cannot leave
        float r = 1.3F + w * 0.5F;
        for (int i = 0; i < 20; i++) if (i % 2 == 0) {
            double a = i * Math.PI / 10 + time * 0.02, b = a + Math.PI / 10;
            Vec3 c = s.home.add(0, 0.05, 0);
            ShotFx.line(v, m, c.add(Math.cos(a) * r, 0, Math.sin(a) * r), c.add(Math.cos(b) * r, 0, Math.sin(b) * r), 0.045F, 0xFF6A5A, 0.7F * in, 0.7F * in);
        }
    }

    // --- Sentry Box

    private static void sentry(PoseStack pose, MultiBufferSource buf, Minecraft mc, Box b, float part, float time) {
        float t = b.age + part, out = Mth.clamp((b.left - part) / 10, 0, 1), up = Math.min(1, t / 8);
        up = (up + 0.25F * Mth.sin(up * Mth.PI)) * out;
        if (up < 0.02F) return;
        int light = WonderTricksFx.light(mc, b.at.add(0, 1, 0), 9);
        pose.pushPose();
        pose.translate(b.at.x, b.at.y, b.at.z);
        pose.scale(0.68F, 0.68F, 0.68F);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation(b.yaw));
        pose.translate(0, 0, -0.35);
        pose.scale(2 - up, up, 2 - up);
        WonderTricksFx.both("sentry_box/hut", pose, buf, light);
        pose.popPose();
        // he hops out when it stands, and looks where he shoots
        float go = Mth.clamp((t - 7) / 7, 0, 1) * Mth.clamp((b.left - part - 8) / 6, 0, 1), kick = Math.max(0, 1 - (b.shot + part) / 3);
        Vec3 way = new Vec3(Math.sin(b.yaw), 0, Math.cos(b.yaw)).scale(-0.35 + 0.75 * go);
        if (go > 0) {
            pose.translate(way.x, 0.09 * (1 - go) + 0.5 * Mth.sin(go * Mth.PI) + (go >= 1 ? 0.02 * Math.abs(Mth.sin(time * 0.2F)) : 0), way.z);
            pose.mulPose(Axis.YP.rotation(b.shot < 30 ? b.aim : b.yaw + 0.5F * Mth.sin(time * 0.05F)));
            pose.mulPose(Axis.XP.rotationDegrees(-7 * kick));
            WonderTricksFx.both("sentry_box/guard", pose, buf, light);
            WonderTricksFx.both("sentry_box/face", pose, buf, light);
            pose.translate(0, 11 / 16.0, -0.12 * kick);
            pose.mulPose(Axis.XP.rotation(b.shot < 30 ? -b.pitch : 0.5F));
            WonderTricksFx.both("sentry_box/musket", pose, buf, light);
        }
        pose.popPose();
    }

    // --- Block Party

    private static void party(PoseStack pose, MultiBufferSource buf, Minecraft mc, Wall o, float part) {
        float t = o.age + part, end = o.left - 30 - part;
        for (int i = 0; i < o.at.size(); i++) {
            if (o.gone[i]) continue;
            Vec3 at = o.at.get(i);
            // they drop in one after another, then hop to the beat, every second one on the half
            float in = Mth.clamp((t - i * 1.5F) / 5, 0, 1), beat = ((t + (i % 2) * WonderActs.BEAT / 2F) % WonderActs.BEAT) / WonderActs.BEAT;
            float hop = in < 1 ? 1.6F * (1 - in) * (1 - in) : 0.22F * Mth.sin(Math.min(1, beat * 1.6F) * Mth.PI), squash = in < 1 ? 1 : beat > 0.62F ? 1 - 0.14F * Mth.sin((beat - 0.62F) / 0.38F * Mth.PI) : 1.05F;
            float fat = end < 20 ? 1 + 0.12F * (1 - Math.max(0, end) / 20) * (0.5F + 0.5F * Mth.sin(t * 1.6F)) : 1;
            pose.pushPose();
            pose.translate(at.x, at.y + hop, at.z);
            pose.mulPose(Axis.YP.rotation(o.yaw));
            pose.mulPose(Axis.ZP.rotationDegrees(in < 1 ? 30 * (1 - in) : 7 * Mth.sin(t * Mth.PI / WonderActs.BEAT + i * Mth.PI)));
            float s = Math.max(0.05F, in) * fat;
            pose.scale(s * (2 - squash), s * squash, s * (2 - squash));
            WonderTricksFx.both("block_party/block" + i % 5, pose, buf, Math.max(WonderTricksFx.light(mc, at.add(0, 1, 0), 12), 0));
            pose.popPose();
        }
    }

    /** Tiles of light under their feet that change with the beat. */
    private static void floor(VertexConsumer v, Matrix4f m, Wall o, float part) {
        int beat = o.age / WonderActs.BEAT;
        float k = 1 - ((o.age + part) % WonderActs.BEAT) / WonderActs.BEAT;
        Vec3 a = new Vec3(Math.cos(o.yaw), 0, -Math.sin(o.yaw)), b = new Vec3(Math.sin(o.yaw), 0, Math.cos(o.yaw));
        for (int i = 0; i < o.at.size(); i++) if (!o.gone[i]) for (int j = -1; j <= 1; j++) {
            if (j == 0) continue;
            Vec3 at = o.at.get(i).add(b.scale(j)).add(0, 0.04, 0);
            ShotFx.quad(v, m, at, a.scale(0.47), b.scale(0.47), TOYS[Math.floorMod(i * 2 + j + beat, 5)], 0.25F + 0.4F * k);
        }
    }

    // --- Stasis

    private static float in(Cell c, float part) {
        return Math.min(1, (c.age + part) / 4) * Mth.clamp((c.left - 8 - part) / 3, 0, 1);
    }

    private static void hexagon(VertexConsumer v, Matrix4f m, Vec3 at, double r, double turn, float wide, int color, float strength) {
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + turn, b = a + Math.PI / 3;
            ShotFx.line(v, m, at.add(Math.cos(a) * r, 0, Math.sin(a) * r), at.add(Math.cos(b) * r, 0, Math.sin(b) * r), wide, color, strength, strength);
        }
    }

    /** A six-sided cell of cold light. Its lid sinks: that is the time that is left. */
    private static void cell(VertexConsumer v, Matrix4f m, Minecraft mc, int id, Cell c, float part, float time) {
        Entity of = mc.level.getEntity(id);
        float w = of == null ? 0.6F : of.getBbWidth(), h = (of == null ? 1.95F : of.getBbHeight()) + 0.35F, on = in(c, part);
        double r = w * 0.5 + 0.5, turn = c.at.x;
        if (on <= 0) return;
        Vec3 foot = c.at.add(0, 0.03, 0);
        double high = h * Math.min(1, (c.age + part) / 4);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + turn, b = a + Math.PI / 3;
            Vec3 p = foot.add(Math.cos(a) * r, 0, Math.sin(a) * r), q = foot.add(Math.cos(b) * r, 0, Math.sin(b) * r);
            ShotFx.vert(v, m, p, ICE, 0.32F * on);
            ShotFx.vert(v, m, q, ICE, 0.32F * on);
            ShotFx.vert(v, m, q.add(0, high, 0), ICE, 0.08F * on);
            ShotFx.vert(v, m, p.add(0, high, 0), ICE, 0.08F * on);
            ShotFx.line(v, m, p, p.add(0, high, 0), 0.035F, 0xC8FFFA, 0.9F * on, 0.5F * on);
        }
        hexagon(v, m, foot, r, turn, 0.05F, 0xFFFFFF, on);
        hexagon(v, m, foot.add(0, high, 0), r, turn, 0.04F, ICE, on);
        double q = Mth.clamp((c.left - 10 - part) / (double) Math.max(1, c.left + c.age - 10), 0, 1);
        hexagon(v, m, foot.add(0, high * q, 0), r * 1.06, turn, 0.05F, 0xFFFFFF, on);
    }
}
