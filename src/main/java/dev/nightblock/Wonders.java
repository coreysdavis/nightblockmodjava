package dev.nightblock;

import dev.nightblock.NbConfig.Settings;
import dev.nightblock.NbConfig.WeaponDef;
import dev.nightblock.NbConfig.WonderDef;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Eclipse weapons (0.40.0): the Eclipse Nexus turns the gun in your hand into something else entirely, once.
 *
 * An Eclipse weapon is a TaCZ gun of Nightblock's own (shipped in the jar, made by tools/make_wonders.py): it borrows
 * the shape and hand movements of one of TaCZ's guns but has its own skin, sounds, muzzle flash, glowing bolts and
 * shooting (rate, magazine, bullet speed, spread, how many monsters a bolt goes through). The gun keeps its Nightblock
 * identity (NbWeapon), its Amplifier level and its workshop installs; NbWonder says which wonder it became.
 * On top of TaCZ's bolt, each hit does the wonder's own thing here: a starburst, a bubble, or chain lightning.
 *
 * Eclipse Nexuses stand in every zone structure's vault and arrive with an island late in a run.
 */
final class Wonders {
    private Wonders() {}

    static final String TAG = "NbWonder";

    static WonderDef byId(String id) {
        List<WonderDef> l = NbConfig.settings.wonders;
        if (l == null || id == null || id.isEmpty()) return null;
        for (WonderDef w : l) if (w != null && id.equals(w.id)) return w;
        return null;
    }

    static WonderDef of(ItemStack st) {
        return st.isEmpty() || !st.hasTag() || !st.getTag().contains(TAG) ? null : byId(st.getTag().getString(TAG));
    }

    /** The Eclipse weapon a gun from this board becomes, or null. */
    static WonderDef forGun(WeaponDef def) {
        List<WonderDef> l = NbConfig.settings.wonders;
        if (def == null || l == null || def.board == null) return null;
        // a wonder of this gun's own comes before the one of its board (0.101.0)
        for (WonderDef w : l) if (w != null && w.guns != null && def.id != null && w.guns.contains(def.id) && w.gun != null && !w.gun.isEmpty()) return w;
        for (WonderDef w : l) {
            if (w == null || w.boards == null || w.gun == null || w.gun.isEmpty()) continue;
            for (String b : w.boards) if (b != null && b.equalsIgnoreCase(def.board)) return w;
        }
        return null;
    }

    static boolean isTaczGun(ItemStack st) {
        return st.hasTag() && st.getTag().contains("GunId") && !st.getTag().getBoolean(Weapons.TAG_FALLBACK);
    }

    // ------------------------------------------------------------------ the Eclipse Nexus

    /** Used with a gun in hand: makes it an Eclipse weapon at once if you can pay. */
    static void engine(ServerPlayer p, BlockPos at) {
        Settings s = NbConfig.settings;
        ItemStack held = p.getMainHandItem();
        if (EclipseBows.engine(p, at)) return;                                // 0.178.0: a bow or crossbow
        if (EclipseTools.engine(p, at)) return;                               // 0.162.0: a tool in hand
        WeaponDef def = Weapons.of(held);
        if (def == null) {
            Machines.refuse(p, "Hold the gun (or the bow, crossbow, pickaxe, axe, shovel or sword) you want to change and press F (interact) on the Eclipse Nexus.");
            return;
        }
        WonderDef have = of(held);
        if (have != null) {
            undo(p, held, def, have, at);
            return;
        }
        WonderDef w = forGun(def);
        if (w == null || !isTaczGun(held)) {
            Machines.refuse(p, "The Eclipse Nexus does not know what to make of your " + def.name + ".");
            return;
        }
        int cost = Trials.cost(p, w);
        if (Trials.on(p.server)) {
            // 0.140.0: the moon trial. Nothing is paid or changed yet: that happens only if the trial is won.
            String no = Trials.refusal(p);
            if (no != null) {
                Machines.refuse(p, no);
                return;
            }
            if (!p.isCreative() && Game.emeralds(p) < cost) {
                Machines.refuse(p, "The Eclipse Nexus costs " + cost + " emeralds" + (cost > s.wonderCost ? " to try again today" : "")
                        + ". You have " + Game.emeralds(p) + ".");
                return;
            }
            if (Trials.start(p, w, cost, at)) return;
        }
        if (!Game.pay(p, cost)) {
            Machines.refuse(p, "The Eclipse Nexus costs " + cost + " emeralds. You have " + Game.emeralds(p) + ".");
            return;
        }
        become(held, w);
        made(p, held, def, w, at);
    }

    /** The gun in hand has just become an Eclipse weapon (at once, or by winning its trial): pockets, cards, sounds. */
    static void made(ServerPlayer p, ItemStack held, WeaponDef def, WonderDef w, BlockPos at) {
        int back = Gunsmith.dropUnfit(p, held);
        // 0.178.0: full to the top of a bigger magazine, if it kept one.
        if (w.mag > 0 && Gunsmith.magazine(held) > w.mag) held.getOrCreateTag().putInt("GunCurrentAmmoCount", Gunsmith.magazine(held));
        Notices.to(p, Notices.card(held.copy(), ChatFormatting.LIGHT_PURPLE, w.name + "!", net.minecraft.network.chat.Component.literal(w.desc),
                net.minecraft.network.chat.Component.literal("The Eclipse Nexus hums... your " + def.name + " is now the " + w.name + "! " + w.desc
                        + (back > 0 ? " Its old attachments that no longer fit are in your pockets." : ""))));
        if (p.level() instanceof ServerLevel sl) {
            Sfx.at(sl, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, "wonder_engine", 1.0F, 1.0F);
            sl.sendParticles(ParticleTypes.END_ROD, at.getX() + 0.5, at.getY() + 1.6, at.getZ() + 0.5, 40, 0.3, 0.6, 0.3, 0.08);
            sl.sendParticles(ParticleTypes.ENCHANT, p.getX(), p.getY() + 1.2, p.getZ(), 80, 0.5, 0.6, 0.5, 0.6);
            for (ServerPlayer other : sl.players()) {
                if (other != p && other.distanceToSqr(p) < 48 * 48) {
                    Notices.to(other, Notices.about(p, ChatFormatting.LIGHT_PURPLE, p.getName().getString() + " made a " + w.name, "At the Eclipse Nexus.", ""));
                }
            }
        }
    }

    /** Makes a gun the given Eclipse weapon, as the Eclipse Nexus does. */
    static void become(ItemStack held, WonderDef w) {
        CompoundTag tag = held.getOrCreateTag();
        tag.putString("GunId", w.gun);
        tag.remove("GunDisplayId");
        tag.putString("GunFireMode", w.fireMode == null || w.fireMode.isEmpty() ? "SEMI" : w.fireMode.toUpperCase(java.util.Locale.ROOT));
        tag.putInt("GunCurrentAmmoCount", Math.max(0, w.mag));
        tag.putBoolean("HasBulletInBarrel", w.mag > 0);
        tag.putString(TAG, w.id);
        Weapons.refill(held);
        Weapons.name(held);
    }

    // ------------------------------------------------------------------ and back again (0.178.0)

    static boolean undoable(ItemStack st) {
        WeaponDef def = Weapons.of(st);
        return NbConfig.settings.wonderUndoTicks > 0 && def != null && of(st) != null && isTaczGun(st) && isTaczGun(Weapons.create(def));
    }

    /** The gun an Eclipse weapon was made from, with its level and mods, and as full as that one was. */
    static ItemStack plain(ItemStack st) {
        ItemStack out = st.copy();
        WeaponDef def = Weapons.of(st);
        CompoundTag was = Weapons.create(def).getOrCreateTag(), t = out.getOrCreateTag();
        int mag = Gunsmith.magazine(st), most = t.getInt(def.maxAmmoTag);
        double in = mag <= 0 ? 1 : Math.min(1, t.getInt("GunCurrentAmmoCount") / (double) mag), spare = most <= 0 ? 1 : Math.min(1, t.getInt(def.ammoTag) / (double) most);
        for (String k : new String[]{TAG, WonderActs.STILL, "NbFired", "NbLeft", "GunDisplayId", "display"}) t.remove(k);
        for (String k : new String[]{"GunId", "GunFireMode", "HasBulletInBarrel", "GunDisplayId"}) if (was.contains(k)) t.put(k, was.get(k).copy());
        Weapons.refill(out);
        t.putInt(def.ammoTag, (int) (t.getInt(def.ammoTag) * spare));
        t.putInt("GunCurrentAmmoCount", (int) (Math.max(was.getInt("GunCurrentAmmoCount"), Gunsmith.magazine(out)) * in));
        if (in <= 0) t.putBoolean("HasBulletInBarrel", false);
        Weapons.belt(out);
        Weapons.name(out);
        return out;
    }

    /** /nb debug undo: every Eclipse weapon made at level 2, half empty, and turned back; what differs from the gun it was. */
    static String checkUndo() {
        int n = 0;
        StringBuilder bad = new StringBuilder();
        for (WeaponDef def : NbConfig.weapons) {
            WonderDef w = forGun(def);
            ItemStack gun = Weapons.create(def);
            if (w == null || !isTaczGun(gun)) continue;
            gun.getOrCreateTag().putInt(Weapons.TAG_TIER, 2);
            Weapons.refill(gun);
            Weapons.name(gun);
            ItemStack back = gun.copy();
            become(back, w);
            boolean can = undoable(back);
            back = plain(back);
            n++;
            if (!can || !ItemStack.isSameItemSameTags(gun, back)) bad.append("\n").append(def.id).append(can ? "" : " (cannot)").append(": ").append(gun.getTag()).append("  ->  ").append(back.getTag());
        }
        return n + " turned back" + (bad.length() == 0 ? ", all as they were" : bad);
    }

    /** F held at the Nexus with an Eclipse weapon. Held longer than to buy: what was paid for it is gone. */
    private static void undo(ServerPlayer p, ItemStack held, WeaponDef def, WonderDef have, BlockPos at) {
        if (!undoable(held)) {
            Machines.refuse(p, "Your " + have.name + " is already an Eclipse weapon.");
            return;
        }
        ItemStack out = plain(held);
        if (!Hold.ready(p, out, NbConfig.settings.wonderUndoTicks)) return;
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, out);
        Gunsmith.dropUnfit(p, out);
        Game.tell(p, "Your " + have.name + " is a " + def.name + " again.", ChatFormatting.LIGHT_PURPLE);
        ServerLevel level = p.serverLevel();
        Sfx.at(level, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, "wonder_engine", 0.9F, 0.6F);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.getX() + 0.5, at.getY() + 1.6, at.getZ() + 0.5, 50, 0.3, 0.6, 0.3, 0.05);
    }

    /** /nb wonders (testing): a ready Eclipse weapon, made from the first gun that becomes it. Empty if none can. */
    static ItemStack make(WonderDef w) {
        for (int pass = 0; pass < 2; pass++) for (WeaponDef def : NbConfig.weapons) {
            // first a gun that becomes it; else (a board-wide wonder every gun of the board has outgrown) any gun of its boards
            if (def == null || (pass == 0 ? forGun(def) != w : def.board == null || w.boards == null
                    || w.boards.stream().noneMatch(def.board::equalsIgnoreCase))) continue;
            ItemStack st = Weapons.create(def);
            if (st.isEmpty() || !isTaczGun(st)) continue;
            become(st, w);
            return st;
        }
        return ItemStack.EMPTY;
    }

    /** What the Eclipse Nexus would do to the gun in hand (the action-bar hint). */
    static String hint(ServerPlayer p, ItemStack held) {
        String bow = EclipseBows.hint(held);
        if (bow != null) return bow;
        String tool = EclipseTools.hint(held);                                  // 0.162.0: a tool in hand
        if (tool != null) return tool;
        WeaponDef def = Weapons.of(held);
        WonderDef maybe = def == null ? null : forGun(def);
        int cost = maybe == null ? NbConfig.settings.wonderCost : Trials.cost(p, maybe);
        if (def == null) return "Eclipse Nexus: hold a gun and press F (interact) to make it an Eclipse weapon, " + cost + " emeralds";
        WonderDef have = of(held);
        if (have != null) return undoable(held) ? "Hold F: your " + have.name + " becomes a " + def.name + " again, nothing paid back"
                : "Your " + have.name + " is already an Eclipse weapon";
        WonderDef w = forGun(def);
        if (w == null || !isTaczGun(held)) return "The Eclipse Nexus cannot change your " + def.name;
        if (Trials.on(p.server)) {
            String no = Trials.refusal(p);
            if (no != null) return no;
            return "Eclipse Nexus: win the moon's trial and your " + def.name + " becomes the " + w.name + " (" + cost + " emeralds, paid only if you win), press F. " + w.desc;
        }
        return "Eclipse Nexus: your " + def.name + " becomes the " + w.name + " for " + cost + " emeralds, press F. " + w.desc;
    }

    // ------------------------------------------------------------------ what each hit does

    private static boolean busy;
    private static final Map<UUID, Long> lastZap = new HashMap<>(), lastBurst = new HashMap<>();
    private static final DustParticleOptions BUBBLE = new DustParticleOptions(new Vector3f(0.55F, 0.95F, 1.0F), 1.4F);
    private static final DustParticleOptions STAR = new DustParticleOptions(new Vector3f(1.0F, 0.9F, 0.45F), 1.2F);

    /** A player hit a wave monster: the Eclipse weapon in their hand adds its effect. */
    static void onHit(ServerPlayer attacker, Mob target, float amount) {
        if (busy) return;
        WonderDef w = of(attacker.getMainHandItem());
        if (w == null || w.effect == null || !(target.level() instanceof ServerLevel level)) return;
        busy = true;
        try {
            switch (w.effect) {
                case "starburst" -> starburst(level, attacker, target, amount, w);
                case "bubble" -> bubble(level, target, w);
                case "chain" -> chain(level, attacker, target, amount, w);
                case "stars" -> WonderShots.onHit(attacker, target, w);
                default -> WonderMore.hit(attacker, target, amount, w);
            }
        } finally {
            busy = false;
        }
    }

    /** Damage by an Eclipse weapon that is not one of its bullets: sets off no hit effect of its own. */
    static void strike(ServerLevel level, ServerPlayer by, Mob m, float damage) {
        boolean was = busy;
        busy = true;
        try {
            hurt(level, by, m, damage);
        } finally {
            busy = was;
        }
    }

    private static void hurt(ServerLevel level, ServerPlayer by, Mob m, float damage) {
        if (damage <= 0 || !m.isAlive()) return;
        m.invulnerableTime = 0;
        m.hurt(level.damageSources().playerAttack(by), (float) (damage * Game.keepUpNow()));
    }

    /** Glimmer Lance: the bolt bursts into starlight where it lands, hurting every other monster close by. */
    private static void starburst(ServerLevel level, ServerPlayer by, Mob target, float amount, WonderDef w) {
        // One burst a tick for each player: a bolt that pierces a crowd bursts once, not once for every monster in it.
        long now = level.getGameTime();
        Long last = lastBurst.get(by.getUUID());
        if (last != null && last == now) return;
        lastBurst.put(by.getUUID(), now);
        double x = target.getX(), y = target.getY() + target.getBbHeight() * 0.6, z = target.getZ();
        double r = Math.max(0.5, w.radius);
        for (Mob m : Game.waveMobs(level)) {
            if (m == target || !m.isAlive() || m.distanceToSqr(x, y, z) > r * r) continue;
            hurt(level, by, m, (float) (amount * w.fraction));
        }
        level.sendParticles(ParticleTypes.END_ROD, x, y, z, 18, 0.1, 0.1, 0.1, 0.18);
        level.sendParticles(STAR, x, y, z, 24, r * 0.4, r * 0.3, r * 0.4, 0.0);
        level.sendParticles(ParticleTypes.FLASH, x, y, z, 1, 0, 0, 0, 0);
        Sfx.at(level, x, y, z, "wonder_burst", 0.7F, 0.9F + level.random.nextFloat() * 0.25F);
    }

    /** Bubble Burster: the monster is caught in a bubble and floats up, kicking, for a moment. Bosses are only slowed. */
    private static void bubble(ServerLevel level, Mob target, WonderDef w) {
        int ticks = (int) Math.round(Math.max(0.2, w.seconds) * 20);
        boolean boss = target.getPersistentData().getBoolean(Game.BOSS);
        if (!boss && !target.hasEffect(MobEffects.LEVITATION)) {
            target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, ticks, 0, false, false));
        }
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks + 30, boss ? 1 : 3, false, false));
        double x = target.getX(), y = target.getY() + target.getBbHeight() * 0.5, z = target.getZ();
        double rad = Math.max(0.6, target.getBbWidth() * 0.9);
        for (int i = 0; i < 20; i++) {
            double a = level.random.nextDouble() * Math.PI * 2, b = Math.acos(2 * level.random.nextDouble() - 1);
            level.sendParticles(BUBBLE, x + rad * Math.sin(b) * Math.cos(a), y + rad * Math.cos(b), z + rad * Math.sin(b) * Math.sin(a), 1, 0, 0, 0, 0);
        }
        level.sendParticles(ParticleTypes.BUBBLE_POP, x, y, z, 10, rad * 0.5, rad * 0.5, rad * 0.5, 0.05);
        Sfx.at(level, x, y, z, "wonder_pop", 0.5F, 0.85F + level.random.nextFloat() * 0.4F);
    }

    /** A Bubble Grenade (0.163.0): every monster near where it went off is lifted. */
    static void bubbleAt(ServerPlayer p, WonderDef w, net.minecraft.world.phys.Vec3 at, double reach) {
        ServerLevel level = p.serverLevel();
        for (Mob m : Game.waveMobs(level)) if (m.isAlive() && m.distanceToSqr(at) < reach * reach) bubble(level, m, w);
        level.sendParticles(ParticleTypes.BUBBLE_POP, at.x, at.y + 0.5, at.z, 40, reach * 0.4, 0.5, reach * 0.4, 0.05);
    }

    /** A Storm Grenade (0.163.0): lightning to the nearest monster, and from it on as the Storm Singer's does. */
    static void stormAt(ServerPlayer p, WonderDef w, net.minecraft.world.phys.Vec3 at, double reach, float damage) {
        ServerLevel level = p.serverLevel();
        Mob first = null;
        double best = reach * reach;
        for (Mob m : Game.waveMobs(level)) {
            double d = m.distanceToSqr(at);
            if (m.isAlive() && d < best) {
                best = d;
                first = m;
            }
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 0.4, at.z, 25, 0.3, 0.3, 0.3, 0.3);
        if (first == null) return;
        Net.bolt(level, at.add(0, 0.3, 0), first.position().add(0, first.getBbHeight() * 0.6, 0));
        hurt(level, p, first, damage);
        chain(level, p, first, damage, w);
        Sfx.at(level, at.x, at.y, at.z, "wonder_zap", 0.8F, 0.8F);
    }

    /** Storm Singer: lightning leaps from the monster hit to the nearest others, one after another. */
    private static void chain(ServerLevel level, ServerPlayer by, Mob target, float amount, WonderDef w) {
        List<Mob> hit = new ArrayList<>();
        hit.add(target);
        Mob from = target;
        double r2 = w.radius * w.radius;
        List<? extends Mob> all = Game.waveMobs(level);
        for (int jump = 0; jump < Math.max(0, w.jumps); jump++) {
            Mob next = null;
            double best = r2;
            for (Mob m : all) {
                if (hit.contains(m) || !m.isAlive()) continue;
                double d = m.distanceToSqr(from);
                if (d < best) {
                    best = d;
                    next = m;
                }
            }
            if (next == null) break;
            bolt(level, from, next);
            hurt(level, by, next, (float) (amount * w.fraction));
            hit.add(next);
            from = next;
        }
        if (hit.size() > 1) {
            long now = level.getGameTime();
            Long last = lastZap.get(by.getUUID());
            if (last == null || now - last >= 4) {
                lastZap.put(by.getUUID(), now);
                Sfx.at(level, target.getX(), target.getY() + 1, target.getZ(), "wonder_zap", 0.6F, 0.9F + level.random.nextFloat() * 0.3F);
            }
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(), 6, 0.2, 0.3, 0.2, 0.1);
    }

    private static void bolt(ServerLevel level, Mob a, Mob b) {
        double sx = a.getX(), sy = a.getY() + a.getBbHeight() * 0.6, sz = a.getZ();
        double ex = b.getX(), ey = b.getY() + b.getBbHeight() * 0.6, ez = b.getZ();
        Net.bolt(level, new net.minecraft.world.phys.Vec3(sx, sy, sz), new net.minecraft.world.phys.Vec3(ex, ey, ez));
        level.sendParticles(ParticleTypes.FLASH, ex, ey, ez, 1, 0, 0, 0, 0);
        int steps = 12;
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            double jitter = i == 0 || i == steps ? 0 : 0.25;
            double jx = (level.random.nextDouble() - 0.5) * jitter, jy = (level.random.nextDouble() - 0.5) * jitter, jz = (level.random.nextDouble() - 0.5) * jitter;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, sx + (ex - sx) * t + jx, sy + (ey - sy) * t + jy, sz + (ez - sz) * t + jz, 1, 0, 0, 0, 0);
            if (i % 3 == 0) level.sendParticles(ParticleTypes.END_ROD, sx + (ex - sx) * t, sy + (ey - sy) * t, sz + (ez - sz) * t, 1, 0, 0, 0, 0);
        }
    }
}
