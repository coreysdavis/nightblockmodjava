package dev.nightblock;

import dev.nightblock.NbConfig.WonderDef;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Eclipse weapons that do something with a bullet on its way or with the place where it ends (0.102.0):
 *   seek    Double Helix (MP5): bullets turn towards the monsters in a rectangle round the crosshair, each to another one
 *   recall  Rebound (M870): the pellets stay where they landed until the pump calls them back through whatever stands between
 *   stars   Constellation (SPR-15): where a shot lands a star is left; stars placed in a row are joined by a line that hurts
 *
 * The bullets are TaCZ's own, so their damage goes the usual way. TaCZ does not tell clients when a bullet turns, so the
 * flight is drawn by ShotFx, which steers by the same rules.
 */
final class WonderShots {
    private WonderShots() {}

    /** Half the smart window, as the tangent of the angle from the crosshair. ShotFx draws the same. */
    static final double WINDOW_W = 0.40, WINDOW_H = 0.24;
    static final double TURN = 0.4;
    private static final ResourceLocation BULLET = new ResourceLocation("tacz", "bullet");
    private static final int MOST_PELLETS = 45;

    private static final class Seeker {
        final Projectile b;
        final WonderDef w;
        final double speed;
        Mob target;
        Seeker(Projectile b, WonderDef w, Mob target) { this.b = b; this.w = w; this.target = target; speed = b.getDeltaMovement().length(); }
    }

    /** A pellet on its way out. */
    private static final class Pellet {
        final Projectile b;
        Vec3 at, going, hit;
        Pellet(Projectile b) { this.b = b; at = b.position(); going = b.getDeltaMovement(); }
    }

    /** What one player has lying about, and what is on its way back. */
    private static final class Spread {
        final ServerLevel level;
        WonderDef w;
        final List<Pellet> flying = new ArrayList<>();
        final List<Vec3> out = new ArrayList<>();
        final List<Vec3> coming = new ArrayList<>();
        final List<Set<Integer>> passed = new ArrayList<>();
        int age, back, caught;
        boolean chambered = true, called;
        Spread(ServerLevel level, WonderDef w) { this.level = level; this.w = w; }
    }

    private static final class Star {
        final int id;
        final Vec3 at;
        final Star before;
        long until;
        Star(int id, Vec3 at, Star before, long until) { this.id = id; this.at = at; this.before = before; this.until = until; }
    }

    private static final class Sky {
        final ServerLevel level;
        WonderDef w;
        final List<Star> stars = new ArrayList<>();
        final Map<Integer, Long> stung = new HashMap<>();
        Sky(ServerLevel level) { this.level = level; }
    }

    private static final List<Seeker> seekers = new ArrayList<>();
    /** When each monster was last chosen, so that a burst goes round the whole crowd. */
    private static final Map<Integer, Long> chosen = new HashMap<>();
    private static final Map<UUID, Spread> spreads = new HashMap<>();
    private static final Map<UUID, Sky> skies = new HashMap<>();
    private static int nextStar;
    private static long order;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) tick(e.getServer());
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.server.ServerStoppedEvent e) -> {
            seekers.clear();
            chosen.clear();
            spreads.clear();
            skies.clear();
        });
        if (!ModList.get().isLoaded("tacz")) return;
        MinecraftForge.EVENT_BUS.addListener(WonderShots::joined);
        try {
            listen();
        } catch (ReflectiveOperationException | LinkageError e) {
            Nightblock.LOG.warn("Nightblock: this TaCZ does not tell what a bullet hits; Constellation leaves no stars on blocks", e);
        }
    }

    @SuppressWarnings("unchecked")
    private static void listen() throws ReflectiveOperationException {
        Class<Event> c = (Class<Event>) Class.forName("com.tacz.guns.api.event.server.AmmoHitBlockEvent");
        Method ammo = c.getMethod("getAmmo"), hit = c.getMethod("getHitResult");
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, c, e -> {
            try {
                if (ammo.invoke(e) instanceof Projectile b && b.level() instanceof ServerLevel && b.getOwner() instanceof ServerPlayer p) {
                    BlockHitResult r = (BlockHitResult) hit.invoke(e);
                    Arena.shot(p, r.getBlockPos());
                    Structures.shot(p, r.getBlockPos());
                    Gullet.shot(p, r.getBlockPos());
                    landed(p, b, r);
                }
            } catch (ReflectiveOperationException ignored) { }
        });
    }

    private static void joined(EntityJoinLevelEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level) || !(e.getEntity() instanceof Projectile b) || !BULLET.equals(EntityType.getKey(b.getType()))) return;
        if (!(b.getOwner() instanceof ServerPlayer p)) return;
        WonderDef w = Wonders.of(p.getMainHandItem());
        if (w == null || w.effect == null) return;
        if (w.effect.equals("seek")) {
            Seeker s = new Seeker(b, w, choose(level, p, w));
            seekers.add(s);
            Net.dart(level, b.getId(), s.target, b.position(), b.getDeltaMovement());
        } else if (w.effect.equals("recall")) {
            spread(level, p, w).flying.add(new Pellet(b));
        } else {
            if (WonderFeats.takes(level, p, w, b)) e.setCanceled(true);
            else WonderWorks.launched(level, p, w, b);
        }
    }

    private static void landed(ServerPlayer p, Projectile b, BlockHitResult hit) {
        Spread s = spreads.get(p.getUUID());
        if (s != null) for (Pellet f : s.flying) if (f.b == b) f.hit = hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(0.08));
        WonderDef w = Wonders.of(p.getMainHandItem());
        if (w == null || w.effect == null) return;
        if (!w.effect.equals("stars")) {
            WonderMore.landed(p, w, b, hit);
            return;
        }
        Vec3 at = hit.getLocation();
        // off the ground, where a line catches legs and not only feet
        star(p, w, switch (hit.getDirection()) {
            case UP -> at.add(0, 0.8, 0);
            case DOWN -> at.add(0, -0.35, 0);
            default -> at.add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(0.3));
        });
    }

    // ------------------------------------------------------------------ Double Helix

    /** Of the monsters in the window, the one that has waited longest; null: none, and it flies straight. */
    private static Mob choose(ServerLevel level, ServerPlayer p, WonderDef w) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        Vec3 up = Vec3.directionFromRotation(p.getXRot() - 90, p.getYRot()), right = look.cross(up);
        Mob best = null;
        long oldest = Long.MAX_VALUE;
        double near = 0;
        for (Mob m : Game.waveMobs(level)) {
            Vec3 to = m.getBoundingBox().getCenter().subtract(eye);
            double ahead = to.dot(look);
            if (ahead < 0.3 || to.length() > w.radius) continue;
            double half = m.getBbWidth() / 2, tall = m.getBbHeight() / 2;        // any part of it in the window will do
            if (Math.abs(to.dot(right)) - half > ahead * WINDOW_W || Math.abs(to.dot(up)) - tall > ahead * WINDOW_H || !p.hasLineOfSight(m)) continue;
            long when = chosen.getOrDefault(m.getId(), 0L);
            double d = to.length();
            if (when > oldest || when == oldest && d >= near) continue;
            oldest = when;
            near = d;
            best = m;
        }
        if (best != null) chosen.put(best.getId(), ++order);
        return best;
    }

    /** True when the bullet is gone. */
    private static boolean steer(Seeker s) {
        if (s.b.isRemoved() || !(s.b.level() instanceof ServerLevel level)) return true;
        if (s.target != null && !s.target.isAlive()) {
            // its monster died on the way: the nearest one ahead of it
            Mob next = null;
            double best = 100;
            Vec3 at = s.b.position(), dir = s.b.getDeltaMovement().normalize();
            for (Mob m : Game.waveMobs(level)) {
                Vec3 to = m.getBoundingBox().getCenter().subtract(at);
                if (to.lengthSqr() >= best || to.normalize().dot(dir) < 0.3) continue;
                best = to.lengthSqr();
                next = m;
            }
            s.target = next;
            Net.dart(level, s.b.getId(), next, at, s.b.getDeltaMovement());
        }
        if (s.target != null) s.b.setDeltaMovement(turned(s.b.position(), s.b.getDeltaMovement(), s.target.getBoundingBox().getCenter(), s.speed));
        return false;
    }

    static Vec3 turned(Vec3 at, Vec3 going, Vec3 to, double speed) {
        Vec3 want = to.subtract(at);
        double d = want.length();
        if (d < 1.0E-3) return going;
        want = want.scale(1 / d);
        if (d < speed * 1.5) return want.scale(speed);
        Vec3 v = going.normalize().scale(1 - TURN).add(want.scale(TURN));
        return v.lengthSqr() < 1.0E-4 ? want.scale(speed) : v.normalize().scale(speed);
    }

    // ------------------------------------------------------------------ Rebound

    private static Spread spread(ServerLevel level, ServerPlayer p, WonderDef w) {
        Spread s = spreads.get(p.getUUID());
        if (s == null || s.level != level) spreads.put(p.getUUID(), s = new Spread(level, w));
        s.w = w;
        s.age = 0;
        return s;
    }

    /** True when nothing of this player's is left to look after. */
    private static boolean pellets(ServerPlayer p, Spread s) {
        if (p.level() != s.level || !p.isAlive() || p.isSpectator()) {
            Net.recall(s.level, p, false);
            return true;
        }
        List<Vec3> down = new ArrayList<>();
        for (Iterator<Pellet> it = s.flying.iterator(); it.hasNext(); ) {
            Pellet f = it.next();
            if (!f.b.isRemoved()) {
                f.at = f.b.position();
                f.going = f.b.getDeltaMovement();
                continue;
            }
            it.remove();
            if (f.hit == null) {
                BlockHitResult wall = s.level.clip(new ClipContext(f.at, f.at.add(f.going), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                f.hit = wall.getType() == HitResult.Type.MISS ? f.at.add(f.going) : wall.getLocation().add(Vec3.atLowerCornerOf(wall.getDirection().getNormal()).scale(0.08));
            }
            down.add(f.hit);
        }
        if (!down.isEmpty()) {
            s.out.addAll(down);
            while (s.out.size() > MOST_PELLETS) s.out.remove(0);
            Net.shards(s.level, p, down);
        }
        // the pump: a round goes into the barrel that had none
        ItemStack held = p.getMainHandItem();
        WonderDef w = Wonders.of(held);
        if (w != null && "recall".equals(w.effect)) {
            boolean now = held.getTag().getBoolean("HasBulletInBarrel");
            if (now && !s.chambered) s.called = true;
            s.chambered = now;
        }
        if (s.called && s.flying.isEmpty() && !p.isShiftKeyDown()) {
            s.called = false;
            if (!s.out.isEmpty()) {
                if (s.coming.isEmpty()) s.back = 0;
                for (Vec3 v : s.out) {
                    s.coming.add(v);
                    s.passed.add(new HashSet<>());
                }
                s.out.clear();
                s.caught = 0;
                Net.recall(s.level, p, true);
                Sfx.at(s.level, p.getX(), p.getEyeY(), p.getZ(), "wonder_recall", 0.9F, 0.95F + s.level.random.nextFloat() * 0.1F);
            }
        }
        if (!s.coming.isEmpty()) comeBack(p, s);
        if (++s.age > w0(s.w) && !s.out.isEmpty()) s.out.clear();       // ShotFx forgets them at the same time
        return s.age > w0(s.w) + 40 && s.flying.isEmpty() && s.coming.isEmpty();
    }

    private static int w0(WonderDef w) {
        return (int) (Math.max(1, w.seconds) * 20);
    }

    /** How far a pellet gets in this tick of its way back. */
    static double pull(int age) {
        return Math.min(2.4, 0.25 + age * 0.16);
    }

    private static void comeBack(ServerPlayer p, Spread s) {
        double step = pull(s.back++);
        Vec3 home = p.position().add(0, p.getBbHeight() * 0.62, 0);
        List<? extends Mob> mobs = Game.waveMobs(s.level);
        for (int i = s.coming.size() - 1; i >= 0; i--) {
            Vec3 at = s.coming.get(i), to = home.subtract(at);
            double d = to.length();
            Vec3 next = d <= step ? home : at.add(to.scale(step / d));
            for (Mob m : mobs) {
                if (!m.isAlive() || s.passed.get(i).contains(m.getId())) continue;
                var box = m.getBoundingBox().inflate(0.25);
                if (!box.contains(at) && box.clip(at, next).isEmpty()) continue;
                s.passed.get(i).add(m.getId());
                Vec3 c = m.getBoundingBox().getCenter();
                s.level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 4, 0.2, 0.3, 0.2, 0.15);
                m.knockback(0.12, -to.x, -to.z);          // dragged along, towards whoever calls
                Wonders.strike(s.level, p, m, (float) s.w.damage);
            }
            if (d <= step + 0.3) {
                s.coming.remove(i);
                s.passed.remove(i);
                if (s.caught++ % 3 == 0) Sfx.at(s.level, p.getX(), p.getEyeY(), p.getZ(), "wonder_catch", 0.35F, 0.9F + Math.min(0.7F, s.caught * 0.05F));
            } else {
                s.coming.set(i, next);
            }
        }
    }

    // ------------------------------------------------------------------ Constellation

    /** A shot of Constellation's struck a monster: a star is left where it stood. */
    static void onHit(ServerPlayer p, Mob target, WonderDef w) {
        star(p, w, target.position().add(0, Math.max(0.6, target.getBbHeight() * 0.5), 0));
    }

    private static void star(ServerPlayer p, WonderDef w, Vec3 at) {
        ServerLevel level = p.serverLevel();
        Sky sky = skies.get(p.getUUID());
        if (sky == null || sky.level != level) skies.put(p.getUUID(), sky = new Sky(level));
        sky.w = w;
        long until = level.getGameTime() + w0(w);
        for (Star o : sky.stars) {
            if (o.at.distanceToSqr(at) > 1.7) continue;
            // the same spot again: the whole figure burns on
            for (Star x : sky.stars) {
                x.until = until;
                Net.star(level, p, x.id, x.at, x.before == null ? -1 : x.before.id, w0(w));
            }
            level.sendParticles(ParticleTypes.END_ROD, o.at.x, o.at.y, o.at.z, 14, 0.1, 0.1, 0.1, 0.12);
            Sfx.at(level, o.at.x, o.at.y, o.at.z, "wonder_star", 0.8F, 1.5F);
            return;
        }
        Star last = sky.stars.isEmpty() ? null : sky.stars.get(sky.stars.size() - 1);
        if (last != null && (last.at.distanceTo(at) > w.radius || !clear(level, last.at, at, p))) last = null;
        while (sky.stars.size() >= Math.max(2, w.jumps)) Net.star(level, p, sky.stars.remove(0).id, at, -1, 0);
        Star s = new Star(++nextStar, at, last, until);
        sky.stars.add(s);
        Net.star(level, p, s.id, at, last == null ? -1 : last.id, w0(w));
        // each one a step up the scale
        Sfx.at(level, at.x, at.y, at.z, "wonder_star", 0.8F, STEPS[Math.min(STEPS.length - 1, sky.stars.size() - 1)]);
    }

    private static final float[] STEPS = {0.75F, 0.84F, 0.94F, 1.12F, 1.26F, 1.5F};

    private static boolean clear(ServerLevel level, Vec3 a, Vec3 b, Entity by) {
        return level.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, by)).getType() == HitResult.Type.MISS;
    }

    /** True when the last star has gone out. */
    private static boolean shine(ServerPlayer p, Sky sky) {
        long now = sky.level.getGameTime();
        sky.stars.removeIf(s -> s.until <= now);
        if (sky.stars.isEmpty() || p != null && p.level() != sky.level) return true;
        if (p == null || now % 2 != 0) return false;
        sky.stung.values().removeIf(t -> now - t >= 10);
        boolean any = false;
        for (Mob m : Game.waveMobs(sky.level)) {
            if (sky.stung.containsKey(m.getId())) continue;
            var box = m.getBoundingBox().inflate(0.2);
            for (Star s : sky.stars) {
                if (s.before == null || !sky.stars.contains(s.before) || !box.contains(s.at) && box.clip(s.before.at, s.at).isEmpty()) continue;
                sky.stung.put(m.getId(), now);
                Vec3 at = box.contains(s.at) ? s.at : box.clip(s.before.at, s.at).orElse(s.at);
                m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 24, 1, false, false));       // it trips
                sky.level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 5, 0.1, 0.1, 0.1, 0.09);
                if (!any) Sfx.at(sky.level, at.x, at.y, at.z, "wonder_wire", 0.5F, 0.9F + sky.level.random.nextFloat() * 0.3F);
                any = true;
                Wonders.strike(sky.level, p, m, (float) sky.w.damage);
                break;
            }
        }
        return false;
    }

    private static void tick(MinecraftServer server) {
        seekers.removeIf(WonderShots::steer);
        if (chosen.size() > 256) chosen.clear();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Spread s = spreads.get(p.getUUID());
            if (s != null && pellets(p, s)) spreads.remove(p.getUUID());
        }
        spreads.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        skies.entrySet().removeIf(e -> shine(server.getPlayerList().getPlayer(e.getKey()), e.getValue()));
    }
}
