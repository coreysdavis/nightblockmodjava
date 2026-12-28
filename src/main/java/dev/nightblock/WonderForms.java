package dev.nightblock;

import dev.nightblock.NbConfig.WeaponDef;
import dev.nightblock.NbConfig.WonderDef;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Eclipse weapons made from one gun in particular (0.101.0), and what they do on a shot or a kill rather than on a hit:
 *   repeat    Last Rites (M1911): the last round of a magazine fires every other shot of it again, wherever you now aim
 *   backblast Backblast (Sawn-off): a blast in front, and the one who fired is thrown backward (not when crouching)
 *   supply    Quartermaster (AK-47): a kill puts rounds into your other gun
 */
final class WonderForms {
    private WonderForms() {}

    /** Shots of this magazine so far, and the rounds that were left after the last one (more now: it was reloaded). */
    private static final String FIRED = "NbFired", LEFT = "NbLeft";

    private static final class Volley {
        final WonderDef wonder;
        int shots, done, wait = 6;
        Volley(WonderDef w, int shots) { wonder = w; this.shots = shots; }
    }

    /** Someone thrown by their own gun: where they are put back if they miss every island. */
    private static final class Flight {
        Vec3 safe;
        int age, landed;
        Flight(Vec3 safe) { this.safe = safe; }
    }

    private static final Map<UUID, Volley> volleys = new HashMap<>();
    private static final Map<UUID, Flight> flights = new HashMap<>();

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) tick(e.getServer());
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.server.ServerStoppedEvent e) -> {
            volleys.clear();
            flights.clear();
        });
        if (!ModList.get().isLoaded("tacz")) return;
        try {
            listen();
        } catch (ReflectiveOperationException | LinkageError e) {
            Nightblock.LOG.warn("Nightblock: this TaCZ does not tell when a gun is fired; Last Rites and Backblast only shoot", e);
        }
    }

    @SuppressWarnings("unchecked")
    private static void listen() throws ReflectiveOperationException {
        Class<Event> c = (Class<Event>) Class.forName("com.tacz.guns.api.event.common.GunFireEvent");
        Method shooter = c.getMethod("getShooter"), gun = c.getMethod("getGunItemStack"), side = c.getMethod("getLogicalSide");
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, c, e -> {
            try {
                if (side.invoke(e) == LogicalSide.SERVER && shooter.invoke(e) instanceof ServerPlayer s && CryptWares.stone(s)) {
                    if (e.isCancelable()) e.setCanceled(true);
                    return;
                }
                if (side.invoke(e) == LogicalSide.SERVER && shooter.invoke(e) instanceof ServerPlayer p) fired(p, (ItemStack) gun.invoke(e));
            } catch (ReflectiveOperationException ignored) { }
        });
    }

    /** A round is about to leave the gun: it is still counted in it. */
    private static void fired(ServerPlayer p, ItemStack gun) {
        WonderFeats.shot(p);
        Wares.stirred(p);
        Tarot.shot(p);
        WonderDef w = Wonders.of(gun);
        if (w == null || w.effect == null) return;
        if (w.effect.equals("repeat")) count(p, gun, w);
        else if (w.effect.equals("backblast")) blast(p, w);
        else WonderMore.fired(p, gun, w);
    }

    private static int rounds(CompoundTag t) {
        return t.getInt("GunCurrentAmmoCount") + (t.getBoolean("HasBulletInBarrel") ? 1 : 0);
    }

    // ------------------------------------------------------------------ Last Rites

    private static void count(ServerPlayer p, ItemStack gun, WonderDef w) {
        CompoundTag t = gun.getOrCreateTag();
        int now = rounds(t), before = t.getInt(LEFT) == now ? t.getInt(FIRED) : 0;
        t.putInt(LEFT, now - 1);
        t.putInt(FIRED, before + 1);
        if (now == 1 && before > 0) volleys.put(p.getUUID(), new Volley(w, Math.min(before, 24)));
    }

    /** One of the magazine's shots again. True when the last has gone. */
    private static boolean again(ServerPlayer p, Volley v) {
        if (!p.isAlive() || p.isSpectator() || Wonders.of(p.getMainHandItem()) != v.wonder) return true;
        if (--v.wait > 0) return false;
        v.wait = 2;
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        double range = Math.max(4, v.wonder.radius);
        Vec3 end = level.clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
        Mob hit = null;
        double best = eye.distanceToSqr(end);
        for (Mob m : Game.waveMobs(level)) {
            if (!m.isAlive()) continue;
            AABB box = m.getBoundingBox().inflate(0.35);
            Vec3 at = box.contains(eye) ? eye : box.clip(eye, end).orElse(null);
            if (at == null || at.distanceToSqr(eye) >= best) continue;
            best = at.distanceToSqr(eye);
            hit = m;
            end = at;
        }
        if (hit == null) {
            // it bends to a monster close beside the line
            double most = 0.982;        // about 11 degrees
            for (Mob m : Game.waveMobs(level)) {
                if (!m.isAlive()) continue;
                Vec3 to = m.getBoundingBox().getCenter().subtract(eye);
                double cos = to.normalize().dot(look);
                if (cos <= most || to.length() > range || !p.hasLineOfSight(m)) continue;
                most = cos;
                hit = m;
                end = m.getBoundingBox().getCenter();
            }
        }
        Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
        double a = v.done * 2.4;        // each from its own place around the gun, like mourners in a ring
        Vec3 from = eye.add(look.scale(1.4)).add(right.scale(0.34 + 0.22 * Math.cos(a))).add(0, -0.22 + 0.22 * Math.sin(a), 0);
        Net.beam(level, from, end, 0x7CC8FF);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, end.x, end.y, end.z, 5, 0.08, 0.08, 0.08, 0.03);
        Sfx.at(level, p.getX(), p.getEyeY(), p.getZ(), "wonder_toll", 0.8F, 0.75F + 0.75F * v.done / Math.max(1, v.shots));
        if (hit != null) Wonders.strike(level, p, hit, (float) v.wonder.damage);
        return ++v.done >= v.shots;
    }

    // ------------------------------------------------------------------ Backblast

    private static void blast(ServerPlayer p, WonderDef w) {
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        double r = Math.max(1, w.radius);
        for (Mob m : Game.waveMobs(level)) {
            if (!m.isAlive()) continue;
            Vec3 to = m.getBoundingBox().getCenter().subtract(eye);
            double d = Math.max(0, to.length() - m.getBbWidth() / 2);
            if (d > r || (d > 1.2 && to.normalize().dot(look) < 0.62) || !p.hasLineOfSight(m)) continue;
            m.knockback(1.1 * (1 - 0.5 * d / r), -to.x, -to.z);
            Wonders.strike(level, p, m, (float) (w.damage * (1 - w.fraction * d / r)));
        }
        Vec3 at = eye.add(look.scale(1.3)).add(0, -0.25, 0);
        for (int i = 0; i < 34; i++) {
            Vec3 v = look.scale(0.35 + level.random.nextDouble() * 0.55).add(level.random.nextGaussian() * 0.13, level.random.nextGaussian() * 0.13, level.random.nextGaussian() * 0.13);
            level.sendParticles(i % 3 == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.FLAME, at.x, at.y, at.z, 0, v.x, v.y, v.z, 1);
        }
        level.sendParticles(ParticleTypes.LAVA, at.x + look.x, at.y + look.y, at.z + look.z, 6, 0.3, 0.3, 0.3, 0);
        Net.sendHitStop(p, 5, 1.4F);
        if (!p.isShiftKeyDown() && !p.isPassenger() && !p.isFallFlying() && !p.getAbilities().flying) launch(level, p, look);
    }

    /** Thrown backward, as far as there is still something to land on. */
    private static void launch(ServerLevel level, ServerPlayer p, Vec3 look) {
        Vec3 back = new Vec3(-look.x, 0, -look.z);
        if (back.lengthSqr() < 1.0E-4) back = Vec3.directionFromRotation(0, p.getYRot()).scale(-1);
        back = back.normalize();
        double up = 0.34 + Math.max(0, -look.y) * 0.4;      // fired at the ground it lifts more than it pushes
        double push = 0.95 * Math.max(0.25, Math.sqrt(Math.max(0, 1 - look.y * look.y)));
        for (double k = 1; k > 0.2; k -= 0.2) {
            Vec3 v = back.scale(push * k).add(0, up * (0.6 + 0.4 * k), 0);
            Vec3 land = landing(level, p, v);
            if (land == null) continue;
            Flight f = flights.get(p.getUUID());
            if (f == null) flights.put(p.getUUID(), f = new Flight(p.onGround() ? p.position() : land));
            f.age = f.landed = 0;
            p.setDeltaMovement(v);
            p.hurtMarked = true;
            p.fallDistance = 0;
            return;
        }
    }

    /** Where someone thrown like this comes down, or null: over the edge, or too deep. */
    private static Vec3 landing(ServerLevel level, ServerPlayer p, Vec3 v) {
        AABB box = p.getBoundingBox();
        Vec3 dir = new Vec3(v.x, 0, v.z).normalize();
        double vx = v.x, vy = v.y, vz = v.z, startY = p.getY();
        for (int i = 0; i < 60; i++) {
            if (!level.noCollision(p, box.move(vx, 0, vz))) vx = vz = 0;
            box = box.move(vx, 0, vz);
            if (vy > 0) {
                if (level.noCollision(p, box.move(0, vy, 0))) box = box.move(0, vy, 0);
                else vy = 0;
            } else if (level.noCollision(p, box.move(0, vy, 0))) {
                box = box.move(0, vy, 0);
            } else {
                Vec3 at = new Vec3(box.getCenter().x, box.minY, box.getCenter().z);
                // and a step to spare beyond it, for the slide
                return ground(level, at) && (vx == 0 && vz == 0 || ground(level, at.add(dir.scale(1.2)))) ? at : null;
            }
            if (box.minY < startY - 6) return null;
            vx *= 0.91;
            vz *= 0.91;
            vy = (vy - 0.08) * 0.98;
        }
        return null;
    }

    /** Something to stand on at most a few blocks below. */
    private static boolean ground(ServerLevel level, Vec3 at) {
        BlockPos b = BlockPos.containing(at.x, at.y + 0.1, at.z);
        for (int i = 0; i < 5; i++) if (!level.getBlockState(b.below(i)).getCollisionShape(level, b.below(i)).isEmpty()) return true;
        return false;
    }

    /** True when the flight is over. */
    private static boolean fly(ServerPlayer p, Flight f) {
        if (!p.isAlive() || p.isSpectator() || p.getAbilities().flying || p.isPassenger() || p.isInWater()) return true;
        p.fallDistance = 0;
        f.age++;
        // a second more once down: whoever fires while walking backward lands still walking
        if (f.age > 3 && (p.onGround() || f.landed > 0) && ++f.landed > 20 && (p.onGround() || p.getY() > f.safe.y - 1)) return true;
        ServerLevel level = p.serverLevel();
        if (f.age < 12) level.sendParticles(ParticleTypes.SMOKE, p.getX(), p.getY() + 0.4, p.getZ(), 3, 0.12, 0.12, 0.12, 0.01);
        if (p.getY() > f.safe.y - 4) return false;
        for (int y = 0; y < 24; y++) {
            BlockPos b = p.blockPosition().below(y);
            if (!level.getBlockState(b).getCollisionShape(level, b).isEmpty()) return false;     // a lower island will catch them
        }
        if (!ground(level, f.safe)) return true;       // the place is gone: the usual rules of the void
        p.teleportTo(level, f.safe.x, f.safe.y, f.safe.z, p.getYRot(), p.getXRot());
        p.setDeltaMovement(Vec3.ZERO);
        p.hurtMarked = true;
        level.sendParticles(ParticleTypes.POOF, p.getX(), p.getY() + 0.8, p.getZ(), 16, 0.3, 0.5, 0.3, 0.03);
        return true;
    }

    // ------------------------------------------------------------------ Quartermaster

    /** A wave monster died by this player's gun. */
    static void onKill(ServerPlayer p, Mob mob) {
        if (Melee.swiping) return;
        ItemStack held = p.getMainHandItem();
        WonderDef w = Wonders.of(held);
        if (w == null || w.effect == null) return;
        if (!w.effect.equals("supply")) {
            WonderWorks.kill(p, mob, w);
            return;
        }
        // the emptiest of the other guns
        ItemStack to = ItemStack.EMPTY;
        double least = 2;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (st == held || Weapons.of(st) == null || !Wonders.isTaczGun(st)) continue;
            int mag = Gunsmith.magazine(st), most = st.getTag().getInt(Weapons.of(st).maxAmmoTag);
            if (mag <= 0) continue;
            double full = (rounds(st.getTag()) + st.getTag().getInt(Weapons.of(st).ammoTag)) / (double) (mag + Math.max(1, most));
            if (full < least) {
                least = full;
                to = st;
            }
        }
        if (to.isEmpty()) return;
        WeaponDef def = Weapons.of(to);
        CompoundTag t = to.getTag();
        int mag = Gunsmith.magazine(to), give = Math.max(1, (int) Math.ceil(mag * w.fraction));
        int in = Math.min(give, Math.max(0, mag - t.getInt("GunCurrentAmmoCount")));
        int most = t.getInt(def.maxAmmoTag), spare = Math.min(give - in, Math.max(0, most - t.getInt(def.ammoTag)));
        if (in + spare <= 0) return;
        t.putInt("GunCurrentAmmoCount", t.getInt("GunCurrentAmmoCount") + in);
        if (spare > 0) t.putInt(def.ammoTag, t.getInt(def.ammoTag) + spare);
        Sfx.to(p, "wonder_supply", 0.55F, 0.95F + p.getRandom().nextFloat() * 0.12F);
        p.serverLevel().sendParticles(ParticleTypes.WAX_ON, mob.getX(), mob.getY() + mob.getBbHeight() * 0.6, mob.getZ(), 8, 0.25, 0.35, 0.25, 0.2);
    }

    private static void tick(MinecraftServer server) {
        for (Iterator<Map.Entry<UUID, Volley>> it = volleys.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Volley> e = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null || again(p, e.getValue())) it.remove();
        }
        for (Iterator<Map.Entry<UUID, Flight>> it = flights.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Flight> e = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null || fly(p, e.getValue())) it.remove();
        }
    }
}
