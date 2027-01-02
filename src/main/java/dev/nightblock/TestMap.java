package dev.nightblock;

import dev.nightblock.NbConfig.DestinationDef;
import dev.nightblock.NbConfig.IslandDef;
import dev.nightblock.NbConfig.StructureDef;
import dev.nightblock.NbConfig.ZoneDef;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.RegistryObject;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * The test map: everything the game can put in the sky, laid out side by side on a grid a long way from every run, to
 * fly round and look at - islands, destinations and their alternates, structures and their grounds, every kind of road
 * in every zone, props, furniture, machines and building blocks. /nb testmap goes there. An island or a destination has
 * a sign in front of it that opens it in its workshop; whoever leaves that workshop comes back here, and the piece is
 * rebuilt if it was saved.
 *
 * Every piece is built by the game's own code with a run of its own that is thrown away afterwards, so nothing here is
 * ever part of the real run. A piece remembers what it was made from: a visit only builds what is new or has changed.
 */
final class TestMap {
    private TestMap() {}

    /** The ground's height, how far a piece may go below and above it, and how wide a row gets. */
    private static final int Y = 160, DOWN = 26, UP = 44, WIDE = 300;
    private static final int GAP = 8, BAND = 30;
    /** Rows kept free in front of a piece for its sign and its name. */
    private static final int FRONT = 3;
    private static final TicketType<ChunkPos> TICKET = TicketType.create("nightblock_testmap", Comparator.comparingLong(ChunkPos::toLong), 120);

    private interface Build {
        /** at: the north-west corner of the piece's own ground, at ground height. */
        void at(ServerLevel level, BlockPos at);
    }

    private static final class Piece {
        String name, kind, zone, note, sig;
        /** What opens in a workshop: an island's or a destination's name, and the alternate. */
        String island, destination, alt = "";
        /** Its size, the rows in front included, and its place on the map (z counted northwards from the south edge). */
        int w, d, x, z;
        float scale = 2.5F;
        Build build;
    }

    // ---------------------------------------------------------------- what stands there

    private static final class Rec {
        int x, z, w, d;
        String sig = "";
    }

    static final class Data extends SavedData {
        final Map<String, Rec> placed = new LinkedHashMap<>();

        static Data get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(Data::load, Data::new, "nightblock_testmap");
        }

        static Data load(CompoundTag t) {
            Data d = new Data();
            ListTag l = t.getList("placed", Tag.TAG_COMPOUND);
            for (int i = 0; i < l.size(); i++) {
                CompoundTag c = l.getCompound(i);
                Rec r = new Rec();
                r.x = c.getInt("x");
                r.z = c.getInt("z");
                r.w = c.getInt("w");
                r.d = c.getInt("d");
                r.sig = c.getString("sig");
                d.placed.put(c.getString("name"), r);
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag t) {
            ListTag l = new ListTag();
            placed.forEach((n, r) -> {
                CompoundTag c = new CompoundTag();
                c.putString("name", n);
                c.putInt("x", r.x);
                c.putInt("z", r.z);
                c.putInt("w", r.w);
                c.putInt("d", r.d);
                c.putString("sig", r.sig);
                l.add(c);
            });
            t.put("placed", l);
            return t;
        }
    }

    // ---------------------------------------------------------------- the plan

    private static String pretty(String id) {
        String s = id.replace('_', ' ');
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static String stamp(Path f) {
        try {
            return Files.isRegularFile(f) ? f.getFileName() + "@" + Files.getLastModifiedTime(f).toMillis() : "";
        } catch (Exception e) {
            return "";
        }
    }

    private static String hash(Object... of) {
        String version = ModList.get().getModContainerById(Nightblock.MODID).map(c -> c.getModInfo().getVersion().toString()).orElse("");
        return UUID.nameUUIDFromBytes((version + "|" + Arrays.toString(of)).getBytes(StandardCharsets.UTF_8)).toString();
    }

    /** The zone's own look, without what stands in it (so that saving one island does not make the whole zone stale). */
    private static String look(ZoneDef z) {
        ZoneDef c = NbConfig.GSON.fromJson(NbConfig.GSON.toJson(z), ZoneDef.class);
        c.rooms = null;
        c.destinations = null;
        c.structure = c.second = null;
        return NbConfig.GSON.toJson(c);
    }

    /** A run of its own for one piece: home is far to the south, so that everything faces the front. */
    private static GameState scratch(BlockPos home) {
        GameState gs = new GameState();
        gs.initialized = gs.isVoid = gs.grid = true;
        gs.run = -1;
        gs.origin = home;
        return gs;
    }

    private static Piece piece(String kind, String name, String zone, int w, int d, Build b) {
        Piece p = new Piece();
        p.kind = kind;
        p.name = name;
        p.zone = zone;
        p.w = w;
        p.d = d + FRONT;
        p.build = b;
        p.note = "";
        return p;
    }

    private static Piece island(ServerLevel level, IslandDef d, String zone, String look) {
        // Room for the most a workshop saves, whatever stands there now: saving one must not move its neighbours.
        int reach = Math.max(Workshop.HALF, Islands.reachOf(level, scratch(BlockPos.ZERO), d)) + 2, size = 2 * reach + 1;
        Piece p = piece("island", d.name, zone, size, size, (l, at) -> {
            BlockPos c = at.offset(reach, 0, reach);
            GameState.Island isl = new GameState.Island();
            isl.name = d.name;
            isl.center = c;
            isl.stall = c.above();
            Islands.preview(l, scratch(c.south(400)), d, isl, c);
        });
        p.island = d.name;
        boolean saved = Workshop.template(level, d) != null;
        p.note = saved ? "island, saved build" : "island, grown";
        p.sig = hash("island", NbConfig.GSON.toJson(d), look, saved ? stamp(Workshop.folder().resolve(d.template + ".nbt")) : "", size);
        return p;
    }

    private static Piece destination(DestinationDef d, Destinations.TMap m, String alt, String zone, String look) {
        int cell = Grid.cell(), w = m.cw * cell, h = m.ch * cell, ix = (w - m.w) / 2, iz = (h - m.h) / 2;
        Piece p = piece("destination", d.name + (alt.isEmpty() ? "" : " (" + alt + ")"), zone, w, h, (l, at) -> {
            int shop = Destinations.forceShop;
            Destinations.forceShop = 3; // which shop comes is rolled on every arrival: none here
            Destinations.forceSaved = alt;
            try {
                Destinations.build(l, scratch(at.south(400)), zone, d, m, at.offset(ix, 0, iz), 0, new Random(d.name.hashCode()), true);
            } finally {
                Destinations.forceSaved = null;
                Destinations.forceShop = shop;
            }
        });
        p.destination = d.name;
        p.alt = alt;
        p.scale = 4;
        Path f = Destinations.savedFile(m, alt);
        p.note = "destination, " + m.w + " by " + m.h + (Files.isRegularFile(f) ? ", saved build" : ", from its drawing");
        p.sig = hash("destination", NbConfig.GSON.toJson(d), look, alt, stamp(f), stamp(Destinations.folder().resolve(m.name + ".tmj")), cell);
        return p;
    }

    private static void structure(List<Piece> out, StructureDef sd, String zone, String look) {
        if (sd == null || sd.name == null || sd.name.isBlank()) return;
        int half = Structures.HALF + 2, size = 2 * half + 1, cell = Grid.cell();
        String json = NbConfig.GSON.toJson(sd);
        Piece p = piece("structure", sd.name, zone, size, size, (l, at) -> {
            BlockPos c = at.offset(half, 0, half);
            GameState gs = scratch(c);
            GameState.Tile t = new GameState.Tile(); // so that its source block is the zone's
            t.kind = "structure";
            t.in = zone;
            gs.tiles.add(t);
            Structures.build(l, gs, sd, zone, c, 2, new Random(sd.name.hashCode()));
            unlabel(l, c, half, sd.name);
        });
        p.note = "structure, a " + Structures.kind(sd);
        p.scale = 3;
        p.sig = hash("structure", json, look);
        out.add(p);
        for (int i = 0; sd.grounds != null && i < Math.min(2, sd.grounds.size()); i++) {
            int n = i;
            String name = sd.grounds.get(i);
            if (name == null || name.isBlank()) continue;
            Piece g = piece("grounds", name, zone, cell, cell, (l, at) -> {
                BlockPos c = at.offset(cell / 2, 0, cell / 2);
                Grounds.build(l, sd, zone, c, 2, name, n, new Random(name.hashCode()));
                unlabel(l, c, cell / 2, name);
            });
            g.note = "grounds of " + sd.name;
            g.sig = hash("grounds", json, look, i, cell);
            out.add(g);
        }
    }

    /** The builders hang their own name over some pieces: here the map's label says it. */
    private static void unlabel(ServerLevel level, BlockPos c, int r, String name) {
        for (ArmorStand a : level.getEntitiesOfClass(ArmorStand.class, new AABB(c).inflate(r, 24, r),
                a -> a.getTags().contains(Structures.LABEL_TAG) && a.getCustomName() != null && a.getCustomName().getString().equals(name))) a.discard();
    }

    private static final String[][] ROADS = {{"hall", "straight"}, {"elbow", "bend"}, {"tee", "fork"}, {"cross", "crossroads"}, {"stairs", "stairs"}, {"gate", "gate"}};

    private static void prop(List<Piece> out, String name, String zone, Block ground) {
        Block b = Props.block(name);
        if (b == null) return;
        int x0 = 0, x1 = 0, z0 = 0, z1 = 0;
        boolean big = Props.big(name);
        if (big) for (int[] c : Props.cells(name, Direction.SOUTH)) {
            x0 = Math.min(x0, c[0]);
            x1 = Math.max(x1, c[0]);
            z0 = Math.min(z0, c[2]);
            z1 = Math.max(z1, c[2]);
        }
        int w = Math.max(5, x1 - x0 + 3), d = z1 - z0 + 3, ox = (w - (x1 - x0 + 1)) / 2 - x0, oz = 1 - z0;
        Piece p = piece("prop", pretty(name), zone, w, d, (l, at) -> {
            pad(l, at, w, d, ground);
            BlockPos s = at.offset(ox, 1, oz);
            if (!big) l.setBlock(s, Props.state(name, Direction.SOUTH), 3);
            else if (!Props.placeBig(l, s, name, Direction.SOUTH)) Nightblock.LOG.warn("Test map: no room for {}", name);
        });
        p.scale = 1;
        p.sig = hash("prop", name, ground, w, d);
        out.add(p);
    }

    private static void pad(ServerLevel level, BlockPos at, int w, int d, Block ground) {
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) level.setBlock(at.offset(x, 0, z), ground.defaultBlockState(), 2);
    }

    /** Everything, group by group; each group starts a row of its own. The last band has no zone. */
    private static List<List<List<Piece>>> bands(ServerLevel level) {
        List<List<List<Piece>>> bands = new ArrayList<>();
        Set<String> shown = new HashSet<>();
        String[][][] props = {{Props.ROAD, Props.ROAD_BIG}, {Props.CEMETERY, Props.CEMETERY_BIG}, {Props.GARDEN, Props.GARDEN_BIG}, {Props.FOUNDRY, Props.FOUNDRY_BIG}, {Props.CRYPT, Props.CRYPT_BIG}, {Props.UNDERCROFT, Props.UNDERCROFT_BIG}};
        for (int i = 0; i < NbConfig.zones.size(); i++) {
            ZoneDef z = NbConfig.zones.get(i);
            if (z == null) continue;
            String zone = i == 0 ? "" : z.name, look = look(z);
            List<List<Piece>> band = new ArrayList<>();
            List<Piece> small = new ArrayList<>(), large = new ArrayList<>(), roads = new ArrayList<>(), isles = new ArrayList<>(), built = new ArrayList<>(), dest = new ArrayList<>();
            // Whose props these are: by the zone's own lists, so that a zone somebody adds shows the ones it uses.
            Set<String> own = new LinkedHashSet<>();
            for (String[][] set : props) {
                boolean its = false;
                List<String> all = new ArrayList<>(List.of(set[0]));
                all.addAll(List.of(set[1]));
                for (String n : all) its |= names(z.landmarks).contains(n);
                if (its && !shown.contains(all.get(0))) own.addAll(all);
            }
            Block ground = Structures.blocks(z.verge, new Block[]{Blocks.GRASS_BLOCK})[0];
            for (String n : own) if (shown.add(n)) prop(Props.big(n) ? large : small, n, zone, ground);
            for (String[] r : ROADS) {
                int cell = Grid.cell();
                Piece p = piece("road", cap(z.name) + ": " + r[1], zone, cell, cell, (l, at) ->
                        Grid.sample(l, zone, r[0], at.offset(cell / 2, 0, cell / 2), new Random(r[0].hashCode())));
                p.note = "road";
                p.sig = hash("road", r[0], look, cell, Grid.gap(), Grid.levelHeight());
                roads.add(p);
            }
            if (i == 0) for (IslandDef d : NbConfig.islands) if (d != null) isles.add(island(level, d, zone, look));
            for (IslandDef d : z.rooms == null ? List.<IslandDef>of() : z.rooms) if (d != null) isles.add(island(level, d, zone, look));
            structure(built, z.structure, zone, look);
            structure(built, z.second, zone, look);
            for (DestinationDef d : z.destinations == null ? List.<DestinationDef>of() : z.destinations) {
                Destinations.TMap m = d == null ? null : Destinations.map(d.map);
                if (m == null) continue;
                dest.add(destination(d, m, "", zone, look));
                for (String alt : Destinations.alternates(m)) dest.add(destination(d, m, alt, zone, look));
            }
            band.addAll(List.of(small, large, isles, roads, built, dest));
            bands.add(band);
        }
        List<Piece> rest = new ArrayList<>(), machines = new ArrayList<>(), blocks = new ArrayList<>();
        for (String n : Props.ALL.keySet()) if (shown.add(n)) prop(rest, n, null, Blocks.SMOOTH_STONE);
        for (RegistryObject<Block> b : List.of(ModContent.PERK_VIGOR, ModContent.PERK_IRONSKIN, ModContent.PERK_DEADEYE, ModContent.PERK_SWIFT, ModContent.PERK_SCAVENGER,
                ModContent.PERK_SECOND_WIND, ModContent.PERK_QUICKHANDS, ModContent.AMPLIFIER, ModContent.HEN_HOUSE, ModContent.GEAR_STAND, ModContent.WONDER_ENGINE, ModContent.MYSTERY_BOX, ModContent.AMMO_CACHE, ModContent.MYSTERY_CRATE, ModContent.ARSENAL_BENCH,
                ModContent.PERK_SHRINE, ModContent.RELIC_SHRINE, ModContent.MARKET_STALL)) block(machines, b, false);
        for (RegistryObject<Block> b : ModContent.BOARDS) block(machines, b, true);
        for (ZoneGate.Style s : ZoneGate.Style.values()) for (boolean open : new boolean[]{false, true}) {
            Piece p = piece("block", "Zone gate, " + s.getSerializedName() + (open ? ", open" : ""), null, 9, 7, (l, at) -> {
                pad(l, at, 9, 7, Blocks.SMOOTH_STONE);
                ZoneGate.build(l, at.offset(4, 1, 3), Direction.NORTH, s, open);
            });
            p.scale = 1;
            p.sig = hash("zone gate", s, open);
            machines.add(p);
        }
        for (int planks : new int[]{Gates.PLANKS, 3, 0}) {
            Piece p = piece("block", "Barricade, " + planks + " planks", null, 9, 3, (l, at) -> {
                pad(l, at, 9, 3, Blocks.SMOOTH_STONE);
                List<BlockPos> cols = new ArrayList<>();
                for (int x = 1; x <= 7; x++) cols.add(at.offset(x, 1, 1));
                Gates.sample(l, scratch(at), cols, planks);
            });
            p.scale = 1;
            p.sig = hash("barricade", planks);
            machines.add(p);
        }
        for (RegistryObject<Block> b : List.of(ModContent.COFFINWOOD_PLANKS, ModContent.COFFINWOOD_LOG, ModContent.COFFINWOOD_SLAB, ModContent.COFFINWOOD_STAIRS, ModContent.COLDFIRE_TORCH)) block(blocks, b, false);
        for (RegistryObject<Block> b : Charred.ALL) block(blocks, b, false);
        for (RegistryObject<Block> b : CryptBlocks.ALL) block(blocks, b, false);
        bands.add(List.of(rest, machines, blocks));
        return bands;
    }

    private static void block(List<Piece> out, RegistryObject<Block> b, boolean board) {
        String id = b.getId().getPath();
        Piece p = piece("block", pretty(id), null, 5, 3, (l, at) -> {
            pad(l, at, 5, 3, Blocks.SMOOTH_STONE);
            BlockPos s = at.offset(2, 1, 1);
            if (board) Machines.put(l, s, ModContent.GUN_BOARD_POST.get(), Direction.SOUTH);
            Machines.put(l, board ? s.above() : s, b.get(), Direction.SOUTH);
        });
        p.scale = 1;
        p.sig = hash("block", id);
        out.add(p);
    }

    private static List<String> names(List<String> ids) {
        List<String> l = new ArrayList<>();
        if (ids != null) for (String s : ids) if (s != null) l.add(s.startsWith("nightblock:") ? s.substring(11) : s);
        return l;
    }

    private static String cap(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** Every piece in its place: the first zone's band is the southernmost, and the small things stand in front. */
    private static Map<String, Piece> plan(ServerLevel level) {
        Map<String, Piece> out = new LinkedHashMap<>();
        int z = 0, n = 0;
        for (List<List<Piece>> band : bands(level)) {
            String title = n < NbConfig.zones.size() && NbConfig.zones.get(n) != null ? NbConfig.zones.get(n).name : "furniture, machines and blocks";
            n++;
            Piece head = piece("title", "= " + title, band.get(0).isEmpty() ? null : band.get(0).get(0).zone, 8, 1, (l, at) -> {});
            head.scale = 9;
            head.sig = hash("title", title);
            head.z = z;
            head.x = WIDE / 2 - 4;
            out.put(head.name, head);
            z += head.d + 2;
            for (List<Piece> group : band) {
                int x = 0, deep = 0;
                List<Piece> row = new ArrayList<>();
                for (Piece p : group) {
                    int gap = p.scale <= 1 ? 3 : GAP;
                    if (x > 0 && x + p.w > WIDE) {
                        centre(row, x - gap);
                        x = 0;
                        z += deep + gap;
                        deep = 0;
                    }
                    p.x = x;
                    p.z = z;
                    row.add(p);
                    x += p.w + gap;
                    deep = Math.max(deep, p.d);
                    String name = p.name;
                    for (int k = 2; out.containsKey(p.name); k++) p.name = name + " (" + k + ")";
                    out.put(p.name, p);
                }
                if (group.isEmpty()) continue;
                centre(row, x - (group.get(0).scale <= 1 ? 3 : GAP));
                z += deep + GAP;
            }
            z += BAND - GAP;
        }
        return out;
    }

    /** Moves a row that is "wide" across to the middle, and starts the next. */
    private static void centre(List<Piece> row, int wide) {
        for (Piece p : row) p.x += (WIDE - wide) / 2;
        row.clear();
    }

    /** The south-west corner of the whole map. The workshops are 4000 north of the first run; this is twice as far. */
    private static BlockPos corner(ServerLevel level) {
        GameState gs = GameState.get(level);
        return new BlockPos(gs.baseX - WIDE / 2, Y, gs.baseZ - 8000);
    }

    /** The north-west corner of a piece. */
    private static BlockPos at(ServerLevel level, int x, int z, int d) {
        return corner(level).offset(x, 0, -z - d);
    }

    // ---------------------------------------------------------------- building, a little every tick

    private static final class Job {
        final String name;
        final Piece piece;
        final BlockPos at;
        final int w, d;
        long asked = -1, since = -1;

        /** piece null: only taken away. */
        Job(String name, Piece piece, BlockPos at, int w, int d) {
            this.name = name;
            this.piece = piece;
            this.at = at;
            this.w = w;
            this.d = d;
        }
    }

    private static final ArrayDeque<Job> jobs = new ArrayDeque<>();
    /** Who asked for it, and is told how far it is. */
    private static final Set<UUID> watching = new HashSet<>();
    private static final Map<UUID, Object[]> came = new HashMap<>();
    private static int total;

    /** Lines up whatever is missing, has changed, or no longer belongs. Returns how many pieces will be built. */
    private static int refresh(ServerLevel level) {
        Data data = Data.get(level);
        Map<String, Piece> plan = plan(level);
        jobs.clear();
        data.placed.forEach((n, r) -> {
            Piece p = plan.get(n);
            if (p == null || p.x != r.x || p.z != r.z || p.w != r.w || p.d != r.d) jobs.add(new Job(n, null, at(level, r.x, r.z, r.d), r.w, r.d));
        });
        int n = 0;
        Set<String> going = new HashSet<>();
        for (Job j : jobs) going.add(j.name);
        for (Piece p : plan.values()) {
            Rec r = data.placed.get(p.name);
            if (r != null && !going.contains(p.name) && r.sig.equals(p.sig)) continue;
            jobs.add(new Job(p.name, p, at(level, p.x, p.z, p.d), p.w, p.d));
            n++;
        }
        total = jobs.size();
        return n;
    }

    static void tick(ServerLevel level) {
        if (jobs.isEmpty()) return;
        long gt = level.getGameTime(), until = System.nanoTime() + 25_000_000L;
        // The next few pieces' chunks are asked for ahead of time, and a piece waits until its own are all there -
        // its entities too: a name left from last time can only be taken away once it is loaded.
        int ahead = 0;
        for (Job j : jobs) {
            if (ahead++ >= 8) break;
            if (j.asked >= 0 && gt - j.asked < 60) continue;
            j.asked = gt;
            if (j.since < 0) j.since = gt;
            for (ChunkPos c : chunks(j)) level.getChunkSource().addRegionTicket(TICKET, c, 1, c);
        }
        do {
            Job j = jobs.peek();
            if (j.since < 0) break;
            if (!ready(level, j)) {
                if (gt - j.since < 200) break;
                Nightblock.LOG.warn("Test map: the chunks of {} took too long, building it all the same", j.name);
            }
            jobs.poll();
            run(level, j);
        } while (!jobs.isEmpty() && System.nanoTime() < until);
        boolean done = jobs.isEmpty();
        if (!done && gt % 10 != 0) return;
        for (UUID id : watching) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            if (p == null) continue;
            if (!done) Notices.to(p, Notices.line(Component.literal("Test map: " + (total - jobs.size()) + " of " + total), ChatFormatting.AQUA));
            else Notices.to(p, Notices.line(Component.literal("Test map: ready"), ChatFormatting.GREEN));
        }
        if (done) {
            Nightblock.LOG.info("Test map: {} pieces done, {} stand", total, Data.get(level).placed.size());
            watching.clear();
        }
    }

    private static List<ChunkPos> chunks(Job j) {
        List<ChunkPos> l = new ArrayList<>();
        for (int x = j.at.getX() >> 4; x <= (j.at.getX() + j.w - 1) >> 4; x++)
            for (int z = j.at.getZ() >> 4; z <= (j.at.getZ() + j.d - 1) >> 4; z++) l.add(new ChunkPos(x, z));
        return l;
    }

    private static boolean ready(ServerLevel level, Job j) {
        for (ChunkPos c : chunks(j)) if (level.getChunkSource().getChunkNow(c.x, c.z) == null || !level.areEntitiesLoaded(c.toLong())) return false;
        return true;
    }

    private static void run(ServerLevel level, Job j) {
        Data data = Data.get(level);
        wipe(level, j);
        data.placed.remove(j.name);
        data.setDirty();
        Piece p = j.piece;
        if (p == null) {
            ZoneBiomes.paintBox(level, null, j.at.offset(-4, -DOWN, -4), j.at.offset(j.w + 3, UP, j.d + 3));
            return;
        }
        try {
            p.build.at(level, j.at);
            sign(level, p, j.at.offset(p.w / 2, 0, p.d - 2));
        } catch (Exception e) {
            Nightblock.LOG.warn("Test map: {} could not be built", p.name, e);
        }
        ZoneBiomes.paintBox(level, p.zone, j.at.offset(-4, -DOWN, -4), j.at.offset(j.w + 3, UP, j.d + 3));
        Rec r = new Rec();
        r.x = p.x;
        r.z = p.z;
        r.w = p.w;
        r.d = p.d;
        r.sig = p.sig;
        data.placed.put(p.name, r);
    }

    /** Empties a piece's box, players aside. Sections with nothing in them are passed over, so an empty box costs nothing. */
    private static void wipe(ServerLevel level, Job j) {
        int x0 = j.at.getX(), x1 = x0 + j.w - 1, z0 = j.at.getZ(), z1 = z0 + j.d - 1, y0 = Y - DOWN, y1 = Y + UP;
        AABB box = new AABB(x0, y0, z0, x1 + 1, y1 + 1, z1 + 1);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        // Twice over: things that hang on other things would drop as items the first time.
        for (int pass = 0; pass < 2; pass++)
            for (ChunkPos c : chunks(j)) {
                LevelChunk ch = level.getChunk(c.x, c.z);
                for (int sy = SectionPos.blockToSectionCoord(y1); sy >= SectionPos.blockToSectionCoord(y0); sy--) {
                    LevelChunkSection s = ch.getSection(ch.getSectionIndexFromSectionY(sy));
                    if (s.hasOnlyAir()) continue;
                    for (int y = Math.min(y1, sy * 16 + 15); y >= Math.max(y0, sy * 16); y--)
                        for (int x = Math.max(x0, c.getMinBlockX()); x <= Math.min(x1, c.getMaxBlockX()); x++)
                            for (int z = Math.max(z0, c.getMinBlockZ()); z <= Math.min(z1, c.getMaxBlockZ()); z++) {
                                m.set(x, y, z);
                                if (level.getBlockState(m).isAir()) continue;
                                level.removeBlockEntity(m);
                                level.setBlock(m, Blocks.AIR.defaultBlockState(), 2 | 16);
                            }
                }
            }
        for (Entity e : level.getEntitiesOfClass(Entity.class, box, e -> !(e instanceof Player))) e.discard();
    }

    /** The piece's name, floating in front of it; and for what a workshop can open, a sign that does. */
    private static void sign(ServerLevel level, Piece p, BlockPos at) {
        boolean title = p.kind.equals("title"), small = p.scale <= 1, opens = p.island != null || p.destination != null;
        MutableComponent text = Component.literal(title ? cap(p.name.substring(2)) : p.name).withStyle(title ? ChatFormatting.GOLD : ChatFormatting.WHITE);
        if (!p.note.isEmpty()) text.append(Component.literal("\n" + p.note).withStyle(ChatFormatting.GRAY));
        Entity e = EntityType.TEXT_DISPLAY.create(level);
        if (e != null) {
            e.moveTo(at.getX() + 0.5, at.getY() + (title ? 6 : small ? 0.2 : 3.2), at.getZ() + 0.5);
            CompoundTag t = e.saveWithoutId(new CompoundTag());
            t.putString("text", Component.Serializer.toJson(text));
            t.putString("billboard", "center");
            t.putInt("line_width", small ? 90 : 220);
            t.putFloat("view_range", small ? 0.6F : 4F);
            CompoundTag tr = new CompoundTag(), light = new CompoundTag();
            tr.put("translation", floats(0, 0, 0));
            tr.put("scale", floats(p.scale, p.scale, p.scale));
            tr.put("left_rotation", floats(0, 0, 0, 1));
            tr.put("right_rotation", floats(0, 0, 0, 1));
            t.put("transformation", tr);
            light.putInt("block", 15);
            light.putInt("sky", 15);
            t.put("brightness", light);
            e.load(t);
            level.addFreshEntity(e);
        }
        if (!opens) return;
        level.setBlock(at, Blocks.SEA_LANTERN.defaultBlockState(), 2);
        level.setBlock(at.above(), Blocks.SPRUCE_SIGN.defaultBlockState(), 3);
        if (level.getBlockEntity(at.above()) instanceof SignBlockEntity s) {
            ClickEvent open = new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/nb testmap open " + p.name);
            Component[] lines = {Component.literal("Right-click").withStyle(x -> x.withClickEvent(open)), Component.literal("to open it in"), Component.literal("its workshop"), Component.empty()};
            s.updateText(t -> {
                for (int i = 0; i < 4; i++) t = t.setMessage(i, lines[i]);
                return t.setHasGlowingText(true).setColor(net.minecraft.world.item.DyeColor.YELLOW);
            }, true);
            s.setWaxed(true);
        }
    }

    private static ListTag floats(float... f) {
        ListTag l = new ListTag();
        for (float x : f) l.add(FloatTag.valueOf(x));
        return l;
    }

    // ---------------------------------------------------------------- the commands

    /** True on the test map (or anywhere near it). */
    private static boolean here(ServerLevel level, Vec3 v) {
        BlockPos c = corner(level);
        return Math.abs(v.x - c.getX() - WIDE / 2.0) < WIDE && v.z < c.getZ() + 200 && v.z > c.getZ() - 3000;
    }

    private static String why(ServerLevel level) {
        GameState gs = GameState.get(level);
        return gs.initialized && gs.isVoid ? null : "The test map needs a Nightblock void world: here there would be land in the way.";
    }

    static void say(ServerPlayer p, String title, String line, String full) {
        Notices.to(p, Notices.card(Items.FILLED_MAP, ChatFormatting.AQUA, title, line, full));
    }

    private static void fly(ServerPlayer p, ServerLevel level, double x, double y, double z, float pitch) {
        p.setGameMode(GameType.CREATIVE);
        p.teleportTo(level, x, y, z, 180, pitch);
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
    }

    /** /nb testmap [go name]: there, with whatever is new or changed built on the way. */
    static void go(ServerPlayer p, String name) {
        ServerLevel level = p.server.overworld();
        String no = why(level);
        if (no != null) {
            say(p, "Test map", no, no);
            return;
        }
        Piece to = null;
        if (name != null) {
            to = find(plan(level), name);
            if (to == null) {
                say(p, "Test map", "Nothing there is called " + name + ".", "Nothing on the test map is called " + name + ". The names come up as you type /nb testmap go.");
                return;
            }
        }
        // Where they came from: the run, also when they come by way of a workshop.
        Object[] shop = Workshop.came.remove(p.getUUID());
        Object[] now = shop != null ? shop : new Object[]{p.position(), p.gameMode.getGameModeForPlayer(), p.getYRot(), p.getXRot()};
        // Not from the workshops or this map, where the game may have been closed: leaving then goes to the block.
        if (!came.containsKey(p.getUUID()) && ((Vec3) now[0]).z > GameState.get(level).baseZ - 2000) came.put(p.getUUID(), now);
        int n = refresh(level);
        watching.add(p.getUUID());
        if (to != null) stand(p, level, to);
        else {
            BlockPos c = corner(level);
            fly(p, level, c.getX() + WIDE / 2.0, Y + 26, c.getZ() + 26, 25);
        }
        if (n > 0 || to == null) say(p, "Test map", n == 0 ? "Everything is up to date." : n + " pieces to build.",
                "Fly north: a band for each zone, then furniture, machines and blocks. Right-click the sign in front of an island or a destination to open it in its workshop. "
                        + "/nb testmap go <name> takes you to a piece, /nb testmap leave takes you back. What you change here by hand is not kept: only a workshop saves.");
        if (n == 0 && jobs.isEmpty()) watching.remove(p.getUUID());
    }

    private static void stand(ServerPlayer p, ServerLevel level, Piece to) {
        BlockPos a = at(level, to.x, to.z, to.d);
        double back = to.scale <= 1 ? 2 : 4 + to.d / 5.0;
        fly(p, level, a.getX() + to.w / 2.0, Y + (to.scale <= 1 ? 2 : 5 + to.d / 5.0), a.getZ() + to.d + back, to.scale <= 1 ? 20 : 25);
    }

    private static Piece find(Map<String, Piece> plan, String name) {
        for (Piece p : plan.values()) if (p.name.equalsIgnoreCase(name.trim())) return p;
        return null;
    }

    static Collection<String> names(ServerLevel level, boolean open) {
        List<String> l = new ArrayList<>();
        for (Piece p : plan(level).values()) if (!p.kind.equals("title") && (!open || p.island != null || p.destination != null)) l.add(p.name);
        return l;
    }

    /** /nb testmap open [name], and the signs: into its workshop. Leaving that comes back to where they stood here. */
    static void open(ServerPlayer p, String name) {
        ServerLevel level = p.server.overworld();
        if (!p.hasPermissions(2) || why(level) != null) return; // a sign runs its command as the server
        Map<String, Piece> plan = plan(level);
        Piece it = null;
        if (name != null) it = find(plan, name);
        else if (here(level, p.position())) {
            double best = 60 * 60;
            for (Piece q : plan.values()) {
                if (q.island == null && q.destination == null) continue;
                BlockPos a = at(level, q.x, q.z, q.d);
                double dx = p.getX() - Math.max(a.getX(), Math.min(a.getX() + q.w, p.getX())), dz = p.getZ() - Math.max(a.getZ(), Math.min(a.getZ() + q.d, p.getZ()));
                if (dx * dx + dz * dz >= best) continue;
                best = dx * dx + dz * dz;
                it = q;
            }
        }
        if (it == null || it.island == null && it.destination == null) {
            String say = it != null ? it.name + " is only to look at: islands and destinations have workshops."
                    : name != null ? "No island or destination on the test map is called " + name + "." : "No island or destination is near.";
            say(p, "Test map", say, say);
            return;
        }
        boolean from = p.level() == level && here(level, p.position());
        if (from) Workshop.came.put(p.getUUID(), new Object[]{p.position(), p.gameMode.getGameModeForPlayer(), p.getYRot(), p.getXRot()});
        String said = it.island != null ? Workshop.edit(p, it.island, false) : DestinationWorkshop.edit(p, it.destination, false, it.alt);
        if (from && here(level, p.position())) { // it did not open
            Workshop.came.remove(p.getUUID());
            say(p, it.name, said, said);
            return;
        }
        String cmd = it.island != null ? "/nb island" : "/nb destination";
        say(p, it.name, cmd + " save keeps it, " + cmd + " leave goes back.", said);
    }

    /** Back from a workshop that was opened from here: what was saved there is rebuilt. */
    static void back(ServerPlayer p, Vec3 to) {
        ServerLevel level = p.server.overworld();
        if (!here(level, to) || why(level) != null) return;
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        if (refresh(level) > 0) watching.add(p.getUUID());
    }

    /** /nb testmap rebuild [name]: also what has not changed. */
    static void rebuild(ServerPlayer p, String name) {
        ServerLevel level = p.server.overworld();
        String no = why(level);
        Data data = Data.get(level);
        if (no == null && name != null) {
            Piece it = find(plan(level), name);
            if (it == null) no = "Nothing there is called " + name + ".";
            else if (data.placed.containsKey(it.name)) data.placed.get(it.name).sig = "";
        } else for (Rec r : data.placed.values()) r.sig = "";
        if (no != null) {
            say(p, "Test map", no, no);
            return;
        }
        data.setDirty();
        refresh(level);
        watching.add(p.getUUID());
    }

    static void leave(ServerPlayer p) {
        ServerLevel level = p.server.overworld();
        Object[] was = came.remove(p.getUUID());
        if (was == null) {
            if (!here(level, p.position())) {
                say(p, "Test map", "You are not on the test map.", "You are not on the test map. /nb testmap goes there.");
                return;
            }
            // The game was closed in between: back to the block.
            BlockPos o = GameState.get(level).origin;
            was = new Object[]{new Vec3(o.getX() + 0.5, o.getY() + 1, o.getZ() + 0.5), GameType.SURVIVAL, 0F, 0F};
        }
        Workshop.came.remove(p.getUUID());
        Vec3 to = (Vec3) was[0];
        p.teleportTo(level, to.x, to.y, to.z, (Float) was[2], (Float) was[3]);
        p.setGameMode((GameType) was[1]);
    }

    /** /nb testmap clear: takes it all away again. */
    static void clear(ServerPlayer p) {
        ServerLevel level = p.server.overworld();
        if (here(level, p.position())) leave(p);
        jobs.clear();
        Data.get(level).placed.forEach((n, r) -> jobs.add(new Job(n, null, at(level, r.x, r.z, r.d), r.w, r.d)));
        total = jobs.size();
        if (total > 0) watching.add(p.getUUID());
        say(p, "Test map", total == 0 ? "There is none." : "Taking it away.", "/nb testmap builds it again.");
    }

    /** The world is closing: the next one has a map of its own. */
    static void forget() {
        jobs.clear();
        watching.clear();
        came.clear();
    }
}
