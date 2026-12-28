package dev.nightblock;

import dev.nightblock.NbConfig.WonderDef;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Eclipse weapons, the seventh and last set; WonderFinalsFx draws what they do:
 *   bullets       Bullet Garden (M249): bullets that miss grow into flowers; reloading shoots each at a monster it can see
 *   kaleidoscope  Kaleidoscope (Minigun): the longer it fires, the more streams turn about the first
 *   gumball       Horde Roller (RPG-7): a ball of gum that rolls, takes monsters with it, swells, and pops
 *   blackhole     Black Hole (SCAR-H): slow dark balls that draw the crowd into the line they fly
 *   faultline     Faultline (M107): where it hits, the ground splits open away from the shooter
 *   exitwound     Exit Wound (M95): a crouched shot marks a way out; the bolt after the next shot takes you there
 */
final class WonderFinals {
    private WonderFinals() {}

    private static final class Seed {
        final int id;
        final Vec3 at, out;
        final long born;
        Seed(int id, Vec3 at, Vec3 out, long born) { this.id = id; this.at = at; this.out = out; this.born = born; }
    }

    private static final class Bed {
        final ServerLevel level;
        final int owner;
        long lasts;
        final List<Seed> seeds = new ArrayList<>();
        Bed(ServerLevel level, int owner) { this.level = level; this.owner = owner; }
    }

    private static final class Spin {
        double wound;
        long last = -1000;
    }

    private static final class Gum {
        final int id;
        final ServerLevel level;
        final ServerPlayer by;
        final WonderDef w;
        Vec3 at, way, ground;
        double r = SMALL, fall;
        boolean down;
        int age, turns, full;
        final Map<Mob, Vec3> stuck = new HashMap<>();
        Gum(int id, ServerLevel level, ServerPlayer by, WonderDef w, Vec3 at, Vec3 way) { this.id = id; this.level = level; this.by = by; this.w = w; this.at = at; this.way = way; }
    }

    private static final class Orb {
        final int id;
        final ServerLevel level;
        final ServerPlayer by;
        final WonderDef w;
        Vec3 at;
        final Vec3 going;
        int age;
        final Map<Mob, Integer> hit = new HashMap<>();
        Orb(int id, ServerLevel level, ServerPlayer by, WonderDef w, Vec3 at, Vec3 going) { this.id = id; this.level = level; this.by = by; this.w = w; this.at = at; this.going = going; }
    }

    private static final class Rift {
        final ServerLevel level;
        final ServerPlayer by;
        final WonderDef w;
        final List<Vec3> path;
        int age;
        final Set<Mob> hit = new HashSet<>();
        Rift(ServerLevel level, ServerPlayer by, WonderDef w, List<Vec3> path) { this.level = level; this.by = by; this.w = w; this.path = path; }
    }

    private static final class Door {
        final ServerLevel level;
        final Vec3 at;
        final long until;
        final WonderDef w;
        /** The shot after which it is used, and whether the bolt has been seen moving since. */
        long shot = -1;
        boolean bolts;
        Door(ServerLevel level, Vec3 at, WonderDef w, long until) { this.level = level; this.at = at; this.w = w; this.until = until; }
    }

    private static final Map<UUID, Bed> beds = new HashMap<>();
    private static final Map<UUID, Spin> spins = new HashMap<>();
    private static final List<Gum> gums = new ArrayList<>();
    private static final List<Orb> orbs = new ArrayList<>();
    private static final List<Rift> rifts = new ArrayList<>();
    private static final Map<UUID, Long> lastRift = new HashMap<>();
    private static final Map<UUID, Door> doors = new HashMap<>();
    private static int next;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) tick(e.getServer());
        });
        MinecraftForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> {
            for (Gum g : gums) release(g);
        });
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            for (Map<?, ?> m : List.of(beds, spins, lastRift, doors)) m.clear();
            for (List<?> l : List.of(gums, orbs, rifts)) l.clear();
        });
    }

    // ------------------------------------------------------------------ what the guns report

    static void fired(ServerPlayer p, WonderDef w) {
        switch (w.effect) {
            case "kaleidoscope" -> spin(p, w);
            case "exitwound" -> bolt(p, w);
            default -> { }
        }
    }

    /** True: the bullet is not to be, the weapon does something else with it. */
    static boolean takes(ServerLevel level, ServerPlayer p, WonderDef w) {
        switch (w.effect) {
            case "gumball" -> roll(level, p, w);
            case "blackhole" -> open(level, p, w);
            default -> {
                return false;
            }
        }
        return true;
    }

    static void struck(ServerPlayer p, WonderDef w, Mob m) {
        if (w.effect.equals("faultline")) split(p, w, m.position().add(0, 0.3, 0));
    }

    static void landed(ServerPlayer p, WonderDef w, BlockHitResult hit) {
        Vec3 out = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
        switch (w.effect) {
            case "bullets" -> plant(p, w, hit.getLocation(), out);
            case "faultline" -> split(p, w, hit.getLocation().add(out.scale(0.35)));
            default -> { }
        }
    }

    static void reloaded(ServerPlayer p, WonderDef w) {
        if (w.effect.equals("bullets")) harvest(p, w);
    }

    /** Whom these weapons may touch. */
    private static boolean fair(Mob m) {
        return m.isAlive() && !WonderTricks.turned(m);
    }

    private static void strike(ServerLevel level, ServerPlayer by, Mob m, double damage) {
        if (m.isAlive() && m.level() == level) Wonders.strike(level, by, m, (float) damage);
    }

    // ------------------------------------------------------------------ Bullet Garden

    /** Ticks until a flower is open; before that it hits half as hard. */
    static final int BLOOMS = 40;

    private static void plant(ServerPlayer p, WonderDef w, Vec3 at, Vec3 out) {
        ServerLevel level = p.serverLevel();
        Bed bed = beds.get(p.getUUID());
        if (bed == null || bed.level != level) beds.put(p.getUUID(), bed = new Bed(level, p.getId()));
        bed.lasts = (long) (w.seconds * 20);
        Seed s = new Seed(++next, at, out, level.getGameTime());
        bed.seeds.add(s);
        if (bed.seeds.size() > Math.max(1, w.jumps)) wither(bed, bed.seeds.remove(0));
        Net.fx(level, WonderFinalsFx.SEED, p.getId(), s.id, (int) bed.lasts, 0, at, out);
        if (s.id % 2 == 0) Sfx.at(level, at.x, at.y, at.z, "wonder_plant", 0.35F, 0.9F + level.random.nextFloat() * 0.3F);
    }

    private static void wither(Bed bed, Seed s) {
        Net.fx(bed.level, WonderFinalsFx.WITHER, bed.owner, s.id, 0, 0, s.at);
    }

    /** Every flower that sees a monster shoots at it, spread over all there are; the others stay for the next time. */
    private static void harvest(ServerPlayer p, WonderDef w) {
        Bed bed = beds.get(p.getUUID());
        ServerLevel level = p.serverLevel();
        if (bed == null || bed.level != level || bed.seeds.isEmpty()) return;
        List<? extends Mob> foes = Game.waveMobs(level).stream().filter(WonderFinals::fair).toList();
        Map<Mob, Double> due = new HashMap<>();
        List<Seed> ready = new ArrayList<>(bed.seeds);
        ready.sort(Comparator.comparingDouble(s -> s.at.distanceToSqr(p.position())));
        long now = level.getGameTime();
        int n = 0;
        for (Seed s : ready) {
            Vec3 from = s.at.add(s.out.scale(0.4));
            double hurts = w.damage * (now - s.born < BLOOMS ? 0.5 : 1);
            Mob to = null;
            double best = Double.MAX_VALUE;
            for (Mob m : foes) {
                double d = WonderActs.middle(m).distanceTo(from), owed = due.getOrDefault(m, 0.0), has = m.getHealth() + m.getAbsorptionAmount();
                if (d > w.radius) continue;
                double score = d + 5 * owed / w.damage + (owed >= has ? 1000 : 0);
                if (score >= best || WonderMore.wall(level, from, WonderActs.middle(m), m).distanceToSqr(WonderActs.middle(m)) > 0.05) continue;
                best = score;
                to = m;
            }
            if (to == null) continue;
            due.merge(to, hurts, Double::sum);
            bed.seeds.remove(s);
            Mob foe = to;
            int turn = n++;
            WonderMore.after(level, 2 + turn / 2, () -> {
                Vec3 c = foe.isAlive() ? WonderActs.middle(foe) : foe.position().add(0, 1, 0);
                Net.fx(level, WonderFinalsFx.BLOOM, p.getId(), s.id, 7, (float) hurts, from, c);
                if (turn % 2 == 0) Sfx.at(level, from.x, from.y, from.z, "wonder_bloom", 0.7F, 0.85F + Math.min(0.5F, turn * 0.012F));
                strike(level, p, foe, hurts);
            });
        }
        if (n > 0) Sfx.at(level, p.getX(), p.getEyeY(), p.getZ(), "wonder_harvest", 0.9F, 1);
    }

    // ------------------------------------------------------------------ Kaleidoscope

    /** Ticks of fire for each pair of streams more. */
    static final int WINDS = 20;

    /** Where the streams go: in pairs, each the mirror of the other, turning. */
    static List<Vec3> streams(Vec3 look, int stage, double t) {
        Vec3 x = WonderActs.across(look), y = x.cross(look).normalize();
        List<Vec3> l = new ArrayList<>();
        for (int i = 0; i < stage; i++) {
            double base = i * Math.PI * 2 / Math.max(1, stage) + t * 0.045, off = 0.5 + 0.95 * Math.abs(Math.sin(t * 0.06 + i * 0.7));
            double wide = 0.09 + 0.035 * stage + 0.075 * Math.sin(t * 0.13 + i * 2.1);
            for (int s = -1; s <= 1; s += 2) {
                double a = base + s * off;
                l.add(look.add(x.scale(Math.cos(a) * wide)).add(y.scale(Math.sin(a) * wide)).normalize());
            }
        }
        return l;
    }

    private static void spin(ServerPlayer p, WonderDef w) {
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        Spin s = spins.computeIfAbsent(p.getUUID(), k -> new Spin());
        long gap = now - s.last;
        s.last = now;
        int before = (int) (s.wound / WINDS), most = Math.max(1, w.jumps);
        if (gap <= 5) s.wound = Math.min(most * WINDS, s.wound + gap);
        else s.wound = Math.max(0, s.wound - 2.0 * (gap - 5));
        int stage = Math.min(most, (int) (s.wound / WINDS));
        if (stage > before) Sfx.at(level, p.getX(), p.getEyeY(), p.getZ(), "wonder_facet", 0.9F, 0.8F + 0.2F * stage);
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        List<Vec3> at = new ArrayList<>();
        at.add(eye);
        List<Vec3> ways = new ArrayList<>(streams(look, stage, now));
        ways.add(0, look);          // the first is the gun's own bullet: only drawn
        for (int i = 0; i < ways.size(); i++) {
            Vec3 end = WonderMore.wall(level, eye, eye.add(ways.get(i).scale(w.radius)), p);
            for (Mob m : WonderMore.along(level, eye, end, 0.2)) {
                if (!fair(m)) continue;
                end = m.getBoundingBox().inflate(0.2).clip(eye, end).orElse(WonderActs.middle(m));
                if (i > 0) strike(level, p, m, w.damage);
                break;
            }
            at.add(end);
        }
        Net.fx(level, WonderFinalsFx.STREAMS, p.getId(), stage, 7, (float) (s.wound / (most * WINDS)), at.toArray(new Vec3[0]));
    }

    // ------------------------------------------------------------------ Horde Roller

    static final double SMALL = 0.55, BIG = 2.0, ROLLS = 0.42;

    private static void roll(ServerLevel level, ServerPlayer p, WonderDef w) {
        Vec3 look = p.getLookAngle(), way = new Vec3(look.x, 0, look.z);
        way = way.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, p.getYRot()) : way.normalize();
        Vec3 eye = p.getEyePosition();
        Vec3 at = WonderMore.wall(level, eye, eye.add(look.scale(1.1)), p).subtract(look.scale(0.3));
        Gum g = new Gum(++next, level, p, w, at, way);
        g.fall = Math.max(-0.5, Math.min(0.55, look.y * 0.7));
        Vec3 on = WonderActs.floor(level, p.position().add(0, 0.3, 0), 6, p);
        g.ground = on == null ? p.position() : on;
        gums.add(g);
        tell(g, false);
        Sfx.at(level, at.x, at.y, at.z, "wonder_gum", 1, 1);
    }

    private static void tell(Gum g, boolean end) {
        Net.fx(g.level, WonderFinalsFx.GUM, g.id, g.by.getId(), end ? 0 : 1, (float) g.r, g.at, g.way.scale(ROLLS).add(0, g.down ? 0 : g.fall, 0));
    }

    private static Vec3 turned(Vec3 v, double degrees) {
        double a = Math.toRadians(degrees), c = Math.cos(a), s = Math.sin(a);
        return new Vec3(v.x * c - v.z * s, 0, v.x * s + v.z * c);
    }

    /** Ground to roll on a step ahead that way, not more than a few blocks down, and no wall before it. */
    private static boolean open(Gum g, Vec3 way) {
        Vec3 ahead = g.at.add(way.scale(g.r + ROLLS + 0.3));
        Vec3 low = new Vec3(ahead.x, g.at.y - g.r + 1.2, ahead.z), here = new Vec3(g.at.x, low.y, g.at.z);
        return WonderMore.wall(g.level, here, low, g.by).distanceToSqr(low) < 1.0E-3 && WonderActs.floor(g.level, low, 5, g.by) != null;
    }

    /** True when it has popped. */
    private static boolean roll(Gum g) {
        if (g.by.isRemoved() || g.by.level() != g.level) {
            release(g);
            tell(g, true);
            return true;
        }
        g.age++;
        double big = Math.min(BIG, SMALL + 0.14 * g.stuck.size());
        g.r += (big - g.r) * 0.3;
        int most = Math.max(1, g.w.jumps);
        if (g.age > g.w.seconds * 20 || g.stuck.size() >= most && ++g.full > 12 || g.at.y < g.ground.y - 10) return pop(g);
        if (g.down) {
            // to the nearest that is still free and more or less ahead
            Mob to = null;
            double best = 160;
            for (Mob m : Game.waveMobs(g.level)) {
                double d = m.distanceToSqr(g.at);
                if (d >= best || !fair(m) || g.stuck.containsKey(m) || Math.abs(m.getY() - g.at.y + g.r) > 2.5) continue;
                // rather what is ahead; what is behind only when there is nothing else
                if (new Vec3(m.getX() - g.at.x, 0, m.getZ() - g.at.z).normalize().dot(g.way) < 0.1) d = d * 3 + 12;
                if (d >= best) continue;
                best = d;
                to = m;
            }
            if (to != null) {
                Vec3 want = new Vec3(to.getX() - g.at.x, 0, to.getZ() - g.at.z).normalize();
                double off = Math.toDegrees(Math.atan2(g.way.x * want.z - g.way.z * want.x, g.way.dot(want)));
                g.way = turned(g.way, Math.max(-13, Math.min(13, off)));
            }
            if (!open(g, g.way)) {
                // the edge of the island, or a wall: another way, the smallest turn first
                Vec3 way = null;
                for (int d : new int[] {35, -35, 70, -70, 110, -110, 145, -145, 180}) {
                    if (!open(g, turned(g.way, d))) continue;
                    way = turned(g.way, d);
                    if (Math.abs(d) > 60) g.turns++;
                    break;
                }
                if (way == null || g.turns > 6) return pop(g);
                g.way = way;
            }
        }
        Vec3 to = g.at.add(g.way.scale(ROLLS));
        // in the air it stops at a wall and drops
        if (!g.down && WonderMore.wall(g.level, g.at, to.add(g.way.scale(0.4)), g.by).distanceToSqr(to.add(g.way.scale(0.4))) > 1.0E-3) to = g.at;
        g.fall = Math.max(-0.9, g.fall - 0.055);
        double foot = to.y - g.r;
        Vec3 from = new Vec3(to.x, g.down ? foot + 1.2 : to.y, to.z), on = WonderActs.floor(g.level, from, from.y - foot + Math.max(0.05, -g.fall), g.by);
        if (on != null && (g.fall <= 0 || on.y > foot)) {
            // a step up is climbed in a few ticks
            to = new Vec3(to.x, on.y > foot + 0.3 && g.down ? to.y + Math.min(0.35, on.y - foot) : on.y + g.r, to.z);
            g.down = true;
            g.fall = 0;
            g.ground = on;
        } else {
            to = to.add(0, g.fall, 0);
            if (g.fall < -0.15) g.down = false;
        }
        g.at = to;
        for (Mob m : Game.waveMobs(g.level)) {
            if (!fair(m) || g.stuck.containsKey(m) || m.getBoundingBox().distanceToSqr(g.at) > (g.r + 0.3) * (g.r + 0.3)) continue;
            if (WonderMore.boss(m)) return pop(g);
            if (m.getBbWidth() > 1.7 || m.isNoAi() || m.isPassenger() || m.isVehicle() || g.stuck.size() >= most) continue;
            Vec3 d = WonderActs.middle(m).subtract(g.at);
            g.stuck.put(m, d.lengthSqr() < 1.0E-3 ? g.way : d.normalize());
            m.getNavigation().stop();
            m.getPersistentData().putBoolean(WonderActs.STILL, true);       // should the game be closed meanwhile (WonderActs)
            m.setNoAi(true);
            m.noPhysics = true;
            Net.fx(g.level, WonderFinalsFx.STUCK, g.id, m.getId(), g.stuck.size(), 0, g.at, d);
            Sfx.at(g.level, g.at.x, g.at.y, g.at.z, "wonder_stick", 0.8F, 0.8F + 0.06F * g.stuck.size());
            strike(g.level, g.by, m, 3);
        }
        carry(g);
        if (g.age % 2 == 0) tell(g, false);
        return false;
    }

    private static void carry(Gum g) {
        g.stuck.keySet().removeIf(m -> !m.isAlive() || m.level() != g.level);
        Vec3 axis = new Vec3(g.way.z, 0, -g.way.x);
        double a = ROLLS / g.r, c = Math.cos(a), s = Math.sin(a);
        for (Map.Entry<Mob, Vec3> e : g.stuck.entrySet()) {
            Vec3 d = e.getValue();
            d = d.scale(c).add(axis.cross(d).scale(s)).add(axis.scale(axis.dot(d) * (1 - c)));
            e.setValue(d);
            Mob m = e.getKey();
            Vec3 at = g.at.add(d.scale(g.r));
            m.setPos(at.x, at.y - m.getBbHeight() / 2, at.z);
            m.setDeltaMovement(Vec3.ZERO);
            m.fallDistance = 0;
        }
    }

    /** They stand on the ground again, about where it stopped. */
    private static void release(Gum g) {
        Vec3 base = WonderActs.floor(g.level, g.at, g.r + 3, g.by);
        if (base == null) base = g.ground;
        int i = 0;
        for (Mob m : g.stuck.keySet()) {
            m.getPersistentData().remove(WonderActs.STILL);
            m.noPhysics = false;
            if (!m.isAlive()) continue;
            m.setNoAi(false);
            double a = i++ * 2.4, r = 0.35 * Math.sqrt(i);
            Vec3 to = base.add(Math.cos(a) * r, 0.05, Math.sin(a) * r), on = WonderActs.floor(g.level, to.add(0, 0.8, 0), 2.5, m);
            Vec3 at = on == null || !g.level.noCollision(m, m.getDimensions(m.getPose()).makeBoundingBox(on.add(0, 0.02, 0))) ? base : on;
            m.teleportTo(at.x, at.y + 0.02, at.z);
        }
    }

    private static boolean pop(Gum g) {
        List<Mob> held = List.copyOf(g.stuck.keySet());
        release(g);
        g.stuck.clear();
        tell(g, true);
        double wide = g.w.radius + g.r, hurts = g.w.damage + 7 * held.size();
        Net.fx(g.level, WonderFinalsFx.POP, g.id, g.by.getId(), 16, (float) wide, g.at);
        Sfx.at(g.level, g.at.x, g.at.y, g.at.z, "wonder_gumpop", 1, (float) (1.15 - 0.2 * (g.r - SMALL)));
        for (Mob m : held) strike(g.level, g.by, m, hurts);
        for (Mob m : Game.waveMobs(g.level)) {
            double d = Math.sqrt(m.getBoundingBox().distanceToSqr(g.at));
            if (d >= wide || !fair(m) || held.contains(m)) continue;
            strike(g.level, g.by, m, hurts * (1 - 0.5 * d / wide));
            // what is left of it sticks to their feet
            if (m.isAlive()) m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2, false, false));
        }
        return true;
    }

    // ------------------------------------------------------------------ Black Hole

    static final double DRIFTS = 0.42;

    private static void open(ServerLevel level, ServerPlayer p, WonderDef w) {
        Vec3 look = p.getLookAngle(), eye = p.getEyePosition();
        Vec3 at = WonderMore.wall(level, eye, eye.add(look.scale(0.9)), p).subtract(look.scale(0.1));
        List<Orb> mine = orbs.stream().filter(o -> o.by == p).toList();
        if (mine.size() >= 12) mine.get(0).age = 10000;
        Orb o = new Orb(++next, level, p, w, at, look.scale(DRIFTS));
        orbs.add(o);
        Net.fx(level, WonderFinalsFx.ORB, o.id, p.getId(), (int) (w.seconds * 20), (float) w.radius, at, o.going);
        Sfx.at(level, at.x, at.y, at.z, "wonder_orb", 0.8F, 0.92F + level.random.nextFloat() * 0.12F);
    }

    /** A Black Hole Grenade (0.163.0): the dark ball opens where it went off and stays there. */
    static void holeAt(ServerPlayer p, WonderDef w, Vec3 at) {
        ServerLevel level = p.serverLevel();
        Orb o = new Orb(++next, level, p, w, at, Vec3.ZERO);
        orbs.add(o);
        Net.fx(level, WonderFinalsFx.ORB, o.id, p.getId(), (int) (w.seconds * 20), (float) w.radius, at, o.going);
        Sfx.at(level, at.x, at.y, at.z, "wonder_orb", 0.9F, 0.8F);
    }

    /** True when it has closed. */
    private static boolean drift(Orb o) {
        if (o.by.isRemoved() || o.by.level() != o.level) return shut(o, false);
        Vec3 to = o.at.add(o.going), end = WonderMore.wall(o.level, o.at, to, o.by);
        boolean wall = end.distanceToSqr(to) > 1.0E-4;
        o.at = end;
        double r = o.w.radius;
        for (Mob m : Game.waveMobs(o.level)) {
            if (!fair(m) || m.isNoAi()) continue;
            Vec3 c = WonderActs.middle(m), pull = o.at.add(o.going.scale(2)).subtract(c);
            double d = pull.length();
            if (d < r + m.getBbWidth() / 2 && !WonderMore.boss(m)) {
                Vec3 v = m.getDeltaMovement().multiply(0.7, 1, 0.7).add(pull.scale(1 / Math.max(0.3, d)).multiply(1, 0, 1).scale(0.17 * (1.25 - d / (r + 1))));
                double fast = Math.sqrt(v.x * v.x + v.z * v.z);
                if (fast > 0.5) v = v.multiply(0.5 / fast, 1, 0.5 / fast);
                // never over the edge, nor so near it that the crowd shoves one off
                double far = Math.max(3, 1.4 / Math.max(0.01, Math.min(0.5, fast)));
                Vec3 next = m.position().add(v.x * far, 0.6, v.z * far);
                if (WonderActs.floor(o.level, next, 5, m) == null && WonderActs.floor(o.level, next.add(0, 0.6, 0), 5, m) == null) v = new Vec3(0, v.y, 0);
                if (m.onGround() && pull.y > 0.2 && d < 2) v = v.add(0, 0.12, 0);
                m.setDeltaMovement(v);
                m.hurtMarked = true;
            }
            if (o.age >= o.hit.getOrDefault(m, -1000) + 12 && m.getBoundingBox().inflate(0.45).contains(o.at)) {
                o.hit.put(m, o.age);
                strike(o.level, o.by, m, o.w.damage);
            }
        }
        return (wall || ++o.age > o.w.seconds * 20) && shut(o, true);
    }

    private static boolean shut(Orb o, boolean hurts) {
        Net.fx(o.level, WonderFinalsFx.SHUT, o.id, o.by.getId(), 10, 2.2F, o.at);
        if (!hurts) return true;
        Sfx.at(o.level, o.at.x, o.at.y, o.at.z, "wonder_collapse", 0.7F, 0.9F + o.level.random.nextFloat() * 0.2F);
        for (Mob m : Game.waveMobs(o.level)) if (fair(m) && m.getBoundingBox().distanceToSqr(o.at) < 2.2 * 2.2) strike(o.level, o.by, m, o.w.damage * o.w.fraction);
        return true;
    }

    // ------------------------------------------------------------------ Faultline

    /** Blocks between two points of a rupture, and the ticks it takes from one to the next is one. */
    static final double STEP = 0.7;

    private static void split(ServerPlayer p, WonderDef w, Vec3 at) {
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        Long last = lastRift.get(p.getUUID());
        if (last != null && now - last < 3) return;         // the bullet goes through several: one rupture a shot
        Vec3 look = p.getLookAngle(), way = new Vec3(look.x, 0, look.z);
        way = way.lengthSqr() < 1.0E-3 ? Vec3.directionFromRotation(0, p.getYRot()) : way.normalize();
        Vec3 on = WonderActs.floor(level, at.add(0, 0.2, 0), 8, p);
        if (on == null) return;
        lastRift.put(p.getUUID(), now);
        int n = Math.max(3, (int) (w.radius / STEP));
        List<Vec3> path = path(level, p, on, way, n, now);
        // against a wall it runs along it
        if (path.size() < 6) for (int d : new int[] {90, -90, 45, -45}) {
            List<Vec3> other = path(level, p, on, turned(way, d), n, now);
            if (other.size() > path.size()) path = other;
        }
        if (path.size() < 2) return;
        List<Rift> mine = rifts.stream().filter(r -> r.by == p).toList();
        if (mine.size() >= 4) mine.get(0).age = 100000;
        rifts.add(new Rift(level, p, w, path));
        Net.fx(level, WonderFinalsFx.RIFT, ++next, p.getId(), path.size() + (int) (w.seconds * 20), 0, path.toArray(new Vec3[0]));
        Sfx.at(level, on.x, on.y, on.z, "wonder_rupture", 1, 0.95F + level.random.nextFloat() * 0.1F);
    }

    private static List<Vec3> path(ServerLevel level, ServerPlayer p, Vec3 on, Vec3 way, int n, long seed) {
        List<Vec3> l = new ArrayList<>();
        l.add(on);
        for (int i = 1; i < n; i++) {
            Vec3 was = l.get(l.size() - 1), d = turned(way, 26 * Math.sin(i * 1.9 + seed) + 10 * Math.sin(i * 0.6 + seed * 0.7));
            Vec3 high = was.add(0, 1.2, 0), to = high.add(d.scale(STEP));
            if (WonderMore.wall(level, high, to, p).distanceToSqr(to) > 1.0E-3) break;
            Vec3 down = WonderActs.floor(level, to, 3.4, p);
            if (down == null) break;            // the edge
            l.add(down);
        }
        return l;
    }

    /** True when the ground has closed again. */
    private static boolean run(Rift r) {
        if (r.age >= r.path.size() + r.w.seconds * 20 || r.by.isRemoved() || r.by.level() != r.level) return true;
        int i = r.age++, last = r.path.size() - 1;
        if (i <= last) {
            Vec3 at = r.path.get(i);
            boolean end = i == last;
            double wide = end ? 2.4 : 1.25;
            for (Mob m : Game.waveMobs(r.level)) {
                if (!fair(m) || r.hit.contains(m) || Math.abs(m.getY() - at.y) > 1.8) continue;
                double x = m.getX() - at.x, z = m.getZ() - at.z, d = Math.max(0, Math.sqrt(x * x + z * z) - m.getBbWidth() / 2);
                if (d > wide) continue;
                r.hit.add(m);
                strike(r.level, r.by, m, r.w.damage);
                if (!m.isAlive() || WonderMore.boss(m) || m.isNoAi()) continue;
                m.setDeltaMovement(0, 0.52, 0);
                m.hurtMarked = true;
            }
            if (i % 4 == 2 || end) Sfx.at(r.level, at.x, at.y, at.z, end ? "wonder_upheaval" : "wonder_rumble", end ? 1 : 0.6F, 0.85F + r.level.random.nextFloat() * 0.25F);
            return false;
        }
        if (r.age % 10 != 0) return false;
        for (Mob m : Game.waveMobs(r.level)) {
            if (!fair(m)) continue;
            for (Vec3 at : r.path) {
                double x = m.getX() - at.x, z = m.getZ() - at.z;
                if (x * x + z * z > 0.8 || Math.abs(m.getY() - at.y) > 0.7) continue;
                m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 2, false, false));
                strike(r.level, r.by, m, r.w.damage * r.w.fraction);
                break;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ Exit Wound

    private static Method operator, bolting;

    private static boolean bolts(ServerPlayer p) {
        try {
            if (operator == null) {
                Class<?> c = Class.forName("com.tacz.guns.api.entity.IGunOperator");
                bolting = c.getMethod("getSynIsBolting");
                operator = c.getMethod("fromLivingEntity", LivingEntity.class);
            }
            return (boolean) bolting.invoke(operator.invoke(null, p));
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }

    private static void bolt(ServerPlayer p, WonderDef w) {
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        if (!p.isShiftKeyDown()) {
            Door d = doors.get(p.getUUID());
            if (d == null || d.level != level) return;
            d.shot = now;
            d.bolts = false;
            return;
        }
        Vec3 eye = p.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(w.radius)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 at = hit.getType() == HitResult.Type.MISS ? null : safe(level, p, hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(hit.getDirection() == Direction.UP ? 0.05 : 0.55)));
        if (at == null) {
            p.displayClientMessage(Component.literal("No safe ground there").withStyle(ChatFormatting.RED), true);
            Sfx.to(p, "wonder_noexit", 0.7F, 1);
            return;
        }
        doors.put(p.getUUID(), new Door(level, at, w, now + (long) (w.seconds * 20)));
        Net.fx(level, WonderFinalsFx.DOOR, p.getId(), 0, (int) (w.seconds * 20), 0, p.position(), at);
        Sfx.at(level, at.x, at.y + 1, at.z, "wonder_door", 1, 1);
        Sfx.to(p, "wonder_door", 0.7F, 1.1F);
    }

    /** Room to stand on something firm that does not hurt, in the middle of a block, near there; or null. */
    private static Vec3 safe(ServerLevel level, ServerPlayer p, Vec3 near) {
        Vec3 best = null;
        double least = Double.MAX_VALUE;
        BlockPos b = BlockPos.containing(near);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int up = 1; up >= -1; up--) {
            Vec3 on = WonderActs.floor(level, new Vec3(b.getX() + x + 0.5, near.y + up + 0.3, b.getZ() + z + 0.5), 2.2, p);
            if (on == null || !firm(level, p, on)) continue;
            double d = on.distanceTo(near);
            // rather not right beside a drop
            for (Direction s : Direction.Plane.HORIZONTAL) if (WonderActs.floor(level, on.add(s.getStepX(), 0.7, s.getStepZ()), 4, p) == null) d += 0.6;
            if (d >= least || WonderMore.wall(level, near.add(0, 0.3, 0), on.add(0, 1, 0), p).distanceToSqr(on.add(0, 1, 0)) > 0.01) continue;
            least = d;
            best = on;
        }
        return best;
    }

    private static boolean firm(ServerLevel level, ServerPlayer p, Vec3 on) {
        if (!level.getWorldBorder().isWithinBounds(on.x, on.z) || !level.noCollision(p, p.getDimensions(Pose.STANDING).makeBoundingBox(on.add(0, 0.01, 0)))) return false;
        BlockPos feet = BlockPos.containing(on.x, on.y + 0.05, on.z), under = BlockPos.containing(on.x, on.y - 0.05, on.z);
        BlockState s = level.getBlockState(under);
        if (s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.CACTUS) || s.is(BlockTags.CAMPFIRES) || s.is(BlockTags.LEAVES)) return false;
        for (BlockPos at : List.of(feet, feet.above())) {
            BlockState in = level.getBlockState(at);
            if (!in.getFluidState().isEmpty() || in.is(BlockTags.FIRE) || in.is(BlockTags.PORTALS) || in.is(Blocks.SWEET_BERRY_BUSH) || in.is(Blocks.WITHER_ROSE) || in.is(BlockTags.CAMPFIRES)) return false;
        }
        return true;
    }

    /** True when this way out is no more. */
    private static boolean wait(MinecraftServer server, UUID id, Door d) {
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        long now = d.level.getGameTime();
        if (p == null) return true;
        if (!p.isAlive() || p.isSpectator() || p.level() != d.level || now >= d.until && d.shot < 0) {
            Net.fx(d.level, WonderFinalsFx.DOOR, p.getId(), 0, 0, 0, p.position(), d.at);
            return true;
        }
        if (d.shot < 0) return false;
        if (Wonders.of(p.getMainHandItem()) != d.w) {        // put away before the bolt was worked: not this time
            d.shot = -1;
            return false;
        }
        boolean moves = bolts(p);
        d.bolts |= moves;
        // the last round of a magazine has no bolt to wait for
        if (moves || !d.bolts && now - d.shot < 30) return false;
        leave(p, d);
        return true;
    }

    private static void leave(ServerPlayer p, Door d) {
        ServerLevel level = d.level;
        GameState.RunPlayer rp = GameState.get(level.getServer()).players.get(p.getUUID());
        Vec3 from = p.position(), to = p.isPassenger() || rp != null && rp.downed ? null : safe(level, p, d.at.add(0, 0.05, 0));
        Net.fx(level, WonderFinalsFx.DOOR, p.getId(), 0, 0, 0, from, d.at);
        if (to == null) {
            Sfx.to(p, "wonder_noexit", 0.7F, 1);
            return;
        }
        p.teleportTo(level, to.x, to.y, to.z, p.getYRot(), p.getXRot());
        p.setDeltaMovement(Vec3.ZERO);
        p.hurtMarked = true;
        p.fallDistance = 0;
        p.invulnerableTime = 20;
        Net.fx(level, WonderFinalsFx.LEAVE, p.getId(), 0, 22, (float) d.w.fraction * 10, from, to);
        Sfx.at(level, from.x, from.y + 1, from.z, "wonder_exit", 1, 1);
        Sfx.at(level, to.x, to.y + 1, to.z, "wonder_exit", 1, 1.12F);
        // the wound it leaves behind
        double r = d.w.fraction * 10;
        for (Mob m : Game.waveMobs(level)) {
            double far = Math.sqrt(m.getBoundingBox().distanceToSqr(from.add(0, 1, 0)));
            if (far < r && fair(m)) strike(level, p, m, d.w.damage * (1 - 0.4 * far / r));
        }
        for (int i = 0; i < 10; i++) WonderMore.after(level, i, () -> WonderActs.push(level, to, 2.2, 1.9));
    }

    // ------------------------------------------------------------------ each tick

    private static void tick(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) Weapons.belt(p.getMainHandItem());
        if (!beds.isEmpty()) beds.entrySet().removeIf(e -> {
            Bed bed = e.getValue();
            long now = bed.level.getGameTime();
            boolean gone = server.getPlayerList().getPlayer(e.getKey()) == null;
            bed.seeds.removeIf(s -> {
                if (!gone && now - s.born < bed.lasts) return false;
                wither(bed, s);
                return true;
            });
            return gone;
        });
        if (!gums.isEmpty()) for (Gum g : List.copyOf(gums)) if (roll(g)) gums.remove(g);
        if (!orbs.isEmpty()) for (Orb o : List.copyOf(orbs)) if (drift(o)) orbs.remove(o);
        if (!rifts.isEmpty()) for (Rift r : List.copyOf(rifts)) if (run(r)) rifts.remove(r);
        if (!doors.isEmpty()) doors.entrySet().removeIf(e -> wait(server, e.getKey(), e.getValue()));
        if (server.getTickCount() % 200 == 0) for (Map<UUID, ?> m : List.<Map<UUID, ?>>of(spins, lastRift)) m.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
    }
}
