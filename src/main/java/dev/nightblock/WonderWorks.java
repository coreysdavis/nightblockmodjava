package dev.nightblock;

import dev.nightblock.NbConfig.WonderDef;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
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
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Eclipse weapons, the third set (0.104.0); WonderWorksFx draws what they do:
 *   trinity  Trinity (93R): of a burst, the first bullet to land pulls monsters together, the second chains them, the third blows up
 *   time     Timekeeper (Timeless .50): where a bullet lands time runs slowly for a while
 *   snow     Snowball (UMP45): slow snowballs that grow as they fly
 *   breath   Inhale/Exhale (double-barrel): one barrel gathers monsters in front of you, the other flings them away
 *   spectrum Spectrum (M16A1): fire, lightning, acid, frost and force, always in that order
 *   reap     The Harvester (Springfield 1873): a kill gives the round back and makes the next shot stronger
 */
final class WonderWorks {
    private WonderWorks() {}

    /** By rounds left in the gun, over five: force, frost, acid, lightning, fire. So it fires them from the last to the first. */
    static final int[] COLOURS = {0xB45CFF, 0x4AB0FF, 0x5CF04A, 0xFFE23C, 0xFF4A34};

    private static final class Burst {
        long last;
        int landed;
        Vec3 at;
        long began;
    }

    private static final class Field {
        final int id;
        final UUID by;
        final ServerLevel level;
        final Vec3 at;
        final WonderDef w;
        long until;
        Field(int id, UUID by, ServerLevel level, Vec3 at, WonderDef w) { this.id = id; this.by = by; this.level = level; this.at = at; this.w = w; }
    }

    private static final class Ball {
        final Projectile b;
        final UUID by;
        final WonderDef w;
        Vec3 was;
        double far;
        boolean done;
        Ball(Projectile b, UUID by, WonderDef w) { this.b = b; this.by = by; this.w = w; was = b.position(); }
    }

    private static final class Breath {
        final WonderDef w;
        final List<Mob> held;
        final long until;
        int age;
        Breath(WonderDef w, List<Mob> held, long until) { this.w = w; this.held = held; this.until = until; }
    }

    private static final class Stain {
        int colours;
        long until;
    }

    private static final class Reap {
        int streak;
        boolean open;
        long shot;
    }

    private static final Map<UUID, Burst> bursts = new HashMap<>();
    private static final Map<Projectile, Burst> ofBurst = new WeakHashMap<>();
    private static final Map<Mob, Long> chained = new HashMap<>(), softened = new WeakHashMap<>();
    private static final List<Field> fields = new ArrayList<>();
    private static final List<Ball> balls = new ArrayList<>();
    private static final Map<UUID, Breath> breaths = new HashMap<>();
    private static final Map<UUID, Integer> element = new HashMap<>();
    private static final Map<Projectile, Integer> ofElement = new WeakHashMap<>();
    private static final Map<Mob, Stain> stains = new WeakHashMap<>();
    private static final Map<UUID, Reap> reaps = new HashMap<>();
    private static int nextField;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) tick(e.getServer());
        });
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            for (Map<?, ?> m : List.of(bursts, ofBurst, chained, softened, breaths, element, ofElement, stains, reaps)) m.clear();
            fields.clear();
            balls.clear();
        });
        if (!ModList.get().isLoaded("tacz")) return;
        try {
            listen();
        } catch (ReflectiveOperationException | LinkageError e) {
            Nightblock.LOG.warn("Nightblock: this TaCZ does not tell which bullet hits a monster; Trinity, Timekeeper, Snowball and Spectrum only work on blocks", e);
        }
    }

    /** Once for each bullet and monster (a hurt event comes twice: TaCZ deals the armour-piercing part by itself). */
    @SuppressWarnings("unchecked")
    private static void listen() throws ReflectiveOperationException {
        Class<Event> c = (Class<Event>) Class.forName("com.tacz.guns.api.event.common.EntityHurtByGunEvent$Pre");
        Method ammo = c.getMethod("getBullet"), hurt = c.getMethod("getHurtEntity"), by = c.getMethod("getAttacker"), side = c.getMethod("getLogicalSide");
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, c, e -> {
            try {
                if (side.invoke(e) == LogicalSide.SERVER && by.invoke(e) instanceof ServerPlayer p && hurt.invoke(e) instanceof Mob m
                        && m.getPersistentData().getBoolean(Game.WAVE) && ammo.invoke(e) instanceof Projectile b) {
                    WonderDef w = Wonders.of(p.getMainHandItem());
                    if (w != null && w.effect != null) struck(p, w, b, m);
                }
            } catch (ReflectiveOperationException ignored) { }
        });
    }

    // ------------------------------------------------------------------ what the guns report

    static void fired(ServerPlayer p, ItemStack gun, WonderDef w) {
        CompoundTag t = gun.getOrCreateTag();
        int now = t.getInt("GunCurrentAmmoCount") + (t.getBoolean("HasBulletInBarrel") ? 1 : 0);
        switch (w.effect) {
            case "spectrum" -> element.put(p.getUUID(), Math.floorMod(now, 5));
            case "breath" -> {
                if (now % 2 == 0) inhale(p, w);
                else exhale(p, w);
            }
            case "reap" -> {
                Reap r = reaps.computeIfAbsent(p.getUUID(), k -> new Reap());
                if (r.open) wilt(p, r);
                r.open = true;
                r.shot = p.level().getGameTime();
            }
            default -> WonderFeats.fired(p, gun, w);
        }
    }

    /** A bullet has just left the gun. */
    static void launched(ServerLevel level, ServerPlayer p, WonderDef w, Projectile b) {
        switch (w.effect) {
            case "trinity" -> {
                Burst s = bursts.get(p.getUUID());
                long now = level.getGameTime();
                if (s == null || now - s.last > 5) bursts.put(p.getUUID(), s = new Burst());
                s.last = now;
                ofBurst.put(b, s);
            }
            case "snow" -> {
                if (balls.size() > 200) return;
                balls.add(new Ball(b, p.getUUID(), w));
                Net.fx(level, WonderWorksFx.SNOW, b.getId(), 0, 60, 0, b.position());
            }
            case "spectrum" -> {
                int i = element.getOrDefault(p.getUUID(), 0);
                ofElement.put(b, i);
                Vec3 eye = p.getEyePosition(), dir = b.getDeltaMovement().normalize(), end = WonderMore.wall(level, eye, eye.add(dir.scale(70)), p);
                List<Mob> l = WonderMore.along(level, eye, end, 0.1);
                if (!l.isEmpty()) end = l.get(0).getBoundingBox().inflate(0.1).clip(eye, end).orElse(end);
                Vec3 look = p.getLookAngle(), side = look.cross(new Vec3(0, 1, 0)).normalize();
                Net.beam(level, eye.add(look.scale(1.5)).add(side.scale(0.25)).add(0, -0.2, 0), end, COLOURS[i]);
            }
            default -> { }
        }
    }

    private static void struck(ServerPlayer p, WonderDef w, Projectile b, Mob m) {
        ServerLevel level = p.serverLevel();
        Vec3 at = m.getBoundingBox().getCenter();
        // when the bullet has done its own damage
        WonderMore.after(level, 0, () -> {
            switch (w.effect) {
                case "trinity" -> third(p, w, b, at);
                case "time" -> field(p, w, m.position());
                case "snow" -> balls.stream().filter(x -> x.b == b).findFirst().ifPresent(x -> splash(level, x, x.b.position().lerp(at, 0.5), m, false));
                case "spectrum" -> colour(p, w, m, ofElement.getOrDefault(b, 0));
                case "reap" -> {
                    Reap r = reaps.get(p.getUUID());
                    if (r != null && r.streak > 0 && m.isAlive()) Wonders.strike(level, p, m, (float) (w.damage * w.fraction * r.streak));
                }
                default -> WonderFeats.struck(p, w, m);
            }
        });
    }

    static void landed(ServerPlayer p, WonderDef w, Projectile b, BlockHitResult hit) {
        ServerLevel level = p.serverLevel();
        Vec3 at = hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(0.1));
        switch (w.effect) {
            case "trinity" -> third(p, w, b, at);
            case "time" -> field(p, w, at);
            case "snow" -> balls.stream().filter(x -> x.b == b).findFirst().ifPresent(x -> splash(level, x, at, null, false));
            default -> WonderTricks.landed(p, w, hit);
        }
    }

    static void kill(ServerPlayer p, Mob m, WonderDef w) {
        if (!w.effect.equals("reap")) {
            WonderFeats.kill(p, m, w);
            return;
        }
        Reap r = reaps.get(p.getUUID());
        if (r == null || !r.open) return;
        r.open = false;
        r.streak = Math.min(Math.max(1, w.jumps), r.streak + 1);
        CompoundTag t = p.getMainHandItem().getOrCreateTag();
        t.putInt("GunCurrentAmmoCount", Math.max(1, t.getInt("GunCurrentAmmoCount")));
        Net.fx(p.serverLevel(), WonderWorksFx.REAP, p.getId(), r.streak, 0, 0, p.position());
        Net.fx(p.serverLevel(), WonderWorksFx.SOUL, p.getId(), 0, 14, 0, m.getBoundingBox().getCenter());
        Sfx.to(p, "wonder_reap", 0.7F, 0.9F + 0.06F * r.streak);
    }

    /** What the acid leaves of its armour: any player's hits do more. */
    static float soft(Mob m) {
        Long until = softened.get(m);
        return until != null && m.level().getGameTime() < until ? 1.25F : 1;
    }

    // ------------------------------------------------------------------ Trinity

    private static void third(ServerPlayer p, WonderDef w, Projectile b, Vec3 at) {
        Burst s = ofBurst.remove(b);
        if (s == null) return;
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        UUID by = p.getUUID();
        switch (++s.landed) {
            case 1 -> {
                s.at = at;
                s.began = now;
                Net.fx(level, WonderWorksFx.HOWL, -1, 0, 12, (float) w.radius, at);
                Sfx.at(level, at.x, at.y, at.z, "wonder_howl", 0.9F, 1);
                for (int i = 0; i < 9; i++) WonderMore.after(level, i, () -> {
                    for (Mob m : near(level, at, w.radius)) {
                        Vec3 to = new Vec3(at.x - m.getX(), 0, at.z - m.getZ());
                        double d = to.length();
                        if (d < 0.8) continue;
                        shove(m, to.scale((WonderMore.boss(m) ? 0.06 : Math.min(0.55, 0.16 + d * 0.09)) / d));
                    }
                });
            }
            case 2 -> {
                Vec3 c = s.at;
                WonderMore.after(level, (int) (s.began + 9 - now), () -> {
                    long until = level.getGameTime() + (long) (w.seconds * 20);
                    List<Vec3> feet = new ArrayList<>();
                    for (Mob m : near(level, c, w.radius * 0.6)) {
                        chained.put(m, WonderMore.boss(m) ? level.getGameTime() + 12 : until);
                        if (feet.size() < 16) feet.add(m.position());
                    }
                    if (feet.isEmpty()) return;
                    Net.fx(level, WonderWorksFx.CHAINS, -1, 0, (int) (w.seconds * 20), 0, feet.toArray(new Vec3[0]));
                    Sfx.at(level, c.x, c.y, c.z, "wonder_chain", 0.9F, 1);
                });
            }
            case 3 -> {
                Vec3 c = s.at;
                WonderMore.after(level, (int) (s.began + 17 - now), () -> {
                    Net.fx(level, WonderWorksFx.BARK, -1, 0, 12, (float) w.radius * 0.7F, c);
                    Sfx.at(level, c.x, c.y, c.z, "wonder_bark", 1.1F, 1);
                    level.sendParticles(ParticleTypes.FLAME, c.x, c.y + 0.3, c.z, 40, 0.4, 0.3, 0.4, 0.16);
                    ServerPlayer who = level.getServer().getPlayerList().getPlayer(by);
                    if (who == null) return;
                    for (Mob m : near(level, c, w.radius * 0.7)) {
                        double k = 1 - 0.4 * m.getBoundingBox().getCenter().distanceTo(c) / (w.radius * 0.7);
                        Wonders.strike(level, who, m, (float) (w.damage * Math.max(0.5, k)));
                    }
                });
            }
            default -> { }
        }
    }

    private static List<Mob> near(ServerLevel level, Vec3 c, double r) {
        List<Mob> l = new ArrayList<>();
        for (Mob m : Game.waveMobs(level)) if (m.isAlive() && m.getBoundingBox().getCenter().distanceToSqr(c) < r * r) l.add(m);
        l.sort(Comparator.comparingDouble(m -> m.distanceToSqr(c)));
        return l;
    }

    private static void shove(Mob m, Vec3 flat) {
        m.setDeltaMovement(flat.x, m.getDeltaMovement().y, flat.z);
        m.hurtMarked = true;
    }

    // ------------------------------------------------------------------ Timekeeper

    /** A Timekeeper Grenade (0.163.0): a clock where it went off. */
    static void clockAt(ServerPlayer p, WonderDef w, Vec3 at) {
        field(p, w, at);
    }

    private static void field(ServerPlayer p, WonderDef w, Vec3 at) {
        ServerLevel level = p.serverLevel();
        // on the ground, where the clock can be read
        Vec3 down = WonderMore.wall(level, at.add(0, 0.2, 0), at.add(0, -6, 0), p);
        if (down.y > at.y - 5.9) at = down.add(0, 0.03, 0);
        long until = level.getGameTime() + (long) (w.seconds * 20);
        Vec3 here = at;
        Field f = fields.stream().filter(x -> x.level == level && x.at.distanceToSqr(here) < 2.5).findFirst().orElse(null);
        if (f == null) {
            List<Field> own = fields.stream().filter(x -> x.by.equals(p.getUUID())).toList();
            if (own.size() >= Math.max(1, w.jumps)) stop(own.get(0));
            f = new Field(++nextField, p.getUUID(), level, at, w);
            fields.add(f);
            Sfx.at(level, at.x, at.y, at.z, "wonder_clock", 0.9F, 1);
        }
        f.until = until;
        Net.fx(level, WonderWorksFx.FIELD, f.id, 0, (int) (w.seconds * 20), (float) w.radius, f.at);
    }

    private static void stop(Field f) {
        fields.remove(f);
        Net.fx(f.level, WonderWorksFx.FIELD, f.id, 0, 0, 0, f.at);
    }

    private static void run(Field f) {
        long now = f.level.getGameTime(), left = f.until - now;
        double r = f.w.radius;
        if (left % 20 == 10) Sfx.at(f.level, f.at.x, f.at.y, f.at.z, "wonder_tick", 0.45F, left % 40 == 10 ? 0.8F : 1);
        for (Mob m : Game.waveMobs(f.level)) {
            double dx = m.getX() - f.at.x, dz = m.getZ() - f.at.z, dy = m.getY() - f.at.y;
            if (!m.isAlive() || dx * dx + dz * dz > r * r || dy < -1.5 || dy > r) continue;
            if (now % 5 == 0 || !m.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, WonderMore.boss(m) ? 0 : 2, false, false));
            if (!m.onGround()) {
                // a leap hangs in the air
                Vec3 v = m.getDeltaMovement();
                m.setDeltaMovement(v.x * 0.72, v.y * (v.y < 0 ? 0.8 : 0.92), v.z * 0.72);
                m.hurtMarked = true;
            }
        }
        for (Projectile b : f.level.getEntitiesOfClass(Projectile.class, new AABB(f.at, f.at).inflate(r))) {
            if (!(b.getOwner() instanceof Mob) || b.getDeltaMovement().lengthSqr() < 0.02) continue;
            b.setDeltaMovement(b.getDeltaMovement().scale(0.7));
            b.hasImpulse = true;
        }
    }

    // ------------------------------------------------------------------ Snowball

    /** How big one is after so many blocks: also what is drawn. */
    static double size(double far) {
        return Math.min(1.3, 0.16 + far * 0.045);
    }

    private static double grown(Ball s) {
        return 1 + Math.min(Math.max(1, s.w.jumps), s.far * s.w.fraction);
    }

    /** True when it is gone. */
    private static boolean roll(Ball s) {
        if (s.done || s.b.isRemoved() || !(s.b.level() instanceof ServerLevel level)) return true;
        Vec3 now = s.b.position(), was = s.was;
        s.far += now.distanceTo(was);
        s.was = now;
        double r = size(s.far);
        if (r < 0.35) return false;
        // it is wider than the bullet inside it
        List<Mob> l = WonderMore.along(level, was, now, r * 0.8);
        if (l.isEmpty()) return false;
        Vec3 at = l.get(0).getBoundingBox().inflate(r * 0.8).clip(was, now).orElse(now);
        splash(level, s, at, l.get(0), true);
        s.b.discard();
        return true;
    }

    private static void splash(ServerLevel level, Ball s, Vec3 at, Mob direct, boolean whole) {
        if (s.done) return;
        s.done = true;
        double r = size(s.far), k = grown(s);
        Net.fx(level, WonderWorksFx.SPLASH, s.b.getId(), 0, 12, (float) r, at);
        Sfx.at(level, at.x, at.y, at.z, "wonder_snow", (float) (0.35 + 0.5 * r), (float) (1.35 - 0.5 * r));
        level.sendParticles(ParticleTypes.ITEM_SNOWBALL, at.x, at.y, at.z, (int) (6 + 26 * r), r * 0.4, r * 0.4, r * 0.4, 0.12);
        ServerPlayer p = level.getServer().getPlayerList().getPlayer(s.by);
        if (p == null) return;
        Vec3 going = s.b.getDeltaMovement().normalize();
        for (Mob m : near(level, at, r * 1.7 + 0.9)) {
            double damage = m == direct ? s.w.damage * (whole ? k : k - 1) : s.w.damage * k * 0.5;
            if (r > 0.5) m.knockback((WonderMore.boss(m) ? 0.1 : 0.45) * r, -going.x, -going.z);
            m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0, false, false));
            if (damage > 0.1) Wonders.strike(level, p, m, (float) damage);
        }
    }

    // ------------------------------------------------------------------ Inhale / Exhale

    private static void inhale(ServerPlayer p, WonderDef w) {
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        List<Mob> in = new ArrayList<>();
        for (Mob m : near(level, eye, w.radius)) {
            Vec3 to = m.getBoundingBox().getCenter().subtract(eye);
            if (to.normalize().dot(look) < 0.6 || !p.hasLineOfSight(m)) continue;
            if (WonderMore.boss(m)) shove(m, new Vec3(-to.x, 0, -to.z).normalize().scale(0.35));
            else if (in.size() < Math.max(1, w.jumps)) in.add(m);
        }
        breaths.put(p.getUUID(), new Breath(w, in, level.getGameTime() + (long) (w.seconds * 20)));
        Net.fx(level, WonderWorksFx.BREATH, p.getId(), 1, (int) (w.seconds * 20), in.size(), eye.add(look.scale(4)), look);
        Sfx.at(level, p.getX(), p.getEyeY(), p.getZ(), "wonder_inhale", 1, 1);
    }

    /** True when they are let go. */
    private static boolean hold(ServerPlayer p, Breath s) {
        ServerLevel level = p.serverLevel();
        s.held.removeIf(m -> !m.isAlive() || m.level() != level);
        if (!p.isAlive() || level.getGameTime() > s.until || Wonders.of(p.getMainHandItem()) != s.w) {
            Net.fx(level, WonderWorksFx.BREATH, p.getId(), 0, 0, 0, p.getEyePosition(), p.getLookAngle());
            return true;
        }
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle(), end = WonderMore.wall(level, eye, eye.add(look.scale(5.2)), p);
        Vec3 mid = eye.add(look.scale(Math.max(1.6, end.distanceTo(eye) - 0.9)));
        s.age++;
        int n = s.held.size();
        for (int i = 0; i < n; i++) {
            Mob m = s.held.get(i);
            double a = s.age * 0.16 + i * 2 * Math.PI / Math.max(1, n), r = n == 1 ? 0 : 0.7 + 0.05 * n;
            Vec3 to = mid.add(Math.cos(a) * r, 0.35 * Math.sin(a * 2), Math.sin(a) * r).subtract(m.getBoundingBox().getCenter());
            double d = to.length();
            m.setDeltaMovement(to.scale(Math.min(1.15, d * 0.4) / Math.max(0.01, d)));
            m.hurtMarked = true;
            m.fallDistance = 0;
            if (s.age % 10 == 1) m.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20, 9, false, false));
        }
        return false;
    }

    private static void exhale(ServerPlayer p, WonderDef w) {
        ServerLevel level = p.serverLevel();
        Breath s = breaths.remove(p.getUUID());
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle(), flat = new Vec3(look.x, 0, look.z).normalize();
        List<Mob> out = s == null ? new ArrayList<>() : new ArrayList<>(s.held);
        out.removeIf(m -> !m.isAlive() || m.level() != level);
        boolean full = !out.isEmpty();
        if (!full) {
            // nobody in there: a gust
            for (Mob m : near(level, eye, 7)) {
                Vec3 to = m.getBoundingBox().getCenter().subtract(eye);
                if (to.normalize().dot(look) > 0.6 && p.hasLineOfSight(m)) out.add(m);
            }
        }
        Set<Integer> struck = new HashSet<>();
        for (Mob m : out) struck.add(m.getId());
        for (Mob m : out) {
            WonderMore.ram(p.getUUID(), m, w, flat.scale(full ? 1.95 : 1.0), struck, Math.max(0, w.jumps - 2));
            Wonders.strike(level, p, m, (float) (w.damage * (full ? 0.6 : 0.3)));
        }
        Net.fx(level, WonderWorksFx.BREATH, p.getId(), 2, 14, full ? 1 : 0, eye.add(look.scale(1.5)), look);
        Sfx.at(level, p.getX(), p.getEyeY(), p.getZ(), "wonder_exhale", 1.1F, full ? 0.9F : 1.15F);
    }

    // ------------------------------------------------------------------ Spectrum

    private static void colour(ServerPlayer p, WonderDef w, Mob m, int i) {
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        Vec3 c = m.getBoundingBox().getCenter();
        Stain s = stains.computeIfAbsent(m, k -> new Stain());
        if (now > s.until) s.colours = 0;
        s.until = now + (long) (w.seconds * 20);
        s.colours |= 1 << i;
        switch (i) {
            case 4 -> {                                                                             // fire
                m.setSecondsOnFire(4);
                Wonders.strike(level, p, m, (float) (w.damage * 0.4));
            }
            case 3 -> near(level, c, w.radius).stream().filter(o -> o != m).findFirst().ifPresent(o -> {   // lightning
                Net.beam(level, c, o.getBoundingBox().getCenter(), COLOURS[3]);
                Wonders.strike(level, p, o, (float) w.damage);
            });
            case 2 -> {                                                                             // acid
                softened.put(m, now + (long) (w.seconds * 20));
                level.sendParticles(ParticleTypes.ITEM_SLIME, c.x, c.y, c.z, 8, 0.25, 0.4, 0.25, 0.02);
            }
            case 1 -> {                                                                             // frost
                m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, WonderMore.boss(m) ? 0 : 2, false, false));
                m.setTicksFrozen(Math.max(m.getTicksFrozen(), 190));
            }
            default -> {                                                                            // force
                Net.fx(level, WonderFx.RING, -1, COLOURS[0], 8, 1.6F, c);
                for (Mob o : near(level, c, 2.8)) if (o != m) Wonders.strike(level, p, o, (float) (w.damage * 0.7));
            }
        }
        if (s.colours != 31) return;
        stains.remove(m);
        Net.fx(level, WonderWorksFx.PRISM, -1, 0, 16, 3.2F, c);
        Sfx.at(level, c.x, c.y, c.z, "wonder_prism", 1, 1);
        for (Mob o : near(level, c, 3.5)) Wonders.strike(level, p, o, (float) (w.damage * (o == m ? 4 : 4 * w.fraction)));
    }

    // ------------------------------------------------------------------ The Harvester

    private static void wilt(ServerPlayer p, Reap r) {
        r.open = false;
        if (r.streak == 0) return;
        r.streak = 0;
        Net.fx(p.serverLevel(), WonderWorksFx.REAP, p.getId(), 0, 0, 0, p.position());
        Sfx.to(p, "wonder_wilt", 0.5F, 1);
    }

    // ------------------------------------------------------------------ each tick

    private static void tick(MinecraftServer server) {
        for (Iterator<Map.Entry<Mob, Long>> it = chained.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Mob, Long> e = it.next();
            Mob m = e.getKey();
            if (!m.isAlive() || m.level().getGameTime() > e.getValue()) {
                it.remove();
                continue;
            }
            Vec3 v = m.getDeltaMovement();
            m.setDeltaMovement(0, Math.min(0, v.y), 0);
            m.hurtMarked = v.horizontalDistanceSqr() > 0.001 || v.y > 0;
            m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 9, false, false));
        }
        for (Field f : List.copyOf(fields)) {
            if (f.level.getGameTime() >= f.until || server.getPlayerList().getPlayer(f.by) == null) stop(f);
            else run(f);
        }
        balls.removeIf(WonderWorks::roll);
        for (Iterator<Map.Entry<UUID, Breath>> it = breaths.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Breath> e = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null || hold(p, e.getValue())) it.remove();
        }
        for (Map.Entry<UUID, Reap> e : reaps.entrySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p != null && e.getValue().open && p.level().getGameTime() - e.getValue().shot > 20) wilt(p, e.getValue());
        }
        reaps.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        bursts.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
    }
}
