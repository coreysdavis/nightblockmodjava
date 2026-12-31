package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.RegistryObject;

import java.util.HashSet;
import java.util.Set;

/**
 * Props with something on them that moves (0.186.0): signs and cages swing, ravens look about, candle flames flicker, the water wheel turns.
 * Which piece does what is MotionList (tools/make_moving_props.py); PropMotionClient draws it. It is only looks: nothing ticks, nothing
 * is saved, and what a prop bumps into does not move.
 */
final class PropMotion {
    private PropMotion() {}

    static final String WHEEL = "water_wheel";
    private static final Set<String> MOVING = new HashSet<>();

    static {
        for (Object[] r : MotionList.ALL) MOVING.add((String) r[0]);
    }

    static boolean moves(String prop) {
        return MOVING.contains(prop);
    }

    /** A prop that has a Tile. */
    interface Moving extends EntityBlock {
        @Override
        default BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
            return new Tile(pos, st);
        }
    }

    static final class Small extends Props.PropBlock implements Moving {
        Small(Properties p, float[] box) {
            super(p, box);
        }
    }

    static final class Big extends Props.BigProp implements Moving {
        Big(Properties p, int[][] cells, float[][] boxes, int[][] pieces, String name) {
            super(p, cells, boxes, pieces, name);
        }
    }

    /** Touch the class so its block entity type is registered (with ZoneGate's). */
    static void init() {}

    static final RegistryObject<BlockEntityType<Tile>> TILE = ZoneGate.TILES.register("moving_prop", () ->
            BlockEntityType.Builder.of(Tile::new, Props.ALL.values().stream().map(RegistryObject::get).filter(b -> b instanceof Moving).toArray(Block[]::new)).build(null));

    static final class Tile extends BlockEntity {
        /** Where in its swing it starts, so that no two of a kind keep time. */
        final float phase;

        Tile(BlockPos pos, BlockState st) {
            super(TILE.get(), pos, st);
            phase = (float) ((pos.asLong() * 0x9E3779B97F4A7C15L >>> 40) / (double) (1 << 24)) * 100;
        }

        @Override
        public AABB getRenderBoundingBox() {
            return getBlockState().getBlock() instanceof Props.BigProp ? new AABB(worldPosition).inflate(3, 0, 3).expandTowards(0, 7, 0) : new AABB(worldPosition).inflate(0.5);
        }
    }

    /** The wheel: seven blocks across and as high, one thick; what turns is drawn by the Tile. */
    static Object[] wheel() {
        java.util.List<int[]> cells = new java.util.ArrayList<>();
        for (int x = -3; x <= 3; x++) for (int y = 0; y <= 6; y++) if ((x != 0 || y != 0) && Math.abs(x) + Math.abs(y - 3) <= 5) cells.add(new int[]{x, y, 0});
        return new Object[]{WHEEL, 0, cells.toArray(new int[0][]), new float[][]{{-14, 2, 1, 30, 110, 15}, {-30, 14, 1, 46, 98, 15}, {-46, 34, 1, 62, 78, 15}}};
    }
}
