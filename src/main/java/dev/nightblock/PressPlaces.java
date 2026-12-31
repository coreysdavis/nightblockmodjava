package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.RailShape;

/**
 * What stands round each Cartridge Press, so that it belongs where it is (0.186.0). Named by the "setting" of a press marker in
 * a destination's map; the Crypt's is put up by Dungeon. A press marker without one gets the bare machine, as before.
 * Everything is placed over what the map drew, so it comes the same in a place's ruined build.
 *
 * Frame: the press's middle block is (0,0,0); x to the right as the press faces, y up, f the way it faces. It fills
 * x -1..1, f -1..1, y 0..3. You stand at f 2 to use it.
 */
final class PressPlaces {
    private PressPlaces() {}

    private static final class P {
        final ServerLevel level;
        final BlockPos s;
        final Direction F, R;

        P(ServerLevel level, BlockPos s, Direction f) {
            this.level = level;
            this.s = s;
            F = f;
            R = f.getClockWise();
        }

        BlockPos at(int x, int y, int f) {
            return s.relative(R, x).relative(F, f).above(y);
        }

        void set(int x, int y, int f, BlockState st) {
            level.setBlock(at(x, y, f), st, 3);
        }

        void set(int x, int y, int f, Block b) {
            set(x, y, f, b.defaultBlockState());
        }

        void fill(int x0, int y0, int f0, int x1, int y1, int f1, Block b) {
            for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int f = f0; f <= f1; f++) set(x, y, f, b);
        }

        void prop(String name, int x, int y, int f, Direction facing) {
            BlockState st = Props.state(name, facing);
            if (st != null) set(x, y, f, st);
        }

        BlockState stair(Block b, Direction facing, boolean top) {
            return b.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
        }

        BlockState along(Block b, Direction way) {
            return b.defaultBlockState().setValue(RotatedPillarBlock.AXIS, way.getAxis());
        }

        /** Walls, fences and bars set down one by one are bare posts: join each to what stands beside it. */
        void join(int x0, int y0, int f0, int x1, int y1, int f1) {
            for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int f = f0; f <= f1; f++) {
                BlockPos q = at(x, y, f);
                BlockState st = level.getBlockState(q);
                if (!st.isAir()) level.setBlock(q, Block.updateFromNeighbourShapes(st, level, q), 2 | 16);
            }
        }
    }

    /** Puts the setting up. Call it before Press.build, then guard() after it. */
    static void build(ServerLevel level, BlockPos at, Direction f, String setting) {
        P p = new P(level, at, f);
        switch (setting) {
            case "casting_line" -> castingLine(p);
            case "side_chapel" -> sideChapel(p);
            case "water_wheel" -> waterWheel(p);
            default -> {}
        }
    }

    /** Keeps the setting whole, as the press itself is kept. */
    static void guard(ServerLevel level, BlockPos at, Direction f, String setting, String place) {
        int[] b = switch (setting) {                                                       // x, y and f, from and to
            case "casting_line" -> new int[]{-2, -1, -2, 4, 5, 2};
            case "side_chapel" -> new int[]{-3, -1, -2, 3, 8, 3};
            case "water_wheel" -> new int[]{-3, -1, -4, 3, 6, 2};
            default -> null;
        };
        if (b == null) return;
        P p = new P(level, at, f);
        Areas.addRun(level.getServer(), place + " press setting", p.at(b[0], b[1], b[2]), p.at(b[3], b[4], b[5]));
    }

    /**
     * The Casting Hall's: the end of the line. The great ladle on its right tips into a channel that runs, still glowing, to
     * the press; the crane's legs frame it from the front, and rails carry what it makes away to the rail bed.
     */
    private static void castingLine(P p) {
        Block brick = Blocks.POLISHED_BLACKSTONE_BRICKS;
        p.fill(-2, -1, -1, 2, -1, 2, brick);
        for (int x = -2; x <= 2; x += 4) for (int f = -1; f <= 2; f += 3) p.set(x, -1, f, Blocks.CHISELED_POLISHED_BLACKSTONE);
        // The wall behind it, whole again and higher in the middle, whatever fell down either side.
        p.fill(-2, 0, -2, 2, 4, -2, brick);
        p.fill(-1, 0, -2, 1, 3, -2, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS);
        p.fill(-1, 5, -2, 1, 5, -2, brick);
        p.set(0, 4, -2, Blocks.CHISELED_POLISHED_BLACKSTONE);
        p.set(-2, 5, -2, p.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, p.R, false));
        p.set(2, 5, -2, p.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, p.R.getOpposite(), false));
        // The channel from the ladle, sunk in the floor between two kerbs.
        BlockState kerb = Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState();
        for (int x = 2; x <= 4; x++) {
            p.set(x, -1, 0, Blocks.SHROOMLIGHT);
            p.set(x, 0, 0, Blocks.AIR);
            p.set(x, 0, 1, kerb);
            p.set(x, 0, -1, kerb);
        }
        // Rails to the rail bed, under the crane.
        BlockState rail = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, p.F.getAxis() == Direction.Axis.Z ? RailShape.NORTH_SOUTH : RailShape.EAST_WEST);
        for (int f = 2; f <= 5; f++) if (f == 2 || p.level.getBlockState(p.at(0, 0, f)).isAir()) p.set(0, 0, f, rail);
        p.prop("cage_lamp", -2, 0, 1, p.F);
    }

    /**
     * The Chapel of Rest's: a side chapel of its own. The breach in the nave's wall is a proper arch now, and through it, against
     * a gold window, stands the press where a saint should.
     */
    private static void sideChapel(P p) {
        Block brick = Blocks.DEEPSLATE_BRICKS, tile = Blocks.DEEPSLATE_TILES;
        p.fill(-2, -1, -2, 2, -1, 3, tile);
        p.fill(0, -1, 2, 0, -1, 3, Blocks.YELLOW_TERRACOTTA);
        p.fill(-1, 0, 2, 1, 3, 4, Blocks.AIR);                                             // the way in from the nave
        p.fill(0, 0, 5, 0, 1, 5, Blocks.AIR);                                              // and the stub of the pew that was there
        // Three walls, and the arch in the nave's, five high so that the window shows over the press.
        p.fill(-2, 0, -2, 2, 7, -2, brick);
        for (int x = -2; x <= 2; x += 4) {
            p.fill(x, 0, -1, x, 5, 2, brick);
            for (int f = -1; f <= 2; f++) p.set(x, 6, f, Blocks.DEEPSLATE_BRICK_WALL);        // a parapet where its roof was
        }
        for (int x = -3; x <= 3; x++) for (int y = 0; y <= 6; y++) if (Math.abs(x) > 1 || y > 4) p.set(x, y, 3, Math.abs(x) == 2 && y < 5 ? Blocks.POLISHED_DEEPSLATE : brick);
        p.set(-1, 4, 3, p.stair(Blocks.DEEPSLATE_BRICK_STAIRS, p.R.getOpposite(), true));
        p.set(1, 4, 3, p.stair(Blocks.DEEPSLATE_BRICK_STAIRS, p.R, true));
        p.set(0, 5, 3, Blocks.CHISELED_DEEPSLATE);                                         // the keystone
        p.fill(-1, 7, 3, 1, 7, 3, brick);
        p.set(0, 8, 3, Blocks.DEEPSLATE_BRICK_WALL);
        // The window over the press, pointed at the top.
        p.fill(-1, 3, -2, 1, 6, -2, Blocks.YELLOW_STAINED_GLASS);
        p.set(0, 7, -2, Blocks.YELLOW_STAINED_GLASS);
        p.set(0, 8, -2, brick);
        p.set(-2, 7, -2, p.stair(Blocks.DEEPSLATE_BRICK_STAIRS, p.R, false));
        p.set(2, 7, -2, p.stair(Blocks.DEEPSLATE_BRICK_STAIRS, p.R.getOpposite(), false));
        p.fill(-1, 4, -1, 1, 8, 2, Blocks.AIR);
        p.join(-2, 6, -1, 2, 6, 2);
        for (int x = -2; x <= 2; x += 4) p.prop("votive_candles", x, 0, 4, p.F);
    }

    /** The Pump House's: the garden's overflow turns a great wheel, and the wheel turns the press in front of it. */
    private static void waterWheel(P p) {
        for (int x = -2; x <= 2; x++) for (int f = -2; f <= 2; f++) {
            p.set(x, -1, f, Math.floorMod(x * 7 + f * 3, 5) == 0 ? Blocks.MOSS_BLOCK : Math.abs(x) == 2 || f == 2 ? Blocks.MOSSY_COBBLESTONE : Blocks.MOSSY_STONE_BRICKS);
            for (int y = 0; y <= 6; y++) p.set(x, y, f, Blocks.AIR);
        }
        // The wheel, seven high, on edge in the channel: a rim, four spokes and the hub.
        for (int x = -3; x <= 3; x++) for (int y = 0; y <= 6; y++) {
            int a = Math.abs(x), b = Math.abs(y - 3);
            Block w = a + b > 4 ? Blocks.AIR : a == 3 || b == 3 || a == 2 && b == 2 ? (a == 0 || b == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS)
                    : a == 0 || b == 0 ? Blocks.DARK_OAK_FENCE : Blocks.AIR;
            if (w != Blocks.AIR || y > 0) p.set(x, y, -3, w);
        }
        // Its axle: through a pier on the far bank and one behind the press, and into the press's head.
        for (int f = -4; f <= -2; f++) {
            if (f != -3) p.fill(0, 0, f, 0, 2, f, Blocks.MOSSY_COBBLESTONE);
            p.set(0, 3, f, p.along(Blocks.STRIPPED_DARK_OAK_LOG, p.F));
        }
        p.join(-3, 0, -3, 3, 6, -3);
        // Two lantern posts say where to stand.
        for (int x = -2; x <= 2; x += 4) {
            p.set(x, 0, 2, Blocks.MOSSY_COBBLESTONE_WALL);
            p.set(x, 1, 2, Blocks.LANTERN);
        }
    }

    /**
     * The Crypt's: a shrine of bones. The room is six wide and the press three, so it is walled in on both sides (wide: the side,
     * -1 or 1, that has two places over); shelves of skulls face the door, and a worn copper aisle leads in from the passage.
     */
    static void boneShrine(ServerLevel level, BlockPos at, Direction out, int wide, String place) {
        P p = new P(level, at, out);
        for (int side = -1; side <= 1; side += 2) for (int k = 2; k <= (side == wide ? 3 : 2); k++) {
            p.fill(side * k, 0, -1, side * k, 3, 0, CryptBlocks.STONE.get());
            for (int y = 0; y <= 3; y++) {
                if (k == 2 && (y == 0 || y == 3)) p.set(side * k, y, 1, y == 0 ? CryptBlocks.CARVED.get() : CryptBlocks.TRIM.get());
                else p.prop("ossuary_niche", side * k, y, 1, out);
            }
        }
        // The aisle: it starts green by the passage and is worn bright where people stood to use the press.
        Block[] worn = {Blocks.CUT_COPPER, Blocks.EXPOSED_CUT_COPPER, Blocks.WEATHERED_CUT_COPPER, Blocks.OXIDIZED_CUT_COPPER};
        for (int f = 2; f <= 7; f++) {
            Block b = worn[Math.min(3, (f - 2) / 2 + (f > 2 ? 1 : 0))];
            p.set(0, -1, f, b);
            if (f <= 3) for (int x = -1; x <= 1; x += 2) p.set(x, -1, f, b);
        }
        BlockState candles = Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true);
        p.set(-2, 0, 2, candles);
        p.set(2, 0, 2, candles);
        p.prop("bone_urn", wide * 3, 0, 2, out);
        p.prop("bone_urn", wide * 3, 0, 4, out);
        Areas.addRun(level.getServer(), place + " press setting", p.at(-2 - (wide < 0 ? 1 : 0), 0, -1), p.at(2 + (wide > 0 ? 1 : 0), 3, 1));
    }
}
