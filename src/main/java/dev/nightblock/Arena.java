package dev.nightblock;

import dev.nightblock.Guardians.Tollkeeper;
import dev.nightblock.GameState.RunPlayer;
import dev.nightblock.GameState.Structure;
import dev.nightblock.NbConfig.Settings;
import dev.nightblock.NbConfig.StructureDef;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * The guardians' arenas (0.140.0; the plan is boss-arena-design.md). The first is the Toll Bridge, under the Tollkeep:
 * from the vault a stair winds down inside a stone tower hanging under the island, into a gatehouse, and out of the
 * gatehouse runs a great bridge over the void, fifteen blocks wide and forty long, to a dark gatehouse at the far end.
 * The Tollkeeper (Guardians) stands at the toll gate halfway along.
 *
 * Positions are given along the bridge (u: 0 at the gatehouse's mouth, growing towards the far end) and across it (v),
 * and turned to match the keep, whose vault the stair starts from.
 *
 * The fight: walking through the mist in the gatehouse's mouth starts it, by day. The guardian's name, a bar, a sting
 * and his music. Anyone can walk in later to help, but nobody inside gets back out through the mist until it ends.
 * Downs and revives work as at night. If everyone inside is down, it is a retreat: all wake at the mist with a little
 * health and he is back at his gate, whole. Falling off the bridge is caught: you come back at the mist (downed, in
 * a fight). The arena's blocks cannot be broken or built on (Areas). At half health he roars and the bridge's edges
 * start to crumble away into the void, and his helpers come out of the far gatehouse.
 */
final class Arena {
    private Arena() {}

    static final String TOLL_BRIDGE = "toll_bridge";
    static final String BOSS = "nb_arena_boss", HELPER = "nb_arena_helper";

    // The Toll Bridge, along u.
    private static final int BACK = -7, MOUTH = -1, LENGTH = 40, FAR_BACK = LENGTH + 6, GATE = 20, HALF = 7;
    /** The stair's middle post, in the near gatehouse (and under the keep's vault). */
    private static final int STAIR_U = -4, STAIR_V = 0;
    private static final int[][] RING = {{1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}};
    private static final int[] BELL_U = {2, LENGTH - 3}, BELL_V = {-5, 5};
    private static final int LIFT_U = -6, LIFT_V = 5;

    private static final Block[] DECK = {Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS,
            Blocks.MOSSY_STONE_BRICKS, Blocks.ANDESITE};
    private static final Block[] DARK = {Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS, Blocks.DEEPSLATE_TILES};

    /** One arena's fight, while the server runs. */
    private static final class Fight {
        boolean active, started, phaseTwo;
        @Nullable
        UUID boss;
        ServerBossEvent bar;
        /** Which side of the mist each player was on at the last look. */
        final Map<UUID, Boolean> inside = new HashMap<>();
        final Map<UUID, Integer> onLift = new HashMap<>();
        final Set<UUID> heard = new HashSet<>();
        final long[] bellReady = new long[2];
        boolean bellTold;
        int emptyTicks, helperIn;
        /** The crumbling edge: stretches still to go (side, first u), the one cracking now and when it falls. */
        final List<int[]> crumble = new ArrayList<>();
        @Nullable
        int[] cracking;
        long fallsAt, nextCrack;
    }

    private static final Map<String, Fight> FIGHTS = new HashMap<>();

    // ---------------------------------------------------------------- where things are

    /**
     * A block of the arena: u along the bridge, v across it, at world height y. The arena is laid out from its stair,
     * which is always under the vault (where the keep's own frame puts a = -2, b = 0); its bridge runs towards
     * arenaSide, whichever of the four ways had room for it.
     */
    private static BlockPos at(BlockPos c, int side, int aside, int u, int v, int y) {
        BlockPos o = Structures.at(c, side, -2, 0, 0);
        int px = aside % 2 == 0 ? 1 : 0, pz = 1 - px, du = u - STAIR_U, dv = v - STAIR_V;
        return new BlockPos(o.getX() + Grid.DX[aside] * du + px * dv, y, o.getZ() + Grid.DZ[aside] * du + pz * dv);
    }

    private static BlockPos at(Structure s, int u, int v, int y) {
        return at(s.center, s.side, s.arenaSide, u, v, y);
    }

    /** Where a point is, along and across the bridge. */
    private static double[] local(Structure s, double x, double z) {
        BlockPos o = Structures.at(s.center, s.side, -2, 0, 0);
        int as = s.arenaSide, px = as % 2 == 0 ? 1 : 0, pz = 1 - px;
        double rx = x - (o.getX() + 0.5), rz = z - (o.getZ() + 0.5);
        return new double[]{rx * Grid.DX[as] + rz * Grid.DZ[as] + STAIR_U, rx * px + rz * pz + STAIR_V};
    }

    private static Vec3 centre(Structure s, int u, int v, int y) {
        BlockPos p = at(s, u, v, y);
        return new Vec3(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
    }

    /** The way along the bridge (towards the far end), as a facing. */
    private static float yawAlong(Structure s) {
        return (float) Math.toDegrees(Math.atan2(-Grid.DX[s.arenaSide], Grid.DZ[s.arenaSide]));
    }

    /** True while p is in the arena: the gatehouses, the bridge, the air round it, or the stair's tower. */
    private static boolean inRegion(Structure s, double x, double y, double z) {
        double[] l = local(s, x, z);
        if (l[0] >= BACK - 1 && l[0] <= FAR_BACK + 1 && Math.abs(l[1]) <= HALF + 2 && y >= s.deck - 16 && y <= s.deck + 9) return true;
        return Math.abs(l[0] - STAIR_U) <= 2.5 && Math.abs(l[1] - STAIR_V) <= 2.5 && y > s.deck && y <= s.center.getY();
    }

    /** True when p is below the arena, over the void, near enough that it fell from it. */
    private static boolean fellFrom(Structure s, double x, double y, double z) {
        double[] l = local(s, x, z);
        return l[0] >= BACK - 12 && l[0] <= FAR_BACK + 12 && Math.abs(l[1]) <= HALF + 24 && y < s.deck - 6 && y > s.deck - 120;
    }

    private static boolean pastMist(Structure s, double x, double z) {
        return local(s, x, z)[0] > MOUTH + 0.5;
    }

    @Nullable
    private static Structure arenaOf(ServerLevel level, double x, double y, double z) {
        GameState gs = GameState.get(level.getServer());
        for (Structure s : gs.structures) if (!s.arena.isEmpty() && inRegion(s, x, y, z)) return s;
        return null;
    }

    // ---------------------------------------------------------------- building

    static boolean wants(StructureDef sd) {
        return NbConfig.settings.arenas && sd != null && TOLL_BRIDGE.equals(sd.arena) && "keep".equals(Structures.kind(sd));
    }

    /**
     * Where the arena goes under a structure at c: {the deck's height, the way the bridge runs}, or null when there is
     * no room. As high as it can be (a shorter stair) while staying well below the lowest islands the map can ever have,
     * and running out from the stair whichever way is clear (water falling from an island above can be in the way).
     */
    static int[] place(ServerLevel level, GameState gs, BlockPos c, int side) {
        String first = null;
        for (int turn : new int[]{0, 1, 3, 2}) {
            int as = (side + turn) % 4;
            int d = deckFor(level, gs, c, side, as);
            if (d != Integer.MIN_VALUE) return new int[]{d, as};
            if (first == null) first = why;
        }
        why = first;
        return null;
    }

    /** Why the last deckFor said no (for /nb debug arena). */
    private static String why = "";

    private static int deckFor(ServerLevel level, GameState gs, BlockPos c, int side, int as) {
        why = "";
        int lowest = gs.origin.getY() - Grid.levelHeight() - 20;
        int d = Math.min(c.getY() - 22, lowest);
        if (d - 16 < level.getMinBuildHeight() + 4) {
            why = "too near the bottom of the world (deck " + d + ")";
            return Integer.MIN_VALUE;
        }
        int solid = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int u = BACK - 1; u <= FAR_BACK + 1; u++) for (int v = -HALF - 2; v <= HALF + 2; v++) for (int y = d - 14; y <= d + 9; y += 2) {
            m.set(at(c, side, as, u, v, y));
            if (!level.getBlockState(m).isAir() && ++solid > 20) {
                why = "the bridge's space is taken (" + level.getBlockState(m).getBlock().getName().getString() + " at " + m.toShortString() + ", deck " + d + ")";
                return Integer.MIN_VALUE;
            }
        }
        for (int y = d + 9; y <= c.getY() - 7; y++) for (int du = -2; du <= 2; du++) for (int dv = -2; dv <= 2; dv++) {
            m.set(at(c, side, as, STAIR_U + du, STAIR_V + dv, y));
            if (!level.getBlockState(m).isAir() && ++solid > 20) {
                why = "the stair's space is taken (" + level.getBlockState(m).getBlock().getName().getString() + " at " + m.toShortString() + ")";
                return Integer.MIN_VALUE;
            }
        }
        return d;
    }

    private static void set(ServerLevel level, BlockPos p, BlockState st) {
        if (!level.getBlockState(p).equals(st)) level.setBlock(p, st, 2);
    }

    private static void set(ServerLevel level, BlockPos p, Block b) {
        set(level, p, b.defaultBlockState());
    }

    private static Block pick(Block[] from, Random rng) {
        return from[rng.nextInt(from.length)];
    }

    /** Builds the whole arena for a structure that has just been recorded with its deck height. */
    static void build(ServerLevel level, Structure s) {
        Random rng = new Random(s.center.asLong() * 31 + 7);
        int d = s.deck, top = s.center.getY() - 4;
        // The stair: a post in the middle and a step on each of the eight blocks round it, one lower every time.
        for (int y = d + 1; y <= top; y++) {
            for (int[] r : RING) set(level, at(s, STAIR_U + r[0], STAIR_V + r[1], y), Blocks.AIR);
            set(level, at(s, STAIR_U, STAIR_V, y), y == top ? Blocks.DEEPSLATE_TILES : y % 4 == 0 ? Blocks.CHISELED_DEEPSLATE : Blocks.POLISHED_DEEPSLATE);
        }
        for (int k = 0; top - k >= d; k++) {
            int[] r = RING[k % 8];
            int y = top - k;
            set(level, at(s, STAIR_U + r[0], STAIR_V + r[1], y), k == 0 ? Blocks.DEEPSLATE_TILES : Blocks.POLISHED_DEEPSLATE);
            // A little light every so often, two blocks over a step.
            if (k % 4 == 2 && y + 2 <= top - 1) {
                BlockPos l = at(s, STAIR_U + r[0], STAIR_V + r[1], y + 2);
                if (level.getBlockState(l).isAir()) set(level, l, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 11));
            }
        }
        // The tower round it, hanging under the island down to the gatehouse roof, with barred slits towards the bridge.
        for (int y = d + 7; y <= s.center.getY() - 5; y++) for (int du = -2; du <= 2; du++) for (int dv = -2; dv <= 2; dv++) {
            if (Math.abs(du) != 2 && Math.abs(dv) != 2) continue;
            BlockPos p = at(s, STAIR_U + du, STAIR_V + dv, y);
            if (y > d + 7 && !level.getBlockState(p).isAir() && y >= s.center.getY() - 6) continue;   // the island's own rock
            boolean slit = du == 2 && dv == 0 && y > d + 8 && (y - d) % 5 == 0;
            set(level, p, slit ? Blocks.IRON_BARS.defaultBlockState() : pick(DARK, rng).defaultBlockState());
        }
        for (int dv = -1; dv <= 1; dv++) {   // hanging stones under the tower's foot
            if (rng.nextBoolean()) set(level, at(s, STAIR_U - 2, STAIR_V + dv * 2, d + 6), Blocks.POINTED_DRIPSTONE.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.PointedDripstoneBlock.TIP_DIRECTION, Direction.DOWN));
        }
        gatehouse(level, s, rng, BACK, MOUTH, true);
        gatehouse(level, s, rng, LENGTH + 0, FAR_BACK, false);
        bridge(level, s);
        // Walls and bars join up with what is beside them.
        for (int u = BACK; u <= FAR_BACK; u++) for (int v = -HALF; v <= HALF; v++) for (int y = d + 1; y <= d + 3; y++) fit(level, at(s, u, v, y));
        for (int y = d + 7; y <= s.center.getY() - 5; y++) fit(level, at(s, STAIR_U + 2, STAIR_V, y));

        Structures.label(level, at(s, MOUTH, 0, d + 6), "The Toll Bridge", ChatFormatting.GOLD, true, Structures.LABEL_TAG);
        Structures.label(level, at(s, LIFT_U, LIFT_V, d + 2), "Stand here to go back up", ChatFormatting.GRAY, false, Structures.LABEL_TAG);
        protect(level, s);
    }

    private static void fit(ServerLevel level, BlockPos p) {
        BlockState st = level.getBlockState(p);
        if (st.is(Blocks.STONE_BRICK_WALL) || st.is(Blocks.IRON_BARS) || st.is(Blocks.DEEPSLATE_BRICK_WALL)) {
            set(level, p, Block.updateFromNeighbourShapes(st, level, p));
        }
    }

    /** Its blocks cannot be broken or built on: no pillaring up, digging in or pits. */
    static void protect(ServerLevel level, Structure s) {
        BlockPos a = at(s, BACK - 1, -HALF - 1, s.deck - 14), b = at(s, FAR_BACK + 1, HALF + 1, s.deck + 8);
        Areas.addRun(level.getServer(), s.name + " - the bridge", a, b);
        Areas.addRun(level.getServer(), s.name + " - the stair", at(s, STAIR_U - 2, STAIR_V - 2, s.deck + 8), at(s, STAIR_U + 2, STAIR_V + 2, s.center.getY() - 5));
    }

    /** A gatehouse from u0 to u1 (the near one has its mouth at u1, the far one at u0). */
    private static void gatehouse(ServerLevel level, Structure s, Random rng, int u0, int u1, boolean near) {
        int d = s.deck, mouth = near ? u1 : u0, back = near ? u0 : u1;
        for (int u = u0; u <= u1; u++) for (int v = -HALF; v <= HALF; v++) {
            boolean stair = near && Math.abs(u - STAIR_U) <= 1 && Math.abs(v - STAIR_V) <= 1;
            set(level, at(s, u, v, d), Blocks.DEEPSLATE_TILES);
            set(level, at(s, u, v, d - 1), pick(DARK, rng));
            boolean wall = u == back || Math.abs(v) == HALF || (u == mouth && (Math.abs(v) >= 4));
            for (int y = d + 1; y <= d + 6; y++) {
                boolean arch = u == mouth && Math.abs(v) <= 3 && (y >= d + 5 || (y == d + 4 && Math.abs(v) == 3));
                if (stair) {
                    if (!(u == STAIR_U && v == STAIR_V) && !level.getBlockState(at(s, u, v, y)).is(Blocks.POLISHED_DEEPSLATE)) set(level, at(s, u, v, y), Blocks.AIR);
                    continue;
                }
                set(level, at(s, u, v, y), wall || arch ? pick(DARK, rng) : Blocks.AIR);
            }
            // The roof, with the stair coming down through it.
            if (!stair) set(level, at(s, u, v, d + 7), pick(DARK, rng));
        }
        if (near) {
            for (int[] l : new int[][]{{BACK + 1, -5}, {BACK + 1, 5}, {MOUTH - 1, -5}, {MOUTH - 1, 5}}) {
                set(level, at(s, l[0], l[1], d + 6), Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            }
            set(level, at(s, LIFT_U, LIFT_V, d), Blocks.LODESTONE);
            set(level, at(s, LIFT_U, LIFT_V, d + 4), Blocks.CHAIN.defaultBlockState());
            set(level, at(s, LIFT_U, LIFT_V, d + 5), Blocks.CHAIN.defaultBlockState());
            set(level, at(s, LIFT_U, LIFT_V, d + 6), Blocks.CHAIN.defaultBlockState());
        } else {
            // The far one is dark: one lantern, deep inside.
            set(level, at(s, FAR_BACK - 1, 0, d + 6), Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            for (int v : new int[]{-5, 5}) set(level, at(s, FAR_BACK - 1, v, d + 1), Blocks.COBWEB);
        }
        // Chains hanging from under the floor into the void.
        for (int i = 0; i < 4; i++) {
            int u = u0 + rng.nextInt(u1 - u0 + 1), v = -HALF + rng.nextInt(2 * HALF + 1);
            for (int k = 2; k <= 3 + rng.nextInt(4); k++) set(level, at(s, u, v, d - k), Blocks.CHAIN);
        }
    }

    /**
     * The bridge itself, from the near gatehouse's mouth to the far one's: the deck, its low walls with lamp posts, the
     * piers hanging under it, the toll gate halfway, a fallen statue and an overturned cart for cover, and the two
     * toll bells. Always built the same for a structure, so it can be built again after a fight to mend the edges.
     */
    private static void bridge(ServerLevel level, Structure s) {
        Random rng = new Random(s.center.asLong() * 17 + 3);
        int d = s.deck;
        for (int u = 0; u < LENGTH; u++) for (int v = -HALF; v <= HALF; v++) {
            int av = Math.abs(v);
            set(level, at(s, u, v, d), v == 0 && u % 2 == 0 ? Blocks.POLISHED_ANDESITE : pick(DECK, rng));
            set(level, at(s, u, v, d - 1), av >= 6 ? Blocks.STONE_BRICKS : pick(DECK, rng));
            if (av >= 5) set(level, at(s, u, v, d - 2), av == 5 ? Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.StairBlock.HALF, net.minecraft.world.level.block.state.properties.Half.TOP)
                    .setValue(net.minecraft.world.level.block.StairBlock.FACING, sideways(s, v)) : Blocks.STONE_BRICKS.defaultBlockState());
            for (int y = d + 1; y <= d + 5; y++) {
                BlockPos p = at(s, u, v, y);
                if (!level.getBlockState(p).is(Blocks.CHEST)) set(level, p, Blocks.AIR);   // the prize chest stays
            }
            if (av == HALF) {
                boolean post = u % 5 == 2;
                if (post) {
                    set(level, at(s, u, v, d + 1), Blocks.STONE_BRICKS);
                    set(level, at(s, u, v, d + 2), Blocks.STONE_BRICKS);
                    set(level, at(s, u, v, d + 3), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
                } else if (rng.nextInt(8) != 0) {
                    set(level, at(s, u, v, d + 1), Blocks.STONE_BRICK_WALL);
                }
            }
        }
        // Piers: thick at the deck, narrowing as they hang down into the dark.
        for (int pu : new int[]{9, 19, 29}) for (int u = pu - 1; u <= pu + 1; u++) for (int k = 2; k <= 13; k++) {
            int w = 4 - k / 3;
            if (w < 0) break;
            for (int v = -w; v <= w; v++) set(level, at(s, u, v, d - k), k > 10 ? Blocks.MOSSY_STONE_BRICKS : pick(DECK, rng));
        }
        // The toll gate: a booth either side, roofed, and the old barrier pole broken across the way.
        for (int sideV : new int[]{-1, 1}) {
            for (int u = GATE - 1; u <= GATE + 1; u++) for (int v = 4; v <= 6; v++) {
                boolean corner = (u == GATE - 1 || u == GATE + 1) && (v == 4 || v == 6);
                for (int y = d + 1; y <= d + 4; y++) {
                    if (corner) set(level, at(s, u, v * sideV, y), Blocks.STONE_BRICKS);
                    else if (v == 6 || (y >= d + 3 && u != GATE)) set(level, at(s, u, v * sideV, y), Blocks.SPRUCE_PLANKS);
                }
            }
            for (int u = GATE - 2; u <= GATE + 2; u++) for (int v = 3; v <= HALF; v++) {
                set(level, at(s, u, v * sideV, d + 5), Blocks.DARK_OAK_SLAB);
            }
        }
        for (int v = -3; v <= -1; v++) set(level, at(s, GATE + 2, v, d + 1), Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, s.arenaSide % 2 == 0 ? Direction.Axis.X : Direction.Axis.Z));
        set(level, at(s, GATE + 3, 2, d + 1), Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, s.arenaSide % 2 == 0 ? Direction.Axis.Z : Direction.Axis.X));
        // A fallen statue: its plinth, its body lying along the bridge, its head rolled off.
        for (int v = -4; v <= -2; v++) set(level, at(s, 10, v, d + 1), Blocks.STONE_BRICKS);
        for (int u = 11; u <= 13; u++) set(level, at(s, u, -3, d + 1), Blocks.CHISELED_STONE_BRICKS);
        set(level, at(s, 12, -2, d + 1), Blocks.STONE_BRICK_SLAB);
        set(level, at(s, 12, -4, d + 1), Blocks.STONE_BRICK_SLAB);
        set(level, at(s, 15, -2, d + 1), Blocks.POLISHED_ANDESITE);
        // An overturned cart on its side, a wheel off.
        for (int u = 29; u <= 31; u++) for (int y = d + 1; y <= d + 2; y++) set(level, at(s, u, 3, y), Blocks.DARK_OAK_PLANKS);
        set(level, at(s, 29, 4, d + 1), Blocks.DARK_OAK_FENCE);
        set(level, at(s, 31, 4, d + 1), Blocks.DARK_OAK_FENCE);
        set(level, at(s, 33, 1, d + 1), Blocks.DARK_OAK_TRAPDOOR);
        set(level, at(s, 30, 2, d + 1), Blocks.BARREL);
        // The toll bells, one near each end, each under a little frame.
        for (int i = 0; i < 2; i++) {
            int u = BELL_U[i], v = BELL_V[i], out = v > 0 ? 1 : -1;
            for (int du : new int[]{-1, 1}) for (int y = d + 1; y <= d + 3; y++) set(level, at(s, u + du, v + out, y), Blocks.DARK_OAK_FENCE);
            for (int du = -1; du <= 1; du++) set(level, at(s, u + du, v + out, d + 4), Blocks.DARK_OAK_PLANKS);
            set(level, at(s, u, v, d + 4), Blocks.DARK_OAK_PLANKS);
            set(level, at(s, u, v, d + 3), Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING)
                    .setValue(BellBlock.FACING, sideways(s, 1)));
        }
    }

    /** A facing across the bridge, towards +v when v > 0. */
    private static Direction sideways(Structure s, int v) {
        int px = s.arenaSide % 2 == 0 ? 1 : 0, pz = 1 - px;
        Direction d = Direction.fromDelta(px, 0, pz);
        return v > 0 ? d : d.getOpposite();
    }

    // ---------------------------------------------------------------- the fight

    static void tick(ServerLevel level, GameState gs) {
        if (gs.structures.isEmpty()) return;
        for (Structure s : gs.structures) {
            if (s.arena.isEmpty()) continue;
            if (!level.isPositionEntityTicking(at(s, GATE, 0, s.deck))) continue;
            Fight f = FIGHTS.computeIfAbsent(s.name, k -> new Fight());
            if (!f.started) {
                // Once a server session: mend anything a fight left half done before a restart.
                f.started = true;
                bridge(level, s);
                clearHelpers(level, s);
            }
            tick(level, gs, s, f);
        }
    }

    private static void tick(ServerLevel level, GameState gs, Structure s, Fight f) {
        Settings set = NbConfig.settings;
        long gt = level.getGameTime();
        List<ServerPlayer> here = new ArrayList<>();
        for (ServerPlayer p : level.players()) if (inRegion(s, p.getX(), p.getY(), p.getZ())) here.add(p);
        boolean cleared = s.state == 2;

        if (!cleared && gt % 4 == 0 && !here.isEmpty()) mist(level, s, f.active);
        lift(level, gs, s, f, here);

        Tollkeeper boss = cleared ? null : boss(level, s, f, !here.isEmpty() || f.active);
        for (ServerPlayer p : here) {
            boolean now = pastMist(s, p.getX(), p.getZ());
            Boolean was = f.inside.put(p.getUUID(), now);
            if (was == null || p.isSpectator() || cleared || was == now) continue;
            if (!was) {
                // Through the mist, onto the bridge.
                if (f.active) join(level, s, f, p);
                else {
                    String no = refusal(level, gs);
                    if (no != null || boss == null) {
                        pushBack(s, p, false);
                        f.inside.put(p.getUUID(), false);
                        p.displayClientMessage(Component.literal(no != null ? no : "The mist will not part.").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
                    } else {
                        start(level, gs, s, f, boss, here);
                    }
                }
            } else if (f.active) {
                // Back through the mist, while he is awake: it will not let them.
                pushBack(s, p, true);
                f.inside.put(p.getUUID(), true);
                p.displayClientMessage(Component.literal("The mist will not let you go.").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
            }
        }
        f.inside.keySet().removeIf(id -> here.stream().noneMatch(p -> p.getUUID().equals(id)));
        if (!f.active) return;

        if (boss == null || !boss.isAlive()) {
            win(level, gs, s, f);
            return;
        }
        // The bar, for everyone in the arena.
        for (ServerPlayer p : here) if (!f.bar.getPlayers().contains(p)) f.bar.addPlayer(p);
        for (ServerPlayer p : new ArrayList<>(f.bar.getPlayers())) if (!here.contains(p)) f.bar.removePlayer(p);
        f.bar.setProgress(Math.max(0F, Math.min(1F, boss.getHealth() / boss.getMaxHealth())));
        for (ServerPlayer p : here) if (f.heard.add(p.getUUID())) music(p, f);
        f.heard.removeIf(id -> {
            if (here.stream().anyMatch(p -> p.getUUID().equals(id))) return false;
            ServerPlayer gone = level.getServer().getPlayerList().getPlayer(id);
            if (gone != null) musicOff(gone);
            return true;
        });

        // Nobody standing inside (all down, gone or fallen): fall back.
        if (fighters(s, here).isEmpty()) {
            if (++f.emptyTicks >= 40) {
                retreat(level, gs, s, f, boss, here);
                return;
            }
        } else f.emptyTicks = 0;
        // He does not leave his bridge.
        double[] bl = local(s, boss.getX(), boss.getZ());
        if (boss.getY() < s.deck - 4 || bl[0] < 0 || bl[0] > LENGTH || Math.abs(bl[1]) > HALF + 1) {
            Vec3 g = centre(s, GATE, 0, s.deck + 1);
            boss.teleportTo(g.x, g.y, g.z);
            boss.setDeltaMovement(Vec3.ZERO);
        }
        if (!f.phaseTwo && boss.getHealth() <= boss.getMaxHealth() * 0.5F) phaseTwo(level, s, f, boss, here);
        helpers(level, gs, s, f, here);
        if (f.phaseTwo && set.arenaCrumble) crumble(level, s, f, gt);
    }

    /** Why the mist will not part now, or null. */
    @Nullable
    private static String refusal(ServerLevel level, GameState gs) {
        if (gs.roundActive) return "Not by night. The mist will part again by day.";
        long t = level.getDayTime() % 24000L;
        int start = NbConfig.settings.nightStartTime;
        if (t >= start || start - t < NbConfig.settings.arenaNightMargin * 20L) return "Night is too close. The mist will part tomorrow.";
        return null;
    }

    /** The players inside the mist who are up and can fight. */
    private static List<ServerPlayer> fighters(Structure s, List<ServerPlayer> here) {
        List<ServerPlayer> out = new ArrayList<>();
        GameState gs = null;
        for (ServerPlayer p : here) {
            if (p.isSpectator() || !p.isAlive() || p.isCreative() || !pastMist(s, p.getX(), p.getZ())) continue;
            if (gs == null) gs = GameState.get(p.server);
            RunPlayer rp = gs.players.get(p.getUUID());
            if (rp != null && rp.downed) continue;
            out.add(p);
        }
        return out;
    }

    /** For the guardian: who it may go after. */
    static List<ServerPlayer> fighters(Mob boss) {
        if (!(boss.level() instanceof ServerLevel level)) return List.of();
        Structure s = byName(level, boss.getPersistentData().getString(Structures.OF));
        if (s == null) return List.of();
        List<ServerPlayer> here = new ArrayList<>();
        for (ServerPlayer p : level.players()) if (inRegion(s, p.getX(), p.getY(), p.getZ())) here.add(p);
        return fighters(s, here);
    }

    @Nullable
    private static Structure byName(ServerLevel level, String name) {
        return name == null || name.isEmpty() ? null : Structures.byName(GameState.get(level.getServer()), name);
    }

    /** For the guardian's charge: the point kept on the bridge, a little in from the edges and the ends. */
    static Vec3 keepOnDeck(Mob boss, Vec3 to) {
        if (!(boss.level() instanceof ServerLevel level)) return to;
        Structure s = byName(level, boss.getPersistentData().getString(Structures.OF));
        if (s == null) return to;
        double[] a = local(s, boss.getX(), boss.getZ()), b = local(s, to.x, to.z);
        double lim = FIGHTS.containsKey(s.name) && FIGHTS.get(s.name).phaseTwo ? HALF - 3 : HALF - 1.5;
        // Walk back along the line until the end is on the bridge.
        double k = 1.0;
        for (int i = 0; i < 20; i++) {
            double u = a[0] + (b[0] - a[0]) * k, v = a[1] + (b[1] - a[1]) * k;
            if (u >= 2 && u <= LENGTH - 2 && Math.abs(v) <= lim) break;
            k -= 0.05;
        }
        return boss.position().add(to.subtract(boss.position()).scale(Math.max(0, k)));
    }

    /** The guardian, found or made: asleep at his gate until the fight starts. */
    @Nullable
    private static Tollkeeper boss(ServerLevel level, Structure s, Fight f, boolean wanted) {
        Entity e = f.boss == null ? null : level.getEntity(f.boss);
        if (e instanceof Tollkeeper t && t.isAlive()) return t;
        if (!wanted) return null;
        AABB box = new AABB(at(s, BACK, -HALF, s.deck - 16)).minmax(new AABB(at(s, FAR_BACK, HALF, s.deck + 9)));
        for (Tollkeeper t : level.getEntitiesOfClass(Tollkeeper.class, box, m -> m.isAlive() && s.name.equals(m.getPersistentData().getString(Structures.OF)))) {
            if (f.boss == null || !t.getUUID().equals(f.boss)) {
                f.boss = t.getUUID();
                if (!f.active) t.sleep(centre(s, GATE, 0, s.deck + 1), yawAlong(s) + 180F);
            }
            return t;
        }
        if (f.active) return null;   // killed (or gone) in the fight: the fight is won
        Tollkeeper t = Guardians.TOLLKEEPER.get().create(level);
        if (t == null) return null;
        Vec3 g = centre(s, GATE, 0, s.deck + 1);
        StructureDef sd = Structures.def(s.name);
        t.moveTo(g.x, g.y, g.z, yawAlong(s) + 180F, 0);
        t.setYHeadRot(t.getYRot());
        t.setYBodyRot(t.getYRot());
        t.addTag(Structures.TAG);
        t.addTag(BOSS);
        t.getPersistentData().putString(Structures.OF, s.name);
        t.setCustomName(Component.literal(sd != null && sd.guardianName != null && !sd.guardianName.isEmpty() ? sd.guardianName : "The Tollkeeper").withStyle(ChatFormatting.GOLD));
        level.addFreshEntity(t);
        f.boss = t.getUUID();
        return t;
    }

    private static void start(ServerLevel level, GameState gs, Structure s, Fight f, Tollkeeper boss, List<ServerPlayer> here) {
        Settings set = NbConfig.settings;
        StructureDef sd = Structures.def(s.name);
        String name = boss.getCustomName() != null ? boss.getCustomName().getString() : "The Tollkeeper";
        int n = 0;
        for (ServerPlayer p : here) if (!p.isSpectator()) n++;
        double base = (sd == null ? 400 : sd.arenaHealth) + (sd == null ? 25 : sd.arenaHealthPerNight) * gs.round;
        double health = Math.max(20, base * (1 + set.arenaHealthPerPlayer * Math.max(0, n - 1)));
        AttributeInstance hp = boss.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(health);
        boss.setHealth((float) health);
        boss.asleep = false;
        boss.phaseTwo = false;
        // A night monster to the game's eyes, so Sentries shoot him and the handicap counts; he pays nothing himself.
        boss.getPersistentData().putBoolean(Game.WAVE, true);
        boss.getPersistentData().putInt(Game.EMERALDS, 0);
        f.active = true;
        f.phaseTwo = false;
        f.emptyTicks = 0;
        f.helperIn = 20 * 6;
        f.heard.clear();
        f.crumble.clear();
        f.cracking = null;
        f.bellReady[0] = f.bellReady[1] = 0;
        f.bellTold = false;
        if (f.bar != null) f.bar.removeAllPlayers();
        f.bar = new ServerBossEvent(Component.literal(name).withStyle(ChatFormatting.GOLD), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
        f.bar.setDarkenScreen(true);
        level.playSound(null, boss.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 3.0F, 0.5F);
        for (ServerPlayer p : here) {
            if (p.isSpectator()) continue;
            Game.title(p, Component.literal(name).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    Component.literal("Keeper of the Toll Bridge").withStyle(ChatFormatting.GRAY));
            Sfx.to(p, "guardian_stinger", 1.0F, 1.0F);
        }
        Notices.all(level, Notices.card(Items.BELL, ChatFormatting.GOLD, name + " wakes",
                "Ring a toll bell and he turns to it: hit his back!",
                name + " wakes on the Toll Bridge. Right-click a toll bell (one at each end) and he stamps off towards it: while he goes, hits on his back count for more. "
                        + "If everyone inside goes down, the team falls back and he waits at his gate, whole again.").logOnly());
        for (ServerPlayer p : here) if (!p.isSpectator()) Notices.to(p, Notices.card(Items.BELL, ChatFormatting.GOLD, "Ring the toll bells",
                "He turns to a ringing bell: hit his back!", ""));
    }

    private static void join(ServerLevel level, Structure s, Fight f, ServerPlayer p) {
        Game.title(p, Component.literal(f.bar.getName().getString()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                Component.literal("You join the fight").withStyle(ChatFormatting.GRAY));
        Sfx.to(p, "guardian_stinger", 0.8F, 1.0F);
    }

    private static void music(ServerPlayer p, Fight f) {
        Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Net.ArenaMusic("guardian_tollkeeper", f.phaseTwo ? NbConfig.settings.arenaPhaseTwoPitch : 1.0F));
    }

    private static void musicOff(ServerPlayer p) {
        Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Net.ArenaMusic("", 1.0F));
    }

    private static void phaseTwo(ServerLevel level, Structure s, Fight f, Tollkeeper boss, List<ServerPlayer> here) {
        f.phaseTwo = true;
        boss.enterPhaseTwo();
        f.helperIn = 20 * 3;
        for (ServerPlayer p : here) music(p, f);
        // The stretches of edge that will fall, in a random order: both sides, five blocks at a time, clear of the ends and the bells.
        Random rng = new Random(level.getGameTime());
        for (int side : new int[]{-1, 1}) for (int u = 4; u + 4 < LENGTH - 3; u += 5) {
            if (u <= GATE + 2 && u + 4 >= GATE - 2) continue;
            f.crumble.add(new int[]{side, u});
        }
        java.util.Collections.shuffle(f.crumble, rng);
        f.nextCrack = level.getGameTime() + 60;
        for (ServerPlayer p : here) if (!p.isSpectator()) {
            Game.title(p, Component.empty(), Component.literal("The bridge is breaking up! Keep to the middle.").withStyle(ChatFormatting.RED));
        }
    }

    /** One stretch of edge at a time: cracks and dust for two seconds, then it drops into the void. */
    private static void crumble(ServerLevel level, Structure s, Fight f, long gt) {
        int d = s.deck;
        if (f.cracking != null) {
            int side = f.cracking[0], u0 = f.cracking[1];
            if (gt % 4 == 0) for (int u = u0; u < u0 + 5; u++) for (int v = HALF - 1; v <= HALF; v++) {
                Vec3 c = centre(s, u, v * side, d + 1);
                level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.STONE_BRICKS.defaultBlockState()),
                        c.x, c.y + 0.1, c.z, 2, 0.4, 0.05, 0.4, 0);
                level.sendParticles(Guardians.warn(), c.x, c.y + 0.05, c.z, 1, 0.3, 0, 0.3, 0);
            }
            if (gt >= f.fallsAt) {
                level.playSound(null, at(s, u0 + 2, HALF * side, d), SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 3.0F, 0.5F);
                for (int u = u0; u < u0 + 5; u++) for (int v = HALF - 1; v <= HALF; v++) for (int y = d - 2; y <= d + 3; y++) {
                    BlockPos p = at(s, u, v * side, y);
                    BlockState st = level.getBlockState(p);
                    if (st.isAir() || st.is(Blocks.LIGHT)) continue;
                    if (y == d || y == d + 1) {
                        FallingBlockEntity fb = FallingBlockEntity.fall(level, p, st);
                        fb.dropItem = false;
                    } else level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                }
                f.cracking = null;
                f.nextCrack = gt + 20 * 4;
            }
            return;
        }
        if (gt < f.nextCrack || f.crumble.isEmpty()) return;
        f.cracking = f.crumble.remove(0);
        f.fallsAt = gt + 40;
        int side = f.cracking[0], u0 = f.cracking[1];
        for (int u = u0; u < u0 + 5; u++) for (int v = HALF - 1; v <= HALF; v++) {
            BlockPos p = at(s, u, v * side, d);
            level.setBlock(p, Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), 2);
        }
        level.playSound(null, at(s, u0 + 2, HALF * side, d), SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 2.5F, 0.4F);
    }

    /** His helpers: a few weak husks, from behind his gate at first and from the dark far gatehouse once the bridge breaks. */
    private static void helpers(ServerLevel level, GameState gs, Structure s, Fight f, List<ServerPlayer> here) {
        Settings set = NbConfig.settings;
        if (--f.helperIn > 0) return;
        f.helperIn = 20 * (f.phaseTwo ? set.arenaHelperSecondsPhaseTwo : set.arenaHelperSeconds);
        AABB box = new AABB(at(s, BACK, -HALF, s.deck - 16)).minmax(new AABB(at(s, FAR_BACK, HALF, s.deck + 9)));
        int alive = level.getEntitiesOfClass(Mob.class, box, m -> m.isAlive() && m.getTags().contains(HELPER)).size();
        int room = set.arenaHelperMax - alive;
        if (room <= 0) return;
        StructureDef sd = Structures.def(s.name);
        String id = sd != null && sd.guards != null && !sd.guards.isEmpty() ? sd.guards.get(0) : "minecraft:husk";
        ResourceLocation rl = ResourceLocation.tryParse(id);
        EntityType<?> type = rl != null && ForgeRegistries.ENTITY_TYPES.containsKey(rl) ? ForgeRegistries.ENTITY_TYPES.getValue(rl) : EntityType.HUSK;
        int n = Math.min(room, 1 + level.random.nextInt(2));
        for (int i = 0; i < n; i++) {
            Vec3 at = f.phaseTwo ? centre(s, LENGTH + 3, -2 + level.random.nextInt(5), s.deck + 1)
                    : centre(s, GATE + 4, level.random.nextBoolean() ? -3 : 3, s.deck + 1);
            Entity e = type.create(level);
            if (!(e instanceof Mob m)) {
                if (e != null) e.discard();
                continue;
            }
            m.moveTo(at.x, at.y, at.z, yawAlong(s) + 180F, 0);
            m.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.EVENT, null, null);
            m.setPersistenceRequired();
            Structures.sunproof(m);
            m.addTag(HELPER);
            m.getPersistentData().putString(Structures.OF, s.name);
            m.getPersistentData().putBoolean(Game.WAVE, true);
            m.getPersistentData().putInt(Game.EMERALDS, set.arenaHelperEmeralds);
            List<ServerPlayer> fs = fighters(s, here);
            if (!fs.isEmpty()) m.setTarget(fs.get(level.random.nextInt(fs.size())));
            level.addFreshEntity(m);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 1, at.z, 14, 0.3, 0.6, 0.3, 0.01);
        }
    }

    private static void clearHelpers(ServerLevel level, Structure s) {
        AABB box = new AABB(at(s, BACK, -HALF, s.deck - 40)).minmax(new AABB(at(s, FAR_BACK, HALF, s.deck + 9))).inflate(16, 0, 16);
        for (Mob m : level.getEntitiesOfClass(Mob.class, box, m -> m.getTags().contains(HELPER) && s.name.equals(m.getPersistentData().getString(Structures.OF)))) {
            level.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 1, m.getZ(), 8, 0.3, 0.5, 0.3, 0.02);
            m.discard();
        }
    }

    private static void end(ServerLevel level, Structure s, Fight f, List<ServerPlayer> here) {
        f.active = false;
        f.phaseTwo = false;
        f.cracking = null;
        f.crumble.clear();
        if (f.bar != null) f.bar.removeAllPlayers();
        for (ServerPlayer p : here) musicOff(p);
        for (UUID id : f.heard) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            if (p != null && !here.contains(p)) musicOff(p);
        }
        f.heard.clear();
        clearHelpers(level, s);
        bridge(level, s);
    }

    /** Everyone inside went down: they all wake at the mist with a little health, and he is whole again at his gate. */
    private static void retreat(ServerLevel level, GameState gs, Structure s, Fight f, Tollkeeper boss, List<ServerPlayer> here) {
        end(level, s, f, here);
        boss.sleep(centre(s, GATE, 0, s.deck + 1), yawAlong(s) + 180F);
        boss.getPersistentData().remove(Game.WAVE);
        String name = boss.getCustomName() != null ? boss.getCustomName().getString() : "The Tollkeeper";
        for (ServerPlayer p : here) {
            RunPlayer rp = gs.players.get(p.getUUID());
            Vec3 m = centre(s, MOUTH - 2, 0, s.deck + 1);
            if (rp != null && rp.downed) {
                rp.downPos = BlockPos.containing(m);
                Game.revive(p, gs, true);
            } else if (!p.isSpectator()) {
                p.teleportTo(level, m.x, m.y, m.z, yawAlong(s), 0);
            }
            p.setHealth(Math.min(p.getMaxHealth(), Math.max(1F, NbConfig.settings.arenaRetreatHealth)));
            p.resetFallDistance();
            f.inside.put(p.getUUID(), false);
            Game.title(p, Component.literal("You fell back").withStyle(ChatFormatting.GRAY),
                    Component.literal(name + " waits at his gate").withStyle(ChatFormatting.DARK_GRAY));
        }
        Notices.all(level, Notices.card(Items.SKELETON_SKULL, ChatFormatting.GRAY, "The team fell back",
                name + " waits at his gate, whole again.", "Everyone on the Toll Bridge went down, so the team fell back to the mist. "
                        + name + " waits at his gate, whole again: walk through the mist to try again.").logOnly());
    }

    private static void win(ServerLevel level, GameState gs, Structure s, Fight f) {
        List<ServerPlayer> here = new ArrayList<>();
        for (ServerPlayer p : level.players()) if (inRegion(s, p.getX(), p.getY(), p.getZ())) here.add(p);
        end(level, s, f, here);
        f.boss = null;
        for (ServerPlayer p : here) {
            RunPlayer rp = gs.players.get(p.getUUID());
            if (rp != null && rp.downed) Game.revive(p, gs, true);
        }
        // The toll he kept: the vault's chest, where he stood.
        StructureDef sd = Structures.def(s.name);
        BlockPos chest = at(s, GATE, 0, s.deck + 1);
        if (sd != null) Structures.chest(level, chest, sd.vaultLoot);
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, chest.getX() + 0.5, chest.getY() + 1, chest.getZ() + 0.5, 60, 0.6, 1.0, 0.6, 0.3);
        Structures.cleared(level, gs, s);
    }

    // ---------------------------------------------------------------- the mist, the lift, the bells

    /** A thin curtain of cold motes across the gatehouse's mouth; blue and thicker while the fight is on. */
    private static void mist(ServerLevel level, Structure s, boolean closed) {
        for (int i = 0; i < 12; i++) {
            Vec3 c = centre(s, MOUTH, 0, s.deck + 1);
            double[] off = {level.random.nextDouble() * 7 - 3.5, level.random.nextDouble() * 3.8};
            BlockPos q = at(s, MOUTH, 0, s.deck + 1), r = at(s, MOUTH, 1, s.deck + 1);
            double ax = r.getX() - q.getX(), az = r.getZ() - q.getZ();
            double x = c.x + ax * off[0] + (level.random.nextDouble() - 0.5) * 0.3 * (1 - Math.abs(ax)), z = c.z + az * off[0] + (level.random.nextDouble() - 0.5) * 0.3 * (1 - Math.abs(az));
            level.sendParticles(closed ? (i % 3 == 0 ? ParticleTypes.SOUL : ParticleTypes.SOUL_FIRE_FLAME) : ParticleTypes.WHITE_ASH, x, c.y + off[1], z, closed ? 1 : 3, 0.05, 0.05, 0.05, 0.002);
        }
        if (level.random.nextInt(3) == 0) {
            Vec3 c = centre(s, MOUTH, -2 + level.random.nextInt(5), s.deck + 1);
            level.sendParticles(ParticleTypes.CLOUD, c.x, c.y + 0.3, c.z, 1, 0.2, 0.05, 0.2, 0.0);
        }
    }

    /** Standing on the lodestone in the near gatehouse for a second takes you back up to the keep's yard. */
    private static void lift(ServerLevel level, GameState gs, Structure s, Fight f, List<ServerPlayer> here) {
        BlockPos stone = at(s, LIFT_U, LIFT_V, s.deck);
        if (level.getGameTime() % 10 == 0) {
            level.sendParticles(ParticleTypes.ENCHANT, stone.getX() + 0.5, stone.getY() + 1.2, stone.getZ() + 0.5, 6, 0.3, 0.4, 0.3, 0.2);
        }
        for (ServerPlayer p : here) {
            if (p.isSpectator() || !p.blockPosition().below().equals(stone)) {
                f.onLift.remove(p.getUUID());
                continue;
            }
            int t = f.onLift.merge(p.getUUID(), 1, Integer::sum);
            if (t == 1) level.playSound(null, stone, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1.0F, 0.6F);
            if (t >= 25) {
                f.onLift.remove(p.getUUID());
                BlockPos up = Structures.at(s.center, s.side, 5, 0, 1);
                p.teleportTo(level, up.getX() + 0.5, up.getY(), up.getZ() + 0.5, p.getYRot(), p.getXRot());
                p.resetFallDistance();
                level.playSound(null, up, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 1.0F, 0.8F);
            }
        }
    }

    /** Sends p back out of (or into) the mist, a step from it. */
    private static void pushBack(Structure s, ServerPlayer p, boolean in) {
        double[] l = local(s, p.getX(), p.getZ());
        Vec3 to = centre(s, in ? MOUTH + 1 : MOUTH - 1, (int) Math.round(Math.max(-3, Math.min(3, l[1]))), (int) Math.floor(p.getY()));
        p.teleportTo(to.x, p.getY(), to.z);
        p.setDeltaMovement(Vec3.ZERO);
        p.hurtMarked = true;
    }

    /** A toll bell rung in a fight: the Tollkeeper turns and stamps towards it. */
    static void onRightClick(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel level) || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        if (!level.getBlockState(e.getPos()).is(Blocks.BELL)) return;
        Structure s = arenaOf(level, e.getPos().getX() + 0.5, e.getPos().getY(), e.getPos().getZ() + 0.5);
        if (s == null) return;
        Fight f = FIGHTS.get(s.name);
        if (f == null || !f.active) return;
        int i = -1;
        for (int k = 0; k < 2; k++) if (at(s, BELL_U[k], BELL_V[k], s.deck + 3).equals(e.getPos())) i = k;
        if (i < 0) return;
        long gt = level.getGameTime();
        if (gt < f.bellReady[i]) {
            p.displayClientMessage(Component.literal("The bell is still humming. Try the other one!").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        Entity b = f.boss == null ? null : level.getEntity(f.boss);
        if (!(b instanceof Tollkeeper boss)) return;
        f.bellReady[i] = gt + NbConfig.settings.arenaBellSeconds * 20L;
        boss.lure(centre(s, BELL_U[i], BELL_V[i] > 0 ? BELL_V[i] - 2 : BELL_V[i] + 2, s.deck + 1));
        level.playSound(null, e.getPos(), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 3.0F, 0.7F);
        List<ServerPlayer> here = new ArrayList<>();
        for (ServerPlayer q : level.players()) if (inRegion(s, q.getX(), q.getY(), q.getZ())) here.add(q);
        for (ServerPlayer q : here) {
            q.displayClientMessage(Component.literal(p.getGameProfile().getName() + " rang the toll bell! Hit his back!").withStyle(ChatFormatting.GOLD), true);
        }
    }

    // ---------------------------------------------------------------- what the rest of the game asks

    /** True while any guardian fight is on: the night waits for it. */
    static boolean busy() {
        for (Fight f : FIGHTS.values()) if (f.active) return true;
        return false;
    }

    /**
     * For Game.down: where a player going down in a guardian fight lies (where they are, or at the mist if they fell),
     * or null when they are not in one.
     */
    @Nullable
    static BlockPos downSpot(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel level) || level != p.server.overworld()) return null;
        GameState gs = GameState.get(level.getServer());
        for (Structure s : gs.structures) {
            if (s.arena.isEmpty()) continue;
            Fight f = FIGHTS.get(s.name);
            if (f == null || !f.active) continue;
            if (inRegion(s, p.getX(), p.getY(), p.getZ())) {
                return p.getY() < s.deck - 1 ? BlockPos.containing(centre(s, MOUTH + 1, 0, s.deck + 1)) : p.blockPosition();
            }
            if (fellFrom(s, p.getX(), p.getY(), p.getZ())) return BlockPos.containing(centre(s, MOUTH + 1, 0, s.deck + 1));
        }
        return null;
    }

    /** For a self-revive in a fight: up again at the mist's inner side. */
    static void toMist(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel level)) return;
        GameState gs = GameState.get(level.getServer());
        for (Structure s : gs.structures) {
            if (s.arena.isEmpty() || !(inRegion(s, p.getX(), p.getY(), p.getZ()) || fellFrom(s, p.getX(), p.getY(), p.getZ()))) continue;
            Vec3 m = centre(s, MOUTH + 1, 0, s.deck + 1);
            p.teleportTo(level, m.x, m.y, m.z, yawAlong(s), 0);
            p.resetFallDistance();
            return;
        }
    }

    /**
     * For Game.voidCheck: a player in or under an arena is the arena's business. Fallen off: back at the mist (and
     * down, if they were in a fight). True when the void check should leave them be.
     */
    static boolean catchFall(ServerPlayer p, ServerLevel level, GameState gs) {
        for (Structure s : gs.structures) {
            if (s.arena.isEmpty()) continue;
            if (inRegion(s, p.getX(), p.getY(), p.getZ()) && p.getY() >= s.deck - 6) return true;
            if (!fellFrom(s, p.getX(), p.getY(), p.getZ()) && !(inRegion(s, p.getX(), p.getY(), p.getZ()))) continue;
            Fight f = FIGHTS.get(s.name);
            boolean fighting = f != null && f.active && Boolean.TRUE.equals(f.inside.get(p.getUUID()));
            Vec3 m = centre(s, fighting ? MOUTH + 1 : MOUTH - 2, 0, s.deck + 1);
            p.teleportTo(level, m.x, m.y, m.z, yawAlong(s), 0);
            p.setDeltaMovement(Vec3.ZERO);
            p.resetFallDistance();
            if (fighting) {
                Game.down(p, gs);
            } else {
                p.displayClientMessage(Component.literal("You scramble back up.").withStyle(ChatFormatting.GRAY), true);
            }
            return true;
        }
        return false;
    }

    /** No fall damage anywhere in an arena: the stair is open in the middle, and a child will jump down it. */
    static boolean softLanding(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel level) || level != p.server.overworld()) return false;
        return arenaOf(level, p.getX(), p.getY(), p.getZ()) != null;
    }

    /** For Structures: the vault of a keep with a bridge under it says so instead of waking anything. */
    static String vaultHint() {
        return "A stair winds down into the dark. Far below, something waits on a bridge over nothing...";
    }

    /** /nb debug arena: the Toll Bridge under the nearest structure without an arena (or, near one that has it, ready again), for testing. */
    static String debugBuild(ServerLevel level, GameState gs, BlockPos near) {
        Structure best = null;
        for (Structure s : gs.structures) {
            if (!s.arena.isEmpty() && s.center.distSqr(near) < 80 * 80) {
                // Already has one, close by: wake it again, as if it had never been beaten.
                s.state = 0;
                gs.setDirty();
                FIGHTS.remove(s.name);
                return s.name + "'s arena is ready again.";
            }
            if (!s.arena.isEmpty()) continue;   // any kind: all vaults are alike, so the stair fits under any of them
            if (best == null || s.center.distSqr(near) < best.center.distSqr(near)) best = s;
        }
        if (best == null) return "No structure without an arena.";
        int[] pl = place(level, gs, best.center, best.side);
        if (pl == null) return "No room for a bridge under " + best.name + ": " + why + ".";
        int d = pl[0];
        best.arena = TOLL_BRIDGE;
        best.deck = d;
        best.arenaSide = pl[1];
        if (best.state == 2) best.state = 0;
        // Its vault chest (and the old ladder hatch) stay; the fight is on the bridge from now on.
        build(level, best);
        gs.setDirty();
        BlockPos m = at(best, MOUTH - 2, 0, d + 1);
        return "The Toll Bridge is under " + best.name + ", deck at y " + d + ". The mist: " + m.getX() + " " + m.getY() + " " + m.getZ();
    }

    /** A new run (or a fresh world): nothing carried over. */
    static void reset() {
        for (Fight f : FIGHTS.values()) if (f.bar != null) f.bar.removeAllPlayers();
        FIGHTS.clear();
    }

    /** Leaving the world: the client stops the guardian's music (Net handler on the client side calls Soundtrack). */
    static void onLogout(ServerPlayer p) {
        for (Fight f : FIGHTS.values()) {
            f.heard.remove(p.getUUID());
            f.inside.remove(p.getUUID());
        }
    }
}
