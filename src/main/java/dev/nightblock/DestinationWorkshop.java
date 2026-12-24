package dev.nightblock;

import dev.nightblock.NbConfig.DestinationDef;
import dev.nightblock.NbConfig.ZoneDef;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The destination workshop (0.73.0): a destination set down at full size, built from its Tiled map (or from its saved
 * build), to be finished by hand in creative and saved. The saved build (config/nightblock/destinations/&lt;map&gt;.nbt)
 * then stands in for the ground, walls, lamps, props and trees the drawing would make, turned to fit the road just as
 * the drawing is. The drawing still says where the ways in, the shop, the vending machine, the weapon walls, the chests
 * and the monsters' spawn and ambush points are: those are shown here by floating labels, and are not saved.
 */
final class DestinationWorkshop {
    private DestinationWorkshop() {}

    /** The room kept for a destination here, each way from the corner, and how far the area is cleared. */
    private static final int ROOM = 64;
    private static final String LABEL = "nightblock_dest_label";
    private static String editing;
    /** 0.81.0: the alternate being edited ("burnt"), or "" for the standing build. */
    private static String editingAlt = "";

    /** The north-west corner of the map in the workshop: well away from the island workshop and every run. */
    static BlockPos corner(ServerLevel level) {
        return Workshop.middle(level).offset(400, -10, -ROOM / 2);
    }

    private static ZoneDef zoneOf(DestinationDef d) {
        for (ZoneDef z : NbConfig.zones) if (z != null && z.destinations != null && z.destinations.contains(d)) return z;
        return null;
    }

    static List<String> names() {
        List<String> out = new ArrayList<>();
        for (ZoneDef z : NbConfig.zones) if (z != null && z.destinations != null)
            for (DestinationDef d : z.destinations) if (d != null) out.add(d.name);
        return out;
    }

    private static DestinationDef find(String name) {
        for (ZoneDef z : NbConfig.zones) if (z != null && z.destinations != null)
            for (DestinationDef d : z.destinations) if (d != null && d.name.equalsIgnoreCase(name.trim())) return d;
        return null;
    }

    private static void empty(ServerLevel level) {
        BlockPos c = corner(level);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int pass = 0; pass < 2; pass++)
            for (int y = Destinations.SAVED_UP + 2; y >= -Destinations.SAVED_DOWN - 2; y--)
                for (int x = -12; x <= ROOM + 12; x++)
                    for (int z = -12; z <= ROOM + 12; z++) {
                        m.set(c.getX() + x, c.getY() + y, c.getZ() + z);
                        if (!level.getBlockState(m).isAir()) {
                            level.removeBlockEntity(m);
                            level.setBlock(m, Blocks.AIR.defaultBlockState(), 2 | 16);
                        }
                    }
        AABB box = new AABB(c.offset(-14, -Destinations.SAVED_DOWN - 4, -14), c.offset(ROOM + 14, Destinations.SAVED_UP + 4, ROOM + 14));
        for (Entity e : level.getEntitiesOfClass(Entity.class, box, e -> !(e instanceof Player))) e.discard();
        Workshop.emptied(level, box);
        GameState gs = GameState.get(level);
        gs.boards.keySet().removeIf(p -> box.contains(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5));
    }

    /** Sets the destination down: from its saved build if it has one (unless fresh), else from its drawing. */
    private static String show(ServerLevel level, DestinationDef d, Destinations.TMap m, boolean fresh) {
        empty(level);
        GameState gs = GameState.get(level);
        BlockPos c = corner(level);
        ZoneDef z = zoneOf(d);
        String zone = z == null || z == NbConfig.zone("") ? "" : z.name;
        // Built as the game would, but with no shop and without touching the run: its record of the place is put back.
        GameState.Site was = gs.sites.get(d.name);
        int shop = Destinations.forceShop;
        Destinations.forceShop = 3;
        boolean saved = !fresh && Destinations.saved(level, m, editingAlt) != null;
        boolean standing = !fresh && !saved && !editingAlt.isEmpty() && Destinations.saved(level, m) != null;
        Destinations.forceSaved = editingAlt;
        try {
            Destinations.build(level, gs, zone, d, m, c, 0, new Random(d.name.hashCode()), !fresh);
        } finally {
            Destinations.forceSaved = null;
            Destinations.forceShop = shop;
            if (was != null) gs.sites.put(d.name, was);
            else gs.sites.remove(d.name);
        }
        // Glass posts just outside the corners, and a label over every marker of the drawing.
        for (int[] k : new int[][]{{-1, -1}, {m.w, -1}, {-1, m.h}, {m.w, m.h}})
            for (int y = -2; y <= 2; y++)
                level.setBlock(c.offset(k[0], y, k[1]), (y == 0 ? Blocks.SEA_LANTERN : Blocks.GLASS).defaultBlockState(), 2);
        for (Destinations.Marker k : m.markers) {
            String what = switch (k.type()) {
                case "entrance" -> "way in";
                case "shop", "stall" -> "shop (stall)";
                case "vending" -> "vending machine";
                case "weapon_wall", "weaponwall", "guns" -> "weapon wall";
                case "chest" -> "chest";
                case "spawn" -> "monsters: spawn";
                case "ambush" -> "monsters: ambush";
                default -> null;
            };
            if (what == null) continue;
            ArmorStand a = EntityType.ARMOR_STAND.create(level);
            if (a == null) continue;
            a.moveTo(c.getX() + k.x() + 0.5, c.getY() + 1.2, c.getZ() + k.z() + 0.5);
            a.setInvisible(true);
            a.setNoGravity(true);
            a.setInvulnerable(true);
            a.setCustomName(Component.literal(what).withStyle(ChatFormatting.YELLOW));
            a.setCustomNameVisible(true);
            CompoundTag t = a.saveWithoutId(new CompoundTag());
            t.putBoolean("Marker", true);
            a.load(t);
            a.addTag(LABEL);
            level.addFreshEntity(a);
        }
        String which = editingAlt.isEmpty() ? "" : " - editing its alternate \"" + editingAlt + "\" (" + m.name + "~" + editingAlt + ".nbt)";
        return (saved ? "its saved build" : standing ? "its standing build, to make the alternate from" : "built from its drawing (" + m.name + ".tmj)") + which;
    }

    static String edit(ServerPlayer p, String name, boolean fresh) {
        return edit(p, name, fresh, "");
    }

    /** alt: an alternate build of it to edit ("burnt": /nb destination alternate burnt &lt;name&gt;), or "" for the standing one. */
    static String edit(ServerPlayer p, String name, boolean fresh, String alt) {
        if (!alt.isEmpty() && !alt.matches("[a-z0-9_]+")) return "An alternate's name is lower-case letters, digits and _ (e.g. burnt).";
        editingAlt = alt;
        ServerLevel level = p.server.overworld();
        DestinationDef d = find(name);
        if (d == null) return "No destination called \"" + name + "\". There are: " + String.join(", ", names()) + ".";
        Destinations.TMap m = Destinations.map(d.map);
        if (m == null) return d.name + " has no map \"" + d.map + "\" in config/nightblock/destinations/.";
        if (m.w > ROOM || m.h > ROOM) return m.name + " is " + m.w + " by " + m.h + ": the workshop holds at most " + ROOM + " by " + ROOM + ".";
        if (!Workshop.came.containsKey(p.getUUID())) Workshop.came.put(p.getUUID(), new Object[]{p.position(), p.gameMode.getGameModeForPlayer(), p.getYRot(), p.getXRot()});
        String how = show(level, d, m, fresh);
        editing = d.name;
        BlockPos c = corner(level);
        p.setGameMode(GameType.CREATIVE);
        p.teleportTo(level, c.getX() + m.w / 2.0, c.getY() + 14, c.getZ() + m.h + 8, 180, 35);
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        return d.name + " is in the destination workshop: " + how + ", " + m.w + " by " + m.h + ". North is the top of the drawing. "
                + "Build what you like between the four glass posts, from " + Destinations.SAVED_DOWN + " below the ground to "
                + Destinations.SAVED_UP + " above it. The yellow labels are the drawing's markers: the game puts the shop, machines, "
                + "gun boards and chests there each run, so they are not saved, and to move one, move it in Tiled. "
                + "/nb destination save keeps it, /nb destination leave takes you back.";
    }

    static String save(ServerPlayer p) {
        ServerLevel level = p.server.overworld();
        DestinationDef d = editing == null ? null : find(editing);
        if (d == null) return "Nothing is in the destination workshop. /nb destination edit <name> first.";
        Destinations.TMap m = Destinations.map(d.map);
        if (m == null) return d.name + " has no map any more.";
        BlockPos c = corner(level);
        int down = Destinations.SAVED_DOWN, up = Destinations.SAVED_UP;
        // Out come the game's own things, and the chests it puts at the chest markers.
        java.util.Set<Long> chestSpots = new java.util.HashSet<>();
        for (Destinations.Marker k : m.markers) if (k.type().equals("chest"))
            for (int y = 0; y <= 9; y++) chestSpots.add(c.offset(k.x(), y, k.z()).asLong());
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        int blocks = 0;
        for (int y = up; y >= -down; y--)
            for (int x = 0; x < m.w; x++)
                for (int z = 0; z < m.h; z++) {
                    q.set(c.getX() + x, c.getY() + y, c.getZ() + z);
                    BlockState st = level.getBlockState(q);
                    if (st.isAir()) continue;
                    if (Workshop.games(st) || (st.is(Blocks.CHEST) && chestSpots.contains(q.asLong()))) {
                        level.removeBlockEntity(q);
                        level.setBlock(q, Blocks.AIR.defaultBlockState(), 2 | 16);
                    } else blocks++;
                }
        if (blocks == 0) return "There is nothing between the posts to save.";
        Path f = Destinations.savedFile(m, editingAlt);
        try {
            StructureTemplate t = new StructureTemplate();
            t.fillFromWorld(level, c.offset(0, -down, 0), new Vec3i(m.w, down + up + 1, m.h), false, Blocks.AIR);
            Files.createDirectories(f.getParent());
            String stem = f.getFileName().toString().replaceAll("\\.nbt$", "");
            if (Files.isRegularFile(f)) Files.copy(f, f.resolveSibling(stem + ".before.nbt"), StandardCopyOption.REPLACE_EXISTING);
            NbtIo.writeCompressed(t.save(new CompoundTag()), f.toFile());
        } catch (Exception e) {
            Nightblock.LOG.warn("Nightblock: saving destination {} failed", d.name, e);
            return "Could not save it: " + e;
        }
        show(level, d, m, false);
        return "Saved " + d.name + ": " + blocks + " blocks in config/nightblock/destinations/" + f.getFileName()
                + ". It was put back from the file just now, so what stands here is what will arrive (turned to meet its road). "
                + "Every destination drawn on " + m.name + ".tmj uses it. To go back to the drawing: /nb destination revert " + d.name + ".";
    }

    static String revert(ServerPlayer p, String name) {
        DestinationDef d = find(name);
        if (d == null) return "No destination called \"" + name + "\".";
        Destinations.TMap m = Destinations.map(d.map);
        if (m == null) return d.name + " has no map \"" + d.map + "\".";
        Path f = Destinations.savedFile(m);
        if (!Files.isRegularFile(f)) return d.name + " has no saved build: it is made from its drawing already.";
        try {
            Files.move(f, f.resolveSibling(m.name + ".reverted.nbt"), StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            return "Could not move " + f.getFileName() + " aside: " + e;
        }
        if (d.name.equals(editing)) show(p.server.overworld(), d, m, true);
        return d.name + " is made from its drawing again. The saved build is kept as " + m.name + ".reverted.nbt: rename it back to "
                + m.name + ".nbt to use it again.";
    }
}
