package dev.nightblock;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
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

/** Client: what WonderTricks's weapons leave in the world, drawn (0.124.0). Comes in by the same message as WonderFx's. */
final class WonderTricksFx {
    private WonderTricksFx() {}

    /** who: the monster, a: whose it is, b: ticks (0: its service is over). SABRE who: the ally, a: whom it strikes; at: from, to */
    static final int TURN = 60, SABRE = 61;
    /** who: the potato, a: who has it (-1: it bursts), b: ticks, size: how often it was passed on, or how wide it bursts; at: where */
    static final int POTATO = 62;
    /** who, a: what was won, b: 0 lost, 1 won, 2 the reels turn. PAYLINE who, a: won; at: the gun, then where each shot ends. COINS at: where */
    static final int REELS = 63, PAYLINE = 64, COINS = 65;
    /** who, a: shots towards the next hole. HOLE who: the hole, a: whose, b: ticks; at: where, whom it looks at. THROUGH who: the hole, a: whose; at: from, to */
    static final int CHARGE = 66, HOLE = 67, THROUGH = 68;
    /** who: the plant, a: whose (-1: it has eaten), b: ticks (0: it withers), size: how big; at: where. SNAP who: the plant, a: whom */
    static final int PLANT = 69, SNAP = 70;
    /** who, a: how many it meets, b: ticks; at: from, to. REAL who: the monster; at: where */
    static final int GHOST = 71, REAL = 72;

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

    private static final class Ally {
        final int owner, all;
        int left, age;
        Ally(int owner, int left) { this.owner = owner; this.left = all = left; }
    }

    private static final class Spud {
        int holder, left, all, passes, flight;
        Vec3 from, at, was;
    }

    private static final class Reel {
        int won, was;
        float turned = -1000, settled = -1000;
        boolean lost;
    }

    private static final class Hole {
        final int owner, all;
        final Vec3 at, to;
        int left, age;
        float shot = -1000;
        Hole(Net.Wfx m) { owner = m.a(); left = all = m.b(); at = new Vec3(m.at().get(0)); to = new Vec3(m.at().get(1)); }
    }

    private static final class Plant {
        final Vec3 at;
        final float turn;
        int owner, left, age, prey = -1;
        float size, shown, snapped = -1000, ate = -1000, yaw;
        Plant(Vec3 at) { this.at = at; turn = yaw = (float) (at.x * 13.7 + at.z * 7.3) % Mth.TWO_PI; }
    }

    /** A coin, or a crumb of hot potato, on its way. */
    private static final class Bit {
        Vec3 at, was, going;
        final String part;
        final float size, spin;
        int age;
        boolean down;
        Bit(Vec3 at, Vec3 going, String part, float size, float spin) { this.at = was = at; this.going = going; this.part = part; this.size = size; this.spin = spin; }
    }

    private static final List<Mark> marks = new ArrayList<>();
    private static final Map<Integer, Ally> allies = new HashMap<>();
    private static final Map<Integer, Spud> spuds = new HashMap<>();
    private static final Map<Integer, Reel> reels = new HashMap<>();
    private static final Map<Integer, Integer> charges = new HashMap<>();
    private static final Map<Integer, Hole> holes = new HashMap<>();
    private static final Map<Integer, Plant> plants = new HashMap<>();
    private static final Map<Integer, Float> curtain = new HashMap<>(), turned = new HashMap<>();
    private static final List<Bit> bits = new ArrayList<>();
    private static final List<Integer> behind = new ArrayList<>();

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            Minecraft mc = Minecraft.getInstance();
            if (e.phase == TickEvent.Phase.END && !mc.isPaused()) tick(mc);
        });
        MinecraftForge.EVENT_BUS.addListener(WonderTricksFx::render);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> clear());
    }

    private static void clear() {
        marks.clear();
        bits.clear();
        behind.clear();
        for (Map<?, ?> m : List.of(allies, spuds, reels, charges, holes, plants, curtain, turned)) m.clear();
    }

    static void on(Net.Wfx m) {
        Minecraft mc = Minecraft.getInstance();
        float now = WonderParts.time();
        switch (m.kind()) {
            case TURN -> {
                if (m.b() <= 0) allies.remove(m.who());
                else {
                    allies.put(m.who(), new Ally(m.a(), m.b()));
                    turned.put(m.a(), now);
                }
                add(new Net.Wfx(TURN, m.who(), m.a(), 14, m.b() <= 0 ? 1 : 0, m.at()));
            }
            case POTATO -> {
                Vec3 at = new Vec3(m.at().get(0));
                if (m.a() < 0) {
                    Spud s = spuds.remove(m.who());
                    add(m);
                    throwBits(mc, at, 16, 0.3, "hot_potato/crumb", 1);
                    return;
                }
                Spud s = spuds.computeIfAbsent(m.who(), k -> new Spud());
                s.from = s.at == null ? at.add(0, 0.6, 0) : s.at;
                if (s.at == null) s.at = s.was = at;
                s.flight = 6;
                s.holder = m.a();
                s.left = m.b();
                s.all = Math.max(s.all, m.b());
                s.passes = Math.round(m.size());
            }
            case REELS -> {
                Reel r = reels.computeIfAbsent(m.who(), k -> new Reel());
                if (m.b() == 2) r.turned = now;
                else {
                    r.was = r.won;
                    r.won = m.a();
                    r.lost = m.b() == 0;
                    r.settled = now;
                }
            }
            case COINS -> {
                add(m);
                throwBits(mc, new Vec3(m.at().get(0)), 9, 0.26, "jackpot/coin", 1);
            }
            case CHARGE -> charges.put(m.who(), m.a());
            case HOLE -> {
                holes.put(m.who(), new Hole(m));
                charges.put(m.a(), WonderTricks.EVERY);
            }
            case THROUGH -> {
                Hole h = holes.get(m.who());
                if (h != null) h.shot = now;
                add(m);
            }
            case PLANT -> {
                Plant o = plants.get(m.who());
                if (m.b() <= 0) {
                    if (o != null) o.left = Math.min(o.left, 12);
                    return;
                }
                if (o == null) plants.put(m.who(), o = new Plant(new Vec3(m.at().get(0))));
                if (m.a() >= 0) o.owner = m.a();
                else o.ate = now;
                o.left = m.b();
                o.size = m.size();
            }
            case SNAP -> {
                Plant o = plants.get(m.who());
                if (o == null) return;
                o.snapped = now;
                o.prey = m.a();
                Vec3 to = new Vec3(m.at().get(0)).subtract(o.at);
                o.yaw = (float) Math.atan2(-to.x, -to.z);
            }
            case GHOST -> {
                curtain.put(m.who(), now);
                add(m);
            }
            default -> add(m);
        }
    }

    private static void add(Net.Wfx m) {
        if (marks.size() > 200) marks.remove(0);
        marks.add(new Mark(m));
    }

    private static void throwBits(Minecraft mc, Vec3 at, int n, double hard, String part, float size) {
        var r = mc.level.random;
        for (int i = 0; i < n && bits.size() < 200; i++) {
            Vec3 way = new Vec3(r.nextGaussian(), Math.abs(r.nextGaussian()) + 0.7, r.nextGaussian()).scale(hard * (0.4 + 0.6 * r.nextDouble()));
            bits.add(new Bit(at, way, part, size * (0.6F + 0.6F * r.nextFloat()), r.nextFloat() * 50 - 25));
        }
    }

    // ------------------------------------------------------------------ what the guns show (WonderTricksLooks)

    private static float since(float then) {
        float s = WonderParts.time() - then;
        return s < 0 ? 1000 : s;
    }

    static int allies(int who) {
        int n = 0;
        for (Ally a : allies.values()) if (a.owner == who) n++;
        return n;
    }

    static float turned(int who) {
        return since(turned.getOrDefault(who, -1000F));
    }

    /** 0: no potato about, else how near the first is to bursting, up to 1. */
    static float hottest() {
        float k = 0;
        for (Spud s : spuds.values()) k = Math.max(k, 1 - 0.85F * s.left / Math.max(1F, s.all));
        return k;
    }

    static int won(int who) {
        Reel r = reels.get(who);
        return r == null ? 0 : r.won;
    }

    static float settled(int who) {
        Reel r = reels.get(who);
        return r == null ? 1000 : since(r.settled);
    }

    static boolean lost(int who) {
        Reel r = reels.get(who);
        return r != null && r.lost;
    }

    /** The reels turn until the burst has landed. */
    static boolean turning(int who) {
        Reel r = reels.get(who);
        return r != null && since(r.turned) < 40 && since(r.turned) < since(r.settled);
    }

    static int charge(int who) {
        return charges.getOrDefault(who, 0);
    }

    /** 0 shut, 1 open. */
    static float hole(int who) {
        float k = 0;
        for (Hole h : holes.values()) if (h.owner == who) k = Math.max(k, Math.min(1, Math.min(h.age / 4F, h.left / 4F)));
        return k;
    }

    static int plants(int who) {
        int n = 0;
        for (Plant o : plants.values()) if (o.owner == who) n++;
        return n;
    }

    static float snapped(int who) {
        float k = 1000;
        for (Plant o : plants.values()) if (o.owner == who) k = Math.min(k, since(o.snapped));
        return k;
    }

    static float curtain(int who) {
        return since(curtain.getOrDefault(who, -1000F));
    }

    /** How many the walls hide from the one who plays here. */
    static int hidden(int who) {
        var p = Minecraft.getInstance().player;
        return p != null && p.getId() == who ? behind.size() : 0;
    }

    // ------------------------------------------------------------------ each tick

    private static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            clear();
            return;
        }
        marks.removeIf(k -> ++k.age > k.m.b());
        allies.entrySet().removeIf(e -> {
            e.getValue().age++;
            return --e.getValue().left < -20 || mc.level.getEntity(e.getKey()) == null && e.getValue().age > 40;
        });
        spuds.values().removeIf(s -> {
            s.was = s.at;
            Entity of = mc.level.getEntity(s.holder);
            Vec3 to = of == null ? s.at : of.position().add(0, of.getBbHeight() + 0.25, 0);
            if (s.flight > 0) {
                // from hand to hand in a bow
                float q = 1 - --s.flight / 6F;
                s.at = s.from.lerp(to, q).add(0, 1.1 * 4 * q * (1 - q), 0);
            } else s.at = to;
            if (mc.level.random.nextInt(3) == 0) mc.level.addParticle(ParticleTypes.SMOKE, s.at.x, s.at.y + 0.2, s.at.z, 0, 0.03, 0);
            return --s.left < -20;
        });
        holes.values().removeIf(h -> {
            h.age++;
            if (--h.left <= 0) charges.put(h.owner, 0);
            return h.left <= 0;
        });
        plants.values().removeIf(o -> {
            o.age++;
            o.shown += (o.size - o.shown) * 0.3F;
            return --o.left <= 0;
        });
        bits.removeIf(s -> {
            s.was = s.at;
            if (!s.down) {
                Vec3 to = s.at.add(s.going);
                var hit = mc.level.clip(new ClipContext(s.at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
                if (hit.getType() != HitResult.Type.MISS) {
                    Vec3 n = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
                    to = hit.getLocation().add(n.scale(0.03));
                    s.going = s.going.subtract(n.scale(1.5 * s.going.dot(n))).scale(0.55);
                    if (s.going.lengthSqr() < 0.006) s.down = true;
                }
                s.at = to;
                s.going = s.going.add(0, -0.05, 0).scale(0.97);
            }
            return ++s.age > 40;
        });
        look(mc);
    }

    /** With the Phantom in hand: the monsters that a wall hides. */
    private static void look(Minecraft mc) {
        if (!WonderTricksFx.holding(mc.player, "phantom")) {
            behind.clear();
            return;
        }
        if (mc.level.getGameTime() % 4 != 0) return;
        behind.clear();
        for (Entity o : mc.level.entitiesForRendering()) {
            if (o instanceof Mob m && m instanceof Enemy && m.isAlive() && !m.isInvisible() && m.distanceToSqr(mc.player) < 36 * 36 && !mc.player.hasLineOfSight(m)) behind.add(m.getId());
        }
    }

    private static boolean holding(LivingEntity who, String id) {
        var held = who.getMainHandItem();
        return held.hasTag() && ("nightblock:" + id).equals(held.getTag().getString("GunId"));
    }

    // ------------------------------------------------------------------ in the world

    private static final int BLUE = 0x4A8CFF, RED = 0xFF4A3C, HOT = 0xFF8A2A, GOLD = 0xFFC840, VOID = 0x9A5CFF, RIM = 0xFF9A4A, LEAF = 0x7AE05A, PINK = 0xE05AC8, PALE = 0xE8E4FF, ROSE = 0xE03050;
    private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);

    /** Seen through walls. */
    private static final class Through extends RenderType {
        private Through() { super("", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, true, () -> {}, () -> {}); }
        static final RenderType SIGHT = RenderType.create("nightblock_sight", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, true,
                CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(LIGHTNING_TRANSPARENCY).setDepthTestState(NO_DEPTH_TEST)
                        .setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
        static final RenderType DARK = RenderType.create("nightblock_dark", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, true,
                CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).createCompositeState(false));
    }

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (marks.isEmpty() && allies.isEmpty() && spuds.isEmpty() && holes.isEmpty() && plants.isEmpty() && bits.isEmpty() && behind.isEmpty()) return;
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

        for (Map.Entry<Integer, Ally> a : allies.entrySet()) banner(pose, buf, mc, a.getKey(), a.getValue(), part, time);
        for (Spud s : spuds.values()) potato(pose, buf, mc, s, part, time);
        for (Plant o : plants.values()) plant(pose, buf, mc, o, part, time);
        for (Bit b : bits) bit(pose, buf, mc, b, part);
        for (Mark k : marks) if (k.m.kind() == GHOST) mask(pose, buf, k, part, eye);
        buf.endBatch(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        buf.endBatch(RenderType.entityTranslucentEmissive(InventoryMenu.BLOCK_ATLAS));

        if (!holes.isEmpty()) {
            VertexConsumer d = buf.getBuffer(Through.DARK);
            for (Hole h : holes.values()) disc(d, m, h, part);
            buf.endBatch(Through.DARK);
        }
        if (!behind.isEmpty()) {
            VertexConsumer s = buf.getBuffer(Through.SIGHT);
            for (int id : behind) sight(s, m, mc, id, part, time, left, up);
            buf.endBatch(Through.SIGHT);
        }

        VertexConsumer v = buf.getBuffer(RenderType.lightning());
        for (Mark k : marks) {
            float l = k.left(part), t = 1 - l;
            Vec3 at = k.at.get(0);
            switch (k.m.kind()) {
                case TURN -> {
                    int c = k.m.size() > 0 ? PALE : BLUE;
                    for (int i = 0; i < 3; i++) WonderFx.ring(v, m, at.add(0, 0.1 + (0.7 + 0.5 * i) * t * 1.6, 0), X, Z, 0.8F + 0.2F * i, 0.06F, i == 1 ? 0xFFFFFF : c, l);
                    // the coat is thrown over: red strips fall away, blue ones rise
                    for (int i = 0; i < 12; i++) {
                        double a = i * Math.PI / 6 + t * 3;
                        Vec3 d = new Vec3(Math.cos(a) * 0.8, 0, Math.sin(a) * 0.8), p = at.add(d).add(0, 1 + (i % 2 == 0 ? 1 : -1) * t, 0);
                        ShotFx.line(v, m, p, p.add(0, 0.5, 0), 0.06F, i % 2 == 0 ? c : RED, l, 0);
                    }
                }
                case SABRE -> {
                    // a cut across, from one side to the other
                    Vec3 to = k.at.get(1), way = to.subtract(at).multiply(1, 0, 1).normalize(), s = WonderFx.across(way), was = null;
                    for (int i = 0; i <= 10; i++) {
                        double q = i / 10.0, a = (q - 0.5) * 2.4;
                        Vec3 p = to.subtract(way.scale(0.5)).add(s.scale(Math.sin(a) * 1.0)).add(way.scale(Math.cos(a) * 0.4)).add(0, 0.5 - q, 0);
                        float on = Mth.clamp(1 - Math.abs((float) q - t * 1.4F) * 3, 0, 1);
                        if (was != null) ShotFx.line(v, m, was, p, 0.07F, i % 3 == 0 ? 0xFFFFFF : BLUE, on, on);
                        was = p;
                    }
                }
                case POTATO -> {
                    float s = Mth.sqrt(t), r = k.m.size();
                    WonderFx.ring(v, m, at, X, Z, r * s, 0.12F * l + 0.02F, HOT, l);
                    WonderFx.ring(v, m, at, left, up, r * 0.7F * s, 0.1F * l + 0.02F, GOLD, l);
                    for (int i = 0; i < 18; i++) {
                        double a = i * 2.4;
                        Vec3 d = new Vec3(Math.cos(a), 0.9 * Math.sin(i * 1.3) + 0.3, Math.sin(a)).normalize();
                        ShotFx.line(v, m, at.add(d.scale(r * s * 0.55)), at.add(d.scale(r * s)), 0.07F, i % 3 == 0 ? 0xFFF4C0 : HOT, 0, l);
                    }
                }
                case PAYLINE -> {
                    boolean top = k.m.a() >= WonderTricks.MOST_WON;
                    for (int i = 1; i < k.at.size(); i++) {
                        int c = top ? i % 2 == 0 ? GOLD : 0xFFFFFF : k.m.a() == 1 ? RED : k.m.a() == 2 ? GOLD : 0x5CFFB0;
                        // a bright streak that runs from the gun to where the shot ends
                        Vec3 to = k.at.get(i), run = to.subtract(at);
                        double far = run.length(), head = Math.min(far, 4 + far * t * 1.6), tail = Math.max(0, head - 9);
                        if (tail < far) ShotFx.line(v, m, at.add(run.scale(tail / far)), at.add(run.scale(head / far)), top ? 0.1F : 0.075F, c, 0.35F * l, l);
                    }
                }
                case COINS -> WonderFx.ring(v, m, at, left, up, k.m.size() * 0.55F * Mth.sqrt(t), 0.035F, GOLD, 0.8F * l);
                case THROUGH -> {
                    ShotFx.line(v, m, at, k.at.get(1), 0.06F, VOID, 0.9F * l, 0.6F * l);
                    ShotFx.line(v, m, at, k.at.get(1), 0.02F, 0xFFFFFF, l, l);
                }
                case GHOST -> wake(v, m, mc, k, part, time);
                case REAL -> {
                    // for a moment it is there: a face, and torn silk
                    for (int i = 0; i < 9; i++) {
                        double a = i * 0.698 + at.x;
                        Vec3 d = left.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
                        ShotFx.line(v, m, at.add(d.scale(0.2 + 0.5 * t)), at.add(d.scale(0.5 + 0.9 * t)).add(up.scale(0.12 * Math.sin(i * 2 + time))), 0.05F, i % 3 == 0 ? ROSE : PALE, l, 0);
                    }
                }
                default -> { }
            }
        }
        for (Map.Entry<Integer, Ally> a : allies.entrySet()) {
            Entity of = mc.level.getEntity(a.getKey());
            if (of == null) continue;
            Vec3 at = of.getPosition(part).add(0, 0.06, 0);
            Ally k = a.getValue();
            float r = of.getBbWidth() * 0.5F + 0.45F, done = Mth.clamp(k.left / (float) k.all, 0, 1);
            // the ring on the ground is its time
            for (int i = 0; i < 24; i++) if (i < Math.ceil(24 * done)) {
                double x = i * Math.PI / 12, y = x + Math.PI / 15;
                ShotFx.line(v, m, at.add(Math.cos(x) * r, 0, Math.sin(x) * r), at.add(Math.cos(y) * r, 0, Math.sin(y) * r), 0.06F, i % 6 == 0 ? 0xFFFFFF : BLUE, 0.9F, 0.9F);
            }
        }
        for (Hole h : holes.values()) rim(v, m, h, part, time);
        for (Plant o : plants.values()) if (o.age < 16) WonderFx.ring(v, m, o.at.add(0, 0.05, 0), X, Z, 0.9F * (o.age + part) / 16, 0.06F, LEAF, 1 - (o.age + part) / 16);
        buf.endBatch(RenderType.lightning());

        VertexConsumer g = buf.getBuffer(WonderParts.GLOW);
        for (Mark k : marks) {
            float l = k.left(part), t = 1 - l;
            Vec3 at = k.at.get(0);
            switch (k.m.kind()) {
                case TURN -> ShotFx.spot(g, m, at.add(0, 1, 0), left, up, 1.5F * l, 0, k.m.size() > 0 ? PALE : BLUE, 0.7F * l);
                case POTATO -> {
                    ShotFx.spot(g, m, at, left, up, k.m.size() * (0.6F + 0.5F * t), 0, HOT, l);
                    ShotFx.spot(g, m, at, left, up, k.m.size() * 0.45F, 0, 0xFFF4C0, l * l);
                }
                case PAYLINE -> {
                    for (int i = 1; i < k.at.size(); i++) ShotFx.spot(g, m, k.at.get(i), left, up, 0.25F * l, 0, k.m.a() == 1 ? RED : GOLD, l);
                }
                case COINS -> ShotFx.spot(g, m, at, left, up, 1.4F * l, 0, GOLD, 0.8F * l);
                case THROUGH -> ShotFx.spot(g, m, k.at.get(1), left, up, 0.5F * l, 0, VOID, l);
                case REAL -> ShotFx.spot(g, m, at, left, up, 0.9F * l, 0, PALE, 0.7F * l);
                default -> { }
            }
        }
        for (Spud s : spuds.values()) {
            float k = 1 - Mth.clamp((s.left - part) / Math.max(1F, s.all), 0, 1), beat = 0.5F + 0.5F * Mth.sin(time * (0.5F + 2.2F * k));
            ShotFx.spot(g, m, s.was.lerp(s.at, part).add(0, 0.12, 0), left, up, 0.45F + 0.09F * s.passes + 0.25F * beat * k, 0, k > 0.7F && beat > 0.5F ? 0xFFF4C0 : HOT, 0.35F + 0.5F * k);
        }
        for (Hole h : holes.values()) {
            float on = open(h, part), hit = Math.max(0, 1 - since(h.shot) / 5);
            ShotFx.spot(g, m, h.at, left, up, 1.5F * on + 0.4F * hit, 0, VOID, 0.45F * on + 0.3F * hit);
            for (int i = 0; i < 9; i++) {
                double a = i * 0.698 - time * 0.21, q = 1.0 + 0.5 * ((i * 0.37 + 1 - (time * 0.045) % 1) % 1);
                Vec3 n = h.to.subtract(h.at).normalize(), x = WonderFx.across(n), y = x.cross(n);
                ShotFx.spot(g, m, h.at.add(x.scale(Math.cos(a) * q * on)).add(y.scale(Math.sin(a) * q * on)), left, up, 0.08F, 0, i % 2 == 0 ? 0xFFFFFF : RIM, on);
            }
        }
        for (Plant o : plants.values()) {
            float s = grown(o, part), bite = Math.max(0, 1 - since(o.snapped) / 8);
            ShotFx.spot(g, m, o.at.add(0, 1.1 * s, 0), left, up, (0.5F + 0.6F * bite) * s, 0, PINK, 0.25F + 0.5F * bite);
            // pollen
            for (int i = 0; i < 4; i++) {
                float q = (time * 0.02F + i * 0.25F + o.turn) % 1;
                if (q < 0) q += 1;
                double a = i * 1.7 + time * 0.03;
                ShotFx.spot(g, m, o.at.add(Math.cos(a) * 0.6 * s, (0.3 + 1.6 * q) * s, Math.sin(a) * 0.6 * s), left, up, 0.05F, 0, LEAF, Mth.sin(q * Mth.PI));
            }
        }
        for (Mark k : marks) if (k.m.kind() == GHOST) {
            float q = (k.age + part) * (float) WonderTricks.FLOATS;
            Vec3 way = k.at.get(1).subtract(k.at.get(0));
            double far = way.length();
            if (q < far) ShotFx.spot(g, m, k.at.get(0).add(way.scale(q / far)), left, up, 0.4F, 0, PALE, 0.6F);
        }
        buf.endBatch(WonderParts.GLOW);
        pose.popPose();
    }

    private static int light(Minecraft mc, Vec3 at, int least) {
        return Math.max(LevelRenderer.getLightColor(mc.level, BlockPos.containing(at)), LightTexture.pack(least, 0));
    }

    private static void both(String name, PoseStack pose, MultiBufferSource buf, int light) {
        WonderParts.part(name, pose, buf, light, RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS), 1, 1, 1, false);
    }

    // --- Turncoat

    /** A blue flag over its head, on a pole. */
    private static void banner(PoseStack pose, MultiBufferSource buf, Minecraft mc, int id, Ally a, float part, float time) {
        Entity of = mc.level.getEntity(id);
        if (of == null || a.left <= 0) return;
        Vec3 at = of.getPosition(part).add(0, of.getBbHeight(), 0);
        float in = Math.min(1, (a.age + part) / 6), yaw = of instanceof LivingEntity l ? Mth.rotLerp(part, l.yBodyRotO, l.yBodyRot) : of.getYRot();
        int light = light(mc, at, 9);
        pose.pushPose();
        pose.translate(at.x, at.y - 0.35 + 0.35 * in, at.z);
        pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        // strapped to its back
        pose.translate(0, 0, 0.22 + of.getBbWidth() * 0.2);
        pose.mulPose(Axis.XP.rotationDegrees(8 + 3 * Mth.sin(time * 0.3F)));
        both("turncoat/pole", pose, buf, light);
        pose.translate(0, 13.5 / 16, 0);
        for (int i = 0; i < 5; i++) {
            pose.mulPose(Axis.YP.rotationDegrees((i == 0 ? 0 : 1) * 15 * Mth.sin(time * 0.45F - i * 1.0F)));
            both(i == 2 ? "turncoat/cloth_star" : i == 4 ? "turncoat/cloth_end" : "turncoat/cloth", pose, buf, light);
            pose.translate(-2.2 / 16, 0, 0);
        }
        pose.popPose();
    }

    // --- Hot Potato

    private static void potato(PoseStack pose, MultiBufferSource buf, Minecraft mc, Spud s, float part, float time) {
        Vec3 at = s.was.lerp(s.at, part);
        float k = 1 - Mth.clamp((s.left - part) / Math.max(1F, s.all), 0, 1), size = 0.85F + 0.1F * s.passes, hop = s.flight > 0 ? 0 : Math.abs(Mth.sin(time * (0.5F + k))) * 0.12F;
        float beat = 0.5F + 0.5F * Mth.sin(time * (0.5F + 2.2F * k));
        size *= 1 + 0.18F * k * beat;
        pose.pushPose();
        pose.translate(at.x, at.y + hop, at.z);
        pose.mulPose(Axis.YP.rotationDegrees(time * 9));
        if (s.flight > 0) pose.mulPose(Axis.XP.rotationDegrees(time * 40));
        pose.scale(size, size, size);
        both("hot_potato/potato", pose, buf, light(mc, at, 10));
        float red = Mth.clamp(0.15F + 0.12F * s.passes + 0.6F * k * beat, 0, 1);
        WonderParts.part("hot_potato/heat", pose, buf, LightTexture.FULL_BRIGHT, RenderType.entityTranslucentEmissive(InventoryMenu.BLOCK_ATLAS), red, red, red, true);
        pose.popPose();
    }

    private static void bit(PoseStack pose, MultiBufferSource buf, Minecraft mc, Bit s, float part) {
        Vec3 at = s.was.lerp(s.at, part);
        float k = s.size * Math.min(1, (40 - s.age - part) / 8);
        if (k <= 0) return;
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotationDegrees((s.down ? 0 : s.age + part) * s.spin + s.spin * 7));
        if (!s.down) pose.mulPose(Axis.XP.rotationDegrees((s.age + part) * s.spin * 1.4F));
        pose.scale(k, k, k);
        both(s.part, pose, buf, light(mc, at, 11));
        pose.popPose();
    }

    // --- Wormhole

    private static float open(Hole h, float part) {
        float in = Math.min(1, (h.age + part) / 4), out = Mth.clamp((h.left - part) / 4, 0, 1);
        return (in + 0.3F * Mth.sin(in * Mth.PI)) * out;
    }

    /** The hole itself: nothing, blacker than the night. */
    private static void disc(VertexConsumer v, Matrix4f m, Hole h, float part) {
        Vec3 n = h.to.subtract(h.at).normalize(), x = WonderFx.across(n), y = x.cross(n);
        float r = 0.82F * open(h, part);
        int sides = 20;
        for (int i = 0; i < sides; i += 2) {
            Vec3[] p = {h.at, edge(h.at, x, y, r, i, sides), edge(h.at, x, y, r, i + 1, sides), edge(h.at, x, y, r, i + 2, sides)};
            for (int j = 0; j < 4; j++) v.vertex(m, (float) p[j].x, (float) p[j].y, (float) p[j].z).color(0.03F, 0, 0.07F, 0.98F).endVertex();
        }
    }

    private static Vec3 edge(Vec3 c, Vec3 x, Vec3 y, float r, int i, int of) {
        double a = i * Math.PI * 2 / of;
        return c.add(x.scale(Math.cos(a) * r)).add(y.scale(Math.sin(a) * r));
    }

    private static void rim(VertexConsumer v, Matrix4f m, Hole h, float part, float time) {
        Vec3 n = h.to.subtract(h.at).normalize(), x = WonderFx.across(n), y = x.cross(n);
        float on = open(h, part), hit = Math.max(0, 1 - since(h.shot) / 5);
        WonderFx.ring(v, m, h.at, x, y, (0.84F + 0.1F * hit) * on, 0.09F, RIM, on);
        WonderFx.ring(v, m, h.at, x, y, 0.9F * on, 0.03F, 0xFFFFFF, on);
        // arms that wind into it, and out in front of it
        for (int k = 0; k < 4; k++) {
            Vec3 was = null;
            for (int i = 0; i <= 14; i++) {
                double q = i / 14.0, a = k * Math.PI / 2 + q * 2.6 - time * 0.35, r = (0.8 + 0.75 * q) * on;
                Vec3 p = h.at.add(x.scale(Math.cos(a) * r)).add(y.scale(Math.sin(a) * r)).add(n.scale(0.25 * q * on));
                if (was != null) ShotFx.line(v, m, was, p, 0.07F * (1 - (float) q) + 0.01F, k % 2 == 0 ? VOID : RIM, on * (1 - (float) q), on * (1 - (float) q));
                was = p;
            }
            // rings that sink into the black
            float d = (k * 0.25F + time * 0.05F) % 1;
            WonderFx.ring(v, m, h.at.add(n.scale(0.02)), x, y, 0.78F * (1 - d) * on, 0.025F, VOID, 0.7F * d * on);
        }
    }

    // --- Reaper's Garden

    private static float grown(Plant o, float part) {
        float q = Math.min(1, (o.age + part) / WonderTricks.GROW), out = Mth.clamp((o.left - part) / 12, 0, 1), eat = Math.max(0, 1 - since(o.ate) / 8);
        return (q + 0.35F * Mth.sin(q * Mth.PI) * q) * out * Math.max(0.2F, o.shown) * (1 + 0.15F * Mth.sin(eat * Mth.PI));
    }

    private static void plant(PoseStack pose, MultiBufferSource buf, Minecraft mc, Plant o, float part, float time) {
        float s = grown(o, part), snap = since(o.snapped), out = snap < 8 ? Mth.sin(Mth.clamp(snap / 6, 0, 1) * Mth.PI) : 0;
        if (s <= 0.01F) return;
        int light = light(mc, o.at.add(0, 0.5, 0), 6);
        pose.pushPose();
        pose.translate(o.at.x, o.at.y, o.at.z);
        pose.mulPose(Axis.YP.rotation(o.yaw));
        pose.scale(s, s, s);
        both("reapers_garden/mound", pose, buf, light);
        for (int i = 0; i < 5; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(i * 72 + 20));
            pose.mulPose(Axis.XP.rotationDegrees(4 * Mth.sin(time * 0.1F + i)));
            both("reapers_garden/leaf", pose, buf, light);
            pose.popPose();
        }
        // the neck: it sways, and shoots forward to bite
        for (int i = 0; i < 4; i++) {
            pose.mulPose(Axis.XP.rotationDegrees((i == 0 ? 10 : -4) + 5 * Mth.sin(time * 0.12F + o.turn + i * 0.8F) - (i == 0 ? 52 : i == 1 ? 6 : -9) * out));
            pose.mulPose(Axis.ZP.rotationDegrees(4 * Mth.sin(time * 0.09F + i * 1.3F)));
            both("reapers_garden/stem", pose, buf, light);
            pose.translate(0, 4.2 / 16, 0);
        }
        pose.mulPose(Axis.XP.rotationDegrees(-8 + 38 * out));
        float open = snap < 3 ? 58 : snap < 9 ? 3 : 24 + 10 * Mth.sin(time * 0.15F + o.turn);
        for (int i = 0; i < 6; i++) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(i * 60));
            both("reapers_garden/petal", pose, buf, light);
            pose.popPose();
        }
        pose.pushPose();
        pose.mulPose(Axis.XP.rotationDegrees(open));
        both("reapers_garden/jaw", pose, buf, light);
        pose.popPose();
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.mulPose(Axis.XP.rotationDegrees(open));
        both("reapers_garden/jaw", pose, buf, light);
        pose.popPose();
        pose.popPose();
    }

    // --- Phantom

    /** The mask at the head of a shot. */
    private static void mask(PoseStack pose, MultiBufferSource buf, Mark k, float part, Vec3 eye) {
        Vec3 way = k.at.get(1).subtract(k.at.get(0));
        double far = way.length(), q = (k.age + part) * WonderTricks.FLOATS;
        if (q >= far || far < 0.1) return;
        way = way.scale(1 / far);
        Vec3 at = k.at.get(0).add(way.scale(q));
        float s = (float) Math.min(1.5, 0.35 + at.distanceTo(eye) * 0.06);
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        // it looks back at whoever sent it
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(-way.x, -way.z)));
        pose.mulPose(Axis.XP.rotation((float) Math.asin(Mth.clamp(way.y, -1, 1))));
        pose.mulPose(Axis.ZP.rotationDegrees(14 * Mth.sin((float) q * 0.4F)));
        pose.scale(s, s, s);
        WonderParts.part("phantom/mask", pose, buf, LightTexture.FULL_BRIGHT, true);
        pose.popPose();
    }

    /** The cloak behind it, and a ripple where it goes into a wall and comes out again. */
    private static void wake(VertexConsumer v, Matrix4f m, Minecraft mc, Mark k, float part, float time) {
        Vec3 from = k.at.get(0), way = k.at.get(1).subtract(from);
        double far = way.length(), q = Math.min(far, (k.age + part) * WonderTricks.FLOATS);
        if (far < 0.1) return;
        way = way.scale(1 / far);
        Vec3 x = WonderFx.across(way), y = x.cross(way);
        float l = k.left(part);
        for (int c = 0; c < 3; c++) {
            Vec3 was = null;
            for (int i = 0; i <= 10; i++) {
                double s = Math.max(0, q - i * 0.55);
                Vec3 p = from.add(way.scale(s)).add(x.scale(0.05 * i * Math.sin(time * 0.9 - i * 0.7 + c * 2))).add(y.scale(0.035 * i * Math.cos(time * 0.7 - i * 0.6 + c * 2)));
                float on = (1 - i / 10F) * Math.min(1, l * 2);
                if (was != null && s > 0) ShotFx.line(v, m, was, p, 0.05F, c == 0 ? ROSE : PALE, 0.7F * on, 0.6F * on);
                was = p;
            }
        }
        boolean in = false;
        for (double s = 0; s < q; s += 0.25) {
            Vec3 p = from.add(way.scale(s));
            BlockPos b = BlockPos.containing(p);
            boolean solid = !mc.level.getBlockState(b).getCollisionShape(mc.level, b).isEmpty();
            if (solid != in) {
                float age = (float) (q - s) / 14;
                if (age < 1) for (int i = 0; i < 2; i++) WonderFx.ring(v, m, solid ? p.subtract(way.scale(0.3)) : p.add(way.scale(0.05)), x, y, 0.2F + 0.9F * age * (1 - 0.35F * i), 0.05F, i == 0 ? PALE : ROSE, (1 - age) * Math.min(1, l * 3));
            }
            in = solid;
        }
    }

    /** A pale figure in the wall, with two dark eyes: enough to aim by. */
    private static void sight(VertexConsumer v, Matrix4f m, Minecraft mc, int id, float part, float time, Vec3 left, Vec3 up) {
        Entity of = mc.level.getEntity(id);
        if (of == null || !of.isAlive()) return;
        Vec3 at = of.getPosition(part);
        float w = of.getBbWidth() * 0.5F, h = of.getBbHeight(), a = 0.30F + 0.06F * Mth.sin(time * 0.2F + id);
        // a sheet, wider and ragged below
        Vec3 r = new Vec3(left.x, 0, left.z).normalize();
        Vec3 was = null;
        int n = 14;
        for (int i = 0; i <= n; i++) {
            double q = i / (double) n, s = Math.PI * q;
            Vec3 p = at.add(r.scale(-Math.cos(s) * w * 0.95)).add(0, h * (0.62 + 0.38 * Math.sin(s)), 0);
            Vec3 low = at.add(r.scale(-Math.cos(s) * w * 1.25)).add(0, 0.12 * h * (i % 2) + 0.05 * Math.sin(time * 0.3 + i), 0);
            if (was != null) ShotFx.line(v, m, was, p, 0.035F, PALE, 0.8F, 0.8F);
            if (i < n) {
                double s2 = Math.PI * (i + 1) / n;
                Vec3 p2 = at.add(r.scale(-Math.cos(s2) * w * 0.95)).add(0, h * (0.62 + 0.38 * Math.sin(s2)), 0);
                Vec3 low2 = at.add(r.scale(-Math.cos(s2) * w * 1.25)).add(0, 0.12 * h * ((i + 1) % 2) + 0.05 * Math.sin(time * 0.3 + i + 1), 0);
                ShotFx.vert(v, m, p, PALE, a);
                ShotFx.vert(v, m, p2, PALE, a);
                ShotFx.vert(v, m, low2, PALE, 0.03F);
                ShotFx.vert(v, m, low, PALE, 0.03F);
            }
            was = p;
        }
        for (int s = -1; s <= 1; s += 2) {
            Vec3 e = at.add(r.scale(s * w * 0.4)).add(0, h * 0.84, 0);
            ShotFx.line(v, m, e.add(0, h * 0.04, 0), e.add(0, -h * 0.04, 0), 0.06F, ROSE, 1, 1);
        }
    }
}
