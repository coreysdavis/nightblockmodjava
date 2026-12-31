package dev.nightblock;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.nightblock.NbConfig.DestinationDef;
import dev.nightblock.NbConfig.IslandDef;
import dev.nightblock.NbConfig.ZoneDef;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Destinations (0.69.0, item 1+7): places in a zone laid out like a game level, drawn top-down in Tiled.
 *
 * A map is a grid of blocks seen from above, one map tile a block, in layers (see the README, "Drawing a destination"):
 * <ul>
 * <li>ground - what the floor is: ground, path, water, void (a hole), floor (boards), rubble. No tile: void.</li>
 * <li>walls - what stands on it: wall, hedge, fence, rock, lowwall; heights from "height" (1-8) or each kind's own.</li>
 * <li>elevation - the floor raised 1-8 blocks (terraces, platforms, a stage).</li>
 * <li>markers (objects) - entrance, shop, vending, weapon_wall, chest, lamp, prop, tree, spawn, ambush. A "facing"
 * property (n, e, s, w) turns one; otherwise it faces the middle of the map.</li>
 * </ul>
 * The map is drawn for cells of 28 blocks with gaps of 8, so one cell is 20 x 20 map tiles, two cells across are 48,
 * and so on; the zone supplies the blocks (its verge, paving and rock, its lamp and its props) so one drawing serves any
 * zone. Grid places it: any rotation, one entrance against the road it arrives on, every other entrance a way on.
 */
public final class Destinations {
    private Destinations() {}

    // Tile ids in the tileset (local, 0-based), in the order of tools/make_destination_maps.py's palette.
    static final int GROUND = 0, PATH = 1, WATER = 2, VOID = 3, FLOOR = 4, RUBBLE = 5,
            WALL = 6, HEDGE = 7, FENCE = 8, ROCK = 9, LOWWALL = 10, H1 = 11; // H1..H1+7: 1 to 8
    static final int MAP_CELL = 28, MAP_GAP = 8;

    /** A marker from the map's object layer, in map blocks. */
    record Marker(String type, int x, int z, Map<String, String> props) {
        String prop(String k) {
            return props.getOrDefault(k, "");
        }
    }

    /** An entrance: its side of the map (0 N, 1 E, 2 S, 3 W) and the map cell it is in. */
    record Entrance(int side, int ci, int cj, int x, int z) {}

    static final class TMap {
        String name;
        int w, h, cw, ch;
        int[] ground, walls, height, elevation;
        final List<Marker> markers = new ArrayList<>();
        final List<Entrance> entrances = new ArrayList<>();
        long stamp;

        int at(int[] layer, int x, int z) {
            return layer == null || x < 0 || z < 0 || x >= w || z >= h ? -1 : layer[z * w + x];
        }
    }

    private static final Map<String, TMap> CACHE = new HashMap<>();

    static Path folder() {
        return NbConfig.dir().resolve("destinations");
    }

    /** The map of that name: the player's own in config/nightblock/destinations, else the one that ships. */
    static TMap map(String name) {
        if (name == null || name.isBlank()) return null;
        Path p = folder().resolve(name + ".tmj");
        try {
            long stamp = Files.exists(p) ? Files.getLastModifiedTime(p).toMillis() : -1;
            TMap cached = CACHE.get(name);
            if (cached != null && cached.stamp == stamp) return cached;
            String json;
            if (stamp >= 0) json = Files.readString(p, StandardCharsets.UTF_8);
            else {
                try (InputStream in = Destinations.class.getResourceAsStream("/assets/nightblock/destinations/" + name + ".tmj")) {
                    if (in == null) return null;
                    json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
            TMap m = parse(name, json);
            m.stamp = stamp;
            CACHE.put(name, m);
            return m;
        } catch (Exception e) {
            Nightblock.LOG.warn("Nightblock: could not read destination map {}: {}", name, e.toString());
            return null;
        }
    }

    /** The maps that ship, put where players can open them in Tiled (once; theirs are never overwritten). */
    static void unpack(List<String> names) {
        try {
            Files.createDirectories(folder());
            List<String> files = new ArrayList<>();
            for (String n : names) {
                files.add(n + ".tmj");
                // 0.77.0: a build finished in the destination workshop can ship too (<map>.nbt) - unless the player
                // reverted it (<map>.reverted.nbt and no <map>.nbt): then the drawing stays.
                if (!(Files.exists(folder().resolve(n + ".reverted.nbt")) && !Files.exists(folder().resolve(n + ".nbt")))) files.add(n + ".nbt");
                files.add(n + "~burnt.nbt"); // 0.81.0: its burnt-out alternate, when it has one
                files.add(n + "~ruined.nbt"); // 0.90.0: and its fallen-to-ruin one (stone places)
            }
            files.add("nightblock_tiles.tsx");
            files.add("nightblock_tiles.png");
            files.add("README.txt");
            // What was copied last time is remembered (.shipped): a file still the same as then is refreshed with this
            // version's; one the player has changed is left alone. (0.69.0 and 0.70.0 kept no record: their copies are
            // taken as unchanged when they match the 0.69.0 map.)
            Path record = folder().resolve(".shipped");
            java.util.Properties shipped = new java.util.Properties();
            if (Files.exists(record)) try (java.io.Reader rd = Files.newBufferedReader(record)) { shipped.load(rd); }
            for (String f : files) {
                Path to = folder().resolve(f);
                byte[] now;
                try (InputStream in = Destinations.class.getResourceAsStream("/assets/nightblock/destinations/" + f)) {
                    if (in == null) continue;
                    now = in.readAllBytes();
                }
                if (Files.exists(to)) {
                    String have = sha(Files.readAllBytes(to)), was = shipped.getProperty(f, OLD.getOrDefault(f, ""));
                    if (have.equals(sha(now)) || !have.equals(was)) {
                        if (have.equals(sha(now))) shipped.setProperty(f, have);
                        continue;
                    }
                }
                Files.write(to, now);
                shipped.setProperty(f, sha(now));
            }
            try (java.io.Writer wr = Files.newBufferedWriter(record)) { shipped.store(wr, "Nightblock: the starter maps as last copied here"); }
        } catch (Exception e) {
            Nightblock.LOG.warn("Nightblock: could not unpack destination maps: {}", e.toString());
        }
    }

    /** The 0.69.0 starter files, by SHA-1, for copies made before .shipped was kept. */
    private static final Map<String, String> OLD = Map.of("waystation.tmj", "3c992cadb6c9faa5c6b6e2c499df3b87ffb576e7", "README.txt", "e1813e5b1f07ed47ebdfae3947bc88061e00eb41");

    private static String sha(byte[] b) {
        try {
            return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-1").digest(b));
        } catch (Exception e) {
            return "";
        }
    }

    static TMap parse(String name, String json) {
        JsonObject o = JsonParser.parseString(json).getAsJsonObject();
        TMap m = new TMap();
        m.name = name;
        m.w = o.get("width").getAsInt();
        m.h = o.get("height").getAsInt();
        int tw = o.has("tilewidth") ? o.get("tilewidth").getAsInt() : 16;
        int first = 1;
        if (o.has("tilesets") && o.getAsJsonArray("tilesets").size() > 0) first = o.getAsJsonArray("tilesets").get(0).getAsJsonObject().get("firstgid").getAsInt();
        int cell = MAP_CELL, gap = MAP_GAP;
        for (Map.Entry<String, String> e : props(o).entrySet()) {
            if (e.getKey().equals("cell")) cell = Integer.parseInt(e.getValue().trim());
            if (e.getKey().equals("gap")) gap = Integer.parseInt(e.getValue().trim());
        }
        m.cw = Math.max(1, Math.round((m.w + gap) / (float) cell));
        m.ch = Math.max(1, Math.round((m.h + gap) / (float) cell));
        for (JsonElement le : o.getAsJsonArray("layers")) layer(m, le.getAsJsonObject(), first, tw);
        if (m.ground == null) throw new IllegalArgumentException("no \"ground\" layer");
        // Entrances: which edge each is nearest, and which map cell it is in.
        for (Marker k : m.markers) {
            if (!k.type().equals("entrance")) continue;
            int[] d = {k.z(), m.w - 1 - k.x(), m.h - 1 - k.z(), k.x()};
            int side = 0;
            for (int s = 1; s < 4; s++) if (d[s] < d[side]) side = s;
            int ci = Math.min(m.cw - 1, Math.max(0, k.x() * m.cw / m.w)), cj = Math.min(m.ch - 1, Math.max(0, k.z() * m.ch / m.h));
            m.entrances.add(new Entrance(side, ci, cj, k.x(), k.z()));
        }
        if (m.entrances.isEmpty()) throw new IllegalArgumentException("no entrance marker");
        return m;
    }

    private static void layer(TMap m, JsonObject l, int first, int tw) {
        String type = l.has("type") ? l.get("type").getAsString() : "";
        String name = l.has("name") ? l.get("name").getAsString().toLowerCase(java.util.Locale.ROOT) : "";
        if (type.equals("group") && l.has("layers")) {
            for (JsonElement e : l.getAsJsonArray("layers")) layer(m, e.getAsJsonObject(), first, tw);
            return;
        }
        if (type.equals("tilelayer")) {
            JsonArray data = l.getAsJsonArray("data");
            int lw = l.has("width") ? l.get("width").getAsInt() : m.w;
            int[] out = new int[m.w * m.h];
            java.util.Arrays.fill(out, -1);
            for (int i = 0; i < data.size(); i++) {
                long gid = data.get(i).getAsLong() & 0x1FFFFFFFL;
                int x = i % lw, z = i / lw;
                if (gid == 0 || x >= m.w || z >= m.h) continue;
                out[z * m.w + x] = (int) (gid - first);
            }
            switch (name) {
                case "ground" -> m.ground = out;
                case "walls" -> m.walls = out;
                case "height", "wallheight" -> m.height = out;
                case "elevation" -> m.elevation = out;
                default -> {}
            }
        } else if (type.equals("objectgroup")) {
            for (JsonElement e : l.getAsJsonArray("objects")) {
                JsonObject ob = e.getAsJsonObject();
                String t = ob.has("type") && !ob.get("type").getAsString().isEmpty() ? ob.get("type").getAsString()
                        : ob.has("class") ? ob.get("class").getAsString() : ob.has("name") ? ob.get("name").getAsString() : "";
                double px = ob.get("x").getAsDouble(), py = ob.get("y").getAsDouble();
                double ow = ob.has("width") ? ob.get("width").getAsDouble() : 0, oh = ob.has("height") ? ob.get("height").getAsDouble() : 0;
                int x = (int) Math.floor((px + ow / 2) / tw), z = (int) Math.floor((py + oh / 2) / tw);
                m.markers.add(new Marker(t.trim().toLowerCase(java.util.Locale.ROOT), x, z, props(ob)));
            }
        }
    }

    private static Map<String, String> props(JsonObject o) {
        Map<String, String> out = new HashMap<>();
        if (!o.has("properties")) return out;
        for (JsonElement e : o.getAsJsonArray("properties")) {
            JsonObject p = e.getAsJsonObject();
            out.put(p.get("name").getAsString().toLowerCase(java.util.Locale.ROOT), p.get("value").getAsString());
        }
        return out;
    }

    // ---------------------------------------------------------------- rotation

    /** Map block (x, z) turned r quarter turns clockwise, in a w x h map. */
    static int[] turn(int x, int z, int r, int w, int h) {
        return switch (r & 3) {
            case 1 -> new int[]{h - 1 - z, x};
            case 2 -> new int[]{w - 1 - x, h - 1 - z};
            case 3 -> new int[]{z, w - 1 - x};
            default -> new int[]{x, z};
        };
    }

    /** As turn, for blocks outside the map too (a causeway). */
    static int[] turnAny(int x, int z, int r, int w, int h) {
        return turn(x, z, r, w, h);
    }

    private static final Direction[] SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    private static Direction facing(Marker k, TMap m, int r) {
        String f = k.prop("facing").toLowerCase(java.util.Locale.ROOT);
        int s = f.startsWith("n") ? 0 : f.startsWith("e") ? 1 : f.startsWith("s") ? 2 : f.startsWith("w") ? 3 : -1;
        if (s < 0) {
            // Towards the middle of the map.
            double dx = m.w / 2.0 - (k.x() + 0.5), dz = m.h / 2.0 - (k.z() + 0.5);
            s = Math.abs(dx) >= Math.abs(dz) ? (dx >= 0 ? 1 : 3) : (dz >= 0 ? 2 : 0);
        }
        return SIDES[(s + r) & 3];
    }

    // ---------------------------------------------------------------- building

    /** Blocks the map's materials stand for here: the destination's palette, else the zone's own look. */
    private static final class Palette {
        final Map<String, List<BlockState>> by = new HashMap<>();

        Palette(ServerLevel level, ZoneDef z, DestinationDef d) {
            put(level, "ground", z == null ? null : z.verge, "minecraft:grass_block");
            put(level, "path", z == null ? null : z.paving, "minecraft:stone_bricks");
            put(level, "rock", z == null ? null : z.rock, "minecraft:stone");
            put(level, "wall", z == null ? null : z.paving, "minecraft:stone_bricks");
            put(level, "fence", z == null ? null : List.of(z.post), "minecraft:mossy_cobblestone_wall");
            put(level, "lowwall", z == null ? null : List.of(z.post), "minecraft:mossy_cobblestone_wall");
            put(level, "hedge", null, "minecraft:dark_oak_leaves[persistent=true]");
            put(level, "floor", null, "minecraft:spruce_planks");
            put(level, "rubble", null, "minecraft:gravel");
            put(level, "water", null, "minecraft:water");
            put(level, "lamp", z == null ? null : List.of(z.lamp), "minecraft:lantern");
            if (d.palette != null) for (Map.Entry<String, String> e : d.palette.entrySet()) {
                BlockState st = state(level, e.getValue());
                if (st != null) by.put(e.getKey().toLowerCase(java.util.Locale.ROOT), List.of(st));
            }
        }

        private void put(ServerLevel level, String k, List<String> ids, String fallback) {
            List<BlockState> out = new ArrayList<>();
            if (ids != null) for (String id : ids) {
                BlockState st = state(level, id);
                if (st != null && !st.isAir()) out.add(st);
            }
            if (out.isEmpty()) out.add(state(level, fallback));
            by.put(k, out);
        }

        /** The rail of a causeway: the fence or low wall if it is a full block and a half high to walkers, else a wall. */
        BlockState rail() {
            for (String k : new String[]{"fence", "lowwall"})
                for (BlockState s : by.getOrDefault(k, List.of()))
                    if (s.getBlock() instanceof net.minecraft.world.level.block.FenceBlock || s.getBlock() instanceof net.minecraft.world.level.block.WallBlock) return s;
            return Blocks.MOSSY_COBBLESTONE_WALL.defaultBlockState();
        }

        BlockState pick(String k, Random rng) {
            List<BlockState> l = by.get(k);
            return l == null || l.isEmpty() ? Blocks.STONE.defaultBlockState() : l.get(rng.nextInt(l.size()));
        }
    }

    static BlockState state(ServerLevel level, String id) {
        if (id == null || id.isBlank()) return null;
        try {
            return BlockStateParser.parseForBlock(level.holderLookup(Registries.BLOCK), id.trim(), false).blockState();
        } catch (Exception e) {
            Block b = ForgeRegistries.BLOCKS.getValue(ResourceLocation.tryParse(id.trim()));
            return b == null || b == Blocks.AIR ? null : b.defaultBlockState();
        }
    }

    /** True when the space for the map, turned r, with its north-west corner at c, is empty. */
    static boolean clear(ServerLevel level, BlockPos c, int w, int h) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = 0; x < w; x += 3)
            for (int z = 0; z < h; z += 3)
                for (int dy = -6; dy <= 8; dy += 2) {
                    m.set(c.getX() + x, c.getY() + dy, c.getZ() + z);
                    if (!level.getBlockState(m).isAir()) return false;
                }
        return true;
    }

    /** What was built, for the announcement. */
    record Built(String shop, int chests) {}

    /**
     * Builds the destination: corner is the north-west block of the turned map, at the height of the ground (the
     * cell's middle). The ground is a plate of the zone's rock, thick in the middle and thin at the rim.
     */
    static Built build(ServerLevel level, GameState gs, String zone, DestinationDef d, TMap m, BlockPos corner, int r, Random rng) {
        return build(level, gs, zone, d, m, corner, r, rng, true);
    }

    /**
     * useSaved: when the map has a build saved in the destination workshop (&lt;map&gt;.nbt, 0.73.0), that stands in for
     * the ground, walls, lamps, props and trees the drawing would make; the drawing's other markers still count.
     */
    static Built build(ServerLevel level, GameState gs, String zone, DestinationDef d, TMap m, BlockPos corner, int r, Random rng, boolean useSaved) {
        ZoneDef z = NbConfig.zone(zone);
        Palette pal = new Palette(level, z, d);
        int w = m.w, h = m.h;
        // 0.81.0: the saved build - the standing one, or now and then one of its alternates (a burnt-out shell).
        String alt = "";
        net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate saved = null;
        if (useSaved) {
            alt = forceSaved != null ? forceSaved : rollAlternate(m, d, rng);
            saved = saved(level, m, alt);
            if (saved == null && !alt.isEmpty()) saved = saved(level, m, alt = "");
        }
        if (saved == null) alt = "";
        if (!alt.isEmpty()) Nightblock.LOG.info("Destination {} arrives as its alternate \"{}\"", d.name, alt);
        if (saved != null) placeSaved(level, saved, m, corner, r);
        // How far each block is from the edge of the ground, for the shape of the rock underneath.
        int[] edge = new int[w * h];
        for (int i = 0; i < w * h; i++) edge[i] = solid(m, i % w, i / w) ? 99 : 0;
        for (int pass = 0; pass < 2; pass++)
            for (int i = pass == 0 ? 0 : w * h - 1; pass == 0 ? i < w * h : i >= 0; i += pass == 0 ? 1 : -1) {
                if (edge[i] == 0) continue;
                int x = i % w, zz = i / w, best = edge[i];
                int[][] nb = pass == 0 ? new int[][]{{-1, 0}, {0, -1}} : new int[][]{{1, 0}, {0, 1}};
                for (int[] o : nb) {
                    int nx = x + o[0], nz = zz + o[1];
                    int v = nx < 0 || nz < 0 || nx >= w || nz >= h ? 0 : edge[nz * w + nx];
                    best = Math.min(best, v + 1);
                }
                edge[i] = best;
            }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = 0; x < w && saved == null; x++) {
            for (int zz = 0; zz < h; zz++) {
                if (!solid(m, x, zz)) continue;
                int[] t = turn(x, zz, r, w, h);
                int g = m.at(m.ground, x, zz), e = lift(m.at(m.elevation, x, zz)), top = corner.getY() + e;
                int depth = 2 + Math.min(7, edge[zz * w + x] / 2) + rng.nextInt(2);
                for (int y = top - 1; y >= corner.getY() - depth; y--) level.setBlock(p.set(corner.getX() + t[0], y, corner.getZ() + t[1]), pal.pick("rock", rng), 2);
                BlockState surf = switch (g) {
                    case PATH -> pal.pick("path", rng);
                    case FLOOR -> pal.pick("floor", rng);
                    case RUBBLE -> rng.nextInt(3) == 0 ? pal.pick("rock", rng) : pal.pick("rubble", rng);
                    case WATER -> pal.pick("rock", rng);
                    default -> pal.pick("ground", rng);
                };
                level.setBlock(p.set(corner.getX() + t[0], top, corner.getZ() + t[1]), surf, 2);
                if (g == WATER) level.setBlock(p.set(corner.getX() + t[0], top, corner.getZ() + t[1]), pal.pick("water", rng), 3);
                // What stands on it.
                int wl = m.at(m.walls, x, zz);
                String kind = switch (wl) {
                    case WALL -> "wall";
                    case HEDGE -> "hedge";
                    case FENCE -> "fence";
                    case ROCK -> "rock";
                    case LOWWALL -> "lowwall";
                    default -> null;
                };
                if (kind == null) continue;
                int hh = lift(m.at(m.height, x, zz));
                if (hh == 0) hh = switch (wl) {
                    case WALL -> 4;
                    case HEDGE, ROCK -> 3;
                    default -> 1;
                };
                for (int y = 1; y <= hh; y++) level.setBlock(p.set(corner.getX() + t[0], top + y, corner.getZ() + t[1]), pal.pick(kind, rng), 3);
            }
        }
        // A way in at every entrance, whatever was drawn: on the middle line of the entrance's cell, from a few blocks
        // inside the map out across the gap to where a road's arm ends (Grid.arm: half a gap short of the cell's edge).
        int cell = Grid.cell(), half = Grid.gap() / 2;
        int ix = (m.cw * cell - w) / 2, iz = (m.ch * cell - h) / 2;
        List<GameState.SiteEnd> ends = new ArrayList<>();
        for (Entrance en : m.entrances) {
            boolean ns = en.side() == 0 || en.side() == 2;
            int line = ns ? en.ci() * cell + cell / 2 - ix : en.cj() * cell + cell / 2 - iz;
            int out = ns ? iz : ix; // to the edge of its own cell; the rest is laid when something meets it (ends)
            int dx = en.side() == 1 ? 1 : en.side() == 3 ? -1 : 0, dz = en.side() == 2 ? 1 : en.side() == 0 ? -1 : 0;
            int ex = en.side() == 1 ? w - 1 : en.side() == 3 ? 0 : line, ez = en.side() == 2 ? h - 1 : en.side() == 0 ? 0 : line;
            for (int f = -4; f <= out; f++)
                for (int a = -2; a <= 2; a++) {
                    int x = ex + dx * f + (ns ? a : 0), zz = ez + dz * f + (ns ? 0 : a);
                    boolean inMap = x >= 0 && zz >= 0 && x < w && zz < h;
                    if (inMap && (saved != null || (solid(m, x, zz) && m.at(m.walls, x, zz) < 0))) continue; // drawn (or built) ground stays as it is
                    int[] t = turnAny(x, zz, r, w, h);
                    if (f > 0) continue; // the causeway outside the map: below
                    boolean rim = Math.abs(a) == 2;
                    for (int y = -3; y <= 0; y++) {
                        p.set(corner.getX() + t[0], corner.getY() + y, corner.getZ() + t[1]);
                        BlockState st = y == 0 ? (rim ? pal.pick("ground", rng) : pal.pick("path", rng)) : pal.pick("rock", rng);
                        if (inMap) level.setBlock(p, st, 2);
                        else if (level.getBlockState(p).isAir()) level.setBlock(p, st, 2);
                    }
                    if (inMap) for (int y = 1; y <= 8; y++) level.setBlock(p.set(corner.getX() + t[0], corner.getY() + y, corner.getZ() + t[1]), Blocks.AIR.defaultBlockState(), 2);
                }
            int[] t = turnAny(ex + dx * out, ez + dz * out, r, w, h);
            BlockPos end = new BlockPos(corner.getX() + t[0], corner.getY(), corner.getZ() + t[1]);
            int side = (en.side() + r) & 3;
            causeway(level, pal, end, side, 1 - out, 0, rng);
            boolean met = Grid.met(gs, d.name, end, side);
            if (met) causeway(level, pal, end, side, 1, half, rng);
            else cap(level, pal, end, side, true);
            ends.add(new GameState.SiteEnd(end, side, met));
        }
        // Markers. Where monsters come in is remembered for the night (GameState.sites, Game.findSpawn).
        GameState.Site site = new GameState.Site();
        int[] a0 = turn(0, 0, r, w, h), a1 = turn(w - 1, h - 1, r, w, h);
        site.min = new BlockPos(corner.getX() + Math.min(a0[0], a1[0]), corner.getY(), corner.getZ() + Math.min(a0[1], a1[1]));
        site.max = new BlockPos(corner.getX() + Math.max(a0[0], a1[0]), corner.getY() + 8, corner.getZ() + Math.max(a0[1], a1[1]));
        site.ends.addAll(ends);
        gs.sites.put(d.name, site);
        List<Marker> shops = new ArrayList<>(), vend = new ArrayList<>(), walls = new ArrayList<>();
        int chests = 0;
        for (Marker k : m.markers) {
            int[] t = turn(k.x(), k.z(), r, w, h);
            int e = lift(m.at(m.elevation, k.x(), k.z()));
            BlockPos at = new BlockPos(corner.getX() + t[0], corner.getY() + e + 1, corner.getZ() + t[1]);
            Direction f = facing(k, m, r);
            switch (k.type()) {
                case "shop", "stall" -> shops.add(k);
                case "vending" -> vend.add(k);
                case "weapon_wall", "weaponwall", "guns" -> walls.add(k);
                case "chest" -> {
                    IslandDef stub = new IslandDef();
                    stub.chestLoot = d.chestLoot;
                    Islands.chest(level, at, stub);
                    chests++;
                }
                case "grinder" -> {
                    if (NbConfig.settings.grinder) Grinder.build(level, gs, at, f, d.name);
                }
                case "press" -> {                                                        // 0.183.0, with a "metal"
                    if (NbConfig.settings.press) {
                        Press.Metal metal = Press.Metal.of(k.prop("metal"));
                        PressPlaces.build(level, at, f, k.prop("setting"));                 // 0.186.0: what stands round it
                        Press.build(level, gs, at, f, d.name, metal);
                        PressPlaces.guard(level, at, f, k.prop("setting"), d.name);
                        Press.news(level, at, metal, "at " + d.name);
                    }
                }
                case "spawn" -> site.spawns.add(at);
                case "ambush" -> site.ambushes.add(at);
                case "lamp", "prop", "tree" -> {
                    if (saved == null) dress(level, z, pal, k, at, f, rng);
                }
                default -> {}
            }
        }
        String shop = shop(level, gs, d, m, corner, r, shops, vend, walls, rng);
        if (!alt.isEmpty()) {
            String said = alt.equals("burnt") ? "It has burnt out since anyone last saw it."
                    : alt.equals("ruined") ? "It has fallen further into ruin since anyone last saw it." : "It is not as it was.";
            shop = shop.isEmpty() ? said : said + " " + shop;
        }
        return new Built(shop, chests);
    }

    // ---------------------------------------------------------------- causeways (0.83.0)

    /**
     * Rows from..to of a causeway, counted outwards from its end row (0): five blocks to walk on and a rail either side
     * that nothing jumps or gets shoved over, on ground of its own. Only ever into empty air.
     */
    private static void causeway(ServerLevel level, Palette pal, BlockPos end, int side, int from, int to, Random rng) {
        int dx = Grid.DX[side], dz = Grid.DZ[side], px = side % 2 == 0 ? 1 : 0, pz = 1 - px;
        List<BlockPos> rails = new ArrayList<>();
        for (int f = from; f <= to; f++)
            for (int a = -3; a <= 3; a++) {
                BlockPos at = end.offset(dx * f + px * a, 0, dz * f + pz * a);
                for (int y = Math.abs(a) == 3 ? -1 : -3; y <= 0; y++) {
                    if (!level.getBlockState(at.above(y)).isAir()) continue;
                    level.setBlock(at.above(y), pal.pick(y < 0 ? "rock" : Math.abs(a) >= 2 ? "ground" : "path", rng), 2);
                }
                if (Math.abs(a) == 3) rails.add(at.above());
            }
        rail(level, pal, rails);
    }

    /** The wall across a causeway that leads nowhere yet: put up, or taken down (only what is still that wall). */
    private static void cap(ServerLevel level, Palette pal, BlockPos end, int side, boolean up) {
        int px = side % 2 == 0 ? 1 : 0, pz = 1 - px;
        List<BlockPos> row = new ArrayList<>();
        for (int a = -2; a <= 2; a++) row.add(end.offset(px * a, 1, pz * a));
        if (up) {
            rail(level, pal, row);
            return;
        }
        for (BlockPos p : row) if (level.getBlockState(p).is(pal.rail().getBlock())) level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
    }

    private static void rail(ServerLevel level, Palette pal, List<BlockPos> row) {
        List<BlockPos> mine = new ArrayList<>();
        for (BlockPos p : row) if (level.getBlockState(p).isAir()) {
            level.setBlock(p, pal.rail(), 3);
            mine.add(p);
        }
        // Joined up once they all stand.
        for (BlockPos p : mine) level.setBlock(p, Block.updateFromNeighbourShapes(level.getBlockState(p), level, p), 3);
    }

    /**
     * Keeps the causeways' ends in step with the map: opened, and carried on across the gap, when a road or an island
     * meets them; walled off again when the Coil has eaten what they led to.
     */
    static void ends(ServerLevel level, GameState gs) {
        if (!gs.grid) return;
        List<BlockPos> changed = new ArrayList<>();
        for (Map.Entry<String, GameState.Site> e : gs.sites.entrySet()) {
            if (e.getValue().ends.isEmpty() || !Grid.hasSite(gs, e.getKey())) continue;
            for (GameState.SiteEnd n : e.getValue().ends) {
                boolean met = Grid.met(gs, e.getKey(), n.at, n.side);
                if (met == n.open || !level.isLoaded(n.at)) continue;
                cap(level, palette(level, e.getKey()), n.at, n.side, !met);
                n.open = met;
                changed.add(n.at);
                gs.setDirty();
            }
        }
        if (changed.isEmpty()) return;
        // The rows across the gap, once every wall that goes is gone: two destinations back to back can be a block out
        // of line, and then one's wall stood in the other's rail.
        for (Map.Entry<String, GameState.Site> e : gs.sites.entrySet())
            for (GameState.SiteEnd n : e.getValue().ends)
                if (n.open && level.isLoaded(n.at) && changed.stream().anyMatch(c -> c.closerThan(n.at, Grid.gap() + 4)))
                    causeway(level, palette(level, e.getKey()), n.at, n.side, 0, Grid.gap() / 2, new Random(n.at.asLong()));
    }

    /** /nb debug destends: every causeway end, whether it is open, and any hole in its floor or its rails. */
    static String checkEnds(ServerLevel level, GameState gs) {
        StringBuilder out = new StringBuilder("causeway ends:");
        for (Map.Entry<String, GameState.Site> e : gs.sites.entrySet())
            for (GameState.SiteEnd n : e.getValue().ends) {
                int dx = Grid.DX[n.side], dz = Grid.DZ[n.side], px = n.side % 2 == 0 ? 1 : 0, pz = 1 - px;
                int floor = 0, rails = 0, wall = 0;
                for (int f = 0; f <= (n.open ? Grid.gap() / 2 : 0); f++)
                    for (int a = -3; a <= 3; a++) {
                        BlockPos at = n.at.offset(dx * f + px * a, 0, dz * f + pz * a);
                        boolean stands = level.getBlockState(at.above()).getCollisionShape(level, at.above()).max(Direction.Axis.Y) >= 1;
                        if (level.getBlockState(at).isAir()) floor++;
                        if (Math.abs(a) == 3 && !stands) {
                            rails++;
                            Nightblock.LOG.info("destends: rail {} is {}", at.above().toShortString(), level.getBlockState(at.above()));
                        }
                        if (Math.abs(a) < 3 && f == 0 && stands) wall++;
                    }
                String line = e.getKey() + " side " + n.side + " at " + n.at.toShortString() + (n.open ? " OPEN" : " walled") + ", holes in floor " + floor
                        + ", in rails " + rails + ", wall " + wall + "/5";
                Nightblock.LOG.info("destends: {}", line);
                out.append("\n").append(line);
            }
        return out.toString();
    }

    /** The blocks of the destination of that name, in the zone that lists it. */
    private static Palette palette(ServerLevel level, String name) {
        for (ZoneDef z : NbConfig.zones) {
            if (z.destinations == null) continue;
            for (DestinationDef d : z.destinations) if (d != null && name.equals(d.name)) return new Palette(level, z, d);
        }
        return new Palette(level, null, new DestinationDef());
    }

    private static void dress(ServerLevel level, ZoneDef z, Palette pal, Marker k, BlockPos at, Direction f, Random rng) {
        switch (k.type()) {
                case "lamp" -> {
                    level.setBlock(at, pal.pick("fence", rng), 3);
                    level.setBlock(at.above(), pal.pick("lamp", rng), 3);
                }
                case "prop" -> prop(level, z, k, at, f, rng);
                case "tree" -> tree(level, k.prop("feature").isEmpty() ? "minecraft:oak" : k.prop("feature"), at);
                default -> {}
        }
    }

    /** How far a saved build reaches below and above the map's ground (0.73.0). */
    static final int SAVED_DOWN = 14, SAVED_UP = 24;
    private static final Map<String, Object[]> SAVED = new HashMap<>();

    static Path savedFile(TMap m) {
        return folder().resolve(m.name + ".nbt");
    }

    /**
     * 0.81.0: an alternate build of the same map, &lt;map&gt;~&lt;alt&gt;.nbt ("crooked_lantern~burnt.nbt": the tavern burnt out).
     * Each arrival is one of the alternates with the odds DestinationDef.altOdds, else the standing build.
     */
    static Path savedFile(TMap m, String alt) {
        return alt == null || alt.isEmpty() ? savedFile(m) : folder().resolve(m.name + "~" + alt + ".nbt");
    }

    /** Which build the next one is: null rolls; "" the standing build; else that alternate. The workshop sets it. */
    static String forceSaved = null;

    /** The map's alternates in the destinations folder, by name ("burnt"). */
    static List<String> alternates(TMap m) {
        List<String> out = new ArrayList<>();
        try (java.util.stream.Stream<Path> s = Files.list(folder())) {
            s.forEach(p -> {
                String f = p.getFileName().toString();
                if (!f.startsWith(m.name + "~") || !f.endsWith(".nbt")) return;
                String alt = f.substring(m.name.length() + 1, f.length() - 4);
                if (!alt.isEmpty() && alt.indexOf('.') < 0) out.add(alt); // not a kept copy (~burnt.before.nbt)
            });
        } catch (Exception ignored) {}
        Collections.sort(out);
        return out;
    }

    private static String rollAlternate(TMap m, DestinationDef d, Random rng) {
        List<String> alts = alternates(m);
        if (alts.isEmpty()) return "";
        // 0.85.0: through SplittableRandom, which mixes its seed: Grid seeds java.util.Random from the run and the tile
        // count, and the first draws of such near seeds are alike (7 arrivals of 8 in a row came burnt in a test).
        java.util.SplittableRandom mix = new java.util.SplittableRandom(rng.nextLong());
        if (mix.nextDouble() >= d.altOdds) return "";
        return alts.get(mix.nextInt(alts.size()));
    }

    /** The map's build saved in the destination workshop, or null (none, unreadable, or not the map's size any more). */
    static net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate saved(ServerLevel level, TMap m) {
        return saved(level, m, "");
    }

    static net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate saved(ServerLevel level, TMap m, String alt) {
        Path f = savedFile(m, alt);
        if (!Files.isRegularFile(f)) return null;
        try {
            long stamp = Files.getLastModifiedTime(f).toMillis();
            Object[] hit = SAVED.get(f.getFileName().toString());
            net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate t;
            if (hit != null && (Long) hit[0] == stamp) t = (net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate) hit[1];
            else {
                t = new net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate();
                t.load(level.holderLookup(Registries.BLOCK), net.minecraft.nbt.NbtIo.readCompressed(f.toFile()));
                SAVED.put(f.getFileName().toString(), new Object[]{stamp, t});
            }
            if (t.getSize().getX() != m.w || t.getSize().getZ() != m.h) {
                Nightblock.LOG.warn("Nightblock: {} is {} by {}, but its map is {} by {}: drawn from the map instead", f.getFileName(),
                        t.getSize().getX(), t.getSize().getZ(), m.w, m.h);
                return null;
            }
            return t;
        } catch (Exception e) {
            Nightblock.LOG.warn("Nightblock: cannot read {}: {}", f, e.toString());
            return null;
        }
    }

    /** Sets the saved build down turned r quarter turns clockwise, lined up with the map turned the same way. */
    static void placeSaved(ServerLevel level, net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate t, TMap m, BlockPos corner, int r) {
        net.minecraft.world.level.block.Rotation rot = net.minecraft.world.level.block.Rotation.values()[r & 3];
        int[] o = switch (r & 3) {
            case 1 -> new int[]{m.h - 1, 0};
            case 2 -> new int[]{m.w - 1, m.h - 1};
            case 3 -> new int[]{0, m.w - 1};
            default -> new int[]{0, 0};
        };
        BlockPos at = new BlockPos(corner.getX() + o[0], corner.getY() - SAVED_DOWN, corner.getZ() + o[1]);
        t.placeInWorld(level, at, at, new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings()
                .setIgnoreEntities(true).setRotation(rot), level.random, 2);
    }

    private static boolean solid(TMap m, int x, int z) {
        int g = m.at(m.ground, x, z);
        return g >= 0 && g != VOID;
    }

    private static int lift(int id) {
        return id >= H1 && id < H1 + 8 ? id - H1 + 1 : 0;
    }

    private static void prop(ServerLevel level, ZoneDef z, Marker k, BlockPos at, Direction f, Random rng) {
        String name = k.prop("name");
        if (name.isEmpty() && z != null && z.clutter != null && !z.clutter.isEmpty()) name = z.clutter.get(rng.nextInt(z.clutter.size()));
        if (name.isEmpty()) return;
        // A big prop (0.71.0: by its own name or its id) goes down whole or not at all - its master alone is half a thing.
        String bare = name.startsWith("nightblock:") ? name.substring(11) : name;
        if (Props.big(bare)) {
            Props.placeBig(level, at, bare, f);
            return;
        }
        BlockState st = Props.state(name, f);
        if (st == null) st = state(level, name);
        if (st != null) level.setBlock(at, st, 3);
    }

    private static void tree(ServerLevel level, String feature, BlockPos at) {
        ResourceLocation id = ResourceLocation.tryParse(feature);
        if (id == null) return;
        level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .getHolder(net.minecraft.resources.ResourceKey.create(Registries.CONFIGURED_FEATURE, id))
                .ifPresent(hh -> hh.value().place(level, level.getChunkSource().getGenerator(), level.getRandom(), at));
    }

    /** /nb debug destshop: 0 stall, 1 vending, 2 weapon walls, 3 none; -1 rolls as usual. Not saved. */
    static int forceShop = -1;

    /** The shop, rolled: a stall, one vending machine, up to two weapon walls, or nothing - where the map has room. */
    private static String shop(ServerLevel level, GameState gs, DestinationDef d, TMap m, BlockPos corner, int r,
                               List<Marker> shops, List<Marker> vend, List<Marker> walls, Random rng) {
        double[] odds = d.shopOdds == null || d.shopOdds.length < 4 ? new double[]{0.4, 0.25, 0.25, 0.1} : d.shopOdds;
        boolean[] can = {!shops.isEmpty() && d.stall != null, !vend.isEmpty() && d.vending != null && !d.vending.isEmpty(),
                !walls.isEmpty() && d.guns != null && !d.guns.isEmpty(), true};
        if (forceShop >= 0 && forceShop < 4) {
            odds = new double[4];
            odds[forceShop] = 1;
        }
        double total = 0;
        for (int i = 0; i < 4; i++) if (can[i]) total += Math.max(0, odds[i]);
        Nightblock.LOG.info("Destination {} shop: can stall {} vending {} walls {}", d.name, can[0], can[1], can[2]);
        double roll = rng.nextDouble() * total;
        int pick = 3;
        for (int i = 0; i < 4; i++) {
            if (!can[i]) continue;
            roll -= Math.max(0, odds[i]);
            if (roll < 0) {
                pick = i;
                break;
            }
        }
        switch (pick) {
            case 0 -> {
                Marker k = shops.get(rng.nextInt(shops.size()));
                BlockPos s = spot(m, k, corner, r);
                Direction f = facing(k, m, r);
                IslandDef sd = stallDef(d);
                if (NbConfig.settings.shopkeepers) {
                    boolean own = Shopfronts.fits(level, s, f, Keepers.look(sd.keeper, sd.name));   // 0.185.0: its own place, where there is room for it
                    Keepers.build(level, s, sd, f, own);
                    Nightblock.LOG.info("Nightblock: {}'s shop ({}) built at {}, {}, {}, facing {}: {}", d.name, Keepers.look(sd.keeper, sd.name), s.getX(), s.getY(), s.getZ(), f, own ? "its own place" : "a booth");
                    BlockPos[] b = own ? Keepers.box(s, f, sd) : Keepers.box(s, f);
                    Areas.addRun(level.getServer(), d.name + " shop", b[0], b[1]);
                } else level.setBlock(s, ModContent.MARKET_STALL.get().defaultBlockState(), 3);
                GameState.Island isl = new GameState.Island();
                isl.name = d.name;
                isl.center = s.below();
                isl.radius = 3;
                isl.reach = 3;
                isl.stall = s;
                gs.islands.add(isl);
                gs.setDirty();
                return "A merchant has set up shop there.";
            }
            case 1 -> {
                Marker k = vend.get(rng.nextInt(vend.size()));
                String id = d.vending.get(rng.nextInt(d.vending.size()));
                Block b = ForgeRegistries.BLOCKS.getValue(ResourceLocation.tryParse(id));
                if (b == null || b == Blocks.AIR) return "";
                Machines.put(level, spot(m, k, corner, r), b, facing(k, m, r));
                String mn = b.getName().getString();
                return "A " + mn + (mn.toLowerCase(java.util.Locale.ROOT).endsWith("machine") ? "" : " machine") + " stands there.";
            }
            case 2 -> {
                List<Marker> order = new ArrayList<>(walls);
                Collections.shuffle(order, rng);
                List<String> guns = new ArrayList<>(d.guns);
                Collections.shuffle(guns, rng);
                int n = 1 + (order.size() > 1 && guns.size() > 1 && rng.nextBoolean() ? 1 : 0);
                List<String> names = new ArrayList<>();
                for (int i = 0, g = 0; i < order.size() && names.size() < n && g < guns.size(); g++) {
                    var def = GunBoards.fit(level, gs, GunBoards.weapon(guns.get(g)), corner);
                    if (def == null || !Weapons.available(def)) continue;
                    Marker k = order.get(i++);
                    if (GunBoards.hang(level, gs, spot(m, k, corner, r), facing(k, m, r), def)) names.add(def.name);
                }
                return names.isEmpty() ? "" : "Guns on the wall: " + String.join(", ", names) + ".";
            }
            default -> {
                return "";
            }
        }
    }

    private static BlockPos spot(TMap m, Marker k, BlockPos corner, int r) {
        int[] t = turn(k.x(), k.z(), r, m.w, m.h);
        return new BlockPos(corner.getX() + t[0], corner.getY() + lift(m.at(m.elevation, k.x(), k.z())) + 1, corner.getZ() + t[1]);
    }

    /** The stall's island design, under the destination's name. */
    static IslandDef stallDef(DestinationDef d) {
        IslandDef c = d.stall == null ? new IslandDef() : NbConfig.copy(d.stall);
        c.name = d.name;
        c.stall = true;
        c.guns = new ArrayList<>();
        c.machines = new ArrayList<>();
        c.chestLoot = new ArrayList<>();
        return c;
    }

    /** The destination of that name, in any zone. */
    static DestinationDef def(String name) {
        for (ZoneDef z : NbConfig.zones) {
            if (z == null || z.destinations == null) continue;
            for (DestinationDef d : z.destinations) if (d != null && name.equals(d.name)) return d;
        }
        return null;
    }
}
