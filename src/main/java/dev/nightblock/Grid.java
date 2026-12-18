package dev.nightblock;

import dev.nightblock.GameState.Tile;
import dev.nightblock.NbConfig.IslandDef;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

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
        return !t.kind.equals("home") && !t.kind.equals("room");
    }

    /** The level a tile's opening on that side is at: its own, or one up at the high end of a stairway. */
    private static int exitLevel(Tile t, int side) {
        return t.level + (t.up == side ? 1 : 0);
    }

    static Tile at(GameState gs, int cx, int cz, int level) {
        for (Tile t : gs.tiles) {
            if (t.cx == cx && t.cz == cz && (t.level == level || (t.up >= 0 && t.level + 1 == level))) return t;
        }
        return null;
    }

    /** Kept empty: the cell behind a gate. */
    private static boolean reserved(GameState gs, int cx, int cz, int level) {
        for (Tile t : gs.tiles) {
            if (t.gate >= 0 && t.cx + DX[t.gate] == cx && t.cz + DZ[t.gate] == cz && exitLevel(t, t.gate) == level) return true;
        }
        return false;
    }

    private static boolean free(GameState gs, int cx, int cz, int level) {
        if (cx == 0 && cz == 0) return false; // nothing over or under the home block
        return level >= LOWEST && level <= HIGHEST && at(gs, cx, cz, level) == null && !reserved(gs, cx, cz, level);
    }

    /** A road (or a side of the home block) pointing at a free cell. */
    private record End(Tile from, int side, int cx, int cz, int level) {}

    private static List<End> ends(GameState gs, boolean roads, boolean home) {
        List<End> out = new ArrayList<>();
        for (Tile t : gs.tiles) {
            boolean isHome = t.kind.equals("home");
            if (isHome ? !home : !roads || !road(t)) continue;
            for (int s = 0; s < 4; s++) {
                if ((t.open & (1 << s)) == 0 || t.gate == s) continue;
                int cx = t.cx + DX[s], cz = t.cz + DZ[s], lv = exitLevel(t, s);
                if (free(gs, cx, cz, lv)) out.add(new End(t, s, cx, cz, lv));
            }
        }
        return out;
    }

    /**
     * Nearest the home block first, give or take: the map grows as a cluster with the odd long arm, not as one road
     * marching off for ever.
     */
    private static void nearestFirst(List<End> ends, Random rng) {
        Map<End, Double> score = new java.util.IdentityHashMap<>();
        for (End e : ends) score.put(e, Math.abs(e.cx) + Math.abs(e.cz) + 2.0 * Math.abs(e.level) + rng.nextDouble() * 2.5);
        ends.sort((a, b) -> Double.compare(score.get(a), score.get(b)));
    }

    private static int gates(GameState gs) {
        int n = 0;
        for (Tile t : gs.tiles) if (t.gate >= 0) n++;
        return n;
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
        Machines.catchUp(level, gs);
        home(gs);
        boolean room = false;
        // Designs without a pool: night-0 ones (Star Isle) stand beside the home block from the start, the others
        // come one a night, in list order.
        for (IslandDef d : NbConfig.islands) {
            if (d != null && d.name != null && !IslandPlan.pooled(d) && d.afterNight <= 0 && !Islands.has(gs, d.name)) room(level, gs, d, -1, true);
        }
        if (gs.round <= 0) return;
        for (IslandDef d : NbConfig.islands) {
            if (d == null || d.name == null || IslandPlan.pooled(d) || d.afterNight <= 0 || d.afterNight > gs.round || Islands.has(gs, d.name)) continue;
            room |= room(level, gs, d, -1, false);
            break;
        }
        IslandPlan plan = Islands.plan(level, gs);
        for (int i = 0; i < plan.order.size(); i++) {
            IslandDef d = plan.order.get(i);
            if (Islands.has(gs, d.name)) continue;
            if (Islands.night(gs, plan, i) <= gs.round) room |= room(level, gs, plan.dressed(d), i, false);
            break;
        }
        if (!room) road(level, gs, 1, null, true);
    }

    /** For /nb island: the next room now, whatever the night; a piece of road once every room is here. */
    static boolean force(ServerLevel level, GameState gs) {
        home(gs);
        for (IslandDef d : NbConfig.islands) {
            if (d == null || d.name == null || IslandPlan.pooled(d) || Islands.has(gs, d.name)) continue;
            return room(level, gs, d, -1, d.afterNight <= 0);
        }
        IslandPlan plan = Islands.plan(level, gs);
        for (int i = 0; i < plan.order.size(); i++) {
            IslandDef d = plan.order.get(i);
            if (!Islands.has(gs, d.name)) return room(level, gs, plan.dressed(d), i, false);
        }
        return road(level, gs, 1, null, true) != null;
    }

    /** For /nb debug road: a piece of road now, of that kind if one is named. */
    static boolean forceRoad(ServerLevel level, GameState gs, String kind) {
        home(gs);
        return road(level, gs, 1, kind == null || kind.isBlank() ? null : kind, true) != null;
    }

    // ---------------------------------------------------------------- rooms

    private static boolean room(ServerLevel level, GameState gs, IslandDef d, int index, boolean besideHome) {
        Random rng = rng(level, gs);
        int cell = cell();
        List<End> ends = ends(gs, !besideHome, besideHome);
        Tile junction = null;
        if (!besideHome && ends.size() < 3) {
            // Few road ends to spare: a junction comes with the room, with an arm for the room and (if it can) two
            // left pointing on - with only one, the map would grow as a single road marching away from home.
            junction = road(level, gs, 3, null, true);
            ends = ends(gs, true, false);
            if (junction != null) {
                // The room hangs off the new junction if it can: they arrived together.
                List<End> near = new ArrayList<>();
                for (End e : ends) if (e.from == junction) near.add(e);
                if (!near.isEmpty()) ends = near;
            }
        }
        nearestFirst(ends, rng);
        for (End e : ends) {
            // The end of the road it hangs off (or the home block), and its centre: one gap past that end, so the
            // bridge is the same length for a small island as for a wide one - but never past the middle of its cell.
            BlockPos from = besideHome ? gs.origin
                    : centre(gs, e.from.cx, e.from.cz, exitLevel(e.from, e.side)).offset(DX[e.side] * arm(), 0, DZ[e.side] * arm());
            int out = Math.min(besideHome ? cell : cell - arm(), Islands.reachOf(level, gs, d) + gap() + 1);
            BlockPos base = new BlockPos(from.getX() + DX[e.side] * out, centre(gs, e.cx, e.cz, e.level).getY(), from.getZ() + DZ[e.side] * out);
            if (!Islands.spawnAt(level, gs, d, index, base, from)) continue;
            Tile t = new Tile();
            t.kind = "room";
            t.cx = e.cx;
            t.cz = e.cz;
            t.level = e.level;
            t.open = 1 << opp(e.side);
            t.island = d.name;
            gs.tiles.add(t);
            gs.setDirty();
            return true;
        }
        // Every way is built over: it comes the old way, off on its own.
        Nightblock.LOG.warn("Nightblock: no free cell on the grid for {}; it drifts in on its own", d.name);
        Islands.spawn(level, gs, d, index);
        return Islands.has(gs, d.name);
    }

    // ---------------------------------------------------------------- roads

    private static final String[] KINDS = {"hall", "elbow", "tee", "cross", "stairs_up", "stairs_down"};

    /**
     * Adds one piece of road at some open end, leaving at least "spare" roads pointing at free cells when it is done.
     * kind: one of KINDS, or null for whatever fits (forks when ends are scarce, straights and bends otherwise).
     */
    private static Tile road(ServerLevel level, GameState gs, int spare, String kind, boolean announce) {
        Random rng = rng(level, gs);
        List<End> roadEnds = ends(gs, true, false), homeEnds = ends(gs, false, true);
        nearestFirst(roadEnds, rng);
        Collections.shuffle(homeEnds, rng);
        // Roads grow from roads; from the home block only when there is no road yet, or now and then for a new branch.
        List<End> order = new ArrayList<>();
        if (!roadEnds.isEmpty() && !homeEnds.isEmpty() && rng.nextInt(6) == 0) order.add(homeEnds.remove(0));
        order.addAll(roadEnds);
        order.addAll(homeEnds);
        boolean first = gates(gs) == 0;

        List<String> kinds = new ArrayList<>();
        if (kind != null) kinds.add(kind);
        else {
            // Scarce ends (or the first piece of the run, which carries the first gate): something that forks.
            int[] weight = first || roadEnds.size() <= 2 || spare > 1 ? new int[]{0, 0, 6, 3, 1, 0} : new int[]{6, 6, 4, 1, 1, 1};
            List<String> bag = new ArrayList<>();
            for (int i = 0; i < KINDS.length; i++) for (int k = 0; k < weight[i]; k++) bag.add(KINDS[i]);
            Collections.shuffle(bag, rng);
            if (first) kinds.add("tee"); // the first piece: one road towards home, one to a gate, one off into the void
            for (String k : bag) if (!kinds.contains(k)) kinds.add(k);
            for (String k : KINDS) if (!kinds.contains(k)) kinds.add(k);
        }
        NbConfig.Settings s = NbConfig.settings;
        boolean gatesLeft = s.gateZones != null && !s.gateZones.isEmpty() && gates(gs) < s.maxGates;
        // Tries that each ask less: with the first gate of the run on it; with the spare ends asked for; with two
        // ends left; with one end left at all.
        for (int pass = first && gatesLeft ? 0 : 1; pass < 4; pass++) {
            int want = pass < 2 ? spare : pass == 2 ? Math.min(spare, 2) : 1;
            for (End e : order) {
                for (String k : kinds) {
                    Tile t = shape(gs, e, k, rng);
                    if (t == null) continue;
                    gs.tiles.add(t);
                    boolean wantGate = gatesLeft && !t.kind.equals("stairs") && (pass == 0 || (!first && kind == null && rng.nextDouble() < s.gateChance));
                    if (wantGate) {
                        gate(gs, t, opp(e.side), first, rng);
                        if (t.gate >= 0 && ends(gs, true, false).size() < want) {
                            t.gate = -1;
                            t.zone = "";
                        }
                    }
                    if (ends(gs, true, false).size() < want || (pass == 0 && t.gate < 0)) {
                        gs.tiles.remove(t);
                        continue;
                    }
                    gs.setDirty();
                    build(level, gs, t, rng);
                    if (announce) announce(level, gs, t, false);
                    return t;
                }
            }
        }
        Nightblock.LOG.warn("Nightblock: nowhere on the grid for another piece of road ({} tiles)", gs.tiles.size());
        return null;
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
    private static void gate(GameState gs, Tile t, int entry, boolean first, Random rng) {
        List<Integer> arms = new ArrayList<>();
        for (int s = 0; s < 4; s++) {
            if (s != entry && (t.open & (1 << s)) != 0 && free(gs, t.cx + DX[s], t.cz + DZ[s], exitLevel(t, s))) arms.add(s);
        }
        if (arms.isEmpty()) return;
        List<String> zones = NbConfig.settings.gateZones;
        t.gate = arms.get(rng.nextInt(arms.size()));
        // More gates to the first place than to the others: whichever of them is opened, the rest of its gates go quiet.
        t.zone = first || rng.nextInt(2) == 0 ? zones.get(0) : zones.get(rng.nextInt(zones.size()));
    }

    // ---------------------------------------------------------------- building

    private static final Block[] PAVING = {Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS,
            Blocks.MOSSY_STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.COBBLESTONE,
            Blocks.MOSSY_COBBLESTONE};
    private static final Block[] VERGE = {Blocks.GRASS_BLOCK, Blocks.GRASS_BLOCK, Blocks.MOSS_BLOCK, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.ROOTED_DIRT};
    private static final Block[] ROCK = {Blocks.STONE, Blocks.STONE, Blocks.COBBLESTONE, Blocks.ANDESITE, Blocks.TUFF, Blocks.DEEPSLATE};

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
        boolean toHome = t.cx + DX[side] == 0 && t.cz + DZ[side] == 0 && exitLevel(t, side) == 0;
        return toHome ? cell() - gap() : arm();
    }

    private static void build(ServerLevel level, GameState gs, Tile t, Random rng) {
        BlockPos c = centre(gs, t.cx, t.cz, t.level);
        if (t.kind.equals("stairs")) stairs(level, t, c, rng);
        else flat(level, t, c, rng);
        if (t.gate >= 0) gateway(level, t, c);
        level.playSound(null, c, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 2.0F, 0.55F);
        level.sendParticles(ParticleTypes.CLOUD, c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, 60, 4, 1, 4, 0.02);
    }

    /** A straight, a bend, a fork or a crossroads: three-wide arms from the middle of the cell, a little square where they meet. */
    private static void flat(ServerLevel level, Tile t, BlockPos c, Random rng) {
        // Columns of paving: x,z offsets from the middle. true: road proper; false: the rough verge beside it.
        Map<Long, Boolean> cols = new LinkedHashMap<>();
        List<int[]> posts = new ArrayList<>();
        int arms = Integer.bitCount(t.open);
        int square = arms >= 3 ? 2 : 1;
        for (int x = -square; x <= square; x++) for (int z = -square; z <= square; z++) {
            if (square == 2 && Math.abs(x) == 2 && Math.abs(z) == 2 && rng.nextInt(3) != 0) continue;
            cols.put(key(x, z), true);
        }
        for (int s = 0; s < 4; s++) {
            if ((t.open & (1 << s)) == 0) continue;
            int len = armLength(t, s), px = s % 2 == 0 ? 1 : 0, pz = 1 - px;
            for (int u = 0; u <= len; u++) for (int w = -1; w <= 1; w++) cols.put(key(DX[s] * u + px * w, DZ[s] * u + pz * w), true);
            // A landing at the end, five wide, with a post either side.
            for (int u = len - 1; u <= len; u++) for (int w = -2; w <= 2; w += 4) cols.put(key(DX[s] * u + px * w, DZ[s] * u + pz * w), true);
            if (t.gate != s) {
                posts.add(new int[]{DX[s] * len + px * 2, DZ[s] * len + pz * 2, rng.nextInt(2)});
                posts.add(new int[]{DX[s] * len - px * 2, DZ[s] * len - pz * 2, 0});
            }
        }
        // A ragged verge.
        List<long[]> verge = new ArrayList<>();
        for (long k : cols.keySet()) {
            int x = (int) (k >> 32), z = (int) k;
            for (int s = 0; s < 4; s++) {
                long n = key(x + DX[s], z + DZ[s]);
                if (!cols.containsKey(n) && rng.nextInt(100) < 22) verge.add(new long[]{n});
            }
        }
        for (long[] v : verge) cols.putIfAbsent(v[0], false);

        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (Map.Entry<Long, Boolean> e : cols.entrySet()) {
            int x = (int) (e.getKey() >> 32), z = (int) (long) e.getKey();
            boolean paved = e.getValue();
            boolean edge = !paved || !cols.containsKey(key(x + 1, z)) || !cols.containsKey(key(x - 1, z))
                    || !cols.containsKey(key(x, z + 1)) || !cols.containsKey(key(x, z - 1));
            int depth = paved ? (edge ? 2 : 3) + rng.nextInt(2) : 1 + rng.nextInt(2);
            for (int layer = 0; layer < depth; layer++) {
                Block b = layer == 0 ? (paved ? PAVING[rng.nextInt(PAVING.length)] : VERGE[rng.nextInt(VERGE.length)])
                        : layer == 1 && rng.nextInt(3) == 0 ? Blocks.DIRT : ROCK[rng.nextInt(ROCK.length)];
                m.set(c.getX() + x, c.getY() - layer, c.getZ() + z);
                set(level, m, b);
            }
            if (rng.nextInt(9) == 0) {
                m.set(c.getX() + x, c.getY() - depth, c.getZ() + z);
                set(level, m, rng.nextInt(3) == 0 ? Blocks.COBWEB : Blocks.HANGING_ROOTS);
            }
            if (!paved && rng.nextInt(3) == 0) {
                m.set(c.getX() + x, c.getY() + 1, c.getZ() + z);
                BlockState below = level.getBlockState(m.below());
                if (below.is(Blocks.GRASS_BLOCK) || below.is(Blocks.MOSS_BLOCK) || below.is(Blocks.PODZOL)) {
                    set(level, m, rng.nextInt(3) == 0 ? Blocks.FERN : Blocks.GRASS);
                }
            }
        }
        for (int[] p : posts) post(level, c.offset(p[0], 1, p[1]), p[2] == 1);
        // A lamp where roads meet, so a junction can be seen from the home block at night.
        if (arms >= 3) post(level, c.offset(2, 1, 2), true);
    }

    private static void post(ServerLevel level, BlockPos at, boolean lamp) {
        if (level.getBlockState(at.below()).isAir()) return;
        set(level, at, Blocks.MOSSY_COBBLESTONE_WALL);
        if (!lamp) return;
        set(level, at.above(), Blocks.COBBLESTONE_WALL);
        set(level, at.above(2), Blocks.LANTERN);
    }

    /** A straight stairway: a few flat blocks at the low end, one step up per block, a few flat blocks at the high end. */
    private static void stairs(ServerLevel level, Tile t, BlockPos c, Random rng) {
        int up = t.up, arm = arm(), rise = levelHeight();
        int px = up % 2 == 0 ? 1 : 0, pz = 1 - px;
        int first = -arm + (2 * arm + 1 - rise) / 2; // the first step
        BlockState step = Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, DIR[up]);
        BlockState mossy = Blocks.MOSSY_STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, DIR[up]);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int u = -arm; u <= arm; u++) {
            boolean stepHere = u >= first && u < first + rise;
            int h = u < first ? 0 : stepHere ? u - first + 1 : rise;
            boolean landing = u <= -arm + 1 || u >= arm - 1;
            for (int w = landing ? -2 : -1; w <= (landing ? 2 : 1); w++) {
                int x = c.getX() + DX[up] * u + px * w, z = c.getZ() + DZ[up] * u + pz * w;
                m.set(x, c.getY() + h, z);
                if (stepHere && Math.abs(w) <= 1) set(level, m, rng.nextInt(4) == 0 ? mossy : step);
                else set(level, m, PAVING[rng.nextInt(PAVING.length)]);
                int depth = 2 + rng.nextInt(2) - (Math.abs(w) == 2 ? 1 : 0);
                for (int layer = 1; layer <= depth; layer++) {
                    m.set(x, c.getY() + h - layer, z);
                    set(level, m, layer == 1 && stepHere ? Blocks.STONE_BRICKS : ROCK[rng.nextInt(ROCK.length)]);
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

    /** The gate: two dark pillars with lanterns, iron bars between them, a beam across, and its name hanging over it. */
    private static void gateway(ServerLevel level, Tile t, BlockPos c) {
        int g = t.gate, len = arm();
        int px = g % 2 == 0 ? 1 : 0, pz = 1 - px;
        BlockPos foot = c.offset(DX[g] * len, 1, DZ[g] * len);
        BlockState bars = Blocks.IRON_BARS.defaultBlockState();
        bars = px == 1 ? bars.setValue(IronBarsBlock.EAST, true).setValue(IronBarsBlock.WEST, true)
                : bars.setValue(IronBarsBlock.NORTH, true).setValue(IronBarsBlock.SOUTH, true);
        for (int w = -2; w <= 2; w++) {
            BlockPos col = foot.offset(px * w, 0, pz * w);
            for (int h = 0; h < 4; h++) {
                if (Math.abs(w) == 2) level.setBlock(col.above(h), (h == 3 ? Blocks.CHISELED_DEEPSLATE : Blocks.DEEPSLATE_BRICKS).defaultBlockState(), 2);
                else if (h < 3) level.setBlock(col.above(h), bars, 2);
                else level.setBlock(col.above(h), Blocks.DEEPSLATE_TILES.defaultBlockState(), 2);
            }
            if (Math.abs(w) == 2) level.setBlock(col.above(4), Blocks.SOUL_LANTERN.defaultBlockState(), 2);
        }
        label(level, foot.above(5), t.zone.isEmpty() ? "?" : Character.toUpperCase(t.zone.charAt(0)) + t.zone.substring(1), ChatFormatting.DARK_PURPLE, true);
        label(level, foot.above(5), "Locked - it needs a key", ChatFormatting.GRAY, false);
    }

    private static void label(ServerLevel level, BlockPos at, String text, ChatFormatting colour, boolean upper) {
        ArmorStand label = EntityType.ARMOR_STAND.create(level);
        if (label == null) return;
        label.moveTo(at.getX() + 0.5, at.getY() + (upper ? 0.55 : 0.25), at.getZ() + 0.5);
        label.setInvisible(true);
        label.setNoGravity(true);
        label.setInvulnerable(true);
        label.setCustomName(upper ? Component.literal(text).withStyle(colour, ChatFormatting.BOLD) : Component.literal(text).withStyle(colour));
        label.setCustomNameVisible(true);
        net.minecraft.nbt.CompoundTag tag = label.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        tag.putBoolean("Marker", true);
        label.load(tag);
        label.addTag(GATE_TAG);
        level.addFreshEntity(label);
    }

    // ---------------------------------------------------------------- telling the players

    private static void announce(ServerLevel level, GameState gs, Tile t, boolean withRoom) {
        BlockPos c = centre(gs, t.cx, t.cz, t.level), o = gs.origin;
        int dx = c.getX() - o.getX(), dz = c.getZ() - o.getZ();
        int octant = Math.floorMod((int) Math.round(Math.atan2(dz, dx) / (Math.PI / 4)), 8);
        int dist = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
        String what = switch (t.kind) {
            case "hall" -> "A stretch of old road";
            case "elbow" -> "A bend of old road";
            case "tee" -> "A fork in the road";
            case "cross" -> "A crossroads";
            case "stairs" -> "A stairway";
            default -> "A piece of road";
        };
        String where = dist + " blocks to the " + Islands.COMPASS[octant] + (t.level > 0 ? ", up above" : t.level < 0 ? ", down below" : "");
        String more = t.kind.equals("stairs") ? " It climbs to the " + SIDE[t.up] + "." : "";
        if (t.gate >= 0) more += " One way ends at a locked gate: " + t.zone + ".";
        if (!withRoom) more += " Build a bridge out to it.";
        Game.broadcast(level, what + " has drifted in, " + where + "." + more, ChatFormatting.AQUA);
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
                        case "room" -> 'R';
                        case "hall" -> (t.open & 5) != 0 ? '|' : '-';
                        case "elbow" -> 'L';
                        case "tee" -> 'T';
                        case "cross" -> '+';
                        case "stairs" -> t.level == lv ? 'u' : 'S';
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
            if (t.gate >= 0) rooms.append(" gate[").append(t.zone).append("]@").append(t.cx).append(',').append(t.cz).append(' ').append(SIDE[t.gate]);
        }
        out.add("H home, R room, | - straight, L bend, T fork, + crossroads, u/S stairway (low/high), G kept for a gate;" + rooms);
        out.add("road ends pointing at free cells: " + ends(gs, true, false).size() + " (home sides free: " + ends(gs, false, true).size() + ")");
        return out;
    }

    // ---------------------------------------------------------------- what the rest of the game asks

    /** Over (or under) the road itself, verge and all - not the empty rest of its cell, where players build. */
    private static boolean onRoad(GameState gs, Tile t, int x, int z) {
        BlockPos c = centre(gs, t.cx, t.cz, t.level);
        int dx = x - c.getX(), dz = z - c.getZ();
        if (Math.abs(dx) <= 3 && Math.abs(dz) <= 3) return true;
        for (int s = 0; s < 4; s++) {
            if ((t.open & (1 << s)) == 0) continue;
            int px = s % 2 == 0 ? 1 : 0, pz = 1 - px;
            int along = dx * DX[s] + dz * DZ[s], across = dx * px + dz * pz;
            if (along > 0 && along <= armLength(t, s) + 1 && Math.abs(across) <= 3) return true;
        }
        return false;
    }

    /** Part of a road as it drifted in: monsters do not claw it away. Gates count too. */
    static boolean ground(GameState gs, BlockPos pos) {
        if (!gs.grid) return false;
        if (gate(gs, pos) != null) return true;
        int lh = levelHeight();
        for (Tile t : gs.tiles) {
            if (!road(t)) continue;
            int top = gs.origin.getY() + t.level * lh;
            if (pos.getY() < top - 6 || pos.getY() > top + (t.up >= 0 ? lh : 0)) continue;
            if (onRoad(gs, t, pos.getX(), pos.getZ())) return true;
        }
        return false;
    }

    /** The tile whose gate this block belongs to, or null. */
    static Tile gate(GameState gs, BlockPos pos) {
        if (!gs.grid) return null;
        for (Tile t : gs.tiles) {
            if (t.gate < 0) continue;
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
        for (ServerPlayer p : targets) {
            double px = p.getX() - (x + 0.5), pz = p.getZ() - (z + 0.5);
            if (px * px + pz * pz <= 144) return false;
        }
        for (Tile t : gs.tiles) if (road(t) && onRoad(gs, t, x, z)) return true;
        return false;
    }
}
