package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallSkullBlock;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.Random;

/**
 * Shop places (0.182.0): for some keepers, a place of their own built round them in place of the booth, larger and more
 * like somewhere real - a bakehouse oven, a ring of dead fruit trees, a tower its mason is bricking himself into, a
 * fletcher's roost, a painter's open-air studio, a forge in a cave mouth, a toppled giant cask, a cabinet of curiosities,
 * and down in the Crypt a knight's tomb with nothing round it but candles. Built of plain blocks and the game's props.
 * <p>
 * Every place is drawn round the keeper's spot s: x across (right of the keeper, as he faces the way in, is +), y up,
 * f forward (towards whoever comes). On a sky island it fills x -3..3, f -3..2 (the walk-in bakehouse f -4..5), and lays
 * its own rock under any of that which hangs past the island's edge. The island's chest goes at x -3, f 2 (the
 * bakehouse's beside its door, on the step). settings.json "shopPlaces": false
 * keeps the booth for everyone.
 */
final class Shopfronts {
    private Shopfronts() {}

    /** The keepers who have a place (Keepers.look's names). */
    static boolean has(String look) {
        return NbConfig.settings.shopPlaces && places(look);
    }

    static boolean places(String look) {
        if (look == null) return false;
        return switch (look) {
            case "baker", "gardener", "mason", "fletcher", "painter", "smith", "brewer", "collector", "smith_crypt" -> true;
            default -> false;
        };
    }

    /** Those you go into, through a door that shuts (Bakehouse.Door at DOOR_F). */
    static boolean walkIn(String look) {
        return "baker".equals(look) || "brewer".equals(look) || "collector".equals(look);
    }

    /** A spot for a gun board inside: the floor under it, and the way it faces. */
    record Wall(BlockPos at, Direction dir) {}

    /** The spots for guns inside the walk-in at that stall; none if it is not one. */
    static java.util.List<Wall> walls(ServerLevel level, BlockPos stall) {
        java.util.List<Wall> l = new java.util.ArrayList<>();
        Keepers.Keeper k = stall == null ? null : Bakehouse.keeper(level, stall);
        if (k == null || !k.ownShutter() || !walkIn(k.look())) return l;
        Direction front = k.front(), right = front.getClockWise();
        l.add(new Wall(at(stall, front, -2, 0, 3), right));
        l.add(new Wall(at(stall, front, 2, 0, 3), right.getOpposite()));
        return l;
    }

    /** Down in a chamber that is already there: nothing is cleared round it and nothing laid under it. */
    private static boolean below(String look) {
        return look.endsWith("_crypt");
    }

    /** How high the keeper stands, above s. */
    static int keeperY(String look) {
        return "fletcher".equals(look) ? 1 : 0;
    }

    /** How high above s the island's name hangs. */
    static double labelY(String look) {
        return switch (look) {
            case "baker" -> 11.2;
            case "mason", "fletcher" -> 7.3;
            case "smith" -> 7.3;
            case "smith_crypt" -> 3.3;
            default -> 5.8;
        };
    }

    /** The ground a place covers: x from, x to, f from, f to; and how high it reaches. */
    static int[] span(String look) {
        return "baker".equals(look) ? new int[]{-3, 3, -4, Bakehouse.STEP_F, 10} : walkIn(look) ? new int[]{-3, 3, -3, Bakehouse.STEP_F, 7} : new int[]{-3, 3, -3, 2, 7};
    }

    /** The two corners of the protected area. */
    static BlockPos[] box(BlockPos s, Direction front, String look) {
        if (below(look)) return new BlockPos[]{at(s, front, -2, -1, -1), at(s, front, 2, 3, 2)};
        int[] g = span(look);
        return new BlockPos[]{at(s, front, g[0], -4, g[2]), at(s, front, g[1], g[4], g[3])};
    }

    /** Where the island's chest goes. */
    static BlockPos chest(BlockPos s, Direction front, String look) {
        if (below(look)) return at(s, front, -2, 0, 1);
        if (walkIn(look)) return at(s, front, "baker".equals(look) ? -2 : 2, 0, Bakehouse.STEP_F);   // the round doors swing back to the left
        return at(s, front, -3, 0, 2);
    }

    static BlockPos at(BlockPos s, Direction front, int x, int y, int f) {
        Direction right = front.getClockWise();
        return s.offset(right.getStepX() * x + front.getStepX() * f, y, right.getStepZ() * x + front.getStepZ() * f);
    }

    /** Builds the place for that keeper round s. */
    static void build(ServerLevel level, BlockPos s, Direction front, String look) {
        int[] g = span(look);
        P p = new P(level, s, front, g);
        if (!below(look)) {
            p.fill(g[0], 0, g[2], g[1], g[4], g[3], Blocks.AIR.defaultBlockState());
        }
        switch (look) {
            case "baker" -> baker(p);
            case "gardener" -> orchard(p);
            case "mason" -> mason(p);
            case "fletcher" -> fletcher(p);
            case "painter" -> painter(p);
            case "smith" -> smithy(p);
            case "brewer" -> brewer(p);
            case "collector" -> collector(p);
            case "smith_crypt" -> knight(p);
            default -> {}
        }
        if (!below(look)) p.footing();
        p.join();
        // The counter: nobody walks in on the keeper. In a room, nobody climbs over it either.
        if (walkIn(look)) for (int x = -2; x <= 2; x++) for (int y = 0; y <= 3; y++) if (p.get(x, y, 1).isAir()) p.set(x, y, 1, Blocks.BARRIER.defaultBlockState());
        int ky = keeperY(look);
        for (int x = -1; x <= 1; x++)
            for (int y = ky; y <= ky + 1; y++) if (p.get(x, y, 1).isAir()) p.set(x, y, 1, Blocks.BARRIER.defaultBlockState());
        if (!below(look)) level.setBlock(chest(s, front, look), Blocks.AIR.defaultBlockState(), 3);   // the chest's spot
    }

    // ------------------------------------------------------------------ the places

    /**
     * Baker's Bluff (0.182.0, see Bakehouse): a brick bakehouse you walk into. A stone footing and dark oak corner posts,
     * a timbered band and a steep roof with a porch over the step; the great bread oven against the back wall, its flue
     * up into a chimney with a fire on top; the baker behind a counter; flour, crates and barrels round the room; lanterns
     * hung from the tie beams. One door at the front, which shuts at closing.
     */
    private static void baker(P p) {
        final int D = Bakehouse.DOOR_F, S = Bakehouse.STEP_F, O = Bakehouse.OVEN_F;
        BlockState brick = Blocks.BRICKS.defaultBlockState(), plinth = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState post = p.log(Blocks.DARK_OAK_LOG, Direction.UP), planks = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        // The floor: worn stone inside, a stone path out of the door, cobbles under the porch.
        for (int x = -3; x <= 3; x++)
            for (int f = -4; f <= S; f++) {
                boolean wall = Math.abs(x) == 3 || f == -4 || f == D;
                int r = p.rng.nextInt(10);
                p.set(x, -1, f, wall ? plinth : f == S ? (x == 0 ? plinth : r < 6 ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.MOSSY_COBBLESTONE.defaultBlockState())
                        : (r < 5 ? Blocks.POLISHED_ANDESITE : r < 8 ? Blocks.STONE_BRICKS : Blocks.CRACKED_STONE_BRICKS).defaultBlockState());
            }
        // The walls: a stone course at the foot, brick above, oak posts at the corners, a timber band at the top.
        for (int x = -3; x <= 3; x++)
            for (int f = -4; f <= D; f++) {
                if (Math.abs(x) != 3 && f != -4 && f != D) continue;
                boolean corner = Math.abs(x) == 3 && (f == -4 || f == D);
                for (int y = 0; y <= 4; y++) {
                    BlockState st = corner ? post : y == 0 ? plinth : y == 4 ? p.log(Blocks.STRIPPED_DARK_OAK_LOG, Math.abs(x) == 3 ? p.F : p.R) : brick;
                    if (!corner && y > 0 && y < 4 && p.rng.nextInt(9) == 0) st = Blocks.MUD_BRICKS.defaultBlockState();   // patched
                    p.set(x, y, f, st);
                }
            }
        // Windows: two down each side, one each side of the door.
        BlockState pane = Blocks.BROWN_STAINED_GLASS_PANE.defaultBlockState();
        for (int x : new int[]{-3, 3}) for (int f : new int[]{-1, 2}) for (int y = 1; y <= 2; y++) p.set(x, y, f, pane);
        for (int x : new int[]{-2, 2}) for (int y = 1; y <= 2; y++) p.set(x, y, D, pane);
        // The doorway, and the door in it.
        p.door(ModContent.BAKEHOUSE_DOOR.get());
        // The roof, from the porch over the step to the back wall: oak stairs up to a ridge, the gables timbered.
        for (int f = -4; f <= S; f++) {
            for (int x = 1; x <= 3; x++) {
                p.set(x, 8 - x, f, p.stair(Blocks.DARK_OAK_STAIRS, p.L, false));
                p.set(-x, 8 - x, f, p.stair(Blocks.DARK_OAK_STAIRS, p.R, false));
            }
            p.set(0, 7, f, planks);
            p.set(0, 8, f, Blocks.DARK_OAK_SLAB.defaultBlockState());
        }
        for (int f : new int[]{-4, D}) {
            for (int x = -2; x <= 2; x++) p.set(x, 5, f, planks);
            for (int x = -1; x <= 1; x++) p.set(x, 6, f, x == 0 && f == D ? Blocks.BROWN_STAINED_GLASS.defaultBlockState() : planks);
        }
        // The porch: posts at its front corners, a lantern on a chain over the step.
        for (int x : new int[]{-3, 3}) for (int y = 0; y <= 4; y++) p.set(x, y, S, Blocks.DARK_OAK_FENCE.defaultBlockState());
        p.set(0, 6, S, Blocks.CHAIN.defaultBlockState());
        p.set(0, 5, S, Blocks.CHAIN.defaultBlockState());
        p.set(0, 4, S, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        p.prop("grain_sacks", 2, 0, S, p.F);
        // The oven against the back wall, its bulk solid, its flue up into a chimney with a fire on top.
        Block part = ModContent.BAKEHOUSE_PART.get();
        for (int x = -1; x <= 1; x++)
            for (int f = O - 1; f <= O + 1; f++)
                for (int y = 0; y <= 2; y++) if (f >= O || y == 0) p.set(x, y, f, part.defaultBlockState());   // the wall stays behind the dome
        p.set(0, 0, O, ModContent.BAKEHOUSE_OVEN.get().defaultBlockState().setValue(Bakehouse.FACING, p.F));
        for (int y = 4; y <= 9; y++) p.set(0, y, O, brick);
        p.set(0, 10, O, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true));
        // Behind the counter: flour and barrels either side of the oven.
        p.prop("grain_sacks", -2, 0, -3, p.F);
        p.prop("grain_sacks", -2, 1, -3, p.R);
        p.set(-2, 0, -2, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        p.set(2, 0, -3, Blocks.HAY_BLOCK.defaultBlockState());
        p.set(2, 1, -3, Blocks.HAY_BLOCK.defaultBlockState());
        p.prop("crates", 2, 0, -2, p.L);
        // The counter: a barrel at each end, a run of oak stairs between, nobody climbing over.
        p.set(-2, 0, 1, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, p.F));
        p.set(2, 0, 1, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, p.F));
        for (int x = -1; x <= 1; x++) p.set(x, 0, 1, p.stair(Blocks.SPRUCE_STAIRS, p.B, true));
        // The customers' side: sacks and crates against the walls, a bench under the left window.
        p.prop("board_bench", -2, 0, 2, p.R);
        p.prop("crates", 2, 0, 3, p.L);
        p.prop("grain_sacks", 2, 0, 2, p.L);
        p.set(-2, 0, 3, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        // Tie beams under the roof, lanterns hung from them.
        for (int f : new int[]{-1, 2}) for (int x = -2; x <= 2; x++) p.set(x, 4, f, p.log(Blocks.STRIPPED_DARK_OAK_LOG, p.R));
        p.set(0, 3, -1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        p.set(0, 3, 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        p.set(-2, 3, 2, Blocks.CHAIN.defaultBlockState());
        p.set(-2, 2, 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** Orchard Isle: no stall. The scarecrow on his post in a ring of dead fruit trees, lanterns of carved pumpkin hung from them. */
    private static void orchard(P p) {
        p.floor(Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.ROOTED_DIRT);
        tree(p, -3, -3, 1, 1);
        tree(p, 3, -3, -1, 1);
        tree(p, -3, 1, 1, -1);
        tree(p, 3, 1, -1, -1);
        // Windfalls and weeds.
        p.set(-1, 0, -3, Blocks.PUMPKIN.defaultBlockState());
        p.set(2, 0, -1, Blocks.PUMPKIN.defaultBlockState());
        p.set(-2, 0, 0, Blocks.MELON.defaultBlockState());
        p.set(1, 0, -3, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, p.F));
        for (int[] c : new int[][]{{0, -3}, {-2, -2}, {2, 0}, {-3, -1}, {3, -2}, {2, 2}, {-1, 2}})
            if (p.get(c[0], 0, c[1]).isAir()) p.set(c[0], 0, c[1], Blocks.DEAD_BUSH.defaultBlockState());
        p.set(3, 0, -1, Blocks.COMPOSTER.defaultBlockState());
        // What is left of a fence round the back.
        for (int x = -2; x <= 2; x++) if (x != 0 && p.rng.nextInt(3) > 0) p.set(x, 0, -3, Blocks.DARK_OAK_FENCE.defaultBlockState());
    }

    /** A dead tree at (x, f), its branches reaching dx across and df forward, a carved pumpkin hanging from each. */
    private static void tree(P p, int x, int f, int dx, int df) {
        BlockState trunk = Blocks.DARK_OAK_LOG.defaultBlockState();
        int h = 3 + p.rng.nextInt(2);
        for (int y = 0; y <= h; y++) p.set(x, y, f, trunk);
        p.set(x + dx, h, f, p.log(Blocks.DARK_OAK_LOG, p.R));
        p.set(x + 2 * dx, h + 1, f, p.log(Blocks.DARK_OAK_LOG, p.R));
        p.set(x, h, f + df, p.log(Blocks.DARK_OAK_LOG, p.F));
        p.set(x, h + 1, f + 2 * df, Blocks.DARK_OAK_FENCE.defaultBlockState());
        p.set(x, h + 1, f, Blocks.DARK_OAK_FENCE.defaultBlockState());
        p.set(x + 2 * dx, h, f, Blocks.CHAIN.defaultBlockState());
        p.set(x + 2 * dx, h - 1, f, Blocks.JACK_O_LANTERN.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, p.F));
        p.set(x, h, f + 2 * df, Blocks.CHAIN.defaultBlockState());
        p.set(x, h - 1, f + 2 * df, Blocks.CHAIN.defaultBlockState());
        p.set(x, h - 2, f + 2 * df, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** Mason's Rock: no stall. The tower he is bricking himself into, one gap left at the front, scaffolding and mortar round it. */
    private static void mason(P p) {
        p.floor(Blocks.COBBLESTONE, Blocks.STONE, Blocks.GRAVEL);
        for (int x = -2; x <= 2; x++)
            for (int f = -2; f <= 2; f++) {
                if (Math.abs(x) != 2 && Math.abs(f) != 2) continue;
                int top = 3 + p.rng.nextInt(3);
                for (int y = 0; y <= top; y++) {
                    if (f == 2 && Math.abs(x) <= 1 && y <= 2) continue;                 // the gap he has left
                    if (f == 2 && x == 0 && y == 3) continue;
                    int r = p.rng.nextInt(10);
                    p.set(x, y, f, (r < 6 ? Blocks.STONE_BRICKS : r < 8 ? Blocks.MOSSY_STONE_BRICKS : Blocks.CRACKED_STONE_BRICKS).defaultBlockState());
                }
            }
        // The last bricks, waiting by the gap, and his lantern inside.
        p.set(-1, 0, -1, Blocks.LANTERN.defaultBlockState());
        p.set(1, 0, -1, Blocks.STONE_BRICK_SLAB.defaultBlockState());
        // Scaffolding up both sides.
        BlockState sc = Blocks.SCAFFOLDING.defaultBlockState().setValue(ScaffoldingBlock.DISTANCE, 0);
        for (int y = 0; y <= 4; y++) {
            p.set(3, y, -1, sc);
            p.set(3, y, 0, sc);
            if (y <= 3) p.set(-3, y, -2, sc);
        }
        // Mortar tubs, a heap of bricks, a pile of stone.
        p.set(-3, 0, 0, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 2));
        p.set(3, 0, 2, Blocks.POWDER_SNOW_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        p.set(-3, 0, 1, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, p.R));
        p.set(3, 0, -3, Blocks.STONE_BRICKS.defaultBlockState());
        p.set(3, 1, -3, Blocks.STONE_BRICK_SLAB.defaultBlockState());
        p.set(2, 0, -3, Blocks.COBBLESTONE_WALL.defaultBlockState());
        p.set(-3, 0, -3, Blocks.COBBLESTONE.defaultBlockState());
        p.set(-2, 0, -3, Blocks.COBBLESTONE_SLAB.defaultBlockState());
        p.set(3, 0, 1, Blocks.LANTERN.defaultBlockState());
    }

    /** Fletcher's Roost: a roofed deck a step up, a rope basket at its rail, archery butts and a fletching table below. */
    private static void fletcher(P p) {
        p.floor(Blocks.COARSE_DIRT, Blocks.DIRT, Blocks.GRAVEL);
        BlockState plank = Blocks.SPRUCE_PLANKS.defaultBlockState(), log = Blocks.SPRUCE_LOG.defaultBlockState();
        for (int x = -2; x <= 2; x++) for (int f = -2; f <= 0; f++) p.set(x, 0, f, plank);
        for (int x = -2; x <= 2; x += 4) for (int f = -2; f <= 0; f += 2) for (int y = 1; y <= 4; y++) p.set(x, y, f, log);
        // The back wall, with a slit to shoot from.
        for (int x = -1; x <= 1; x++) for (int y = 1; y <= 4; y++) p.set(x, y, -2, x == 0 && y == 3 ? Blocks.SPRUCE_FENCE.defaultBlockState() : plank);
        // A steep roof, and a pole with a lantern over it for a crow's nest.
        for (int f = -3; f <= 1; f++) {
            p.set(-3, 4, f, p.stair(Blocks.SPRUCE_STAIRS, p.R, false));
            p.set(3, 4, f, p.stair(Blocks.SPRUCE_STAIRS, p.L, false));
            p.set(-2, 5, f, p.stair(Blocks.SPRUCE_STAIRS, p.R, false));
            p.set(2, 5, f, p.stair(Blocks.SPRUCE_STAIRS, p.L, false));
            p.set(-1, 6, f, p.stair(Blocks.SPRUCE_STAIRS, p.R, false));
            p.set(1, 6, f, p.stair(Blocks.SPRUCE_STAIRS, p.L, false));
            p.set(0, 6, f, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        }
        p.set(0, 6, -1, Blocks.SPRUCE_PLANKS.defaultBlockState());
        p.set(0, 7, -1, Blocks.SPRUCE_FENCE.defaultBlockState());
        p.set(0, 5, -1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        // The rail, and the rope basket he lowers.
        p.set(-2, 1, 1, Blocks.SPRUCE_FENCE.defaultBlockState());
        p.set(2, 1, 1, Blocks.SPRUCE_FENCE.defaultBlockState());
        for (int y = 2; y <= 3; y++) p.set(-2, y, 1, Blocks.AIR.defaultBlockState());
        p.set(1, 4, 1, Blocks.SPRUCE_PLANKS.defaultBlockState());
        p.set(1, 3, 1, Blocks.CHAIN.defaultBlockState());
        p.set(1, 2, 1, Blocks.CHAIN.defaultBlockState());
        p.set(1, 1, 1, Blocks.COMPOSTER.defaultBlockState());
        // Butts with targets, and the fletching table.
        for (int x = -3; x <= 3; x += 6) {
            p.set(x, 0, 1, Blocks.HAY_BLOCK.defaultBlockState());
            p.set(x, 1, 1, Blocks.TARGET.defaultBlockState());
        }
        p.set(3, 0, -1, Blocks.FLETCHING_TABLE.defaultBlockState());
        p.set(-3, 0, -1, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        p.set(-3, 1, -1, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, p.R));
    }

    /** Where the painter's easels stand: x and f. The face hangs one in front, two up. */
    private static final int[][] EASELS = {{-3, 0}, {3, 0}, {-3, -2}, {3, -2}};

    /**
     * 0.184.0: the faces on the painter's easels are those of everybody playing, the front two first. Alone, all four are
     * yours; with more than four players, others get their turn each day. Asked every few seconds, so whoever joins is painted.
     */
    static void faces(Keepers.Keeper k, ServerLevel level) {
        java.util.List<net.minecraft.server.level.ServerPlayer> l = new java.util.ArrayList<>(level.getServer().getPlayerList().getPlayers());
        if (l.isEmpty()) return;
        l.sort(java.util.Comparator.comparing(net.minecraft.server.level.ServerPlayer::getUUID));
        int turn = l.size() > EASELS.length ? (int) Math.floorMod(level.getDayTime() / 24000L * EASELS.length, (long) l.size()) : 0;
        BlockPos s = k.blockPosition().below(keeperY(k.look()));
        for (int i = 0; i < EASELS.length; i++) {
            BlockPos q = at(s, k.front(), EASELS[i][0], 2, EASELS[i][1] + 1);
            if (!level.isLoaded(q) || !(level.getBlockEntity(q) instanceof net.minecraft.world.level.block.entity.SkullBlockEntity head)
                    || !level.getBlockState(q).is(Blocks.PLAYER_WALL_HEAD)) continue;
            com.mojang.authlib.GameProfile who = l.get((turn + i) % l.size()).getGameProfile(), now = head.getOwnerProfile();
            if (now != null && who.getId().equals(now.getId())) continue;
            head.setOwner(who);
            level.sendBlockUpdated(q, level.getBlockState(q), level.getBlockState(q), 2);
        }
    }

    /** Painter's Isle: an open-air studio, easels whose canvases show the players, and the painter standing in an empty gilt frame. */
    private static void painter(P p) {
        p.floor(Blocks.BIRCH_PLANKS, Blocks.BIRCH_PLANKS, Blocks.STRIPPED_BIRCH_WOOD);
        // Drop cloths, splashed.
        Block[] splash = {Blocks.RED_CARPET, Blocks.YELLOW_CARPET, Blocks.BLUE_CARPET, Blocks.BLACK_CARPET};
        for (int x = -2; x <= 2; x++) for (int f = -3; f <= 0; f++)
            if (Math.abs(x) == 2 || f == -3) p.set(x, 0, f, (p.rng.nextInt(4) == 0 ? splash[p.rng.nextInt(splash.length)] : Blocks.WHITE_CARPET).defaultBlockState());
        // The frame, gold at the corners, empty but for him.
        BlockState gold = Blocks.GOLD_BLOCK.defaultBlockState(), gilt = Blocks.HONEYCOMB_BLOCK.defaultBlockState();
        for (int y = 0; y <= 4; y++) {
            p.set(-2, y, 0, y == 0 || y == 4 ? gold : gilt);
            p.set(2, y, 0, y == 0 || y == 4 ? gold : gilt);
        }
        for (int x = -1; x <= 1; x++) p.set(x, 4, 0, gilt);
        // Four easels, a face on each.
        for (int[] e : EASELS) {
            p.set(e[0], 0, e[1], Blocks.SPRUCE_FENCE.defaultBlockState());
            p.set(e[0], 1, e[1], Blocks.WHITE_WOOL.defaultBlockState());
            p.set(e[0], 2, e[1], Blocks.WHITE_WOOL.defaultBlockState());
            p.set(e[0], 2, e[1] + 1, Blocks.PLAYER_WALL_HEAD.defaultBlockState().setValue(WallSkullBlock.FACING, p.F));
        }
        // A big blank canvas behind him, his paints, his candles.
        for (int x = -1; x <= 1; x++) for (int y = 0; y <= 2; y++) p.set(x, y, -3, Blocks.WHITE_WOOL.defaultBlockState());
        p.set(-2, 0, -2, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        p.set(2, 0, -2, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        p.set(2, 1, -2, Blocks.RED_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true));
        p.set(-2, 0, 2, Blocks.SPRUCE_FENCE.defaultBlockState());
        p.set(-2, 1, 2, Blocks.LANTERN.defaultBlockState());
        p.set(2, 0, 2, Blocks.SPRUCE_FENCE.defaultBlockState());
        p.set(2, 1, 2, Blocks.LANTERN.defaultBlockState());
    }

    /** Smithy Crag: an open forge in a cave mouth, the hearth lighting him from below. */
    private static void smithy(P p) {
        p.floor(Blocks.COBBLESTONE, Blocks.ANDESITE, Blocks.GRAVEL);
        Block[] rock = {Blocks.STONE, Blocks.ANDESITE, Blocks.COBBLESTONE, Blocks.TUFF, Blocks.MOSSY_COBBLESTONE, Blocks.STONE};
        for (int x = -3; x <= 3; x++)
            for (int f = -3; f <= 2; f++)
                for (int y = 0; y <= 5; y++) {
                    boolean wall = (Math.abs(x) == 3 && f <= 1 && y <= 4) || f == -3 || (y == 4 && f <= 1) || (y == 5 && Math.abs(x) <= 2 && f <= 0)
                            || (y == 3 && Math.abs(x) == 2 && f <= 0) || (f == 2 && y == 4 && p.rng.nextInt(3) > 0);
                    if (wall) p.set(x, y, f, rock[p.rng.nextInt(rock.length)].defaultBlockState());
                }
        // The hearth: a blast furnace, lava either side, a stone hood going up through the rock.
        p.set(0, 0, -2, Blocks.BLAST_FURNACE.defaultBlockState().setValue(AbstractFurnaceBlock.FACING, p.F).setValue(AbstractFurnaceBlock.LIT, true));
        p.set(-1, 0, -2, Blocks.LAVA_CAULDRON.defaultBlockState());
        p.set(1, 0, -2, Blocks.LAVA_CAULDRON.defaultBlockState());
        for (int y = 1; y <= 3; y++) for (int x = -1; x <= 1; x++) p.set(x, y, -2, Blocks.STONE_BRICKS.defaultBlockState());
        for (int y = 4; y <= 6; y++) p.set(0, y, -2, Blocks.STONE_BRICKS.defaultBlockState());
        p.set(0, 7, -2, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true));
        // Anvil, quench trough, grindstone, chains from the roof.
        p.set(-2, 0, 0, Blocks.ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, p.R));
        p.set(-2, 0, -1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        p.set(2, 0, -1, Blocks.GRINDSTONE.defaultBlockState().setValue(GrindstoneBlock.FACE, AttachFace.FLOOR).setValue(GrindstoneBlock.FACING, p.F));
        p.set(2, 0, 0, Blocks.SMITHING_TABLE.defaultBlockState());
        for (int y = 2; y <= 3; y++) {
            p.set(-1, y, -1, Blocks.CHAIN.defaultBlockState());
            p.set(1, y, -1, Blocks.CHAIN.defaultBlockState());
        }
        p.set(2, 0, 1, Blocks.COAL_BLOCK.defaultBlockState());
        p.set(2, 1, 1, Blocks.LANTERN.defaultBlockState());
    }

    /** Brewer's Perch: a giant cask on its side made into a room, a round lid for a door, bottles and candles inside. */
    private static void brewer(P p) {
        p.floor(Blocks.COARSE_DIRT, Blocks.DIRT, Blocks.MUD);
        BlockState stave = Blocks.SPRUCE_PLANKS.defaultBlockState(), hoop = Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState();
        final int D = Bakehouse.DOOR_F, S = Bakehouse.STEP_F;
        for (int f = -3; f <= D; f++)
            for (int x = -3; x <= 3; x++)
                for (int y = -1; y <= 4; y++) {
                    double d = Math.sqrt(x * x + (y - 1.5) * (y - 1.5));
                    boolean shell = d >= 2.4 && d <= 3.5, inside = d < 2.4;
                    if ((f == -3 || f == D) && (shell || inside)) p.set(x, y, f, shell ? hoop : stave);       // its two heads
                    else if (shell) p.set(x, y, f, f == -1 || f == 1 || f == 3 ? hoop : stave);
                }
        // The way in, and the round lid that goes over it.
        p.door(ModContent.CASK_DOOR.get());
        p.set(0, 1, -3, Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, p.F.getAxis()));
        // Inside: brewing stands on the staves, cauldrons, candles everywhere, a lantern from the top.
        p.set(-2, 1, -2, Blocks.BREWING_STAND.defaultBlockState());
        p.set(2, 1, -2, Blocks.BREWING_STAND.defaultBlockState());
        p.set(-2, 1, 0, Blocks.DECORATED_POT.defaultBlockState());
        p.set(2, 1, 0, Blocks.DECORATED_POT.defaultBlockState());
        p.set(-1, 0, -2, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 2));
        p.set(1, 0, -2, Blocks.CAULDRON.defaultBlockState());
        Block[] wax = {Blocks.PURPLE_CANDLE, Blocks.GREEN_CANDLE, Blocks.WHITE_CANDLE, Blocks.MAGENTA_CANDLE};
        for (int[] c : new int[][]{{-2, 1, -1}, {2, 1, -1}, {-2, 1, 1}, {2, 1, 1}})
            p.set(c[0], c[1], c[2], wax[p.rng.nextInt(wax.length)].defaultBlockState().setValue(CandleBlock.CANDLES, 1 + p.rng.nextInt(4)).setValue(CandleBlock.LIT, true));
        p.set(0, 3, -1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        // Chocks under it, and barrels spilled out in front.
        p.set(-3, -1, 0, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, p.R));
        p.set(3, -1, 0, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, p.L));
        p.set(0, 3, 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        p.set(0, -1, S, Blocks.SPRUCE_PLANKS.defaultBlockState());
        p.set(3, 0, S, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, p.F));
        p.set(3, 1, S, Blocks.LANTERN.defaultBlockState());
    }

    /** Gilded Isle: a cabinet of curiosities, a small dark vault of cases and gold, a glass counter. */
    private static void collector(P p) {
        p.floor(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS);
        final int D = Bakehouse.DOOR_F, S = Bakehouse.STEP_F;
        BlockState wall = Blocks.POLISHED_DEEPSLATE.defaultBlockState(), trim = Blocks.GILDED_BLACKSTONE.defaultBlockState();
        for (int x = -3; x <= 3; x++)
            for (int f = -3; f <= D; f++)
                for (int y = 0; y <= 4; y++) {
                    if (Math.abs(x) != 3 && f != -3 && f != D && y != 4) continue;
                    boolean corner = (Math.abs(x) == 3 && (f == -3 || f == D)) || (y == 4 && (Math.abs(x) == 3 || f == -3 || f == D));
                    p.set(x, y, f, corner ? trim : wall);
                }
        p.set(0, 4, -1, Blocks.GOLD_BLOCK.defaultBlockState());
        // Cases down both sides: a pedestal, a curiosity, a glass lid.
        BlockState[] curio = {Blocks.SKELETON_SKULL.defaultBlockState(), Blocks.AMETHYST_CLUSTER.defaultBlockState(), Blocks.TURTLE_EGG.defaultBlockState(),
                Blocks.WITHER_SKELETON_SKULL.defaultBlockState(), Blocks.END_ROD.defaultBlockState(), Blocks.LARGE_AMETHYST_BUD.defaultBlockState()};
        int k = 0;
        for (int x = -2; x <= 2; x += 4)
            for (int f = -2; f <= 0; f++) {
                p.set(x, 0, f, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
                p.set(x, 1, f, curio[k++ % curio.length]);
                p.set(x, 2, f, Blocks.TINTED_GLASS.defaultBlockState());
            }
        // The back wall all shelves.
        for (int x = -2; x <= 2; x++) for (int y = 0; y <= 3; y++) p.set(x, y, -3, (y + x) % 2 == 0 ? Blocks.BOOKSHELF.defaultBlockState() : Blocks.CHISELED_BOOKSHELF.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, p.F));
        // Lamps, the glass counter, a runner to the door.
        p.set(-1, 3, -1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        p.set(1, 3, -1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        p.set(0, 3, 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        for (int x = -2; x <= 2; x++) p.set(x, 0, 1, Blocks.GLASS.defaultBlockState());
        for (int f = 2; f <= 3; f++) p.set(0, 0, f, Blocks.RED_CARPET.defaultBlockState());
        p.door(ModContent.VAULT_DOOR.get());
        p.set(3, 0, S, Blocks.LANTERN.defaultBlockState());
    }

    /** The Knight's Rest: no stall. His own tomb is all of it (it is in his model); candles round it, a dais, a runner up to him. */
    private static void knight(P p) {
        p.fill(-2, 0, -1, 2, 2, 2, Blocks.AIR.defaultBlockState());
        for (int x = -2; x <= 2; x++) for (int f = -1; f <= 1; f++) p.set(x, -1, f, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        for (int f = 2; f <= 4; f++) p.set(0, 0, f, Blocks.GRAY_CARPET.defaultBlockState());
        p.prop("candle_stand", 2, 0, 1, p.F);
        p.prop("candle_stand", -2, 0, -1, p.F);
        p.prop("candle_stand", 2, 0, -1, p.F);
        p.prop("bone_urn", -2, 0, 0, p.R);
    }

    // ------------------------------------------------------------------ building

    /** A place being built: positions in the keeper's frame. */
    static final class P {
        final ServerLevel level;
        final BlockPos s;
        final Direction F, B, L, R;
        final Random rng;
        /** The ground it covers (Shopfronts.span). */
        final int[] span;

        P(ServerLevel level, BlockPos s, Direction front, int[] span) {
            this.span = span;
            this.level = level;
            this.s = s;
            F = front;
            B = front.getOpposite();
            R = front.getClockWise();
            L = front.getCounterClockWise();
            rng = new Random(s.asLong() * 31 + 7);
        }

        /** A walk-in's doorway and the door for it. */
        void door(Block b) {
            BlockState st = b.defaultBlockState().setValue(Bakehouse.FACING, F);
            set(0, 0, Bakehouse.DOOR_F, st);
            set(0, 1, Bakehouse.DOOR_F, st.setValue(Bakehouse.UPPER, true));
        }

        BlockPos at(int x, int y, int f) {
            return Shopfronts.at(s, F, x, y, f);
        }

        BlockState get(int x, int y, int f) {
            return level.getBlockState(at(x, y, f));
        }

        void set(int x, int y, int f, BlockState st) {
            level.setBlock(at(x, y, f), st, 3);
        }

        /** Panes and bars placed on their own are bare posts: each is joined to what stands beside it. */
        void join() {
            for (int x = span[0]; x <= span[1]; x++) for (int f = span[2]; f <= span[3]; f++) for (int y = 0; y <= span[4]; y++) join(x, y, f);
        }

        void join(int x, int y, int f) {
            BlockPos q = at(x, y, f);
            BlockState st = level.getBlockState(q);
            if (st.getBlock() instanceof net.minecraft.world.level.block.IronBarsBlock) level.setBlock(q, Block.updateFromNeighbourShapes(st, level, q), 2 | 16);
        }

        void fill(int x0, int y0, int f0, int x1, int y1, int f1, BlockState st) {
            for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int f = f0; f <= f1; f++) set(x, y, f, st);
        }

        /** The ground of the whole place, mostly the first block. */
        void floor(Block a, Block b, Block c) {
            for (int x = span[0]; x <= span[1]; x++)
                for (int f = span[2]; f <= span[3]; f++) {
                    int r = rng.nextInt(10);
                    set(x, -1, f, (r < 6 ? a : r < 8 ? b : c).defaultBlockState());
                }
        }

        /** Rock under any of the floor that hangs past the island's edge, deeper towards the middle. */
        void footing() {
            Block[] rock = {Blocks.COBBLESTONE, Blocks.STONE, Blocks.DIRT, Blocks.ANDESITE};
            for (int x = span[0]; x <= span[1]; x++)
                for (int f = span[2]; f <= span[3]; f++) {
                    int in = Math.min(Math.min(x - span[0], span[1] - x), Math.min(f - span[2], span[3] - f));
                    for (int d = 2; d <= 2 + in; d++) {
                        BlockPos q = at(x, -d, f);
                        if (!level.getBlockState(q).canBeReplaced()) break;
                        level.setBlock(q, rock[rng.nextInt(rock.length)].defaultBlockState(), 3);
                    }
                }
        }

        BlockState stair(Block b, Direction facing, boolean top) {
            return b.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
        }

        BlockState log(Block b, Direction along) {
            return b.defaultBlockState().setValue(RotatedPillarBlock.AXIS, along.getAxis());
        }

        /** One of the game's one-block props, if there is one of that name. */
        void prop(String name, int x, int y, int f, Direction facing) {
            BlockState st = Props.state(name, facing);
            if (st != null) set(x, y, f, st);
        }
    }
}
