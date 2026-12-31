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
            case "baker", "gardener", "mason", "fletcher", "painter", "smith", "brewer", "collector", "smith_crypt",
                    "baker_road", "gardener_road", "mason_road", "fletcher_road", "painter_road", "smith_road", "brewer_road", "collector_road", "innkeeper",
                    "baker_garden", "gardener_garden", "mason_garden", "fletcher_garden", "painter_garden", "smith_garden", "brewer_garden", "collector_garden", "florist_garden",
                    "baker_foundry", "gardener_foundry", "mason_foundry", "fletcher_foundry", "painter_foundry", "smith_foundry", "brewer_foundry", "collector_foundry", "tinker_foundry",
                    "baker_cemetery", "gardener_cemetery", "mason_cemetery", "fletcher_cemetery", "painter_cemetery", "smith_cemetery", "brewer_cemetery", "collector_cemetery", "mourner_cemetery",
                    "baker_crypt", "gardener_crypt", "mason_crypt", "fletcher_crypt", "painter_crypt", "brewer_crypt", "collector_crypt",
                    "coachman", "drover", "landlord",
                    "sexton_cemetery", "digger_cemetery", "chaplain_cemetery", "vigil_cemetery", "family_cemetery",
                    "grower_garden", "ferryman_garden", "topiary_garden", "pumper_garden",
                    "cook_foundry", "cribman_foundry", "foreman_foundry", "tapper_foundry" -> true;
            default -> false;
        };
    }

    /**
     * 0.185.0: a destination's shop stands where its map puts it, so its keeper's place is only built there if there is room:
     * nothing in it yet, and ground under all of it. Otherwise the booth, as before.
     */
    static boolean fits(ServerLevel level, BlockPos s, Direction front, String look) {
        if (!has(look)) return false;
        int[] g = span(look);
        for (int x = g[0]; x <= g[1]; x++) for (int f = g[2]; f <= g[3]; f++) {
            BlockPos under = at(s, front, x, -1, f);
            if (level.getBlockState(under).getCollisionShape(level, under).isEmpty()) return false;
            for (int y = 0; y <= 2; y++) {
                BlockState there = level.getBlockState(at(s, front, x, y, f));
                if (!there.canBeReplaced() && !(y == 0 && fallen(there))) return false;
            }
        }
        return true;
    }

    /** What lies about on the floor of a ruined or burnt destination (its other builds): it is cleared away for the shop. */
    private static boolean fallen(BlockState s) {
        return s.is(net.minecraft.tags.BlockTags.SLABS) || s.is(net.minecraft.tags.BlockTags.LOGS) || s.is(Blocks.GRAVEL) || s.is(Charred.LOG.get()) || s.is(Charred.SLAB.get())
                || s.is(Props.block("drowned_basket")) || s.is(Props.block("abandoned_tools"));
    }

    /** Those you go into, through a door that shuts (Bakehouse.Door at DOOR_F). */
    static boolean walkIn(String look) {
        return "baker".equals(look) || "brewer".equals(look) || "collector".equals(look) || "baker_road".equals(look) || "innkeeper".equals(look)
                || "baker_garden".equals(look) || "brewer_garden".equals(look) || "florist_garden".equals(look)
                || "fletcher_foundry".equals(look) || "collector_foundry".equals(look);
    }

    /** A spot for a gun board inside: the floor under it, and the way it faces. */
    record Wall(BlockPos at, Direction dir) {}

    /** The spots for guns inside the walk-in at that stall; none if it is not one. */
    static java.util.List<Wall> walls(ServerLevel level, BlockPos stall) {
        java.util.List<Wall> l = new java.util.ArrayList<>();
        Keepers.Keeper k = stall == null ? null : Bakehouse.keeper(level, stall);
        if (k == null || !k.ownShutter() || !walkIn(k.look())) return l;
        Direction front = k.front(), right = front.getClockWise();
        int x = "innkeeper".equals(k.look()) ? 3 : 2, f = "baker_road".equals(k.look()) || "baker_garden".equals(k.look()) ? 2 : 3;
        l.add(new Wall(at(stall, front, -x, 0, f), right));
        l.add(new Wall(at(stall, front, x, 0, f), right.getOpposite()));
        return l;
    }

    /** Down in a chamber that is already there: nothing is cleared round it and nothing laid under it. */
    private static boolean below(String look) {
        return look.endsWith("_crypt");
    }

    /** How high the keeper stands, above s. */
    static int keeperY(String look) {
        return "fletcher".equals(look) || "gardener_road".equals(look) || "brewer_road".equals(look) ? 1 : 0;
    }

    /** How high above s the island's name hangs. */
    static double labelY(String look) {
        return switch (look) {
            case "baker" -> 11.2;
            case "innkeeper" -> 15.6;
            case "baker_road" -> 8.4;
            case "baker_garden", "brewer_garden" -> 9.6;
            case "florist_garden" -> 8.8;
            case "mason_garden", "gardener_garden", "smith_garden" -> 6.6;
            case "painter_garden" -> 7.8;
            case "baker_foundry", "mason_foundry", "collector_foundry" -> 7.6;
            case "fletcher_foundry" -> 9.2;
            case "smith_foundry" -> 9.0;
            case "fletcher_cemetery" -> 8.8;
            case "brewer_cemetery", "mourner_cemetery", "painter_cemetery" -> 7.4;
            case "painter_foundry", "gardener_foundry", "brewer_foundry", "tinker_foundry" -> 6.6;
            case "collector_road" -> 6.2;
            case "gardener_road", "brewer_road", "painter_road", "smith_road" -> 6.4;
            case "mason", "fletcher" -> 7.3;
            case "smith" -> 7.3;
            case "smith_crypt" -> 3.3;
            case "coachman" -> 6.2;
            case "drover" -> 7.4;
            case "landlord" -> 5.6;
            case "sexton_cemetery" -> 10.2;
            case "chaplain_cemetery" -> 8.2;
            case "vigil_cemetery" -> 6.2;
            case "family_cemetery" -> 7.8;
            case "grower_garden" -> 5.4;
            case "ferryman_garden" -> 5.4;
            case "topiary_garden" -> 6.2;
            case "pumper_garden" -> 7.2;
            case "cook_foundry" -> 5.0;
            case "cribman_foundry" -> 6.8;
            case "foreman_foundry" -> 7.4;
            case "tapper_foundry" -> 6.8;
            default -> 5.8;
        };
    }

    /** The ground a place covers: x from, x to, f from, f to; and how high it reaches. */
    static int[] span(String look) {
        switch (look) {
            case "baker_road": return new int[]{-4, 4, -4, Bakehouse.STEP_F, 7};
            case "innkeeper": return new int[]{-4, 4, -4, Bakehouse.STEP_F, 14};
            case "baker_garden": case "brewer_garden": return new int[]{-4, 4, -4, Bakehouse.STEP_F, 8};
            case "gardener_garden": case "fletcher_garden": return new int[]{-3, 3, -3, 4, 5};
            case "painter_garden": return new int[]{-3, 3, -3, 4, 6};
            case "smith_garden": return new int[]{-4, 4, -4, 3, 5};
            case "collector_garden": return new int[]{-4, 4, -4, 5, 5};
            case "baker_foundry": return new int[]{-3, 3, -3, 4, 7};
            case "gardener_foundry": return new int[]{-3, 3, -3, 4, 5};
            case "mason_foundry": return new int[]{-3, 3, -3, 3, 6};
            case "fletcher_foundry": return new int[]{-4, 4, -4, Bakehouse.STEP_F, 8};
            case "painter_foundry": return new int[]{-3, 3, -2, 3, 5};
            case "smith_foundry": return new int[]{-3, 3, -3, 3, 8};
            case "brewer_foundry": return new int[]{-3, 3, -3, 3, 5};
            case "collector_foundry": return new int[]{-4, 4, -3, Bakehouse.STEP_F, 6};
            case "tinker_foundry": return new int[]{-3, 3, -3, 3, 5};
            case "baker_cemetery": return new int[]{-4, 4, -3, 3, 5};
            case "gardener_cemetery": return new int[]{-3, 3, -3, 3, 4};
            case "mason_cemetery", "smith_cemetery": return new int[]{-3, 3, -3, 3, 5};
            case "fletcher_cemetery": return new int[]{-3, 3, -3, 3, 8};
            case "painter_cemetery": return new int[]{-3, 3, -4, 4, 5};
            case "brewer_cemetery": return new int[]{-3, 3, -3, 3, 6};
            case "collector_cemetery": return new int[]{-4, 4, -3, 4, 5};
            case "mourner_cemetery": return new int[]{-3, 3, -3, 2, 6};
            // Down in a chamber: two blocks behind the keeper, six high, and the end wall seventeen long.
            case "baker_crypt": case "gardener_crypt": case "fletcher_crypt": case "painter_crypt": case "brewer_crypt": return new int[]{-4, 4, -2, 3, 5};
            case "mason_crypt": case "collector_crypt": return new int[]{-8, 8, -2, 3, 5};
            case "gardener_road": return new int[]{-3, 3, -3, 4, 5};
            case "fletcher_road": return new int[]{-2, 2, -3, 5, 5};
            case "mason_road", "collector_road": return new int[]{-3, 3, -3, 3, 6};
            case "painter_road": return new int[]{-3, 3, -3, 2, 5};
            case "smith_road": return new int[]{-3, 3, -3, 4, 5};
            case "brewer_road": return new int[]{-3, 3, -2, 2, 6};
            case "coachman": return new int[]{-5, 5, -1, 1, 5};
            case "drover": return new int[]{-2, 2, -2, 1, 6};
            case "landlord": return new int[]{-2, 2, -1, 1, 4};
            case "sexton_cemetery": return new int[]{-2, 2, -1, 1, 9};
            case "digger_cemetery", "vigil_cemetery": return new int[]{-2, 2, -1, 1, 4};      // the burnt chapel's beam is just above it
            case "grower_garden", "ferryman_garden", "topiary_garden": return new int[]{-2, 2, -1, 1, 5};
            case "pumper_garden": return new int[]{-1, 1, -1, 1, 7};                         // it stands in the Pump House's doorway
            case "cook_foundry": return new int[]{-1, 1, -1, 1, 5};                          // these stand in the openings of theirs
            case "cribman_foundry", "tapper_foundry": return new int[]{-1, 1, -1, 1, 6};
            case "foreman_foundry": return new int[]{-1, 1, -1, 1, 7};
            case "chaplain_cemetery", "family_cemetery": return new int[]{-2, 2, -1, 1, 7};
            default: break;
        }
        return "baker".equals(look) ? new int[]{-3, 3, -4, Bakehouse.STEP_F, 10} : walkIn(look) ? new int[]{-3, 3, -3, Bakehouse.STEP_F, 7} : new int[]{-3, 3, -3, 2, 7};
    }

    /** The two corners of the protected area. */
    static BlockPos[] box(BlockPos s, Direction front, String look) {
        if ("smith_crypt".equals(look)) return new BlockPos[]{at(s, front, -2, -1, -1), at(s, front, 2, 3, 2)};
        int[] g = span(look);
        if (below(look)) return new BlockPos[]{at(s, front, g[0], -1, g[2]), at(s, front, g[1], g[4], g[3])};
        return new BlockPos[]{at(s, front, g[0], -4, g[2]), at(s, front, g[1], g[4], g[3])};
    }

    /** Where the island's chest goes. */
    static BlockPos chest(BlockPos s, Direction front, String look) {
        if ("smith_crypt".equals(look)) return at(s, front, -2, 0, 1);
        if (below(look)) return at(s, front, -3, 0, 3);
        if (walkIn(look)) return at(s, front, "baker".equals(look) || "innkeeper".equals(look) ? -2 : 2, 0, Bakehouse.STEP_F);   // the round doors swing back to the left
        return switch (look) {
            case "gardener_road" -> at(s, front, -2, 0, 4);
            case "fletcher_road" -> at(s, front, 2, 0, 5);
            case "gardener_garden", "painter_garden" -> at(s, front, -3, 0, 4);
            case "baker_foundry", "gardener_foundry" -> at(s, front, -3, 0, 4);
            case "tinker_foundry", "brewer_foundry" -> at(s, front, -3, 0, 3);
            case "baker_cemetery" -> at(s, front, -4, 0, 3);
            case "gardener_cemetery", "mason_cemetery", "fletcher_cemetery", "smith_cemetery", "brewer_cemetery" -> at(s, front, -3, 0, 3);
            case "painter_cemetery" -> at(s, front, -3, 0, 5);
            case "collector_cemetery" -> at(s, front, -3, 0, 4);
            case "fletcher_garden" -> at(s, front, 3, 0, 4);
            case "smith_garden" -> at(s, front, -4, 0, 3);
            case "collector_garden" -> at(s, front, 3, 0, 5);
            case "mason_road" -> at(s, front, -3, 0, 0);
            case "smith_road" -> at(s, front, -3, 0, 1);
            case "collector_road" -> at(s, front, 3, 0, 2);
            case "coachman" -> at(s, front, -4, 0, 2);
            default -> at(s, front, -3, 0, 2);
        };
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
            case "baker_road" -> pie(p);
            case "gardener_road" -> harvest(p);
            case "mason_road" -> road(p);
            case "fletcher_road" -> green(p);
            case "painter_road" -> hoarding(p);
            case "smith_road" -> mantrap(p);
            case "brewer_road" -> wagon(p);
            case "collector_road" -> coach(p);
            case "innkeeper" -> inn(p);
            case "baker_garden" -> mushroom(p);
            case "gardener_garden" -> bed(p);
            case "mason_garden" -> well(p);
            case "fletcher_garden" -> reeds(p);
            case "painter_garden" -> moth(p);
            case "smith_garden" -> shell(p);
            case "brewer_garden" -> hive(p);
            case "collector_garden" -> pool(p);
            case "florist_garden" -> glasshouse(p);
            case "baker_foundry" -> slagOven(p);
            case "gardener_foundry" -> rustGarden(p);
            case "mason_foundry" -> mouldShop(p);
            case "fletcher_foundry" -> boiler(p);
            case "painter_foundry" -> scorchedWall(p);
            case "smith_foundry" -> steamHammer(p);
            case "brewer_foundry" -> still(p);
            case "collector_foundry" -> payOffice(p);
            case "tinker_foundry" -> toyBox(p);
            case "baker_cemetery" -> wake(p);
            case "gardener_cemetery" -> plot(p);
            case "mason_cemetery" -> tombcutter(p);
            case "fletcher_cemetery" -> gibbet(p);
            case "painter_cemetery" -> gallery(p);
            case "smith_cemetery" -> coffins(p);
            case "brewer_cemetery" -> pavilion(p);
            case "collector_cemetery" -> dig(p);
            case "mourner_cemetery" -> lychgate(p);
            case "baker_crypt" -> niches(p);
            case "gardener_crypt" -> rootCellar(p);
            case "mason_crypt" -> unfinished(p);
            case "fletcher_crypt" -> ribs(p);
            case "painter_crypt" -> shrine(p);
            case "brewer_crypt" -> jars(p);
            case "collector_crypt" -> skulls(p);
            case "coachman" -> livery(p);
            case "drover" -> lastOx(p);
            case "landlord" -> greatCask(p);
            case "sexton_cemetery" -> stall(p, ModContent.PASSING_BELL.get(), Blocks.DEEPSLATE_TILES, 8);
            case "digger_cemetery" -> stall(p, ModContent.GRAVE_HILL.get(), Blocks.COARSE_DIRT, 3);
            case "chaplain_cemetery" -> stall(p, ModContent.WAX_ORGAN.get(), Blocks.DEEPSLATE_TILES, 3);
            case "vigil_cemetery" -> stall(p, ModContent.KEPT_EYE.get(), Blocks.DARK_OAK_PLANKS, 3);
            case "family_cemetery" -> stall(p, ModContent.FAMILY_COAT.get(), Blocks.POLISHED_DEEPSLATE, 3);
            case "grower_garden" -> stall(p, ModContent.PLANTED_ROW.get(), Blocks.COARSE_DIRT, 3);
            case "ferryman_garden" -> stall(p, ModContent.CASTOFF_HUT.get(), Blocks.DARK_OAK_PLANKS, 3);
            case "topiary_garden" -> stall(p, ModContent.CLIPPED_GUESTS.get(), Blocks.POLISHED_ANDESITE, 3);
            case "pumper_garden" -> stall(p, ModContent.NIGHT_SLUICE.get(), Blocks.MOSSY_STONE_BRICKS, 3);
            case "cook_foundry" -> stall(p, ModContent.SHIFT_TIN.get(), Blocks.DARK_OAK_PLANKS, 3);
            case "cribman_foundry" -> stall(p, ModContent.BODY_CRIB.get(), Blocks.POLISHED_DEEPSLATE, 3);
            case "foreman_foundry" -> stall(p, ModContent.CUT_OFFICE.get(), Blocks.DARK_OAK_PLANKS, 3);
            case "tapper_foundry" -> stall(p, ModContent.IRON_RUNNER.get(), Blocks.POLISHED_BLACKSTONE_BRICKS, 3);
            default -> {}
        }
        if (!below(look)) p.footing();
        p.join();
        // The counter: nobody walks in on the keeper. In a room, nobody climbs over it either.
        if (walkIn(look)) for (int x = g[0] + 1; x < g[1]; x++) for (int y = 0; y <= 3; y++) if (p.get(x, y, 1).isAir()) p.set(x, y, 1, Blocks.BARRIER.defaultBlockState());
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
    /** Where players' faces hang, x, y and f: on the easels, and on the four newest posters of the Wall of Faces. */
    private static final int[][] ON_EASELS = {{-3, 2, 1}, {3, 2, 1}, {-3, 2, -1}, {3, 2, -1}}, ON_POSTERS = {{-2, 2, -1}, {2, 2, -1}, {-2, 1, -1}, {2, 1, -1}};

    /**
     * 0.184.0: the faces on the painter's easels, and on the newest of the Wall of Faces' posters, are those of everybody playing, the front (or upper) two first. Alone, all four are
     * yours; with more than four players, others get their turn each day. Asked every few seconds, so whoever joins is painted.
     */
    static void faces(Keepers.Keeper k, ServerLevel level) {
        java.util.List<net.minecraft.server.level.ServerPlayer> l = new java.util.ArrayList<>(level.getServer().getPlayerList().getPlayers());
        if (l.isEmpty()) return;
        l.sort(java.util.Comparator.comparing(net.minecraft.server.level.ServerPlayer::getUUID));
        int[][] on = "painter_road".equals(k.look()) ? ON_POSTERS : ON_EASELS;
        int turn = l.size() > on.length ? (int) Math.floorMod(level.getDayTime() / 24000L * on.length, (long) l.size()) : 0;
        BlockPos s = k.blockPosition().below(keeperY(k.look()));
        for (int i = 0; i < on.length; i++) {
            BlockPos q = at(s, k.front(), on[i][0], on[i][1], on[i][2]);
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

    // ------------------------------------------------------------------ the Old Road's own shops and its inn (0.184.0)

    private static BlockState b(Block b) {
        return b.defaultBlockState();
    }

    private static BlockState hung() {
        return Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    /** The Blackbird Pie: a pie the size of a house, in its tin on a white plate. A slice is out of it, and that is the way in. */
    private static void pie(P p) {
        final int D = Bakehouse.DOOR_F;
        Block[] crust = {Blocks.ORANGE_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.BROWN_TERRACOTTA};
        for (int x = -4; x <= 4; x++) for (int f = -4; f <= Bakehouse.STEP_F; f++) {
            double d = Math.hypot(x, f);
            p.set(x, -1, f, b(d < 3.5 ? (p.rng.nextInt(4) == 0 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.SPRUCE_PLANKS) : d < 5.2 ? Blocks.SMOOTH_QUARTZ : Blocks.COARSE_DIRT));
            if (d >= 3.5 && d < 4.6) {
                p.set(x, 0, f, b((x + f) % 2 == 0 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.POLISHED_ANDESITE));       // the tin
                for (int y = 1; y <= 2; y++) p.set(x, y, f, b(crust[p.rng.nextInt(crust.length)]));
                p.set(x, 3, f, b((x + f) % 2 == 0 ? Blocks.SMOOTH_SANDSTONE : Blocks.ORANGE_TERRACOTTA));          // crimped
            }
            // The lid: a lattice, the filling glowing between.
            if (d < 3.9) p.set(x, 4, f, b(x % 2 == 0 || f % 2 == 0 ? crust[p.rng.nextInt(crust.length)] : Blocks.PURPLE_STAINED_GLASS));
            if (d < 1.9) p.set(x, 5, f, b(x == 0 && f == 0 ? Blocks.PURPLE_STAINED_GLASS : Blocks.ORANGE_TERRACOTTA));
        }
        p.door(ModContent.PIE_DOOR.get());
        // Inside: the counter, pies cooling, warm light.
        for (int x = -3; x <= 3; x++) p.set(x, 0, 1, Math.abs(x) >= 2 ? Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, p.F) : p.stair(Blocks.SPRUCE_STAIRS, p.B, true));
        p.set(-2, 0, -1, b(Blocks.SPRUCE_PLANKS));
        p.set(-2, 1, -1, b(Blocks.CAKE));
        p.set(2, 0, -1, b(Blocks.SPRUCE_PLANKS));
        p.set(2, 1, -1, b(Blocks.CAKE));
        p.prop("grain_sacks", -1, 0, -2, p.F);
        p.prop("crates", 1, 0, -2, p.F);
        for (int x : new int[]{-2, 2}) p.set(x, 3, -1, hung());
        p.set(0, 3, 2, hung());
    }

    /** The Harvest Row: a lane between sheaves of straw, and the wicker man at the end of it on a bonfire nobody has lit yet. */
    private static void harvest(P p) {
        p.floor(Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT, Blocks.PODZOL);
        for (int f = -3; f <= 4; f++) for (int x : new int[]{-3, -2, 2, 3}) {
            if (Math.abs(x) == 2 && (f == 4 || f == -3)) continue;
            int h = Math.abs(x) == 3 ? 2 + p.rng.nextInt(2) : f <= 2 ? 2 : 1;
            for (int y = 0; y < h; y++) p.set(x, y, f, p.log(Blocks.HAY_BLOCK, Direction.UP));
            if (h == 2 && Math.abs(x) == 2 && f % 2 == 0) p.set(x, 2, f, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, x < 0 ? p.R : p.L));
        }
        for (int x = -1; x <= 1; x++) for (int y = 0; y <= 2 + (x == 0 ? 1 : 0); y++) p.set(x, y, -3, p.log(Blocks.HAY_BLOCK, Direction.UP));
        // The bonfire: he stands on a log in the middle of it.
        for (int x = -1; x <= 1; x++) for (int f = -1; f <= 1; f++)
            p.set(x, 0, f, x == 0 && f == 0 ? p.log(Blocks.OAK_LOG, Direction.UP) : Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false).setValue(CampfireBlock.FACING, p.F));
        for (int x : new int[]{-1, 1}) p.set(x, 0, -2, p.log(Blocks.OAK_LOG, p.R));
        p.set(0, 0, -2, p.log(Blocks.SPRUCE_LOG, p.R));
        p.set(2, 0, 4, b(Blocks.LANTERN));
    }

    /** The Flat Mason: a short stretch of perfect road with him in it, and the great roller parked where it stopped. */
    private static void road(P p) {
        for (int x = -3; x <= 3; x++) for (int f = -3; f <= 3; f++)
            p.set(x, -1, f, b(Math.abs(x) == 3 ? (p.rng.nextInt(3) == 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.COARSE_DIRT) : Math.abs(x) == 2 ? Blocks.POLISHED_ANDESITE : Blocks.SMOOTH_STONE));
        p.set(0, 0, -2, ModContent.STONE_ROLLER.get().defaultBlockState().setValue(Bakehouse.FACING, p.F));
        for (int x = -1; x <= 1; x++) for (int f = -3; f <= -1; f++) for (int y = 0; y <= 1; y++) if (p.get(x, y, f).isAir()) p.set(x, y, f, b(Blocks.BARRIER));
        p.set(-2, 0, 2, ModContent.ROAD_BARRIER.get().defaultBlockState().setValue(Bakehouse.FACING, p.F));
        // Lamps along it, and what he was mending it with.
        for (int x : new int[]{-3, 3}) for (int f : new int[]{-2, 3}) {
            for (int y = 0; y <= 1; y++) p.set(x, y, f, b(Blocks.COBBLESTONE_WALL));
            p.set(x, 2, f, b(Blocks.LANTERN));
        }
        p.set(3, 0, 0, b(Blocks.STONE_BRICKS));
        p.set(3, 0, -1, b(Blocks.STONE_BRICKS));
        p.set(3, 1, -1, b(Blocks.STONE_BRICK_SLAB));
        p.set(3, 0, 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 2));
        p.prop("milestone", -3, 0, 1, p.F);
    }

    /** The Archery Green: a shooting lane you walk up, every butt stuck with arrows, and the last target is the shopkeeper. */
    private static void green(P p) {
        for (int x = -2; x <= 2; x++) for (int f = -3; f <= 5; f++)
            p.set(x, -1, f, b(f == 5 && Math.abs(x) <= 1 ? Blocks.WHITE_CONCRETE : Math.abs(x) <= 1 && p.rng.nextInt(3) > 0 ? Blocks.DIRT_PATH : Blocks.GRASS_BLOCK));
        BlockState butt = ModContent.ARCHERY_BUTT.get().defaultBlockState().setValue(Bakehouse.FACING, p.F);
        for (int f = -2; f <= 4; f += 2) for (int x : new int[]{-2, 2}) {
            if (f == -2) {
                p.set(x, 0, f, p.log(Blocks.HAY_BLOCK, Direction.UP));
                p.set(x, 1, f, b(Blocks.TARGET));
            } else {
                p.set(x, 0, f, butt);
                p.set(x, 1, f, b(Blocks.BARRIER));
            }
        }
        for (int f = -1; f <= 5; f += 2) for (int x : new int[]{-2, 2}) {
            p.set(x, 0, f, b(Blocks.OAK_FENCE));
            p.set(x, 1, f, b(Blocks.LANTERN));
        }
        p.set(2, 1, 5, Blocks.AIR.defaultBlockState());
        // The backstop behind him: straw, with the shots that went wide of him in it.
        for (int x = -1; x <= 1; x++) for (int y = 0; y <= 3; y++) p.set(x, y, -3, x != 0 && y == 2 ? b(Blocks.TARGET) : p.log(Blocks.HAY_BLOCK, p.R));
        for (int x : new int[]{-2, 2}) for (int y = 0; y <= 4; y++) p.set(x, y, -3, p.log(Blocks.STRIPPED_OAK_LOG, Direction.UP));
        for (int x = -1; x <= 1; x++) p.set(x, 4, -3, p.log(Blocks.STRIPPED_OAK_LOG, p.R));
    }

    /** The Wall of Faces: one tall hoarding, its wings curving round you, papered with faces from top to bottom. */
    private static void hoarding(P p) {
        p.floor(Blocks.COBBLESTONE, Blocks.COARSE_DIRT, Blocks.MOSSY_COBBLESTONE);
        for (int x = -3; x <= 3; x++) for (int y = 0; y <= 4; y++) p.set(x, y, Math.abs(x) <= 1 ? -3 : -2, b(p.rng.nextInt(5) == 0 ? Blocks.OAK_PLANKS : Blocks.SPRUCE_PLANKS));
        for (int x = -3; x <= 3; x++) p.set(x, 5, Math.abs(x) <= 1 ? -3 : -2, b(Blocks.DARK_OAK_SLAB));
        p.set(0, 0, -2, ModContent.WALL_POSTERS.get().defaultBlockState().setValue(Bakehouse.FACING, p.F));
        for (int[] e : ON_POSTERS) p.set(e[0], e[1], e[2], Blocks.PLAYER_WALL_HEAD.defaultBlockState().setValue(WallSkullBlock.FACING, p.F));
        // The frame the sheet hangs from.
        for (int x : new int[]{-2, 2}) for (int y = 0; y <= 3; y++) p.set(x, y, 1, b(Blocks.SPRUCE_FENCE));
        for (int x = -2; x <= 2; x++) p.set(x, 4, 1, p.log(Blocks.STRIPPED_SPRUCE_LOG, p.R));
        p.set(0, 0, 1, ModContent.BLANK_SHEET.get().defaultBlockState().setValue(Bakehouse.FACING, p.F));
        // Paste, paper, and a light to read them by.
        p.set(2, 0, -1, Blocks.POWDER_SNOW_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        p.set(-2, 0, -1, b(Blocks.WHITE_WOOL));
        p.prop("crates", 3, 0, 0, p.L);
        for (int x : new int[]{-1, 1}) p.set(x, 3, 1, hung());
        p.set(3, 0, 2, b(Blocks.SPRUCE_FENCE));
        p.set(3, 1, 2, b(Blocks.LANTERN));
    }

    /** The Mantrap Forge: a forge under a lean-to, reached between the jaws of a mantrap as big as a cart, over its plate. */
    private static void mantrap(P p) {
        p.floor(Blocks.COBBLED_DEEPSLATE, Blocks.COARSE_DIRT, Blocks.DEEPSLATE_TILES);
        for (int x = -3; x <= 3; x++) for (int y = 0; y <= 3; y++) p.set(x, y, -3, b(p.rng.nextInt(4) == 0 ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.DEEPSLATE_BRICKS));
        for (int x : new int[]{-3, 3}) for (int f = -2; f <= 0; f++) for (int y = 0; y <= (f == 0 ? 3 : 1); y++) p.set(x, y, f, f == 0 ? p.log(Blocks.DARK_OAK_LOG, Direction.UP) : b(Blocks.COBBLED_DEEPSLATE));
        for (int x = -3; x <= 3; x++) for (int f = -3; f <= 0; f++) p.set(x, 4, f, b(Blocks.DARK_OAK_PLANKS));
        for (int x = -3; x <= 3; x++) p.set(x, 4, 1, p.stair(Blocks.DARK_OAK_STAIRS, p.B, false));
        for (int x : new int[]{-1, 1}) p.set(x, 0, -2, Blocks.BLAST_FURNACE.defaultBlockState().setValue(AbstractFurnaceBlock.FACING, p.F).setValue(AbstractFurnaceBlock.LIT, true));
        p.set(0, 0, -2, b(Blocks.LAVA_CAULDRON));
        p.set(-2, 0, 0, Blocks.ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, p.F));
        p.prop("crates", 2, 0, 0, p.F);
        for (int x : new int[]{-2, 2}) {
            p.set(x, 3, -1, b(Blocks.CHAIN));
            p.set(x, 2, -1, hung());
        }
        p.set(0, 0, 2, b(Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE));
        p.set(0, 0, 3, ModContent.MANTRAP_JAWS.get().defaultBlockState().setValue(Bakehouse.FACING, p.F));
    }

    /** The Leech Wagon: a covered wagon, its side let down for a counter, and rows of coloured jars lit from behind. */
    private static void wagon(P p) {
        p.floor(Blocks.COARSE_DIRT, Blocks.DIRT_PATH, Blocks.ROOTED_DIRT);
        BlockState canvas = b(Blocks.WHITE_WOOL), board = b(Blocks.SPRUCE_PLANKS);
        for (int x = -3; x <= 3; x++) for (int f = -2; f <= 0; f++) {
            p.set(x, 0, f, board);
            for (int y = 1; y <= 3; y++) if (Math.abs(x) == 3 || f == -2 || f == 0 && Math.abs(x) == 2) p.set(x, y, f, y == 1 ? b(Blocks.PURPLE_TERRACOTTA) : canvas);
            p.set(x, 4, f, Math.abs(x) == 3 ? b(Blocks.PURPLE_WOOL) : canvas);
        }
        for (int x = -3; x <= 3; x++) p.set(x, 5, -1, Math.abs(x) == 3 ? b(Blocks.PURPLE_WOOL) : canvas);
        // The jars.
        Block[] jar = {Blocks.RED_STAINED_GLASS, Blocks.LIME_STAINED_GLASS, Blocks.MAGENTA_STAINED_GLASS, Blocks.ORANGE_STAINED_GLASS, Blocks.CYAN_STAINED_GLASS};
        for (int x = -2; x <= 2; x++) {
            p.set(x, 1, -1, x == 0 ? b(Blocks.AIR) : b(Blocks.BOOKSHELF));
            p.set(x, 2, -1, b(jar[x + 2]));
            p.set(x, 3, -1, b(jar[(x + 4) % 5]));
            p.set(x, 2, -2, b(Blocks.SHROOMLIGHT));
        }
        p.set(0, 1, 1, ModContent.WAGON_SIDE.get().defaultBlockState().setValue(Bakehouse.FACING, p.F));
        for (int x = -1; x <= 1; x++) p.set(x, 0, 1, b(Blocks.BARRIER));
        p.prop("grain_sacks", 3, 0, 2, p.F);
    }

    /** Stand and Deliver: a coach on its side across the road with its wheels in the air, and boxes burst open round it. */
    private static void coach(P p) {
        p.floor(Blocks.COBBLESTONE, Blocks.DIRT_PATH, Blocks.MOSSY_COBBLESTONE);
        BlockState edge = b(Blocks.BLACK_CONCRETE), panel = b(Blocks.RED_TERRACOTTA);
        for (int x = -3; x <= 3; x++) for (int y = 0; y <= 3; y++) for (int f = -2; f <= 1; f++) {
            boolean ax = Math.abs(x) == 3, ay = y == 3, af = f == -2 || f == 1;
            if (!ax && !ay && !af || f == 1 && Math.abs(x) <= 1 && y < 3) continue;
            p.set(x, y, f, (ax ? 1 : 0) + (ay ? 1 : 0) + (af ? 1 : 0) > 1 || y == 0 ? edge : panel);
        }
        for (int x = -1; x <= 1; x++) p.set(x, 0, 1, b(Blocks.DARK_OAK_PLANKS));
        p.set(0, 1, 1, ModContent.COACH_DOOR.get().defaultBlockState().setValue(Bakehouse.FACING, p.F));
        for (int x : new int[]{-2, 2}) p.set(x, 2, 0, hung());
        for (int x : new int[]{-2, 2}) p.set(x, 0, -1, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        // What fell off it.
        p.prop("crates", 2, 0, 2, p.F);
        p.prop("travelers_pack", 3, 0, 3, p.L);
        p.set(2, 0, 3, b(Blocks.RED_CARPET));
        p.set(-3, 0, 3, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, p.R));
        p.set(3, 0, -3, b(Blocks.LANTERN));
        p.prop("grain_sacks", -3, 0, -3, p.R);
    }

    /** The Last Inn: three floors of front, and only the hall open: a desk, a wall of keys, and doors up the walls that are far too small. */
    private static void inn(P p) {
        final int D = Bakehouse.DOOR_F, S = Bakehouse.STEP_F;
        BlockState post = p.log(Blocks.DARK_OAK_LOG, Direction.UP), planks = b(Blocks.DARK_OAK_PLANKS), plaster = b(Blocks.WHITE_TERRACOTTA), glass = b(Blocks.TINTED_GLASS);
        for (int x = -4; x <= 4; x++) for (int f = -4; f <= S; f++) {
            boolean corner = Math.abs(x) == 4 && (f == -4 || f == D), wall = f <= D && (Math.abs(x) == 4 || f == -4 || f == D);
            p.set(x, -1, f, b(f == S ? (p.rng.nextInt(3) == 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE) : wall ? Blocks.STONE_BRICKS : Blocks.SPRUCE_PLANKS));
            if (f > D) continue;
            for (int y = 0; y <= 9; y++) {
                boolean beam = y == 4 || y == 7;
                if (corner) p.set(x, y, f, post);
                else if (wall) p.set(x, y, f, beam ? p.log(Blocks.STRIPPED_DARK_OAK_LOG, Math.abs(x) == 4 ? p.F : p.R) : y == 0 ? b(Blocks.STONE_BRICKS)
                        : Math.abs(x) == 2 && (f == D || f == -4) && y > 4 && y < 9 || x == 0 && f == D && y > 4 && y < 9 || Math.abs(x) == 4 && Math.abs(f) == 2 && y > 4 && y < 9 ? glass
                        : (x + f) % 3 == 0 && y > 4 ? post : plaster);
                else if (beam) p.set(x, y, f, planks);
            }
        }
        // The roof, over the front step too.
        for (int f = -4; f <= S; f++) {
            for (int x = 1; x <= 4; x++) {
                p.set(x, 14 - x, f, p.stair(Blocks.DARK_OAK_STAIRS, p.L, false));
                p.set(-x, 14 - x, f, p.stair(Blocks.DARK_OAK_STAIRS, p.R, false));
            }
            p.set(0, 13, f, planks);
            p.set(0, 14, f, b(Blocks.DARK_OAK_SLAB));
            if (f == -4 || f == D) for (int x = -3; x <= 3; x++) for (int y = 10; y <= 13 - Math.max(1, Math.abs(x)); y++) p.set(x, y, f, x == 0 && y == 11 ? glass : plaster);
        }
        for (int x : new int[]{-3, -2, 2, 3}) for (int y = 1; y <= 2; y++) p.set(x, y, D, b(Blocks.YELLOW_STAINED_GLASS_PANE));
        p.door(ModContent.BAKEHOUSE_DOOR.get());
        for (int x = -1; x <= 1; x++) p.set(x, 3, S, b(Blocks.DARK_OAK_SLAB));
        for (int x : new int[]{-1, 1}) p.set(x, 2, S, hung());
        p.prop("travelers_pack", 3, 0, S, p.F);
        // The hall: a strip of red carpet up to the desk.
        for (int f = 2; f <= 3; f++) p.set(0, 0, f, b(Blocks.RED_CARPET));
        for (int x = -3; x <= 3; x++) p.set(x, 0, 1, Math.abs(x) == 3 ? b(Blocks.BOOKSHELF) : p.stair(Blocks.DARK_OAK_STAIRS, p.B, true));
        // Everybody's keys.
        for (int x = -3; x <= 3; x++) for (int y = 1; y <= 3; y++) p.set(x, y, -3, Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(net.minecraft.world.level.block.TripWireHookBlock.FACING, p.F));
        for (int x : new int[]{-3, 3}) p.set(x, 0, -3, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, p.F));
        // Doors up the walls, for guests a good deal smaller than you.
        Block[] wood = {Blocks.OAK_TRAPDOOR, Blocks.SPRUCE_TRAPDOOR, Blocks.DARK_OAK_TRAPDOOR};
        for (int x : new int[]{-3, 3}) for (int f = -2; f <= 0; f++) for (int y = 0; y <= 3; y++)
            p.set(x, y, f, wood[p.rng.nextInt(3)].defaultBlockState().setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, x < 0 ? p.R : p.L).setValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN, true));
        for (int x : new int[]{-2, 2}) p.set(x, 3, -1, hung());
        p.set(0, 3, 2, hung());
        p.prop("board_bench", -3, 0, 2, p.R);
    }

    // ------------------------------------------------------------------ the Sunken Garden's own shops and its stall (0.184.0)

    /** The Proving Mound: the inside of a mushroom as big as a house, pale stem all round and a red cap on top. */
    private static void mushroom(P p) {
        for (int x = -4; x <= 4; x++) for (int f = -4; f <= Bakehouse.STEP_F; f++) {
            double d = Math.hypot(x, f);
            p.set(x, -1, f, b(d < 3.5 ? (p.rng.nextInt(4) == 0 ? Blocks.PODZOL : Blocks.MYCELIUM) : d < 4.6 ? Blocks.MUSHROOM_STEM : p.rng.nextInt(3) == 0 ? Blocks.MOSS_BLOCK : Blocks.PODZOL));
            if (d >= 3.5 && d < 4.6) for (int y = 0; y <= 3; y++) p.set(x, y, f, b(Blocks.MUSHROOM_STEM));
            // The cap, its gills showing overhead.
            if (d < 5.2) p.set(x, 4, f, d < 3.5 ? p.log((x + f) % 2 == 0 ? Blocks.STRIPPED_BIRCH_LOG : Blocks.STRIPPED_OAK_LOG, p.F) : cap(p));
            if (d < 4.6) p.set(x, 5, f, cap(p));
            if (d < 3.7) p.set(x, 6, f, cap(p));
            if (d < 2.3) p.set(x, 7, f, cap(p));
        }
        p.door(ModContent.MUSHROOM_DOOR.get());
        for (int x = -3; x <= 3; x++) p.set(x, 0, 1, Math.abs(x) >= 2 ? Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, p.F) : p.stair(Blocks.BIRCH_STAIRS, p.B, true));
        // Shelves of buns, rising.
        for (int x : new int[]{-2, 2}) for (int f = -2; f <= -1; f++) {
            p.set(x, 0, f, b(Blocks.BIRCH_PLANKS));
            p.set(x, 1, f, f == -1 ? b(Blocks.CAKE) : b(Blocks.BROWN_MUSHROOM_BLOCK));
        }
        for (int x = -1; x <= 1; x++) p.set(x, 0, -3, b(x == 0 ? Blocks.BROWN_MUSHROOM_BLOCK : Blocks.POTTED_RED_MUSHROOM));
        for (int x : new int[]{-2, 2}) p.set(x, 3, -1, hung());
        p.set(0, 3, 2, hung());
        for (int x : new int[]{-3, 3}) p.set(x, 0, Bakehouse.STEP_F, b(x < 0 ? Blocks.POTTED_RED_MUSHROOM : Blocks.POTTED_BROWN_MUSHROOM));
        // Mycelium dies under anything solid.
        for (int x = -3; x <= 3; x++) for (int f = -3; f <= 3; f++) if (p.get(x, -1, f).is(Blocks.MYCELIUM) && p.get(x, 0, f).canOcclude()) p.set(x, -1, f, b(Blocks.PODZOL));
    }

    private static BlockState cap(P p) {
        return b(p.rng.nextInt(7) == 0 ? Blocks.MUSHROOM_STEM : Blocks.RED_MUSHROOM_BLOCK);
    }

    /** The Hungry Bed: a flowerpot as big as a room, with a piece out of its front. The leaves round its rim are the model's. */
    private static void bed(P p) {
        p.floor(Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT, Blocks.MOSS_BLOCK);
        for (int x = -3; x <= 3; x++) for (int f = -3; f <= 3; f++) {
            double d = Math.hypot(x, f);
            if (d < 2.5) p.set(x, -1, f, b(p.rng.nextInt(3) == 0 ? Blocks.ROOTED_DIRT : Blocks.PODZOL));
            if (d < 2.5 || d >= 3.7 || f == 3 && Math.abs(x) <= 1) continue;
            p.set(x, -1, f, b(Blocks.TERRACOTTA));
            for (int y = 0; y <= 1; y++) p.set(x, y, f, b(p.rng.nextInt(9) == 0 ? Blocks.BROWN_TERRACOTTA : Blocks.TERRACOTTA));
            p.set(x, 2, f, b(Blocks.CUT_RED_SANDSTONE_SLAB));
        }
        p.set(0, 0, -2, ModContent.BED_LEAVES.get().defaultBlockState().setValue(Bakehouse.FACING, p.F));
        // What broke out of it, and what is growing round his feet.
        p.set(-1, -1, 4, b(Blocks.COARSE_DIRT));
        p.set(-1, 0, 4, b(Blocks.CUT_RED_SANDSTONE_SLAB));
        for (int x : new int[]{-1, 1}) p.set(x, 0, -2, b(Blocks.FERN));
        for (int x : new int[]{-2, 2}) p.set(x, 0, -1, b(Blocks.FERN));
        for (int x : new int[]{-2, 2}) {
            p.set(x, 0, 1, b(Blocks.COMPOSTER));
            p.set(x, 1, 1, b(Blocks.LANTERN));
        }
        for (int[] c : new int[][]{{-3, -3}, {3, -3}, {3, 3}}) p.set(c[0], 0, c[1], b(Blocks.AZALEA));
    }

    /** The Wellhead: a stone well you can walk round, a little roof over it, and her down it. */
    private static void well(P p) {
        p.floor(Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE, Blocks.MOSS_BLOCK);
        Block[] stone = {Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS};
        for (int x = -1; x <= 1; x++) for (int f = -1; f <= 1; f++) p.set(x, x == 0 && f == 0 ? -1 : 0, f, b(x == 0 && f == 0 ? Blocks.BLACK_CONCRETE : stone[p.rng.nextInt(4)]));
        p.set(0, 0, -2, ModContent.WELL_LID.get().defaultBlockState().setValue(Bakehouse.FACING, p.F));
        for (int x : new int[]{-2, 2}) for (int y = 0; y <= 3; y++) p.set(x, y, 0, b(Blocks.SPRUCE_FENCE));
        for (int x = -3; x <= 3; x++) {
            p.set(x, 4, 1, p.stair(Blocks.DARK_OAK_STAIRS, p.B, false));
            p.set(x, 4, -1, p.stair(Blocks.DARK_OAK_STAIRS, p.F, false));
            p.set(x, 4, 0, p.log(Blocks.STRIPPED_SPRUCE_LOG, p.R));
            p.set(x, 5, 0, b(Blocks.DARK_OAK_SLAB));
        }
        for (int x : new int[]{-3, 3}) p.set(x, 3, 0, hung());
        p.prop("drowned_basket", 3, 0, -2, p.F);
        p.set(-3, 0, -2, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        p.set(3, 0, 2, b(Blocks.MOSSY_COBBLESTONE_WALL));
        p.set(-2, 0, -3, b(Blocks.MOSS_CARPET));
        p.set(3, 0, 0, b(Blocks.MOSS_CARPET));
    }

    /** The Reed Blind, from the front (f 4) back, x -3 to 3: R reeds, W water, P boards, K her, C her counter, M mud with the lamp on it. */
    private static final String[] REEDS = {"RMRRPPM", "RWRWPPR", "RWPPPPR", "RWWCWRR", "RWRKRWR", "RWRWRWR", "RWWRWWR", "RRRRRRR"};

    /** The Reed Blind: boards laid through shallow water and tall reeds, turning before they get to her. */
    private static void reeds(P p) {
        for (int pass = 0; pass <= 2; pass++) for (int i = 0; i < REEDS.length; i++) for (int x = -3; x <= 3; x++) {
            int f = 4 - i;
            char c = reed(x, f);
            if (pass == 0) p.set(x, -1, f, b(c == 'P' || c == 'K' ? (p.rng.nextInt(4) == 0 ? Blocks.STRIPPED_OAK_WOOD : Blocks.SPRUCE_PLANKS) : Blocks.MUD));
            else if (pass == 1 && c == 'W') {
                p.set(x, -2, f, b(Blocks.MUD));
                p.set(x, -1, f, b(Blocks.WATER));
            } else if (pass == 2 && c == 'R') {
                boolean wet = reed(x - 1, f) == 'W' || reed(x + 1, f) == 'W' || reed(x, f - 1) == 'W' || reed(x, f + 1) == 'W';
                if (wet) for (int y = 0, h = x == 3 ? 2 : 2 + p.rng.nextInt(2); y < h; y++) p.set(x, y, f, b(Blocks.SUGAR_CANE));
                else p.set(x, 0, f, b(Blocks.FERN));
            }
        }
        for (int[] c : new int[][]{{-2, 1}, {-2, -1}, {2, -2}}) p.set(c[0], 0, c[1], b(Blocks.LILY_PAD));
        p.set(0, 0, 1, p.log(Blocks.STRIPPED_SPRUCE_LOG, p.R));
        // The one lamp.
        for (int y = 0; y <= 1; y++) p.set(-2, y, 4, b(Blocks.SPRUCE_FENCE));
        p.set(-2, 2, 4, b(Blocks.LANTERN));
    }

    private static char reed(int x, int f) {
        return x < -3 || x > 3 || f > 4 || f < -3 ? ' ' : REEDS[4 - f].charAt(x + 3);
    }

    /** The Moth Room: a round pavilion hung with strips of gauze, open in front and at both sides, one lantern in a cage. */
    private static void moth(P p) {
        p.floor(Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.MOSS_BLOCK);
        BlockState[] wool = {b(Blocks.WHITE_WOOL), b(Blocks.PINK_WOOL), b(Blocks.MAGENTA_WOOL), b(Blocks.PURPLE_WOOL)};
        BlockState[] gauze = {b(Blocks.WHITE_STAINED_GLASS_PANE), b(Blocks.PINK_STAINED_GLASS_PANE), b(Blocks.MAGENTA_STAINED_GLASS_PANE), b(Blocks.PURPLE_STAINED_GLASS_PANE)};
        for (int x = -3; x <= 3; x++) for (int f = -3; f <= 4; f++) {
            double d = Math.hypot(x, f - 0.5);
            int gore = (int) Math.floorMod(Math.round(Math.atan2(x, f - 0.5) / Math.PI * 8), 4L);
            if (d < 4.2) p.set(x, 4, f, wool[gore]);
            if (d < 2.9) p.set(x, 5, f, wool[gore]);
            if (d < 1.3) p.set(x, 6, f, wool[gore]);
            if (d < 3.0 || d >= 4.2) continue;
            boolean way = f == 4 && Math.abs(x) <= 1 || Math.abs(x) == 3 && (f == 0 || f == 1);
            boolean post = Math.abs(x) == 2 && (f == 4 || f == -3) || Math.abs(x) == 3 && (f == 2 || f == -1);
            for (int y = 0; y <= 3; y++) if (post) p.set(x, y, f, p.log(Blocks.STRIPPED_CHERRY_LOG, Direction.UP));
            else if (!way || y == 3) p.set(x, y, f, gauze[Math.floorMod(x + 2 * f + 7, 4)]);
        }
        // The lantern, and the cage they put it in for her own good.
        p.set(0, 3, 2, hung());
        for (int[] c : new int[][]{{-1, 2}, {1, 2}, {0, 3}}) p.set(c[0], 3, c[1], b(Blocks.IRON_BARS));
        // Dust sheets, dye, and the cocoon at the back.
        for (int y = 1; y <= 3; y++) p.set(-1, y, -2, b(Blocks.BONE_BLOCK));
        p.set(1, 0, -2, b(Blocks.LOOM));
        for (int[] c : new int[][]{{-2, 0}, {2, 0}, {0, 2}, {0, 3}, {-1, 3}, {1, 3}, {2, 1}}) p.set(c[0], 0, c[1], b(p.rng.nextBoolean() ? Blocks.PINK_CARPET : Blocks.PURPLE_CARPET));
    }

    /** The Tidewrack Forge: a great spiral shell on its side in a rock pool, with a forge in its mouth. Its spire and lip are the model's. */
    private static void shell(P p) {
        p.floor(Blocks.SAND, Blocks.GRAVEL, Blocks.MOSSY_COBBLESTONE);
        double[] r = {1.7, 2.3, 2.8, 2.8, 2.7, 2.3};
        BlockState[] band = {b(Blocks.SMOOTH_SANDSTONE), b(Blocks.WHITE_TERRACOTTA), b(Blocks.TERRACOTTA)};
        for (int x = -3; x <= 2; x++) for (int f = -4; f <= 1; f++) for (int y = 0; y <= 4; y++) {
            if (!whorl(r, x, y, f)) continue;
            boolean skin = !whorl(r, x - 1, y, f) || !whorl(r, x + 1, y, f) || !whorl(r, x, y + 1, f) || !whorl(r, x, y, f - 1) || !whorl(r, x, y, f + 1) || y == 0 && f < -2;
            if (Math.abs(x) <= 1 && f >= -1 && y <= 2) skin = false;                      // his room in it, and its mouth
            p.set(x, y, f, skin ? band[Math.floorMod(x + (int) Math.round(Math.atan2(y - 1.9, f + 1.5)), 3)] : b(Blocks.AIR));
        }
        // What is inside the spire, unseen.
        for (int x = 3; x <= 4; x++) for (int f = -3; f <= -1; f++) for (int y = 0; y <= (x == 3 ? 3 : 2); y++) p.set(x, y, f, b(ModContent.BAKEHOUSE_PART.get()));
        // The forge at the back of the mouth, and the ledge he works at.
        for (int x = -1; x <= 1; x++) {
            p.set(x, 0, -2, x == 0 ? b(Blocks.LAVA_CAULDRON) : Blocks.BLAST_FURNACE.defaultBlockState().setValue(AbstractFurnaceBlock.FACING, p.F).setValue(AbstractFurnaceBlock.LIT, true));
            p.set(x, 0, 1, b(Blocks.SMOOTH_SANDSTONE));
        }
        p.set(0, 1, 2, ModContent.SHELL_DOOR.get().defaultBlockState().setValue(Bakehouse.FACING, p.F));
        // The rock pool: puddles, weed, and what the tide left.
        for (int[] c : new int[][]{{-3, 2}, {-2, 2}, {2, 2}, {3, 2}, {3, 1}}) {
            p.set(c[0], -2, c[1], b(Blocks.STONE));
            p.set(c[0], -1, c[1], b(Blocks.WATER));
        }
        p.set(2, -1, 2, Blocks.TUBE_CORAL_FAN.defaultBlockState());
        p.set(-2, -1, 2, Blocks.SEA_PICKLE.defaultBlockState());
        p.set(-4, 0, 1, b(Blocks.MOSSY_COBBLESTONE_WALL));
        p.set(4, 0, 2, b(Blocks.MOSSY_COBBLESTONE));
        p.set(4, 0, 3, b(Blocks.LANTERN));
        p.prop("drowned_basket", -4, 0, 0, p.F);
    }

    private static boolean whorl(double[] r, int x, int y, int f) {
        return x >= -3 && x <= 2 && y >= 0 && Math.hypot(y - 1.9, f + 1.5) <= r[x + 3];
    }

    /** How far that spot is from the middle of a six-sided room, its flat sides in front and behind. */
    private static double hex(int x, int f) {
        return Math.max(Math.abs(f), 0.87 * Math.abs(x) + 0.5 * Math.abs(f));
    }

    /** The Quiet Hive: a six-sided room of honeycomb under a straw skep, the light coming in through the honey. */
    private static void hive(P p) {
        final double E = 4.15;
        for (int x = -4; x <= 4; x++) for (int f = -4; f <= Bakehouse.STEP_F; f++) {
            double d = hex(x, f);
            p.set(x, -1, f, b(d <= E ? (p.rng.nextInt(3) == 0 ? Blocks.STRIPPED_OAK_WOOD : Blocks.HONEYCOMB_BLOCK) : p.rng.nextInt(3) == 0 ? Blocks.DIRT_PATH : Blocks.GRASS_BLOCK));
            if (d > E) continue;
            boolean wall = hex(x - 1, f) > E || hex(x + 1, f) > E || hex(x, f - 1) > E || hex(x, f + 1) > E;
            if (wall) for (int y = 0; y <= 3; y++)
                p.set(x, y, f, b(y == 1 || y == 2 ? (Math.floorMod(x + f + y, 2) == 0 ? Blocks.ORANGE_STAINED_GLASS : Blocks.HONEYCOMB_BLOCK) : y == 0 ? Blocks.STRIPPED_OAK_WOOD : Blocks.HONEYCOMB_BLOCK));
            // The skep: coils of straw, each smaller than the last.
            for (int y = 4; y <= 7; y++) if (d <= E - (y - 4) * 1.05) p.set(x, y, f, p.log(Blocks.HAY_BLOCK, y % 2 == 0 ? p.R : p.F));
        }
        p.set(0, 8, 0, p.log(Blocks.HAY_BLOCK, Direction.UP));
        p.door(ModContent.WAX_DOOR.get());
        for (int x = -3; x <= 3; x++) p.set(x, 0, 1, Math.abs(x) == 3 ? b(Blocks.HONEYCOMB_BLOCK) : p.stair(Blocks.OAK_STAIRS, p.B, true));
        // Other hives, full; and more honey than anybody could want.
        for (int x : new int[]{-2, 2}) {
            p.set(x, 0, -2, b(Blocks.STRIPPED_OAK_WOOD));
            p.set(x, 1, -2, Blocks.BEE_NEST.defaultBlockState().setValue(net.minecraft.world.level.block.BeehiveBlock.FACING, p.F).setValue(net.minecraft.world.level.block.BeehiveBlock.HONEY_LEVEL, 5));
            p.set(x, 3, -1, hung());
        }
        for (int x = -1; x <= 1; x++) p.set(x, 0, -3, b(Blocks.HONEY_BLOCK));
        p.set(0, 1, -3, b(Blocks.HONEY_BLOCK));
        p.set(0, 3, 2, hung());
    }

    /** The Lantern Pool: a railed jetty out over black water, and the little man at the end of it. The teeth in the water are the model's. */
    private static void pool(P p) {
        for (int x = -4; x <= 4; x++) for (int f = -4; f <= 5; f++) {
            p.set(x, -1, f, b(p.rng.nextInt(3) == 0 ? Blocks.MOSS_BLOCK : p.rng.nextInt(2) == 0 ? Blocks.MUD : Blocks.COBBLED_DEEPSLATE));
            p.set(x, -2, f, b(Blocks.BLACK_CONCRETE));
        }
        for (int x = -3; x <= 3; x++) for (int f = -2; f <= 4; f++) if (Math.abs(x) > 1 || f < 2) p.set(x, -1, f, b(Blocks.WATER));
        // Something for him to seem to stand on.
        p.set(0, -1, 0, Blocks.DARK_PRISMARINE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP).setValue(BlockStateProperties.WATERLOGGED, true));
        for (int x = -1; x <= 1; x++) for (int f = 2; f <= 5; f++) {
            p.set(x, -1, f, b(p.rng.nextInt(4) == 0 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.SPRUCE_PLANKS));
            if (x != 0 && f >= 3) p.set(x, 0, f, b(Blocks.SPRUCE_FENCE));
        }
        for (int x : new int[]{-1, 1}) p.set(x, 1, 3, b(Blocks.LANTERN));
        p.set(0, 0, -3, ModContent.POOL_JAWS.get().defaultBlockState().setValue(Bakehouse.FACING, p.F));
        for (int[] c : new int[][]{{-3, 3}, {3, 0}, {3, 4}, {-2, -2}}) p.set(c[0], 0, c[1], b(Blocks.LILY_PAD));
        for (int[] c : new int[][]{{-4, -4}, {-4, 2}, {4, -3}, {4, 1}, {2, -4}}) {
            p.set(c[0], -1, c[1], b(Blocks.MOSS_BLOCK));
            p.set(c[0], 0, c[1], b(p.rng.nextBoolean() ? Blocks.FERN : Blocks.MOSS_CARPET));
        }
        p.prop("abandoned_tools", -3, 0, 5, p.F);
    }

    /** The Lily Stall: a small glasshouse, its panes gone green, so full of lilies that there is hardly room for you. */
    private static void glasshouse(P p) {
        final int D = Bakehouse.DOOR_F, S = Bakehouse.STEP_F;
        BlockState iron = b(Blocks.WAXED_OXIDIZED_CUT_COPPER), foot = b(Blocks.MOSSY_STONE_BRICKS);
        Block[] glass = {Blocks.GLASS, Blocks.GLASS, Blocks.GREEN_STAINED_GLASS, Blocks.LIME_STAINED_GLASS};
        for (int x = -3; x <= 3; x++) for (int f = -3; f <= S; f++) {
            boolean wall = f <= D && (Math.abs(x) == 3 || f == -3 || f == D), corner = Math.abs(x) == 3 && (f == -3 || f == D || f == 0);
            p.set(x, -1, f, wall ? foot : b(x == 0 && f > 1 ? Blocks.MOSSY_COBBLESTONE : p.rng.nextInt(3) == 0 ? Blocks.ROOTED_DIRT : Blocks.MOSS_BLOCK));
            if (wall) for (int y = 0; y <= 4; y++) p.set(x, y, f, corner || y == 4 ? iron : y == 0 ? foot : b(glass[p.rng.nextInt(4)]));
        }
        for (int f = -3; f <= D; f++) {
            for (int x = -2; x <= 2; x++) p.set(x, 7 - Math.abs(x), f, x == 0 || f % 3 == 0 ? iron : b(glass[p.rng.nextInt(4)]));
            if (f == -3 || f == D) for (int x = -1; x <= 1; x++) for (int y = 5; y < 7 - Math.abs(x); y++) p.set(x, y, f, b(glass[p.rng.nextInt(4)]));
        }
        p.door(ModContent.GLASSHOUSE_DOOR.get());
        for (int x = -2; x <= 2; x++) p.set(x, 0, 1, Math.abs(x) == 2 ? b(Blocks.COMPOSTER) : p.stair(Blocks.MOSSY_COBBLESTONE_STAIRS, p.B, true));
        // Lilies, wherever there is ground.
        Block[] lily = {Blocks.LILY_OF_THE_VALLEY, Blocks.WHITE_TULIP, Blocks.LILY_OF_THE_VALLEY, Blocks.PINK_TULIP};
        for (int x = -2; x <= 2; x++) for (int f = -2; f <= 2; f++)
            if (f == -2 || Math.abs(x) == 2 && f != 1) p.set(x, 0, f, b(lily[p.rng.nextInt(4)]));
        for (int x : new int[]{-2, 2}) {
            p.set(x, 1, 1, b(Blocks.POTTED_WHITE_TULIP));
            p.set(x, 4, -1, b(Blocks.CHAIN));
            p.set(x, 3, -1, hung());
        }
        for (int y = 5; y <= 6; y++) p.set(0, y, 2, b(Blocks.CHAIN));
        p.set(0, 4, 2, hung());
        for (int x : new int[]{-3, 3}) p.set(x, 0, S, b(lily[p.rng.nextInt(4)]));
        p.set(-2, 0, S, b(Blocks.POTTED_LILY_OF_THE_VALLEY));
    }

    // ---- the Foundry's (0.184.0)

    private static BlockState facing(BlockState st, Direction d) {
        return st.setValue(Bakehouse.FACING, d);
    }

    /** A length of pipe. */
    private static BlockState pipe(Direction along) {
        return Blocks.LIGHTNING_ROD.defaultBlockState().setValue(BlockStateProperties.FACING, along);
    }

    private static void works(P p) {
        p.floor(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, Blocks.SMOOTH_BASALT);
    }

    /** The Slag Oven: an iron oven as big as a shed, with him in its mouth, and rails run out of it for the trucks of buns. */
    private static void slagOven(P p) {
        works(p);
        for (int x = -3; x <= 3; x++) for (int f = -3; f <= 1; f++) for (int y = 0; y <= 4; y++) {
            boolean shell = Math.abs(x) >= 2 || f == -3 || y >= 3;
            if (!shell || y == 4 && (Math.abs(x) == 3 || f == -3)) continue;
            boolean rim = f == 1 && Math.abs(x) <= 2 && (y == 3 || Math.abs(x) == 2);
            int r = p.rng.nextInt(12);
            p.set(x, y, f, b(rim ? Blocks.CHISELED_POLISHED_BLACKSTONE : y == 1 && r < 5 && (Math.abs(x) == 3) ? Blocks.MAGMA_BLOCK
                    : r == 0 ? Blocks.WAXED_WEATHERED_CUT_COPPER : r < 4 ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.DEEPSLATE_TILES));
        }
        // The fire at the back of it, and the chimney.
        for (int x = -1; x <= 1; x++) {
            p.set(x, -1, -1, b(Blocks.MAGMA_BLOCK));
            p.set(x, 0, -2, x == 0 ? b(Blocks.LAVA_CAULDRON) : Blocks.BLAST_FURNACE.defaultBlockState().setValue(AbstractFurnaceBlock.FACING, p.F).setValue(AbstractFurnaceBlock.LIT, true));
            p.set(x, 1, -2, b(x == 0 ? Blocks.AIR : Blocks.DEEPSLATE_TILE_WALL));
            p.set(x, 0, 1, b(Blocks.POLISHED_BLACKSTONE));
        }
        for (int y = 5; y <= 6; y++) p.set(0, y, -1, b(Blocks.DEEPSLATE_BRICKS));
        p.set(0, 7, -1, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, false));
        p.set(0, 0, 2, facing(ModContent.SLAG_DOOR.get().defaultBlockState(), p.F));
        // The sidings the trucks stand on, and slag.
        for (int x : new int[]{-2, 2}) for (int f = 2; f <= 4; f++)
            p.set(x, 0, f, Blocks.RAIL.defaultBlockState().setValue(BlockStateProperties.RAIL_SHAPE, p.F.getAxis() == Direction.Axis.Z
                    ? net.minecraft.world.level.block.state.properties.RailShape.NORTH_SOUTH : net.minecraft.world.level.block.state.properties.RailShape.EAST_WEST));
        p.prop("stokers_heap", 3, 0, 2, p.F);
        for (int x : new int[]{-3, 3}) p.set(x, 2, 2, Blocks.CHAIN.defaultBlockState());
        for (int x : new int[]{-3, 3}) p.set(x, 3, 2, p.log(Blocks.POLISHED_BASALT, p.F));
        for (int x : new int[]{-3, 3}) p.set(x, 1, 2, hung());
    }

    /** The Rust Garden: a formal garden, all of it scrap: pipes trained along the wall like fruit trees, cogs for flowers, beds of slag. */
    private static void rustGarden(P p) {
        p.floor(Blocks.GRAVEL, Blocks.TUFF, Blocks.GRAVEL);
        Block[] hedge = {Blocks.WAXED_WEATHERED_CUT_COPPER, Blocks.WAXED_EXPOSED_CUT_COPPER, Blocks.WAXED_OXIDIZED_CUT_COPPER};
        for (int x = -3; x <= 3; x++) for (int f = -3; f <= 3; f++) {
            if (Math.abs(x) == 2 && f <= 2 && f != -3) p.set(x, -1, f, b(p.rng.nextInt(5) == 0 ? Blocks.MAGMA_BLOCK : p.rng.nextBoolean() ? Blocks.BLACKSTONE : Blocks.SMOOTH_BASALT));
            if (Math.abs(x) == 3) p.set(x, 0, f, b(hedge[p.rng.nextInt(3)]));
            else if (f == 3 && Math.abs(x) == 2) for (int y = 0; y <= 1; y++) p.set(x, y, f, b(Blocks.IRON_BARS));
        }
        // The wall at the back, and what is trained along it.
        for (int x = -3; x <= 3; x++) for (int y = 0; y <= 3; y++) p.set(x, y, -3, b(y == 3 && Math.abs(x) % 2 == 1 ? Blocks.AIR : p.rng.nextInt(4) == 0 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICKS));
        for (int t : new int[]{-2, 2}) {
            for (int y = 0; y <= 3; y++) p.set(t, y, -2, pipe(Direction.UP));
            for (int y = 1; y <= 3; y += 2) {
                p.set(t + (t < 0 ? 1 : -1), y, -2, pipe(t < 0 ? p.R : p.L));
                p.set(t + (t < 0 ? -1 : 1), y, -2, pipe(t < 0 ? p.L : p.R));
            }
            p.set(t, 4, -2, b(Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB));
        }
        p.set(0, 0, 3, facing(ModContent.SCRAP_GATE.get().defaultBlockState(), p.F));
        for (int x : new int[]{-3, 3}) {
            p.set(x, 0, 3, b(Blocks.POLISHED_BLACKSTONE_BRICKS));
            p.set(x, 1, 3, b(Blocks.POLISHED_BLACKSTONE_BRICK_WALL));
            p.set(x, 2, 3, b(Blocks.LANTERN));
        }
        p.set(3, 0, 4, b(Blocks.CAULDRON));
    }

    /** The Mould Shop: a mould for a person, as tall as a house, standing open like a book, and her in front of the space in it. */
    private static void mouldShop(P p) {
        p.floor(Blocks.SMOOTH_BASALT, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.SOUL_SAND);
        for (int x = -1; x <= 1; x++) for (int f = -1; f <= 1; f++) p.set(x, -1, f, b(x == 0 && f == 0 ? Blocks.MAGMA_BLOCK : Blocks.POLISHED_BASALT));
        p.set(0, 0, -2, facing(ModContent.PERSON_MOULD.get().defaultBlockState(), p.F));
        // Nobody stands where the halves come round.
        for (int x : new int[]{-1, 1}) for (int f = -1; f <= 0; f++) for (int y = 0; y <= 2; y++) p.set(x, y, f, b(Blocks.BARRIER));
        for (int x = -1; x <= 1; x++) p.set(x, 0, 1, b(Blocks.POLISHED_BLACKSTONE_SLAB));
        for (int x : new int[]{-3, 3}) {
            p.set(x, 0, -1, b(Blocks.LAVA_CAULDRON));
            p.set(x, 0, 3, b(Blocks.POLISHED_BLACKSTONE_WALL));
            p.set(x, 1, 3, b(Blocks.LANTERN));
        }
        p.prop("mould_tray", 3, 0, 1, p.L);
        p.prop("spilled_crucible", 3, 0, 2, p.F);
        p.prop("mould_tray", -3, 0, 1, p.R);
    }

    /** The Rivet Stand: the inside of a great boiler lying on its side, one of its plates still to go on. */
    private static void boiler(P p) {
        works(p);
        final int D = Bakehouse.DOOR_F, S = Bakehouse.STEP_F;
        for (int f = -4; f <= D; f++) for (int x = -4; x <= 4; x++) for (int y = -1; y <= 6; y++) {
            double d = Math.hypot(x, y - 2.3);
            if (d >= 4.25) continue;
            boolean shell = d >= 3.3, head = f == -4 || f == D;
            if (!shell && !head) {
                if (y == -1) p.set(x, y, f, b(Blocks.POLISHED_DEEPSLATE));
                continue;
            }
            boolean band = shell && (head || f == 0);
            int r = p.rng.nextInt(12);
            p.set(x, y, f, b(band ? Blocks.POLISHED_DEEPSLATE : r == 0 && !head ? Blocks.WAXED_EXPOSED_CUT_COPPER : Blocks.IRON_BLOCK));
        }
        for (int x = -2; x <= 2; x++) for (int f = -3; f <= 3; f++) p.set(x, -1, f, b((x + f) % 2 == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_TILES));
        // The missing plate, up in its shoulder.
        for (int f = 1; f <= 2; f++) for (int x = 2; x <= 3; x++) for (int y = 4; y <= 6; y++) if (Math.hypot(x, y - 2.3) < 4.25) p.set(x, y, f, b(Blocks.AIR));
        p.door(ModContent.BOILER_HATCH.get());
        for (int x = -2; x <= 2; x++) p.set(x, 0, 1, Math.abs(x) == 2 ? b(Blocks.IRON_BLOCK) : b(Blocks.SMITHING_TABLE));
        for (int x : new int[]{-3, 3}) p.set(x, 1, 1, b(Blocks.IRON_BLOCK));
        for (int x : new int[]{-2, 2}) {
            p.set(x, 0, -2, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
            p.set(x, 5, -1, b(Blocks.AIR));
            p.set(x, 4, -1, hung());
            p.set(x, 5, -1, b(Blocks.POLISHED_DEEPSLATE));
        }
        p.set(0, 0, -3, Blocks.BLAST_FURNACE.defaultBlockState().setValue(AbstractFurnaceBlock.FACING, p.F).setValue(AbstractFurnaceBlock.LIT, true));
        for (int y = 1; y <= 5; y++) p.set(0, y, -3, pipe(Direction.UP));
        p.set(0, 5, 2, hung());
        // Its funnel, and the plate that ought to be on it.
        p.set(0, 7, -2, b(Blocks.POLISHED_DEEPSLATE));
        p.set(0, 8, -2, b(Blocks.POLISHED_DEEPSLATE_WALL));
        p.set(4, 0, S, b(Blocks.IRON_BLOCK));
        p.set(3, 0, S, b(Blocks.IRON_TRAPDOOR));
        p.set(-4, 0, S, b(Blocks.LANTERN));
    }

    /** The Scorched Wall: a bare yard, one white wall and one floodlight. What stands against the wall is only shadows, and so is he. */
    private static void scorchedWall(P p) {
        p.floor(Blocks.GRAVEL, Blocks.TUFF, Blocks.LIGHT_GRAY_CONCRETE_POWDER);
        int[] top = {3, 4, 5, 5, 5, 5, 4};
        for (int x = -3; x <= 3; x++) for (int y = 0; y <= top[x + 3]; y++) {
            boolean edge = y == top[x + 3] && Math.abs(x) > 1;
            p.set(x, y, -2, b(edge && p.rng.nextBoolean() ? Blocks.BRICKS : p.rng.nextInt(14) == 0 ? Blocks.CALCITE : Blocks.SMOOTH_QUARTZ));
        }
        p.set(0, 0, -1, facing(ModContent.WALL_SHADOWS.get().defaultBlockState(), p.F));
        // The floodlight's own light, on the wall and the ground before it.
        for (int[] c : new int[][]{{-2, 2, -1}, {2, 2, -1}, {0, 3, 1}, {2, 3, 1}}) p.set(c[0], c[1], c[2], b(Blocks.LIGHT));
        for (int x = -1; x <= 1; x++) p.set(x, 0, 1, b(x == 0 ? Blocks.SMOOTH_STONE_SLAB : Blocks.ANDESITE_SLAB));
    }

    /** The Headstrong Smithy: a steam hammer two storeys tall, and his head under it. */
    private static void steamHammer(P p) {
        works(p);
        for (int x = -1; x <= 1; x++) for (int f = -1; f <= 0; f++) p.set(x, -1, f, b(Blocks.IRON_BLOCK));
        p.set(0, 0, -2, facing(ModContent.STEAM_HAMMER.get().defaultBlockState(), p.F));
        for (int x = -1; x <= 1; x++) p.set(x, 0, 1, b(Blocks.POLISHED_BLACKSTONE_SLAB));
        // The boiler that drives it, the fire under that, and the last fellow's work.
        for (int x = 2; x <= 3; x++) p.set(x, 0, -3, Blocks.BLAST_FURNACE.defaultBlockState().setValue(AbstractFurnaceBlock.FACING, p.F).setValue(AbstractFurnaceBlock.LIT, true));
        for (int x = 2; x <= 3; x++) for (int y = 1; y <= 2; y++) p.set(x, y, -3, b(Blocks.WAXED_EXPOSED_CUT_COPPER));
        p.set(3, 3, -3, b(Blocks.POLISHED_BLACKSTONE_BRICK_WALL));
        p.set(-3, 0, -3, b(Blocks.LAVA_CAULDRON));
        p.prop("stokers_heap", 1, 0, -3, p.F);
        p.prop("struck_anvil", -3, 0, 1, p.R);
        p.set(3, 0, 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        for (int x : new int[]{-3, 3}) {
            p.set(x, 0, 3, b(Blocks.POLISHED_BLACKSTONE_WALL));
            p.set(x, 1, 3, b(Blocks.LANTERN));
        }
    }

    /** The Still: pipe wound round and round the glass she is in, all of it coming down to one bottle. The coils are the model's. */
    private static void still(P p) {
        p.floor(Blocks.WAXED_CUT_COPPER, Blocks.WAXED_EXPOSED_CUT_COPPER, Blocks.WAXED_WEATHERED_CUT_COPPER);
        p.set(0, 0, -2, facing(ModContent.STILL_COILS.get().defaultBlockState(), p.F));
        for (int x = -1; x <= 1; x++) p.set(x, 0, 1, b(Blocks.WAXED_CUT_COPPER_SLAB));
        // Two vats at the back, piped together over the top of her.
        for (int s : new int[]{-1, 1}) {
            for (int y = 0; y <= 2; y++) p.set(3 * s, y, -2, b(y == 1 ? Blocks.WAXED_OXIDIZED_COPPER : Blocks.WAXED_COPPER_BLOCK));
            for (int y = 3; y <= 4; y++) p.set(3 * s, y, -2, pipe(Direction.UP));
            for (int f = -3; f <= -1; f += 2) for (int y = 0; y <= 1; y++) p.set(3 * s, y, f, b(y == 0 ? Blocks.WAXED_WEATHERED_COPPER : Blocks.WAXED_WEATHERED_CUT_COPPER_SLAB));
            p.set(3 * s, 0, 1, Blocks.BREWING_STAND.defaultBlockState());
            p.set(2 * s, 0, -3, Blocks.BLAST_FURNACE.defaultBlockState().setValue(AbstractFurnaceBlock.FACING, p.F).setValue(AbstractFurnaceBlock.LIT, true));
            p.set(3 * s, 0, 2, b(Blocks.WAXED_EXPOSED_COPPER));
            p.set(3 * s, 1, 2, b(Blocks.LANTERN));
        }
        for (int x = -3; x <= 3; x++) p.set(x, 5, -2, Math.abs(x) == 3 ? b(Blocks.WAXED_COPPER_BLOCK) : pipe(p.R));
    }

    /** The Pay Office: rails to queue between, a bench, lockers, and one window at the end of it all. */
    private static void payOffice(P p) {
        final int D = Bakehouse.DOOR_F, S = Bakehouse.STEP_F;
        for (int x = -4; x <= 4; x++) for (int f = -3; f <= S; f++) {
            boolean wall = f <= D && (Math.abs(x) == 4 || f == -3 || f == D);
            p.set(x, -1, f, b(wall || f == S ? Blocks.POLISHED_BLACKSTONE_BRICKS : (x + f) % 2 == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.SMOOTH_STONE));
            if (wall) for (int y = 0; y <= 4; y++) p.set(x, y, f, b(y <= 1 ? Blocks.GREEN_TERRACOTTA : y == 4 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.BRICKS));
            if (f <= D) p.set(x, 5, f, b(wall ? Blocks.POLISHED_BLACKSTONE_BRICK_SLAB : Blocks.POLISHED_BLACKSTONE));
        }
        for (int x : new int[]{-3, -2, 2, 3}) p.set(x, 2, D, b(Blocks.IRON_BARS));
        for (int x : new int[]{-4, 4}) for (int f : new int[]{-1, 2, 3}) p.set(x, 2, f, b(Blocks.IRON_BARS));
        p.door(ModContent.OFFICE_DOOR.get());
        // The partition, and the one window in it.
        for (int x = -3; x <= 3; x++) for (int y = 0; y <= 4; y++) {
            boolean window = Math.abs(x) <= 1 && (y == 1 || y == 2);
            p.set(x, y, 1, b(window ? Blocks.AIR : y == 0 || y == 3 || Math.abs(x) == 2 ? Blocks.DARK_OAK_PLANKS : Blocks.GREEN_TERRACOTTA));
        }
        // The queue.
        for (int x : new int[]{-1, 1}) for (int f = 2; f <= 3; f++) p.set(x, 0, f, b(Blocks.IRON_BARS));
        p.prop("board_bench", -3, 0, 3, p.R);
        p.prop("shift_clock", -3, 1, 2, p.R);
        p.prop("empty_pegs", 3, 1, 3, p.L);
        for (int y = 0; y <= 1; y++) p.set(3, y, 2, b(y == 0 ? Blocks.IRON_BLOCK : Blocks.LIGHT_GRAY_CONCRETE));
        // Behind the window: the safe, and everybody's papers.
        p.set(-3, 0, -2, b(Blocks.IRON_BLOCK));
        p.set(-3, 1, -2, b(Blocks.IRON_BLOCK));
        for (int x = 1; x <= 3; x++) for (int y = 0; y <= 1; y++) p.set(x, y, -2, b((x + y) % 2 == 0 ? Blocks.BOOKSHELF : Blocks.CHISELED_BOOKSHELF));
        p.set(0, 4, 2, hung());
        for (int x : new int[]{-2, 2}) p.set(x, 4, -1, hung());
        // More queue, outside.
        for (int x : new int[]{-2, 4, -4}) p.set(x, 0, S, b(Blocks.POLISHED_BLACKSTONE_WALL));
        for (int x : new int[]{-3, 3}) p.set(x, 0, S, b(Blocks.IRON_BARS));
        p.set(-4, 1, S, b(Blocks.LANTERN));
    }

    /** The Tinker's Stall: a toy box as big as a shed with its lid up, and him on his spring in the middle of it. */
    private static void toyBox(P p) {
        works(p);
        Block[] paint = {Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.YELLOW_CONCRETE};
        for (int x = -2; x <= 2; x++) for (int f = -2; f <= 1; f++) {
            boolean wall = Math.abs(x) == 2 || f == -2 || f == 1;
            p.set(x, -1, f, b(wall ? Blocks.OAK_PLANKS : Blocks.BLUE_WOOL));
            if (wall) p.set(x, 0, f, b(Math.abs(x) == 2 && (f == -2 || f == 1) ? Blocks.BLUE_CONCRETE : paint[Math.floorMod(x + f, 4)]));
        }
        p.set(0, 0, -3, facing(ModContent.TOYBOX_LID.get().defaultBlockState(), p.F));
        for (int x : new int[]{-3, 3}) p.set(x, 0, 2, b(Blocks.POLISHED_BLACKSTONE_WALL));
        for (int x : new int[]{-3, 3}) p.set(x, 1, 2, b(Blocks.LANTERN));
        p.set(3, 0, -3, b(Blocks.RED_GLAZED_TERRACOTTA));
        p.set(-3, 0, -3, b(Blocks.TARGET));
    }

    // ---- the Cemetery's (0.184.0): all of them out in the open, since the dead keep shop at night and the monsters are about then

    private static void soul(P p, int x, int y, int f) {
        p.set(x, y, f, b(Blocks.SOUL_LANTERN));
    }

    private static BlockState candles(int n) {
        return Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, n).setValue(CandleBlock.LIT, true);
    }

    /** The Wake Table: a long table laid out of doors for a funeral tea, the guest of honour behind him, and one chair pulled out. */
    private static void wake(P p) {
        p.floor(Blocks.PODZOL, Blocks.COARSE_DIRT, Blocks.MOSS_BLOCK);
        for (int x = -3; x <= 3; x++) for (int f = 0; f <= 2; f++) p.set(x, -1, f, b(p.rng.nextInt(4) == 0 ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.DEEPSLATE_TILES));
        p.set(0, 0, -2, facing(ModContent.WAKE_TABLE.get().defaultBlockState(), p.F));
        // The table is a table: nobody walks through it.
        for (int x = -3; x <= 3; x++) if (Math.abs(x) > 1) p.set(x, 0, 1, b(Blocks.BARRIER));
        for (int x : new int[]{-3, -2, 2, 3}) p.prop("dark_oak_chair", x, 0, 0, p.F);
        for (int x : new int[]{-3, -2, 3}) p.prop("dark_oak_chair", x, 0, 2, p.B);
        p.prop("dark_oak_chair", 1, 0, 3, p.L);
        Props.placeBig(p.level, p.at(-1, 0, -3), "coffin", p.F);
        for (int s : new int[]{-1, 1}) {
            for (int y = 0; y <= 2; y++) p.set(4 * s, y, -3, b(Blocks.DARK_OAK_FENCE));
            soul(p, 4 * s, 3, -3);
            p.prop("urn", 3 * s, 0, -3, p.F);
            p.set(4 * s, 0, 2, b(Blocks.COBBLED_DEEPSLATE_WALL));
            soul(p, 4 * s, 1, 2);
        }
    }

    /** The Weeping Plot: one railed bed, as long as a person, and her in it among the lilies. A path goes all the way round. */
    private static void plot(P p) {
        p.floor(Blocks.GRAVEL, Blocks.GRAVEL, Blocks.COARSE_DIRT);
        for (int x = -1; x <= 1; x++) for (int f = -2; f <= 1; f++) p.set(x, -1, f, b(p.rng.nextInt(4) == 0 ? Blocks.ROOTED_DIRT : Blocks.PODZOL));
        p.set(0, 0, -2, facing(ModContent.PLOT_LILIES.get().defaultBlockState(), p.F));
        for (int s : new int[]{-1, 1}) {
            Direction out = s > 0 ? p.R : p.L;
            for (int f = -1; f <= 0; f++) p.prop("iron_railing", 2 * s, 0, f, out);
            for (int f : new int[]{-2, 1}) p.set(2 * s, 0, f, b(Blocks.POLISHED_DEEPSLATE_WALL));
            soul(p, 2 * s, 1, 1);
            p.set(2 * s, 1, -2, candles(3));
            p.prop("iron_railing", s, 0, -2, p.B);
        }
        p.prop("wilted_pot", 3, 0, 2, p.F);
        p.prop("abandoned_tools", 3, 0, -3, p.L);
    }

    /** The Tombcutter's: a stone yard, rows of blank headstones waiting, and a finished one on a rail beside his bench. */
    private static void tombcutter(P p) {
        p.floor(Blocks.COBBLED_DEEPSLATE, Blocks.TUFF, Blocks.GRAVEL);
        for (int x = -1; x <= 1; x++) p.set(x, 0, 1, b(Blocks.POLISHED_DEEPSLATE_SLAB));
        p.set(0, 0, -2, facing(ModContent.TOMB_SLAB.get().defaultBlockState(), p.F));
        for (int x = 2; x <= 3; x++) for (int y = 0; y <= 1; y++) p.set(x, y, 2, b(Blocks.BARRIER));
        for (int x : new int[]{-3, -2, 2, 3}) p.prop("headstone_round", x, 0, -1, p.F);
        for (int x : new int[]{-3, -1, 1, 3}) p.prop("headstone_round", x, 0, -3, p.F);
        p.prop("headstone_cross", -2, 0, -3, p.F);
        p.prop("headstone_cross", 2, 0, -3, p.F);
        p.prop("headstone_broken", -3, 0, 1, p.R);
        p.set(-2, 0, 1, Blocks.STONECUTTER.defaultBlockState().setValue(net.minecraft.world.level.block.StonecutterBlock.FACING, p.F));
        p.set(3, 0, 1, b(Blocks.DEEPSLATE));
        p.set(3, 1, 1, b(Blocks.DEEPSLATE_TILE_SLAB));
        p.set(2, 0, 1, b(Blocks.POLISHED_DEEPSLATE_WALL));
        soul(p, 2, 1, 1);
        p.set(-3, 0, 0, b(Blocks.POLISHED_DEEPSLATE_WALL));
        soul(p, -3, 1, 0);
    }

    /** The Gibbet Stand: a crossroads, a signpost, and him hung over the middle of it with his wares in little cages round him. */
    private static void gibbet(P p) {
        p.floor(Blocks.PODZOL, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT);
        for (int x = -3; x <= 3; x++) for (int f = -3; f <= 3; f++) if (Math.abs(x) <= 0 || f >= 1 && f <= 2) p.set(x, -1, f, b(p.rng.nextInt(3) == 0 ? Blocks.PACKED_MUD : Blocks.GRAVEL));
        p.set(0, 0, -2, facing(ModContent.GIBBET_ARM.get().defaultBlockState(), p.F));
        Props.placeBig(p.level, p.at(2, 0, 3), "signpost", p.F);
        p.prop("skull_pile", -2, 0, -1, p.F);
        p.prop("ribcage", 2, 0, -2, p.L);
        for (int s : new int[]{-1, 1}) {
            p.set(3 * s, 0, 0, b(Blocks.COBBLED_DEEPSLATE_WALL));
            soul(p, 3 * s, 1, 0);
        }
        p.prop("raven_post", -3, 0, -3, p.F);
        p.prop("briar", 3, 0, -3, p.F);
    }

    /** The Last Likeness: a gallery with no roof, open at both ends. The masks down both sides all look at the middle. */
    private static void gallery(P p) {
        p.floor(Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES, Blocks.POLISHED_DEEPSLATE);
        for (int f = -4; f <= 4; f++) for (int s : new int[]{-1, 1}) {
            boolean post = f % 4 == 0;
            for (int y = 0; y <= 3; y++) p.set(3 * s, y, f, b(post ? Blocks.POLISHED_DEEPSLATE : y == 0 ? Blocks.DEEPSLATE_BRICKS : y == 3 ? Blocks.CHISELED_DEEPSLATE : Blocks.BLACK_TERRACOTTA));
            p.set(3 * s, 4, f, post ? b(Blocks.POLISHED_DEEPSLATE_SLAB) : b(Blocks.AIR));
            if (post) soul(p, 3 * s, f == 0 ? 5 : 4, f);
            if (f == 0) p.set(3 * s, 4, f, b(Blocks.POLISHED_DEEPSLATE));
            if (!post) for (int y = 1; y <= 2; y++) if (y == 2 || Math.abs(f) == 2) p.set(2 * s, y, f, facing(ModContent.DEATH_MASKS.get().defaultBlockState(), s > 0 ? p.L : p.R));
        }
        for (int f = -4; f <= 4; f++) if (f < 0 || f > 1) p.set(0, -1, f, b(Blocks.BLACK_WOOL));
        // The far end looks out over the island's edge: a railing, so that nobody walks on out of it.
        for (int x = -2; x <= 2; x++) p.prop("iron_railing", x, 0, -4, p.B);
        p.set(0, 4, 4, facing(ModContent.GALLERY_CURTAIN.get().defaultBlockState(), p.F));
        p.set(0, 4, -4, facing(ModContent.GALLERY_CURTAIN.get().defaultBlockState(), p.B));
        for (int f : new int[]{-1, 2}) for (int s : new int[]{-1, 1}) if (f < 0) p.set(s, 0, f, candles(3));
    }

    /** The Coffin Forge: a half ring of coffins stood on end, him in the middle one. One of the others is empty, and it is your size. */
    private static void coffins(P p) {
        p.floor(Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS, Blocks.COBBLED_DEEPSLATE);
        p.set(0, 0, -2, facing(ModContent.COFFIN_RING.get().defaultBlockState(), p.F));
        // The coffins are solid.
        for (int s : new int[]{-1, 1}) for (int y = 0; y <= 1; y++) {
            p.set(2 * s, y, 0, b(Blocks.BARRIER));
            p.set(3 * s, y, 1, b(Blocks.BARRIER));
        }
        // The forge behind them, burning blue.
        for (int x = -1; x <= 1; x++) p.set(x, 0, -3, b(Blocks.POLISHED_BLACKSTONE_BRICKS));
        p.set(0, 1, -3, Blocks.SOUL_CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, false));
        for (int x : new int[]{-1, 1}) p.set(x, 1, -3, b(Blocks.POLISHED_BLACKSTONE_BRICK_WALL));
        for (int s : new int[]{-1, 1}) {
            p.set(3 * s, 0, 2, b(Blocks.POLISHED_BLACKSTONE_WALL));
            soul(p, 3 * s, 1, 2);
        }
        for (int y = 0; y <= 1; y++) p.set(3, y, -2, p.log(Blocks.STRIPPED_DARK_OAK_LOG, p.R));
        p.set(2, 0, -2, p.log(Blocks.STRIPPED_DARK_OAK_LOG, p.R));
        p.set(-2, 0, -2, Blocks.SMITHING_TABLE.defaultBlockState());
        p.prop("coffin_board", -3, 0, -2, p.F);
    }

    /** The Embalmer's: a pale pavilion on columns, open all round, with somebody under a sheet and things in jars. */
    private static void pavilion(P p) {
        p.floor(Blocks.CALCITE, Blocks.POLISHED_DIORITE, Blocks.CALCITE);
        for (int x = -3; x <= 3; x++) for (int f = -3; f <= 2; f++) {
            boolean corner = Math.abs(x) == 3 && (f == -3 || f == 2), edge = Math.abs(x) == 3 || f == -3 || f == 2;
            if (corner) for (int y = 0; y <= 3; y++) p.set(x, y, f, b(y == 0 || y == 3 ? Blocks.CHISELED_QUARTZ_BLOCK : Blocks.QUARTZ_PILLAR));
            p.set(x, 4, f, b(edge ? Blocks.SMOOTH_QUARTZ : Blocks.CALCITE));
            if (!edge) p.set(x, 5, f, b(Blocks.SMOOTH_QUARTZ_SLAB));
        }
        p.set(0, 0, -3, facing(ModContent.EMBALM_SHEETS.get().defaultBlockState(), p.F));
        Props.placeBig(p.level, p.at(-1, 0, -2), "shrouded_dead", p.F);
        for (int s : new int[]{-1, 1}) {
            p.set(2 * s, 3, -2, hangingSoul());
            p.set(2 * s, 0, 0, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, s > 0 ? 3 : 1));
            p.set(2 * s, 0, 3, b(Blocks.DIORITE_WALL));
            soul(p, 2 * s, 1, 3);
        }
    }

    private static BlockState hangingSoul() {
        return Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    /** The Grave Robber's: an open dig, railed at each end, and what he has found so far laid out along its edge. */
    private static void dig(P p) {
        p.floor(Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT, Blocks.SOUL_SOIL);
        Block[] earth = {Blocks.PODZOL, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT, Blocks.PODZOL};
        for (int x = -4; x <= 4; x++) for (int f = -3; f <= 3; f++) {
            boolean rim = (f <= -2 || f >= 1) && Math.abs(x) <= 3;
            if (rim) p.set(x, 0, f, b(earth[p.rng.nextInt(4)]));
        }
        // Its two ends, and the steps up to it.
        for (int s : new int[]{-1, 1}) for (int f = -1; f <= 0; f++) {
            p.set(4 * s, -1, f, b(Blocks.PACKED_MUD));
            p.prop("iron_railing", 4 * s, 0, f, s > 0 ? p.R : p.L);         // the island's edge is just past them
        }
        for (int x = -1; x <= 1; x++) {
            p.set(x, 0, 4, p.stair(Blocks.COBBLED_DEEPSLATE_STAIRS, p.B, false));
            p.set(x, 0, 1, b(Blocks.PACKED_MUD));
            p.set(x, 2, 1, b(Blocks.BARRIER));                          // whoever comes stands a block above him, and looks at him over the usual counter
        }
        for (int f = -1; f <= 0; f++) p.set(0, -1, f, b(Blocks.SOUL_SOIL));
        // The finds.
        p.prop("skull_pile", -2, 1, 1, p.F);
        p.prop("urn", 2, 1, 1, p.F);
        p.set(3, 1, 1, b(Blocks.GOLD_BLOCK));
        p.set(-3, 1, 1, b(Blocks.LANTERN));
        p.set(3, 1, 3, b(Blocks.LANTERN));
        p.set(-3, 1, -2, b(Blocks.LANTERN));
        p.prop("ribcage", -2, 1, 2, p.R);
        p.prop("headstone_leaning", -1, 1, -3, p.F);
        p.prop("headstone_broken", 2, 1, -3, p.F);
        p.set(0, 1, -2, facing(ModContent.DIG_BOARDS.get().defaultBlockState(), p.F));
        // The heap that came out of it.
        for (int[] c : new int[][]{{3, 1, -3}, {3, 1, -2}, {3, 2, -3}, {-3, 1, -3}}) p.set(c[0], c[1], c[2], b(earth[p.rng.nextInt(4)]));
        p.prop("abandoned_tools", 3, 1, 2, p.L);
    }

    /** Mourner's Rest: an old lychgate with benches in it, a bank of candles, and her veil hung across the back. */
    private static void lychgate(P p) {
        p.floor(Blocks.COBBLED_DEEPSLATE, Blocks.MOSS_BLOCK, Blocks.COBBLED_DEEPSLATE);
        for (int s : new int[]{-1, 1}) {
            for (int f : new int[]{-2, 1}) {
                p.set(2 * s, 0, f, b(Blocks.DEEPSLATE_BRICKS));
                for (int y = 1; y <= 3; y++) p.set(2 * s, y, f, b(Blocks.STRIPPED_DARK_OAK_LOG));
            }
            for (int f = -1; f <= 0; f++) p.prop("dark_oak_bench", 2 * s, 0, f, s > 0 ? p.L : p.R);
            for (int f = -1; f <= 0; f++) p.set(2 * s, 3, f, p.log(Blocks.STRIPPED_DARK_OAK_LOG, p.F));
            // The roof, steep and mossy.
            for (int f = -3; f <= 2; f++) {
                Direction in = s > 0 ? p.L : p.R;
                p.set(3 * s, 3, f, p.stair(p.rng.nextInt(4) == 0 ? Blocks.MOSSY_COBBLESTONE_STAIRS : Blocks.DEEPSLATE_TILE_STAIRS, in, false));
                p.set(2 * s, 4, f, p.stair(p.rng.nextInt(5) == 0 ? Blocks.MOSSY_COBBLESTONE_STAIRS : Blocks.DEEPSLATE_TILE_STAIRS, in, false));
                p.set(s, 5, f, p.stair(Blocks.DEEPSLATE_TILE_STAIRS, in, false));
                p.set(0, 6, f, b(Blocks.DEEPSLATE_TILE_SLAB));
                if (f == 1 || f == -2) for (int x = 0; x <= 1; x++) for (int y = 4; y <= 5; y++) if (y == 4 || x == 0) p.set(x * s, y, f, b(Blocks.DARK_OAK_PLANKS));
            }
            p.set(s, 3, 1, p.stair(Blocks.DARK_OAK_STAIRS, s > 0 ? p.R : p.L, true));
        }
        p.set(0, 0, -3, facing(ModContent.MOURNING_VEIL.get().defaultBlockState(), p.F));
        for (int x = -1; x <= 1; x++) {
            p.set(x, 0, -2, b(Blocks.POLISHED_BLACKSTONE_SLAB));
            p.set(x, 0, -1, candles(x == 0 ? 2 : 4));
        }
        p.set(0, 3, 0, hangingSoul());
        p.set(0, 4, 0, b(Blocks.CHAIN));
        for (int s : new int[]{-1, 1}) {
            p.set(3 * s, 0, 1, b(Blocks.COBBLED_DEEPSLATE_WALL));
            p.set(3 * s, 1, 1, candles(3));
        }
        p.prop("wilted_pot", 3, 0, 2, p.F);
    }

    // ------------------------------------------------------------------ the Crypt's own shops (0.184.0)
    // Down in a chamber (Dungeon.room): the wall is at f -3, the roof at y 6, the pillars stand at x -5 and 5, f 1.

    private static BlockState light(int n) {
        return Blocks.LIGHT.defaultBlockState().setValue(BlockStateProperties.LEVEL, n);
    }

    private static BlockState barrier() {
        return b(Blocks.BARRIER);
    }

    /** The Funeral Oven: the burial niches across the end of the chamber, a loaf baking in each, and the tomb it kneads on. */
    private static void niches(P p) {
        p.floor(Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES, Blocks.POLISHED_DEEPSLATE);
        for (int x = -4; x <= 4; x++) for (int y = 0; y <= 4; y++) if (x != 0 || y != 0) p.set(x, y, -2, barrier());
        p.set(0, 0, -2, facing(ModContent.BURIAL_OVENS.get().defaultBlockState(), p.F));
        for (int s : new int[]{-1, 1}) {
            p.set(2 * s, 2, -1, light(12));
            p.set(2 * s, 0, 1, barrier());
            p.prop("grain_sacks", 4 * s, 0, -1, p.F);
            p.set(3 * s, 0, -1, b(Blocks.POLISHED_DEEPSLATE_SLAB));
            p.set(4 * s, 0, 1, b(Blocks.POLISHED_DEEPSLATE_WALL));
            p.set(4 * s, 1, 1, candles(4));
        }
        p.prop("bone_urn", 4, 0, 0, p.L);
        p.prop("bone_urn", -4, 0, 0, p.R);
        p.prop("tomb_plaque", 3, 0, 3, p.F);
    }

    /** The Root Cellar: the roots that came down through the roof, grown into an arch, and mushrooms on every shelf. */
    private static void rootCellar(P p) {
        p.floor(Blocks.ROOTED_DIRT, Blocks.MOSS_BLOCK, Blocks.PODZOL);
        p.set(0, 0, -2, facing(ModContent.ROOT_ARCH.get().defaultBlockState(), p.F));
        p.set(0, 1, -2, light(15));                                             // the arch is lit by what is beside its block
        for (int x = -1; x <= 1; x++) p.set(x, 0, 1, p.log(Blocks.STRIPPED_MANGROVE_LOG, p.R));
        for (int s : new int[]{-1, 1}) {
            for (int f = -2; f <= 0; f++) for (int y = 0; y <= 3; y++) p.set(4 * s, y, f, barrier());
            for (int y = 0; y <= 4; y++) p.set(3 * s, y, 2, barrier());                 // what the arch grows out of
            p.set(2 * s, 0, 1, b(Blocks.MUDDY_MANGROVE_ROOTS));
            p.set(2 * s, 0, -2, b(Blocks.MUDDY_MANGROVE_ROOTS));
            p.set(2 * s, 1, -2, b(s > 0 ? Blocks.POTTED_BROWN_MUSHROOM : Blocks.POTTED_FERN));
            p.set(3 * s, 0, -1, b(Blocks.MOSS_CARPET));
            p.set(3 * s, 2, -1, light(14));
            p.set(2 * s, 4, 1, light(13));
            // Grown as far as it will grow, so that it stays as it is.
            p.set(s, 5, 0, Blocks.CAVE_VINES.defaultBlockState().setValue(BlockStateProperties.AGE_25, 25).setValue(BlockStateProperties.BERRIES, true));
        }
        p.set(4, 0, 3, b(Blocks.MOSS_CARPET));
        p.prop("ribcage", 1, 0, -2, p.F);
        p.prop("skull_pile", -1, 0, -2, p.F);
    }

    /** The Unfinished Wall: a wall from side to side of the chamber, one gap in it, and him built into the gap to the chin. */
    private static void unfinished(P p) {
        Block[] made = {Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.BRICKS, Blocks.POLISHED_ANDESITE};
        for (int x = -4; x <= 4; x++) for (int f = 1; f <= 3; f++) p.set(x, -1, f, b(p.rng.nextInt(3) == 0 ? Blocks.GRAVEL : p.rng.nextInt(3) == 0 ? Blocks.COBBLESTONE : Blocks.STONE_BRICKS));
        for (int x = -8; x <= 8; x++) for (int y = 0; y <= 5; y++) if (Math.abs(x) > 1 || y > 2) p.set(x, y, 0, b(made[p.rng.nextInt(made.length)]));
        for (int x = -1; x <= 1; x++) p.set(x, 0, 1, b(x == 0 ? Blocks.STONE_BRICKS : Blocks.CHISELED_STONE_BRICKS));
        p.set(0, 2, 1, facing(ModContent.LAST_BRICKS.get().defaultBlockState(), p.F));
        // What he was working from: a scaffold on one side, bricks and mortar on the other.
        for (int y = 0; y <= 2; y++) p.set(-3, y, 1, Blocks.SCAFFOLDING.defaultBlockState().setValue(ScaffoldingBlock.DISTANCE, 0));
        for (int y = 0; y <= 2; y++) p.set(-4, y, 1, Blocks.SCAFFOLDING.defaultBlockState().setValue(ScaffoldingBlock.DISTANCE, 0));
        p.set(-4, 3, 1, b(Blocks.BRICK_SLAB));
        p.set(-3, 3, 1, b(Blocks.LANTERN));
        p.set(3, 0, 1, b(Blocks.BRICKS));
        p.set(4, 0, 1, b(Blocks.BRICKS));
        p.set(4, 1, 1, b(Blocks.BRICK_SLAB));
        p.set(3, 1, 1, b(Blocks.LANTERN));
        p.set(4, 0, 2, b(Blocks.STONE_BRICK_SLAB));
        p.set(3, 0, 2, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 2));
        p.prop("abandoned_tools", 4, 0, 3, p.L);
        p.set(-2, 0, 1, b(Blocks.STONE_BRICK_WALL));
        p.set(2, 0, 1, b(Blocks.STONE_BRICK_WALL));
        for (int x : new int[]{-2, 2}) p.set(x, 1, 1, candles(3));
    }

    /** The Bone Bow: a ribcage as big as a room, its backbone the bow, strung from end to end, and a candle on every rib. */
    private static void ribs(P p) {
        p.floor(Blocks.TUFF, Blocks.GRAVEL, Blocks.BONE_BLOCK);
        p.set(0, 0, -2, facing(ModContent.RIB_ROOM.get().defaultBlockState(), p.F));
        for (int x = -1; x <= 1; x++) p.set(x, 0, 1, p.log(Blocks.BONE_BLOCK, p.R));
        for (int s : new int[]{-1, 1}) {
            for (int f = -2; f <= 3; f++) for (int y = 0; y <= 4; y++) p.set(4 * s, y, f, barrier());
            for (int f : new int[]{-1, 2}) p.set(3 * s, 3, f, light(14));
        }
        p.prop("skull_pile", -3, 0, -1, p.R);
        p.set(3, 0, -1, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        p.set(3, 0, -2, b(Blocks.FLETCHING_TABLE));
        p.prop("ribcage", -2, 0, -2, p.F);
        p.prop("bone_urn", 3, 0, 1, p.L);
        p.prop("skull_baluster", -3, 0, 1, p.F);
    }

    /** The Gilded Saint: a side chapel, all gold leaf and candles, kneelers before her, and her shrine with its two doors. */
    private static void shrine(P p) {
        p.floor(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.GILDED_BLACKSTONE, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS);
        p.set(0, 0, -2, facing(ModContent.SAINT_SHRINE.get().defaultBlockState(), p.F));
        for (int f = 2; f <= 3; f++) p.set(0, 0, f, b(Blocks.RED_CARPET));
        for (int s : new int[]{-1, 1}) {
            // Her shrine's sides.
            for (int f = -1; f <= 1; f++) for (int y = 0; y <= 4; y++) p.set(2 * s, y, f, barrier());
            // Candles in banks, up to the wall.
            for (int f = -2; f <= 0; f++) {
                p.set(3 * s, 0, f, b(f == -2 ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_SLAB));
                p.set(4 * s, 0, f, b(Blocks.CHISELED_POLISHED_BLACKSTONE));
                p.set(4 * s, 1, f, candle(f == -1 ? Blocks.YELLOW_CANDLE : Blocks.CANDLE, 4));
            }
            p.set(3 * s, 1, -2, candle(Blocks.YELLOW_CANDLE, 3));
            p.set(4 * s, 0, 1, b(Blocks.GOLD_BLOCK));
            p.set(4 * s, 1, 1, candle(Blocks.CANDLE, 3));
        }
        p.prop("dark_oak_bench", 2, 0, 3, p.B);
        p.prop("dark_oak_bench", 3, 0, 3, p.B);
        p.prop("dark_oak_bench", -2, 0, 3, p.B);
        p.set(0, 3, 1, light(10));
    }

    private static BlockState candle(Block b, int n) {
        return b.defaultBlockState().setValue(CandleBlock.CANDLES, n).setValue(CandleBlock.LIT, true);
    }

    /** The Five Jars: five plinths in a half ring round her, the jar on each of them lit its own colour. */
    private static void jars(P p) {
        p.floor(Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.SMOOTH_SANDSTONE);
        p.set(0, 0, -2, facing(ModContent.FIVE_JARS.get().defaultBlockState(), p.F));
        for (int x = -1; x <= 1; x++) p.set(x, 0, 1, b(x == 0 ? Blocks.CHISELED_SANDSTONE : Blocks.CUT_SANDSTONE));
        for (int y = 1; y <= 3; y++) p.set(0, y, -2, barrier());
        for (int s : new int[]{-1, 1}) {
            for (int y = 0; y <= 2; y++) p.set(2 * s, y, -2, barrier());
            for (int y = 0; y <= 1; y++) p.set(3 * s, y, 0, barrier());
            p.set(3 * s, 3, 0, light(12));
            p.set(2 * s, 4, -1, light(13));
            p.prop("bone_urn", 3 * s, 0, -1, s > 0 ? p.L : p.R);
            p.set(4 * s, 0, 2, b(Blocks.SANDSTONE_WALL));
            p.set(4 * s, 1, 2, candles(3));
        }
        for (int f = 2; f <= 3; f++) for (int x = -1; x <= 1; x++) p.set(x, 0, f, b(x == 0 ? Blocks.CYAN_CARPET : Blocks.ORANGE_CARPET));
    }

    /** The Chattering Wall: the end of the chamber is skulls from floor to roof, and the shopkeeper is twelve of them. */
    private static void skulls(P p) {
        for (int x = -4; x <= 4; x++) for (int f = -1; f <= 3; f++) p.set(x, -1, f, b(p.rng.nextInt(4) == 0 ? Blocks.BONE_BLOCK : p.rng.nextInt(3) == 0 ? Blocks.GRAVEL : Blocks.POLISHED_DEEPSLATE));
        for (int x = -8; x <= 8; x++) for (int y = 0; y <= 5; y++) {
            if (Math.abs(x) > 4) p.set(x, y, 0, Math.abs(x) == 5 || y == 0 || y == 5 ? p.log(Blocks.BONE_BLOCK, Math.abs(x) == 5 ? Direction.UP : p.R) : b(CryptBlocks.WALL.get()));
            else if (Math.abs(x) > 1 || y > 2) p.set(x, y, 0, barrier());
        }
        p.set(0, 0, -2, facing(ModContent.SKULL_WALL.get().defaultBlockState(), p.F));
        for (int x = -1; x <= 1; x++) p.set(x, 0, 1, p.log(Blocks.BONE_BLOCK, p.R));
        for (int s : new int[]{-1, 1}) {
            p.set(2 * s, 2, -1, light(11));
            p.set(3 * s, 0, 1, b(Blocks.POLISHED_DEEPSLATE_WALL));
            p.set(3 * s, 1, 1, candles(4));
            p.set(2 * s, 0, 2, candles(2));
        }
        p.prop("skull_pile", 4, 0, 2, p.L);
        p.prop("skull_pile", -4, 0, 1, p.R);
        p.prop("bone_urn", 4, 0, 3, p.F);
    }

    // ------------------------------------------------------------------ the destinations' (0.185.0): each fits the spot its map gives it

    /**
     * The Livery, in the Waystation's broken hall: a row of stable boxes. The horse is loose in the middle one, wearing its
     * driver, and it is the passengers who are stabled. One box is swept and empty. The doors and all that is behind them
     * are the model's; the roof, the hay and the lanterns are blocks.
     */
    private static void livery(P p) {
        for (int x = -5; x <= 5; x++) for (int f = -1; f <= 1; f++) {
            boolean clean = x <= -2 && x >= -3;
            p.set(x, -1, f, b(clean ? Blocks.SPRUCE_PLANKS : f == 1 || p.rng.nextInt(3) > 0 ? Blocks.COBBLESTONE : Blocks.COARSE_DIRT));
            p.set(x, 3, f, f == 1 ? p.stair(Blocks.SPRUCE_STAIRS, p.B, false) : b(Blocks.SPRUCE_PLANKS));
            // Nothing gets in behind the doors: not from in front, not round the ends.
            if (Math.abs(x) >= 2 && (f == 1 || Math.abs(x) == 5)) for (int y = 0; y <= 2; y++) p.set(x, y, f, b(Blocks.BARRIER));
        }
        // The loft.
        for (int x = -5; x <= 5; x++) for (int f = -1; f <= 0; f++) {
            int r = p.rng.nextInt(10);
            if (Math.abs(x) <= 1 && f == 0) continue;
            if (r < 6) p.set(x, 4, f, p.log(Blocks.HAY_BLOCK, r % 2 == 0 ? p.R : p.F));
            if (r < 2 && f == -1) p.set(x, 5, f, p.log(Blocks.HAY_BLOCK, p.R));
        }
        p.set(0, 0, -1, facing(ModContent.LIVERY_DOORS.get().defaultBlockState(), p.F));
        p.set(0, 2, -1, Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 11));
        for (int x : new int[]{-1, 1}) p.set(x, 2, 1, hung());
        p.set(0, 2, 1, b(Blocks.BARRIER));
    }

    /** The Last of the Herd, at the Drovers' Camp: the stall is inside an ox that is still standing. The whole of it is the model. */
    private static void lastOx(P p) {
        for (int x = -2; x <= 2; x++) for (int f = -2; f <= 1; f++) {
            p.set(x, -1, f, b(p.rng.nextInt(3) > 0 ? Blocks.COARSE_DIRT : Blocks.ROOTED_DIRT));
            if (f == 1) for (int y = 0; y <= 2; y++) p.set(x, y, f, b(Blocks.BARRIER));
            else for (int y = 0; y <= 5; y++) if (y >= 3 || Math.abs(x) == 2 || f == -2) p.set(x, y, f, b(Blocks.BARRIER));
        }
        p.set(0, 0, -1, facing(ModContent.LAST_OX.get().defaultBlockState(), p.F));
        p.set(0, 2, -1, Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 12));
    }

    /** The Cask, at the Crooked Lantern: the bar is a great cask sunk in the floor, and the regulars are its taps. */
    private static void greatCask(P p) {
        for (int x = -2; x <= 2; x++) for (int f = -1; f <= 1; f++) {
            p.set(x, -1, f, b(Blocks.SPRUCE_PLANKS));
            for (int y = 0; y <= 3; y++) if (y == 3 || f == 1 || Math.abs(x) == 2) p.set(x, y, f, b(Blocks.BARRIER));
        }
        p.set(0, 0, -1, facing(ModContent.GREAT_CASK.get().defaultBlockState(), p.F));
        p.set(0, 2, -1, Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 12));
    }

    /** The Cemetery's destinations' (0.185.0): five wide, three deep, all of it the model (tools/bakehouse); shut in at the sides and the back, and roofed at that height. */
    private static void stall(P p, Block piece, Block floor, int roof) {
        int w = p.span[1];
        for (int x = -w; x <= w; x++) for (int f = -1; f <= 1; f++) {
            p.set(x, -1, f, b(floor));
            for (int y = 0; y <= roof; y++) if (y == roof || f == 1 && y <= 2 || Math.abs(x) == w && y <= 3) p.set(x, y, f, b(Blocks.BARRIER));
        }
        p.set(0, 0, -1, facing(piece.defaultBlockState(), p.F));
        p.set(0, 2, -1, Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 12));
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
