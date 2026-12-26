package dev.nightblock;

import dev.nightblock.NbConfig.WonderDef;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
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
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Eclipse weapons, the second set (0.103.0). What each does on a shot, a hit or a landing; WonderFx draws it:
 *   insure    Life Insurance (Glock 17): damage done pays into a shield; when it breaks it throws back whatever is near
 *   ricochet  Ricochet Rabbit (P320): bullets hop off walls and floors, harder each time, and look for a monster as they do
 *   swarm     Locust (CZ-75): every few shots hatch a locust that circles you and goes for whatever comes near
 *   pile      Piledriver (Desert Eagle): the monster hit is driven into the ones behind it, or into the wall
 *   speed     Roadrunner (Uzi): the faster you run, the more it fires and the harder it hits
 *   echo      Echo Chamber (SKS): every shot is fired again from where you stood, twice
 */
final class WonderMore {
    private WonderMore() {}

    /** Something that happens a few ticks from now. */
    private static final class Later {
        final long due;
        final ServerLevel level;
        final Runnable what;
        Later(ServerLevel level, long due, Runnable what) { this.level = level; this.due = due; this.what = what; }
    }

    private static final class Shield {
        float own;
        long paid;
    }

    private static final class Swarm {
        WonderDef w;
        int shots, size;
        long until, next;
    }

    /** A monster on its way through the others. */
    private static final class Ram {
        final Mob mob;
        final UUID by;
        final WonderDef w;
        final Vec3 going;
        final Set<Integer> struck;
        final int depth;
        int age;
        Ram(Mob mob, UUID by, WonderDef w, Vec3 going, Set<Integer> struck, int depth) {
            this.mob = mob; this.by = by; this.w = w; this.going = going; this.struck = struck; this.depth = depth;
        }
    }

    private static final class Pace {
        Vec3 was;
        double speed, owed;
    }

    private static final List<Later> later = new ArrayList<>();
    private static final Map<UUID, Shield> shields = new HashMap<>();
    private static final Map<UUID, Swarm> swarms = new HashMap<>();
    private static final List<Ram> rams = new ArrayList<>();
    private static final Map<UUID, Pace> paces = new HashMap<>();

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) tick(e.getServer());
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) cancel(p);
        });
        // the shield is lent, not saved with the player
        MinecraftForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> e.getServer().getPlayerList().getPlayers().forEach(WonderMore::cancel));
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            later.clear();
            shields.clear();
            swarms.clear();
            rams.clear();
            paces.clear();
        });
    }

    // ------------------------------------------------------------------ what the guns report

    static void fired(ServerPlayer p, ItemStack gun, WonderDef w) {
        switch (w.effect) {
            case "swarm" -> hatch(p, w);
            case "speed" -> more(p, w);
            case "echo" -> echo(p, w);
            default -> WonderWorks.fired(p, gun, w);
        }
    }

    static void hit(ServerPlayer p, Mob target, float amount, WonderDef w) {
        switch (w.effect) {
            case "insure" -> insure(p, amount, w);
            case "pile" -> {
                Vec3 look = p.getLookAngle();
                ram(p.getUUID(), target, w, new Vec3(look.x, 0, look.z).normalize().scale(1.45), new HashSet<>(Set.of(target.getId())), 0);
            }
            case "speed" -> {
                double s = pace(p);
                if (s > 0.15) Wonders.strike(p.serverLevel(), p, target, (float) (amount * w.fraction * s));
            }
            default -> { }
        }
    }

    static void landed(ServerPlayer p, WonderDef w, Projectile b, BlockHitResult hit) {
        if (w.effect.equals("ricochet")) hop(p, w, b, hit);
        else WonderWorks.landed(p, w, b, hit);
    }

    // ------------------------------------------------------------------ tools

    static void after(ServerLevel level, int ticks, Runnable what) {
        later.add(new Later(level, level.getGameTime() + Math.max(0, ticks), what));
    }

    static boolean boss(Mob m) {
        return m.getPersistentData().getBoolean(Game.BOSS);
    }

    static Vec3 wall(ServerLevel level, Vec3 from, Vec3 to, Entity by) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, by)).getLocation();
    }

    /** Every wave monster a line goes through, the nearest first. */
    static List<Mob> along(ServerLevel level, Vec3 a, Vec3 b, double wide) {
        List<Mob> l = new ArrayList<>();
        for (Mob m : Game.waveMobs(level)) {
            if (!m.isAlive()) continue;
            AABB box = m.getBoundingBox().inflate(wide);
            if (box.contains(a) || box.clip(a, b).isPresent()) l.add(m);
        }
        l.sort((x, y) -> Double.compare(x.distanceToSqr(a), y.distanceToSqr(a)));
        return l;
    }

    /** Strikes if there is still someone to strike and someone to thank for it. */
    private static void strike(ServerLevel level, UUID by, Mob m, double damage) {
        ServerPlayer p = level.getServer().getPlayerList().getPlayer(by);
        if (p != null && m.isAlive() && m.level() == level) Wonders.strike(level, p, m, (float) damage);
    }

    // ------------------------------------------------------------------ Life Insurance

    private static void insure(ServerPlayer p, float amount, WonderDef w) {
        Shield s = shields.computeIfAbsent(p.getUUID(), k -> new Shield());
        s.paid = p.level().getGameTime() + (long) (w.seconds * 20);
        float gain = Math.min((float) w.damage - s.own, amount * (float) w.fraction);
        if (gain <= 0) return;
        boolean full = s.own + gain >= w.damage - 0.01;
        s.own += gain;
        p.setAbsorptionAmount(p.getAbsorptionAmount() + gain);
        if (full) Sfx.to(p, "wonder_insured", 0.7F, 1);
        tell(p, s);
    }

    private static void tell(ServerPlayer p, Shield s) {
        Net.fx(p.serverLevel(), WonderFx.SHIELD, p.getId(), Math.round(s.own * 10), 0, 0, p.position());
    }

    private static void cancel(ServerPlayer p) {
        Shield s = shields.remove(p.getUUID());
        if (s != null) p.setAbsorptionAmount(Math.max(0, p.getAbsorptionAmount() - s.own));
    }

    /** True when there is no cover left. */
    private static boolean cover(ServerPlayer p, Shield s) {
        ServerLevel level = p.serverLevel();
        float now = p.getAbsorptionAmount();
        if (!p.isAlive()) {
            s.own = 0;
        } else if (now < s.own - 0.01F) {
            s.own = Math.max(0, now);
            Net.fx(level, WonderFx.SHIELD_HIT, p.getId(), Math.round(s.own * 10), 0, 0, p.position());
            if (s.own < 0.05F) {
                // it pays out
                for (Mob m : Game.waveMobs(level)) {
                    double d = m.distanceTo(p);
                    if (!m.isAlive() || d > 5) continue;
                    m.knockback(boss(m) ? 0.4 : 1.5 - 0.15 * d, p.getX() - m.getX(), p.getZ() - m.getZ());
                    m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, false));
                }
                Sfx.at(level, p.getX(), p.getY() + 1, p.getZ(), "wonder_payout", 1, 1);
            }
        } else if (level.getGameTime() > s.paid && level.getGameTime() % 20 == 0) {
            float less = Math.min(1, s.own);       // the policy runs out
            s.own -= less;
            p.setAbsorptionAmount(Math.max(0, now - less));
        } else {
            return false;
        }
        tell(p, s);
        return s.own < 0.05F;
    }

    // ------------------------------------------------------------------ Ricochet Rabbit

    private static void hop(ServerPlayer p, WonderDef w, Projectile b, BlockHitResult first) {
        ServerLevel level = p.serverLevel();
        Vec3 dir = b.getDeltaMovement();
        if (dir.lengthSqr() < 1.0E-6) return;
        dir = dir.normalize();
        BlockHitResult at = first;
        List<Vec3> path = new ArrayList<>();
        path.add(first.getLocation());
        double ticks = 0, speed = WonderFx.HOPS;
        Set<Integer> last = new HashSet<>();
        UUID by = p.getUUID();
        for (int i = 0; i < Math.max(1, w.jumps); i++) {
            Vec3 n = Vec3.atLowerCornerOf(at.getDirection().getNormal());
            Vec3 from = at.getLocation().add(n.scale(0.06));
            dir = dir.subtract(n.scale(2 * dir.dot(n))).normalize();
            // ears up: the nearest monster roughly that way
            Mob to = null;
            double best = w.radius * w.radius;
            for (Mob m : Game.waveMobs(level)) {
                Vec3 c = m.getBoundingBox().getCenter(), way = c.subtract(from);
                if (!m.isAlive() || last.contains(m.getId()) || way.lengthSqr() >= best || way.dot(n) < 0.02 || way.normalize().dot(dir) < 0.3) continue;
                if (level.clip(new ClipContext(from, c, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() != HitResult.Type.MISS) continue;
                best = way.lengthSqr();
                to = m;
            }
            if (to != null) dir = to.getBoundingBox().getCenter().subtract(from).normalize();
            BlockHitResult next = level.clip(new ClipContext(from, from.add(dir.scale(w.radius)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            Vec3 end = next.getLocation();
            double damage = w.damage * (1 + w.fraction * i);
            float pitch = 0.8F + 0.2F * i;
            Vec3 sound = from;
            int when = (int) ticks;
            after(level, when, () -> Sfx.at(level, sound.x, sound.y, sound.z, "wonder_boing", 0.7F, pitch));
            last.clear();
            for (Mob m : along(level, from, end, 0.2)) {
                last.add(m.getId());
                after(level, (int) (ticks + Math.sqrt(m.distanceToSqr(from)) / speed), () -> strike(level, by, m, damage));
            }
            path.add(end);
            ticks += from.distanceTo(end) / speed;
            speed *= WonderFx.HASTE;
            if (next.getType() == HitResult.Type.MISS) break;
            at = next;
        }
        Net.fx(level, WonderFx.RABBIT, p.getId(), 0, 0, 0, path.toArray(new Vec3[0]));
    }

    // ------------------------------------------------------------------ Locust

    private static void hatch(ServerPlayer p, WonderDef w) {
        Swarm s = swarms.computeIfAbsent(p.getUUID(), k -> new Swarm());
        s.w = w;
        s.until = p.level().getGameTime() + (long) (w.seconds * 20);
        if (++s.shots % 3 != 0 || s.size >= Math.max(1, w.jumps)) return;
        s.size++;
        Net.fx(p.serverLevel(), WonderFx.SWARM, p.getId(), s.size, 0, 0, p.position());
        Sfx.to(p, "wonder_hatch", 0.4F, 0.9F + 0.04F * s.size);
    }

    /** True when the last one is gone. */
    private static boolean hunt(ServerPlayer p, Swarm s) {
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        if (!p.isAlive() || p.isSpectator() || now > s.until) {
            Net.fx(level, WonderFx.SWARM, p.getId(), 0, 0, 0, p.position());
            return true;
        }
        if (s.size == 0 || now < s.next) return false;
        Mob prey = null;
        double best = s.w.radius * s.w.radius;
        for (Mob m : Game.waveMobs(level)) {
            double d = m.distanceToSqr(p);
            if (!m.isAlive() || d >= best || !p.hasLineOfSight(m)) continue;
            best = d;
            prey = m;
        }
        if (prey == null) return false;
        s.next = now + 4;
        s.size--;
        Mob m = prey;
        UUID by = p.getUUID();
        double damage = s.w.damage;
        Net.fx(level, WonderFx.SWARM, p.getId(), s.size, 0, 0, p.position());
        Net.fx(level, WonderFx.LOCUST, p.getId(), m.getId(), 0, 0, p.position());
        after(level, WonderFx.LOCUST_FLIES, () -> {
            if (!m.isAlive()) return;
            Vec3 c = m.getBoundingBox().getCenter();
            level.sendParticles(ParticleTypes.ITEM_SLIME, c.x, c.y, c.z, 6, 0.2, 0.3, 0.2, 0.05);
            Sfx.at(level, c.x, c.y, c.z, "wonder_locust", 0.6F, 0.9F + level.random.nextFloat() * 0.3F);
            strike(level, by, m, damage);
        });
        return false;
    }

    // ------------------------------------------------------------------ Piledriver

    static void ram(UUID by, Mob m, WonderDef w, Vec3 going, Set<Integer> struck, int depth) {
        if (boss(m)) going = going.scale(0.12);         // it staggers, no more
        for (Ram r : rams) if (r.mob == m) return;
        if (rams.size() < 60) rams.add(new Ram(m, by, w, going, struck, depth));
    }

    /** True when it has come to rest. */
    private static boolean drive(Ram r, List<Ram> next) {
        Mob m = r.mob;
        if (m.isRemoved() || !(m.level() instanceof ServerLevel level)) return true;
        if (r.age > 1 && m.horizontalCollision && r.going.lengthSqr() > 0.3) {
            slam(level, m.getBoundingBox().getCenter(), 1.5F, r.depth);
            strike(level, r.by, m, r.w.damage * r.w.fraction);
            return true;
        }
        if (r.age++ > 9) return true;
        // its own legs would slow it down: pushed again each tick
        double k = 1 - r.age * 0.06;
        m.setDeltaMovement(r.going.x * k, r.age == 1 ? 0.26 : m.getDeltaMovement().y, r.going.z * k);
        m.hurtMarked = true;
        m.fallDistance = 0;
        if (r.age % 2 == 0) level.sendParticles(ParticleTypes.CLOUD, m.getX(), m.getY() + 0.3, m.getZ(), 2, 0.15, 0.1, 0.15, 0.01);
        AABB box = m.getBoundingBox().inflate(0.35, 0.1, 0.35).expandTowards(r.going.scale(0.6));
        for (Mob o : Game.waveMobs(level)) {
            if (o == m || !o.isAlive() || r.struck.contains(o.getId()) || !box.intersects(o.getBoundingBox())) continue;
            r.struck.add(o.getId());
            slam(level, m.getBoundingBox().getCenter().lerp(o.getBoundingBox().getCenter(), 0.5), 1.1F, r.depth + 1);
            strike(level, r.by, o, r.w.damage);
            if (r.depth < r.w.jumps) next.add(new Ram(o, r.by, r.w, r.going.scale(boss(o) ? 0.1 : 0.75), r.struck, r.depth + 1));
        }
        return false;
    }

    private static void slam(ServerLevel level, Vec3 at, float size, int depth) {
        Net.fx(level, WonderFx.RING, -1, 0xFFB43C, 9, size, at);
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 10, 0.2, 0.3, 0.2, 0.3);
        Sfx.at(level, at.x, at.y, at.z, "wonder_slam", 0.9F, 1 - 0.08F * Math.min(4, depth) + level.random.nextFloat() * 0.06F);
    }

    // ------------------------------------------------------------------ Roadrunner

    /** How fast someone runs: 0 standing, about 0.75 at a sprint, 1 when something helps. */
    static double drive(double blocksPerTick) {
        return Math.max(0, Math.min(1, (blocksPerTick - 0.08) / 0.27));
    }

    private static double pace(ServerPlayer p) {
        Pace a = paces.get(p.getUUID());
        return a == null ? 0 : drive(a.speed);
    }

    private static void more(ServerPlayer p, WonderDef w) {
        Pace a = paces.get(p.getUUID());
        // no gun fires at a sprint, so this one makes your walk as fast
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 1, false, false));
        if (a == null) return;
        a.owed += drive(a.speed) * 1.4;
        ServerLevel level = p.serverLevel();
        while (a.owed >= 1) {
            a.owed--;
            Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
            Vec3 dir = look.add(level.random.nextGaussian() * 0.025, level.random.nextGaussian() * 0.018, level.random.nextGaussian() * 0.025).normalize();
            Vec3 end = wall(level, eye, eye.add(dir.scale(w.radius)), p);
            List<Mob> l = along(level, eye, end, 0.2);
            if (!l.isEmpty()) {
                Mob m = l.get(0);
                end = m.getBoundingBox().inflate(0.2).clip(eye, end).orElse(end);
                Wonders.strike(level, p, m, (float) w.damage);
            }
            Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize();
            Net.beam(level, eye.add(look.scale(1.2)).add(side.scale(0.3)).add(0, -0.2, 0), end, level.random.nextBoolean() ? 0x2FE6D0 : 0xFF7A2A);
        }
    }

    // ------------------------------------------------------------------ Echo Chamber

    private static void echo(ServerPlayer p, WonderDef w) {
        ServerLevel level = p.serverLevel();
        Vec3 from = p.getEyePosition().add(0, -0.12, 0), dir = p.getLookAngle();
        int wait = Math.max(5, (int) (w.seconds * 20)), times = Math.max(1, w.jumps);
        UUID by = p.getUUID();
        for (int i = 1; i <= times; i++) {
            double damage = w.damage * Math.pow(w.fraction, i - 1);
            float volume = i == 1 ? 0.9F : 0.55F, pitch = i == 1 ? 0.92F : 0.8F;
            after(level, wait * i, () -> {
                Vec3 end = wall(level, from, from.add(dir.scale(w.radius)), null);
                Net.fx(level, WonderFx.ECHO_SHOT, -1, 0x9C7CFF, 8, volume, from.add(dir.scale(0.8)), end);
                Sfx.at(level, from.x, from.y, from.z, "wonder_echo", volume, pitch);
                for (Mob m : along(level, from, end, 0.35)) strike(level, by, m, damage);
            });
        }
        Net.fx(level, WonderFx.ECHO, p.getId(), wait, times, 0, from, dir);
    }

    // ------------------------------------------------------------------ each tick

    private static void tick(MinecraftServer server) {
        if (!later.isEmpty()) {
            List<Later> now = new ArrayList<>();
            for (Iterator<Later> it = later.iterator(); it.hasNext(); ) {
                Later l = it.next();
                if (l.level.getGameTime() < l.due) continue;
                it.remove();
                now.add(l);
            }
            for (Later l : now) l.what.run();
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            UUID id = p.getUUID();
            Shield s = shields.get(id);
            if (s != null && cover(p, s)) shields.remove(id);
            Swarm f = swarms.get(id);
            if (f != null && hunt(p, f)) swarms.remove(id);
            WonderDef w = Wonders.of(p.getMainHandItem());
            if (w != null && "speed".equals(w.effect)) {
                Pace a = paces.computeIfAbsent(id, k -> new Pace());
                Vec3 at = p.position();
                // a teleport is not a sprint
                double d = a.was == null ? 0 : Math.min(0.6, Math.hypot(at.x - a.was.x, at.z - a.was.z));
                a.speed += (d - a.speed) * 0.25;
                a.was = at;
            } else {
                paces.remove(id);
            }
        }
        swarms.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        if (!rams.isEmpty()) {
            List<Ram> next = new ArrayList<>();
            rams.removeIf(r -> drive(r, next));
            for (Ram n : next) if (rams.size() < 60 && rams.stream().noneMatch(r -> r.mob == n.mob)) rams.add(n);
        }
    }
}
