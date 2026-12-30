package dev.nightblock;

import dev.nightblock.NbConfig.IslandDef;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * What an island is made of and what stands on it besides the stall and the machines: its ground (from an
 * IslandShape), ores in the rock, decoration by keyword (islands.json "decor"), animals, and the stepping stones
 * on the way to it.
 */
final class IslandDecor {
    private IslandDecor() {}

    /** Every word islands.json "decor" understands. */
    static final String[] WORDS = {"flowers", "bushes", "pond", "lanterns", "soul_lanterns", "ruins", "crystals", "hay", "pumpkins",
            "barrels", "cake", "cobwebs", "bones", "torches", "targets", "carpets", "paint", "roots", "dripstone", "roadside", "garden", "foundry", "crypt"};

    private static final Block[] FLOWERS = {Blocks.POPPY, Blocks.DANDELION, Blocks.CORNFLOWER, Blocks.OXEYE_DAISY, Blocks.ALLIUM,
            Blocks.AZURE_BLUET, Blocks.PINK_TULIP, Blocks.ORANGE_TULIP, Blocks.LILY_OF_THE_VALLEY};
    private static final Block[] POTTED = {Blocks.POTTED_POPPY, Blocks.POTTED_DANDELION, Blocks.POTTED_CORNFLOWER, Blocks.POTTED_OXEYE_DAISY,
            Blocks.POTTED_ALLIUM, Blocks.POTTED_AZURE_BLUET, Blocks.POTTED_PINK_TULIP, Blocks.POTTED_ORANGE_TULIP, Blocks.POTTED_LILY_OF_THE_VALLEY};
    private static final Block[] RUIN = {Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_COBBLESTONE};
    private static final Block[] CARPETS = {Blocks.RED_CARPET, Blocks.YELLOW_CARPET, Blocks.LIGHT_BLUE_CARPET, Blocks.PINK_CARPET,
            Blocks.LIME_CARPET, Blocks.ORANGE_CARPET, Blocks.PURPLE_CARPET, Blocks.WHITE_CARPET};
    private static final Block[] PAINT = {Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.PINK_CONCRETE,
            Blocks.LIME_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.MAGENTA_CONCRETE};

    static Block block(String id, Block def) {
        ResourceLocation rl = id == null ? null : ResourceLocation.tryParse(id);
        return rl != null && ForgeRegistries.BLOCKS.containsKey(rl) ? ForgeRegistries.BLOCKS.getValue(rl) : def;
    }

    // ------------------------------------------------------------------ ground

    /** Builds the island's body: the top block, a layer or two of fill, rock underneath, ores scattered in the rock. */
    static void ground(ServerLevel level, BlockPos c, IslandShape sh, IslandDef d, Random rng) {
        Block top = block(d.topBlock, Blocks.GRASS_BLOCK), fill = block(d.fillBlock, Blocks.DIRT), core = block(d.coreBlock, Blocks.STONE);
        List<Block> ores = new ArrayList<>();
        if (d.ores != null) for (String id : d.ores) {
            Block b = block(id, null);
            if (b != null && b != Blocks.AIR) ores.add(b);
        }
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -sh.ext; dx <= sh.ext; dx++) {
            for (int dz = -sh.ext; dz <= sh.ext; dz++) {
                if (!sh.has(dx, dz)) continue;
                int lift = sh.top(dx, dz), depth = sh.depth(dx, dz) + lift;
                for (int layer = 0; layer < depth; layer++) {
                    Block b = layer == 0 ? top : layer <= 1 + lift ? fill : core;
                    if (!ores.isEmpty() && rng.nextInt(100) < (layer == 0 ? 10 : 18)) b = ores.get(rng.nextInt(ores.size()));
                    m.set(c.getX() + dx, c.getY() + lift - layer, c.getZ() + dz);
                    level.setBlock(m, b.defaultBlockState(), 2);
                }
            }
        }
    }

    // ------------------------------------------------------------------ decoration

    /** Places where something can stand: solid ground, two blocks of air above. Lobes first, then the core's rim. */
    static List<BlockPos> standable(ServerLevel level, BlockPos c, IslandShape sh, Random rng) {
        List<BlockPos> lobes = new ArrayList<>(), rim = new ArrayList<>();
        for (int dx = -sh.ext; dx <= sh.ext; dx++) {
            for (int dz = -sh.ext; dz <= sh.ext; dz++) {
                if (!sh.has(dx, dz)) continue;
                // Kept clear: the stall and its posts, the chest in front of it, and the spot the Mystery Box uses.
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) continue;
                if ((dx == 0 && dz == 2) || (dx == 2 && dz == 0)) continue;
                BlockPos at = c.offset(dx, sh.top(dx, dz) + 1, dz);
                if (!level.getBlockState(at).isAir() || !level.getBlockState(at.above()).isAir()) continue;
                if (level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty()) continue;
                (sh.core(dx, dz) ? rim : lobes).add(at);
            }
        }
        Collections.shuffle(lobes, rng);
        Collections.shuffle(rim, rng);
        lobes.addAll(rim);
        return lobes;
    }

    /**
     * The island's decoration. As an arena (0.70.0, "arena" is the way its stall faces): only on the rim and never in
     * the lane from the way in to the stall, with one set-piece beside that lane when "room" (blocks from the middle to the
     * stall's counter) leaves space for it.
     */
    static void decorate(ServerLevel level, BlockPos c, IslandShape sh, IslandDef d, Random rng, Direction arena, int room) {
        if (arena != null && room >= 2) {
            BlockPos beside = beside(level, c, sh, arena, rng);
            if (beside != null) setPiece(level, beside, c, d, arena, rng);
        }
        if (d.decor == null || d.decor.isEmpty()) return;
        List<BlockPos> spots = standable(level, c, sh, rng);
        if (arena != null) {
            double rim = Math.max(2, sh.r - 1.5);
            spots.removeIf(p -> {
                int dx = p.getX() - c.getX(), dz = p.getZ() - c.getZ();
                return Machines.inLane(arena, dx, dz) || dx * dx + dz * dz < rim * rim;
            });
        }
        int area = sh.columns();
        for (String word : d.decor) {
            if (word == null) continue;
            if (word.startsWith("piece:")) {
                piece(level, c, sh, word.substring(6).trim());
                spots.removeIf(p -> !level.getBlockState(p).isAir());
                continue;
            }
            if (word.startsWith("dead:")) {
                dead(level, c, sh, word.substring(5).trim());
                spots.removeIf(p -> !level.getBlockState(p).isAir() || Math.abs(p.getX() - c.getX()) + Math.abs(p.getZ() - c.getZ()) <= 3);
                continue;
            }
            switch (word.trim().toLowerCase(java.util.Locale.ROOT)) {
                case "flowers" -> {
                    for (int i = 0, n = Math.max(3, area / 7); i < n; i++) {
                        BlockPos at = take(spots);
                        if (at == null) break;
                        int k = rng.nextInt(FLOWERS.length);
                        boolean soil = level.getBlockState(at.below()).is(BlockTags.DIRT);
                        put(level, at, (soil ? FLOWERS[k] : POTTED[k]).defaultBlockState());
                    }
                }
                case "bushes" -> {
                    Block[] kinds = {Blocks.FLOWERING_AZALEA_LEAVES, Blocks.AZALEA_LEAVES, Blocks.OAK_LEAVES};
                    for (int i = 0, n = 1 + area / 14; i < n; i++) {
                        BlockPos at = take(spots);
                        if (at == null) break;
                        put(level, at, kinds[rng.nextInt(kinds.length)].defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
                    }
                }
                case "pond" -> pond(level, c, sh, spots, rng);
                case "lanterns", "soul_lanterns" -> {
                    boolean soul = word.startsWith("soul");
                    for (int i = 0, n = 2 + rng.nextInt(2); i < n; i++) {
                        BlockPos at = take(spots);
                        if (at == null) break;
                        put(level, at, (soul ? Blocks.NETHER_BRICK_FENCE : Blocks.OAK_FENCE).defaultBlockState());
                        put(level, at.above(), (soul ? Blocks.SOUL_LANTERN : Blocks.LANTERN).defaultBlockState().setValue(LanternBlock.HANGING, false));
                    }
                }
                case "ruins" -> {
                    for (int i = 0, n = 2 + rng.nextInt(3); i < n; i++) {
                        BlockPos at = take(spots);
                        if (at == null) break;
                        int h = 1 + rng.nextInt(3);
                        for (int y = 0; y < h; y++) {
                            if (!level.getBlockState(at.above(y)).isAir()) break;
                            put(level, at.above(y), RUIN[rng.nextInt(RUIN.length)].defaultBlockState());
                        }
                        if (rng.nextBoolean() && level.getBlockState(at.above(h)).isAir()) put(level, at.above(h), Blocks.STONE_BRICK_SLAB.defaultBlockState());
                    }
                }
                case "crystals" -> {
                    Block[] buds = {Blocks.AMETHYST_CLUSTER, Blocks.AMETHYST_CLUSTER, Blocks.LARGE_AMETHYST_BUD, Blocks.MEDIUM_AMETHYST_BUD};
                    for (int i = 0, n = 3 + area / 9; i < n; i++) {
                        BlockPos at = take(spots);
                        if (at == null) break;
                        int h = rng.nextInt(3);                       // 0: a cluster on the ground; 1-2: on a pillar
                        for (int y = 0; y < h; y++) put(level, at.above(y), (rng.nextInt(4) == 0 ? Blocks.BUDDING_AMETHYST : Blocks.AMETHYST_BLOCK).defaultBlockState());
                        if (level.getBlockState(at.above(h)).isAir()) put(level, at.above(h), buds[rng.nextInt(buds.length)].defaultBlockState());
                    }
                }
                case "hay" -> stack(level, spots, rng, 2 + rng.nextInt(2), Blocks.HAY_BLOCK.defaultBlockState(), true);
                case "pumpkins" -> {
                    for (int i = 0, n = 2 + rng.nextInt(3); i < n; i++) {
                        BlockPos at = take(spots);
                        if (at == null) break;
                        put(level, at, (rng.nextInt(3) == 0 ? Blocks.MELON : Blocks.PUMPKIN).defaultBlockState());
                    }
                }
                case "barrels" -> {
                    Block[] props = {Blocks.BARREL, Blocks.BARREL, Blocks.COMPOSTER, Blocks.CAULDRON};
                    for (int i = 0, n = 2 + rng.nextInt(2); i < n; i++) {
                        BlockPos at = take(spots);
                        if (at == null) break;
                        BlockState st = props[rng.nextInt(props.length)].defaultBlockState();
                        if (st.hasProperty(net.minecraft.world.level.block.BarrelBlock.FACING)) st = st.setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.UP);
                        put(level, at, st);
                    }
                }
                case "cake" -> {
                    BlockPos at = take(spots);
                    if (at != null) {
                        put(level, at, Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.UP));
                        put(level, at.above(), Blocks.CAKE.defaultBlockState());
                    }
                }
                case "graves" -> {
                    Block[] stones = {Blocks.MOSSY_STONE_BRICK_WALL, Blocks.STONE_BRICK_WALL, Blocks.COBBLED_DEEPSLATE_WALL, Blocks.MOSSY_COBBLESTONE_WALL};
                    for (int i = 0, n = 4 + area / 12; i < n; i++) {
                        BlockPos at = take(spots);
                        if (at == null) break;
                        // 0.71.0: half of them the Cemetery's headstones.
                        BlockState hs = rng.nextBoolean() ? Props.state(Props.CEMETERY[rng.nextInt(4)], Direction.NORTH) : null;
                        put(level, at, hs != null ? Props.dress(hs, rng) : stones[rng.nextInt(stones.length)].defaultBlockState());
                        // Turned earth in front of the stone, where there is ground for it.
                        BlockPos plot = at.relative(Direction.Plane.HORIZONTAL.getRandomDirection(net.minecraft.util.RandomSource.create(rng.nextLong()))).below();
                        if (level.getBlockState(plot).is(BlockTags.DIRT) && level.getBlockState(plot.above()).isAir()) {
                            put(level, plot, (rng.nextBoolean() ? Blocks.COARSE_DIRT : Blocks.ROOTED_DIRT).defaultBlockState());
                        }
                    }
                    // And one of its big things (0.71.0) - a tall stone, a tomb, the crow tree - kept off the middle.
                    props(level, c, spots, rng, area, new String[0], Props.CEMETERY_BIG);
                }
                case "cobwebs" -> {
                    for (int i = 0, n = 3 + area / 40; i < n; i++) {
                        BlockPos at = take(spots);
                        if (at == null) break;
                        put(level, at, Blocks.COBWEB.defaultBlockState());
                    }
                }
                case "bones" -> {
                    Direction.Axis[] axes = Direction.Axis.values();
                    for (int i = 0, n = 3 + area / 25 + rng.nextInt(3); i < n; i++) {
                        BlockPos at = take(spots);
                        if (at == null) break;
                        put(level, at, Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axes[rng.nextInt(axes.length)]));
                    }
                }
                case "torches" -> {
                    for (int i = 0, n = 2 + rng.nextInt(2); i < n; i++) {
                        BlockPos at = take(spots);
                        if (at == null) break;
                        put(level, at, Blocks.TORCH.defaultBlockState());
                    }
                }
                case "targets" -> {
                    for (int i = 0, n = 1 + rng.nextInt(2); i < n; i++) {
                        BlockPos at = take(spots);
                        if (at == null) break;
                        put(level, at, Blocks.HAY_BLOCK.defaultBlockState());
                        put(level, at.above(), Blocks.TARGET.defaultBlockState());
                    }
                }
                case "carpets" -> {
                    for (int i = 0, n = 4 + area / 12; i < n; i++) {
                        BlockPos at = take(spots);
                        if (at == null) break;
                        put(level, at, CARPETS[rng.nextInt(CARPETS.length)].defaultBlockState());
                    }
                }
                case "paint" -> {
                    for (int i = 0, n = 3 + rng.nextInt(2); i < n; i++) {
                        BlockPos at = take(spots);
                        if (at == null) break;
                        put(level, at, PAINT[rng.nextInt(PAINT.length)].defaultBlockState());
                    }
                }
                case "roots", "dripstone" -> underside(level, c, sh, rng, word.equals("dripstone"));
                case "roadside" -> roadside(level, c, sh, spots, rng);
                case "garden" -> props(level, c, spots, rng, area, Props.GARDEN, Props.GARDEN_BIG);
                case "cemetery" -> props(level, c, spots, rng, area, Props.CEMETERY, Props.CEMETERY_BIG);
                case "foundry" -> props(level, c, spots, rng, area, Props.FOUNDRY, Props.FOUNDRY_BIG);
                case "crypt" -> props(level, c, spots, rng, area, Props.CRYPT, Props.CRYPT_BIG);
                default -> Nightblock.LOG.warn("Nightblock: islands.json decor \"{}\" on {} is not a word I know", word, d.name);
            }
        }
    }

    /**
     * The Old Road's look: a worn, two-wide stretch of the home zone's paving runs across the island beside the stall
     * (the grass shows through where it is worn away), and the Old Road's props stand about, a lamp among them.
     */
    private static void roadside(ServerLevel level, BlockPos c, IslandShape sh, List<BlockPos> spots, Random rng) {
        NbConfig.ZoneDef home = NbConfig.firstInFile();
        Block[] paving = Structures.blocks(home == null ? null : home.paving, new Block[]{Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.COBBLESTONE});
        boolean alongX = rng.nextBoolean();
        int side = (rng.nextBoolean() ? 1 : -1) * 2;               // in front of or behind the stall, never through it
        java.util.Set<Long> road = new java.util.HashSet<>();
        for (int a = -sh.ext; a <= sh.ext; a++) {
            for (int k = 0; k < 2; k++) {
                int across = side + (side > 0 ? k : -k);
                int dx = alongX ? a : across, dz = alongX ? across : a;
                if (!sh.has(dx, dz)) continue;
                road.add(((long) dx << 32) ^ (dz & 0xffffffffL));
                BlockPos top = c.offset(dx, sh.top(dx, dz), dz);
                if (!level.getBlockState(top.above()).isAir() || rng.nextInt(4) == 0) continue;
                put(level, top, paving[rng.nextInt(paving.length)].defaultBlockState());
            }
        }
        List<String> names = new ArrayList<>();
        if (home != null && home.clutter != null) for (String id : home.clutter) {
            if (id != null && id.startsWith("nightblock:") && Props.ALL.containsKey(id.substring(11))) names.add(id.substring(11));
        }
        names.removeIf(Props::big);
        if (names.isEmpty()) names.addAll(List.of(Props.ROAD));
        Collections.shuffle(names, rng);
        // The lamp first (0.71.0: three blocks tall now, so it goes down as a big prop), beside the worn road.
        for (int i = 0; i < spots.size(); i++) {
            BlockPos at = spots.get(i);
            long key = ((long) (at.getX() - c.getX()) << 32) ^ ((at.getZ() - c.getZ()) & 0xffffffffL);
            if (road.contains(key) || Math.max(Math.abs(at.getX() - c.getX()), Math.abs(at.getZ() - c.getZ())) < 3) continue;
            if (Props.placeBig(level, at, "road_lamp", Direction.from2DDataValue(rng.nextInt(4)))) {
                spots.remove(i);
                break;
            }
        }
        // And on a big island, one of the road's big things out on its rim, where it takes nobody's building room.
        if (sh.columns() > 140) {
            List<String> big = Props.landmarks(home);
            big.remove("road_lamp");
            if (big.isEmpty()) big.addAll(List.of(Props.ROAD_BIG));
            rim(level, c, sh, spots, rng, big, 1);
        }
        int n = Math.min(names.size(), 3 + sh.columns() / 18);
        for (int i = 0, placed = 0; i < spots.size() && placed < n; ) {
            BlockPos at = spots.get(i);
            long key = ((long) (at.getX() - c.getX()) << 32) ^ ((at.getZ() - c.getZ()) & 0xffffffffL);
            if (road.contains(key)) {
                i++;
                continue;
            }
            spots.remove(i);
            BlockState st = Props.state(names.get(placed % names.size()), Direction.NORTH);
            if (st != null) put(level, at, Props.dress(st, rng));
            placed++;
        }
    }

    /**
     * Up to n of those big props on the island's outer ring (0.71.0): at least four from the middle and from anything
     * else big, where they fit. Spots under them are taken.
     */
    private static void rim(ServerLevel level, BlockPos c, IslandShape sh, List<BlockPos> spots, Random rng, List<String> names, int n) {
        int reach = 0;
        for (BlockPos q : spots) reach = Math.max(reach, Math.max(Math.abs(q.getX() - c.getX()), Math.abs(q.getZ() - c.getZ())));
        List<BlockPos> ring = new ArrayList<>();
        for (BlockPos q : spots) if (Math.max(Math.abs(q.getX() - c.getX()), Math.abs(q.getZ() - c.getZ())) >= Math.max(4, reach - 2)) ring.add(q);
        Collections.shuffle(ring, rng);
        int placed = 0;
        for (BlockPos at : ring) {
            if (placed >= n) break;
            if (!Props.placeBig(level, at, names.get(rng.nextInt(names.size())), Direction.from2DDataValue(rng.nextInt(4)))) continue;
            placed++;
            spots.removeIf(q -> Math.abs(q.getX() - at.getX()) <= 3 && Math.abs(q.getZ() - at.getZ()) <= 3 && Math.abs(q.getY() - at.getY()) <= 3);
        }
    }

    /**
     * A zone's props: the Sunken Garden's (0.66.0, "garden") or the Foundry's (0.67.0, "foundry"). A few of its one-block
     * ones, and one of its big pieces where one fits, kept away from the middle (the stall, the chest, the Mystery Box's
     * spot). Best last in an island's decor: anything put down later on one of the big piece's cells would break it.
     */
    private static void props(ServerLevel level, BlockPos c, List<BlockPos> spots, Random rng, int area, String[] small, String[] bigs) {
        List<String> names = new ArrayList<>(List.of(small));
        Collections.shuffle(names, rng);
        for (int i = 0, n = Math.min(names.size(), 3 + area / 16); i < n; i++) {
            BlockPos at = take(spots);
            if (at == null) break;
            BlockState st = Props.state(names.get(i), Direction.NORTH);
            if (st != null) put(level, at, Props.dress(st, rng));
        }
        List<String> big = new ArrayList<>(List.of(bigs));
        Collections.shuffle(big, rng);
        int want = area > 140 ? 2 : 1, placed = 0;
        for (int i = 0; i < spots.size() && placed < want; i++) {
            BlockPos at = spots.get(i);
            if (Math.max(Math.abs(at.getX() - c.getX()), Math.abs(at.getZ() - c.getZ())) < 4) continue;
            if (!Props.placeBig(level, at, big.get(placed % big.size()), Direction.from2DDataValue(rng.nextInt(4)))) continue;
            placed++;
            spots.removeIf(q -> Math.abs(q.getX() - at.getX()) <= 3 && Math.abs(q.getZ() - at.getZ()) <= 3 && Math.abs(q.getY() - at.getY()) <= 3);
            i = -1;
        }
    }

    /**
     * Where an arena's set-piece stands: three blocks to one side of the middle, so that it never hides the stall from
     * the road; a little nearer or further along if a machine, a board or the edge is in the way. Null: no room.
     */
    private static BlockPos beside(ServerLevel level, BlockPos c, IslandShape sh, Direction front, Random rng) {
        Direction side = rng.nextBoolean() ? front.getClockWise() : front.getCounterClockWise();
        for (int along : new int[]{0, 1, -1, 2, -2}) for (Direction s : new Direction[]{side, side.getOpposite()}) {
            boolean ok = true;
            for (int a = -2; a <= 2 && ok; a++) for (int x = 2; x <= 4 && ok; x++) {
                if (Math.abs(a) == 2 && x != 3) continue;
                int dx = s.getStepX() * x + front.getStepX() * (along + a), dz = s.getStepZ() * x + front.getStepZ() * (along + a);
                ok = sh.has(dx, dz) && sh.top(dx, dz) == 0;
                for (int y = 1; y <= 3 && ok; y++) ok = level.getBlockState(c.offset(dx, y, dz)).isAir();
            }
            if (ok) return c.relative(s, 3).relative(front, along);
        }
        return null;
    }

    /** A big prop there, unless it does not fit or any of it would reach into the lane to the stall. */
    private static boolean big(ServerLevel level, BlockPos m, String name, Direction front, BlockPos middle) {
        var b = Props.ALL.get(name);
        if (b == null || !(b.get() instanceof Props.BigProp big)) return false;
        for (int[] o : big.cells) {
            int[] t = Props.turn(o[0], o[1], o[2], front);
            if (Machines.inLane(front, m.getX() + t[0] - middle.getX(), m.getZ() + t[2] - middle.getZ())) return false;
        }
        return Props.placeBig(level, m, name, front);
    }

    /**
     * The one thing beside the lane of an arena, after the island's first decoration word it has a piece for: a fountain,
     * a crystal pillar, a tomb, a broken column, a scarecrow, a milestone lamp, a planter, one of the zone's big props;
     * otherwise a brazier. Low enough to shoot over at its edges, big enough to go round.
     */
    private static void setPiece(ServerLevel level, BlockPos c, BlockPos middle, IslandDef d, Direction front, Random rng) {
        BlockPos m = c.above();
        Direction side = front;                                                // long things lie along the lane, not across it
        if (d.decor != null) for (String raw : d.decor) {
            String w = raw == null ? "" : raw.trim().toLowerCase(java.util.Locale.ROOT);
            switch (w) {
                case "pond" -> {
                    for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                        if (x == 0 && z == 0) continue;
                        put(level, m.offset(x, 0, z), Blocks.STONE_BRICK_SLAB.defaultBlockState());
                    }
                    put(level, c, Blocks.WATER.defaultBlockState());
                    put(level, m, Blocks.STONE_BRICK_WALL.defaultBlockState());
                    put(level, m.above(), Blocks.WATER.defaultBlockState());
                    return;
                }
                case "crystals" -> {
                    for (int y = 0; y < 3; y++) put(level, m.above(y), (y == 1 ? Blocks.BUDDING_AMETHYST : Blocks.AMETHYST_BLOCK).defaultBlockState());
                    put(level, m.above(3), Blocks.AMETHYST_CLUSTER.defaultBlockState());
                    for (Direction dd : Direction.Plane.HORIZONTAL) if (rng.nextBoolean())
                        put(level, m.relative(dd), Blocks.LARGE_AMETHYST_BUD.defaultBlockState());
                    return;
                }
                case "graves", "cemetery" -> {
                    // 0.71.0: one of the Cemetery's big things - a mourner, a tomb, the crow tree, a giant's hand...
                    if (bigPiece(level, m, middle, front, rng, SET_CEMETERY)) return;
                    for (int x = -1; x <= 1; x++) put(level, m.relative(side, x), Blocks.POLISHED_DEEPSLATE_SLAB.defaultBlockState());
                    put(level, m.relative(side, 2), Blocks.MOSSY_STONE_BRICK_WALL.defaultBlockState());
                    put(level, m.relative(side, 2).above(), Blocks.SOUL_LANTERN.defaultBlockState());
                    return;
                }
                case "bones", "cobwebs" -> {
                    // A tomb lying along the lane: a slab of stone with a lantern at its head.
                    for (int x = -1; x <= 1; x++) put(level, m.relative(side, x), Blocks.POLISHED_DEEPSLATE_SLAB.defaultBlockState());
                    put(level, m.relative(side, 2), Blocks.MOSSY_STONE_BRICK_WALL.defaultBlockState());
                    put(level, m.relative(side, 2).above(), Blocks.SOUL_LANTERN.defaultBlockState());
                    return;
                }
                case "ruins" -> {
                    put(level, m, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
                    put(level, m.above(), Blocks.CRACKED_STONE_BRICKS.defaultBlockState());
                    put(level, m.above(2), Blocks.STONE_BRICK_SLAB.defaultBlockState());
                    put(level, m.relative(side), Blocks.COBBLESTONE_SLAB.defaultBlockState());
                    put(level, m.relative(side.getOpposite(), 2), Blocks.MOSSY_COBBLESTONE.defaultBlockState());
                    return;
                }
                case "hay", "pumpkins", "targets", "barrels", "cake" -> {
                    // A scarecrow (0.71.0: the Old Road's, whose head turns at night).
                    if (bigPiece(level, m, middle, front, rng, new String[]{"scarecrow"})) return;
                    put(level, m, Blocks.OAK_FENCE.defaultBlockState());
                    put(level, m.above(), Blocks.HAY_BLOCK.defaultBlockState());
                    put(level, m.above(2), Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, front));
                    put(level, m.above().relative(side), Blocks.OAK_FENCE.defaultBlockState());
                    put(level, m.above().relative(side.getOpposite()), Blocks.OAK_FENCE.defaultBlockState());
                    return;
                }
                case "roadside" -> {
                    // 0.71.0: one of the Old Road's big things - a well, a wagon, the stone knight, a shrine...
                    if (bigPiece(level, m, middle, front, rng, SET_ROAD)) return;
                    put(level, m, Blocks.MOSSY_STONE_BRICKS.defaultBlockState());
                    put(level, m.above(), Blocks.STONE_BRICK_WALL.defaultBlockState());
                    put(level, m.above(2), Blocks.LANTERN.defaultBlockState());
                    return;
                }
                case "lanterns", "torches" -> {
                    // A milestone with a lamp on it.
                    put(level, m, Blocks.MOSSY_STONE_BRICKS.defaultBlockState());
                    put(level, m.above(), Blocks.STONE_BRICK_WALL.defaultBlockState());
                    put(level, m.above(2), Blocks.LANTERN.defaultBlockState());
                    return;
                }
                case "soul_lanterns" -> {
                    put(level, m, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                    put(level, m.above(), Blocks.NETHER_BRICK_FENCE.defaultBlockState());
                    put(level, m.above(2), Blocks.SOUL_LANTERN.defaultBlockState());
                    return;
                }
                case "flowers", "bushes" -> {
                    for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                        BlockPos q = m.offset(x, 0, z);
                        if (x == 0 && z == 0) {
                            put(level, q, Blocks.FLOWERING_AZALEA.defaultBlockState());
                        } else if (x != 0 && z != 0) put(level, q, Blocks.MOSSY_STONE_BRICK_WALL.defaultBlockState());
                    }
                    put(level, c, Blocks.MOSS_BLOCK.defaultBlockState());
                    return;
                }
                case "garden", "foundry", "crypt" -> {
                    String[] big = w.equals("garden") ? Props.GARDEN_BIG : w.equals("crypt") ? Props.CRYPT_BIG : Props.FOUNDRY_BIG;
                    List<String> l = new ArrayList<>(List.of(big));
                    Collections.shuffle(l, rng);
                    for (String n : l) if (big(level, m, n, front, middle)) return;
                }
                default -> {}
            }
        }
        // A brazier on a plinth.
        put(level, m, Blocks.STONE_BRICKS.defaultBlockState());
        put(level, m.above(), Blocks.CAMPFIRE.defaultBlockState());
    }

    /** The big props that may be an arena's set-piece (0.71.0): to fight round, and low enough at their edges. */
    static final String[] SET_CEMETERY = {"mourner_statue", "sarcophagus", "buried_giant_hand", "hanging_tree", "obelisk", "grave_bell"};
    static final String[] SET_ROAD = {"old_well", "covered_wagon", "knight_statue", "wayshrine", "scarecrow", "standing_stones"};

    /** One of those, facing the way in; false when none fits. */
    private static boolean bigPiece(ServerLevel level, BlockPos m, BlockPos middle, Direction front, Random rng, String[] from) {
        List<String> l = new ArrayList<>(List.of(from));
        Collections.shuffle(l, rng);
        for (String n : l) if (big(level, m, n, front, middle)) return true;
        return false;
    }

    /** "piece:name" (0.152.0): one of the mod's props, in the middle or as near it as it fits. */
    private static void piece(ServerLevel level, BlockPos c, IslandShape sh, String name) {
        net.minecraftforge.registries.RegistryObject<Block> b = Props.ALL.get(name);
        if (b == null) {
            Nightblock.LOG.warn("Nightblock: islands.json asks for a prop called \"{}\", which I do not know", name);
            return;
        }
        for (int r = 0; r <= 2; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) != r || !sh.has(dx, dz)) continue;
            BlockPos at = c.offset(dx, sh.top(dx, dz) + 1, dz);
            if (!level.getBlockState(at).isAir()) continue;
            for (Direction f : new Direction[]{Direction.SOUTH, Direction.EAST, Direction.NORTH, Direction.WEST}) {
                if (Props.placeBig(level, at, name, f)) return;
            }
            if (!Props.big(name)) {
                put(level, at, Props.state(name, Direction.SOUTH));
                return;
            }
        }
        Nightblock.LOG.info("Nightblock: no room for {} at {}", name, c.toShortString());
    }

    /** "dead:how" (0.152.0): people who were here before. drowned, burnt, sprouted, crystal, guests, driver, webbed or slag. */
    private static void dead(ServerLevel level, BlockPos c, IslandShape sh, String how) {
        double y = c.getY() + 1;
        net.minecraft.world.item.Item skull = net.minecraft.world.item.Items.SKELETON_SKULL, black = net.minecraft.world.item.Items.WITHER_SKELETON_SKULL;
        switch (how) {
            // Up to the chest in it, all looking the same way: at home.
            case "drowned" -> {
                for (int[] o : new int[][]{{-1, -1}, {1, -2}, {2, 0}, {-2, 1}}) if (sh.has(o[0], o[1])) {
                    figure(level, c.getX() + 0.5 + o[0], y + sh.top(o[0], o[1]) - 0.95, c.getZ() + 0.5 + o[1], 0, true, skull, 0x3B5148, false, -8, 0);
                }
            }
            case "slag" -> {
                figure(level, c.getX() + 0.5, y - 0.75, c.getZ() - 0.5, 0, true, black, 0x241C1A, false, 25, -160);
                figure(level, c.getX() - 0.9, y - 1.0, c.getZ() + 0.7, 0, true, black, 0x241C1A, false, 25, -170);
            }
            case "burnt" -> {
                put(level, c.offset(0, 1, 0), Blocks.CAMPFIRE.defaultBlockState());
                figure(level, c.getX() + 0.5, y - 0.6, c.getZ() - 0.7, 0, false, black, 0x1A1614, true, 35, -65);
                figure(level, c.getX() + 1.7, y - 0.6, c.getZ() + 0.5, 90, false, black, 0x1A1614, true, 50, -50);
            }
            case "sprouted" -> figure(level, c.getX() + 0.5, y - 0.6, c.getZ() + 0.5, 0, false, net.minecraft.world.item.Items.RED_MUSHROOM_BLOCK, 0x6B4A32, true, 12, -10);
            case "driver" -> figure(level, c.getX() + 2.2, y - 0.6, c.getZ() + 1.4, 300, false, skull, 0x5A3A22, true, 48, -8);
            case "crystal" -> {
                for (int k = 1; k <= 2; k++) put(level, c.above(k), Blocks.PURPLE_STAINED_GLASS.defaultBlockState());
                put(level, c.above(3), Blocks.AMETHYST_CLUSTER.defaultBlockState());
                figure(level, c.getX() + 0.5, y + 0.02, c.getZ() + 0.5, 0, false, skull, 0x7A5A9A, false, -25, -150);
            }
            case "guests" -> {
                put(level, c.above(), Blocks.DARK_OAK_FENCE.defaultBlockState());
                put(level, c.above(2), Blocks.WHITE_CARPET.defaultBlockState());
                int[][] seats = {{0, -1, 0}, {1, 0, 90}, {-1, 0, 270}};
                for (int[] o : seats) {
                    if (!sh.has(o[0], o[1])) continue;
                    put(level, c.offset(o[0], 1 + sh.top(o[0], o[1]), o[1]), Blocks.DARK_OAK_STAIRS.defaultBlockState()
                            .setValue(net.minecraft.world.level.block.StairBlock.FACING, o[1] != 0 ? Direction.NORTH : o[0] > 0 ? Direction.EAST : Direction.WEST));
                    figure(level, c.getX() + 0.5 + o[0], y - 0.12, c.getZ() + 0.5 + o[1], o[2], false, skull, o[0] == 0 ? 0x7C2432 : 0x2F4A3C, true, 18, -40);
                }
            }
            case "webbed" -> {
                put(level, c.above(2), Blocks.COBWEB.defaultBlockState());
                put(level, c.above(3), Blocks.COBWEB.defaultBlockState());
                figure(level, c.getX() + 0.5, y + 0.7, c.getZ() + 0.5, 0, false, skull, 0xE4E0D8, false, 40, 0);
            }
            default -> Nightblock.LOG.warn("Nightblock: islands.json \"dead:{}\" is not a way I know", how);
        }
    }

    /** One of the dead: clothes and a skull on a stand nobody can see, touch or shoot. sitting: legs out in front. */
    private static void figure(ServerLevel level, double x, double y, double z, float yaw, boolean bare, net.minecraft.world.item.Item head, int colour, boolean sitting, float nod, float arms) {
        net.minecraft.world.entity.decoration.ArmorStand f = net.minecraft.world.entity.EntityType.ARMOR_STAND.create(level);
        if (f == null) return;
        net.minecraft.nbt.CompoundTag t = f.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        t.putBoolean("Marker", true);
        t.putBoolean("ShowArms", true);
        t.putBoolean("NoBasePlate", true);
        t.putBoolean("Invulnerable", true);
        t.putBoolean("NoGravity", true);
        f.load(t);
        f.moveTo(x, y, z, yaw, 0);
        f.setInvisible(true);
        f.setHeadPose(new net.minecraft.core.Rotations(nod, 0, sitting ? 14 : 5));
        f.setBodyPose(new net.minecraft.core.Rotations(sitting ? 6 : 0, 0, 0));
        f.setLeftArmPose(new net.minecraft.core.Rotations(arms, 0, -8));
        f.setRightArmPose(new net.minecraft.core.Rotations(arms * 0.8F, 0, 10));
        f.setLeftLegPose(new net.minecraft.core.Rotations(sitting ? -86 : 0, -12, 0));
        f.setRightLegPose(new net.minecraft.core.Rotations(sitting ? -82 : 0, 14, 0));
        f.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(head));
        f.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, dyed(net.minecraft.world.item.Items.LEATHER_CHESTPLATE, colour));
        if (!bare) {
            f.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, dyed(net.minecraft.world.item.Items.LEATHER_LEGGINGS, colour));
            f.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, dyed(net.minecraft.world.item.Items.LEATHER_BOOTS, 0x2A211B));
        }
        f.addTag(Structures.LABEL_TAG);       // goes when the Coil eats the island
        level.addFreshEntity(f);
    }

    private static net.minecraft.world.item.ItemStack dyed(net.minecraft.world.item.Item i, int colour) {
        net.minecraft.world.item.ItemStack st = new net.minecraft.world.item.ItemStack(i);
        st.getOrCreateTagElement("display").putInt("color", colour);
        return st;
    }

    /**
     * 0.182.0: by NbConfig islandBenchChance, an Arsenal Bench or a Relic Shrine left standing out in the open (never in a
     * shop's place or the lane to it), to use there or to mine and carry home. Its name, or null when there is none.
     * Uses the level's own dice, not the island's, so a seeded island still grows the same.
     */
    static String bench(ServerLevel level, BlockPos c, IslandShape sh, Direction arena) {
        NbConfig.Settings s = NbConfig.settings;
        if (s.islandBenchChance <= 0 || level.random.nextDouble() >= s.islandBenchChance) return null;
        double arsenal = s.islandBenchArsenalShare;
        Block b = (level.random.nextDouble() < arsenal ? ModContent.ARSENAL_BENCH : ModContent.RELIC_SHRINE).get();
        Random rng = new Random(level.random.nextLong());
        for (BlockPos at : standable(level, c, sh, rng)) {
            int dx = at.getX() - c.getX(), dz = at.getZ() - c.getZ();
            if (arena != null && Machines.inLane(arena, dx, dz)) continue;
            if (Areas.isProtected(level, at) || Areas.isProtected(level, at.above())) continue;
            level.setBlock(at, b.defaultBlockState(), 3);
            Nightblock.LOG.info("{} left standing at {} on the island at {}", b.getName().getString(), at.toShortString(), c.toShortString());
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, at.getX() + 0.5, at.getY() + 1.2, at.getZ() + 0.5, 10, 0.3, 0.3, 0.3, 0.01);
            return b.getName().getString();
        }
        return null;
    }

    private static BlockPos take(List<BlockPos> spots) {
        return spots.isEmpty() ? null : spots.remove(0);
    }

    private static void put(ServerLevel level, BlockPos at, BlockState st) {
        if (Areas.isProtected(level, at)) return;            // 0.182.0: nothing strewn inside a shop's place
        level.setBlock(at, st, 2);
    }

    private static void stack(ServerLevel level, List<BlockPos> spots, Random rng, int n, BlockState st, boolean pile) {
        for (int i = 0; i < n; i++) {
            BlockPos at = take(spots);
            if (at == null) return;
            put(level, at, st);
            if (pile && rng.nextInt(3) == 0) put(level, at.above(), st);
        }
    }

    /** A small pool sunk into the ground where it is thick enough and walled in on all four sides. */
    private static void pond(ServerLevel level, BlockPos c, IslandShape sh, List<BlockPos> spots, Random rng) {
        BlockPos first = null;
        for (BlockPos at : spots) {
            if (holdsWater(level, c, sh, at.getX() - c.getX(), at.getZ() - c.getZ())) {
                first = at;
                break;
            }
        }
        if (first == null) return;
        List<BlockPos> water = new ArrayList<>();
        water.add(first);
        int want = 1 + rng.nextInt(3);
        for (Direction dir : new Direction[]{Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH}) {
            if (water.size() >= want) break;
            BlockPos next = first.relative(dir);
            if (spots.contains(next) && holdsWater(level, c, sh, next.getX() - c.getX(), next.getZ() - c.getZ())) water.add(next);
        }
        for (BlockPos at : water) {
            spots.remove(at);
            level.setBlock(at.below(), Blocks.WATER.defaultBlockState(), 2);
        }
        if (rng.nextBoolean()) level.setBlock(water.get(rng.nextInt(water.size())), Blocks.LILY_PAD.defaultBlockState(), 2);
        // The cells around a pond stay free of decoration that would be pushed into it.
    }

    private static boolean holdsWater(ServerLevel level, BlockPos c, IslandShape sh, int dx, int dz) {
        if (!sh.has(dx, dz) || sh.depth(dx, dz) + sh.top(dx, dz) < 2) return false;
        int lift = sh.top(dx, dz);
        for (int[] n : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            if (!sh.has(dx + n[0], dz + n[1]) || sh.top(dx + n[0], dz + n[1]) < lift) return false;
        }
        return true;
    }

    /** Things hanging under the island: roots under earth, dripstone under rock. */
    private static void underside(ServerLevel level, BlockPos c, IslandShape sh, Random rng, boolean stone) {
        for (int dx = -sh.ext; dx <= sh.ext; dx++) {
            for (int dz = -sh.ext; dz <= sh.ext; dz++) {
                if (!sh.has(dx, dz) || rng.nextInt(100) >= (stone ? 22 : 28)) continue;
                BlockPos under = c.offset(dx, -sh.depth(dx, dz), dz);
                if (!level.getBlockState(under).isAir() || level.getBlockState(under.above()).isAir()) continue;
                if (!stone) {
                    put(level, under, Blocks.HANGING_ROOTS.defaultBlockState());
                    continue;
                }
                BlockState tip = Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.DOWN);
                if (rng.nextInt(3) == 0 && level.getBlockState(under.below()).isAir()) {
                    level.setBlock(under, tip.setValue(PointedDripstoneBlock.THICKNESS, DripstoneThickness.FRUSTUM), 18);
                    level.setBlock(under.below(), tip.setValue(PointedDripstoneBlock.THICKNESS, DripstoneThickness.TIP), 18);
                } else {
                    level.setBlock(under, tip.setValue(PointedDripstoneBlock.THICKNESS, DripstoneThickness.TIP), 18);
                }
            }
        }
    }

    // ------------------------------------------------------------------ stepping stones

    /** A few small rocks between home and the island: somewhere to aim a bridge at. Returns the top block of each. */
    static List<BlockPos> stones(ServerLevel level, BlockPos home, BlockPos c, int reach, IslandDef d, Random rng) {
        List<BlockPos> out = new ArrayList<>();
        double dx = c.getX() - home.getX(), dz = c.getZ() - home.getZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        // The stretch to bridge: from a little off the home block to a little short of the island's edge.
        double from = 5, to = len - reach - 2;
        if (to - from < 2) return out;
        Block top = block(d.topBlock, Blocks.GRASS_BLOCK), core = block(d.coreBlock, Blocks.STONE);
        if (top.defaultBlockState().is(BlockTags.BEACON_BASE_BLOCKS)) top = block(d.fillBlock, Blocks.STONE); // no gold lying about
        int count = to - from > 14 ? 3 : to - from > 6 ? 2 : 1;
        for (int i = 0; i < count; i++) {
            double t = (from + (to - from) * (i + 0.5) / count + (rng.nextDouble() - 0.5) * 1.5) / len;
            double side = (rng.nextDouble() - 0.5) * 5;
            int x = home.getX() + (int) Math.round(dx * t - dz / len * side), z = home.getZ() + (int) Math.round(dz * t + dx / len * side);
            int y = home.getY() + (int) Math.round((c.getY() - home.getY()) * t) - rng.nextInt(2);
            BlockPos at = new BlockPos(x, y, z);
            if (Math.sqrt(at.distSqr(home)) < 4 || !empty(level, at)) continue;
            level.setBlock(at, top.defaultBlockState(), 2);
            level.setBlock(at.below(), core.defaultBlockState(), 2);
            out.add(at);
            Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(net.minecraft.util.RandomSource.create(rng.nextLong()));
            if (rng.nextInt(3) != 0) {
                level.setBlock(at.relative(dir), top.defaultBlockState(), 2);
                out.add(at.relative(dir));
            }
            if (rng.nextInt(3) == 0) {
                level.setBlock(at.relative(dir.getClockWise()), top.defaultBlockState(), 2);
                out.add(at.relative(dir.getClockWise()));
            }
        }
        return out;
    }

    private static boolean empty(ServerLevel level, BlockPos at) {
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-2, -2, -2), at.offset(2, 3, 2))) if (!level.getBlockState(p).isAir()) return false;
        return true;
    }

    // ------------------------------------------------------------------ animals and other creatures

    /** Puts creatures on the island (they stay: no despawning). Returns the ones that appeared. */
    static List<Mob> creatures(ServerLevel level, BlockPos c, IslandShape sh, List<String> ids, Random rng) {
        List<Mob> out = new ArrayList<>();
        if (ids != null) ids = ids.stream().filter(x -> !Meals.gone(x)).toList();
        if (ids == null || ids.isEmpty()) return out;
        List<BlockPos> spots = standable(level, c, sh, rng);
        if (spots.isEmpty()) return out;
        int i = 0;
        for (String id : ids) {
            ResourceLocation rl = ResourceLocation.tryParse(id == null ? "" : id);
            EntityType<?> type = rl != null && ForgeRegistries.ENTITY_TYPES.containsKey(rl) ? ForgeRegistries.ENTITY_TYPES.getValue(rl) : null;
            Entity e = type == null ? null : type.create(level);
            if (!(e instanceof Mob mob)) {
                if (e != null) e.discard();
                continue;
            }
            BlockPos at = spots.get(i++ % spots.size());
            mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, rng.nextFloat() * 360F, 0);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), net.minecraft.world.entity.MobSpawnType.EVENT, null, null);
            mob.setPersistenceRequired();
            level.addFreshEntity(mob);
            out.add(mob);
        }
        return out;
    }
}
