package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Client: what WonderFinals's weapons leave in the world, drawn. Comes in by the same message as WonderFx's. */
final class WonderFinalsFx {
    private WonderFinalsFx() {}

    /** who: whose, a: which, b: ticks; at: where, away from the wall. WITHER a. BLOOM a, b: ticks, size: damage; at: from, to */
    static final int SEED = 100, WITHER = 101, BLOOM = 102;
    /** who, a: pairs of streams, b: ticks, size: how far wound up; at: the eye, the end of each, the gun's own first */
    static final int STREAMS = 103;
    /** who: the ball, a: whose, b: 0 it is gone, size: radius; at: where, how fast. STUCK who, a: the monster, b: which. POP size: how wide */
    static final int GUM = 104, STUCK = 105, POP = 106;
    /** who: which, a: whose, b: ticks, size: reach; at: where, how fast. SHUT who, size: how wide */
    static final int ORB = 107, SHUT = 108;
    /** who: which, a: whose, b: ticks; at: each point of it, a tick apart */
    static final int RIFT = 109;
    /** who: whose, b: ticks (0: gone); at: the player, the place. LEAVE size: how wide; at: from, to */
    static final int DOOR = 110, LEAVE = 111;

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

    private static final class Flower {
        final int owner;
        final Vec3 at, out;
        final Quaternionf turn;
        final int color, sort;
        int age, left;
        Flower(int id, int owner, Vec3 at, Vec3 out, int left) {
            this.owner = owner;
            this.at = at;
            this.out = out;
            this.left = left;
            sort = id;
            color = PETALS[Math.floorMod(id * 7, PETALS.length)];
            // up from the wall, and no two the same way round
            turn = new Quaternionf().rotationTo(new Vector3f(0, 1, 0), new Vector3f((float) out.x, (float) out.y, (float) out.z)).rotateY(id * 1.7F).rotateX(0.16F * ((id * 5) % 3 - 1));
        }
    }

    private static final class Ball {
        final int owner;
        Vec3 at, was, going;
        float r, wasR;
        int age, quiet;
        final Quaternionf turn = new Quaternionf(), wasTurn = new Quaternionf();
        final Map<Integer, Vector3f> stuck = new LinkedHashMap<>();
        Ball(int owner, Vec3 at, Vec3 going, float r) { this.owner = owner; this.at = was = at; this.going = going; this.r = wasR = r; }
    }

    private static final class Orb {
        final int owner;
        final float reach;
        Vec3 at, was;
        final Vec3 going, tilt;
        int age, left;
        Orb(int id, int owner, Vec3 at, Vec3 going, float reach, int left) {
            this.owner = owner;
            this.at = was = at;
            this.going = going;
            this.reach = reach;
            this.left = left;
            tilt = new Vec3(0.35 * Math.sin(id * 2.4), 1, 0.35 * Math.cos(id * 2.4)).normalize();
        }
    }

    private static final class Rift {
        final int owner, id;
        final List<Vec3> path;
        final int life;
        int age;
        Rift(int id, int owner, List<Vec3> path, int life) { this.id = id; this.owner = owner; this.path = path; this.life = life; }
    }

    private static final class Door {
        final Vec3 at;
        final float yaw;
        int age, left;
        Door(Vec3 at, float yaw, int left) { this.at = at; this.yaw = yaw; this.left = left; }
    }

    private static final List<Mark> marks = new ArrayList<>();
    private static final Map<Integer, Flower> flowers = new LinkedHashMap<>();
    private static final Map<Integer, Ball> balls = new HashMap<>();
    private static final Map<Integer, Orb> orbs = new HashMap<>();
    private static final Map<Integer, Rift> rifts = new HashMap<>();
    private static final Map<Integer, Door> doors = new HashMap<>();
    private static final Map<Integer, Integer> stages = new HashMap<>();
    private static final Map<Integer, Float> streamed = new HashMap<>(), wound = new HashMap<>(), watered = new HashMap<>(), popped = new HashMap<>(), sank = new HashMap<>(), shook = new HashMap<>(), left = new HashMap<>();

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            Minecraft mc = Minecraft.getInstance();
            if (e.phase == TickEvent.Phase.END && !mc.isPaused()) tick(mc);
        });
        MinecraftForge.EVENT_BUS.addListener(WonderFinalsFx::render);
        // last, so that nobody after it can call the drawing off with the pose already turned
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, RenderLivingEvent.Pre.class, WonderFinalsFx::tumble);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, false, RenderLivingEvent.Post.class, WonderFinalsFx::tumbled);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> clear());
    }

    private static void clear() {
        marks.clear();
        for (Map<?, ?> m : List.of(flowers, balls, orbs, rifts, doors, stages, streamed, wound, watered)) m.clear();
        for (Map<?, ?> m : List.of(popped, sank, shook, left)) m.clear();
    }

    static void on(Net.Wfx m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float now = WonderParts.time();
        Vec3 at = new Vec3(m.at().get(0));
        switch (m.kind()) {
            case SEED -> flowers.put(m.a(), new Flower(m.a(), m.who(), at, new Vec3(m.at().get(1)), m.b()));
            case WITHER -> flowers.remove(m.a());
            case BLOOM -> {
                Flower f = flowers.remove(m.a());
                watered.put(m.who(), now);
                add(new Net.Wfx(BLOOM, f == null ? PETALS[0] : f.color, m.a(), m.b(), m.size(), m.at()));
            }
            case STREAMS -> {
                stages.put(m.who(), m.a());
                streamed.put(m.who(), now);
                wound.put(m.who(), m.size());
                add(m);
            }
            case GUM -> {
                if (m.b() <= 0) {
                    balls.remove(m.who());
                    return;
                }
                Vec3 going = new Vec3(m.at().get(1));
                Ball b = balls.get(m.who());
                if (b == null) balls.put(m.who(), b = new Ball(m.a(), at, going, m.size()));
                // a little at a time to where it really is
                b.at = b.at.distanceToSqr(at) > 9 ? at : b.at.lerp(at, 0.5);
                b.going = going;
                b.r = m.size();
                b.quiet = 0;
            }
            case STUCK -> {
                Ball b = balls.get(m.who());
                if (b == null) return;
                Vector3f d = new Vector3f(m.at().get(1));
                if (d.lengthSquared() < 1.0E-4F) d.set(0, 1, 0);
                d.normalize();
                new Quaternionf(b.turn).conjugate().transform(d);       // as the ball sees it
                b.stuck.put(m.a(), d);
                add(new Net.Wfx(STUCK, m.who(), m.a(), 8, 0, List.of(at.add(new Vec3(m.at().get(1)).normalize().scale(b.r)).toVector3f())));
            }
            case POP -> {
                popped.put(m.a(), now);
                WonderTricksFx.throwBits(mc, at, 26, 0.34, "horde_roller/bit", 1.3F);
                add(m);
            }
            case ORB -> {
                orbs.put(m.who(), new Orb(m.who(), m.a(), at, new Vec3(m.at().get(1)), m.size(), m.b() + 4));
                sank.put(m.a(), now);
            }
            case SHUT -> {
                orbs.remove(m.who());
                add(m);
            }
            case RIFT -> {
                rifts.put(m.who(), new Rift(m.who(), m.a(), m.at().stream().map(Vec3::new).toList(), m.b()));
                shook.put(m.a(), now);
            }
            case DOOR -> {
                if (m.b() <= 0) {
                    doors.remove(m.who());
                    return;
                }
                Vec3 to = new Vec3(m.at().get(1)), see = at.subtract(to);
                doors.put(m.who(), new Door(to, (float) Math.atan2(see.x, see.z), m.b()));
            }
            case LEAVE -> {
                left.put(m.who(), now);
                WonderTricksFx.throwBits(mc, at.add(0, 1, 0), 12, 0.25, "exit_wound/shred", 0.9F);
                add(m);
            }
            default -> add(m);
        }
    }

    private static void add(Net.Wfx m) {
        if (marks.size() > 200) marks.remove(0);
        marks.add(new Mark(m));
    }

    // ------------------------------------------------------------------ what the guns show (WonderFinalsLooks)

    private static float since(Map<Integer, Float> of, int who) {
        float s = WonderParts.time() - of.getOrDefault(who, -1000F);
        return s < 0 ? 1000 : s;
    }

    static int planted(int who) {
        int n = 0;
        for (Flower f : flowers.values()) if (f.owner == who) n++;
        return n;
    }

    static float watered(int who) {
        return since(watered, who);
    }

    static float streamed(int who) {
        return since(streamed, who);
    }

    /** Pairs of streams it fires; what is wound up runs down again (WonderFinals.spin). */
    static int stage(int who) {
        return streamed(who) > 8 ? 0 : stages.getOrDefault(who, 0);
    }

    static float wound(int who) {
        return Math.max(0, wound.getOrDefault(who, 0F) - Math.max(0, streamed(who) - 5) / 30);
    }

    static float popped(int who) {
        return since(popped, who);
    }

    static boolean rolls(int who) {
        for (Ball b : balls.values()) if (b.owner == who) return true;
        return false;
    }

    static float sank(int who) {
        return since(sank, who);
    }

    static int holes(int who) {
        int n = 0;
        for (Orb o : orbs.values()) if (o.owner == who) n++;
        return n;
    }

    static float shook(int who) {
        return since(shook, who);
    }

    static boolean marked(int who) {
        return doors.containsKey(who);
    }

    static float left(int who) {
        return since(left, who);
    }

    // ------------------------------------------------------------------ each tick

    private static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            clear();
            return;
        }
        marks.removeIf(k -> ++k.age > k.m.b());
        flowers.values().removeIf(f -> ++f.age > f.left + 20);
        balls.values().removeIf(b -> {
            b.age++;
            b.was = b.at;
            b.wasR = b.r;
            b.wasTurn.set(b.turn);
            b.at = b.at.add(b.going);
            Vec3 flat = new Vec3(b.going.x, 0, b.going.z);
            if (flat.lengthSqr() > 1.0E-5) {
                Vec3 n = flat.normalize();
                b.turn.set(new Quaternionf().rotationAxis((float) (flat.length() / Math.max(0.3, b.r)), (float) n.z, 0, (float) -n.x).mul(b.turn));
            }
            // whoever is stuck goes round with it
            b.stuck.entrySet().removeIf(e -> {
                Entity of = mc.level.getEntity(e.getKey());
                if (!(of instanceof LivingEntity l) || !l.isAlive()) return true;
                Vec3 to = b.at.add(new Vec3(b.turn.transform(new Vector3f(e.getValue()))).scale(b.r * 0.92));
                of.setPos(to.x, to.y - of.getBbHeight() / 2, to.z);
                return false;
            });
            return ++b.quiet > 12;
        });
        orbs.values().removeIf(o -> {
            o.age++;
            o.was = o.at;
            o.at = o.at.add(o.going);
            return --o.left <= 0;
        });
        rifts.values().removeIf(r -> {
            r.age++;
            if (r.age <= r.path.size()) {
                Vec3 at = r.path.get(r.age - 1);
                WonderTricksFx.throwBits(mc, at.add(0, 0.2, 0), r.age == r.path.size() ? 12 : 2, r.age == r.path.size() ? 0.34 : 0.2, "faultline/chunk", 0.9F);
                mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.LAVA, at.x, at.y + 0.2, at.z, 0, 0, 0);
                mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, at.x, at.y + 0.3, at.z, 0, 0.05, 0);
            }
            return r.age > r.life;
        });
        doors.values().removeIf(d -> {
            d.age++;
            return --d.left < -20;
        });
    }

    // ------------------------------------------------------------------ monsters in the gum: their feet to the middle of it

    private static Entity turning;

    private static void tumble(RenderLivingEvent.Pre<?, ?> e) {
        if (balls.isEmpty() || e.isCanceled()) return;
        LivingEntity who = e.getEntity();
        for (Ball b : balls.values()) {
            Vector3f d = b.stuck.get(who.getId());
            if (d == null) continue;
            PoseStack pose = e.getPoseStack();
            pose.pushPose();
            turning = who;
            float half = who.getBbHeight() / 2;
            Quaternionf turn = new Quaternionf(b.wasTurn).slerp(b.turn, e.getPartialTick());
            Vector3f out = turn.transform(new Vector3f(d));
            pose.translate(0, half, 0);
            pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), out));
            pose.translate(0, -half * 0.75, 0);
            return;
        }
    }

    private static void tumbled(RenderLivingEvent.Post<?, ?> e) {
        if (turning == null || turning != e.getEntity()) return;
        turning = null;
        e.getPoseStack().popPose();
    }

    // ------------------------------------------------------------------ in the world

    static final int[] PETALS = {0xFF5A5A, 0xFFB43C, 0xFF7AB8, 0xF8F0E0, 0xB478FF, 0xFFE050};
    static final int[] GLASS = {0xFF4A7A, 0x4AC8FF, 0xFFD84A, 0x6AF08A, 0xB86AFF, 0xFF8A3C};
    private static final int HOT = 0xFFB060, PALE = 0xFFF0D8, MAGMA = 0xFF5A1E, WAY = 0x4AFFA0, WOUND = 0xFF2A3A, PINK = 0xFF8AC4;

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (marks.isEmpty() && flowers.isEmpty() && balls.isEmpty() && orbs.isEmpty() && rifts.isEmpty() && doors.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Camera cam = e.getCamera();
        Vec3 eye = cam.getPosition();
        ShotFx.eye(eye);
        float part = e.getPartialTick(), time = WonderParts.time();
        Vec3 up = new Vec3(cam.getUpVector()), side = new Vec3(cam.getLeftVector());
        PoseStack pose = e.getPoseStack();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(-eye.x, -eye.y, -eye.z);
        Matrix4f m = pose.last().pose();

        for (Flower f : flowers.values()) if (f.at.distanceToSqr(eye) < 64 * 64) flower(pose, buf, mc, f, part, time);
        for (Ball b : balls.values()) gum(pose, buf, mc, b, part, time);
        for (Orb o : orbs.values()) {
            float r = 0.34F * Math.min(1, (o.age + part) / 5F) * Math.min(1, o.left / 5F);
            Vec3 at = o.was.lerp(o.at, part);
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.scale(16 * r, 16 * r, 16 * r);
            WonderTricksFx.both("black_hole/core", pose, buf, 0);
            pose.popPose();
        }
        for (Rift r : rifts.values()) slabs(pose, buf, mc, r, part);
        for (Door d : doors.values()) door(pose, buf, mc, d, part);
        buf.endBatch(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        buf.endBatch(RenderType.entityTranslucentEmissive(InventoryMenu.BLOCK_ATLAS));

        VertexConsumer v = buf.getBuffer(RenderType.lightning());
        for (Mark k : marks) mark(v, m, mc, k, part, time, side, up);
        for (Orb o : orbs.values()) hole(v, m, o, part, time, side, up);
        for (Rift r : rifts.values()) crack(v, m, r, part, time);
        for (Door d : doors.values()) beacon(v, m, d, part, time);
        buf.endBatch(RenderType.lightning());

        VertexConsumer g = buf.getBuffer(WonderParts.GLOW);
        for (Mark k : marks) {
            float l = k.left(part), t = 1 - l;
            Vec3 at = k.at.get(0);
            switch (k.m.kind()) {
                case BLOOM -> {
                    ShotFx.spot(g, m, at, side, up, 0.7F * l, 0, k.m.who(), l);
                    ShotFx.spot(g, m, k.at.get(1), side, up, 0.5F * l, 0, k.m.who(), l);
                }
                case STREAMS -> {
                    for (int i = 1; i < k.at.size(); i++) ShotFx.spot(g, m, k.at.get(i), side, up, (i == 1 ? 0.3F : 0.45F) * l, 0, i == 1 ? 0xFFFFFF : GLASS[(i + k.m.a()) % 6], l);
                }
                case STUCK -> ShotFx.spot(g, m, at, side, up, 0.9F * l, 0, PINK, l);
                case POP -> {
                    ShotFx.spot(g, m, at, side, up, k.m.size() * (0.5F + 0.6F * t), 0, PINK, l);
                    ShotFx.spot(g, m, at, side, up, k.m.size() * 0.4F, 0, 0xFFFFFF, l * l);
                }
                case SHUT -> ShotFx.spot(g, m, at, side, up, k.m.size() * l, 0, PALE, l);
                case LEAVE -> {
                    ShotFx.spot(g, m, at.add(0, 1, 0), side, up, k.m.size() * 0.7F * l, 0, WOUND, l);
                    ShotFx.spot(g, m, k.at.get(1).add(0, 1, 0), side, up, 2.4F * l, 0, WAY, l);
                }
                default -> { }
            }
        }
        for (Orb o : orbs.values()) {
            Vec3 at = o.was.lerp(o.at, part);
            // behind it, so that its middle stays dark
            Vec3 back = at.add(at.subtract(eye).normalize().scale(0.45));
            ShotFx.spot(g, m, back, side, up, 1.25F + 0.1F * Mth.sin(time * 0.6F), 0, 0xFF9A50, 0.75F * Math.min(1, (o.age + part) / 5F));
        }
        for (Rift r : rifts.values()) {
            float fade = fade(r, part);
            for (int i = 0; i < r.path.size() && i <= r.age; i += 2) ShotFx.spot(g, m, r.path.get(i).add(0, 0.35, 0), side, up, 0.9F + 0.15F * Mth.sin(time * 0.3F + i), 0, MAGMA, 0.55F * fade);
        }
        for (Door d : doors.values()) ShotFx.spot(g, m, d.at.add(0, 1.1, 0), side, up, 1.5F, 0, WAY, 0.45F * shown(d, part));
        buf.endBatch(WonderParts.GLOW);
        pose.popPose();
    }

    private static void flower(PoseStack pose, MultiBufferSource buf, Minecraft mc, Flower f, float part, float time) {
        float age = f.age + part, grown = Mth.clamp(age / WonderFinals.BLOOMS, 0, 1), k = 0.35F + 0.65F * grown * (2 - grown), open = Mth.clamp((age - WonderFinals.BLOOMS + 8) / 10F, 0, 1);
        int light = WonderTricksFx.light(mc, f.at.add(f.out.scale(0.3)), 7);
        pose.pushPose();
        pose.translate(f.at.x, f.at.y, f.at.z);
        pose.mulPose(f.turn);
        pose.mulPose(Axis.ZP.rotation(0.07F * Mth.sin(time * 0.09F + f.sort)));
        float s = 0.62F * k * Math.min(1, (f.left + 20 - age) / 10F);
        pose.scale(s, s, s);
        petals(pose, buf, light, f.color, open);
        pose.popPose();
    }

    /** One flower from its foot; also used on the gun. */
    static void petals(PoseStack pose, MultiBufferSource buf, int light, int color, float open) {
        WonderTricksFx.both("bullet_garden/stem", pose, buf, light);
        pose.pushPose();
        pose.translate(0, 0.5, 0);
        WonderTricksFx.both("bullet_garden/bud", pose, buf, light);
        for (int i = 0; i < 5; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(72 * i));
            pose.translate(0, 0.01, 0.05);
            pose.mulPose(Axis.XP.rotationDegrees(4 + 62 * open));
            WonderParts.part("bullet_garden/petal", pose, buf, light, RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS), (color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, false);
            pose.popPose();
        }
        pose.popPose();
    }

    private static void gum(PoseStack pose, MultiBufferSource buf, Minecraft mc, Ball b, float part, float time) {
        Vec3 at = b.was.lerp(b.at, part);
        float r = Mth.lerp(part, b.wasR, b.r), s = r * 2, wob = 0.05F * Mth.sin(time * 0.9F);
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.scale(s * (1 + wob), s * (1 - wob), s * (1 + wob));
        pose.mulPose(new Quaternionf(b.wasTurn).slerp(b.turn, part));
        WonderTricksFx.both("horde_roller/ball", pose, buf, WonderTricksFx.light(mc, at, 10));
        pose.popPose();
    }

    private static float fade(Rift r, float part) {
        return Mth.clamp((r.life - r.age - part) / 16F, 0, 1);
    }

    private static void slabs(PoseStack pose, MultiBufferSource buf, Minecraft mc, Rift r, float part) {
        for (int i = 0; i < r.path.size(); i++) {
            float since = r.age + part - i;
            if (since <= 0) break;
            float up = Math.min(1, since / 3F), fade = fade(r, part);
            up = (up < 1 ? up * 1.25F : 1 + 0.25F * Math.max(0, 1 - (since - 3) / 3F)) * fade;
            Vec3 at = r.path.get(i), way = r.path.get(Math.min(r.path.size() - 1, i + 1)).subtract(r.path.get(Math.max(0, i - 1)));
            float yaw = (float) Math.atan2(way.x, way.z);
            boolean end = i == r.path.size() - 1;
            int light = WonderTricksFx.light(mc, at.add(0, 0.6, 0), 9);
            for (int s = -1; s <= 1; s += 2) {
                int k = Math.floorMod(i * 7 + (s > 0 ? 3 : 0) + r.id, 5);
                if (k > 2 && !end) continue;
                pose.pushPose();
                pose.translate(at.x, at.y - 0.15, at.z);
                pose.mulPose(Axis.YP.rotation(yaw + s * Mth.HALF_PI));
                pose.translate(0, 0, 0.42);
                pose.mulPose(Axis.XP.rotationDegrees(22 + 7 * k));      // it leans away from the crack
                float size = end ? 2.1F : 1.25F + 0.2F * k;
                pose.scale(size, size * up, size);
                WonderTricksFx.both("faultline/slab" + k % 3, pose, buf, light);
                pose.popPose();
            }
        }
    }

    private static void crack(VertexConsumer v, Matrix4f m, Rift r, float part, float time) {
        float fade = fade(r, part);
        for (int i = 0; i + 1 < r.path.size() && i < r.age; i++) {
            Vec3 a = r.path.get(i).add(0, 0.06, 0), b = r.path.get(i + 1).add(0, 0.06, 0), way = b.subtract(a), x = new Vec3(-way.z, 0, way.x).normalize();
            float beat = 0.75F + 0.25F * Mth.sin(time * 0.25F - i * 0.7F);
            strip(v, m, a, b, x, 0.34, MAGMA, 0.8F * fade * beat);
            strip(v, m, a.add(0, 0.01, 0), b.add(0, 0.01, 0), x, 0.14, 0xFFE08A, fade * beat);
            // small ones off to the sides
            if (i % 2 == 0) {
                double s = i % 4 == 0 ? 1 : -1;
                Vec3 c = a.add(x.scale(s * 0.6)).add(way.scale(0.5)), d = c.add(x.scale(s * 0.45)).add(way.scale(0.7));
                strip(v, m, a, c, way.normalize(), 0.07, MAGMA, 0.8F * fade);
                strip(v, m, c, d, way.normalize(), 0.04, MAGMA, 0.6F * fade);
            }
        }
        // it stands up where it is running
        if (r.age < r.path.size()) {
            Vec3 at = r.path.get(r.age);
            for (int i = 0; i < 5; i++) {
                double a = i * 1.3 + r.age;
                ShotFx.line(v, m, at, at.add(0.4 * Math.cos(a), 1.3 + 0.4 * Math.sin(a * 3), 0.4 * Math.sin(a)), 0.09F, i % 2 == 0 ? MAGMA : 0xFFE08A, 1, 0);
            }
        }
    }

    private static void strip(VertexConsumer v, Matrix4f m, Vec3 a, Vec3 b, Vec3 x, double wide, int color, float strength) {
        ShotFx.vert(v, m, a.add(x.scale(wide)), color, strength);
        ShotFx.vert(v, m, a.subtract(x.scale(wide)), color, strength);
        ShotFx.vert(v, m, b.subtract(x.scale(wide)), color, strength);
        ShotFx.vert(v, m, b.add(x.scale(wide)), color, strength);
    }

    /** The light that goes round it, and what falls in. */
    private static void hole(VertexConsumer v, Matrix4f m, Orb o, float part, float time, Vec3 side, Vec3 up) {
        Vec3 at = o.was.lerp(o.at, part);
        float k = Math.min(1, (o.age + part) / 5F);
        // it always lies a little open to the one looking, each at its own slant
        double lean = 0.45 * o.tilt.x;
        Vec3 look = side.cross(up), x = side.scale(Math.cos(lean)).add(up.scale(Math.sin(lean)));
        Vec3 y = up.scale(Math.cos(lean)).subtract(side.scale(Math.sin(lean))).scale(0.42).add(look.scale(0.9));
        disc(v, m, at, x, y, 0.44 * k, 1.05 * k, time * 0.5, 0.95F);
        // the light from behind it, bent round
        WonderFx.ring(v, m, at, side, up, 0.4F * k, 0.045F, PALE, 0.9F);
        WonderFx.ring(v, m, at, side, up, 0.46F * k, 0.05F, HOT, 0.55F);
        for (int i = 0; i < 9; i++) {
            double a = i * 2.4, q = 1 - (time * 0.06 + i * 0.37) % 1, d = q * o.reach * 0.7, tilt = 0.6 * Math.sin(i * 3.1);
            Vec3 way = new Vec3(Math.cos(a + q * 2), tilt * 0.4, Math.sin(a + q * 2)), next = new Vec3(Math.cos(a + q * 2 + 0.35), tilt * 0.3, Math.sin(a + q * 2 + 0.35));
            ShotFx.line(v, m, at.add(way.scale(d)), at.add(next.scale(Math.max(0.2, d - 0.6))), 0.03F, i % 3 == 0 ? PALE : HOT, 0, 0.7F * k * (float) (1 - q * 0.6));
        }
        ShotFx.line(v, m, at.subtract(o.going.normalize().scale(Math.min(3, o.age * 0.42))), at, 0.12F, HOT, 0, 0.35F * k);
    }

    /** A flat ring of light, brighter on the side that comes towards you; also used on the gun. */
    static void disc(VertexConsumer v, Matrix4f m, Vec3 at, Vec3 x, Vec3 y, double in, double out, double turn, float strength) {
        int n = 24;
        double mid = in + (out - in) * 0.35;
        for (int i = 0; i < n; i++) {
            double a = i * 2 * Math.PI / n, b = (i + 1) * 2 * Math.PI / n;
            Vec3 p = x.scale(Math.cos(a)).add(y.scale(Math.sin(a))), q = x.scale(Math.cos(b)).add(y.scale(Math.sin(b)));
            float s = strength * (float) (0.65 + 0.35 * Math.sin(a - turn)), w = strength * (float) (0.65 + 0.35 * Math.sin(b - turn));
            ShotFx.vert(v, m, at.add(p.scale(in)), PALE, s);
            ShotFx.vert(v, m, at.add(q.scale(in)), PALE, w);
            ShotFx.vert(v, m, at.add(q.scale(mid)), HOT, w * 0.9F);
            ShotFx.vert(v, m, at.add(p.scale(mid)), HOT, s * 0.9F);
            ShotFx.vert(v, m, at.add(p.scale(mid)), HOT, s * 0.9F);
            ShotFx.vert(v, m, at.add(q.scale(mid)), HOT, w * 0.9F);
            ShotFx.vert(v, m, at.add(q.scale(out)), 0xC83C78, 0);
            ShotFx.vert(v, m, at.add(p.scale(out)), 0xC83C78, 0);
        }
    }

    private static float shown(Door d, float part) {
        return Math.min(1, (d.age + part) / 8F) * Mth.clamp((d.left + 20) / 10F, 0, 1);
    }

    private static void door(PoseStack pose, MultiBufferSource buf, Minecraft mc, Door d, float part) {
        float k = shown(d, part), swing = Mth.clamp((d.age + part - 6) / 10F, 0, 1);
        pose.pushPose();
        pose.translate(d.at.x, d.at.y, d.at.z);
        pose.mulPose(Axis.YP.rotation(d.yaw));
        pose.scale(1.15F * k, 1.15F * k, 1.15F * k);
        doorway(pose, buf, WonderTricksFx.light(mc, d.at.add(0, 1, 0), 10), swing, true);
        pose.popPose();
    }

    /** The door about the middle of its sill; also used on the gun. */
    static void doorway(PoseStack pose, MultiBufferSource buf, int light, float open, boolean lit) {
        WonderTricksFx.both("exit_wound/post", pose, buf, light);
        if (open > 0.02F) WonderTricksFx.both("exit_wound/beyond", pose, buf, LightTexture.FULL_BRIGHT);
        pose.pushPose();
        pose.translate(-7.3 / 16, 0, 0.05);
        pose.mulPose(Axis.YP.rotationDegrees(-112 * open * (2 - open)));
        pose.scale(-1, 1, -1);          // the shapes count x to the left
        WonderTricksFx.both("exit_wound/leaf", pose, buf, light);
        pose.popPose();
        pose.pushPose();
        pose.translate(0, 31 / 16.0, 0);
        WonderTricksFx.both("exit_wound/sign", pose, buf, light);
        WonderTricksFx.both("exit_wound/lamp", pose, buf, lit ? LightTexture.FULL_BRIGHT : LightTexture.pack(3, 3));
        pose.popPose();
    }

    private static void beacon(VertexConsumer v, Matrix4f m, Door d, float part, float time) {
        float k = shown(d, part);
        Vec3 at = d.at.add(0, 0.05, 0);
        for (int i = 0; i < 3; i++) {
            float q = (time * 0.03F + i / 3F) % 1;
            WonderFx.ring(v, m, at, new Vec3(1, 0, 0), new Vec3(0, 0, 1), 1.5F - q, 0.05F, WAY, k * q * (1 - q) * 3);
        }
        // to be found from afar
        ShotFx.line(v, m, at.add(0, 2.7, 0), at.add(0, 9, 0), 0.1F, WAY, 0.7F * k, 0);
    }

    private static void mark(VertexConsumer v, Matrix4f m, Minecraft mc, Mark k, float part, float time, Vec3 side, Vec3 up) {
        float l = k.left(part), t = 1 - l;
        Vec3 at = k.at.get(0);
        switch (k.m.kind()) {
            case BLOOM -> {
                Vec3 to = k.at.get(1), head = at.lerp(to, Math.min(1, t * 2.2)), tail = at.lerp(to, Math.max(0, t * 2.2 - 0.6));
                ShotFx.line(v, m, tail, head, 0.07F, k.m.who(), 0, 1);
                ShotFx.line(v, m, tail, head, 0.025F, 0xFFFFFF, 0, 1);
                for (int i = 0; i < 5; i++) {
                    Vec3 d = side.scale(Math.cos(i * 1.257)).add(up.scale(Math.sin(i * 1.257)));
                    ShotFx.line(v, m, at.add(d.scale(0.1 + 0.5 * t)), at.add(d.scale(0.25 + 0.8 * t)), 0.08F, k.m.who(), l, 0);
                }
            }
            case STREAMS -> {
                Entity by = mc.level.getEntity(k.m.who());
                boolean me = by == mc.player && mc.options.getCameraType().isFirstPerson();
                float h = Math.min(1, l * 1.8F);
                Vec3 way = k.at.get(1).subtract(at).normalize(), x = WonderFx.across(way);
                Vec3 eye = by == null ? at : by.getEyePosition(part);
                Vec3 from = eye.add(way.scale(me ? 1.7 : 1.9)).add(0, me ? -0.42 : -0.5, 0).add(x.scale(me ? 0.12 : 0.2));
                for (int i = 1; i < k.at.size(); i++) {
                    Vec3 to = k.at.get(i);
                    int c = i == 1 ? 0xFFFFFF : GLASS[(i + k.m.a()) % 6];
                    ShotFx.line(v, m, from.lerp(to, 0.02 + 0.12 * t), to, i == 1 ? 0.04F : 0.17F, c, 0.7F * h, h);
                    if (i == 1) continue;
                    ShotFx.line(v, m, from.lerp(to, 0.02 + 0.12 * t), to, 0.05F, 0xFFFFFF, 0.6F * h, h);
                    // a piece of coloured glass turns where it ends
                    double a = time * 0.4 + i;
                    for (int j = 0; j < 3; j++) {
                        Vec3 p = side.scale(Math.cos(a + j * 2.094)).add(up.scale(Math.sin(a + j * 2.094))), q = side.scale(Math.cos(a + j * 2.094 + 2.094)).add(up.scale(Math.sin(a + j * 2.094 + 2.094)));
                        ShotFx.line(v, m, to.add(p.scale(0.3)), to.add(q.scale(0.3)), 0.05F, c, l, l);
                    }
                }
            }
            case POP -> {
                WonderFx.ring(v, m, at, side, up, k.m.size() * (0.25F + 0.8F * t), 0.16F * l, PINK, l);
                for (int i = 0; i < 14; i++) {
                    double a = i * 0.449, h = Math.sin(i * 2.7);
                    Vec3 d = new Vec3(Math.cos(a), h * 0.8, Math.sin(a)).normalize();
                    ShotFx.line(v, m, at.add(d.scale(k.m.size() * t * 0.5)), at.add(d.scale(k.m.size() * (0.4 + 0.7 * t))), 0.12F, i % 3 == 0 ? 0xFFFFFF : PINK, 0, l);
                }
            }
            case SHUT -> {
                WonderFx.ring(v, m, at, side, up, k.m.size() * l, 0.08F, HOT, 0.4F + 0.6F * t);
                for (int i = 0; i < 8; i++) {
                    Vec3 d = side.scale(Math.cos(i * 0.785 + t * 2)).add(up.scale(Math.sin(i * 0.785 + t * 2)));
                    ShotFx.line(v, m, at.add(d.scale(k.m.size() * l * 1.2)), at.add(d.scale(k.m.size() * l * 0.5)), 0.05F, PALE, 0, l);
                }
            }
            case LEAVE -> {
                // a red cut that closes where the player was, a green one where the player is
                for (int j = 0; j < 2; j++) {
                    Vec3 c = k.at.get(j).add(0, 1.05, 0);
                    int color = j == 0 ? WOUND : WAY;
                    double tall = 1.35 * (j == 0 ? 0.4 + 0.6 * l : 0.6 + 0.4 * t), wide = 0.42 * l;
                    Vec3 was = c.add(up.scale(tall)), other = was;
                    for (int i = 1; i <= 8; i++) {
                        double q = i / 8.0, y = tall * (1 - 2 * q), w = wide * Math.sin(q * Math.PI) * (i % 2 == 0 ? 1 : 0.55);
                        Vec3 p = c.add(up.scale(y)).add(side.scale(w)), o = c.add(up.scale(y)).subtract(side.scale(w * 0.9));
                        ShotFx.line(v, m, was, p, 0.07F, color, l, l);
                        ShotFx.line(v, m, other, o, 0.07F, color, l, l);
                        ShotFx.line(v, m, o, p, 0.12F, color, 0.5F * l, 0.5F * l);
                        was = p;
                        other = o;
                    }
                    WonderFx.ring(v, m, k.at.get(j).add(0, 0.08, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), (j == 0 ? k.m.size() : 2.2F) * (0.2F + 0.8F * t), 0.1F, color, l);
                }
            }
            default -> { }
        }
    }
}
