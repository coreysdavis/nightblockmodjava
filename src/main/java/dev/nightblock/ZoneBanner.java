package dev.nightblock;

import dev.nightblock.GameState.Tile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The name of the place you have just walked into, across the middle of the screen (Banner draws it): the zone when
 * you cross into another one ("The Old Road", "The Cemetery"), and a structure's name when you step into its cell
 * ("The Tollkeep"). A place has to hold for a second before it is announced, so that walking along a border does not
 * flicker; coming back out of a structure into the same zone says nothing.
 */
final class ZoneBanner {
    private ZoneBanner() {}

    /** Kind of banner: 0 a zone, 1 a structure. */
    static final int ZONE = 0, STRUCTURE = 1;
    private static final int EVERY = 10, HOLD = 2;

    private static final class Seen {
        String zone, structure = "";
        String wantZone, wantStructure = "";
        int steady;
    }

    private static final Map<UUID, Seen> SEEN = new HashMap<>();

    static void clear() {
        SEEN.clear();
    }

    static void tick(ServerLevel level, GameState gs) {
        if (!NbConfig.settings.zoneBanners || level.getGameTime() % EVERY != 0) return;
        if (!gs.grid || gs.tiles.isEmpty()) return;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) continue;
            Tile t = nearest(gs, p.getX(), p.getZ());
            if (t == null) continue;                              // out over the void: no change
            String zone = zoneName(t.in);
            String structure = t.kind.equals("structure") && inCell(gs, t, p.getX(), p.getZ()) ? t.island : "";
            Seen s = SEEN.computeIfAbsent(p.getUUID(), k -> new Seen());
            if (!zone.equals(s.wantZone) || !structure.equals(s.wantStructure)) {
                s.wantZone = zone;
                s.wantStructure = structure;
                s.steady = 0;
                continue;
            }
            if (++s.steady < HOLD) continue;
            if (!zone.equals(s.zone)) {
                s.zone = zone;
                s.structure = structure;
                Net.sendBanner(p, ZONE, structure.isEmpty() ? zone : structure);
            } else if (!structure.equals(s.structure)) {
                s.structure = structure;
                if (!structure.isEmpty()) Net.sendBanner(p, STRUCTURE, structure);
            }
        }
    }

    /** "the Old Road" -> "The Old Road". */
    static String zoneName(String in) {
        String name = in == null || in.isEmpty() ? (NbConfig.zones.isEmpty() || NbConfig.zones.get(0) == null ? "" : NbConfig.zones.get(0).name) : in;
        return name.isEmpty() ? name : Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    /** The piece of the map nearest that spot, within a cell and a half (as Grid.zoneAt), or null. */
    private static Tile nearest(GameState gs, double x, double z) {
        double cell = Grid.cell(), fx = (x - gs.origin.getX()) / cell, fz = (z - gs.origin.getZ()) / cell;
        Tile best = null;
        double near = 2.25;
        for (Tile t : gs.tiles) {
            double d = (t.cx - fx) * (t.cx - fx) + (t.cz - fz) * (t.cz - fz);
            if (d < near) {
                near = d;
                best = t;
            }
        }
        return best;
    }

    private static boolean inCell(GameState gs, Tile t, double x, double z) {
        double cell = Grid.cell(), fx = (x - gs.origin.getX()) / cell, fz = (z - gs.origin.getZ()) / cell;
        return Math.abs(fx - t.cx) < 0.5 && Math.abs(fz - t.cz) < 0.5;
    }
}
