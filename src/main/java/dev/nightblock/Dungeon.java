package dev.nightblock;

import dev.nightblock.GameState.Tile;
import dev.nightblock.NbConfig.IslandDef;
import dev.nightblock.NbConfig.StructureDef;
import dev.nightblock.NbConfig.ZoneDef;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * An underground zone (0.173.0; zones.json "underground": the Crypt). Not islands: one sealed dungeon of stone nobody
 * can dig, a level below the gate it hangs from. Every piece fills its whole cell of the map, wall to wall with the
 * next, so whatever arrives joins on: a passage that led nowhere ends in a walled-up arch, and the wall comes down when
 * something is behind it. Two pieces that meet are always joined, so there are ways round.
 *
 * In: down the stairs behind the gate, or through a hole in the roof here and there, with daylight falling through it.
 * On top: a no man's land. Rolling ground of cursed grave earth (CryptBlocks.EARTH), which cannot be dug and eats at
 * whoever stands on it, with the hung, the staked and the caged standing about, tombs, and paths laid by somebody out of
 * their mind: cobble, gravel and trodden earth that is safe to walk on, with the same grave earth under it. A base up
 * there is possible, on the players' own blocks - and those can be clawed away.
 *
 * Heights, from a piece's floor (0, the block walked on): rooms are open from 1 to 6, the stone over them is 7, the roof 8,
 * and the ground on it (Dungeon.land) reaches from 9 to about 18, which is why a piece takes the cell over it too.
 */
final class Dungeon {
    private Dungeon() {}

    static final int ROOM = 6, ROOF = 8, BASE = -2, PASSAGE = 5;
    /** How far the entrance hall reaches to either side of the way through it. */
    private static final int HALL = 7;
    /** One level deeper than roads go. */
    private static final int DEEPEST = -2;
    private static final Direction[] DIR = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    static boolean underground(String zone) {
        ZoneDef z = zone == null || zone.isEmpty() ? null : NbConfig.zone(zone);
        return z != null && z.underground;
    }

    /** Whether this zone grows as a dungeon in this run: not one that had already begun under the open sky (before 0.173.0). */
    static boolean deep(GameState gs, String zone) {
        if (!underground(zone)) return false;
        for (Tile t : gs.tiles) if (t.in.equalsIgnoreCase(zone)) return t.deep;
        return gate(gs, zone) != null;                                             // the Coil had all of it: it begins again
    }

    /** The dungeon piece this place is inside of (under its roof), or null. */
    static Tile inside(GameState gs, double x, double y, double z) {
        if (!gs.grid) return null;
        int cell = Grid.cell(), half = cell / 2;
        for (Tile t : gs.tiles) {
            if (!t.deep) continue;
            BlockPos c = Grid.centre(gs, t.cx, t.cz, t.level);
            double dx = x - c.getX(), dz = z - c.getZ(), dy = y - c.getY();
            if (dx < -half || dx >= cell - half || dz < -half || dz >= cell - half || dy < -7) continue;
            if (dy < ROOF - 0.5 || t.up >= 0 && dy < Grid.levelHeight() + ROOM && stairHouse(t, dx, dz)) return t;
        }
        return null;
    }

    private static boolean stairHouse(Tile t, double dx, double dz) {
        double along = dx * Grid.DX[t.up] + dz * Grid.DZ[t.up], across = t.up % 2 == 0 ? dx : dz;
        return along > 0 && Math.abs(across - 0.5) <= 3;
    }

    // ---------------------------------------------------------------- where the next piece goes

    static boolean free(GameState gs, int cx, int cz, int level) {
        return (cx != 0 || cz != 0) && level >= DEEPEST && Grid.at(gs, cx, cz, level) == null && Grid.at(gs, cx, cz, level + 1) == null
                && !Grid.reserved(gs, cx, cz, level) && !Grid.reserved(gs, cx, cz, level + 1);
    }

    private static boolean way(Tile t, int side) {
        return t.deep && (t.open & (1 << side)) != 0 && t.up != side;
    }

    /** A free cell, and the side it is come into from. from: a piece with no passage that way yet, to be broken through. */
    private record Spot(int cx, int cz, int level, int entry, Tile from) {
        Spot(int cx, int cz, int level, int entry) {
            this(cx, cz, level, entry, null);
        }
    }

    private static List<Spot> spots(ServerLevel level, GameState gs, String zone, Random rng) {
        return spots(level, gs, zone, rng, false);
    }

    /**
     * Free cells that a passage of this zone points at, nearest its heart first, those that close a loop before others.
     * It must never come to a stop, or the zone's structure and its key never come (a run was stuck so in 0.175.0):
     * with breach, a wall of some piece beside an empty free cell is broken through; only when there is none does it
     * build over what players made (where its passages point first, then behind a broken wall).
     */
    private static List<Spot> spots(ServerLevel level, GameState gs, String zone, Random rng, boolean breach) {
        Tile heart = null;
        Map<Long, Spot> found = new HashMap<>();
        Map<Spot, Double> score = new HashMap<>();
        for (Tile t : gs.tiles) {
            if (!t.deep || !t.in.equalsIgnoreCase(zone)) continue;
            if (heart == null) heart = t;
            for (int s = 0; s < 4; s++) {
                if (!way(t, s)) continue;
                int cx = t.cx + Grid.DX[s], cz = t.cz + Grid.DZ[s];
                if (!free(gs, cx, cz, t.level)) continue;
                long k = ((long) cx << 32) ^ (cz & 0xffffffffL);
                Spot had = found.get(k);
                if (had != null) {
                    score.merge(had, -1.5, Double::sum);
                    continue;
                }
                Spot n = new Spot(cx, cz, t.level, (s + 2) & 3);
                found.put(k, n);
                score.put(n, Math.abs(cx - heart.cx) + Math.abs(cz - heart.cz) + rng.nextDouble() * 2.5);
            }
        }
        List<Spot> all = new ArrayList<>(found.values());
        all.sort((a, b) -> Double.compare(score.get(a), score.get(b)));
        // Never where players have built something: its stone would take the place of it.
        List<Spot> out = new ArrayList<>(all);
        out.removeIf(s -> !clear(level, Grid.centre(gs, s.cx, s.cz, s.level)));
        if (!out.isEmpty()) return out;
        // Stuck: first a wall broken through into an empty cell, and only then over what players built (the passages'
        // own cells before a broken wall's).
        List<Spot> walls = breach && heart != null ? breaches(gs, zone, heart, rng) : List.of();
        List<Spot> emptyWalls = new ArrayList<>(walls);
        emptyWalls.removeIf(s -> !clear(level, Grid.centre(gs, s.cx, s.cz, s.level)));
        if (!emptyWalls.isEmpty()) {
            Nightblock.LOG.warn("Nightblock: no passage of {} leads anywhere free; a wall is broken through at {}", zone, emptyWalls.get(0));
            return emptyWalls;
        }
        List<Spot> last = new ArrayList<>(all);
        last.addAll(walls);
        if (!last.isEmpty()) Nightblock.LOG.warn("Nightblock: everywhere {} could grow is built over; it grows at {} all the same", zone, last.get(0));
        return last;
    }

    /** Free cells beside the zone's pieces on a side with no passage yet; plain passages first, the stairs last. */
    private static List<Spot> breaches(GameState gs, String zone, Tile heart, Random rng) {
        List<Spot> out = new ArrayList<>();
        Map<Spot, Double> score = new HashMap<>();
        for (Tile t : gs.tiles) {
            if (!t.deep || !t.in.equalsIgnoreCase(zone) || t.kind.equals("room") || t.kind.equals("structure")) continue;
            for (int s = 0; s < 4; s++) {
                if ((t.open & (1 << s)) != 0 || t.up == s) continue;
                int cx = t.cx + Grid.DX[s], cz = t.cz + Grid.DZ[s];
                if (!free(gs, cx, cz, t.level)) continue;
                Spot n = new Spot(cx, cz, t.level, (s + 2) & 3, t);
                out.add(n);
                score.put(n, (t.kind.equals("stairs") ? 100 : 0) + Math.abs(cx - heart.cx) + Math.abs(cz - heart.cz) + rng.nextDouble() * 2.5);
            }
        }
        out.sort((a, b) -> Double.compare(score.get(a), score.get(b)));
        return out;
    }

    /** A passage hewn out of a piece that had none on that side, from its edge in to where it is open already. */
    private static void breakThrough(ServerLevel level, GameState gs, Tile t, int side) {
        t.open |= 1 << side;
        t.joined |= 1 << side;
        gs.setDirty();
        BlockPos c = Grid.centre(gs, t.cx, t.cz, t.level);
        BlockState floor = CryptBlocks.FLAGSTONE.get().defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        for (int u = edge(side); u >= 1; u--) {
            boolean open = true;
            for (int a = -2; a <= 2; a++) for (int h = 1; h <= height(a); h++) if (!level.getBlockState(at(c, side, u, a, h)).isAir()) open = false;
            if (open && u < edge(side) - 1) break;
            for (int a = -2; a <= 2; a++) {
                for (int h = 1; h <= height(a); h++) level.setBlock(at(c, side, u, a, h), air, 3);
                BlockPos f = at(c, side, u, a, 0);
                if (level.getBlockState(f).isAir()) level.setBlock(f, floor, 3);
            }
        }
    }

    /** No more than a stray block or two of the players' in the way, from under its floor to over the ground on its roof. */
    private static boolean clear(ServerLevel level, BlockPos c) {
        int half = Grid.cell() / 2, theirs = 0, other = 0;
        GameState gs = GameState.get(level);
        for (long k : gs.placedBlocks) {
            int x = BlockPos.getX(k) - c.getX(), y = BlockPos.getY(k) - c.getY(), z = BlockPos.getZ(k) - c.getZ();
            if (x >= -half && x < half && z >= -half && z < half && y >= BASE - 3 && y <= HIGH && ++theirs > 8) return false;
        }
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-half, BASE, -half), c.offset(Grid.cell() - half - 1, ROOF, Grid.cell() - half - 1))) {
            BlockState st = level.getBlockState(p);
            if (!st.isAir() && !spill(st) && ++other > 12) return false;
        }
        return true;
    }

    private static Tile tile(GameState gs, String zone, String kind, int cx, int cz, int level) {
        Tile t = new Tile();
        t.kind = kind;
        t.cx = cx;
        t.cz = cz;
        t.level = level;
        t.in = zone;
        t.deep = true;
        return t;
    }

    /** The sides on which a neighbour already has a passage running up to this cell. */
    private static int met(GameState gs, Tile t) {
        int out = 0;
        for (int s = 0; s < 4; s++) {
            Tile n = Grid.at(gs, t.cx + Grid.DX[s], t.cz + Grid.DZ[s], t.level);
            if (n != null && n.level == t.level && way(n, (s + 2) & 3)) out |= 1 << s;
        }
        return out;
    }

    /** Nobody is left inside the stone of a piece that arrived where they were: they are set down in the middle of it. */
    private static void free(ServerLevel level, GameState gs, Tile t) {
        BlockPos c = Grid.centre(gs, t.cx, t.cz, t.level);
        int half = Grid.cell() / 2;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || Math.abs(p.getX() - c.getX()) > half + 1 || Math.abs(p.getZ() - c.getZ()) > half + 1
                    || p.getY() < c.getY() + BASE - 2 || p.getY() > c.getY() + HIGH || level.noCollision(p)) continue;
            BlockPos to = null;
            for (BlockPos q : BlockPos.withinManhattan(c.above(), 8, 1, 8)) if (stands(level, q)) {
                to = q.immutable();
                break;
            }
            if (to != null) p.teleportTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
        }
    }

    /** Joins a new piece to those that already pointed at it: their walls come down. */
    private static void join(ServerLevel level, GameState gs, Tile t) {
        free(level, gs, t);
        for (int s = 0; s < 4; s++) {
            if ((t.joined & (1 << s)) == 0) continue;
            Tile n = Grid.at(gs, t.cx + Grid.DX[s], t.cz + Grid.DZ[s], t.level);
            if (n == null) continue;
            int o = (s + 2) & 3;
            n.joined |= 1 << o;
            BlockPos c = Grid.centre(gs, n.cx, n.cz, n.level);
            for (int a = -2; a <= 2; a++) for (int h = 1; h <= height(a); h++) level.setBlock(at(c, o, edge(o), a, h), Blocks.AIR.defaultBlockState(), 3);
            BlockPos m = at(c, o, edge(o), 0, 2);
            level.playSound(null, m, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 3.0F, 0.5F);
            level.playSound(null, m, SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 3.0F, 0.5F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, CryptBlocks.STONE.get().defaultBlockState()), m.getX() + 0.5, m.getY() + 0.5, m.getZ() + 0.5, 80, 1.2, 1.2, 1.2, 0.05);
        }
    }

    // ---------------------------------------------------------------- what arrives

    /** The way in, in the cell behind the gate that was opened, and the first few passages at its foot. False: no room for it. */
    static boolean enter(ServerLevel level, GameState gs, Tile gate, String zone, Random rng) {
        if (!stairs(level, gs, gate, zone, rng)) {
            Nightblock.LOG.warn("Nightblock: no room under the gate to {} for its stairs; it comes in the open instead", zone);
            return false;
        }
        Tile first = null;
        for (int i = 0; i < 4; i++) {
            Tile p = piece(level, gs, zone, i == 0, new Random(rng.nextLong()));
            if (i == 0) first = p;
        }
        if (first != null && NbConfig.settings.sourceBlocks) Structures.source(level, gs, Grid.centre(gs, first.cx, first.cz, first.level).above());
        return true;
    }

    /** The gate that leads down to this zone, if it still stands. */
    private static Tile gate(GameState gs, String zone) {
        for (Tile t : gs.tiles) if (t.gate >= 0 && t.opened && t.zone.equalsIgnoreCase(zone)) return t;
        return null;
    }

    /** The Coil ate the way in: there is a new one before anything else grows. */
    private static void mend(ServerLevel level, GameState gs, String zone, Random rng) {
        for (Tile t : gs.tiles) if (t.deep && t.up >= 0 && t.in.equalsIgnoreCase(zone)) return;
        Tile gate = gate(gs, zone);
        if (gate == null) return;
        boolean gone = true;
        for (Tile t : gs.tiles) if (t.deep && t.in.equalsIgnoreCase(zone)) gone = false;
        if (gone ? enter(level, gs, gate, zone, rng) : stairs(level, gs, gate, zone, rng)) Nightblock.LOG.info("Nightblock: a new stair down to {}", zone);
    }

    /** For /nb debug dungeon bend: the next stairs have their passage go to a side, as when there is no room straight on. */
    static boolean bend;

    private static boolean stairs(ServerLevel level, GameState gs, Tile gate, String zone, Random rng) {
        int s = gate.gate, cx = gate.cx + Grid.DX[s], cz = gate.cz + Grid.DZ[s], lv = Grid.exitLevel(gate, s) - 1;
        if (!free(gs, cx, cz, lv)) return false;
        Tile t = tile(gs, zone, "stairs", cx, cz, lv);
        t.up = (s + 2) & 3;
        // Where its passage goes: straight on, or to a side if that is where there is room, never to a dead end.
        int met = met(gs, t), out = s;
        for (int d : new int[]{(s + 3) & 3, (s + 1) & 3, s})
            if ((met & 1 << d) != 0 || (met & 1 << out) == 0 && !(bend && d == s) && free(gs, cx + Grid.DX[d], cz + Grid.DZ[d], lv)) out = d;
        t.open = (1 << t.up) | (1 << out);
        t.joined = met & (1 << out);
        gs.tiles.add(t);
        gs.setDirty();
        Devour.purgeNear(level, gs, Grid.centre(gs, cx, cz, lv), Grid.cell() / 2);
        entrance(level, gs, t, out, rng);
        land(level, gs, t, 0, rng);
        join(level, gs, t);
        return true;
    }

    /** More of it: two passages a time. */
    static Tile passage(ServerLevel level, GameState gs, String zone, Random rng, boolean announce) {
        mend(level, gs, zone, rng);
        Tile a = piece(level, gs, zone, false, new Random(rng.nextLong())), b = a == null ? null : piece(level, gs, zone, false, new Random(rng.nextLong()));
        if (a == null) {
            Nightblock.LOG.warn("Nightblock: nowhere left for {} to grow", zone);
            Devour.noRoom(level, gs);
        } else if (announce) grown(level, zone);
        return b != null ? b : a;
    }

    private static void grown(ServerLevel level, String zone) {
        String name = ZoneBanner.zoneName(zone);
        Notices.all(level, Notices.card(Items.CANDLE, ChatFormatting.AQUA, name + " goes on", "A wall has come down.",
                "Stone grinds somewhere below. " + name + " goes on further than it did: a walled-up passage is open.").map());
    }

    private static Tile piece(ServerLevel level, GameState gs, String zone, boolean first, Random rng) {
        Map<String, Integer> before = Grid.room(gs);
        for (Spot s : spots(level, gs, zone, rng, true)) {
            Tile t = tile(gs, zone, "hall", s.cx, s.cz, s.level);
            int had = s.from == null ? 0 : s.from.open;
            if (s.from != null) s.from.open |= 1 << ((s.entry + 2) & 3);           // so that met() sees the way it will have
            t.joined = met(gs, t);
            t.open = t.joined;
            List<Integer> more = new ArrayList<>();
            for (int d = 0; d < 4; d++) if ((t.open & (1 << d)) == 0 && free(gs, t.cx + Grid.DX[d], t.cz + Grid.DZ[d], t.level)) more.add(d);
            Collections.shuffle(more, rng);
            int want = first ? 3 : Math.max(waysOn(gs, zone) < 5 ? 2 : 1, rng.nextInt(3));
            for (int i = 0; i < Math.min(want, more.size()); i++) t.open |= 1 << more.get(i);
            int n = Integer.bitCount(t.open);
            t.kind = n >= 4 ? "cross" : n == 3 ? "tee" : (t.open & 5) == 5 || (t.open & 10) == 10 ? "hall" : "elbow";
            gs.tiles.add(t);
            if (Grid.starves(before, gs)) {
                gs.tiles.remove(t);
                if (s.from != null) s.from.open = had;
                continue;
            }
            gs.setDirty();
            if (s.from != null) breakThrough(level, gs, s.from, (s.entry + 2) & 3);
            Devour.purgeNear(level, gs, Grid.centre(gs, t.cx, t.cz, t.level), Grid.cell() / 2);
            boolean hole = passages(level, gs, t, first, rng);
            land(level, gs, t, hole ? 3 : 0, rng);
            join(level, gs, t);
            return t;
        }
        return null;
    }

    private static int waysOn(GameState gs, String zone) {
        int n = 0;
        for (Tile t : gs.tiles) if (t.deep && t.in.equalsIgnoreCase(zone)) for (int s = 0; s < 4; s++)
            if (way(t, s) && free(gs, t.cx + Grid.DX[s], t.cz + Grid.DZ[s], t.level)) n++;
        return n;
    }

    /** One of the zone's islands, down here a chamber: a shop at its back wall, facing the way in. */
    static boolean room(ServerLevel level, GameState gs, String zone, IslandDef d, Random rng) {
        mend(level, gs, zone, rng);
        if (waysOn(gs, zone) < 3) piece(level, gs, zone, false, new Random(rng.nextLong()));
        Map<String, Integer> before = Grid.room(gs);
        for (Spot s : spots(level, gs, zone, rng)) {
            if (waysOn(gs, zone) < 2) break;                                       // it waits for more passage
            Tile t = tile(gs, zone, "room", s.cx, s.cz, s.level);
            t.island = d.name;
            t.open = 1 << s.entry;
            // Other passages that meet it come in at its sides; the back wall is the shop's.
            t.joined = met(gs, t) & ~(1 << ((s.entry + 2) & 3)) | t.open;
            t.open = t.joined;
            gs.tiles.add(t);
            if (Grid.starves(before, gs)) {
                gs.tiles.remove(t);
                continue;
            }
            gs.setDirty();
            BlockPos c = Grid.centre(gs, t.cx, t.cz, t.level);
            Devour.purgeNear(level, gs, c, Grid.cell() / 2);
            Mass m = new Mass(rng);
            m.chamber(8);
            for (int q = 0; q < 4; q++) if ((t.open & (1 << q)) != 0) m.arm(q, true);
            m.place(level, c);
            Direction front = DIR[s.entry], back = front.getOpposite(), right = front.getClockWise();
            pillars(level, c, 5);
            Islands.chamber(level, gs, d, c, c.above().relative(back, 6), front);
            for (int k = -1; k <= 1; k += 2) {
                light(level, c.offset(right.getStepX() * 3 * k, 1, right.getStepZ() * 3 * k).relative(back, 7), "candle_cluster", front);
                Props.placeBig(level, c.above().relative(right, 7 * k).relative(front, 3), "ossuary_wall", k > 0 ? right.getOpposite() : right);
                prop(level, c.above().relative(right, 7 * k).relative(back, 4), Props.CRYPT[rng.nextInt(4)], k > 0 ? right.getOpposite() : right);
            }
            land(level, gs, t, 0, rng);
            join(level, gs, t);
            return true;
        }
        piece(level, gs, zone, false, new Random(rng.nextLong()));
        return false;
    }

    /** The zone's structure: a great chamber with the old crypt standing in it, and its undercroft below that again. */
    static boolean structure(ServerLevel level, GameState gs, String zone, StructureDef sd, Random rng) {
        mend(level, gs, zone, rng);
        if (waysOn(gs, zone) < 3) piece(level, gs, zone, false, new Random(rng.nextLong()));
        Map<String, Integer> before = Grid.room(gs);
        List<Spot> spots = spots(level, gs, zone, rng);
        Collections.reverse(spots);                                                // as far in as it goes
        spots.sort((a, b) -> Boolean.compare(!clear(level, Grid.centre(gs, a.cx, a.cz, a.level)), !clear(level, Grid.centre(gs, b.cx, b.cz, b.level))));
        for (Spot s : spots) {
            Tile t = tile(gs, zone, "structure", s.cx, s.cz, s.level);
            t.island = sd.name;
            t.open = t.joined = 1 << s.entry;
            gs.tiles.add(t);
            if (Grid.starves(before, gs)) {
                gs.tiles.remove(t);
                continue;
            }
            gs.setDirty();
            BlockPos c = Grid.centre(gs, t.cx, t.cz, t.level);
            Devour.purgeNear(level, gs, c, Grid.cell() / 2);
            Mass m = new Mass(rng);
            m.chamber(9);
            m.arm(s.entry, true);
            m.place(level, c);
            Structures.build(level, gs, sd, zone, c, s.entry, rng);
            seal(level, c);
            land(level, gs, t, 7, rng);
            join(level, gs, t);
            WorldMap.note(gs, sd.name, sd.desc, "", NbConfig.settings.wonderEngineInVaults ? "An Eclipse Nexus waits in its vault." : "");
            Notices.all(level, Notices.card(Items.SKELETON_SKULL, ChatFormatting.GOLD, sd.name, sd.desc, "A wall has come down before " + sd.name + ". " + sd.desc).map());
            return true;
        }
        return false;
    }

    /** What the structure put into the floor and the roof out of ordinary stone becomes the crypt's: no way to dig out through it. */
    private static void seal(ServerLevel level, BlockPos c) {
        int half = Grid.cell() / 2;
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-half, -8, -half), c.offset(Grid.cell() - half - 1, 11, Grid.cell() - half - 1))) {
            int h = p.getY() - c.getY();
            if (h >= 1 && h < ROOM + 1) continue;
            BlockState st = level.getBlockState(p);
            if (st.isAir() || st.hasBlockEntity() || st.getDestroySpeed(level, p) < 0 || !st.isCollisionShapeFullBlock(level, p)) continue;
            level.setBlock(p, (h == 0 ? CryptBlocks.FLAGSTONE : CryptBlocks.STONE).get().defaultBlockState(), 2);
        }
    }

    // ---------------------------------------------------------------- the land on top

    /** The highest the ground on the roof gets, from a piece's floor, and what stands on it. */
    private static final int HIGH = 26;
    private static final Block[] BODY = {Blocks.SOUL_SOIL, Blocks.SOUL_SOIL, Blocks.SOUL_SOIL, Blocks.DEEPSLATE, Blocks.TUFF};

    /** What a piece spills over its edge into the empty cell beside it: gone again when something grows there. */
    private static boolean spill(BlockState st) {
        if (st.is(CryptBlocks.EARTH.get()) || st.is(CryptBlocks.STONE.get())) return true;
        for (Block b : BODY) if (st.is(b)) return true;
        return false;
    }

    /** Smooth noise, -1 to 1, the same for the whole run wherever it is asked, so that the land runs on from piece to piece. */
    private static double noise(long seed, double x, double z) {
        int x0 = Mth.floor(x), z0 = Mth.floor(z);
        double fx = x - x0, fz = z - z0;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        return Mth.lerp(fz, Mth.lerp(fx, dot(seed, x0, z0), dot(seed, x0 + 1, z0)), Mth.lerp(fx, dot(seed, x0, z0 + 1), dot(seed, x0 + 1, z0 + 1)));
    }

    private static double dot(long seed, int x, int z) {
        long h = seed + x * 0x9E3779B97F4A7C15L + z * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return ((h ^ h >>> 31) >>> 11) * 0x1.0p-52 - 1;
    }

    /** How high the ground is there, from the pieces' floor: 9 to 18, hills some twenty blocks across with lumps on them. */
    private static double hill(long seed, int x, int z) {
        return 13 + 5.2 * noise(seed, x / 15.0, z / 15.0) + 1.4 * noise(seed + 1, x / 6.0, z / 6.0);
    }

    /** 0 off the path, else which paving. It bends back on itself, forks, crosses itself, and stops for no reason. */
    private static Block path(long seed, int x, int z) {
        double wx = x + 5 * noise(seed + 2, x / 7.0, z / 7.0), wz = z + 5 * noise(seed + 3, x / 7.0, z / 7.0);
        boolean on = Math.abs(noise(seed + 4, wx / 13.0, wz / 13.0)) < 0.10 && noise(seed + 5, x / 9.0, z / 9.0) > -0.42
                || Math.abs(noise(seed + 6, wx / 17.0, wz / 17.0)) < 0.065 && noise(seed + 7, x / 8.0, z / 8.0) > -0.1;
        if (!on) return null;
        double k = noise(seed + 8, x / 4.0, z / 4.0) + 0.5 * dot(seed + 9, x, z);
        return k < -0.35 ? Blocks.GRAVEL : k < 0.05 ? Blocks.DIRT_PATH : k < 0.5 ? Blocks.COBBLESTONE : Blocks.MOSSY_COBBLESTONE;
    }

    private static double smooth(double d, double a, double b) {
        double k = Mth.clamp((d - a) / (b - a), 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** A player beside an arriving piece is not to have its edge land on them. */
    private static boolean someone(ServerLevel level, BlockPos p) {
        for (ServerPlayer o : level.players()) if (o.getBoundingBox().inflate(0.3).intersects(new net.minecraft.world.phys.AABB(p))) return true;
        return false;
    }

    /** What is on top of a piece. flat: how far round its middle the roof itself stays bare (a hole, the Undercroft's own roof), 0 for not at all. */
    private static void land(ServerLevel level, GameState gs, Tile t, int flat, Random rng) {
        BlockPos c = Grid.centre(gs, t.cx, t.cz, t.level);
        int cell = Grid.cell(), half = cell / 2, rise = Grid.levelHeight();
        long seed = gs.origin.asLong() * 31 + gs.run;
        BlockState earth = CryptBlocks.EARTH.get().defaultBlockState();
        boolean tomb = flat == 0 && t.up < 0 && rng.nextInt(3) == 0;
        // Sides with nothing of the dungeon beyond them: the ground rolls over the edge and hangs there.
        int bare = 0, shy = 0;                                                     // shy: a road or an island beside it, so not as far
        for (int s = 0; s < 4; s++) {
            int nx = t.cx + Grid.DX[s], nz = t.cz + Grid.DZ[s];
            Tile n = Grid.at(gs, nx, nz, t.level), over = Grid.at(gs, nx, nz, t.level + 1);
            if (n != null && n.deep || over != null && over.deep) continue;
            bare |= 1 << s;
            if (n != null || over != null || t.up == s || Grid.reserved(gs, nx, nz, t.level + 1)) shy |= 1 << s;
        }
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int out = 5;
        List<BlockPos> open = new ArrayList<>();
        for (int x = -half - out; x < cell - half + out; x++) for (int z = -half - out; z < cell - half + out; z++) {
            int ox = x < -half ? -half - x : x > cell - half - 1 ? x - (cell - half - 1) : 0, oz = z < -half ? -half - z : z > cell - half - 1 ? z - (cell - half - 1) : 0;
            boolean within = ox == 0 && oz == 0;
            double far = 9;
            if (!within) {
                if (t.up >= 0 && (t.up % 2 == 0 ? oz : ox) > 0 && Math.abs(t.up % 2 == 0 ? x : z) <= 4) continue;   // not before the door
                int sx = x < 0 ? 3 : 1, sz = z < 0 ? 0 : 2;
                if (ox > 0 && oz > 0 || ox > 0 && (bare & 1 << sx) == 0 || oz > 0 && (bare & 1 << sz) == 0) continue;
                if ((shy & 1 << (ox > 0 ? sx : sz)) != 0) far = 3;
            }
            int wx = c.getX() + x, wz = c.getZ() + z, d = Math.max(ox, oz);
            double h = hill(seed, wx, wz);
            if (flat > 0) h = Mth.lerp(smooth(Math.sqrt(x * x + z * z), flat, flat + 8), ROOF, h);
            if (tomb && within) h = Mth.lerp(smooth(Math.max(Math.abs(x), Math.abs(z)), 4, 10), 11, h);
            if (t.up >= 0) {
                // Round the stair house: up to the road's level at the door, over the house's back further in.
                double along = x * Grid.DX[t.up] + z * Grid.DZ[t.up], across = Math.abs(t.up % 2 == 0 ? x : z);
                h = Mth.lerp(smooth(along, 2, 11), h, rise - smooth(across, 5, 12) * 2);
            }
            double lump = noise(seed + 10, wx / 3.0, wz / 3.0);
            if (!within) {
                double reach = 3 + 1.8 * lump;
                if (d > Math.min(far, reach)) continue;
                h -= d * 1.3;
            }
            int top = (int) Math.round(h), low = within ? ROOF + 1 : BASE - 2 + d * 2 + (int) Math.round(2 * lump);
            if (within && (flat == 0 || Math.sqrt(x * x + z * z) > flat + 8)) top = Math.max(top, ROOF + 1);   // never bare roof in a hollow
            if (within && top < ROOF + 1) {
                open.add(new BlockPos(wx, c.getY() + ROOF, wz));
                if (flat > 0 && Math.sqrt(x * x + z * z) > flat && level.getBlockState(m.set(wx, c.getY() + ROOF, wz)).is(CryptBlocks.STONE.get())) level.setBlock(m, earth, 2 | 16);
                continue;
            }
            // It lies on what is there, never inside it (the stair house, the Undercroft's roof).
            if (within) for (int y = HIGH; y > ROOF; y--) if (!level.getBlockState(m.set(wx, c.getY() + y, wz)).isAir()) {
                low = y + 1;
                break;
            }
            boolean ground = false;
            for (int y = top; y >= low; y--) {
                m.set(wx, c.getY() + y, wz);
                if (!level.getBlockState(m).isAir() || !within && someone(level, m)) continue;
                boolean first = !ground;
                ground = true;
                level.setBlock(m, first || y == ROOF + 1 || within && y == top - 1 ? earth : BODY[Math.floorMod((int) (noise(seed + 11, wx / 2.5 + y, wz / 2.5) * 9), BODY.length)].defaultBlockState(), 2 | 16);
            }
            if (!ground) continue;
            Block paving = within ? path(seed, wx, wz) : null;
            m.set(wx, c.getY() + top + 1, wz);
            if (paving != null && top <= HIGH && level.getBlockState(m).isAir()) {
                m.set(wx, c.getY() + top, wz);
                level.setBlock(m, paving.defaultBlockState(), 2 | 16);
                m.set(wx, c.getY() + top - 1, wz);
                if (top - 1 > ROOF) level.setBlock(m, earth, 2 | 16);
                else level.setBlock(m, earth, 2 | 16);
            } else if (within) open.add(new BlockPos(wx, c.getY() + top, wz));
        }
        if (tomb) tomb(level, c.above(11), rng);
        dead(level, t, open, rng);
    }

    private static final String[] HUNG = {"crucified", "crucified", "crucified", "crucified_inverted", "crucified_inverted", "gibbet_full", "gibbet_full", "gibbet", "pike_row", "pike_row", "hanging_tree"};
    private static final String[] TOMBS = {"mausoleum_front", "sarcophagus", "open_grave", "coffin", "obelisk", "ring_cross", "mourner_statue", "buried_giant_hand", "gargoyle_pillar"};
    private static final String[] STONES = {"headstone_round", "headstone_cross", "headstone_broken", "headstone_leaning", "headstone_leaning", "impaled_corpse", "impaled_corpse", "head_on_pike",
            "grasping_hand", "ribcage", "skull_pile", "briar"};

    /** The dead, on whatever ground is flat enough for them: the hung and the staked, tombs, and stones all facing different ways. */
    private static void dead(ServerLevel level, Tile t, List<BlockPos> ground, Random rng) {
        Collections.shuffle(ground, rng);
        int hung = 3 + rng.nextInt(3), tombs = 1 + rng.nextInt(3), stones = 14 + rng.nextInt(8);
        for (BlockPos g : ground) {
            if (hung + tombs + stones <= 0) return;
            if (!level.getBlockState(g).is(CryptBlocks.EARTH.get())) continue;
            BlockPos p = g.above();
            Direction f = DIR[rng.nextInt(4)];
            if (hung > 0) {
                if (Props.placeBig(level, p, HUNG[rng.nextInt(HUNG.length)], f)) hung--;
            } else if (tombs > 0) {
                if (Props.placeBig(level, p, TOMBS[rng.nextInt(TOMBS.length)], f)) tombs--;
            } else if (prop(level, p, STONES[rng.nextInt(STONES.length)], f)) stones--;
        }
    }

    /** A mausoleum with its door gone: the crypt's own stone, somebody's shelf of bones, and what was buried with them. */
    private static void tomb(ServerLevel level, BlockPos c, Random rng) {
        Direction f = DIR[rng.nextInt(4)], right = f.getClockWise();
        for (int a = -3; a <= 3; a++) for (int b = -3; b <= 3; b++) {
            BlockPos q = c.relative(f, a).relative(right, b);
            boolean wall = Math.max(Math.abs(a), Math.abs(b)) == 2, inner = Math.max(Math.abs(a), Math.abs(b)) < 2, pier = Math.abs(a) == 2 && Math.abs(b) == 2;
            boolean door = a == 2 && b == 0;
            level.setBlock(q, (wall || inner ? CryptBlocks.FLAGSTONE : CryptBlocks.EARTH).get().defaultBlockState(), 2);
            for (int h = 1; h <= 6; h++) {
                Block k = Blocks.AIR;
                if (wall && h <= 4 && !(door && h <= 3)) k = pier || h == 4 ? CryptBlocks.TRIM.get() : rng.nextInt(5) == 0 ? CryptBlocks.DAMP.get() : CryptBlocks.STONE.get();
                if (h == 5 && (wall || inner) && !(inner && rng.nextInt(4) == 0)) k = CryptBlocks.SLAB.get();
                if (door && h == 4) k = CryptBlocks.CARVED.get();
                level.setBlock(q.above(h), k.defaultBlockState(), 2);
            }
        }
        List<NbConfig.Loot> l = new ArrayList<>(List.of(Defaults.loot("minecraft:emerald", 12, 20, 1), Defaults.loot("minecraft:arrow", 8, 16, 1), Defaults.loot("minecraft:golden_apple", 1, 1, 1)));
        Structures.chest(level, c.above().relative(f.getOpposite()), l);
        prop(level, c.above().relative(f.getOpposite()).relative(right), "ossuary_niche", f);
        prop(level, c.above().relative(f.getOpposite()).relative(right.getOpposite()), "candle_stand", f);
    }

    // ---------------------------------------------------------------- the roof

    /** Whose roof that column is under, if any. */
    private static Tile over(GameState gs, double x, double z) {
        int cell = Grid.cell(), half = cell / 2;
        for (Tile t : gs.tiles) {
            if (!t.deep) continue;
            BlockPos c = Grid.centre(gs, t.cx, t.cz, t.level);
            if (x >= c.getX() - half && x < c.getX() + cell - half && z >= c.getZ() - half && z < c.getZ() + cell - half) return t;
        }
        return null;
    }

    /** Whether monsters should keep off that column of roof: 1 yes (nobody is up there), 0 no, -1 it is not roof at all. */
    static int idleRoof(GameState gs, int x, int z, List<ServerPlayer> targets) {
        if (over(gs, x + 0.5, z + 0.5) == null) return -1;
        for (ServerPlayer p : targets)
            if (onTop(gs, p)) return 0;
        return 1;
    }

    /** The grave earth eats at whoever stands on it: half a heart a second, players only. */
    static void tick(ServerLevel level, GameState gs) {
        if (!gs.grid || level.getGameTime() % 20 != 0) return;
        for (ServerPlayer p : level.players()) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative() || !p.onGround()) continue;
            if (!level.getBlockState(p.getOnPos()).is(CryptBlocks.EARTH.get())) continue;
            GameState.RunPlayer rp = gs.players.get(p.getUUID());
            if (rp != null && rp.downed || Crucified.holds(p)) continue;
            p.hurt(level.damageSources().magic(), 1.0F);
            level.sendParticles(ParticleTypes.SOUL, p.getX(), p.getY() + 0.2, p.getZ(), 4, 0.25, 0.05, 0.25, 0.02);
            level.playSound(null, p.blockPosition(), SoundEvents.SOUL_ESCAPE, SoundSource.BLOCKS, 1.2F, 0.6F);
        }
    }

    // ---------------------------------------------------------------- stone

    /** How far it is from a piece's middle to its edge on that side (a cell has no middle block, so two sides are shorter). */
    private static int edge(int side) {
        int half = Grid.cell() / 2;
        return side == 1 || side == 2 ? Grid.cell() - half - 1 : half;
    }

    private static BlockPos at(BlockPos c, int side, int along, int across, int h) {
        return side % 2 == 0 ? c.offset(across, h, Grid.DZ[side] * along) : c.offset(Grid.DX[side] * along, h, across);
    }

    /** How high a passage is that far from its middle: an arch, five wide. */
    private static int height(int across) {
        return Math.abs(across) == 2 ? PASSAGE - 1 : PASSAGE;
    }

    /** One cell of solid stone, to be hollowed out and then put down at once. */
    private static final class Mass {
        final int cell = Grid.cell(), half = cell / 2, top;
        final BlockState[][][] b;
        final Random rng;
        final BlockState air = Blocks.AIR.defaultBlockState(), trim = CryptBlocks.TRIM.get().defaultBlockState(), floor = CryptBlocks.FLAGSTONE.get().defaultBlockState();

        Mass(Random rng) {
            this(rng, ROOF);
        }

        Mass(Random rng, int top) {
            this.rng = rng;
            this.top = top;
            b = new BlockState[cell][top - BASE + 1][cell];
            for (int x = 0; x < cell; x++) for (int z = 0; z < cell; z++) for (int h = BASE; h <= ROOF; h++) b[x][h - BASE][z] = stone();
        }

        BlockState stone() {
            return (rng.nextInt(8) == 0 ? CryptBlocks.DAMP : CryptBlocks.STONE).get().defaultBlockState();
        }

        void set(int x, int h, int z, BlockState st) {
            if (x >= -half && x < cell - half && z >= -half && z < cell - half && h >= BASE && h <= top) b[x + half][h - BASE][z + half] = st;
        }

        BlockState get(int x, int h, int z) {
            return x >= -half && x < cell - half && z >= -half && z < cell - half && h >= BASE && h <= top ? b[x + half][h - BASE][z + half] : null;
        }

        void side(int side, int along, int across, int h, BlockState st) {
            if (side % 2 == 0) set(across, h, Grid.DZ[side] * along, st);
            else set(Grid.DX[side] * along, h, across, st);
        }

        /** A room with its corners cut off, a terracotta band under its ceiling. */
        void chamber(int r) {
            int cut = r * 2 - Math.max(2, r / 3);
            for (int x = -r - 1; x <= r + 1; x++) for (int z = -r - 1; z <= r + 1; z++) {
                boolean in = Math.abs(x) <= r && Math.abs(z) <= r && Math.abs(x) + Math.abs(z) <= cut;
                if (in) {
                    set(x, 0, z, floor);
                    for (int h = 1; h <= ROOM; h++) set(x, h, z, air);
                } else for (int h : new int[]{1, ROOM}) if (get(x, h, z) != air) set(x, h, z, trim);
            }
        }

        /** A passage from the middle to the edge, ribbed in terracotta every six blocks. Shut: walled up at its very end. */
        void arm(int side, boolean open) {
            arm(side, open, 0);
        }

        void arm(int side, boolean open, int from) {
            int end = edge(side);
            for (int u = from; u <= end; u++) {
                boolean rib = u > 5 && u % 6 == 0;
                for (int a = -2; a <= 2; a++) {
                    side(side, u, a, 0, floor);
                    for (int h = 1; h <= height(a); h++) side(side, u, a, h, u == end && !open ? stone() : air);
                }
                if (rib || u == end - 1 && !open) for (int a = -3; a <= 3; a++) for (int h = 1; h <= PASSAGE + 1; h++)
                    if (h > (Math.abs(a) == 3 ? 0 : height(a))) side(side, u, a, h, h == PASSAGE + 1 && a == 0 ? CryptBlocks.CARVED.get().defaultBlockState() : trim);
            }
        }

        void box(int x0, int x1, int z0, int z1, int h1) {
            for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                set(x, 0, z, floor);
                for (int h = 1; h <= h1; h++) set(x, h, z, air);
            }
        }

        /** Down it goes. The underside is rough; what is on top comes after (land). */
        void place(ServerLevel level, BlockPos c) {
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int x = -half; x < cell - half; x++) for (int z = -half; z < cell - half; z++) {
                int wx = c.getX() + x, wz = c.getZ() + z;
                // What had spilled over from next door.
                for (int h = BASE - 4; h <= HIGH; h++) if ((h < BASE || h > top) && spill(level.getBlockState(m.set(wx, c.getY() + h, wz)))) level.setBlock(m, air, 2 | 16);
                for (int h = BASE; h <= top; h++) {
                    BlockState st = b[x + half][h - BASE][z + half];
                    if (st == null) continue;
                    m.set(wx, c.getY() + h, wz);
                    if (level.getBlockState(m) != st) level.setBlock(m, st, 2 | 16);
                }
                int hang = rng.nextInt(12) == 0 ? 1 + rng.nextInt(4) : 0;
                for (int h = 1; h <= hang; h++) {
                    m.set(wx, c.getY() + BASE - h, wz);
                    if (level.getBlockState(m).isAir()) level.setBlock(m, CryptBlocks.STONE.get().defaultBlockState(), 2 | 16);
                }
            }
        }
    }

    private static void pillars(ServerLevel level, BlockPos c, int at) {
        for (int x = -at; x <= at; x += 2 * at) for (int z = -at; z <= at; z += 2 * at) for (int h = 1; h <= ROOM; h++)
            level.setBlock(c.offset(x, h, z), (h == 1 || h == ROOM ? CryptBlocks.TRIM : CryptBlocks.WALL).get().defaultBlockState(), 2);
    }

    private static boolean prop(ServerLevel level, BlockPos p, String name, Direction facing) {
        BlockState st = Props.state(name, facing);
        if (st == null || !level.getBlockState(p).isAir() || level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty()) return false;
        level.setBlock(p, st, 2);
        return true;
    }

    private static void light(ServerLevel level, BlockPos p, String name, Direction facing) {
        if (!prop(level, p, name, facing) && level.getBlockState(p).isAir())
            level.setBlock(p, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true), 2);
    }

    // ---------------------------------------------------------------- passages

    private static final String[] MIDDLES = {"knight_effigy", "crypt_arch", "candelabrum", "face_slab"};

    /** Passages, the room where they meet, and small rooms off them in the corners. */
    private static boolean passages(ServerLevel level, GameState gs, Tile t, boolean first, Random rng) {
        BlockPos c = Grid.centre(gs, t.cx, t.cz, t.level);
        Mass m = new Mass(rng);
        int ways = Integer.bitCount(t.open), r = ways >= 3 ? 5 : rng.nextInt(3) == 0 ? 4 : 2;
        for (int s = 0; s < 4; s++) if ((t.open & (1 << s)) != 0) m.arm(s, (t.joined & (1 << s)) != 0);
        if (r > 2) m.chamber(r);
        boolean hole = r > 2 && !first && rng.nextInt(4) == 0 && !shut(level, gs);      // no way round the hall's locked door
        if (hole) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int h = ROOM + 1; h <= ROOF; h++)
            m.set(x, h, z, Math.abs(x) == 2 || Math.abs(z) == 2 ? m.trim : m.air);
        // The corner rooms: each off one of the passages beside it, through a doorway three wide.
        List<int[]> rooms = new ArrayList<>();
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
            if (rng.nextInt(4) == 0) continue;
            int ew = sx > 0 ? 1 : 3, ns = sz > 0 ? 2 : 0;
            boolean a = (t.open & (1 << ew)) != 0, b = (t.open & (1 << ns)) != 0;
            if (!a && !b) continue;
            int off = a && b ? rng.nextBoolean() ? ew : ns : a ? ew : ns;         // the passage it opens off
            m.box(6 * sx, 11 * sx, 6 * sz, 11 * sz, PASSAGE - 1);
            int deep = off == ew ? sz : sx;                                        // which way the room lies from that passage
            for (int u = 7; u <= 9; u++) for (int w = 3; w <= 5; w++) for (int h = 0; h <= 3; h++) m.side(off, u, w * deep, h, h == 0 ? m.floor : m.air);
            rooms.add(new int[]{sx, sz, off, deep});
        }
        m.place(level, c);
        // One of them holds the Cartridge Press (0.183.0), if the zone has none standing.
        int[] press = NbConfig.settings.press && !rooms.isEmpty() && !Press.stands(level, gs, Press.Metal.COPPER) ? rooms.get(rng.nextInt(rooms.size())) : null;
        for (int[] q : rooms) {
            if (q == press) press(level, gs, c, q[2], q[3], t.in);
            else corner(level, c, q[0], q[1], q[2], q[3], rng);
        }
        if (hole) shaft(level, c);
        else if (r > 2 && !first) {
            Direction f = DIR[rng.nextInt(4)];
            Props.placeBig(level, c.above(), MIDDLES[rng.nextInt(MIDDLES.length)], f);
        }
        // Along the walls: mostly dead sconces, now and then one that still burns; and something in the dust.
        for (int s = 0; s < 4; s++) {
            if ((t.open & (1 << s)) == 0) continue;
            for (int k = -1; k <= 1; k += 2) {
                Direction in = s % 2 == 0 ? k > 0 ? Direction.WEST : Direction.EAST : k > 0 ? Direction.NORTH : Direction.SOUTH;
                for (int u : new int[]{6, 11}) {
                    BlockPos p = at(c, s, u, 2 * k, 2);
                    if (!level.getBlockState(p).isAir() || level.getBlockState(p.relative(in.getOpposite())).isAir()) continue;
                    if (rng.nextInt(3) == 0) {
                        BlockState st = Props.state(rng.nextInt(5) == 0 ? "wall_sconce" : "cold_sconce", in);
                        if (st != null) level.setBlock(p, st, 2);
                    } else if (rng.nextInt(3) == 0) prop(level, p.below(), Props.CRYPT[rng.nextInt(Props.CRYPT.length)], in);
                }
            }
            if (rng.nextInt(3) == 0) {
                BlockPos web = at(c, s, 8 + rng.nextInt(4), rng.nextBoolean() ? 2 : -2, PASSAGE - 1);
                if (level.getBlockState(web).isAir()) level.setBlock(web, Blocks.COBWEB.defaultBlockState(), 2);
            }
        }
        return hole;
    }

    /** The Cartridge Press against the back wall of a corner room, facing its doorway; candles by the door show the way in. */
    private static void press(ServerLevel level, GameState gs, BlockPos c, int off, int deep, String zone) {
        Direction out = off % 2 == 1 ? deep > 0 ? Direction.NORTH : Direction.SOUTH : deep > 0 ? Direction.WEST : Direction.EAST;
        BlockPos mid = at(c, off, 8, 10 * deep, 1);
        PressPlaces.boneShrine(level, mid, out, DIR[off] == out.getClockWise() ? 1 : -1, ZoneBanner.zoneName(zone));
        Press.build(level, gs, mid, out, ZoneBanner.zoneName(zone), Press.Metal.COPPER);
        // The room runs from 6 to 11 along the passage and the doorway from 7 to 9: two places are left beside it.
        for (int u : new int[]{6, 10}) light(level, at(c, off, u, 6 * deep, 1), "candle_cluster", out);
        Press.news(level, mid, Press.Metal.COPPER, "in a side room of " + ZoneBanner.zoneName(zone));
    }

    /** What is in a corner room. off: the passage it opens off; deep: which way it lies from there. */
    private static void corner(ServerLevel level, BlockPos c, int sx, int sz, int off, int deep, Random rng) {
        boolean ew = off % 2 == 1;
        Direction out = ew ? deep > 0 ? Direction.NORTH : Direction.SOUTH : deep > 0 ? Direction.WEST : Direction.EAST;      // towards the passage
        if (rng.nextInt(5) < 2) Props.placeBig(level, at(c, off, 8, 4 * deep, 1), "skull_door", out);
        BlockPos back = at(c, off, 8, 11 * deep, 1), mid = at(c, off, 8, 9 * deep, 1);
        Direction right = out.getClockWise();
        switch (rng.nextInt(6)) {
            case 0 -> {                                                              // the shrouded dead
                Props.placeBig(level, back, "shrouded_dead", out);
                light(level, back.relative(right, 2), "candle_cluster", out);
            }
            case 1 -> {                                                              // shelves of bones
                for (int k = -1; k <= 2; k++) prop(level, back.relative(right, k), "ossuary_niche", out);
                prop(level, mid, "bone_urn", out);
            }
            case 2 -> Props.placeBig(level, mid, "knight_effigy", out);
            case 3 -> {                                                              // a grave gift
                List<NbConfig.Loot> l = new ArrayList<>();
                l.add(Defaults.loot("minecraft:emerald", 8, 14, 1));
                l.add(Defaults.loot("minecraft:torch", 3, 6, 1));
                l.add(Defaults.loot(rng.nextBoolean() ? "minecraft:arrow" : "minecraft:candle", 4, 8, 1));
                Structures.chest(level, back, l);
                prop(level, back.relative(right), "offering_dish", out);
                prop(level, back.relative(right.getOpposite()), "candle_stand", out);
            }
            case 4 -> {                                                              // something in the drain
                prop(level, back, "drain_arch", out);
                prop(level, mid.relative(right), "floor_grate", out);
            }
            default -> {
                for (int i = 0; i < 4; i++) {
                    BlockPos w = c.offset(sx * (6 + rng.nextInt(6)), 1 + rng.nextInt(4), sz * (6 + rng.nextInt(6)));
                    if (level.getBlockState(w).isAir()) level.setBlock(w, Blocks.COBWEB.defaultBlockState(), 2);
                }
                prop(level, back, "tomb_plaque", out);
            }
        }
    }

    /** Daylight through a hole in the roof (CryptBlocks.SHAFT: only light, nothing to bump into). */
    private static void shaft(ServerLevel level, BlockPos c) {
        for (int h = 1; h <= ROOF; h++) level.setBlock(c.above(h), CryptBlocks.SHAFT.get().defaultBlockState().setValue(CryptBlocks.LightShaft.FOOT, h == 1), 2);
    }

    // ---------------------------------------------------------------- the way in

    /**
     * A stair house on the road's level, its door to the gate and a stone landing across the gap to it; inside, the steps
     * go down under a ceiling that goes down with them, until there is no sky left.
     */
    private static void entrance(ServerLevel level, GameState gs, Tile t, int out, Random rng) {
        int up = t.up, down = (up + 2) & 3, rise = Grid.levelHeight(), e = edge(up);
        BlockPos c = Grid.centre(gs, t.cx, t.cz, t.level);
        Mass m = new Mass(rng, rise + ROOM + 2);
        if (out == down) m.arm(down, (t.joined & (1 << down)) != 0);
        int foot = e - 3 - rise;                                                    // the last flat block before the first step
        for (int u = -2; u <= e; u++) {
            int h = Mth.clamp(u - foot, 0, rise);
            int over = h + PASSAGE + 1;
            for (int a = -3; a <= 3; a++) {
                boolean wall = Math.abs(a) == 3;
                for (int y = Math.max(1, h - 2); y <= over + 1; y++) {
                    if (wall) {
                        if (y > ROOF || m.get(up % 2 == 0 ? a : Grid.DX[up] * u, y, up % 2 == 0 ? Grid.DZ[up] * u : a) != m.air)
                            m.side(up, u, a, y, y == over || Math.floorMod(u, 6) == 0 ? m.trim : m.stone());
                    } else if (y > h && y < over) m.side(up, u, a, y, y - h > height(a) ? m.trim : m.air);
                    else if (y >= over) m.side(up, u, a, y, m.stone());
                    else m.side(up, u, a, y, m.stone());
                }
                if (wall) continue;
                boolean step = u > foot && u <= foot + rise;
                m.side(up, u, a, h, step ? CryptBlocks.STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, DIR[up]) : m.floor);
            }
        }
        // The front, round the door.
        for (int a = -3; a <= 3; a++) for (int y = rise + 1; y <= rise + PASSAGE + 2; y++)
            if (Math.abs(a) == 3 || y > rise + height(a)) m.side(up, e, a, y, a == 0 && y == rise + PASSAGE + 1 ? CryptBlocks.CARVED.get().defaultBlockState() : m.trim);
        // The entrance hall at the foot of the stairs (0.187.0): out of it only through a skull door, and beside that door
        // stands the machine that makes the key. Both face whoever comes down.
        int w = edge(down) - 3, from = Math.max(1, 1 - foot);
        for (int u = from; u <= w; u++) for (int a = -HALL - 1; a <= HALL + 1; a++) {
            boolean in = Math.abs(a) <= HALL && u < w;
            if (in) m.side(down, u, a, 0, m.floor);
            for (int h = 1; h <= ROOM; h++)
                if (in) m.side(down, u, a, h, m.air);
                else if (u == w && Math.abs(a) <= 1 && h <= 3) m.side(down, u, a, h, m.air);
                else m.side(down, u, a, h, h == 1 || h == ROOM || Math.abs(a) == 2 && u == w ? m.trim : h == 5 && a == 0 ? CryptBlocks.CARVED.get().defaultBlockState() : m.stone());
        }
        if (out != down) {
            // Nothing can grow straight on: behind the door the passage bends round the hall to the side.
            int k = out == 1 || out == 2 ? 1 : -1;
            m.arm(out, (t.joined & (1 << out)) != 0, 10);
            for (int u = -2; u <= w + 2; u++) for (int a = u > w ? -1 : 9; a <= 12; a++) for (int h = 0; h < PASSAGE; h++)
                m.side(down, u, a * k, h, h == 0 ? m.floor : m.air);
        }
        m.place(level, c);
        Direction to = DIR[up];
        BlockPos door = at(c, down, w, 0, 1);
        gs.hallDoor = 0;
        if (Props.placeBig(level, door, CryptDoors.SKULL, to)) {
            // Opened once in this run, or no machine to make a key: it does not shut anybody in or out.
            if (gs.hallOpen || !NbConfig.settings.keyForge) level.setBlock(door, level.getBlockState(door).setValue(CryptDoors.PHASE, CryptDoors.OPEN), 3);
            gs.hallDoor = door.asLong();
        }
        if (NbConfig.settings.keyForge) KeyForge.build(level, gs, at(c, down, w - 2, 5, 1), to, ZoneBanner.zoneName(t.in));
        for (int a : new int[]{3, 7}) light(level, at(c, down, w - 1, a, 1), a == 3 ? "candle_cluster" : "candle_stand", to);
        for (int a = -2; a <= 2; a += 4) {
            BlockState st = Props.state("crypt_lantern", to);
            if (st != null) level.setBlock(at(c, down, w - 1, a, 3), st, 2);
        }
        // The other side: whoever had the last keys made, and what they left.
        for (int a = -7; a <= -4; a++) prop(level, at(c, down, w - 1, a, 1), "ossuary_niche", to);
        light(level, at(c, down, w - 1, -3, 1), "candle_cluster", to);
        Props.placeBig(level, at(c, down, w - 5, -6, 1), "knight_effigy", to);
        // The landing: over the gap to the gate.
        for (int u = e + 1; u <= Grid.cell() - Grid.arm(); u++) for (int a = -2; a <= 2; a++) for (int h = rise; h >= rise - 1; h--) {
            BlockPos p = at(c, up, u, a, h);
            if (level.getBlockState(p).isAir()) level.setBlock(p, (h == rise ? CryptBlocks.FLAGSTONE : CryptBlocks.STONE).get().defaultBlockState(), 3);
        }
        for (int a = -1; a <= 1; a += 2) {
            BlockState st = Props.state("crypt_lantern", DIR[up]);
            BlockPos p = at(c, up, e + 1, a * 3, rise + 3);
            if (st != null && level.getBlockState(p).isAir()) level.setBlock(p, st, 2);
        }
        // Torches for whoever comes without, at the last of the daylight.
        List<NbConfig.Loot> l = new ArrayList<>(List.of(Defaults.loot("minecraft:torch", 16, 24, 1), Defaults.loot("minecraft:candle", 2, 4, 1)));
        Structures.chest(level, at(c, down, w - 2, -4, 1), l);
    }

    // ---------------------------------------------------------------- monsters

    private record Reach(long until, List<BlockPos> places) {}

    private static final Map<UUID, Reach> REACH = new HashMap<>();

    /**
     * Everywhere on foot from where this player stands, down here: found by walking it, so that nothing is ever put on
     * the roof over their head, behind a shut door or in a part of the dungeon that is not joined yet.
     */
    private static List<BlockPos> places(ServerLevel level, ServerPlayer p) {
        long now = level.getGameTime();
        Reach had = REACH.get(p.getUUID());
        if (had != null && now < had.until && now >= had.until - 40) return had.places;
        List<BlockPos> out = new ArrayList<>();
        BlockPos from = p.blockPosition();
        for (int i = 0; i < 6 && !stands(level, from); i++) from = from.below();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        todo.add(from);
        seen.add(from);
        // And from the middle of every piece nearby, for when they have walled themselves in.
        GameState gs = GameState.get(level);
        // With the hall's door still locked nothing on its other side could come at them.
        boolean shut = shut(level, gs);
        Tile here = shut ? inside(gs, p.getX(), p.getY(), p.getZ()) : null;
        for (Tile t : gs.tiles) {
            if (!t.deep || shut && (here != null && here.up >= 0) != (t.up >= 0)) continue;
            BlockPos c = Grid.centre(gs, t.cx, t.cz, t.level).above();
            if (Math.abs(c.getX() - from.getX()) > 40 || Math.abs(c.getZ() - from.getZ()) > 40 || Math.abs(c.getY() - from.getY()) > 16) continue;
            for (BlockPos q : new BlockPos[]{c, c.offset(2, 0, 0), c.offset(0, 0, 2), c.offset(-2, 0, 0), c.offset(0, 0, -2)})
                if (stands(level, q) && seen.add(q)) todo.add(q);
        }
        while (!todo.isEmpty() && out.size() < 2600) {
            BlockPos q = todo.poll();
            out.add(q);
            for (Direction d : Direction.Plane.HORIZONTAL) for (int dy : new int[]{0, 1, -1}) {
                BlockPos n = q.relative(d).above(dy);
                if (Math.abs(n.getX() - from.getX()) > 48 || Math.abs(n.getZ() - from.getZ()) > 48 || seen.contains(n) || !stands(level, n)) continue;
                seen.add(n);
                todo.add(n);
                break;
            }
        }
        REACH.put(p.getUUID(), new Reach(now + 40, out));
        return out;
    }

    private static boolean stands(ServerLevel level, BlockPos p) {
        return level.isLoaded(p) && open(level, p) && open(level, p.above()) && !open(level, p.below());
    }

    private static boolean skull(ServerLevel level, BlockPos p) {
        BlockPos m = Props.masterOf(level, p);
        return m != null && level.getBlockState(m).getBlock() instanceof CryptDoors.Door d && d.name.equals(CryptDoors.SKULL);
    }

    private static boolean open(ServerLevel level, BlockPos p) {
        // With a context: without one a big prop's part (a shut door's side) answers from a cache that knows no prop, as if it were air.
        return level.getBlockState(p).getCollisionShape(level, p, net.minecraft.world.phys.shapes.CollisionContext.empty()).isEmpty();
    }

    /** Where a monster may come at somebody down here: walking distance, not close, out of sight if there is such a place. */
    static BlockPos spawn(ServerLevel level, GameState gs, List<ServerPlayer> targets, ServerPlayer anchor, Random rng) {
        int min = Math.max(8, NbConfig.settings.minSpawnDistance);
        List<BlockPos> good = new ArrayList<>();
        for (BlockPos q : places(level, anchor)) {
            if (inside(gs, q.getX() + 0.5, q.getY(), q.getZ() + 0.5) == null || HallowLamp.covers(gs, q)) continue;
            boolean far = true;
            for (ServerPlayer t : targets) if (t.distanceToSqr(q.getX() + 0.5, q.getY(), q.getZ() + 0.5) < min * min) far = false;
            if (far) good.add(q);
        }
        if (good.isEmpty()) return null;
        BlockPos pick = null;
        for (int i = 0; i < 12; i++) {
            pick = good.get(rng.nextInt(good.size()));
            if (anchor.distanceToSqr(pick.getX() + 0.5, pick.getY(), pick.getZ() + 0.5) > 44 * 44) continue;
            BlockPos eye = pick.above();
            if (level.clip(new net.minecraft.world.level.ClipContext(anchor.getEyePosition(), net.minecraft.world.phys.Vec3.atCenterOf(eye),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, anchor)).getType() != net.minecraft.world.phys.HitResult.Type.MISS) break;
        }
        return pick;
    }

    /**
     * For /nb debug dungeon: digs, in thought, through everything that can be broken, from the middle of every piece, and
     * says where that comes out under the sky; and which pieces cannot be walked to from the first.
     */
    static String check(ServerLevel level, GameState gs) {
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        Map<String, Integer> out = new java.util.TreeMap<>();
        BlockPos start = null;
        int pieces = 0;
        List<Tile> deep = new ArrayList<>();
        for (Tile t : gs.tiles) if (t.deep) deep.add(t);
        for (Tile t : deep) {
            pieces++;
            BlockPos c = Grid.centre(gs, t.cx, t.cz, t.level).above(3);
            if (t.up >= 0) start = c.below(2).relative(DIR[(t.up + 2) & 3], 5);
            if (seen.add(c)) todo.add(c);
        }
        if (start == null) return "No dungeon.";
        while (!todo.isEmpty() && seen.size() < 600000) {
            BlockPos q = todo.poll();
            Tile t = inside(gs, q.getX() + 0.5, q.getY(), q.getZ() + 0.5);
            if (t == null) {
                BlockPos c = Grid.centre(gs, 0, 0, 0);
                Tile o = over(gs, q.getX() + 0.5, q.getZ() + 0.5);
                BlockPos m = o == null ? c : Grid.centre(gs, o.cx, o.cz, o.level);
                boolean hole = o != null && q.getY() - m.getY() == ROOF && Math.abs(q.getX() - m.getX()) <= 1 && Math.abs(q.getZ() - m.getZ()) <= 1;
                out.merge(hole ? "roof hole" : q.toShortString() + " (" + (o == null ? "side" : o.kind + " " + q.subtract(m).toShortString()) + ")", 1, Integer::sum);
                continue;
            }
            for (Direction d : Direction.values()) {
                BlockPos n = q.relative(d);
                BlockState st = level.getBlockState(n);
                if (!st.isAir() && !st.is(CryptBlocks.SHAFT.get()) && st.getDestroySpeed(level, n) < 0) continue;
                if (seen.add(n)) todo.add(n);
            }
        }
        // On foot, shut doors counted as open.
        Set<Tile> met = new HashSet<>();
        Set<BlockPos> walked = new HashSet<>(Set.of(start));
        todo.clear();
        todo.add(start);
        while (!todo.isEmpty()) {
            BlockPos q = todo.poll();
            Tile t = inside(gs, q.getX() + 0.5, q.getY(), q.getZ() + 0.5);
            if (t == null) continue;
            met.add(t);
            for (Direction d : Direction.Plane.HORIZONTAL) for (int dy = -1; dy <= 1; dy++) {
                BlockPos n = q.relative(d).above(dy);
                if ((stands(level, n) || dy == 0 && skull(level, n)) && walked.add(n)) todo.add(n);
            }
        }
        StringBuilder lost = new StringBuilder();
        for (Tile t : deep) if (!met.contains(t)) lost.append(' ').append(t.kind).append('@').append(t.cx).append(',').append(t.cz);
        String o = out.toString();
        StringBuilder near = new StringBuilder();
        for (ServerPlayer p : level.players()) {
            int hall = 0, further = 0, outside = 0;
            for (BlockPos q : places(level, p)) {
                Tile t = inside(gs, q.getX() + 0.5, q.getY(), q.getZ() + 0.5);
                if (t == null) outside++;
                else if (t.up >= 0) hall++;
                else further++;
            }
            near.append("; ").append(p.getGameProfile().getName()).append(" can be reached from ").append(hall).append(" places on the stairs, ").append(further).append(" further in, ").append(outside).append(" outside");
        }
        Nightblock.LOG.info("Nightblock: hall door {} {}{}", gs.hallDoor == 0 ? "none" : BlockPos.of(gs.hallDoor).toShortString(), shut(level, gs) ? "locked" : "not locked", near);
        return pieces + " pieces, " + walked.size() + " places to stand, not reached:" + (lost.length() == 0 ? " none" : lost) + "; ways out by digging: " + out.size() + " " + o.substring(0, Math.min(900, o.length()));
    }

    /** Whether that place is in (or under) this run's dungeon. */
    static boolean under(GameState gs, BlockPos p) {
        Tile t = gs.grid ? over(gs, p.getX() + 0.5, p.getZ() + 0.5) : null;
        return t != null && p.getY() < Grid.centre(gs, t.cx, t.cz, t.level).getY() + ROOF;
    }

    /** The way out of the entrance hall is still locked: nobody has been further in. */
    private static boolean shut(ServerLevel level, GameState gs) {
        if (gs.hallDoor == 0 || gs.hallOpen) return false;
        BlockState st = level.getBlockState(BlockPos.of(gs.hallDoor));
        return st.getBlock() instanceof CryptDoors.Door && st.getValue(CryptDoors.PHASE) == CryptDoors.SHUT;
    }

    /** On the land over it, not in it. */
    static boolean onTop(GameState gs, ServerPlayer p) {
        return over(gs, p.getX(), p.getZ()) != null && inside(gs, p.getX(), p.getY(), p.getZ()) == null;
    }

    static void reset() {
        Crucified.reset();
        REACH.clear();
    }
}
