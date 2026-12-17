package dev.nightblock;

import java.util.Random;

/**
 * The outline and underside of a sky island, worked out from a style name, a core radius and a seed. Pure arithmetic
 * (no Minecraft classes) so it can be tried on its own. The disc of the core radius is always solid ground: the stall,
 * the machines and the gun boards stand there. Everything a style adds lies outside it.
 */
final class IslandShape {
    static final String[] STYLES = {"round", "rugged", "long", "crescent", "twin", "tiered"};
    static final int NONE = -99;

    final String style;
    /** Core radius (2..6) and how far the island reaches from its centre at most. */
    final int r, ext;
    /** For each column [dx + ext][dz + ext]: how far its top is above the island's level (NONE = no ground), and its depth. */
    final int[][] top, depth;

    private IslandShape(String style, int r, int ext) {
        this.style = style;
        this.r = r;
        this.ext = ext;
        int n = 2 * ext + 1;
        top = new int[n][n];
        depth = new int[n][n];
    }

    boolean has(int dx, int dz) {
        return Math.abs(dx) <= ext && Math.abs(dz) <= ext && top[dx + ext][dz + ext] != NONE;
    }

    int top(int dx, int dz) {
        return has(dx, dz) ? top[dx + ext][dz + ext] : NONE;
    }

    int depth(int dx, int dz) {
        return has(dx, dz) ? depth[dx + ext][dz + ext] : 0;
    }

    /** True on the core disc, where things are built. */
    boolean core(int dx, int dz) {
        return dx * dx + dz * dz <= (r + 0.5) * (r + 0.5);
    }

    int columns() {
        int c = 0;
        for (int[] row : top) for (int v : row) if (v != NONE) c++;
        return c;
    }

    static IslandShape make(String style, int radius, Random rng) {
        int r = Math.max(2, Math.min(6, radius));
        String s = style == null ? "" : style.trim().toLowerCase(java.util.Locale.ROOT);
        if (s.isEmpty() || s.equals("random")) s = STYLES[1 + rng.nextInt(STYLES.length - 1)];
        boolean known = false;
        for (String k : STYLES) if (k.equals(s)) known = true;
        if (!known) s = "rugged";
        int ext = s.equals("round") ? r : r + 5;
        IslandShape sh = new IslandShape(s, r, ext);

        double core = r + 0.5;
        double phi = rng.nextDouble() * Math.PI * 2;               // the direction a style leans towards
        double a1 = 0.3 + rng.nextDouble() * 0.6, a2 = 0.4 + rng.nextDouble() * 0.6, a3 = 0.2 + rng.nextDouble() * 0.4;
        double p1 = rng.nextDouble() * 6.283, p2 = rng.nextDouble() * 6.283, p3 = rng.nextDouble() * 6.283;
        double stretch = 2.0 + rng.nextDouble() * 2.0;             // long: extra length each way
        double lobeR = Math.max(1.8, r - 0.5 - rng.nextDouble()), lobeD = r + 1.5 + rng.nextDouble();   // twin
        double cx = Math.cos(phi), cz = Math.sin(phi);

        for (int dx = -ext; dx <= ext; dx++) {
            for (int dz = -ext; dz <= ext; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz), th = Math.atan2(dz, dx);
                double wobble = a1 * Math.sin(th + p1) + a2 * Math.sin(2 * th + p2) + a3 * Math.sin(3 * th + p3);
                boolean in = dist <= core;
                int lift = 0;
                switch (s) {
                    case "round" -> { }
                    case "rugged" -> in |= dist <= core + 1.3 + wobble;
                    case "long" -> {
                        double u = dx * cx + dz * cz, v = -dx * cz + dz * cx;       // along and across the long axis
                        double a = core + stretch + 0.5 * wobble, b = core - 0.3 + 0.4 * wobble;
                        in |= (u * u) / (a * a) + (v * v) / (b * b) <= 1;
                    }
                    case "crescent" -> {
                        // A wide disc with a bay bitten out of one side: two horns around open air.
                        double bx = dx - cx * (core + 2.6), bz = dz - cz * (core + 2.6);
                        in |= dist <= core + 2.8 + 0.4 * wobble && Math.sqrt(bx * bx + bz * bz) > core + 0.9;
                    }
                    case "twin" -> {
                        double lx = dx - cx * lobeD, lz = dz - cz * lobeD;
                        in |= Math.sqrt(lx * lx + lz * lz) <= lobeR + 0.5 + 0.3 * wobble;
                        in |= dist <= core + 0.6 + 0.5 * wobble;
                    }
                    case "tiered" -> {
                        in |= dist <= core + 1.6 + wobble;
                        double off = Math.abs(Math.atan2(Math.sin(th - phi), Math.cos(th - phi)));
                        if (dist > core && off < 1.25) lift = dist > core + 1.5 && off < 0.7 ? 2 : 1;
                    }
                }
                sh.top[dx + ext][dz + ext] = in ? lift : NONE;
            }
        }
        if (s.equals("tiered")) sh.ramp();

        // Underside: deeper towards the middle, like a cone, with a few longer spikes.
        int n = 2 * ext + 1;
        int[][] edge = new int[n][n];
        for (int[] row : edge) java.util.Arrays.fill(row, 99);
        for (int pass = 0; pass < 2 * n; pass++) {
            boolean changed = false;
            for (int x = 0; x < n; x++) {
                for (int z = 0; z < n; z++) {
                    int want;
                    if (sh.top[x][z] == NONE) want = 0;
                    else {
                        int m = 99;
                        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                            int ax = x + d[0], az = z + d[1];
                            m = Math.min(m, ax < 0 || az < 0 || ax >= n || az >= n ? 0 : edge[ax][az]);
                        }
                        want = m + 1;
                    }
                    if (want < edge[x][z]) {
                        edge[x][z] = want;
                        changed = true;
                    }
                }
            }
            if (!changed) break;
        }
        for (int x = 0; x < n; x++) {
            for (int z = 0; z < n; z++) {
                if (sh.top[x][z] == NONE) continue;
                int e = edge[x][z];
                int d;
                if (s.equals("round")) {
                    // The old island exactly: an upside-down cone.
                    double dist = Math.sqrt((x - ext) * (x - ext) + (z - ext) * (z - ext));
                    d = 1;
                    for (int layer = 1; layer <= r; layer++) if (dist <= Math.max(0.5, r + 0.5 - layer * 1.1)) d = layer + 1;
                } else {
                    d = 1 + (int) Math.round((e - 1) * 1.15) + (rng.nextInt(4) == 0 ? 1 : 0);
                    if (e >= 2 && rng.nextInt(9) == 0) d += 1 + rng.nextInt(3);
                    d = Math.min(d, r + 4);
                }
                sh.depth[x][z] = Math.max(1, d);
            }
        }
        return sh;
    }

    /** A raised part must be reachable: every +2 column needs a +1 neighbour, or it is lowered. */
    private void ramp() {
        int n = 2 * ext + 1;
        for (int x = 0; x < n; x++) {
            for (int z = 0; z < n; z++) {
                if (top[x][z] != 2) continue;
                boolean step = false;
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int ax = x + d[0], az = z + d[1];
                    if (ax >= 0 && az >= 0 && ax < n && az < n && top[ax][az] == 1) step = true;
                }
                if (!step) top[x][z] = 1;
            }
        }
    }

    /** Try it: java IslandShape.java [radius] [seed] prints every style from above (digits: depth, capitals: raised). */
    public static void main(String[] args) {
        int r = args.length > 0 ? Integer.parseInt(args[0]) : 3;
        long seed = args.length > 1 ? Long.parseLong(args[1]) : 1;
        for (String style : STYLES) {
            IslandShape sh = make(style, r, new Random(seed * 31 + style.hashCode()));
            System.out.println(style + "  (" + sh.columns() + " columns)");
            for (int dz = -sh.ext; dz <= sh.ext; dz++) {
                StringBuilder sb = new StringBuilder();
                for (int dx = -sh.ext; dx <= sh.ext; dx++) {
                    if (!sh.has(dx, dz)) sb.append(" .");
                    else {
                        int d = Math.min(9, sh.depth(dx, dz));
                        char c = sh.top(dx, dz) == 2 ? 'B' : sh.top(dx, dz) == 1 ? 'A' : sh.core(dx, dz) ? (char) ('0' + d) : (char) ('0' + d);
                        sb.append(dx == 0 && dz == 0 ? " @" : (sh.core(dx, dz) ? " " : "'") + c);
                    }
                }
                if (sb.toString().replace(" .", "").length() > 0) System.out.println(sb);
            }
            System.out.println();
        }
    }
}
