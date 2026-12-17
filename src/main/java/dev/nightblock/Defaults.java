package dev.nightblock;

import dev.nightblock.NbConfig.Loot;
import dev.nightblock.NbConfig.MobEntry;
import dev.nightblock.NbConfig.PerkDef;
import dev.nightblock.NbConfig.Phase;
import dev.nightblock.NbConfig.UpgradeDef;
import dev.nightblock.NbConfig.WeaponDef;
import dev.nightblock.NbConfig.Weighted;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/** Built-in content, written to config/nightblock/*.json on first start. */
final class Defaults {
    private Defaults() {}

    // ---------------------------------------------------------------- permanent upgrades (shards)

    static LinkedHashMap<String, UpgradeDef> metaUpgrades() {
        LinkedHashMap<String, UpgradeDef> m = new LinkedHashMap<>();
        m.put("fortune", up("Fortune", "minecraft:emerald", "+10% emeralds from kills per level", 10, 4, 1.45));
        m.put("vitality", up("Vitality", "minecraft:golden_apple", "+1 heart per level", 5, 5, 1.7));
        m.put("second_wind", up("Second Wind", "minecraft:totem_of_undying", "Get back up by yourself once per run, per level", 3, 12, 2.0));
        m.put("head_start", up("Head Start", "minecraft:emerald_block", "Start each run with 10 emeralds per level", 5, 4, 1.6));
        m.put("provisions", up("Provisions", "minecraft:bread", "Start each run with food and torches", 3, 3, 1.8));
        m.put("armorer", up("Armorer", "minecraft:iron_chestplate", "Start each run wearing leather, chain, then iron", 3, 8, 2.2));
        m.put("lucky", up("Lucky", "minecraft:rabbit_foot", "More chests from the block, better crate rolls", 5, 6, 1.6));
        return m;
    }

    private static UpgradeDef up(String name, String icon, String desc, int max, int cost, double growth) {
        UpgradeDef u = new UpgradeDef();
        u.name = name;
        u.icon = icon;
        u.desc = desc;
        u.maxLevel = max;
        u.baseCost = cost;
        u.costGrowth = growth;
        return u;
    }

    // ---------------------------------------------------------------- per-run perks (emeralds)

    static LinkedHashMap<String, PerkDef> perks() {
        LinkedHashMap<String, PerkDef> m = new LinkedHashMap<>();
        m.put("vigor", perk("Vigor", "minecraft:beetroot_soup", "+4 hearts", 40));
        m.put("ironskin", perk("Ironskin", "minecraft:iron_ingot", "Take 20% less damage", 35));
        m.put("deadeye", perk("Deadeye", "minecraft:spyglass", "Deal 25% more damage", 45));
        m.put("swift", perk("Swift", "minecraft:feather", "Move 15% faster", 25));
        m.put("scavenger", perk("Scavenger", "minecraft:bundle", "+50% emeralds from kills", 40));
        m.put("second_wind", perk("Second Wind", "minecraft:totem_of_undying", "Get back up by yourself once. Can be bought again.", 50));
        return m;
    }

    private static PerkDef perk(String name, String icon, String desc, int cost) {
        PerkDef p = new PerkDef();
        p.name = name;
        p.icon = icon;
        p.desc = desc;
        p.cost = cost;
        return p;
    }

    // ---------------------------------------------------------------- weapons

    static List<WeaponDef> weapons() {
        List<WeaponDef> l = new ArrayList<>();
        //            id          name               gun id            mode   mag  reserve tier crate buy night shards  fallback
        l.add(gun("glock", "Glock 17", "glock_17", "SEMI", 17, 136, 1, 0, 8, 1, 0, "minecraft:bow"));
        l.add(gun("m1911", "M1911", "m1911", "SEMI", 7, 84, 1, 6, 10, 1, 0, "minecraft:bow"));
        l.add(gun("deagle", "Desert Eagle", "deagle", "SEMI", 7, 70, 2, 10, 0, 1, 15, "minecraft:crossbow"));
        l.add(gun("mp5", "MP5", "hk_mp5a5", "AUTO", 30, 240, 2, 12, 30, 2, 25, "minecraft:crossbow"));
        l.add(gun("uzi", "Uzi", "uzi", "AUTO", 20, 200, 2, 10, 0, 1, 0, "minecraft:crossbow"));
        l.add(gun("m870", "M870 Shotgun", "m870", "SEMI", 5, 50, 2, 12, 35, 3, 25, "minecraft:crossbow"));
        l.add(gun("sks", "SKS", "sks_tactical", "SEMI", 10, 100, 2, 10, 0, 1, 0, "minecraft:crossbow"));
        l.add(gun("ak47", "AK-47", "ak47", "AUTO", 30, 270, 3, 9, 70, 6, 60, "minecraft:crossbow"));
        l.add(gun("m4a1", "M4A1", "m4a1", "AUTO", 30, 270, 3, 9, 70, 6, 0, "minecraft:crossbow"));
        l.add(gun("vector", "Vector .45", "vector45", "AUTO", 20, 260, 3, 8, 0, 1, 0, "minecraft:crossbow"));
        l.add(gun("p90", "P90", "p90", "AUTO", 50, 300, 3, 8, 0, 1, 0, "minecraft:crossbow"));
        l.add(gun("aa12", "AA-12", "aa12", "SEMI", 8, 80, 3, 6, 0, 1, 80, "minecraft:crossbow"));
        l.add(gun("awp", "AWP", "ai_awp", "SEMI", 5, 50, 4, 4, 0, 1, 0, "minecraft:crossbow"));
        l.add(gun("m249", "M249", "m249", "AUTO", 75, 450, 4, 4, 0, 1, 120, "minecraft:crossbow"));
        l.add(gun("minigun", "Minigun", "minigun", "AUTO", 0, 800, 4, 2, 0, 1, 200, "minecraft:crossbow"));
        l.add(gun("rpg7", "RPG-7", "rpg7", "SEMI", 1, 12, 4, 2, 0, 1, 0, "minecraft:crossbow"));
        return l;
    }

    private static WeaponDef gun(String id, String name, String gunId, String mode, int mag, int reserve, int tier,
                                 int crate, int buy, int night, int shards, String fallback) {
        WeaponDef w = new WeaponDef();
        w.id = id;
        w.name = name;
        w.item = "tacz:modern_kinetic_gun";
        w.nbt = "{GunId:\"tacz:" + gunId + "\",GunFireMode:\"" + mode + "\",GunCurrentAmmoCount:" + mag
                + (mag > 0 ? ",HasBulletInBarrel:1b" : "") + "}";
        w.fallbackItem = fallback;
        w.fallbackNbt = "{Enchantments:[{id:\"minecraft:infinity\",lvl:1s}],Unbreakable:1b}";
        w.tier = tier;
        w.reserveAmmo = reserve;
        w.crateWeight = crate;
        w.buyCost = buy;
        w.buyMinNight = night;
        w.shardCost = shards;
        return w;
    }

    // ---------------------------------------------------------------- night mobs

    /** Bump when mobs() gains entries, so older mobs.json files get them added. */
    static final int MOBS_VERSION = 2;

    static List<MobEntry> mobs() {
        List<MobEntry> l = new ArrayList<>();
        l.add(mob("minecraft:zombie", "", 60, 1, 1.0, 1.0, 1.0, 1, false, false));
        MobEntry leaper = mob("minecraft:spider", "Leaper", 10, 2, 1.0, 1.0, 1.15, 1, false, false);
        leaper.ability = "pounce";
        l.add(leaper);
        l.add(mob("minecraft:husk", "Rotter", 15, 3, 1.3, 1.0, 1.0, 1, false, false));
        l.add(mob("minecraft:skeleton", "Marksman", 8, 4, 1.0, 0.8, 1.0, 2, true, false));
        MobEntry runner = mob("minecraft:zombie", "Runner", 8, 4, 0.6, 0.8, 1.1, 2, true, false);
        runner.baby = true;
        l.add(runner);
        l.add(mob("minecraft:creeper", "Bloater", 5, 5, 1.0, 1.0, 1.0, 2, true, false));
        MobEntry brute = mob("minecraft:zombie", "Brute", 6, 6, 2.5, 1.6, 0.85, 4, true, false);
        brute.ability = "armored";
        brute.nbt = "{ArmorItems:[{id:\"minecraft:iron_boots\",Count:1b},{id:\"minecraft:iron_leggings\",Count:1b},{id:\"minecraft:iron_chestplate\",Count:1b},{id:\"minecraft:carved_pumpkin\",Count:1b}]}";
        l.add(brute);
        l.add(mob("minecraft:vindicator", "Butcher", 5, 7, 1.0, 1.0, 1.0, 3, true, false));
        l.add(mob("minecraft:witch", "Hexer", 3, 8, 1.0, 1.0, 1.0, 3, true, false));
        l.add(mob("minecraft:wither_skeleton", "Reaper", 4, 10, 1.5, 1.0, 1.0, 4, true, false));
        MobEntry bomber = mob("minecraft:zombie", "Bomber", 6, 3, 0.7, 1.0, 1.3, 2, true, false);
        bomber.ability = "bomber";
        bomber.nbt = "{ArmorItems:[{},{},{},{id:\"minecraft:tnt\",Count:1b}]}";
        l.add(bomber);
        MobEntry rotgut = mob("minecraft:zombie", "Rotgut", 5, 4, 1.3, 1.0, 0.9, 2, true, false);
        rotgut.ability = "bile";
        rotgut.nbt = "{ArmorItems:[{},{},{id:\"minecraft:leather_chestplate\",Count:1b,tag:{display:{color:5013401}}},{id:\"minecraft:slime_block\",Count:1b}]}";
        l.add(rotgut);
        MobEntry wailer = mob("minecraft:zombie", "Wailer", 4, 5, 1.2, 0.8, 0.9, 3, true, false);
        wailer.ability = "wailer";
        wailer.nbt = "{ArmorItems:[{},{},{},{id:\"minecraft:skeleton_skull\",Count:1b}]}";
        l.add(wailer);
        MobEntry caller = mob("minecraft:zombie_villager", "Gravecaller", 3, 7, 1.5, 0.8, 0.8, 5, true, false);
        caller.ability = "caller";
        caller.nbt = "{HandItems:[{id:\"minecraft:bone\",Count:1b},{}],ArmorItems:[{},{},{},{id:\"minecraft:golden_helmet\",Count:1b}]}";
        l.add(caller);
        MobEntry hound = mob("minecraft:wolf", "Night Hound", 10, 1, 1.5, 0.75, 1.25, 1, false, false);
        hound.pack = true;
        l.add(hound);
        l.add(mob("minecraft:ravager", "Juggernaut", 10, 5, 1.0, 0.7, 1.0, 25, false, true));
        l.add(mob("minecraft:wither_skeleton", "Reaper King", 6, 10, 7.0, 1.2, 1.1, 40, false, true));
        return l;
    }

    private static MobEntry mob(String entity, String name, int weight, int minRound, double hp, double dmg,
                                double speed, int emeralds, boolean special, boolean boss) {
        MobEntry m = new MobEntry();
        m.entity = entity;
        m.name = name;
        m.weight = weight;
        m.minRound = minRound;
        m.healthMult = hp;
        m.damageMult = dmg;
        m.speedMult = speed;
        m.emeralds = emeralds;
        m.special = special;
        m.boss = boss;
        return m;
    }

    // ---------------------------------------------------------------- one block phases

    static List<Phase> phases() {
        List<Phase> l = new ArrayList<>();

        Phase p = phase("Overgrowth", 0, 0.05, 0.06);
        blocks(p, "minecraft:grass_block", 30, "minecraft:dirt", 20, "minecraft:oak_log", 28, "minecraft:birch_log", 10,
                "minecraft:stone", 10, "minecraft:clay", 4, "minecraft:pumpkin", 3, "minecraft:melon", 3, "minecraft:coal_ore", 4);
        animals(p, "minecraft:chicken", 10, "minecraft:cow", 8, "minecraft:pig", 8, "minecraft:sheep", 10);
        p.chestLoot.add(loot("minecraft:bread", 2, 4, 10));
        p.chestLoot.add(loot("minecraft:oak_sapling", 1, 2, 8));
        p.chestLoot.add(loot("minecraft:wheat_seeds", 2, 5, 8));
        p.chestLoot.add(loot("minecraft:bone_meal", 2, 6, 8));
        p.chestLoot.add(loot("minecraft:torch", 4, 8, 8));
        p.chestLoot.add(loot("minecraft:cobblestone", 8, 16, 8));
        p.chestLoot.add(loot("minecraft:emerald", 1, 3, 6));
        p.chestLoot.add(loot("minecraft:leather_chestplate", 1, 1, 3));
        p.chestLoot.add(weapon("m1911", 2));
        p.milestoneLoot.add(loot("nightblock:arsenal_bench", 1, 1, 1));
        p.milestoneLoot.add(loot("minecraft:water_bucket", 1, 1, 1));
        p.milestoneLoot.add(loot("minecraft:oak_sapling", 2, 2, 1));
        p.milestoneLoot.add(loot("minecraft:bone_meal", 8, 8, 1));
        p.milestoneLoot.add(loot("minecraft:bread", 6, 6, 1));
        p.milestoneLoot.add(loot("minecraft:torch", 8, 8, 1));
        l.add(p);

        p = phase("Quarry", 50, 0.05, 0.03);
        blocks(p, "minecraft:stone", 34, "minecraft:cobblestone", 10, "minecraft:coal_ore", 14, "minecraft:iron_ore", 12,
                "minecraft:copper_ore", 6, "minecraft:andesite", 6, "minecraft:oak_log", 10, "minecraft:dirt", 6,
                "minecraft:spruce_log", 6, "minecraft:hay_block", 2);
        animals(p, "minecraft:cow", 8, "minecraft:sheep", 8, "minecraft:chicken", 8);
        p.chestLoot.add(loot("minecraft:iron_ingot", 2, 5, 10));
        p.chestLoot.add(loot("minecraft:coal", 4, 8, 8));
        p.chestLoot.add(loot("minecraft:cooked_beef", 2, 4, 8));
        p.chestLoot.add(loot("minecraft:emerald", 2, 5, 8));
        p.chestLoot.add(loot("minecraft:torch", 8, 16, 6));
        p.chestLoot.add(loot("minecraft:chainmail_chestplate", 1, 1, 2));
        p.chestLoot.add(loot("minecraft:shield", 1, 1, 3));
        p.chestLoot.add(weapon("uzi", 2));
        p.chestLoot.add(weapon("sks", 2));
        p.milestoneLoot.add(loot("nightblock:mystery_crate", 1, 1, 1));
        p.milestoneLoot.add(loot("minecraft:lava_bucket", 1, 1, 1));
        p.milestoneLoot.add(loot("minecraft:iron_pickaxe", 1, 1, 1));
        p.milestoneLoot.add(loot("minecraft:torch", 16, 16, 1));
        l.add(p);

        p = phase("Depths", 140, 0.05, 0.0);
        blocks(p, "minecraft:deepslate", 30, "minecraft:stone", 14, "minecraft:deepslate_iron_ore", 14,
                "minecraft:deepslate_gold_ore", 8, "minecraft:deepslate_redstone_ore", 6, "minecraft:deepslate_lapis_ore", 5,
                "minecraft:deepslate_coal_ore", 10, "minecraft:deepslate_diamond_ore", 2, "minecraft:tuff", 6,
                "minecraft:dark_oak_log", 8, "minecraft:obsidian", 2);
        p.chestLoot.add(loot("minecraft:iron_ingot", 4, 8, 10));
        p.chestLoot.add(loot("minecraft:gold_ingot", 2, 5, 8));
        p.chestLoot.add(loot("minecraft:emerald", 3, 8, 8));
        p.chestLoot.add(loot("minecraft:golden_carrot", 2, 5, 6));
        p.chestLoot.add(loot("minecraft:iron_chestplate", 1, 1, 3));
        p.chestLoot.add(loot("minecraft:diamond", 1, 2, 3));
        p.chestLoot.add(weapon("mp5", 3));
        p.chestLoot.add(weapon("m870", 3));
        p.milestoneLoot.add(loot("nightblock:perk_shrine", 1, 1, 1));
        p.milestoneLoot.add(loot("minecraft:iron_ingot", 8, 8, 1));
        p.milestoneLoot.add(loot("minecraft:cooked_beef", 8, 8, 1));
        l.add(p);

        p = phase("Armory", 260, 0.07, 0.0);
        blocks(p, "minecraft:deepslate", 20, "minecraft:deepslate_iron_ore", 16, "minecraft:deepslate_gold_ore", 10,
                "minecraft:deepslate_diamond_ore", 5, "minecraft:deepslate_emerald_ore", 6, "minecraft:iron_block", 2,
                "minecraft:obsidian", 4, "minecraft:bookshelf", 4, "minecraft:dark_oak_log", 10, "minecraft:stone", 10);
        p.chestLoot.add(loot("minecraft:diamond", 1, 3, 6));
        p.chestLoot.add(loot("minecraft:emerald", 5, 12, 10));
        p.chestLoot.add(loot("minecraft:golden_apple", 1, 2, 5));
        p.chestLoot.add(loot("minecraft:iron_ingot", 6, 12, 8));
        p.chestLoot.add(loot("minecraft:diamond_chestplate", 1, 1, 1));
        p.chestLoot.add(weapon("ak47", 3));
        p.chestLoot.add(weapon("m4a1", 3));
        p.chestLoot.add(weapon("vector", 3));
        p.milestoneLoot.add(loot("nightblock:relic_shrine", 1, 1, 1));
        p.milestoneLoot.add(loot("minecraft:emerald", 20, 20, 1));
        p.milestoneLoot.add(loot("minecraft:golden_apple", 2, 2, 1));
        l.add(p);

        p = phase("Inferno", 420, 0.07, 0.0);
        blocks(p, "minecraft:netherrack", 30, "minecraft:nether_quartz_ore", 12, "minecraft:nether_gold_ore", 10,
                "minecraft:soul_soil", 8, "minecraft:glowstone", 6, "minecraft:magma_block", 5, "minecraft:blackstone", 12,
                "minecraft:basalt", 8, "minecraft:crimson_stem", 6, "minecraft:ancient_debris", 1);
        p.chestLoot.add(loot("minecraft:emerald", 8, 16, 10));
        p.chestLoot.add(loot("minecraft:diamond", 2, 4, 6));
        p.chestLoot.add(loot("minecraft:golden_apple", 1, 3, 6));
        p.chestLoot.add(loot("minecraft:blaze_rod", 1, 3, 4));
        p.chestLoot.add(loot("minecraft:nether_wart", 2, 4, 4));
        p.chestLoot.add(weapon("p90", 3));
        p.chestLoot.add(weapon("aa12", 2));
        p.chestLoot.add(weapon("awp", 2));
        p.milestoneLoot.add(loot("minecraft:emerald", 30, 30, 1));
        p.milestoneLoot.add(loot("minecraft:diamond", 4, 4, 1));
        l.add(p);

        p = phase("Endless Night", 650, 0.08, 0.0);
        blocks(p, "minecraft:end_stone", 20, "minecraft:obsidian", 10, "minecraft:deepslate_diamond_ore", 8,
                "minecraft:deepslate_emerald_ore", 8, "minecraft:netherrack", 10, "minecraft:deepslate", 14,
                "minecraft:deepslate_iron_ore", 10, "minecraft:deepslate_gold_ore", 8, "minecraft:ancient_debris", 2,
                "minecraft:dark_oak_log", 8, "minecraft:glowstone", 4);
        p.chestLoot.add(loot("minecraft:emerald", 10, 24, 10));
        p.chestLoot.add(loot("minecraft:diamond", 2, 5, 6));
        p.chestLoot.add(loot("minecraft:enchanted_golden_apple", 1, 1, 1));
        p.chestLoot.add(loot("minecraft:golden_apple", 2, 4, 6));
        p.chestLoot.add(weapon("m249", 2));
        p.chestLoot.add(weapon("minigun", 1));
        p.chestLoot.add(weapon("rpg7", 1));
        p.milestoneLoot.add(loot("minecraft:emerald", 40, 40, 1));
        p.milestoneLoot.add(loot("minecraft:totem_of_undying", 1, 1, 1));
        l.add(p);

        return l;
    }

    private static Phase phase(String name, int start, double chest, double mob) {
        Phase p = new Phase();
        p.name = name;
        p.start = start;
        p.chestChance = chest;
        p.mobChance = mob;
        return p;
    }

    private static void blocks(Phase p, Object... idWeight) {
        for (int i = 0; i + 1 < idWeight.length; i += 2) p.blocks.add(w((String) idWeight[i], (Integer) idWeight[i + 1]));
    }

    private static void animals(Phase p, Object... idWeight) {
        for (int i = 0; i + 1 < idWeight.length; i += 2) p.mobs.add(w((String) idWeight[i], (Integer) idWeight[i + 1]));
    }

    private static Weighted w(String id, int weight) {
        Weighted x = new Weighted();
        x.id = id;
        x.weight = weight;
        return x;
    }

    private static Loot loot(String item, int min, int max, int weight) {
        Loot x = new Loot();
        x.item = item;
        x.min = min;
        x.max = max;
        x.weight = weight;
        return x;
    }

    private static Loot weapon(String id, int weight) {
        Loot x = new Loot();
        x.weapon = id;
        x.weight = weight;
        return x;
    }
}
