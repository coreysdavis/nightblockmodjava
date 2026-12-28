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
 * On top: a wide roof of quicklime (CryptBlocks.LIME) that eats at whoever stands on it, with crosses of plain stone to
 * step on. A base up there is possible, on the players' own blocks - and those can be clawed away.
 *
 * Heights, from a piece's floor (0, the block walked on): rooms are open from 1 to 6, the stone over them is 7, the roof 8.
 */
final class Dungeon {
    private Dungeon() {}

    static final int ROOM = 6, ROOF = 8, BASE = -2, PASSAGE = 5;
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

    private record Spot(int cx, int cz, int level, int entry) {}

    /** Free cells that a passage of this zone points at, nearest its heart first, those that close a loop before others. */
    private static List<Spot> spots(ServerLevel level, GameState gs, String zone, Random rng) {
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
        List<Spot> out = new ArrayList<>(found.values());
        // Where players have built something, last of all.
        for (Spot s : out) if (!clear(level, Grid.centre(gs, s.cx, s.cz, s.level))) score.merge(s, 100.0, Double::sum);
        out.sort((a, b) -> Double.compare(score.get(a), score.get(b)));
        return out;
    }

    private static boolean clear(ServerLevel level, BlockPos c) {
        int half = Grid.cell() / 2, solid = 0;
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-half, BASE, -half), c.offset(Grid.cell() - half - 1, ROOF, Grid.cell() - half - 1)))
            if (!level.getBlockState(p).isAir() && ++solid > 12) return false;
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

    /** Joins a new piece to those that already pointed at it: their walls come down. */
    private static void join(ServerLevel level, GameState gs, Tile t) {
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

    private static boolean stairs(ServerLevel level, GameState gs, Tile gate, String zone, Random rng) {
        int s = gate.gate, cx = gate.cx + Grid.DX[s], cz = gate.cz + Grid.DZ[s], lv = Grid.exitLevel(gate, s) - 1;
        if (!free(gs, cx, cz, lv)) return false;
        Tile t = tile(gs, zone, "stairs", cx, cz, lv);
        t.up = (s + 2) & 3;
        t.open = (1 << t.up) | (1 << s);
        t.joined = met(gs, t) & (1 << s);
        gs.tiles.add(t);
        gs.setDirty();
        Devour.purgeNear(level, gs, Grid.centre(gs, cx, cz, lv), Grid.cell() / 2);
        entrance(level, gs, t, rng);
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
        for (Spot s : spots(level, gs, zone, rng)) {
            Tile t = tile(gs, zone, "hall", s.cx, s.cz, s.level);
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
                continue;
            }
            gs.setDirty();
            Devour.purgeNear(level, gs, Grid.centre(gs, t.cx, t.cz, t.level), Grid.cell() / 2);
            passages(level, gs, t, first, rng);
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
            if (over(gs, p.getX(), p.getZ()) != null && inside(gs, p.getX(), p.getY(), p.getZ()) == null) return 0;
        return 1;
    }

    /** Quicklime eats at whoever stands on it: half a heart a second, players only. */
    static void tick(ServerLevel level, GameState gs) {
        if (!gs.grid || level.getGameTime() % 20 != 0) return;
        for (ServerPlayer p : level.players()) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative() || !p.onGround()) continue;
            if (!level.getBlockState(p.getOnPos()).is(CryptBlocks.LIME.get())) continue;
            GameState.RunPlayer rp = gs.players.get(p.getUUID());
            if (rp != null && rp.downed) continue;
            p.hurt(level.damageSources().hotFloor(), 1.0F);
            level.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 0.1, p.getZ(), 6, 0.25, 0.05, 0.25, 0.01);
            level.playSound(null, p.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.35F, 1.4F);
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
            int end = edge(side);
            for (int u = 0; u <= end; u++) {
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

        /** Down it goes. The roof is lime with crosses of plain stone, one pattern over the whole dungeon; the underside is rough. */
        void place(ServerLevel level, BlockPos c) {
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int x = -half; x < cell - half; x++) for (int z = -half; z < cell - half; z++) {
                int wx = c.getX() + x, wz = c.getZ() + z;
                for (int h = BASE; h <= top; h++) {
                    BlockState st = b[x + half][h - BASE][z + half];
                    if (st == null) continue;
                    if (h == ROOF && st != air && !st.is(CryptBlocks.TRIM.get()) && get(x, ROOF + 1, z) == null && !step(wx, wz)) st = CryptBlocks.LIME.get().defaultBlockState();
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

    /** Plain stone in the lime: small crosses, two blocks apart at their tips. */
    static boolean step(int x, int z) {
        int a = Math.floorMod(x, 5), b = Math.floorMod(z, 5);
        return a == 2 && b >= 1 && b <= 3 || b == 2 && a >= 1 && a <= 3;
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
    private static void passages(ServerLevel level, GameState gs, Tile t, boolean first, Random rng) {
        BlockPos c = Grid.centre(gs, t.cx, t.cz, t.level);
        Mass m = new Mass(rng);
        int ways = Integer.bitCount(t.open), r = ways >= 3 ? 5 : rng.nextInt(3) == 0 ? 4 : 2;
        for (int s = 0; s < 4; s++) if ((t.open & (1 << s)) != 0) m.arm(s, (t.joined & (1 << s)) != 0);
        if (r > 2) m.chamber(r);
        boolean hole = r > 2 && !first && rng.nextInt(4) == 0;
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
        for (int[] q : rooms) corner(level, c, q[0], q[1], q[2], q[3], rng);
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
    private static void entrance(ServerLevel level, GameState gs, Tile t, Random rng) {
        int up = t.up, down = (up + 2) & 3, rise = Grid.levelHeight(), e = edge(up);
        BlockPos c = Grid.centre(gs, t.cx, t.cz, t.level);
        Mass m = new Mass(rng, rise + ROOM + 2);
        m.arm(down, (t.joined & (1 << down)) != 0);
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
        m.place(level, c);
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
        Structures.chest(level, at(c, down, 4, -2, 1), l);
        light(level, at(c, down, 4, 2, 1), "candle_cluster", DIR[up]);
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
        for (Tile t : gs.tiles) {
            if (!t.deep) continue;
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

    private static boolean open(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).getCollisionShape(level, p).isEmpty();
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
                if (stands(level, n) && walked.add(n)) todo.add(n);
            }
        }
        StringBuilder lost = new StringBuilder();
        for (Tile t : deep) if (!met.contains(t)) lost.append(' ').append(t.kind).append('@').append(t.cx).append(',').append(t.cz);
        String o = out.toString();
        return pieces + " pieces, " + walked.size() + " places to stand, not reached:" + (lost.length() == 0 ? " none" : lost) + "; ways out by digging: " + out.size() + " " + o.substring(0, Math.min(900, o.length()));
    }

    static void reset() {
        REACH.clear();
    }
}
