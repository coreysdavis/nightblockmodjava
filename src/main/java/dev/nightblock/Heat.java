package dev.nightblock;

import dev.nightblock.GameState.Tile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Where the players have built (0.105.0): a heat map of the blocks they put down (GameState.placedBlocks), counted afresh
 * every few seconds in squares of eight blocks. Three things go by it: where the night's monsters come in (towards what
 * is built, but not in the middle of it), what comes (more Bombers and Coffinwrights against somebody dug in), and what
 * the Coil has an appetite for.
 */
final class Heat {
    private Heat() {}

    private static final int CELL = 8, EVERY = 100;
    private static final Map<Long, Integer> count = new HashMap<>();
    private static long countedAt;
    private static int countedRun = -1;

    private static long key(int x, int z) {
        return (long) Math.floorDiv(x, CELL) << 32 | Math.floorDiv(z, CELL) & 0xFFFFFFFFL;
    }

    private static void fresh(ServerLevel level, GameState gs) {
        long now = level.getGameTime();
        if (countedRun == gs.run && now >= countedAt && now - countedAt < EVERY) return;
        countedAt = now;
        countedRun = gs.run;
        count.clear();
        gs.placedBlocks.forEach((long k) -> count.merge(key(BlockPos.getX(k), BlockPos.getZ(k)), 1, Integer::sum));
    }

    /** Forget the count: the ground has changed. */
    static void stale() {
        countedRun = -1;
    }

    private static double level(double blocks) {
        return 1 - Math.exp(-blocks / Math.max(1, NbConfig.settings.heatBlocks));
    }

    /** How built-up it is round there, from 0 (nothing) towards 1 (a base). */
    static double at(ServerLevel level, GameState gs, double x, double z) {
        fresh(level, gs);
        if (count.isEmpty()) return 0;
        double n = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
            n += count.getOrDefault(key((int) Math.floor(x) + dx * CELL, (int) Math.floor(z) + dz * CELL), 0) * (dx == 0 && dz == 0 ? 1 : 0.5);
        return level(n);
    }

    /** The most built-up spot within r of there: x, z, heat; null when nothing is built. */
    private static double[] hottest(ServerLevel level, GameState gs, double x, double z, int r) {
        double[] best = null;
        for (int dx = -r; dx <= r; dx += CELL) for (int dz = -r; dz <= r; dz += CELL) {
            double h = at(level, gs, x + dx, z + dz);
            if (h > 0.05 && (best == null || h > best[2])) best = new double[]{x + dx, z + dz, h};
        }
        return best;
    }

    /**
     * One of the spots a monster could come in at. The nearer to what is built the likelier, but in the midst of it less
     * so. No spot is ever ruled out: building everywhere keeps nothing away.
     */
    static BlockPos pick(ServerLevel level, GameState gs, List<BlockPos> spots, double x, double z, Random rng) {
        double pull = NbConfig.settings.heatSpawnPull;
        double[] hot = pull <= 0 || spots.size() < 2 ? null : hottest(level, gs, x, z, 32);
        if (hot == null) return spots.get(rng.nextInt(spots.size()));
        double[] w = new double[spots.size()];
        double total = 0;
        for (int i = 0; i < w.length; i++) {
            BlockPos p = spots.get(i);
            double d = Math.hypot(p.getX() - hot[0], p.getZ() - hot[1]);
            w[i] = (1 + pull * hot[2] * Math.exp(-d / 14)) * (1 - 0.8 * at(level, gs, p.getX(), p.getZ()));
            total += w[i];
        }
        double r = rng.nextDouble() * total;
        for (int i = 0; i < w.length; i++) if ((r -= w[i]) <= 0) return spots.get(i);
        return spots.get(spots.size() - 1);
    }

    /** How much of the players' building stands on that piece of the map, 0 towards 1. */
    static double tile(GameState gs, Tile t) {
        BlockPos c = Grid.centre(gs, t.cx, t.cz, t.level);
        int half = Grid.cell() / 2, lh = Grid.levelHeight();
        int[] n = {0};
        gs.placedBlocks.forEach((long k) -> {
            int dy = BlockPos.getY(k) - c.getY();
            if (Math.abs(BlockPos.getX(k) - c.getX()) <= half && Math.abs(BlockPos.getZ(k) - c.getZ()) <= half && dy > -lh / 2 && dy <= lh / 2 + 4) n[0]++;
        });
        return level(n[0]);
    }
}
