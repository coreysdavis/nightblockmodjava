package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Per-world state of the current run. Saved with the overworld. */
public class GameState extends SavedData {

    public static class RunPlayer {
        public Set<String> perks = new LinkedHashSet<>();
        public int selfRevives;
        /** What is in their active slot, used with X (Gear.Kind.id), or "" (0.140.0; the active slot since 0.189.0). */
        public String gear = "";
        /** What is in their passive slot, working by itself (Gear.Kind.id), or "" (0.189.0, GearSlots). */
        public String passive = "";
        /** Emeralds in their Miser's Purse (0.178.0, Purse). */
        public int purse;
        /** What is in their Pack Frame (0.164.0, Worn), slot by slot. */
        final java.util.List<net.minecraft.world.item.ItemStack> pack = new java.util.ArrayList<>();
        /** The night (counted from 1) they last filled up at the Ammo Cache. */
        public int cacheNight;
        /** The tarot cards (0.171.0): the night Death last spared them; the day the Devil last paid them back, and how much of it. */
        public int sparedNight, devilDay, devilBack;
        /** How often they have bought from each Hen House this run, by where it stands (0.105.0). */
        public final Map<Long, Integer> hens = new HashMap<>();
        public int assistRevivesUsed;
        public int kills;
        /** For the look back at the end of the run (0.49.0). */
        public int downs, revives;
        public double emeralds;
        public double emeraldCarry;
        public boolean downed;
        public BlockPos downPos = BlockPos.ZERO;
        /** 0.141.0: the world downPos is in ("" for the overworld; the guardians' realm when downed in a guardian's fight). */
        public String downDim = "";
        public long lastDown;
    }

    public boolean initialized;
    /** The tarot cards drawn this run (0.171.0, Tarot), those that burned up, and tonight's shots and what they called. */
    final java.util.List<Tarot.Drawn> tarot = new java.util.ArrayList<>();
    final Set<Tarot.Card> tarotGone = new LinkedHashSet<>();
    int tarotShots, tarotCalled;
    /** True when the island hangs over nothing; only then do drops float. */
    public boolean isVoid;
    /** The run has ended and everyone is looking back over it (PostRun); the next one has not begun. */
    public boolean over;
    public int run;
    public int baseX, baseZ;
    public BlockPos origin = new BlockPos(0, 64, 0);
    /** Nights survived this run. */
    public int round;
    public boolean roundActive;
    /** Where the Ammo Cache stands, or null. */
    public BlockPos cache;
    /** Hallow Lamps standing in the world (0.118.0), and the kinds of monster met this run (Progress). */
    /** Lights the Lamplighter has put out (0.161.0), and what each was. */
    final Map<Long, net.minecraft.world.level.block.state.BlockState> snuffed = new java.util.LinkedHashMap<>();
    /** Ziplines (0.140.0). */
    final java.util.List<Gear.Line> lines = new java.util.ArrayList<>();
    public final java.util.Set<BlockPos> lamps = new java.util.HashSet<>();
    public final java.util.Set<String> met = new java.util.HashSet<>();
    /** 0.179.0: the structures whose guardian was beaten, kept apart from the structures: the Coil can eat one, and it comes back. */
    public final java.util.Set<String> beaten = new java.util.HashSet<>();
    /** Where this run's Grinders' panels are (0.180.0), to light and put out with the day. */
    public final java.util.Set<Long> grinders = new java.util.HashSet<>();
    /** Where the Cartridge Presses stand (0.183.0), so that the Crypt gets only one. */
    public final java.util.Set<Long> presses = new java.util.HashSet<>();
    /**
     * The Crypt's key machine and the locked door of its entrance hall (0.187.0; 0: none), whether the run's free key has been
     * poured, and whether that door has been opened: new stairs, after the Coil, then come with theirs open.
     */
    public long keyForge, hallDoor;
    public boolean keyMade, hallOpen;
    /** Every guardian is beaten (winOnAllBosses): the run is won at the next dawn. */
    public boolean won;
    /** The endgame (0.157.0, Ferryman): the nights survived when the first guardian fell (-1: none yet), how the run
     *  ended ("" or "extracted"), and the Ferryman standing in the world tonight (null: none). */
    public int firstKeyRound = -1;
    public String ending = "";
    public java.util.UUID ferryId;
    /** Where he is to be found, and the supply balloon (0.178.0, Berth); null while they are not here. */
    public BlockPos ferryAt, balloonAt;
    /** The zone this run started in (0.132.0; "" for the first in zones.json, as runs before it did). */
    public String startZone = "";
    /** The machines standing in this run, by block id (0.107.0): the map tells what is where from it. */
    public final Map<BlockPos, String> machines = new java.util.TreeMap<>();
    /** This night is a blood moon (0.105.0). */
    public boolean bloodMoon;
    public boolean nightCleared;
    public int toSpawn;
    public int bossToSpawn;
    public int roundTotal;
    /** Blocks the one block has produced so far this run. */
    public long placed;
    /** Index of the phase whose milestone chest has been given (-1 = none yet this run). */
    public int phaseIdx = -1;
    /** The phase the players picked at the block (0.37.0): -1 follows the newest one reached. */
    public int phaseChoice = -1;
    public long doubleUntil, instaUntil, lastPowerup;
    /** The day (round) the Grinder was fired, or -1: it runs until that day's nightfall (0.180.0). */
    public int grinderDay = -1;
    public final Map<UUID, RunPlayer> players = new HashMap<>();

    /** A sky island this run has (see Islands). */
    public static class Island {
        public String name = "";
        public BlockPos center = BlockPos.ZERO;
        public int radius = 3;
        public BlockPos stall = BlockPos.ZERO;
        /** Its machines have been built (false for islands from before 0.10.0: they get them next morning). */
        public boolean machines;
        /** Its gun boards have been built (false for islands from before 0.11.0). */
        public boolean guns;
        /** The last day on which it was looked at for a new animal (0.99.0). */
        public int animalDay;
        /** How far its ground reaches from the centre (0 for islands from before 0.16.0: their radius). */
        public int reach;
        /** A nest island: 0 no, 1 asleep, 2 awake (its monsters are out), 3 cleared. */
        public int nest;
        public transient long nestAt;
        /** 0.70.0, while it is being built: the way its booth faces (towards the road in), when it is an arena. */
        public transient net.minecraft.core.Direction arena;
        /**
         * 0.73.0, while it is being built: an island saved in the workshop, turned to face the road - its machines'
         * spots turn with it and they face that way ("faces").
         */
        public transient net.minecraft.world.level.block.Rotation turn = net.minecraft.world.level.block.Rotation.NONE;
        public transient net.minecraft.core.Direction faces;
        /** The top blocks of its stepping stones. */
        public final java.util.List<Long> stones = new java.util.ArrayList<>();
    }

    /** Gun boards of this run: where each stands, and the id of the gun it sells. */
    public final java.util.Map<BlockPos, String> boards = new java.util.HashMap<>();
    /** Barricade blocks on the roads (0.63.0, see Gates): where each stands, and the road arm (Grid.Spot key) it blocks. */
    public final java.util.Map<BlockPos, String> barricades = new java.util.HashMap<>();
    /** Those of a save from before 0.84.0, when each block had its own boards: Gates takes them down and builds a frame there. */
    public final java.util.Map<BlockPos, String> oldBarricades = new java.util.HashMap<>();
    /**
     * 0.70.1: each destination's footprint (two corners) and where monsters come in there - its map's "spawn" markers
     * (used like a road's end) and "ambush" markers (only while a player is inside it).
     */
    public static final class Site {
        public BlockPos min = BlockPos.ZERO, max = BlockPos.ZERO;
        public final java.util.List<BlockPos> spawns = new java.util.ArrayList<>(), ambushes = new java.util.ArrayList<>();
        /** The ways out (0.83.0): where each causeway leaves the site's own cell. */
        public final java.util.List<SiteEnd> ends = new java.util.ArrayList<>();

        public boolean inside(double x, double y, double z) {
            return x >= min.getX() && x < max.getX() + 1 && z >= min.getZ() && z < max.getZ() + 1 && y >= min.getY() - 2 && y <= max.getY() + 12;
        }
    }
    /** A causeway's end: the middle ground block of its last row in the site's cell, the side it leaves by, whether a road meets it. */
    public static final class SiteEnd {
        public final BlockPos at;
        public final int side;
        public boolean open;

        public SiteEnd(BlockPos at, int side, boolean open) {
            this.at = at;
            this.side = side;
            this.open = open;
        }
    }
    public final java.util.Map<String, Site> sites = new java.util.LinkedHashMap<>();
    /** Blocks the players put down this run (0.64.0, see Placed): Bombers blow these up, never the islands themselves. */
    public final it.unimi.dsi.fastutil.longs.LongOpenHashSet placedBlocks = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();

    /** Where the Mystery Box stands (null: nowhere yet), whether anyone used it today, when its lid closes. */
    public BlockPos box;
    public boolean boxUsed;
    public long boxCloseAt;

    public final java.util.List<Island> islands = new java.util.ArrayList<>();

    /** This run lays its islands out on the grid (Grid): roads, rooms and gates in cells around the home block. */
    public boolean grid;
    /** How many of the tiles below have had their zone's biome painted on (ZoneBiomes). */
    public int themed;

    /** One cell of the grid: the home block, a piece of road, or a room (one of the islands above). */
    public static class Tile {
        /** home, hall, elbow, tee, cross, stairs, room. */
        public String kind = "hall";
        public int cx, cz, level;
        /** Which sides it opens to: 1 north, 2 east, 4 south, 8 west. */
        public int open;
        /** The side whose road ends at a locked gate (-1: none), and the zone the gate leads to. */
        public int gate = -1;
        public String zone = "";
        /** Stairs: the side of the high end, one level up (-1: not stairs). */
        public int up = -1;
        /** A room: its island's name. A structure: its name. */
        public String island = "";
        /** The zone it belongs to ("" for the zone around the home block). */
        public String in = "";
        /** Its gate has been unlocked. With "zone" emptied: the gate was to a zone that another gate opened, and is now a plain arch. */
        public boolean opened;
        /** Which label hangs over its gate now (-1: not known, set it afresh). */
        public transient int label = -1;
        /**
         * How its road winds (Paths): the seed, and the zone's taste at the time it was built. Seed 0: a straight,
         * level piece from before roads wound.
         */
        public long seed;
        public String path = "";
        public int wander, relief, crags;
        /** The sides on which it runs on, with no gap, into the next piece: they drifted in as one. */
        public int joined;
        /** Nobody has set foot on it since it drifted in (0.92.0, for the map). */
        public boolean fresh = true;
        /** 0.173.0: a piece of an underground zone (Dungeon): its whole cell is stone, hollowed out. */
        public boolean deep;
        /** Worked out from the above when first asked for. */
        public transient Object shape;
    }

    public final java.util.List<Tile> tiles = new java.util.ArrayList<>();

    /** A zone's structure, once it has drifted in. */
    public static class Structure {
        public String name = "";
        public String zone = "";
        /** The middle of its floor. */
        public BlockPos center = BlockPos.ZERO;
        /** The side its entrance faces (0 north, 1 east, 2 south, 3 west). */
        public int side;
        /** 0: its vault has not been found. 1: its guardian is out. 2: cleared. */
        public int state;
        public transient long wokeAt, hintAt;
        /** The foundry's levers: how many were down at the last look. */
        public transient int progress;
        /** 0.140.0: the guardian's arena ("toll_bridge"; "" for the old vault fight); its floor height and its place in the realm (0.141.0). */
        public String arena = "";
        public int deck, arenaSlot;
        /** 0.141.0: the way down was opened as its place asks (the hatch); until then the mist at the stair's foot lies still. */
        public boolean opened;
    }

    public final java.util.List<Structure> structures = new java.util.ArrayList<>();
    /** Source blocks: they grow back like the home block, but only ever as the first phase's blocks. */
    public final java.util.List<Long> sources = new java.util.ArrayList<>();
    /** 0.137.0: this run began with source tiers (Sources), and what each source block still holds (none noted: all of it). */
    public boolean tieredSources;
    /** 0.152.0: this run began with the varied first day (any shop first, openings, an early shop of the zone's own). */
    public boolean variedStart;
    public final java.util.Map<Long, Integer> sourceLeft = new java.util.HashMap<>();
    /** What the map says of each place, by name (0.92.0, see WorldMap). */
    public final java.util.Map<String, java.util.List<String>> placeNotes = new java.util.LinkedHashMap<>();
    /** Keys the team holds: each opens one gate. */
    public int keys;
    /** The zones behind gates that have been opened, and the night count when each was. */
    public final java.util.Map<String, Integer> zoneOpened = new java.util.LinkedHashMap<>();

    public static GameState get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(GameState::load, () -> {
            NbConfig.startAt("");
            return new GameState();
        }, "nightblock");
    }

    public static GameState get(MinecraftServer server) {
        return get(server.overworld());
    }

    public RunPlayer player(UUID id) {
        return players.computeIfAbsent(id, k -> new RunPlayer());
    }

    public static GameState load(CompoundTag t) {
        GameState g = new GameState();
        g.initialized = t.getBoolean("init");
        g.isVoid = t.getBoolean("void");
        g.over = t.getBoolean("over");
        g.run = t.getInt("run");
        g.baseX = t.getInt("baseX");
        g.baseZ = t.getInt("baseZ");
        g.origin = BlockPos.of(t.getLong("origin"));
        g.round = t.getInt("round");
        g.roundActive = t.getBoolean("active");
        g.bloodMoon = t.getBoolean("bloodMoon");
        g.nightCleared = t.getBoolean("cleared");
        g.toSpawn = t.getInt("toSpawn");
        g.bossToSpawn = t.getInt("bossToSpawn");
        g.roundTotal = t.getInt("roundTotal");
        g.placed = t.getLong("placed");
        g.phaseIdx = t.contains("phaseIdx") ? t.getInt("phaseIdx") : OneBlock.indexByBlocks(g.placed);
        g.phaseChoice = t.contains("phaseChoice") ? t.getInt("phaseChoice") : -1;
        g.doubleUntil = t.getLong("doubleUntil");
        g.grinderDay = t.contains("grinderDay") ? t.getInt("grinderDay") : -1;
        g.instaUntil = t.getLong("instaUntil");
        g.lastPowerup = t.getLong("lastPowerup");
        g.cache = t.contains("cache") ? BlockPos.of(t.getLong("cache")) : null;
        CompoundTag ms = t.getCompound("machinesAt");
        for (String k : ms.getAllKeys()) g.machines.put(BlockPos.of(Long.parseLong(k)), ms.getString(k));
        g.box = t.contains("box") ? BlockPos.of(t.getLong("box")) : null;
        g.boxUsed = t.getBoolean("boxUsed");
        g.boxCloseAt = t.getLong("boxCloseAt");
        ListTag bl = t.getList("boards", Tag.TAG_COMPOUND);
        for (int i = 0; i < bl.size(); i++) g.boards.put(BlockPos.of(bl.getCompound(i).getLong("pos")), bl.getCompound(i).getString("gun"));
        for (long k : t.getLongArray("placedBlocks")) g.placedBlocks.add(k);
        for (long k : t.getLongArray("lamps")) g.lamps.add(BlockPos.of(k));
        ListTag zl = t.getList("ziplines", Tag.TAG_COMPOUND);
        for (int i = 0; i < zl.size(); i++) {
            CompoundTag l = zl.getCompound(i);
            g.lines.add(new Gear.Line(l.getInt("id"), BlockPos.of(l.getLong("a")), BlockPos.of(l.getLong("b")), l.getUUID("owner"), l.getInt("hpA"), l.getInt("hpB")));
        }
        ListTag sn = t.getList("snuffed", Tag.TAG_COMPOUND);
        for (int i = 0; i < sn.size(); i++) g.snuffed.put(sn.getCompound(i).getLong("pos"),
                net.minecraft.nbt.NbtUtils.readBlockState(net.minecraft.core.registries.BuiltInRegistries.BLOCK.asLookup(), sn.getCompound(i).getCompound("was")));
        for (Tag x : t.getList("met", Tag.TAG_STRING)) g.met.add(x.getAsString());
        for (Tag x : t.getList("beaten", Tag.TAG_STRING)) g.beaten.add(x.getAsString());
        for (long x : t.getLongArray("grinders")) g.grinders.add(x);
        for (long x : t.getLongArray("presses")) g.presses.add(x);
        g.keyForge = t.getLong("keyForge");
        g.hallDoor = t.getLong("hallDoor");
        g.keyMade = t.getBoolean("keyMade");
        g.hallOpen = t.getBoolean("hallOpen");
        g.won = t.getBoolean("won");
        Tarot.load(g, t);
        g.firstKeyRound = t.contains("firstKeyRound") ? t.getInt("firstKeyRound") : -1;
        g.ending = t.getString("ending");
        g.ferryId = t.hasUUID("ferryId") ? t.getUUID("ferryId") : null;
        g.ferryAt = t.contains("ferryAt") ? BlockPos.of(t.getLong("ferryAt")) : null;
        g.balloonAt = t.contains("balloonAt") ? BlockPos.of(t.getLong("balloonAt")) : null;
        g.startZone = t.getString("startZone");
        NbConfig.startAt(g.startZone);
        readBarricades(t, "barricades", g.oldBarricades);
        readBarricades(t, "barricadeFrames", g.barricades);
        CompoundTag st = t.getCompound("sites");
        for (String k : st.getAllKeys()) {
            CompoundTag s = st.getCompound(k);
            Site x = new Site();
            x.min = BlockPos.of(s.getLong("min"));
            x.max = BlockPos.of(s.getLong("max"));
            for (long p : s.getLongArray("spawns")) x.spawns.add(BlockPos.of(p));
            for (long p : s.getLongArray("ambushes")) x.ambushes.add(BlockPos.of(p));
            ListTag en = s.getList("ends", Tag.TAG_COMPOUND);
            for (int i = 0; i < en.size(); i++) {
                CompoundTag n = en.getCompound(i);
                x.ends.add(new SiteEnd(BlockPos.of(n.getLong("at")), n.getInt("side") & 3, n.getBoolean("open")));
            }
            g.sites.put(k, x);
        }
        ListTag isl = t.getList("islands", Tag.TAG_COMPOUND);
        for (int i = 0; i < isl.size(); i++) {
            CompoundTag it = isl.getCompound(i);
            Island x = new Island();
            x.name = it.getString("name");
            x.center = BlockPos.of(it.getLong("center"));
            x.radius = it.getInt("radius");
            x.stall = BlockPos.of(it.getLong("stall"));
            x.machines = it.getBoolean("machines");
            x.guns = it.getBoolean("guns");
            x.reach = it.getInt("reach");
            x.animalDay = it.getInt("animalDay");
            x.nest = it.getInt("nest");
            for (long stone : it.getLongArray("stones")) x.stones.add(stone);
            g.islands.add(x);
        }
        g.grid = t.getBoolean("grid");
        g.themed = t.getInt("themed");
        ListTag tl = t.getList("tiles", Tag.TAG_COMPOUND);
        for (int i = 0; i < tl.size(); i++) {
            CompoundTag it = tl.getCompound(i);
            Tile x = new Tile();
            x.kind = it.getString("kind");
            x.cx = it.getInt("cx");
            x.cz = it.getInt("cz");
            x.level = it.getInt("level");
            x.open = it.getInt("open");
            x.gate = it.getInt("gate");
            x.zone = it.getString("zone");
            x.up = it.getInt("up");
            x.island = it.getString("island");
            x.in = it.getString("in");
            x.opened = it.getBoolean("opened");
            x.seed = it.getLong("seed");
            x.path = it.getString("path");
            x.wander = it.getInt("wander");
            x.relief = it.getInt("relief");
            x.crags = it.getInt("crags");
            x.joined = it.getInt("joined");
            x.fresh = it.getBoolean("fresh");
            x.deep = it.getBoolean("deep");
            g.tiles.add(x);
        }
        ListTag sl = t.getList("structures", Tag.TAG_COMPOUND);
        for (int i = 0; i < sl.size(); i++) {
            CompoundTag it = sl.getCompound(i);
            Structure x = new Structure();
            x.name = it.getString("name");
            x.zone = it.getString("zone");
            x.center = BlockPos.of(it.getLong("center"));
            x.side = it.getInt("side");
            x.state = it.getInt("state");
            x.arena = it.getString("arena");
            x.deck = it.getInt("deck");
            x.arenaSlot = it.getInt("arenaSlot");
            x.opened = it.getBoolean("opened");
            g.structures.add(x);
        }
        for (long src : t.getLongArray("sources")) g.sources.add(src);
        g.tieredSources = t.getBoolean("tieredSources");
        g.variedStart = t.getBoolean("variedStart");
        long[] sLeft = t.getLongArray("sourceLeft");
        for (int i = 0; i + 1 < sLeft.length; i += 2) g.sourceLeft.put(sLeft[i], (int) sLeft[i + 1]);
        g.keys = t.getInt("keys");
        CompoundTag pn = t.getCompound("placeNotes");
        for (String k : pn.getAllKeys()) {
            java.util.List<String> l = new java.util.ArrayList<>();
            for (Tag x : pn.getList(k, Tag.TAG_STRING)) l.add(x.getAsString());
            g.placeNotes.put(k, l);
        }
        CompoundTag zo = t.getCompound("zoneOpened");
        for (String k : zo.getAllKeys()) g.zoneOpened.put(k, zo.getInt(k));
        ListTag list = t.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag pt = list.getCompound(i);
            RunPlayer rp = new RunPlayer();
            ListTag perks = pt.getList("perks", Tag.TAG_STRING);
            for (int j = 0; j < perks.size(); j++) rp.perks.add(perks.getString(j));
            rp.selfRevives = pt.getInt("selfRevives");
            rp.gear = pt.getString("gear");
            rp.passive = pt.getString("passive");
            Gear.Kind was = Gear.Kind.of(rp.gear);
            if (was != null && was.passive && rp.passive.isEmpty()) {        // saved before 0.189.0: one slot for both
                rp.passive = rp.gear;
                rp.gear = "";
            }
            rp.purse = pt.getInt("purse");
            Worn.load(rp.pack, pt.getList("pack", Tag.TAG_COMPOUND));
            rp.cacheNight = pt.getInt("cacheNight");
            rp.sparedNight = pt.getInt("sparedNight");
            rp.devilDay = pt.getInt("devilDay");
            rp.devilBack = pt.getInt("devilBack");
            long[] hens = pt.getLongArray("henHouses");
            for (int h = 0; h + 1 < hens.length; h += 2) rp.hens.put(hens[h], (int) hens[h + 1]);
            rp.assistRevivesUsed = pt.getInt("assistRevives");
            rp.kills = pt.getInt("kills");
            rp.downs = pt.getInt("downs");
            rp.revives = pt.getInt("revives");
            rp.emeralds = pt.getDouble("emeralds");
            rp.emeraldCarry = pt.getDouble("carry");
            rp.downed = pt.getBoolean("downed");
            rp.downPos = BlockPos.of(pt.getLong("downPos"));
            rp.downDim = pt.getString("downDim");
            rp.lastDown = pt.getLong("lastDown");
            g.players.put(pt.getUUID("id"), rp);
        }
        return g;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        t.putBoolean("init", initialized);
        t.putBoolean("void", isVoid);
        t.putBoolean("over", over);
        t.putInt("run", run);
        t.putInt("baseX", baseX);
        t.putInt("baseZ", baseZ);
        t.putLong("origin", origin.asLong());
        t.putInt("round", round);
        t.putBoolean("active", roundActive);
        if (cache != null) t.putLong("cache", cache.asLong());
        CompoundTag ms = new CompoundTag();
        machines.forEach((p, id) -> ms.putString(Long.toString(p.asLong()), id));
        t.put("machinesAt", ms);
        t.putBoolean("bloodMoon", bloodMoon);
        t.putBoolean("cleared", nightCleared);
        t.putInt("toSpawn", toSpawn);
        t.putInt("bossToSpawn", bossToSpawn);
        t.putInt("roundTotal", roundTotal);
        t.putLong("placed", placed);
        t.putInt("phaseIdx", phaseIdx);
        t.putInt("phaseChoice", phaseChoice);
        t.putLong("doubleUntil", doubleUntil);
        t.putInt("grinderDay", grinderDay);
        t.putLong("instaUntil", instaUntil);
        t.putLong("lastPowerup", lastPowerup);
        if (box != null) t.putLong("box", box.asLong());
        t.putBoolean("boxUsed", boxUsed);
        t.putLong("boxCloseAt", boxCloseAt);
        ListTag bl = new ListTag();
        for (Map.Entry<BlockPos, String> e : boards.entrySet()) {
            CompoundTag bt = new CompoundTag();
            bt.putLong("pos", e.getKey().asLong());
            bt.putString("gun", e.getValue());
            bl.add(bt);
        }
        t.put("boards", bl);
        writeBarricades(t, "barricades", oldBarricades);
        writeBarricades(t, "barricadeFrames", barricades);
        CompoundTag st = new CompoundTag();
        for (Map.Entry<String, Site> e : sites.entrySet()) {
            CompoundTag s = new CompoundTag();
            s.putLong("min", e.getValue().min.asLong());
            s.putLong("max", e.getValue().max.asLong());
            s.putLongArray("spawns", e.getValue().spawns.stream().mapToLong(BlockPos::asLong).toArray());
            s.putLongArray("ambushes", e.getValue().ambushes.stream().mapToLong(BlockPos::asLong).toArray());
            ListTag en = new ListTag();
            for (SiteEnd x : e.getValue().ends) {
                CompoundTag n = new CompoundTag();
                n.putLong("at", x.at.asLong());
                n.putInt("side", x.side);
                n.putBoolean("open", x.open);
                en.add(n);
            }
            s.put("ends", en);
            st.put(e.getKey(), s);
        }
        t.put("sites", st);
        t.putLongArray("placedBlocks", placedBlocks.toLongArray());
        t.putLongArray("lamps", lamps.stream().mapToLong(BlockPos::asLong).toArray());
        ListTag zl = new ListTag();
        for (Gear.Line x : lines) {
            CompoundTag l = new CompoundTag();
            l.putInt("id", x.id);
            l.putLong("a", x.a.asLong());
            l.putLong("b", x.b.asLong());
            l.putUUID("owner", x.owner);
            l.putInt("hpA", x.hpA);
            l.putInt("hpB", x.hpB);
            zl.add(l);
        }
        t.put("ziplines", zl);
        ListTag sn = new ListTag();
        snuffed.forEach((pos, was) -> {
            CompoundTag l = new CompoundTag();
            l.putLong("pos", pos);
            l.put("was", net.minecraft.nbt.NbtUtils.writeBlockState(was));
            sn.add(l);
        });
        t.put("snuffed", sn);
        ListTag metList = new ListTag();
        for (String m : met) metList.add(StringTag.valueOf(m));
        t.put("met", metList);
        ListTag beatenList = new ListTag();
        for (String m : beaten) beatenList.add(StringTag.valueOf(m));
        t.put("beaten", beatenList);
        t.putLongArray("grinders", grinders.stream().mapToLong(Long::longValue).toArray());
        t.putLongArray("presses", presses.stream().mapToLong(Long::longValue).toArray());
        t.putLong("keyForge", keyForge);
        t.putLong("hallDoor", hallDoor);
        t.putBoolean("keyMade", keyMade);
        t.putBoolean("hallOpen", hallOpen);
        t.putBoolean("won", won);
        Tarot.save(this, t);
        t.putInt("firstKeyRound", firstKeyRound);
        t.putString("ending", ending == null ? "" : ending);
        if (ferryId != null) t.putUUID("ferryId", ferryId);
        if (ferryAt != null) t.putLong("ferryAt", ferryAt.asLong());
        if (balloonAt != null) t.putLong("balloonAt", balloonAt.asLong());
        t.putString("startZone", startZone == null ? "" : startZone);
        ListTag isl = new ListTag();
        for (Island x : islands) {
            CompoundTag it = new CompoundTag();
            it.putString("name", x.name);
            it.putLong("center", x.center.asLong());
            it.putInt("radius", x.radius);
            it.putLong("stall", x.stall.asLong());
            it.putBoolean("machines", x.machines);
            it.putBoolean("guns", x.guns);
            it.putInt("reach", x.reach);
            it.putInt("animalDay", x.animalDay);
            it.putInt("nest", x.nest);
            it.putLongArray("stones", x.stones);
            isl.add(it);
        }
        t.put("islands", isl);
        t.putBoolean("grid", grid);
        t.putInt("themed", themed);
        ListTag tl = new ListTag();
        for (Tile x : tiles) {
            CompoundTag it = new CompoundTag();
            it.putString("kind", x.kind);
            it.putInt("cx", x.cx);
            it.putInt("cz", x.cz);
            it.putInt("level", x.level);
            it.putInt("open", x.open);
            it.putInt("gate", x.gate);
            it.putString("zone", x.zone);
            it.putInt("up", x.up);
            it.putString("island", x.island);
            it.putString("in", x.in);
            it.putBoolean("opened", x.opened);
            if (x.seed != 0) {
                it.putLong("seed", x.seed);
                it.putString("path", x.path);
                it.putInt("wander", x.wander);
                it.putInt("relief", x.relief);
                it.putInt("crags", x.crags);
            }
            if (x.joined != 0) it.putInt("joined", x.joined);
            if (x.fresh) it.putBoolean("fresh", true);
            if (x.deep) it.putBoolean("deep", true);
            tl.add(it);
        }
        t.put("tiles", tl);
        ListTag sl = new ListTag();
        for (Structure x : structures) {
            CompoundTag it = new CompoundTag();
            it.putString("name", x.name);
            it.putString("zone", x.zone);
            it.putLong("center", x.center.asLong());
            it.putInt("side", x.side);
            it.putInt("state", x.state);
            if (!x.arena.isEmpty()) {
                it.putString("arena", x.arena);
                it.putInt("deck", x.deck);
                it.putInt("arenaSlot", x.arenaSlot);
                if (x.opened) it.putBoolean("opened", true);
            }
            sl.add(it);
        }
        t.put("structures", sl);
        t.putLongArray("sources", sources);
        t.putBoolean("tieredSources", tieredSources);
        t.putBoolean("variedStart", variedStart);
        long[] sLeft = new long[sourceLeft.size() * 2];
        int sAt = 0;
        for (java.util.Map.Entry<Long, Integer> x : sourceLeft.entrySet()) {
            sLeft[sAt++] = x.getKey();
            sLeft[sAt++] = x.getValue();
        }
        t.putLongArray("sourceLeft", sLeft);
        t.putInt("keys", keys);
        CompoundTag pn = new CompoundTag();
        placeNotes.forEach((k, v) -> {
            ListTag l = new ListTag();
            for (String x : v) l.add(StringTag.valueOf(x));
            pn.put(k, l);
        });
        t.put("placeNotes", pn);
        CompoundTag zo = new CompoundTag();
        for (java.util.Map.Entry<String, Integer> e : zoneOpened.entrySet()) zo.putInt(e.getKey(), e.getValue());
        t.put("zoneOpened", zo);
        ListTag list = new ListTag();
        for (Map.Entry<UUID, RunPlayer> e : players.entrySet()) {
            RunPlayer rp = e.getValue();
            CompoundTag pt = new CompoundTag();
            pt.putUUID("id", e.getKey());
            ListTag perks = new ListTag();
            for (String s : rp.perks) perks.add(StringTag.valueOf(s));
            pt.put("perks", perks);
            pt.putInt("selfRevives", rp.selfRevives);
            pt.putString("gear", rp.gear);
            if (!rp.passive.isEmpty()) pt.putString("passive", rp.passive);
            if (rp.purse > 0) pt.putInt("purse", rp.purse);
            if (!rp.pack.isEmpty()) pt.put("pack", Worn.save(rp.pack));
            pt.putInt("cacheNight", rp.cacheNight);
            pt.putInt("sparedNight", rp.sparedNight);
            pt.putInt("devilDay", rp.devilDay);
            pt.putInt("devilBack", rp.devilBack);
            pt.putLongArray("henHouses", rp.hens.entrySet().stream().flatMapToLong(x -> java.util.stream.LongStream.of(x.getKey(), x.getValue())).toArray());
            pt.putInt("assistRevives", rp.assistRevivesUsed);
            pt.putInt("kills", rp.kills);
            pt.putInt("downs", rp.downs);
            pt.putInt("revives", rp.revives);
            pt.putDouble("emeralds", rp.emeralds);
            pt.putDouble("carry", rp.emeraldCarry);
            pt.putBoolean("downed", rp.downed);
            pt.putLong("downPos", rp.downPos.asLong());
            if (!rp.downDim.isEmpty()) pt.putString("downDim", rp.downDim);
            pt.putLong("lastDown", rp.lastDown);
            list.add(pt);
        }
        t.put("players", list);
        return t;
    }

    private static void readBarricades(CompoundTag t, String key, Map<BlockPos, String> to) {
        ListTag l = t.getList(key, Tag.TAG_COMPOUND);
        for (int i = 0; i < l.size(); i++) to.put(BlockPos.of(l.getCompound(i).getLong("pos")), l.getCompound(i).getString("arm"));
    }

    private static void writeBarricades(CompoundTag t, String key, Map<BlockPos, String> from) {
        ListTag l = new ListTag();
        for (Map.Entry<BlockPos, String> e : from.entrySet()) {
            CompoundTag b = new CompoundTag();
            b.putLong("pos", e.getKey().asLong());
            b.putString("arm", e.getValue());
            l.add(b);
        }
        t.put(key, l);
    }
}
