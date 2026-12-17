package dev.nightblock;

import dev.nightblock.NbConfig.MobEntry;
import dev.nightblock.NbConfig.Settings;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Works out where a monster from another mod belongs, from its own numbers.
 *
 * The yardstick is how long one player needs to shoot it dead on the night it first appears. A player's damage per
 * second on night n is taken as planFirepowerBase + planFirepowerPerNight * (n - 1): the starting pistol at about 60%
 * accuracy on night 1, an SMG by night 3, a rifle around night 6, and weapon upgrades after that - which is what the
 * emeralds from the nights before buy. A monster's toughness is its health (armour counted in), raised for fast and for
 * ranged monsters, and it grows by healthPerRound each night like everything else.
 *
 *   common  : dead in planCommonSeconds  (2 s)  by night planCommonMaxNight at the latest
 *   special : dead in planSpecialSeconds (5 s), only a few alive at once
 *   boss    : dead in planBossSeconds    (15 s), boss nights only; if even that is not reachable by planBossMaxNight
 *             its health is scaled down until it is
 *
 * Its hit is capped so that it takes at least four (common), three (special) or about two and a half (boss) hits to
 * down a player on 20 health, and its speed is capped at planMaxSpeed.
 */
final class Balance {
    private Balance() {}

    static final class Stats {
        ResourceLocation id;
        String name = "";
        double health, damage, speed, armor;
        boolean flying, ranged, hostile;
        String skip;
    }

    /** Reads a monster's numbers by building one without putting it in the world. */
    static Stats probe(ServerLevel level, ResourceLocation id) {
        Stats st = new Stats();
        st.id = id;
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(id);
        if (type == null) {
            st.skip = "no such entity";
            return st;
        }
        st.name = type.getDescription().getString();
        Entity ent;
        try {
            ent = type.create(level);
        } catch (Throwable t) {
            st.skip = "could not be created";
            return st;
        }
        if (!(ent instanceof Mob mob)) {
            st.skip = "not a mob";
            if (ent != null) ent.discard();
            return st;
        }
        st.health = mob.getMaxHealth();
        st.damage = attr(mob, Attributes.ATTACK_DAMAGE);
        st.speed = attr(mob, Attributes.MOVEMENT_SPEED);
        st.armor = attr(mob, Attributes.ARMOR);
        st.flying = mob instanceof FlyingMob || mob instanceof FlyingAnimal || mob.isNoGravity();
        st.ranged = mob instanceof RangedAttackMob;
        st.hostile = mob instanceof Enemy || type.getCategory() == MobCategory.MONSTER;
        if (mob instanceof WaterAnimal || type.getCategory().getName().startsWith("water")) st.skip = "lives in water";
        else if (!st.hostile) st.skip = "not hostile";
        else if (st.health <= 1.0) st.skip = "no health to speak of";
        else if (!st.flying && st.speed < 0.02) st.skip = "does not move";
        mob.discard();
        return st;
    }

    private static double attr(Mob mob, Attribute a) {
        return mob.getAttributes().hasAttribute(a) ? mob.getAttributeValue(a) : 0.0;
    }

    static double firepower(int night) {
        Settings s = NbConfig.settings;
        return Math.max(1.0, s.planFirepowerBase + s.planFirepowerPerNight * (night - 1));
    }

    static double toughness(Stats st) {
        Settings s = NbConfig.settings;
        double hp = st.health / (1.0 - Math.min(20.0, Math.max(0.0, st.armor)) / 25.0 * Math.max(0.0, Math.min(1.0, s.planArmorWeight)));
        double speed = Math.min(st.speed, s.planMaxSpeed);   // faster ones are slowed to this anyway
        double pace = st.flying ? 1.3 : Math.max(0.8, Math.min(1.8, speed / 0.23));
        return hp * pace * (st.ranged ? 1.2 : 1.0);
    }

    /** Seconds one player needs to kill it on that night. */
    static double seconds(Stats st, int night) {
        return toughness(st) * (1.0 + NbConfig.settings.healthPerRound * (night - 1)) / firepower(night);
    }

    static MobEntry plan(Stats st) {
        Settings s = NbConfig.settings;
        MobEntry e = new MobEntry();
        e.entity = st.id.toString();
        e.name = st.name;
        int night = -1;
        if (!st.flying) {
            for (int n = 1; n <= s.planCommonMaxNight && night < 0; n++) if (seconds(st, n) <= s.planCommonSeconds) night = n;
        }
        double hitCap;
        if (night > 0) {
            e.weight = 4;
            hitCap = s.planCommonMaxHit;
        } else {
            for (int n = 3; n <= s.planSpecialMaxNight && night < 0; n++) if (seconds(st, n) <= s.planSpecialSeconds) night = n;
            if (night > 0 || s.bossEvery <= 0) {
                e.special = true;
                e.weight = 3;
                hitCap = s.planSpecialMaxHit;
                if (night < 0) {
                    night = s.planSpecialMaxNight;
                    e.healthMult = clampMult(s.planSpecialSeconds / seconds(st, night));
                }
            } else {
                e.boss = true;
                e.weight = 6;
                hitCap = s.planBossMaxHit;
                int last = Math.max(s.bossEvery, s.planBossMaxNight - s.planBossMaxNight % s.bossEvery);
                for (int n = s.bossEvery; n <= last && night < 0; n += s.bossEvery) if (seconds(st, n) <= s.planBossSeconds) night = n;
                if (night < 0) {
                    night = last;
                    e.healthMult = clampMult(s.planBossSeconds / seconds(st, night));
                }
            }
        }
        e.minRound = night;
        double hit = st.damage * (1.0 + s.damagePerRound * (night - 1));
        if (hit > hitCap) e.damageMult = Math.max(0.001, Math.round(hitCap / hit * 1000.0) / 1000.0);
        if (st.speed > s.planMaxSpeed) e.speedMult = clampMult(s.planMaxSpeed / st.speed);
        double ttk = seconds(st, night) * e.healthMult;
        e.emeralds = e.boss ? (int) Math.max(15, Math.min(40, Math.round(15 + ttk)))
                : e.special ? (int) Math.max(2, Math.min(8, Math.round(1 + ttk)))
                : (int) Math.max(1, Math.min(3, Math.round(ttk)));
        return e;
    }

    private static double clampMult(double v) {
        return Math.max(0.02, Math.min(1.0, Math.round(v * 100.0) / 100.0));
    }

    static String describe(Stats st, MobEntry e) {
        return String.format(Locale.ROOT, "%s: %.0f health, %.1f damage, speed %.2f%s%s -> %s from night %d, health x%.2f, damage x%.2f, %d emeralds (%.1f s to kill then)",
                st.name, st.health, st.damage, st.speed, st.flying ? ", flies" : "", st.ranged ? ", ranged" : "",
                e.boss ? "boss" : e.special ? "special" : "common", e.minRound, e.healthMult, e.damageMult, e.emeralds, seconds(st, e.minRound) * e.healthMult);
    }

    /**
     * Adds every suitable monster of a mod ("all" for every mod) that the roster has not been offered before.
     * Returns what was added, by mod.
     */
    static Map<String, Integer> importMod(ServerLevel level, String mod) {
        Map<String, Integer> added = new TreeMap<>();
        List<String> skip = NbConfig.settings.importSkip == null ? List.of() : NbConfig.settings.importSkip;
        boolean changed = false;
        List<MobEntry> fresh = new ArrayList<>();
        for (ResourceLocation id : Menus.addable()) {
            String ns = id.getNamespace();
            if (ns.equals("minecraft") || ns.equals(Nightblock.MODID)) continue;
            if (!mod.equals("all") && !mod.equals(ns)) continue;
            if (!NbConfig.imported.add(id.toString())) continue;
            changed = true;
            if (skip.contains(id.toString()) || skip.contains(ns + ":*")) continue;
            Stats st = probe(level, id);
            if (st.skip != null) continue;
            MobEntry e = plan(st);
            fresh.add(e);
            NbConfig.mobs.add(e);
            added.merge(ns, 1, Integer::sum);
        }
        // A mod that ships the same monster as many entity types (fifteen "Unown") should not fill the night with it.
        Map<String, Integer> sameName = new TreeMap<>();
        for (MobEntry e : fresh) sameName.merge(e.entity.substring(0, e.entity.indexOf(':')) + "/" + e.name, 1, Integer::sum);
        for (MobEntry e : fresh) {
            int k = sameName.get(e.entity.substring(0, e.entity.indexOf(':')) + "/" + e.name);
            if (k > 1) e.weight = Math.max(1, Math.round(e.weight / (float) k));
        }
        if (changed) NbConfig.saveImported();
        if (!added.isEmpty()) NbConfig.saveMobs();
        return added;
    }

    static void autoImport(MinecraftServer server) {
        if (!NbConfig.settings.autoAddModMonsters) return;
        Map<String, Integer> added = importMod(server.overworld(), "all");
        if (!added.isEmpty()) Nightblock.LOG.info("Nightblock added monsters from other mods to the night roster: {}", added);
    }

    /** A plan for one monster, or null when it is not something to fight. */
    static MobEntry planFor(ServerLevel level, ResourceLocation id) {
        Stats st = probe(level, id);
        return st.skip != null ? null : plan(st);
    }

    static List<String> report(ServerLevel level, String mod) {
        List<String> out = new ArrayList<>();
        for (Map.Entry<net.minecraft.resources.ResourceKey<EntityType<?>>, EntityType<?>> en : ForgeRegistries.ENTITY_TYPES.getEntries()) {
            ResourceLocation id = en.getKey().location();
            if (!id.getNamespace().equals(mod) || en.getValue().getCategory() == MobCategory.MISC) continue;
            Stats st = probe(level, id);
            out.add(st.skip != null ? id.getPath() + ": left out (" + st.skip + ")" : describe(st, plan(st)));
        }
        try {
            java.nio.file.Files.write(NbConfig.dir().resolve("plan-" + mod.replaceAll("[^a-z0-9_.-]", "_") + ".txt"), out);
        } catch (Exception ignored) { }
        return out;
    }
}
