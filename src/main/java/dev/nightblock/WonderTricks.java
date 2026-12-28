package dev.nightblock;

import dev.nightblock.NbConfig.WonderDef;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Eclipse weapons, the fifth set (0.124.0); WonderTricksFx draws what they do:
 *   turn     Turncoat (G36K): a monster worn down far enough changes sides and fights for you, then falls
 *   potato   Hot Potato (SCAR-L): a hit leaves a potato on a monster; it goes on to whoever it bumps into, hotter each time, and bursts
 *   jackpot  Jackpot (M16A4): every burst that hits turns the reels up and adds more shots; one that misses starts again
 *   gate     Wormhole (QBZ-95): every few shots a hole opens beside a monster, walls or not, and the shots come out of it
 *   garden   Reaper's Garden (Type 81): where bullets land plants grow that bite what comes near
 *   phantom  Phantom (HK416D): the shots go through walls and are only real where there is a monster
 */
final class WonderTricks {
    private WonderTricks() {}

    private static final class Ally {
        final Mob m;
        final UUID by;
        final WonderDef w;
        final long until;
        Mob foe;
        long hit;
        int alone;
        Ally(Mob m, UUID by, WonderDef w, long until) { this.m = m; this.by = by; this.w = w; this.until = until; }
    }

    private static final class Spud {
        final int id;
        final ServerLevel level;
        final UUID by;
        final WonderDef w;
        Mob holder;
        int last = -1, passes;
        long blows, since;
        double extra;
        Vec3 at;
        Spud(int id, ServerLevel level, UUID by, WonderDef w, Mob holder) { this.id = id; this.level = level; this.by = by; this.w = w; this.holder = holder; at = top(holder); }
    }

    private static final class Reels {
        int won, hits, shots;
        long start = -1000;
        boolean open;
    }

    private static final class Hole {
        int count, id, target = -1;
        long until = -1000;
        Vec3 at;
        ServerLevel level;
    }

    private static final class Plant {
        final int id;
        final ServerLevel level;
        final Vec3 at;
        final UUID by;
        final WonderDef w;
        final long born;
        long until, next;
        double size = 1;
        Plant(int id, ServerLevel level, Vec3 at, UUID by, WonderDef w, long now) {
            this.id = id; this.level = level; this.at = at; this.by = by; this.w = w; born = now; next = now + GROW; until = now + (long) (w.seconds * 20);
        }
    }

    private static final Map<Integer, Ally> allies = new HashMap<>();
    private static final List<Spud> spuds = new ArrayList<>();
    private static final Map<UUID, Reels> reels = new HashMap<>();
    private static final Map<UUID, Hole> holes = new HashMap<>();
    private static final List<Plant> plants = new ArrayList<>();
    private static int next;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) tick(e.getServer());
        });
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            for (Map<?, ?> m : List.of(allies, reels, holes)) m.clear();
            spuds.clear();
            plants.clear();
        });
        // players and those who changed sides leave each other be
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, false, LivingAttackEvent.class, e -> {
            if (!allies.isEmpty() && !discharging && e.getEntity() instanceof Mob m && turned(m) && e.getSource().getEntity() instanceof Player) e.setCanceled(true);
        });
        MinecraftForge.EVENT_BUS.addListener((LivingChangeTargetEvent e) -> {
            if (allies.isEmpty() || !(e.getEntity() instanceof Mob m) || !(e.getNewTarget() instanceof Player)) return;
            Ally a = allies.get(m.getId());
            if (a != null && a.m == m) e.setNewTarget(a.foe != null && a.foe.isAlive() ? a.foe : null);
        });
    }

    // ------------------------------------------------------------------ what the guns report

    static void fired(ServerPlayer p, WonderDef w) {
        long now = p.level().getGameTime();
        switch (w.effect) {
            case "jackpot" -> spin(p, w, now);
            case "gate" -> open(p, w, now);
            default -> WonderFinals.fired(p, w);
        }
    }

    /** True: the bullet is not to be, the weapon does something else with it. */
    static boolean takes(ServerLevel level, ServerPlayer p, WonderDef w, Projectile b) {
        return switch (w.effect) {
            case "gate" -> through(level, p, w);
            case "phantom" -> haunt(level, p, w, b);
            default -> WonderActs.takes(level, p, w, b);
        };
    }

    static void struck(ServerPlayer p, WonderDef w, Mob m) {
        switch (w.effect) {
            case "turn" -> sway(p, w, m);
            case "potato" -> hand(p, w, m);
            case "jackpot" -> {
                Reels r = reels.get(p.getUUID());
                if (r != null) r.hits++;
                if (r != null && r.won >= MOST_WON) coins(p, w, m);
            }
            case "garden" -> {
                if (p.getRandom().nextInt(3) == 0) seed(p, w, m.position().add(0, 0.2, 0));
            }
            default -> WonderActs.struck(p, w, m);
        }
    }

    static void landed(ServerPlayer p, WonderDef w, BlockHitResult hit) {
        if (w.effect.equals("garden")) seed(p, w, hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(hit.getDirection() == Direction.UP ? 0.1 : 0.45)));
        else WonderFinals.landed(p, w, hit);
    }

    static void kill(ServerPlayer p, Mob m, WonderDef w) {
        if (w.effect.equals("garden")) feed(p.serverLevel(), m.position());
    }

    private static void strike(ServerLevel level, UUID by, Mob m, double damage) {
        ServerPlayer p = level.getServer().getPlayerList().getPlayer(by);
        if (p != null && m.isAlive() && m.level() == level) Wonders.strike(level, p, m, (float) damage);
    }

    private static Vec3 middle(Entity m) {
        return m.getBoundingBox().getCenter();
    }

    // ------------------------------------------------------------------ Turncoat

    private static boolean discharging;

    /** Has it changed sides? */
    static boolean turned(Entity m) {
        if (allies.isEmpty() || m == null) return false;
        Ally a = allies.get(m.getId());
        return a != null && a.m == m;
    }

    /** The wave without those who changed sides: the ones that still do what monsters do. */
    static List<? extends Mob> loyal(List<? extends Mob> wave) {
        if (allies.isEmpty()) return wave;
        return wave.stream().filter(m -> !turned(m)).toList();
    }

    private static void sway(ServerPlayer p, WonderDef w, Mob m) {
        if (!m.isAlive() || turned(m) || WonderMore.boss(m) || m.getHealth() > m.getMaxHealth() * w.fraction) return;
        int mine = 0;
        for (Ally a : allies.values()) if (a.by.equals(p.getUUID())) mine++;
        if (mine >= w.jumps) return;
        ServerLevel level = p.serverLevel();
        int ticks = (int) (w.seconds * 20);
        allies.put(m.getId(), new Ally(m, p.getUUID(), w, level.getGameTime() + ticks));
        m.setHealth(m.getMaxHealth());
        m.setTarget(null);
        m.getNavigation().stop();
        Net.fx(level, WonderTricksFx.TURN, m.getId(), p.getId(), ticks, 0, m.position());
        Sfx.at(level, m.getX(), m.getY() + 1, m.getZ(), "wonder_turn", 0.9F, 0.95F + level.random.nextFloat() * 0.1F);
    }

    /** True when its service is over. */
    private static boolean serve(Ally a) {
        if (!a.m.isAlive() || !(a.m.level() instanceof ServerLevel level)) {
            if (a.m.level() instanceof ServerLevel l) Net.fx(l, WonderTricksFx.TURN, a.m.getId(), 0, 0, 0, a.m.position());
            return true;
        }
        long now = level.getGameTime();
        if (now % 5 == 0 || a.foe == null || !a.foe.isAlive() || turned(a.foe)) {
            a.foe = null;
            double best = a.w.radius * a.w.radius;
            for (Mob o : Game.waveMobs(level)) {
                double d = o == a.m || turned(o) ? 1.0E9 : o.distanceToSqr(a.m);
                if (d < best) {
                    best = d;
                    a.foe = o;
                }
            }
            a.alone = a.foe == null ? a.alone + 1 : 0;
            if (a.foe != null) {
                if (a.m.getTarget() != a.foe) a.m.setTarget(a.foe);
                a.m.getNavigation().moveTo(a.foe, 1.3);
            }
        }
        // nobody left to fight, or its time is up: it falls where it stands
        if (now >= a.until || a.alone > 50) {
            Vec3 at = a.m.position();
            Net.fx(level, WonderTricksFx.TURN, a.m.getId(), 0, 0, 0, at);
            Sfx.at(level, at.x, at.y + 1, at.z, "wonder_dismiss", 0.7F, 1);
            discharging = true;
            try {
                strike(level, a.by, a.m, a.m.getMaxHealth() * 20);
            } finally {
                discharging = false;
            }
            return true;
        }
        if (a.foe != null && now >= a.hit && a.m.getBoundingBox().inflate(1.0).intersects(a.foe.getBoundingBox())) {
            a.hit = now + 12;
            a.m.getLookControl().setLookAt(a.foe);
            a.m.swing(InteractionHand.MAIN_HAND);
            Vec3 c = middle(a.foe);
            Net.fx(level, WonderTricksFx.SABRE, a.m.getId(), a.foe.getId(), 6, 0, middle(a.m), c);
            Sfx.at(level, c.x, c.y, c.z, "wonder_sabre", 0.7F, 0.9F + level.random.nextFloat() * 0.25F);
            if (!WonderMore.boss(a.foe)) a.foe.setTarget(a.m);
            strike(level, a.by, a.foe, a.w.damage);
        }
        return false;
    }

    // ------------------------------------------------------------------ Hot Potato

    private static final int MOST_PASSES = 8;

    private static Vec3 top(Entity m) {
        return m.position().add(0, m.getBbHeight() + 0.25, 0);
    }

    /** A Hot Potato Grenade (0.170.0): the potato goes to the monster nearest where it went off. */
    static void potatoOn(ServerPlayer p, WonderDef w, Mob m) {
        hand(p, w, m);
    }

    private static void hand(ServerPlayer p, WonderDef w, Mob m) {
        int mine = 0;
        for (Spud s : spuds) {
            if (s.holder == m) {
                s.extra += 0.06;            // more lead, more heat
                return;
            }
            if (s.by.equals(p.getUUID())) mine++;
        }
        if (!m.isAlive() || turned(m) || mine >= w.jumps) return;
        ServerLevel level = p.serverLevel();
        Spud s = new Spud(++next, level, p.getUUID(), w, m);
        s.since = level.getGameTime();
        s.blows = s.since + (long) (w.seconds * 20);
        spuds.add(s);
        tell(s);
        Sfx.at(level, s.at.x, s.at.y, s.at.z, "wonder_potato", 0.7F, 1);
    }

    private static void tell(Spud s) {
        Net.fx(s.level, WonderTricksFx.POTATO, s.id, s.holder.getId(), (int) Math.max(1, s.blows - s.level.getGameTime()), s.passes, s.at);
    }

    private static void pass(Spud s, Mob to) {
        s.last = s.holder.getId();
        s.holder = to;
        s.since = s.level.getGameTime();
        // each pass buys it a moment, but not for ever: a crowd would keep it going all night
        if (s.passes < MOST_PASSES) {
            s.passes++;
            s.blows += 5;
        }
        tell(s);
        Sfx.at(s.level, s.at.x, s.at.y, s.at.z, "wonder_toss", 0.8F, 0.9F + 0.09F * s.passes);
    }

    /** True when it has burst. */
    private static boolean burn(Spud s) {
        long now = s.level.getGameTime();
        boolean gone = !s.holder.isAlive() || s.holder.level() != s.level || turned(s.holder);
        if (!gone) s.at = top(s.holder);
        if (now >= s.blows) return blow(s);
        if (gone || now - s.since >= 5) {
            Mob to = null, near = null;
            double best = gone ? 16 : 1.0E9, close = 100;
            for (Mob m : Game.waveMobs(s.level)) {
                if (m == s.holder || turned(m)) continue;
                double d = m.distanceToSqr(s.at.x, s.at.y - 1.5, s.at.z);
                if (d < close) {
                    close = d;
                    near = m;
                }
                boolean fresh = m.getId() != s.last || now - s.since > 14;
                if (d < best && fresh && (gone || m.getBoundingBox().inflate(0.4, 0.2, 0.4).intersects(s.holder.getBoundingBox()))) {
                    best = d;
                    to = m;
                }
            }
            if (to != null) pass(s, to);
            else if (gone) return blow(s);
            // whoever has it wants to be rid of it
            else if (near != null && now % 5 == 0 && !WonderMore.boss(s.holder)) s.holder.getNavigation().moveTo(near, 1.45);
        }
        return false;
    }

    private static boolean blow(Spud s) {
        Vec3 at = s.at.add(0, -0.7, 0);
        double heat = 1 + s.w.fraction * s.passes + s.extra, wide = s.w.radius * (1 + 0.07 * s.passes);
        Net.fx(s.level, WonderTricksFx.POTATO, s.id, -1, 14, (float) wide, at);
        Sfx.at(s.level, at.x, at.y, at.z, "wonder_mash", 1, 1.15F - 0.05F * s.passes);
        for (Mob m : Game.waveMobs(s.level)) {
            double d = Math.sqrt(m.getBoundingBox().distanceToSqr(at));
            if (d < wide && !turned(m)) strike(s.level, s.by, m, s.w.damage * heat * (1 - 0.5 * d / wide));
        }
        return true;
    }

    // ------------------------------------------------------------------ Jackpot

    static final int MOST_WON = 4;

    private static void spin(ServerPlayer p, WonderDef w, long now) {
        Reels r = reels.computeIfAbsent(p.getUUID(), k -> new Reels());
        if (now - r.start > 6) {
            if (r.open) settle(p, r);
            r.start = now;
            r.hits = r.shots = 0;
            r.open = true;
            Net.fx(p.serverLevel(), WonderTricksFx.REELS, p.getId(), r.won, 2, 0, p.position());
        }
        int i = r.shots++;
        if (r.won <= 0) return;
        // each win adds two more: beside, above and below, crosswise, and at the top a whole ring that turns
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle(), side = look.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(look);
        int n = r.won >= MOST_WON ? 10 : r.won * 2;
        List<Vec3> ends = new ArrayList<>();
        ends.add(eye.add(look.scale(0.9)).add(side.scale(0.22)).add(up.scale(-0.2)));
        for (int k = 0; k < n; k++) {
            double a = r.won >= MOST_WON ? k * Math.PI * 2 / n + i * 0.21 : k * Math.PI * 2 / n + i * Math.PI / 6 * (r.won - 1), wide = r.won >= MOST_WON ? 0.11 + 0.045 * (k % 2) : 0.07 + 0.015 * i;
            Vec3 dir = look.add(side.scale(Math.cos(a) * wide)).add(up.scale(Math.sin(a) * wide * 0.7)).normalize();
            Vec3 end = WonderMore.wall(level, eye, eye.add(dir.scale(w.radius)), p);
            int left = r.won >= 3 ? 2 : 1;
            for (Mob m : WonderMore.along(level, eye, end, 0.15)) {
                if (turned(m)) continue;
                if (--left == 0) end = middle(m);
                Wonders.strike(level, p, m, (float) w.damage);
                if (left == 0) break;
            }
            ends.add(end);
        }
        Net.fx(level, WonderTricksFx.PAYLINE, p.getId(), r.won, 7, 0, ends.toArray(new Vec3[0]));
    }

    private static void settle(ServerPlayer p, Reels r) {
        r.open = false;
        int was = r.won;
        r.won = r.hits > 0 ? Math.min(MOST_WON, r.won + 1) : 0;
        Net.fx(p.serverLevel(), WonderTricksFx.REELS, p.getId(), r.won, r.hits > 0 ? 1 : 0, 0, p.position());
        if (r.hits <= 0) {
            if (was > 0) Sfx.to(p, "wonder_bust", 0.7F, 1);
        } else if (r.won == MOST_WON && was < MOST_WON) {
            Sfx.at(p.serverLevel(), p.getX(), p.getEyeY(), p.getZ(), "wonder_jackpot", 1, 1);
        } else if (was < MOST_WON) {
            Sfx.to(p, "wonder_win", 0.6F, 0.9F + 0.12F * r.won);
        }
    }

    /** At the top every hit pays out. */
    private static void coins(ServerPlayer p, WonderDef w, Mob m) {
        ServerLevel level = p.serverLevel();
        Vec3 c = middle(m);
        Net.fx(level, WonderTricksFx.COINS, m.getId(), 0, 8, 2.6F, c);
        Sfx.at(level, c.x, c.y, c.z, "wonder_coins", 0.5F, 0.9F + level.random.nextFloat() * 0.3F);
        for (Mob o : Game.waveMobs(level)) if (o != m && !turned(o) && o.getBoundingBox().distanceToSqr(c) < 2.6 * 2.6) Wonders.strike(level, p, o, (float) (w.damage * w.fraction));
    }

    // ------------------------------------------------------------------ Wormhole

    /** Shots from one hole to the next, and how long one stays, in ticks. */
    static final int EVERY = 5, STAYS = 24;

    private static void open(ServerPlayer p, WonderDef w, long now) {
        Hole h = holes.computeIfAbsent(p.getUUID(), k -> new Hole());
        ServerLevel level = p.serverLevel();
        if (now < h.until && h.level == level) return;
        h.count = Math.min(EVERY, h.count + 1);
        if (h.count < EVERY || !beside(level, p, w, h, p.getEyePosition(), p.getLookAngle(), 0.9)) {
            Net.fx(level, WonderTricksFx.CHARGE, p.getId(), h.count, 0, 0, p.position());
            return;
        }
        h.count = 0;
        h.level = level;
        h.id = ++next;
        h.until = now + STAYS;
        Net.fx(level, WonderTricksFx.HOLE, h.id, p.getId(), STAYS, 0, h.at, middle(level.getEntity(h.target)));
        Sfx.at(level, h.at.x, h.at.y, h.at.z, "wonder_hole", 0.9F, 1);
        Sfx.at(level, p.getX(), p.getEyeY(), p.getZ(), "wonder_hole", 0.5F, 1.2F);
    }

    /** Finds a monster near the line of sight, seen or not, and free air beside it. */
    private static boolean beside(ServerLevel level, ServerPlayer p, WonderDef w, Hole h, Vec3 from, Vec3 look, double narrow) {
        Mob best = null;
        double most = narrow;
        for (Mob m : Game.waveMobs(level)) {
            Vec3 to = middle(m).subtract(from);
            double far = to.length();
            if (!m.isAlive() || turned(m) || far > w.radius || far < 0.5) continue;
            double k = to.dot(look) / far;
            if (k > most) {
                most = k;
                best = m;
            }
        }
        if (best == null) return false;
        Vec3 c = middle(best), at = null;
        // beside it first, so that it is not in the way of the one who shoots; then round it
        double turn = Math.atan2(look.x, -look.z) + (level.random.nextBoolean() ? Math.PI : 0);
        for (int i = 0; i < 12; i++) {
            double a = turn + (i % 2 == 0 ? 0 : Math.PI) + i / 2 * 0.5;
            Vec3 spot = c.add(Math.cos(a) * 2.6, 0.5 + 0.9 * (i % 3), Math.sin(a) * 2.6);
            if (WonderMore.wall(level, c, spot, p).distanceToSqr(spot) > 0.01) continue;
            at = spot;
            break;
        }
        h.at = at == null ? c.add(0, best.getBbHeight() * 0.5 + 0.8, 0) : at;
        h.target = best.getId();
        return true;
    }

    private static boolean through(ServerLevel level, ServerPlayer p, WonderDef w) {
        Hole h = holes.get(p.getUUID());
        if (h == null || h.level != level || level.getGameTime() >= h.until) return false;
        Mob m = level.getEntity(h.target) instanceof Mob o && o.isAlive() && !turned(o) ? o : null;
        if (m == null) {
            // the next one near the hole
            double best = 144;
            for (Mob o : Game.waveMobs(level)) {
                double d = middle(o).distanceToSqr(h.at);
                if (d < best && !turned(o) && WonderMore.wall(level, h.at, middle(o), p).distanceToSqr(middle(o)) < 0.3) {
                    best = d;
                    m = o;
                }
            }
            if (m == null) {
                h.until = 0;
                return false;
            }
            h.target = m.getId();
        }
        Vec3 dir = middle(m).subtract(h.at).normalize(), end = WonderMore.wall(level, h.at, h.at.add(dir.scale(14)), p);
        int left = Math.max(1, w.jumps);
        for (Mob o : WonderMore.along(level, h.at, end, 0.2)) {
            if (turned(o)) continue;
            Wonders.strike(level, p, o, (float) w.damage);
            if (--left <= 0) {
                end = middle(o);
                break;
            }
        }
        Net.fx(level, WonderTricksFx.THROUGH, h.id, p.getId(), 5, 0, h.at, end);
        if (level.random.nextInt(2) == 0) Sfx.at(level, h.at.x, h.at.y, h.at.z, "wonder_through", 0.6F, 0.9F + level.random.nextFloat() * 0.2F);
        return true;
    }

    // ------------------------------------------------------------------ Reaper's Garden

    static final int GROW = 14;

    /** A Seed Grenade (0.163.0): three plants round where it went off. */
    static void gardenAt(ServerPlayer p, WonderDef w, Vec3 at) {
        seed(p, w, at.add(0, 0.5, 0));
        for (int i = 0; i < 2; i++) {
            double a = p.getRandom().nextDouble() * Math.PI * 2;
            seed(p, w, at.add(Math.cos(a) * 2.1, 0.5, Math.sin(a) * 2.1));
        }
    }

    private static void seed(ServerPlayer p, WonderDef w, Vec3 near) {
        ServerLevel level = p.serverLevel();
        Vec3 at = WonderMore.wall(level, near, near.add(0, -5, 0), p);
        if (at.y < near.y - 4.9) return;             // nothing to grow on
        long now = level.getGameTime();
        List<Plant> mine = new ArrayList<>();
        for (Plant o : plants) {
            if (o.level != level) continue;
            if (o.at.distanceToSqr(at) < 1.7 * 1.7) {
                // there is one: it is watered
                o.until = Math.max(o.until, now + (long) (w.seconds * 12));
                Net.fx(level, WonderTricksFx.PLANT, o.id, p.getId(), (int) (o.until - now), (float) o.size, o.at);
                return;
            }
            if (o.by.equals(p.getUUID())) mine.add(o);
        }
        if (mine.size() >= Math.max(1, w.jumps)) wither(mine.get(0));
        Plant o = new Plant(++next, level, at, p.getUUID(), w, now);
        plants.add(o);
        Net.fx(level, WonderTricksFx.PLANT, o.id, p.getId(), (int) (o.until - now), 1, at);
        Sfx.at(level, at.x, at.y, at.z, "wonder_sprout", 0.7F, 0.9F + level.random.nextFloat() * 0.2F);
    }

    private static void wither(Plant o) {
        plants.remove(o);
        Net.fx(o.level, WonderTricksFx.PLANT, o.id, 0, 0, 0, o.at);
    }

    /** What dies beside one makes it bigger. */
    private static void feed(ServerLevel level, Vec3 at) {
        for (Plant o : plants) {
            if (o.level != level || o.at.distanceToSqr(at) > 4 * 4 || o.size >= 1.8) continue;
            o.size = Math.min(1.8, o.size + 0.2);
            Net.fx(level, WonderTricksFx.PLANT, o.id, -1, (int) (o.until - level.getGameTime()), (float) o.size, o.at);
            Sfx.at(level, o.at.x, o.at.y, o.at.z, "wonder_gulp", 0.6F, 1.3F - 0.3F * (float) o.size);
            return;
        }
    }

    private static void bite(Plant o, long now) {
        if (now < o.next) return;
        Mob prey = null;
        double reach = o.w.radius * o.size, best = reach * reach;
        Vec3 mouth = o.at.add(0, 1.1 * o.size, 0);
        for (Mob m : Game.waveMobs(o.level)) {
            double d = m.getBoundingBox().distanceToSqr(mouth);
            if (d < best && !turned(m)) {
                best = d;
                prey = m;
            }
        }
        if (prey == null) return;
        o.next = now + 12;
        Vec3 c = middle(prey);
        Net.fx(o.level, WonderTricksFx.SNAP, o.id, prey.getId(), 8, 0, c);
        Mob it = prey;
        WonderMore.after(o.level, 2, () -> {
            Sfx.at(o.level, c.x, c.y, c.z, "wonder_snap", 0.7F, 1.25F - 0.3F * (float) (o.size - 1) - 0.1F * o.level.random.nextFloat());
            if (!WonderMore.boss(it)) it.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 14, 3, false, false));
            boolean was = it.isAlive();
            strike(o.level, o.by, it, o.w.damage * o.size);
            if (was && !it.isAlive()) feed(o.level, it.position());
        });
    }

    // ------------------------------------------------------------------ Phantom

    /** Blocks a tick. */
    static final double FLOATS = 3;

    private static boolean haunt(ServerLevel level, ServerPlayer p, WonderDef w, Projectile b) {
        Vec3 eye = p.getEyePosition(), dir = b.getDeltaMovement().lengthSqr() < 1.0E-6 ? p.getLookAngle() : b.getDeltaMovement().normalize(), end = eye.add(dir.scale(w.radius));
        Vec3 wall = WonderMore.wall(level, eye, end, p);
        double solid = wall.distanceTo(eye);
        int left = Math.max(1, w.jumps), hits = 0;
        for (Mob m : WonderMore.along(level, eye, end, 0.3)) {
            if (turned(m)) continue;
            Vec3 c = middle(m);
            double far = c.distanceTo(eye);
            // it has been through a wall: colder, and harder
            double damage = w.damage * (far > solid + 0.3 ? 1 + w.fraction : 1);
            boolean loud = hits++ == 0;
            WonderMore.after(level, (int) (far / FLOATS), () -> {
                if (!m.isAlive()) return;
                Vec3 now = middle(m);
                Net.fx(level, WonderTricksFx.REAL, m.getId(), 0, 9, 0, now);
                if (loud) Sfx.at(level, now.x, now.y, now.z, "wonder_haunt", 0.6F, 0.9F + level.random.nextFloat() * 0.2F);
                strike(level, p.getUUID(), m, damage);
            });
            if (--left <= 0) {
                end = eye.add(dir.scale(far));
                break;
            }
        }
        Net.fx(level, WonderTricksFx.GHOST, p.getId(), hits, 4 + (int) (eye.distanceTo(end) / FLOATS), 0, eye.add(dir.scale(1.1)).add(0, -0.18, 0), end);
        return true;
    }

    // ------------------------------------------------------------------ each tick

    private static void tick(MinecraftServer server) {
        if (!allies.isEmpty()) for (Ally a : List.copyOf(allies.values())) if (serve(a)) allies.remove(a.m.getId());
        if (!spuds.isEmpty()) for (Spud s : List.copyOf(spuds)) if (burn(s)) spuds.remove(s);
        reels.entrySet().removeIf(e -> {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            Reels r = e.getValue();
            if (p != null && r.open && p.level().getGameTime() - r.start >= 9) settle(p, r);
            return p == null;
        });
        holes.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        for (Plant o : List.copyOf(plants)) {
            long now = o.level.getGameTime();
            if (now >= o.until || server.getPlayerList().getPlayer(o.by) == null) wither(o);
            else bite(o, now);
        }
    }
}
