package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * How the marked ground goes when the Coil bites it (0.87.0). It is all gone in the end, every block of it; this only
 * says in what order. First the mouthful: a rounded hole ringed with tooth marks, taken
 * more out of one side than the other so that a crescent is left, wider underneath than on top, with
 * three curved gouges dragged out of it, torn out along the way it closes. What its jaws missed hangs there ragged for
 * a moment, then breaks off in lumps from the hole outwards and falls.
 *
 * Worked out from the marked pieces and a seed alone, so a bite cut short by a restart goes on where it was. Work is
 * by column, so many a tick at most.
 */
final class BiteShape {
    /** Ticks after the snap: the mouthful is torn out within TEAR; the rest breaks off from HANG on, for CRUMBLE. */
    static final int TEAR = 20, HANG = 58, CRUMBLE = 38;
    private static final float TOOTH = 5.2F;

    /** One look at a column: when it is due, and whether only the mouthful goes or all that is left. */
    private record Visit(int due, int x, int z, boolean all) {}

    interface Eater {
        /** Takes one column: from y1 down to y0, all of it or only what is in the mouthful. */
        void column(int x, int z, int y0, int y1, boolean all);
    }

    private final List<AABB> boxes;
    private final List<BlockPos> middles;
    private final int surface, cell, perTick;
    private final long seed;
    private final float radius, tooth, way, offX, offZ, midX, midZ;
    private final List<Visit> visits = new ArrayList<>();
    private int next;

    BiteShape(List<AABB> boxes, List<BlockPos> middles, int cell, long seed) {
        this.boxes = boxes;
        this.middles = middles;
        this.cell = cell;
        this.seed = seed;
        surface = middles.get(0).getY();
        float r = cell * 0.27F;
        radius = r;
        tooth = Mth.TWO_PI * r / Math.round(Mth.TWO_PI * r / TOOTH);
        way = hash(7, 7) * Mth.TWO_PI;
        offX = Mth.cos(way) * cell * 0.1F;
        offZ = Mth.sin(way) * cell * 0.1F;
        float mx = 0, mz = 0;
        for (BlockPos m : middles) {
            mx += m.getX() / (float) middles.size();
            mz += m.getZ() / (float) middles.size();
        }
        midX = mx + offX;
        midZ = mz + offZ;
        Set<Long> seen = new HashSet<>();
        float reach = 1;
        for (AABB b : boxes) reach = Math.max(reach, (float) Math.max(b.maxX - mx, Math.max(mx - b.minX, Math.max(b.maxZ - mz, mz - b.minZ))));
        for (AABB b : boxes) {
            for (int x = Mth.floor(b.minX); x < Mth.ceil(b.maxX); x++) {
                for (int z = Mth.floor(b.minZ); z < Mth.ceil(b.maxZ); z++) {
                    if (!seen.add(BlockPos.asLong(x, 0, z))) continue;
                    float d = near(x, z)[0];
                    if (d < r + 8) {
                        // Torn out along a curve, the way it closes.
                        float dx = (x - mx) / reach, dz = (z - mz) / reach, c = Mth.cos(way), s = Mth.sin(way);
                        float along = dx * c + dz * s, across = dz * c - dx * s;
                        float u = Mth.clamp((along + 0.5F * across * across + 1) / 2.2F, 0, 1);
                        visits.add(new Visit((int) (u * (TEAR - 1)), x, z, false));
                    }
                    // In lumps some three blocks across, the ones by the hole first, those by what is left standing last.
                    long lump = lump(x, z);
                    float far = Mth.clamp((near(middleX(lump), middleZ(lump))[0] - r * 0.8F) / (cell * 0.72F - r * 0.8F), 0, 1);
                    float when = far * 0.7F + 0.3F * hash(BlockPos.getX(lump), BlockPos.getZ(lump));
                    visits.add(new Visit(HANG + (int) (when * (CRUMBLE - 1)), x, z, true));
                }
            }
        }
        visits.sort((a, b) -> Integer.compare(a.due, b.due));
        perTick = Math.max(24, seen.size() / 20 + 1);
    }

    boolean done() {
        return next >= visits.size();
    }

    /** Everything due by now, t ticks after the snap, but no more than the tick's share. */
    void eat(long t, Eater eater) {
        for (int n = 0; n < perTick && next < visits.size() && visits.get(next).due <= t; n++) {
            Visit v = visits.get(next++);
            for (AABB b : boxes) {
                if (v.x + 0.5 < b.minX || v.x + 0.5 >= b.maxX || v.z + 0.5 < b.minZ || v.z + 0.5 >= b.maxZ) continue;
                eater.column(v.x, v.z, (int) b.minY, (int) b.maxY, v.all);
            }
        }
    }

    /** Whether the jaws close on this block, rather than leave it hanging. */
    boolean mouthful(int x, int y, int z) {
        float[] n = near(x, z);
        float d = n[0], s = n[1], up = y - surface;
        // Its jaws come from below and round: wider underneath, so that what is left overhangs; a little wider above.
        float r = radius + (up < 0 ? Math.min(4, -up * 0.35F) : Math.min(2.5F, up * 0.3F));
        // Each tooth leaves its own round mark, some deeper, with a point of ground left between two.
        float k = s / tooth;
        int i = Mth.floor(k);
        float f = 2 * (k - i) - 1, deep = 1.8F + 1.8F * hash(i, 31);
        if (d < r - 1.2F + deep * Mth.sqrt(Math.max(0, 1 - f * f))) return true;
        // Three gouges, curving out from the hole over the top of what is left.
        if (up < -2 || up > 3) return false;
        float dx = x - midX, dz = z - midZ, q = Mth.sqrt(dx * dx + dz * dz);
        for (int g = 0; g < 3; g++) {
            float at = way + g * Mth.TWO_PI / 3 + 0.075F * (q - radius);
            float off = (float) Math.IEEEremainder(Math.atan2(dz, dx) - at, Math.PI * 2);
            if (Math.abs(off) * q < 1.3F) return true;
        }
        return false;
    }

    /** The lump of ground a column breaks off with. */
    static long lump(int x, int z) {
        int row = Math.floorDiv(z, 3);
        return BlockPos.asLong(Math.floorDiv(x + (row & 1) * 2, 4), 0, row);
    }

    static int middleX(long lump) {
        return BlockPos.getX(lump) * 4 - (BlockPos.getZ(lump) & 1) * 2 + 2;
    }

    static int middleZ(long lump) {
        return BlockPos.getZ(lump) * 3 + 1;
    }

    /** How far from the line through the middles of the marked pieces, and how far round it. */
    private float[] near(int blockX, int blockZ) {
        float x = blockX - offX, z = blockZ - offZ;
        float best = Float.MAX_VALUE, round = 0;
        for (int i = 0; i < middles.size(); i++) {
            for (int j = i; j < middles.size(); j++) {
                BlockPos a = middles.get(i), b = middles.get(j);
                float ax = a.getX(), az = a.getZ(), bx = b.getX() - ax, bz = b.getZ() - az;
                float len = Math.abs(bx) + Math.abs(bz);
                if (i != j && len > cell + 1) continue;
                float u = len < 1 ? 0 : Mth.clamp(((x - ax) * bx + (z - az) * bz) / (bx * bx + bz * bz), 0, 1);
                float dx = x - ax - bx * u, dz = z - az - bz * u, d = Mth.sqrt(dx * dx + dz * dz);
                if (d < best) {
                    best = d;
                    round = (float) Math.atan2(dz, dx) * radius + u * len;
                }
            }
        }
        return new float[]{best, round};
    }

    private float hash(int a, int b) {
        long h = seed * 0x9E3779B97F4A7C15L + a * 0xC2B2AE3D27D4EB4FL + b * 0x165667B19E3779F9L;
        h = (h ^ (h >>> 31)) * 0xBF58476D1CE4E5B9L;
        return ((h ^ (h >>> 29)) & 0xFFFFFF) / (float) 0x1000000;
    }
}
