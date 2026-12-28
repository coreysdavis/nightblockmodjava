package dev.nightblock;

import com.google.gson.reflect.TypeToken;
import dev.nightblock.NbConfig.IslandDef;
import dev.nightblock.NbConfig.ZoneDef;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * The island workshop: a place far from the run where an island is set down to be worked on by hand, in creative, and
 * saved. A saved island is a file (config/nightblock/islands/&lt;name&gt;.nbt, the game's own structure format, so structure
 * blocks and outside editors read and write it too) and from then on that island arrives exactly as it was built,
 * instead of being grown from its recipe.
 *
 * What is saved is the land and everything on it EXCEPT what the game puts there itself each run - the stall's counter,
 * machines, gun boards, the Mystery Box, the chest: those still go to their usual places around the middle, so they
 * can be dealt out afresh every run. In the workshop they are shown where they will stand.
 */
final class Workshop {
    private Workshop() {}

    /** Half the side of the box that is saved, and how far it goes down and up from the middle block. */
    static final int HALF = 13, DOWN = 16, UP = 20;

    private static String editing;
    static final Map<java.util.UUID, Object[]> came = new HashMap<>();
    private static final Map<String, Object[]> cache = new HashMap<>();

    /** The middle block of the workshop: the top of the island's ground, under where its stall stands. */
    static BlockPos middle(ServerLevel level) {
        // Always the same place in a world, whatever run is on: runs move away sideways, never this way.
        GameState gs = GameState.get(level);
        return new BlockPos(gs.baseX, 160, gs.baseZ - 4000);
    }

    static Path folder() {
        return NbConfig.dir().resolve("islands");
    }

    static String slug(String name) {
        String s = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
        return s.isEmpty() ? "island" : s;
    }

    /** The island of that name, wherever it is written down: islands.json, or the rooms of a zone. */
    static IslandDef find(String name) {
        for (IslandDef d : NbConfig.islands) if (d != null && d.name.equalsIgnoreCase(name.trim())) return d;
        for (ZoneDef z : NbConfig.zones) if (z != null) for (IslandDef d : z.rooms) if (d != null && d.name.equalsIgnoreCase(name.trim())) return d;
        return null;
    }

    static List<String> names() {
        List<String> out = new ArrayList<>();
        for (IslandDef d : NbConfig.islands) if (d != null) out.add(d.name);
        for (ZoneDef z : NbConfig.zones) if (z != null) for (IslandDef d : z.rooms) if (d != null) out.add(d.name);
        return out;
    }

    private static void store() {
        NbConfig.write("islands.json", new TypeToken<List<IslandDef>>() {}.getType(), NbConfig.islands);
        NbConfig.write("zones.json", new TypeToken<List<ZoneDef>>() {}.getType(), NbConfig.zones);
    }

    // ---------------------------------------------------------------- saved islands, for the game

    /** The saved build of this island, or null: it has none, or its file is gone or unreadable (then it is grown as before). */
    static StructureTemplate template(ServerLevel level, IslandDef d) {
        if (d == null || d.template == null || d.template.isBlank()) return null;
        File f = folder().resolve(d.template + ".nbt").toFile();
        if (!f.isFile()) return null;
        Object[] hit = cache.get(d.template);
        if (hit != null && (Long) hit[0] == f.lastModified()) return (StructureTemplate) hit[1];
        try {
            StructureTemplate t = new StructureTemplate();
            t.load(level.holderLookup(Registries.BLOCK), NbtIo.readCompressed(f));
            cache.put(d.template, new Object[]{f.lastModified(), t});
            return t;
        } catch (Exception e) {
            Nightblock.LOG.warn("Nightblock: cannot read saved island {}: {}", f, e.toString());
            return null;
        }
    }

    /** Where the middle block sits inside the saved build. */
    static BlockPos anchor(IslandDef d, StructureTemplate t) {
        int[] a = d.templateAnchor;
        if (a != null && a.length == 3) return new BlockPos(a[0], a[1], a[2]);
        Vec3i s = t.getSize();
        return new BlockPos(s.getX() / 2, s.getY() - 1, s.getZ() / 2);
    }

    /** How far the saved build reaches sideways from its middle. */
    static int reach(IslandDef d, StructureTemplate t) {
        BlockPos a = anchor(d, t);
        Vec3i s = t.getSize();
        return Math.max(Math.max(a.getX(), s.getX() - 1 - a.getX()), Math.max(a.getZ(), s.getZ() - 1 - a.getZ()));
    }

    /** True when the space the saved build needs, with its middle at c, is empty. */
    static boolean clear(ServerLevel level, IslandDef d, StructureTemplate t, BlockPos c) {
        // Whichever way it turns (0.73.0), it stays within its reach of the middle on every side.
        BlockPos a = anchor(d, t);
        int reach = reach(d, t), y0 = c.getY() - a.getY(), y1 = y0 + t.getSize().getY();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = -reach - 2; x <= reach + 2; x++)
            for (int z = -reach - 2; z <= reach + 2; z++)
                for (int y = y0 - 1; y <= y1; y++) {
                    m.set(c.getX() + x, y, c.getZ() + z);
                    if (!level.getBlockState(m).isAir()) return false;
                }
        return true;
    }

    static void place(ServerLevel level, IslandDef d, StructureTemplate t, BlockPos c) {
        place(level, d, t, c, Rotation.NONE);
    }

    /** Set down turned about its middle block (0.73.0): south in the workshop ends up facing "turn" of it. */
    static void place(ServerLevel level, IslandDef d, StructureTemplate t, BlockPos c, Rotation turn) {
        BlockPos a = anchor(d, t), min = c.subtract(a);
        t.placeInWorld(level, min, min, new StructurePlaceSettings().setIgnoreEntities(true).setRotation(turn).setRotationPivot(a), level.random, 2);
    }

    /** The turn that brings the workshop's south (the way its stall faces there) round to "front". */
    static Rotation turn(Direction front) {
        return switch (front) {
            case WEST -> Rotation.CLOCKWISE_90;
            case NORTH -> Rotation.CLOCKWISE_180;
            case EAST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    // ---------------------------------------------------------------- the workshop

    /** Things the game puts on an island itself, every run: never part of a saved build. */
    static boolean games(BlockState st) {
        Block b = st.getBlock();
        if (b instanceof Props.PropBlock || b instanceof Props.Part) return false; // the big props' other blocks too
        if (CryptBlocks.is(b)) return false; // 0.172.0: the Crypt's stone too
        if (Charred.is(b)) return false; // 0.81.0: charred wood is building stuff, kept in saved builds
        if (b == ModContent.COFFINWOOD_PLANKS.get() || b == ModContent.COFFINWOOD_LOG.get() || b == ModContent.COFFINWOOD_SLAB.get()
                || b == ModContent.COFFINWOOD_STAIRS.get()) return false; // 0.85.0: and so is coffinwood
        if (st.is(Blocks.BARRIER)) return true;     // a booth's unseen walls
        var id = ForgeRegistries.BLOCKS.getKey(b);
        return id != null && id.getNamespace().equals(Nightblock.MODID);
    }

    /** Boxes just emptied, and until when what the disk still brings there is left over from before. */
    private static final Map<AABB, Long> swept = new HashMap<>();

    /**
     * A workshop nobody was near has its blocks at once but its entities - the last island's keeper and labels - only
     * some ticks later, after it has been emptied. Those are turned away as they come in (Events.onEntityJoin). What is
     * put there now may go by way of the disk too, before the player's own chunks hold it: it is marked as it joins.
     */
    static void emptied(ServerLevel level, AABB box) {
        swept.put(box, level.getGameTime() + 200);
    }

    static boolean leftOver(ServerLevel level, Entity e, boolean fromDisk) {
        if (swept.isEmpty() || e instanceof Player) return false;
        long gt = level.getGameTime();
        swept.values().removeIf(until -> gt > until || gt < until - 200);
        for (Map.Entry<AABB, Long> b : swept.entrySet()) {
            if (!b.getKey().contains(e.position())) continue;
            if (fromDisk) return e.getPersistentData().getLong("nightblock_workshop") != b.getValue();
            e.getPersistentData().putLong("nightblock_workshop", b.getValue());
        }
        return false;
    }

    private static void empty(ServerLevel level, GameState gs) {
        BlockPos w = middle(level);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        // Twice over: things that hang on other things (lanterns, vines, torches) would drop as items the first time.
        for (int pass = 0; pass < 2; pass++)
            for (int y = UP; y >= -DOWN; y--)
                for (int x = -HALF - 1; x <= HALF + 1; x++)
                    for (int z = -HALF - 1; z <= HALF + 1; z++) {
                        m.set(w.getX() + x, w.getY() + y, w.getZ() + z);
                        if (!level.getBlockState(m).isAir()) {
                            level.removeBlockEntity(m);
                            level.setBlock(m, Blocks.AIR.defaultBlockState(), 2 | 16);
                        }
                    }
        AABB box = new AABB(w).inflate(HALF + 3, UP + 4, HALF + 3);
        for (Entity e : level.getEntitiesOfClass(Entity.class, box, e -> !(e instanceof Player))) e.discard();
        emptied(level, box);
        gs.boards.keySet().removeIf(p -> box.contains(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5));
        // Four glass posts just outside the corners show how far the saved box goes.
        for (int sx = -1; sx <= 1; sx += 2)
            for (int sz = -1; sz <= 1; sz += 2)
                for (int y = -2; y <= 2; y++)
                    level.setBlock(w.offset(sx * (HALF + 1), y, sz * (HALF + 1)), (y == 0 ? Blocks.SEA_LANTERN : Blocks.GLASS).defaultBlockState(), 2);
    }

    /** Sets the island down in the workshop as the game would build it: its saved build if it has one, else grown from its recipe. */
    private static String show(ServerLevel level, GameState gs, IslandDef d, boolean bare) {
        empty(level, gs);
        BlockPos w = middle(level);
        GameState.Island isl = new GameState.Island();
        isl.name = d.name;
        isl.center = w;
        isl.stall = w.above();
        if (bare) {
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) if (x * x + z * z <= 10) level.setBlock(w.offset(x, 0, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
            return "a bare patch of grass to start from";
        }
        return Islands.preview(level, gs, d, isl, w);
    }

    static String edit(ServerPlayer p, String name, boolean create) {
        ServerLevel level = p.server.overworld();
        GameState gs = GameState.get(level);
        IslandDef d = find(name);
        boolean bare = false;
        if (d == null) {
            if (!create) return "No island called \"" + name + "\". There are: " + String.join(", ", names()) + ". /nb island new <name> starts a new one.";
            d = new IslandDef();
            d.name = name.trim();
            d.desc = "Somebody built this one by hand.";
            d.stall = false;
            // It joins the same draw as the islands that came with the mod.
            for (IslandDef o : NbConfig.islands) if (IslandPlan.drawn(o)) d.pool = o.pool;
            NbConfig.islands.add(d);
            store();
            bare = true;
        } else if (create) return "There is already an island called " + d.name + ". /nb island edit " + d.name + " opens it.";
        if (!came.containsKey(p.getUUID())) came.put(p.getUUID(), new Object[]{p.position(), p.gameMode.getGameModeForPlayer(), p.getYRot(), p.getXRot()});
        String how = show(level, gs, d, bare);
        editing = d.name;
        BlockPos w = middle(level);
        p.setGameMode(GameType.CREATIVE);
        p.teleportTo(level, w.getX() + 0.5, w.getY() + 6, w.getZ() + 9.5, 180, 25);
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        return d.name + " is in the workshop: " + how + ". Build what you like inside the four glass posts. The block under the stall is the middle, "
                + "and the stall, machines, gun boards and chest are the game's: they are shown where they will stand, and are not saved. "
                + "/nb island save keeps it, /nb island leave takes you back.";
    }

    static String save(ServerPlayer p) {
        ServerLevel level = p.server.overworld();
        GameState gs = GameState.get(level);
        IslandDef d = editing == null ? null : find(editing);
        if (d == null) return "Nothing is in the workshop. /nb island edit <name> first.";
        BlockPos w = middle(level);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        // Out come the game's own things, and the chest it puts in front of the stall.
        for (int y = UP; y >= -DOWN; y--)
            for (int x = -HALF; x <= HALF; x++)
                for (int z = -HALF; z <= HALF; z++) {
                    m.set(w.getX() + x, w.getY() + y, w.getZ() + z);
                    BlockState st = level.getBlockState(m);
                    if (games(st) || (x == 0 && y == 1 && z == 2 && st.is(Blocks.CHEST))) {
                        level.removeBlockEntity(m);
                        level.setBlock(m, Blocks.AIR.defaultBlockState(), 2 | 16);
                    }
                }
        int x0 = 99, y0 = 99, z0 = 99, x1 = -99, y1 = -99, z1 = -99, blocks = 0;
        for (int y = -DOWN; y <= UP; y++)
            for (int x = -HALF; x <= HALF; x++)
                for (int z = -HALF; z <= HALF; z++) {
                    m.set(w.getX() + x, w.getY() + y, w.getZ() + z);
                    if (level.getBlockState(m).isAir()) continue;
                    blocks++;
                    x0 = Math.min(x0, x);
                    y0 = Math.min(y0, y);
                    z0 = Math.min(z0, z);
                    x1 = Math.max(x1, x);
                    y1 = Math.max(y1, y);
                    z1 = Math.max(z1, z);
                }
        if (blocks == 0) return "There is nothing between the posts to save.";
        if (level.getBlockState(w).getCollisionShape(level, w).isEmpty()) {
            return "The middle block (under where the stall stands, level with the lanterns in the glass posts) is empty: the stall would have nothing to stand on. Put ground there, then save.";
        }
        try {
            StructureTemplate t = new StructureTemplate();
            t.fillFromWorld(level, w.offset(x0, y0, z0), new Vec3i(x1 - x0 + 1, y1 - y0 + 1, z1 - z0 + 1), false, null);
            Files.createDirectories(folder());
            String file = d.template == null || d.template.isBlank() ? slug(d.name) : d.template;
            File f = folder().resolve(file + ".nbt").toFile();
            if (f.isFile()) Files.copy(f.toPath(), folder().resolve(file + ".before.nbt"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            NbtIo.writeCompressed(t.save(new CompoundTag()), f);
            d.template = file;
            d.templateAnchor = new int[]{-x0, -y0, -z0};
            cache.remove(file);
            store();
        } catch (Exception e) {
            Nightblock.LOG.warn("Nightblock: saving island {} failed", d.name, e);
            return "Could not save it: " + e;
        }
        // Back it comes from the file, with the game's things on it: what you see now is what will arrive.
        show(level, gs, d, false);
        int need = (d.machines == null ? 0 : d.machines.size()) + (d.guns == null ? 0 : d.guns.size());
        int stand = 0;
        for (int y = 0; y <= 3; y++)
            for (int x = -4; x <= 4; x++)
                for (int z = -4; z <= 4; z++) if (games(level.getBlockState(w.offset(x, y, z))) && !(x == 0 && z == 0)) stand++;
        return "Saved " + d.name + ": " + blocks + " blocks, " + (x1 - x0 + 1) + " by " + (z1 - z0 + 1) + " and " + (y1 - y0 + 1) + " tall, in config/nightblock/islands/" + d.template + ".nbt"
                + (x1 - x0 + 1 > 21 || z1 - z0 + 1 > 21 ? ". It is wider than 21: on the map it will crowd the roads beside its cell" : "")
                + ". It was put back from the file just now, so what stands here is what will arrive"
                + (need > 0 && stand == 0 ? ". None of its " + need + " machines and gun boards found room: they stand two or three blocks out from the middle, on flat ground with air above" : "")
                + ". New runs use it (/nb newrun); islands already out in this run stay as they are.";
    }

    /** A structure file (the game's own format: a structure block's, or an outside editor's) set down in the workshop. */
    static String load(ServerPlayer p, String file) {
        ServerLevel level = p.server.overworld();
        GameState gs = GameState.get(level);
        IslandDef d = editing == null ? null : find(editing);
        if (d == null) return "Open an island first (/nb island edit <name>, or /nb island new <name>), then import into it.";
        String clean = file.replaceAll("[^A-Za-z0-9_.-]", "");
        if (clean.endsWith(".nbt")) clean = clean.substring(0, clean.length() - 4);
        File f = folder().resolve(clean + ".nbt").toFile();
        if (!f.isFile()) {
            List<String> have = new ArrayList<>();
            File[] all = folder().toFile().listFiles((dir, n) -> n.endsWith(".nbt"));
            if (all != null) for (File x : all) have.add(x.getName());
            return "No file " + clean + ".nbt in config/nightblock/islands/. Put a structure file there (one saved by a structure block is in <world>/generated/minecraft/structures/)."
                    + (have.isEmpty() ? "" : " There are: " + String.join(", ", have));
        }
        StructureTemplate t = new StructureTemplate();
        try {
            t.load(level.holderLookup(Registries.BLOCK), NbtIo.readCompressed(f));
        } catch (Exception e) {
            return "Could not read " + f.getName() + ": " + e;
        }
        Vec3i s = t.getSize();
        if (s.getX() > 2 * HALF + 1 || s.getZ() > 2 * HALF + 1 || s.getY() > DOWN + UP + 1) {
            return f.getName() + " is " + s.getX() + " by " + s.getZ() + " and " + s.getY() + " tall: too big. An island is at most " + (2 * HALF + 1) + " by " + (2 * HALF + 1) + " and " + (DOWN + UP + 1) + " tall.";
        }
        empty(level, gs);
        BlockPos w = middle(level);
        BlockPos min = w.offset(-s.getX() / 2, 0, -s.getZ() / 2);
        t.placeInWorld(level, min, min, new StructurePlaceSettings().setIgnoreEntities(true), level.random, 2);
        // Lowered until the ground in the middle of it is level with the middle block.
        int top = -1;
        for (int y = s.getY() - 1; y >= 0 && top < 0; y--) if (!level.getBlockState(w.above(y)).getCollisionShape(level, w.above(y)).isEmpty()) top = y;
        if (top > 0) {
            empty(level, gs);
            min = min.below(Math.min(top, DOWN));
            t.placeInWorld(level, min, min, new StructurePlaceSettings().setIgnoreEntities(true), level.random, 2);
        }
        return "Set down " + f.getName() + " (" + s.getX() + " by " + s.getZ() + ", " + s.getY() + " tall) as " + d.name
                + (top < 0 ? ". There is no ground in the middle of it: build some under where the stall goes" : "")
                + ". Nothing is saved yet: move things about, then /nb island save.";
    }

    static String revert(ServerPlayer p, String name) {
        IslandDef d = find(name);
        if (d == null) return "No island called \"" + name + "\".";
        if (d.template == null || d.template.isBlank()) return d.name + " has no saved build: it is grown from its recipe already.";
        String file = d.template;
        d.template = "";
        d.templateAnchor = null;
        store();
        if (d.name.equals(editing)) show(p.server.overworld(), GameState.get(p.server), d, false);
        return d.name + " is grown from its recipe again. Its file (config/nightblock/islands/" + file + ".nbt) is still there: /nb island edit " + d.name + ", /nb island import " + file + ", /nb island save brings it back.";
    }

    static String leave(ServerPlayer p) {
        Object[] was = came.remove(p.getUUID());
        if (was == null) return "You did not come here through the workshop.";
        net.minecraft.world.phys.Vec3 at = (net.minecraft.world.phys.Vec3) was[0];
        p.setGameMode((GameType) was[1]);
        p.teleportTo(p.server.overworld(), at.x, at.y, at.z, (Float) was[2], (Float) was[3]);
        TestMap.back(p, at);
        return "Back where you were. The workshop keeps what is in it until another island is opened.";
    }
}
