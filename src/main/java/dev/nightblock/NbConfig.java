package dev.nightblock;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Everything tunable lives in plain JSON under config/nightblock/.
 * Files are written with defaults the first time the server starts; edit them and run /nb reload.
 */
public final class NbConfig {
    private NbConfig() {}

    static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public static Settings settings = new Settings();
    public static List<Phase> phases = new ArrayList<>();
    public static List<MobEntry> mobs = new ArrayList<>();
    public static List<WeaponDef> weapons = new ArrayList<>();
    public static List<ShopEntry> shop = new ArrayList<>();
    public static List<IslandDef> islands = new ArrayList<>();
    public static List<ZoneDef> zones = new ArrayList<>();
    /** zones.json as written; zones is this with the run's starting zone moved to the front (startAt). */
    private static List<ZoneDef> zonesInFile = new ArrayList<>();
    /** The run's starting zone ("" for the first in zones.json), as GameState keeps it. */
    private static String startZone = "";

    /**
     * Makes the named zone the home zone (0.132.0): everything that treats the first zone as home - "" on the map, the
     * home islands, the first structure, the biome - then means it, and the zone that was first lies behind a gate
     * like the others. "" or an unknown name: zones.json's own order.
     */
    public static void startAt(String name) {
        startZone = name == null ? "" : name;
        List<ZoneDef> out = new ArrayList<>(zonesInFile);
        for (int i = 0; i < out.size(); i++) {
            if (!startZone.isEmpty() && out.get(i).name.equalsIgnoreCase(startZone)) {
                out.add(0, out.remove(i));
                break;
            }
        }
        zones = out;
        ZoneBiomes.clear();
    }

    /** The zone a new run should start in, by settings "startZone": "random", a zone's name, or "" for zones.json's first. */
    static String pickStart(java.util.Random rng) {
        String want = settings.startZone == null ? "" : settings.startZone.trim();
        if (want.equalsIgnoreCase("random")) {
            List<ZoneDef> ok = new ArrayList<>();
            for (ZoneDef z : zonesInFile) if (z != null && z.name != null && !z.name.isEmpty() && !z.underground) ok.add(z);
            return ok.isEmpty() ? "" : ok.get(rng.nextInt(ok.size())).name;
        }
        for (ZoneDef z : zonesInFile) if (z != null && z.name != null && z.name.equalsIgnoreCase(want) && !z.underground) return z.name;
        return "";
    }

    /** The zone first in zones.json (the Old Road), whichever zone is home this run. */
    static ZoneDef firstInFile() {
        return zonesInFile.isEmpty() ? null : zonesInFile.get(0);
    }

    /**
     * A zone of the map (zones.json). The first entry is the zone around the home block; each of the others lies behind
     * locked gates until a key opens one of them. A zone has its own look for roads, its own islands, and a structure.
     */
    public static class ZoneDef {
        /** As it stands on its gates and in chat: "the Cemetery". */
        public String name = "";
        /**
         * Its colours on the map (0.126.0), as "#RRGGBB": the land's fill and the band round its edge. Two tones, so
         * that many zones can each have a pair of their own. Blank = the built-in pair for the four first zones, or a
         * pair picked from the zone's name.
         */
        public String mapFill = "";
        public String mapBorder = "";
        /** What its pieces of road are called in chat: "old road", "cemetery path". */
        public String road = "old road";
        /** Block ids, picked at random (list one twice to make it twice as common): the road's surface, the rough edge beside it, and the rock underneath. */
        public List<String> paving = new ArrayList<>();
        public List<String> verge = new ArrayList<>();
        public List<String> rock = new ArrayList<>();
        /** The stairs block of its stairways, the posts at road ends (a wall block) and the lamp on them. */
        public String stairs = "minecraft:stone_brick_stairs";
        public String post = "minecraft:mossy_cobblestone_wall";
        public String lamp = "minecraft:lantern";
        /** Things standing on the rough edge here and there (wall blocks make gravestones), and how ragged the edge is (0 to 1). */
        public List<String> clutter = new ArrayList<>();
        /**
         * The zone's big props (0.71.0): a mausoleum, a dead tree, a well, a wagon... by id, as often as listed. Now and
         * then one stands off its roads (landmarkChance: the chance for each piece of road, 0 to 1), and its wild grounds
         * and islands get one or two. Things bigger than a block never come from clutter.
         */
        public List<String> landmarks = new ArrayList<>();
        public double landmarkChance = 0.3;
        public double ragged = 0.22;
        /**
         * How its roads run from the middle of a piece to its ends: "smooth" (curves), "jagged" (sharp jogs, a ragged
         * width, slivers of ground sticking out), "dogleg" (straight, with right-angle jogs) or "straight". And how
         * far they stray to the side, in blocks (0 to 5).
         */
        public String path = "smooth";
        public int wander = 2;
        /** How far its roads rise and dip, in blocks (0 to 4); and how much jagged rock and how many mounds stand beside them (0 to 1). */
        public int relief = 0;
        public double crags = 0;
        /**
         * The biome its pieces of the map are painted with (0.41.0): it colours the grass, leaves, water and sky there,
         * tints the haze, brings the zone's own drifting motes, and tells the Nightblock PSX shader which zone's look to
         * fade to. Empty: the default for a zone of that name (nightblock:old_road, cemetery, sunken_garden, foundry);
         * "none": leave it alone (the void's).
         */
        public String biome = "";
        /**
         * What lies on its ground (0.44.0): "mist" (pale wisps about knee high), "sand" (low drifting sand, for a
         * desert zone) or "none". It lies on the zone's own biome (above), so a zone with biome "none" has none.
         */
        public String groundEffect = "mist";
        /**
         * 0.173.0: not islands under the sky but one sealed dungeon under it (Dungeon): its gate opens on stairs down, its
         * islands are chambers off its passages. Such a zone is never the one a run starts in.
         */
        public boolean underground;
        /** How much of it: 1 normal, 0.5 a little, 2 thick. */
        public double groundDensity = 1.0;
        /** Its colour, "#rrggbb"; empty: a pale shade of the zone's haze. */
        public String groundColor = "";
        /**
         * Its islands, same fields as islands.json: one every other night once the zone is open. Those without a pool all
         * come, in this order; of those with one, so many a run as settings "islandPicks" says for it (0.145.0). The zone around the home block uses islands.json instead.
         */
        public List<IslandDef> rooms = new ArrayList<>();
        /** Its structure, or null for none. */
        public StructureDef structure;
        /**
         * What the zone's source blocks (in its structure's yard, at its entrance) grow back as, by weight (0.37.0):
         * the Cemetery deepslate and bone, the Foundry blackstone and ore... Empty: the home block's first phase.
         */
        public List<Weighted> sourceBlocks = new ArrayList<>();
        /**
         * A second structure, or null for none: it may drift in on a quiet night once the zone is finished (all its
         * islands here, its first structure cleared). Its "afterNight" is not used.
         */
        public StructureDef second;
        /** 0.69.0: the zone's destinations - places drawn as maps in Tiled (see DestinationDef). */
        public List<DestinationDef> destinations = new ArrayList<>();
    }

    /** A zone's structure: a building with a hidden vault. Whoever clears the vault's guardian wins a key for the team. */
    public static class StructureDef {
        public String name = "";
        public String desc = "";
        /**
         * The building. All have the same vault underneath; they differ in how the way down is found:
         * "keep" (curtain wall and tower: dig through the cracked brick in the tower floor),
         * "chapel" (ring the bell in the belfry and a slab in the chapel floor opens),
         * "glasshouse" (the way down is an open hole under the big azalea),
         * "foundry" (throw three levers - in the yard, in the hall, on the roof - and an iron plate drops out of the floor).
         * Its walls are built of the zone's paving.
         */
        public String kind = "keep";
        /** Arrives once this many nights have been survived (in zones behind a gate: counted from the night the gate opened). */
        public int afterNight = 5;
        /** The vault's guardian: any entity id; its name, and its health (plus so much for every night survived). */
        public String guardian = "nightblock:brute";
        public String guardianName = "The Tollkeeper";
        public double guardianHealth = 60;
        public double guardianHealthPerNight = 6;
        /** Monsters that turn up in the yard when the guardian wakes; one more of the first kind every so many nights (0: never), four more at most. */
        public List<String> guards = new ArrayList<>();
        public int guardExtraNights = 3;
        /** The chest on the tower's ground floor, and the chest in the vault. */
        public List<Loot> chestLoot = new ArrayList<>();
        public List<Loot> vaultLoot = new ArrayList<>();
        /**
         * 0.140.0: where its guardian is fought. "" is the old way: the vault under the building. Otherwise a stair winds
         * down from the vault to a mist that takes you to the guardians' realm (Arena), to "toll_bridge" (the Toll Bridge,
         * the Tollkeeper's) or "sunken_nave" (0.141.0: the Sunken Nave, the Sexton's) or "root_hall" (0.141.0: the Root
         * Hall, the Old Gardener's) or "crucible" (0.141.0: the Crucible, the Furnace Master's) or "belfry" (the Bellringer's) or "grave_pit" (the Grave Warden's). Any arena fits under any kind of
         * structure. When there is no room for its stair (water or lava), the vault is used after all.
         * arenaHealth (plus so much for every night survived) is the guardian's health there, for one player.
         */
        public String arena = "";
        public double arenaHealth = 1000;
        public double arenaHealthPerNight = 60;
        /** Clearing it gives the team a key - while a locked zone is left for it; after that, settings "keyStars" stars each instead. */
        public boolean key = true;
        /** Stars for every player when it is cleared. */
        public int stars = 3;
        /** It has a source block in its yard: a block that grows back like the home block, but only ever as the first phase's blocks. */
        public boolean sourceBlock = true;
        /**
         * Its grounds: up to two further cells beside it, joined on by a neck of land, so that the place takes two or
         * three cells in a row or round a corner. One name per cell. The first goes with the building (a graveyard
         * with a crypt for a chapel, a bailey for a keep, a walled garden for a glasshouse, a slag yard for a
         * foundry); a second is wild ground with ruins. Each has a chest with "groundsLoot". Empty for none.
         */
        public List<String> grounds = new ArrayList<>();
        public List<Loot> groundsLoot = new ArrayList<>();
    }

    /** The zone of that name; the first zone for "" or an unknown name. Null only when zones.json is empty. */
    public static ZoneDef zone(String name) {
        if (name != null && !name.isEmpty()) for (ZoneDef z : zones) if (z != null && name.equalsIgnoreCase(z.name)) return z;
        return zones.isEmpty() ? null : zones.get(0);
    }

    /** A sky island (islands.json): drifts in after a night, with a market stall and a one-time chest. */
    public static class IslandDef {
        public String name = "";
        /** Said in chat when it arrives. */
        public String desc = "";
        /** Arrives once this many nights have been survived (one island per night at most, in list order). */
        public int afterNight = 1;
        /** Blocks from the home block to the island's centre. */
        public int distance = 16;
        /** Height of its top above the home block. */
        public int height = 1;
        public int radius = 3;
        public String topBlock = "minecraft:grass_block";
        public String fillBlock = "minecraft:dirt";
        public String coreBlock = "minecraft:stone";
        public String awningBlock = "minecraft:red_wool";
        /**
         * How its shopkeeper looks: a villager profession such as minecraft:fletcher or minecraft:cleric. Empty: a guess
         * from the island's name.
         */
        public String keeper = "";
        /** 0.148.0: when its shop is open: "day", "night" or "always"; empty leaves it to the keeper (the Cemetery's keep the night). */
        public String hours = "";
        /** Build a market stall (false for islands that only hold machines). */
        public boolean stall = true;
        /** A configured feature id grown on the island, e.g. minecraft:oak. Empty for none. */
        public String tree = "";
        /** The stall's goods, bought with emeralds. Same fields as shop.json. */
        public List<ShopEntry> shop = new ArrayList<>();
        /** Guns sold off the wall here, one board each: weapon ids from weapons.json (price: its buyCost). */
        public List<String> guns = new ArrayList<>();
        /** Machines built on the island, as block ids, e.g. nightblock:perk_vigor or nightblock:amplifier. */
        public List<String> machines = new ArrayList<>();
        /** A chest waiting on the island for whoever gets there (on a nest: it appears when the nest is cleared). */
        public List<Loot> chestLoot = new ArrayList<>();
        /**
         * Empty: the island always comes, after "afterNight", with exactly what is listed here. Otherwise the name of a
         * pool: each run draws some designs from every pool (settings.json "islandPicks"), they arrive on the nights in
         * "islandNights" (their "afterNight" only says which tend to come early), and with "shuffleIslands" their guns
         * and machines are dealt out afresh: how many "guns" and "machines" an entry lists is how many it gets.
         */
        public String pool = "";
        /** Pool "opening" only: the zone a run has to start in for this one to come. Empty: any. */
        public String zone = "";
        /** The outline: round, rugged, long, crescent, twin, tiered, or random. The core "radius" is always solid ground. */
        public String shape = "rugged";
        /** How many cells of the map it takes (1 to 3): each further one is an outlying lobe of the same ground, joined on by an isthmus. */
        public int cells = 1;
        /**
         * Decoration, by keyword: flowers, bushes, pond, lanterns, soul_lanterns, ruins, crystals, hay, pumpkins, barrels,
         * cake, cobwebs, graves, bones, torches, targets, carpets, paint (on top); roots, dripstone (hanging underneath);
         * piece:name (0.152.0: one of the mod's props in the middle, such as piece:gibbet); dead:how (people who were here before:
         * drowned, burnt, sprouted, crystal, guests, driver, webbed or slag);
         * roadside (a worn stretch of the home zone's road across the island, with the Old Road's props beside it).
         */
        public List<String> decor = new ArrayList<>();
        /** Block ids scattered through the island's rock, e.g. minecraft:iron_ore. List one twice to make it twice as common. */
        public List<String> ores = new ArrayList<>();
        /** Entity ids that live on the island from the start, e.g. minecraft:cow. */
        public List<String> animals = new ArrayList<>();
        /**
         * Makes the island a nest: these monsters appear when someone first sets foot on it, and the chest appears when
         * they are all gone. One more of the first kind for every "guardExtraNights" nights survived (0: never more).
         */
        public List<String> guards = new ArrayList<>();
        public int guardExtraNights = 3;
        /**
         * A build saved in the island workshop (/nb island edit, /nb island save): the name of a file in
         * config/nightblock/islands/, without ".nbt". The island then arrives exactly as built, and its shape, blocks,
         * tree and decor above are not used. Empty: grown from the recipe above.
         */
        public String template = "";
        /** Where the island's middle block (the one under its stall) is inside that file. Written by the workshop. */
        public int[] templateAnchor;
    }

    /**
     * 0.189.0: a crossbow's bolt goes through monsters, so the stalls' old "hits hard" line says so. Not tied to a config
     * version: it only ever changes that one old line, so it can run on every load.
     */
    private static void crossbowWords() {
        final String was = "Slow to load, hits hard.", now = Defaults.CROSSBOW_WORDS;
        boolean changed = false;
        for (IslandDef d : islands) changed |= reworded(d, was, now);
        if (changed) write("islands.json", new TypeToken<List<IslandDef>>() {}.getType(), islands);
        changed = false;
        for (ZoneDef u : zonesInFile) {
            if (u == null) continue;
            if (u.rooms != null) for (IslandDef d : u.rooms) changed |= reworded(d, was, now);
            if (u.destinations != null) for (DestinationDef d : u.destinations) if (d != null) changed |= reworded(d.stall, was, now);
        }
        if (changed) {
            write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zonesInFile);
            startAt(startZone);
        }
    }

    private static boolean reworded(IslandDef d, String was, String now) {
        boolean changed = false;
        if (d != null && d.shop != null) for (ShopEntry e : d.shop) if (e != null && was.equals(e.desc)) {
            e.desc = now;
            changed = true;
        }
        return changed;
    }

    /** What an island from an older file still says about hunger and animals, in today's words (0.159.0). */
    private static boolean reword(IslandDef d) {
        if (d == null) return false;
        boolean changed = false;
        if (d.desc != null && Defaults.REWORDED.containsKey(d.desc)) {
            d.desc = Defaults.REWORDED.get(d.desc);
            changed = true;
        }
        if (d.shop != null) for (ShopEntry e : d.shop) if (e != null && e.desc != null && Defaults.REWORDED.containsKey(e.desc)) {
            e.desc = Defaults.REWORDED.get(e.desc);
            changed = true;
        }
        // 0.160.0: pumpkin pie and cake did much the same. A shop that sold pie sells cake, unless it has one (or a Shared Pie) already.
        if (d.shop != null) for (int i = d.shop.size() - 1; i >= 0; i--) {
            ShopEntry e = d.shop.get(i);
            if (e == null || !"minecraft:pumpkin_pie".equals(e.item)) continue;
            changed = true;
            if (d.shop.stream().anyMatch(x -> x != null && ("minecraft:cake".equals(x.item) || "nightblock:shared_pie".equals(x.item)))) {
                d.shop.remove(i);
                continue;
            }
            e.name = "Cake";
            e.desc = "Put it down and share it.";
            e.item = "minecraft:cake";
            if ("minecraft:pumpkin_pie".equals(e.icon)) e.icon = "minecraft:cake";
            e.count = 1;
            e.cost = 5;
        }
        return changed;
    }

    /** Gives a shop from an older file the keeper its place has now. One somebody chose themself (nightblock:...) stays. */
    private static boolean ownKeeper(IslandDef now, IslandDef file) {
        if (now.keeper == null || !now.keeper.startsWith("nightblock:") || file.keeper != null && file.keeper.startsWith("nightblock:")) return false;
        file.keeper = now.keeper;
        if (file.hours == null || file.hours.isEmpty()) file.hours = now.hours;
        return true;
    }

    static IslandDef copy(IslandDef d) {
        return GSON.fromJson(GSON.toJson(d), IslandDef.class);
    }
    /** Entity ids from other mods that the roster has already been offered (so removed ones stay removed). */
    public static java.util.Set<String> imported = new java.util.LinkedHashSet<>();

    /** One thing for sale on the bench's Defences page: an item, or (with "summon") a helper that appears next to you. */
    /** A Gunsmith price: attachments whose id contains match cost this, from that night on. */
    public static class AttachmentPrice {
        public String match = "";
        public int cost = 10;
        public int night = 1;

        public AttachmentPrice() {}

        AttachmentPrice(String match, int cost, int night) {
            this.match = match;
            this.cost = cost;
            this.night = night;
        }
    }

    /** One kind of Sentry Gun (0.139.0). The multipliers scale the shared sentry* settings. */
    public static class SentryKind {
        public String id = "";
        public String name = "";
        /** Damage a shot, times sentryDamage (and times sentryDamagePerLevel for Heavy Rounds). */
        public double damageMult = 1.0;
        /** Ticks between shots, times sentryIntervalTicks (after Quick Feed). Keep damageMult / intervalMult the same across kinds for even damage a second. */
        public double intervalMult = 1.0;
        /** Range, times sentryRange (and sentryRangePerLevel). */
        public double rangeMult = 1.0;
        /** It will not fire at anything nearer than this. */
        public double minRange = 0.0;
        /** 0..1: how much of an armoured monster's armour (armoredReduction) its shots ignore. */
        public double armorPierce = 0.0;
        /** How hard a hit shoves the monster back (0: not at all; bosses resist). */
        public double knockback = 0.0;
        /** Above 0: shells land after a short flight and hurt every monster within this many blocks (less at the edge). */
        public double splashRadius = 0.0;
        /** Picks its next target the moment the last one falls, instead of after a short look round. */
        public boolean quickTarget = false;
        /** Shells arc over walls: no clear line to the target needed. */
        public boolean indirect = false;
        /** Shells blow up soil where they land (see lobberBlockRadius, lobberBlocks). */
        public boolean breaksBlocks = false;
    }

    public static class ShopEntry {
        public String name = "";
        public String desc = "";
        public String icon = "";
        public String item = "";
        public String nbt = "";
        public int count = 1;
        public int cost = 10;
        public int minNight = 1;
        public String summon = "";
        /** Which page of the arsenal it is on: helpers, traps, building or supplies. Empty: worked out from the item. */
        public String category = "";
    }

    // ---------------------------------------------------------------- data classes

    public static class Settings {
        // --- island / runs
        public int originY = 64;
        /** Each new run starts on a fresh island this many blocks further along +X. */
        public int runSpacing = 2048;
        public boolean clearInventoryOnNewRun = true;
        /** 0.98.0: everyone starts each run with this again (weapons.json id; empty: nothing), and its ammo is topped up every dawn. */
        public String starterWeapon = "glock";
        /** The compass bar over the experience bar (0.176.0), with the team's pings and your own map marks on it. Each player's own settings. */
        public boolean compassBar = true;
        /**
         * 0.188.0: outfits wear over the night (blood, grime, burns; clean again at dawn) for players who turn it on at
         * the Relic Shrine. Off here: on this computer every outfit is seen clean, whoever turned it on. Each player's own settings.
         */
        public boolean outfitWear = true;
        /** Off since 0.98.0: melee is a swipe on V, whatever is in hand. On: everyone also starts with the Night Knife item. */
        public boolean starterKnife = false;
        /**
         * 0.182.0: tools everyone starts each run with, beside the weapon (item ids; empty: none). Each is given only to
         * somebody without one already, so a death or a rejoin never doubles them.
         */
        /**
         * 0.182.0: the chance each island that drifts in (not a guardian's, not a saved build) has an Arsenal Bench or a
         * Relic Shrine standing on it to mine and take home (0: never), and how many of those are the bench rather than
         * the shrine.
         */
        public double islandBenchChance = 0.3;
        public double islandBenchArsenalShare = 0.5;
        public List<String> starterTools = new ArrayList<>(List.of("minecraft:iron_pickaxe", "minecraft:iron_axe", "minecraft:iron_shovel"));
        /** The swipe on V (0.98.0): damage in half-hearts, ticks between swipes, how many monsters, blocks, degrees. */
        public double meleeDamage = 8.0;
        public int meleeCooldown = 14;
        public int meleeCleave = 2;
        public double meleeReach = 3.2;
        public double meleeArc = 90;
        public double meleeKnockback = 0.35;
        /**
         * Bows and crossbows (Archery, 0.189.0), any bow, on any map, the gun fallbacks too: as strong a second as the
         * M4A1 (6.5 a bullet at 810 a minute, 30 a magazine, a 2.2 s reload: about 44 a second over a fight). Starting
         * guesses, to be tuned by playing. bowArrowDamage: a fully drawn arrow (about 21 ticks a shot held and let go,
         * so about 44 a second); less drawn, it does bowArrowDamage times the draw to the power bowDrawCurve, so quick
         * half-pulls stay weak (2: a half pull does about a sixth, a third as much a second). crossbowBoltDamage: a
         * bolt (25 ticks to load, then a click to shoot and 4 ticks before it loads again: about 31 ticks a bolt).
         * Both grow with a Power enchantment as a plain arrow would, then with the usual multipliers (assist, the
         * weapon's level, Deadeye). arrowPierce: how many monsters past the first an arrow or bolt goes through
         * (2: three in a line); a Piercing crossbow or the Rib Cage keeps its own if that is more. Bow damage to a
         * player (friendly fire) stays vanilla. 0 damage leaves that one vanilla.
         */
        public double bowArrowDamage = 46;
        public double bowDrawCurve = 2.0;
        public double crossbowBoltDamage = 68;
        public int arrowPierce = 2;
        /**
         * 0.190.0: what each level of the Amplifier (for tools) multiplies a bow's or crossbow's arrows by, level 0 to 3.
         * The bow also draws faster and the crossbow gets Quick Charge, as before; together a level is worth about what
         * a gun's level is (tierDamageBonus: 1.5, 2 and 2.5 times a second). The crossbow's steps are small because
         * Quick Charge loads it in 20, 15 and 10 ticks for 25. Starting guesses. Bench, from 44.5 a second: the bow at
         * 69, 90 and 113 a second with these; the crossbow at 66, 90 and 132 with 1.2, 1.3, 1.35, so about 63, 83 and
         * 116 with these (kept from going down a level, so the Amplifier never says "less harder").
         */
        public double[] bowAmpDamage = {1.0, 1.2, 1.25, 1.35};
        public double[] crossbowAmpDamage = {1.0, 1.15, 1.2, 1.2};
        /** Nine loose emeralds in the pockets become an emerald block by themselves (0.98.0). */
        public boolean emeraldsToBlocks = true;
        public String sidearm = "glock";
        public int sidearmCost = 5;
        // Melee (0.53.0, Melee / MeleeClient). Damage in half-hearts; times in ticks; arcs in degrees.
        public double knifeLightDamage = 5.0;
        public int knifeLightCooldown = 8;
        public int knifeLightCleave = 1;
        public double knifeLightArc = 60;
        public double knifeLightKnockback = 0.2;
        /** Hold attack this long and it becomes a heavy; it is fully charged heavyChargeTicks later. */
        public int heavyHoldTicks = 6;
        public int heavyChargeTicks = 14;
        public double knifeHeavyDamageMin = 7.0;
        public double knifeHeavyDamage = 12.0;
        public int knifeHeavyCleave = 3;
        public double knifeHeavyArc = 120;
        public double knifeHeavyKnockback = 0.6;
        /** Each monster after the first in one swing takes this share of the one before. */
        public double cleaveFalloff = 0.7;
        public double knifeReach = 3.0;
        public int staminaMax = 100;
        public double staminaRegenPerSecond = 30;
        public int staminaRegenDelayTicks = 20;
        /** Stamina a blocked hit costs, per half-heart it would have done. */
        public double blockStaminaPerDamage = 6;
        public double blockArc = 120;
        public int guardBreakTicks = 30;
        public int pushStaminaCost = 25;
        public double pushRange = 2.8;
        public double pushArc = 110;
        public double pushKnockback = 0.9;
        public int pushStaggerTicks = 6;
        /** Hit-stop: how long a struck monster is held still. */
        public int hitstopLightTicks = 2;
        public int hitstopHeavyTicks = 4;
        /** Night 1 is for the knife: fewer monsters, fewer at once, a little weaker, only these kinds (empty: any). */
        public double firstNightMobMult = 0.7;
        public int firstNightMaxAlive = 3;
        public double firstNightHealthMult = 0.85;
        public List<String> firstNightMobs = new ArrayList<>(List.of("minecraft:zombie"));
        /** How far below the island a player may fall before it counts as falling off. */
        public int voidDepth = 24;
        public boolean voidRescueForEveryone = false;
        /**
         * 0.187.0: falling off by day is no free trip home: the player climbs back up where they last stood, with this share
         * of their health. 0: the old way (home, with full health). At night a fall is still a down.
         */
        public double fallClimbHealth = 0.5;
        public boolean explosionsBreakBlocks = false;
        public boolean blockNaturalMonsterSpawns = true;
        public boolean friendlyFire = false;
        /** Items dropped over the void hang at the height of the one block instead of falling. */
        public boolean floatDrops = true;
        /**
         * Experience orbs, which pile up by the hundred on a horde night and slow the game down: "direct" (the
         * points go straight to the players and no orb ever exists; Mending still repairs), "off" (no
         * experience at all) or "vanilla" (orbs as usual).
         */
        public String xpOrbs = "direct";
        /**
         * Who gets "direct" experience: "split" (an equal share to every player who is up), "full" (all of it to
         * every player who is up) or "nearest" (all of it to the nearest player within 64 blocks).
         */
        public String xpSharing = "split";
        /**
         * TaCZ's server-side network check on each shot: "off" (Nightblock turns it off when the server starts, because
         * after a lag spike it can leave a gun unable to fire until the player switches guns) or "keep" (TaCZ's own
         * setting in the world's serverconfig/tacz-server.toml decides).
         */
        public String taczShotNetworkCheck = "off";
        /**
         * Where perk machines and the Amplifier come from: "islands" (built on the sky island that brings them) or
         * "items" (dropped on the home block for players to place). Worlds without islands always get items.
         */
        public String machinePlacement = "islands";
        /** Let the Arsenal Bench upgrade weapons too. Off: only the Amplifier upgrades (if any island brings one). */
        public boolean benchUpgrades = false;
        /** Let the Arsenal Bench sell guns too. Off: guns are bought off the gun boards on the islands (islands.json "guns"). */
        public boolean benchSellsGuns = false;
        /** Sell permanent upgrades in /nb menu too. Off: only at the star stands on Star Isle (worlds with sky islands). */
        public boolean menuUpgrades = false;
        /** Gun workshops: emerald prices (once per gun) and what they do. */
        public int stockpileCost = 30;
        public double stockpileMult = 1.5;
        public int emberCost = 50;
        public int emberSeconds = 3;
        public float emberDamage = 2.0F;
        public int tempestCost = 60;
        public double tempestFraction = 0.5;
        public double tempestRange = 5.0;
        /**
         * Eclipse weapons (0.40.0): the Eclipse Nexus turns the gun in your hand into an Eclipse weapon, once, for
         * wonderCost emeralds. Which one it becomes follows the gun's board (see "wonders"). The gun keeps its
         * Amplifier level and its workshop installs. Eclipse Nexuses stand in every zone structure's vault
         * (wonderEngineInVaults) and arrive with the islands that list nightblock:wonder_engine.
         */
        public int wonderCost = 100;
        /** 0.178.0: how many ticks F is held at the Nexus to turn an Eclipse weapon back into the gun it was. 0: it cannot be done. */
        public int wonderUndoTicks = 40;
        /**
         * 0.162.0: Eclipse tools. The Eclipse Nexus turns a pickaxe, axe, shovel or sword into an Eclipse one for
         * eclipseToolCost emeralds (no moon trial). eclipsePickDoubleChance: how often a source block broken with the
         * pickaxe drops twice; eclipseAxeDamage: the thrown axe, to each monster it passes; eclipseSwordDamage: the
         * sword's crescent; eclipseWallSeconds: how long the shovel's wall of moon rock stands.
         */
        public int eclipseToolCost = 40;
        /** 0.178.0: what the Nexus charges to make a bow or crossbow an Eclipse one (EclipseBows). No moon trial. */
        public int eclipseBowCost = 100;
        /** 0.162.0: what the Nexus charges by the material of the tool brought; a material not listed costs eclipseToolCost. */
        public java.util.Map<String, Integer> eclipseToolCostByMaterial = new java.util.LinkedHashMap<>(java.util.Map.of(
                "wood", 60, "stone", 50, "iron", 40, "gold", 35, "diamond", 25, "netherite", 15));
        public double eclipsePickDoubleChance = 0.33;
        public double eclipseAxeDamage = 12;
        public double eclipseSwordDamage = 9;
        public int eclipseWallSeconds = 8;
        /** 0.163.0: the Amplifier for tools and armour, the cost of each of its three levels (in emeralds). */
        public int[] toolAmpCosts = {20, 40, 70};
        /** 0.178.0: how far from the block, in blocks, a gun board must be to have a gun of tier 1, 2, 3, 4. Empty: any gun anywhere. */
        public double[] gunBoardFrom = {0, 45, 90, 140};
        /** 0.178.0 (Berth): the Ferryman and the supply balloon land at the end of a road, at least deadEndMin blocks out; false: beside the block. */
        public boolean deadEndArrivals = true;
        public double deadEndMin = 40;
        /** 0.178.0: whether Minecraft's own wandering trader and pillager patrols come. */
        public boolean vanillaVisitors = false;
        /** 0.163.0: Eclipse grenades: how far the Bubble and Storm grenades reach, and how long the Black Hole one pulls. */
        public double eclipseGrenadeRadius = 4.5, eclipseGrenadeHoleSeconds = 5;
        /** 0.170.0: the Midas Grenade's blast, as a share of the Frag Grenade's. */
        public double eclipseGrenadeMidasDamage = 1.25;
        /** 0.170.0: the Coil Offering: at least this long to get off when the Coil turns to one, and the nights more it waits after eating one. */
        public int devourOfferingTurnSeconds = 45, devourOfferingRestNights = 1;
        /** 0.170.0: Coil Offerings are found, not bought: the chance one lies in a vault's prize chest, and in any other chest of a structure or island. */
        public double offeringVaultChance = 0.5, offeringChestChance = 0.1;
        public boolean wonderEngineInVaults = true;
        /** 0.172.0: a torch, lantern or other light held in either hand lights the dark round you (HeldLight). */
        public boolean heldLight = true;
        /** How much dimmer that light is than the block itself would be (a torch is 14). */
        public int heldLightDim = 2;
        /**
         * 0.140.0: the moon trial. The Eclipse Nexus sends you alone to a crater on the moon with only the Eclipse
         * weapon, for trialSeconds; win and you pay wonderCost and keep it, lose and nothing has changed. Trying again
         * the same day costs trialRetryExtra more. Not while a night is on or due within trialNightMargin seconds.
         */
        public boolean moonTrials = true;
        public int trialSeconds = 25;
        public int trialRetryExtra = 10;
        public int trialNightMargin = 45;
        public int trialRushMonsters = 12;
        /** Step 2: seconds for each kind of challenge (rush, file, brute, surrounded, hiding, far, run, building); a kind not listed uses trialSeconds. */
        public Map<String, Integer> trialKindSeconds = new LinkedHashMap<>(Map.of("file", 20, "brute", 25, "surrounded", 25, "hiding", 30,
                "far", 30, "run", 30, "building", 35));
        /** The Brute's health in its trial (before the hidden handicap). */
        public double trialBruteHealth = 300;
        /** The plain pistol the Quartermaster's trial hands out beside it (a weapons.json id). */
        public String trialSidearm = "glock";
        /** How much lighter everything is on the moon: 0.55 means 45% of the usual gravity. */
        public double moonGravityLoss = 0.55;
        public List<WonderDef> wonders = Defaults.wonders();
        /** The Mystery Box: wanders between islands; costs mysteryCrateCost a go. */
        public boolean mysteryBox = true;
        /** The box first appears once this many nights have been survived (0.98.0). */
        public int boxAfterNight = 5;
        /** Seconds the rolled weapon waits above the box for its roller; then the box keeps it. */
        public int boxTakeSeconds = 20;
        /** Chance the box moves somewhere else after each roll (it always may move at dusk if unused). */
        public double boxMoveChance = 0.35;
        /**
         * Grenades (0.99.0). Damage is at the middle and half that at the edge; both kinds gain fragDamagePerNight for each
         * night survived. henHouse: some islands have a machine that sells Disco Hens, henCount of them for henCost emeralds; she draws the monsters within henRadius for henSeconds and then goes off. boxHenChance: how
         * often the Mystery Box comes up with hens instead of a gun.
         */
        /** 0.129.0: fragDamagePerNight 0 (was 1.5): a grenade is as strong on night 20 as on night 1. */
        public double fragDamage = 18, fragDamagePerNight = 0.0, fragRadius = 5;
        public boolean henHouse = true;
        /**
         * The Ammo Cache (0.107.0): like the Mystery Box it stands on one island or another, and at every nightfall it moves
         * and opens. Until dawn each player can fill every gun they carry at it, once a night, for nothing. It comes once
         * ammoCacheAfterNight nights have been survived.
         */
        public boolean ammoCache = true;
        public int ammoCacheAfterNight = 1;
        /** 0.105.0: no limit any more. Every purchase makes that Hen House henCostGrowth times dearer for that player. */
        public int henCost = 15, henCount = 1, henSeconds = 8;
        public double henCostGrowth = 1.1;
        /** How many Hen Houses are dealt over a run's islands, and how often an endless repeat of an island has one. */
        public int henHouses = 2;
        public double henHouseRepeatChance = 0.35;
        /**
         * Gear (0.140.0): one worn tool each for getting about. gearStands of them are dealt over a run's islands. Ranges are
         * blocks, speeds blocks a tick, the rest ticks (20 to a second). ziplines: lines one player can have up; zipPostHealth:
         * how often monsters have to pull at a post (each twice a second). A platform lasts padLife; padCharges in a row, one
         * back every padRecharge.
         */
        public boolean gear = true;
        public int gearStands = 2;
        public double gearStandRepeatChance = 0.35;
        public int ziplineCost = 25, grappleCost = 25, padsCost = 25;
        public int ziplines = 2, zipRange = 48, zipCooldown = 100, zipPostHealth = 24;
        public double zipSpeed = 0.75;
        public int grappleRange = 12, grappleCooldown = 100;
        public double grappleSpeed = 1.3;
        public int padRange = 24, padCharges = 3, padRecharge = 280, padLife = 240;
        /**
         * The Grinder (0.180.0) on the Foundry's Tapping Floor: grinderCoal coal fires it until nightfall; every grinderBlocks
         * solid blocks fed to it come back as one Gravecrete (slabs, dirt, sand and gravel count half; wood is refused).
         */
        public boolean grinder = true;
        public int grinderCoal = 4, grinderBlocks = 8;
        /**
         * The Cartridge Presses (0.183.0): each stamp of the Crypt's takes pressCopper copper ingots and gives a gun
         * pressShare of its full reserve (0.25: four stamps fill an empty one). The same for iron's in the Foundry, gold's
         * in the Cemetery and diamond's in the Sunken Garden. press false: none is built.
         */
        public boolean press = true;
        /** 0.189.0: near the bottom of any source block (the last third), this share of what it gives is copper ore. */
        public double sourceDeepCopper = 0.08;
        public int pressCopper = 4;
        public double pressShare = 0.25;
        public int pressIron = 4, pressGold = 4, pressDiamond = 4;              // 0.189.0: diamonds stamp like gold (late game has stacks; ammo is what is precious)
        public double pressIronShare = 0.34, pressGoldShare = 0.5, pressDiamondShare = 0.5;
        /**
         * The Crypt's key machine (0.187.0): keyCopper copper ingots, or one block of copper, make a Skull Key, and its skull
         * doors take one each. The first key of a run is free. keyForge false: no machine, and the doors open at a touch.
         */
        public boolean keyForge = true;
        public int keyCopper = 9;
        /**
         * Gear that is only worn (0.164.0, Worn). frameSlots: room in the Pack Frame, in rows of nine (9 to 54). bellRange: how
         * many blocks behind its wearer the Mourner's Bell notices a monster.
         */
        public int bootsCost = 25, frameCost = 25, bellCost = 25, purseCost = 15, frameSlots = 18, bellRange = 10;
        /**
         * The Flare Gun (0.161.0): flareCharges in a row, one back every flareRecharge. A flare burns flareBurn ticks on the ground,
         * flareStuckTicks at most in a monster; monsters within flareRadius of it are seen through walls. flareArrivals: the
         * next monsters of the night arrive around it.
         */
        public int flareCost = 25, flareCharges = 2, flareRecharge = 500, flareBurn = 300, flareStuckTicks = 160;
        public double flareRadius = 9;
        public boolean flareArrivals = true;
        /**
         * The Lamplighter (0.161.0), a boss who can only be hurt in block light of lamplighterLight or more. He looks for lights
         * within lamplighterSight, puts one out from lamplighterReach blocks away in lamplighterSnuffTicks and leaves the next
         * for lamplighterRest. After lamplighterOwnEvery ticks without light his own lamp burns for lamplighterOwnTicks.
         */
        public int lamplighterLight = 7, lamplighterSight = 12, lamplighterSnuffTicks = 44, lamplighterRest = 50;
        public int lamplighterOwnEvery = 500, lamplighterOwnTicks = 90;
        public double lamplighterReach = 3.0;
        /**
         * The Midwife (0.170.0): she runs from anyone nearer than midwifeFlee blocks and comes no nearer than midwifeKeep;
         * every midwifeSackEvery ticks she leaves a sack (at most midwifeSacks at once) of midwifeSackHealth, which births
         * midwifeBrood crawlers after midwifeSackTicks unless burst; a crawler has midwifeCrawlerHealth of a zombie's health.
         */
        public double midwifeFlee = 10, midwifeKeep = 20, midwifeSackHealth = 10, midwifeCrawlerHealth = 0.6;
        public int midwifeSackEvery = 160, midwifeSacks = 4, midwifeSackTicks = 200, midwifeBrood = 3;
        /**
         * The Crucified (0.174.0): at night, with somebody on the land over the Crypt, one comes down off a cross within crucifiedRange
         * blocks about every crucifiedEvery ticks (0: never), one at a time. It draws its arms back for crucifiedReachTicks, then
         * carries whoever is in them to its cross for up to crucifiedHoldTicks, squeezing once a second; losing crucifiedLetGo of its
         * health makes it let go. crucifiedSqueezeMult and crucifiedNailMult are shares of its attack damage.
         */
        public int crucifiedEvery = 800, crucifiedRange = 28, crucifiedReachTicks = 14, crucifiedHoldTicks = 130;
        public double crucifiedLetGo = 0.2, crucifiedSqueezeMult = 0.25, crucifiedNailMult = 1.2, crucifiedCarrySpeed = 0.95;
        /**
         * The Stevedore (0.177.0), a boss who throws the others. Every stevedoreEvery ticks he lifts one of the night within
         * stevedoreGrab blocks, or one off his beam (stevedoreSpecials: how often that is a Bomber or the like), marks a spot
         * within stevedoreRange for stevedoreAimTicks and throws it there. It strikes for stevedoreImpact (machines take
         * stevedoreMachineMult times that), breaks up to stevedoreBlocks of the players' blocks, and gets up with
         * stevedoreLanded of its life. stevedoreArm: the share of his life an arm takes before it is off; stevedoreBackfire: the
         * share he loses when a Bomber goes off in his hand. stevedoreSmashTicks and stevedoreSmashEvery: his fists, close to.
         */
        public int stevedoreEvery = 100, stevedoreAimTicks = 30, stevedoreBlocks = 4, stevedoreSmashTicks = 16, stevedoreSmashEvery = 45;
        public double stevedoreGrab = 5, stevedoreRange = 32, stevedoreSpecials = 0.5, stevedoreImpact = 3.0, stevedoreMachineMult = 4.0;
        public double stevedoreLanded = 0.5, stevedoreArm = 0.2, stevedoreBackfire = 0.12;
        /**
         * The Choir (0.169.0), a boss of five singing heads. A monster that falls within choirRadius of it is pulled up again by one
         * of them in choirRaiseTicks, with choirRaisedHealth of its life; that head rests choirRestTicks before the next. A head is
         * silenced for choirSilentTicks once it has taken choirHeadShare of the Choir's life. While any sings, a hit elsewhere does
         * choirBodyShare of its damage; with all five silent it is helpless for choirHushTicks and takes choirHushMult.
         */
        public double choirRadius = 24, choirRaisedHealth = 0.5, choirHeadShare = 0.11, choirBodyShare = 0.25, choirHushMult = 1.25;
        public int choirRaiseTicks = 70, choirRestTicks = 40, choirForgetTicks = 400, choirSilentTicks = 500, choirHushTicks = 180;
        /** Its shriek, after a long breath: reach, damage with all five heads singing, and the time between two. */
        public double choirShriekRadius = 9, choirShriekDamage = 7;
        public int choirShriekEvery = 260;
        /**
         * The tarot cards (0.171.0): one is drawn every tarotEvery nights (0: none). It asks for tarotPrice of the experience the
         * monsters until the next draw are worth. tarotStays: whether a card nobody turned stays instead of burning up - "hard"
         * (when the game's difficulty is Hard), "always" or "never".
         */
        public int tarotEvery = 3;
        public double tarotPrice = 0.8;
        public String tarotStays = "hard";
        /** Death: how many of the dead get up, and with how much of their health. The Moon: ticks between two lights going out. */
        public double tarotRiseChance = 0.2, tarotRiseHealth = 0.5;
        public int tarotMoonTicks = 200;
        /** The High Priestess: how many shots bring one more monster, up to this share of the night's. The Chariot: how much quicker. */
        public int tarotShots = 30;
        public double tarotShotShare = 0.34, tarotChariotSpeed = 0.15;
        /** The Devil: emeralds that come back each day. */
        public int tarotDevilBack = 40;
        /** Blocks along each side of a launched platform (odd; 3 before 0.155.0). */
        public int padSize = 7;
        /**
         * The Foam Gun (0.181.1, the Platform Launcher's place; padRange, padCharges and padRecharge still count). Aimed down
         * more than foamWallPitch degrees it lays a foamFloorSize-square floor where it lands (level with the ground it hits,
         * so it reaches out over a drop); aimed higher, a wall foamWallWidth by foamWallHeight at the first thing in the way
         * or foamWallRange off. Foam stays until clawed or dug away. Soft blocks carried (anything a shovel digs) feed it,
         * foamSoftPerShot a shot with foamSoftCooldown ticks between; with none it uses its charges.
         */
        public int foamFloorSize = 5, foamWallWidth = 5, foamWallHeight = 3, foamWallRange = 12, foamSoftPerShot = 4, foamSoftCooldown = 12;
        public double foamWallPitch = 25;
        public int boxHenCount = 3;
        public double henRadius = 24, henDamage = 28, henBlastRadius = 6, boxHenChance = 0.08;
        /** Food in chests (0.99.0). Off: only the chests of the block's first phase have any. */
        public boolean foodInChests = false;
        /** Whether cows, sheep, pigs, chickens and the like come out of the block, live on islands and spawn by themselves (0.159.0). */
        public boolean farmAnimals = false;
        /** There is no hunger (0.159.0): this long after you were last hurt you begin to heal by yourself, half a heart every so often (0 = never). */
        public double healDelaySeconds = 8;
        public double healEverySeconds = 3;
        /** Seeds and flowers a block dropped stay on the ground unless you sneak, or already carry some of the same (saplings are picked up). */
        public boolean leaveSeeds = true;
        /** An island that came with animals gets one more on every odd-numbered day while fewer than this live there (0 = never). */
        public int animalsPerIsland = 4;
        /** Box odds against the gun in hand: a better (higher-tier) weapon, the same tier, or a worse one. */
        public double boxUpChance = 0.6;
        public double boxSameChance = 0.3;
        public double boxDownChance = 0.1;
        /** A swapped gun's Amplifier level carries over to the weapon from the box. */
        public boolean boxKeepsLevel = true;
        /** Supply balloons with special weapons for shards: first after this night (0 = never), then every N nights. */
        public int balloonFirstNight = 2;
        public int balloonEvery = 1;
        public int balloonOffers = 3;
        /** 0.178.0: how often a balloon also carries full ammo for the gun in hand, and its price: so many times a wall board's. */
        public double balloonAmmoChance = 0.35, balloonAmmoMult = 3;
        /**
         * 0.140.0: a supply balloon's guns can be bought with emeralds too, beneath the star price: a gun's own
         * balloonEmeralds, or (when that is 0) its balloonShards times this. 0 here and there: stars only.
         */
        public int balloonEmeraldsPerStar = 15;
        /** Sky islands with market stalls drift in after some nights (islands.json). */
        public boolean skyIslands = true;
        /** How many island designs of each pool (islands.json "pool") come in one run. A pool not named here comes whole. */
        public LinkedHashMap<String, Integer> islandPicks = Defaults.islandPicks();
        /** The nights after which the run's pool islands arrive, first to last (then every second night). */
        public List<Integer> islandNights = Defaults.islandNights();
        /** The run's first shop stands beside the home block from the start, with a Moon Amulet for sale (0.98.0); islandNights is for the rest. */
        public boolean startShop = true;
        /**
         * Grid: how many small islands stand beside the home block from the start, besides the first shop (0.152.0): between
         * these two, drawn from the islands.json designs whose pool is "opening". One side of the block always stays free.
         */
        public int openingsMin = 1;
        public int openingsMax = 2;
        /** Grid: the night after which the first of the start zone's own shops arrives; 0: only once the run's other islands are here. */
        public int zoneShopNight = 4;
        /** Machines (perks, Amplifier, workshops) on one island at most; Star Isle's star stands do not count (0.98.0). */
        public int machinesPerIsland = 1;
        /** Deal the gun boards and machines out afresh each run (cheap guns still come first). Off: as islands.json lists them. */
        public boolean shuffleIslands = true;
        /** Pool islands: how far the first one is from the home block, and how much further each next one is. */
        /**
         * How a run's islands are laid out. "grid": in cells around the home block, like the rooms of a dungeon - pieces
         * of road (straights, bends, forks, crossroads, stairways) with rooms hanging off their ends, a gap to bridge
         * between each piece and the next, and locked gates to places that are not open yet. "drift": as before 0.21.0,
         * each island at its own distance and direction. A run keeps the layout it began with.
         */
        public String islandLayout = "grid";
        /** Grid: the size of a cell in blocks (24 to 48), and how far one level is above the next (8 to 16). */
        public int gridCell = 28;
        public int gridLevel = 12;
        /** Grid: how many blocks of nothing lie between one piece and the next - the bridge the players build (4 to 12). */
        public int gridGap = 8;
        /**
         * Grid: the first thing to arrive, after night 1, is a junction of road with the first gate on it, so the
         * islands of islandNights each come this many nights later than listed.
         */
        public int gridRoomDelay = 1;
        /**
         * Grid: the chance that a new piece of road ends one of its arms at a gate, and how many locked gates a run has
         * at most at one time. Gates lead to the zones of zones.json that are not open yet.
         */
        public double gateChance = 0.25;
        public int maxGates = 3;
        /** Grid: source blocks (in structures and at the entrance of each zone behind a gate) that grow back like the home block, first phase only. */
        public boolean sourceBlocks = true;
        /**
         * Source tiers (0.137.0, see Sources). In runs begun with them the home block gives only homeBlocks, for ever; its phases
         * go on bringing their first chest. What a source block gives is settled by how far from home it lies
         * (sourceTierList) and by its zone. Each holds sourceBlocksEach blocks and is bedrock after that, until the Coil eats it
         * and it grows back whole (0: they never run out). sourceIslandChance: how many ordinary islands have one.
         * sourceGrounds: every piece of a structure's grounds has one too.
         */
        public boolean sourceTiers = true;
        public int sourceBlocksEach = 150;
        public double sourceIslandChance = 0.35;
        public boolean sourceGrounds = true;
        /**
         * 0.187.0: in the last sourceDuskSeconds of the day what is mined from a source block drops sourceDuskMult times over, but only
         * from this tier of sourceTierList on (0 stone, 1 iron, 2 gold, 3 diamond). sourceDuskSeconds 0: never.
         */
        public int sourceDuskSeconds = 90, sourceDuskMult = 2, sourceDuskTier = 2;
        public List<Weighted> homeBlocks = Defaults.homeBlocks();
        public List<SourceTier> sourceTierList = Defaults.sourceTiers();
        /** Right-click the home block with an empty hand to pick any phase already reached to mine from (0.37.0). Not with source tiers. */
        public boolean phaseChoice = true;
        /** Grid: in a zone behind a gate, this share of the monsters sent at a player there are that zone's own (mobs.json "zone"). */
        public double zoneMonsterShare = 0.5;
        /**
         * Grid: on a night when nothing else arrives, every so-manieth night brings a bonus to a finished zone instead of
         * a piece of road: one of the islands this run did not pick, or the zone's second structure. 0: never.
         */
        public int bonusNights = 2;
        /**
         * Endless islands (0.34.0): once every island of the run's plan is here, one more comes every
         * endlessIslandEvery nights for as long as the run lasts - first the designs the run left out, then designs
         * again as "Name II", "Name III"..., with guns dealt afresh and no machines.
         */
        public boolean endlessIslands = true;
        public int endlessIslandEvery = 2;
        /** How often a straight or a bend of road arrives as a long piece: two or three cells in one, with no gap between them (0 to 1). */
        public double longRoadChance = 0.3;
        /**
         * Graveyard props (headstones, urns, bones and the rest): breaking one may turn up a small find (one entry of
         * "propLoot", by weight) or wake a monster of that zone that lay under it. The rest of the time: dust.
         */
        public double propLootChance = 0.35;
        public double propMonsterChance = 0.08;
        public List<Loot> propLoot = Defaults.propLoot();
        /** Grid: stars for every player when a structure that would give a key is cleared with no locked zone left. */
        public int keyStars = 5;
        /**
         * Grid: the zone each new run starts in (0.132.0): "random" (any zone in zones.json), a zone's name ("the
         * Cemetery"), or "" for the first in zones.json, the Old Road. The other zones lie behind gates as usual. A run
         * already going keeps the zone it started in.
         */
        public String startZone = "random";
        public int islandFirstDistance = 14;
        public int islandDistanceStep = 4;
        /** A few small rocks on the way to each island. */
        public boolean steppingStones = true;
        /** Right-click with a block while aiming past an edge places it against the side of the block you stand on. */
        public boolean reachAroundPlacement = true;
        /** Show an outline where such a block will go. Read on each player's own computer. */
        public boolean reachAroundPreview = true;
        /**
         * Another player standing in your crosshair does not stop you digging or right-clicking the block behind them.
         * Read on each player's own computer.
         */
        public boolean throughTeammates = true;
        /**
         * Monsters that cannot reach their player claw through the block in the way; it drops as an item when it gives.
         * A wooden plank holds one ordinary monster about 10 seconds on the first night, cobblestone 24, obsidian 3 minutes.
         */
        public boolean clawing = true;
        /** How fast they claw: 2 is twice as fast, 0.5 half. */
        public double clawSpeed = 1.0;
        /** How much faster they claw each night after the first (0.15: night 8 is about twice night 1). */
        public double clawNightScale = 0.15;
        /** How long a monster makes no headway before it starts to claw. */
        public double clawBlockedSeconds = 3.0;
        /** Monsters after a helped player claw this much slower per assist level. */
        public double assistClawEasePerLevel = 0.2;
        /**
         * A blocked monster with nothing to claw (you are across a gap, or on a platform in the air) gathers itself and
         * leaps at you. false: it only comes round another way, as before.
         */
        public boolean leaping = true;
        /** How near it has to be to leap, in blocks. */
        public double leapRange = 14.0;
        /** The warning before it goes: growl, glow and dust, in ticks (20 is a second). Bosses take twice as long. */
        public int leapWindupTicks = 20;
        /** How long one monster waits between its own leaps. */
        public int leapCooldownTicks = 100;
        /** The least time between two monsters starting a leap at the same player. */
        public int leapGapTicks = 30;
        /** Monsters after a helped player wait this much longer between leaps per assist level. */
        public double assistLeapEasePerLevel = 0.3;
        /**
         * The spooky look and sound of the place: haze, motes on the air, the bell at nightfall, wind and whispers.
         * 1 is all of it, 0.5 half as thick, 0 none. Read on each player's own computer, like the five below.
         */
        public double gloom = 1.0;
        /** How far you can see into the night's haze, in blocks. */
        public double gloomNightSight = 46.0;
        /** Pairs of eyes that open out in the dark at night and watch. */
        public boolean eyesInTheDark = true;
        /**
         * The Coil: something enormous, glimpsed far off in the haze - arches of a body sliding through the fog, a
         * length of it passing below the islands, at night sometimes a head. It is only a picture on the sky and does
         * nothing. On the server this turns the sightings on or off for everybody; on a player's own computer, false
         * hides them for that player.
         */
        public boolean theCoil = true;
        /**
         * The Coil feeds (0.45.0). From night devourFromNight, at a dawn at least devourEveryNights after the last
         * feeding, with chance devourChance, it marks up to devourMaxTiles pieces of the map side by side (within
         * devourMarkWithinTicks of morning) and eats them devourWarnSeconds later: every block, and whoever is still on
         * them (downed; during a night, with what they carry). Islands eaten may be dealt again after devourReturnNights;
         * source blocks grow back after devourSourceReturnTicks. devourWhenNoRoom: when the map is full, it feeds anyway.
         * Never: locked gates. Since 0.105.0 nothing else is safe: Star Isle, structures and home are on the menu too.
         * 0.45.1: it eats at most half of what has drifted in since it last fed (devourGrowthShare), so the map always
         * grows. Home is on the menu like any other piece (devourHome), with a longer countdown
         * (devourHomeWarnSeconds) to carry things off; the home block grows back after devourSourceReturnTicks.
         * stationSpareCost: emeralds for a spare workbench (Arsenal Bench, Relic Shrine...) the block has already given.
         */
        public boolean devour = true;
        public int devourFromNight = 6;
        public int devourEveryNights = 3;
        public double devourChance = 0.5;
        /** 0.137.0: later in a run it feeds oftener (night, every, chance; the two settings above hold until the first). Empty: it never does. */
        public List<DevourStep> devourSteps = Defaults.devourSteps();
        public int devourMaxTiles = 3;
        public int devourWarnSeconds = 150;
        public int devourMarkWithinTicks = 6000;
        public int devourReturnNights = 2;
        public int devourSourceReturnTicks = 24000;
        public boolean devourWhenNoRoom = true;
        public double devourGrowthShare = 0.5;
        public boolean devourHome = true;
        public int devourHomeWarnSeconds = 420;
        public int stationSpareCost = 25;
        /** What every shopkeeper has under the counter (0.182.0): emeralds for a wooden tool, for sixteen dirt, and how often there is dirt (0 to 1). */
        public int keeperToolCost = 1, keeperDirtCost = 2;
        public double keeperDirtChance = 0.4;
        /** The Coffinwright (0.47.0): boards each one carries, and how long a board lasts before it rots away (ticks). */
        public int coffinwrightBoards = 40;
        /** 0.155.0: it comes round the side or from behind, winds a stair up to a tower, and fetches monsters that are stuck. Off: straight at you. */
        public boolean coffinwrightFlanks = true;
        public int coffinBoardLifeTicks = 6000;
        /** Shift + jump drops a player through a coffin board only when there is ground at most this many blocks below it. */
        public int boardDropMaxFall = 10;
        /** Green ghost-flames over coffin boards and board furniture (0.50.0, client): at most this many at once (0 = none). */
        public int boardWispMax = 300;
        /** How far out they are spread, in blocks (no further than the render distance). */
        public int boardWispRange = 64;
        /** And at most this many per board or piece of furniture in range, so a few boards get a few flames. */
        public double boardWispPerBlock = 0.4;
        /** Wave monsters within this many blocks of a Coldfire Torch glow (seen through walls). 0: they don't. */
        public int coldfireRadius = 6;
        /** After a run ends: everyone's numbers, a slow look over the map, and a Ready button before the next run (0.49.0). */
        public boolean postRunScreen = true;
        /** The next run starts after this long even if not everyone pressed Ready. */
        public int postRunSeconds = 90;
        /**
         * The name of a zone across the screen when you walk into it, and of a structure when you step into it. On the
         * server false stops them for everybody; on a player's own computer false hides them for that player.
         */
        public boolean zoneBanners = true;
        /**
         * Ground mist (and a desert zone's drifting sand), drawn on a player's own computer: 1 full, 0.5 thinner,
         * 0 off. Which zones have it is zones.json's "groundEffect".
         */
        public double groundMist = 1.0;
        /**
         * The mod's own typefaces for big text: blackletter for night titles and zone names, Roman capitals for structure
         * names, a book serif for the line under a title. false puts everything back in the game's pixel font. The
         * server's value decides the titles; a player's own value decides their place banner.
         */
        public boolean fancyFonts = true;
        /**
         * Protected areas (/nb area): boxes where no block can be broken or placed, by players, monsters, explosions,
         * pistons or buckets. false switches every area off without forgetting them. Read on the server.
         */
        public boolean protectedAreas = true;
        /** An op in creative can still build inside a protected area. false: nobody can. */
        public boolean opsBuildInAreas = true;
        /**
         * A shop island gets a little booth with a shopkeeper behind the counter (right-click them to trade). false: the
         * old market-stall block. Read when an island drifts in.
         */
        public boolean shopkeepers = true;
        /**
         * 0.148.0: shopkeepers have hours. Most shut at nightfall; the Cemetery's dead open shortly before it and shut after
         * dawn (an island's "hours" field says otherwise: day, night or always). Machines are always open.
         */
        public boolean shopsCloseAtNight = true;
        /** Shops, by their island's name, that never shut. */
        public List<String> shopsAlwaysOpen = new ArrayList<>();
        /** What heals or cures is sold through the shutter at any hour. */
        public boolean shopsNightMedicine = true;
        /** How long before nightfall a keeper says it is about to shut. */
        public int shopWarnSeconds = 30;
        /**
         * 0.70.0: islands built as small arenas - the stall on the far rim facing the way in, machines and gun boards
         * round the sides facing the middle, one set-piece in the middle, the rest of the decoration kept to the rim.
         * False: the stall in the middle facing home, as before.
         */
        public boolean islandArenas = true;
        /** 0.70.0: the smallest core radius of an arena island with a stall (2-6; 5 leaves room for its set-piece). */
        public int arenaRadius = 5;
        /**
         * What a shopkeeper looks like. "peddler": Nightblock's own figure, a hooded traveller under a great pack, in a
         * colour for its trade. "villager": a villager in its trade's clothes (and whatever a resource pack gives villagers).
         */
        public String keeperLook = "peddler";
        /**
         * true: a shopkeeper's booth is one modelled piece (posts, shelves of wares, a counter, a striped canvas roof in
         * the island's awning colour). false: it is built of planks, logs and wool, as in 0.31.0.
         */
        public boolean boothModel = true;
        /** 0.182.0: keepers with a place of their own (Shopfronts: the Old Road's eight, the Knight's Rest) get it in place of the booth. */
        public boolean shopPlaces = true;
        /**
         * 0.93.0: news on cards at the side of the screen, answers over the hotbar, and all of it in the list on the map.
         * true: in the chat box, as before. The server's value decides; a player's own decides only about the game's
         * messages (who joined, advancements).
         */
        public boolean newsInChat = false;
        /**
         * Hints: a card to one player at the moment it is of use (how to bring the night on, how to trade...),
         * a few times at most and never again once they have done it. The words are in hints.json.
         */
        public boolean hints = true;
        /** Tips on the screen of a player who is down, one at a time, while they wait to be picked up. */
        public boolean downTips = true;
        /** About how many minutes pass between sightings (they come a little oftener at night). Read on the server. */
        public double coilMinutes = 9.0;
        /** The mod's own music (Soundtrack). false leaves the game's own music alone. Read on each player's own computer, like the next two. */
        public boolean soundtrack = true;
        /** How loud that music is, 0 to 1, under the game's own Music slider. */
        public double musicVolume = 0.7;
        /** The last night that has the first nights' music; after it come the heavier pieces. */
        public int musicEarlyNights = 8;
        /** Music in a moon trial. false: the moon is silent. Read on each player's own computer, like the next one. */
        public boolean moonMusic = true;
        /** How loud the tune is that an open shop plays, 0 to 1, under the game's own Jukebox/Note Blocks slider. 0: no tunes. */
        public double shopMusicVolume = 0.6;
        /** Stars and emeralds shown in the bottom left corner. Read on each player's own computer. */
        public boolean hudTracker = true;
        /** The brief flash of light on screen when a power-up goes off. Read on each player's own computer. */
        public boolean screenFlash = true;
        /**
         * Replace any of the mod's own sounds: key -> sound id, e.g. "powerup_shockwave": "minecraft:entity.generic.explode".
         * Keys: powerup_shockwave, powerup_full_ammo, powerup_double, powerup_one_shot, powerup_medic, powerup_drop,
         * perk_buy, star_buy, workshop_buy, box_open, revive.
         */
        public LinkedHashMap<String, String> sounds = new LinkedHashMap<>();
        /** Players do not shove each other aside (they stand in each other on the one block). Monsters still shove. */
        public boolean teammatesDontPush = true;
        /** Animals and helpers that walk off the island are put back on it. */
        public boolean rescueAnimals = true;
        /** Internal: which built-in phases/shop these config files have been brought up to. */
        public int configVersion = 0;
        /**
         * 0.74.0: the names of the destinations that ship with the mod and have been offered to zones.json already. A
         * new one is added to its zone once, on the first start after an update; one you take out stays out.
         */
        public List<String> offeredDestinations = new ArrayList<>();

        // --- nights
        public int nightStartTime = 13000;
        /**
         * How players bring the night on early, before dusk: "amulet" (someone uses a Moon Amulet, sold by some of the
         * island peddlers; beds and /nb ready only say so) or "vote" (beds, /nb ready and the menu's Ready for Nightfall
         * count as votes, and night falls once nightVoteShare of the players have voted). Night still comes at dusk
         * either way, and a Moon Amulet someone already has still works under "vote".
         */
        public String nightfall = "amulet";
        // --- the Gunsmith (TaCZ attachments)
        /** The Gunsmith machine sells attachments, and Attachment Cases drop. */
        public boolean gunsmith = true;
        /** Attachment prices in emeralds and the night each opens on: the first entry whose match the attachment's id contains. */
        public List<AttachmentPrice> attachmentPrices = Defaults.attachmentPrices();
        /** 0.114.0: a loose attachment sells back to the Gunsmith for this share of its price (at least 1 emerald). */
        public double attachmentSellShare = 0.5;
        /** Attachments never sold or found (ids). Explosive and incendiary rounds by default. */
        public List<String> attachmentBanned = new ArrayList<>(List.of("tacz:ammo_mod_he", "tacz:ammo_mod_i"));
        /** The chance a special drops an Attachment Case, and a boss. */
        public double attachmentCaseSpecialChance = 0.12;
        public double attachmentCaseBossChance = 1.0;
        /** Under nightfall "vote": the share of players (spectators aside) whose votes bring the night. 1.0 is everyone, 0.5 half. */
        public double nightVoteShare = 1.0;
        /** Time of day the morning starts at after a night (vanilla dawn is 0). 4000 makes the day about 7.5 minutes. */
        public int dayStartTime = 4000;
        public boolean freezeNightUntilCleared = true;
        /**
         * Gnomlings (0.186.0): little gnomes that come out on grassy ground in the day and leave in puffs of smoke as night
         * comes. gnomes: whether they come at all. gnomeMax: most about at once; gnomeGroupMax: most near one player;
         * gnomeSpawnChance: the chance, every 5 seconds for each player, that a group turns up. gnomeGiftChance: the chance
         * one leaves a gift (berries, rarely an emerald) when a player comes close. gnomeDuskSeconds: how long before
         * nightfall they start leaving. gnomeScares: whether one beside a player leaps at their face as it goes (no harm,
         * once a night at most); gnomeScareChance: how often it does; gnomeScareRange: how close counts as beside (blocks);
         * gnomeWarnTicks: how long its eyes glow red first, the time there is to step away (20 = a second).
         */
        public boolean gnomes = true;
        public int gnomeMax = 12, gnomeGroupMax = 4;
        public double gnomeSpawnChance = 0.35, gnomeGiftChance = 0.6;
        public int gnomeDuskSeconds = 25;
        public boolean gnomeScares = true;
        public double gnomeScareChance = 1.0, gnomeScareRange = 3.0;
        public int gnomeWarnTicks = 40;
        /**
         * Relic pets (0.190.0), on the Relic Shrine's Pets page. relicPets: whether there are any. petDogStars, petHandStars, petMothStars,
         * petHenStars, petShepherdStars, petPitBullStars:
         * what each costs, once, for good. petCallCost: emeralds to call one, each run. petHealth: how much it can take; one
         * that dies can be called again the next morning. petDogRange: how far from its owner the Blind Dog smells a special
         * monster or boss; petHandRange: how far from its owner the Hand goes for what lies about (blocks).
         * petMothRange: how far from its owner the Lantern Moth flies to somebody who is down, or a powerup. petHenEggSeconds:
         * the Pallid Hen lays an egg after this long, or up to twice this long.
         */
        public boolean relicPets = true;
        public int petDogStars = 30, petHandStars = 30, petMothStars = 30, petHenStars = 30, petShepherdStars = 30, petPitBullStars = 30, petCallCost = 25, petHealth = 30, petHenEggSeconds = 300;
        public double petDogRange = 48, petHandRange = 24, petMothRange = 40;
        public boolean skipToDawnOnClear = true;
        public int baseMobs = 6;
        /** 0.128.0: 3 (was 2.5), part of making the game about twice as hard once players are kitted out. */
        public double mobsPerRound = 3.0;
        /** Extra mobs per additional player, as a fraction of the solo count. */
        public double extraPlayerMult = 0.6;
        public int maxAliveBase = 4;
        /** 0.139.0: 3 (was 2) and a cap of 40 (was 28): a measured maxed player never saw more than 13 at once. */
        public int maxAlivePerRound = 3;
        public int maxAlivePerPlayer = 3;
        public int maxAliveCap = 40;
        /**
         * 0.139.0: how much faster monsters arrive each night (0.08 = 8% a night), up to spawnRateMax times night 1's
         * pace. Measured before this, nights were paced by arrivals, not firepower: the gun waited for its next target.
         */
        public double spawnRatePerRound = 0.08;
        public double spawnRateMax = 3.0;
        /**
         * 0.105.0, for each player after the first: how much faster the monsters come in, how many more there may be at
         * once whatever the night, and how much more health the ordinary ones have (bosses: half again, as before).
         */
        public double spawnRatePerPlayer = 0.8;
        public int maxAliveCapPerPlayer = 6;
        public double healthPerPlayer = 0.25;
        /**
         * Blood moon (0.105.0): a Moon Amulet used at night. The night's monsters over again on top of what is left
         * (bloodMoonCount), bloodMoonBosses bosses, bloodMoonSpecials times the specials, twice as fast; kills pay
         * bloodMoonPay times as much. One more amulet calls the Coil to the ground its user stands on (coilAmulet).
         */
        public boolean bloodMoon = true;
        public double bloodMoonCount = 1.0;
        public int bloodMoonBosses = 1;
        public double bloodMoonSpecials = 2.5;
        public double bloodMoonPay = 1.5;
        public boolean coilAmulet = true;
        /**
         * The heat map of what players build (0.105.0). heatBlocks: about how many blocks make a place count as built up.
         * heatSpawnPull: how strongly monsters come in near it. heatMonsters: how many more Bombers and Coffinwrights
         * come for somebody dug in. devourHeat: how much likelier the Coil is to pick it. 0 turns each off.
         */
        public int heatBlocks = 90;
        public double heatSpawnPull = 3.0;
        public double heatMonsters = 2.0;
        public double devourHeat = 8.0;
        /**
         * 0.128.0: monsters' health and hit grow this much each night (were 0.10 and 0.03). Measured: a player's
         * damage per second goes from about 64 (the starting M1911) to 400-500 (a top rifle or the minigun at Amplifier
         * level 3 with Deadeye) by about night 15 - some 8 times - while +10% a night made monsters only 2.4 times as
         * tough, so the game got easier the longer it went. With +22% they are 4.1 times as tough on night 15 and keep
         * climbing after players stop getting stronger. With 3 more monsters a night that is about 1.5 times the
         * work of before on night 5, twice on night 15, and more after.
         */
        public double healthPerRound = 0.22;
        /**
         * 0.128.0, off from 0.129.0: true scales Eclipse weapons' blasts, grenades, sentries and traps up as monsters get
         * tougher. Off, weapons and tools only get stronger through perks and upgrades: players keep up by playing
         * well, and a run that is not won gets harder until it is lost.
         */
        public boolean toolsKeepUp = false;
        /**
         * The run is won when the guardian of every zone's main structure has been beaten (0.130.0: the Tollkeeper, the
         * Sexton, the Old Gardener and the Furnace Master - the key holders; 0.129.0 counted the wave bosses instead,
         * which are mini-bosses that come again and again). It ends at the dawn after the last one falls.
         * winStars: stars each player gets for the win. false: runs only end in a loss.
         */
        public boolean winOnAllBosses = true;
        public int winStars = 25;
        /**
         * 0.157.0 (Ferryman): once a guardian is beaten the Ferryman comes at nightfall on odd nights, until dawn. When
         * every player who is up stands in his boat for ferryVoteSeconds, the run ends as a win and he pays each player
         * ferryStarsPerKey stars for every key after the first and ferryStarsPerNight for every night survived since the
         * first guardian fell. With the Ferryman on, beating the last guardian no longer wins the run by itself.
         */
        public boolean ferryman = true;
        public int ferryStarsPerKey = 6;
        public int ferryStarsPerNight = 1;
        public int ferryVoteSeconds = 10;
        /**
         * 0.157.0 (Gullet): with the Ferryman on, once the team has coilKeys keys a blade of the Coil's falls beside the
         * block on even nights; everyone up round it for coilVoteSeconds goes down to fight the Coil. Its health is
         * coilHealth, and coilHealthPerPlayer more of it for each player after the first. Killing it wins the run with
         * coilWinStars each; losing gives half of what the Ferryman would have paid, and the run is lost.
         * coilStareDamage a half-second while it can see you, coilBiteSeconds to get off a marked island, coilBiteDamage
         * to anyone still on it, coilMouthSeconds for its teeth to close and coilCrushDamage to anyone near when they do,
         * at most coilMonstersMax monsters off its spines at once, and coilMusic its fight's music: "coil" is its own,
         * which changes with its three stages; any other pool of music_cast.json (guardian_furnace) plays all through.
         */
        public boolean coilFight = true;
        public int coilKeys = 5;   // 0.172.0: five, with the Crypt
        public int coilVoteSeconds = 10;
        public int coilWinStars = 75;
        public double coilHealth = 3000;
        public double coilHealthPerPlayer = 0.6;
        public double coilStareDamage = 1.0;
        public int coilBiteSeconds = 12;
        public double coilBiteDamage = 10;
        public int coilMouthSeconds = 30;
        public double coilCrushDamage = 14;
        public int coilMonstersMax = 4;
        public String coilMusic = "coil";
        /** 0.182.0: the Coil's hit boxes, once an op has moved them (/nb coil adjust); none: Gullet.BOXES. */
        public float[] coilHitBoxes;
        /**
         * Prestige (0.142.0, Looks): every so many stars earned, a player may choose a hat, a cape, a trail, a weapon
         * glow or an outfit at the Relic Shrine, for good. The stars stay theirs. 0: off.
         */
        public int prestigeStars = 100;
        /** Draw what players wear from their prestiges. Read on each player's own computer. */
        public boolean looks = true;
        public double damagePerRound = 0.05;
        /** 0.118.0: every monster is this much faster each night, up to speedRoundMax, but never faster than a player sprints. */
        public double speedPerRound = 0.01;
        public double speedRoundMax = 0.15;
        /**
         * 0.118.0: a kind of monster never met in this run is certain to come on its first night (this many a night at
         * most; the rest the night after), and newKindsCard names them at nightfall. 0: left to chance, as before.
         */
        public int newKindsPerNight = 3;
        public boolean newKindsCard = true;
        /** 0.118.0: Hallow Lamps a boss drops, and how many blocks round one no monster appears in. 0 turns each off. */
        public int bossLamps = 1;
        /**
         * 0.154.0, dismemberment (Limbs): "full", "light" (limbs come off, no blood and no bone) or "off" (nothing
         * comes off). The server's setting decides whether limbs come off, each player's own how it looks.
         */
        public String gore = "full";
        /** Which monsters come apart (entity ids). */
        public List<String> limbMobs = new ArrayList<>(List.of("minecraft:zombie", "minecraft:husk", "minecraft:drowned", "nightblock:risen", "nightblock:hollow",
                "minecraft:skeleton", "minecraft:stray", "nightblock:rattler", "nightblock:gravebow", "nightblock:brute", "nightblock:bomber", "nightblock:rotgut",
                "nightblock:night_hound", "nightblock:leaper", "minecraft:vindicator", "minecraft:pillager", "minecraft:witch"));
        /** 0.165.0: how wide the acid is that runs out of a torn Rotgut (1 as designed, 0 none). */
        public double rotgutLeak = 1.0;
        /** The share of its health an arm or a leg must take before it comes off (a shotgun's pellets count 2.2 times, a heavy knife swing 2.5, a pistol or SMG 0.7). */
        public double limbArmShare = 0.45;
        public double limbLegShare = 0.55;
        /** 0.167.0: the same for each leg of a hound, and each pair of a Leaper's. */
        public double limbBeastShare = 0.3;
        /** How much weaker each lost arm makes its blows, and how much of its speed a crawler loses. */
        public double limbArmWeakens = 0.35;
        public double limbCrawlSlow = 0.35;
        /** A monster on the ground, or without its head, dies by itself after this long. */
        public int limbBleedSeconds = 20;
        /** The chance that a monster whose head comes off stays up, blind. */
        public double limbHeadlessChance = 0.12;
        public double lampRadius = 8.0;
        public int spawnIntervalTicks = 30;
        public int spawnRadius = 24;
        /** No monster appears nearer than this to any player (7 before 0.114.0). */
        public int minSpawnDistance = 12;
        /**
         * Road arrivals (0.61.0): on the grid, this share of the night's monsters come in at the far end of a road -
         * an arm that runs off into empty sky or up to a zone's gate - between roadArrivalMin and roadArrivalMax
         * blocks from a player, and walk in along it. The rest arrive as before. One left far behind comes back down
         * a road too; one stuck still turns up near its player, so a road nobody bridged cannot stall the night.
         * 0: no road arrivals.
         */
        public double roadArrivalShare = 0.7;
        public int roadArrivalMin = 12;
        public int roadArrivalMax = 40;
        /**
         * 0.70.1: while a player is inside a destination, this share of the monsters sent for them come in at its
         * "ambush" markers (at least minSpawnDistance from every player). Its "spawn" markers work like road ends.
         * 0: no ambushes.
         */
        public double destinationAmbushShare = 0.5;
        /**
         * Barricades (0.63.0): this share of the road arms that run off into empty sky get a frame across them,
         * verge to verge, boarded up with six planks. A monster pulls a plank off every barricadeTearTicks (a crowd up to
         * twice as fast); it opens when the last is gone. Bullets go through. F or right-click on any part of it nails a
         * plank back (barricadeBoardCost emeralds), sneak + right-click pulls one off. A barricade comes down when the map grows on past it. 0: none.
         */
        public double barricadeChance = 0.5;
        public int barricadeTearTicks = 40;
        public int barricadeBoardCost = 1;
        public int bossEvery = 5;
        /** Pack nights: only "pack" mobs, in a rush, and everyone gets full ammo for surviving. 0 turns them off. */
        public int packNightFirst = 3;
        public int packNightEvery = 4;
        public double packNightCountMult = 0.8;
        public boolean packNightFullAmmo = true;
        /** Special mob behaviours (see "ability" in mobs.json). */
        public boolean specialHints = true;
        public double bomberTriggerRange = 2.5;
        public int bomberFuseTicks = 30;
        public double bomberRadius = 4.0;
        public double bomberDamage = 10.0;
        public double bomberMobDamageMult = 3.6;
        /**
         * 0.64.0: a Bomber's blast tears out blocks the players placed within bomberBlockRadius (never the islands,
         * roads, machines or barricades), and with bomberWallFuse one stuck clawing at a players' wall lights its fuse
         * there. 0: Bombers break no blocks.
         */
        public double bomberBlockRadius = 3.0;
        /**
         * 0.112.0: the blast works like TNT's: rays go out from it and each block they pass through weakens them by
         * its blast resistance (wood a little, stone a lot, obsidian stops them), so strong blocks hold and shield
         * what is behind them. Island blocks never break but still soak up the blast. TNT's power is 4; a Bomber's
         * is stronger but goes no further than bomberBlockRadius.
         */
        public double bomberBlastPower = 6.0;
        public boolean bomberWallFuse = true;
        public int wailerIntervalTicks = 160;
        public double wailerRadius = 10.0;
        public int wailerBuffTicks = 120;
        public double armoredReduction = 0.7;
        public double armoredPoolMult = 1.5;
        public int callerIntervalTicks = 200;
        public int callerMinionsPerCall = 2;
        public int callerMaxMinions = 4;
        public double callerMinionHealth = 0.6;
        public int bileCloudTicks = 120;
        public float bileCloudRadius = 3.0F;
        public int pounceIntervalTicks = 70;
        public double pounceMinRange = 4.0;
        public double pounceMaxRange = 12.0;
        /**
         * The Spitter (0.118.0): every spitIntervalTicks, from spitMinRange to spitMaxRange blocks off, it swells for
         * spitWindupTicks and lobs a glob at where its target stands. The puddle is gooRadius wide each way, lies for
         * gooTicks, slows players (gooSlow: Slowness 1, 2...) and takes gooDamage a second; the glob itself gooHitDamage.
         */
        public int spitIntervalTicks = 110;
        public int spitWindupTicks = 20;
        public double spitMinRange = 4.0, spitMaxRange = 16.0;
        public double gooRadius = 2.3;
        public int gooTicks = 160;
        public int gooSlow = 2;
        public double gooDamage = 1.0, gooHitDamage = 2.0;
        public int gooMaxPuddles = 8;
        /** The Broodmother (0.118.0): how many Broodlings burst out of her, and their share of a zombie's health. */
        public int broodCount = 6;
        public double broodHealth = 0.35, broodDamage = 0.6;
        /**
         * The Lanternjaw (0.118.0): from up to beamRange blocks off it follows its target with a thin light for
         * beamWindupTicks, holds the line still for half a second, and burns along it. Walls stop it.
         */
        public int beamIntervalTicks = 130;
        public int beamWindupTicks = 40;
        public double beamRange = 24.0, beamDamage = 6.0, beamWidth = 0.7;
        /** The bone archers (0.118.0): damage an arrow does, how badly a Rattler aims, and a Gravebow's fan (arrows, degrees apart). */
        public double rattlerDamage = 2.5, rattlerSpread = 14.0;
        public double gravebowDamage = 4.0, gravebowSpread = 11.0;
        public int gravebowArrows = 3;
        /**
         * Eyeball Bats (0.137.0): how many fly in a cluster (batsPerPlayer more for each further player), the health of each
         * (the same every night), how fast they fly (blocks a tick), the ticks between one bat's slams and how long it draws
         * itself up for one. batMachineRange: how far off they notice Sentry Guns and wardens; batMachineDamage: how many
         * times harder they hit those than a player.
         */
        public int batsMin = 8, batsMax = 12, batsPerPlayer = 2;
        public double batHealth = 3.0;
        public double batSpeed = 0.26;
        public int batStrikeTicks = 30;
        public int batWindupTicks = 9;
        public double batMachineRange = 40;
        public double batMachineDamage = 4.0;
        /**
         * The Pallbearer (0.143.0, Carrier): from this night on, a player who has stayed carrierPerchSeconds on something
         * they built that nothing can walk to is sent one, carrying carrierLoadMin to carrierLoadMax (3 at most) of the
         * night's ordinary monsters. At most carrierMax at once (one for its first six nights; 0: never), one every
         * carrierEverySeconds. It lets nobody down nearer than carrierClear blocks to a player.
         */
        public int carrierFromNight = 8, carrierMax = 2, carrierLoadMin = 2, carrierLoadMax = 3;
        public int carrierPerchSeconds = 20, carrierEverySeconds = 50;
        public double carrierHealth = 45.0, carrierSpeed = 0.17, carrierClear = 4.0;
        public int carrierEmeralds = 4;
        /**
         * Spitters and Lanternjaws against Sentry Guns and wardens (0.138.0): how far off they pick one out (0: they only go
         * for players), how near a player must come to draw them off it, and at what part of their range they stop. A burn
         * takes beamMachineDamage; a glob gooMachineHit, its puddle gooMachineDamage a second, and a Sentry Gun in goo waits
         * gooSentrySlow times as long between shots.
         */
        public double siegeRange = 28, siegePlayerNear = 6, siegeHold = 0.8;
        public double beamMachineDamage = 20;
        public double gooMachineHit = 4, gooMachineDamage = 3, gooSentrySlow = 2;
        /** Internal: which built-in mob list this mobs.json has been brought up to. */
        public int mobsVersion = 0;
        public int slamIntervalTicks = 140;
        public int slamWindupTicks = 25;
        public double slamRadius = 4.5;
        public double slamDamage = 6.0;
        public double slamKnockback = 1.1;
        /**
         * Movement (docs/movement.md). A night monster's hit is a swing first: it lands this many ticks after the
         * monster reaches you (20 is a second), and only if you are then no further off than you were plus swingGrace
         * blocks - so a hit can be side-stepped or run from, and standing still always gets you hit. 0: hits land at once.
         */
        public int swingWindupTicks = 8;
        public double swingGrace = 0.75;
        /** Monsters swinging at a helped player take this many ticks longer per assist level. */
        public double assistSwingTicksPerLevel = 2.0;
        /**
         * No ordinary hit takes more than its role's share of a player's health (planCommonMaxHit, planSpecialMaxHit,
         * planBossMaxHit, growing with damagePerRound), whatever the monster is carrying. Slams and blasts are not hits.
         */
        public boolean hitCap = true;
        /** A Wailer's scream never makes a monster faster than this many blocks a second (a player sprints at 5.6). */
        public double wailerMaxPace = 5.0;
        /** A monster turns to another player who is this many times the better catch (nearer, less helped). 0: never. */
        public double retargetAdvantage = 1.6;
        /** A monster left more than this many blocks behind its player turns up near them again after a few seconds. 0: never. */
        public int farRespawnDistance = 40;
        /** How often a spawn is a special rather than a common monster (when one is allowed). */
        public double specialShare = 0.20;
        public double specialSharePerNight = 0.01;
        public double specialShareMax = 0.40;
        /** Monsters from other mods are added to the roster by themselves, placed by their own numbers (see below). */
        public boolean autoAddModMonsters = true;
        /** Never added automatically: entity ids, or "modid:*" for a whole mod. */
        public List<String> importSkip = Defaults.importSkip();
        /** A player's damage per second on night n is taken as planFirepowerBase + planFirepowerPerNight * (n - 1). */
        public double planFirepowerBase = 14.0;
        public double planFirepowerPerNight = 6.0;
        /** Seconds of shooting a monster may take on the night it first appears, by role. */
        public double planCommonSeconds = 2.0;
        public double planSpecialSeconds = 5.0;
        public double planBossSeconds = 15.0;
        public int planCommonMaxNight = 6;
        public int planSpecialMaxNight = 16;
        public int planBossMaxNight = 15;
        /** The hardest hit allowed on that first night, by role (a player has 20 health). */
        public double planCommonMaxHit = 5.0;
        public double planSpecialMaxHit = 7.0;
        public double planBossMaxHit = 9.0;
        public double planMaxSpeed = 0.34;
        /** How much of a monster's armour counts (bullets partly ignore armour). */
        public double planArmorWeight = 0.6;
        /** With other mods' monsters on the roster: how often a spawn is one of theirs rather than a built-in one. */
        public double modMonsterShare = 0.5;
        /** Defences (the bench's Defences page; the list itself is shop.json). */
        public int maxGuards = 3;
        /** Sentry Guns each player may have standing at once (0.37.0: per player, was for the whole server). */
        public int maxSentries = 3;
        public double sentryDamage = 4.0;
        /**
         * Sentry Guns hit harder each night, up to sentryDamageMax (0.37.0), so late hordes need the players too and
         * three Sentries cannot hold a night alone.
         */
        public double sentryDamagePerNight = 0.0;
        /** 0.42.0: back up from 9 - Sentries now need ammo and repairs, and monsters go for them. 0: no limit. */
        public double sentryDamageMax = 16.0;
        public int sentryIntervalTicks = 10;
        public double sentryRange = 14.0;
        /**
         * Upkeep (0.42.0). A Sentry carries sentryAmmo shots (sentryAmmoPerDrum more per Bigger Drum level) and stops
         * when it runs dry. Right-click it holding emeralds to refill it (sentryRefillCost for a full drum, less for a
         * part-empty one), or holding iron ingots to mend sentryRepairPerIngot health each; empty-handed opens its panel.
         */
        public double sentryHealth = 120.0;
        /**
         * 0.140.0: Armour Plating, the Sentry's sixth upgrade: +sentryPlatingPerLevel health a level, at these prices.
         * A torn-down Sentry leaves its wreck in its owner's pockets (sentryWrecks), upgrades and all: setting it down
         * again costs sentryRebuildCost, and it comes back empty and nearly broken, to be mended and refilled.
         */
        public double sentryPlatingPerLevel = 60.0;
        public List<Integer> sentryPlatingCosts = new ArrayList<>(List.of(40, 80, 120));
        public boolean sentryWrecks = true;
        public int sentryRebuildCost = 25;
        public int sentryAmmo = 200;
        public int sentryAmmoPerDrum = 150;
        public int sentryRefillCost = 8;
        public int sentryRepairCost = 6;
        public double sentryRepairPerIngot = 15.0;
        /**
         * While it fires, every sentryDrawTicks it draws up to sentryDrawCount monsters within sentryDrawRadius onto
         * itself (bosses never), for sentryDrawSeconds. Left alone, a Sentry gets torn down. 0: monsters ignore them.
         */
        public int sentryDrawCount = 2;
        public double sentryDrawRadius = 8.0;
        public int sentryDrawTicks = 40;
        public int sentryDrawSeconds = 6;
        /**
         * Upgrades bought at the Sentry's panel, each up to sentryUpgradeCosts.size() levels: Long Barrel (+sentryRangePerLevel
         * range), Quick Feed (sentryIntervalPerLevel fewer ticks between shots), Frost Rounds (hits slow the monster for
         * sentryFrostTicksPerLevel ticks a level), Bigger Drum (+sentryAmmoPerDrum shots). Packing a Sentry up keeps them.
         */
        public List<Integer> sentryUpgradeCosts = new ArrayList<>(List.of(30, 60));
        /**
         * 0.129.0: Heavy Rounds, the Sentry's fifth upgrade: +sentryDamagePerLevel damage a level, at these prices. It
         * took the place of Sentries growing stronger by themselves every night (sentryDamagePerNight, now 0).
         */
        public List<Integer> sentryHeavyCosts = new ArrayList<>(List.of(40, 80, 140));
        public double sentryDamagePerLevel = 4.0;
        public double sentryRangePerLevel = 4.0;
        public int sentryIntervalPerLevel = 2;
        public int sentryFrostTicksPerLevel = 30;
        /**
         * 0.139.0: the three kinds of Sentry Gun, in this order: Rattler (quick, light shots that pick the next target
         * at once), Thumper (slow, heavy shots that go through armour and shove), Lobber (a mortar: long range, a dead
         * zone close in, splash damage, and it blows up soil). Each scales the shared Sentry numbers above, so
         * on one plain target they all do about the same damage a second. See SentryKind.
         */
        public List<SentryKind> sentryKinds = Defaults.sentryKinds();
        /** Lobber shells: blocks within this of where one lands are blown up if they are soil (see lobberBlocks). */
        public double lobberBlockRadius = 1.6;
        /** 0.140.0: wood a Lobber shell lands on (logs, planks, wooden stairs, slabs, fences) is burnt to charred wood. */
        public boolean lobberCharsWood = true;

        /*
         * 0.140.0: guardian arenas (Arena; a structure's "arena" says which). The fight starts when someone walks through
         * the mist at the arena's mouth, by day only (not within arenaNightMargin seconds of nightfall, and the night waits
         * while a fight is on). Anyone may walk in to help; the mist only keeps people from leaving. If everyone inside
         * is down, the team falls back: all wake at the mist with arenaRetreatHealth, and the guardian is whole again.
         * Its health grows by arenaHealthPerPlayer for each player at the start beyond the first.
         */
        public boolean arenas = true;
        public double arenaHealthPerPlayer = 0.6;
        /**
         * 0.181.0: guard breaks. The guardian's bar comes in thirds; at two thirds and one third he guards (nothing hurts
         * him) until the arena's job is done, which breaks the guard and staggers him for arenaStaggerSeconds, when hits
         * count arenaStaggerMult. The room's half-health change comes at the first break, a last change at the second.
         * false: the old fights (one change at half health, no guard).
         */
        public boolean arenaGuards = true;
        public int arenaStaggerSeconds = 6;
        public double arenaStaggerMult = 2.0;
        /** While he guards, his helpers come this often. */
        public int arenaGuardHelperSeconds = 6;
        /** His hits on players count this much (they are no longer capped like a night monster's). */
        public double arenaDamageMult = 1.5;
        /**
         * The order guardians are fought in: each one beaten before makes the next have arenaOrderHealthStep more health,
         * for at most arenaOrderHealthSteps of them. From the third on his hits count arenaOrderDamageMult more too, and
         * his helpers come in twos; from the second on his moves come in pairs from the middle third; from the fourth on
         * his warnings are shorter from the middle third.
         */
        public double arenaOrderHealthStep = 0.2;
        public int arenaOrderHealthSteps = 2;
        public double arenaOrderDamageMult = 1.2;
        public int arenaNightMargin = 60;
        public float arenaRetreatHealth = 6;
        /** The guardian picks someone else to go after this often, so everyone gets a turn. */
        public int arenaRetargetSeconds = 12;
        /** A toll bell turns the Tollkeeper towards it; while he goes, hits on him count this much more. Each bell rings once in so long. */
        public double arenaLuredDamageMult = 1.5;
        public int arenaBellSeconds = 20;
        /** His helpers: one or two now and then (more often after half health), never more than so many at once, and what each pays. */
        public int arenaHelperSeconds = 14;
        public int arenaHelperSecondsPhaseTwo = 9;
        public int arenaHelperMax = 3;
        public int arenaHelperEmeralds = 2;
        /** After half health the bridge's edges crumble away, a stretch at a time, with cracks a couple of seconds before. */
        public boolean arenaCrumble = true;
        /** After half health the guardian's music plays this much faster and higher. */
        public float arenaPhaseTwoPitch = 1.12F;
        /** The Tollkeeper's moves: the chain sweep, the pole slam (and how wide its ring is), and the charge (how far, how fast). */
        public double tollSweepDamage = 6;
        public double tollSlamDamage = 9;
        public double tollSlamRadius = 3.5;
        public double tollChargeDamage = 8;
        public double tollChargeLength = 14;
        public double tollChargeSpeed = 0.8;
        /**
         * 0.181.0, the Tollkeeper finished. Winded after a charge his toll box hangs open for tollWindedTicks more: hits on
         * it from in front count tollWeakMult. While he guards, both toll bells must ring within tollBellWindow seconds of
         * each other (tollBellWindowSecond the second time). From the middle third the toll comes due now and then: a gold
         * ring on someone for a few seconds, then tollDueDamage for every player in the fight, shared out among whoever is
         * inside it. Shooting the toll gate's counterweight drops its striped pole: tollPoleDamage to players under it,
         * tollPoleShare of his health and tollPoleStagger seconds' stagger to him; it is raised again after
         * tollPoleRearmSeconds. Coin-Bearers walk to him with his toll every tollBearerSeconds: one that reaches him heals
         * him tollBearerHeal of his health. In the last third the bridge breaks in two places and he leaps the gaps,
         * coming down for tollLeapDamage.
         */
        public int tollWindedTicks = 30;
        public double tollWeakMult = 2.5;
        public int tollBellWindow = 10;
        public int tollBellWindowSecond = 8;
        public double tollDueDamage = 5;
        public double tollDueRadius = 3.0;
        public int tollDueSeconds = 25;
        public double tollPoleDamage = 6;
        public double tollPoleShare = 0.05;
        public int tollPoleStagger = 3;
        public int tollPoleRearmSeconds = 25;
        public int tollBearerSeconds = 18;
        public double tollBearerHeal = 0.06;
        public double tollLeapDamage = 9;
        /**
         * 0.141.0: the Sexton's moves in the Sunken Nave: the spade sweep, the grave light (how far it reaches, how fast
         * it rolls along its lane, in blocks a tick) and the bell he cuts down at half health (on anyone still under it).
         * All four candle stands lit hold his dead down for sextonCandleSeconds, and he cowers for sextonCowerSeconds.
         */
        public double sextonSpadeDamage = 6;
        public double sextonBeamDamage = 5;
        public double sextonBeamLength = 16;
        public double sextonBeamSpeed = 0.6;
        public double sextonBellDamage = 8;
        public int sextonCandleSeconds = 25;
        public int sextonCowerSeconds = 5;
        /**
         * 0.188.0, the Sexton finished. He swings his lantern like a censer every sextonSwingSeconds or so (three arcs of
         * sextonSwingDamage): it hangs open while he does and a moment after, and hits on it from in front count
         * sextonWeakMult. From the middle third a tether of his light takes hold of someone every sextonTetherSeconds:
         * sextonTetherDamage after three seconds unless something solid comes between, or they get sextonTetherLength
         * away. Once his guard has been broken, a candle lit burns only sextonGutterSeconds, so all four must be lit
         * within that. A chandelier shot pours burning wax: sextonWaxDamage to players under it, sextonWaxShare of his
         * health and sextonWaxStagger seconds' stagger to him; the pool is light for sextonPoolSeconds, and the chandelier
         * is ready again after sextonWaxRearmSeconds. A Snuffer comes for the lit candles every sextonSnufferSeconds. In
         * the last third hits on him count sextonDarkMult in the dark, sextonLitMult in candlelight.
         */
        public double sextonSwingDamage = 5;
        public int sextonSwingSeconds = 14;
        public double sextonWeakMult = 2.5;
        public double sextonTetherDamage = 9;
        public double sextonTetherLength = 16;
        public int sextonTetherSeconds = 22;
        public int sextonGutterSeconds = 22;
        public double sextonWaxDamage = 5;
        public double sextonWaxShare = 0.05;
        public int sextonWaxStagger = 3;
        public int sextonPoolSeconds = 14;
        public int sextonWaxRearmSeconds = 25;
        public int sextonSnufferSeconds = 16;
        public double sextonDarkMult = 0.5;
        public double sextonLitMult = 1.25;
        /**
         * 0.141.0: the Old Gardener's moves in the Root Hall: the rake sweep, coming up out of the roots (on whoever
         * stands where the ripple was), his spore clouds (each second in one, and how long one lingers), the roots that
         * grab and hold a player (for at most gardenerGrabSeconds, if nobody tears them away sooner), and in phase two the
         * tree's roots crawling across the floor (every gardenerRootSeconds, on whoever they reach). All three valves
         * running at once soak him for gardenerSoakSeconds (hits count for more); each runs for gardenerValveSeconds.
         */
        public double gardenerRakeDamage = 6;
        public double gardenerEmergeDamage = 7;
        public double gardenerSporeDamage = 2;
        public int gardenerSporeSeconds = 12;
        public int gardenerGrabSeconds = 5;
        public double gardenerRootDamage = 5;
        public int gardenerRootSeconds = 6;
        public int gardenerValveSeconds = 25;
        public int gardenerSoakSeconds = 5;
        /**
         * 0.188.0, the Old Gardener finished. The mushrooms on his shoulders swell before his spores: hits high on him then
         * count gardenerWeakMult, and gardenerBurstHits of them burst the lot on him (staggered gardenerBurstStagger
         * seconds, no spores). From the middle third a gold ring every gardenerShareSeconds or so: gardenerShareDamage for
         * every player in the fight, shared out among those inside. A shot crack in the roof breaks wide: rubble
         * (gardenerRubbleDamage to players under it, gardenerRubbleShare of his health and gardenerRubbleStagger seconds
         * to him), and pale light gardenerLightRadius wide, where no root grows, until the fight ends. A Root-Crawler
         * comes to choke a running valve every gardenerCrawlerSeconds. The second time he guards, roots are over the
         * valves: gardenerCoverHits shots or tugs clear one. In the last third the hall floods, and where he comes up a
         * wave runs out over the water for gardenerWaveDamage; the lit ground stays dry.
         */
        public double gardenerWeakMult = 2.5;
        public int gardenerBurstHits = 3;
        public int gardenerBurstStagger = 3;
        public double gardenerShareDamage = 5;
        public double gardenerShareRadius = 3.0;
        public int gardenerShareSeconds = 26;
        public double gardenerRubbleDamage = 6;
        public double gardenerRubbleShare = 0.05;
        public int gardenerRubbleStagger = 3;
        public double gardenerLightRadius = 4.0;
        public int gardenerCrawlerSeconds = 16;
        public int gardenerCoverHits = 4;
        public double gardenerWaveDamage = 5;
        /**
         * The Furnace Master (the Crucible, 0.141.0): his hammer slam, his thrown slag (furnaceSlagDamage, and he sets
         * you alight), the ladle he makes pour (furnacePourDamage, also when it falls into the pit at half health), and
         * in phase two how often he glows white-hot (every furnaceHotEverySeconds, for furnaceHotSeconds, scorching anyone
         * close for furnaceHotBurn a second). A channel in the floor fills every furnaceChannelSeconds
         * (furnaceChannelSecondsPhaseTwo after the ladle falls). Both valves shut at once cool the floor for
         * furnaceCoolSeconds and make him stagger for furnaceSteamSeconds (hits count for more); each valve stays shut
         * for furnaceValveSeconds.
         */
        public double furnaceHammerDamage = 7;
        public double furnaceSlagDamage = 4;
        public double furnacePourDamage = 8;
        public double furnaceHotBurn = 2;
        public int furnaceHotSeconds = 6;
        public int furnaceHotEverySeconds = 16;
        public int furnaceChannelSeconds = 8;
        public int furnaceChannelSecondsPhaseTwo = 5;
        public int furnaceValveSeconds = 20;
        public int furnaceCoolSeconds = 12;
        public int furnaceSteamSeconds = 5;
        /**
         * 0.188.0, the Furnace Master finished. After his slam the hammer sticks: hits from behind on the chimney on his back
         * count furnaceWeakMult. The forge beat: three blows, near, further, furthest, furnaceForgeDamage each. From the
         * middle third he comes for someone white-hot (every furnaceChaseEverySeconds or so, for furnaceChaseSeconds, at
         * furnaceChaseSpeed times his walk). A shot ladle comes down where it hangs: furnaceLadleShare of his health and
         * furnaceLadleStagger seconds if he is under it; hung again after furnaceLadleBackSeconds. A Stoker every
         * furnaceStokerSeconds: each coal brings the channels a second sooner (furnaceStokeMax at most) for a while. The
         * second time he guards one valve is out on the catwalk, where the pit spits every furnaceSpitSeconds.
         */
        public double furnaceWeakMult = 2.5;
        public double furnaceForgeDamage = 5;
        public int furnaceChaseSeconds = 5;
        public int furnaceChaseEverySeconds = 24;
        public double furnaceChaseSpeed = 1.75;
        public double furnaceLadleShare = 0.08;
        public int furnaceLadleStagger = 4;
        public int furnaceLadleBackSeconds = 22;
        public int furnaceStokerSeconds = 20;
        public int furnaceStokeMax = 4;
        public int furnaceSpitSeconds = 4;
        /**
         * Streams over the void (0.144.0, Streams): water or lava running over an island's edge falls at most
         * fluidFallLimit blocks and ends in spray, unless there is something to land on within fluidLandingRange
         * blocks below it there. 0 as the limit: falls for ever, as in vanilla.
         */
        public int fluidFallLimit = 8;
        /**
         * Hold to buy (0.153.0, Hold): how many ticks F (or right-click) must be held on a vending machine, the
         * Amplifier, the Hen House, the Mystery Box or a wall gun before it charges, so nothing is bought by accident.
         * 0: a press buys at once, as before.
         */
        public int holdToBuyTicks = 16;
        public int fluidLandingRange = 32;
        /**
         * The Bellringer (the Belfry, 0.141.0): his toll, his rope lash (it pulls you in), the small bells he brings down
         * (they stay bellFallenSeconds), and in phase two the great bell's toll every bellTollSeconds, its wave doing
         * bellWaveDamage to whoever it catches on the ground. A corner bell stays wrapped for bellWrapSeconds; all four
         * at once make him stagger for bellStaggerSeconds (hits count for more).
         */
        public double bellTollDamage = 6;
        public double bellLashDamage = 4;
        public double bellDropDamage = 5;
        public double bellWaveDamage = 4;
        public int bellFallenSeconds = 8;
        public int bellTollSeconds = 7;
        public int bellWrapSeconds = 25;
        public int bellStaggerSeconds = 5;
        /**
         * 0.188.0, the Bellringer finished. His blows land on a beat of bellBeat ticks, quicker by bellBeatFaster with each
         * third. His clapper swings out before he tolls: hits on it count bellWeakMult, and bellClapperHits of them stop the
         * toll. The skipping rope: bellRopeTurns passes, bellRopeDamage each. In the last guard the wrappings slip after
         * bellWrapSecondsLater (alone: bellWrapSecondsAlone). Small bells hang from rotten beams: one shot down on him takes
         * bellBeamShare of his health and staggers him bellBeamStagger seconds; it is hung again after bellBeamBackSeconds.
         * Ringers come every bellRingerSeconds. The knell (a gold ring, two players or more) every bellKnellSeconds.
         * In the last third he rings the fallen great bell every bellRingSeconds.
         */
        public int bellBeat = 26;
        public int bellBeatFaster = 3;
        public double bellWeakMult = 2.0;
        public int bellClapperHits = 3;
        public int bellRopeTurns = 5;
        public double bellRopeDamage = 3;
        public int bellWrapSecondsLater = 12;
        public int bellWrapSecondsAlone = 18;
        public double bellBeamShare = 0.05;
        public int bellBeamStagger = 2;
        public int bellBeamBackSeconds = 25;
        public int bellRingerSeconds = 20;
        public int bellKnellSeconds = 30;
        public double bellKnellDamage = 5;
        public int bellRingSeconds = 14;
        /**
         * The Grave Warden (the Grave Pit, 0.141.0): his hook sweep, shield bash and stamped headstones (they stay
         * wardenStoneSeconds). The cage holds him wardenCageSeconds (hits count for more), then needs
         * wardenCageRearmSeconds before it can drop again. In phase two a grave opens every wardenGraveSeconds
         * (wardenGraveDamage to whoever is on it) and stays open wardenGraveOpenSeconds.
         */
        public double wardenHookDamage = 6;
        public double wardenBashDamage = 5;
        public double wardenStoneDamage = 5;
        public double wardenGraveDamage = 3;
        public int wardenStoneSeconds = 10;
        public int wardenCageSeconds = 6;
        public int wardenCageRearmSeconds = 12;
        public int wardenGraveSeconds = 5;
        public int wardenGraveOpenSeconds = 6;
        /**
         * 0.188.0, the Grave Warden finished. His charge (every wardenRushSeconds, wardenRushDamage) runs wardenRushLength
         * blocks: into a headstone or a wall and he is dazed for wardenDazeSeconds, the lock at the back of his helm open
         * (hits on him from behind count wardenWeakMult). A gibbet shot down on him takes wardenGibbetShare of his health and
         * staggers him wardenGibbetStagger seconds; it hangs again after wardenGibbetBackSeconds. For the last guard both
         * levers must be pulled within wardenLeverSeconds. Keymen come every wardenKeymanSeconds. The gold ring (two players
         * or more) every wardenShareSeconds. In the last third, rows of headstones rise, and again after
         * wardenRowSeconds; outside them the dead take wardenOutsideDamage a second.
         */
        public int wardenRushSeconds = 13;
        public double wardenRushDamage = 6;
        public double wardenRushLength = 20;
        public double wardenDazeSeconds = 3.5;
        public double wardenWeakMult = 2.5;
        public double wardenGibbetShare = 0.06;
        public int wardenGibbetStagger = 3;
        public int wardenGibbetBackSeconds = 30;
        public int wardenLeverSeconds = 10;
        public int wardenKeymanSeconds = 22;
        public int wardenShareSeconds = 32;
        public double wardenShareDamage = 5;
        public int wardenRowSeconds = 35;
        public double wardenOutsideDamage = 2;
        /**
         * The blocks a Lobber shell blows up (0.140.0): soil only, by block id or "#" and a block tag. By default dirt
         * and everything like it (grass, podzol, mycelium, moss, mud, rooted dirt), sand, gravel, paths, farmland, clay
         * and soul sand and soil. Stone, wood, glass and everything built stay.
         */
        public List<String> lobberBlocks = new ArrayList<>(List.of("#minecraft:dirt", "#minecraft:sand", "minecraft:gravel",
                "minecraft:dirt_path", "minecraft:farmland", "minecraft:clay", "minecraft:soul_sand", "minecraft:soul_soil"));
        /** Never blown up: blocks this near a player, a Sentry or anything of Nightblock's own. 0 with lobberBlockRadius 0: no craters at all. */
        public double lobberSafeRadius = 3.0;
        /** Blown-up blocks drop as items (true) or are lost (false). */
        public boolean lobberBlockDrops = true;
        /**
         * Night traps (0.59.0): plates put on the floor that go off when a monster steps on them, then reset after a
         * cooldown in ticks. Each starts with trapUses uses. Right-click one holding emeralds to top it up
         * (trapUsesPerEmerald uses an emerald); sneak + right-click packs it up with what it has left.
         * Damage grows each night like the Sentry's, up to trapDamageMax. The Gnasher's spikes hit for the full
         * amount; the Rime and Cinder plates hit everything near them for less; the Arc jumps on to more monsters.
         */
        public int maxTraps = 8;
        public int trapUses = 30;
        public int trapUsesPerEmerald = 3;
        public double trapDamage = 5.0;
        public double trapDamagePerNight = 0.0;
        public double trapDamageMax = 15.0;
        public int gnasherCooldown = 50;
        public int rimeCooldown = 120;
        public int arcCooldown = 100;
        public int cinderCooldown = 90;
        public int arcJumps = 3;
        /**
         * Stonewarden (0.38.0, was the vanilla "Iron Guard"): holds its spot, punches, slams the ground every
         * stonewardenSlamTicks to throw back what is within stonewardenSlamRadius, and calls the monsters within
         * stonewardenTauntRadius onto itself. It fights monsters within stonewardenGuardRadius of its spot (or of the
         * player it follows). Health and armour apply to Stonewardens bought from then on.
         */
        public double stonewardenHealth = 150.0;
        public double stonewardenArmor = 10.0;
        public double stonewardenDamage = 8.0;
        public double stonewardenDamagePerNight = 0.6;
        public double stonewardenDamageMax = 16.0;
        public double stonewardenSlamDamage = 5.0;
        public double stonewardenSlamRadius = 3.5;
        public int stonewardenSlamTicks = 80;
        public double stonewardenTauntRadius = 8.0;
        public double stonewardenGuardRadius = 10.0;
        /**
         * Frostwarden (0.38.0, was the vanilla "Snow Sentry"): frost bolts every frostwardenBoltTicks at monsters within
         * frostwardenRange slow them (Slowness frostwardenSlowLevel for frostwardenSlowSeconds); every
         * frostwardenPulseTicks a chill slows everything within frostwardenPulseRadius a step more.
         */
        public double frostwardenHealth = 60.0;
        public double frostwardenBoltDamage = 2.0;
        public double frostwardenBoltDamagePerNight = 0.25;
        public double frostwardenBoltDamageMax = 6.0;
        public int frostwardenBoltTicks = 25;
        public double frostwardenRange = 14.0;
        public int frostwardenSlowSeconds = 4;
        public int frostwardenSlowLevel = 2;
        public int frostwardenPulseTicks = 100;
        public double frostwardenPulseRadius = 5.0;
        public double frostwardenPulseDamage = 1.0;
        /** Health both wardens get back each second while they have nothing to fight. */
        public double wardenRegenPerSecond = 0.5;
        /** Night Bones (0.39.0): the chance a Night Hound a player (or their Sentry) kills leaves one behind. */
        public double nightBoneDropChance = 0.06;
        /** The chance one bone tames a Night Hound at full health... */
        public double nightBoneTameChance = 0.25;
        /** ...plus up to this much more for a badly hurt one (half this at half health). */
        public double nightBoneHurtBonus = 0.5;
        /** Tamed Night Hounds each player may have at once; 0 turns taming off. */
        public int maxTamedHounds = 2;
        public double tamedHoundHealth = 30.0;
        public double tamedHoundDamage = 5.0;
        /** A tamed hound heals one point every this many seconds (0: only meat heals it). */
        public int tamedHoundRegenSeconds = 4;
        /** A tamed hound goes after night monsters this close to its owner. */
        public double tamedHoundGuardRange = 12.0;
        public boolean waveMobsDropLoot = false;
        public String nightStartSound = "minecraft:event.raid.horn";
        public String nightClearSound = "minecraft:ui.toast.challenge_complete";
        public String gameOverSound = "minecraft:entity.wither.death";

        // --- economy (emeralds are the in-run currency, shards the permanent one)
        public double emeraldMult = 1.0;
        /** When true every standing player is paid for every kill, so nobody is starved of emeralds. */
        public boolean sharedRewards = true;
        /**
         * 0.119.0: with sharedRewards, each kill's pay is split by the team's size, so a player earns about what a solo
         * player would: everyone gets 1 / (1 + extraPlayerMult x (players - 1)) of it - with the 60% more monsters an
         * extra player brings, about the same per night. Before, every player got all of it: four players earned 2.8
         * times a solo player's money each. false: the old way.
         */
        public boolean splitKillPay = true;
        public int mysteryCrateCost = 100;
        /** Emeralds paid for selling a weapon at the bench, per weapon tier. */
        public int weaponSellPerTier = 3;
        /** At most this many weapons in one of the block's loot chests. */
        public int maxWeaponsPerChest = 1;
        public int ammoRefillCost = 4;
        public int[] weaponTierCosts = {25, 50, 90};
        public double tierDamageBonus = 0.5;
        public double powerupChance = 0.04;
        public int powerupCooldownTicks = 400;
        public int powerupDurationTicks = 600;
        public int shardsPerNight = 1;
        /** Extra shards: one more for every N nights survived so far. */
        public int shardsNightDivisor = 3;
        public int shardsBossBonus = 3;

        // --- downs and revives
        public int reviveTicks = 60;
        /** Revive is hold-F (TaCZ's interact key; E, the inventory key, before 0.153.0). Turn this on to also allow sneaking at the marker. */
        public boolean reviveBySneaking = false;
        public boolean losePerksOnDown = false;

        // --- assist (hidden handicap), level 0..8
        public double assistDamageTakenPerLevel = 0.08;
        public double assistDamageDealtPerLevel = 0.10;
        public int assistRegenBaseTicks = 110;
        public int assistRegenTicksPerLevel = 12;
        public int assistVoidRescueLevel = 1;
        /** 0.187.0: from this assist level a fall by day brings the player home, unhurt; below it they climb back up like anyone. */
        public int assistFallHomeLevel = 4;
        public int assistFreeReviveLevel = 5;
        /** 0.172.0: from this assist level a faint light goes with the player in the dark, torch or not (HeldLight; 0: never). */
        public int assistGlowLevel = 4;
        /** How bright that glow is (a torch is 14). */
        public int assistGlowLight = 9;
        public double assistTargetBiasPerLevel = 0.35;
        /** The assist drifts around the slider value by itself. Everything below shapes that drift. */
        public boolean assistDynamic = true;
        public double assistFullHealthMult = 0.6;
        public double assistLowHealthMult = 1.5;
        public double assistDaytimeMult = 0.5;
        public double assistLastStandingMult = 1.5;
        public double assistPerTeammateDown = 0.15;
        public double assistSwarmBonusPerMob = 0.08;
        public double assistSwarmMaxBonus = 0.4;
        public double assistRecentDownMult = 1.25;
        public int assistRecentDownTicks = 2400;
        public double assistMinFactor = 0.4;
        public double assistMaxFactor = 2.0;
        /** How fast the assist moves toward its new value, per quarter second. Low = imperceptible. */
        public double assistEaseRate = 0.06;

        public LinkedHashMap<String, UpgradeDef> metaUpgrades = Defaults.metaUpgrades();
        public LinkedHashMap<String, PerkDef> perks = Defaults.perks();
        /**
         * 0.190.0, the Quickhands perk: the share of a reload's usual time it takes with the perk, for every gun and every
         * kind of reload (magazine, shell by shell). 0.6 = 40% faster. The hands' animation and the gun's own clock both
         * run at 1 / this, so they keep the timing against each other they have without the perk. Kept between 0.2 and 1.
         * A first guess, not tuned.
         * Change the perk's "desc" in "perks" with it.
         */
        public double quickhandsReloadTime = 0.6;
        /**
         * The same for a gun that reloads shell by shell (its reload script loads a round per loop, like the M870's):
         * 0.45 = 55% faster (user 2027-01-02: the shotgun wanted more than magazines). Also a first guess.
         */
        public double quickhandsShellReloadTime = 0.45;
    }

    /**
     * An Eclipse weapon: what the Eclipse Nexus makes of a gun from one of "boards". "gun" is a TaCZ gun id (Nightblock's
     * own Eclipse weapons ship in its jar: nightblock:glimmer_lance, nightblock:bubble_burster, nightblock:storm_singer).
     * "effect" is what each hit does as well: "starburst" (radius, fraction: part of the hit to every monster near it),
     * "bubble" (seconds: monsters float up helplessly, bosses are only slowed) or "chain" (jumps, radius, fraction:
     * lightning leaps from monster to monster). By shot or kill (WonderForms): "repeat" (damage, radius: the last round
     * fires the magazine's other shots again, this far), "backblast" (damage, radius, fraction: how much weaker it is at
     * the rim) and "supply" (fraction: a kill puts this part of a magazine into your other gun). By where the bullets go
     * (WonderShots): "seek" (radius: how far they look for monsters), "recall" (damage: of each pellet on its way back;
     * seconds: how long they lie waiting) and "stars" (damage: of a line, each half second; radius: how long a line may be;
     * jumps: how many stars at once; seconds: how long they burn).
     */
    public static class WonderDef {
        public String id = "";
        public String name = "";
        public String desc = "";
        /** A chat colour name for its name: gold, aqua, light_purple... */
        public String color = "gold";
        public String gun = "";
        public String fireMode = "SEMI";
        public int mag = 10;
        public int reserve = 80;
        public List<String> boards = new ArrayList<>();
        /** 0.101.0: the weapon ids it is made from. A gun named here becomes this, whatever its board. */
        public List<String> guns = new ArrayList<>();
        public String effect = "";
        /** 0.101.0: "repeat" - of each shot fired again; "backblast" - of the blast at arm's length. */
        public double damage = 0;
        public double radius = 3.0;
        public double fraction = 0.5;
        public int jumps = 3;
        public double seconds = 1.5;
        /** 0.140.0: which kind of moon trial tames it (rush, file, brute, surrounded, hiding, far, run, building); empty: its usual one. */
        public String trial = "";
    }

    public static class UpgradeDef {
        public String name = "";
        public String icon = "minecraft:nether_star";
        public String desc = "";
        public int maxLevel = 1;
        public int baseCost = 5;
        public double costGrowth = 1.6;

        public int cost(int currentLevel) {
            return (int) Math.max(1, Math.round(baseCost * Math.pow(costGrowth, currentLevel)));
        }
    }

    public static class PerkDef {
        public String name = "";
        public String icon = "minecraft:potion";
        public String desc = "";
        public int cost = 30;
    }

    public static class Weighted {
        public String id = "";
        public int weight = 10;
    }

    private static void lowerEmeralds(List<Loot> mine, List<Loot> defaults, int[] old) {
        if (old == null || mine == null) return;
        Loot nu = null;
        for (Loot l : defaults) if ("minecraft:emerald".equals(l.item)) nu = l;
        if (nu == null) return;
        for (Loot l : mine) {
            if ("minecraft:emerald".equals(l.item) && l.min == old[0] && l.max == old[1]) {
                l.min = nu.min;
                l.max = nu.max;
            }
        }
    }

    /**
     * 0.69.0: a destination - a place in a zone laid out like a game level, drawn top-down in Tiled
     * (config/nightblock/destinations/&lt;map&gt;.tmj; see the README). It takes one to four cells of the map, faces the road
     * it arrives on and always has at least two ways in. What it sells is rolled each time: a stall, one vending
     * machine, up to two weapon walls, or nothing, at the spots the map marks for them.
     */
    public static class DestinationDef {
        public String name = "";
        /** Said in chat when it arrives. */
        public String desc = "";
        /** The Tiled map, without .tmj. */
        public String map = "";
        /** Nights after its zone opened (the home zone: the night of the run) before it may come. */
        public int afterNight = 2;
        /** Odds of the shop being a stall, a vending machine, weapon walls, or none (they need not add up to 1). */
        public double[] shopOdds = {0.4, 0.25, 0.25, 0.1};
        /** The stall: keeper, goods, awning (its name is the destination's own). */
        public IslandDef stall;
        /** Machines a vending spot picks one of, e.g. nightblock:perk_vigor. */
        public List<String> vending = new ArrayList<>();
        /** Guns the weapon walls pick from (weapons.json ids). */
        public List<String> guns = new ArrayList<>();
        /** What a chest marked on the map holds. */
        public List<Loot> chestLoot = new ArrayList<>();
        /**
         * The map's materials as blocks, over the zone's own: ground, path, floor, rubble, water, rock, wall, hedge,
         * fence, lowwall. E.g. "hedge": "minecraft:azalea_leaves[persistent=true]".
         */
        public java.util.Map<String, String> palette = new java.util.LinkedHashMap<>();
        /**
         * 0.81.0: the odds of it arriving as one of its alternate builds (&lt;map&gt;~&lt;alt&gt;.nbt from the destination
         * workshop, e.g. burnt out) instead of its standing one. Nothing changes for a map without alternates.
         */
        public double altOdds = 0.35;
    }

    public static class Loot {
        public String item = "";
        /** Id from weapons.json; used instead of item when set. */
        public String weapon = "";
        public String nbt = "";
        public int min = 1;
        public int max = 1;
        public int weight = 10;
    }

    /** From night "night" the Coil feeds this often (settings "devourSteps"). */
    public static class DevourStep {
        public int night = 1;
        /** Nights between two feedings at least, and the chance at a dawn that may. */
        public int every = 3;
        public double chance = 0.5;

        public DevourStep() {}

        DevourStep(int night, int every, double chance) {
            this.night = night;
            this.every = every;
            this.chance = chance;
        }
    }

    /** What source blocks this far from the home block give (settings "sourceTierList"). */
    public static class SourceTier {
        /** Over the block, with what is left in it. */
        public String name = "";
        /** Blocks from the home block, straight across. */
        public int from = 0;
        /** Now and then it is a chest: from this phase of phases.json (0 is the first), once that phase's night has come. */
        public int chestPhase = 0;
        public List<Weighted> blocks = new ArrayList<>();
    }

    public static class Phase {
        public String name = "";
        /** Number of blocks mined before this phase begins. */
        public int start = 0;
        /** Nights that must be survived before this phase can begin, however fast the block is mined. */
        public int afterNight = 0;
        public double chestChance = 0.04;
        public double mobChance = 0.03;
        public List<Weighted> blocks = new ArrayList<>();
        public List<Weighted> mobs = new ArrayList<>();
        public List<Loot> chestLoot = new ArrayList<>();
        /** Guaranteed chest when the phase begins. */
        public List<Loot> milestoneLoot = new ArrayList<>();
    }

    public static class MobEntry {
        /** Any registered entity id, vanilla or modded. Entries whose mod is missing are skipped. */
        public String entity = "minecraft:zombie";
        public String name = "";
        public int weight = 10;
        public int minRound = 1;
        public int maxRound = 0;
        public double healthMult = 1.0;
        public double damageMult = 1.0;
        public double speedMult = 1.0;
        public int emeralds = 1;
        /** Specials are capped per night, Left 4 Dead style. */
        public boolean special = false;
        public boolean boss = false;
        public boolean baby = false;
        public String nbt = "";
        /**
         * 0.118.0: this kind thins out as the run goes on. From night fadeFrom its weight slides down, to fadeFloor of
         * what it was by night fadeTo. fadeFrom 0: it never does.
         */
        public int fadeFrom = 0;
        public int fadeTo = 0;
        public double fadeFloor = 0.0;
        /** Extra behaviour: bomber, wailer, armored, caller, bile, pounce, slam, bridge, spit, brood, beam. Empty for none. */
        public String ability = "";
        /** Only spawns on pack nights, and pack nights spawn nothing else. */
        public boolean pack = false;
        /**
         * A zone's name from zones.json ("the Cemetery"): this monster only comes for players who are in that zone, and
         * there it takes a share of the night's monsters (settings "zoneMonsterShare"). Empty: it comes anywhere.
         */
        public String zone = "";
    }

    public static class WeaponDef {
        public String id = "";
        public String name = "";
        public String item = "";
        public String nbt = "";
        /** Used when the main item is not installed (for example TaCZ is missing). */
        public String fallbackItem = "";
        public String fallbackNbt = "";
        public int tier = 1;
        /** Reserve ammo written to the gun's ammo tag on purchase and refill. 0 = no ammo handling. */
        public int reserveAmmo = 0;
        public String ammoTag = "DummyAmmo";
        public String maxAmmoTag = "MaxDummyAmmo";
        /** Weight in the mystery crate. 0 = never rolls. */
        public int crateWeight = 0;
        /** Emerald price at the arsenal bench. 0 = not sold. */
        public int buyCost = 0;
        public int buyMinNight = 1;
        /** Shard price to unlock as a permanent starting weapon. 0 = not unlockable. */
        public int shardCost = 0;
        /** Shard price when a supply balloon brings it. 0 = balloons never carry it. */
        public int balloonShards = 0;
        /** Emerald price when a supply balloon brings it (0.140.0). 0 = balloonShards x balloonEmeraldsPerStar. */
        public int balloonEmeralds = 0;
        /** Which gun board shows it: pistol, smg, shotgun, rifle, sniper, heavy or launcher. */
        public String board = "";
        /** What it is, in plain words, for whoever does not know guns (0.176.0): shops, balloons, its wall board and its tooltip show it. Empty: Nightblock's own words for that id. */
        public String desc = "";
        /** 0.37.0: the boards of any island may be dealt this gun, not only those whose islands.json entry lists it. */
        public boolean anyBoard = false;
    }

    // ---------------------------------------------------------------- loading

    public static Path dir() {
        return FMLPaths.CONFIGDIR.get().resolve("nightblock");
    }

    /**
     * A zone's props, for a config written before they came (0.66.0, 0.67.0): the zone of that name gets them in its
     * clutter (unless it has the first already), and each of its islands that has that decor word by default gets it.
     * True when anything changed.
     */
    private static boolean zoneProps(String zone, String first, List<String> clutter, String word) {
        boolean changed = false;
        for (ZoneDef u : zones) {
            if (u == null || !zone.equalsIgnoreCase(u.name)) continue;
            if (u.clutter == null) u.clutter = new ArrayList<>();
            if (!u.clutter.contains(first)) {
                u.clutter.addAll(clutter);
                changed = true;
            }
            for (ZoneDef d : Defaults.zones()) {
                if (!d.name.equalsIgnoreCase(u.name) || u.rooms == null) continue;
                for (IslandDef dr : d.rooms) for (IslandDef ur : u.rooms) {
                    if (ur == null || !dr.name.equalsIgnoreCase(ur.name) || dr.decor == null || !dr.decor.contains(word)) continue;
                    if (ur.decor == null) ur.decor = new ArrayList<>();
                    if (!ur.decor.contains(word)) {
                        ur.decor.add(word);
                        changed = true;
                    }
                }
            }
        }
        return changed;
    }

    /** A player's own settings.json, read when their game starts: the title screen and somebody else's server need it too, not only a world of theirs (load). */
    static void readOwn() {
        if (Files.exists(dir().resolve("settings.json"))) settings = read("settings.json", Settings.class, new Settings());
    }

    public static void load() {
        ZoneBiomes.clear();
        try {
            Files.createDirectories(dir());
        } catch (Exception e) {
            Nightblock.LOG.error("Could not create config folder", e);
        }
        settings = read("settings.json", Settings.class, new Settings());
        write("settings.json", Settings.class, settings); // keeps newly added options visible
        boolean phasesExisted = Files.exists(dir().resolve("phases.json"));
        phases = read("phases.json", new TypeToken<List<Phase>>() {}.getType(), Defaults.phases());
        mobs = read("mobs.json", new TypeToken<List<MobEntry>>() {}.getType(), Defaults.mobs());
        weapons = read("weapons.json", new TypeToken<List<WeaponDef>>() {}.getType(), Defaults.weapons());
        for (WeaponDef w : weapons) if (w != null && w.desc != null && Defaults.OLD_GUN_WORDS.contains(w.desc)) w.desc = Defaults.weaponDesc(w.id);
        shop = read("shop.json", new TypeToken<List<ShopEntry>>() {}.getType(), Defaults.shop());
        boolean islandsExisted = Files.exists(dir().resolve("islands.json"));
        islands = read("islands.json", new TypeToken<List<IslandDef>>() {}.getType(), Defaults.islands());
        zones = read("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), Defaults.zones());
        Hints.load();
        zones.removeIf(z -> z == null || z.name == null);
        boolean zonesChanged = false, offeredNew = false;
        // Shipped destinations (0.74.0) - no config version needed per destination - and their maps.
        List<String> maps = new ArrayList<>();
        for (ZoneDef d : Defaults.zones()) {
            if (d.destinations == null) continue;
            for (DestinationDef dd : d.destinations) {
                if (dd == null) continue;
                if (dd.map != null && !dd.map.isBlank() && !maps.contains(dd.map)) maps.add(dd.map);
                if (settings.offeredDestinations.contains(dd.name)) continue;
                settings.offeredDestinations.add(dd.name);
                offeredNew = true;
                for (ZoneDef u : zones) {
                    if (u == null || !d.name.equalsIgnoreCase(u.name)) continue;
                    if (u.destinations == null) u.destinations = new ArrayList<>();
                    if (u.destinations.stream().noneMatch(x -> x != null && dd.name.equalsIgnoreCase(x.name))) {
                        u.destinations.add(dd);
                        zonesChanged = true;
                    }
                }
            }
        }
        // 0.85.0: the Gravedigger's Cottage has its own map (for its burnt-out alternate); copies from 0.76.0-0.84.0 still
        // name the Sexton's Lodge's, which is drawn the same. Only that exact old pairing is moved.
        for (ZoneDef u : zones) {
            if (u == null || u.destinations == null) continue;
            for (DestinationDef dd : u.destinations)
                if (dd != null && "The Gravedigger's Cottage".equals(dd.name) && "sextons_lodge".equals(dd.map)) {
                    dd.map = "gravediggers_cottage";
                    zonesChanged = true;
                }
                else if (dd != null && "The Vigil Chapel".equals(dd.name) && "chapel_of_rest".equals(dd.map)) {
                    dd.map = "vigil_chapel"; // 0.88.0: the same for the Vigil Chapel (0.80.0-0.87.0 copies)
                    zonesChanged = true;
                }
        }
        if (zonesChanged) write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zones);
        if (offeredNew) write("settings.json", Settings.class, settings);
        Destinations.unpack(maps);
        if (zones.isEmpty()) zones = Defaults.zones();
        zonesInFile = zones;
        startAt(startZone);
        imported = read("imported.json", new TypeToken<java.util.LinkedHashSet<String>>() {}.getType(), new java.util.LinkedHashSet<String>());
        if (settings.mobsVersion < Defaults.MOBS_VERSION) {
            // An older mobs.json: add the built-in mobs it does not have yet, without touching the ones it has.
            List<MobEntry> current = new java.util.ArrayList<>(mobs);
            for (MobEntry d : Defaults.mobs()) {
                MobEntry same = null;
                for (MobEntry m : current) {
                    if (m == null || !d.name.equals(m.name)) continue;
                    // Named built-ins are matched by name: their entity changed when they got their own models.
                    if (!d.name.isEmpty() || d.entity.equals(m.entity)) same = m;
                }
                if (same == null) {
                    current.add(d);
                    continue;
                }
                if (settings.mobsVersion < 8 && same.fadeFrom == 0 && d.fadeFrom > 0) {      // 0.118.0
                    same.fadeFrom = d.fadeFrom;
                    same.fadeTo = d.fadeTo;
                    same.fadeFloor = d.fadeFloor;
                }
                if ((same.ability == null || same.ability.isEmpty()) && !d.ability.isEmpty()) {
                    same.ability = d.ability;
                    if (d.ability.equals("armored") && same.healthMult == 4.0) same.healthMult = d.healthMult;
                }
                if (d.entity.startsWith("nightblock:") && same.entity != null && same.entity.startsWith("minecraft:")) {
                    same.entity = d.entity;
                    same.nbt = d.nbt;
                    if (d.boss) {
                        // The bosses' numbers were multipliers on a ravager and a wither skeleton; their own entities carry them now.
                        same.healthMult = d.healthMult;
                        same.damageMult = d.damageMult;
                        same.speedMult = d.speedMult;
                        same.ability = d.ability;
                    }
                }
            }
            for (Object[] t : Defaults.SPEED_RETUNES) {
                for (MobEntry m : current) {
                    if (m != null && t[0].equals(m.name) && Math.abs(m.speedMult - (Double) t[1]) < 1.0E-6) m.speedMult = (Double) t[2];
                }
            }
            mobs = current;
            settings.mobsVersion = Defaults.MOBS_VERSION;
            write("mobs.json", new TypeToken<List<MobEntry>>() {}.getType(), mobs);
            write("settings.json", Settings.class, settings);
        }
        if (settings.configVersion < Defaults.CONFIG_VERSION) {
            if (settings.configVersion < 2 && phasesExisted) {
                // 0.6.0 reworked the phases (building blocks in every phase, slower phases, fewer guns).
                // The old file is kept next to it in case it had been edited by hand.
                try {
                    Files.copy(dir().resolve("phases.json"), dir().resolve("phases-before-0.6.json"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                } catch (Exception e) {
                    Nightblock.LOG.warn("Could not back up phases.json", e);
                }
                phases = Defaults.phases();
                write("phases.json", new TypeToken<List<Phase>>() {}.getType(), phases);
                Nightblock.LOG.info("Nightblock: phases.json updated to the 0.6.0 defaults (old file saved as phases-before-0.6.json)");
            }
            // New things for sale are added; entries already there are left alone.
            boolean added = false;
            for (ShopEntry d : Defaults.shop()) {
                boolean have = false;
                for (ShopEntry e : shop) if (e != null && d.name.equals(e.name)) have = true;
                if (!have) {
                    shop.add(d);
                    added = true;
                }
            }
            if (added) write("shop.json", new TypeToken<List<ShopEntry>>() {}.getType(), shop);
            if (settings.configVersion < 7) {
                // 0.12.0: Star Isle (the star stands) and the gun workshops.
                List<IslandDef> defs = Defaults.islands();
                boolean hasStar = false;
                for (IslandDef u : islands) if (u != null && defs.get(0).name.equals(u.name)) hasStar = true;
                if (!hasStar) islands.add(0, defs.get(0));
                for (IslandDef d : defs) {
                    for (IslandDef u : islands) {
                        if (u == null || !d.name.equals(u.name)) continue;
                        if (u.machines == null) u.machines = new ArrayList<>();
                        for (String m : d.machines) if (m.startsWith("nightblock:upgrade_") && !u.machines.contains(m)) u.machines.add(m);
                    }
                }
                write("islands.json", new TypeToken<List<IslandDef>>() {}.getType(), islands);
            }
            if (settings.configVersion < 6) {
                // 0.11.0: guns are bought off boards on the islands; weapons get a board kind and a price.
                for (WeaponDef d : Defaults.weapons()) {
                    for (WeaponDef u : weapons) {
                        if (u == null || !d.id.equals(u.id)) continue;
                        if (u.board == null || u.board.isEmpty()) u.board = d.board;
                        if (u.buyCost == 0) u.buyCost = d.buyCost;
                    }
                }
                write("weapons.json", new TypeToken<List<WeaponDef>>() {}.getType(), weapons);
                for (IslandDef d : Defaults.islands()) {
                    for (IslandDef u : islands) {
                        if (u != null && d.name.equals(u.name) && (u.guns == null || u.guns.isEmpty())) u.guns = d.guns;
                    }
                }
                write("islands.json", new TypeToken<List<IslandDef>>() {}.getType(), islands);
            }
            if (settings.configVersion < 5) {
                // 0.10.0: perks, upgrades and the mystery roll moved to machines that come with the islands.
                for (IslandDef d : Defaults.islands()) {
                    for (IslandDef u : islands) {
                        if (u != null && d.name.equals(u.name) && (u.machines == null || u.machines.isEmpty())) u.machines = d.machines;
                    }
                }
                write("islands.json", new TypeToken<List<IslandDef>>() {}.getType(), islands);
                for (Phase u : phases) {
                    if (u != null && u.milestoneLoot != null) {
                        u.milestoneLoot.removeIf(l -> l != null && ("nightblock:perk_shrine".equals(l.item) || "nightblock:mystery_crate".equals(l.item)));
                    }
                }
                write("phases.json", new TypeToken<List<Phase>>() {}.getType(), phases);
            }
            if (settings.configVersion < 4) {
                // 0.9.1: phases wait for nights, and late chests give fewer emeralds. Only untouched values change.
                Map<String, int[]> older = Map.of("Armory|c", new int[]{5, 12}, "Inferno|c", new int[]{8, 16},
                        "Endless Night|c", new int[]{10, 24}, "Armory|m", new int[]{20, 20}, "Inferno|m", new int[]{30, 30},
                        "Endless Night|m", new int[]{40, 40});
                for (Phase d : Defaults.phases()) {
                    for (Phase u : phases) {
                        if (u == null || !d.name.equals(u.name)) continue;
                        if (u.afterNight == 0) u.afterNight = d.afterNight;
                        lowerEmeralds(u.chestLoot, d.chestLoot, older.get(u.name + "|c"));
                        lowerEmeralds(u.milestoneLoot, d.milestoneLoot, older.get(u.name + "|m"));
                    }
                }
                write("phases.json", new TypeToken<List<Phase>>() {}.getType(), phases);
            }
            if (settings.configVersion < 3) {
                // 0.9.0: the beam weapons are new, and some guns got a balloon price.
                for (WeaponDef d : Defaults.weapons()) {
                    WeaponDef have = null;
                    for (WeaponDef w : weapons) if (w != null && d.id.equals(w.id)) have = w;
                    if (have == null) weapons.add(d);
                    else if (have.balloonShards == 0) have.balloonShards = d.balloonShards;
                }
                write("weapons.json", new TypeToken<List<WeaponDef>>() {}.getType(), weapons);
            }
            if (settings.configVersion < 8 && islandsExisted) {
                // 0.16.0: more island designs than a run shows, shapes, decoration, islands that are not shops.
                // The old file is kept next to it in case it had been edited by hand.
                try {
                    Files.copy(dir().resolve("islands.json"), dir().resolve("islands-before-0.16.json"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                } catch (Exception e) {
                    Nightblock.LOG.warn("Could not back up islands.json", e);
                }
                islands = Defaults.islands();
                write("islands.json", new TypeToken<List<IslandDef>>() {}.getType(), islands);
                Nightblock.LOG.info("Nightblock: islands.json updated to the 0.16.0 defaults (old file saved as islands-before-0.16.json)");
            }
            if (settings.configVersion < 9) {
                // 0.23.0: two more zones, a structure for the Cemetery, second structures. What the file has is kept.
                boolean changed = false;
                for (ZoneDef d : Defaults.zones()) {
                    ZoneDef same = null;
                    for (ZoneDef u : zones) if (u != null && d.name.equalsIgnoreCase(u.name)) same = u;
                    if (same == null) {
                        zones.add(d);
                        changed = true;
                        continue;
                    }
                    if (same.structure == null && d.structure != null) {
                        same.structure = d.structure;
                        changed = true;
                    }
                    if (same.second == null && d.second != null) {
                        same.second = d.second;
                        changed = true;
                    }
                }
                if (changed) write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zones);
            }
            if (settings.configVersion < 10) {
                // 0.24.0: roads wind. The zones this mod came with get their own way of winding; others keep the gentle default.
                for (ZoneDef d : Defaults.zones()) {
                    for (ZoneDef u : zones) {
                        if (u == null || !d.name.equalsIgnoreCase(u.name)) continue;
                        u.path = d.path;
                        u.wander = d.wander;
                        u.relief = d.relief;
                        u.crags = d.crags;
                    }
                }
                // And some places take more than one cell: structures get grounds, a few islands an outlying lobe.
                for (ZoneDef d : Defaults.zones()) {
                    for (ZoneDef u : zones) {
                        if (u == null || !d.name.equalsIgnoreCase(u.name)) continue;
                        for (StructureDef ds : new StructureDef[]{d.structure, d.second}) {
                            for (StructureDef us : new StructureDef[]{u.structure, u.second}) {
                                if (ds == null || us == null || !ds.name.equalsIgnoreCase(us.name)) continue;
                                us.grounds = ds.grounds;
                                us.groundsLoot = ds.groundsLoot;
                            }
                        }
                        if (u.rooms != null) for (IslandDef dr : d.rooms) for (IslandDef ur : u.rooms) {
                            if (ur != null && dr.name.equalsIgnoreCase(ur.name)) ur.cells = dr.cells;
                        }
                    }
                }
                for (IslandDef di : Defaults.islands()) for (IslandDef ui : islands) {
                    if (ui != null && di.name.equalsIgnoreCase(ui.name)) ui.cells = di.cells;
                }
                write("islands.json", new TypeToken<List<IslandDef>>() {}.getType(), islands);
                write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zones);
            }
            if (settings.configVersion < 11) {
                // 0.25.0: graveyard props. The zones this mod came with get them among the things that stand beside their roads.
                boolean changed = false;
                for (ZoneDef d : Defaults.zones()) {
                    for (ZoneDef u : zones) {
                        if (u == null || !d.name.equalsIgnoreCase(u.name)) continue;
                        for (String id : d.clutter) {
                            if (id.startsWith("nightblock:") && !u.clutter.contains(id)) {
                                for (String same : d.clutter) if (same.equals(id)) u.clutter.add(id);
                                changed = true;
                            }
                        }
                    }
                }
                if (changed) write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zones);
            }
            if (settings.configVersion < 16) {
                // 0.38.0: the Iron Guard and Snow Sentry (vanilla golems) become the Stonewarden and the Frostwarden.
                if (Defaults.wardens(shop)) write("shop.json", new TypeToken<List<ShopEntry>>() {}.getType(), shop);
            }
            if (settings.configVersion < 15) {
                // 0.37.0: the rest of TaCZ's guns.
                List<String> newGuns = Defaults.addedIn037();
                boolean more = false;
                for (WeaponDef d : Defaults.weapons()) {
                    if (!newGuns.contains(d.id)) continue;
                    boolean have = false;
                    for (WeaponDef w : weapons) if (w != null && d.id.equals(w.id)) have = true;
                    if (!have) {
                        weapons.add(d);
                        more = true;
                    }
                }
                if (more) write("weapons.json", new TypeToken<List<WeaponDef>>() {}.getType(), weapons);
                // ...and each zone's source blocks grow its own blocks.
                boolean changed = false;
                for (ZoneDef d : Defaults.zones()) {
                    for (ZoneDef u : zones) {
                        if (u == null || u.name == null || !d.name.equalsIgnoreCase(u.name)) continue;
                        if (u.sourceBlocks == null) u.sourceBlocks = new ArrayList<>();
                        if (u.sourceBlocks.isEmpty() && !d.sourceBlocks.isEmpty()) {
                            u.sourceBlocks.addAll(d.sourceBlocks);
                            changed = true;
                        }
                    }
                }
                // ...and Mourner's Rest sells bookshelves.
                for (ZoneDef u : zones) {
                    if (u == null || u.rooms == null) continue;
                    for (IslandDef r : u.rooms) {
                        if (r == null || !"Mourner's Rest".equals(r.name) || r.shop == null) continue;
                        boolean has = false;
                        for (ShopEntry e : r.shop) if (e != null && "Bookshelves".equals(e.name)) has = true;
                        if (!has) {
                            r.shop.add(Defaults.bookshelves());
                            changed = true;
                        }
                    }
                }
                if (changed) write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zones);
            }
            if (settings.configVersion < 23) {
                // 0.69.0: destinations - the Old Road gets the Waystation.
                boolean changed = false;
                for (ZoneDef u : zones) {
                    if (u == null || !"the Old Road".equalsIgnoreCase(u.name)) continue;
                    if (u.destinations == null) u.destinations = new ArrayList<>();
                    if (u.destinations.stream().noneMatch(x -> x != null && "The Waystation".equals(x.name))) {
                        u.destinations.add(Defaults.waystation());
                        changed = true;
                    }
                }
                if (changed) write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zones);
            }
            if (settings.configVersion < 24) {
                // 0.71.0: the Cemetery's and the Old Road's big things are big now. Out of every zone's clutter (one block
                // each) with them; the two zones they came with get them as landmarks instead.
                boolean changed = false;
                for (ZoneDef u : zones) {
                    if (u == null) continue;
                    if (u.landmarks == null) u.landmarks = new ArrayList<>();
                    if (u.clutter != null) {
                        for (java.util.Iterator<String> it = u.clutter.iterator(); it.hasNext(); ) {
                            String id = it.next();
                            if (id == null || !id.startsWith("nightblock:") || !java.util.Arrays.asList(Props.CEMETERY_BIG).contains(id.substring(11))
                                    && !java.util.Arrays.asList(Props.ROAD_BIG).contains(id.substring(11))) continue;
                            it.remove();
                            changed = true;
                        }
                    }
                    List<String> add = "the Old Road".equalsIgnoreCase(u.name) ? Defaults.OLD_ROAD_LANDMARKS
                            : "the Cemetery".equalsIgnoreCase(u.name) ? Defaults.CEMETERY_LANDMARKS : List.of();
                    if (!add.isEmpty() && u.landmarks.isEmpty()) {
                        u.landmarks.addAll(add);
                        changed = true;
                    }
                }
                if (changed) write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zones);
            }
            if (settings.configVersion < 25) {
                // 0.72.0: the same for the Sunken Garden and the Foundry. Anything now bigger than a block leaves the clutter;
                // the two zones get their landmarks.
                boolean changed = false;
                for (ZoneDef u : zones) {
                    if (u == null) continue;
                    if (u.landmarks == null) u.landmarks = new ArrayList<>();
                    if (u.clutter != null && u.clutter.removeIf(id -> id != null && id.startsWith("nightblock:") && Props.big(id.substring(11))))
                        changed = true;
                    List<String> add = "the Sunken Garden".equalsIgnoreCase(u.name) ? Defaults.GARDEN_LANDMARKS
                            : "the Foundry".equalsIgnoreCase(u.name) ? Defaults.FOUNDRY_LANDMARKS : List.of();
                    if (!add.isEmpty() && u.landmarks.isEmpty()) {
                        u.landmarks.addAll(add);
                        changed = true;
                    }
                }
                if (changed) write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zones);
            }
            if (settings.configVersion < 22) {
                // 0.67.0: the Foundry's props - beside its walks, and (decor "foundry") on the islands it came with.
                if (zoneProps("the Foundry", "nightblock:spilled_crucible", Defaults.FOUNDRY_CLUTTER, "foundry"))
                    write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zones);
            }
            if (settings.configVersion < 21) {
                // 0.66.0: the Sunken Garden's props - beside its walks, and (decor "garden") on the islands it came with.
                if (zoneProps("the Sunken Garden", "nightblock:wilted_pot", Defaults.GARDEN_CLUTTER, "garden"))
                    write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zones);
            }
            if (settings.configVersion < 20) {
                // 0.53.0: runs start with the Night Knife; the free Glock becomes a 5-emerald buy (sidearm).
                if ("glock".equals(settings.starterWeapon)) settings.starterWeapon = "";
            }
            if (settings.configVersion < 19) {
                // 0.42.0: Sentry upkeep (ammo, repairs, monsters attacking them) - their damage may grow further again.
                if (Math.abs(settings.sentryDamageMax - 9.0) < 1.0E-6) settings.sentryDamageMax = 16.0;
            }
            if (settings.configVersion < 18) {
                // 0.40.0: Eclipse weapons - an Eclipse Nexus joins Gilded Isle's machines (structure vaults have one anyway).
                if (Defaults.wonderEngine(islands)) write("islands.json", new TypeToken<List<IslandDef>>() {}.getType(), islands);
            }
            if (settings.configVersion < 14) {
                // 0.36.0: the Gunsmith joins Smithy Crag's machines (and so a run's deal), and structure vaults hold an Attachment Case.
                Defaults.gunsmith(islands, zones);
                write("islands.json", new TypeToken<List<IslandDef>>() {}.getType(), islands);
                write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zones);
            }
            if (settings.configVersion < 13) {
                // 0.35.0: some peddlers sell Moon Amulets.
                boolean a = Defaults.amulets(islands), b = false;
                for (ZoneDef z : zones) if (z != null) b |= Defaults.amulets(z.rooms);
                if (a) write("islands.json", new TypeToken<List<IslandDef>>() {}.getType(), islands);
                if (b) write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zones);
            }
            if (settings.configVersion < 12) {
                // 0.27.0: the Old Road's props stand beside its roads, and the home islands it came with get its look.
                for (ZoneDef d : Defaults.zones()) {
                    for (ZoneDef u : zones) {
                        if (u == null || !d.name.equalsIgnoreCase(u.name) || !d.name.equalsIgnoreCase("the Old Road")) continue;
                        if (u.clutter == null) u.clutter = new ArrayList<>();
                        if (u.clutter.isEmpty()) u.clutter.addAll(d.clutter);
                        else for (String id : d.clutter) if (id.startsWith("nightblock:") && !u.clutter.contains(id)) u.clutter.add(id);
                    }
                }
                for (IslandDef d : Defaults.islands()) {
                    for (IslandDef u : islands) {
                        if (u == null || !d.name.equalsIgnoreCase(u.name)) continue;
                        if (u.decor == null) u.decor = new ArrayList<>();
                        if (!u.decor.contains("roadside")) u.decor.add("roadside");
                    }
                }
                write("islands.json", new TypeToken<List<IslandDef>>() {}.getType(), islands);
                write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zones);
            }
            if (settings.configVersion < 26) {
                // 0.98.0: the pistol is back and the knife is a swipe on V; Star Isle comes after night 5; a stone pickaxe
                // in the block's first chest.
                if (settings.starterWeapon == null || settings.starterWeapon.isEmpty()) settings.starterWeapon = "glock";
                settings.starterKnife = false;
                boolean changed = false;
                for (IslandDef u : islands) {
                    if (u == null || !"Star Isle".equalsIgnoreCase(u.name) || u.afterNight > 0) continue;
                    u.afterNight = 5;
                    changed = true;
                }
                if (changed) write("islands.json", new TypeToken<List<IslandDef>>() {}.getType(), islands);
                Phase first = null;
                for (Phase u : phases) if (u != null && (first == null || u.start < first.start)) first = u;
                if (first != null && first.milestoneLoot != null && !first.milestoneLoot.isEmpty()
                        && first.milestoneLoot.stream().noneMatch(l -> l != null && "minecraft:stone_pickaxe".equals(l.item))) {
                    first.milestoneLoot.add(Defaults.loot("minecraft:stone_pickaxe", 1, 1, 1));
                    write("phases.json", new TypeToken<List<Phase>>() {}.getType(), phases);
                }
            }
            if (settings.configVersion < 27 && shop.stream().noneMatch(e -> e != null && "nightblock:frag_grenade".equals(e.item))) {
                shop.add(Defaults.frag());       // 0.99.0
                write("shop.json", new TypeToken<List<ShopEntry>>() {}.getType(), shop);
            }
            if (settings.configVersion < 43 && settings.wonders != null) {
                // 0.101.0 to 0.104.0, 0.121.0, 0.124.0, 0.127.0, 0.134.0: the Eclipse weapons made from one gun in particular
                for (WonderDef w : Defaults.wonders()) {
                    if (!w.guns.isEmpty() && settings.wonders.stream().noneMatch(o -> o != null && w.id.equals(o.id))) settings.wonders.add(w);
                }
            }
            if (settings.configVersion < 32) {
                // 0.105.0: hens one at a time without a limit; more monsters at once for every friend.
                if (settings.henCost == 40) settings.henCost = 15;
                if (settings.henCount == 3) settings.henCount = 1;
                if (settings.maxAlivePerPlayer == 2) settings.maxAlivePerPlayer = 3;
            }
            if (settings.configVersion < 34) {
                // 0.110.0: only handguns and the Springfield can be bought with stars to start a run with. A price
                // still at its old default takes the new one; one changed by hand is left alone.
                boolean changed = false;
                for (WeaponDef d : Defaults.weapons()) {
                    for (WeaponDef u : weapons) {
                        if (u == null || !d.id.equals(u.id)) continue;
                        if (u.shardCost == Defaults.OLD_START_GUNS.getOrDefault(u.id, 0) && u.shardCost != d.shardCost) {
                            u.shardCost = d.shardCost;
                            changed = true;
                        }
                    }
                }
                if (changed) write("weapons.json", new TypeToken<List<WeaponDef>>() {}.getType(), weapons);
            }
            if (settings.configVersion < 35 && settings.mysteryCrateCost == 15) settings.mysteryCrateCost = 100;   // 0.111.0
            if (settings.configVersion < 36 && settings.minSpawnDistance == 7) settings.minSpawnDistance = 12;   // 0.114.0
            if (settings.configVersion < 42) {                       // 0.132.0: the Old Road can lie behind a gate, so it has islands of its own
                boolean changed = false;
                for (ZoneDef u : zonesInFile) {
                    if (u == null || !"the Old Road".equalsIgnoreCase(u.name) || u.rooms == null || !u.rooms.isEmpty()) continue;
                    u.rooms.addAll(Defaults.oldRoadRooms());
                    changed = true;
                }
                if (changed) write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zonesInFile);
            }
            if (settings.configVersion < 41) {                       // 0.129.0: tools only grow with upgrades
                settings.toolsKeepUp = false;
                if (settings.sentryDamagePerNight == 0.5) settings.sentryDamagePerNight = 0.0;
                if (settings.trapDamagePerNight == 0.5) settings.trapDamagePerNight = 0.0;
                if (settings.fragDamagePerNight == 1.5) settings.fragDamagePerNight = 0.0;
            }
            if (settings.configVersion < 50) {
                // 0.140.0: the Tollkeeper is fought on the Toll Bridge under his keep (Arena), not in its vault.
                boolean changed = false;
                for (ZoneDef u : zones) {
                    if (u == null) continue;
                    for (StructureDef sd : new StructureDef[]{u.structure, u.second}) {
                        if (sd != null && "The Tollkeep".equals(sd.name) && (sd.arena == null || sd.arena.isEmpty())) {
                            sd.arena = "toll_bridge";
                            changed = true;
                        }
                    }
                }
                if (changed) write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zones);
            }
            if (settings.configVersion < 55) {
                // 0.144.0: the Pump House (the Sunken Garden's water) and the Tapping Floor (the Foundry's lava).
                boolean changed = false;
                for (ZoneDef u : zones) {
                    if (u == null || u.destinations == null) continue;
                    DestinationDef add = "the Sunken Garden".equals(u.name) ? Defaults.pumpHouse()
                            : "the Foundry".equals(u.name) ? Defaults.tappingFloor() : null;
                    if (add == null || u.destinations.stream().anyMatch(d -> d != null && add.map.equals(d.map))) continue;
                    u.destinations.add(add);
                    changed = true;
                }
                if (changed) write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zones);
            }
            if (settings.configVersion < 54) {
                // 0.141.0: the Bellringer and the Grave Warden are fought in their own arenas (Arena), not in their vaults.
                boolean changed = false;
                for (ZoneDef u : zones) {
                    if (u == null) continue;
                    for (StructureDef sd : new StructureDef[]{u.structure, u.second}) {
                        if (sd == null || (sd.arena != null && !sd.arena.isEmpty())) continue;
                        if ("The Wayside Chapel".equals(sd.name)) sd.arena = "belfry";
                        else if ("The Warden's Keep".equals(sd.name)) sd.arena = "grave_pit";
                        else continue;
                        changed = true;
                    }
                }
                if (changed) write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zones);
            }
            if (settings.configVersion < 53) {
                // 0.141.0: the Furnace Master is fought in the Crucible, under his Great Furnace (Arena), not in its vault.
                boolean changed = false;
                for (ZoneDef u : zones) {
                    if (u == null) continue;
                    for (StructureDef sd : new StructureDef[]{u.structure, u.second}) {
                        if (sd != null && "The Great Furnace".equals(sd.name) && (sd.arena == null || sd.arena.isEmpty())) {
                            sd.arena = "crucible";
                            changed = true;
                        }
                    }
                }
                if (changed) write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zones);
            }
            if (settings.configVersion < 52) {
                // 0.141.0: the Old Gardener is fought in the Root Hall, under his glasshouse (Arena), not in its vault.
                boolean changed = false;
                for (ZoneDef u : zones) {
                    if (u == null) continue;
                    for (StructureDef sd : new StructureDef[]{u.structure, u.second}) {
                        if (sd != null && "The Overgrown Glasshouse".equals(sd.name) && (sd.arena == null || sd.arena.isEmpty())) {
                            sd.arena = "root_hall";
                            changed = true;
                        }
                    }
                }
                if (changed) write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zones);
            }
            if (settings.configVersion < 51) {
                // 0.141.0: the Sexton is fought in the Sunken Nave, under his chapel (Arena), not in its vault.
                boolean changed = false;
                for (ZoneDef u : zones) {
                    if (u == null) continue;
                    for (StructureDef sd : new StructureDef[]{u.structure, u.second}) {
                        if (sd != null && "The Hollow Chapel".equals(sd.name) && (sd.arena == null || sd.arena.isEmpty())) {
                            sd.arena = "sunken_nave";
                            changed = true;
                        }
                    }
                }
                if (changed) write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zones);
            }
            if (settings.configVersion < 49) {
                // 0.140.0: the impaled props: a corpse on a stake and a head on a pike by the Old Road (and a row of pikes now
                // and then), a head on a pike in the Cemetery.
                boolean changed = false;
                for (ZoneDef u : zones) {
                    if (u == null || u.name == null) continue;
                    if (u.clutter == null) u.clutter = new ArrayList<>();
                    if (u.landmarks == null) u.landmarks = new ArrayList<>();
                    List<String> clutter = "the Old Road".equalsIgnoreCase(u.name) ? List.of("nightblock:impaled_corpse", "nightblock:head_on_pike")
                            : "the Cemetery".equalsIgnoreCase(u.name) ? List.of("nightblock:head_on_pike") : List.of();
                    for (String id : clutter) if (!u.clutter.contains(id)) { u.clutter.add(id); changed = true; }
                    if ("the Old Road".equalsIgnoreCase(u.name) && !u.landmarks.isEmpty() && !u.landmarks.contains("nightblock:pike_row")) {
                        u.landmarks.add("nightblock:pike_row");
                        changed = true;
                    }
                }
                if (changed) write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zones);
            }
            if (settings.configVersion < 48) {                                                                   // 0.140.0: Lobbers char wood
                boolean changed = false;
                for (ShopEntry e : shop) {
                    if (e != null && e.desc != null && e.desc.endsWith("Shells blow up dirt, sand and gravel.")) {
                        e.desc = e.desc.replace("Shells blow up dirt, sand and gravel.", "Shells blow up dirt, sand and gravel, and char wood.");
                        changed = true;
                    }
                }
                if (changed) write("shop.json", new TypeToken<List<ShopEntry>>() {}.getType(), shop);
            }
            if (settings.configVersion < 47) {                                                                   // 0.140.0: sturdier Sentries
                if (settings.sentryHealth == 80.0) settings.sentryHealth = 120.0;
            }
            if (settings.configVersion < 47) {                                                                   // 0.140.0: soil only (47, not 46: 0.145.0's 46 came from the other branch; this one only rewrites the old words)
                // Lobber shells blow up soil only now: the shop's word for it follows.
                boolean changed = false;
                for (ShopEntry e : shop) {
                    if (e != null && e.desc != null && e.desc.endsWith("Shells blow up dirt, grass and wood.")) {
                        e.desc = e.desc.replace("Shells blow up dirt, grass and wood.", "Shells blow up dirt, sand and gravel, and char wood.");
                        changed = true;
                    }
                }
                if (changed) write("shop.json", new TypeToken<List<ShopEntry>>() {}.getType(), shop);
            }
            if (settings.configVersion < 45) {                                                                   // 0.139.0: more at once
                if (settings.maxAlivePerRound == 2) settings.maxAlivePerRound = 3;
                if (settings.maxAliveCap == 28) settings.maxAliveCap = 40;
                // 0.139.0: three kinds of Sentry Gun. The old one becomes the Rattler (keeping its price), and the Thumper
                // and Lobber go right after it - in place of the copies the new-things pass above just put at the end.
                ShopEntry old = null;
                for (ShopEntry e : shop) {
                    if (e != null && "nightblock:sentry_kit".equals(e.item) && (e.nbt == null || e.nbt.isEmpty()) && "Sentry Gun".equals(e.name)) {
                        old = e;
                        break;
                    }
                }
                if (old != null) {
                    List<ShopEntry> d = Defaults.sentrySales();
                    old.name = d.get(0).name;
                    old.desc = d.get(0).desc;
                    old.nbt = d.get(0).nbt;
                    final ShopEntry keep = old;
                    shop.removeIf(x -> x != keep && x != null && "nightblock:sentry_kit".equals(x.item)
                            && d.stream().anyMatch(y -> y.name.equals(x.name)));
                    shop.addAll(shop.indexOf(old) + 1, d.subList(1, 3));
                    write("shop.json", new TypeToken<List<ShopEntry>>() {}.getType(), shop);
                }
            }
            if (settings.configVersion < 40) {                                                                   // 0.128.0: harder
                if (settings.healthPerRound == 0.10) settings.healthPerRound = 0.22;
                if (settings.damagePerRound == 0.03) settings.damagePerRound = 0.05;
                if (settings.mobsPerRound == 2.5) settings.mobsPerRound = 3.0;
            }
            if (settings.configVersion < 56) {                                                                   // 0.145.0: the Cemetery's own shops (56: the 0.146.0 merge, so files that went up to 55 on the other branch get them too; adds only what is missing)
                if (settings.islandPicks != null) settings.islandPicks.putIfAbsent("cemetery_shop", 3);
                boolean changed = false;
                for (ZoneDef u : zonesInFile) {
                    if (u == null || !"the Cemetery".equalsIgnoreCase(u.name)) continue;
                    if (u.rooms == null) u.rooms = new ArrayList<>();
                    for (IslandDef d : Defaults.cemeteryShops()) {
                        if (u.rooms.stream().anyMatch(x -> x != null && d.name.equalsIgnoreCase(x.name))) continue;
                        u.rooms.add(d);
                        changed = true;
                    }
                }
                if (changed) write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zonesInFile);
            }
            if (settings.configVersion < 57) {                                                                   // 0.147.0: the Sunken Garden's own shops
                if (settings.islandPicks != null) settings.islandPicks.putIfAbsent("garden_shop", 3);
                boolean changed = false;
                for (ZoneDef u : zonesInFile) {
                    if (u == null || !"the Sunken Garden".equalsIgnoreCase(u.name)) continue;
                    if (u.rooms == null) u.rooms = new ArrayList<>();
                    for (IslandDef d : Defaults.gardenShops()) {
                        if (u.rooms.stream().anyMatch(x -> x != null && d.name.equalsIgnoreCase(x.name))) continue;
                        u.rooms.add(d);
                        changed = true;
                    }
                }
                if (changed) write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zonesInFile);
            }
            if (settings.configVersion < 58) {                                                                   // 0.148.0: the Foundry's own shops
                if (settings.islandPicks != null) settings.islandPicks.putIfAbsent("foundry_shop", 3);
                boolean changed = false;
                for (ZoneDef u : zonesInFile) {
                    if (u == null || !"the Foundry".equalsIgnoreCase(u.name)) continue;
                    if (u.rooms == null) u.rooms = new ArrayList<>();
                    for (IslandDef d : Defaults.foundryShops()) {
                        if (u.rooms.stream().anyMatch(x -> x != null && d.name.equalsIgnoreCase(x.name))) continue;
                        u.rooms.add(d);
                        changed = true;
                    }
                }
                if (changed) write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zonesInFile);
            }
            if (settings.configVersion < 61) {                                                                   // 0.151.0: the Old Road's own shops
                if (settings.islandPicks != null) settings.islandPicks.putIfAbsent("road_shop", 3);
                boolean changed = false;
                for (ZoneDef u : zonesInFile) {
                    if (u == null || !"the Old Road".equalsIgnoreCase(u.name)) continue;
                    if (u.rooms == null) u.rooms = new ArrayList<>();
                    for (IslandDef d : Defaults.roadShops()) {
                        if (u.rooms.stream().anyMatch(x -> x != null && d.name.equalsIgnoreCase(x.name))) continue;
                        u.rooms.add(d);
                        changed = true;
                    }
                }
                if (changed) write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zonesInFile);
            }
            if (settings.configVersion < 62) {                                                                   // 0.152.0: what may stand beside the block on the first day
                boolean changed = false;
                for (IslandDef d : Defaults.openings()) {
                    if (islands.stream().anyMatch(x -> x != null && d.name.equalsIgnoreCase(x.name))) continue;
                    islands.add(d);
                    changed = true;
                }
                if (changed) write("islands.json", new TypeToken<List<IslandDef>>() {}.getType(), islands);
            }
            if (settings.configVersion < 63 && settings.grappleRange == 32) settings.grappleRange = 12;          // 0.155.0: it was plainly the best of the three
            if (settings.configVersion < 60) {                                                                   // 0.149.0, 0.150.0: keepers for the destinations and the zones' first stalls
                boolean changed = false;
                for (ZoneDef z : Defaults.zones()) for (ZoneDef u : zonesInFile) {
                    if (u == null || !z.name.equalsIgnoreCase(u.name)) continue;
                    if (u.rooms != null) for (IslandDef d : z.rooms) for (IslandDef x : u.rooms) if (x != null && d.name.equalsIgnoreCase(x.name)) changed |= ownKeeper(d, x);
                    if (u.destinations != null) for (DestinationDef d : z.destinations) for (DestinationDef x : u.destinations)
                        if (x != null && x.stall != null && d.stall != null && d.name.equalsIgnoreCase(x.name)) changed |= ownKeeper(d.stall, x.stall);
                }
                if (changed) write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zonesInFile);
            }
            if (settings.configVersion < 65) {                                                                   // 0.159.0: no hunger, and no farm animals; 0.160.0: cake, not pie
                boolean changed = false;
                for (IslandDef d : islands) changed |= reword(d);
                if (changed) write("islands.json", new TypeToken<List<IslandDef>>() {}.getType(), islands);
                changed = false;
                for (ZoneDef u : zonesInFile) {
                    if (u == null) continue;
                    if (u.rooms != null) for (IslandDef d : u.rooms) changed |= reword(d);
                    if (u.destinations != null) for (DestinationDef d : u.destinations) if (d != null) changed |= reword(d.stall);
                }
                if (changed) write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zonesInFile);
            }
            if (settings.configVersion < 66) {                                                                   // 0.163.0: Eclipse grenades beside the Frag Grenades
                boolean changed = false;
                for (ShopEntry e : EclipseGrenades.sales()) {
                    if (shop.stream().noneMatch(o -> o != null && e.item.equals(o.item))) {
                        shop.add(e);
                        changed = true;
                    }
                }
                if (changed) write("shop.json", new TypeToken<List<ShopEntry>>() {}.getType(), shop);
            }
            if (settings.configVersion < 67 && settings.limbMobs != null && !settings.limbMobs.isEmpty()) {     // 0.165.0: archers, Brutes, Bombers and Rotguts come apart too
                settings.limbMobs = new ArrayList<>(settings.limbMobs);
                for (String id : new Settings().limbMobs) if (!settings.limbMobs.contains(id)) settings.limbMobs.add(id);
            }
            if (settings.configVersion < 68 && settings.limbMobs != null && !settings.limbMobs.isEmpty()) {     // 0.167.0: hounds, Leapers, Butchers, Riveters and Hexers too
                settings.limbMobs = new ArrayList<>(settings.limbMobs);
                for (String id : List.of("nightblock:night_hound", "nightblock:leaper", "minecraft:vindicator", "minecraft:pillager", "minecraft:witch"))
                    if (!settings.limbMobs.contains(id)) settings.limbMobs.add(id);
            }
            if (settings.configVersion < 69) {                                                                   // 0.170.0: the last four Eclipse grenades
                boolean changed = false;
                for (ShopEntry e : EclipseGrenades.sales()) {
                    if (shop.stream().noneMatch(o -> o != null && e.item.equals(o.item))) {
                        shop.add(e);
                        changed = true;
                    }
                }
                if (changed) write("shop.json", new TypeToken<List<ShopEntry>>() {}.getType(), shop);
            }
            if (settings.configVersion < 70) {                                                                   // 0.172.0: the Crypt, the fifth zone
                if (zonesInFile.stream().noneMatch(u -> u != null && "the Crypt".equalsIgnoreCase(u.name))) {
                    zonesInFile.add(Defaults.crypt());
                    write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zonesInFile);
                    startAt(startZone);
                    // Its key is the fifth: a file still asking for four now asks for five.
                    if (settings.coilKeys == 4) settings.coilKeys = 5;
                }
            }
            if (settings.configVersion < 71) {                                                                   // 0.172.0: the Crypt's own shops
                if (settings.islandPicks != null) settings.islandPicks.putIfAbsent("crypt_shop", 3);
                boolean changed = false;
                for (ZoneDef u : zonesInFile) {
                    if (u == null || !"the Crypt".equalsIgnoreCase(u.name)) continue;
                    if (u.rooms == null) u.rooms = new ArrayList<>();
                    for (IslandDef d : CryptShops.all()) {
                        if (u.rooms.stream().anyMatch(x -> x != null && d.name.equalsIgnoreCase(x.name))) continue;
                        u.rooms.add(d);
                        changed = true;
                    }
                }
                if (changed) write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zonesInFile);
            }
            if (settings.configVersion < 72) {                                                                   // 0.173.0: the Crypt goes underground
                if (settings.islandPicks != null) settings.islandPicks.putIfAbsent("crypt_grounds", 2);
                ZoneDef crypt = null, yard = null;
                for (ZoneDef u : zonesInFile) {
                    if (u != null && "the Crypt".equalsIgnoreCase(u.name)) crypt = u;
                    if (u != null && "the Cemetery".equalsIgnoreCase(u.name)) yard = u;
                }
                if (crypt != null && !crypt.underground) {
                    crypt.underground = true;
                    // Its islands under the open sky, and the grounds of its structure, go to the Cemetery.
                    if (crypt.rooms != null) crypt.rooms.removeIf(d -> d != null && ("The Ossuary".equals(d.name) || "The Candle Gallery".equals(d.name) || "The Sealed Stair".equals(d.name)));
                    if (crypt.structure != null && crypt.structure.grounds != null) crypt.structure.grounds.removeAll(Defaults.CRYPT_GROUNDS);
                    if (yard != null) {
                        if (yard.rooms == null) yard.rooms = new ArrayList<>();
                        for (IslandDef d : Defaults.cryptGrounds()) if (yard.rooms.stream().noneMatch(x -> x != null && d.name.equalsIgnoreCase(x.name))) yard.rooms.add(d);
                        for (StructureDef sd : new StructureDef[]{yard.structure, yard.second})
                            if (sd != null && sd.grounds != null) for (String g : Defaults.CRYPT_GROUNDS) if (!sd.grounds.contains(g)) sd.grounds.add(g);
                    }
                    write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zonesInFile);
                    startAt(startZone);
                }
            }
            if (settings.configVersion < 73) {                                                                   // the Coil's fight has music of its own; what was the default until now makes way
                if ("guardian_furnace".equals(settings.coilMusic)) settings.coilMusic = "coil";
            }
            if (settings.configVersion < 74) {                                                                   // 0.178.0: goods that only made monsters glow, and the fletchers' arrows
                boolean changed = false;
                for (ZoneDef u : zonesInFile) {
                    if (u == null) continue;
                    if (u.rooms != null) for (IslandDef d : u.rooms) changed |= Defaults.unglow(d);
                    if (u.destinations != null) for (DestinationDef d : u.destinations) if (d != null) changed |= Defaults.unglow(d.stall);
                }
                if (changed) {
                    write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zonesInFile);
                    startAt(startZone);
                }
            }
            if (settings.configVersion < 75 && settings.grappleCooldown == 160) settings.grappleCooldown = 100;   // 0.180.0: the grapple waits 5 s, not 8
            if (settings.configVersion < 76) {                                                                   // 0.181.0: guardians in thirds, with a guard to break: more health
                boolean changed = false;
                for (ZoneDef u : zonesInFile) {
                    if (u == null) continue;
                    for (StructureDef sd : new StructureDef[]{u.structure, u.second}) {
                        if (sd == null) continue;
                        if (sd.arenaHealth == 400) { sd.arenaHealth = 1000; changed = true; }
                        if (sd.arenaHealthPerNight == 25) { sd.arenaHealthPerNight = 60; changed = true; }
                    }
                }
                if (changed) {
                    write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zonesInFile);
                    startAt(startZone);
                }
            }
            if (settings.configVersion < 77) {                                                                   // 0.189.0: bought metal is never cheap ammo; diamonds stamp like gold
                if (settings.pressDiamond == 1 && settings.pressDiamondShare == 1) {
                    settings.pressDiamond = 4;
                    settings.pressDiamondShare = 0.5;
                }
                boolean changed = false;
                for (ZoneDef u : zonesInFile) if (u != null && u.rooms != null) for (IslandDef d : u.rooms) changed |= Defaults.dearMetal(d);
                if (changed) {
                    write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zonesInFile);
                    startAt(startZone);
                }
            }
            if (settings.configVersion < 78) {                                                                   // 0.190.0: Quickhands, the reload perk
                if (settings.perks != null) settings.perks.putIfAbsent("quickhands", Defaults.perks().get("quickhands"));
                boolean a = Defaults.quickhands(islands, List.of()), b = Defaults.quickhands(List.of(), zonesInFile);
                if (a) write("islands.json", new TypeToken<List<IslandDef>>() {}.getType(), islands);
                if (b) {
                    write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), zonesInFile);
                    startAt(startZone);
                }
            }
            settings.configVersion = Defaults.CONFIG_VERSION;
            write("settings.json", Settings.class, settings);
        }
        crossbowWords();
        if (settings.devourSteps == null) settings.devourSteps = new ArrayList<>();
        settings.devourSteps.removeIf(java.util.Objects::isNull);
        settings.devourSteps.sort(java.util.Comparator.comparingInt(d -> d.night));
        if (settings.homeBlocks == null || settings.homeBlocks.isEmpty()) settings.homeBlocks = Defaults.homeBlocks();
        if (settings.sourceTierList != null) settings.sourceTierList.removeIf(t -> t == null || t.blocks == null || t.blocks.isEmpty());
        if (settings.sourceTierList == null || settings.sourceTierList.isEmpty()) settings.sourceTierList = Defaults.sourceTiers();
        settings.sourceTierList.sort(java.util.Comparator.comparingInt(t -> t.from));
        if (settings.islandPicks == null) settings.islandPicks = Defaults.islandPicks();
        if (settings.islandNights == null) settings.islandNights = Defaults.islandNights();
        if (settings.metaUpgrades == null) settings.metaUpgrades = Defaults.metaUpgrades();
        if (settings.perks == null) settings.perks = Defaults.perks();
        if (phases.isEmpty()) phases = Defaults.phases();
        phases.sort((a, b) -> Integer.compare(a.start, b.start));
        Nightblock.LOG.info("Nightblock config loaded: {} phases, {} mobs, {} weapons", phases.size(), mobs.size(), weapons.size());
    }

    /** Writes the current mob list back to mobs.json (used by the in-game roster). */
    public static void saveImported() {
        write("imported.json", new TypeToken<java.util.LinkedHashSet<String>>() {}.getType(), imported);
    }

    static void saveSettings() {
        write("settings.json", Settings.class, settings);
    }

    public static void saveMobs() {
        write("mobs.json", new TypeToken<List<MobEntry>>() {}.getType(), mobs);
    }

    static <T> T read(String file, Type type, T def) {
        Path p = dir().resolve(file);
        if (Files.exists(p)) {
            try (Reader r = Files.newBufferedReader(p)) {
                T v = GSON.fromJson(r, type);
                if (v != null) return v;
            } catch (Exception e) {
                Nightblock.LOG.error("Could not read {} - using built-in defaults", file, e);
            }
            return def;
        }
        write(file, type, def);
        return def;
    }

    static void write(String file, Type type, Object value) {
        try (Writer w = Files.newBufferedWriter(dir().resolve(file))) {
            GSON.toJson(value, type, w);
        } catch (Exception e) {
            Nightblock.LOG.error("Could not write {}", file, e);
        }
    }
}
