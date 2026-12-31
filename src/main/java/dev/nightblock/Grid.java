package dev.nightblock;

import net.minecraft.world.item.Items;
import dev.nightblock.GameState.Tile;
import dev.nightblock.NbConfig.IslandDef;
import dev.nightblock.NbConfig.StructureDef;
import dev.nightblock.NbConfig.ZoneDef;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The run's islands laid out like the rooms of a dungeon. Space around the home block is cut into cells; each cell
 * holds one tile: a piece of road (a straight, a bend, a fork, a crossroads, a stairway to the level above or below) or
 * a room (one of the sky islands of islands.json, with its stall, machines and gun boards). A new tile always goes in
 * a free cell that an existing road points at, so everything hangs together - but no tile touches the next: there is
 * a gap between every two, and building across it is the players' job.
 *
 * Rooms come on the nights islands always came. A room needs a road to hang off, so when there is no road end to spare
 * a junction arrives with it. On nights with no room a piece of road arrives by itself. Some roads end at a locked
 * gate that names the place behind it; the cell behind a gate is kept empty for that place.
 *
 * The map is made of zones (zones.json). The first is the zone around the home block. Each has a structure
 * (Structures) whose vault gives a key; a key opens one gate, the zone behind it gets its first piece of road at once,
 * and from then on something arrives there every night: its own roads, its own islands, later its own structure.
 * The other gates to that zone become plain arches. A tile belongs to one zone and only joins on to its own zone.
 *
 * Sides are 0 north (-z), 1 east (+x), 2 south (+z), 3 west (-x).
 */
final class Grid {
    private Grid() {}

    static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};
    private static final String[] SIDE = {"north", "east", "south", "west"};
    private static final Direction[] DIR = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    /** How far down and up the roads may wind. Lower than this and a player on the road would count as fallen. */
    private static final int LOWEST = -1, HIGHEST = 3;
    static final String GATE_TAG = "nightblock_gate";

    static int cell() {
        return Mth.clamp(NbConfig.settings.gridCell, 24, 48);
    }

    static int levelHeight() {
        return Mth.clamp(NbConfig.settings.gridLevel, 8, Math.min(16, 2 * arm() - 3));
    }

    /** The blocks of nothing between one piece and the next. */
    static int gap() {
        return Mth.clamp(NbConfig.settings.gridGap, 4, 12) / 2 * 2;
    }

    /** How far a road reaches from the middle of its cell: half a gap short of the edge. */
    static int arm() {
        return cell() / 2 - gap() / 2;
    }

    private static int opp(int side) {
        return (side + 2) & 3;
    }

    /** The top block of the road in the middle of that cell. */
    static BlockPos centre(GameState gs, int cx, int cz, int level) {
        return gs.origin.offset(cx * cell(), level * levelHeight(), cz * cell());
    }

    private static boolean road(Tile t) {
        return !t.kind.equals("home") && !t.kind.equals("room") && !t.kind.equals("structure") && !t.kind.equals("annex") && !t.kind.equals("site");
    }

    /** A gate that is still locked. */
    private static boolean locked(Tile t) {
        return t.gate >= 0 && !t.opened;
    }

    /** A gate that was unlocked, or whose zone was opened through another gate: the arm ends at an arch, not at nothing. */
    private static boolean plainArch(Tile t) {
        return t.gate >= 0 && t.opened && t.zone.isEmpty();
    }

    /** Whether something on the map meets the end of a destination's causeway there (0.83.0): a road, an island, another site. */
    static boolean met(GameState gs, String site, BlockPos end, int side) {
        for (Tile t : gs.tiles) {
            if (!t.kind.equals("site") || !site.equals(t.island) || (t.open & (1 << side)) == 0) continue;
            BlockPos c = centre(gs, t.cx, t.cz, t.level);
            // The end is in this cell (the middle of an even cell is a block off when turned).
            if (Math.abs(end.getX() - c.getX()) > cell() / 2 || Math.abs(end.getZ() - c.getZ()) > cell() / 2) continue;
            Tile n = at(gs, t.cx + DX[side], t.cz + DZ[side], t.level);
            if (n == null) continue;
            if (n.kind.equals("home") || n.kind.equals("structure")) return true;
            if ((n.open & (1 << opp(side))) != 0 && exitLevel(n, opp(side)) == t.level) return true;
        }
        return false;
    }

    /** The level a tile's opening on that side is at: its own, or one up at the high end of a stairway. */
    static int exitLevel(Tile t, int side) {
        return t.level + (t.up == side ? 1 : 0);
    }

    static Tile at(GameState gs, int cx, int cz, int level) {
        for (Tile t : gs.tiles) {
            if (t.cx == cx && t.cz == cz && (t.level == level || ((t.up >= 0 || t.deep || t.kind.equals("structure")) && t.level + 1 == level))) return t;
        }
        return null;
    }

    /** Kept empty: the cell behind a gate. */
    static boolean reserved(GameState gs, int cx, int cz, int level) {
        for (Tile t : gs.tiles) {
            if (!locked(t) || t.cx + DX[t.gate] != cx || t.cz + DZ[t.gate] != cz) continue;
            int lv = exitLevel(t, t.gate);
            if (lv == level || lv - 1 == level && Dungeon.underground(t.zone)) return true;     // and under it, where stairs go down
        }
        return false;
    }

    private static boolean free(GameState gs, int cx, int cz, int level) {
        if (cx == 0 && cz == 0) return false; // nothing over or under the home block
        return level >= LOWEST && level <= HIGHEST && at(gs, cx, cz, level) == null && !reserved(gs, cx, cz, level);
    }

    /** A road (or a side of the home block) pointing at a free cell. */
    private record End(Tile from, int side, int cx, int cz, int level) {}

    /** zone: "" for the zone around the home block. home: the sides of the home block itself (that zone only). */
    private static List<End> ends(GameState gs, String zone, boolean roads, boolean home) {
        List<End> out = new ArrayList<>();
        for (Tile t : gs.tiles) {
            boolean isHome = t.kind.equals("home"), site = t.kind.equals("site");
            if (t.deep || !t.in.equals(zone) || (isHome ? !home : !roads || !(road(t) || site))) continue;
            for (int s = 0; s < 4; s++) {
                if ((t.open & (1 << s)) == 0 || (t.gate == s && !plainArch(t))) continue;
                int cx = t.cx + DX[s], cz = t.cz + DZ[s], lv = exitLevel(t, s);
                if (free(gs, cx, cz, lv)) out.add(new End(t, s, cx, cz, lv));
            }
        }
        return out;
    }

    /** Where a zone began: the home block, or the first tile behind its gate. */
    private static int[] heart(GameState gs, String zone) {
        if (!zone.isEmpty()) for (Tile t : gs.tiles) if (t.in.equals(zone)) return new int[]{t.cx, t.cz, t.level};
        return new int[]{0, 0, 0};
    }

    /**
     * Nearest the zone's heart first, give or take: the map grows as a cluster with the odd long arm, not as one road
     * marching off for ever.
     */
    private static void nearestFirst(GameState gs, String zone, List<End> ends, Random rng) {
        int[] h = heart(gs, zone);
        Map<End, Double> score = new java.util.IdentityHashMap<>();
        for (End e : ends) score.put(e, Math.abs(e.cx - h[0]) + Math.abs(e.cz - h[1]) + 2.0 * Math.abs(e.level - h[2]) + rng.nextDouble() * 2.5);
        ends.sort((a, b) -> Double.compare(score.get(a), score.get(b)));
    }

    /**
     * How much room every part of the map has left to grow: for each zone, the roads (and sides of the home block)
     * pointing at free cells; for each locked gate, the free cells next to the cell kept behind it.
     */
    static Map<String, Integer> room(GameState gs) {
        Map<String, Integer> out = new java.util.HashMap<>();
        for (Tile t : gs.tiles) {
            if (!out.containsKey(t.in)) out.put(t.in, ends(gs, t.in, true, t.in.isEmpty()).size());
            if (!locked(t)) continue;
            int cx = t.cx + DX[t.gate], cz = t.cz + DZ[t.gate], lv = exitLevel(t, t.gate), n = 0;
            for (int d = 0; d < 4; d++) if (d != opp(t.gate) && free(gs, cx + DX[d], cz + DZ[d], lv)) n++;
            out.put("gate " + t.cx + "," + t.cz + "," + t.level, n);
        }
        return out;
    }

    /**
     * True when what was just added to the map took the last way out from some other part of it (or from its own
     * zone): a zone with no road pointing at a free cell can never get another island, and so never its key.
     */
    static boolean starves(Map<String, Integer> before, GameState gs) {
        Map<String, Integer> now = room(gs);
        for (Map.Entry<String, Integer> e : before.entrySet()) {
            if (e.getValue() > 0 && now.getOrDefault(e.getKey(), 0) == 0) return true;
        }
        return false;
    }

    private static int lockedGates(GameState gs) {
        int n = 0;
        for (Tile t : gs.tiles) if (locked(t)) n++;
        return n;
    }

    /** The zones behind gates that no key has opened yet, in zones.json order. */
    static List<String> lockedZones(GameState gs) {
        List<String> out = new ArrayList<>();
        for (int i = 1; i < NbConfig.zones.size(); i++) {
            ZoneDef z = NbConfig.zones.get(i);
            if (!z.name.isEmpty() && !gs.zoneOpened.containsKey(z.name)) out.add(z.name);
        }
        return out;
    }

    private static boolean known(String zone) {
        for (int i = 1; i < NbConfig.zones.size(); i++) if (NbConfig.zones.get(i).name.equalsIgnoreCase(zone)) return true;
        return false;
    }

    private static Random rng(ServerLevel level, GameState gs) {
        return new Random(level.getSeed() * 31 + gs.run * 1_000_003L + gs.tiles.size() * 7919L + gs.round * 104_729L);
    }

    private static void home(GameState gs) {
        if (!gs.tiles.isEmpty()) return;
        Tile h = new Tile();
        h.kind = "home";
        h.open = 15;
        gs.tiles.add(h);
        gs.setDirty();
    }

    // ---------------------------------------------------------------- what arrives when

    /** At the start of a run (night 0) and after every night survived. */
    static void afterNight(ServerLevel level, GameState gs) {
        arrive(level, gs);
        source(level, gs);
    }

    /** With source tiers: never a day with nothing to dig but the home block. The newest road gets a source block then. */
    private static void source(ServerLevel level, GameState gs) {
        if (!gs.tieredSources || !NbConfig.settings.sourceBlocks || gs.round < 1 || Sources.live(gs)) return;
        Random rng = rng(level, gs);
        for (int i = gs.tiles.size() - 1; i >= 0; i--) {
            Tile t = gs.tiles.get(i);
            if (road(t) && !t.deep && t.up == 0 && Sources.somewhere(level, gs, middle(gs, t), 5, null, rng)) return;
        }
    }

    private static void arrive(ServerLevel level, GameState gs) {
        Machines.catchUp(level, gs);
        home(gs);
        boolean came = false;
        // Designs without a pool: night-0 ones stand beside the home block from the start, the others
        // come one a night, in list order.
        for (IslandDef d : NbConfig.islands) {
            if (d != null && d.name != null && !IslandPlan.pooled(d) && d.afterNight <= 0 && !Islands.has(gs, d.name)) room(level, gs, "", d, -1, true);
        }
        if (gs.round <= 0) {
            // The shop the run starts with, beside the home block (0.98.0).
            IslandPlan first = Islands.plan(level, gs);
            if (NbConfig.settings.startShop && !first.order.isEmpty() && !Islands.has(gs, first.order.get(0).name))
                room(level, gs, "", first.dressed(first.order.get(0)), 0, true);
            // And one or two small places, never the same few (0.152.0). One side of the block always stays free for the road.
            if (gs.variedStart) for (IslandDef d : first.openings(gs.startZone.isEmpty() && !NbConfig.zones.isEmpty() ? NbConfig.zones.get(0).name : gs.startZone))
                if (!Islands.has(gs, d.name)) room(level, gs, "", d, -1, true);
            return;
        }
        for (IslandDef d : NbConfig.islands) {
            if (d == null || d.name == null || IslandPlan.pooled(d) || d.afterNight <= 0 || d.afterNight > gs.round || Islands.has(gs, d.name)) continue;
            came |= room(level, gs, "", d, -1, false);
            break;
        }
        IslandPlan plan = Islands.plan(level, gs);
        for (int i = 0; i < plan.order.size(); i++) {
            IslandDef d = plan.order.get(i);
            if (Islands.has(gs, d.name)) continue;
            if (Islands.night(gs, plan, i) <= gs.round) came |= room(level, gs, "", plan.dressed(d), i, false);
            break;
        }
        ZoneDef start = NbConfig.zone("");
        // 0.152.0: the first of the home zone's own shops comes early; the rest of its islands after the run's own.
        int early = NbConfig.settings.zoneShopNight;
        if (start != null && gs.variedStart && early > 0 && gs.round >= early) {
            IslandDef shop = null;
            boolean here = false;
            for (IslandDef d : plan.rooms(start)) {
                if (!IslandPlan.pooled(d)) continue;
                if (shop == null) shop = d;
                here |= Islands.has(gs, d.name);
            }
            if (shop != null && !here) came |= room(level, gs, "", plan.dressed(shop), -1, false);
        }
        // 0.132.0: the home zone's own islands (zones.json "rooms") come too, once the run's own are all here.
        if (start != null && !came && plan.order.stream().allMatch(d -> Islands.has(gs, d.name))) {
            IslandDef own = nextRoom(gs, plan, start);
            if (own != null) came |= room(level, gs, "", own, -1, false);
        }
        if (start != null) came |= structureDue(level, gs, "", start, gs.round);
        if (start != null && !came) came |= destinationDue(level, gs, "", start, gs.round);
        // Endless islands: once the plan's islands are all here, one more every so many nights.
        if (Islands.endlessDue(level, gs)) {
            IslandDef e = Islands.endlessNext(level, gs, rng(level, gs));
            if (e != null) came |= room(level, gs, "", e, -1, false);
        }

        // Every zone that a key has opened gets something each night until it is finished.
        boolean elsewhere = false;
        List<String> finished = new ArrayList<>();
        if (homeFinished(gs, plan, start)) finished.add("");
        for (int i = 1; i < NbConfig.zones.size(); i++) {
            ZoneDef z = NbConfig.zones.get(i);
            Integer since = gs.zoneOpened.get(z.name);
            if (since == null) continue;
            int r = zoneNight(level, gs, z, gs.round - since);
            if (r == 1) elsewhere = true;
            else if (r == 0) finished.add(z.name);
        }
        if (came || elsewhere) return;
        // A quiet night. Now and then a bonus for a finished zone: an island this run did not pick, or a second
        // structure. Otherwise a piece of road, in the home zone or a finished one.
        Random rng = rng(level, gs);
        int every = NbConfig.settings.bonusNights;
        if (!finished.isEmpty() && every > 0 && gs.round % every == 0 && bonus(level, gs, finished.get(rng.nextInt(finished.size())), plan, rng)) return;
        if (!finished.contains("")) finished.add("");
        road(level, gs, finished.get(rng.nextInt(finished.size())), 1, null, true);
    }

    /** The zone round the home block is finished when every island of this run is here and its structure is cleared. */
    private static boolean homeFinished(GameState gs, IslandPlan plan, ZoneDef start) {
        for (IslandDef d : plan.order) if (!Islands.has(gs, d.name)) return false;
        for (IslandDef d : NbConfig.islands) if (d != null && d.name != null && !IslandPlan.pooled(d) && !Islands.has(gs, d.name)) return false;
        if (start != null && nextRoom(gs, plan, start) != null) return false;
        if (start == null || start.structure == null || start.structure.name == null || start.structure.name.isEmpty()) return true;
        GameState.Structure st = Structures.byName(gs, start.structure.name);
        return st != null && st.state == 2;
    }

    /** Something extra for a finished zone: its second structure, or one of the island designs this run left out. */
    private static boolean bonus(ServerLevel level, GameState gs, String zone, IslandPlan plan, Random rng) {
        ZoneDef z = NbConfig.zone(zone);
        StructureDef second = z == null ? null : z.second;
        boolean canSecond = second != null && second.name != null && !second.name.isEmpty() && Structures.byName(gs, second.name) == null && !Devour.resting(gs, second.name);
        List<IslandDef> spare = new ArrayList<>();
        for (IslandDef d : NbConfig.islands) {
            if (d != null && d.name != null && IslandPlan.drawn(d) && !plan.order.contains(d) && !Islands.has(gs, d.name)) spare.add(d);
        }
        // A zone with shops of its own has those it left out before anybody else's (0.145.0).
        List<IslandDef> own = new ArrayList<>(), come = plan.rooms(z);
        if (z != null && z.rooms != null) for (IslandDef d : z.rooms) if (d != null && d.name != null && IslandPlan.pooled(d) && !come.contains(d) && !Islands.has(gs, d.name)) own.add(d);
        if (!own.isEmpty()) spare = own;
        if (canSecond && (spare.isEmpty() || rng.nextBoolean()) && structure(level, gs, zone, second)) return true;
        if (spare.isEmpty()) return false;
        return room(level, gs, zone, plan.dressed(spare.get(rng.nextInt(spare.size()))), -1, false);
    }

    private static IslandDef nextRoom(GameState gs, IslandPlan plan, ZoneDef z) {
        for (IslandDef d : plan.rooms(z)) if (!Islands.has(gs, d.name)) return plan.dressed(d);
        return null;
    }

    /**
     * One night in a zone behind a gate, "nights" nights after it was opened: its structure when that is due, else an
     * island and a piece of road by turns. 1: something came. 0: the zone is finished (every island here, its
     * structure cleared). 2: nothing came, and it is waiting for the players to clear its structure.
     */
    private static int zoneNight(ServerLevel level, GameState gs, ZoneDef z, int nights) {
        if (structureDue(level, gs, z.name, z, nights)) return 1;
        if (destinationDue(level, gs, z.name, z, nights)) return 1;
        IslandDef next = nextRoom(gs, Islands.plan(level, gs), z);
        boolean has = z.structure != null && z.structure.name != null && !z.structure.name.isEmpty();
        GameState.Structure st = has ? Structures.byName(gs, z.structure.name) : null;
        if (next == null) {
            if (!has || (st != null && st.state == 2)) return 0;
            if (st != null) return 2;
        } else if (nights % 2 == 1) return room(level, gs, z.name, next, -1, false) ? 1 : 2;
        return road(level, gs, z.name, 1, null, true) != null ? 1 : 2;
    }

    /** The zone's next destination that has not come yet, once its night is here (one a night at most). */
    private static boolean destinationDue(ServerLevel level, GameState gs, String zone, ZoneDef z, int nights) {
        if (z.destinations == null) return false;
        for (NbConfig.DestinationDef d : z.destinations) {
            if (d == null || d.name == null || d.name.isEmpty() || nights < d.afterNight || hasSite(gs, d.name)) continue;
            if (Devour.resting(gs, d.name)) continue;
            return destination(level, gs, zone, d);
        }
        return false;
    }

    /** /nb debug destination [name]: the named one (or the first not here yet), in its zone, now. */
    static boolean forceDestination(ServerLevel level, GameState gs, String name) {
        for (ZoneDef z : NbConfig.zones) {
            if (z == null || z.destinations == null) continue;
            for (NbConfig.DestinationDef d : z.destinations) {
                if (d == null || d.name == null) continue;
                if (name.isEmpty() ? hasSite(gs, d.name) : !d.name.equalsIgnoreCase(name.trim())) continue;
                String zone = z == NbConfig.zone("") ? "" : z.name;
                return destination(level, gs, zone, d);
            }
        }
        return false;
    }

    static boolean hasSite(GameState gs, String name) {
        for (Tile t : gs.tiles) if (t.kind.equals("site") && name.equals(t.island)) return true;
        return false;
    }

    /**
     * A destination (0.69.0): its map turned every way and tried against every open road end, so that one of its
     * entrances meets the road. All its cells are taken at once; its other entrances become ways on for later roads.
     */
    static boolean destination(ServerLevel level, GameState gs, String zone, NbConfig.DestinationDef dd) {
        Destinations.TMap m = Destinations.map(dd.map);
        if (m == null) {
            Nightblock.LOG.warn("Nightblock: destination {} has no map \"{}\"", dd.name, dd.map);
            return false;
        }
        if (Dungeon.deep(gs, zone)) return false;
        Random rng = rng(level, gs);
        List<End> ends = ends(gs, zone, true, false);
        if (ends.size() < 2) {
            road(level, gs, zone, 2, null, true);
            ends = ends(gs, zone, true, false);
        }
        nearestFirst(gs, zone, ends, rng);
        Map<String, Integer> before = room(gs);
        Fitting f = new Fitting(level, gs, zone, dd, m, before, rng);
        List<Tile> way = new ArrayList<>();
        Fit fit = null;
        for (End e : ends) if ((fit = f.at(e)) != null) break;
        // 0.186.0: no road end with room for it. It brings a stretch of road of its own, as short as will do, to the
        // nearest place that has; and if no road gets there, it comes down in the nearest open space (see leap).
        for (int n = 1; n <= ownRoad && fit == null; n++) for (End e : ends) if ((fit = f.lead(e, n, way)) != null) break;
        if (fit == null && ownRoad != 0) fit = f.leap();
        if (fit == null) {
            Nightblock.LOG.warn("Nightblock: no room on the grid for destination {} ({} road ends; cells taken {}, something built there {}, would shut a zone in {})", dd.name, ends.size(), f.taken, f.blocked, f.starved);
            return false;
        }
        for (Tile t : way) build(level, gs, t, rng);
        if (!way.isEmpty()) announce(level, gs, way);
        int r = fit.r, w = r % 2 == 0 ? m.w : m.h, h = r % 2 == 0 ? m.h : m.w;
        Destinations.Built b = Destinations.build(level, gs, zone, dd, m, fit.corner, r, rng);
        gs.setDirty();
        BlockPos mid = fit.corner.offset(w / 2, 0, h / 2);
        WorldMap.note(gs, dd.name, dd.desc, b.shop(), m.entrances.size() > 1 ? "It has " + m.entrances.size() + " ways in." : "");
        Notices.all(level, Notices.card(b.shop().isEmpty() ? Items.FILLED_MAP : Items.EMERALD, ChatFormatting.GOLD, dd.name, b.shop().isEmpty() ? dd.desc : b.shop(),
                dd.name + " has drifted in. " + dd.desc + (b.shop().isEmpty() ? "" : " " + b.shop())).map().at(mid));
        Nightblock.LOG.info("Destination {} ({}x{} cells, turned {}) at {} {}, shop: {}", dd.name, m.cw, m.ch, r * 90, fit.corner.toShortString(),
                fit.leapt ? "in open space" : way.isEmpty() ? "at a road's end" : "with " + way.size() + " of its own road", b.shop());
        return true;
    }

    /** The longest stretch of road, in cells, a destination may bring with it. 0: it only goes where a road already leads; -1: there, or in open space (both for FitRuns). */
    static int ownRoad = 4;

    /** Where a destination goes: turned r quarters, its north-west block at corner. Its cells are on the map already. */
    private record Fit(int r, BlockPos corner, boolean leapt) {}

    /** Looks for a place for one destination. Whatever it finds, it leaves its tiles on the map; what does not fit, it takes off again. */
    private static final class Fitting {
        final ServerLevel level;
        final GameState gs;
        final String zone;
        final NbConfig.DestinationDef dd;
        final Destinations.TMap m;
        final Map<String, Integer> before;
        final Random rng;
        /** Whether the space at a corner is empty, turned lengthways or not: looked at once each. */
        final Map<String, Boolean> clear = new java.util.HashMap<>();
        /** Why it did not fit, for the log. */
        int taken, blocked, starved;

        Fitting(ServerLevel level, GameState gs, String zone, NbConfig.DestinationDef dd, Destinations.TMap m, Map<String, Integer> before, Random rng) {
            this.level = level;
            this.gs = gs;
            this.zone = zone;
            this.dd = dd;
            this.m = m;
            this.before = before;
            this.rng = rng;
        }

        /** With one of its entrances at that road's end. */
        Fit at(End e) {
            List<Integer> turns = new ArrayList<>(List.of(0, 1, 2, 3));
            Collections.shuffle(turns, rng);
            List<Destinations.Entrance> ins = new ArrayList<>(m.entrances);
            Collections.shuffle(ins, rng);
            for (int r : turns) for (Destinations.Entrance en : ins) {
                if (((en.side() + r) & 3) != opp(e.side)) continue;
                int[] ce = Destinations.turn(en.ci(), en.cj(), r, m.cw, m.ch);
                BlockPos corner = take(e.cx - ce[0], e.cz - ce[1], e.level, r);
                if (corner != null) return new Fit(r, corner, false);
            }
            return null;
        }

        /** At the end of a stretch of new road, n cells long and all in one, from that road's end. way: its cells. */
        Fit lead(End e, int n, List<Tile> way) {
            if (n == 0) return at(e);
            List<Integer> sides = new ArrayList<>(List.of(0, 1, 2, 3));
            sides.remove((Integer) opp(e.side));
            Collections.shuffle(sides, rng);
            for (int s : sides) {
                int nx = e.cx + DX[s], nz = e.cz + DZ[s];
                if (!free(gs, nx, nz, e.level)) continue;
                Tile t = new Tile(), last = way.isEmpty() ? null : way.get(way.size() - 1);
                t.kind = s == e.side ? "hall" : "elbow";
                t.cx = e.cx;
                t.cz = e.cz;
                t.level = e.level;
                t.open = 1 << opp(e.side) | 1 << s;
                t.in = zone;
                if (last != null) {
                    last.joined |= 1 << e.side;
                    t.joined |= 1 << opp(e.side);
                }
                gs.tiles.add(t);
                way.add(t);
                Fit fit = lead(new End(t, s, nx, nz, e.level), n - 1, way);
                if (fit != null) return fit;
                way.remove(way.size() - 1);
                gs.tiles.remove(t);
                if (last != null) last.joined &= ~(1 << e.side);
            }
            return null;
        }

        /** Next to nothing, as near as can be to the zone's own pieces, on the level the zone began on. A longer bridge. */
        Fit leap() {
            int[] heart = heart(gs, zone);
            record Try(int bx, int bz, int r, double far) {}
            List<Try> tries = new ArrayList<>();
            for (int r = 0; r < 4; r++) for (int bx = heart[0] - 9; bx <= heart[0] + 9; bx++) for (int bz = heart[1] - 9; bz <= heart[1] + 9; bz++) {
                double far = Double.MAX_VALUE;
                for (Destinations.Entrance en : m.entrances) {
                    int side = (en.side() + r) & 3;
                    int[] ce = Destinations.turn(en.ci(), en.cj(), r, m.cw, m.ch);
                    int x = bx + ce[0] + DX[side], z = bz + ce[1] + DZ[side];
                    for (Tile t : gs.tiles) if (t.in.equals(zone) && !t.deep) far = Math.min(far, Math.abs(t.cx - x) + Math.abs(t.cz - z) + 2 * Math.abs(t.level - heart[2]));
                }
                tries.add(new Try(bx, bz, r, far + rng.nextDouble() * 0.5));
            }
            tries.sort(java.util.Comparator.comparingDouble(Try::far));
            for (Try t : tries) {
                BlockPos corner = take(t.bx, t.bz, heart[2], t.r);
                if (corner != null) return new Fit(t.r, corner, true);
            }
            return null;
        }

        /** Takes the cells from bx, bz on, if they are free, empty, and nobody's last way out. The corner of the ground; null: no. */
        private BlockPos take(int bx, int bz, int lv, int r) {
            int cw = r % 2 == 0 ? m.cw : m.ch, ch = r % 2 == 0 ? m.ch : m.cw;
            int w = r % 2 == 0 ? m.w : m.h, h = r % 2 == 0 ? m.h : m.w, cell = cell();
            for (int i = 0; i < cw; i++) for (int j = 0; j < ch; j++) if (!free(gs, bx + i, bz + j, lv)) {
                taken++;
                return null;
            }
            BlockPos c0 = centre(gs, bx, bz, lv);
            BlockPos corner = new BlockPos(c0.getX() - cell / 2 + (cw * cell - w) / 2, c0.getY(), c0.getZ() - cell / 2 + (ch * cell - h) / 2);
            if (!clear.computeIfAbsent(bx + "," + bz + "," + lv + "," + r % 2, k -> Destinations.clear(level, corner, w, h))) {
                blocked++;
                return null;
            }
            // Take the cells; each entrance opens its cell's side.
            List<Tile> mine = new ArrayList<>();
            for (int i = 0; i < cw; i++)
                for (int j = 0; j < ch; j++) {
                    Tile t = new Tile();
                    t.kind = "site";
                    t.cx = bx + i;
                    t.cz = bz + j;
                    t.level = lv;
                    t.island = dd.name;
                    t.in = zone;
                    if (i > 0) t.joined |= 1 << 3;
                    if (i < cw - 1) t.joined |= 1 << 1;
                    if (j > 0) t.joined |= 1;
                    if (j < ch - 1) t.joined |= 1 << 2;
                    mine.add(t);
                }
            for (Destinations.Entrance x : m.entrances) {
                int[] cx = Destinations.turn(x.ci(), x.cj(), r, m.cw, m.ch);
                for (Tile t : mine) if (t.cx == bx + cx[0] && t.cz == bz + cx[1]) t.open |= 1 << ((x.side() + r) & 3);
            }
            gs.tiles.addAll(mine);
            if (starves(before, gs)) {
                gs.tiles.removeAll(mine);
                starved++;
                return null;
            }
            return corner;
        }
    }

    private static boolean structureDue(ServerLevel level, GameState gs, String zone, ZoneDef z, int nights) {
        StructureDef sd = z.structure;
        if (sd == null || sd.name == null || sd.name.isEmpty() || nights < sd.afterNight || Structures.byName(gs, sd.name) != null || Devour.resting(gs, sd.name)) return false;
        return structure(level, gs, zone, sd);
    }

    /** For /nb island: the next room now, whatever the night; a piece of road once every room is here. */
    static boolean force(ServerLevel level, GameState gs) {
        home(gs);
        for (IslandDef d : NbConfig.islands) {
            if (d == null || d.name == null || IslandPlan.pooled(d) || Islands.has(gs, d.name)) continue;
            return room(level, gs, "", d, -1, d.afterNight <= 0);
        }
        IslandPlan plan = Islands.plan(level, gs);
        for (int i = 0; i < plan.order.size(); i++) {
            IslandDef d = plan.order.get(i);
            if (!Islands.has(gs, d.name)) return room(level, gs, "", plan.dressed(d), i, false);
        }
        if (NbConfig.settings.endlessIslands) {
            IslandDef e = Islands.endlessNext(level, gs, rng(level, gs));
            if (e != null) return room(level, gs, "", e, -1, false);
        }
        return road(level, gs, "", 1, null, true) != null;
    }

    /** For /nb debug road: a piece of road now, of that kind if one is named. */
    static boolean forceRoad(ServerLevel level, GameState gs, String kind) {
        home(gs);
        return road(level, gs, "", 1, kind == null || kind.isBlank() ? null : kind, true) != null;
    }

    /** For /nb debug structure: the next structure that is not here yet, in the home zone or an open one. */
    static boolean forceStructure(ServerLevel level, GameState gs) {
        home(gs);
        for (int i = 0; i < NbConfig.zones.size(); i++) {
            ZoneDef z = NbConfig.zones.get(i);
            if (i > 0 && !gs.zoneOpened.containsKey(z.name)) continue;
            if (z.structure != null && Structures.byName(gs, z.structure.name) == null) return structure(level, gs, i == 0 ? "" : z.name, z.structure);
        }
        for (int i = 0; i < NbConfig.zones.size(); i++) {
            ZoneDef z = NbConfig.zones.get(i);
            if (i > 0 && !gs.zoneOpened.containsKey(z.name)) continue;
            if (z.second != null && Structures.byName(gs, z.second.name) == null) return structure(level, gs, i == 0 ? "" : z.name, z.second);
        }
        return false;
    }

    /** For /nb debug bonus: what a quiet night may bring a finished zone, now, in the home zone or an open one. */
    static boolean forceBonus(ServerLevel level, GameState gs) {
        home(gs);
        Random rng = rng(level, gs);
        List<String> open = new ArrayList<>(List.of(""));
        for (int i = 1; i < NbConfig.zones.size(); i++) if (gs.zoneOpened.containsKey(NbConfig.zones.get(i).name)) open.add(NbConfig.zones.get(i).name);
        return bonus(level, gs, open.get(rng.nextInt(open.size())), Islands.plan(level, gs), rng);
    }

    /** For /nb debug zone: something arrives in every open zone behind a gate: its next island, or a piece of road. */
    static boolean forceZone(ServerLevel level, GameState gs) {
        boolean any = false;
        for (int i = 1; i < NbConfig.zones.size(); i++) {
            ZoneDef z = NbConfig.zones.get(i);
            if (!gs.zoneOpened.containsKey(z.name)) continue;
            IslandDef next = nextRoom(gs, Islands.plan(level, gs), z);
            any |= next != null ? room(level, gs, z.name, next, -1, false) : road(level, gs, z.name, 1, null, true) != null;
        }
        return any;
    }

    /** For /nb fix gate: the gate to that zone opens, and no key is used up. False: no gate leads there yet. */
    static boolean unlock(ServerLevel level, GameState gs, String zone) {
        for (Tile t : gs.tiles) {
            if (!locked(t) || !t.zone.equalsIgnoreCase(zone)) continue;
            gs.keys++;
            open(level, gs, t);
            return true;
        }
        return false;
    }

    /** For /nb fix zone: a night's arrival in that open zone, now. An island and a road come by turns, so both are tried. As zoneNight. */
    static int nudge(ServerLevel level, GameState gs, String zone) {
        ZoneDef z = NbConfig.zone(zone);
        int nights = gs.round - gs.zoneOpened.getOrDefault(z.name, gs.round), got = zoneNight(level, gs, z, nights);
        return got == 2 ? zoneNight(level, gs, z, nights + 1) : got;
    }

    /** For /nb debug gate: opens the first locked gate as a key would (and hands over a key if the team has none). */
    static boolean forceOpen(ServerLevel level, GameState gs) {
        for (Tile t : gs.tiles) {
            if (!locked(t) || !known(t.zone)) continue;
            if (gs.keys <= 0) gs.keys = 1;
            open(level, gs, t);
            return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- rooms

    private static boolean room(ServerLevel level, GameState gs, String zone, IslandDef d, int index, boolean besideHome) {
        Random rng = rng(level, gs);
        if (Dungeon.deep(gs, zone)) return Dungeon.room(level, gs, zone, d, rng);
        int cell = cell();
        List<End> ends = ends(gs, zone, !besideHome, besideHome);
        Tile junction = null;
        if (!besideHome && ends.size() < 3) {
            // Few road ends to spare: a junction comes with the room, with an arm for the room and (if it can) two
            // left pointing on - with only one, the map would grow as a single road marching away from home.
            junction = road(level, gs, zone, 3, null, true);
            ends = ends(gs, zone, true, false);
            if (junction != null) {
                // The room hangs off the new junction if it can: they arrived together.
                List<End> near = new ArrayList<>();
                for (End e : ends) if (e.from == junction) near.add(e);
                if (!near.isEmpty()) ends = near;
            }
        }
        nearestFirst(gs, zone, ends, rng);
        Map<String, Integer> before = room(gs);
        boolean waits = false;
        for (End e : ends) {
            Tile t = new Tile();
            t.kind = "room";
            t.cx = e.cx;
            t.cz = e.cz;
            t.level = e.level;
            t.open = 1 << opp(e.side);
            t.island = d.name;
            t.in = zone;
            gs.tiles.add(t);
            // Not where it would take the last way out, its own zone's or another's.
            if (starves(before, gs)) {
                gs.tiles.remove(t);
                waits = true;
                continue;
            }
            // The end of the road it hangs off (or the home block), and its centre: one gap past that end, so the
            // bridge is the same length for a small island as for a wide one - but never past the middle of its cell.
            BlockPos from = besideHome ? gs.origin
                    : centre(gs, e.from.cx, e.from.cz, exitLevel(e.from, e.side)).offset(DX[e.side] * arm(), 0, DZ[e.side] * arm());
            int out = Math.min(besideHome ? cell : cell - arm(), Islands.reachOf(level, gs, d) + gap() + 1);
            BlockPos base = new BlockPos(from.getX() + DX[e.side] * out, centre(gs, e.cx, e.cz, e.level).getY(), from.getZ() + DZ[e.side] * out);
            if (!Islands.spawnAt(level, gs, d, index, base, from)) {
                gs.tiles.remove(t);
                continue;
            }
            // A big island: an outlying lobe in the next cell, and maybe one more beyond that.
            int extra = besideHome || gs.islands.isEmpty() ? 0 : Mth.clamp(d.cells, 1, 3) - 1;
            if (extra > 0) {
                BlockPos prev = gs.islands.get(gs.islands.size() - 1).center;
                int y = prev.getY();
                List<Tile> lobes = annexes(gs, t, opp(e.side), extra, before, rng, p -> Islands.roomFor(level, p.atY(y)));
                for (Tile lobe : lobes) {
                    BlockPos lc = centre(gs, lobe.cx, lobe.cz, lobe.level).atY(y);
                    Islands.outlier(level, d, prev, lc, rng);
                    prev = lc;
                }
            }
            gs.setDirty();
            return true;
        }
        // It waits for more road: the piece that came with it tonight (if one did) is tonight's arrival.
        if (waits || ends.isEmpty()) return junction != null;
        // Every way is built over: it comes the old way, off on its own.
        Nightblock.LOG.warn("Nightblock: no free cell on the grid for {}; it drifts in on its own", d.name);
        Islands.spawn(level, gs, d, index);
        return Islands.has(gs, d.name);
    }

    /** A zone's structure takes a whole cell (and the one above it) at the end of a road, its entrance facing that road. */
    private static boolean structure(ServerLevel level, GameState gs, String zone, StructureDef sd) {
        Random rng = rng(level, gs);
        if (Dungeon.deep(gs, zone)) return Dungeon.structure(level, gs, zone, sd, rng);
        List<End> ends = ends(gs, zone, true, false);
        if (ends.size() < 3) {
            road(level, gs, zone, 3, null, true);
            ends = ends(gs, zone, true, false);
        }
        nearestFirst(gs, zone, ends, rng);
        Map<String, Integer> before = room(gs);
        for (End e : ends) {
            if (at(gs, e.cx, e.cz, e.level + 1) != null || reserved(gs, e.cx, e.cz, e.level + 1)) continue;
            BlockPos c = centre(gs, e.cx, e.cz, e.level);
            if (!Structures.clear(level, c)) continue;
            int side = opp(e.side);
            Tile t = new Tile();
            t.kind = "structure";
            t.cx = e.cx;
            t.cz = e.cz;
            t.level = e.level;
            t.open = 1 << side;
            t.island = sd.name;
            t.in = zone;
            gs.tiles.add(t);
            if (starves(before, gs)) {
                gs.tiles.remove(t);
                continue;
            }
            Structures.build(level, gs, sd, zone, c, side, rng);
            // Its grounds: one or two more cells, behind it or beside it.
            List<String> names = new ArrayList<>();
            if (sd.grounds != null && !sd.grounds.isEmpty()) {
                List<String> yardNames = new ArrayList<>(sd.grounds);
                if (yardNames.size() > 2) Collections.shuffle(yardNames, rng);
                List<Tile> yards = annexes(gs, t, side, Math.min(2, sd.grounds.size()), before, rng, p -> Grounds.clear(level, p));
                for (int i = 0; i < yards.size(); i++) {
                    Tile y = yards.get(i);
                    int towards = 0;
                    for (int d = 0; d < 4; d++) if ((y.joined & (1 << d)) != 0) towards = d;
                    Grounds.build(level, sd, zone, centre(gs, y.cx, y.cz, y.level), towards, yardNames.get(i), i, rng);
                    names.add(yardNames.get(i));
                    if (gs.tieredSources && NbConfig.settings.sourceGrounds) Sources.somewhere(level, gs, centre(gs, y.cx, y.cz, y.level), 8, null, rng);
                }
            }
            gs.setDirty();
            WorldMap.note(gs, sd.name, sd.desc, names.isEmpty() ? "" : "Its grounds: " + String.join(" and ", names) + ".",
                    NbConfig.settings.wonderEngineInVaults ? "An Eclipse Nexus waits in its vault." : "");
            Notices.all(level, Notices.card(Items.SKELETON_SKULL, ChatFormatting.GOLD, sd.name, sd.desc, sd.name + " has drifted in. " + sd.desc
                    + (NbConfig.settings.wonderEngineInVaults ? " An Eclipse Nexus waits in its vault: it turns a gun into an Eclipse weapon." : "")).map());
            return true;
        }
        Nightblock.LOG.warn("Nightblock: no free cell on the grid for {}", sd.name);
        return false;
    }

    /**
     * Further cells for a structure or an island that takes more than one: up to n, each next to the one before (the
     * first next to the owner, on any side but its entrance), straight on more often than round a corner. A cell is
     * taken only if it is free, takes nobody's last way out, and has the empty space ("fits"). Each tile remembers the
     * side its neck of land comes in from (joined).
     */
    private static List<Tile> annexes(GameState gs, Tile owner, int entry, int n, Map<String, Integer> before, Random rng, java.util.function.Predicate<BlockPos> fits) {
        List<Tile> out = new ArrayList<>();
        int cx = owner.cx, cz = owner.cz, came = -1;
        for (int i = 0; i < n; i++) {
            int back = i == 0 ? entry : opp(came), straight = opp(back);
            List<Integer> dirs = new ArrayList<>();
            for (int d = 0; d < 4; d++) if (d != back) dirs.add(d);
            Collections.shuffle(dirs, rng);
            if (rng.nextInt(3) != 0) {
                dirs.remove((Integer) straight);
                dirs.add(0, straight);
            }
            Tile got = null;
            for (int d : dirs) {
                int nx = cx + DX[d], nz = cz + DZ[d];
                if (!free(gs, nx, nz, owner.level) || !fits.test(centre(gs, nx, nz, owner.level))) continue;
                Tile t = new Tile();
                t.kind = "annex";
                t.cx = nx;
                t.cz = nz;
                t.level = owner.level;
                t.open = 0;
                t.island = owner.island;
                t.in = owner.in;
                t.joined = 1 << opp(d);
                gs.tiles.add(t);
                if (starves(before, gs)) {
                    gs.tiles.remove(t);
                    continue;
                }
                got = t;
                came = d;
                break;
            }
            if (got == null) break;
            out.add(got);
            cx = got.cx;
            cz = got.cz;
        }
        return out;
    }

    // ---------------------------------------------------------------- roads

    private static final String[] KINDS = {"hall", "elbow", "tee", "cross", "stairs_up", "stairs_down"};

    /**
     * Adds one piece of road at some open end, leaving at least "spare" roads pointing at free cells when it is done.
     * kind: one of KINDS, or null for whatever fits (forks when ends are scarce, straights and bends otherwise).
     */
    private static Tile road(ServerLevel level, GameState gs, String zone, int spare, String kind, boolean announce) {
        Random rng = rng(level, gs);
        if (Dungeon.deep(gs, zone)) return Dungeon.passage(level, gs, zone, rng, announce);
        boolean wantLong = "long".equals(kind);
        if (wantLong) kind = null;
        List<End> roadEnds = ends(gs, zone, true, false), homeEnds = ends(gs, zone, false, true);
        nearestFirst(gs, zone, roadEnds, rng);
        Collections.shuffle(homeEnds, rng);
        // Roads grow from roads; from the home block only when there is no road yet, or now and then for a new branch.
        List<End> order = new ArrayList<>();
        if (!roadEnds.isEmpty() && !homeEnds.isEmpty() && rng.nextInt(6) == 0) order.add(homeEnds.remove(0));
        order.addAll(roadEnds);
        order.addAll(homeEnds);
        NbConfig.Settings s = NbConfig.settings;
        List<String> lockedZones = lockedZones(gs);
        boolean gatesLeft = !lockedZones.isEmpty() && lockedGates(gs) < s.maxGates;
        // While there is a zone to unlock there is always a gate to it somewhere: with none, this piece carries one.
        boolean first = gatesLeft && lockedGates(gs) == 0;
        // A locked zone with no gate to it yet makes gates likelier: a key should have a choice of gates.
        boolean ungated = false;
        for (String z : lockedZones) {
            boolean any = false;
            for (Tile o : gs.tiles) if (locked(o) && o.zone.equalsIgnoreCase(z)) any = true;
            ungated |= !any;
        }
        double gateChance = ungated ? Math.max(s.gateChance, 0.5) : s.gateChance;

        Map<String, Integer> before = room(gs);
        List<String> kinds = new ArrayList<>();
        if (kind != null) kinds.add(kind);
        else {
            // Scarce ends (or the first piece of the run, which carries the first gate): something that forks.
            int[] weight = wantLong ? new int[]{6, 3, 0, 0, 0, 0} : first || roadEnds.size() <= 2 || spare > 1 ? new int[]{0, 0, 6, 3, 1, 0} : new int[]{6, 6, 4, 1, 1, 1};
            List<String> bag = new ArrayList<>();
            for (int i = 0; i < KINDS.length; i++) for (int k = 0; k < weight[i]; k++) bag.add(KINDS[i]);
            Collections.shuffle(bag, rng);
            if (first) kinds.add("tee"); // the first piece: one road towards home, one to a gate, one off into the void
            for (String k : bag) if (!kinds.contains(k)) kinds.add(k);
            for (String k : KINDS) if (!kinds.contains(k)) kinds.add(k);
        }
        // Tries that each ask less: with the first gate of the run on it; with the spare ends asked for; with two
        // ends left; with one end left at all.
        for (int pass = first && gatesLeft ? 0 : 1; pass < 4; pass++) {
            int want = pass < 2 ? spare : pass == 2 ? Math.min(spare, 2) : 1;
            for (End e : order) {
                for (String k : kinds) {
                    Tile t = shape(gs, e, k, rng);
                    if (t == null) continue;
                    t.in = zone;
                    gs.tiles.add(t);
                    boolean wantGate = gatesLeft && !t.kind.equals("stairs") && (pass == 0 || (!first && kind == null && rng.nextDouble() < gateChance));
                    if (wantGate) {
                        gate(gs, t, opp(e.side), first, lockedZones, rng);
                        if (t.gate >= 0 && ends(gs, zone, true, false).size() < want) {
                            t.gate = -1;
                            t.zone = "";
                        }
                    }
                    if (ends(gs, zone, true, false).size() < want || (pass == 0 && t.gate < 0) || starves(before, gs)) {
                        gs.tiles.remove(t);
                        continue;
                    }
                    // Now and then a straight or a bend is only the first cell of a longer piece.
                    List<Tile> piece = new ArrayList<>(List.of(t));
                    if (wantLong || (kind == null && rng.nextDouble() < s.longRoadChance)) lengthen(gs, zone, piece, Math.max(1, want), before, rng);
                    gs.setDirty();
                    for (Tile p : piece) build(level, gs, p, rng);
                    if (announce) announce(level, gs, piece);
                    return t;
                }
            }
        }
        if (kind == null) {
            Tile far = leap(level, gs, zone, before, rng, announce);
            if (far != null) return far;
        }
        Nightblock.LOG.warn("Nightblock: nowhere on the grid for another piece of road in zone '{}' ({} tiles)", zone, gs.tiles.size());
        Devour.noRoom(level, gs);
        return null;
    }

    /**
     * A long piece: one or two more cells of straight or bend on the end of the first, with no gap between them. Three
     * in a row, or three round a corner. Each further cell has to pass what the first did: enough road ends left, and
     * nobody's last way out taken.
     */
    private static void lengthen(GameState gs, String zone, List<Tile> piece, int want, Map<String, Integer> before, Random rng) {
        Tile last = piece.get(0);
        if (!last.kind.equals("hall") && !last.kind.equals("elbow")) return;
        int more = 1 + rng.nextInt(2);
        for (int n = 0; n < more; n++) {
            List<Integer> exits = new ArrayList<>();
            for (int s = 0; s < 4; s++) {
                if ((last.open & (1 << s)) == 0 || last.gate == s || (last.joined & (1 << s)) != 0) continue;
                if (free(gs, last.cx + DX[s], last.cz + DZ[s], last.level)) exits.add(s);
            }
            if (exits.isEmpty()) return;
            int x = exits.get(rng.nextInt(exits.size()));
            End e = new End(last, x, last.cx + DX[x], last.cz + DZ[x], last.level);
            Tile next = null;
            for (String k : rng.nextInt(3) == 0 ? new String[]{"elbow", "hall"} : new String[]{"hall", "elbow"}) {
                Tile t = shape(gs, e, k, rng);
                if (t == null) continue;
                t.in = zone;
                gs.tiles.add(t);
                if (ends(gs, zone, true, false).size() >= want && !starves(before, gs)) {
                    next = t;
                    break;
                }
                gs.tiles.remove(t);
            }
            if (next == null) return;
            last.joined |= 1 << x;
            next.joined |= 1 << opp(x);
            piece.add(next);
            last = next;
        }
    }

    /**
     * A zone that is hemmed in on every side: its next junction comes down in the nearest open space instead, not
     * next to anything. A longer bridge, but the zone goes on (and so does the way to its key).
     */
    private static Tile leap(ServerLevel level, GameState gs, String zone, Map<String, Integer> before, Random rng, boolean announce) {
        List<Tile> own = new ArrayList<>();
        for (Tile t : gs.tiles) if (t.in.equals(zone)) own.add(t);
        if (own.isEmpty()) return null;
        int[] h = heart(gs, zone);
        Tile best = null;
        double bestScore = Double.MAX_VALUE;
        for (int cx = h[0] - 7; cx <= h[0] + 7; cx++) for (int cz = h[1] - 7; cz <= h[1] + 7; cz++) {
            int lv = h[2];
            if (!free(gs, cx, cz, lv)) continue;
            Tile near = null;
            int dist = Integer.MAX_VALUE;
            for (Tile t : own) {
                int d = Math.abs(t.cx - cx) + Math.abs(t.cz - cz) + 2 * Math.abs(t.level - lv);
                if (d < dist) {
                    dist = d;
                    near = t;
                }
            }
            double score = dist + rng.nextDouble() * 0.5;
            if (near == null || score >= bestScore) continue;
            int dx = cx - near.cx, dz = cz - near.cz;
            int side = Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? 1 : 3) : (dz > 0 ? 2 : 0);
            for (String k : new String[]{"cross", "tee"}) {
                Tile t = shape(gs, new End(near, side, cx, cz, lv), k, rng);
                if (t == null) continue;
                t.in = zone;
                gs.tiles.add(t);
                boolean ok = ends(gs, zone, true, false).size() >= 2 && !starves(before, gs);
                gs.tiles.remove(t);
                if (ok) {
                    best = t;
                    bestScore = score;
                    break;
                }
            }
        }
        if (best == null) return null;
        gs.tiles.add(best);
        gs.setDirty();
        build(level, gs, best, rng);
        if (announce) announce(level, gs, best, false);
        return best;
    }

    /** The tile of that kind that would sit at this end, turned so that as many of its arms as possible point at free cells. */
    private static Tile shape(GameState gs, End e, String kind, Random rng) {
        int entry = opp(e.side);
        Tile t = new Tile();
        t.cx = e.cx;
        t.cz = e.cz;
        t.level = e.level;
        switch (kind) {
            case "stairs_up", "stairs_down" -> {
                boolean up = kind.equals("stairs_up");
                t.kind = "stairs";
                // Going up, it starts on this level and its far end is the high one; going down, the near end is.
                t.level = up ? e.level : e.level - 1;
                t.up = up ? e.side : entry;
                t.open = (1 << entry) | (1 << e.side);
                if (!free(gs, t.cx, t.cz, t.level) || !free(gs, t.cx, t.cz, t.level + 1)) return null;
                return t;
            }
            case "hall" -> {
                t.kind = "hall";
                t.open = (1 << entry) | (1 << e.side);
                return t;
            }
            case "cross" -> {
                t.kind = "cross";
                t.open = 15;
                return t;
            }
            case "elbow", "tee" -> {
                t.kind = kind;
                int extra = kind.equals("elbow") ? 1 : 2;
                List<Integer> sides = new ArrayList<>();
                for (int s = 0; s < 4; s++) if (s != entry && (kind.equals("tee") || s != e.side)) sides.add(s);
                Collections.shuffle(sides, rng);
                // Free cells first.
                sides.sort((a, b) -> Boolean.compare(!free(gs, t.cx + DX[a], t.cz + DZ[a], t.level), !free(gs, t.cx + DX[b], t.cz + DZ[b], t.level)));
                t.open = 1 << entry;
                for (int i = 0; i < extra; i++) t.open |= 1 << sides.get(i);
                return t;
            }
            default -> {
                return null;
            }
        }
    }

    /** One of the tile's free arms becomes a gate. */
    private static void gate(GameState gs, Tile t, int entry, boolean first, List<String> zones, Random rng) {
        List<Integer> arms = new ArrayList<>();
        for (int s = 0; s < 4; s++) {
            if (s != entry && (t.open & (1 << s)) != 0 && free(gs, t.cx + DX[s], t.cz + DZ[s], exitLevel(t, s))) arms.add(s);
        }
        if (arms.isEmpty()) return;
        t.gate = arms.get(rng.nextInt(arms.size()));
        // To the locked zone with the fewest gates so far (the first in zones.json when they are level): with a key in
        // hand there is a choice of where to go.
        String to = zones.get(0);
        int fewest = Integer.MAX_VALUE;
        for (String z : zones) {
            int n = 0;
            for (Tile o : gs.tiles) if (o != t && locked(o) && o.zone.equalsIgnoreCase(z)) n++;
            if (n < fewest) {
                fewest = n;
                to = z;
            }
        }
        if (Dungeon.underground(to) && at(gs, t.cx + DX[t.gate], t.cz + DZ[t.gate], exitLevel(t, t.gate) - 1) != null) {
            t.gate = -1;                                                       // no room under it for the stairs down
            return;
        }
        t.zone = to;
    }

    /** The zone a place is in: that of the nearest piece of the map. "" for the zone round the home block, or far from everything. */
    static String zoneAt(GameState gs, double x, double y, double z) {
        Tile t = tileAt(gs, x, y, z);
        return t == null ? "" : t.in;
    }

    /**
     * The piece of the map nearest a place, within a cell and a half, or null. Height counts too: where one zone's
     * pieces were stacked over another's (stairs up), a place is in the one whose level it is on, not the one
     * underneath. A level of height weighs as much as two cells across.
     */
    static Tile tileAt(GameState gs, double x, double y, double z) {
        if (!gs.grid || gs.tiles.isEmpty()) return null;
        double cell = cell(), fx = (x - gs.origin.getX()) / cell, fz = (z - gs.origin.getZ()) / cell;
        double fy = (y - gs.origin.getY()) / levelHeight();
        Tile best = null;
        double near = 2.25; // a cell and a half
        for (Tile t : gs.tiles) {
            // A piece reaches from a little under its level to a little above it; stairs and structures to the level above too.
            double lo = t.level - 0.3, hi = t.level + ((t.up >= 0 || t.kind.equals("structure") && !t.deep) ? 1 : 0) + 0.9;
            double dy = fy < lo ? lo - fy : fy > hi ? fy - hi : 0;
            double d = (t.cx - fx) * (t.cx - fx) + (t.cz - fz) * (t.cz - fz) + 4 * dy * dy;
            if (d < near) {
                near = d;
                best = t;
            }
        }
        return best;
    }

    // ---------------------------------------------------------------- building

    /** How a zone's roads look (zones.json). */
    private record Look(Block[] paving, Block[] verge, Block[] rock, Block stairs, Block post, Block lamp, Block[] clutter, double ragged) {
        static Look of(String zone) {
            ZoneDef z = NbConfig.zone(zone);
            Block stairs = z == null ? Blocks.STONE_BRICK_STAIRS : IslandDecor.block(z.stairs, Blocks.STONE_BRICK_STAIRS);
            if (!stairs.defaultBlockState().hasProperty(StairBlock.FACING)) stairs = Blocks.STONE_BRICK_STAIRS;
            return new Look(
                    Structures.blocks(z == null ? null : z.paving, new Block[]{Blocks.STONE_BRICKS}),
                    Structures.blocks(z == null ? null : z.verge, new Block[]{Blocks.GRASS_BLOCK}),
                    Structures.blocks(z == null ? null : z.rock, new Block[]{Blocks.STONE}),
                    stairs,
                    z == null ? Blocks.MOSSY_COBBLESTONE_WALL : IslandDecor.block(z.post, Blocks.MOSSY_COBBLESTONE_WALL),
                    z == null ? Blocks.LANTERN : IslandDecor.block(z.lamp, Blocks.LANTERN),
                    Props.small(Structures.blocks(z == null ? null : z.clutter, new Block[0])),
                    z == null ? 0.22 : Mth.clamp(z.ragged, 0, 0.9));
        }
    }

    /** The look of the tile being built. */
    private static Look look = Look.of("");

    private static Block pick(Block[] from, Random rng) {
        return from[rng.nextInt(from.length)];
    }

    private static long key(int x, int z) {
        return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
    }

    /** Only ever into empty space: whatever players have built where a tile arrives stays as it is. */
    private static void set(ServerLevel level, BlockPos p, BlockState st) {
        if (level.getBlockState(p).isAir()) level.setBlock(p, st, 2);
    }

    private static void set(ServerLevel level, BlockPos p, Block b) {
        set(level, p, b.defaultBlockState());
    }

    /** How long the arm on that side is: to three short of the cell's edge, or well into the home block's cell. */
    private static int armLength(Tile t, int side) {
        if ((t.joined & (1 << side)) != 0) return (cell() + 1) / 2; // right to the edge: the next cell's arm meets it
        boolean toHome = t.cx + DX[side] == 0 && t.cz + DZ[side] == 0 && exitLevel(t, side) == 0;
        return toHome ? cell() - gap() : arm();
    }

    private static void build(ServerLevel level, GameState gs, Tile t, Random rng) {
        BlockPos c = centre(gs, t.cx, t.cz, t.level);
        Devour.purgeNear(level, gs, c, cell() / 2);
        look = Look.of(t.in);
        if (t.kind.equals("stairs")) stairs(level, t, c, rng);
        else {
            // What the zone likes its roads to do, remembered on the tile: the road is where it was built, whatever
            // zones.json says later.
            ZoneDef z = NbConfig.zone(t.in);
            t.seed = rng.nextLong() | 1;
            t.path = z == null || z.path == null ? "smooth" : z.path.trim().toLowerCase(java.util.Locale.ROOT);
            t.wander = z == null ? 2 : z.wander;
            t.relief = z == null ? 0 : z.relief;
            t.crags = z == null ? 0 : (int) Math.round(Mth.clamp(z.crags, 0, 1) * 100);
            t.shape = null;
            winding(level, gs, t, c, rng);
        }
        if (t.gate >= 0) gateway(level, gs, t);
        level.playSound(null, c, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 2.0F, 0.55F);
        level.sendParticles(ParticleTypes.CLOUD, c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, 60, 4, 1, 4, 0.02);
    }

    /**
     * For the test map: one piece of a zone's road with its middle at c, part of no run. kind: hall, elbow, tee, cross,
     * stairs, or gate (a straight road that ends at a locked gate).
     */
    static void sample(ServerLevel level, String zone, String kind, BlockPos c, Random rng) {
        GameState gs = new GameState();
        gs.initialized = gs.isVoid = gs.grid = true;
        gs.run = -1;
        Tile t = new Tile();
        t.cx = t.cz = 5; // not beside a home block, whose roads are longer
        gs.origin = c.offset(-t.cx * cell(), 0, -t.cz * cell());
        t.kind = kind.equals("gate") ? "hall" : kind;
        t.open = switch (kind) {
            case "elbow" -> 4 | 2;
            case "tee" -> 4 | 2 | 8;
            case "cross" -> 15;
            default -> 4 | 1;
        };
        if (kind.equals("stairs")) t.up = 0;
        if (kind.equals("gate")) {
            t.gate = 0;
            t.zone = zone;
        }
        t.in = zone;
        gs.tiles.add(t);
        build(level, gs, t, rng);
    }

    /** How this tile's road winds (worked out once, then kept on the tile). */
    static Paths.Shape path(GameState gs, Tile t) {
        if (t.shape == null) {
            int[] lens = new int[4];
            for (int s = 0; s < 4; s++) lens[s] = (t.open & (1 << s)) != 0 ? armLength(t, s) : -1;
            t.shape = Paths.of(t, lens);
        }
        return (Paths.Shape) t.shape;
    }

    /** The top block in the middle of a piece of road: where its arms meet, which is not always the middle of its cell. */
    static BlockPos middle(GameState gs, Tile t) {
        BlockPos c = centre(gs, t.cx, t.cz, t.level);
        if (t.seed == 0) return c;
        Paths.Shape sh = path(gs, t);
        return c.offset(sh.ox, 0, sh.oz);
    }

    private static final int PAVED = 0, VERGE = 1, CRAG = 2;

    /** One column of a piece of road. */
    private static final class Col {
        final int top, type;
        /** Paved: the side its step climbs towards (-1: a flat block). */
        int stair = -1;
        /** A headstone stands on it. */
        boolean stone;

        Col(int top, int type) {
            this.top = top;
            this.type = type;
        }
    }

    /**
     * A straight, a bend, a fork or a crossroads: arms three wide (or so) from where they meet to the middle of each
     * open side, winding and climbing as the zone likes (Paths), with a rough verge, and in rough country crags and
     * mounds beside them.
     */
    private static void winding(ServerLevel level, GameState gs, Tile t, BlockPos c, Random rng) {
        Paths.Shape sh = path(gs, t);
        Map<Long, Col> cols = new LinkedHashMap<>();
        List<int[]> posts = new ArrayList<>(), spurs = new ArrayList<>();
        int arms = Integer.bitCount(t.open);
        int square = arms >= 3 ? 2 : 1;
        boolean rough = t.crags > 0, jagged = "jagged".equals(t.path);
        for (int x = -square; x <= square; x++) for (int z = -square; z <= square; z++) {
            if (square == 2 && Math.abs(x) == 2 && Math.abs(z) == 2 && rng.nextInt(3) != 0) continue;
            cols.put(key(sh.ox + x, sh.oz + z), new Col(0, PAVED));
        }
        for (int s = 0; s < 4; s++) {
            if (sh.len[s] < 0) continue;
            int px = s % 2 == 0 ? 1 : 0, pz = 1 - px, start = sh.start[s], len = sh.len[s], n = len - start;
            int[] h = sh.height[s];
            for (int i = 0; i <= n; i++) {
                int u = start + i, before = h[Math.max(0, i - 1)], after = h[Math.min(n, i + 1)];
                // A step where the path climbs, so that it can be walked without jumping.
                int stair = h[i] == before + 1 && after >= h[i] ? s : h[i] == after + 1 && before >= h[i] ? opp(s) : -1;
                for (int a = sh.lo[s][i]; a <= sh.hi[s][i]; a++) {
                    long k = key(DX[s] * u + px * a, DZ[s] * u + pz * a);
                    if (cols.containsKey(k)) continue;
                    Col col = new Col(h[i], PAVED);
                    col.stair = stair;
                    cols.put(k, col);
                }
                // Jagged paths throw out teeth: slivers of ground sticking out sideways, a stone at the tip.
                if (jagged && i > 2 && i < n - 3 && rng.nextInt(5) == 0) {
                    boolean left = rng.nextBoolean();
                    spurs.add(new int[]{s, u, left ? sh.lo[s][i] - 1 : sh.hi[s][i] + 1, left ? -1 : 1, 2 + rng.nextInt(2), h[i]});
                }
            }
            if ((t.joined & (1 << s)) != 0) continue;
            // A landing at the end, five wide, with a post either side.
            for (int u = len - 1; u <= len; u++) for (int w = -2; w <= 2; w += 4) cols.putIfAbsent(key(DX[s] * u + px * w, DZ[s] * u + pz * w), new Col(0, PAVED));
            if (t.gate != s) {
                posts.add(new int[]{DX[s] * len + px * 2, DZ[s] * len + pz * 2, rng.nextInt(2)});
                posts.add(new int[]{DX[s] * len - px * 2, DZ[s] * len - pz * 2, 0});
            }
        }
        for (int[] sp : spurs) {
            int s = sp[0], px = s % 2 == 0 ? 1 : 0, pz = 1 - px;
            for (int j = 0; j < sp[4]; j++) {
                int a = sp[2] + sp[3] * j;
                boolean tip = j == sp[4] - 1;
                Col col = new Col(sp[5] + (tip && rng.nextBoolean() ? 1 : 0), VERGE);
                col.stone = tip;
                cols.putIfAbsent(key(DX[s] * sp[1] + px * a, DZ[s] * sp[1] + pz * a), col);
            }
        }
        // A ragged verge. In rough country: banks beside a sunken path, lumps beside a level one.
        List<long[]> verge = new ArrayList<>();
        for (Map.Entry<Long, Col> e : cols.entrySet()) {
            if (e.getValue().type != PAVED) continue;
            int x = (int) (e.getKey() >> 32), z = (int) (long) e.getKey();
            for (int s = 0; s < 4; s++) {
                long n = key(x + DX[s], z + DZ[s]);
                if (cols.containsKey(n) || rng.nextDouble() >= look.ragged) continue;
                int top = e.getValue().top;
                if (rough) top = top < 0 ? rng.nextInt(2) : top + (rng.nextInt(3) == 0 ? 1 : 0);
                verge.add(new long[]{n, top});
            }
        }
        for (long[] v : verge) cols.putIfAbsent(v[0], new Col((int) v[1], VERGE));
        if (rough) crags(t, cols, rng);

        // What stands at the tip of a sliver and on a mound: a headstone, or one of the zone's props.
        List<Block> stones = new ArrayList<>();
        for (Block b : look.clutter) if (b instanceof net.minecraft.world.level.block.WallBlock || b instanceof Props.PropBlock) stones.add(b);
        if (stones.isEmpty()) stones.add(look.post);
        BlockState tooth = Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(net.minecraft.world.level.block.PointedDripstoneBlock.TIP_DIRECTION, Direction.DOWN);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (Map.Entry<Long, Col> e : cols.entrySet()) {
            int x = (int) (e.getKey() >> 32), z = (int) (long) e.getKey();
            Col col = e.getValue();
            boolean paved = col.type == PAVED, crag = col.type == CRAG;
            boolean edge = !paved || !cols.containsKey(key(x + 1, z)) || !cols.containsKey(key(x - 1, z))
                    || !cols.containsKey(key(x, z + 1)) || !cols.containsKey(key(x, z - 1));
            int depth = crag ? 4 + rng.nextInt(5) : paved ? (edge ? 2 : 3) + rng.nextInt(2) : 1 + rng.nextInt(2);
            int bottom = Math.min(col.top, 0) - depth + 1;
            for (int y = col.top; y >= bottom; y--) {
                BlockState st;
                if (crag) st = pick(look.rock, rng).defaultBlockState();
                else if (y == col.top) {
                    st = !paved ? pick(look.verge, rng).defaultBlockState()
                            : col.stair >= 0 ? look.stairs.defaultBlockState().setValue(StairBlock.FACING, DIR[col.stair])
                            : pick(look.paving, rng).defaultBlockState();
                } else st = (col.top - y == 1 && rng.nextInt(3) == 0 ? Blocks.DIRT : pick(look.rock, rng)).defaultBlockState();
                m.set(c.getX() + x, c.getY() + y, c.getZ() + z);
                set(level, m, st);
            }
            m.set(c.getX() + x, c.getY() + bottom - 1, c.getZ() + z);
            if (crag || (rough && rng.nextInt(7) == 0)) set(level, m, tooth);
            else if (rng.nextInt(9) == 0) set(level, m, rng.nextInt(3) == 0 ? Blocks.COBWEB : Blocks.HANGING_ROOTS);
            m.set(c.getX() + x, c.getY() + col.top + 1, c.getZ() + z);
            if (crag) {
                // A thin point on some: broken teeth against the sky.
                if (rng.nextBoolean()) set(level, m, look.post);
            } else if (col.stone) set(level, m, Props.dress(stones.get(rng.nextInt(stones.size())).defaultBlockState(), rng));
            else if (!paved && look.clutter.length > 0 && rng.nextInt(100) < 40) {
                // Gravestones and the like, standing on the rough edge.
                Block thing = pick(look.clutter, rng);
                boolean plant = thing instanceof net.minecraft.world.level.block.BushBlock;
                if (!plant || level.getBlockState(m.below()).is(BlockTags.DEAD_BUSH_MAY_PLACE_ON)) set(level, m, Props.dress(thing.defaultBlockState(), rng));
            } else if (!paved && rng.nextInt(3) == 0) {
                BlockState below = level.getBlockState(m.below());
                if (below.is(Blocks.GRASS_BLOCK) || below.is(Blocks.MOSS_BLOCK) || below.is(Blocks.PODZOL)) {
                    set(level, m, rng.nextInt(3) == 0 ? Blocks.FERN : Blocks.GRASS);
                }
            }
        }
        for (int[] p : posts) post(level, c.offset(p[0], 1, p[1]), p[2] == 1);
        // A lamp where roads meet, so a junction can be seen from the home block at night.
        if (arms >= 3) post(level, c.offset(sh.ox + 2, 1, sh.oz + 2), true);
        if (t.gate < 0) landmark(level, t, c, cols, rng);
    }

    /**
     * Now and then (zones.json landmarkChance) one of the zone's big things beside the road (0.71.0): on level verge,
     * facing the road, never over the paving, nowhere it does not fit. Not on a gate's piece (the gateway is built after).
     */
    private static void landmark(ServerLevel level, Tile t, BlockPos c, Map<Long, Col> cols, Random rng) {
        ZoneDef z = NbConfig.zone(t.in);
        List<String> marks = Props.landmarks(z);
        if (marks.isEmpty() || rng.nextDouble() >= Mth.clamp(z.landmarkChance, 0, 1)) return;
        String name = marks.get(rng.nextInt(marks.size()));
        List<Long> spots = new ArrayList<>();
        for (Map.Entry<Long, Col> e : cols.entrySet()) if (e.getValue().type == VERGE) spots.add(e.getKey());
        Collections.shuffle(spots, rng);
        for (int i = 0; i < Math.min(40, spots.size()); i++) {
            long k = spots.get(i);
            int x = (int) (k >> 32), zz = (int) k, top = cols.get(k).top;
            // Its front towards the nearest paving.
            int face = -1, best = 99;
            for (int d = 0; d < 4; d++) for (int step = 1; step <= 6 && step < best; step++) {
                Col q = cols.get(key(x + DX[d] * step, zz + DZ[d] * step));
                if (q != null && q.type == PAVED) {
                    face = d;
                    best = step;
                }
            }
            Direction f = face < 0 ? DIR[rng.nextInt(4)] : DIR[face];
            boolean ok = true;
            for (int[] cell : Props.cells(name, f)) {
                Col q = cols.get(key(x + cell[0], zz + cell[2]));
                if (q != null && q.type != VERGE || cell[1] == 0 && (q == null || q.top != top)) {
                    ok = false;
                    break;
                }
            }
            if (ok && Props.placeBig(level, c.offset(x, top + 1, zz), name, f)) return;
        }
    }

    /**
     * Rough country beside the path: crags (a few columns of bare rock, each a different height, hanging far below as
     * well) and mounds (a hump of earth with a stone on it). Never on the path itself, and not near the ends of the
     * arms, where bridges land.
     */
    private static void crags(Tile t, Map<Long, Col> cols, Random rng) {
        List<Long> keys = new ArrayList<>(cols.keySet());
        int limit = arm() - 4;
        int clusters = (int) Math.round(t.crags / 100.0 * keys.size() / 10.0);
        for (int n = 0; n < clusters; n++) {
            long k = keys.get(rng.nextInt(keys.size()));
            int d = rng.nextInt(4), base = cols.get(k).top;
            int x = (int) (k >> 32) + DX[d], z = (int) k + DZ[d];
            if (cols.containsKey(key(x, z))) continue; // it starts in open space beside the piece
            boolean mound = rng.nextInt(3) == 0;
            int size = mound ? 5 : 2 + rng.nextInt(4), x0 = x, z0 = z;
            for (int j = 0; j < size; j++) {
                if (Math.abs(x) <= limit && Math.abs(z) <= limit) {
                    Col old = cols.get(key(x, z));
                    if (old == null || old.type == VERGE) {
                        Col col = mound ? new Col(base + (j == 0 ? 2 : 1), VERGE) : new Col(base + (j == 0 ? 5 : 2) + rng.nextInt(4), CRAG);
                        col.stone = mound && j == 0;
                        cols.put(key(x, z), col);
                    }
                }
                if (mound) {
                    x = x0 + DX[j % 4];
                    z = z0 + DZ[j % 4];
                } else {
                    int d2 = rng.nextInt(3) == 0 ? rng.nextInt(4) : d;
                    x += DX[d2];
                    z += DZ[d2];
                }
            }
        }
    }

    private static void post(ServerLevel level, BlockPos at, boolean lamp) {
        if (level.getBlockState(at.below()).isAir()) return;
        set(level, at, look.post);
        if (!lamp) return;
        set(level, at.above(), look.post);
        set(level, at.above(2), look.lamp);
    }

    /** A straight stairway: a few flat blocks at the low end, one step up per block, a few flat blocks at the high end. */
    private static void stairs(ServerLevel level, Tile t, BlockPos c, Random rng) {
        int up = t.up, arm = arm(), rise = levelHeight();
        int px = up % 2 == 0 ? 1 : 0, pz = 1 - px;
        int first = -arm + (2 * arm + 1 - rise) / 2; // the first step
        BlockState step = look.stairs.defaultBlockState().setValue(StairBlock.FACING, DIR[up]);
        BlockState mossy = (look.stairs == Blocks.STONE_BRICK_STAIRS ? Blocks.MOSSY_STONE_BRICK_STAIRS : look.stairs).defaultBlockState().setValue(StairBlock.FACING, DIR[up]);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int u = -arm; u <= arm; u++) {
            boolean stepHere = u >= first && u < first + rise;
            int h = u < first ? 0 : stepHere ? u - first + 1 : rise;
            boolean landing = u <= -arm + 1 || u >= arm - 1;
            for (int w = landing ? -2 : -1; w <= (landing ? 2 : 1); w++) {
                int x = c.getX() + DX[up] * u + px * w, z = c.getZ() + DZ[up] * u + pz * w;
                m.set(x, c.getY() + h, z);
                if (stepHere && Math.abs(w) <= 1) set(level, m, rng.nextInt(4) == 0 ? mossy : step);
                else set(level, m, pick(look.paving, rng));
                int depth = 2 + rng.nextInt(2) - (Math.abs(w) == 2 ? 1 : 0);
                for (int layer = 1; layer <= depth; layer++) {
                    m.set(x, c.getY() + h - layer, z);
                    set(level, m, layer == 1 && stepHere ? look.paving[0] : pick(look.rock, rng));
                }
            }
        }
        for (int end = -1; end <= 1; end += 2) {
            int h = end < 0 ? 0 : rise;
            post(level, c.offset(DX[up] * arm * end + px * 2, h + 1, DZ[up] * arm * end + pz * 2), end > 0 || rng.nextBoolean());
            post(level, c.offset(DX[up] * arm * end - px * 2, h + 1, DZ[up] * arm * end - pz * 2), false);
        }
    }

    /** Where the bars of a tile's gate stand: the three blocks across the end of the road, at its lowest row. */
    private static BlockPos gateFoot(GameState gs, Tile t) {
        BlockPos c = centre(gs, t.cx, t.cz, t.level);
        return c.offset(DX[t.gate] * arm(), 1, DZ[t.gate] * arm());
    }

    private static Direction into(Tile t) {
        return t.gate == 0 ? Direction.NORTH : t.gate == 1 ? Direction.EAST : t.gate == 2 ? Direction.SOUTH : Direction.WEST;
    }

    /** The gate at the end of a tile's road, in the manner of the zone behind it (ZoneGate). Its name hangs over it (tick). */
    private static void gateway(ServerLevel level, GameState gs, Tile t) {
        ZoneGate.build(level, gateFoot(gs, t), into(t), ZoneGate.Style.of(t.zone), t.opened);
        t.label = -1;
    }

    private static String cap(String zone) {
        return zone.isEmpty() ? "?" : Character.toUpperCase(zone.charAt(0)) + zone.substring(1);
    }

    /** Once a second: the labels over the gates say what is true now (locked, a key in hand, open). */
    static void tick(ServerLevel level, GameState gs) {
        keysLetGo(level);
        if (!gs.grid || level.getGameTime() % 20 != 0) return;
        for (Tile t : gs.tiles) {
            if (t.gate < 0) continue;
            int want = t.opened ? (t.zone.isEmpty() ? 3 : 2) : gs.keys > 0 && known(t.zone) ? 1 : 0;
            if (t.label == want) continue;
            BlockPos at = gateFoot(gs, t).above(6);
            if (!level.isPositionEntityTicking(at)) continue;
            ZoneGate.renew(level, gateFoot(gs, t), into(t), ZoneGate.Style.of(t.zone), t.opened);
            for (ArmorStand a : level.getEntitiesOfClass(ArmorStand.class, new AABB(at).inflate(2.5), x -> x.getTags().contains(GATE_TAG))) a.discard();
            if (want <= 2) Structures.label(level, at.above(), cap(t.zone), want == 2 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.DARK_PURPLE, true, GATE_TAG);
            if (want == 0) Structures.label(level, at, "Locked - it needs a key", ChatFormatting.GRAY, false, GATE_TAG);
            if (want == 1) Structures.label(level, at, "Hold F to use your key", ChatFormatting.YELLOW, false, GATE_TAG);
            t.label = want;
        }
    }

    // ---------------------------------------------------------------- keys and gates

    /**
     * A player used a gate (F or right-click). 0.181.1: a key is turned by holding, like buying (Hold, the ring), for
     * twice as long; while it is held the key goes into the lock and turns (keyTurn). Until then it was sneak + right-click.
     */
    static void use(ServerPlayer p, Tile t) {
        ServerLevel level = p.serverLevel();
        GameState gs = GameState.get(p.server);
        if (!locked(t)) return;
        BlockPos foot = gateFoot(gs, t);
        if (!Hold.press(p, foot)) return;                                     // one hold, one go: no rattling over and over
        if (!known(t.zone)) {
            p.displayClientMessage(Component.literal("This lock is rusted shut. The way to " + t.zone + " is not open yet.").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        } else if (gs.keys <= 0) {
            rattle(p, t);
        } else {
            int need = 2 * NbConfig.settings.holdToBuyTicks;
            if (!Hold.ready(p, new net.minecraft.world.item.ItemStack(ModContent.OLD_KEY.get()), need)) {
                keyTurn(level, p, foot, into(t), Hold.progress(p, need));
                Hold.after(p);
                return;
            }
            KeyTurn k = TURNS.remove(p.getUUID());
            if (k != null) k.key.discard();
            open(level, gs, t);
        }
        Hold.after(p);
    }

    // ---------------------------------------------------------------- the key in the lock (0.181.1)

    private static final String KEY_TAG = "nb_key_turn";

    private static final class KeyTurn {
        final net.minecraft.world.entity.Display.ItemDisplay key;
        final BlockPos foot;
        long last;
        boolean in, turned;

        KeyTurn(net.minecraft.world.entity.Display.ItemDisplay key, BlockPos foot) {
            this.key = key;
            this.foot = foot;
        }
    }

    private static final Map<java.util.UUID, KeyTurn> TURNS = new java.util.HashMap<>();

    /**
     * The key at the padlock on the player's side of the gate, as far along as the hold: the first half it slides into
     * the keyhole, then it turns a quarter. A plain item display, moved smoothly by the game (interpolation).
     */
    private static void keyTurn(ServerLevel level, ServerPlayer p, BlockPos foot, Direction into, float f) {
        // the keyhole: the middle of the gate, a little over a block up, on the face towards the player
        double side = (p.getX() - (foot.getX() + 0.5)) * into.getStepX() + (p.getZ() - (foot.getZ() + 0.5)) * into.getStepZ() < 0 ? -1 : 1;
        double nx = into.getStepX() * side, nz = into.getStepZ() * side;    // out of the lock, towards the player
        // where each style's lock has its keyhole (models/block/gate/*_lock.json): the Road's padlock hangs higher, the Foundry's is a plate
        BlockState gate = level.getBlockState(foot);
        ZoneGate.Style style = gate.is(ZoneGate.BLOCK.get()) ? gate.getValue(ZoneGate.STYLE) : ZoneGate.Style.PLAIN;
        double up = style == ZoneGate.Style.ROAD ? 1.51 : style == ZoneGate.Style.FOUNDRY ? 1.53 : 1.13, face = style == ZoneGate.Style.FOUNDRY ? 0.44 : 0.36;
        double hx = foot.getX() + 0.5 + nx * face, hy = foot.getY() + up, hz = foot.getZ() + 0.5 + nz * face;
        KeyTurn k = TURNS.get(p.getUUID());
        if (k != null && (!k.key.isAlive() || !k.foot.equals(foot))) {
            k.key.discard();
            k = null;
        }
        float scale = 0.62F;
        if (k == null) {
            var e = EntityType.ITEM_DISPLAY.create(level);
            if (e == null) return;
            e.moveTo(hx, hy, hz, 0, 0);
            e.addTag(KEY_TAG);
            net.minecraft.nbt.CompoundTag tag = e.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            tag.put("item", new net.minecraft.world.item.ItemStack(ModContent.GATE_KEY_TURN.get()).save(new net.minecraft.nbt.CompoundTag()));
            tag.putString("item_display", "none");
            net.minecraft.nbt.CompoundTag light = new net.minecraft.nbt.CompoundTag();
            light.putInt("sky", 9);
            light.putInt("block", 9);
            tag.put("brightness", light);
            tag.put("transformation", keyPose(nx, nz, scale, 0.5 * scale + 0.35, 0));
            e.load(tag);
            level.addFreshEntity(e);
            k = new KeyTurn(e, foot.immutable());
            TURNS.put(p.getUUID(), k);
        }
        k.last = level.getGameTime();
        float slide = Math.min(1F, f / 0.5F), turn = Mth.clamp((f - 0.5F) / 0.4F, 0F, 1F);
        double out = 0.5 * scale + 0.35 - 0.45 * slide;                     // the tip goes 0.1 into the lock
        net.minecraft.nbt.CompoundTag tag = k.key.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        tag.put("transformation", keyPose(nx, nz, scale, out, turn * 90F));
        tag.putInt("interpolation_duration", 4);
        tag.putInt("start_interpolation", 0);
        k.key.load(tag);
        if (slide >= 1F && !k.in) {
            k.in = true;
            level.playSound(null, hx, hy, hz, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1.0F, 1.4F);
        }
        if (turn >= 1F && !k.turned) {
            k.turned = true;
            level.playSound(null, hx, hy, hz, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 1.0F, 0.6F);
        }
    }

    /** The key, lying along n's opposite (tip into the lock), its middle out from the keyhole along n, turned by roll degrees. */
    private static net.minecraft.nbt.CompoundTag keyPose(double nx, double nz, float scale, double out, float roll) {
        // The flat key's teeth are at its own +x, but the game turns a displayed item half round before anything else, so they
        // come out at -x: yaw that end into the lock, then roll it about the shaft (the other way, for the same turn as seen).
        double yaw = Math.atan2(-nz, nx), r = Math.toRadians(-roll);
        net.minecraft.nbt.CompoundTag t = new net.minecraft.nbt.CompoundTag();
        t.put("left_rotation", floats(0, (float) Math.sin(yaw / 2), 0, (float) Math.cos(yaw / 2)));
        t.put("right_rotation", floats((float) Math.sin(r / 2), 0, 0, (float) Math.cos(r / 2)));
        t.put("translation", floats((float) (nx * out), 0, (float) (nz * out)));
        t.put("scale", floats(scale, scale, scale));
        return t;
    }

    private static net.minecraft.nbt.ListTag floats(float... v) {
        net.minecraft.nbt.ListTag l = new net.minecraft.nbt.ListTag();
        for (float f : v) l.add(net.minecraft.nbt.FloatTag.valueOf(f));
        return l;
    }

    /** Every tick: a key whose hold has stopped comes out of the lock and is gone. */
    private static void keysLetGo(ServerLevel level) {
        if (TURNS.isEmpty()) return;
        long now = level.getGameTime();
        TURNS.values().removeIf(k -> {
            if (k.key.level() != level) return false;
            if (now - k.last <= 10 && k.key.isAlive()) return false;
            k.key.discard();
            return true;
        });
    }

    /** /nb debug gotogate: in front of a locked gate whose zone is known, facing its lock. False: none. */
    static boolean goToGate(ServerPlayer p) {
        GameState gs = GameState.get(p.server);
        for (Tile t : gs.tiles) {
            if (t.gate < 0 || !locked(t) || !known(t.zone)) continue;
            BlockPos foot = gateFoot(gs, t);
            Direction in = into(t);
            double x = foot.getX() + 0.5 - in.getStepX() * 2.5, z = foot.getZ() + 0.5 - in.getStepZ() * 2.5;
            p.teleportTo(p.server.overworld(), x, foot.getY(), z, in.toYRot(), 12F);
            return true;
        }
        return false;
    }

    /** A key left in a lock when the world was saved mid-turn: gone on loading. */
    static boolean leftoverKey(net.minecraft.world.entity.Entity e) {
        return e instanceof net.minecraft.world.entity.Display.ItemDisplay && e.getTags().contains(KEY_TAG);
    }

    /**
     * A key is spent on this gate: its bars go, the zone behind it gets its first piece of road, and the other gates
     * to that zone become plain arches (their roads go on as ordinary roads).
     */
    private static void open(ServerLevel level, GameState gs, Tile t) {
        String zone = t.zone;
        gs.keys = Math.max(0, gs.keys - 1);
        t.opened = true;
        gs.zoneOpened.put(zone, gs.round);
        ZoneGate.open(level, gateFoot(gs, t), into(t));
        int others = 0;
        for (Tile o : gs.tiles) {
            o.label = -1;
            if (o == t || !locked(o) || !o.zone.equalsIgnoreCase(zone)) continue;
            ZoneGate.open(level, gateFoot(gs, o), into(o));
            o.opened = true;
            o.zone = "";
            others++;
        }
        gs.setDirty();
        BlockPos foot = gateFoot(gs, t);
        level.playSound(null, foot, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 2.0F, 0.5F);
        level.playSound(null, foot, SoundEvents.BELL_RESONATE, SoundSource.AMBIENT, 2.0F, 0.7F);
        Notices.all(level, Notices.card(ModContent.OLD_KEY.get(), ChatFormatting.LIGHT_PURPLE, ZoneBanner.zoneName(zone) + " is open", "Something will come there every night now.",
                "The key turns. The gate swings open: " + zone + " lies beyond, with a source block on it" + (gs.tieredSources ? " that holds better things than those nearer home" : " that grows back like the one at home") + ". Something will come there every night now."
                + (others > 0 ? " Its other gate" + (others > 1 ? "s stand" : " stands") + " open and empty now." : "")).map().at(foot));
        enter(level, gs, t);
    }

    /** The first piece of a zone, in the cell behind the gate that was opened: a junction, with a source block on it. */
    private static void enter(ServerLevel level, GameState gs, Tile gate) {
        String zone = NbConfig.zone(gate.zone).name;
        End e = new End(gate, gate.gate, gate.cx + DX[gate.gate], gate.cz + DZ[gate.gate], exitLevel(gate, gate.gate));
        if (at(gs, e.cx, e.cz, e.level) != null) {
            Nightblock.LOG.warn("Nightblock: the cell behind the gate to {} is taken", zone);
            return;
        }
        Random rng = rng(level, gs);
        if (Dungeon.underground(zone) && Dungeon.enter(level, gs, gate, zone, rng)) return;
        Tile best = null;
        int bestEnds = -1;
        for (String k : new String[]{"cross", "tee", "elbow", "hall"}) {
            Tile t = shape(gs, e, k, rng);
            if (t == null) continue;
            t.in = zone;
            gs.tiles.add(t);
            int n = ends(gs, zone, true, false).size();
            gs.tiles.remove(t);
            if (n > bestEnds) {
                best = t;
                bestEnds = n;
            }
            if (n >= 2) break;
        }
        if (best == null) return;
        gs.tiles.add(best);
        gs.setDirty();
        build(level, gs, best, rng);
        BlockPos c = middle(gs, best);
        if (NbConfig.settings.sourceBlocks) {
            // In the middle of the junction: what it drops when mined lands on the paving, not in the void.
            Structures.source(level, gs, c.above());
        }
    }

    // ---------------------------------------------------------------- telling the players

    /** A piece of one cell, or a long one of two or three. */
    private static void announce(ServerLevel level, GameState gs, List<Tile> piece) {
        Tile t = piece.get(0);
        if (piece.size() == 1) {
            announce(level, gs, t, false);
            return;
        }
        ZoneDef z = NbConfig.zone(t.in);
        String road = z == null || z.road == null || z.road.isEmpty() ? "road" : z.road;
        boolean bend = false;
        StringBuilder more = new StringBuilder();
        for (Tile p : piece) {
            bend |= p.kind.equals("elbow");
            if (locked(p)) more.append(" One way ends at a locked gate: ").append(p.zone).append('.');
        }
        road(level, t, "A long stretch of " + road + (bend ? ", with a bend in it," : "") + " has drifted in" + (t.in.isEmpty() ? "" : "to " + t.in) + "." + more + " Build a bridge out to it.", more.toString());
    }

    private static void announce(ServerLevel level, GameState gs, Tile t, boolean withRoom) {
        ZoneDef z = NbConfig.zone(t.in);
        String road = z == null || z.road == null || z.road.isEmpty() ? "road" : z.road;
        String what = switch (t.kind) {
            case "hall" -> "A stretch of " + road;
            case "elbow" -> "A bend of " + road;
            case "tee" -> "A fork of " + road;
            case "cross" -> "A crossroads of " + road;
            case "stairs" -> "A stairway of " + road;
            default -> "A piece of " + road;
        };
        String more = "";
        if (locked(t)) more += " One way ends at a locked gate: " + t.zone + ".";
        if (!withRoom) more += " Build a bridge out to it.";
        road(level, t, what + " has drifted in" + (t.in.isEmpty() ? "" : "to " + t.in) + "." + more, locked(t) ? " One way ends at a locked gate: " + t.zone + "." : "");
    }

    /** New road, the same few words every time, so that several pieces at once make one card with a count. */
    private static void road(ServerLevel level, Tile t, String full, String gate) {
        Notices.all(level, Notices.card(gate.isEmpty() ? Items.STONE_BRICKS : Items.IRON_DOOR, ChatFormatting.AQUA, gate.isEmpty() ? "New road" : "New road, and a gate",
                gate.isEmpty() ? t.in.isEmpty() ? "" : "In " + t.in + "." : gate.trim(), full).map().at(middle(GameState.get(level), t)));
    }

    /** For /nb debug grid: each level seen from above, north at the top. */
    static List<String> map(GameState gs) {
        List<String> out = new ArrayList<>();
        if (gs.tiles.isEmpty()) return out;
        int x0 = 0, x1 = 0, z0 = 0, z1 = 0, l0 = 0, l1 = 0;
        for (Tile t : gs.tiles) {
            x0 = Math.min(x0, t.cx - 1);
            x1 = Math.max(x1, t.cx + 1);
            z0 = Math.min(z0, t.cz - 1);
            z1 = Math.max(z1, t.cz + 1);
            l0 = Math.min(l0, t.level);
            l1 = Math.max(l1, t.level + (t.up >= 0 ? 1 : 0));
        }
        for (int lv = l1; lv >= l0; lv--) {
            out.add("level " + lv + ":");
            for (int z = z0; z <= z1; z++) {
                StringBuilder sb = new StringBuilder("  ");
                for (int x = x0; x <= x1; x++) {
                    Tile t = at(gs, x, z, lv);
                    char ch = t == null ? (reserved(gs, x, z, lv) ? 'G' : '.') : switch (t.kind) {
                        case "home" -> 'H';
                        case "structure" -> t.level == lv ? 'K' : 'k';
                        case "room" -> t.in.isEmpty() ? 'R' : 'r';
                        case "hall" -> (t.open & 5) != 0 ? '|' : '-';
                        case "elbow" -> t.in.isEmpty() ? 'L' : 'l';
                        case "tee" -> t.in.isEmpty() ? 'T' : 't';
                        case "cross" -> t.in.isEmpty() ? '+' : 'x';
                        case "stairs" -> t.level == lv ? 'u' : 'S';
                        case "annex" -> t.in.isEmpty() ? 'A' : 'a';
                        case "site" -> t.in.isEmpty() ? 'D' : 'd';
                        default -> '?';
                    };
                    sb.append(ch);
                }
                out.add(sb.toString());
            }
        }
        StringBuilder rooms = new StringBuilder();
        for (Tile t : gs.tiles) {
            if (t.kind.equals("room")) rooms.append(' ').append(t.island).append('@').append(t.cx).append(',').append(t.cz).append(',').append(t.level);
            if (t.kind.equals("structure")) rooms.append(' ').append(t.island).append('@').append(t.cx).append(',').append(t.cz).append(',').append(t.level);
            if (t.gate >= 0) rooms.append(locked(t) ? " gate[" : t.zone.isEmpty() ? " arch[" : " open gate[").append(t.zone).append("]@").append(t.cx).append(',').append(t.cz).append(' ').append(SIDE[t.gate]);
        }
        out.add("H home, R room, K structure, A grounds or an island's outlying lobe, | - straight, L bend, T fork, + crossroads, u/S stairway (low/high), G kept for a gate; small letters: another zone;" + rooms);
        StringBuilder zones = new StringBuilder("road ends pointing at free cells: " + ends(gs, "", true, false).size() + " (home sides free: " + ends(gs, "", false, true).size() + ")");
        for (String z : gs.zoneOpened.keySet()) zones.append("; in ").append(z).append(": ").append(ends(gs, z, true, false).size());
        int joined = 0;
        for (Tile t : gs.tiles) if (t.joined != 0) joined++;
        zones.append("; cells in long pieces: ").append(joined);
        out.add(zones.toString());
        out.add(Structures.debug(gs));
        return out;
    }

    // ---------------------------------------------------------------- what the rest of the game asks

    /** Over (or under) the road itself, verge and all - not the empty rest of its cell, where players build. */
    private static boolean onRoad(GameState gs, Tile t, int x, int z) {
        BlockPos c = centre(gs, t.cx, t.cz, t.level);
        int dx = x - c.getX(), dz = z - c.getZ();
        if (t.seed != 0) {
            Paths.Shape sh = path(gs, t);
            if (Math.abs(dx - sh.ox) <= 3 && Math.abs(dz - sh.oz) <= 3) return true;
            for (int s = 0; s < 4; s++) {
                if (sh.len[s] < 0) continue;
                int px = s % 2 == 0 ? 1 : 0, pz = 1 - px;
                int along = dx * DX[s] + dz * DZ[s], across = dx * px + dz * pz;
                if (along < sh.start[s] || along > sh.len[s] + 1) continue;
                int i = Math.min(along, sh.len[s]) - sh.start[s];
                if (across >= sh.lo[s][i] - 2 && across <= sh.hi[s][i] + 2) return true;
            }
            return false;
        }
        if (Math.abs(dx) <= 3 && Math.abs(dz) <= 3) return true;
        for (int s = 0; s < 4; s++) {
            if ((t.open & (1 << s)) == 0) continue;
            int px = s % 2 == 0 ? 1 : 0, pz = 1 - px;
            int along = dx * DX[s] + dz * DZ[s], across = dx * px + dz * pz;
            if (along > 0 && along <= armLength(t, s) + 1 && Math.abs(across) <= 3) return true;
        }
        return false;
    }

    /**
     * Where monsters come in along the roads (0.61.0): two blocks in from the end of every road arm that runs off into
     * empty sky (the cell it points at is free) or up to a zone's gate, on the road's own surface.
     */
    static List<BlockPos> arrivals(GameState gs) {
        List<BlockPos> out = new ArrayList<>();
        if (!gs.grid) return out;
        for (Tile t : gs.tiles) {
            if (!road(t) || t.deep) continue;
            for (int s = 0; s < 4; s++) {
                if ((t.open & (1 << s)) == 0 || (t.joined & (1 << s)) != 0) continue;
                int lv = exitLevel(t, s);
                if (t.gate != s && !free(gs, t.cx + DX[s], t.cz + DZ[s], lv)) continue;
                BlockPos c = centre(gs, t.cx, t.cz, t.level);
                int px = s % 2 == 0 ? 1 : 0, pz = 1 - px;
                if (t.seed != 0) {
                    Paths.Shape sh = path(gs, t);
                    if (sh.len[s] < 0) continue;
                    int u = Math.max(sh.start[s], sh.len[s] - 2), i = u - sh.start[s];
                    int a = (sh.lo[s][i] + sh.hi[s][i]) / 2;
                    out.add(c.offset(DX[s] * u + px * a, sh.height[s][i] + 1, DZ[s] * u + pz * a));
                } else {
                    int u = armLength(t, s) - 2;
                    out.add(centre(gs, t.cx, t.cz, lv).offset(DX[s] * u, 1, DZ[s] * u));
                }
            }
        }
        // 0.70.1: and the "spawn" markers of the destinations still standing.
        for (Map.Entry<String, GameState.Site> e : gs.sites.entrySet()) if (hasSite(gs, e.getKey())) out.addAll(e.getValue().spawns);
        return out;
    }

    /** A road arm's barricade (0.63.0): its key, the side the arm runs off to, and the road's top block across it. */
    record Spot(String key, int side, List<BlockPos> columns) {}

    /**
     * Where barricades stand (0.63.0): on some of the arms that run off into empty sky (Gates.chance of them, the same
     * ones every time for a run), across the road five blocks in from its end, verge to verge - between where the
     * monsters come in (arrivals) and the players.
     */
    static List<Spot> barricadeSpots(GameState gs, double chance) {
        List<Spot> out = new ArrayList<>();
        if (!gs.grid || chance <= 0) return out;
        for (Tile t : gs.tiles) {
            if (!road(t) || t.seed == 0) continue;
            for (int s = 0; s < 4; s++) {
                if ((t.open & (1 << s)) == 0 || (t.joined & (1 << s)) != 0 || t.gate == s) continue;
                if (!free(gs, t.cx + DX[s], t.cz + DZ[s], exitLevel(t, s))) continue;
                long h = gs.origin.asLong() * 31 + gs.run;
                h = h * 31 + t.cx; h = h * 31 + t.cz; h = h * 31 + t.level; h = h * 31 + s;
                if (new Random(h).nextDouble() >= chance) continue;
                Paths.Shape sh = path(gs, t);
                if (sh.len[s] < 0) continue;
                int u = sh.len[s] - 5;
                if (u <= sh.start[s] + 1) continue;
                int i = u - sh.start[s];
                int px = s % 2 == 0 ? 1 : 0, pz = 1 - px;
                BlockPos c = centre(gs, t.cx, t.cz, t.level);
                List<BlockPos> cols = new ArrayList<>();
                for (int a = sh.lo[s][i] - 2; a <= sh.hi[s][i] + 2; a++) {
                    cols.add(c.offset(DX[s] * u + px * a, sh.height[s][i], DZ[s] * u + pz * a));
                }
                out.add(new Spot(t.cx + "," + t.cz + "," + t.level + "," + s, s, cols));
            }
        }
        return out;
    }

    /** Part of a road as it drifted in: monsters do not claw it away. Gates count too. */
    static boolean ground(GameState gs, BlockPos pos) {
        if (!gs.grid) return false;
        if (gate(gs, pos) != null) return true;
        int lh = levelHeight();
        for (Tile t : gs.tiles) {
            if (!road(t)) continue;
            int top = gs.origin.getY() + t.level * lh;
            int above = t.up >= 0 ? lh : 0, below = 6;
            if (t.seed != 0) {
                Paths.Shape sh = path(gs, t);
                above = sh.top;
                below = 6 - sh.bottom;
            }
            if (pos.getY() < top - below || pos.getY() > top + above) continue;
            if (onRoad(gs, t, pos.getX(), pos.getZ())) return true;
        }
        return false;
    }

    /** The tile whose gate this block belongs to, or null. */
    static Tile gate(GameState gs, BlockPos pos) {
        if (!gs.grid) return null;
        for (Tile t : gs.tiles) {
            if (!locked(t)) continue;
            BlockPos foot = gateFoot(gs, t);
            int px = t.gate % 2 == 0 ? 1 : 0, pz = 1 - px;
            int along = (pos.getX() - foot.getX()) * (1 - px) + (pos.getZ() - foot.getZ()) * (1 - pz);
            int across = (pos.getX() - foot.getX()) * px + (pos.getZ() - foot.getZ()) * pz;
            int up = pos.getY() - foot.getY();
            if (along == 0 && Math.abs(across) <= 2 && up >= 0 && up <= 4) return t;
        }
        return null;
    }

    /** A player tried a gate. */
    static void rattle(ServerPlayer p, Tile t) {
        p.displayClientMessage(Component.literal("Locked. You need a key to enter " + t.zone + ".").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.6F, 0.6F);
    }

    /**
     * True on a piece of road nobody is near: wave monsters do not appear there, since they could not reach anyone
     * across the gaps and the night would never end.
     */
    static boolean idle(GameState gs, int x, int z, List<ServerPlayer> targets) {
        if (!gs.grid) return false;
        int roof = Dungeon.idleRoof(gs, x, z, targets);
        if (roof >= 0) return roof == 1;
        for (ServerPlayer p : targets) {
            double px = p.getX() - (x + 0.5), pz = p.getZ() - (z + 0.5);
            if (px * px + pz * pz <= 144) return false;
        }
        for (Tile t : gs.tiles) {
            if (road(t) && onRoad(gs, t, x, z)) return true;
            if (!t.kind.equals("annex")) continue;
            // Grounds and outlying lobes: nobody near, nobody to reach.
            BlockPos c = centre(gs, t.cx, t.cz, t.level);
            if (Math.abs(x - c.getX()) > cell() / 2 || Math.abs(z - c.getZ()) > cell() / 2) continue;
            for (ServerPlayer p : targets) {
                double px = p.getX() - (x + 0.5), pz = p.getZ() - (z + 0.5);
                if (px * px + pz * pz <= 18 * 18) return false;
            }
            return true;
        }
        return Structures.idle(gs, x, z, targets);
    }
}
