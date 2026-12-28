package dev.nightblock;

import dev.nightblock.NbConfig.WonderDef;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Eclipse weapons, the fourth set (0.120.0); WonderFeatsFx draws what they do:
 *   switch     Switchboard (M4A1): crouch and fire puts up a call box; your shots come out of the boxes instead of the gun
 *   overclock  Overclock (Vector .45): the longer it fires the hotter it runs, until it is one stream that goes through everything
 *   crawl      Centipede (P90): the bullets hang together in one long body that goes wherever you aim
 *   rain       Rainmaker (AA-12): each shot calls a cloud over the place aimed at, and it rains bombs
 *   midas      Midas Touch (Golden Deagle): a kill turns to gold; shoot the statue and it bursts into shards
 *   beat       Metronome (AUG): shots and reloads on the beat make it stronger and stronger
 */
final class WonderFeats {
    private WonderFeats() {}

    private static final class Caller {
        long last = -1000;
        boolean placing;
        final List<Post> posts = new ArrayList<>();
    }

    private static final class Post {
        final int id;
        final ServerLevel level;
        final Vec3 at;
        long until;
        Post(int id, ServerLevel level, Vec3 at, long until) { this.id = id; this.level = level; this.at = at; this.until = until; }
    }

    private static final class Core {
        double heat, owed;
        long last = -1000;
        int stage;
        boolean told;
    }

    private static final class Crawler {
        final ServerLevel level;
        final WonderDef w;
        final List<Vec3> trail = new ArrayList<>();      // the head first
        final Map<Integer, Long> bitten = new HashMap<>();
        Vec3 dir;
        int size = 2, age;
        long last;
        Crawler(ServerLevel level, WonderDef w, Vec3 at, Vec3 dir) { this.level = level; this.w = w; this.dir = dir; trail.add(at); }
    }

    private static final class Statue {
        final int id;
        final UUID by;
        final ServerLevel level;
        final AABB box;
        final WonderDef w;
        final long born;
        Statue(int id, UUID by, ServerLevel level, AABB box, WonderDef w) {
            this.id = id; this.by = by; this.level = level; this.box = box; this.w = w; born = level.getGameTime();
        }
    }

    private static final class Beat {
        int combo;
        long last = -1000, counted = -1;
        boolean on;
    }

    private static final Map<UUID, Caller> callers = new HashMap<>();
    private static final Map<UUID, Core> cores = new HashMap<>();
    private static final Map<UUID, Crawler> crawlers = new HashMap<>();
    private static final List<Statue> statues = new ArrayList<>();
    private static final Map<UUID, Beat> beats = new HashMap<>();
    private static int next;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) tick(e.getServer());
        });
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            for (Map<?, ?> m : List.of(callers, cores, crawlers, beats)) m.clear();
            statues.clear();
        });
        if (!ModList.get().isLoaded("tacz")) return;
        try {
            listen();
        } catch (ReflectiveOperationException | LinkageError e) {
            Nightblock.LOG.warn("Nightblock: this TaCZ does not tell when a gun is reloaded; the Metronome only counts shots, the Debt Collector and the Sentry Box only shoot", e);
        }
    }

    @SuppressWarnings("unchecked")
    private static void listen() throws ReflectiveOperationException {
        Class<Event> c = (Class<Event>) Class.forName("com.tacz.guns.api.event.common.GunReloadEvent");
        Method who = c.getMethod("getEntity"), gun = c.getMethod("getGunItemStack"), side = c.getMethod("getLogicalSide");
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, c, e -> {
            try {
                if (side.invoke(e) != LogicalSide.SERVER || !(who.invoke(e) instanceof ServerPlayer p)) return;
                ItemStack st = (ItemStack) gun.invoke(e);
                WonderDef w = Wonders.of(st);
                if (w == null || w.effect == null) return;
                if (w.effect.equals("beat")) reloaded(p, w);
                else WonderActs.reloaded(p, st, w);
            } catch (ReflectiveOperationException ignored) { }
        });
    }

    // ------------------------------------------------------------------ what the guns report

    static void fired(ServerPlayer p, ItemStack gun, WonderDef w) {
        long now = p.level().getGameTime();
        switch (w.effect) {
            case "switch" -> {
                Caller c = callers.computeIfAbsent(p.getUUID(), k -> new Caller());
                // the first shot of a burst: crouched on the trigger it still shoots
                c.placing = p.isShiftKeyDown() && now - c.last > 8 && plug(p, w, c);
                c.last = now;
            }
            case "overclock" -> heat(p, gun, w, now);
            case "crawl" -> grow(p, w, now);
            case "rain" -> lob(p, w);
            case "beat" -> strum(p, w, now);
            default -> WonderTricks.fired(p, w);
        }
    }

    /** A bullet is about to be in the world. True: it is not to be, the weapon does something else with it. */
    static boolean takes(ServerLevel level, ServerPlayer p, WonderDef w, Projectile b) {
        return switch (w.effect) {
            case "switch" -> connect(level, p, w, b);
            case "crawl" -> true;
            default -> WonderTricks.takes(level, p, w, b);
        };
    }

    static void struck(ServerPlayer p, WonderDef w, Mob m) {
        if (w.effect.equals("beat")) note(p, w, m);
        else WonderTricks.struck(p, w, m);
    }

    static void kill(ServerPlayer p, Mob m, WonderDef w) {
        if (w.effect.equals("midas")) gild(p, m, w);
        else WonderTricks.kill(p, m, w);
    }

    /** Where someone looks: the first monster on the way, or the wall, or as far as that. */
    private static Vec3 aim(ServerLevel level, ServerPlayer p, double range, double wide) {
        Vec3 eye = p.getEyePosition(), end = WonderMore.wall(level, eye, eye.add(p.getLookAngle().scale(range)), p);
        List<Mob> l = WonderMore.along(level, eye, end, wide);
        return l.isEmpty() ? end : l.get(0).getBoundingBox().getCenter();
    }

    private static void strike(ServerLevel level, UUID by, Mob m, double damage) {
        ServerPlayer p = level.getServer().getPlayerList().getPlayer(by);
        if (p != null && m.isAlive() && m.level() == level) Wonders.strike(level, p, m, (float) damage);
    }

    // ------------------------------------------------------------------ Switchboard

    /** A call box where they look. False: nothing there to stand it on. */
    private static boolean plug(ServerPlayer p, WonderDef w, Caller c) {
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(w.radius)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (hit.getType() == HitResult.Type.MISS) return false;
        Vec3 at = hit.getLocation();
        if (hit.getDirection() != Direction.UP) {
            // against a wall: it stands at the foot of it
            at = at.add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(0.4));
            BlockHitResult floor = level.clip(new ClipContext(at, at.add(0, -6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (floor.getType() == HitResult.Type.MISS) return false;
            at = floor.getLocation();
        }
        Vec3 here = at;
        c.posts.removeIf(o -> o.at.distanceToSqr(here) < 2 && hangUp(o));
        while (c.posts.size() >= Math.max(1, w.jumps)) hangUp(c.posts.remove(0));
        Post post = new Post(++next, level, at, level.getGameTime() + (long) (w.seconds * 20));
        c.posts.add(post);
        Net.fx(level, WonderFeatsFx.POST, post.id, p.getId(), (int) (w.seconds * 20), 0, at, eye);
        Sfx.at(level, at.x, at.y + 1, at.z, "wonder_plug", 0.9F, 0.9F + 0.1F * c.posts.size());
        return true;
    }

    private static boolean hangUp(Post o) {
        Net.fx(o.level, WonderFeatsFx.POST, o.id, 0, 0, 0, o.at, o.at);
        return true;
    }

    /** The mouth of a call box, and where a shot leaves it for a place. */
    static Vec3 mouth(Vec3 foot, Vec3 to) {
        Vec3 top = foot.add(0, 1.28, 0);
        return top.add(to.subtract(top).normalize().scale(0.45));
    }

    /** The shot is put through: out of every box that sees what is aimed at. */
    private static boolean connect(ServerLevel level, ServerPlayer p, WonderDef w, Projectile b) {
        Caller c = callers.get(p.getUUID());
        if (c == null) return false;
        if (c.placing) {
            c.placing = false;
            return true;
        }
        Vec3 to = aim(level, p, 64, 0.25);
        boolean first = true;
        for (Post o : c.posts) {
            if (o.level != level) continue;
            Vec3 from = mouth(o.at, to);
            if (WonderMore.wall(level, from, to, p).distanceToSqr(to) > 0.5) continue;
            Vec3 dir = to.subtract(from).normalize(), end = to;
            if (first) {
                b.setDeltaMovement(dir.scale(b.getDeltaMovement().length()));
                b.setPos(from.x, from.y, from.z);
                b.setYRot((float) Math.toDegrees(Math.atan2(dir.x, dir.z)));
                b.setXRot((float) Math.toDegrees(Math.atan2(dir.y, dir.horizontalDistance())));
                b.yRotO = b.getYRot();
                b.xRotO = b.getXRot();
            } else {
                List<Mob> l = WonderMore.along(level, from, to.add(dir), 0.2);
                if (!l.isEmpty()) {
                    end = l.get(0).getBoundingBox().getCenter();
                    Wonders.strike(level, p, l.get(0), (float) w.damage);
                }
            }
            Net.fx(level, WonderFeatsFx.CALL, o.id, p.getId(), 5, first ? 1 : 0, from, end);
            if (first || level.random.nextInt(3) == 0) Sfx.at(level, from.x, from.y, from.z, "wonder_call", 0.55F, 0.95F + level.random.nextFloat() * 0.12F);
            first = false;
        }
        return false;
    }

    // ------------------------------------------------------------------ Overclock

    private static void heat(ServerPlayer p, ItemStack gun, WonderDef w, long now) {
        Core c = cores.computeIfAbsent(p.getUUID(), k -> new Core());
        c.last = now;
        c.heat = Math.min(1, c.heat + 0.05);
        // hot, it makes half of what it fires
        if (c.heat > 0.5 && p.getRandom().nextBoolean()) {
            CompoundTag t = gun.getOrCreateTag();
            t.putInt("GunCurrentAmmoCount", t.getInt("GunCurrentAmmoCount") + 1);
        }
    }

    /** True when it is cold. */
    private static boolean run(ServerPlayer p, Core c) {
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        WonderDef w = Wonders.of(p.getMainHandItem());
        boolean held = w != null && "overclock".equals(w.effect) && p.isAlive(), firing = held && now - c.last <= 3;
        if (!firing) c.heat -= held ? 0.045 : 1;
        int stage = c.heat >= 0.97 ? 3 : c.heat >= 0.65 ? 2 : c.heat >= 0.3 ? 1 : 0;
        if (firing && stage > c.stage) {
            Sfx.at(level, p.getX(), p.getEyeY(), p.getZ(), "wonder_spool", 0.6F + 0.15F * stage, 0.7F + 0.2F * stage);
        } else if (!firing && c.told && c.stage >= 2) {
            Sfx.at(level, p.getX(), p.getEyeY(), p.getZ(), "wonder_vent", 0.8F, 1);
        }
        if (firing || c.heat < 0.6) c.stage = stage;
        if (firing && c.heat > 0.3) {
            double k = (c.heat - 0.3) / 0.7;
            c.owed += k;
            if (c.owed >= 1) {
                c.owed--;
                Vec3 eye = p.getEyePosition(), end = WonderMore.wall(level, eye, eye.add(p.getLookAngle().scale(w.radius)), p);
                int left = 1 + (int) Math.round(w.jumps * k);
                for (Mob m : WonderMore.along(level, eye, end, 0.15 + 0.25 * k)) {
                    Wonders.strike(level, p, m, (float) w.damage);
                    if (--left <= 0) break;
                }
            }
            if (now % 8 == 0) Sfx.at(level, p.getX(), p.getEyeY(), p.getZ(), "wonder_stream", (float) (0.25 + 0.35 * k), (float) (0.75 + 0.5 * k));
        }
        if (now % 2 == 0 || firing != c.told) Net.fx(level, WonderFeatsFx.HEAT, p.getId(), (int) Math.round(Math.max(0, c.heat) * 100), firing ? 1 : 0, (float) (w == null ? 0 : w.radius), p.position());
        c.told = firing;
        return c.heat <= 0;
    }

    // ------------------------------------------------------------------ Centipede

    static final double GAP = 0.5;

    private static void grow(ServerPlayer p, WonderDef w, long now) {
        ServerLevel level = p.serverLevel();
        Crawler c = crawlers.get(p.getUUID());
        if (c == null || c.level != level) {
            Vec3 look = p.getLookAngle();
            crawlers.put(p.getUUID(), c = new Crawler(level, w, p.getEyePosition().add(look.scale(1.3)).add(0, -0.25, 0), look));
        }
        c.size = Math.min(Math.max(3, w.jumps), c.size + 1);
        c.last = now;
    }

    /** True when it has come apart. */
    private static boolean crawl(ServerPlayer p, Crawler c) {
        long now = c.level.getGameTime(), idle = now - c.last;
        if (p.level() != c.level || !p.isAlive() || p.isSpectator() || c.size <= 0) {
            Net.fx(c.level, WonderFeatsFx.CRAWL, p.getId(), 0, 0, 0, c.trail.get(0));
            return true;
        }
        if (idle > c.w.seconds * 20 && now % 2 == 0) c.size--;
        Vec3 head = c.trail.get(0), goal = aim(c.level, p, c.w.radius, 0.6);
        // it swings from side to side as it goes
        Vec3 want = goal.subtract(head), side = want.cross(new Vec3(0, 1, 0));
        double far = want.length();
        want = far < 0.01 ? c.dir : want.scale(1 / far);
        if (side.lengthSqr() > 1.0E-4) want = want.add(side.normalize().scale(0.55 * Math.sin(c.age * 0.55) * Math.min(1, far / 4)));
        c.dir = c.dir.scale(0.6).add(want.scale(0.4));
        c.dir = c.dir.lengthSqr() < 1.0E-4 ? want : c.dir.normalize();
        Vec3 to = head.add(c.dir.scale(far > 8 ? 1.25 : 0.85));
        BlockHitResult wall = c.level.clip(new ClipContext(head, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (wall.getType() != HitResult.Type.MISS) {
            // along the wall, not into it
            Vec3 n = Vec3.atLowerCornerOf(wall.getDirection().getNormal());
            to = wall.getLocation().add(n.scale(0.3));
            c.dir = c.dir.subtract(n.scale(1.4 * c.dir.dot(n))).normalize();
        }
        c.trail.add(0, to);
        c.age++;
        while (c.trail.size() > 40) c.trail.remove(c.trail.size() - 1);
        Net.fx(c.level, WonderFeatsFx.CRAWL, p.getId(), c.size, 0, 0, to);
        if (c.age % 9 == 1) Sfx.at(c.level, to.x, to.y, to.z, "wonder_skitter", 0.4F, 0.9F + c.level.random.nextFloat() * 0.2F);
        double length = c.size * GAP;
        c.bitten.values().removeIf(t -> now - t >= 5);
        boolean loud = false;
        for (Mob m : Game.waveMobs(c.level)) {
            if (!m.isAlive() || c.bitten.containsKey(m.getId())) continue;
            AABB box = m.getBoundingBox().inflate(0.35);
            double gone = 0;
            for (int i = 0; i + 1 < c.trail.size() && gone < length; i++) {
                Vec3 a = c.trail.get(i), b = c.trail.get(i + 1);
                gone += a.distanceTo(b);
                if (!box.contains(a) && box.clip(a, b).isEmpty()) continue;
                c.bitten.put(m.getId(), now);
                if (!WonderMore.boss(m)) m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 1, false, false));
                // the jaws bite harder than the legs scratch, and a long one harder than a short one
                double k = (i < 2 ? 1.5 : 1) * (0.6 + 0.4 * c.size / Math.max(3, c.w.jumps));
                if (!loud) Sfx.at(c.level, a.x, a.y, a.z, "wonder_bite", 0.4F, 0.9F + c.level.random.nextFloat() * 0.3F);
                loud = true;
                Wonders.strike(c.level, p, m, (float) (c.w.damage * k));
                break;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ Rainmaker

    static final int CLOUD = 16, FALL = 6;

    private static void lob(ServerPlayer p, WonderDef w) {
        ServerLevel level = p.serverLevel();
        UUID by = p.getUUID();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle(), end = WonderMore.wall(level, eye, eye.add(look.scale(34)), p);
        List<Mob> l = WonderMore.along(level, eye, end, 0.4);
        Vec3 at = l.isEmpty() ? end.subtract(look.scale(0.2)) : l.get(0).position().add(0, 0.2, 0), floor = WonderMore.wall(level, at, at.add(0, -10, 0), p);
        Vec3 goal = floor.y > at.y - 9.9 ? floor : at;
        Vec3 top = WonderMore.wall(level, goal.add(0, 0.6, 0), goal.add(0, 9, 0), p).add(0, -0.4, 0);
        int drops = Math.max(1, w.jumps), last = CLOUD + drops * 2 + 8;
        Net.fx(level, WonderFeatsFx.RAIN, p.getId(), drops, last, (float) w.radius, goal, top, eye.add(look));
        Sfx.at(level, p.getX(), p.getEyeY(), p.getZ(), "wonder_lob", 0.7F, 1);
        WonderMore.after(level, CLOUD - 2, () -> Sfx.at(level, top.x, top.y, top.z, "wonder_rain", 0.8F, 1));
        for (int i = 0; i < drops; i++) {
            boolean onto = i % 2 == 0;
            WonderMore.after(level, CLOUD + i * 2, () -> {
                double a = level.random.nextDouble() * Math.PI * 2, r = Math.sqrt(level.random.nextDouble()) * w.radius;
                Vec3 spot = goal.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                if (onto) {
                    List<Mob> in = new ArrayList<>();
                    for (Mob m : Game.waveMobs(level)) if (m.isAlive() && Math.hypot(m.getX() - goal.x, m.getZ() - goal.z) < w.radius + 1 && Math.abs(m.getY() - goal.y) < 6) in.add(m);
                    if (!in.isEmpty()) {
                        Mob m = in.get(level.random.nextInt(in.size()));
                        spot = m.position().add(m.getDeltaMovement().multiply(FALL, 0, FALL));
                    }
                }
                Vec3 from = new Vec3(spot.x, top.y, spot.z), land = WonderMore.wall(level, from, new Vec3(spot.x, goal.y - 6, spot.z), null);
                Net.fx(level, WonderFeatsFx.DROP, -1, 0, FALL, 1.8F, from, land);
                WonderMore.after(level, FALL, () -> burst(level, by, w, land));
            });
        }
    }

    private static void burst(ServerLevel level, UUID by, WonderDef w, Vec3 at) {
        level.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 0.1, at.z, 14, 0.5, 0.1, 0.5, 0.1);
        Sfx.at(level, at.x, at.y, at.z, "wonder_drop", 0.6F, 0.85F + level.random.nextFloat() * 0.35F);
        for (Mob m : Game.waveMobs(level)) {
            if (!m.isAlive()) continue;
            double d = Math.sqrt(m.getBoundingBox().distanceToSqr(at));
            if (d > 1.8) continue;
            strike(level, by, m, w.damage * (1 - 0.3 * d));
        }
    }

    // ------------------------------------------------------------------ Midas Touch

    private static final int MOST_STATUES = 16;

    /** A Midas Grenade (0.168.0): a monster it killed turns to gold. */
    static void midasOn(ServerPlayer p, WonderDef w, Mob m) {
        gild(p, m, w);
    }

    private static void gild(ServerPlayer p, Mob m, WonderDef w) {
        ServerLevel level = p.serverLevel();
        Vec3 at = m.position();
        if (WonderMore.boss(m)) {
            // too big to stand still: it goes to pieces at once
            WonderMore.after(level, 1, () -> shards(level, p.getUUID(), w, -1, at.add(0, m.getBbHeight() * 0.5, 0), m.getBbHeight()));
            return;
        }
        Vec3 floor = WonderMore.wall(level, at.add(0, 0.1, 0), at.add(0, -12, 0), m);
        if (floor.y < at.y - 11.8) return;          // over the void nothing can stand
        while (statues.size() >= MOST_STATUES) crumble(statues.remove(0));
        AABB box = m.getBoundingBox().move(0, floor.y - at.y, 0);
        Statue s = new Statue(++next, p.getUUID(), level, box, w);
        statues.add(s);
        m.setSilent(true);
        Net.fx(level, WonderFeatsFx.GILD, m.getId(), s.id, (int) (w.seconds * 20), 0, floor, at);
        Net.fx(level, WonderFeatsFx.GILDED, p.getId(), 0, 0, 0, at);
        Sfx.at(level, at.x, at.y + 1, at.z, "wonder_gild", 0.8F, 0.95F + level.random.nextFloat() * 0.1F);
        WonderMore.after(level, 2, m::discard);      // what it leaves behind it has left by now
    }

    private static void crumble(Statue s) {
        Net.fx(s.level, WonderFeatsFx.SHATTER, s.id, 0, 0, 0, s.box.getCenter());
    }

    private static void shatter(Statue s) {
        if (!statues.remove(s)) return;
        shards(s.level, s.by, s.w, s.id, s.box.getCenter(), s.box.getYsize());
        // and those beside it go too, one after another
        for (Statue o : List.copyOf(statues)) {
            if (o.level == s.level && o.box.getCenter().distanceToSqr(s.box.getCenter()) < 3.2 * 3.2) WonderMore.after(s.level, 4, () -> shatter(o));
        }
    }

    private static void shards(ServerLevel level, UUID by, WonderDef w, int id, Vec3 at, double tall) {
        Net.fx(level, WonderFeatsFx.SHATTER, id, 1, 0, (float) tall, at);
        Sfx.at(level, at.x, at.y, at.z, "wonder_shatter", 1, 0.92F + level.random.nextFloat() * 0.16F);
        for (Mob m : Game.waveMobs(level)) {
            double d = Math.sqrt(m.getBoundingBox().distanceToSqr(at));
            if (!m.isAlive() || d > w.radius) continue;
            strike(level, by, m, w.damage * (1 - w.fraction * d / w.radius));
        }
    }

    /** Anyone's shot, of any gun: a statue in its way breaks. */
    static void shot(ServerPlayer p) {
        if (statues.isEmpty()) return;
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition(), end = WonderMore.wall(level, eye, eye.add(p.getLookAngle().scale(48)), p);
        Statue hit = null;
        double best = 1.0E9;
        for (Statue s : statues) {
            if (s.level != level || level.getGameTime() - s.born < 4) continue;
            AABB box = s.box.inflate(0.12);
            double d = box.contains(eye) ? 0 : box.clip(eye, end).map(v -> v.distanceToSqr(eye)).orElse(1.0E9);
            if (d >= best) continue;
            best = d;
            hit = s;
        }
        if (hit != null) shatter(hit);
    }

    /** Anyone's swing with a knife. */
    static void swing(ServerPlayer p) {
        if (statues.isEmpty()) return;
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        for (Statue s : List.copyOf(statues)) {
            Vec3 to = s.box.getCenter().subtract(eye);
            if (s.level == p.level() && Math.sqrt(s.box.distanceToSqr(eye)) < 3 && (to.length() < 1 || to.normalize().dot(look) > 0.6)) shatter(s);
        }
    }

    // ------------------------------------------------------------------ Metronome

    /** Ticks from one beat to the next: a hundred and twenty a minute. */
    static final int BEAT = 10;

    /** The beat a moment belongs to, or -1: between two. What they hear is as old as the way here and back is long. */
    private static long onBeat(ServerPlayer p, long now) {
        double heard = now - Math.min(8, p.latency / 50.0);
        long nearest = Math.round(heard / BEAT);
        return Math.abs(heard - nearest * BEAT) <= 2.01 ? nearest : -1;
    }

    private static void strum(ServerPlayer p, WonderDef w, long now) {
        Beat b = beats.computeIfAbsent(p.getUUID(), k -> new Beat());
        long beat = onBeat(p, now);
        b.on = beat >= 0 && beat != b.counted;
        b.last = now;
        if (b.on) {
            b.counted = beat;
            b.combo = Math.min(Math.max(1, w.jumps), b.combo + 1);
        } else {
            b.combo = Math.max(0, b.combo - 2);
        }
        Net.fx(p.serverLevel(), WonderFeatsFx.BEAT, p.getId(), b.combo, b.on ? 1 : 0, 0, p.position());
    }

    private static void reloaded(ServerPlayer p, WonderDef w) {
        Beat b = beats.computeIfAbsent(p.getUUID(), k -> new Beat());
        long now = p.level().getGameTime(), beat = onBeat(p, now);
        b.last = now + 50;          // the row waits for it
        if (beat < 0) return;
        b.combo = Math.min(Math.max(1, w.jumps), b.combo + 2);
        Net.fx(p.serverLevel(), WonderFeatsFx.BEAT, p.getId(), b.combo, 2, 0, p.position());
    }

    /** A bullet landed: on the beat it hits harder the longer the row, and from four on the note spreads. */
    private static void note(ServerPlayer p, WonderDef w, Mob m) {
        Beat b = beats.get(p.getUUID());
        if (b == null || !b.on) return;
        ServerLevel level = p.serverLevel();
        double damage = w.damage * (1 + w.fraction * b.combo);
        Vec3 c = m.getBoundingBox().getCenter();
        Wonders.strike(level, p, m, (float) damage);
        if (b.combo < 4) return;
        Net.fx(level, WonderFeatsFx.CHORD, p.getId(), b.combo, 12, (float) w.radius, c);
        Sfx.at(level, c.x, c.y, c.z, "wonder_chord", 0.7F, 0.94387431F * (float) Math.pow(2, (b.combo % 4 == 0 ? 7 : b.combo % 2 == 0 ? 3 : 0) / 12.0));
        for (Mob o : Game.waveMobs(level)) {
            if (o != m && o.isAlive() && o.getBoundingBox().distanceToSqr(c) < w.radius * w.radius) Wonders.strike(level, p, o, (float) (damage * 0.4));
        }
    }

    // ------------------------------------------------------------------ each tick

    private static void tick(MinecraftServer server) {
        callers.entrySet().removeIf(e -> {
            Caller c = e.getValue();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            c.posts.removeIf(o -> (p == null || p.level() != o.level || o.level.getGameTime() >= o.until) && hangUp(o));
            return p == null;
        });
        cores.entrySet().removeIf(e -> {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            return p == null || run(p, e.getValue());
        });
        crawlers.entrySet().removeIf(e -> {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            return p == null || crawl(p, e.getValue());
        });
        for (Statue s : List.copyOf(statues)) {
            if (s.level.getGameTime() - s.born < s.w.seconds * 20) continue;
            statues.remove(s);
            crumble(s);
        }
        beats.entrySet().removeIf(e -> {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null) return true;
            Beat b = e.getValue();
            long quiet = p.level().getGameTime() - b.last;
            if (b.combo > 0 && quiet > 50 && quiet % BEAT == 0) {
                b.combo--;
                Net.fx(p.serverLevel(), WonderFeatsFx.BEAT, p.getId(), b.combo, 3, 0, p.position());
            }
            return false;
        });
    }
}
