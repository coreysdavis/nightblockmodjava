package dev.nightblock;

import dev.nightblock.NbConfig.WonderDef;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Eclipse weapons, the sixth set; WonderActsFx draws what they do:
 *   glass    Glassmaker (G3): hits turn a monster to glass until a core shows; whoever hits that, with anything, shatters it
 *   debt     Debt Collector (Mk 14): shots do little and are written down; reloading collects it all, with interest
 *   strings  Marionette (M700): a shot hangs a monster on strings over the spot; hit one puppet and the others jerk too
 *   sentry   Sentry Box (RPK): reloading puts the rounds that were left into a toy guard in his box
 *   blocks   Block Party (M320): a round of toy blocks that stands as a dancing wall, then bursts
 *   stasis   Stasis (AWP): an aimed hit holds everything near it still, each until it is hurt
 */
final class WonderActs {
    private WonderActs() {}

    private static final class Glass {
        int coats, cracks;
        long until, shown = -1, seen = -1;
        UUID by;
        WonderDef w;
    }

    private static final class Bill {
        final Mob m;
        double sum;
        int shots;
        long since;
        Vec3 at;
        Bill(Mob m, long now) { this.m = m; since = now; at = m.position(); }
    }

    private static final class Puppet {
        final Mob m;
        final UUID by;
        final Vec3 home;
        final WonderDef w;
        long until;
        Puppet(Mob m, UUID by, WonderDef w, long until) { this.m = m; this.by = by; this.w = w; this.until = until; home = m.position(); }
    }

    private static final class Box {
        final int id;
        final ServerLevel level;
        final Vec3 at;
        final UUID by;
        final WonderDef w;
        final long until;
        int rounds;
        long next;
        Box(int id, ServerLevel level, Vec3 at, UUID by, WonderDef w, int rounds, long now) {
            this.id = id; this.level = level; this.at = at; this.by = by; this.w = w; this.rounds = rounds; until = now + (long) (w.seconds * 20); next = now + UNFOLDS;
        }
    }

    private static final class Lob {
        final int id;
        final ServerLevel level;
        final UUID by;
        final WonderDef w;
        Vec3 at, going;
        final Vec3 way;
        int age;
        Lob(int id, ServerLevel level, UUID by, WonderDef w, Vec3 at, Vec3 going, Vec3 way) { this.id = id; this.level = level; this.by = by; this.w = w; this.at = at; this.going = going; this.way = way; }
    }

    private static final class Wall {
        final int id;
        final ServerLevel level;
        final UUID by;
        final WonderDef w;
        final List<Vec3> blocks;
        final long born;
        long until;
        int burst;
        Wall(int id, ServerLevel level, UUID by, WonderDef w, List<Vec3> blocks, long now) {
            this.id = id; this.level = level; this.by = by; this.w = w; this.blocks = blocks; born = now; until = now + (long) (w.seconds * 20);
        }
    }

    private static final class Held {
        final Mob m;
        final Vec3 at;
        final boolean was;
        final long since, until;
        boolean freed;
        Held(Mob m, long since, long until) { this.m = m; at = m.position(); was = m.isNoAi(); this.since = since; this.until = until; }
    }

    private static final Map<Mob, Glass> glass = new HashMap<>();
    private static final Map<UUID, Map<Mob, Bill>> bills = new HashMap<>();
    private static final Map<Mob, Puppet> puppets = new HashMap<>();
    private static final List<Box> boxes = new ArrayList<>();
    private static final List<Lob> lobs = new ArrayList<>();
    private static final List<Wall> walls = new ArrayList<>();
    private static final Map<Mob, Held> held = new HashMap<>();
    private static final Map<UUID, Long> lastCell = new HashMap<>();
    private static int next;
    /** On a monster that stands still because of Stasis: should the game be closed meanwhile, it moves again when it is loaded. */
    static final String STILL = "NbStasis";

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) tick(e.getServer());
        });
        MinecraftForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> {
            for (Held h : held.values()) wake(h);
        });
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            for (Map<?, ?> m : List.of(glass, bills, puppets, held, lastCell)) m.clear();
            for (List<?> l : List.of(boxes, lobs, walls)) l.clear();
        });
        MinecraftForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (!e.getLevel().isClientSide && e.getEntity() instanceof Mob m && !held.containsKey(m) && m.getPersistentData().getBoolean(STILL)) {
                m.getPersistentData().remove(STILL);
                m.setNoAi(false);
            }
        });
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingDamageEvent.class, WonderActs::hurt);
    }

    // ------------------------------------------------------------------ what the guns report

    /** True: the bullet is not to be, the weapon does something else with it. */
    static boolean takes(ServerLevel level, ServerPlayer p, WonderDef w, Projectile b) {
        if (!w.effect.equals("blocks")) return WonderFinals.takes(level, p, w);
        lob(level, p, w);
        return true;
    }

    static void struck(ServerPlayer p, WonderDef w, Mob m) {
        switch (w.effect) {
            case "glass" -> coat(p, w, m, 1);
            case "debt" -> write(p, w, m);
            case "strings" -> hang(p, w, m);
            case "stasis" -> hold(p, w, m);
            default -> WonderFinals.struck(p, w, m);
        }
    }

    static void reloaded(ServerPlayer p, ItemStack gun, WonderDef w) {
        switch (w.effect) {
            case "debt" -> collect(p, w);
            case "sentry" -> post(p, gun, w);
            default -> WonderFinals.reloaded(p, w);
        }
    }

    /** Somebody or something hurt it: what is glass may break, what is held is let go. */
    private static void hurt(LivingDamageEvent e) {
        if (glass.isEmpty() && held.isEmpty() || e.getAmount() <= 0 || !(e.getEntity() instanceof Mob m)) return;
        Held h = held.get(m);
        if (h != null && m.level().getGameTime() > h.since) h.freed = true;
        Glass g = glass.get(m);
        if (g == null || g.w == null || g.coats < need(g.w) || !(e.getSource().getEntity() instanceof ServerPlayer p) || !(m.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        if (now <= g.shown || now == g.seen) return;        // the hit that brought it out; or the other half of the same bullet
        g.seen = now;
        boolean clean = p.distanceToSqr(m) < 9 || near(p.getEyePosition(), p.getLookAngle(), core(m)) < 0.5 || ++g.cracks >= 3;
        WonderMore.after(level, 0, () -> {
            if (glass.get(m) != g) return;
            if (clean || !m.isAlive()) shatter(level, p, m, g);
            else {
                Vec3 c = core(m);
                Net.fx(level, WonderActsFx.CRACK, m.getId(), g.cracks, 8, 0, c);
                Sfx.at(level, c.x, c.y, c.z, "wonder_crack", 0.7F, 0.9F + 0.15F * g.cracks);
                Wonders.strike(level, p, m, (float) (g.w.damage * 0.2));
            }
        });
    }

    private static void strike(ServerLevel level, UUID by, Mob m, double damage) {
        ServerPlayer p = level.getServer().getPlayerList().getPlayer(by);
        if (p != null && m.isAlive() && m.level() == level) Wonders.strike(level, p, m, (float) damage);
    }

    static Vec3 middle(Entity m) {
        return m.getBoundingBox().getCenter();
    }

    static Vec3 across(Vec3 look) {
        Vec3 s = new Vec3(-look.z, 0, look.x);
        return s.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : s.normalize();
    }

    /** The ground at most that far below, or null. */
    static Vec3 floor(ServerLevel level, Vec3 at, double deep, Entity by) {
        BlockHitResult hit = level.clip(new ClipContext(at, at.add(0, -deep, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, by));
        return hit.getType() == HitResult.Type.MISS || hit.isInside() ? null : hit.getLocation();
    }

    // ------------------------------------------------------------------ Glassmaker

    private static int need(WonderDef w) {
        return Math.max(1, w.jumps);
    }

    static Vec3 core(Entity m) {
        return m.position().add(0, m.getBbHeight() * 0.62, 0);
    }

    /** How far a line of sight passes from a point. */
    private static double near(Vec3 eye, Vec3 look, Vec3 at) {
        Vec3 to = at.subtract(eye);
        double along = to.dot(look);
        return along <= 0 ? 1000 : to.subtract(look.scale(along)).length();
    }

    private static void coat(ServerPlayer p, WonderDef w, Mob m, int coats) {
        if (!m.isAlive() || WonderTricks.turned(m)) return;
        ServerLevel level = p.serverLevel();
        Glass g = glass.computeIfAbsent(m, k -> new Glass());
        long now = level.getGameTime();
        if (g.coats >= need(w)) return;
        g.coats = Math.min(need(w), g.coats + coats);
        g.by = p.getUUID();
        g.w = w;
        g.until = now + (long) (w.seconds * 20);
        boolean out = g.coats >= need(w);
        if (out) g.shown = now;
        Vec3 c = core(m);
        Net.fx(level, WonderActsFx.GLASS, m.getId(), p.getId(), (int) (w.seconds * 20), g.coats / (float) need(w), m.position());
        Sfx.at(level, c.x, c.y, c.z, out ? "wonder_brittle" : "wonder_glaze", out ? 0.9F : 0.6F, out ? 1 : 0.85F + 0.12F * g.coats);
    }

    private static void shatter(ServerLevel level, ServerPlayer p, Mob m, Glass g) {
        glass.remove(m);
        Vec3 c = core(m);
        Net.fx(level, WonderActsFx.SHATTER, m.getId(), p.getId(), 14, (float) g.w.radius, c);
        Sfx.at(level, c.x, c.y, c.z, "wonder_glassbreak", 1, 0.95F + level.random.nextFloat() * 0.1F);
        if (m.isAlive()) Wonders.strike(level, p, m, (float) g.w.damage);
        ServerPlayer maker = level.getServer().getPlayerList().getPlayer(g.by);
        for (Mob o : Game.waveMobs(level)) {
            double d = Math.sqrt(o.getBoundingBox().distanceToSqr(c));
            if (o == m || d >= g.w.radius || WonderTricks.turned(o)) continue;
            Wonders.strike(level, p, o, (float) (g.w.damage * g.w.fraction * (1 - 0.4 * d / g.w.radius)));
            // the splinters stick: the next ones are half made
            if (maker != null) coat(maker, g.w, o, 1);
        }
    }

    // ------------------------------------------------------------------ Debt Collector

    /** Interest stops there. */
    static final double MOST_INTEREST = 0.6;

    static double owed(double sum, double ticks, double rate) {
        return sum * (1 + Math.min(MOST_INTEREST, rate * ticks / 20));
    }

    private static void write(ServerPlayer p, WonderDef w, Mob m) {
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        Map<Mob, Bill> mine = bills.computeIfAbsent(p.getUUID(), k -> new HashMap<>());
        Bill b = mine.computeIfAbsent(m, k -> new Bill(m, now));
        b.sum += w.damage;
        b.shots++;
        tell(level, p, w, b);
        Sfx.to(p, "wonder_ledger", 0.6F, 0.9F + 0.05F * Math.min(8, b.shots));
    }

    private static void tell(ServerLevel level, ServerPlayer p, WonderDef w, Bill b) {
        Net.fx(level, WonderActsFx.BILL, b.m.getId(), p.getId(), (int) (level.getGameTime() - b.since), (float) (b.sum * Game.keepUpNow()), b.m.position(), new Vec3(w.fraction, b.shots, 0));
    }

    private static void collect(ServerPlayer p, WonderDef w) {
        Map<Mob, Bill> mine = bills.remove(p.getUUID());
        if (mine == null || mine.isEmpty()) return;
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        List<Bill> all = new ArrayList<>(mine.values());
        all.sort(Comparator.comparingDouble(b -> b.m.distanceToSqr(p)));
        Sfx.at(level, p.getX(), p.getEyeY(), p.getZ(), "wonder_collect", 0.9F, 1);
        int i = 0;
        for (Bill b : all) {
            double sum = owed(b.sum, now - b.since, w.fraction);
            WonderMore.after(level, 3 + 2 * i++, () -> settle(level, p.getUUID(), w, b.m, b.at, sum, 0));
        }
    }

    /** What is more than it can pay goes to the next of kin. */
    private static void settle(ServerLevel level, UUID by, WonderDef w, Mob m, Vec3 last, double sum, int kin) {
        boolean there = m.isAlive() && m.level() == level && !WonderTricks.turned(m);
        double rest = sum;
        Vec3 at = there ? middle(m) : last.add(0, 1, 0);
        if (there) {
            Net.fx(level, WonderActsFx.PAID, m.getId(), kin, 20, (float) (sum * Game.keepUpNow()), at.add(0, m.getBbHeight() * 0.5 + 0.5, 0));
            Sfx.at(level, at.x, at.y, at.z, "wonder_stamp", 1, 0.95F + 0.08F * kin);
            rest = Math.max(0, sum - (m.getHealth() + m.getAbsorptionAmount()) / Game.keepUpNow());
            strike(level, by, m, sum);
            if (m.isAlive()) return;
        }
        if (rest < 5 || kin >= Math.max(0, w.jumps)) return;
        Mob heir = null;
        double best = w.radius * w.radius;
        for (Mob o : Game.waveMobs(level)) {
            double d = o.distanceToSqr(at);
            if (o != m && d < best && !WonderTricks.turned(o)) {
                best = d;
                heir = o;
            }
        }
        if (heir == null) return;
        Mob to = heir;
        double left = rest;
        Net.fx(level, WonderActsFx.HEIR, m.getId(), to.getId(), 8, 0, at, middle(to));
        WonderMore.after(level, 6, () -> settle(level, by, w, to, to.position(), left, kin + 1));
    }

    // ------------------------------------------------------------------ Marionette

    private static final double SLACK = 1.3;

    /** A Marionette Grenade (0.170.0): the monsters round where it went off are strung up. */
    static void stringsOn(ServerPlayer p, WonderDef w, Mob m) {
        hang(p, w, m);
    }

    /** A Block Party Grenade (0.170.0): the dancing wall stands where it went off, across the way it was thrown. */
    static void partyAt(ServerPlayer p, WonderDef w, Vec3 at, Vec3 way) {
        ServerLevel level = p.serverLevel();
        Vec3 flat = new Vec3(way.x, 0, way.z);
        flat = flat.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, p.getYRot()) : flat.normalize();
        build(new Lob(++next, level, p.getUUID(), w, at, Vec3.ZERO, flat), at.add(0, 0.3, 0), p);
    }

    private static void hang(ServerPlayer p, WonderDef w, Mob m) {
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        Puppet had = puppets.get(m);
        // all on the same hand: what one feels the others feel
        if (had != null) for (Puppet o : puppets.values()) {
            if (o == had || !o.by.equals(had.by) || o.m.level() != level || !o.m.isAlive()) continue;
            Net.fx(level, WonderActsFx.JERK, o.m.getId(), m.getId(), 8, 0, middle(o.m));
            WonderMore.after(level, 1, () -> {
                if (o.m.onGround()) o.m.setDeltaMovement(0, 0.32, 0);
                strike(level, p.getUUID(), o.m, w.damage * w.fraction);
            });
        }
        if (!m.isAlive() || WonderTricks.turned(m)) return;
        Vec3 c = middle(m);
        if (had != null) {
            had.until = now + (long) (w.seconds * 20);
            Net.fx(level, WonderActsFx.STRINGS, m.getId(), p.getId(), (int) (w.seconds * 20), 1, had.home);
            Net.fx(level, WonderActsFx.JERK, m.getId(), m.getId(), 8, 0, c);
            Sfx.at(level, c.x, c.y, c.z, "wonder_twang", 0.7F, 1.2F);
            return;
        }
        if (WonderMore.boss(m)) {
            // too heavy for strings: they only hinder it
            m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1, false, false));
            return;
        }
        List<Puppet> mine = puppets.values().stream().filter(o -> o.by.equals(p.getUUID())).sorted(Comparator.comparingLong(o -> o.until)).toList();
        if (mine.size() >= Math.max(1, w.jumps)) cut(mine.get(0));
        puppets.put(m, new Puppet(m, p.getUUID(), w, now + (long) (w.seconds * 20)));
        Net.fx(level, WonderActsFx.STRINGS, m.getId(), p.getId(), (int) (w.seconds * 20), 0, m.position());
        Sfx.at(level, c.x, c.y, c.z, "wonder_strings", 0.9F, 0.95F + level.random.nextFloat() * 0.1F);
    }

    private static void cut(Puppet o) {
        puppets.remove(o.m);
        if (o.m.level() instanceof ServerLevel level) {
            Net.fx(level, WonderActsFx.STRINGS, o.m.getId(), 0, 0, 0, o.m.position());
            Sfx.at(level, o.m.getX(), o.m.getY() + 2, o.m.getZ(), "wonder_snip", 0.5F, 1);
        }
    }

    private static void pull(Puppet o, long now) {
        double x = o.home.x - o.m.getX(), y = o.home.y - o.m.getY(), z = o.home.z - o.m.getZ(), flat = Math.sqrt(x * x + z * z);
        // gone by some power of its own: the strings are torn
        if (!o.m.isAlive() || now >= o.until || flat > 9 || Math.abs(y) > 9) {
            cut(o);
            return;
        }
        if (flat <= SLACK) return;
        o.m.getNavigation().stop();
        double hard = Math.min(0.45, 0.12 + (flat - SLACK) * 0.35);
        Vec3 v = o.m.getDeltaMovement();
        o.m.setDeltaMovement(x / flat * hard, v.y, z / flat * hard);
        o.m.hurtMarked = true;
    }

    // ------------------------------------------------------------------ Sentry Box

    /** Ticks until the box stands, and between his shots. */
    static final int UNFOLDS = 16, SHOOTS = 4;

    private static void post(ServerPlayer p, ItemStack gun, WonderDef w) {
        CompoundTag t = gun.getOrCreateTag();
        int rounds = t.getInt("GunCurrentAmmoCount");
        if (rounds < 4) return;
        ServerLevel level = p.serverLevel();
        Vec3 look = p.getLookAngle(), way = new Vec3(look.x, 0, look.z);
        way = way.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, p.getYRot()) : way.normalize();
        Vec3 from = p.position().add(0, 0.9, 0), at = null, side = across(way);
        // before them on the left, out of their sight line; else on the right, else beside them: never over an edge
        for (Vec3 go : List.of(way.scale(1.7).subtract(side.scale(1.5)), way.scale(1.7).add(side.scale(1.5)), way.scale(1.7), side.scale(1.4), side.scale(-1.4), Vec3.ZERO)) {
            Vec3 to = from.add(go);
            if (WonderMore.wall(level, from, to.add(go.scale(0.3)), p).distanceToSqr(to.add(go.scale(0.3))) > 0.01) continue;
            at = floor(level, to, 2.5, p);
            if (at != null) break;
        }
        if (at == null) return;
        // the round in the barrel stays: the hands do the short reload
        t.putInt("GunCurrentAmmoCount", 0);
        List<Box> mine = boxes.stream().filter(b -> b.by.equals(p.getUUID())).toList();
        if (mine.size() >= Math.max(1, w.jumps)) fold(mine.get(0));
        Box b = new Box(++next, level, at, p.getUUID(), w, rounds, level.getGameTime());
        boxes.add(b);
        Net.fx(level, WonderActsFx.BOX, b.id, p.getId(), (int) (w.seconds * 20), rounds, at, at.add(way));
        Sfx.at(level, at.x, at.y + 1, at.z, "wonder_sentry", 0.9F, 1);
    }

    private static void fold(Box b) {
        boxes.remove(b);
        Net.fx(b.level, WonderActsFx.BOX, b.id, 0, 0, 0, b.at, b.at);
        Sfx.at(b.level, b.at.x, b.at.y + 1, b.at.z, "wonder_dismissed", 0.7F, 1);
    }

    private static void guard(Box b, long now) {
        if (b.rounds <= 0 && now >= b.next + 8 || now >= b.until || b.level.getServer().getPlayerList().getPlayer(b.by) == null) {
            fold(b);
            return;
        }
        push(b.level, b.at, 0.6, 1.8);
        if (now < b.next || b.rounds <= 0) return;
        Vec3 gun = b.at.add(0, 0.8, 0);
        Mob foe = null;
        double best = b.w.radius * b.w.radius;
        for (Mob m : Game.waveMobs(b.level)) {
            double d = middle(m).distanceToSqr(gun);
            if (d >= best || held.containsKey(m) || WonderTricks.turned(m) || WonderMore.wall(b.level, gun, middle(m), m).distanceToSqr(middle(m)) > 0.2) continue;
            best = d;
            foe = m;
        }
        if (foe == null) {
            b.next = now + 3;
            return;
        }
        b.next = now + SHOOTS;
        b.rounds--;
        Vec3 c = middle(foe);
        Net.fx(b.level, WonderActsFx.VOLLEY, b.id, b.rounds, 5, 0, gun, c);
        Sfx.at(b.level, gun.x, gun.y, gun.z, "wonder_musket", 0.5F, 0.95F + b.level.random.nextFloat() * 0.12F);
        strike(b.level, b.by, foe, b.w.damage);
    }

    /** Nothing of the wave comes into this round, however hard it walks. */
    static void push(ServerLevel level, Vec3 at, double r, double high) {
        for (Mob m : Game.waveMobs(level)) {
            if (m.getY() > at.y + high || m.getY() + m.getBbHeight() < at.y || WonderMore.boss(m) || WonderTricks.turned(m)) continue;
            double x = m.getX() - at.x, z = m.getZ() - at.z, d = Math.sqrt(x * x + z * z), need = r + m.getBbWidth() * 0.5;
            if (d >= need) continue;
            if (d < 1.0E-3) {
                x = 1;
                d = 1;
                z = 0;
            }
            double out = Math.min(0.35, need - d + 0.02);
            m.move(MoverType.SELF, new Vec3(x / d * out, 0, z / d * out));
            Vec3 v = m.getDeltaMovement();
            double in = (v.x * x + v.z * z) / d;
            if (in < 0) m.setDeltaMovement(v.x - x / d * in, v.y, v.z - z / d * in);
        }
    }

    // ------------------------------------------------------------------ Block Party

    static final double FALLS = 0.055, SPEED = 1.35;
    /** Ticks between two beats of the party. */
    static final int BEAT = 10;

    private static void lob(ServerLevel level, ServerPlayer p, WonderDef w) {
        Vec3 look = p.getLookAngle(), way = new Vec3(look.x, 0, look.z);
        way = way.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, p.getYRot()) : way.normalize();
        Lob l = new Lob(++next, level, p.getUUID(), w, p.getEyePosition().add(look.scale(0.6)), look.scale(SPEED).add(0, 0.08, 0), way);
        lobs.add(l);
        Net.fx(level, WonderActsFx.LOB, l.id, p.getId(), 100, 0, l.at, l.going);
    }

    /** True when it is down, or gone. */
    private static boolean fly(Lob l) {
        ServerPlayer p = l.level.getServer().getPlayerList().getPlayer(l.by);
        if (p == null || ++l.age > 100 || l.at.y < l.level.getMinBuildHeight() - 8) return true;
        Vec3 to = l.at.add(l.going);
        BlockHitResult hit = l.level.clip(new ClipContext(l.at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 end = hit.getLocation();
        for (Mob m : WonderMore.along(l.level, l.at, end, 0.3)) {
            if (WonderTricks.turned(m)) continue;
            Wonders.strike(l.level, p, m, (float) (l.w.damage * 0.7));
            build(l, m.position().add(0, 0.4, 0), p);
            return true;
        }
        if (hit.getType() != HitResult.Type.MISS) {
            build(l, end.add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(hit.getDirection() == Direction.UP ? 0.3 : 0.6)), p);
            return true;
        }
        l.at = to;
        l.going = l.going.add(0, -FALLS, 0);
        return false;
    }

    private static void build(Lob l, Vec3 mid, ServerPlayer p) {
        Vec3 side = across(l.way);
        List<Vec3> at = new ArrayList<>();
        int n = Math.max(1, l.w.jumps);
        for (int i = 0; i < n; i++) {
            Vec3 to = mid.add(side.scale((i - (n - 1) / 2.0) * 1.05));
            // not through a wall, and only where there is something to stand on
            if (WonderMore.wall(l.level, mid, to, p).distanceToSqr(to) > 0.01) continue;
            Vec3 on = floor(l.level, to.add(0, 0.6, 0), 4, p);
            if (on == null) on = floor(l.level, to, 4, p);
            if (on != null) at.add(on);
        }
        long now = l.level.getGameTime();
        if (at.isEmpty()) {
            Net.fx(l.level, WonderActsFx.WALL, l.id, 0, 0, 0, mid);
            return;
        }
        List<Wall> mine = walls.stream().filter(o -> o.by.equals(l.by) && o.until > now).toList();
        if (mine.size() >= 3) mine.get(0).until = now;
        Wall o = new Wall(l.id, l.level, l.by, l.w, at, now);
        walls.add(o);
        Net.fx(l.level, WonderActsFx.WALL, l.id, p.getId(), (int) (o.until - now), 0, at.toArray(new Vec3[0]));
        Sfx.at(l.level, mid.x, mid.y, mid.z, "wonder_blocks", 1, 1);
    }

    /** True when the last block has burst. */
    private static boolean dance(Wall o, long now) {
        if (now >= o.until) {
            if ((now - o.until) % 3 != 0) return false;
            Vec3 at = o.blocks.get(o.burst);
            Vec3 c = at.add(0, 0.9, 0);
            Net.fx(o.level, WonderActsFx.POP, o.id, o.burst, 12, (float) o.w.radius, c);
            Sfx.at(o.level, c.x, c.y, c.z, "wonder_party_pop", 0.9F, 0.85F + 0.1F * o.burst);
            for (Mob m : Game.waveMobs(o.level)) {
                double d = Math.sqrt(m.getBoundingBox().distanceToSqr(c));
                if (d < o.w.radius && !WonderTricks.turned(m)) strike(o.level, o.by, m, o.w.damage * (1 - 0.5 * d / o.w.radius));
            }
            return ++o.burst >= o.blocks.size();
        }
        for (Vec3 at : o.blocks) push(o.level, at, 0.55, 1.9);
        if ((now - o.born) % BEAT == 0 && now > o.born) {
            Vec3 mid = o.blocks.get(o.blocks.size() / 2);
            Sfx.at(o.level, mid.x, mid.y + 1, mid.z, "wonder_dance", 0.8F, (now - o.born) / BEAT % 2 == 0 ? 1 : 1.12F);
            // nobody can stand still beside it
            for (Mob m : Game.waveMobs(o.level)) {
                if (!m.onGround() || WonderMore.boss(m) || m.isNoAi()) continue;
                for (Vec3 at : o.blocks) if (m.distanceToSqr(at) < 2.4 * 2.4) {
                    m.setDeltaMovement(m.getDeltaMovement().multiply(0.3, 0, 0.3).add(0, 0.3, 0));
                    m.hurtMarked = true;
                    break;
                }
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ Stasis

    private static Method operator, aiming;

    /** Through the sights? TaCZ knows. */
    private static boolean aims(ServerPlayer p) {
        return aims(p, 0.6F);
    }

    /** Further than this into the sights (0 to 1)? */
    static boolean aims(LivingEntity p, float than) {
        try {
            if (operator == null) {
                Class<?> c = Class.forName("com.tacz.guns.api.entity.IGunOperator");
                aiming = c.getMethod("getSynAimingProgress");
                operator = c.getMethod("fromLivingEntity", LivingEntity.class);
            }
            return (float) aiming.invoke(operator.invoke(null, p)) > than;
        } catch (ReflectiveOperationException | LinkageError e) {
            return true;
        }
    }

    private static void hold(ServerPlayer p, WonderDef w, Mob hit) {
        if (!aims(p)) return;
        long was = p.serverLevel().getGameTime();
        Long last = lastCell.put(p.getUUID(), was);
        if (last != null && was - last < 3) return;         // the bullet goes through several: one cell a shot
        stasisAt(p, w, middle(hit));
    }

    /** Stasis from a point: where the gun's shot hit, or where a Stasis Grenade went off (0.163.0). */
    static void stasisAt(ServerPlayer p, WonderDef w, Vec3 c) {
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        int ticks = (int) (w.seconds * 20), n = 0;
        List<Mob> near = new ArrayList<>(Game.waveMobs(level));
        near.sort(Comparator.comparingDouble(m -> m.distanceToSqr(c)));
        for (Mob m : near) {
            if (!m.isAlive() || m.getBoundingBox().distanceToSqr(c) > w.radius * w.radius || WonderTricks.turned(m) || held.containsKey(m)) continue;
            if (WonderMore.boss(m)) {
                m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2, false, false));
                continue;
            }
            Held h = new Held(m, now, now + ticks);
            held.put(m, h);
            m.getNavigation().stop();
            m.setDeltaMovement(Vec3.ZERO);
            m.getPersistentData().putBoolean(STILL, !h.was);
            m.setNoAi(true);
            if (m instanceof Creeper k) k.setSwellDir(-1);
            Net.fx(level, WonderActsFx.CELL, m.getId(), p.getId(), ticks, 0, m.position());
            if (++n >= Math.max(1, w.jumps)) break;
        }
        Net.fx(level, WonderActsFx.HUSH, p.getId(), n, 14, (float) w.radius, c);
        Sfx.at(level, c.x, c.y, c.z, "wonder_stasis", 1, 1);
    }

    private static void wake(Held h) {
        h.m.getPersistentData().remove(STILL);
        if (!h.was) h.m.setNoAi(false);
    }

    private static void still(Held h) {
        boolean there = h.m.isAlive() && h.m.level() instanceof ServerLevel;
        if (there && !h.freed && h.m.level().getGameTime() < h.until) {
            if (h.m.distanceToSqr(h.at) > 0.01) h.m.teleportTo(h.at.x, h.at.y, h.at.z);
            h.m.setDeltaMovement(Vec3.ZERO);
            return;
        }
        held.remove(h.m);
        wake(h);
        if (h.m.level() instanceof ServerLevel level) {
            Net.fx(level, WonderActsFx.CELL, h.m.getId(), h.freed ? 1 : 0, 0, 0, h.m.position());
            Sfx.at(level, h.m.getX(), h.m.getY() + 1, h.m.getZ(), "wonder_thaw", 0.7F, 0.9F + level.random.nextFloat() * 0.2F);
        }
    }

    // ------------------------------------------------------------------ each tick

    private static void tick(MinecraftServer server) {
        if (!glass.isEmpty()) glass.entrySet().removeIf(e -> !e.getKey().isAlive() && e.getValue().seen != e.getKey().level().getGameTime() || e.getKey().isRemoved() || e.getKey().level().getGameTime() >= e.getValue().until);
        if (!bills.isEmpty()) bills.entrySet().removeIf(e -> {
            for (Bill b : e.getValue().values()) if (b.m.isAlive()) b.at = b.m.position();
            return server.getPlayerList().getPlayer(e.getKey()) == null;
        });
        if (!puppets.isEmpty()) for (Puppet o : List.copyOf(puppets.values())) pull(o, o.m.level().getGameTime());
        if (!boxes.isEmpty()) for (Box b : List.copyOf(boxes)) guard(b, b.level.getGameTime());
        if (!lobs.isEmpty()) for (Lob l : List.copyOf(lobs)) if (fly(l)) lobs.remove(l);
        if (!walls.isEmpty()) for (Wall o : List.copyOf(walls)) if (dance(o, o.level.getGameTime())) walls.remove(o);
        if (!held.isEmpty()) for (Held h : List.copyOf(held.values())) still(h);
        lastCell.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
    }
}
