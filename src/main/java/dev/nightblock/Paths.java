package dev.nightblock;

import dev.nightblock.GameState.Tile;

import java.util.Random;

/**
 * How a piece of road winds: where its middle sits in its cell, and for every arm, block by block from the middle to
 * the end, how far the path lies to one side and how high it stands. All of it follows from what the tile remembers
 * (its seed and the zone's taste when it was built), so the game can work out again later exactly where the road is.
 *
 * Every arm ends in the middle of its side of the cell, at the cell's own height: that is where the next piece, or a
 * bridge, joins on.
 */
final class Paths {
    private Paths() {}

    static final class Shape {
        /** The middle of the piece, measured from the middle of its cell. */
        int ox, oz;
        /** Per side: the arm runs from "start" to "len" blocks out (len -1: no arm). */
        final int[] start = new int[4], len = {-1, -1, -1, -1};
        /** Per side and step (0 at "start"): the path's first and last column across, and its height. */
        final int[][] lo = new int[4][], hi = new int[4][], height = new int[4][];
        /** The highest and lowest the path goes. */
        int top, bottom;

        int steps(int side) {
            return len[side] - start[side];
        }
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /** lens: how long the arm on each side is, -1 for none. */
    static Shape of(Tile t, int[] lens) {
        Shape sh = new Shape();
        Random rng = new Random(t.seed);
        String style = t.path == null ? "" : t.path;
        boolean dogleg = style.equals("dogleg"), jagged = style.equals("jagged");
        int wander = style.isEmpty() || style.equals("straight") ? 0 : clamp(t.wander, 0, 5);
        int relief = clamp(t.relief, 0, 4);
        int m = dogleg ? 0 : Math.min(wander, 3);
        if (m > 0) {
            sh.ox = rng.nextInt(2 * m + 1) - m;
            sh.oz = rng.nextInt(2 * m + 1) - m;
        }
        for (int s = 0; s < 4; s++) {
            if (lens[s] < 0) continue;
            int len = lens[s];
            sh.len[s] = len;
            int px = s % 2 == 0 ? 1 : 0, pz = 1 - px;
            int start = sh.ox * Grid.DX[s] + sh.oz * Grid.DZ[s], a0 = sh.ox * px + sh.oz * pz;
            sh.start[s] = start;
            int n = len - start + 1;
            // The last blocks before an open end run straight and level: a landing. Where the arm runs on into the
            // next cell of the same piece, only its very last block has to be in line.
            boolean joined = (t.joined & (1 << s)) != 0;
            int steps = Math.max(1, n - 1 - (joined ? 0 : 3));
            int[] across = new int[n], h = new int[n];
            int step = dogleg ? 99 : jagged ? 2 : 1;
            double a1 = (rng.nextDouble() * 2 - 1) * wander * 0.9, a2 = (rng.nextDouble() * 2 - 1) * wander * 0.6;
            int j1 = (int) (steps * (0.2 + rng.nextDouble() * 0.2)), j2 = (int) (steps * (0.6 + rng.nextDouble() * 0.2));
            int jog = wander == 0 || rng.nextInt(3) == 0 ? 0 : (rng.nextBoolean() ? 1 : -1) * (2 + rng.nextInt(Math.max(1, wander - 1)));
            int hold = 0;
            double held = 0;
            across[0] = a0;
            for (int i = 1; i < n; i++) {
                if (i >= steps || wander == 0) {
                    across[i] = i >= steps ? 0 : clamp(0, across[i - 1] - 1, across[i - 1] + 1);
                    continue;
                }
                double f = (double) i / steps, target;
                if (dogleg) target = i >= j1 && i < j2 ? jog : 0;
                else if (jagged) {
                    if (hold-- <= 0) {
                        hold = 1 + rng.nextInt(3);
                        held = (rng.nextDouble() * 2 - 1) * wander;
                    }
                    target = held;
                } else {
                    double ease = f * f * (3 - 2 * f);
                    target = a0 * (1 - ease) + a1 * Math.sin(Math.PI * f) + a2 * Math.sin(2 * Math.PI * f);
                }
                int v = clamp((int) Math.round(target), across[i - 1] - step, across[i - 1] + step);
                int back = dogleg ? 99 : (steps - i) * step; // it must still get back into line by the end
                across[i] = clamp(clamp(v, -back, back), -5, 5);
            }
            int hHold = 0, hHeld = 0;
            for (int i = 1; i < n; i++) {
                if (relief == 0 || i <= 2 || i >= steps) {
                    h[i] = i >= steps ? 0 : clamp(0, h[i - 1] - 1, h[i - 1] + 1);
                    continue;
                }
                if (hHold-- <= 0) {
                    hHold = 2 + rng.nextInt(3);
                    hHeld = rng.nextInt(relief + relief / 2 + 1) - relief / 2;
                }
                int v = clamp(hHeld, h[i - 1] - 1, h[i - 1] + 1);
                int back = steps - i;
                h[i] = clamp(v, -back, back);
            }
            int[] lo = new int[n], hi = new int[n];
            for (int i = 0; i < n; i++) {
                int before = across[Math.max(0, i - 1)];
                lo[i] = Math.min(across[i], before) - 1;
                hi[i] = Math.max(across[i], before) + 1;
                if (jagged && i > 0 && i < steps) {
                    if (rng.nextInt(4) == 0) lo[i]--;
                    if (rng.nextInt(4) == 0) hi[i]++;
                }
                sh.top = Math.max(sh.top, h[i]);
                sh.bottom = Math.min(sh.bottom, h[i]);
            }
            sh.lo[s] = lo;
            sh.hi[s] = hi;
            sh.height[s] = h;
        }
        return sh;
    }
}
