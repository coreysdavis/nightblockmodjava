package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * The gates to the zones as models (0.100.0; walls of blocks and iron bars before): wrought iron for the Cemetery, green
 * copper under a bough for the Sunken Garden, riveted steel for the Foundry, and a plain one for a zone somebody adds.
 * Five blocks wide and five high, each block one cell of it (tools/make_gates.py); the block at the foot of the middle
 * holds the two leaves and the lock, which ZoneGateRenderer draws: the lock drops and they swing open into the zone.
 * What a gate means (keys, which zone) is Grid's business.
 */
final class ZoneGate {
    enum Style implements StringRepresentable {
        PLAIN, CEMETERY, GARDEN, FOUNDRY, ROAD, CRYPT;

        /** By the zone's name, as the map picks its colours. */
        static Style of(String zone) {
            String n = zone == null ? "" : zone.toLowerCase(Locale.ROOT);
            return n.contains("cemetery") ? CEMETERY : n.contains("garden") ? GARDEN : n.contains("foundry") ? FOUNDRY : n.contains("road") ? ROAD : n.contains("crypt") ? CRYPT : PLAIN;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    static final EnumProperty<Style> STYLE = EnumProperty.create("style", Style.class);
    /** The way into the zone. */
    static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    static final IntegerProperty COL = IntegerProperty.create("col", 0, 4), ROW = IntegerProperty.create("row", 0, 4);

    static final DeferredRegister<BlockEntityType<?>> TILES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Nightblock.MODID);
    static final RegistryObject<Block> BLOCK = ModContent.BLOCKS.register("zone_gate", () -> new GateBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion().pushReaction(PushReaction.BLOCK)
            .isValidSpawn((s, l, p, t) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)
            .lightLevel(s -> s.getValue(COL) % 4 == 0 && s.getValue(ROW) == (s.getValue(STYLE) == Style.FOUNDRY ? 1 : 3) ? 11 : 0)));
    static final RegistryObject<BlockEntityType<Leaves>> TILE = TILES.register("zone_gate", () -> BlockEntityType.Builder.of(Leaves::new, BLOCK.get()).build(null));

    private ZoneGate() {
    }

    static void init() {
    }

    // ---------------------------------------------------------------- building and opening

    private static BlockPos cell(BlockPos foot, Direction into, int col, int row) {
        return foot.relative(into.getCounterClockWise(), col - 2).above(row);
    }

    /** Puts a gate up: foot is the lowest block in the middle of the way, "into" the side the zone lies on. */
    static void build(ServerLevel level, BlockPos foot, Direction into, Style style, boolean open) {
        BlockState st = BLOCK.get().defaultBlockState().setValue(STYLE, style).setValue(FACING, into).setValue(OPEN, open);
        for (int c = 0; c < 5; c++) for (int r = 0; r < 5; r++) level.setBlock(cell(foot, into, c, r), st.setValue(COL, c).setValue(ROW, r), 2);
    }

    /** A gate from before 0.100.0 (deepslate pillars, iron bars, soul lanterns) becomes a model, if it is still whole. */
    static void renew(ServerLevel level, BlockPos foot, Direction into, Style style, boolean open) {
        for (int c = 0; c <= 4; c += 4) for (int r = 0; r < 3; r++) if (!level.getBlockState(cell(foot, into, c, r)).is(Blocks.DEEPSLATE_BRICKS)) return;
        build(level, foot, into, style, open);
    }

    static void open(ServerLevel level, BlockPos foot, Direction into) {
        for (int c = 0; c < 5; c++) for (int r = 0; r < 5; r++) {
            BlockPos p = cell(foot, into, c, r);
            BlockState st = level.getBlockState(p);
            if (st.is(BLOCK.get())) level.setBlock(p, st.setValue(OPEN, true), 3);
            else if (st.is(Blocks.IRON_BARS)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        }
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, foot.getX() + 0.5, foot.getY() + 1.5, foot.getZ() + 0.5, 30, 1.2, 1.2, 1.2, 0.02);
        level.playSound(null, foot, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 1.5F, 0.7F);
    }

    // ---------------------------------------------------------------- the block

    static class GateBlock extends Block implements EntityBlock {
        /** By row and column (posts, leaves, lintel), for a gate across x and one across z. */
        private static final VoxelShape POST = box(1, 0, 1, 15, 16, 15), LEAF_X = box(0, 0, 5, 16, 16, 11), LEAF_Z = box(5, 0, 0, 11, 16, 16),
                LINTEL_X = box(0, 1, 3, 16, 14, 13), LINTEL_Z = box(3, 1, 0, 13, 14, 16);

        GateBlock(BlockBehaviour.Properties props) {
            super(props);
            registerDefaultState(stateDefinition.any().setValue(STYLE, Style.PLAIN).setValue(FACING, Direction.SOUTH).setValue(OPEN, false).setValue(COL, 2).setValue(ROW, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(STYLE, FACING, OPEN, COL, ROW);
        }

        @Override
        public VoxelShape getShape(BlockState st, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            boolean x = st.getValue(FACING).getAxis() == Direction.Axis.Z;
            int row = st.getValue(ROW);
            if (st.getValue(COL) % 4 == 0) return POST;
            if (row == 4) return Shapes.empty();
            if (row == 3) return x ? LINTEL_X : LINTEL_Z;
            return st.getValue(OPEN) ? Shapes.empty() : x ? LEAF_X : LEAF_Z;
        }

        @Override
        public float getShadeBrightness(BlockState st, BlockGetter level, BlockPos pos) {
            return 1.0F;
        }

        @Override
        public boolean propagatesSkylightDown(BlockState st, BlockGetter level, BlockPos pos) {
            return true;
        }

        @Override
        public boolean isPathfindable(BlockState st, BlockGetter level, BlockPos pos, PathComputationType type) {
            return st.getValue(COL) % 4 != 0 && st.getValue(ROW) < 3 && st.getValue(OPEN);
        }

        /** Smoke from the Foundry's stacks, a falling petal from the Garden's bough. */
        @Override
        public void animateTick(BlockState st, Level level, BlockPos pos, RandomSource rng) {
            if (st.getValue(ROW) != 4) return;
            boolean post = st.getValue(COL) % 4 == 0;
            if (st.getValue(STYLE) == Style.FOUNDRY && post)
                level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 0, 0.04, 0);
            if (st.getValue(STYLE) == Style.GARDEN && !post && rng.nextInt(3) == 0)
                level.addParticle(ParticleTypes.CHERRY_LEAVES, pos.getX() + rng.nextDouble(), pos.getY() - 0.8, pos.getZ() + rng.nextDouble(), 0, 0, 0);
        }

        @Nullable
        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
            return st.getValue(COL) == 2 && st.getValue(ROW) == 0 ? new Leaves(pos, st) : null;
        }

        @Nullable
        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState st, BlockEntityType<T> type) {
            return level.isClientSide && type == TILE.get() ? (l, p, s, be) -> ((Leaves) be).tick() : null;
        }
    }

    /** The leaves: how far they stand open, worked out by each client. Nothing is saved. */
    static class Leaves extends BlockEntity {
        static final int TIME = 50;
        /** Ticks since it began to open (-1: not looked at yet). */
        private int since = -1;

        Leaves(BlockPos pos, BlockState st) {
            super(TILE.get(), pos, st);
        }

        void tick() {
            boolean open = getBlockState().getValue(OPEN);
            // Open when it came into view: it does not swing again.
            if (since < 0) since = open ? TIME : 0;
            else if (!open) since = 0;
            else if (since < TIME) since++;
        }

        /** Ticks into the opening, 0 shut. */
        float since(float partial) {
            if (since < 0) return getBlockState().getValue(OPEN) ? TIME : 0;
            return since == 0 || since == TIME ? since : since + partial;
        }

        @Override
        public AABB getRenderBoundingBox() {
            return new AABB(worldPosition).inflate(3, 0, 3).expandTowards(0, 4, 0);
        }
    }
}
