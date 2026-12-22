package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Development only (left out of the jar with SimRun): checks a bite of the Coil. "mark cx,cz,level [more] seconds"
 * marks exactly those pieces, "snap" remembers every block round the marked ones, "diff" says what is left inside
 * them and what changed outside them.
 */
public final class SimRunBite {
    private SimRunBite() {}

    private static final Map<Long, BlockState> before = new HashMap<>();
    private static java.util.List<net.minecraft.world.phys.AABB> boxes = java.util.List.of();
    private static int x0, x1, y0, y1, z0, z1;

    public static String run(MinecraftServer server, String arg) {
        ServerLevel level = server.overworld();
        GameState gs = GameState.get(level);
        String[] a = arg.split(" ");
        switch (a[0]) {
            case "list" -> {
                StringBuilder sb = new StringBuilder();
                for (GameState.Tile t : gs.tiles) {
                    BlockPos c = Grid.centre(gs, t.cx, t.cz, t.level);
                    sb.append("\n    ").append(t.cx).append(',').append(t.cz).append(',').append(t.level).append(' ').append(t.kind).append(' ').append(t.island)
                            .append(" at ").append(c.toShortString()).append(Devour.edible(gs, t) ? "" : " (not eaten)");
                }
                return sb.toString();
            }
            case "mark" -> {
                Devour d = Devour.get(level);
                d.run = gs.run;
                d.marked.clear();
                for (int i = 1; i < a.length - 1; i++) d.marked.add(a[i]);
                d.markedAt = level.getGameTime();
                d.biteAt = d.markedAt + Integer.parseInt(a[a.length - 1]) * 20L;
                d.setDirty();
                return "marked " + d.marked;
            }
            case "stack" -> {
                // Hangs an unmarked piece of road over (or under) a cell: stone, 5 deep, with a wall 6 high.
                String[] k = a[1].split(",");
                GameState.Tile t = new GameState.Tile();
                t.cx = Integer.parseInt(k[0]);
                t.cz = Integer.parseInt(k[1]);
                t.level = Integer.parseInt(k[2]);
                gs.tiles.add(t);
                BlockPos c = Grid.centre(gs, t.cx, t.cz, t.level);
                for (BlockPos p : BlockPos.betweenClosed(c.offset(-9, -4, -3), c.offset(9, 0, 3))) level.setBlock(p, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
                for (BlockPos p : BlockPos.betweenClosed(c.offset(-9, 1, -3), c.offset(9, 6, -3))) level.setBlock(p, net.minecraft.world.level.block.Blocks.BRICKS.defaultBlockState(), 2);
                gs.setDirty();
                return "hung at " + c.toShortString();
            }
            case "snap" -> {
                boxes = Devour.boxesNow(level, gs);
                if (boxes.isEmpty()) return "nothing marked";
                x0 = y0 = z0 = Integer.MAX_VALUE;
                x1 = y1 = z1 = Integer.MIN_VALUE;
                for (var b : boxes) {
                    x0 = Math.min(x0, (int) b.minX - 20);
                    y0 = Math.min(y0, (int) b.minY - 14);
                    z0 = Math.min(z0, (int) b.minZ - 20);
                    x1 = Math.max(x1, (int) b.maxX + 20);
                    y1 = Math.max(y1, (int) b.maxY + 14);
                    z1 = Math.max(z1, (int) b.maxZ + 20);
                }
                before.clear();
                for (BlockPos p : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) {
                    BlockState s = level.getBlockState(p);
                    if (!s.isAir()) before.put(p.asLong(), s);
                }
                return "boxes " + boxes + ", " + before.size() + " blocks round them";
            }
            case "diff" -> {
                Map<String, Integer> left = new TreeMap<>(), lost = new TreeMap<>(), grown = new TreeMap<>();
                int in = 0;
                BlockPos lostAt = null;
                for (BlockPos p : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) {
                    BlockState s = level.getBlockState(p), was = before.get(p.asLong());
                    boolean inside = Devour.eats(level, gs, boxes, p);
                    if (inside) {
                        if (was != null) in++;
                        if (!s.isAir()) left.merge(name(s) + " " + p.toShortString() + " was " + (was == null ? "air" : name(was)), 1, Integer::sum);
                    } else if (was != null && !was.is(s.getBlock())) {
                        lost.merge(name(was) + ">" + name(s), 1, Integer::sum);
                        lostAt = p.immutable();
                    } else if (was == null && !s.isAir()) grown.merge(name(s), 1, Integer::sum);
                }
                return in + " blocks were in the bite; left inside " + left.size() + " " + left.keySet().stream().limit(8).toList()
                        + "; changed outside " + lost + (lostAt == null ? "" : " e.g. " + lostAt.toShortString()) + "; new outside " + grown;
            }
        }
        return "?";
    }

    private static String name(BlockState s) {
        return BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
    }
}
