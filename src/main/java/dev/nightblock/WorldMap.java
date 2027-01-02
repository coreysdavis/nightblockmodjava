package dev.nightblock;

import dev.nightblock.GameState.Tile;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * The map the players look at with M (0.92.0), the server's half. It fills itself in: every piece of the run's grid is
 * on it from the moment it drifts in, with its zone, what is there, whether anybody has set foot on it yet, and what
 * the Coil has marked. Once a second it is put together afresh and sent to whoever has not seen it as it is now.
 * MapScreen draws it.
 */
final class WorldMap {
    private WorldMap() {}

    static final int ROAD = 0, HOME = 1, ROOM = 2, ANNEX = 3, SITE = 4, STRUCTURE = 5;
    /** What a place has, as little pictures on the map. */
    static final int SHOP = 1, GUNS = 2, MACHINES = 4, STARS = 8, NEST = 16, VAULT = 32, BOX = 64, CACHE = 128, PRESS = 256, SOURCE = 512;
    /** What sort of thing a Thing is. */
    static final int GUN = 0, MACHINE = 1, STOCK = 2, WANDERER = 3, SOURCE_BLOCK = 4, PRESS_MACHINE = 5;

    /** One thing a player can use or buy there (0.107.0). cost in emeralds (-1: none), or in stars for a star stand. */
    record Thing(int sort, String item, int count, CompoundTag tag, String name, int cost, boolean stars, String about) {
        void write(FriendlyByteBuf b) {
            b.writeByte(sort);
            b.writeUtf(item);
            b.writeVarInt(count);
            b.writeNbt(tag);
            b.writeUtf(name);
            b.writeVarInt(cost + 1);
            b.writeBoolean(stars);
            b.writeUtf(about);
        }

        static Thing read(FriendlyByteBuf b) {
            return new Thing(b.readByte(), b.readUtf(), b.readVarInt(), b.readNbt(), b.readUtf(), b.readVarInt() - 1, b.readBoolean(), b.readUtf());
        }

        ItemStack stack() {
            ResourceLocation id = ResourceLocation.tryParse(item);
            if (id == null || !ForgeRegistries.ITEMS.containsKey(id)) return ItemStack.EMPTY;
            ItemStack st = new ItemStack(ForgeRegistries.ITEMS.getValue(id), count);
            if (tag != null && !tag.isEmpty()) st.setTag(tag.copy());
            return st;
        }
    }

    private static Thing thing(int sort, ItemStack st, String name, int cost, String about) {
        return new Thing(sort, String.valueOf(ForgeRegistries.ITEMS.getKey(st.getItem())), Math.max(1, st.getCount()), st.hasTag() ? st.getTag() : new CompoundTag(), name, cost, false, about == null ? "" : about);
    }

    /** A zone on the map: its name, its fill and the colour of the band round its edge (0.126.0). */
    record Zone(String name, int rgb, int edge) {}

    /** A named place: one cell of the grid or several. */
    record Place(String name, int icons, List<String> lines, List<Thing> things) {}

    /** place: which of the places it belongs to (-1: plain road). gate: the side with a locked gate (-1: none), to gateZone. */
    record Cell(int cx, int cz, int level, int kind, int open, int joined, int up, int zone, int place, int gate, String gateZone,
                boolean fresh, boolean marked) {}

    /**
     * open false: there is no map (no run, or a world from before the grid). biteAt: the game time the Coil strikes, -1 when
     * nothing is marked. run: which run of the world it is (0.190.0), so what a player marked as seen is kept for this run only.
     */
    record Data(boolean open, BlockPos origin, int cell, int arm, int levelHeight, int keys, long biteAt, int run, List<Zone> zones, List<Place> places, List<Cell> cells) {
        static final Data NONE = new Data(false, BlockPos.ZERO, 32, 14, 16, 0, -1, 0, List.of(), List.of(), List.of());

        void write(FriendlyByteBuf b) {
            b.writeBoolean(open);
            b.writeBlockPos(origin);
            b.writeVarInt(cell);
            b.writeVarInt(arm);
            b.writeVarInt(levelHeight);
            b.writeVarInt(keys);
            b.writeLong(biteAt);
            b.writeVarInt(run);
            b.writeCollection(zones, (o, z) -> {
                o.writeUtf(z.name());
                o.writeInt(z.rgb());
                o.writeInt(z.edge());
            });
            b.writeCollection(places, (o, p) -> {
                o.writeUtf(p.name());
                o.writeVarInt(p.icons());
                o.writeCollection(p.lines(), FriendlyByteBuf::writeUtf);
                o.writeCollection(p.things(), (x, y) -> y.write(x));
            });
            b.writeCollection(cells, (o, c) -> {
                o.writeVarInt(c.cx());
                o.writeVarInt(c.cz());
                o.writeByte(c.level());
                o.writeByte(c.kind());
                o.writeByte(c.open());
                o.writeByte(c.joined());
                o.writeByte(c.up());
                o.writeVarInt(c.zone());
                o.writeVarInt(c.place() + 1);
                o.writeByte(c.gate());
                o.writeUtf(c.gateZone());
                o.writeBoolean(c.fresh());
                o.writeBoolean(c.marked());
            });
        }

        static Data read(FriendlyByteBuf b) {
            return new Data(b.readBoolean(), b.readBlockPos(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readLong(), b.readVarInt(),
                    b.readList(o -> new Zone(o.readUtf(), o.readInt(), o.readInt())),
                    b.readList(o -> new Place(o.readUtf(), o.readVarInt(), o.readList(FriendlyByteBuf::readUtf), o.readList(Thing::read))),
                    b.readList(o -> new Cell(o.readVarInt(), o.readVarInt(), o.readByte(), o.readByte(), o.readByte(), o.readByte(), o.readByte(),
                            o.readVarInt(), o.readVarInt() - 1, o.readByte(), o.readUtf(), o.readBoolean(), o.readBoolean())));
        }
    }

    /** Where a player is: a client only knows of those near it. */
    record Mate(UUID id, String name, float x, float y, float z, boolean down) {}

    record Mates(List<Mate> list) {
        void write(FriendlyByteBuf b) {
            b.writeCollection(list, (o, m) -> {
                o.writeUUID(m.id());
                o.writeUtf(m.name());
                o.writeFloat(m.x());
                o.writeFloat(m.y());
                o.writeFloat(m.z());
                o.writeBoolean(m.down());
            });
        }

        static Mates read(FriendlyByteBuf b) {
            return new Mates(b.readList(o -> new Mate(o.readUUID(), o.readUtf(), o.readFloat(), o.readFloat(), o.readFloat(), o.readBoolean())));
        }
    }

    private static boolean matesSent;
    private static final Map<UUID, Data> SENT = new HashMap<>();

    /** They have just joined, and know nothing. */
    static void forget(ServerPlayer p) {
        SENT.remove(p.getUUID());
    }

    static void clear() {
        SENT.clear();
        SEEN_THERE.clear();
    }

    /** What is said of a place on the map, kept with the run from the moment it drifts in. */
    static void note(GameState gs, String name, String... lines) {
        List<String> l = new ArrayList<>();
        for (String s : lines) if (s != null && !s.isBlank()) l.add(s.trim());
        gs.placeNotes.put(name, l);
        gs.setDirty();
    }

    static void tick(ServerLevel level, GameState gs) {
        long now = level.getGameTime();
        if (now % 10 != 0) return;
        List<ServerPlayer> all = level.getServer().getPlayerList().getPlayers();
        if (all.isEmpty()) return;
        if (all.size() == 1 && matesSent) {
            matesSent = false;
            Net.sendMates(all.get(0), new Mates(List.of()));
        }
        if (all.size() > 1) {
            matesSent = true;
            List<Mate> l = new ArrayList<>();
            for (ServerPlayer p : all) {
                GameState.RunPlayer rp = gs.players.get(p.getUUID());
                // Down, they are a spectator, floating about: what matters is where their marker stands.
                boolean down = rp != null && rp.downed;
                if (p.isSpectator() && !down || p.serverLevel() != level) continue;
                net.minecraft.world.phys.Vec3 at = down ? net.minecraft.world.phys.Vec3.atBottomCenterOf(rp.downPos) : p.position();
                l.add(new Mate(p.getUUID(), p.getGameProfile().getName(), (float) at.x, (float) at.y, (float) at.z, down));
            }
            Mates m = new Mates(l);
            for (ServerPlayer p : all) Net.sendMates(p, m);
        }
        if (now % 20 != 0) return;
        for (ServerPlayer p : all) if (p.serverLevel() == level && !p.isSpectator() && p.onGround()) visit(gs, p);
        Data d = gather(level, gs);
        for (ServerPlayer p : all) if (!d.equals(SENT.put(p.getUUID(), d))) Net.sendMap(p, d);
    }

    /** Somebody stands there: it is not new any more, nor is the rest of the same place. */
    private static void visit(GameState gs, ServerPlayer p) {
        Tile t = Grid.tileAt(gs, p.getX(), p.getY(), p.getZ());
        if (t == null || !t.fresh) return;
        double cell = Grid.cell();
        if (Math.abs((p.getX() - gs.origin.getX()) / cell - t.cx) > 0.5 || Math.abs((p.getZ() - gs.origin.getZ()) / cell - t.cz) > 0.5) return;
        t.fresh = false;
        if (!t.island.isEmpty()) for (Tile o : gs.tiles) if (o.island.equals(t.island)) o.fresh = false;
        gs.setDirty();
    }

    private static int kind(Tile t) {
        return switch (t.kind) {
            case "home" -> HOME;
            case "room" -> ROOM;
            case "annex" -> ANNEX;
            case "site" -> SITE;
            case "structure" -> STRUCTURE;
            default -> ROAD;
        };
    }

    static Data gather(ServerLevel level, GameState gs) {
        if (!gs.initialized || !gs.grid || gs.tiles.isEmpty()) return Data.NONE;
        Devour coil = Devour.get(level);
        boolean hunting = coil.run == gs.run && !coil.marked.isEmpty();
        List<Zone> zones = new ArrayList<>();
        Map<String, Integer> zoneAt = new HashMap<>();
        Map<String, Integer> placeAt = new LinkedHashMap<>();
        List<Cell> cells = new ArrayList<>();
        for (Tile t : gs.tiles) {
            int z = zoneAt.computeIfAbsent(t.in, k -> {
                String n = ZoneBanner.zoneName(k);
                int[] two = colours(k, n);
                zones.add(new Zone(n, two[0], two[1]));
                return zones.size() - 1;
            });
            int kind = kind(t);
            String name = kind == HOME ? "Home" : kind == ROAD ? "" : t.island;
            int place = name.isEmpty() ? -1 : placeAt.computeIfAbsent(name, k -> placeAt.size());
            boolean locked = t.gate >= 0 && !t.opened;
            cells.add(new Cell(t.cx, t.cz, t.level, kind, t.open, t.joined, t.up, z, place, locked ? t.gate : -1, locked ? t.zone : "",
                    t.fresh && kind != HOME, hunting && coil.marked.contains(t.cx + "," + t.cz + "," + t.level)));
        }
        List<Place> places = new ArrayList<>();
        for (String n : placeAt.keySet()) places.add(place(level, gs, n));
        return new Data(true, gs.origin, Grid.cell(), Grid.arm(), Grid.levelHeight(), gs.keys, hunting ? coil.biteAt : -1, gs.run, zones, places, cells);
    }

    /** What the machines and the two wanderers there are. */
    private static int standing(GameState gs, String name, GameState.Island isl, NbConfig.IslandDef d, List<String> lines, List<Thing> things) {
        int icons = 0;
        List<String> ids = new ArrayList<>();
        for (Map.Entry<BlockPos, String> e : gs.machines.entrySet()) if (under(gs, e.getKey(), name)) ids.add(e.getValue());
        // A run from before 0.107.0 did not write down where they stand: what its islands were dealt, then.
        if (gs.machines.isEmpty() && isl != null && isl.machines && d != null && d.machines != null) ids.addAll(d.machines);
        java.util.Collections.sort(ids);
        NbConfig.Settings s = NbConfig.settings;
        for (String id : ids) {
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl == null || !ForgeRegistries.ITEMS.containsKey(rl)) continue;
            ItemStack st = new ItemStack(ForgeRegistries.ITEMS.getValue(rl));
            String k = rl.getPath(), about = Machines.about(k);
            NbConfig.PerkDef perk = k.startsWith("perk_") ? s.perks.get(k.substring(5)) : null;
            NbConfig.UpgradeDef star = k.startsWith("relic_") ? s.metaUpgrades.get(k.substring(6)) : null;
            things.add(thing(MACHINE, st, st.getHoverName().getString(), perk != null ? perk.cost : k.equals("hen_house") ? s.henCost : -1,
                    perk != null ? perk.desc : star != null ? star.desc + " Paid in stars, yours for good." : about));
            icons |= star != null ? STARS : MACHINES;
        }
        if (gs.box != null && under(gs, gs.box, name)) {
            icons |= BOX;
            lines.add("The Mystery Box is here.");
            things.add(thing(WANDERER, new ItemStack(ModContent.MYSTERY_BOX.get()), "Mystery Box", s.mysteryCrateCost, "A gun at random, in trade for the one in your hand. It wanders from island to island."));
        }
        for (BlockPos p : gs.lamps) if (under(gs, p, name)) {
            things.add(thing(MACHINE, new ItemStack(ModContent.HALLOW_LAMP.get()), "Hallow Lamp", -1, "No monster appears within " + (int) s.lampRadius + " blocks of it. Break it to move it."));
        }
        if (gs.cache != null && under(gs, gs.cache, name)) {
            icons |= CACHE;
            lines.add(gs.roundActive ? "The Ammo Cache is here, and open." : "The Ammo Cache is here. At nightfall it moves on.");
            things.add(thing(WANDERER, new ItemStack(ModContent.AMMO_CACHE.get()), "Ammo Cache", 0, "Fills every gun you carry, once a night. Shut by day; at nightfall it moves to another island and opens."));
        }
        return icons;
    }

    private static Place place(ServerLevel level, GameState gs, String name) {
        List<Thing> things = new ArrayList<>();
        List<String> lines = new ArrayList<>();
        if (name.equals("Home")) {
            lines.add("The one block.");
            int icons = standing(gs, name, null, null, lines, things);
            icons |= found(level, gs, name, lines, things);
            return new Place(name, icons, lines, things);
        }
        int icons = 0;
        GameState.Island isl = null;
        for (GameState.Island i : gs.islands) if (i.name.equals(name)) isl = i;
        NbConfig.IslandDef d = isl == null ? null : Islands.def(name);
        List<String> notes = gs.placeNotes.get(name);
        if (notes != null) {
            lines.addAll(notes);
            for (String s : notes) {
                if (gs.machines.isEmpty() && (s.startsWith("Machines:") || s.endsWith(" stands there."))) icons |= MACHINES;
            }
        } else if (d != null && !d.desc.isBlank()) lines.add(d.desc);     // here since before the map was
        if (isl != null && (d == null || d.stall)) icons |= SHOP;
        if (name.toLowerCase(Locale.ROOT).contains("star isle")) icons = icons & ~MACHINES | STARS;
        if (isl != null && isl.nest == Islands.NEST_ASLEEP) lines.add("Something is asleep on it.");
        if (isl != null && isl.nest == Islands.NEST_AWAKE) lines.add("Its monsters are awake!");
        if (isl != null && (isl.nest == Islands.NEST_ASLEEP || isl.nest == Islands.NEST_AWAKE)) icons |= NEST;
        List<String> guns = new ArrayList<>();
        List<NbConfig.WeaponDef> sold = new ArrayList<>();
        for (Map.Entry<BlockPos, String> e : gs.boards.entrySet()) {
            if (!under(gs, e.getKey(), name)) continue;
            NbConfig.WeaponDef w = Weapons.byId(e.getValue());
            if (w != null) sold.add(w);
            guns.add(w == null ? e.getValue() : w.name + " (" + w.buyCost + ")");
        }
        if (!guns.isEmpty()) {
            java.util.Collections.sort(guns);
            lines.removeIf(s -> s.contains("Guns on the wall:"));
            lines.add("Guns: " + String.join(", ", guns));
            icons |= GUNS;
        }
        sold.sort(java.util.Comparator.comparingInt(w -> w.buyCost));
        for (NbConfig.WeaponDef w : sold) {
            ItemStack st = Weapons.create(w);
            if (!st.isEmpty()) things.add(thing(GUN, st, w.name, w.buyCost, "On the wall. Ammo for it is sold there too."));
        }
        icons |= standing(gs, name, isl, isl == null ? null : Islands.dressed(level, gs, name), lines, things);
        icons |= found(level, gs, name, lines, things);
        if (isl != null && d != null && d.stall && d.shop != null) for (NbConfig.ShopEntry e : d.shop) {
            if (e == null || Game.votes() && "nightblock:moon_amulet".equals(e.item)) continue;
            ItemStack st = Menus.shopIcon(e);
            if (!st.isEmpty()) things.add(thing(STOCK, st, st.getCount() > 1 ? e.name + " x" + st.getCount() : e.name, e.cost, Menus.uncounted(e)));
        }
        GameState.Structure st = Structures.byName(gs, name);
        if (st != null) {
            if (st.state != 2) icons |= VAULT;
            lines.add(st.state == 0 ? "Its vault has not been opened." : st.state == 1 ? "Its guardian is out!" : "Cleared.");
        }
        return new Place(name, icons, lines, things);
    }

    /** What the block at a spot was when its chunk was last loaded: the map never loads a chunk to look. */
    private static final Map<Long, Object> SEEN_THERE = new HashMap<>();

    /**
     * 0.190.0: the Cartridge Presses and the source blocks there, so the map can find them. A source block shows as the
     * block it is now; one dug away and growing back, as the last block it was.
     */
    private static int found(ServerLevel level, GameState gs, String name, List<String> lines, List<Thing> things) {
        int icons = 0;
        for (long l : gs.presses) {
            BlockPos at = BlockPos.of(l);
            if (!under(gs, at, name)) continue;
            Object was = SEEN_THERE.get(l);
            if (level.isLoaded(at) && level.getBlockState(at).getBlock() instanceof Press.Machine) SEEN_THERE.put(l, was = Press.metalAt(level, at));
            Press.Metal m = was instanceof Press.Metal k ? k : Press.Metal.COPPER;
            String metal = Character.toUpperCase(m.id.charAt(0)) + m.id.substring(1);
            things.add(new Thing(PRESS_MACHINE, String.valueOf(ForgeRegistries.ITEMS.getKey(m.item)), 1, new CompoundTag(), metal + " Cartridge Press", -1, false,
                    "Hold F at it with a gun in your hands: each stamp takes " + m.one + "s and gives ammo."));
            lines.add("A " + metal.toLowerCase(Locale.ROOT) + " Cartridge Press stands here.");
            icons |= PRESS;
        }
        int sources = 0;
        for (long l : gs.sources) {
            BlockPos at = BlockPos.of(l);
            if (!under(gs, at, name)) continue;
            Object was = SEEN_THERE.get(l);
            if (level.isLoaded(at)) {
                net.minecraft.world.item.Item it = level.getBlockState(at).getBlock().asItem();
                if (it != net.minecraft.world.item.Items.AIR) SEEN_THERE.put(l, was = it);
            }
            ItemStack st = new ItemStack(was instanceof net.minecraft.world.item.Item it ? it : net.minecraft.world.item.Items.COBBLESTONE);
            things.add(thing(SOURCE_BLOCK, st, was == null ? "Source block" : st.getHoverName().getString(), -1, "A source block: dig it, and it grows back."));
            sources++;
            icons |= SOURCE;
        }
        if (sources > 0) lines.add(sources == 1 ? "A source block." : sources + " source blocks.");
        return icons;
    }

    /** Whether that spot is in one of the cells of the place of that name. */
    static boolean under(GameState gs, BlockPos p, String name) {
        double cell = Grid.cell();
        int cx = (int) Math.round((p.getX() - gs.origin.getX()) / cell), cz = (int) Math.round((p.getZ() - gs.origin.getZ()) / cell);
        Tile best = null;
        double near = 0;
        for (Tile t : gs.tiles) {
            if (t.cx != cx || t.cz != cz) continue;
            double dy = Math.abs(gs.origin.getY() + t.level * Grid.levelHeight() - p.getY());
            if (best != null && dy >= near) continue;
            best = t;
            near = dy;
        }
        return best != null && (best.kind.equals("home") ? name.equals("Home") : name.equals(best.island));
    }

    /** A zone's colour on the map. */
    /**
     * A zone's two map colours (0.126.0), fill and border, the way a strategy map tells dozens of sides apart: the
     * fill is a muted ground colour, the border a contrasting band. zones.json can set either; otherwise the four
     * first zones have pairs chosen for them, and any other zone gets one of {@link #PAIRS} by its name.
     */
    private static int[] colours(String in, String shown) {
        String n = shown.toLowerCase(Locale.ROOT);
        int[] two;
        if (n.contains("old road")) two = new int[]{0x9C8458, 0x7A3A24};        // dusty tan, oxblood
        else if (n.contains("cemetery")) two = new int[]{0x6F6890, 0xDCD6EA};   // grave lilac, bone
        else if (n.contains("garden")) two = new int[]{0x4C8758, 0x9A6CC4};     // moss, nightshade
        else if (n.contains("foundry")) two = new int[]{0xA85A34, 0x86B8D4};    // rust, cold steel
        else if (n.contains("crypt")) two = new int[]{0x5E6874, 0xC0704E};      // slate, terracotta
        else two = PAIRS[Math.floorMod(n.hashCode(), PAIRS.length)].clone();
        for (NbConfig.ZoneDef d : NbConfig.zones) {
            if (d == null || !ZoneBanner.zoneName(d.name).equalsIgnoreCase(shown)) continue;
            two[0] = hex(d.mapFill, two[0]);
            two[1] = hex(d.mapBorder, two[1]);
        }
        return two;
    }

    /**
     * Fill and border pairs for zones not given their own: muted grounds, each with a band that stands off it. No
     * border is gold or near-black, which would read as the "new ground" rim or the plain dark rim round it.
     */
    private static final int[][] PAIRS = {
            {0x5E7F8C, 0xE8D9A8}, {0x8C5E6E, 0x90C0F0}, {0x6E7A4A, 0xD86A4A}, {0x4A5E7A, 0xC8D46A},
            {0x7A6A4A, 0x6AB4C8}, {0x5A4A6E, 0x70D0B0}, {0x4E7468, 0xE07890}, {0x806048, 0xB8E0D0},
            {0x6A6A70, 0xC83A3A}, {0x3E6050, 0xF0E6C8}, {0x7C4E3E, 0x8AD0A0}, {0x56607E, 0xF08AB0},
    };

    private static int hex(String s, int or) {
        if (s == null || s.isBlank()) return or;
        try {
            return Integer.parseInt(s.trim().replace("#", ""), 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return or;
        }
    }
}
