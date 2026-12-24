package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Client: what WonderShots does with bullets, drawn (0.102.0). It flies and steers them by the same rules as the server. */
final class ShotFx {
    private ShotFx() {}

    private static final class Dart {
        int target;
        Vec3 going, side;
        final List<Vec3> path = new ArrayList<>();
        double gone;            // how far it had flown at the start of the path still kept
        int age, dying = -1;
    }

    private static final class Shard {
        Vec3 at, was;
        int age;
        boolean coming;
        int back;
        Shard(Vec3 at) { this.at = was = at; }
    }

    static final class Star {
        final int id, owner;
        final Vec3 at;
        final int before;
        int left, age;
        Star(Net.Star m) { id = m.id(); owner = m.owner(); at = new Vec3(m.at()); before = m.before(); left = m.ticks(); }
    }

    private static final Map<Integer, Dart> darts = new HashMap<>();
    private static final Map<Integer, List<Shard>> shards = new HashMap<>();
    private static final Map<Integer, Star> stars = new HashMap<>();
    /** Monsters in the window now, and when each was last shot at. */
    private static final List<LivingEntity> seen = new ArrayList<>();
    private static final Map<Integer, Long> marked = new HashMap<>();
    /** Whose eye the ribbons turn to: set before drawing. */
    static void eye(Vec3 at) {
        eye = at;
    }

    private static final Matrix4f view = new Matrix4f();
    private static Vec3 eye = Vec3.ZERO;
    private static int quiet;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            Minecraft mc = Minecraft.getInstance();
            if (e.phase == TickEvent.Phase.END && !mc.isPaused()) tick(mc);
        });
        MinecraftForge.EVENT_BUS.addListener(ShotFx::render);
        MinecraftForge.EVENT_BUS.addListener(ShotFx::hud);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> clear());
    }

    private static void clear() {
        darts.clear();
        shards.clear();
        stars.clear();
        seen.clear();
        marked.clear();
    }

    // ------------------------------------------------------------------ news from the server

    static void dart(Net.Dart m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Dart d = darts.get(m.id());
        if (m.target() >= 0) marked.put(m.target(), mc.level.getGameTime());
        if (d != null) {
            d.target = m.target();
            return;
        }
        if (darts.size() > 80) return;
        d = new Dart();
        d.target = m.target();
        d.going = new Vec3(m.going());
        Vec3 side = d.going.cross(new Vec3(0, 1, 0));
        d.side = side.lengthSqr() < 1.0E-6 ? Vec3.ZERO : side.normalize().scale(0.26).add(0, -0.24, 0);      // from the muzzle, not from between the eyes
        d.path.add(new Vec3(m.at()));
        darts.put(m.id(), d);
    }

    static void shards(Net.Shards m) {
        List<Shard> l = shards.computeIfAbsent(m.owner(), k -> new ArrayList<>());
        for (Vector3f v : m.at()) l.add(new Shard(new Vec3(v)));
        while (l.size() > 90) l.remove(0);
        for (Shard s : l) if (!s.coming) s.age = Math.min(s.age, 40);
    }

    static void recall(Net.Recall m) {
        List<Shard> l = shards.get(m.owner());
        if (l == null) return;
        if (!m.home()) l.clear();
        for (Shard s : l) s.coming = true;
    }

    static void star(Net.Star m) {
        if (m.ticks() <= 0) {
            stars.remove(m.id());
            return;
        }
        Star old = stars.get(m.id());
        if (old != null) old.left = m.ticks();
        else stars.put(m.id(), new Star(m));
    }

    /** How many of this player's pellets are out; and their stars. For what the guns show (WonderParts). */
    static int out(int owner) {
        List<Shard> l = shards.get(owner);
        return l == null ? 0 : l.size();
    }

    static Collection<Star> stars() {
        return stars.values();
    }

    static Star star(int id) {
        return stars.get(id);
    }

    // ------------------------------------------------------------------ each tick

    private static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            clear();
            return;
        }
        darts.values().removeIf(d -> fly(mc, d));
        for (Iterator<Map.Entry<Integer, List<Shard>>> it = shards.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, List<Shard>> e = it.next();
            Entity owner = mc.level.getEntity(e.getKey());
            e.getValue().removeIf(s -> move(s, owner));
            if (e.getValue().isEmpty()) it.remove();
        }
        stars.values().removeIf(s -> {
            s.age++;
            return --s.left <= 0;
        });
        look(mc);
    }

    private static boolean fly(Minecraft mc, Dart d) {
        d.age++;
        if (d.dying >= 0) return ++d.dying > 5;
        Vec3 at = d.path.get(d.path.size() - 1);
        Entity t = d.target < 0 ? null : mc.level.getEntity(d.target);
        double speed = d.going.length();
        if (t != null) {
            Vec3 to = t.getBoundingBox().getCenter();
            d.going = WonderShots.turned(at, d.going, to, speed);
            if (at.distanceTo(to) < speed + t.getBbWidth() / 2) {
                d.path.add(to);
                d.dying = 0;
                return false;
            }
        }
        Vec3 next = at.add(d.going);
        HitResult wall = mc.level.clip(new ClipContext(at, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
        if (wall.getType() != HitResult.Type.MISS) {
            next = wall.getLocation();
            d.dying = 0;
        }
        d.path.add(next);
        while (d.path.size() > 5) {
            d.gone += d.path.get(0).distanceTo(d.path.get(1));
            d.path.remove(0);
        }
        if (d.age > 40 && d.dying < 0) d.dying = 0;
        return false;
    }

    private static boolean move(Shard s, Entity owner) {
        s.age++;
        s.was = s.at;
        if (!s.coming) return s.age > 640;
        if (owner == null) return true;
        Vec3 home = owner.position().add(0, owner.getBbHeight() * 0.62, 0), to = home.subtract(s.at);
        double step = WonderShots.pull(s.back++), d = to.length();
        if (d <= step + 0.3) return true;
        s.at = s.at.add(to.scale(step / d));
        return false;
    }

    /** Which monsters are in the window: only for the one holding a Double Helix. */
    private static void look(Minecraft mc) {
        boolean had = !seen.isEmpty();
        seen.clear();
        if (!holding(mc)) return;
        NbConfig.WonderDef w = Wonders.of(mc.player.getMainHandItem());
        double range = w == null ? 32 : w.radius;
        Vec3 from = mc.player.getEyePosition(), dir = mc.player.getLookAngle();
        Vec3 up = Vec3.directionFromRotation(mc.player.getXRot() - 90, mc.player.getYRot()), right = dir.cross(up);
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity m) || !(e instanceof Enemy) || !m.isAlive()) continue;
            Vec3 to = m.getBoundingBox().getCenter().subtract(from);
            double ahead = to.dot(dir);
            if (ahead < 0.3 || to.length() > range) continue;
            if (Math.abs(to.dot(right)) - m.getBbWidth() / 2 > ahead * WonderShots.WINDOW_W || Math.abs(to.dot(up)) - m.getBbHeight() / 2 > ahead * WonderShots.WINDOW_H) continue;
            if (mc.player.hasLineOfSight(m)) seen.add(m);
        }
        if (quiet > 0) quiet--;
        if (!seen.isEmpty() && !had && quiet == 0) {
            quiet = 30;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(Sfx.event("wonder_lock"), 1, 0.35F));
        }
        if (marked.size() > 200) marked.clear();
    }

    private static boolean holding(Minecraft mc) {
        var held = mc.player.getMainHandItem();
        return held.hasTag() && "nightblock:double_helix".equals(held.getTag().getString("GunId"));
    }

    // ------------------------------------------------------------------ in the world

    private static final int GREEN = 0x7CFF4A, PINK = 0xFF3FC8, ORANGE = 0xFF8A20, CYAN = 0x35E4FF, STAR = 0xCFE0FF, NIGHT = 0x5A7CFF;

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        eye = e.getCamera().getPosition();
        view.set(e.getProjectionMatrix()).mul(e.getPoseStack().last().pose());
        if (darts.isEmpty() && shards.isEmpty() && stars.isEmpty()) return;
        float part = e.getPartialTick(), time = mc.level.getGameTime() % 24000 + part;
        PoseStack pose = e.getPoseStack();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(-eye.x, -eye.y, -eye.z);
        Matrix4f m = pose.last().pose();
        Vec3 up = new Vec3(e.getCamera().getUpVector()), left = new Vec3(e.getCamera().getLeftVector());

        VertexConsumer v = buf.getBuffer(RenderType.lightning());
        for (Dart d : darts.values()) helix(v, m, d, part);
        for (List<Shard> l : shards.values()) for (Shard s : l) {
            if (!s.coming) continue;
            Vec3 at = s.was.lerp(s.at, part), back = s.at.subtract(s.was);
            if (back.lengthSqr() > 1.0E-6) line(v, m, at.subtract(back.normalize().scale(Math.min(3, back.length() * 1.6))), at, 0.055F, CYAN, 0, 0.75F);
        }
        for (Star s : stars.values()) {
            Star o = stars.get(s.before);
            if (o == null) continue;
            float in = Math.min(1, (s.age + part) / 5), fade = Math.min(1, Math.min(s.left, o.left) / 30F);
            Vec3 end = o.at.lerp(s.at, in);
            float beat = 0.8F + 0.2F * Mth.sin(time * 0.5F + s.id);
            line(v, m, o.at, end, 0.10F, NIGHT, 0.34F * fade * beat, 0.34F * fade * beat);
            line(v, m, o.at, end, 0.022F, 0xFFFFFF, 0.85F * fade, 0.85F * fade);
            // a spark that runs along it
            float run = (time * 0.05F + s.id * 0.37F) % 1;
            if (in >= 1) line(v, m, o.at.lerp(s.at, Math.max(0, run - 0.09F)), o.at.lerp(s.at, run), 0.06F, STAR, 0, 0.9F * fade);
        }
        buf.endBatch(RenderType.lightning());

        VertexConsumer g = buf.getBuffer(WonderParts.GLOW);
        for (Dart d : darts.values()) if (d.dying >= 0) {
            Vec3 at = d.path.get(d.path.size() - 1);
            float k = 1 - (d.dying + part) / 6;
            spot(g, m, at, left, up, 0.5F * (1.3F - k), 0, GREEN, 0.6F * k);
            spot(g, m, at, left, up, 0.3F * (1.6F - k), 0, PINK, 0.7F * k);
        }
        for (List<Shard> l : shards.values()) for (Shard s : l) {
            Vec3 at = s.was.lerp(s.at, part);
            float age = s.age + part, cool = s.coming ? 1 : Mth.clamp(age / 14, 0, 1);      // hot when it lands, then it takes the magnet's colour
            int color = mix(ORANGE, CYAN, cool);
            float beat = 0.8F + 0.2F * Mth.sin(time * 0.35F + (float) at.x * 3);
            spot(g, m, at, left, up, s.coming ? 0.24F : 0.23F * beat + 0.12F * (1 - cool), 0, color, 0.95F);
            spot(g, m, at, left, up, 0.06F, 0, 0xFFFFFF, 0.9F);
        }
        for (Star s : stars.values()) {
            float fade = Math.min(1, s.left / 30F), born = (float) Math.exp(-(s.age + part) / 4);
            float beat = 0.85F + 0.15F * Mth.sin(time * 0.3F + s.id * 1.7F);
            spot(g, m, s.at, left, up, 0.42F * beat + 0.8F * born, 0, NIGHT, 0.75F * fade);
            // four thin rays
            for (int i = 0; i < 2; i++) ray(g, m, s.at, left, up, 0.55F * beat + 0.9F * born, 0.055F, time * 0.012F + i * Mth.HALF_PI, STAR, fade);
            spot(g, m, s.at, left, up, 0.13F, 0, 0xFFFFFF, fade);
        }
        buf.endBatch(WonderParts.GLOW);
        pose.popPose();
    }

    /** Two strands wound round the way it flew. */
    private static void helix(VertexConsumer v, Matrix4f m, Dart d, float part) {
        int n = d.path.size();
        if (n < 2) return;
        double head = 0;
        for (int i = 0; i < n - 2; i++) head += d.path.get(i).distanceTo(d.path.get(i + 1));
        double last = d.path.get(n - 2).distanceTo(d.path.get(n - 1));
        head += d.dying >= 0 ? last : last * part;
        double tail = Math.max(0, head - 6);
        float fade = d.dying >= 0 ? Math.max(0, 1 - (d.dying + part) / 6) : 1;
        double step = 0.2;
        Vec3[] was = new Vec3[2];
        for (double s = tail; s < head; s += step) {
            // the place this far along
            double left = s;
            int i = 0;
            while (i < n - 2 && left > d.path.get(i).distanceTo(d.path.get(i + 1))) left -= d.path.get(i).distanceTo(d.path.get(++i));
            Vec3 a = d.path.get(i), b = d.path.get(i + 1), dir = b.subtract(a);
            double len = dir.length();
            if (len < 1.0E-4) continue;
            dir = dir.scale(1 / len);
            double far = d.gone + s, near = Math.min(1, far / 5);
            Vec3 mid = a.add(dir.scale(Math.min(left, len))).add(d.side.scale(1 - near));
            Vec3 x = dir.cross(new Vec3(0, 1, 0));
            if (x.lengthSqr() < 1.0E-4) x = new Vec3(1, 0, 0);
            x = x.normalize();
            Vec3 y = x.cross(dir);
            double wide = 0.05 + 0.2 * near, turn = far * 1.9;
            float bright = (float) ((s - tail) / (head - tail)) * fade;
            for (int k = 0; k < 2; k++) {
                double w = turn + k * Math.PI;
                Vec3 p = mid.add(x.scale(Math.cos(w) * wide)).add(y.scale(Math.sin(w) * wide));
                if (was[k] != null) {
                    line(v, m, was[k], p, 0.055F, k == 0 ? 0x3FD010 : 0xE01098, 0.6F * bright, 0.6F * bright);
                    line(v, m, was[k], p, 0.02F, k == 0 ? 0xA8FF70 : 0xFF70D0, 0.8F * bright, 0.8F * bright);
                }
                was[k] = p;
            }
        }
    }

    private static int mix(int a, int b, float k) {
        int out = 0;
        for (int sh = 16; sh >= 0; sh -= 8) out |= Math.round(Mth.lerp(k, a >> sh & 255, b >> sh & 255)) << sh;
        return out;
    }

    /** A ribbon turned to the eye, never thick on the screen however near; its strength at either end. */
    static void line(VertexConsumer v, Matrix4f m, Vec3 a, Vec3 b, float w, int color, float from, float to) {
        Vec3 along = b.subtract(a);
        if (along.lengthSqr() < 1.0E-8) return;
        Vec3 sa = along.cross(a.subtract(eye)).normalize().scale(Math.min(w, 0.012 * a.distanceTo(eye)));
        Vec3 sb = along.cross(b.subtract(eye)).normalize().scale(Math.min(w, 0.012 * b.distanceTo(eye)));
        vert(v, m, a.add(sa), color, from);
        vert(v, m, a.subtract(sa), color, from);
        vert(v, m, b.subtract(sb), color, to);
        vert(v, m, b.add(sb), color, to);
    }

    static void vert(VertexConsumer v, Matrix4f m, Vec3 p, int color, float a) {
        v.vertex(m, (float) p.x, (float) p.y, (float) p.z).color((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, Mth.clamp(a, 0, 1)).endVertex();
    }

    static void spot(VertexConsumer v, Matrix4f m, Vec3 at, Vec3 left, Vec3 up, float r, float turn, int color, float strength) {
        quad(v, m, at, left.scale(r), up.scale(r), color, strength);
    }

    private static void ray(VertexConsumer v, Matrix4f m, Vec3 at, Vec3 left, Vec3 up, float length, float wide, float turn, int color, float strength) {
        double c = Math.cos(turn), s = Math.sin(turn);
        quad(v, m, at, left.scale(c).add(up.scale(s)).scale(length), left.scale(-s).add(up.scale(c)).scale(wide), color, strength);
    }

    static void quad(VertexConsumer v, Matrix4f m, Vec3 at, Vec3 x, Vec3 y, int color, float strength) {
        strength = Mth.clamp(strength, 0, 1);
        float r = (color >> 16 & 255) / 255F * strength, g = (color >> 8 & 255) / 255F * strength, b = (color & 255) / 255F * strength;
        for (int i = 0; i < 4; i++) {
            int u = i == 1 || i == 2 ? 1 : 0, w = i >= 2 ? 1 : 0;
            Vec3 p = at.add(x.scale(1 - u * 2)).add(y.scale(w * 2 - 1));
            v.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(r, g, b, 1).uv(u, 1 - w).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
        }
    }

    // ------------------------------------------------------------------ on the screen: the smart window

    private static void hud(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || mc.screen != null || !mc.options.getCameraType().isFirstPerson() || !holding(mc)) return;
        GuiGraphics g = e.getGuiGraphics();
        int W = g.guiWidth(), H = g.guiHeight();
        // the matrix has the zoom of the moment in it: how far from the middle a slope of one lands
        Vec3 dir = mc.player.getViewVector(e.getPartialTick()), up = Vec3.directionFromRotation(mc.player.getViewXRot(e.getPartialTick()) - 90, mc.player.getViewYRot(e.getPartialTick()));
        float[] c = screen(eye.add(dir), W, H), t = screen(eye.add(dir).add(up.scale(WonderShots.WINDOW_H)), W, H), r = screen(eye.add(dir).add(dir.cross(up).scale(WonderShots.WINDOW_W)), W, H);
        if (c == null || t == null || r == null) return;
        int hw = Math.min(W / 2 - 2, Math.round(Math.abs(r[0] - W / 2F))), hh = Math.min(H / 2 - 2, Math.round(Math.abs(t[1] - H / 2F)));
        boolean any = !seen.isEmpty();
        corners(g, W / 2 - hw, H / 2 - hh, W / 2 + hw, H / 2 + hh, Math.max(6, hh / 5), any ? 0xB07CFF4A : 0x607CFF4A);
        long now = mc.level.getGameTime();
        for (LivingEntity m : seen) {
            Vec3 at = m.getPosition(e.getPartialTick());
            double half = m.getBbWidth() / 2 + 0.1;
            Vec3 side = dir.cross(up).scale(half);
            float x0 = 1e9F, x1 = -1e9F, y0 = 1e9F, y1 = -1e9F;
            for (int i = 0; i < 4; i++) {
                float[] p = screen(at.add(0, i < 2 ? -0.05 : m.getBbHeight() + 0.15, 0).add(i % 2 == 0 ? side : side.scale(-1)), W, H);
                if (p == null) continue;
                x0 = Math.min(x0, p[0]);
                x1 = Math.max(x1, p[0]);
                y0 = Math.min(y0, p[1]);
                y1 = Math.max(y1, p[1]);
            }
            if (x1 < x0) continue;
            long since = now - marked.getOrDefault(m.getId(), -100L);
            int color = since < 5 ? 0xFFFF3FC8 : 0xD07CFF4A, grow = since < 5 ? 2 : 0;
            corners(g, Math.round(x0) - grow, Math.round(y0) - grow, Math.round(x1) + grow, Math.round(y1) + grow, Math.max(2, Math.round((x1 - x0) / 4)), color);
        }
    }

    private static float[] screen(Vec3 at, int w, int h) {
        Vector4f p = view.transform(new Vector4f((float) (at.x - eye.x), (float) (at.y - eye.y), (float) (at.z - eye.z), 1));
        return p.w <= 0.05F ? null : new float[] {(p.x / p.w * 0.5F + 0.5F) * w, (0.5F - p.y / p.w * 0.5F) * h};
    }

    private static void corners(GuiGraphics g, int x0, int y0, int x1, int y1, int n, int color) {
        for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) {
            int x = i == 0 ? x0 : x1, y = j == 0 ? y0 : y1;
            g.fill(i == 0 ? x : x - n, y, i == 0 ? x + n : x + 1, y + 1, color);
            g.fill(x, j == 0 ? y + 1 : y - n, x + 1, j == 0 ? y + n : y, color);
        }
    }
}
