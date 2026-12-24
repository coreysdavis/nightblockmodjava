package dev.nightblock;

import dev.nightblock.GameState.Tile;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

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
    static final int SHOP = 1, GUNS = 2, MACHINES = 4, STARS = 8, NEST = 16, VAULT = 32, BOX = 64;

    record Zone(String name, int rgb) {}

    /** A named place: one cell of the grid or several. */
    record Place(String name, int icons, List<String> lines) {}

    /** place: which of the places it belongs to (-1: plain road). gate: the side with a locked gate (-1: none), to gateZone. */
    record Cell(int cx, int cz, int level, int kind, int open, int joined, int up, int zone, int place, int gate, String gateZone,
                boolean fresh, boolean marked) {}

    /** open false: there is no map (no run, or a world from before the grid). biteAt: the game time the Coil strikes, -1 when nothing is marked. */
    record Data(boolean open, BlockPos origin, int cell, int arm, int levelHeight, int keys, long biteAt, List<Zone> zones, List<Place> places, List<Cell> cells) {
        static final Data NONE = new Data(false, BlockPos.ZERO, 32, 14, 16, 0, -1, List.of(), List.of(), List.of());

        void write(FriendlyByteBuf b) {
            b.writeBoolean(open);
            b.writeBlockPos(origin);
            b.writeVarInt(cell);
            b.writeVarInt(arm);
            b.writeVarInt(levelHeight);
            b.writeVarInt(keys);
            b.writeLong(biteAt);
            b.writeCollection(zones, (o, z) -> {
                o.writeUtf(z.name());
                o.writeInt(z.rgb());
            });
            b.writeCollection(places, (o, p) -> {
                o.writeUtf(p.name());
                o.writeVarInt(p.icons());
                o.writeCollection(p.lines(), FriendlyByteBuf::writeUtf);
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
            return new Data(b.readBoolean(), b.readBlockPos(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readLong(),
                    b.readList(o -> new Zone(o.readUtf(), o.readInt())),
                    b.readList(o -> new Place(o.readUtf(), o.readVarInt(), o.readList(FriendlyByteBuf::readUtf))),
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
                zones.add(new Zone(n, colour(n)));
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
        for (String n : placeAt.keySet()) places.add(place(gs, n));
        return new Data(true, gs.origin, Grid.cell(), Grid.arm(), Grid.levelHeight(), gs.keys, hunting ? coil.biteAt : -1, zones, places, cells);
    }

    private static Place place(GameState gs, String name) {
        if (name.equals("Home")) {
            boolean box = gs.box != null && under(gs, gs.box, "Home");
            return new Place(name, box ? BOX : 0, box ? List.of("The one block.", "The Mystery Box is here.") : List.of("The one block."));
        }
        int icons = 0;
        List<String> lines = new ArrayList<>();
        GameState.Island isl = null;
        for (GameState.Island i : gs.islands) if (i.name.equals(name)) isl = i;
        NbConfig.IslandDef d = isl == null ? null : Islands.def(name);
        List<String> notes = gs.placeNotes.get(name);
        if (notes != null) {
            lines.addAll(notes);
            for (String s : notes) {
                if (s.startsWith("Machines:") || s.endsWith(" stands there.")) icons |= MACHINES;
            }
        } else if (d != null && !d.desc.isBlank()) lines.add(d.desc);     // here since before the map was
        if (isl != null && (d == null || d.stall)) icons |= SHOP;
        if (name.toLowerCase(Locale.ROOT).contains("star isle")) icons = icons & ~MACHINES | STARS;
        if (isl != null && isl.nest == Islands.NEST_ASLEEP) lines.add("Something is asleep on it.");
        if (isl != null && isl.nest == Islands.NEST_AWAKE) lines.add("Its monsters are awake!");
        if (isl != null && (isl.nest == Islands.NEST_ASLEEP || isl.nest == Islands.NEST_AWAKE)) icons |= NEST;
        List<String> guns = new ArrayList<>();
        for (Map.Entry<BlockPos, String> e : gs.boards.entrySet()) {
            if (!under(gs, e.getKey(), name)) continue;
            NbConfig.WeaponDef w = Weapons.byId(e.getValue());
            guns.add(w == null ? e.getValue() : w.name + " (" + w.buyCost + ")");
        }
        if (!guns.isEmpty()) {
            java.util.Collections.sort(guns);
            lines.removeIf(s -> s.contains("Guns on the wall:"));
            lines.add("Guns: " + String.join(", ", guns));
            icons |= GUNS;
        }
        if (gs.box != null && under(gs, gs.box, name)) {
            icons |= BOX;
            lines.add("The Mystery Box is here.");
        }
        GameState.Structure st = Structures.byName(gs, name);
        if (st != null) {
            if (st.state != 2) icons |= VAULT;
            lines.add(st.state == 0 ? "Its vault has not been opened." : st.state == 1 ? "Its guardian is out!" : "Cleared.");
        }
        return new Place(name, icons, lines);
    }

    /** Whether that spot is in one of the cells of the place of that name. */
    private static boolean under(GameState gs, BlockPos p, String name) {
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
    private static int colour(String zone) {
        String n = zone.toLowerCase(Locale.ROOT);
        if (n.contains("old road")) return 0xB89A62;
        if (n.contains("cemetery")) return 0x8F86AE;
        if (n.contains("garden")) return 0x5FA66A;
        if (n.contains("foundry")) return 0xC0653A;
        return java.awt.Color.HSBtoRGB((n.hashCode() & 0xFFFF) / 65535F, 0.4F, 0.72F) & 0xFFFFFF;
    }
}
