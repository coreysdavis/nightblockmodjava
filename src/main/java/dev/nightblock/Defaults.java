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
        // Reloads take settings "quickhandsReloadTime" of their usual time, shell by shell "quickhandsShellReloadTime".
        m.put("quickhands", perk("Quickhands", "minecraft:clock", "Reload 40% faster, shell by shell 55% faster", 35));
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
        l.add(gun("m1911", "M1911", "m1911", "SEMI", 7, 84, 1, 6, 10, 1, 10, "minecraft:bow"));
        l.add(gun("deagle", "Desert Eagle", "deagle", "SEMI", 7, 70, 2, 10, 0, 1, 20, "minecraft:crossbow"));
        l.add(gun("mp5", "MP5", "hk_mp5a5", "AUTO", 30, 240, 2, 12, 30, 2, 0, "minecraft:crossbow"));
        l.add(gun("uzi", "Uzi", "uzi", "AUTO", 20, 200, 2, 10, 0, 1, 0, "minecraft:crossbow"));
        l.add(gun("m870", "M870 Shotgun", "m870", "SEMI", 5, 50, 2, 12, 35, 3, 0, "minecraft:crossbow"));
        l.add(gun("sks", "SKS", "sks_tactical", "SEMI", 10, 100, 2, 10, 0, 1, 0, "minecraft:crossbow"));
        l.add(gun("ak47", "AK-47", "ak47", "AUTO", 30, 270, 3, 9, 70, 6, 0, "minecraft:crossbow"));
        l.add(gun("m4a1", "M4A1", "m4a1", "AUTO", 30, 270, 3, 9, 70, 6, 0, "minecraft:crossbow"));
        l.add(gun("vector", "Vector .45", "vector45", "AUTO", 20, 260, 3, 8, 0, 1, 0, "minecraft:crossbow"));
        l.add(gun("p90", "P90", "p90", "AUTO", 50, 300, 3, 8, 0, 1, 0, "minecraft:crossbow"));
        l.add(gun("aa12", "AA-12", "aa12", "SEMI", 8, 80, 3, 6, 0, 1, 0, "minecraft:crossbow"));
        l.add(gun("awp", "AWP", "ai_awp", "SEMI", 5, 50, 4, 4, 0, 1, 0, "minecraft:crossbow"));
        l.add(gun("m249", "M249", "m249", "AUTO", 75, 450, 4, 4, 0, 1, 0, "minecraft:crossbow"));
        l.add(gun("minigun", "Minigun", "minigun", "AUTO", 0, 800, 4, 2, 0, 1, 0, "minecraft:crossbow"));
        l.add(gun("rpg7", "RPG-7", "rpg7", "SEMI", 1, 12, 4, 2, 0, 1, 0, "minecraft:crossbow"));
        // 0.37.0: the rest of TaCZ's own guns, for the boards (any island may deal them) and the Mystery Box.
        l.add(extra(gun("p320", "P320", "p320", "SEMI", 12, 108, 1, 6, 14, 1, 15, "minecraft:crossbow"), "pistol", 0));
        l.add(extra(gun("cz75", "CZ-75 Auto", "cz75", "AUTO", 16, 144, 1, 6, 18, 1, 25, "minecraft:crossbow"), "pistol", 0));
        l.add(extra(gun("b93r", "Beretta 93R", "b93r", "BURST", 20, 180, 2, 6, 25, 1, 35, "minecraft:crossbow"), "pistol", 0));
        l.add(extra(gun("timeless50", "Timeless .50", "timeless50", "SEMI", 8, 72, 2, 5, 30, 2, 40, "minecraft:crossbow"), "pistol", 0));
        l.add(extra(gun("deagle_golden", "Golden Desert Eagle", "deagle_golden", "SEMI", 9, 81, 3, 2, 0, 1, 0, "minecraft:crossbow"), "pistol", 10));
        l.add(extra(gun("ump45", "UMP45", "ump45", "AUTO", 25, 225, 2, 9, 35, 2, 0, "minecraft:crossbow"), "smg", 0));
        l.add(extra(gun("db_short", "Sawn-off Shotgun", "db_short", "SEMI", 2, 40, 1, 6, 15, 1, 0, "minecraft:crossbow"), "shotgun", 0));
        l.add(extra(gun("db_long", "Double-barrel Shotgun", "db_long", "SEMI", 2, 40, 2, 5, 25, 2, 0, "minecraft:crossbow"), "shotgun", 0));
        l.add(extra(gun("m16a1", "M16A1", "m16a1", "AUTO", 20, 180, 2, 8, 40, 3, 0, "minecraft:crossbow"), "rifle", 0));
        l.add(extra(gun("spr15hb", "SPR-15", "spr15hb", "SEMI", 15, 150, 2, 7, 40, 3, 0, "minecraft:crossbow"), "rifle", 0));
        l.add(extra(gun("springfield1873", "Springfield 1873", "springfield1873", "SEMI", 1, 30, 2, 4, 30, 2, 30, "minecraft:crossbow"), "sniper", 0));
        l.add(extra(gun("aug", "AUG", "aug", "AUTO", 30, 270, 3, 7, 70, 5, 0, "minecraft:crossbow"), "rifle", 0));
        l.add(extra(gun("g36k", "G36K", "g36k", "AUTO", 30, 270, 3, 7, 70, 5, 0, "minecraft:crossbow"), "rifle", 0));
        l.add(extra(gun("scar_l", "SCAR-L", "scar_l", "AUTO", 30, 270, 3, 7, 75, 5, 0, "minecraft:crossbow"), "rifle", 0));
        l.add(extra(gun("m16a4", "M16A4", "m16a4", "BURST", 30, 270, 3, 6, 70, 5, 0, "minecraft:crossbow"), "rifle", 0));
        l.add(extra(gun("qbz95", "QBZ-95", "qbz_95", "AUTO", 30, 270, 3, 6, 70, 5, 0, "minecraft:crossbow"), "rifle", 0));
        l.add(extra(gun("type81", "Type 81", "type_81", "AUTO", 30, 270, 3, 6, 70, 5, 0, "minecraft:crossbow"), "rifle", 0));
        l.add(extra(gun("hk416", "HK416D", "hk416d", "AUTO", 30, 270, 3, 6, 80, 6, 0, "minecraft:crossbow"), "rifle", 0));
        l.add(extra(gun("g3", "G3", "hk_g3", "SEMI", 20, 180, 3, 6, 65, 5, 0, "minecraft:crossbow"), "rifle", 0));
        l.add(extra(gun("mk14", "Mk 14", "mk14", "SEMI", 10, 100, 3, 6, 65, 5, 0, "minecraft:crossbow"), "rifle", 0));
        l.add(extra(gun("m700", "M700", "m700", "SEMI", 5, 50, 3, 5, 70, 5, 0, "minecraft:crossbow"), "sniper", 0));
        l.add(extra(gun("rpk", "RPK", "rpk", "AUTO", 40, 320, 3, 5, 90, 6, 0, "minecraft:crossbow"), "heavy", 12));
        l.add(extra(gun("m320", "M320 Grenade Launcher", "m320", "SEMI", 1, 12, 3, 4, 90, 6, 0, "minecraft:crossbow"), "launcher", 12));
        l.add(extra(gun("scar_h", "SCAR-H", "scar_h", "AUTO", 20, 180, 4, 4, 100, 7, 0, "minecraft:crossbow"), "rifle", 0));
        l.add(extra(gun("m107", "M107", "m107", "SEMI", 10, 60, 4, 3, 130, 8, 0, "minecraft:crossbow"), "sniper", 14));
        l.add(extra(gun("m95", "M95", "m95", "SEMI", 5, 40, 4, 2, 0, 1, 0, "minecraft:crossbow"), "sniper", 18));
        // Nightblock's own beam weapons: only supply balloons bring them.
        l.add(beam("sparkcaster", "Sparkcaster", 60, 8));
        l.add(beam("frostbloom", "Frostbloom", 40, 6));
        // Which chalk outline each gun's board shows, and the wall price of guns the bench never sold.
        for (WeaponDef w : l) {
            if (w.anyBoard) continue; // set by extra()
            w.board = switch (w.id) {
                case "glock", "m1911", "deagle" -> "pistol";
                case "mp5", "uzi", "vector", "p90" -> "smg";
                case "m870", "aa12" -> "shotgun";
                case "awp" -> "sniper";
                case "m249", "minigun" -> "heavy";
                case "rpg7" -> "launcher";
                case "sparkcaster", "frostbloom" -> "";
                default -> "rifle";
            };
            switch (w.id) {
                case "m1911" -> w.buyCost = 10;
                case "uzi" -> w.buyCost = 20;
                case "sks" -> w.buyCost = 30;
                case "vector" -> w.buyCost = 60;
                case "p90" -> w.buyCost = 80;
                case "awp" -> w.buyCost = 90;
                case "m249" -> w.buyCost = 120;
                default -> { }
            }
        }
        for (WeaponDef w : l) w.desc = weaponDesc(w.id);
        // Rare guns balloons can also carry, for shards.
        for (WeaponDef w : l) {
            switch (w.id) {
                case "aa12" -> w.balloonShards = 10;
                case "awp" -> w.balloonShards = 12;
                case "m249" -> w.balloonShards = 14;
                case "rpg7" -> w.balloonShards = 16;
                case "minigun" -> w.balloonShards = 20;
                default -> { }
            }
        }
        return l;
    }

    /** What the guns' lines said until 0.190.0 ("a rifle that fires while held"); a weapons.json that has one gets today's. */
    static final java.util.Set<String> OLD_GUN_WORDS = java.util.Set.of(
            "A pistol that keeps firing while you hold it.",
            "A small gun that fires fast while you hold it.",
            "A tiny gun that sprays bullets while held.",
            "Fires very fast while held, and empties fast.",
            "Fires fast while held, with a big magazine.",
            "Fires while held: slower, harder hits.",
            "A rifle that fires while held. Hits hard.",
            "A rifle that fires while held. Steady.",
            "A rifle that fires while you hold it.",
            "A rifle that fires while held. Accurate.",
            "A heavy rifle: hard hits while you hold it.",
            "A rifle: one careful shot each pull.",
            "A machine gun: a long belt, fires while held.",
            "A heavy rifle with a big magazine, held fire.",
            "Spins up, then pours out bullets while held.");

    /**
     * What sets each gun apart from the others, in plain words (0.176.0, 0.190.0): short enough for the line under its wall
     * board. From TaCZ's own numbers (damage, rate, kick, magazine, reload), so look there before changing one.
     */
    static String weaponDesc(String id) {
        return switch (id == null ? "" : id) {
            case "glock" -> "A light pistol: steady, with plenty of shots.";
            case "m1911" -> "An old pistol: few shots, but they hit hard.";
            case "deagle" -> "A huge pistol: slow, and every shot hits hard.";
            case "deagle_golden" -> "A golden huge pistol: slow, hard-hitting shots.";
            case "p320" -> "A light pistol, quick to shoot.";
            case "cz75" -> "A full-auto pistol: empty in about a second.";
            case "b93r" -> "A pistol that fires three shots each pull.";
            case "timeless50" -> "A big pistol: slow, heavy shots.";
            case "mp5" -> "Fires fast, 30 rounds at a time. Light hits.";
            case "uzi" -> "Hardly kicks. Light hits, and only 20 rounds.";
            case "vector" -> "All 20 rounds in one second. Barely kicks.";
            case "p90" -> "50 rounds before you reload. Light hits.";
            case "ump45" -> "Hits the hardest of the small guns.";
            case "m870" -> "A pump shotgun: a spray of pellets, best up close.";
            case "aa12" -> "A shotgun that fires as fast as you pull.";
            case "db_short" -> "A cut-down shotgun: two big blasts, close up.";
            case "db_long" -> "A two-barrel shotgun: two blasts, then reload.";
            case "sks" -> "A rifle: one strong shot each pull, reaches far.";
            case "ak47" -> "Hits harder than most rifles. Kicks harder too.";
            case "m4a1" -> "Quick to fire, quick to reload. Lighter hits.";
            case "hk416" -> "Fires faster than any other rifle. Strong kick.";
            case "m16a1" -> "Little kick, but only 20 rounds.";
            case "g36k" -> "A good all-rounder: fast, with decent hits.";
            case "qbz95" -> "Barely kicks, so it stays on target.";
            case "type81" -> "Hits as hard as an AK-47, with less kick.";
            case "m16a4" -> "A rifle that fires three shots each pull.";
            case "aug" -> "Little kick, but you walk slowly while aiming.";
            case "scar_l" -> "Steady fire. Headshots count for more.";
            case "scar_h" -> "Hits like a truck and kicks like one. 20 rounds.";
            case "spr15hb" -> "One shot a pull, as fast as you can click.";
            case "g3" -> "A big rifle: one strong shot each pull.";
            case "mk14" -> "A big rifle: strong shots that reach far.";
            case "springfield1873" -> "An old rifle: one shot, then reload.";
            case "awp" -> "A sniper rifle: aim far, one huge shot.";
            case "m700" -> "A sniper rifle: one big shot, then the bolt.";
            case "m107" -> "A huge sniper rifle: shots go through crowds.";
            case "m95" -> "The biggest sniper rifle: one enormous shot.";
            case "m249" -> "75 rounds on a belt. A very slow reload.";
            case "rpk" -> "Hits harder than an AK-47, with 40 rounds.";
            case "minigun" -> "Spins up, then pours out a storm of bullets.";
            case "rpg7" -> "Fires a rocket that bursts where it hits.";
            case "m320" -> "Lobs a grenade that bursts where it lands.";
            case "sparkcaster" -> "A wand: a zap that goes through three monsters.";
            case "frostbloom" -> "A wand: freezes the monsters near what it hits.";
            default -> "";
        };
    }

    /** 0.189.0 (Archery): the crossbow's line at the stalls that sell it with words of their own. */
    static final String CROSSBOW_WORDS = "Slow to load. A bolt goes through three.";

    /** ", and goes through three." while arrows pierce (NbConfig arrowPierce), else "." */
    private static String through() {
        int n = NbConfig.settings == null ? 0 : NbConfig.settings.arrowPierce;
        return n <= 0 ? "." : " and goes through " + (n == 1 ? "two" : n == 2 ? "three" : n == 3 ? "four" : (n + 1)) + ".";
    }

    /** What a shop's plain Minecraft wares are for, when its entry says nothing (0.176.0). */
    static String itemDesc(String item) {
        String id = item == null ? "" : item.replace("minecraft:", "");
        if (id.endsWith("_helmet") || id.endsWith("_chestplate") || id.endsWith("_leggings") || id.endsWith("_boots")) return "Armour: wear it to take less harm.";
        if (id.endsWith("_pickaxe")) return "Digs stone and ore quickly.";
        if (id.endsWith("_axe")) return "Chops wood fast, and hits hard.";
        if (id.endsWith("_shovel")) return "Digs dirt, sand and gravel quickly.";
        if (id.endsWith("_sword")) return "A sword: hits much harder than a fist.";
        return switch (id) {
            case "bow" -> "Hold to pull, let go to shoot. Pulled all the way, an arrow hits hard" + through() + " Needs arrows.";
            case "crossbow" -> "Slow to load. Its bolt hits hard" + through() + " Needs arrows.";
            case "arrow" -> "For a bow or a crossbow.";
            case "shield" -> "Hold right-click to block hits from the front.";
            case "fishing_rod" -> "Cast it into water and pull up fish to eat.";
            case "flint_and_steel" -> "Lights a fire. Careful where!";
            case "shears" -> "Cuts webs and leaves fast.";
            case "enchanted_golden_apple" -> "Heals a lot, and guards you for a while.";
            case "golden_apple" -> "Heals you, and guards you a little.";
            case "torch" -> "Light to see by. Place it on the ground or a wall.";
            default -> "";
        };
    }

    /** A gun any island's boards may be dealt (0.37.0), with its board outline and balloon price. */
    private static WeaponDef extra(WeaponDef w, String board, int balloonShards) {
        w.board = board;
        w.anyBoard = w.buyCost > 0;
        w.balloonShards = balloonShards;
        return w;
    }

    /** The guns 0.37.0 added, for the config update. */
    static List<String> addedIn037() {
        List<String> l = new ArrayList<>();
        for (WeaponDef w : weapons()) if (w.anyBoard || "deagle_golden".equals(w.id) || "m95".equals(w.id)) l.add(w.id);
        return l;
    }

    private static WeaponDef beam(String id, String name, int charges, int shards) {
        WeaponDef w = new WeaponDef();
        w.id = id;
        w.name = name;
        w.item = "nightblock:" + id;
        w.nbt = "";
        w.tier = 3;
        w.reserveAmmo = charges;
        w.balloonShards = shards;
        return w;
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

    /** Monsters from other mods that do not work as wave monsters (found by trying them). */
    static List<String> importSkip() {
        List<String> l = new ArrayList<>();
        // Box of Horrors 0.0.11.1 and Cryptozoologicraft 1.4.0: these vanish, stand still, are props or decoys,
        // or shrug off a player's damage - any of which would leave a night that cannot be finished.
        java.util.Collections.addAll(l, "boh:cartoon_hand", "boh:figure", "boh:flowers", "boh:freddy_krueger");
        java.util.Collections.addAll(l, "boh:ghost_bon", "boh:ghostface_decoy", "boh:herobrine", "boh:michael_myers");
        java.util.Collections.addAll(l, "boh:npc_000", "boh:pestilence_horse", "boh:pumpkin_player", "boh:rabbid");
        java.util.Collections.addAll(l, "boh:sadako", "boh:scissorman", "boh:slender_man", "boh:souichi");
        java.util.Collections.addAll(l, "boh:specimen_9_boss", "boh:squidward", "boh:stiltwalker", "boh:tails");
        java.util.Collections.addAll(l, "boh:taken_hands", "boh:taken_pillar", "boh:the_thing_dog", "boh:the_thing_villager");
        java.util.Collections.addAll(l, "boh:torment_pyramid", "boh:unicorn", "boh:unown_1", "boh:unown_10");
        java.util.Collections.addAll(l, "boh:unown_11", "boh:unown_12", "boh:unown_13", "boh:unown_14");
        java.util.Collections.addAll(l, "boh:unown_15", "boh:unown_2", "boh:unown_3", "boh:unown_4");
        java.util.Collections.addAll(l, "boh:unown_5", "boh:unown_6", "boh:unown_7", "boh:unown_8");
        java.util.Collections.addAll(l, "boh:unown_9", "boh:werewolf_dummy", "boh:whiteface_friendly", "boh:xenomorph");
        java.util.Collections.addAll(l, "cryptozoologicraft:dover_demon", "cryptozoologicraft:reptoid_disguise");
        return l;
    }

    /** Mourner's Rest sells bookshelves (0.37.0): the block only gives them in the Armory. */
    /** 0.69.0: the first destination, drawn in Tiled (destinations/waystation.tmj). */
    static NbConfig.DestinationDef waystation() {
        NbConfig.DestinationDef d = new NbConfig.DestinationDef();
        d.name = "The Waystation";
        d.desc = "A coaching inn gone to ruin where the old road forks. Someone has set up shop in its broken hall.";
        d.map = "waystation";
        d.afterNight = 3;
        NbConfig.IslandDef s = new NbConfig.IslandDef();
        s.keeper = "nightblock:coachman";
        s.awningBlock = "minecraft:brown_wool";
        s.shop.add(sale("Bread", "Six loaves, still warm somehow.", "minecraft:bread", 6, 3, 1));
        s.shop.add(sale("Lanterns", "Four lanterns for the road.", "minecraft:lantern", 4, 4, 1));
        s.shop.add(sale("Oak Planks", "Sixty-four planks for boarding up.", "minecraft:oak_planks", 64, 5, 1));
        s.shop.add(sale("Cobblestone Walls", "Sixteen low walls you can shoot over.", "minecraft:cobblestone_wall", 16, 5, 1));
        s.shop.add(potion("Healing Potion", "Drink to heal at once.", "minecraft:potion", "minecraft:strong_healing", 12));
        s.shop.add(sale("Golden Apples", "Two, for when it goes wrong.", "minecraft:golden_apple", 2, 20, 1));
        d.stall = s;
        d.vending.addAll(List.of("nightblock:perk_vigor", "nightblock:perk_swift", "nightblock:perk_scavenger"));
        d.guns.addAll(List.of("m1911", "uzi"));
        d.chestLoot.add(loot("minecraft:emerald", 8, 14, 1));
        d.chestLoot.add(loot("minecraft:cooked_beef", 3, 5, 1));
        d.chestLoot.add(loot("minecraft:torch", 8, 12, 1));
        return d;
    }

    /** 0.74.0: the Old Road's second destination, a camp in a hollow of rock (destinations/drovers_camp.tmj). */
    static NbConfig.DestinationDef droversCamp() {
        NbConfig.DestinationDef d = new NbConfig.DestinationDef();
        d.name = "The Drovers' Camp";
        d.desc = "Two wagons under a crag where the cattle drovers stopped and never went on. A peddler keeps a stall between them.";
        d.map = "drovers_camp";
        d.afterNight = 5;
        NbConfig.IslandDef s = new NbConfig.IslandDef();
        s.keeper = "nightblock:drover";
        s.awningBlock = "minecraft:green_wool";
        s.shop.add(sale("Cooked Mutton", "Five chops off the drovers' fire.", "minecraft:cooked_mutton", 5, 3, 1));
        s.shop.add(sale("Leather Tunic", "Thick drover's leather.", "minecraft:leather_chestplate", 1, 5, 1));
        s.shop.add(sale("Arrows", "Thirty-two arrows, fletched by the fire.", "minecraft:arrow", 32, 6, 1));
        s.shop.add(sale("Hay Bales", "Eight bales to pile up and hide behind.", "minecraft:hay_block", 8, 4, 1));
        s.shop.add(sale("Campfire", "A fire of your own, for light and a hot meal.", "minecraft:campfire", 1, 4, 1));
        s.shop.add(potion("Healing Potion", "Drink to heal at once.", "minecraft:potion", "minecraft:strong_healing", 12));
        d.stall = s;
        d.vending.addAll(List.of("nightblock:perk_swift", "nightblock:perk_scavenger", "nightblock:perk_second_wind"));
        d.guns.addAll(List.of("m1911", "sks", "uzi"));
        d.chestLoot.add(loot("minecraft:emerald", 8, 14, 1));
        return d;
    }

    /** 0.74.0: the Old Road's tavern, the merchant behind its bar (destinations/crooked_lantern.tmj). */
    static NbConfig.DestinationDef crookedLantern() {
        NbConfig.DestinationDef d = new NbConfig.DestinationDef();
        d.name = "The Crooked Lantern";
        d.desc = "A tavern with its barn and beer garden, its sign still swinging. The merchant keeps the bar now.";
        d.map = "crooked_lantern";
        d.afterNight = 7;
        NbConfig.IslandDef s = new NbConfig.IslandDef();
        s.keeper = "nightblock:landlord";
        s.awningBlock = "minecraft:red_wool";
        s.shop.add(sale("Stew", "Three bowls of the house stew.", "minecraft:rabbit_stew", 3, 4, 1));
        s.shop.add(sale("Cake", "From the kitchen. Put it down and share it.", "minecraft:cake", 1, 5, 1));
        s.shop.add(sale("Barrels", "Four barrels to stack in a doorway.", "minecraft:barrel", 4, 5, 1));
        s.shop.add(sale("Oak Doors", "Two good doors, for a place worth keeping.", "minecraft:oak_door", 2, 4, 1));
        s.shop.add(potion("Healing Potion", "Drink to heal at once.", "minecraft:potion", "minecraft:strong_healing", 12));
        s.shop.add(potion("Strength Potion", "The landlord's own brew. Hit harder for a while.", "minecraft:potion", "minecraft:strength", 14));
        s.shop.add(sale("Golden Apples", "Two, for when it goes wrong.", "minecraft:golden_apple", 2, 20, 1));
        d.stall = s;
        d.vending.addAll(List.of("nightblock:perk_vigor", "nightblock:perk_ironskin", "nightblock:perk_deadeye", QUICKHANDS));
        d.guns.addAll(List.of("m870", "mp5", "sks"));
        d.chestLoot.add(loot("minecraft:emerald", 12, 18, 1));
        d.chestLoot.add(loot("minecraft:bread", 3, 5, 1));
        d.chestLoot.add(loot("minecraft:golden_carrot", 2, 4, 1));
        return d;
    }

    // ---------------------------------------------------------------- the Cemetery's destinations (tools/destinations/cemetery.py)

    /** The Sexton's Lodge: the gravedigger's lodge by the burial field; he sells from the back of it, facing the door. */
    static NbConfig.DestinationDef sextonsLodge() {
        NbConfig.DestinationDef d = new NbConfig.DestinationDef();
        d.name = "The Sexton's Lodge";
        d.desc = "The gravedigger's lodge, through the lychgate past the bell. The sexton still sells to the living, between his coffins.";
        d.map = "sextons_lodge";
        d.afterNight = 1;
        NbConfig.IslandDef s = new NbConfig.IslandDef();
        s.keeper = "nightblock:sexton_cemetery";
        s.awningBlock = "minecraft:brown_wool";
        s.shop.add(sale("Lanterns", "Four lanterns, for digging after dark.", "minecraft:lantern", 4, 4, 1));
        s.shop.add(sale("Dark Oak Planks", "Sixty-four coffin boards. They board up a window just as well.", "minecraft:dark_oak_planks", 64, 5, 1));
        s.shop.add(sale("Deepslate Walls", "Sixteen low walls you can shoot over.", "minecraft:cobbled_deepslate_wall", 16, 5, 1));
        s.shop.add(sale("Iron Shovel", "The sexton's spare. Digs fast.", "minecraft:iron_shovel", 1, 6, 1));
        s.shop.add(potion("Healing Potion", "Drink to heal at once.", "minecraft:potion", "minecraft:strong_healing", 12));
        s.shop.add(sale("Golden Apples", "Two, for when it goes wrong.", "minecraft:golden_apple", 2, 20, 1));
        d.stall = s;
        d.vending.addAll(List.of("nightblock:perk_vigor", "nightblock:perk_ironskin", "nightblock:perk_scavenger"));
        d.guns.addAll(List.of("m1911", "m870"));
        d.chestLoot.add(loot("minecraft:emerald", 8, 14, 1));
        d.chestLoot.add(loot("minecraft:bone", 4, 8, 1));
        d.chestLoot.add(loot("minecraft:candle", 2, 4, 1));
        return d;
    }

    /**
     * The Gravedigger's Cottage: the Sexton's Lodge drawn again in timber (the same layout; its own copy of the map,
     * gravediggers_cottage.tmj, since 0.85.0; only the lodge is drawn as wall, so the palette turns just it to coffinwood,
     * 0.82.0), with its own keeper, goods and guns. About a third of the time it arrives burnt out
     * (gravediggers_cottage~burnt.nbt, 0.85.0).
     */
    static NbConfig.DestinationDef gravediggersCottage() {
        NbConfig.DestinationDef d = new NbConfig.DestinationDef();
        d.name = "The Gravedigger's Cottage";
        d.desc = "A timber cottage by a burial field, through the lychgate past the bell. The gravedigger sells from inside, among the coffin boards.";
        d.map = "gravediggers_cottage"; // its own copy of the lodge's map since 0.85.0, for its burnt-out alternate
        d.afterNight = 4;
        d.palette.put("wall", "nightblock:coffinwood_planks");
        NbConfig.IslandDef s = new NbConfig.IslandDef();
        s.keeper = "nightblock:digger_cemetery";
        s.awningBlock = "minecraft:gray_wool";
        s.shop.add(sale("Torches", "Sixteen torches. Light the rows before they wake.", "minecraft:torch", 16, 3, 1));
        s.shop.add(sale("Spruce Logs", "Thirty-two logs, for whatever needs building in a hurry.", "minecraft:spruce_log", 32, 5, 1));
        s.shop.add(sale("Iron Bars", "Sixteen bars. You can shoot through them.", "minecraft:iron_bars", 16, 8, 1));
        s.shop.add(sale("Iron Shovel", "The gravedigger's spare. Digs fast.", "minecraft:iron_shovel", 1, 6, 1));
        s.shop.add(potion("Regeneration Potion", "Heals you slowly for a while.", "minecraft:potion", "minecraft:regeneration", 12));
        s.shop.add(sale("Golden Apples", "Two, for when it goes wrong.", "minecraft:golden_apple", 2, 20, 1));
        d.stall = s;
        d.vending.addAll(List.of("nightblock:perk_swift", "nightblock:perk_deadeye", "nightblock:perk_scavenger", QUICKHANDS));
        d.guns.addAll(List.of("uzi", "m870"));
        d.chestLoot.add(loot("minecraft:emerald", 12, 18, 1));
        d.chestLoot.add(loot("minecraft:bone", 4, 8, 1));
        d.chestLoot.add(loot("minecraft:lantern", 2, 3, 1));
        return d;
    }

    /** The Chapel of Rest: a roofless mortuary chapel; a keeper sells candles and holy water from the altar end. */
    static NbConfig.DestinationDef chapelOfRest() {
        NbConfig.DestinationDef d = new NbConfig.DestinationDef();
        d.name = "The Chapel of Rest";
        d.desc = "A little chapel where the dead were laid out, its roof long gone. Someone keeps the candles lit at the altar.";
        d.map = "chapel_of_rest";
        d.afterNight = 3;
        d.palette.put("floor", "minecraft:deepslate_tiles");
        NbConfig.IslandDef s = new NbConfig.IslandDef();
        s.keeper = "nightblock:chaplain_cemetery";
        s.awningBlock = "minecraft:purple_wool";
        s.shop.add(sale("Candles", "Eight candles for the dark corners.", "minecraft:candle", 8, 3, 1));
        s.shop.add(sale("Soul Lanterns", "Four blue lanterns.", "minecraft:soul_lantern", 4, 4, 1));
        s.shop.add(potion("Holy Water", "Throw it: it heals the living, and the risen hate it.", "minecraft:splash_potion", "minecraft:strong_healing", 10));
        s.shop.add(potion("Regeneration Potion", "Heals you slowly for a while.", "minecraft:potion", "minecraft:regeneration", 12));
        s.shop.add(sale("Golden Apples", "Two, for when it goes wrong.", "minecraft:golden_apple", 2, 20, 1));
        s.shop.add(bookshelves());
        d.stall = s;
        d.vending.addAll(List.of("nightblock:perk_vigor", "nightblock:perk_deadeye", "nightblock:perk_swift", QUICKHANDS));
        d.guns.addAll(List.of("mp5", "sks"));
        d.chestLoot.add(loot("minecraft:emerald", 10, 16, 1));
        d.chestLoot.add(loot("minecraft:candle", 4, 6, 1));
        d.chestLoot.add(loot("minecraft:golden_apple", 1, 1, 1));
        return d;
    }

    /**
     * The Vigil Chapel: the Chapel of Rest drawn again in timber (the same layout; its own copy of the map, vigil_chapel.tmj,
     * since 0.88.0; only the chapel is drawn as wall, its pews as low wall; coffinwood since 0.82.0, on a dark oak floor),
     * where mourners sat up with the dead. Its own keeper, goods and guns. About a third of the time it arrives burnt out
     * (vigil_chapel~burnt.nbt, 0.88.0).
     */
    static NbConfig.DestinationDef vigilChapel() {
        NbConfig.DestinationDef d = new NbConfig.DestinationDef();
        d.name = "The Vigil Chapel";
        d.desc = "A wooden chapel where mourners sat up with the dead through the night. The vigil keeper still sits by the altar.";
        d.map = "vigil_chapel"; // its own copy of the chapel's map since 0.88.0, for its burnt-out alternate
        d.afterNight = 6;
        d.palette.put("wall", "nightblock:coffinwood_planks");
        d.palette.put("floor", "minecraft:dark_oak_planks");
        d.palette.put("lowwall", "nightblock:coffinwood_slab[type=bottom]");
        NbConfig.IslandDef s = new NbConfig.IslandDef();
        s.keeper = "nightblock:vigil_cemetery";
        s.awningBlock = "minecraft:blue_wool";
        s.shop.add(sale("Candles", "Eight candles for the long night.", "minecraft:candle", 8, 3, 1));
        s.shop.add(sale("Lanterns", "Four lanterns, for sitting up late.", "minecraft:lantern", 4, 4, 1));
        s.shop.add(potion("Holy Water", "Throw it: it heals the living, and the risen hate it.", "minecraft:splash_potion", "minecraft:strong_healing", 10));
        s.shop.add(potion("Night Vision", "See in the dark for a while.", "minecraft:potion", "minecraft:long_night_vision", 8));
        s.shop.add(sale("Golden Apples", "Two, for when it goes wrong.", "minecraft:golden_apple", 2, 20, 1));
        s.shop.add(sale("Totem of Undying", "Hold it in your other hand: it saves you once.", "minecraft:totem_of_undying", 1, 60, 1));
        d.stall = s;
        d.vending.addAll(List.of("nightblock:perk_vigor", "nightblock:perk_ironskin", "nightblock:perk_swift"));
        d.guns.addAll(List.of("m4a1", "vector"));
        d.chestLoot.add(loot("minecraft:emerald", 16, 22, 1));
        d.chestLoot.add(loot("minecraft:candle", 4, 6, 1));
        d.chestLoot.add(loot("minecraft:golden_apple", 1, 2, 1));
        return d;
    }

    /** The Tomb Walk: an avenue of family vaults; a candle-keeper sells from one whose gate was left open. */
    static NbConfig.DestinationDef tombWalk() {
        NbConfig.DestinationDef d = new NbConfig.DestinationDef();
        d.name = "The Tomb Walk";
        d.desc = "An avenue of old family vaults, with an obelisk on the green halfway. One vault's gate stands open, and a candle burns inside.";
        d.map = "tomb_walk";
        d.afterNight = 5;
        d.palette.put("floor", "minecraft:polished_deepslate");
        d.palette.put("hedge", "minecraft:spruce_leaves[persistent=true]");
        NbConfig.IslandDef s = new NbConfig.IslandDef();
        s.keeper = "nightblock:family_cemetery";
        s.awningBlock = "minecraft:black_wool";
        s.shop.add(sale("Soul Lanterns", "Four blue lanterns.", "minecraft:soul_lantern", 4, 4, 1));
        s.shop.add(sale("Deepslate Bricks", "Thirty-two bricks, harder to claw through than stone.", "minecraft:deepslate_bricks", 32, 6, 1));
        s.shop.add(sale("Iron Bars", "Sixteen bars. You can shoot through them.", "minecraft:iron_bars", 16, 8, 1));
        s.shop.add(potion("Holy Water", "Throw it: it heals the living, and the risen hate it.", "minecraft:splash_potion", "minecraft:strong_healing", 10));
        s.shop.add(sale("Golden Apples", "Two, for when it goes wrong.", "minecraft:golden_apple", 2, 20, 1));
        s.shop.add(sale("Totem of Undying", "Hold it in your other hand: it saves you once.", "minecraft:totem_of_undying", 1, 60, 1));
        d.stall = s;
        d.vending.addAll(List.of("nightblock:perk_ironskin", "nightblock:perk_deadeye", "nightblock:perk_scavenger", QUICKHANDS));
        d.guns.addAll(List.of("vector", "ak47"));
        d.chestLoot.add(loot("minecraft:emerald", 16, 24, 1));
        d.chestLoot.add(loot("minecraft:diamond", 1, 2, 1));
        d.chestLoot.add(loot("minecraft:soul_lantern", 2, 3, 1));
        return d;
    }

    /** The Kitchen Garden (0.78.0): a walled vegetable garden; the merchant works from the potting shed against the north wall. */
    static NbConfig.DestinationDef kitchenGarden() {
        NbConfig.DestinationDef d = new NbConfig.DestinationDef();
        d.name = "The Kitchen Garden";
        d.desc = "A walled vegetable garden, its lower beds drowned, the old potting shed still standing against the north wall.";
        d.map = "kitchen_garden";
        d.afterNight = 1;
        NbConfig.IslandDef s = new NbConfig.IslandDef();
        s.keeper = "nightblock:grower_garden";
        s.awningBlock = "minecraft:green_wool";
        s.shop.add(sale("Baked Potatoes", "Eight, out of the shed's stove.", "minecraft:baked_potato", 8, 3, 1));
        s.shop.add(sale("Cake", "Left on the potting table. Put it down and share it.", "minecraft:cake", 1, 5, 1));
        s.shop.add(sale("Bone Meal", "Sixteen handfuls, to make things grow.", "minecraft:bone_meal", 16, 4, 1));
        s.shop.add(sale("Hay Bales", "Eight bales. Land on one and the fall hurts less.", "minecraft:hay_block", 8, 5, 1));
        s.shop.add(sale("Garden Fences", "Sixteen fences, for keeping things out of the beds.", "minecraft:oak_fence", 16, 5, 1));
        s.shop.add(sale("Golden Carrots", "Six, out of the shed's best bed.", "minecraft:golden_carrot", 6, 12, 1));
        s.shop.add(potion("Healing Potion", "Drink to heal at once.", "minecraft:potion", "minecraft:strong_healing", 12));
        d.stall = s;
        d.vending.addAll(List.of("nightblock:perk_vigor", "nightblock:perk_scavenger", "nightblock:perk_second_wind"));
        d.guns.addAll(List.of("m1911", "db_short"));
        d.chestLoot.add(loot("minecraft:emerald", 8, 14, 1));
        d.chestLoot.add(loot("minecraft:carrot", 4, 8, 1));
        d.chestLoot.add(loot("minecraft:honey_bottle", 1, 3, 1));
        return d;
    }

    /** The Willow Mere (0.78.0): a drowned ornamental lake; the merchant hires out of the boathouse on the north shore. */
    static NbConfig.DestinationDef willowMere() {
        NbConfig.DestinationDef d = new NbConfig.DestinationDef();
        d.name = "The Willow Mere";
        d.desc = "The garden's lake, risen over its lawns, with a fallen gazebo on its island and a boathouse on the north shore.";
        d.map = "willow_mere";
        d.afterNight = 3;
        d.palette.put("floor", "minecraft:dark_oak_planks");
        NbConfig.IslandDef s = new NbConfig.IslandDef();
        s.keeper = "nightblock:ferryman_garden";
        s.awningBlock = "minecraft:cyan_wool";
        s.shop.add(sale("Cooked Cod", "Six, caught in the mere. Best not to ask what else is in it.", "minecraft:cooked_cod", 6, 3, 1));
        s.shop.add(sale("Oak Boat", "The last one. Faster than wading.", "minecraft:oak_boat", 1, 4, 1));
        s.shop.add(sale("Lily Pads", "Twelve. Put them on water and walk across.", "minecraft:lily_pad", 12, 3, 1));
        s.shop.add(sale("Fishing Rod", "", "minecraft:fishing_rod", 1, 5, 1));
        s.shop.add(sale("Lanterns", "Four lanterns for the jetty.", "minecraft:lantern", 4, 4, 1));
        s.shop.add(potion("Water Breathing", "For a long look under the water.", "minecraft:potion", "minecraft:long_water_breathing", 8));
        s.shop.add(sale("Golden Apples", "Two, for when it goes wrong.", "minecraft:golden_apple", 2, 20, 1));
        d.stall = s;
        d.vending.addAll(List.of("nightblock:perk_swift", "nightblock:perk_deadeye", "nightblock:perk_vigor", QUICKHANDS));
        d.guns.addAll(List.of("m870", "sks"));
        d.chestLoot.add(loot("minecraft:emerald", 12, 18, 1));
        d.chestLoot.add(loot("minecraft:nautilus_shell", 1, 1, 1));
        d.chestLoot.add(loot("minecraft:cooked_salmon", 3, 5, 1));
        return d;
    }

    /** The Drowned Parterre (0.78.0): the great formal garden round a drowned angel; the merchant keeps the orangery on its terrace. */
    static NbConfig.DestinationDef drownedParterre() {
        NbConfig.DestinationDef d = new NbConfig.DestinationDef();
        d.name = "The Drowned Parterre";
        d.desc = "The great garden of a house that is gone: hedged walks, a little maze, an angel up to her knees in her pool, and the orangery above it all.";
        d.map = "drowned_parterre";
        d.afterNight = 6;
        d.palette.put("hedge", "minecraft:azalea_leaves[persistent=true]");
        NbConfig.IslandDef s = new NbConfig.IslandDef();
        s.keeper = "nightblock:topiary_garden";
        s.awningBlock = "minecraft:orange_wool";
        s.shop.add(sale("Glow Berries", "Twelve. Food, and a light where you plant them.", "minecraft:glow_berries", 12, 4, 1));
        s.shop.add(sale("Honey Bottles", "Four, from the orangery's bees.", "minecraft:honey_bottle", 4, 6, 1));
        s.shop.add(potion("Regeneration Potion", "Heals you slowly for a while.", "minecraft:potion", "minecraft:regeneration", 12));
        s.shop.add(potion("Healing Potion", "Drink to heal at once.", "minecraft:potion", "minecraft:strong_healing", 12));
        s.shop.add(potion("Strength Potion", "Hit harder for a while.", "minecraft:potion", "minecraft:strength", 16));
        s.shop.add(sale("Golden Apples", "Two, for when it goes wrong.", "minecraft:golden_apple", 2, 20, 1));
        s.shop.add(sale("Enchanted Golden Apple", "The best thing there is to eat.", "minecraft:enchanted_golden_apple", 1, 80, 1));
        d.stall = s;
        d.vending.addAll(List.of("nightblock:perk_ironskin", "nightblock:perk_second_wind", "nightblock:perk_deadeye", QUICKHANDS));
        d.guns.addAll(List.of("mp5", "m16a1"));
        d.chestLoot.add(loot("minecraft:emerald", 18, 26, 1));
        d.chestLoot.add(loot("minecraft:diamond", 1, 2, 1));
        d.chestLoot.add(loot("minecraft:golden_carrot", 4, 6, 1));
        return d;
    }

    static NbConfig.ShopEntry bookshelves() {
        return sale("Bookshelves", "Four old bookshelves, for an enchanting table.", "minecraft:bookshelf", 4, 10, 1);
    }

    /** 0.139.0: the three Sentry Guns, in SentryKind order. Kind goes in the kit's NbSentry tag. */
    static List<NbConfig.ShopEntry> sentrySales() {
        String[][] k = {
                {"Rattler Sentry", "green", "Fast little shots, and it swings to the next monster at once: best against crowds of weak ones. Feed it emeralds, mend it with iron."},
                {"Thumper Sentry", "gold", "Slow, heavy shots that punch through armour and knock monsters back: best against big, tough ones. Feed it emeralds, mend it with iron."},
                {"Lobber Sentry", "aqua", "A mortar: lobs shells far over walls and blasts a whole group, but cannot hit anything close to it. Shells blow up dirt, sand and gravel, and char wood."}};
        int[] cost = {70, 70, 90}, night = {4, 4, 8};
        List<NbConfig.ShopEntry> l = new ArrayList<>();
        for (int i = 0; i < k.length; i++) {
            NbConfig.ShopEntry e = sale(k[i][0], k[i][2], "nightblock:sentry_kit", 1, cost[i], night[i]);
            e.nbt = "{NbSentry:{Kind:" + i + "},display:{Name:'{\"text\":\"" + k[i][0] + "\",\"italic\":false,\"color\":\"" + k[i][1] + "\"}'}}";
            l.add(e);
        }
        return l;
    }

    /** 0.139.0: Rattler, Thumper, Lobber - the same damage a second on one plain target, each good at something else. */
    static List<NbConfig.SentryKind> sentryKinds() {
        NbConfig.SentryKind r = new NbConfig.SentryKind();
        r.id = "rattler";
        r.name = "Rattler";
        r.damageMult = 0.5;
        r.intervalMult = 0.5;
        r.quickTarget = true;
        NbConfig.SentryKind t = new NbConfig.SentryKind();
        t.id = "thumper";
        t.name = "Thumper";
        t.damageMult = 4.0;
        t.intervalMult = 4.0;
        t.rangeMult = 1.2;
        t.armorPierce = 0.75;
        t.knockback = 1.2;
        NbConfig.SentryKind m = new NbConfig.SentryKind();
        m.id = "lobber";
        m.name = "Lobber";
        m.damageMult = 3.0;
        m.intervalMult = 4.0;
        m.rangeMult = 2.0;
        m.minRange = 7.0;
        m.splashRadius = 3.0;
        m.indirect = true;
        m.breaksBlocks = true;
        return new ArrayList<>(List.of(r, t, m));
    }

    static NbConfig.ShopEntry sale(String name, String desc, String item, int count, int cost, int night) {
        NbConfig.ShopEntry e = new NbConfig.ShopEntry();
        e.name = name;
        e.desc = desc;
        e.item = item;
        e.count = count;
        e.cost = cost;
        e.minNight = night;
        return e;
    }

    private static NbConfig.ShopEntry helper(String name, String desc, String entity, String icon, int cost, int night) {
        NbConfig.ShopEntry e = sale(name, desc, "", 1, cost, night);
        e.summon = entity;
        e.icon = icon;
        return e;
    }

    static NbConfig.ShopEntry stonewarden() {
        return helper("Stonewarden", "Slams the ground and draws monsters off you.",
                "nightblock:stonewarden", "minecraft:chiseled_stone_bricks", 60, 4);
    }

    static NbConfig.ShopEntry frostwarden() {
        return helper("Frostwarden", "Shoots frost bolts that slow monsters down.",
                "nightblock:frostwarden", "minecraft:blue_ice", 30, 2);
    }

    /** 0.38.0: the shop's vanilla golems become the wardens, in the same place on the page. Returns true if shop changed. */
    static boolean wardens(List<NbConfig.ShopEntry> shop) {
        boolean changed = false;
        Object[][] swaps = {{"minecraft:iron_golem", stonewarden()}, {"minecraft:snow_golem", frostwarden()}};
        for (Object[] sw : swaps) {
            NbConfig.ShopEntry now = (NbConfig.ShopEntry) sw[1];
            int at = -1;
            for (int i = 0; i < shop.size(); i++) if (shop.get(i) != null && sw[0].equals(shop.get(i).summon)) at = i;
            if (at < 0) continue;
            shop.set(at, now);
            for (int i = shop.size() - 1; i >= 0; i--) {
                if (i != at && shop.get(i) != null && now.name.equals(shop.get(i).name)) {
                    shop.remove(i);
                    if (i < at) at--;
                }
            }
            changed = true;
        }
        return changed;
    }

    static NbConfig.ShopEntry frag() {
        return sale("Frag Grenades", "Two. Throw one: it bounces, and goes off two seconds later. It hurts only monsters.", "nightblock:frag_grenade", 2, 8, 1);
    }

    /** The bench's Defences page. Entries whose mod is not installed are simply not shown. */
    static List<NbConfig.ShopEntry> shop() {
        List<NbConfig.ShopEntry> l = new ArrayList<>();
        l.addAll(sentrySales());
        l.add(stonewarden());
        l.add(frostwarden());
        l.add(sale("Gnasher Plate", "A floor trap: iron jaws snap shut on what steps in, and hold it. Resets itself; emeralds top up its uses.", "nightblock:gnasher_plate", 1, 20, 1));
        l.add(sale("Rime Plate", "A floor trap that freezes everything close by.", "nightblock:rime_plate", 1, 30, 3));
        l.add(sale("Arc Plate", "A floor trap whose bolt jumps from monster to monster.", "nightblock:arc_plate", 1, 40, 4));
        l.add(sale("Cinder Plate", "A floor trap that sets everything close by alight.", "nightblock:cinder_plate", 1, 30, 3));
        l.add(frag());
        l.addAll(EclipseGrenades.sales());
        l.add(sale("Night Bone", "Offer it to a Night Hound: it might become your pet.", "nightblock:night_bone", 1, 12, 3));
        l.add(sale("Basic Turret", "TACZ Turrets: place it, then load a gun and ammo.", "tacz_turrets:basic_turret", 1, 60, 4));
        l.add(sale("Dirt", "Sixteen dirt, to build out the island.", "minecraft:dirt", 16, 2, 1));
        l.add(sale("Cobblestone", "Thirty-two cobblestone.", "minecraft:cobblestone", 32, 3, 1));
        l.add(sale("Oak Planks", "Thirty-two planks.", "minecraft:oak_planks", 32, 3, 1));
        l.add(sale("Barricade", "Eight fences. Monsters cannot jump them.", "minecraft:oak_fence", 8, 5, 1));
        l.add(sale("Cobwebs", "Four webs to slow a rush.", "minecraft:cobweb", 4, 6, 1));
        l.add(sale("Shield", "Hold right-click to block.", "minecraft:shield", 1, 10, 1));
        l.add(sale("Golden Apple", "For when it goes wrong.", "minecraft:golden_apple", 1, 12, 1));
        l.add(sale("Spike Traps", "Two floor traps (Simply Traps).", "simply_traps:spike_trap", 2, 10, 2));
        l.add(sale("Barbed Wire", "Two coils (Simply Traps).", "simply_traps:circular_barbed_wire_iron", 2, 8, 2));
        l.add(sale("Slime Traps", "Two sticky traps (Simply Traps).", "simply_traps:slime_trap", 2, 8, 2));
        return l;
    }

    // ---------------------------------------------------------------- the Gunsmith

    /**
     * Attachment prices, cheapest help first: a sight or a laser is pocket money, a scope or a silencer a night's
     * takings, the biggest magazines and special rounds come late and dear. First match wins, so longer matches go first.
     */
    static List<NbConfig.AttachmentPrice> attachmentPrices() {
        List<NbConfig.AttachmentPrice> l = new ArrayList<>();
        l.add(new NbConfig.AttachmentPrice("extended_mag_3", 28, 6));
        l.add(new NbConfig.AttachmentPrice("extended_mag_2", 18, 3));
        l.add(new NbConfig.AttachmentPrice("extended_mag_1", 10, 1));
        l.add(new NbConfig.AttachmentPrice("ammo_mod_", 16, 4));
        l.add(new NbConfig.AttachmentPrice("muzzle_silencer", 14, 2));
        l.add(new NbConfig.AttachmentPrice("muzzle_", 10, 1));
        l.add(new NbConfig.AttachmentPrice("scope_standard_8x", 18, 4));
        l.add(new NbConfig.AttachmentPrice("scope_1873_6x", 16, 3));
        l.add(new NbConfig.AttachmentPrice("scope_", 12, 2));
        l.add(new NbConfig.AttachmentPrice("sight_", 6, 1));
        l.add(new NbConfig.AttachmentPrice("laser_", 5, 1));
        l.add(new NbConfig.AttachmentPrice("grip_", 8, 1));
        l.add(new NbConfig.AttachmentPrice("oem_stock", 6, 1));
        l.add(new NbConfig.AttachmentPrice("stock_", 10, 2));
        l.add(new NbConfig.AttachmentPrice("bayonet_", 8, 1));
        l.add(new NbConfig.AttachmentPrice("", 10, 1));
        return l;
    }

    /** The Gunsmith on Smithy Crag (so every run deals it somewhere), and an Attachment Case in every structure vault. */
    static void gunsmith(List<NbConfig.IslandDef> islands, List<NbConfig.ZoneDef> zones) {
        for (NbConfig.IslandDef d : islands) {
            if (d == null || !"Smithy Crag".equalsIgnoreCase(d.name)) continue;
            if (d.machines == null) d.machines = new ArrayList<>();
            if (!d.machines.contains("nightblock:gunsmith")) d.machines.add("nightblock:gunsmith");
        }
        for (NbConfig.ZoneDef z : zones) {
            if (z == null) continue;
            for (NbConfig.StructureDef st : new NbConfig.StructureDef[]{z.structure, z.second}) {
                if (st == null) continue;
                if (st.vaultLoot == null) st.vaultLoot = new ArrayList<>();
                if (st.vaultLoot.stream().noneMatch(x -> x != null && "nightblock:attachment_case".equals(x.item))) {
                    st.vaultLoot.add(loot("nightblock:attachment_case", 1, 2, 1));
                }
            }
        }
    }

    /** The Quickhands machine (0.190.0). */
    static final String QUICKHANDS = "nightblock:perk_quickhands";

    /**
     * 0.190.0: Quickhands joins Fletcher's Roost's machines (and so a run's deal), and every destination whose vending
     * spot can be Deadeye can be Quickhands too. Used by the defaults and by the config migration alike.
     */
    static boolean quickhands(List<NbConfig.IslandDef> islands, List<NbConfig.ZoneDef> zones) {
        boolean changed = false;
        for (NbConfig.IslandDef d : islands) {
            if (d == null || !"Fletcher's Roost".equalsIgnoreCase(d.name)) continue;
            if (d.machines == null) d.machines = new ArrayList<>();
            if (!d.machines.contains(QUICKHANDS)) {
                d.machines.add(QUICKHANDS);
                changed = true;
            }
        }
        for (NbConfig.ZoneDef z : zones) {
            if (z == null || z.destinations == null) continue;
            for (NbConfig.DestinationDef d : z.destinations) {
                if (d == null || d.vending == null || !d.vending.contains("nightblock:perk_deadeye") || d.vending.contains(QUICKHANDS)) continue;
                d.vending = new ArrayList<>(d.vending);
                d.vending.add(QUICKHANDS);
                changed = true;
            }
        }
        return changed;
    }

    /** 0.40.0: an Eclipse Nexus on Gilded Isle, so every run with shuffled islands deals one onto an island too. */
    static boolean wonderEngine(List<NbConfig.IslandDef> islands) {
        for (NbConfig.IslandDef d : islands) {
            if (d == null || !"Gilded Isle".equalsIgnoreCase(d.name)) continue;
            if (d.machines == null) d.machines = new ArrayList<>();
            if (!d.machines.contains("nightblock:wonder_engine")) {
                d.machines.add("nightblock:wonder_engine");
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- moon amulets

    /** The peddlers who sell Moon Amulets (settings.json nightfall "amulet"): the homely shops, and the one in the graveyard. */
    static final List<String> MOON_PEDDLERS = List.of("Orchard Isle", "Baker's Bluff", "Painter's Isle", "Brewer's Perch", "Mourner's Rest");

    static NbConfig.ShopEntry moonAmulet() {
        return sale("Moon Amulet", "Hold it up and use it: night falls at once. Stacks to 16.", "nightblock:moon_amulet", 1, 6, 1);
    }

    /** Puts a Moon Amulet on the counter of every peddler named in MOON_PEDDLERS that has none yet. */
    static boolean amulets(List<NbConfig.IslandDef> defs) {
        boolean added = false;
        if (defs == null) return false;
        for (NbConfig.IslandDef d : defs) {
            if (d == null || d.name == null || MOON_PEDDLERS.stream().noneMatch(n -> n.equalsIgnoreCase(d.name))) continue;
            if (d.shop == null) d.shop = new ArrayList<>();
            if (d.shop.stream().anyMatch(e -> e != null && "nightblock:moon_amulet".equals(e.item))) continue;
            d.shop.add(moonAmulet());
            added = true;
        }
        return added;
    }

    // ---------------------------------------------------------------- sky islands

    static NbConfig.IslandDef island(String name, String desc, int afterNight, int distance, int height, int radius,
                                             String top, String fill, String awning, String tree) {
        NbConfig.IslandDef d = new NbConfig.IslandDef();
        d.name = name;
        d.desc = desc;
        d.afterNight = afterNight;
        d.distance = distance;
        d.height = height;
        d.radius = radius;
        d.topBlock = top;
        d.fillBlock = fill;
        d.awningBlock = awning;
        d.tree = tree;
        return d;
    }

    static NbConfig.ShopEntry potion(String name, String desc, String item, String potion, int cost) {
        NbConfig.ShopEntry e = sale(name, desc, item, 1, cost, 1);
        e.nbt = "{Potion:\"" + potion + "\"}";
        return e;
    }

    /** One island after each of these nights, further out each time: something to build towards. */
    static LinkedHashMap<String, Integer> islandPicks() {
        LinkedHashMap<String, Integer> m = new LinkedHashMap<>();
        m.put("shop", 4);
        m.put("feature", 2);
        m.put("road_shop", 3);
        m.put("cemetery_shop", 3);
        m.put("garden_shop", 3);
        m.put("foundry_shop", 3);
        m.put("crypt_shop", 3);
        m.put("crypt_grounds", 2);
        return m;
    }

    static List<Integer> islandNights() {
        return new ArrayList<>(List.of(1, 2, 3, 5, 7, 9));
    }

    /** Sets what makes a design one of several: its pool, its outline and its decoration. */
    // ---------------------------------------------------------------- zones

    /**
     * What stands beside the Old Road (0.27.0): its props (Props.ROAD), milestones and lamps twice as often, with ferns
     * and long grass between them so that the verge is not crowded.
     */
    static final List<String> OLD_ROAD_CLUTTER = List.of("nightblock:milestone", "nightblock:milestone", "nightblock:cart_wheel",
            "nightblock:crates", "nightblock:grain_sacks", "nightblock:travelers_pack", "nightblock:campfire_ring",
            "nightblock:cairn", "nightblock:cairn", "nightblock:broken_fence", "nightblock:broken_fence",
            "nightblock:impaled_corpse", "nightblock:head_on_pike",
            "minecraft:fern", "minecraft:fern", "minecraft:fern", "minecraft:fern", "minecraft:grass", "minecraft:grass", "minecraft:grass",
            "minecraft:grass", "minecraft:fern", "minecraft:mossy_cobblestone_wall", "minecraft:grass");

    /**
     * The Old Road's big things (0.71.0), now and then beside its roads: lamps most often, then signposts and shrines,
     * and once in a while a wagon nobody came back for, a scarecrow, a gibbet.
     */
    static final List<String> OLD_ROAD_LANDMARKS = List.of("nightblock:road_lamp", "nightblock:road_lamp", "nightblock:road_lamp",
            "nightblock:signpost", "nightblock:signpost", "nightblock:wayshrine", "nightblock:wayshrine", "nightblock:broken_cart",
            "nightblock:old_well", "nightblock:hitching_post", "nightblock:toll_barrier", "nightblock:inn_sign", "nightblock:fallen_column",
            "nightblock:knight_statue", "nightblock:stone_bench", "nightblock:weapon_rack", "nightblock:covered_wagon", "nightblock:scarecrow",
            "nightblock:scarecrow", "nightblock:gibbet", "nightblock:fallen_tree", "nightblock:standing_stones",
            "nightblock:pike_row");

    /** The Cemetery's big things (0.71.0): tall stones and tombs most often; a mausoleum, a gate, the crow tree now and then. */
    static final List<String> CEMETERY_LANDMARKS = List.of("nightblock:obelisk", "nightblock:obelisk", "nightblock:ring_cross",
            "nightblock:ring_cross", "nightblock:sarcophagus", "nightblock:sarcophagus", "nightblock:coffin", "nightblock:open_grave",
            "nightblock:open_grave", "nightblock:grave_bell", "nightblock:grave_bell", "nightblock:gargoyle_pillar", "nightblock:mourner_statue",
            "nightblock:buried_giant_hand", "nightblock:mausoleum_front", "nightblock:lychgate", "nightblock:hanging_tree",
            "nightblock:hanging_tree", "nightblock:cemetery_gate");

    /** What stands beside the Sunken Garden's walks (0.66.0): its one-block props, the lamp and the trellis twice as often. */
    static final List<String> GARDEN_CLUTTER = List.of("nightblock:wilted_pot", "nightblock:drowned_trough", "nightblock:thorn_trellis",
            "nightblock:thorn_trellis", "nightblock:waiting_bench", "nightblock:corpse_light_lamp", "nightblock:corpse_light_lamp",
            "nightblock:drowned_basket", "nightblock:abandoned_tools", "nightblock:dead_skep");

    /** The Sunken Garden's big things beside its walks (0.72.0). */
    static final List<String> GARDEN_LANDMARKS = List.of("nightblock:strangled_pillar", "nightblock:strangled_pillar", "nightblock:overgrown_topiary",
            "nightblock:overgrown_topiary", "nightblock:weeping_cherub", "nightblock:weeping_cherub", "nightblock:drowned_angel",
            "nightblock:dead_willow", "nightblock:dead_willow", "nightblock:gazebo_ruin", "nightblock:bramble_arch", "nightblock:tide_wall",
            "nightblock:cold_frame");

    /** What stands beside the Foundry's walks (0.67.0): its one-block props, the cage lamp twice as often. */
    static final List<String> FOUNDRY_CLUTTER = List.of("nightblock:spilled_crucible", "nightblock:mould_tray", "nightblock:struck_anvil",
            "nightblock:stokers_heap", "nightblock:leaking_drum", "nightblock:pressure_valve", "nightblock:shift_clock", "nightblock:empty_pegs",
            "nightblock:cage_lamp", "nightblock:cage_lamp");

    /** The Crypt's one-block props beside its walks (0.172.0), the candles twice as often. */
    static final List<String> CRYPT_CLUTTER = List.of("nightblock:candle_stand", "nightblock:candle_stand", "nightblock:skull_baluster",
            "nightblock:skull_baluster", "nightblock:ossuary_niche", "nightblock:bone_urn", "nightblock:offering_dish", "nightblock:floor_grate",
            "nightblock:tomb_plaque");

    /** The Crypt's big things beside its walks (0.172.0). */
    static final List<String> CRYPT_LANDMARKS = List.of("nightblock:knight_effigy", "nightblock:knight_effigy", "nightblock:ossuary_wall",
            "nightblock:crypt_arch", "nightblock:crypt_arch", "nightblock:candelabrum", "nightblock:candelabrum", "nightblock:shrouded_dead",
            "nightblock:shrouded_dead");

    static final List<String> CRYPT_GROUNDS = List.of("The Ossuary Court", "The Dry Graves");

    /** The Crypt's islands from when it lay under the open sky (0.172.0): the Cemetery's since 0.173.0, two of them a run. */
    static List<NbConfig.IslandDef> cryptGrounds() {
        List<NbConfig.IslandDef> out = new ArrayList<>();
        NbConfig.IslandDef d = look(island("The Bonehouse", "Bones put away neatly, shelf on shelf. Something keeps them neat. Clear it out for its treasure.",
                1, 24, 0, 4, "minecraft:polished_andesite", "minecraft:stone", "minecraft:light_gray_wool", ""), "crypt_grounds", "tiered", "crypt", "bones", "cobwebs", "dripstone");
        d.stall = false;
        d.coreBlock = "minecraft:deepslate";
        for (String id : new String[]{"minecraft:skeleton", "minecraft:skeleton", "minecraft:stray", "minecraft:zombie"}) d.guards.add(id);
        d.guardExtraNights = 3;
        d.chestLoot.add(loot("minecraft:emerald", 45, 60, 1));
        d.chestLoot.add(loot("minecraft:diamond", 3, 4, 1));
        d.chestLoot.add(loot("minecraft:golden_apple", 2, 2, 1));
        d.chestLoot.add(loot("minecraft:arrow", 24, 32, 1));
        out.add(d);

        d = look(island("The Candle Gallery", "A long hall of candles that never burn down. Whatever lit them is still about.",
                1, 22, 1, 4, "minecraft:stone_bricks", "minecraft:andesite", "minecraft:white_wool", ""), "crypt_grounds", "long", "crypt", "lanterns", "cobwebs", "dripstone");
        d.cells = 2;
        d.stall = false;
        d.coreBlock = "minecraft:deepslate";
        d.chestLoot.add(loot("minecraft:emerald", 18, 26, 1));
        d.chestLoot.add(loot("minecraft:candle", 8, 12, 1));
        d.chestLoot.add(loot("minecraft:golden_carrot", 4, 6, 1));
        out.add(d);

        d = look(island("The Sealed Stair", "A stair that goes down to a door bricked up from the other side.", 1, 26, 2, 4,
                "minecraft:cracked_stone_bricks", "minecraft:deepslate", "minecraft:gray_wool", ""), "crypt_grounds", "rugged", "crypt", "ruins", "bones", "dripstone");
        d.stall = false;
        d.coreBlock = "minecraft:deepslate";
        for (String ore : new String[]{"minecraft:iron_ore", "minecraft:iron_ore", "minecraft:gold_ore", "minecraft:lapis_ore", "minecraft:coal_ore",
                "minecraft:diamond_ore"}) d.ores.add(ore);
        d.chestLoot.add(loot("minecraft:emerald", 18, 26, 1));
        d.chestLoot.add(loot("minecraft:iron_pickaxe", 1, 1, 1));
        d.chestLoot.add(loot("minecraft:bone_block", 4, 6, 1));
        out.add(d);
        return out;
    }

    /**
     * The Crypt (0.172.0), the fifth zone: the halls under the dead, grey stone trimmed in terracotta, candles that nobody
     * living lights. Its key is the fifth: with it the team has all five, and the Coil can be fought (coilKeys).
     */
    static NbConfig.ZoneDef crypt() {
        NbConfig.ZoneDef z = new NbConfig.ZoneDef();
        z.name = "the Crypt";
        z.biome = "nightblock:crypt";
        z.mapFill = "#5E6874";
        z.mapBorder = "#C0704E";
        sources(z, "minecraft:stone", 16, "minecraft:andesite", 12, "minecraft:deepslate", 10, "minecraft:tuff", 8, "minecraft:bone_block", 8,
                "minecraft:coal_ore", 8, "minecraft:iron_ore", 8, "minecraft:gold_ore", 5, "minecraft:lapis_ore", 3, "minecraft:diamond_ore", 1);
        z.road = "crypt passage";
        // Its own flagstones and terracotta among the stone bricks (CryptBlocks; they cannot be dug, the rest can).
        z.paving.addAll(List.of("minecraft:stone_bricks", "minecraft:stone_bricks", "nightblock:crypt_flagstone", "nightblock:crypt_flagstone",
                "minecraft:polished_andesite", "minecraft:polished_andesite", "minecraft:cracked_stone_bricks", "minecraft:chiseled_stone_bricks",
                "nightblock:crypt_terracotta"));
        z.verge.addAll(List.of("minecraft:andesite", "minecraft:andesite", "minecraft:gravel", "minecraft:cobblestone", "minecraft:tuff",
                "minecraft:bone_block"));
        z.rock.addAll(List.of("minecraft:stone", "minecraft:stone", "minecraft:andesite", "minecraft:deepslate", "minecraft:tuff", "minecraft:cobblestone"));
        z.stairs = "nightblock:crypt_stone_stairs";
        z.post = "nightblock:crypt_stone_wall";
        z.lamp = "minecraft:lantern";
        z.clutter.addAll(List.of("minecraft:skeleton_skull", "minecraft:cobweb", "minecraft:brick_wall", "nightblock:candle_cluster", "nightblock:candle_cluster"));
        z.clutter.addAll(CRYPT_CLUTTER);
        z.landmarks.addAll(CRYPT_LANDMARKS);
        z.ragged = 0.12;
        z.path = "dogleg";
        z.wander = 2;
        z.relief = 1;
        z.groundDensity = 1.4;
        z.groundColor = "#A8B0B8";

        z.underground = true;
        z.rooms.addAll(CryptShops.all());

        NbConfig.StructureDef st = structure("The Undercroft", "A crypt older than the road. Four candles were set out for the dead, and never lit.",
                "crypt", 4, "minecraft:wither_skeleton", "The Ossuarist", 140, 8, "minecraft:skeleton", "minecraft:skeleton", "minecraft:stray");
        st.chestLoot.add(loot("minecraft:emerald", 14, 20, 1));
        st.chestLoot.add(loot("minecraft:candle", 6, 8, 1));
        st.chestLoot.add(loot("minecraft:torch", 8, 12, 1));   // the undercroft is pitch dark
        st.chestLoot.add(loot("minecraft:arrow", 16, 24, 1));
        st.vaultLoot.add(loot("minecraft:emerald", 75, 95, 1));
        st.vaultLoot.add(loot("minecraft:diamond", 6, 8, 1));
        st.vaultLoot.add(loot("minecraft:golden_apple", 4, 4, 1));
        st.vaultLoot.add(loot("minecraft:totem_of_undying", 1, 1, 1));
        st.groundsLoot.add(loot("minecraft:emerald", 10, 14, 1));
        st.groundsLoot.add(loot("minecraft:bone_block", 4, 6, 1));
        st.groundsLoot.add(loot("minecraft:golden_apple", 1, 1, 1));
        z.structure = st;
        return z;
    }

    /** The Foundry's big things beside its walks (0.72.0). */
    static final List<String> FOUNDRY_LANDMARKS = List.of("nightblock:breathing_bellows", "nightblock:breathing_bellows", "nightblock:derailed_cart",
            "nightblock:derailed_cart", "nightblock:smokestack_stump", "nightblock:crane_hook", "nightblock:crane_hook", "nightblock:half_buried_gear",
            "nightblock:half_buried_gear", "nightblock:burst_pipe_run", "nightblock:shift_lockers");

    /** 0.79.0: the Foundry's destinations (destinations/shift_canteen.tmj): the cook sells through the canteen's serving hatch. */
    static NbConfig.DestinationDef shiftCanteen() {
        NbConfig.DestinationDef d = new NbConfig.DestinationDef();
        d.name = "The Shift Canteen";
        d.desc = "Where the shifts clocked in and ate. The clock stopped long ago, but there is a cook at the serving hatch.";
        d.map = "shift_canteen";
        d.afterNight = 1;
        d.palette.put("wall", "minecraft:bricks");
        d.palette.put("floor", "minecraft:dark_oak_planks");
        NbConfig.IslandDef s = new NbConfig.IslandDef();
        s.keeper = "nightblock:cook_foundry";
        s.awningBlock = "minecraft:red_wool";
        s.shop.add(sale("Stew", "Four bowls, hot.", "minecraft:mushroom_stew", 4, 4, 1));
        s.shop.add(sale("Baked Potatoes", "Twelve, wrapped in a cloth.", "minecraft:baked_potato", 12, 4, 1));
        s.shop.add(sale("Cooked Beef", "Eight steaks.", "minecraft:cooked_beef", 8, 6, 1));
        s.shop.add(sale("Golden Carrots", "Eight of them.", "minecraft:golden_carrot", 8, 10, 1));
        s.shop.add(sale("Cake", "A whole cake. Put it down and share it.", "minecraft:cake", 1, 6, 1));
        s.shop.add(potion("Healing Potion", "Drink to heal at once.", "minecraft:potion", "minecraft:strong_healing", 12));
        s.shop.add(sale("Golden Apples", "Two, for when it goes wrong.", "minecraft:golden_apple", 2, 20, 1));
        d.stall = s;
        d.vending.addAll(List.of("nightblock:perk_vigor", "nightblock:perk_swift", "nightblock:perk_second_wind"));
        d.guns.addAll(List.of("mp5", "uzi"));
        d.chestLoot.add(loot("minecraft:emerald", 12, 18, 1));
        d.chestLoot.add(loot("minecraft:coal", 8, 12, 1));
        d.chestLoot.add(loot("minecraft:bread", 4, 6, 1));
        return d;
    }

    /** 0.79.0: destinations/casting_hall.tmj. The merchant works the tool crib's window, an iron cage in the shed's corner. */
    static NbConfig.DestinationDef castingHall() {
        NbConfig.DestinationDef d = new NbConfig.DestinationDef();
        d.name = "The Casting Hall";
        d.desc = "The long shed where the iron was poured. The roof is gone and the ladle lies tipped, but someone is minding the tool crib.";
        d.map = "casting_hall";
        d.afterNight = 3;
        d.palette.put("floor", "minecraft:polished_deepslate");
        d.palette.put("fence", "minecraft:iron_bars");
        NbConfig.IslandDef s = new NbConfig.IslandDef();
        s.keeper = "nightblock:cribman_foundry";
        s.awningBlock = "minecraft:gray_wool";
        s.shop.add(sale("Iron Pickaxe", "From the crib, sharpened.", "minecraft:iron_pickaxe", 1, 12, 1));
        s.shop.add(sale("Iron Axe", "From the crib, sharpened.", "minecraft:iron_axe", 1, 12, 1));
        s.shop.add(sale("Iron Bars", "Sixteen bars. You can shoot through them.", "minecraft:iron_bars", 16, 8, 1));
        s.shop.add(sale("Chains", "Eight lengths of chain.", "minecraft:chain", 8, 4, 1));
        s.shop.add(sale("Anvil", "For mending what the night breaks.", "minecraft:anvil", 1, 18, 1));
        s.shop.add(sale("Iron Ingots", "Eight ingots.", "minecraft:iron_ingot", 8, 10, 1));
        s.shop.add(sale("Shield", "Hold it up and most things bounce off.", "minecraft:shield", 1, 12, 1));
        s.shop.add(potion("Healing Potion", "Drink to heal at once.", "minecraft:potion", "minecraft:strong_healing", 12));
        d.stall = s;
        d.vending.addAll(List.of("nightblock:perk_ironskin", "nightblock:perk_second_wind", "nightblock:perk_scavenger"));
        d.guns.addAll(List.of("m870", "sks"));
        d.chestLoot.add(loot("minecraft:emerald", 16, 24, 1));
        d.chestLoot.add(loot("minecraft:iron_ingot", 6, 10, 1));
        d.chestLoot.add(loot("minecraft:diamond", 1, 2, 1));
        return d;
    }

    /** 0.79.0: destinations/goods_yard.tmj. The foreman sells from his office window, up on the loading platform. */
    static NbConfig.DestinationDef goodsYard() {
        NbConfig.DestinationDef d = new NbConfig.DestinationDef();
        d.name = "The Goods Yard";
        d.desc = "Where the iron went out by rail. A cart lies off the tracks, and a light is on in the foreman's office.";
        d.map = "goods_yard";
        d.afterNight = 5;
        NbConfig.IslandDef s = new NbConfig.IslandDef();
        s.keeper = "nightblock:foreman_foundry";
        s.awningBlock = "minecraft:yellow_wool";
        s.shop.add(sale("Rails", "Thirty-two rails, off the old line.", "minecraft:rail", 32, 6, 1));
        s.shop.add(sale("Minecart", "Put it on the rails and ride.", "minecraft:minecart", 1, 6, 1));
        s.shop.add(sale("Scaffolding", "Thirty-two. Climb up, build out.", "minecraft:scaffolding", 32, 8, 1));
        s.shop.add(sale("Ladders", "Sixteen ladders.", "minecraft:ladder", 16, 4, 1));
        s.shop.add(sale("Crossbow", CROSSBOW_WORDS, "minecraft:crossbow", 1, 15, 1));
        s.shop.add(sale("Arrows", "Thirty-two arrows.", "minecraft:arrow", 32, 8, 1));
        s.shop.add(potion("Healing Potion", "Drink to heal at once.", "minecraft:potion", "minecraft:strong_healing", 12));
        s.shop.add(sale("Golden Apples", "Two, for when it goes wrong.", "minecraft:golden_apple", 2, 20, 1));
        d.stall = s;
        d.vending.addAll(List.of("nightblock:perk_deadeye", "nightblock:perk_ironskin", "nightblock:perk_swift", QUICKHANDS));
        d.guns.addAll(List.of("ak47", "m4a1"));
        d.chestLoot.add(loot("minecraft:emerald", 18, 26, 1));
        d.chestLoot.add(loot("minecraft:iron_block", 1, 2, 1));
        d.chestLoot.add(loot("minecraft:golden_apple", 1, 1, 1));
        return d;
    }

    /**
     * 0.144.0: the Foundry's lava seller (destinations/tapping_floor.tmj). The keeper sells through the barred window of
     * the hut beside the last furnace still tapped; the map's water is lava here, behind iron bars. Always a merchant.
     */
    static NbConfig.DestinationDef tappingFloor() {
        NbConfig.DestinationDef d = new NbConfig.DestinationDef();
        d.name = "The Tapping Floor";
        d.desc = "Where the furnaces were tapped. One still burns, and the keeper fills buckets at its runner.";
        d.map = "tapping_floor";
        d.afterNight = 4;
        d.shopOdds = new double[]{1, 0, 0, 0};
        d.palette.put("water", "minecraft:lava");
        d.palette.put("fence", "minecraft:iron_bars");
        d.palette.put("wall", "minecraft:bricks");
        d.palette.put("floor", "minecraft:polished_blackstone_bricks");
        NbConfig.IslandDef s = new NbConfig.IslandDef();
        s.keeper = "nightblock:tapper_foundry";
        s.awningBlock = "minecraft:red_wool";
        s.shop.add(sale("Lava Bucket", "Straight from the tap. Mind your fingers.", "minecraft:lava_bucket", 1, 10, 1));
        s.shop.add(potion("Fire Resistance", "For when you can't mind them.", "minecraft:potion", "minecraft:fire_resistance", 10));
        s.shop.add(sale("Obsidian", "Four blocks. The toughest wall there is.", "minecraft:obsidian", 4, 12, 1));
        s.shop.add(sale("Flint and Steel", "", "minecraft:flint_and_steel", 1, 4, 1));
        s.shop.add(sale("Campfires", "Two. They cook, they light, and they burn whatever stands in them.", "minecraft:campfire", 2, 5, 1));
        s.shop.add(sale("Polished Blackstone", "Thirty-two blocks off the slag heap.", "minecraft:polished_blackstone", 32, 5, 1));
        s.shop.add(potion("Healing Potion", "Drink to heal at once.", "minecraft:potion", "minecraft:strong_healing", 12));
        d.stall = s;
        d.chestLoot.add(loot("minecraft:emerald", 14, 22, 1));
        d.chestLoot.add(loot("minecraft:magma_cream", 1, 3, 1));
        d.chestLoot.add(loot("minecraft:fire_charge", 1, 2, 1));
        return d;
    }

    /**
     * 0.144.0: the Sunken Garden's water seller (destinations/pump_house.tmj). The keeper sells through the door of the
     * pump house over the old well; the cheapest water anywhere. Always a merchant.
     */
    static NbConfig.DestinationDef pumpHouse() {
        NbConfig.DestinationDef d = new NbConfig.DestinationDef();
        d.name = "The Pump House";
        d.desc = "A brick pump house over the garden's old well, still pumping. The keeper fills buckets at the spout.";
        d.map = "pump_house";
        d.afterNight = 2;
        d.shopOdds = new double[]{1, 0, 0, 0};
        d.palette.put("wall", "minecraft:bricks");
        d.palette.put("lowwall", "minecraft:mossy_stone_brick_wall");
        NbConfig.IslandDef s = new NbConfig.IslandDef();
        s.keeper = "nightblock:pumper_garden";
        s.awningBlock = "minecraft:blue_wool";
        s.shop.add(sale("Water Bucket", "Fresh from the well.", "minecraft:water_bucket", 1, 4, 1));
        s.shop.add(sale("Cauldron", "Keeps a bucket's worth for later.", "minecraft:cauldron", 1, 6, 1));
        s.shop.add(sale("Sponge", "Soaks up a flood. Dry it in a furnace and use it again.", "minecraft:sponge", 1, 10, 1));
        s.shop.add(sale("Packed Ice", "Eight blocks. It never melts, and it makes a very fast path.", "minecraft:packed_ice", 8, 8, 1));
        s.shop.add(sale("Kelp", "Sixteen. Dry it in a furnace for a snack.", "minecraft:kelp", 16, 3, 1));
        s.shop.add(potion("Water Breathing", "For a long look under the water.", "minecraft:potion", "minecraft:water_breathing", 8));
        s.shop.add(potion("Healing Potion", "Drink to heal at once.", "minecraft:potion", "minecraft:strong_healing", 12));
        d.stall = s;
        d.chestLoot.add(loot("minecraft:emerald", 8, 14, 1));
        d.chestLoot.add(loot("minecraft:sea_pickle", 2, 4, 1));
        d.chestLoot.add(loot("minecraft:nautilus_shell", 1, 1, 1));
        return d;
    }

    /** The zone around the home block (the Old Road, with the Tollkeep), and the Cemetery behind its gates. */
    /**
     * The Old Road's own islands (0.132.0). When the run starts in another zone (settings "startZone") the Old Road
     * lies behind a gate like the rest, and these come one a night once it is opened; when it is home they come
     * there instead, after the run's own islands.
     */
    static List<NbConfig.IslandDef> oldRoadRooms() {
        List<NbConfig.IslandDef> out = new ArrayList<>();
        NbConfig.IslandDef d = look(island("The Last Inn", "The last inn before the dark. The landlord still serves, and asks nothing about where you are going.", 1, 22, 1, 5,
                "minecraft:grass_block", "minecraft:dirt", "minecraft:brown_wool", "minecraft:spruce"), "", "round", "roadside", "lanterns", "barrels", "hay");
        d.keeper = "nightblock:innkeeper";
        d.shop.add(sale("Torches", "Sixteen torches.", "minecraft:torch", 16, 2, 1));
        d.shop.add(sale("Bread", "Six loaves for the road.", "minecraft:bread", 6, 3, 1));
        d.shop.add(sale("Cobblestone", "Sixty-four stones to wall yourself in.", "minecraft:cobblestone", 64, 5, 1));
        d.shop.add(sale("Iron Bars", "Sixteen bars. You can shoot through them.", "minecraft:iron_bars", 16, 8, 1));
        d.shop.add(potion("Healing Potion", "Drink to heal at once.", "minecraft:potion", "minecraft:strong_healing", 12));
        d.shop.add(sale("Golden Apples", "Two, for when it goes wrong.", "minecraft:golden_apple", 2, 20, 1));
        d.chestLoot.add(loot("minecraft:emerald", 10, 16, 1));
        d.chestLoot.add(loot("minecraft:lantern", 2, 3, 1));
        out.add(d);

        d = look(island("The Crossroads", "Four ways meet here, and something waits where they meet. Clear it out for its treasure.", 1, 24, 0, 4,
                "minecraft:coarse_dirt", "minecraft:cobblestone", "minecraft:black_wool", ""), "", "crescent", "roadside", "ruins", "cobwebs", "lanterns");
        d.stall = false;
        for (String id : new String[]{"minecraft:husk", "minecraft:husk", "minecraft:zombie", "minecraft:skeleton"}) d.guards.add(id);
        d.guardExtraNights = 3;
        d.chestLoot.add(loot("minecraft:emerald", 30, 45, 1));
        d.chestLoot.add(loot("minecraft:diamond", 2, 3, 1));
        d.chestLoot.add(loot("minecraft:golden_apple", 1, 2, 1));
        d.chestLoot.add(loot("minecraft:arrow", 16, 24, 1));
        out.add(d);

        d = look(island("The Roadmenders' Quarry", "Where the old road's stones were cut. The picks were left where they fell.", 1, 26, 2, 5,
                "minecraft:gravel", "minecraft:stone", "minecraft:gray_wool", ""), "", "long", "roadside", "barrels", "torches", "roots");
        d.cells = 2;
        d.stall = false;
        for (String ore : new String[]{"minecraft:coal_ore", "minecraft:coal_ore", "minecraft:iron_ore", "minecraft:iron_ore",
                "minecraft:copper_ore", "minecraft:gold_ore"}) d.ores.add(ore);
        d.chestLoot.add(loot("minecraft:emerald", 14, 20, 1));
        d.chestLoot.add(loot("minecraft:iron_pickaxe", 1, 1, 1));
        d.chestLoot.add(loot("minecraft:lantern", 2, 3, 1));
        out.add(d);
        return out;
    }

    static List<NbConfig.ZoneDef> zones() {
        List<NbConfig.ZoneDef> l = new ArrayList<>();

        NbConfig.ZoneDef z = new NbConfig.ZoneDef();
        z.name = "the Old Road";
        z.biome = "nightblock:old_road";
        sources(z, "minecraft:oak_log", 20, "minecraft:stone", 18, "minecraft:cobblestone", 10, "minecraft:dirt", 8, "minecraft:grass_block", 8, "minecraft:mossy_cobblestone", 6, "minecraft:coal_ore", 8, "minecraft:iron_ore", 6, "minecraft:hay_block", 4, "minecraft:copper_ore", 4);
        z.road = "old road";
        z.paving.addAll(List.of("minecraft:stone_bricks", "minecraft:stone_bricks", "minecraft:stone_bricks", "minecraft:stone_bricks",
                "minecraft:stone_bricks", "minecraft:mossy_stone_bricks", "minecraft:mossy_stone_bricks", "minecraft:cracked_stone_bricks",
                "minecraft:cracked_stone_bricks", "minecraft:cobblestone", "minecraft:mossy_cobblestone"));
        z.verge.addAll(List.of("minecraft:grass_block", "minecraft:grass_block", "minecraft:moss_block", "minecraft:coarse_dirt",
                "minecraft:podzol", "minecraft:rooted_dirt"));
        z.rock.addAll(List.of("minecraft:stone", "minecraft:stone", "minecraft:cobblestone", "minecraft:andesite", "minecraft:tuff", "minecraft:deepslate"));
        z.clutter.addAll(OLD_ROAD_CLUTTER);
        z.landmarks.addAll(OLD_ROAD_LANDMARKS);
        NbConfig.StructureDef st = new NbConfig.StructureDef();
        st.name = "The Tollkeep";
        st.desc = "A ruined keep where the old road once paid its toll. They say the toll was never taken away.";
        st.kind = "keep";
        st.afterNight = 5;
        st.guardian = "nightblock:brute";
        st.guardianName = "The Tollkeeper";
        st.arena = "toll_bridge";
        st.guards.addAll(List.of("minecraft:husk", "minecraft:husk"));
        st.chestLoot.add(loot("minecraft:emerald", 10, 16, 1));
        st.chestLoot.add(loot("minecraft:bread", 4, 6, 1));
        st.chestLoot.add(loot("minecraft:torch", 8, 12, 1));
        st.chestLoot.add(loot("minecraft:iron_pickaxe", 1, 1, 1));
        st.vaultLoot.add(loot("minecraft:emerald", 40, 55, 1));
        st.vaultLoot.add(loot("minecraft:diamond", 3, 4, 1));
        st.vaultLoot.add(loot("minecraft:golden_apple", 2, 3, 1));
        st.vaultLoot.add(loot("minecraft:iron_chestplate", 1, 1, 1));
        st.grounds.add("The Outer Bailey");
        st.groundsLoot.add(loot("minecraft:emerald", 6, 10, 1));
        st.groundsLoot.add(loot("minecraft:arrow", 12, 16, 1));
        st.groundsLoot.add(loot("minecraft:cooked_beef", 3, 5, 1));
        z.structure = st;
        st = structure("The Wayside Chapel", "A chapel beside the old road, its bell long silent.", "chapel", 0,
                "nightblock:wailer", "The Bellringer", 130, 8, "minecraft:skeleton", "minecraft:skeleton", "minecraft:husk");
        st.arena = "belfry";
        st.chestLoot.add(loot("minecraft:emerald", 12, 18, 1));
        st.chestLoot.add(loot("minecraft:candle", 4, 6, 1));
        st.vaultLoot.add(loot("minecraft:emerald", 55, 70, 1));
        st.vaultLoot.add(loot("minecraft:diamond", 4, 5, 1));
        st.vaultLoot.add(loot("minecraft:golden_apple", 3, 4, 1));
        st.vaultLoot.add(loot("minecraft:shield", 1, 1, 1));
        st.grounds.addAll(List.of("The Wayside Graves"));
        st.groundsLoot.add(loot("minecraft:emerald", 8, 12, 1));
        st.groundsLoot.add(loot("minecraft:bone", 4, 8, 1));
        st.groundsLoot.add(loot("minecraft:candle", 2, 4, 1));
        z.second = st;
        z.destinations.add(waystation());
        z.destinations.add(droversCamp());
        z.destinations.add(crookedLantern());
        z.rooms.addAll(oldRoadRooms());
        z.rooms.addAll(roadShops());
        l.add(z);

        z = new NbConfig.ZoneDef();
        z.name = "the Cemetery";
        z.biome = "nightblock:cemetery";
        sources(z, "minecraft:deepslate", 18, "minecraft:cobbled_deepslate", 14, "minecraft:dark_oak_log", 14, "minecraft:bone_block", 10, "minecraft:podzol", 8, "minecraft:soul_soil", 6, "minecraft:bookshelf", 6, "minecraft:deepslate_coal_ore", 8, "minecraft:deepslate_iron_ore", 6, "minecraft:deepslate_gold_ore", 3);
        z.road = "cemetery path";
        z.paving.addAll(List.of("minecraft:deepslate_bricks", "minecraft:deepslate_bricks", "minecraft:deepslate_bricks", "minecraft:deepslate_tiles",
                "minecraft:deepslate_tiles", "minecraft:cracked_deepslate_bricks", "minecraft:cracked_deepslate_tiles", "minecraft:cobbled_deepslate",
                "minecraft:cobbled_deepslate", "minecraft:mossy_cobblestone"));
        z.verge.addAll(List.of("minecraft:podzol", "minecraft:podzol", "minecraft:coarse_dirt", "minecraft:coarse_dirt", "minecraft:rooted_dirt",
                "minecraft:moss_block", "minecraft:soul_soil"));
        z.rock.addAll(List.of("minecraft:deepslate", "minecraft:deepslate", "minecraft:cobbled_deepslate", "minecraft:tuff", "minecraft:blackstone"));
        z.stairs = "minecraft:deepslate_brick_stairs";
        z.post = "minecraft:cobbled_deepslate_wall";
        z.lamp = "minecraft:soul_lantern";
        z.clutter.addAll(List.of("minecraft:mossy_stone_brick_wall", "minecraft:stone_brick_wall", "minecraft:cobbled_deepslate_wall",
                "minecraft:mossy_cobblestone_wall", "minecraft:dead_bush", "minecraft:dead_bush", "minecraft:cobweb"));
        // Graveyard props (Props): as common, together, as everything above.
        z.clutter.addAll(List.of("nightblock:headstone_round", "nightblock:headstone_round", "nightblock:headstone_leaning", "nightblock:headstone_leaning",
                "nightblock:headstone_cross", "nightblock:headstone_broken", "nightblock:headstone_broken",
                "nightblock:urn", "nightblock:skull_pile", "nightblock:ribcage",
                "nightblock:grave_lantern", "nightblock:votive_candles", "nightblock:briar", "nightblock:briar",
                "nightblock:grasping_hand", "nightblock:raven_post", "nightblock:iron_railing", "nightblock:head_on_pike"));
        z.landmarks.addAll(CEMETERY_LANDMARKS);
        z.ragged = 0.42;
        z.path = "jagged";
        z.wander = 4;
        z.relief = 3;
        z.crags = 0.6;

        NbConfig.IslandDef d = look(island("Mourner's Rest", "A candle-lit stall among the headstones. Things for the living.", 1, 22, 1, 4,
                "minecraft:podzol", "minecraft:coarse_dirt", "minecraft:black_wool", "minecraft:dark_oak"), "", "rugged", "graves", "soul_lanterns", "cobwebs", "roots");
        d.keeper = "nightblock:mourner_cemetery";
        d.hours = "day";                                                       // she is not dead, and her Moon Amulets are wanted by day
        d.coreBlock = "minecraft:deepslate";
        d.shop.add(sale("Soul Lanterns", "Four blue lanterns.", "minecraft:soul_lantern", 4, 4, 1));
        d.shop.add(sale("Candles", "Eight candles for the dark corners.", "minecraft:candle", 8, 3, 1));
        d.shop.add(sale("Deepslate Bricks", "Thirty-two bricks, harder to claw through than stone.", "minecraft:deepslate_bricks", 32, 6, 1));
        d.shop.add(sale("Iron Bars", "Sixteen bars. You can shoot through them.", "minecraft:iron_bars", 16, 8, 1));
        d.shop.add(potion("Healing Potion", "Drink to heal at once.", "minecraft:potion", "minecraft:strong_healing", 12));
        d.shop.add(sale("Golden Apples", "Two, for when it goes wrong.", "minecraft:golden_apple", 2, 20, 1));
        d.shop.add(bookshelves());
        d.shop.add(sale("Totem of Undying", "Hold it in your other hand: it saves you once.", "minecraft:totem_of_undying", 1, 60, 1));
        d.chestLoot.add(loot("minecraft:emerald", 12, 18, 1));
        d.chestLoot.add(loot("minecraft:candle", 4, 6, 1));
        z.rooms.add(d);

        d = look(island("The Ossuary", "A heap of old bones that does not lie still. Clear it out for its treasure.", 1, 24, 0, 4,
                "minecraft:coarse_dirt", "minecraft:bone_block", "minecraft:white_wool", ""), "", "crescent", "graves", "bones", "cobwebs", "soul_lanterns", "dripstone");
        d.stall = false;
        d.coreBlock = "minecraft:deepslate";
        for (String id : new String[]{"minecraft:skeleton", "minecraft:skeleton", "minecraft:skeleton", "minecraft:stray"}) d.guards.add(id);
        d.guardExtraNights = 3;
        d.chestLoot.add(loot("minecraft:emerald", 35, 50, 1));
        d.chestLoot.add(loot("minecraft:diamond", 2, 3, 1));
        d.chestLoot.add(loot("minecraft:golden_apple", 2, 2, 1));
        d.chestLoot.add(loot("minecraft:bone_meal", 12, 16, 1));
        z.rooms.add(d);

        d = look(island("Gravedigger's Yard", "Turned earth, a shed's worth of barrels, and clay and bone under the grass.", 1, 26, 2, 5,
                "minecraft:rooted_dirt", "minecraft:clay", "minecraft:gray_wool", ""), "", "long", "graves", "barrels", "lanterns", "roots");
        d.cells = 2;
        d.stall = false;
        d.coreBlock = "minecraft:deepslate";
        for (String ore : new String[]{"minecraft:bone_block", "minecraft:bone_block", "minecraft:deepslate_iron_ore", "minecraft:deepslate_coal_ore",
                "minecraft:deepslate_coal_ore", "minecraft:deepslate_gold_ore"}) d.ores.add(ore);
        d.chestLoot.add(loot("minecraft:emerald", 15, 22, 1));
        d.chestLoot.add(loot("minecraft:iron_shovel", 1, 1, 1));
        d.chestLoot.add(loot("minecraft:lantern", 2, 3, 1));
        z.rooms.add(d);
        st = structure("The Hollow Chapel", "A chapel with no congregation. Its bell has not rung since the last of them was buried.", "chapel", 4,
                "nightblock:gravecaller", "The Sexton", 90, 6, "minecraft:skeleton", "minecraft:skeleton", "minecraft:stray");
        st.arena = "sunken_nave";
        st.chestLoot.add(loot("minecraft:emerald", 12, 18, 1));
        st.chestLoot.add(loot("minecraft:candle", 6, 8, 1));
        st.chestLoot.add(loot("minecraft:bread", 4, 6, 1));
        st.vaultLoot.add(loot("minecraft:emerald", 50, 65, 1));
        st.vaultLoot.add(loot("minecraft:diamond", 4, 5, 1));
        st.vaultLoot.add(loot("minecraft:golden_apple", 3, 3, 1));
        st.vaultLoot.add(loot("minecraft:totem_of_undying", 1, 1, 1));
        st.grounds.addAll(List.of("The Paupers' Field", "The Charnel Yard"));
        st.grounds.addAll(CRYPT_GROUNDS);
        st.groundsLoot.add(loot("minecraft:emerald", 10, 14, 1));
        st.groundsLoot.add(loot("minecraft:bone_block", 4, 6, 1));
        st.groundsLoot.add(loot("minecraft:golden_apple", 1, 1, 1));
        z.structure = st;
        st = structure("The Warden's Keep", "The keep of whoever once watched over the graves. Someone still does.", "keep", 0,
                "nightblock:brute", "The Grave Warden", 140, 8, "minecraft:skeleton", "minecraft:skeleton", "minecraft:stray");
        st.arena = "grave_pit";
        st.chestLoot.add(loot("minecraft:emerald", 14, 20, 1));
        st.chestLoot.add(loot("minecraft:arrow", 16, 24, 1));
        st.vaultLoot.add(loot("minecraft:emerald", 60, 80, 1));
        st.vaultLoot.add(loot("minecraft:diamond", 5, 6, 1));
        st.vaultLoot.add(loot("minecraft:golden_apple", 3, 4, 1));
        st.vaultLoot.add(loot("minecraft:diamond_helmet", 1, 1, 1));
        st.grounds.addAll(List.of("The Warden's Bailey", "The Gibbet Field"));
        st.grounds.addAll(CRYPT_GROUNDS);
        st.groundsLoot.add(loot("minecraft:emerald", 10, 14, 1));
        st.groundsLoot.add(loot("minecraft:arrow", 16, 24, 1));
        st.groundsLoot.add(loot("minecraft:iron_ingot", 4, 6, 1));
        z.second = st;
        z.rooms.addAll(cryptGrounds());
        z.rooms.addAll(cemeteryShops());
        z.destinations.add(sextonsLodge());
        z.destinations.add(chapelOfRest());
        z.destinations.add(gravediggersCottage());
        z.destinations.add(tombWalk());
        z.destinations.add(vigilChapel());
        l.add(z);

        // ------------------------------------------------------------ the Sunken Garden
        z = new NbConfig.ZoneDef();
        z.name = "the Sunken Garden";
        z.biome = "nightblock:sunken_garden";
        sources(z, "minecraft:moss_block", 18, "minecraft:clay", 14, "minecraft:mud", 10, "minecraft:jungle_log", 10, "minecraft:mossy_cobblestone", 8, "minecraft:prismarine", 5, "minecraft:melon", 5, "minecraft:pumpkin", 5, "minecraft:honeycomb_block", 3, "minecraft:lapis_ore", 4);
        z.road = "garden walk";
        z.paving.addAll(List.of("minecraft:mossy_stone_bricks", "minecraft:mossy_stone_bricks", "minecraft:mossy_stone_bricks", "minecraft:stone_bricks",
                "minecraft:mossy_cobblestone", "minecraft:mossy_cobblestone", "minecraft:mud_bricks", "minecraft:mud_bricks", "minecraft:prismarine_bricks"));
        z.verge.addAll(List.of("minecraft:moss_block", "minecraft:moss_block", "minecraft:moss_block", "minecraft:grass_block", "minecraft:grass_block",
                "minecraft:mud", "minecraft:rooted_dirt", "minecraft:clay"));
        z.rock.addAll(List.of("minecraft:stone", "minecraft:mossy_cobblestone", "minecraft:clay", "minecraft:packed_mud", "minecraft:tuff", "minecraft:prismarine"));
        z.stairs = "minecraft:mossy_stone_brick_stairs";
        z.post = "minecraft:mossy_stone_brick_wall";
        z.lamp = "minecraft:lantern";
        z.clutter.addAll(List.of("minecraft:azalea", "minecraft:flowering_azalea", "minecraft:fern", "minecraft:fern", "minecraft:blue_orchid",
                "minecraft:allium", "minecraft:moss_carpet", "minecraft:mossy_stone_brick_wall"));
        z.clutter.addAll(GARDEN_CLUTTER);
        z.landmarks.addAll(GARDEN_LANDMARKS);
        z.ragged = 0.36;
        z.path = "smooth";
        z.wander = 4;
        z.relief = 1;

        d = look(island("The Lily Stall", "A stall under a striped awning, knee-deep in flowers.", 1, 22, 1, 4,
                "minecraft:moss_block", "minecraft:mud", "minecraft:lime_wool", "minecraft:azalea_tree"), "", "rugged", "flowers", "bushes", "pond", "lanterns", "roots", "garden");
        d.keeper = "nightblock:florist_garden";
        d.shop.add(sale("Moss Blocks", "Thirty-two blocks of moss: soft, cheap, good for bridges.", "minecraft:moss_block", 32, 4, 1));
        d.shop.add(sale("Scaffolding", "Sixteen. Climb it, build out from it, knock it all down at once.", "minecraft:scaffolding", 16, 6, 1));
        d.shop.add(sale("Glow Berries", "Twelve. Food, and a light where you plant them.", "minecraft:glow_berries", 12, 4, 1));
        d.shop.add(sale("Bone Meal", "Sixteen handfuls, to make things grow.", "minecraft:bone_meal", 16, 4, 1));
        d.shop.add(sale("Saplings", "Four oak saplings for a wood of your own.", "minecraft:oak_sapling", 4, 5, 1));
        d.shop.add(sale("Water Bucket", "A pond wherever you want one.", "minecraft:water_bucket", 1, 8, 1));
        d.shop.add(potion("Regeneration Potion", "Heals you slowly for a while.", "minecraft:potion", "minecraft:regeneration", 12));
        d.shop.add(sale("Enchanted Golden Apple", "The best thing there is to eat.", "minecraft:enchanted_golden_apple", 1, 80, 1));
        d.chestLoot.add(loot("minecraft:emerald", 14, 20, 1));
        d.chestLoot.add(loot("minecraft:glow_berries", 6, 8, 1));
        z.rooms.add(d);

        d = look(island("The Mire", "A bog with something lying in it. Clear it out for its treasure.", 1, 24, 0, 4,
                "minecraft:mud", "minecraft:packed_mud", "minecraft:white_wool", ""), "", "crescent", "pond", "bushes", "bones", "roots", "garden");
        d.cells = 2;
        d.stall = false;
        for (String id : new String[]{"minecraft:drowned", "minecraft:drowned", "minecraft:drowned", "minecraft:husk"}) d.guards.add(id);
        d.guardExtraNights = 3;
        d.chestLoot.add(loot("minecraft:emerald", 40, 55, 1));
        d.chestLoot.add(loot("minecraft:diamond", 2, 3, 1));
        d.chestLoot.add(loot("minecraft:trident", 1, 1, 1));
        d.chestLoot.add(loot("minecraft:golden_carrot", 6, 8, 1));
        z.rooms.add(d);

        d = look(island("Beekeeper's Knoll", "Bees, flowers, and clay under the moss.", 1, 26, 2, 5,
                "minecraft:grass_block", "minecraft:clay", "minecraft:yellow_wool", "minecraft:azalea_tree"), "", "tiered", "flowers", "bushes", "hay", "lanterns", "roots", "garden");
        d.stall = false;
        d.animals.add("minecraft:bee");
        d.animals.add("minecraft:bee");
        for (String ore : new String[]{"minecraft:clay", "minecraft:clay", "minecraft:moss_block", "minecraft:iron_ore", "minecraft:coal_ore", "minecraft:lapis_ore"}) d.ores.add(ore);
        d.chestLoot.add(loot("minecraft:emerald", 16, 24, 1));
        d.chestLoot.add(loot("minecraft:honey_bottle", 3, 4, 1));
        d.chestLoot.add(loot("minecraft:shears", 1, 1, 1));
        z.rooms.add(d);

        st = structure("The Overgrown Glasshouse", "A glasshouse nobody has tended for a hundred years. Something in it is still growing.", "glasshouse", 4,
                "nightblock:rotgut", "The Old Gardener", 110, 7, "minecraft:drowned", "minecraft:drowned", "minecraft:husk");
        st.arena = "root_hall";
        st.chestLoot.add(loot("minecraft:emerald", 12, 18, 1));
        st.chestLoot.add(loot("minecraft:golden_carrot", 6, 8, 1));
        st.chestLoot.add(loot("minecraft:bone_meal", 10, 16, 1));
        st.vaultLoot.add(loot("minecraft:emerald", 60, 75, 1));
        st.vaultLoot.add(loot("minecraft:diamond", 5, 6, 1));
        st.vaultLoot.add(loot("minecraft:enchanted_golden_apple", 1, 1, 1));
        st.vaultLoot.add(loot("minecraft:diamond_leggings", 1, 1, 1));
        st.grounds.addAll(List.of("The Walled Garden"));
        st.groundsLoot.add(loot("minecraft:emerald", 10, 14, 1));
        st.groundsLoot.add(loot("minecraft:bone_meal", 8, 12, 1));
        st.groundsLoot.add(loot("minecraft:glow_berries", 6, 10, 1));
        z.structure = st;
        z.rooms.addAll(gardenShops());
        z.destinations.add(kitchenGarden());
        z.destinations.add(willowMere());
        z.destinations.add(drownedParterre());
        z.destinations.add(pumpHouse());
        l.add(z);

        // ------------------------------------------------------------ the Foundry
        z = new NbConfig.ZoneDef();
        z.name = "the Foundry";
        z.biome = "nightblock:foundry";
        sources(z, "minecraft:blackstone", 18, "minecraft:basalt", 12, "minecraft:coal_ore", 10, "minecraft:deepslate_iron_ore", 10, "minecraft:deepslate_copper_ore", 8, "minecraft:deepslate_redstone_ore", 5, "minecraft:deepslate_gold_ore", 4, "minecraft:obsidian", 3, "minecraft:deepslate_diamond_ore", 1);
        z.road = "foundry gantry";
        z.paving.addAll(List.of("minecraft:polished_blackstone_bricks", "minecraft:polished_blackstone_bricks", "minecraft:polished_blackstone_bricks",
                "minecraft:cracked_polished_blackstone_bricks", "minecraft:blackstone", "minecraft:blackstone", "minecraft:deepslate_tiles",
                "minecraft:smooth_basalt", "minecraft:waxed_exposed_cut_copper"));
        z.verge.addAll(List.of("minecraft:basalt", "minecraft:smooth_basalt", "minecraft:smooth_basalt", "minecraft:coarse_dirt", "minecraft:tuff",
                "minecraft:blackstone", "minecraft:blackstone", "minecraft:gilded_blackstone"));
        z.rock.addAll(List.of("minecraft:blackstone", "minecraft:blackstone", "minecraft:basalt", "minecraft:deepslate", "minecraft:tuff", "minecraft:smooth_basalt"));
        z.stairs = "minecraft:polished_blackstone_brick_stairs";
        z.post = "minecraft:polished_blackstone_brick_wall";
        z.lamp = "minecraft:lantern";
        z.clutter.addAll(List.of("minecraft:chain", "minecraft:chain", "minecraft:cauldron", "minecraft:polished_blackstone_wall",
                "minecraft:lightning_rod", "minecraft:iron_bars"));
        z.clutter.addAll(FOUNDRY_CLUTTER);
        z.landmarks.addAll(FOUNDRY_LANDMARKS);
        z.ragged = 0.16;
        z.path = "dogleg";
        z.wander = 3;

        d = look(island("The Tinker's Stall", "Iron, tools and things that keep monsters out.", 1, 22, 1, 4,
                "minecraft:smooth_basalt", "minecraft:blackstone", "minecraft:orange_wool", ""), "", "round", "barrels", "lanterns", "torches", "foundry");
        d.keeper = "nightblock:tinker_foundry";
        d.coreBlock = "minecraft:deepslate";
        d.shop.add(sale("Blackstone Bricks", "Thirty-two bricks, as hard to claw through as anything.", "minecraft:polished_blackstone_bricks", 32, 6, 1));
        d.shop.add(sale("Copper Ingots", "Eight. Some say the doors under the Crypt still answer to copper.", "minecraft:copper_ingot", 8, 8, 1));
        d.shop.add(sale("Iron Ingots", "Eight ingots.", "minecraft:iron_ingot", 8, 10, 1));
        d.shop.add(sale("Iron Door", "A door monsters cannot open, and a button for it.", "minecraft:iron_door", 1, 6, 1));
        d.shop.add(sale("Buttons", "Four stone buttons.", "minecraft:stone_button", 4, 2, 1));
        d.shop.add(sale("Shield", "Hold it up and most things bounce off.", "minecraft:shield", 1, 12, 1));
        d.shop.add(sale("Crossbow", CROSSBOW_WORDS, "minecraft:crossbow", 1, 15, 1));
        d.shop.add(sale("Arrows", "Thirty-two arrows.", "minecraft:arrow", 32, 8, 1));
        d.shop.add(sale("Diamond Pickaxe", "Mines anything, fast.", "minecraft:diamond_pickaxe", 1, 35, 1));
        d.chestLoot.add(loot("minecraft:emerald", 14, 20, 1));
        d.chestLoot.add(loot("minecraft:iron_ingot", 4, 6, 1));
        z.rooms.add(d);

        d = look(island("The Slag Heap", "A heap of clinker with something asleep in the warm. Clear it out for its treasure.", 1, 24, 0, 4,
                "minecraft:smooth_basalt", "minecraft:blackstone", "minecraft:white_wool", ""), "", "crescent", "ruins", "barrels", "torches", "dripstone", "foundry");
        d.stall = false;
        d.coreBlock = "minecraft:deepslate";
        for (String id : new String[]{"minecraft:husk", "minecraft:husk", "minecraft:husk", "minecraft:vindicator"}) d.guards.add(id);
        d.guardExtraNights = 3;
        d.chestLoot.add(loot("minecraft:emerald", 45, 60, 1));
        d.chestLoot.add(loot("minecraft:diamond", 3, 4, 1));
        d.chestLoot.add(loot("minecraft:iron_block", 2, 3, 1));
        d.chestLoot.add(loot("minecraft:golden_apple", 2, 2, 1));
        z.rooms.add(d);

        d = look(island("The Ore Tip", "Where the carts were emptied. There is still ore in it.", 1, 26, 2, 5,
                "minecraft:coarse_dirt", "minecraft:tuff", "minecraft:gray_wool", ""), "", "long", "barrels", "lanterns", "ruins", "foundry");
        d.cells = 2;
        d.stall = false;
        d.coreBlock = "minecraft:deepslate";
        for (String ore : new String[]{"minecraft:deepslate_iron_ore", "minecraft:deepslate_iron_ore", "minecraft:deepslate_coal_ore", "minecraft:deepslate_copper_ore",
                "minecraft:deepslate_gold_ore", "minecraft:deepslate_redstone_ore", "minecraft:deepslate_diamond_ore"}) d.ores.add(ore);
        d.chestLoot.add(loot("minecraft:emerald", 18, 26, 1));
        d.chestLoot.add(loot("minecraft:iron_pickaxe", 1, 1, 1));
        d.chestLoot.add(loot("minecraft:coal", 12, 16, 1));
        z.rooms.add(d);

        st = structure("The Great Furnace", "The furnace that fed the whole foundry. It is cold, but not empty.", "foundry", 4,
                "nightblock:juggernaut", "The Furnace Master", 130, 8, "minecraft:husk", "minecraft:husk", "minecraft:vindicator");
        st.arena = "crucible";
        st.chestLoot.add(loot("minecraft:emerald", 14, 20, 1));
        st.chestLoot.add(loot("minecraft:iron_ingot", 8, 12, 1));
        st.chestLoot.add(loot("minecraft:coal", 12, 16, 1));
        st.vaultLoot.add(loot("minecraft:emerald", 70, 90, 1));
        st.vaultLoot.add(loot("minecraft:diamond", 6, 8, 1));
        st.vaultLoot.add(loot("minecraft:golden_apple", 4, 4, 1));
        st.vaultLoot.add(loot("minecraft:diamond_chestplate", 1, 1, 1));
        st.grounds.addAll(List.of("The Slag Yard", "The Tip"));
        st.groundsLoot.add(loot("minecraft:emerald", 10, 14, 1));
        st.groundsLoot.add(loot("minecraft:raw_iron", 6, 10, 1));
        st.groundsLoot.add(loot("minecraft:coal", 8, 12, 1));
        z.structure = st;
        z.rooms.addAll(foundryShops());
        z.destinations.add(shiftCanteen());
        z.destinations.add(castingHall());
        z.destinations.add(goodsYard());
        z.destinations.add(tappingFloor());
        l.add(z);
        l.add(crypt());
        for (NbConfig.ZoneDef zz : l) amulets(zz.rooms);
        gunsmith(new ArrayList<>(), l);
        return l;
    }

    private static NbConfig.StructureDef structure(String name, String desc, String kind, int afterNight, String guardian, String guardianName,
                                                   double health, double healthPerNight, String... guards) {
        NbConfig.StructureDef st = new NbConfig.StructureDef();
        st.name = name;
        st.desc = desc;
        st.kind = kind;
        st.afterNight = afterNight;
        st.guardian = guardian;
        st.guardianName = guardianName;
        st.guardianHealth = health;
        st.guardianHealthPerNight = healthPerNight;
        st.guards.addAll(List.of(guards));
        return st;
    }

    /**
     * The Cemetery's own shops (0.145.0), three to a run: each the home trade gone wrong, with its own prices (what the dead
     * have no use for is cheap, what they miss is dear) and, last on the counter, one thing sold nowhere else (Wares).
     */
    static List<NbConfig.IslandDef> cemeteryShops() {
        List<NbConfig.IslandDef> l = new ArrayList<>();
        NbConfig.IslandDef d = grave(l, "The Wake Table", "baker", "Everything was baked for the mourners. None of them are left to eat it.", "minecraft:gray_wool", "round", "soul_lanterns", "graves", "barrels");
        d.shop.add(sale("Stale Bread", "Twelve loaves. It keeps.", "minecraft:bread", 12, 2, 1));
        d.shop.add(sale("Cookies", "Sixteen cookies.", "minecraft:cookie", 16, 2, 1));
        d.shop.add(sale("Cake", "It says SORRY FOR YOUR LOSS.", "minecraft:cake", 1, 3, 1));
        d.shop.add(sale("Steak", "Four, cooked. Better not ask.", "minecraft:cooked_beef", 4, 9, 1));
        d.shop.add(sale("Honey Bottles", "Two. Honey cures poison. There are no bees here.", "minecraft:honey_bottle", 2, 8, 1));
        d.shop.add(sale("Milk", "Washes off every potion effect, good and bad.", "minecraft:milk_bucket", 1, 8, 1));
        d.shop.add(sale("Funeral Loaf", "Only here. For ten minutes, being hit does not stop you healing.", "nightblock:funeral_loaf", 1, 12, 1));

        d = grave(l, "The Weeping Plot", "gardener", "A flower bed the length of a person.", "minecraft:green_wool", "rugged", "graves", "flowers", "roots");
        d.shop.add(sale("Bone Meal", "Sixteen. There is plenty.", "minecraft:bone_meal", 16, 2, 1));
        d.shop.add(sale("Beetroot Seeds", "Eight. They come up red.", "minecraft:beetroot_seeds", 8, 1, 1));
        d.shop.add(sale("Dark Oak Saplings", "Four. They only grow standing together.", "minecraft:dark_oak_sapling", 4, 3, 1));
        d.shop.add(sale("Carrots", "Four carrots to plant.", "minecraft:carrot", 4, 6, 1));
        d.shop.add(sale("Wheat Seeds", "Eight seeds.", "minecraft:wheat_seeds", 8, 5, 1));
        d.shop.add(sale("Water Bucket", "It was hard to come by.", "minecraft:water_bucket", 1, 12, 1));
        d.shop.add(sale("Corpse Meal", "Only here. One handful, and everything planted within three blocks is ripe at once.", "nightblock:corpse_meal", 2, 12, 1));

        d = grave(l, "The Tombcutter's", "mason", "Headstones cut while you wait. The name goes on last.", "minecraft:light_gray_wool", "tiered", "graves", "ruins", "soul_lanterns");
        d.shop.add(sale("Deepslate Bricks", "Forty-eight bricks, harder to claw through than stone.", "minecraft:deepslate_bricks", 48, 5, 1));
        d.shop.add(sale("Stone Bricks", "Forty-eight bricks.", "minecraft:stone_bricks", 48, 4, 1));
        d.shop.add(sale("Iron Bars", "Sixteen bars, off somebody's plot. You can shoot through them.", "minecraft:iron_bars", 16, 5, 1));
        d.shop.add(sale("Ladders", "Sixteen. Most who come here only go down.", "minecraft:ladder", 16, 7, 1));
        d.shop.add(sale("Glass", "Sixteen blocks.", "minecraft:glass", 16, 9, 1));
        d.shop.add(sale("Scaffolding", "Sixteen scaffolding.", "minecraft:scaffolding", 16, 11, 1));
        d.shop.add(sale("Burial Wall", "Only here. Use it on the ground: a wall of deepslate brick comes up across your way, five wide and three high.", "nightblock:burial_wall", 2, 12, 1));

        d = grave(l, "The Gibbet Stand", "fletcher", "They hung him up beside his own stall. He still opens on time.", "minecraft:brown_wool", "crescent", "graves", "bones", "cobwebs");
        d.shop.add(sale("Arrows", "Thirty-two, pulled out of people.", "minecraft:arrow", 32, 4, 1));
        d.shop.add(sale("Hangman's Arrows", "Four. What they hit is hoisted up by the neck and hangs there for six seconds.", "nightblock:noose_arrow", 4, 8, 1));
        d.shop.add(sale("Bow", "One owner.", "minecraft:bow", 1, 5, 1));
        d.shop.add(sale("Crossbow", "", "minecraft:crossbow", 1, 18, 1));
        d.shop.add(sale("Leads", "Two.", "minecraft:lead", 2, 8, 1));
        d.shop.add(sale("Spyglass", "He watched you come all the way here.", "minecraft:spyglass", 1, 12, 1));
        d.shop.add(sale("Gibbet Chain", "Only here. Use it at an edge: it hangs down up to 24 blocks and can be climbed.", "nightblock:gibbet_chain", 2, 10, 1));

        d = grave(l, "The Last Likeness", "painter", "She takes your face while it is still warm.", "minecraft:black_wool", "twin", "graves", "soul_lanterns", "carpets");
        d.shop.add(sale("Black Dye", "Sixteen.", "minecraft:black_dye", 16, 2, 1));
        d.shop.add(sale("White Dye", "Sixteen.", "minecraft:white_dye", 16, 2, 1));
        d.shop.add(sale("Candles", "Eight. For the sitting.", "minecraft:candle", 8, 2, 1));
        d.shop.add(sale("Red Dye", "Eight.", "minecraft:red_dye", 8, 5, 1));
        d.shop.add(sale("Yellow Dye", "Eight.", "minecraft:yellow_dye", 8, 5, 1));
        d.shop.add(sale("Paintings", "Four. They were all somebody.", "minecraft:painting", 4, 7, 1));
        d.shop.add(sale("Death Mask", "Only here. Put on a dead man's face: for twenty seconds monsters take you for one of them, until you hit or shoot. Guardians are not fooled.", "nightblock:death_mask", 1, 10, 1));

        d = grave(l, "The Coffin Forge", "smith", "Nails, hinges, handles. The hammering comes from inside.", "minecraft:blue_wool", "rugged", "graves", "soul_lanterns", "barrels");
        d.shop.add(sale("Iron Shovel", "The one thing everybody here needed.", "minecraft:iron_shovel", 1, 3, 1));
        d.shop.add(sale("Iron Axe", "", "minecraft:iron_axe", 1, 5, 1));
        d.shop.add(sale("Shield", "It was a lid. Hold right-click to block.", "minecraft:shield", 1, 5, 1));
        d.shop.add(sale("Iron Boots", "Nobody is buried in their good boots.", "minecraft:iron_boots", 1, 7, 1));
        d.shop.add(sale("Iron Helmet", "", "minecraft:iron_helmet", 1, 18, 1));
        d.shop.add(sale("Iron Chestplate", "", "minecraft:iron_chestplate", 1, 30, 1));
        d.shop.add(sale("Coffin Nails", "Only here. Mends all the armour, shields and tools you carry, as good as new. Not guns.", "nightblock:coffin_nails", 1, 14, 1));

        d = grave(l, "The Embalmer's", "brewer", "Come in and lie down.", "minecraft:purple_wool", "round", "graves", "bones", "soul_lanterns");
        d.shop.add(potion("Healing Splash", "Throw it at your feet, or at a friend.", "minecraft:splash_potion", "minecraft:strong_healing", 7));
        d.shop.add(potion("Night Vision", "For 8 minutes. You will see them all.", "minecraft:potion", "minecraft:long_night_vision", 5));
        d.shop.add(potion("Slow Falling", "For 4 minutes. It is a long way down.", "minecraft:potion", "minecraft:long_slow_falling", 6));
        d.shop.add(potion("Regeneration", "", "minecraft:potion", "minecraft:long_regeneration", 18));
        d.shop.add(potion("Swiftness", "", "minecraft:potion", "minecraft:long_swiftness", 14));
        d.shop.add(sale("Embalming Fluid", "Only here. Drink it: poison, wither, slowness and the like leave you, and stay away for three minutes.", "nightblock:embalming_fluid", 1, 12, 1));

        d = grave(l, "The Grave Robber's", "collector", "All of it was somebody's. All of it is for sale.", "minecraft:yellow_wool", "long", "graves", "bones", "barrels");
        d.shop.add(sale("Bones", "Sixteen.", "minecraft:bone", 16, 1, 1));
        d.shop.add(sale("Gold Ingots", "Eight. They were teeth.", "minecraft:gold_ingot", 8, 16, 1));
        d.shop.add(sale("Bottles o' Enchanting", "Sixteen.", "minecraft:experience_bottle", 16, 12, 1));
        d.shop.add(sale("Diamonds", "Three, still in their rings.", "minecraft:diamond", 3, 38, 1));
        d.shop.add(sale("Golden Apples", "Two.", "minecraft:golden_apple", 2, 26, 1));
        d.shop.add(sale("Totem of Undying", "Saves you once. It did not save the last one.", "minecraft:totem_of_undying", 1, 50, 1));
        d.shop.add(sale("Grave Robber's Spade", "Only here. Break graves, urns and old bones with it: there is always something under them. Sixty blocks and it is done.", "nightblock:robbers_spade", 1, 25, 1));
        return l;
    }

    /** The Sunken Garden's own shops (0.147.0), three to a run: what lived there has moved in. What grows or washes up by itself is cheap. */
    static List<NbConfig.IslandDef> gardenShops() {
        List<NbConfig.IslandDef> l = new ArrayList<>();
        NbConfig.IslandDef d;
        d = bed(l, "The Proving Mound", "baker", "The dough was left to rise. Nobody came back to stop it.", "minecraft:red_wool", "round", "bushes", "roots", "pond");
        d.shop.add(sale("Mushroom Stew", "It is on the house. The house grew it.", "minecraft:mushroom_stew", 1, 1, 1));
        d.shop.add(sale("Bread", "Eight loaves. The green is flavour.", "minecraft:bread", 8, 3, 1));
        d.shop.add(sale("Cake", "It is still rising. Put it down and share it.", "minecraft:cake", 1, 4, 1));
        d.shop.add(sale("Baked Potatoes", "Eight.", "minecraft:baked_potato", 8, 7, 1));
        d.shop.add(sale("Cooked Chicken", "Four. Something dry, for once.", "minecraft:cooked_chicken", 4, 9, 1));
        d.shop.add(sale("Golden Carrots", "Six.", "minecraft:golden_carrot", 6, 14, 1));
        d.shop.add(sale("Rising Bun", "Only here. Eat it, and for ninety seconds you jump three blocks high and come down slowly.", "nightblock:rising_bun", 2, 10, 1));

        d = bed(l, "The Hungry Bed", "gardener", "Beautifully kept. The gardener has not been seen since spring.", "minecraft:pink_wool", "rugged", "flowers", "bushes", "roots", "lanterns");
        d.shop.add(sale("Glow Berries", "Twelve. Food, and a light where you plant them.", "minecraft:glow_berries", 12, 2, 1));
        d.shop.add(sale("Jungle Saplings", "Four.", "minecraft:jungle_sapling", 4, 2, 1));
        d.shop.add(sale("Melon Seeds", "Six.", "minecraft:melon_seeds", 6, 3, 1));
        d.shop.add(sale("Cocoa Beans", "Six, for the side of a jungle log.", "minecraft:cocoa_beans", 6, 3, 1));
        d.shop.add(sale("Potatoes", "Four potatoes to plant.", "minecraft:potato", 4, 6, 1));
        d.shop.add(sale("Sweet Berries", "Six. A hedge that bites.", "minecraft:sweet_berries", 6, 5, 1));
        d.shop.add(sale("Snare Seed", "Only here. Plant it: roots come up five blocks across and hold whatever walks in for 45 seconds.", "nightblock:snare_seed", 2, 10, 1));

        d = bed(l, "The Wellhead", "mason", "The bricklayer went down to mend it. She never stopped working.", "minecraft:light_blue_wool", "tiered", "ruins", "pond", "roots");
        d.shop.add(sale("Mossy Stone Bricks", "Forty-eight bricks.", "minecraft:mossy_stone_bricks", 48, 4, 1));
        d.shop.add(sale("Mud Bricks", "Forty-eight. Still soft in the middle.", "minecraft:mud_bricks", 48, 3, 1));
        d.shop.add(sale("Prismarine Bricks", "Thirty-two. They never dry.", "minecraft:prismarine_bricks", 32, 5, 1));
        d.shop.add(sale("Sea Lanterns", "Four.", "minecraft:sea_lantern", 4, 6, 1));
        d.shop.add(sale("Glass", "Sixteen blocks.", "minecraft:glass", 16, 8, 1));
        d.shop.add(sale("Iron Bars", "Sixteen. To keep things in.", "minecraft:iron_bars", 16, 10, 1));
        d.shop.add(sale("Bottomless Bucket", "Only here. Pour out as much water as you like. It stays full.", "nightblock:bottomless_bucket", 1, 16, 1));

        d = bed(l, "The Reed Blind", "fletcher", "Hold your breath, stand very still, and she will take you for a reed.", "minecraft:lime_wool", "crescent", "bushes", "pond", "roots");
        d.shop.add(sale("Bamboo", "Sixteen canes.", "minecraft:bamboo", 16, 1, 1));
        d.shop.add(sale("Arrows", "Thirty-two, fletched with something's wings.", "minecraft:arrow", 32, 6, 1));
        d.shop.add(sale("Poison Arrows", "Eight. She makes it herself.", "minecraft:tipped_arrow", 8, 6, 1));
        d.shop.get(d.shop.size() - 1).nbt = "{Potion:\"minecraft:poison\"}";
        d.shop.add(sale("Fishing Rod", "", "minecraft:fishing_rod", 1, 3, 1));
        d.shop.add(sale("Bow", "", "minecraft:bow", 1, 10, 1));
        d.shop.add(sale("Shears", "", "minecraft:shears", 1, 7, 1));
        d.shop.add(sale("Patient Reed", "Only here. For a minute nothing sees you while you stand still. Guardians are not fooled.", "nightblock:patient_reed", 1, 12, 1));

        d = bed(l, "The Moth Room", "painter", "Please do not bring a lamp in. Please do not take it away.", "minecraft:orange_wool", "twin", "lanterns", "flowers", "carpets");
        d.shop.add(sale("Green Dye", "Sixteen.", "minecraft:green_dye", 16, 2, 1));
        d.shop.add(sale("Pink Dye", "Sixteen.", "minecraft:pink_dye", 16, 2, 1));
        d.shop.add(sale("Lanterns", "Six. It cannot leave them alone.", "minecraft:lantern", 6, 3, 1));
        d.shop.add(sale("Glowstone", "Eight blocks.", "minecraft:glowstone", 8, 6, 1));
        d.shop.add(sale("White Wool", "Sixteen, with holes.", "minecraft:white_wool", 16, 3, 1));
        d.shop.add(sale("Purple Dye", "Eight.", "minecraft:purple_dye", 8, 6, 1));
        d.shop.add(sale("Eyespot Fan", "Only here. Snap it open, and monsters in front of you run from what looks back. Sixteen times.", "nightblock:eyespot_fan", 1, 16, 1));

        d = bed(l, "The Tidewrack Forge", "smith", "Armour, hardly worn. Something is living in the good suit.", "minecraft:cyan_wool", "rugged", "pond", "ruins", "barrels");
        d.shop.add(sale("Chainmail Chestplate", "Full of holes. It came that way.", "minecraft:chainmail_chestplate", 1, 8, 1));
        d.shop.add(sale("Chainmail Leggings", "", "minecraft:chainmail_leggings", 1, 6, 1));
        d.shop.add(sale("Iron Leggings", "", "minecraft:iron_leggings", 1, 13, 1));
        d.shop.add(sale("Turtle Shell", "A helmet that lets you breathe under water a while longer.", "minecraft:turtle_helmet", 1, 12, 1));
        d.shop.add(sale("Iron Sword", "The water got at it.", "minecraft:iron_sword", 1, 6, 1));
        d.shop.add(sale("Iron Pickaxe", "", "minecraft:iron_pickaxe", 1, 12, 1));
        d.shop.add(sale("Barnacle Soles", "Only here. They grow onto your boots: for five minutes no blow can push you, not even off an edge.", "nightblock:barnacle_soles", 1, 8, 1));

        d = bed(l, "The Quiet Hive", "brewer", "The bees are very calm. So is he.", "minecraft:yellow_wool", "round", "flowers", "bushes", "hay");
        d.shop.add(sale("Honey Bottles", "Four. Honey cures poison.", "minecraft:honey_bottle", 4, 4, 1));
        d.shop.add(sale("Honey Blocks", "Four. Nothing gets off them quickly.", "minecraft:honey_block", 4, 4, 1));
        d.shop.add(potion("Regeneration", "", "minecraft:potion", "minecraft:regeneration", 8));
        d.shop.add(potion("Healing Splash", "Throw it at your feet, or at a friend.", "minecraft:splash_potion", "minecraft:strong_healing", 9));
        d.shop.add(potion("Leaping", "For 8 minutes.", "minecraft:potion", "minecraft:long_leaping", 9));
        d.shop.add(potion("Fire Resistance", "For 8 minutes.", "minecraft:potion", "minecraft:long_fire_resistance", 14));
        d.shop.add(sale("Royal Jelly", "Only here. Eat it, and you and everybody within twelve blocks are healed completely.", "nightblock:royal_jelly", 1, 14, 1));

        d = bed(l, "The Lantern Pool", "collector", "A little man at the water's edge, waving you over.", "minecraft:magenta_wool", "long", "pond", "lanterns", "roots");
        d.shop.add(sale("Prismarine Crystals", "Eight.", "minecraft:prismarine_crystals", 8, 2, 1));
        d.shop.add(sale("Name Tag", "It still has one on it.", "minecraft:name_tag", 1, 3, 1));
        d.shop.add(sale("Ender Pearls", "Four.", "minecraft:ender_pearl", 4, 9, 1));
        d.shop.add(sale("Lapis Lazuli", "Sixteen.", "minecraft:lapis_lazuli", 16, 5, 1));
        d.shop.add(sale("Diamonds", "Three.", "minecraft:diamond", 3, 28, 1));
        d.shop.add(sale("Enchanted Golden Apple", "How did that get down there?", "minecraft:enchanted_golden_apple", 1, 72, 1));
        d.shop.add(sale("Dredge Net", "Only here. Everything lying about within 48 blocks comes to you. Twenty-four hauls.", "nightblock:dredge_net", 1, 20, 1));

        return l;
    }

    private static NbConfig.IslandDef bed(List<NbConfig.IslandDef> l, String name, String trade, String desc, String awning, String shape, String... decor) {
        List<String> all = new ArrayList<>(List.of(decor));
        all.add("garden");
        NbConfig.IslandDef d = look(island(name, desc, 1, 22, 1, 4, "minecraft:moss_block", "minecraft:mud", awning, ""), "garden_shop", shape, all.toArray(new String[0]));
        d.keeper = "nightblock:" + trade + "_garden";
        d.chestLoot.add(loot("minecraft:emerald", 10, 16, 1));
        d.chestLoot.add(loot("minecraft:glow_berries", 3, 6, 1));
        l.add(d);
        return d;
    }

    /** The Foundry's own shops (0.148.0), three to a run: the works has made parts of its people. Stone, metal and heat are cheap; what has to be shipped in is dear. */
    /** The Old Road's own shops (0.151.0): three of them in a run. */
    static List<NbConfig.IslandDef> roadShops() {
        List<NbConfig.IslandDef> l = new ArrayList<>();
        NbConfig.IslandDef d;
        d = roadside(l, "The Blackbird Pie", "baker", "Pies for travellers. They are fresh. You can hear how fresh.", "minecraft:yellow_wool", "round", "barrels", "hay");
        d.shop.add(sale("Bread", "Twelve loaves, the travellers' price.", "minecraft:bread", 12, 4, 1));
        d.shop.add(sale("Cooked Chicken", "Eight. It was not only blackbirds.", "minecraft:cooked_chicken", 8, 6, 1));
        d.shop.add(sale("Apples", "Eight, windfalls.", "minecraft:apple", 8, 5, 1));
        d.shop.add(sale("Eggs", "Eight.", "minecraft:egg", 8, 2, 1));
        d.shop.add(sale("Honey", "Two bottles.", "minecraft:honey_bottle", 2, 8, 1));
        d.shop.add(sale("Shared Pie", "Only here. One pie, and everybody within 24 blocks heals faster until dawn.", "nightblock:shared_pie", 1, 10, 1));

        d = roadside(l, "The Harvest Row", "gardener", "A good year. It took somebody to make it one.", "minecraft:lime_wool", "rugged", "hay", "bushes");
        d.shop.add(sale("Hay Bales", "Eight.", "minecraft:hay_block", 8, 4, 1));
        d.shop.add(sale("Wheat Seeds", "Sixteen.", "minecraft:wheat_seeds", 16, 2, 1));
        d.shop.add(sale("Carrots", "Twelve.", "minecraft:carrot", 12, 4, 1));
        d.shop.add(sale("Oak Saplings", "Four.", "minecraft:oak_sapling", 4, 2, 1));
        d.shop.add(sale("Dirt", "Thirty-two.", "minecraft:dirt", 32, 3, 1));
        d.shop.add(sale("Bone Meal", "Sixteen.", "minecraft:bone_meal", 16, 6, 1));
        d.shop.add(sale("Seed Bed", "Only here. Lay it on flat ground: a five by five vegetable plot, watered and half grown.", "nightblock:seed_bed", 1, 12, 1));

        d = roadside(l, "The Flat Mason", "mason", "Roads mended. Roadmender included.", "minecraft:light_gray_wool", "tiered", "ruins", "barrels");
        d.shop.add(sale("Cobblestone", "Sixty-four.", "minecraft:cobblestone", 64, 3, 1));
        d.shop.add(sale("Stone Bricks", "Forty-eight.", "minecraft:stone_bricks", 48, 5, 1));
        d.shop.add(sale("Mossy Stone Bricks", "Thirty-two.", "minecraft:mossy_stone_bricks", 32, 4, 1));
        d.shop.add(sale("Gravel", "Thirty-two.", "minecraft:gravel", 32, 2, 1));
        d.shop.add(sale("Stone Brick Walls", "Sixteen.", "minecraft:stone_brick_wall", 16, 3, 1));
        d.shop.add(sale("Obsidian", "Four blocks.", "minecraft:obsidian", 4, 14, 1));
        d.shop.add(sale("Rolled-Up Road", "Only here. For a minute the road lays itself under your feet wherever you walk, up to 60 stones.", "nightblock:rolled_road", 1, 9, 1));

        d = roadside(l, "The Archery Green", "fletcher", "Straight ahead. It will tell you if you missed.", "minecraft:red_wool", "crescent", "targets", "hay");
        d.shop.add(sale("Arrows", "Thirty-two.", "minecraft:arrow", 32, 5, 1));
        d.shop.add(sale("Bow", "", "minecraft:bow", 1, 6, 1));
        d.shop.add(sale("Targets", "Two.", "minecraft:target", 2, 3, 1));
        d.shop.add(sale("Feathers", "Eight.", "minecraft:feather", 8, 2, 1));
        d.shop.add(sale("Crossbow", "", "minecraft:crossbow", 1, 12, 1));
        d.shop.add(sale("Hook Arrows", "Six. What they hit is dragged to you, over whatever lies between.", "nightblock:hook_arrow", 6, 8, 1));
        d.shop.add(sale("Goose Feather", "Only here. Carry it: fall into the void, and it sets you back where you last stood. Once.", "nightblock:goose_feather", 1, 18, 1));

        d = roadside(l, "The Wall of Faces", "painter", "Posters, signs and likenesses.", "minecraft:white_wool", "twin", "paint", "carpets");
        d.shop.add(sale("Paintings", "Six. Nobody you know.", "minecraft:painting", 6, 3, 1));
        d.shop.add(sale("Oak Signs", "Eight.", "minecraft:oak_sign", 8, 2, 1));
        d.shop.add(sale("Item Frames", "Four.", "minecraft:item_frame", 4, 3, 1));
        d.shop.add(sale("White Dye", "Sixteen.", "minecraft:white_dye", 16, 2, 1));
        d.shop.add(sale("Red Dye", "Sixteen.", "minecraft:red_dye", 16, 2, 1));
        d.shop.add(sale("Lanterns", "Six.", "minecraft:lantern", 6, 5, 1));
        d.shop.add(sale("Wanted Poster", "Only here. The next 20 monsters you kill pay an emerald more each. Go down, and it is torn up.", "nightblock:wanted_poster", 1, 12, 1));

        d = roadside(l, "The Mantrap Forge", "smith", "Traps, shoes, nails. Mind the plate.", "minecraft:brown_wool", "rugged", "barrels", "torches");
        d.shop.add(sale("Iron Ingots", "Six.", "minecraft:iron_ingot", 6, 7, 1));
        d.shop.add(sale("Iron Axe", "", "minecraft:iron_axe", 1, 6, 1));
        d.shop.add(sale("Iron Pickaxe", "", "minecraft:iron_pickaxe", 1, 6, 1));
        d.shop.add(sale("Shield", "", "minecraft:shield", 1, 10, 1));
        d.shop.add(sale("Iron Leggings", "", "minecraft:iron_leggings", 1, 15, 1));
        d.shop.add(sale("Rails", "Sixteen.", "minecraft:rail", 16, 3, 1));
        d.shop.add(sale("Hobnails", "Only here. For ten minutes your boots walk up whole blocks without a jump.", "nightblock:hobnails", 1, 7, 1));

        d = roadside(l, "The Leech Wagon", "brewer", "Cures for everything, and something that wants to be fed.", "minecraft:purple_wool", "round", "lanterns", "barrels");
        d.shop.add(potion("Healing Potion", "", "minecraft:potion", "minecraft:strong_healing", 11));
        d.shop.add(potion("Swiftness", "For 8 minutes.", "minecraft:potion", "minecraft:long_swiftness", 7));
        d.shop.add(potion("Night Vision", "For 8 minutes.", "minecraft:potion", "minecraft:long_night_vision", 4));
        d.shop.add(potion("Leaping", "For 8 minutes.", "minecraft:potion", "minecraft:long_leaping", 5));
        d.shop.add(sale("Milk", "It settles the stomach.", "minecraft:milk_bucket", 1, 5, 1));
        d.shop.add(sale("Cure-All", "Only here. It does something good for five minutes. Nobody can say what.", "nightblock:cure_all", 1, 4, 1));

        d = roadside(l, "Stand and Deliver", "collector", "Honestly come by. Most of it.", "minecraft:black_wool", "long", "ruins", "lanterns");
        d.shop.add(sale("Gold Ingots", "Six. Warm from somebody's pocket.", "minecraft:gold_ingot", 6, 12, 1));
        d.shop.add(sale("Copper Ingots", "Eight. Some say the doors under the Crypt still answer to copper.", "minecraft:copper_ingot", 8, 8, 1));
        d.shop.add(sale("Spyglass", "See them coming.", "minecraft:spyglass", 1, 3, 1));
        d.shop.add(sale("Ender Pearls", "Two. For a quick way out.", "minecraft:ender_pearl", 2, 12, 1));
        d.shop.add(sale("Saddle", "The horse is extra. There is no horse.", "minecraft:saddle", 1, 6, 1));
        d.shop.add(sale("Diamonds", "Two.", "minecraft:diamond", 2, 20, 1));
        d.shop.add(sale("Totem of Undying", "Saves you once. He should have had one.", "minecraft:totem_of_undying", 1, 60, 1));
        d.shop.add(sale("Lost Parcel", "Only here. Never delivered. In it is one of the things only a shop in another zone sells.", "nightblock:lost_parcel", 1, 13, 1));

        return l;
    }

    private static NbConfig.IslandDef roadside(List<NbConfig.IslandDef> l, String name, String trade, String desc, String awning, String shape, String... decor) {
        List<String> all = new ArrayList<>(List.of(decor));
        all.add("roadside");
        NbConfig.IslandDef d = look(island(name, desc, 1, 22, 1, 4, "minecraft:grass_block", "minecraft:dirt", awning, "minecraft:oak"), "road_shop", shape, all.toArray(new String[0]));
        d.keeper = "nightblock:" + trade + "_road";
        d.chestLoot.add(loot("minecraft:emerald", 8, 14, 1));
        d.chestLoot.add(loot("minecraft:bread", 3, 5, 1));
        l.add(d);
        return d;
    }

    static List<NbConfig.IslandDef> foundryShops() {
        List<NbConfig.IslandDef> l = new ArrayList<>();
        NbConfig.IslandDef d;
        d = works(l, "The Slag Oven", "baker", "Bread by the ton. You could build with it.", "minecraft:orange_wool", "round", "barrels", "torches");
        d.shop.add(sale("Baked Potatoes", "Sixteen, out of the ashes.", "minecraft:baked_potato", 16, 4, 1));
        d.shop.add(sale("Bread", "Sixteen bricks of it.", "minecraft:bread", 16, 4, 1));
        d.shop.add(sale("Dried Kelp", "Thirty-two. Dry as anything here.", "minecraft:dried_kelp", 32, 3, 1));
        d.shop.add(sale("Cooked Mutton", "Six.", "minecraft:cooked_mutton", 6, 7, 1));
        d.shop.add(sale("Apples", "Six. Fresh. We don't get fresh.", "minecraft:apple", 6, 10, 1));
        d.shop.add(sale("Milk", "It doesn't last in this heat.", "minecraft:milk_bucket", 1, 14, 1));
        d.shop.add(sale("Lunch Tin", "Only here. A meal once a day, a different one each day.", "nightblock:lunch_tin", 1, 24, 1));

        d = works(l, "The Rust Garden", "gardener", "Nothing grows on slag. This does.", "minecraft:brown_wool", "rugged", "ruins", "barrels");
        d.shop.add(sale("Weeping Vines", "Eight. The only thing that likes it here.", "minecraft:weeping_vines", 8, 2, 1));
        d.shop.add(sale("Nether Wart", "Six.", "minecraft:nether_wart", 6, 3, 1));
        d.shop.add(sale("Crimson Fungus", "Four, with their own dirt.", "minecraft:crimson_fungus", 4, 3, 1));
        d.shop.add(sale("Wheat Seeds", "Six. Good luck.", "minecraft:wheat_seeds", 6, 8, 1));
        d.shop.add(sale("Dirt", "Sixteen. It had to be carried here.", "minecraft:dirt", 16, 8, 1));
        d.shop.add(sale("Oak Saplings", "Two.", "minecraft:oak_sapling", 2, 8, 1));
        d.shop.add(sale("Slag Sapling", "Only here. Plant it: up comes a tree with iron, copper, coal and a little gold in its crown.", "nightblock:slag_sapling", 1, 14, 1));

        d = works(l, "The Mould Shop", "mason", "Anything can be cast. Hold still.", "minecraft:gray_wool", "tiered", "ruins", "torches", "barrels");
        d.shop.add(sale("Blackstone Bricks", "Forty-eight.", "minecraft:polished_blackstone_bricks", 48, 4, 1));
        d.shop.add(sale("Iron Bars", "Thirty-two. They come off the line.", "minecraft:iron_bars", 32, 4, 1));
        d.shop.add(sale("Bricks", "Thirty-two.", "minecraft:bricks", 32, 4, 1));
        d.shop.add(sale("Cut Copper", "Thirty-two.", "minecraft:cut_copper", 32, 5, 1));
        d.shop.add(sale("Oak Planks", "Thirty-two. Shipped in.", "minecraft:oak_planks", 32, 8, 1));
        d.shop.add(sale("Obsidian", "Four blocks.", "minecraft:obsidian", 4, 10, 1));
        d.shop.add(sale("Girder", "Only here. Use it at an edge: a steel deck runs out ahead of you, two wide and up to 16 blocks long.", "nightblock:girder", 2, 12, 1));

        d = works(l, "The Rivet Stand", "fletcher", "A thousand a day. He keeps them somewhere safe.", "minecraft:light_gray_wool", "crescent", "barrels", "lanterns");
        d.shop.add(sale("Arrows", "Forty-eight, all iron.", "minecraft:arrow", 48, 6, 1));
        d.shop.add(sale("Crossbow", "", "minecraft:crossbow", 1, 8, 1));
        d.shop.add(sale("Shears", "", "minecraft:shears", 1, 3, 1));
        d.shop.add(sale("Chains", "Eight.", "minecraft:chain", 8, 3, 1));
        d.shop.add(sale("Chain Arrows", "Four. Up to four monsters where one lands are chained to the spot for eight seconds.", "nightblock:chain_arrow", 4, 10, 1));
        d.shop.add(sale("Bow", "Wood. Fancy.", "minecraft:bow", 1, 14, 1));
        d.shop.add(sale("Homing Rivet", "Only here. Use it once to mark where you stand, and again, from anywhere, to be pulled back.", "nightblock:homing_rivet", 1, 14, 1));

        d = works(l, "The Scorched Wall", "painter", "There was a painter. There is still a painter, in a way.", "minecraft:black_wool", "twin", "torches", "ruins", "carpets");
        d.shop.add(sale("Black Dye", "Sixteen.", "minecraft:black_dye", 16, 1, 1));
        d.shop.add(sale("Orange Dye", "Sixteen.", "minecraft:orange_dye", 16, 2, 1));
        d.shop.add(sale("Gray Concrete", "Thirty-two.", "minecraft:gray_concrete", 32, 3, 1));
        d.shop.add(sale("Torches", "Thirty-two. It likes them close.", "minecraft:torch", 32, 3, 1));
        d.shop.add(sale("Blue Dye", "Eight.", "minecraft:blue_dye", 8, 6, 1));
        d.shop.add(sale("Paintings", "Four. The rest burned.", "minecraft:painting", 4, 9, 1));
        d.shop.add(sale("High-Visibility Paint", "Only here. Throw it at a monster: for ten seconds all the others go for that one.", "nightblock:hivis_paint", 1, 6, 1));

        d = works(l, "The Headstrong Smithy", "smith", "He uses his head.", "minecraft:red_wool", "rugged", "torches", "barrels");
        d.shop.add(sale("Iron Ingots", "Eight ingots.", "minecraft:iron_ingot", 8, 7, 1));
        d.shop.add(sale("Iron Pickaxe", "", "minecraft:iron_pickaxe", 1, 5, 1));
        d.shop.add(sale("Iron Sword", "", "minecraft:iron_sword", 1, 5, 1));
        d.shop.add(sale("Anvil", "Not his.", "minecraft:anvil", 1, 12, 1));
        d.shop.add(sale("Iron Chestplate", "", "minecraft:iron_chestplate", 1, 17, 1));
        d.shop.add(sale("Diamond Boots", "", "minecraft:diamond_boots", 1, 34, 1));
        d.shop.add(sale("Pocket Crucible", "Only here. Smelts all the ore and cooks all the food you carry, at once. Eight times.", "nightblock:pocket_crucible", 1, 14, 1));

        d = works(l, "The Still", "brewer", "She fell in years ago. The quality has never been better.", "minecraft:green_wool", "round", "barrels", "lanterns");
        d.shop.add(potion("Fire Resistance", "For 8 minutes.", "minecraft:potion", "minecraft:long_fire_resistance", 5));
        d.shop.add(potion("Swiftness", "For 8 minutes.", "minecraft:potion", "minecraft:long_swiftness", 8));
        d.shop.add(potion("Water Breathing", "For 8 minutes.", "minecraft:potion", "minecraft:long_water_breathing", 7));
        d.shop.add(potion("Healing Splash", "Throw it at your feet, or at a friend.", "minecraft:splash_potion", "minecraft:strong_healing", 10));
        d.shop.add(potion("Regeneration", "", "minecraft:potion", "minecraft:long_regeneration", 14));
        d.shop.add(sale("Overtime Tonic", "Only here. The good potion effects you have now last five minutes longer. Not strength or resistance.", "nightblock:overtime_tonic", 1, 10, 1));

        d = works(l, "The Pay Office", "collector", "Wages, fines and lost property.", "minecraft:yellow_wool", "long", "barrels", "lanterns", "ruins");
        d.shop.add(sale("Gold Ingots", "Eight, in a brown envelope.", "minecraft:gold_ingot", 8, 7, 1));
        d.shop.add(sale("Redstone", "Thirty-two.", "minecraft:redstone", 32, 4, 1));
        d.shop.add(sale("Clock", "You will need one.", "minecraft:clock", 1, 2, 1));
        d.shop.add(sale("Diamonds", "Three.", "minecraft:diamond", 3, 24, 1));
        d.shop.add(sale("Netherite Scrap", "One. Off somebody's record.", "minecraft:netherite_scrap", 1, 48, 1));
        d.shop.add(sale("Totem of Undying", "Saves you once. We dock you for it.", "minecraft:totem_of_undying", 1, 60, 1));
        d.shop.add(sale("Time Card", "Only here. Punch it by day, and the night comes two minutes later. Once a day.", "nightblock:time_card", 1, 16, 1));

        return l;
    }

    private static NbConfig.IslandDef works(List<NbConfig.IslandDef> l, String name, String trade, String desc, String awning, String shape, String... decor) {
        List<String> all = new ArrayList<>(List.of(decor));
        all.add("foundry");
        NbConfig.IslandDef d = look(island(name, desc, 1, 22, 1, 4, "minecraft:smooth_basalt", "minecraft:blackstone", awning, ""), "foundry_shop", shape, all.toArray(new String[0]));
        d.coreBlock = "minecraft:deepslate";
        d.keeper = "nightblock:" + trade + "_foundry";
        d.chestLoot.add(loot("minecraft:emerald", 10, 16, 1));
        d.chestLoot.add(loot("minecraft:iron_ingot", 2, 4, 1));
        l.add(d);
        return d;
    }

    private static NbConfig.IslandDef grave(List<NbConfig.IslandDef> l, String name, String trade, String desc, String awning, String shape, String... decor) {
        NbConfig.IslandDef d = look(island(name, desc, 1, 22, 1, 4, "minecraft:podzol", "minecraft:coarse_dirt", awning, ""), "cemetery_shop", shape, decor);
        d.coreBlock = "minecraft:deepslate";
        d.keeper = "nightblock:" + trade + "_cemetery";
        d.chestLoot.add(loot("minecraft:emerald", 10, 16, 1));
        d.chestLoot.add(loot("minecraft:candle", 2, 4, 1));
        l.add(d);
        return d;
    }

    static NbConfig.IslandDef look(NbConfig.IslandDef d, String pool, String shape, String... decor) {
        d.pool = pool;
        d.shape = shape;
        d.decor.addAll(List.of(decor));
        return d;
    }

    /**
     * What a run may find beside the home block on its first day, besides its first shop (0.152.0): settings
     * "openingsMin" to "openingsMax" of these, drawn afresh each run. Those with a "zone" only come when the run starts
     * there, and at most one of them has something waiting on it.
     */
    static List<NbConfig.IslandDef> openings() {
        List<NbConfig.IslandDef> l = new ArrayList<>();
        NbConfig.IslandDef d;
        d = opening(l, "The Hanging Tree", "Nobody has come to cut them down. There is something in the chest for your trouble.", 1, 3, "minecraft:coarse_dirt", "minecraft:dirt", "", "", "crescent", "piece:hanging_tree", "bones", "lanterns");
        d.chestLoot.add(loot("minecraft:emerald", 4, 7, 1));
        d.chestLoot.add(loot("minecraft:string", 4, 8, 1));
        d.chestLoot.add(loot("minecraft:leather", 2, 4, 1));
        d = opening(l, "The Drowned Shelf", "It came up out of something. It is still dripping.", -1, 3, "minecraft:clay", "minecraft:mud", "", "", "rugged", "dead:drowned", "pond", "roots");
        d.chestLoot.add(loot("minecraft:emerald", 4, 7, 1));
        d.chestLoot.add(loot("minecraft:fishing_rod", 1, 1, 1));
        d.chestLoot.add(loot("minecraft:bucket", 1, 1, 1));
        d = opening(l, "The Cinder Step", "Still warm. There is coal in it, and a little iron.", 0, 3, "minecraft:blackstone", "minecraft:basalt", "", "", "rugged", "dead:burnt", "barrels");
        d.chestLoot.add(loot("minecraft:emerald", 3, 5, 1));
        d.chestLoot.add(loot("minecraft:charcoal", 6, 10, 1));
        d.ores.addAll(List.of("minecraft:coal_ore", "minecraft:coal_ore", "minecraft:iron_ore", "minecraft:copper_ore"));
        d = opening(l, "The Paddock", "No animals, and a gate that was opened from the outside.", 0, 4, "minecraft:grass_block", "minecraft:dirt", "", "", "long", "piece:scarecrow", "hay", "flowers");
        d.chestLoot.add(loot("minecraft:emerald", 3, 5, 1));
        d.chestLoot.add(loot("minecraft:lead", 1, 2, 1));
        d.chestLoot.add(loot("minecraft:wheat", 6, 10, 1));
        d.animals.addAll(List.of("minecraft:cow", "minecraft:sheep", "minecraft:chicken"));
        d = opening(l, "The First Grave", "Somebody dug it last night, for today. Clear it out for what is in it.", 0, 3, "minecraft:podzol", "minecraft:coarse_dirt", "", "", "rugged", "piece:open_grave", "graves");
        d.chestLoot.add(loot("minecraft:emerald", 10, 14, 1));
        d.chestLoot.add(loot("minecraft:iron_sword", 1, 1, 1));
        d.chestLoot.add(loot("minecraft:iron_ingot", 3, 5, 1));
        d.guards.addAll(List.of("minecraft:husk", "minecraft:husk"));
        d = opening(l, "The Lookout", "A high place to see them coming from. The last one saw them.", 4, 2, "minecraft:stone_bricks", "minecraft:stone", "", "", "round", "piece:gibbet", "torches", "roots");
        d.chestLoot.add(loot("minecraft:emerald", 3, 5, 1));
        d.chestLoot.add(loot("minecraft:spyglass", 1, 1, 1));
        d.chestLoot.add(loot("minecraft:bow", 1, 1, 1));
        d.chestLoot.add(loot("minecraft:arrow", 12, 16, 1));
        d = opening(l, "The Toadstool", "One night's growth. Look what it grew on.", 1, 3, "minecraft:mycelium", "minecraft:dirt", "minecraft:huge_red_mushroom", "", "round", "dead:sprouted", "bones", "roots");
        d.chestLoot.add(loot("minecraft:emerald", 4, 7, 1));
        d.chestLoot.add(loot("minecraft:bone_meal", 6, 10, 1));
        d.chestLoot.add(loot("minecraft:red_mushroom", 3, 5, 1));
        d = opening(l, "The Crystal Splinter", "It hums. It stops when you do.", 2, 3, "minecraft:calcite", "minecraft:smooth_basalt", "", "", "twin", "dead:crystal", "crystals", "lanterns");
        d.chestLoot.add(loot("minecraft:emerald", 4, 7, 1));
        d.chestLoot.add(loot("minecraft:amethyst_shard", 6, 10, 1));
        d.chestLoot.add(loot("minecraft:glass", 8, 12, 1));
        d = opening(l, "The Upset Cart", "The horse got away. The driver did not.", 0, 3, "minecraft:coarse_dirt", "minecraft:dirt", "", "the Old Road", "long", "piece:broken_cart", "dead:driver", "barrels", "hay");
        d.chestLoot.add(loot("minecraft:emerald", 4, 7, 1));
        d.chestLoot.add(loot("minecraft:oak_planks", 24, 32, 1));
        d.chestLoot.add(loot("minecraft:torch", 6, 10, 1));
        d = opening(l, "The Toll Ditch", "Two of them still wait for the toll. Clear them out for what they took.", 0, 3, "minecraft:grass_block", "minecraft:dirt", "", "the Old Road", "crescent", "piece:toll_barrier", "ruins", "torches");
        d.chestLoot.add(loot("minecraft:emerald", 10, 14, 1));
        d.chestLoot.add(loot("minecraft:shield", 1, 1, 1));
        d.chestLoot.add(loot("minecraft:bread", 2, 4, 1));
        d.guards.addAll(List.of("minecraft:husk", "minecraft:husk"));
        d = opening(l, "The Open Hand", "It came up in the night. It is waiting to be given something.", 0, 3, "minecraft:podzol", "minecraft:coarse_dirt", "", "the Cemetery", "rugged", "piece:buried_giant_hand", "graves", "soul_lanterns");
        d.chestLoot.add(loot("minecraft:emerald", 4, 7, 1));
        d.chestLoot.add(loot("minecraft:iron_shovel", 1, 1, 1));
        d.chestLoot.add(loot("minecraft:candle", 3, 5, 1));
        d = opening(l, "The Bone Step", "They got up early. Clear them out for what they were buried with.", 1, 3, "minecraft:coarse_dirt", "minecraft:deepslate", "", "the Cemetery", "rugged", "piece:coffin", "graves", "bones");
        d.chestLoot.add(loot("minecraft:emerald", 10, 14, 1));
        d.chestLoot.add(loot("minecraft:bow", 1, 1, 1));
        d.chestLoot.add(loot("minecraft:arrow", 12, 16, 1));
        d.guards.addAll(List.of("minecraft:skeleton", "minecraft:skeleton"));
        d = opening(l, "The Sunk Lawn", "The garden party is over. The water is still rising.", -1, 3, "minecraft:moss_block", "minecraft:mud", "", "the Sunken Garden", "round", "dead:guests", "pond", "flowers");
        d.chestLoot.add(loot("minecraft:emerald", 4, 7, 1));
        d.chestLoot.add(loot("minecraft:shears", 1, 1, 1));
        d.chestLoot.add(loot("minecraft:lily_pad", 4, 6, 1));
        d = opening(l, "The Web Bower", "A pretty place to sit. Something does. Clear it out for what is in the webs.", 0, 3, "minecraft:moss_block", "minecraft:dirt", "", "the Sunken Garden", "crescent", "dead:webbed", "bushes", "cobwebs");
        d.chestLoot.add(loot("minecraft:emerald", 10, 14, 1));
        d.chestLoot.add(loot("minecraft:string", 8, 12, 1));
        d.chestLoot.add(loot("minecraft:leather_boots", 1, 1, 1));
        d.guards.addAll(List.of("minecraft:spider", "minecraft:spider"));
        d = opening(l, "The Slag Heap", "What the furnaces threw out. Some of it was iron.", 0, 3, "minecraft:smooth_basalt", "minecraft:blackstone", "", "the Foundry", "rugged", "dead:slag", "foundry", "dripstone");
        d.chestLoot.add(loot("minecraft:emerald", 3, 5, 1));
        d.chestLoot.add(loot("minecraft:iron_pickaxe", 1, 1, 1));
        d.ores.addAll(List.of("minecraft:iron_ore", "minecraft:iron_ore", "minecraft:copper_ore", "minecraft:coal_ore"));
        d = opening(l, "The Quenching Shed", "Two of the shift never clocked off. Clear them out for their pay.", 0, 3, "minecraft:smooth_basalt", "minecraft:blackstone", "", "the Foundry", "long", "piece:great_ladle", "barrels", "torches");
        d.chestLoot.add(loot("minecraft:emerald", 10, 14, 1));
        d.chestLoot.add(loot("minecraft:iron_helmet", 1, 1, 1));
        d.chestLoot.add(loot("minecraft:iron_ingot", 3, 5, 1));
        d.guards.addAll(List.of("minecraft:husk", "minecraft:husk"));
        return l;
    }

    private static NbConfig.IslandDef opening(List<NbConfig.IslandDef> l, String name, String desc, int height, int radius, String top, String fill, String tree, String zone, String shape, String... decor) {
        NbConfig.IslandDef d = look(island(name, desc, 0, 14, height, radius, top, fill, "minecraft:white_wool", tree), IslandPlan.OPENING, shape, decor);
        d.stall = false;
        d.zone = zone;
        d.guardExtraNights = 0;
        l.add(d);
        return d;
    }

    /**
     * Thirteen designs besides Star Isle; a run gets six of them (settings "islandPicks": four shops, two others).
     * For pool islands "afterNight" is only a hint of how early they tend to come, and the guns and machines listed
     * are dealt out afresh each run: together the shop designs must name every machine and every gun for sale.
     */
    static List<NbConfig.IslandDef> islands() {
        List<NbConfig.IslandDef> l = new ArrayList<>();
        // Star Isle comes after night 5 (0.98.0; until then the stars are spent in /nb menu): the star stands.
        NbConfig.IslandDef d = look(island("Star Isle", "Spend your stars on upgrades that last forever.", 5, 11, 0, 4,
                "minecraft:calcite", "minecraft:smooth_basalt", "minecraft:yellow_wool", ""), "", "rugged", "crystals", "lanterns");
        d.stall = false;
        for (String id : new String[]{"fortune", "vitality", "second_wind", "head_start", "provisions", "armorer", "lucky"}) {
            d.machines.add("nightblock:relic_" + id);
        }
        l.add(d);

        // ------------------------------------------------------------ shops (four a run)
        d = look(island("Orchard Isle", "Seeds, saplings and food for the farm.", 1, 14, 1, 3,
                "minecraft:grass_block", "minecraft:dirt", "minecraft:lime_wool", "minecraft:oak"), "shop", "rugged", "flowers", "bushes", "roots");
        d.shop.add(sale("Oak Saplings", "Two saplings.", "minecraft:oak_sapling", 2, 3, 1));
        d.shop.add(sale("Wheat Seeds", "Eight seeds.", "minecraft:wheat_seeds", 8, 2, 1));
        d.shop.add(sale("Bone Meal", "Eight bone meal, to grow things fast.", "minecraft:bone_meal", 8, 3, 1));
        d.shop.add(sale("Water Bucket", "For a farm (or a waterfall).", "minecraft:water_bucket", 1, 6, 1));
        d.shop.add(sale("Sugar Cane", "Four canes.", "minecraft:sugar_cane", 4, 4, 1));
        d.shop.add(sale("Carrots", "Four carrots to plant.", "minecraft:carrot", 4, 3, 1));
        d.shop.add(sale("Baked Potatoes", "Six, ready to eat.", "minecraft:baked_potato", 6, 3, 1));
        d.chestLoot.add(loot("minecraft:emerald", 6, 10, 1));
        d.chestLoot.add(loot("minecraft:apple", 3, 5, 1));
        d.chestLoot.add(loot("minecraft:pumpkin_seeds", 2, 4, 1));
        d.guns.add("m1911");
        d.guns.add("uzi");
        d.machines.add("nightblock:perk_vigor");
        d.machines.add("nightblock:perk_swift");
        l.add(d);

        d = look(island("Baker's Bluff", "Bread, cookies and cake, fresh from the oven.", 1, 14, 0, 3,
                "minecraft:grass_block", "minecraft:dirt", "minecraft:pink_wool", ""), "shop", "twin", "cake", "hay", "pumpkins", "flowers");
        d.shop.add(sale("Bread", "Six loaves.", "minecraft:bread", 6, 2, 1));
        d.shop.add(sale("Cookies", "Twelve cookies.", "minecraft:cookie", 12, 3, 1));
        d.shop.add(sale("Cake", "Put it down and share it.", "minecraft:cake", 1, 5, 1));
        d.shop.add(sale("Steak", "Four, cooked.", "minecraft:cooked_beef", 4, 5, 1));
        d.shop.add(sale("Honey Bottles", "Two. Honey cures poison.", "minecraft:honey_bottle", 2, 4, 1));
        d.shop.add(sale("Milk", "Washes off every potion effect, good and bad.", "minecraft:milk_bucket", 1, 4, 1));
        d.shop.add(sale("Sweet Berries", "Eight, to eat or to plant.", "minecraft:sweet_berries", 8, 2, 1));
        d.chestLoot.add(loot("minecraft:emerald", 6, 10, 1));
        d.chestLoot.add(loot("minecraft:cookie", 8, 12, 1));
        d.chestLoot.add(loot("minecraft:wheat", 6, 10, 1));
        d.guns.add("m1911");
        d.guns.add("mp5");
        d.machines.add("nightblock:perk_vigor");
        d.machines.add("nightblock:perk_scavenger");
        l.add(d);

        d = look(island("Mason's Rock", "Building blocks: bricks, glass, lights and ladders.", 2, 18, 3, 3,
                "minecraft:stone_bricks", "minecraft:cobblestone", "minecraft:orange_wool", ""), "shop", "tiered", "ruins", "lanterns", "dripstone");
        d.shop.add(sale("Stone Bricks", "Thirty-two bricks.", "minecraft:stone_bricks", 32, 4, 1));
        d.shop.add(sale("Glass", "Sixteen panes of glass block.", "minecraft:glass", 16, 4, 1));
        d.shop.add(sale("Lanterns", "Four lanterns.", "minecraft:lantern", 4, 4, 1));
        d.shop.add(sale("Ladders", "Sixteen ladders.", "minecraft:ladder", 16, 3, 1));
        d.shop.add(sale("Scaffolding", "Sixteen scaffolding.", "minecraft:scaffolding", 16, 5, 1));
        d.shop.add(sale("Oak Stairs", "Sixteen stairs.", "minecraft:oak_stairs", 16, 3, 1));
        d.shop.add(sale("White Wool", "Sixteen wool, to dye.", "minecraft:white_wool", 16, 4, 1));
        d.chestLoot.add(loot("minecraft:emerald", 8, 12, 1));
        d.chestLoot.add(loot("minecraft:torch", 16, 16, 1));
        d.chestLoot.add(loot("minecraft:bricks", 16, 24, 1));
        d.guns.add("m870");
        d.guns.add("sks");
        d.machines.add("nightblock:perk_ironskin");
        d.machines.add("nightblock:perk_second_wind");
        l.add(d);

        d = look(island("Fletcher's Roost", "Bows, arrows and a spyglass.", 2, 18, 2, 3,
                "minecraft:podzol", "minecraft:dirt", "minecraft:brown_wool", "minecraft:spruce"), "shop", "crescent", "targets", "hay", "bushes");
        d.shop.add(sale("Bow", "", "minecraft:bow", 1, 8, 1));
        d.shop.add(sale("Arrows", "Sixteen arrows.", "minecraft:arrow", 16, 4, 1));
        d.shop.add(sale("Crossbow", "", "minecraft:crossbow", 1, 12, 1));
        d.shop.add(sale("Spectral Arrows", "Eight. What they hit glows through walls.", "minecraft:spectral_arrow", 8, 6, 1));
        d.shop.add(sale("Spyglass", "Look at the far islands.", "minecraft:spyglass", 1, 6, 1));
        d.shop.add(sale("Fishing Rod", "", "minecraft:fishing_rod", 1, 5, 1));
        d.shop.add(sale("Leads", "Two, to walk animals home.", "minecraft:lead", 2, 4, 1));
        d.chestLoot.add(loot("minecraft:emerald", 8, 12, 1));
        d.chestLoot.add(loot("minecraft:arrow", 16, 24, 1));
        d.chestLoot.add(loot("minecraft:feather", 4, 8, 1));
        d.guns.add("uzi");
        d.guns.add("sks");
        d.machines.add("nightblock:perk_deadeye");
        d.machines.add("nightblock:perk_swift");
        d.machines.add(QUICKHANDS);
        l.add(d);

        d = look(island("Painter's Isle", "Dyes, colours and pictures for the house.", 3, 22, 1, 4,
                "minecraft:grass_block", "minecraft:dirt", "minecraft:magenta_wool", ""), "shop", "long", "carpets", "paint", "flowers", "bushes", "lanterns");
        d.shop.add(sale("Red Dye", "Eight.", "minecraft:red_dye", 8, 2, 1));
        d.shop.add(sale("Yellow Dye", "Eight.", "minecraft:yellow_dye", 8, 2, 1));
        d.shop.add(sale("Blue Dye", "Eight.", "minecraft:blue_dye", 8, 2, 1));
        d.shop.add(sale("Pink Dye", "Eight.", "minecraft:pink_dye", 8, 2, 1));
        d.shop.add(sale("White Dye", "Eight.", "minecraft:white_dye", 8, 2, 1));
        d.shop.add(sale("White Terracotta", "Sixteen blocks, ready to dye.", "minecraft:white_terracotta", 16, 3, 1));
        d.shop.add(sale("Paintings", "Four.", "minecraft:painting", 4, 3, 1));
        d.shop.add(sale("Flower Pots", "Four.", "minecraft:flower_pot", 4, 2, 1));
        d.shop.add(sale("Candles", "Four.", "minecraft:candle", 4, 3, 1));
        d.chestLoot.add(loot("minecraft:emerald", 8, 12, 1));
        d.chestLoot.add(loot("minecraft:orange_dye", 4, 8, 1));
        d.chestLoot.add(loot("minecraft:lime_dye", 4, 8, 1));
        d.chestLoot.add(loot("minecraft:painting", 2, 2, 1));
        d.guns.add("m870");
        d.guns.add("vector");
        d.machines.add("nightblock:perk_ironskin");
        d.machines.add("nightblock:upgrade_ember");
        l.add(d);

        d = look(island("Smithy Crag", "Armour and tools.", 4, 22, 0, 3,
                "minecraft:andesite", "minecraft:stone", "minecraft:gray_wool", ""), "shop", "crescent", "barrels", "lanterns", "dripstone");
        d.coreBlock = "minecraft:deepslate";
        d.shop.add(sale("Iron Helmet", "", "minecraft:iron_helmet", 1, 12, 1));
        d.shop.add(sale("Iron Chestplate", "", "minecraft:iron_chestplate", 1, 20, 1));
        d.shop.add(sale("Iron Leggings", "", "minecraft:iron_leggings", 1, 16, 1));
        d.shop.add(sale("Iron Boots", "", "minecraft:iron_boots", 1, 10, 1));
        d.shop.add(sale("Shield", "Hold right-click to block.", "minecraft:shield", 1, 8, 1));
        d.shop.add(sale("Iron Pickaxe", "", "minecraft:iron_pickaxe", 1, 10, 1));
        d.shop.add(sale("Iron Axe", "", "minecraft:iron_axe", 1, 8, 1));
        d.chestLoot.add(loot("minecraft:emerald", 10, 16, 1));
        d.chestLoot.add(loot("minecraft:iron_ingot", 6, 10, 1));
        d.guns.add("mp5");
        d.guns.add("ak47");
        d.machines.add("nightblock:amplifier");
        d.machines.add("nightblock:perk_deadeye");
        d.machines.add("nightblock:upgrade_stockpile");
        d.machines.add("nightblock:gunsmith");
        l.add(d);

        d = look(island("Brewer's Perch", "Potions: healing, strength, speed.", 5, 26, 4, 3,
                "minecraft:moss_block", "minecraft:dirt", "minecraft:purple_wool", "minecraft:azalea_tree"), "shop", "twin", "flowers", "pond", "roots");
        d.shop.add(potion("Healing Splash", "Throw it at your feet, or at a friend.", "minecraft:splash_potion", "minecraft:strong_healing", 10));
        d.shop.add(potion("Regeneration", "", "minecraft:potion", "minecraft:long_regeneration", 12));
        d.shop.add(potion("Strength", "Hit harder for 8 minutes.", "minecraft:potion", "minecraft:long_strength", 14));
        d.shop.add(potion("Swiftness", "", "minecraft:potion", "minecraft:long_swiftness", 8));
        d.shop.add(potion("Fire Resistance", "", "minecraft:potion", "minecraft:long_fire_resistance", 8));
        d.chestLoot.add(loot("minecraft:emerald", 12, 18, 1));
        d.chestLoot.add(loot("minecraft:glistering_melon_slice", 2, 4, 1));
        d.guns.add("m4a1");
        d.guns.add("vector");
        d.machines.add("nightblock:perk_scavenger");
        d.machines.add("nightblock:upgrade_ember");
        l.add(d);

        d = look(island("Gilded Isle", "Gold, diamonds and things that save your life.", 7, 30, 2, 4,
                "minecraft:gold_block", "minecraft:sandstone", "minecraft:yellow_wool", ""), "shop", "long", "lanterns", "torches");
        d.coreBlock = "minecraft:smooth_sandstone";
        d.shop.add(sale("Golden Apples", "Two.", "minecraft:golden_apple", 2, 20, 1));
        d.shop.add(sale("Enchanted Golden Apple", "", "minecraft:enchanted_golden_apple", 1, 60, 1));
        d.shop.add(sale("Totem of Undying", "Saves you once.", "minecraft:totem_of_undying", 1, 80, 1));
        d.shop.add(sale("Diamonds", "Three.", "minecraft:diamond", 3, 30, 1));
        d.shop.add(sale("Bottles o' Enchanting", "Sixteen.", "minecraft:experience_bottle", 16, 15, 1));
        d.chestLoot.add(loot("minecraft:emerald", 20, 30, 1));
        d.chestLoot.add(loot("minecraft:gold_ingot", 8, 12, 1));
        d.guns.add("awp");
        d.guns.add("p90");
        d.guns.add("m249");
        d.machines.add("nightblock:upgrade_tempest");
        d.machines.add("nightblock:wonder_engine");
        l.add(d);

        // ------------------------------------------------------------ islands that are not shops (two a run)
        d = look(island("Meadow Isle", "A wide meadow. Something has eaten everything that lived on it.", 2, 18, -1, 5,
                "minecraft:grass_block", "minecraft:dirt", "minecraft:white_wool", "minecraft:oak"), "feature", "long", "flowers", "hay", "pond", "bushes", "roots");
        d.cells = 2;
        d.stall = false;
        for (String id : new String[]{"cow", "cow", "sheep", "sheep", "chicken", "chicken", "pig"}) d.animals.add("minecraft:" + id);
        d.chestLoot.add(loot("minecraft:wheat", 12, 16, 1));
        d.chestLoot.add(loot("minecraft:lead", 2, 2, 1));
        d.chestLoot.add(loot("minecraft:shears", 1, 1, 1));
        d.chestLoot.add(loot("minecraft:bucket", 1, 1, 1));
        l.add(d);

        d = look(island("Lost Islet", "A speck of rock, high up, with a chest on it.", 3, 22, 6, 2,
                "minecraft:moss_block", "minecraft:dirt", "minecraft:white_wool", ""), "feature", "round", "lanterns", "roots");
        d.stall = false;
        d.chestLoot.add(loot("minecraft:emerald", 25, 35, 1));
        d.chestLoot.add(loot("minecraft:diamond", 2, 3, 1));
        d.chestLoot.add(loot("minecraft:golden_apple", 1, 2, 1));
        d.chestLoot.add(loot("minecraft:ender_pearl", 2, 2, 1));
        l.add(d);

        d = look(island("Miner's Tooth", "A crag full of ore. Bring a pickaxe.", 3, 22, -2, 4,
                "minecraft:stone", "minecraft:stone", "minecraft:white_wool", ""), "feature", "rugged", "torches", "barrels", "ruins", "dripstone");
        d.cells = 2;
        d.stall = false;
        d.coreBlock = "minecraft:deepslate";
        for (String id : new String[]{"coal_ore", "coal_ore", "coal_ore", "coal_ore", "iron_ore", "iron_ore", "iron_ore", "copper_ore", "copper_ore",
                "gold_ore", "lapis_ore", "redstone_ore", "emerald_ore", "diamond_ore"}) d.ores.add("minecraft:" + id);
        d.chestLoot.add(loot("minecraft:iron_pickaxe", 1, 1, 1));
        d.chestLoot.add(loot("minecraft:torch", 16, 16, 1));
        d.chestLoot.add(loot("minecraft:coal", 8, 12, 1));
        l.add(d);

        d = look(island("Crystal Garden", "Purple crystals that chime when you walk on them.", 4, 26, 3, 3,
                "minecraft:calcite", "minecraft:smooth_basalt", "minecraft:white_wool", ""), "feature", "tiered", "crystals", "crystals", "lanterns");
        d.stall = false;
        d.coreBlock = "minecraft:amethyst_block";
        d.chestLoot.add(loot("minecraft:amethyst_shard", 8, 12, 1));
        d.chestLoot.add(loot("minecraft:emerald", 10, 15, 1));
        d.chestLoot.add(loot("minecraft:spyglass", 1, 1, 1));
        l.add(d);

        d = look(island("The Hollow", "A dark rock where monsters sleep through the day. Clear it out for its treasure.", 5, 26, -3, 4,
                "minecraft:soul_soil", "minecraft:blackstone", "minecraft:white_wool", ""), "feature", "crescent", "cobwebs", "bones", "soul_lanterns", "dripstone");
        d.stall = false;
        d.coreBlock = "minecraft:basalt";
        for (String id : new String[]{"minecraft:husk", "minecraft:husk", "minecraft:husk", "nightblock:brute"}) d.guards.add(id);
        d.guardExtraNights = 3;
        d.chestLoot.add(loot("minecraft:emerald", 30, 45, 1));
        d.chestLoot.add(loot("minecraft:diamond", 2, 3, 1));
        d.chestLoot.add(loot("minecraft:golden_apple", 2, 2, 1));
        d.chestLoot.add(loot("minecraft:experience_bottle", 8, 8, 1));
        l.add(d);
        // 0.27.0: every home island has the Old Road's look - a worn stretch of the road across it, and its props beside it.
        for (NbConfig.IslandDef i : l) i.decor.add("roadside");
        amulets(l);
        l.addAll(openings());
        return l;
    }

    /** The Eclipse weapons the Eclipse Nexus makes (0.40.0), by the board of the gun brought to it. */
    static List<NbConfig.WonderDef> wonders() {
        List<NbConfig.WonderDef> l = new ArrayList<>();
        l.add(wonder("glimmer_lance", "Glimmer Lance", "Bolts of starlight pierce a row of monsters and burst where they hit.", "gold",
                "SEMI", 10, 80, List.of("pistol", "sniper"), "starburst"));
        l.add(wonder("bubble_burster", "Bubble Burster", "Sprays slow bubbles that lift monsters off their feet.", "aqua",
                "AUTO", 24, 240, List.of("smg", "shotgun"), "bubble"));
        l.add(wonder("storm_singer", "Storm Singer", "Every hit throws lightning from monster to monster.", "light_purple",
                "AUTO", 40, 320, List.of("rifle", "heavy", "launcher"), "chain"));
        l.get(0).radius = 2.5;
        l.get(0).fraction = 0.5;
        l.get(1).seconds = 1.5;
        l.get(1).radius = 0;
        l.get(2).jumps = 3;
        l.get(2).radius = 6.0;
        l.get(2).fraction = 0.6;
        NbConfig.WonderDef w = wonder("last_rites", "Last Rites", "The last round fires every shot of the magazine again, wherever you aim.", "aqua",
                "SEMI", 7, 98, List.of(), "repeat");
        w.guns.add("m1911");
        w.damage = 16;
        w.radius = 48;
        l.add(w);
        w = wonder("backblast", "Backblast", "A huge blast that throws you backward. Crouch to stay put.", "red", "SEMI", 2, 48, List.of(), "backblast");
        w.guns.add("db_short");
        w.damage = 40;
        w.radius = 7;
        w.fraction = 0.6;
        l.add(w);
        w = wonder("quartermaster", "Quartermaster", "Every kill puts rounds into your other gun.", "green", "AUTO", 30, 270, List.of(), "supply");
        w.guns.add("ak47");
        w.fraction = 0.2;
        l.add(w);
        w = wonder("double_helix", "Double Helix", "Its bullets seek out the monsters in the green window.", "green", "AUTO", 40, 320, List.of(), "seek");
        w.guns.add("mp5");
        w.radius = 32;
        l.add(w);
        w = wonder("rebound", "Rebound", "The pump calls your pellets back, through whatever is in the way. Crouch to leave them out.", "yellow",
                "SEMI", 5, 60, List.of(), "recall");
        w.guns.add("m870");
        w.damage = 5;
        w.seconds = 30;
        l.add(w);
        w = wonder("constellation", "Constellation", "Every shot leaves a star. Lines between the stars hurt what crosses them.", "blue",
                "SEMI", 15, 150, List.of(), "stars");
        w.guns.add("spr15hb");
        w.damage = 8;
        w.radius = 12;
        w.jumps = 6;
        w.seconds = 15;
        l.add(w);
        w = wonder("life_insurance", "Life Insurance", "Damage you do pays into a shield. When it breaks, it throws the monsters back.", "blue", "SEMI", 20, 160, List.of(), "insure");
        w.guns.add("glock");
        w.damage = 10;
        w.fraction = 0.08;
        w.seconds = 12;
        l.add(w);
        w = wonder("ricochet_rabbit", "Ricochet Rabbit", "Bullets hop off walls and floors, and hit harder with every hop.", "light_purple", "SEMI", 14, 126, List.of(), "ricochet");
        w.guns.add("p320");
        w.damage = 12;
        w.fraction = 0.5;
        w.jumps = 4;
        w.radius = 18;
        l.add(w);
        w = wonder("locust", "Locust", "Keep firing and locusts hatch. They circle you and go for whatever comes near.", "yellow", "AUTO", 24, 216, List.of(), "swarm");
        w.guns.add("cz75");
        w.damage = 12;
        w.jumps = 8;
        w.radius = 5.5;
        w.seconds = 20;
        l.add(w);
        w = wonder("piledriver", "Piledriver", "Drives a monster into the ones behind it, or into the wall.", "gold", "SEMI", 6, 72, List.of(), "pile");
        w.guns.add("deagle");
        w.damage = 20;
        w.fraction = 0.8;
        w.jumps = 3;
        l.add(w);
        w = wonder("roadrunner", "Roadrunner", "The faster you run, the more it fires and the harder it hits.", "aqua", "AUTO", 36, 324, List.of(), "speed");
        w.guns.add("uzi");
        w.damage = 7;
        w.fraction = 0.6;
        w.radius = 40;
        l.add(w);
        w = wonder("echo_chamber", "Echo Chamber", "Every shot is fired again from where you stood, and then once more.", "dark_purple", "SEMI", 10, 120, List.of(), "echo");
        w.guns.add("sks");
        w.damage = 16;
        w.fraction = 0.5;
        w.jumps = 2;
        w.radius = 40;
        w.seconds = 2;
        l.add(w);
        w = wonder("trinity", "Trinity", "Land all three of a burst: the first pulls monsters together, the second chains them, the third blows up.", "red", "BURST", 24, 216, List.of(), "trinity");
        w.guns.add("b93r");
        w.damage = 26;
        w.radius = 6;
        w.seconds = 2.5;
        l.add(w);
        w = wonder("timekeeper", "Timekeeper", "Time runs slowly where a bullet lands. Up to three clocks at once.", "gold", "SEMI", 8, 80, List.of(), "time");
        w.guns.add("timeless50");
        w.radius = 3.4;
        w.jumps = 3;
        w.seconds = 10;
        l.add(w);
        w = wonder("snowball", "Snowball", "Snowballs that grow as they fly. The farther, the harder.", "aqua", "AUTO", 25, 225, List.of(), "snow");
        w.guns.add("ump45");
        w.damage = 9;
        w.fraction = 0.1;
        w.jumps = 3;
        l.add(w);
        w = wonder("inhale_exhale", "Inhale/Exhale", "One barrel breathes monsters in and holds them, the other blows them away.", "white", "SEMI", 2, 48, List.of(), "breath");
        w.guns.add("db_long");
        w.damage = 24;
        w.fraction = 0.6;
        w.radius = 13;
        w.jumps = 12;
        w.seconds = 3.5;
        l.add(w);
        w = wonder("spectrum", "Spectrum", "Fire, lightning, acid, frost, force, in that order. All five on one monster burst.", "light_purple", "AUTO", 25, 225, List.of(), "spectrum");
        w.guns.add("m16a1");
        w.damage = 7;
        w.fraction = 0.5;
        w.radius = 5;
        w.seconds = 5;
        l.add(w);
        w = wonder("harvester", "The Harvester", "A kill gives the round back and makes the next shot stronger, until one does not kill.", "gold", "SEMI", 1, 40, List.of(), "reap");
        w.guns.add("springfield1873");
        w.damage = 42;
        w.fraction = 0.35;
        w.jumps = 6;
        l.add(w);
        w = wonder("switchboard", "Switchboard", "Crouch and fire to put up a call box, three at most. Your shots come out of the boxes.", "green", "AUTO", 30, 270, List.of(), "switch");
        w.guns.add("m4a1");
        w.damage = 6;
        w.radius = 28;
        w.jumps = 3;
        w.seconds = 60;
        l.add(w);
        w = wonder("overclock", "Overclock", "Keep firing: it runs hotter and hotter until it is one stream that goes through everything.", "aqua", "AUTO", 50, 400, List.of(), "overclock");
        w.guns.add("vector");
        w.damage = 6;
        w.radius = 40;
        w.jumps = 4;
        l.add(w);
        w = wonder("centipede", "Centipede", "The bullets hang together in one long body that goes wherever you aim.", "red", "AUTO", 50, 400, List.of(), "crawl");
        w.guns.add("p90");
        w.damage = 11;
        w.radius = 30;
        w.jumps = 24;
        w.seconds = 1.5;
        l.add(w);
        w = wonder("rainmaker", "Rainmaker", "Aim at a place: a cloud gathers over it and rains bombs.", "blue", "SEMI", 8, 80, List.of(), "rain");
        w.guns.add("aa12");
        w.damage = 13;
        w.radius = 3.2;
        w.jumps = 10;
        l.add(w);
        w = wonder("midas_touch", "Midas Touch", "What it kills turns to gold. Shoot or knife the statue and it bursts into shards.", "gold", "SEMI", 9, 90, List.of(), "midas");
        w.guns.add("deagle_golden");
        w.damage = 34;
        w.radius = 4.5;
        w.fraction = 0.5;
        w.seconds = 25;
        l.add(w);
        w = wonder("metronome", "Metronome", "Fire on the beat, and reload on it too: every time makes the next shot stronger.", "yellow", "SEMI", 24, 216, List.of(), "beat");
        w.guns.add("aug");
        w.damage = 14;
        w.radius = 3.5;
        w.fraction = 0.25;
        w.jumps = 8;
        l.add(w);
        w = wonder("turncoat", "Turncoat", "Wear a monster down and it changes sides: it fights for you, then falls.", "blue", "AUTO", 30, 270, List.of(), "turn");
        w.guns.add("g36k");
        w.damage = 16;
        w.radius = 18;
        w.fraction = 0.6;
        w.jumps = 4;
        w.seconds = 12;
        l.add(w);
        w = wonder("hot_potato", "Hot Potato", "A hit leaves a hot potato. It jumps to whoever they bump into, hotter each time, and bursts.", "gold", "AUTO", 30, 270, List.of(), "potato");
        w.guns.add("scar_l");
        w.damage = 36;
        w.radius = 3.2;
        w.fraction = 0.3;
        w.jumps = 4;
        w.seconds = 3;
        l.add(w);
        w = wonder("jackpot", "Jackpot", "Every burst that hits adds more shots to the next, up to the jackpot. A burst that misses starts again.", "red", "BURST", 30, 270, List.of(), "jackpot");
        w.guns.add("m16a4");
        w.damage = 6;
        w.radius = 48;
        w.fraction = 1.2;
        l.add(w);
        w = wonder("wormhole", "Wormhole", "Every few shots a hole opens beside a monster, behind a wall or not, and your shots come out of it.", "light_purple", "AUTO", 30, 270, List.of(), "gate");
        w.guns.add("qbz95");
        w.damage = 12;
        w.radius = 34;
        w.jumps = 2;
        l.add(w);
        w = wonder("reapers_garden", "Reaper's Garden", "Where your bullets land, hungry plants grow. What dies beside them makes them bigger.", "dark_green", "AUTO", 30, 270, List.of(), "garden");
        w.guns.add("type81");
        w.damage = 15;
        w.radius = 2.6;
        w.jumps = 6;
        w.seconds = 14;
        l.add(w);
        w = wonder("phantom", "Phantom", "Its shots go through walls, and hit harder for it. You see the monsters behind them.", "white", "AUTO", 30, 270, List.of(), "phantom");
        w.guns.add("hk416");
        w.damage = 11;
        w.radius = 48;
        w.fraction = 0.5;
        w.jumps = 2;
        l.add(w);
        w = wonder("glassmaker", "Glassmaker", "Hits turn a monster to glass until its core shows. Anyone who hits the core, with anything, shatters it.", "aqua", "SEMI", 20, 180, List.of(), "glass");
        w.guns.add("g3");
        w.damage = 55;
        w.radius = 3.5;
        w.fraction = 0.45;
        w.jumps = 4;
        w.seconds = 9;
        l.add(w);
        w = wonder("debt_collector", "Debt Collector", "Its shots are only written down. Reload to collect it all at once, with interest.", "dark_green", "SEMI", 10, 100, List.of(), "debt");
        w.guns.add("mk14");
        w.damage = 19;
        w.radius = 6;
        w.fraction = 0.08;
        w.jumps = 3;
        l.add(w);
        w = wonder("marionette", "Marionette", "A shot hangs a monster on strings: it cannot leave the spot. Hit one puppet and the others feel it too.", "gold", "SEMI", 5, 50, List.of(), "strings");
        w.guns.add("m700");
        w.damage = 30;
        w.radius = 24;
        w.fraction = 0.5;
        w.jumps = 4;
        w.seconds = 12;
        l.add(w);
        w = wonder("sentry_box", "Sentry Box", "Reload early: the rounds that were left go to a toy guard, who shoots them for you.", "red", "AUTO", 40, 320, List.of(), "sentry");
        w.guns.add("rpk");
        w.damage = 10;
        w.radius = 18;
        w.jumps = 2;
        w.seconds = 25;
        l.add(w);
        w = wonder("block_party", "Block Party", "Fires toy blocks that stand as a dancing wall, then burst one after another.", "light_purple", "SEMI", 1, 16, List.of(), "blocks");
        w.guns.add("m320");
        w.damage = 30;
        w.radius = 2.6;
        w.jumps = 5;
        w.seconds = 5;
        l.add(w);
        w = wonder("stasis", "Stasis", "Aim through the sights: a hit holds everything near it still, each until it is hurt.", "dark_aqua", "SEMI", 5, 50, List.of(), "stasis");
        w.guns.add("awp");
        w.radius = 5.5;
        w.jumps = 12;
        w.seconds = 5;
        l.add(w);
        w = wonder("bullet_garden", "Bullet Garden", "Bullets that miss grow into flowers. Reload, and every flower shoots at a monster it can see.", "green", "AUTO", 75, 450, List.of(), "bullets");
        w.guns.add("m249");
        w.damage = 8;
        w.radius = 16;
        w.jumps = 80;
        w.seconds = 45;
        l.add(w);
        w = wonder("kaleidoscope", "Kaleidoscope", "Keep firing: more and more coloured streams turn around the first one.", "light_purple", "AUTO", 0, 800, List.of(), "kaleidoscope");
        w.guns.add("minigun");
        w.damage = 4;
        w.radius = 32;
        w.jumps = 3;
        l.add(w);
        w = wonder("horde_roller", "Horde Roller", "A ball of bubble gum rolls off, picks up monsters, swells, and pops.", "light_purple", "SEMI", 1, 12, List.of(), "gumball");
        w.guns.add("rpg7");
        w.damage = 60;
        w.radius = 3;
        w.jumps = 12;
        w.seconds = 5;
        l.add(w);
        w = wonder("black_hole", "Black Hole", "Slow dark balls that drag the crowd into the line they fly.", "gold", "SEMI", 20, 180, List.of(), "blackhole");
        w.guns.add("scar_h");
        w.damage = 16;
        w.radius = 4.5;
        w.fraction = 0.75;
        w.seconds = 2.8;
        l.add(w);
        w = wonder("faultline", "Faultline", "Where it hits, the ground splits open and the crack runs on.", "red", "SEMI", 10, 60, List.of(), "faultline");
        w.guns.add("m107");
        w.damage = 46;
        w.radius = 15;
        w.fraction = 0.1;
        w.seconds = 3;
        l.add(w);
        w = wonder("exit_wound", "Exit Wound", "Crouch and fire to mark a way out. Your next standing shot takes you there as the bolt closes.", "green", "SEMI", 5, 40, List.of(), "exitwound");
        w.guns.add("m95");
        w.damage = 60;
        w.radius = 64;
        w.fraction = 0.4;
        w.seconds = 40;
        l.add(w);
        return l;
    }

    private static NbConfig.WonderDef wonder(String id, String name, String desc, String color, String mode, int mag, int reserve,
                                             List<String> boards, String effect) {
        NbConfig.WonderDef w = new NbConfig.WonderDef();
        w.id = id;
        w.name = name;
        w.desc = desc;
        w.color = color;
        w.gun = "nightblock:" + id;
        w.fireMode = mode;
        w.mag = mag;
        w.reserve = reserve;
        w.boards = new ArrayList<>(boards);
        w.effect = effect;
        return w;
    }

    /** Bump when phases() or shop() change, so older config files are brought up to date (see NbConfig.load). */
    static final int CONFIG_VERSION = 78;

    /** Star prices of the starting guns before 0.110.0, when bigger guns could be bought to start with. */
    static final java.util.Map<String, Integer> OLD_START_GUNS = java.util.Map.of(
            "deagle", 15, "mp5", 25, "m870", 25, "ak47", 60, "aa12", 80, "m249", 120, "minigun", 200);

    /** Bump when mobs() gains entries, so older mobs.json files get them added. */
    static final int MOBS_VERSION = 14;   // 0.177.0: the Stevedore

    /**
     * Speeds that changed with the movement rules (0.35.0, docs/movement.md): name, the old speedMult, the new one. An
     * older mobs.json gets the new value only where it still has the old one, so nobody's own tuning is undone.
     */
    static final Object[][] SPEED_RETUNES = {
            {"Leaper", 1.15, 1.0},       // a common monster from night 2: its leap is what closes the distance, not its legs
            {"Runner", 1.1, 1.0},        // was faster than a sprinting player; now just under
            {"Sproutling", 1.05, 0.9},   // a common monster from night 2: no faster than a walk
    };

    static List<MobEntry> mobs() {
        List<MobEntry> l = new ArrayList<>();
        l.add(fades(mob("minecraft:zombie", "", 60, 1, 1.0, 1.0, 1.0, 1, false, false), 6, 16, 0.08));
        MobEntry leaper = mob("nightblock:leaper", "Leaper", 10, 2, 1.0, 1.0, 1.0, 1, false, false);
        leaper.ability = "pounce";
        l.add(fades(leaper, 9, 19, 0.3));
        l.add(fades(mob("minecraft:husk", "Rotter", 15, 3, 1.3, 1.0, 1.0, 1, false, false), 8, 18, 0.2));
        l.add(fades(mob("minecraft:skeleton", "Marksman", 8, 4, 1.0, 0.8, 1.0, 2, true, false), 9, 17, 0.3));
        MobEntry runner = mob("minecraft:zombie", "Runner", 8, 4, 0.6, 0.8, 1.0, 2, true, false);
        runner.baby = true;
        l.add(fades(runner, 8, 16, 0.3));
        l.add(fades(mob("minecraft:creeper", "Bloater", 5, 5, 1.0, 1.0, 1.0, 2, true, false), 9, 17, 0.4));
        MobEntry brute = mob("nightblock:brute", "Brute", 6, 6, 2.5, 1.6, 0.85, 4, true, false);
        brute.ability = "armored";
        l.add(brute);
        l.add(mob("minecraft:vindicator", "Butcher", 5, 7, 1.0, 1.0, 1.0, 3, true, false));
        l.add(mob("minecraft:witch", "Hexer", 3, 8, 1.0, 1.0, 1.0, 3, true, false));
        l.add(mob("minecraft:wither_skeleton", "Reaper", 4, 10, 1.5, 1.0, 1.0, 4, true, false));
        MobEntry bomber = mob("nightblock:bomber", "Bomber", 6, 3, 0.7, 1.0, 1.3, 2, true, false);
        bomber.ability = "bomber";
        l.add(bomber);
        MobEntry rotgut = mob("nightblock:rotgut", "Rotgut", 5, 4, 1.3, 1.0, 0.9, 2, true, false);
        rotgut.ability = "bile";
        l.add(fades(rotgut, 12, 22, 0.5));
        MobEntry wailer = mob("nightblock:wailer", "Wailer", 4, 5, 1.2, 0.8, 0.9, 3, true, false);
        wailer.ability = "wailer";
        l.add(wailer);
        MobEntry caller = mob("nightblock:gravecaller", "Gravecaller", 3, 7, 1.5, 0.8, 0.8, 5, true, false);
        caller.ability = "caller";
        caller.nbt = "{HandItems:[{id:\"minecraft:bone\",Count:1b},{}]}";
        l.add(caller);
        // A ghost that lays boards over the void for the rest of the horde (0.47.0).
        MobEntry wright = mob("nightblock:coffinwright", "Coffinwright", 4, 6, 1.0, 1.0, 1.0, 3, true, false);
        wright.ability = "bridge";
        l.add(wright);
        // 0.137.0: a cluster of flying eyeballs that beats down Sentry Guns.
        MobEntry bats = mob("nightblock:eye_bat", "Eyeball Bats", 5, 6, 1.0, 1.0, 1.0, 2, true, false);
        bats.ability = "swarm";
        l.add(bats);
        // 0.118.0: more that shoots, and something new to meet well into the run.
        l.add(fades(mob("nightblock:rattler", "Rattler", 14, 3, 0.7, 1.0, 1.0, 1, false, false), 9, 19, 0.35));
        MobEntry spitter = mob("nightblock:spitter", "Spitter", 7, 5, 1.1, 0.8, 0.85, 3, true, false);
        spitter.ability = "spit";
        l.add(spitter);
        l.add(fades(mob("nightblock:hollow", "Hollow", 26, 7, 1.7, 1.1, 1.0, 1, false, false), 16, 26, 0.3));
        l.add(mob("nightblock:gravebow", "Gravebow", 6, 8, 1.4, 1.0, 1.0, 3, true, false));
        MobEntry brood = mob("nightblock:broodmother", "Broodmother", 4, 9, 3.0, 1.2, 0.85, 5, true, false);
        brood.ability = "brood";
        l.add(brood);
        MobEntry jaw = mob("nightblock:lanternjaw", "Lanternjaw", 5, 12, 1.8, 1.0, 0.85, 5, true, false);
        jaw.ability = "beam";
        l.add(jaw);
        l.add(mob("nightblock:grave_knight", "Grave Knight", 24, 13, 2.6, 1.4, 0.95, 2, false, false));
        MobEntry hound = mob("nightblock:night_hound", "Night Hound", 10, 1, 1.5, 0.75, 1.25, 1, false, false);
        hound.pack = true;
        l.add(hound);
        MobEntry jugg = mob("nightblock:juggernaut", "Juggernaut", 10, 5, 1.0, 1.0, 1.0, 25, false, true);
        jugg.ability = "armored,slam";
        l.add(jugg);
        MobEntry king = mob("nightblock:reaper_king", "Reaper King", 6, 10, 1.0, 1.0, 1.0, 40, false, true);
        king.ability = "caller";
        king.nbt = "{HandItems:[{id:\"minecraft:netherite_hoe\",Count:1b},{}]}";
        l.add(king);
        l.add(mob("nightblock:lamplighter", "Lamplighter", 14, 10, 1.0, 1.0, 1.0, 40, false, true));     // 0.161.0
        l.add(mob("nightblock:choir", "The Choir", 14, 12, 1.0, 1.0, 1.0, 45, false, true));     // 0.169.0
        l.add(mob("nightblock:midwife", "Midwife", 14, 8, 1.0, 1.0, 1.0, 40, false, true));             // 0.170.0
        l.add(mob(Stevedore.ID, Stevedore.NAME, 14, 8, 1.0, 1.0, 1.0, 45, false, true));             // 0.177.0
        l.add(mob(Crucified.ID, Crucified.NAME, 0, 1, 1.0, 1.0, 1.0, 8, true, false));     // 0.174.0; never drawn (weight 0): it comes off a cross

        // Monsters of the zones behind the gates: they only come for players who are there.
        l.add(zoned(mob("minecraft:skeleton", "Bonewalker", 14, 1, 1.0, 1.0, 1.0, 1, false, false), "the Cemetery",
                "{HandItems:[{id:\"minecraft:stone_sword\",Count:1b},{}]}"));
        l.add(zoned(mob("nightblock:risen", "Risen", 12, 1, 1.0, 1.0, 1.0, 1, false, false), "the Cemetery", ""));
        l.add(zoned(mob("minecraft:stray", "Shroud", 5, 3, 1.0, 0.8, 1.0, 2, true, false), "the Cemetery", ""));
        l.add(zoned(mob("minecraft:drowned", "Bog Walker", 14, 1, 1.2, 1.0, 1.0, 1, false, false), "the Sunken Garden", "{HandItems:[{},{}]}"));
        l.add(zoned(mob("minecraft:zombie", "Mossback", 6, 3, 1.8, 1.0, 0.85, 3, true, false), "the Sunken Garden",
                "{ArmorItems:[{},{},{id:\"minecraft:leather_chestplate\",Count:1b,tag:{display:{color:5013401}}},{id:\"minecraft:moss_block\",Count:1b}]}"));
        MobEntry sprout = zoned(mob("minecraft:zombie", "Sproutling", 8, 2, 0.5, 0.7, 0.9, 1, false, false), "the Sunken Garden",
                "{ArmorItems:[{},{},{},{id:\"minecraft:flowering_azalea\",Count:1b}]}");
        sprout.baby = true;
        l.add(sprout);
        l.add(zoned(mob("minecraft:husk", "Stoker", 14, 1, 1.4, 1.0, 1.0, 1, false, false), "the Foundry",
                "{HandItems:[{id:\"minecraft:iron_shovel\",Count:1b},{}],ArmorItems:[{},{},{id:\"minecraft:chainmail_chestplate\",Count:1b},{}]}"));
        l.add(zoned(mob("minecraft:zombie", "Ironclad", 6, 3, 1.6, 1.1, 0.85, 4, true, false), "the Foundry",
                "{ArmorItems:[{id:\"minecraft:iron_boots\",Count:1b},{id:\"minecraft:iron_leggings\",Count:1b},{id:\"minecraft:iron_chestplate\",Count:1b},{id:\"minecraft:iron_helmet\",Count:1b}]}"));
        l.add(zoned(mob("minecraft:pillager", "Riveter", 5, 4, 1.0, 0.8, 1.0, 3, true, false), "the Foundry", ""));
        return l;
    }

    private static MobEntry fades(MobEntry m, int from, int to, double floor) {
        m.fadeFrom = from;
        m.fadeTo = to;
        m.fadeFloor = floor;
        return m;
    }

    private static MobEntry zoned(MobEntry m, String zone, String nbt) {
        m.zone = zone;
        m.nbt = nbt;
        return m;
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
        p.chestLoot.add(weapon("m1911", 1));
        p.milestoneLoot.add(loot("nightblock:arsenal_bench", 1, 1, 1));
        p.milestoneLoot.add(loot("minecraft:stone_pickaxe", 1, 1, 1));
        p.milestoneLoot.add(loot("minecraft:water_bucket", 1, 1, 1));
        p.milestoneLoot.add(loot("minecraft:oak_sapling", 2, 2, 1));
        p.milestoneLoot.add(loot("minecraft:bone_meal", 8, 8, 1));
        p.milestoneLoot.add(loot("minecraft:bread", 6, 6, 1));
        p.milestoneLoot.add(loot("minecraft:torch", 8, 8, 1));
        l.add(p);

        p = phase("Quarry", 70, 0.05, 0.03);
        blocks(p, "minecraft:stone", 34, "minecraft:cobblestone", 10, "minecraft:coal_ore", 14, "minecraft:iron_ore", 12,
                "minecraft:copper_ore", 6, "minecraft:andesite", 6, "minecraft:oak_log", 10, "minecraft:dirt", 10, "minecraft:grass_block", 4,
                "minecraft:spruce_log", 6, "minecraft:hay_block", 2);
        animals(p, "minecraft:cow", 8, "minecraft:sheep", 8, "minecraft:chicken", 8);
        p.chestLoot.add(loot("minecraft:iron_ingot", 2, 5, 10));
        p.chestLoot.add(loot("minecraft:coal", 4, 8, 8));
        p.chestLoot.add(loot("minecraft:cooked_beef", 2, 4, 8));
        p.chestLoot.add(loot("minecraft:emerald", 2, 5, 8));
        p.chestLoot.add(loot("minecraft:torch", 8, 16, 6));
        p.chestLoot.add(loot("minecraft:chainmail_chestplate", 1, 1, 2));
        p.chestLoot.add(loot("minecraft:shield", 1, 1, 3));
        p.chestLoot.add(weapon("uzi", 1));
        p.chestLoot.add(weapon("sks", 1));
        p.milestoneLoot.add(loot("minecraft:lava_bucket", 1, 1, 1));
        p.milestoneLoot.add(loot("minecraft:iron_pickaxe", 1, 1, 1));
        p.milestoneLoot.add(loot("minecraft:torch", 16, 16, 1));
        l.add(p);

        p = phase("Depths", 200, 0.05, 0.0);
        p.afterNight = 1;
        blocks(p, "minecraft:deepslate", 30, "minecraft:stone", 14, "minecraft:deepslate_iron_ore", 14,
                "minecraft:deepslate_gold_ore", 8, "minecraft:deepslate_redstone_ore", 6, "minecraft:deepslate_lapis_ore", 5,
                "minecraft:deepslate_coal_ore", 10, "minecraft:deepslate_diamond_ore", 2, "minecraft:tuff", 6,
                "minecraft:dark_oak_log", 8, "minecraft:obsidian", 2, "minecraft:dirt", 8, "minecraft:oak_log", 6);
        p.chestLoot.add(loot("minecraft:iron_ingot", 4, 8, 10));
        p.chestLoot.add(loot("minecraft:gold_ingot", 2, 5, 8));
        p.chestLoot.add(loot("minecraft:emerald", 3, 8, 8));
        p.chestLoot.add(loot("minecraft:golden_carrot", 2, 5, 6));
        p.chestLoot.add(loot("minecraft:iron_chestplate", 1, 1, 3));
        p.chestLoot.add(loot("minecraft:diamond", 1, 2, 3));
        p.chestLoot.add(weapon("mp5", 2));
        p.chestLoot.add(weapon("m870", 1));
        p.milestoneLoot.add(loot("minecraft:iron_ingot", 8, 8, 1));
        p.milestoneLoot.add(loot("minecraft:cooked_beef", 8, 8, 1));
        l.add(p);

        p = phase("Armory", 380, 0.06, 0.0);
        p.afterNight = 3;
        blocks(p, "minecraft:deepslate", 20, "minecraft:deepslate_iron_ore", 16, "minecraft:deepslate_gold_ore", 10,
                "minecraft:deepslate_diamond_ore", 5, "minecraft:deepslate_emerald_ore", 6, "minecraft:iron_block", 2,
                "minecraft:obsidian", 4, "minecraft:bookshelf", 4, "minecraft:dark_oak_log", 10, "minecraft:stone", 10,
                "minecraft:dirt", 6, "minecraft:oak_log", 6);
        p.chestLoot.add(loot("minecraft:diamond", 1, 3, 6));
        p.chestLoot.add(loot("minecraft:emerald", 2, 5, 10));
        p.chestLoot.add(loot("minecraft:golden_apple", 1, 2, 5));
        p.chestLoot.add(loot("minecraft:iron_ingot", 6, 12, 8));
        p.chestLoot.add(loot("minecraft:diamond_chestplate", 1, 1, 1));
        p.chestLoot.add(weapon("ak47", 2));
        p.chestLoot.add(weapon("m4a1", 2));
        p.chestLoot.add(weapon("vector", 2));
        p.milestoneLoot.add(loot("nightblock:relic_shrine", 1, 1, 1));
        p.milestoneLoot.add(loot("minecraft:emerald", 10, 10, 1));
        p.milestoneLoot.add(loot("minecraft:golden_apple", 2, 2, 1));
        l.add(p);

        p = phase("Inferno", 600, 0.06, 0.0);
        p.afterNight = 6;
        blocks(p, "minecraft:netherrack", 30, "minecraft:nether_quartz_ore", 12, "minecraft:nether_gold_ore", 10,
                "minecraft:soul_soil", 8, "minecraft:glowstone", 6, "minecraft:magma_block", 5, "minecraft:blackstone", 12,
                "minecraft:basalt", 8, "minecraft:crimson_stem", 6, "minecraft:ancient_debris", 1,
                "minecraft:dirt", 6, "minecraft:oak_log", 6);
        p.chestLoot.add(loot("minecraft:emerald", 3, 6, 10));
        p.chestLoot.add(loot("minecraft:diamond", 2, 4, 6));
        p.chestLoot.add(loot("minecraft:golden_apple", 1, 3, 6));
        p.chestLoot.add(loot("minecraft:blaze_rod", 1, 3, 4));
        p.chestLoot.add(loot("minecraft:nether_wart", 2, 4, 4));
        p.chestLoot.add(weapon("p90", 2));
        p.chestLoot.add(weapon("aa12", 1));
        p.chestLoot.add(weapon("awp", 1));
        p.milestoneLoot.add(loot("minecraft:emerald", 15, 15, 1));
        p.milestoneLoot.add(loot("minecraft:diamond", 4, 4, 1));
        l.add(p);

        p = phase("Endless Night", 880, 0.07, 0.0);
        p.afterNight = 9;
        blocks(p, "minecraft:end_stone", 20, "minecraft:obsidian", 10, "minecraft:deepslate_diamond_ore", 8,
                "minecraft:deepslate_emerald_ore", 8, "minecraft:netherrack", 10, "minecraft:deepslate", 14,
                "minecraft:deepslate_iron_ore", 10, "minecraft:deepslate_gold_ore", 8, "minecraft:ancient_debris", 2,
                "minecraft:dark_oak_log", 8, "minecraft:glowstone", 4, "minecraft:dirt", 6, "minecraft:oak_log", 6);
        p.chestLoot.add(loot("minecraft:emerald", 4, 8, 10));
        p.chestLoot.add(loot("minecraft:diamond", 2, 5, 6));
        p.chestLoot.add(loot("minecraft:enchanted_golden_apple", 1, 1, 1));
        p.chestLoot.add(loot("minecraft:golden_apple", 2, 4, 6));
        p.chestLoot.add(weapon("m249", 2));
        p.chestLoot.add(weapon("minigun", 1));
        p.chestLoot.add(weapon("rpg7", 1));
        p.milestoneLoot.add(loot("minecraft:emerald", 20, 20, 1));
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

    /** 0.137.0: what the home block gives in a run with source tiers: earth, wood and a little cobblestone. */
    static List<NbConfig.Weighted> homeBlocks() {
        return weights("minecraft:dirt", 24, "minecraft:grass_block", 22, "minecraft:oak_log", 22, "minecraft:birch_log", 8, "minecraft:clay", 6,
                "minecraft:coarse_dirt", 5, "minecraft:rooted_dirt", 4, "minecraft:mud", 4, "minecraft:moss_block", 3, "minecraft:cobblestone", 5,
                "minecraft:pumpkin", 2, "minecraft:melon", 2);
    }

    /** 0.137.0: what source blocks give, by how far from the home block they lie. */
    static List<NbConfig.SourceTier> sourceTiers() {
        List<NbConfig.SourceTier> l = new ArrayList<>();
        l.add(tier("Stone and coal", 0, 1, "minecraft:stone", 40, "minecraft:cobblestone", 12, "minecraft:coal_ore", 20, "minecraft:copper_ore", 14, "minecraft:iron_ore", 5));
        l.add(tier("Iron", 60, 2, "minecraft:iron_ore", 34, "minecraft:redstone_ore", 13, "minecraft:lapis_ore", 11, "minecraft:coal_ore", 10, "minecraft:stone", 18, "minecraft:gold_ore", 4));
        l.add(tier("Gold", 100, 3, "minecraft:gold_ore", 34, "minecraft:emerald_ore", 9, "minecraft:iron_ore", 24, "minecraft:nether_quartz_ore", 10, "minecraft:glowstone", 5,
                "minecraft:redstone_ore", 8, "minecraft:diamond_ore", 5));
        l.add(tier("Diamond", 150, 5, "minecraft:diamond_ore", 32, "minecraft:emerald_ore", 14, "minecraft:gold_ore", 18, "minecraft:iron_ore", 14, "minecraft:obsidian", 10,
                "minecraft:glowstone", 5, "minecraft:ancient_debris", 5));
        return l;
    }

    private static NbConfig.SourceTier tier(String name, int from, int chestPhase, Object... idWeight) {
        NbConfig.SourceTier t = new NbConfig.SourceTier();
        t.name = name;
        t.from = from;
        t.chestPhase = chestPhase;
        t.blocks = weights(idWeight);
        return t;
    }

    private static List<NbConfig.Weighted> weights(Object... idWeight) {
        List<NbConfig.Weighted> l = new ArrayList<>();
        for (int i = 0; i + 1 < idWeight.length; i += 2) l.add(w((String) idWeight[i], (Integer) idWeight[i + 1]));
        return l;
    }

    /** 0.137.0: how the Coil's appetite grows: from which night, how many nights apart at least, how likely at a dawn. */
    static List<NbConfig.DevourStep> devourSteps() {
        List<NbConfig.DevourStep> l = new ArrayList<>();
        l.add(new NbConfig.DevourStep(12, 2, 0.65));
        l.add(new NbConfig.DevourStep(18, 1, 0.8));
        return l;
    }

    /** A zone's source blocks: id, weight, id, weight... */
    private static void sources(NbConfig.ZoneDef z, Object... idWeight) {
        for (int i = 0; i + 1 < idWeight.length; i += 2) z.sourceBlocks.add(w((String) idWeight[i], (Integer) idWeight[i + 1]));
    }

    private static void animals(Phase p, Object... idWeight) {
        for (int i = 0; i + 1 < idWeight.length; i += 2) p.mobs.add(w((String) idWeight[i], (Integer) idWeight[i + 1]));
    }

    static Weighted w(String id, int weight) {
        Weighted x = new Weighted();
        x.id = id;
        x.weight = weight;
        return x;
    }

    /** What may lie under a graveyard prop. */
    static List<Loot> propLoot() {
        List<Loot> l = new ArrayList<>();
        l.add(loot("minecraft:emerald", 1, 2, 30));
        l.add(loot("minecraft:bone", 1, 3, 18));
        l.add(loot("minecraft:rotten_flesh", 1, 2, 8));
        l.add(loot("minecraft:arrow", 2, 5, 10));
        l.add(loot("minecraft:iron_nugget", 2, 6, 10));
        l.add(loot("minecraft:gold_nugget", 1, 4, 8));
        l.add(loot("minecraft:candle", 1, 2, 5));
        l.add(loot("minecraft:string", 1, 2, 5));
        l.add(loot("minecraft:bread", 1, 1, 6));
        l.add(loot("minecraft:golden_apple", 1, 1, 1));
        l.add(loot("minecraft:diamond", 1, 1, 1));
        return l;
    }

    static Loot loot(String item, int min, int max, int weight) {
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

    /** 0.178.0: goods that did nothing but make monsters glow do something of their own; three fletchers sell an arrow of theirs. */
    /**
     * 0.189.0: bought metal is bought bullets, so it is never cheaper than a wall refill (a full reserve for at least 16
     * emeralds). Copper ingots at the Tinker's Stall and Stand and Deliver (never in the Crypt); dearer gold at Stand and
     * Deliver and the Grave Robber's. Only what still has its old default is changed.
     */
    static boolean dearMetal(NbConfig.IslandDef d) {
        if (d == null || d.shop == null || d.name == null) return false;
        boolean changed = false, copper = false;
        for (NbConfig.ShopEntry e : d.shop) {
            if (e == null || e.item == null) continue;
            if (e.item.equals("minecraft:copper_ingot")) copper = true;
            if (e.item.equals("minecraft:gold_ingot")) {
                if (d.name.equals("Stand and Deliver") && e.count == 6 && e.cost == 8) { e.cost = 12; changed = true; }
                if (d.name.equals("The Grave Robber's") && e.count == 8 && e.cost == 6) { e.cost = 16; changed = true; }
            }
        }
        if (!copper && (d.name.equals("The Tinker's Stall") || d.name.equals("Stand and Deliver"))) {
            d.shop.add(sale("Copper Ingots", "Eight. Some say the doors under the Crypt still answer to copper.", "minecraft:copper_ingot", 8, 8, 1));
            changed = true;
        }
        return changed;
    }

    static boolean unglow(NbConfig.IslandDef d) {
        if (d == null || d.shop == null) return false;
        boolean changed = false;
        for (int i = 0; i < d.shop.size(); i++) {
            NbConfig.ShopEntry e = d.shop.get(i);
            if (e == null || e.item == null) continue;
            String say = switch (e.item) {
                case "nightblock:death_mask" -> "Only here. Put on a dead man's face: for twenty seconds monsters take you for one of them, until you hit or shoot. Guardians are not fooled.";
                case "nightblock:hivis_paint" -> "Only here. Throw it at a monster: for ten seconds all the others go for that one.";
                case "nightblock:saints_eye" -> "Only here. Hang it on a wall: whatever it stares at can only crawl. It weeps while it looks.";
                default -> null;
            };
            if (say != null) {
                e.desc = say;
                if (e.item.equals("nightblock:saints_eye") && e.cost == 10) e.cost = 18;
                changed = true;
            }
            NbConfig.ShopEntry now = !e.item.equals("minecraft:spectral_arrow") || d.name == null ? null : switch (d.name) {
                case "The Gibbet Stand" -> sale("Hangman's Arrows", "Four. What they hit is hoisted up by the neck and hangs there for six seconds.", "nightblock:noose_arrow", 4, 8, 1);
                case "The Archery Green" -> sale("Hook Arrows", "Six. What they hit is dragged to you, over whatever lies between.", "nightblock:hook_arrow", 6, 8, 1);
                case "The Rivet Stand" -> sale("Chain Arrows", "Four. Up to four monsters where one lands are chained to the spot for eight seconds.", "nightblock:chain_arrow", 4, 10, 1);
                default -> null;
            };
            if (now != null) {
                d.shop.set(i, now);
                changed = true;
            }
        }
        return changed;
    }

    /** 0.159.0: what shops and islands said about hunger and animals, and what they say now. */
    static final java.util.Map<String, String> REWORDED = java.util.Map.of(
            "Six. Good food, and good for seeing in the dark.",
            "Six, out of the shed's best bed.",
            "Eight. Good for the eyes at night.",
            "Eight of them.",
            "Only here. Eat it, and you will not be hungry again for ten minutes.",
            "Only here. For ten minutes, being hit does not stop you healing.",
            "Only here. One pie, and everybody within 24 blocks has eaten their fill.",
            "Only here. One pie, and everybody within 24 blocks heals faster until dawn.",
            "Only here. A full meal once a day, for as long as you have it.",
            "Only here. A meal once a day, a different one each day.",
            "Three animals, and a gate that was opened from the outside.",
            "No animals, and a gate that was opened from the outside.",
            "A wide meadow. Whatever walks off it turns up at home.",
            "A wide meadow. Something has eaten everything that lived on it.",
            "Only here. One pie, and everybody within 24 blocks has had pie.",
            "Only here. One pie, and everybody within 24 blocks heals faster until dawn.",
            "Bread, pies and cake, fresh from the oven.",
            "Bread, cookies and cake, fresh from the oven.");
}
