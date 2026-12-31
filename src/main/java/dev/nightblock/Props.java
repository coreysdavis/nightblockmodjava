package dev.nightblock;

import dev.nightblock.NbConfig.Loot;
import dev.nightblock.NbConfig.MobEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Props (PropList, drawn by tools/make_props.py). Graveyard props - headstones, crosses, an obelisk, urns, statues,
 * bones, lanterns, briars - stand about the Cemetery; the Old Road's - milestones, signposts, carts, crates, a well, a
 * stone knight - stand beside its roads and on the home islands. All of them are decoration. Break one and it is gone for good - it
 * never drops itself - but there may be a little something under it, or somebody.
 */
final class Props {
    private Props() {}

    static final Map<String, RegistryObject<Block>> ALL = new LinkedHashMap<>();
    private static final Random RNG = new Random();
    static final String TAG = "nightblock_prop";
    /** The wooden ones (and the cloth ones): they sound like wood. */
    private static final java.util.Set<String> SOFT = java.util.Set.of("briar", "coffin", "raven_post", "signpost", "broken_cart", "cart_wheel",
            "crates", "grain_sacks", "hitching_post", "toll_barrier", "inn_sign", "travelers_pack", "broken_fence", "weapon_rack",
            "thorn_trellis", "overgrown_topiary", "drowned_basket", "abandoned_tools", "dead_skep", "bramble_arch", "cold_frame",
            "empty_pegs", "breathing_bellows", "lychgate", "hanging_tree", "grave_bell", "open_grave", "covered_wagon", "scarecrow", "gibbet",
            "fallen_tree", "dead_willow", "impaled_corpse", "head_on_pike", "pike_row", "crucified", "crucified_inverted", "gibbet_full", "empty_cross");
    /** Furniture players make from coffin boards (0.47.0): it is theirs, so breaking it gives it back, nothing else. */
    static final java.util.Set<String> FURNITURE = java.util.Set.of("board_chair", "board_table", "board_bench");
    /**
     * 0.77.0: the same chair, table and bench in every plank wood, with the game's plank textures ("spruce_chair"; made by
     * tools/make_furniture.py, keep its WOODS the same). Furniture like the coffin-board ones, without their wisps.
     */
    static final String[] WOODS = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "bamboo", "crimson", "warped"};
    static final java.util.Set<String> WOOD_FURNITURE = new java.util.LinkedHashSet<>();

    /** Furniture players make: it is theirs, so breaking it gives it back, nothing else. */
    static boolean furniture(String name) {
        return FURNITURE.contains(name) || WOOD_FURNITURE.contains(name);
    }
    /** The Old Road's props (0.27.0), for the home islands' "roadside" decoration: the one-block ones. */
    static final String[] ROAD = {"milestone", "cart_wheel", "crates", "grain_sacks", "travelers_pack", "campfire_ring", "cairn", "broken_fence"};
    /**
     * The Old Road's big things (0.71.0, PropList.BIG): what used to be squeezed onto one block (the signpost, the well,
     * the stone knight...) at its own size, and the wagon, scarecrow, gibbet, fallen tree and standing stones.
     */
    static final String[] ROAD_BIG = {"signpost", "wayshrine", "broken_cart", "road_lamp", "old_well", "hitching_post", "toll_barrier",
            "inn_sign", "fallen_column", "knight_statue", "stone_bench", "weapon_rack", "covered_wagon", "scarecrow", "gibbet",
            "fallen_tree", "standing_stones"};
    /** The Cemetery's big things (0.71.0): its statues, tombs and gates at their own size. */
    static final String[] CEMETERY_BIG = {"obelisk", "ring_cross", "mourner_statue", "sarcophagus", "coffin", "gargoyle_pillar",
            "buried_giant_hand", "mausoleum_front", "lychgate", "hanging_tree", "grave_bell", "open_grave", "cemetery_gate"};
    /** The Cemetery's one-block props. */
    static final String[] CEMETERY = {"headstone_round", "headstone_cross", "headstone_broken", "headstone_leaning", "urn", "gargoyle",
            "skull_pile", "ribcage", "grave_lantern", "votive_candles", "briar", "grasping_hand", "raven_post", "iron_railing"};

    /** The Sunken Garden's props (0.66.0, GardenList): the one-block ones, and the ones bigger than a block. */
    static final String[] GARDEN = {"wilted_pot", "drowned_trough", "thorn_trellis", "waiting_bench", "corpse_light_lamp", "drowned_basket",
            "abandoned_tools", "dead_skep"};
    /** The fountain first (Grounds skips it: a garden ground has its own). 0.72.0: the pillar, topiary and cherub at full size, and the new XL ones. */
    static final String[] GARDEN_BIG = {"stagnant_fountain", "bramble_arch", "tide_wall", "cold_frame", "strangled_pillar", "overgrown_topiary",
            "weeping_cherub", "drowned_angel", "dead_willow", "gazebo_ruin"};
    /** The Foundry's props (0.67.0, FoundryList): the one-block ones, and the ones bigger than a block. */
    static final String[] FOUNDRY = {"spilled_crucible", "mould_tray", "struck_anvil", "stokers_heap", "leaking_drum", "pressure_valve",
            "shift_clock", "empty_pegs", "cage_lamp"};
    /** 0.72.0: the bellows and the ore cart at full size, and the new XL ones. */
    static final String[] FOUNDRY_BIG = {"great_ladle", "ember_furnace", "burst_pipe_run", "shift_lockers", "breathing_bellows", "derailed_cart",
            "smokestack_stump", "crane_hook", "half_buried_gear"};
    /** The Crypt's props (0.172.0, CryptList): candles, skulls and bones put away; the effigy, the ossuary, the arch, the candelabrum. */
    static final String[] CRYPT = {"candle_stand", "skull_baluster", "ossuary_niche", "bone_urn", "offering_dish", "floor_grate", "tomb_plaque"};
    static final String[] CRYPT_BIG = {"knight_effigy", "ossuary_wall", "crypt_arch", "candelabrum"};
    /**
     * The Undercroft's (0.172.0, UndercroftList), put where a building wants them, so not in the lists above: the sconces, the lantern,
     * the panel and the drain need a wall at their back, the doors and arches fill an opening three wide and three high.
     */
    static final String[] UNDERCROFT = {"wall_sconce", "cold_sconce", "crypt_lantern", "carved_panel", "candle_cluster", "terra_baluster", "drain_arch"};
    static final String[] UNDERCROFT_BIG = {"skull_door", "barred_arch", "held_arch", "face_slab", "shrouded_dead"};
    /** The Cemetery's own props: a zone whose clutter has any of these has graves (Grounds' wild cell litters them about). */
    static final java.util.Set<String> GRAVEYARD = java.util.Set.of("headstone_round", "headstone_cross", "headstone_broken", "headstone_leaning",
            "obelisk", "ring_cross", "sarcophagus", "coffin", "urn", "mourner_statue", "gargoyle", "skull_pile", "ribcage", "grave_lantern",
            "votive_candles", "briar", "grasping_hand", "raven_post", "iron_railing", "gargoyle_pillar", "buried_giant_hand",
            "mausoleum_front", "lychgate", "hanging_tree", "grave_bell", "open_grave", "cemetery_gate");
    static RegistryObject<Block> PART, WIDE_PART, DOOR_PART;
    /** The hidden blocks that carry the upper slices of the biggest props (0.71.0), by name. */
    static final Map<String, RegistryObject<Block>> PIECES = new LinkedHashMap<>();

    static void register() {
        List<Object[]> rows = new ArrayList<>(List.of(PropList.ALL));
        rows.addAll(List.of(GardenList.SMALL));
        rows.addAll(List.of(FoundryList.SMALL));
        rows.addAll(List.of(CryptList.SMALL));
        rows.addAll(List.of(UndercroftList.SMALL));
        for (Object[] row : PropList.ALL) {
            String n = (String) row[0];
            if (!n.startsWith("board_")) continue;
            for (String w : WOODS) {
                Object[] r = row.clone();
                r[0] = w + n.substring(5);
                WOOD_FURNITURE.add((String) r[0]);
                rows.add(r);
            }
        }
        for (Object[] row : rows) {
            String name = (String) row[0];
            int light = (Integer) row[1];
            float[] box = new float[6];
            for (int i = 0; i < 6; i++) box[i] = (Float) row[2 + i];
            boolean furniture = furniture(name), soft = furniture || SOFT.contains(name);
            RegistryObject<Block> b = ModContent.BLOCKS.register(name, () -> {
                BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                        .mapColor(soft ? MapColor.WOOD : MapColor.STONE).strength(1.2F, 3.0F).sound(soft ? SoundType.WOOD : SoundType.STONE)
                        .noOcclusion().lightLevel(s -> light).pushReaction(PushReaction.DESTROY);
                if (PropMotion.moves(name)) return new PropMotion.Small(props.noLootTable(), box);
                return new PropBlock(furniture ? props : props.noLootTable(), box);
            });
            ModContent.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
            ALL.put(name, b);
        }
        List<Object[]> bigRows = new ArrayList<>(List.of(PropList.BIG));
        bigRows.addAll(List.of(GardenList.BIG));
        bigRows.addAll(List.of(FoundryList.BIG));
        bigRows.addAll(List.of(CryptList.BIG));
        bigRows.addAll(List.of(UndercroftList.BIG));
        bigRows.addAll(List.of(NoMansList.BIG));
        bigRows.add(PropMotion.wheel());                                                   // 0.186.0
        for (Object[] row : bigRows) {
            String name = (String) row[0];
            int light = (Integer) row[1];
            int[][] cells = (int[][]) row[2];
            float[][] boxes = (float[][]) row[3];
            int[][] pieces = row.length > 4 ? (int[][]) row[4] : new int[0][];
            boolean watcher = row.length > 5 && (Boolean) row[5];
            boolean soft = SOFT.contains(name);
            // The Crypt's doors cannot be broken, no more than bedrock can.
            float hard = CryptDoors.is(name) ? -1.0F : 1.2F, tough = CryptDoors.is(name) ? 3600000.0F : 3.0F;
            RegistryObject<Block> b = ModContent.BLOCKS.register(name, () -> {
                BlockBehaviour.Properties p = BlockBehaviour.Properties.of()
                        .mapColor(soft ? MapColor.WOOD : MapColor.STONE).strength(hard, tough).sound(soft ? SoundType.WOOD : SoundType.STONE)
                        .noOcclusion().noLootTable().lightLevel(s -> light).pushReaction(PushReaction.BLOCK);
                return CryptDoors.is(name) ? new CryptDoors.Door(p, cells, boxes, pieces, name) : PropMotion.moves(name) ? new PropMotion.Big(p, cells, boxes, pieces, name) : new BigProp(p, cells, boxes, pieces, name);
            });
            ModContent.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
            ALL.put(name, b);
            // 0.71.0: the rest of its model, a 3x3x3 slice in each piece's cell.
            for (int[] a : pieces) {
                String pn = pieceName(name, a);
                PIECES.put(pn, ModContent.BLOCKS.register(pn, () -> {
                    BlockBehaviour.Properties pp = BlockBehaviour.Properties.of().mapColor(soft ? MapColor.WOOD : MapColor.STONE)
                            .strength(hard, tough).sound(soft ? SoundType.WOOD : SoundType.STONE).noOcclusion().noLootTable()
                            .lightLevel(s -> light).pushReaction(PushReaction.BLOCK);
                    return watcher ? new WatchPiece(pp, a) : new Piece(pp, a);
                }));
            }
        }
        PART = ModContent.BLOCKS.register("garden_part", () -> new GardenPart(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                .strength(1.2F, 3.0F).sound(SoundType.STONE).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK)));
        WIDE_PART = ModContent.BLOCKS.register("prop_part", () -> new WidePart(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                .strength(1.2F, 3.0F).sound(SoundType.STONE).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK)));
        DOOR_PART = ModContent.BLOCKS.register("crypt_door_part", () -> new WidePart(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                .strength(-1.0F, 3600000.0F).sound(SoundType.STONE).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK)));
    }

    /** A piece's block name: the prop's, then its cell ("mausoleum_front_0_4_0"; "n2" is -2). */
    static String pieceName(String prop, int[] a) {
        StringBuilder sb = new StringBuilder(prop);
        for (int v : a) sb.append('_').append(v < 0 ? "n" + -v : String.valueOf(v));
        return sb.toString();
    }

    /**
     * Puts one of the big props down with its master block at that spot, turned that way, with its Garden Parts around
     * it - only where every cell it needs is empty and the ground under its bottom row is solid. True when it went down.
     */
    static boolean placeBig(ServerLevel level, BlockPos at, String name, Direction facing) {
        RegistryObject<Block> b = ALL.get(name);
        if (b == null || !(b.get() instanceof BigProp big)) return false;
        if (!big.fits(level, at, facing, true)) return false;
        BlockState st = big.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing);
        level.setBlock(at, st, 3);
        big.parts(level, at, facing);
        return true;
    }

    /** Those blocks without the big props: clutter is one block each, and a big prop's master alone would be half a thing. */
    static Block[] small(Block[] from) {
        List<Block> l = new ArrayList<>();
        for (Block b : from) if (!(b instanceof BigProp)) l.add(b);
        return l.toArray(new Block[0]);
    }

    /** A zone's big props (zones.json "landmarks", 0.71.0), by name, as often as listed; only names there are. */
    static List<String> landmarks(NbConfig.ZoneDef z) {
        List<String> l = new ArrayList<>();
        if (z != null && z.landmarks != null) for (String id : z.landmarks) {
            if (id == null) continue;
            String n = id.startsWith("nightblock:") ? id.substring(11) : id;
            if (big(n)) l.add(n);
        }
        return l;
    }

    /** Every cell a big prop fills, its master's included, turned that way (x, y, z from the master); none for anything else. */
    static List<int[]> cells(String name, Direction f) {
        List<int[]> l = new ArrayList<>();
        if (block(name) instanceof BigProp big) {
            l.add(new int[]{0, 0, 0});
            for (int[] c : big.cells) l.add(turn(c[0], c[1], c[2], f));
        }
        return l;
    }

    static boolean big(String name) {
        RegistryObject<Block> b = ALL.get(name);
        return b != null && b.get() instanceof BigProp;
    }

    /** The prop of that name ("obelisk"), facing that way; null when there is none. */
    static BlockState state(String name, Direction facing) {
        RegistryObject<Block> b = ALL.get(name);
        return b == null ? null : b.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing);
    }

    /** Anything that can face four ways is turned at random: props put down by the map do not all face north. */
    static BlockState dress(BlockState st, Random rng) {
        return st.hasProperty(HorizontalDirectionalBlock.FACING) ? st.setValue(HorizontalDirectionalBlock.FACING, Direction.from2DDataValue(rng.nextInt(4))) : st;
    }

    static class PropBlock extends HorizontalDirectionalBlock {
        private final VoxelShape[] shapes = new VoxelShape[4];

        PropBlock(Properties p, float[] b) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
            // The model is turned clockwise for east, south, west; so is its box.
            shapes[Direction.NORTH.get2DDataValue()] = Block.box(b[0], b[1], b[2], b[3], b[4], b[5]);
            shapes[Direction.EAST.get2DDataValue()] = Block.box(16 - b[5], b[1], b[0], 16 - b[2], b[4], b[3]);
            shapes[Direction.SOUTH.get2DDataValue()] = Block.box(16 - b[3], b[1], 16 - b[5], 16 - b[0], b[4], 16 - b[2]);
            shapes[Direction.WEST.get2DDataValue()] = Block.box(b[2], b[1], 16 - b[3], b[5], b[4], 16 - b[0]);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        public VoxelShape getShape(BlockState st, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return shapes[st.getValue(FACING).get2DDataValue()];
        }

        @Override
        public void animateTick(BlockState st, net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.util.RandomSource rng) {
            Foundry.tick(this, st, level, pos, rng);
            ambient(this, level, pos, rng);
        }
    }

    static Block block(String name) {
        RegistryObject<Block> b = ALL.get(name);
        return b == null ? null : b.get();
    }

    /** One of the cells, turned with the prop: north as drawn, then clockwise as the model is. */
    static int[] turn(int x, int y, int z, Direction f) {
        return switch (f) {
            case EAST -> new int[]{-z, y, x};
            case SOUTH -> new int[]{-x, y, -z};
            case WEST -> new int[]{z, y, -x};
            default -> new int[]{x, y, z};
        };
    }

    /**
     * A prop bigger than a block (the Sunken Garden's fountain, arch, wall and cold frame). Its block carries the whole
     * model; Garden Parts fill the other cells it bumps into. Break any of it and all of it goes, with one roll for what
     * was under it.
     */
    static class BigProp extends PropBlock {
        final int[][] cells;
        /** The cells (north as drawn) that hold a Piece of its model, and its name (for the pieces' blocks). */
        final int[][] pieces;
        final String name;
        /** Per facing: cell offset (packed) to the shape in that cell. */
        private final List<Map<Long, VoxelShape>> shapes;

        BigProp(Properties p, int[][] cells, float[][] boxes, int[][] pieces, String name) {
            super(p, new float[]{0, 0, 0, 16, 16, 16});
            this.cells = cells;
            this.pieces = pieces;
            this.name = name;
            this.shapes = cut(cells, boxes);
        }

        /** Those boxes, cut up by the cells they lie in, for each way it can face. */
        static List<Map<Long, VoxelShape>> cut(int[][] cells, float[][] boxes) {
            List<Map<Long, VoxelShape>> shapes = new ArrayList<>();
            for (int f = 0; f < 4; f++) {
                Direction d = Direction.from2DDataValue(f);
                Map<Long, VoxelShape> m = new java.util.HashMap<>();
                List<int[]> all = new ArrayList<>(List.of(cells));
                all.add(new int[]{0, 0, 0});
                for (int[] c : all) {
                    int[] t = turn(c[0], c[1], c[2], d);
                    VoxelShape s = net.minecraft.world.phys.shapes.Shapes.empty();
                    for (float[] b : boxes) {
                        float[] r = turnBox(b, d);
                        double x0 = Math.max(r[0], t[0] * 16), y0 = Math.max(r[1], t[1] * 16), z0 = Math.max(r[2], t[2] * 16);
                        double x1 = Math.min(r[3], t[0] * 16 + 16), y1 = Math.min(r[4], t[1] * 16 + 16), z1 = Math.min(r[5], t[2] * 16 + 16);
                        if (x1 - x0 < 0.01 || y1 - y0 < 0.01 || z1 - z0 < 0.01) continue;
                        s = net.minecraft.world.phys.shapes.Shapes.or(s, net.minecraft.world.phys.shapes.Shapes.box(
                                (x0 - t[0] * 16) / 16, (y0 - t[1] * 16) / 16, (z0 - t[2] * 16) / 16,
                                (x1 - t[0] * 16) / 16, (y1 - t[1] * 16) / 16, (z1 - t[2] * 16) / 16));
                    }
                    m.put(key(t[0], t[1], t[2]), s);
                }
                shapes.add(m);
            }
            return shapes;
        }

        private static float[] turnBox(float[] b, Direction f) {
            return switch (f) {
                case EAST -> new float[]{16 - b[5], b[1], b[0], 16 - b[2], b[4], b[3]};
                case SOUTH -> new float[]{16 - b[3], b[1], 16 - b[5], 16 - b[0], b[4], 16 - b[2]};
                case WEST -> new float[]{b[2], b[1], 16 - b[3], b[5], b[4], 16 - b[0]};
                default -> b;
            };
        }

        static long key(int x, int y, int z) {
            return ((long) (x + 8) << 16) | ((long) (y + 8) << 8) | (z + 8);
        }

        /** The bump of one of its cells as it stands now (a door that is open has less of it). */
        VoxelShape cellShape(BlockState st, int x, int y, int z) {
            return in(shapes, st.getValue(FACING), x, y, z);
        }

        static VoxelShape in(List<Map<Long, VoxelShape>> shapes, Direction f, int x, int y, int z) {
            VoxelShape s = shapes.get(f.get2DDataValue()).get(key(x, y, z));
            return s == null ? net.minecraft.world.phys.shapes.Shapes.empty() : s;
        }

        boolean fits(net.minecraft.world.level.LevelReader level, BlockPos at, Direction f, boolean ground) {
            List<int[]> all = new ArrayList<>(List.of(cells));
            all.add(new int[]{0, 0, 0});
            for (int[] c : all) {
                int[] t = turn(c[0], c[1], c[2], f);
                BlockPos q = at.offset(t[0], t[1], t[2]);
                if (!level.getBlockState(q).canBeReplaced()) return false;
                if (ground && c[1] == 0 && !level.getBlockState(q.below()).isFaceSturdy(level, q.below(), Direction.UP)) return false;
            }
            return true;
        }

        void parts(net.minecraft.world.level.Level level, BlockPos at, Direction f) {
            parts(level, at, f, false);
        }

        /** Its parts round it; with missing, only where one is missing and there is room (an old one-block prop grown up). */
        void parts(net.minecraft.world.level.Level level, BlockPos at, Direction f, boolean missing) {
            for (int[] c : cells) {
                if (c[0] == 0 && c[1] == 0 && c[2] == 0) continue;
                int[] t = turn(c[0], c[1], c[2], f);
                BlockPos q = at.offset(t[0], t[1], t[2]);
                if (missing) {
                    BlockState there = level.getBlockState(q);
                    if (there.getBlock() instanceof Part part && part.master(q, there).equals(at) || !there.canBeReplaced()) continue;
                }
                RegistryObject<Block> piece = null;
                for (int[] a : pieces) if (a[0] == c[0] && a[1] == c[1] && a[2] == c[2]) piece = PIECES.get(pieceName(name, a));
                if (piece != null) {
                    BlockState ps = piece.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, f);
                    if (ps.hasProperty(WatchPiece.LOOK)) ps = ps.setValue(WatchPiece.LOOK, f);
                    level.setBlock(q, ps, 3);
                } else if (this instanceof CryptDoors.Door) {
                    level.setBlock(q, DOOR_PART.get().defaultBlockState()
                            .setValue(WidePart.DX, t[0] + 3).setValue(WidePart.DY, t[1]).setValue(WidePart.DZ, t[2] + 3), 3);
                } else if (Math.abs(t[0]) <= 1 && Math.abs(t[2]) <= 1 && t[1] >= 0 && t[1] <= 1) {
                    level.setBlock(q, PART.get().defaultBlockState()
                            .setValue(GardenPart.DX, t[0] + 1).setValue(GardenPart.DY, t[1]).setValue(GardenPart.DZ, t[2] + 1), 3);
                } else if (Math.abs(t[0]) <= 3 && Math.abs(t[2]) <= 3 && t[1] >= 0 && t[1] <= 7) {
                    level.setBlock(q, WIDE_PART.get().defaultBlockState()
                            .setValue(WidePart.DX, t[0] + 3).setValue(WidePart.DY, t[1]).setValue(WidePart.DZ, t[2] + 3), 3);
                }
            }
        }

        @Override
        public VoxelShape getShape(BlockState st, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return cellShape(st, 0, 0, 0);
        }

        /**
         * 0.71.0: a world from before keeps its old one-block signposts, lamps and statues, now this prop's master alone.
         * Now and then it grows the rest of itself where there is room.
         */
        @Override
        public boolean isRandomlyTicking(BlockState st) {
            return true;
        }

        @Override
        @SuppressWarnings("deprecation")
        public void randomTick(BlockState st, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource rng) {
            parts(level, pos, st.getValue(FACING), true);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            BlockState st = super.getStateForPlacement(ctx);
            return fits(ctx.getLevel(), ctx.getClickedPos(), st.getValue(FACING), false) ? st : null;
        }

        @Override
        public void setPlacedBy(net.minecraft.world.level.Level level, BlockPos pos, BlockState st, net.minecraft.world.entity.LivingEntity who, ItemStack stack) {
            if (!level.isClientSide) parts(level, pos, st.getValue(FACING));
        }

        @Override
        public void stepOn(net.minecraft.world.level.Level level, BlockPos pos, BlockState st, Entity e) {
            if (this == block("great_ladle")) Foundry.burn(level, pos, e);
            super.stepOn(level, pos, st, e);
        }

        @Override
        @SuppressWarnings("deprecation")
        public void onRemove(BlockState st, net.minecraft.world.level.Level level, BlockPos pos, BlockState now, boolean moved) {
            if (!now.is(this) && !level.isClientSide) {
                for (int[] c : cells) {
                    int[] t = turn(c[0], c[1], c[2], st.getValue(FACING));
                    BlockPos q = pos.offset(t[0], t[1], t[2]);
                    BlockState there = level.getBlockState(q);
                    if (there.getBlock() instanceof Part part && part.master(q, there).equals(pos)) level.removeBlock(q, false);
                }
            }
            super.onRemove(st, level, pos, now, moved);
        }

        @Override
        @SuppressWarnings("deprecation")
        public net.minecraft.world.InteractionResult use(BlockState st, net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.world.entity.player.Player player,
                                                         net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
            if (this == block("ember_furnace")) return Foundry.smelt(level, pos, player, hand);
            // The fountain's water is foul, but it is water: an empty bucket comes away full.
            if (this != block("stagnant_fountain")) return net.minecraft.world.InteractionResult.PASS;
            ItemStack held = player.getItemInHand(hand);
            if (!held.is(net.minecraft.world.item.Items.BUCKET)) return net.minecraft.world.InteractionResult.PASS;
            if (!level.isClientSide) {
                player.setItemInHand(hand, net.minecraft.world.item.ItemUtils.createFilledResult(held, player, new ItemStack(net.minecraft.world.item.Items.WATER_BUCKET)));
                level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 0.8F);
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    /** An invisible cell of a big prop: bumps like it, breaks it, passes clicks to it. Where its prop is gone, it is nothing. */
    /** A cell of a big prop that is not its master: where the master is. */
    interface Part {
        BlockPos master(BlockPos pos, BlockState st);
    }

    /** Whatever cell of a big prop this is (its master, or a part of it): the master; null when it is not one. */
    static BlockPos masterOf(BlockGetter level, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        if (st.getBlock() instanceof BigProp) return pos;
        if (st.getBlock() instanceof Part p) {
            BlockPos m = p.master(pos, st);
            return level.getBlockState(m).getBlock() instanceof BigProp ? m : null;
        }
        return null;
    }

    /**
     * A cell of a big prop besides its master: bumps like that part of it, breaks all of it, passes clicks to it. Where
     * its prop is gone, it is nothing.
     */
    abstract static class PartBlock extends Block implements Part {
        PartBlock(Properties p) {
            super(p);
        }

        @Override
        @SuppressWarnings("deprecation")
        public net.minecraft.world.level.block.RenderShape getRenderShape(BlockState st) {
            return net.minecraft.world.level.block.RenderShape.INVISIBLE;
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState st, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            BlockPos m = master(pos, st);
            BlockState ms = level.getBlockState(m);
            if (!(ms.getBlock() instanceof BigProp big)) return net.minecraft.world.phys.shapes.Shapes.empty();
            return big.cellShape(ms, pos.getX() - m.getX(), pos.getY() - m.getY(), pos.getZ() - m.getZ());
        }

        /** 0.172.0: monsters go through an open door, and not at a shut one. */
        @Override
        @SuppressWarnings("deprecation")
        public boolean isPathfindable(BlockState st, BlockGetter level, BlockPos pos, net.minecraft.world.level.pathfinder.PathComputationType type) {
            BlockPos m = master(pos, st);
            BlockState ms = level.getBlockState(m);
            return ms.getBlock() instanceof CryptDoors.Door ? CryptDoors.way(ms, pos.subtract(m)) : super.isPathfindable(st, level, pos, type);
        }

        @Override
        @SuppressWarnings("deprecation")
        public float getShadeBrightness(BlockState st, BlockGetter level, BlockPos pos) {
            return 1.0F;
        }

        @Override
        public boolean propagatesSkylightDown(BlockState st, BlockGetter level, BlockPos pos) {
            return true;
        }

        @Override
        @SuppressWarnings("deprecation")
        public void onRemove(BlockState st, net.minecraft.world.level.Level level, BlockPos pos, BlockState now, boolean moved) {
            if (!now.is(this) && !level.isClientSide) {
                BlockPos m = master(pos, st);
                if (level.getBlockState(m).getBlock() instanceof BigProp) level.removeBlock(m, false);
            }
            super.onRemove(st, level, pos, now, moved);
        }

        @Override
        @SuppressWarnings("deprecation")
        public net.minecraft.world.InteractionResult use(BlockState st, net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.world.entity.player.Player player,
                                                         net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
            BlockPos m = master(pos, st);
            BlockState ms = level.getBlockState(m);
            if (ms.getBlock() instanceof BigProp) return ms.use(level, player, hand, hit.withPosition(m));
            return net.minecraft.world.InteractionResult.PASS;
        }

        @Override
        public void stepOn(net.minecraft.world.level.Level level, BlockPos pos, BlockState st, Entity e) {
            if (level.getBlockState(master(pos, st)).getBlock() == block("great_ladle")) Foundry.burn(level, pos, e);
            super.stepOn(level, pos, st, e);
        }

        @Override
        public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState st) {
            BlockPos m = master(pos, st);
            return level.getBlockState(m).getBlock().getCloneItemStack(level, m, level.getBlockState(m));
        }
    }

    /** An invisible cell of a big prop, next to its master (the Sunken Garden's and the Foundry's). */
    static final class GardenPart extends PartBlock {
        static final net.minecraft.world.level.block.state.properties.IntegerProperty DX =
                net.minecraft.world.level.block.state.properties.IntegerProperty.create("dx", 0, 2);
        static final net.minecraft.world.level.block.state.properties.IntegerProperty DY =
                net.minecraft.world.level.block.state.properties.IntegerProperty.create("dy", 0, 1);
        static final net.minecraft.world.level.block.state.properties.IntegerProperty DZ =
                net.minecraft.world.level.block.state.properties.IntegerProperty.create("dz", 0, 2);

        GardenPart(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(DX, 1).setValue(DY, 0).setValue(DZ, 1));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(DX, DY, DZ);
        }

        @Override
        public BlockPos master(BlockPos pos, BlockState st) {
            return pos.offset(-(st.getValue(DX) - 1), -st.getValue(DY), -(st.getValue(DZ) - 1));
        }

        /** 0.115.0: a saved build put down turned (Destinations, the workshop) turns where its master is too. */
        @Override
        @SuppressWarnings("deprecation")
        public BlockState rotate(BlockState st, net.minecraft.world.level.block.Rotation rot) {
            BlockPos t = new BlockPos(st.getValue(DX) - 1, 0, st.getValue(DZ) - 1).rotate(rot);
            return st.setValue(DX, t.getX() + 1).setValue(DZ, t.getZ() + 1);
        }
    }

    /** An invisible cell of one of the biggest props (0.71.0): up to three blocks to either side of its master, seven above. */
    static final class WidePart extends PartBlock {
        static final net.minecraft.world.level.block.state.properties.IntegerProperty DX =
                net.minecraft.world.level.block.state.properties.IntegerProperty.create("dx", 0, 6);
        static final net.minecraft.world.level.block.state.properties.IntegerProperty DY =
                net.minecraft.world.level.block.state.properties.IntegerProperty.create("dy", 0, 7);
        static final net.minecraft.world.level.block.state.properties.IntegerProperty DZ =
                net.minecraft.world.level.block.state.properties.IntegerProperty.create("dz", 0, 6);

        WidePart(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(DX, 3).setValue(DY, 0).setValue(DZ, 3));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(DX, DY, DZ);
        }

        @Override
        public BlockPos master(BlockPos pos, BlockState st) {
            return pos.offset(-(st.getValue(DX) - 3), -st.getValue(DY), -(st.getValue(DZ) - 3));
        }

        /** 0.115.0: turned with a saved build, like GardenPart. */
        @Override
        @SuppressWarnings("deprecation")
        public BlockState rotate(BlockState st, net.minecraft.world.level.block.Rotation rot) {
            BlockPos t = new BlockPos(st.getValue(DX) - 3, 0, st.getValue(DZ) - 3).rotate(rot);
            return st.setValue(DX, t.getX() + 3).setValue(DZ, t.getZ() + 3);
        }
    }

    /**
     * A cell of one of the biggest props that carries a slice of its model (0.71.0): a block model can reach only one
     * block past its own cell, so a mausoleum is drawn by its master and a piece or two above it. Turned with its prop.
     */
    static class Piece extends PartBlock {
        /** Its cell, north as drawn. */
        final int[] at;

        Piece(Properties p, int[] at) {
            super(p);
            this.at = at;
            registerDefaultState(stateDefinition.any().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(HorizontalDirectionalBlock.FACING);
        }

        @Override
        @SuppressWarnings("deprecation")
        public net.minecraft.world.level.block.RenderShape getRenderShape(BlockState st) {
            return net.minecraft.world.level.block.RenderShape.MODEL;
        }

        @Override
        public BlockPos master(BlockPos pos, BlockState st) {
            int[] t = turn(at[0], at[1], at[2], st.getValue(HorizontalDirectionalBlock.FACING));
            return pos.offset(-t[0], -t[1], -t[2]);
        }

        /**
         * 0.115.0: a saved build put down turned (Destinations, the workshop) turns its master, which faces like any
         * prop; its pieces turn with it now. Before, they kept facing as saved: drawn askew, and off their column.
         */
        @Override
        @SuppressWarnings("deprecation")
        public BlockState rotate(BlockState st, net.minecraft.world.level.block.Rotation rot) {
            st = st.setValue(HorizontalDirectionalBlock.FACING, rot.rotate(st.getValue(HorizontalDirectionalBlock.FACING)));
            return st.hasProperty(WatchPiece.LOOK) ? st.setValue(WatchPiece.LOOK, rot.rotate(st.getValue(WatchPiece.LOOK))) : st;
        }

        @Override
        public void animateTick(BlockState st, net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.util.RandomSource rng) {
            BlockPos m = master(pos, st);
            if (level.getBlockState(m).getBlock() instanceof BigProp big) ambient(big, level, m, rng);
        }
    }

    /**
     * The scarecrow's head (0.71.0): by day it looks where its body faces; at night it turns to look at the nearest
     * player, now and then. It never moves otherwise.
     */
    static final class WatchPiece extends Piece {
        static final net.minecraft.world.level.block.state.properties.DirectionProperty LOOK =
                net.minecraft.world.level.block.state.properties.DirectionProperty.create("look", Direction.Plane.HORIZONTAL);

        WatchPiece(Properties p, int[] at) {
            super(p, at);
            registerDefaultState(defaultBlockState().setValue(LOOK, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(HorizontalDirectionalBlock.FACING, LOOK);
        }

        @Override
        @SuppressWarnings("deprecation")
        public void onPlace(BlockState st, net.minecraft.world.level.Level level, BlockPos pos, BlockState old, boolean moved) {
            if (!level.isClientSide) level.scheduleTick(pos, this, 20);
        }

        @Override
        @SuppressWarnings("deprecation")
        public void tick(BlockState st, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource rng) {
            Direction look = st.getValue(HorizontalDirectionalBlock.FACING);
            net.minecraft.world.entity.player.Player p = level.getNearestPlayer(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 20, false);
            if (p != null && !level.isDay()) {
                double dx = p.getX() - (pos.getX() + 0.5), dz = p.getZ() - (pos.getZ() + 0.5);
                look = Direction.getNearest(dx, 0, dz);
                if (look.getAxis().isVertical()) look = st.getValue(LOOK);
            }
            if (look != st.getValue(LOOK)) {
                level.setBlock(pos, st.setValue(LOOK, look), 3);
                level.playSound(null, pos, SoundEvents.WOOD_STEP, SoundSource.BLOCKS, 0.4F, 0.5F);
            }
            level.scheduleTick(pos, this, p == null ? 100 : 30 + rng.nextInt(40));
        }
    }

    /**
     * Small sounds about some of the big ones, heard only close by (0.71.0): the grave bell tolls once now and then at
     * night, the gibbet's empty cage creaks, something drips far down the old well.
     */
    static void ambient(Block b, net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.util.RandomSource rng) {
        if (!(b instanceof BigProp big)) return;
        boolean night = !level.dimensionType().hasFixedTime() && (level.getDayTime() % 24000L) > 13000L && (level.getDayTime() % 24000L) < 23000L;
        double x = pos.getX() + 0.5, y = pos.getY() + 1.0, z = pos.getZ() + 0.5;
        switch (big.name) {
            case "grave_bell" -> {
                if (night && rng.nextInt(60) == 0) level.playLocalSound(x, y + 1.5, z, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 0.35F, 0.5F, false);
            }
            case "gibbet" -> {
                if (rng.nextInt(night ? 25 : 80) == 0) level.playLocalSound(x + 1, y + 1.5, z, SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 0.5F, 0.6F, false);
            }
            case "old_well" -> {
                if (rng.nextInt(30) == 0) level.playLocalSound(x, y - 1, z, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.BLOCKS, 0.6F, 0.6F, false);
            }
            case PropMotion.WHEEL -> {
                // Water off the paddles as they come up, and the creak of it.
                boolean ew = level.getBlockState(pos).getValue(HorizontalDirectionalBlock.FACING).getAxis() == Direction.Axis.X;
                for (int i = 0; i < 3; i++) {
                    double side = rng.nextDouble() * 5 - 2.5;
                    level.addParticle(ParticleTypes.SPLASH, x + (ew ? 0 : side), y - 0.8, z + (ew ? side : 0), 0, 0.05, 0);
                    level.addParticle(ParticleTypes.FALLING_WATER, x + (ew ? 0 : side), y + 0.4 + rng.nextDouble(), z + (ew ? side : 0), 0, 0, 0);
                }
                if (rng.nextInt(12) == 0) level.playLocalSound(x, y, z, SoundEvents.WATER_AMBIENT, SoundSource.BLOCKS, 0.35F, 0.9F, false);
                if (rng.nextInt(40) == 0) level.playLocalSound(x, y + 2, z, SoundEvents.WOODEN_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.2F, 0.5F, false);
            }
            default -> {}
        }
    }

    // ---------------------------------------------------------------- breaking one

    /** A player broke a prop: a monster under it, or a small find, or nothing but dust. */
    static void broken(ServerLevel level, BlockPos pos, ServerPlayer p) {
        NbConfig.Settings s = NbConfig.settings;
        double roll = RNG.nextDouble();
        if (level.getBlockState(pos).getBlock() == block("dead_skep") && RNG.nextInt(3) == 0) {
            // It was not quite empty: one bee, and it is cross.
            net.minecraft.world.entity.animal.Bee bee = EntityType.BEE.create(level);
            if (bee != null) {
                bee.moveTo(pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, RNG.nextFloat() * 360F, 0);
                bee.addTag(TAG);
                level.addFreshEntity(bee);
                bee.setRemainingPersistentAngerTime(400);
                bee.setPersistentAngerTarget(p.getUUID());
                bee.setTarget(p);
                level.playSound(null, pos, SoundEvents.BEE_LOOP_AGGRESSIVE, SoundSource.HOSTILE, 1.0F, 1.0F);
            }
        }
        level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.01);
        if (roll < s.propMonsterChance) {
            // On the ground it stood on, once the block is gone.
            level.getServer().execute(() -> monster(level, pos, p));
            return;
        }
        if (roll >= s.propMonsterChance + s.propLootChance && !Wares.spade(p) || s.propLoot == null || s.propLoot.isEmpty()) return;
        int total = 0;
        for (Loot l : s.propLoot) total += Math.max(0, l.weight);
        if (total <= 0) return;
        int pick = RNG.nextInt(total);
        for (Loot l : s.propLoot) {
            pick -= Math.max(0, l.weight);
            if (pick >= 0) continue;
            ItemStack st = OneBlock.stack(l);
            if (!st.isEmpty()) {
                Block.popResource(level, pos, st);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 1.4F);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0);
            }
            return;
        }
    }

    /** What was under it: one of the monsters of the zone it stood in (mobs.json), a plain zombie where the zone has none. */
    private static void monster(ServerLevel level, BlockPos pos, ServerPlayer p) {
        GameState gs = GameState.get(level);
        String zone = Grid.zoneAt(gs, pos.getX(), pos.getY(), pos.getZ());
        int night = gs.round + 1;
        List<MobEntry> pool = new ArrayList<>();
        for (MobEntry e : NbConfig.mobs) {
            if (e == null || e.boss || e.special || e.pack || e.minRound > night || e.zone == null || e.zone.isEmpty()) continue;
            if (e.zone.equalsIgnoreCase(zone)) pool.add(e);
        }
        MobEntry e = pool.isEmpty() ? null : pool.get(RNG.nextInt(pool.size()));
        EntityType<?> type = e == null ? EntityType.ZOMBIE : ForgeRegistries.ENTITY_TYPES.getValue(ResourceLocation.tryParse(e.entity));
        Entity ent = type == null ? null : type.create(level);
        if (!(ent instanceof Mob mob)) {
            if (ent != null) ent.discard();
            return;
        }
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, RNG.nextFloat() * 360F, 0);
        SpawnGroupData group = mob instanceof Zombie ? new Zombie.ZombieGroupData(e != null && e.baby, false) : null;
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, group, null);
        if (e != null && e.nbt != null && !e.nbt.isEmpty()) {
            try {
                CompoundTag full = mob.saveWithoutId(new CompoundTag());
                full.merge(TagParser.parseTag(e.nbt));
                mob.load(full);
            } catch (Exception ex) {
                Nightblock.LOG.warn("Bad mob NBT for {}: {}", e.entity, e.nbt);
            }
        }
        if (e != null && e.name != null && !e.name.isEmpty()) mob.setCustomName(Component.literal(e.name));
        mob.setCanPickUpLoot(false);
        mob.addTag(TAG);
        Structures.sunproof(mob); // it does not burn up the moment it is out, by day
        level.addFreshEntityWithPassengers(mob);
        mob.setTarget(p);
        level.sendParticles(ParticleTypes.SOUL, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 14, 0.3, 0.4, 0.3, 0.02);
        level.playSound(null, pos, SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 1.6F, 0.7F);
        level.playSound(null, pos, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 1.2F, 0.6F);
        p.displayClientMessage(Component.literal("Something was under it!").withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }
}
