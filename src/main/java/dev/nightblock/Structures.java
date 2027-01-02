package dev.nightblock;

import net.minecraft.world.item.Items;
import dev.nightblock.GameState.Structure;
import dev.nightblock.NbConfig.Loot;
import dev.nightblock.NbConfig.StructureDef;
import dev.nightblock.NbConfig.ZoneDef;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A zone's structure: a building that takes a whole cell of the map and hides a vault. Whoever gets into the vault
 * wakes its guardian; when the guardian and its guards are gone, the team has a key (or, with no gate left, stars).
 *
 * Every kind stands on the same foundation with the same vault under its main building, and a ladder from the vault up
 * to a hatch in the floor. They differ in what stands on top and in how the hatch is found:
 *   keep        a ruined curtain wall and a tower; the hatch is a cracked brick to dig through
 *   chapel      a chapel with a belfry beside it; ringing the bell opens the hatch
 *   glasshouse  a broken glasshouse full of plants; the hatch is an open hole under the big azalea
 *   foundry     a furnace hall with a chimney; three levers (yard, hall, roof) open the hatch
 * Digging into the vault always works too: nothing here is protected.
 *
 * Also here: source blocks (they grow back like the home block, first phase only), one in each structure's yard and
 * one at the entrance of every zone behind a gate, so that building blocks can be had far from home.
 *
 * Places are given as (a, b, h): a towards the entrance, b to its right, h up from the yard floor.
 */
final class Structures {
    private Structures() {}

    static final String TAG = "nightblock_structure";
    static final String OF = "nightblock_structure_of";
    static final String LABEL_TAG = "nightblock_structure_label";
    /** Half the width of the foundation. */
    static final int HALF = 8;
    private static final Direction[] DIR = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    private static final Block[] STONE = {Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS,
            Blocks.MOSSY_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.COBBLESTONE};
    /** The walls of the structure being built: the paving of its zone. */
    private static Block[] WALL = STONE;
    /** Where the guards turn up, in the yard in front of the main building: clear in every kind. */
    private static final int[][] YARD = {{5, 0}, {4, 2}, {4, -2}, {6, -2}, {6, 2}, {7, 0}, {3, -6}, {3, 0}};
    private static final Block[] VAULT = {Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS,
            Blocks.DEEPSLATE_TILES};

    static StructureDef def(String name) {
        for (ZoneDef z : NbConfig.zones) {
            if (z == null) continue;
            if (z.structure != null && name.equals(z.structure.name)) return z.structure;
            if (z.second != null && name.equals(z.second.name)) return z.second;
        }
        return null;
    }

    static String kind(StructureDef sd) {
        String k = sd == null || sd.kind == null ? "" : sd.kind.toLowerCase(java.util.Locale.ROOT);
        return k.equals("chapel") || k.equals("glasshouse") || k.equals("foundry") || k.equals("crypt") ? k : "keep";
    }

    static String kind(Structure s) {
        return kind(def(s.name));
    }

    static Structure byName(GameState gs, String name) {
        for (Structure s : gs.structures) if (s.name.equals(name)) return s;
        return null;
    }

    /** The world position of (a, b, h) in a structure centred on c whose entrance faces that side. */
    static BlockPos at(BlockPos c, int side, int a, int b, int h) {
        int px = side % 2 == 0 ? 1 : 0, pz = 1 - px;
        return c.offset(Grid.DX[side] * a + px * b, h, Grid.DZ[side] * a + pz * b);
    }

    private static BlockPos at(Structure s, int a, int b, int h) {
        return at(s.center, s.side, a, b, h);
    }

    /** True when the space the structure needs is all but empty (a stray block or two of a player's bridge does not count). */
    static boolean clear(ServerLevel level, BlockPos c) {
        int solid = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = -HALF; x <= HALF; x++) for (int z = -HALF; z <= HALF; z++) for (int y = -6; y <= 13; y++) {
            m.set(c.getX() + x, c.getY() + y, c.getZ() + z);
            if (!level.getBlockState(m).isAir() && ++solid > 12) return false;
        }
        return true;
    }

    // ---------------------------------------------------------------- building

    /** Builds it with the middle of its yard floor at c and its entrance facing that side, and records it. */
    static Structure build(ServerLevel level, GameState gs, StructureDef sd, String zone, BlockPos c, int side, Random rng) {
        ZoneDef z = NbConfig.zone(zone);
        Block[] paving = blocks(z == null ? null : z.paving, new Block[]{Blocks.STONE_BRICKS});
        Block[] verge = blocks(z == null ? null : z.verge, new Block[]{Blocks.GRASS_BLOCK});
        Block[] rock = blocks(z == null ? null : z.rock, new Block[]{Blocks.STONE});
        WALL = blocks(z == null ? null : z.paving, STONE);
        String kind = kind(sd);
        // 0.140.0: the guardian's arena, if it has one (0.141.0: in the guardians' realm, down a stair from the vault; Arena).
        int slot = Arena.wants(sd) && gs == GameState.get(level.getServer()) ? Arena.place(level, gs, c, side) : -1;
        boolean arena = slot >= 0;
        switch (kind) {
            case "chapel" -> {
                foundation(level, c, side, paving, verge, rock, 2, 3, Blocks.POLISHED_ANDESITE, rng);
                vault(level, c, side, rng);
                chapel(level, c, side, rng);
            }
            case "glasshouse" -> {
                foundation(level, c, side, paving, verge, rock, 2, 4, Blocks.MOSS_BLOCK, rng);
                vault(level, c, side, rng);
                glasshouse(level, c, side, rng);
            }
            case "foundry" -> {
                foundation(level, c, side, paving, verge, rock, 2, 4, Blocks.SMOOTH_STONE, rng);
                vault(level, c, side, rng);
                foundry(level, c, side, rng);
            }
            case "crypt" -> {
                foundation(level, c, side, paving, verge, rock, 2, 4, Blocks.POLISHED_ANDESITE, rng);
                vault(level, c, side, rng);
                crypt(level, c, side, rng);
            }
            default -> {
                foundation(level, c, side, paving, verge, rock, 0, 3, Blocks.STONE_BRICKS, rng);
                vault(level, c, side, rng);
                keep(level, c, side, rng);
            }
        }
        weeds(level, c, side, rng);

        chest(level, at(c, side, kind.equals("crypt") ? 1 : -1, -2, 1), sd.chestLoot);   // the crypt's screen stands at -1
        if (!arena) vault(level, at(c, side, -6, 0, -3), sd.vaultLoot);   // with an arena, the prize is won there
        // 0.40.0: an Eclipse Nexus beside the vault chest, facing the room.
        if (NbConfig.settings.wonderEngineInVaults) Machines.put(level, at(c, side, -6, 2, -3), ModContent.WONDER_ENGINE.get(), DIR[side]);

        Structure s = new Structure();
        s.name = sd.name;
        s.zone = zone;
        s.center = c;
        s.side = side;
        if (arena) Arena.record(s, sd.arena, slot);
        gs.structures.add(s);
        if (arena) Arena.build(level, s);
        // 0.179.0: one the Coil ate after its guardian was beaten comes back beaten, its way down open, with no second fight or key.
        if (gs.beaten.contains(s.name)) {
            s.state = 2;
            s.opened = true;
            if (kind.equals("crypt")) openBars(level, s);
            else if (arena) openHatch(level, s);
        }
        if (sd.sourceBlock && NbConfig.settings.sourceBlocks) source(level, gs, at(c, side, 4, -5, 1));
        label(level, at(c, side, -3, 0, kind.equals("keep") ? 14 : 11), sd.name, ChatFormatting.GOLD, true, LABEL_TAG);
        gs.setDirty();
        level.playSound(null, c, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 3.0F, 0.4F);
        level.sendParticles(ParticleTypes.CLOUD, c.getX() + 0.5, c.getY() + 2, c.getZ() + 0.5, 160, HALF, 2, HALF, 0.02);
        return s;
    }

    static Block[] blocks(List<String> ids, Block[] def) {
        List<Block> out = new ArrayList<>();
        if (ids != null) for (String id : ids) {
            ResourceLocation rl = id == null ? null : ResourceLocation.tryParse(id);
            if (rl != null && ForgeRegistries.BLOCKS.containsKey(rl)) out.add(ForgeRegistries.BLOCKS.getValue(rl));
        }
        return out.isEmpty() ? def : out.toArray(new Block[0]);
    }

    private static Block pick(Block[] from, Random rng) {
        return from[rng.nextInt(from.length)];
    }

    private static void put(ServerLevel level, BlockPos c, int side, int a, int b, int h, Block blk) {
        level.setBlock(at(c, side, a, b, h), blk.defaultBlockState(), 2);
    }

    private static void put(ServerLevel level, BlockPos c, int side, int a, int b, int h, BlockState st) {
        level.setBlock(at(c, side, a, b, h), st, 2);
    }

    /**
     * The ground every kind stands on: deep under the main building and the vault, thinner and ragged towards the rim.
     * The main building covers a from -6 to a1 and b from -bw to bw, and has that floor.
     */
    private static void foundation(ServerLevel level, BlockPos c, int side, Block[] paving, Block[] verge, Block[] rock, int a1, int bw, Block floor, Random rng) {
        for (int a = -HALF; a <= HALF; a++) for (int b = -HALF; b <= HALF; b++) {
            boolean rim = Math.abs(a) == HALF || Math.abs(b) == HALF;
            boolean deep = a >= -7 && a <= 2 && Math.abs(b) <= 4;
            boolean inside = a >= -6 && a <= a1 && Math.abs(b) <= bw;
            int depth = deep ? 6 : rim ? 2 + rng.nextInt(2) : 3 + rng.nextInt(3);
            for (int layer = 0; layer < depth; layer++) {
                Block blk = layer == 0 ? (inside ? floor : rng.nextInt(4) == 0 ? pick(verge, rng) : pick(paving, rng))
                        : layer == 1 && !deep && rng.nextInt(3) == 0 ? Blocks.DIRT : pick(rock, rng);
                level.setBlock(at(c, side, a, b, -layer), blk.defaultBlockState(), 2);
            }
            if (!deep && rng.nextInt(10) == 0) level.setBlock(at(c, side, a, b, -depth), Blocks.HANGING_ROOTS.defaultBlockState(), 2);
        }
    }

    /** The vault: a lined room under the main building. Its ceiling is the floor above; a ladder climbs to the hatch at (-3, 2). */
    private static void vault(ServerLevel level, BlockPos c, int side, Random rng) {
        for (int a = -7; a <= 2; a++) for (int b = -4; b <= 4; b++) {
            boolean shell = a == -7 || a == 2 || Math.abs(b) == 4;
            level.setBlock(at(c, side, a, b, -4), (shell ? pick(VAULT, rng) : Blocks.DEEPSLATE_TILES).defaultBlockState(), 2);
            for (int h = -3; h <= -1; h++) {
                level.setBlock(at(c, side, a, b, h), shell ? pick(VAULT, rng).defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
            }
        }
        Direction left = side % 2 == 0 ? Direction.WEST : Direction.NORTH;
        for (int h = -3; h <= -1; h++) {
            level.setBlock(at(c, side, -3, 3, h), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2);
            level.setBlock(at(c, side, -3, 2, h), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, left), 2);
        }
        for (int[] p : new int[][]{{-6, -3}, {-6, 3}, {1, -3}, {1, 3}}) {
            level.setBlock(at(c, side, p[0], p[1], -3), Blocks.SOUL_LANTERN.defaultBlockState(), 2);
        }
        for (int[] p : new int[][]{{-5, -3}, {0, 3}, {1, -1}}) level.setBlock(at(c, side, p[0], p[1], -1), Blocks.COBWEB.defaultBlockState(), 2);
        level.setBlock(at(c, side, -5, 1, -3), Blocks.RAW_GOLD_BLOCK.defaultBlockState(), 2);
        level.setBlock(at(c, side, -6, -1, -3), Blocks.RAW_GOLD_BLOCK.defaultBlockState(), 2);
    }

    /** Grass and ferns wherever the ground is green. */
    private static void weeds(ServerLevel level, BlockPos c, int side, Random rng) {
        for (int i = 0; i < 14; i++) {
            BlockPos p = at(c, side, -7 + rng.nextInt(15), -7 + rng.nextInt(15), 1);
            BlockState below = level.getBlockState(p.below());
            if (level.getBlockState(p).isAir() && (below.is(Blocks.GRASS_BLOCK) || below.is(Blocks.MOSS_BLOCK) || below.is(Blocks.PODZOL))) {
                level.setBlock(p, (rng.nextInt(3) == 0 ? Blocks.FERN : Blocks.GRASS).defaultBlockState(), 2);
            }
        }
    }

    /** A low wall or hedge round the yard, with posts and lamps at the corners and beside the way in. */
    private static void fence(ServerLevel level, BlockPos c, int side, Block[] of, Block lamp, double gaps, Random rng) {
        for (int a = -HALF; a <= HALF; a++) for (int b = -HALF; b <= HALF; b++) {
            if (Math.abs(a) != HALF && Math.abs(b) != HALF) continue;
            boolean post = (Math.abs(a) == HALF && Math.abs(b) == HALF) || (a == HALF && Math.abs(b) == 2);
            if (a == HALF && Math.abs(b) <= 1) continue;
            if (post) {
                for (int h = 1; h <= 2; h++) put(level, c, side, a, b, h, pick(WALL, rng));
                BlockState l = lamp.defaultBlockState();
                put(level, c, side, a, b, 3, l.hasProperty(LanternBlock.HANGING) ? l.setValue(LanternBlock.HANGING, false) : l);
            } else if (rng.nextDouble() >= gaps) {
                BlockState st = pick(of, rng).defaultBlockState();
                put(level, c, side, a, b, 1, st.hasProperty(LeavesBlock.PERSISTENT) ? st.setValue(LeavesBlock.PERSISTENT, true) : st);
            }
        }
    }

    private static void keep(ServerLevel level, BlockPos c, int side, Random rng) {
        // The curtain wall: battlements, a gateway in front, corner posts with lanterns, and stretches that have fallen.
        int breachSide = 1 + rng.nextInt(3), breachAt = -4 + rng.nextInt(9);
        for (int a = -HALF; a <= HALF; a++) for (int b = -HALF; b <= HALF; b++) {
            if (Math.abs(a) != HALF && Math.abs(b) != HALF) continue;
            boolean corner = Math.abs(a) == HALF && Math.abs(b) == HALF;
            boolean gateway = a == HALF && Math.abs(b) <= 1, jamb = a == HALF && Math.abs(b) == 2;
            int wallSide = a == HALF ? 0 : b == HALF ? 1 : a == -HALF ? 2 : 3, along = wallSide % 2 == 0 ? b : a;
            int height = corner ? 5 : jamb ? 4 : 3 + ((a + b) & 1);
            if (!corner && !jamb && !gateway) {
                if (wallSide == breachSide && Math.abs(along - breachAt) <= 1) height = rng.nextInt(2);
                else if (rng.nextInt(8) == 0) height = 1 + rng.nextInt(2);
            }
            for (int h = 1; h <= height; h++) {
                if (gateway && h <= 3) continue;
                level.setBlock(at(c, side, a, b, h), pick(WALL, rng).defaultBlockState(), 2);
            }
            if (corner || jamb) level.setBlock(at(c, side, a, b, height + 1), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false), 2);
        }

        // The tower: two storeys and a roof to stand on, a doorway facing the gateway, a ladder up the back wall.
        for (int a = -6; a <= 0; a++) for (int b = -3; b <= 3; b++) {
            boolean wall = a == -6 || a == 0 || Math.abs(b) == 3;
            for (int h = 1; h <= 12; h++) {
                BlockPos p = at(c, side, a, b, h);
                BlockState st = Blocks.AIR.defaultBlockState();
                if (wall) {
                    if (h <= 10) st = pick(WALL, rng).defaultBlockState();
                    else if (h == 11) st = Blocks.STONE_BRICKS.defaultBlockState();
                    else if (((a + b) & 1) == 0) st = Blocks.STONE_BRICK_SLAB.defaultBlockState();
                } else if (h == 5) st = Blocks.SPRUCE_PLANKS.defaultBlockState();
                else if (h == 10) st = Blocks.STONE_BRICKS.defaultBlockState();
                level.setBlock(p, st, 2);
            }
        }
        for (int h = 1; h <= 2; h++) level.setBlock(at(c, side, 0, 0, h), Blocks.AIR.defaultBlockState(), 2);
        for (int h = 1; h <= 10; h++) level.setBlock(at(c, side, -5, -2, h), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, DIR[side]), 2);
        // Window slits.
        for (int[] w : new int[][]{{-3, -3, 3}, {-3, 3, 3}, {-6, 0, 3}, {-3, -3, 7}, {-3, 3, 7}, {-6, 0, 7}, {0, 0, 7}, {0, 0, 8}}) {
            BlockPos p = at(c, side, w[0], w[1], w[2]);
            level.setBlock(p, Blocks.IRON_BARS.defaultBlockState(), 2);
            level.setBlock(p, Block.updateFromNeighbourShapes(Blocks.IRON_BARS.defaultBlockState(), level, p), 2);
        }
        level.setBlock(at(c, side, -3, 0, 4), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), 2);
        level.setBlock(at(c, side, -3, 0, 9), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), 2);
        level.setBlock(at(c, side, -1, 2, 6), Blocks.BARREL.defaultBlockState(), 2);
        level.setBlock(at(c, side, -5, 2, 6), Blocks.COBWEB.defaultBlockState(), 2);
        level.setBlock(at(c, side, -1, -2, 9), Blocks.COBWEB.defaultBlockState(), 2);
        level.setBlock(at(c, side, -5, 2, 4), Blocks.COBWEB.defaultBlockState(), 2);

        // The weak spot in the tower floor, over the vault's ladder: cracked, with moss round it.
        for (int a = -4; a <= -2; a++) for (int b = 1; b <= 2; b++) level.setBlock(at(c, side, a, b, 0), Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), 2);
        level.setBlock(at(c, side, -3, 2, 0), Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), 2);

        // The yard: a cold campfire, hay, a barrel, weeds.
        level.setBlock(at(c, side, 4, 4, 1), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false), 2);
        level.setBlock(at(c, side, 5, 6, 1), Blocks.HAY_BLOCK.defaultBlockState(), 2);
        level.setBlock(at(c, side, 3, 6, 1), Blocks.BARREL.defaultBlockState(), 2);
        level.setBlock(at(c, side, -7, 6, 1), Blocks.COBWEB.defaultBlockState(), 2);
        level.setBlock(at(c, side, -7, -6, 1), Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 2);
    }

    /** A chapel with a pitched roof, a carved slab in its floor, and beside it a belfry with a ladder up to the bell. */
    private static void chapel(ServerLevel level, BlockPos c, int side, Random rng) {
        fence(level, c, side, WALL, Blocks.SOUL_LANTERN, 0.3, rng);
        Block roof = Blocks.DARK_OAK_PLANKS;
        for (int a = -6; a <= 2; a++) for (int b = -3; b <= 3; b++) {
            boolean wall = a == -6 || a == 2 || Math.abs(b) == 3;
            int top = 6 + (3 - Math.abs(b));
            for (int h = 1; h <= 9; h++) {
                Block blk = Blocks.AIR;
                if (h == top) blk = wall || b == 0 || rng.nextInt(8) != 0 ? roof : Blocks.AIR;
                else if (wall && h < top) blk = pick(WALL, rng);
                put(level, c, side, a, b, h, blk);
            }
        }
        for (int h = 1; h <= 2; h++) put(level, c, side, 2, 0, h, Blocks.AIR);
        for (int[] w : new int[][]{{-4, -3}, {-4, 3}, {-1, -3}, {-1, 3}}) for (int h = 2; h <= 3; h++) put(level, c, side, w[0], w[1], h, Blocks.PURPLE_STAINED_GLASS);
        put(level, c, side, 2, 0, 5, Blocks.MAGENTA_STAINED_GLASS);
        for (int h = 4; h <= 6; h++) put(level, c, side, -6, 0, h, Blocks.MAGENTA_STAINED_GLASS);
        // The altar, the benches, a lamp from the ridge.
        put(level, c, side, -5, 0, 1, Blocks.CHISELED_DEEPSLATE);
        put(level, c, side, -5, 0, 2, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true));
        for (int a = -2; a <= 0; a += 2) for (int b : new int[]{-2, -1, 1, 2}) put(level, c, side, a, b, 1, Blocks.SPRUCE_SLAB);
        put(level, c, side, -2, 0, 8, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        put(level, c, side, -5, -2, 1, Blocks.COBWEB);
        put(level, c, side, 1, 2, 5, Blocks.COBWEB);
        // The hatch: a carved slab that no pick has marked.
        put(level, c, side, -3, 2, 0, Blocks.CHISELED_STONE_BRICKS);

        // The belfry: a ladder inside, open at the top, the bell under its cap.
        for (int a = 4; a <= 6; a++) for (int b = 4; b <= 6; b++) {
            boolean middle = a == 5 && b == 5, corner = a != 5 && b != 5;
            for (int h = 1; h <= 12; h++) {
                Block blk = Blocks.AIR;
                if (h == 12) blk = Blocks.DARK_OAK_PLANKS;
                else if (!middle && (h <= 9 || corner)) blk = pick(WALL, rng);
                put(level, c, side, a, b, h, blk);
            }
        }
        for (int h = 1; h <= 2; h++) put(level, c, side, 5, 4, h, Blocks.AIR);
        for (int h = 1; h <= 9; h++) put(level, c, side, 5, 5, h, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, DIR[side]));
        put(level, c, side, 5, 5, 11, Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING));

        // Headstones in the yard.
        Block[] stones = {Blocks.MOSSY_STONE_BRICK_WALL, Blocks.STONE_BRICK_WALL, Blocks.COBBLED_DEEPSLATE_WALL};
        for (int[] g : new int[][]{{6, -7}, {-7, -6}, {-7, 6}, {0, -6}, {-3, -6}, {0, 6}, {-3, 6}}) {
            put(level, c, side, g[0], g[1], 1, pick(stones, rng));
        }
    }

    /** A glasshouse gone wild: broken panes, a tree through the roof, a pond in the yard, and one azalea far too big. */
    private static void glasshouse(ServerLevel level, BlockPos c, int side, Random rng) {
        fence(level, c, side, new Block[]{Blocks.AZALEA_LEAVES, Blocks.AZALEA_LEAVES, Blocks.FLOWERING_AZALEA_LEAVES, Blocks.OAK_LEAVES}, Blocks.LANTERN, 0.2, rng);
        for (int a = -6; a <= 2; a++) for (int b = -4; b <= 4; b++) {
            boolean wall = a == -6 || a == 2 || Math.abs(b) == 4;
            boolean frame = (a == -6 || a == 2 || a == -2) && (Math.abs(b) == 4 || b == 0);
            for (int h = 1; h <= 6; h++) {
                Block blk = Blocks.AIR;
                if (wall && (h == 1 || frame)) blk = pick(WALL, rng);
                else if (wall && h <= 5) blk = rng.nextInt(6) == 0 ? Blocks.AIR : Blocks.GLASS;
                else if (h == 6) blk = a == -2 || b == 0 || wall ? pick(WALL, rng) : rng.nextInt(4) == 0 ? Blocks.AIR : Blocks.GLASS;
                put(level, c, side, a, b, h, blk);
            }
        }
        for (int h = 1; h <= 2; h++) put(level, c, side, 2, 0, h, Blocks.AIR);
        // A tree that has gone through the roof.
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int h = 1; h <= 7; h++) put(level, c, side, 0, -2, h, Blocks.OAK_LOG);
        for (int a = -2; a <= 2; a++) for (int b = -4; b <= 0; b++) for (int h = 7; h <= 9; h++) {
            int d = Math.abs(a) + Math.abs(b + 2) + (h - 7);
            if (d <= 3 && !(a == 0 && b == -2 && h == 7) && rng.nextInt(7) != 0) put(level, c, side, a, b, h, leaves);
        }
        // Beds of flowers, and the big azalea in the back corner, grown right over the hatch (which is an open hole).
        Block[] flowers = {Blocks.BLUE_ORCHID, Blocks.ALLIUM, Blocks.AZURE_BLUET, Blocks.OXEYE_DAISY, Blocks.FERN, Blocks.AZALEA, Blocks.FLOWERING_AZALEA};
        for (int i = 0; i < 16; i++) {
            int a = -5 + rng.nextInt(7), b = -3 + rng.nextInt(7);
            BlockPos p = at(c, side, a, b, 1);
            if (level.getBlockState(p).isAir() && level.getBlockState(p.below()).is(Blocks.MOSS_BLOCK) && !(a >= -4 && a <= -2 && b >= 1)) {
                level.setBlock(p, pick(flowers, rng).defaultBlockState(), 2);
            }
        }
        BlockState azalea = Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        put(level, c, side, -3, 2, 0, Blocks.AIR);
        for (int a = -4; a <= -2; a++) for (int b = 1; b <= 3; b++) for (int h = 1; h <= 3; h++) {
            if (h == 3 && (a != -3 || b != 2)) continue;
            put(level, c, side, a, b, h, azalea);
        }
        put(level, c, side, -1, 1, 6, pick(WALL, rng));
        put(level, c, side, -1, 1, 5, Blocks.SPORE_BLOSSOM);
        put(level, c, side, -5, -3, 1, Blocks.COMPOSTER);
        put(level, c, side, 1, 3, 1, Blocks.FLOWER_POT);
        // A lily pond in the yard.
        for (int a = 4; a <= 6; a++) for (int b = 3; b <= 6; b++) {
            if ((a == 4 || a == 6) && (b == 3 || b == 6) && rng.nextBoolean()) continue;
            put(level, c, side, a, b, 0, Blocks.WATER);
            put(level, c, side, a, b, 1, rng.nextInt(3) == 0 ? Blocks.LILY_PAD : Blocks.AIR);
        }
    }

    /** A furnace hall with a smoking chimney. Three levers wake the furnace: in the yard, in the hall, on the roof. */
    private static void foundry(ServerLevel level, BlockPos c, int side, Random rng) {
        fence(level, c, side, WALL, Blocks.LANTERN, 0.65, rng);
        for (int a = -6; a <= 2; a++) for (int b = -4; b <= 4; b++) {
            boolean wall = a == -6 || a == 2 || Math.abs(b) == 4;
            for (int h = 1; h <= 7; h++) {
                Block blk = Blocks.AIR;
                if (h == 7) blk = Blocks.SMOOTH_BASALT;
                else if (wall) blk = pick(WALL, rng);
                put(level, c, side, a, b, h, blk);
            }
        }
        // The way in: wide and tall, for carts that no longer come. Slits high in the side walls.
        for (int b = -2; b <= 2; b++) for (int h = 1; h <= 4; h++) put(level, c, side, 2, b, h, Blocks.AIR);
        for (int a = -3; a <= 0; a += 3) for (int b = -4; b <= 4; b += 8) put(level, c, side, a, b, 5, Blocks.AIR);
        // The furnace along the back wall, still warm.
        BlockState furnace = Blocks.BLAST_FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, DIR[side]).setValue(BlockStateProperties.LIT, true);
        for (int b = -1; b <= 1; b++) {
            put(level, c, side, -5, b, 1, furnace);
            put(level, c, side, -5, b, 2, Blocks.MAGMA_BLOCK);
            put(level, c, side, -5, b, 3, pick(WALL, rng));
        }
        // The chimney in the back corner, with a signal fire on top.
        for (int a = -6; a <= -5; a++) for (int b = -4; b <= -3; b++) for (int h = 1; h <= 11; h++) put(level, c, side, a, b, h, pick(WALL, rng));
        put(level, c, side, -6, -4, 12, Blocks.HAY_BLOCK);
        put(level, c, side, -6, -4, 13, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true).setValue(CampfireBlock.SIGNAL_FIRE, true));
        // The hatch: an iron plate set in the floor.
        put(level, c, side, -3, 2, 0, Blocks.IRON_BLOCK);
        // A chain and a lamp from the roof, a ladder up through it.
        put(level, c, side, -2, 0, 6, Blocks.CHAIN);
        put(level, c, side, -2, 0, 5, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        for (int h = 1; h <= 7; h++) put(level, c, side, -5, 3, h, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, DIR[side]));
        put(level, c, side, 1, 3, 1, Blocks.SMITHING_TABLE);
        put(level, c, side, 0, 3, 1, Blocks.CAULDRON);
        // The three levers.
        BlockState lever = Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR);
        put(level, c, side, 0, -3, 1, Blocks.BARREL);
        put(level, c, side, 0, -3, 2, Blocks.BARREL);
        put(level, c, side, 1, -2, 1, Blocks.BARREL);
        for (int[] l : LEVERS) {
            if (l[2] == 2) put(level, c, side, l[0], l[1], 1, pick(WALL, rng));
            put(level, c, side, l[0], l[1], l[2], lever);
        }
        // Coal in the yard.
        put(level, c, side, 6, -6, 1, Blocks.COAL_BLOCK);
        put(level, c, side, 6, -7, 1, Blocks.COAL_BLOCK);
        put(level, c, side, 7, -6, 1, Blocks.COAL_BLOCK);
        put(level, c, side, 6, -6, 2, Blocks.COAL_BLOCK);
        put(level, c, side, -7, 6, 1, Blocks.CAULDRON);
    }

    /**
     * The crypt (0.172.0): a squat hall of grey stone trimmed in terracotta brick, a balustrade round its roof and a
     * stepped cupola in the middle, no windows. Behind a stone screen at the back of the hall, steps go down into the
     * undercroft: a low room under the hall, walled and roofed in deepslate and pitch dark (the daylight from the door
     * has fourteen blocks and two turns to go before it gets there). Bring a torch. Four candles were set out down there
     * for the dead and never lit; light all four (a right-click does it) and the bars before the dead sink into the
     * floor, and they wake.
     */
    /** The crypt's walls: its own stone (0.172.0, CryptBlocks; it cannot be broken), damp in about one block in eight. */
    private static Block cryptStone(Random rng) {
        return rng.nextInt(8) == 0 ? CryptBlocks.DAMP.get() : CryptBlocks.STONE.get();
    }

    /** A prop on a wall or the floor, only where there is room for it. */
    private static void prop(ServerLevel level, BlockPos c, int side, int a, int b, int h, String name, Direction facing) {
        BlockState st = Props.state(name, facing);
        BlockPos p = at(c, side, a, b, h);
        if (st != null && level.getBlockState(p).isAir()) level.setBlock(p, st, 2);
    }

    private static void crypt(ServerLevel level, BlockPos c, int side, Random rng) {
        Block trim = CryptBlocks.TRIM.get();
        Direction front = DIR[side], back = DIR[(side + 2) % 4], right = DIR[(side + 1) % 4], left = DIR[(side + 3) % 4];
        fence(level, c, side, new Block[]{CryptBlocks.WALL.get(), CryptBlocks.WALL.get(), Blocks.BRICK_WALL}, Blocks.LANTERN, 0.45, rng);
        for (int a = -6; a <= 2; a++) for (int b = -4; b <= 4; b++) {
            boolean wall = a == -6 || a == 2 || Math.abs(b) == 4;
            boolean pier = (a == -6 || a == 2) && Math.abs(b) == 4;
            for (int h = 1; h <= 7; h++) {
                Block blk = Blocks.AIR;
                if (h == 7) blk = CryptBlocks.STONE.get();
                else if (pier) blk = trim;
                else if (wall) blk = h == 1 || h == 6 ? trim : cryptStone(rng);
                put(level, c, side, a, b, h, blk);
            }
            // The balustrade round the roof: stone, with a terracotta post at every pier.
            if (wall) put(level, c, side, a, b, 8, pier ? trim : CryptBlocks.WALL.get());
        }
        // The way in: an arch, with a carved keystone over it, and a crypt lantern either side.
        for (int b = -1; b <= 1; b++) for (int h = 1; h <= 3; h++) put(level, c, side, 2, b, h, Blocks.AIR);
        put(level, c, side, 2, 0, 4, Blocks.AIR);
        put(level, c, side, 2, 0, 5, CryptBlocks.CARVED.get());
        put(level, c, side, 2, -1, 4, CryptBlocks.TRIM_SLAB.get());
        put(level, c, side, 2, 1, 4, CryptBlocks.TRIM_SLAB.get());
        for (int h = 1; h <= 4; h++) for (int b : new int[]{-2, 2}) put(level, c, side, 2, b, h, trim);
        for (int b : new int[]{-2, 2}) prop(level, c, side, 3, b, 3, "crypt_lantern", front);
        // The cupola: stepped, pale stone.
        for (int a = -4; a <= 0; a++) for (int b = -2; b <= 2; b++) {
            boolean ring = a == -4 || a == 0 || Math.abs(b) == 2;
            if (ring) put(level, c, side, a, b, 8, Blocks.POLISHED_ANDESITE);
            if (a >= -3 && a <= -1 && Math.abs(b) <= 1) put(level, c, side, a, b, 9, Blocks.POLISHED_ANDESITE);
        }
        put(level, c, side, -2, 0, 10, CryptBlocks.CARVED.get());
        // The face in the yard floor, before the door.
        Props.placeBig(level, at(c, side, 4, 0, 1), "face_slab", front);
        // The screen across the hall, with the skull door in its right-hand end: shut, it keeps the daylight off the steps.
        for (int b = -3; b <= 3; b++) for (int h = 1; h <= 6; h++) put(level, c, side, -1, b, h, h == 1 || h == 6 ? trim : cryptStone(rng));
        for (int b = 1; b <= 3; b++) {
            for (int h = 1; h <= 3; h++) put(level, c, side, -1, b, h, Blocks.AIR);
            put(level, c, side, 0, b, 0, CryptBlocks.CARVED.get());
        }
        if (!Props.placeBig(level, at(c, side, -1, 2, 1), "skull_door", front)) put(level, c, side, -1, 2, 1, Blocks.AIR);
        // A tomb in the front of the hall, a lit candle at its head.
        put(level, c, side, 0, -3, 1, Blocks.POLISHED_ANDESITE);
        put(level, c, side, 1, -3, 1, Blocks.POLISHED_ANDESITE);
        put(level, c, side, 0, -3, 2, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 2).setValue(CandleBlock.LIT, true));
        // Behind the screen: the altar at the back, ossuary niches either side of it, and the steps down on the left.
        for (int b = -1; b <= 1; b++) put(level, c, side, -5, b, 1, b == 0 ? CryptBlocks.CARVED.get() : trim);
        for (int b : new int[]{-2, 2}) prop(level, c, side, -5, b, 1, "ossuary_niche", front);
        for (int k = 0; k < 3; k++) {
            int a = -4 + k, h = -1 - k;
            put(level, c, side, a, -3, h, CryptBlocks.STAIRS.get().defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, back));
            for (int below = h - 1; below >= -3; below--) put(level, c, side, a, -3, below, CryptBlocks.STONE.get());
            for (int above = h + 1; above <= 0; above++) put(level, c, side, a, -3, above, Blocks.AIR);
        }
        for (int a = -4; a <= -3; a++) prop(level, c, side, a, -2, 1, "terra_baluster", right);   // a rail round the hole
        // Down below. Its walls and floor are the crypt's stone, a terracotta band under the ceiling; the hall floor
        // over it is left as it was, so there is always a way up besides the steps.
        for (int a = -7; a <= 2; a++) for (int b = -4; b <= 4; b++) {
            boolean shell = a == -7 || a == 2 || Math.abs(b) == 4;
            put(level, c, side, a, b, -4, shell ? CryptBlocks.STONE.get() : CryptBlocks.FLAGSTONE.get());
            if (shell) for (int h = -3; h <= -1; h++) put(level, c, side, a, b, h, h == -1 ? trim : cryptStone(rng));
        }
        // The stairwell is walled off from the room, and the dead lie behind the barred arch across the back. The floor
        // of the hall over them is the crypt's stone too: nobody digs round the bars.
        for (int a = -6; a <= -2; a++) for (int h = -3; h <= -1; h++) {
            if (a >= -4) put(level, c, side, a, -2, h, h == -1 ? trim : cryptStone(rng));
            else for (int b = -3; b <= -2; b++) put(level, c, side, a, b, h, h == -1 ? trim : cryptStone(rng));
        }
        for (int b = -3; b <= 3; b++) put(level, c, side, -6, b, 0, CryptBlocks.STONE.get());
        for (int b = -1; b <= 3; b++) for (int h = -3; h <= -1; h++) put(level, c, side, -5, b, h, b == -1 || b == 3 ? (h == -1 ? trim : cryptStone(rng)) : Blocks.AIR);
        for (int h = -3; h <= -1; h++) put(level, c, side, -3, 2, h, Blocks.AIR);   // no ladder up: the steps are the way
        for (int[] p : new int[][]{{-6, -3}, {-6, 3}, {1, -3}, {1, 3}}) put(level, c, side, p[0], p[1], -3, Blocks.AIR);   // and no lamps
        if (!Props.placeBig(level, at(c, side, -5, 1, -3), "barred_arch", front)) {
            for (int b = 0; b <= 2; b++) for (int h = -3; h <= -1; h++) put(level, c, side, -5, b, h, Blocks.IRON_BARS);
        }
        put(level, c, side, -2, 1, -3, Blocks.POLISHED_ANDESITE);   // a tomb in the middle of the room
        put(level, c, side, -1, 1, -3, Blocks.POLISHED_ANDESITE);
        // The four candles nobody lit (before the props, so that none of them stands where a candle goes).
        BlockState cold = Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, false);
        for (int[] k : CANDLES) put(level, c, side, k[0], k[1], k[2], cold);
        // The shrouded dead along the right-hand wall, dead sconces, a drain with something in it, cobwebs.
        shrouded:
        for (int[] spot : new int[][]{{-1, 3}, {-2, 3}, {0, 3}, {-1, 2}, {-2, 2}})
            for (Direction f : new Direction[]{left, front, back})
                if (Props.placeBig(level, at(c, side, spot[0], spot[1], -3), "shrouded_dead", f)) break shrouded;
        for (int[] w : new int[][]{{-3, 3}, {0, 3}}) prop(level, c, side, w[0], w[1], -2, "cold_sconce", left);
        for (int[] w : new int[][]{{-3, -1}}) prop(level, c, side, w[0], w[1], -2, "cold_sconce", right);
        for (int[] w : new int[][]{{1, 0}, {1, 2}}) prop(level, c, side, w[0], w[1], -2, "cold_sconce", back);
        prop(level, c, side, 1, 1, -3, "drain_arch", back);
        BlockState urn = Props.state("bone_urn", front);
        if (urn != null) put(level, c, side, 1, -1, -3, urn);
        put(level, c, side, 0, -1, -1, Blocks.COBWEB);
        put(level, c, side, -4, 2, -1, Blocks.COBWEB);
    }

    /** The crypt's cold candles, all in the dark undercroft: two by the bars, one on the tomb, one in the front corner. */
    private static final int[][] CANDLES = {{1, 3, -3}, {-4, 3, -3}, {-1, 1, -2}, {-4, -1, -3}};
    /** Where the crypt's guards rise: in the undercroft with their master, not in the yard. */
    private static final int[][] CRYPT_GUARDS = {{0, -1}, {-3, 0}, {-1, 2}, {0, 1}, {-3, 2}, {-4, 0}, {0, 2}, {-2, 0}};

    /** The i-th free place for a crypt guard (two blocks of air), or null when the room is full. */
    private static BlockPos roomFor(ServerLevel level, Structure s, int i) {
        List<BlockPos> free = new ArrayList<>();
        for (int[] g : CRYPT_GUARDS) {
            BlockPos p = at(s, g[0], g[1], -3);
            if (level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) free.add(p);
        }
        return free.isEmpty() ? null : free.get(i % free.size());
    }

    private static int candlesLit(ServerLevel level, Structure s) {
        int n = 0;
        for (int[] k : CANDLES) {
            BlockState st = level.getBlockState(at(s, k[0], k[1], k[2]));
            // A candle knocked off counts as lit: the crypt must never be impossible to open.
            if (!st.is(Blocks.CANDLE) || st.getValue(CandleBlock.LIT)) n++;
        }
        return n;
    }

    /** The bars before the crypt's dead sink into the floor (the barred arch; plain bars if it could not be placed). */
    private static void openBars(ServerLevel level, Structure s) {
        if (CryptDoors.open(level, at(s, -5, 1, -3))) return;
        boolean any = false;
        for (int b = 0; b <= 2; b++) for (int h = -3; h <= -1; h++) {
            BlockPos p = at(s, -5, b, h);
            if (level.getBlockState(p).is(Blocks.IRON_BARS)) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                any = true;
            }
        }
        if (any) level.playSound(null, at(s, -5, 1, -2), SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 2.0F, 0.5F);
    }

    /** The foundry's levers: on a block in the yard, behind the barrels in the hall, on the roof. */
    private static final int[][] LEVERS = {{5, 5, 2}, {1, -3, 1}, {1, 2, 8}};

    private static int leversDown(ServerLevel level, Structure s) {
        int n = 0;
        for (int[] l : LEVERS) {
            BlockState st = level.getBlockState(at(s, l[0], l[1], l[2]));
            // A lever that has been knocked off counts as thrown: the furnace must never be impossible to wake.
            if (!st.is(Blocks.LEVER) || st.getValue(LeverBlock.POWERED)) n++;
        }
        return n;
    }

    /** A structure with an arena: its way down is open, and the mist at the stair's foot wakes. */
    static void opened(ServerLevel level, GameState gs, Structure s) {
        s.opened = true;
        gs.setDirty();
        for (ServerPlayer p : level.players()) {
            if (p.blockPosition().distManhattan(s.center) > 48) continue;
            p.displayClientMessage(Component.literal("The way down is open. Far below, the mist stirs...").withStyle(ChatFormatting.GOLD), true);
        }
        level.playSound(null, s.center, SoundEvents.SOUL_ESCAPE, SoundSource.BLOCKS, 2.0F, 0.6F);
    }

    /**
     * The chapel's slab and the foundry's plate open only by their bell and levers: a pick does not mark them (while the
     * vault is still shut). The keep's brick is meant to be dug; the glasshouse's hatch is open.
     */
    static boolean sealedHatch(GameState gs, BlockPos pos) {
        for (Structure s : gs.structures) {
            if (s.state != 0 || s.opened) continue;
            String k = kind(s);
            if ((k.equals("chapel") || k.equals("foundry")) && at(s, -3, 2, 0).equals(pos)) return true;
        }
        return false;
    }

    /** The hatch over the vault's ladder gives way. */
    static void openHatch(ServerLevel level, Structure s) {
        BlockPos hatch = at(s, -3, 2, 0);
        level.setBlock(hatch, Blocks.AIR.defaultBlockState(), 3);
        level.playSound(null, hatch, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 2.0F, 0.5F);
        level.playSound(null, hatch, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 2.0F, 0.5F);
        level.sendParticles(ParticleTypes.POOF, hatch.getX() + 0.5, hatch.getY() + 1, hatch.getZ() + 0.5, 20, 0.4, 0.2, 0.4, 0.02);
    }

    /**
     * 0.172.0: a crypt's cold candle lights with a touch, no flint needed. 0.177.0: a hit lights it too instead of
     * knocking it off, since with a gun in hand right-click aims and never reaches the candle. True when it was lit here.
     */
    static boolean lightCandle(ServerPlayer p, BlockPos pos) {
        BlockState here = p.serverLevel().getBlockState(pos);
        if (!here.is(Blocks.CANDLE) || here.getValue(CandleBlock.LIT)) return false;
        for (Structure s : GameState.get(p.server).structures) {
            if (s.state != 0 || !kind(s).equals("crypt")) continue;
            for (int[] k : CANDLES) if (at(s, k[0], k[1], k[2]).equals(pos)) {
                p.serverLevel().setBlock(pos, here.setValue(CandleBlock.LIT, true), 3);
                p.serverLevel().playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, 0.7F);
                return true;
            }
        }
        return false;
    }

    /** A player right-clicked a block: the bell of a chapel whose vault is still shut opens it. */
    /** True when it was used up here (a crypt candle lit), so that what is in the hand is not placed too. */
    static boolean use(ServerPlayer p, BlockPos pos) {
        GameState gs = GameState.get(p.server);
        if (gs.structures.isEmpty()) return false;
        BlockState here = p.serverLevel().getBlockState(pos);
        if (here.is(Blocks.CANDLE)) return lightCandle(p, pos);
        if (!here.is(Blocks.BELL)) return false;
        for (Structure s : gs.structures) {
            if (s.state != 0 || !kind(s).equals("chapel") || !at(s, 5, 5, 11).equals(pos)) continue;
            if (!s.arena.isEmpty()) {
                if (s.opened) return false;
                openHatch(p.serverLevel(), s);
                opened(p.serverLevel(), gs, s);
                return false;
            }
            openHatch(p.serverLevel(), s);
            wake(p.serverLevel(), gs, s);
            return false;
        }
        return false;
    }

    /** 0.185.0: a bullet or an arrow hit a block: a chapel's bell counts as rung, as if right-clicked. */
    static void shot(ServerPlayer p, BlockPos pos) {
        if (p.serverLevel().dimension() == net.minecraft.world.level.Level.OVERWORLD && p.serverLevel().getBlockState(pos).is(Blocks.BELL)) use(p, pos);
    }

    static void chest(ServerLevel level, BlockPos at, List<Loot> loot) {
        chest(level, at, loot, NbConfig.settings.offeringChestChance);
    }

    /** A vault's prize chest: a better chance of a Coil Offering in it (0.170.0). */
    static void vault(ServerLevel level, BlockPos at, List<Loot> loot) {
        chest(level, at, loot, NbConfig.settings.offeringVaultChance);
    }

    static void chest(ServerLevel level, BlockPos at, List<Loot> loot, double offering) {
        if (loot == null || loot.isEmpty()) return;
        level.setBlock(at, Blocks.CHEST.defaultBlockState(), 3);
        if (level.getBlockEntity(at) instanceof ChestBlockEntity cb) {
            int slot = 0;
            for (Loot l : OneBlock.noFood(loot)) {
                ItemStack st = OneBlock.stack(l);
                if (!st.isEmpty() && slot * 2 < cb.getContainerSize()) cb.setItem(slot++ * 2, st);
            }
            Offering.maybe(cb, offering);
        }
    }

    static void label(ServerLevel level, BlockPos at, String text, ChatFormatting colour, boolean bold, String tag) {
        ArmorStand label = EntityType.ARMOR_STAND.create(level);
        if (label == null) return;
        label.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        label.setInvisible(true);
        label.setNoGravity(true);
        label.setInvulnerable(true);
        label.setCustomName(bold ? Component.literal(text).withStyle(colour, ChatFormatting.BOLD) : Component.literal(text).withStyle(colour));
        label.setCustomNameVisible(true);
        net.minecraft.nbt.CompoundTag tag0 = label.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        tag0.putBoolean("Marker", true);
        label.load(tag0);
        label.addTag(tag);
        level.addFreshEntity(label);
    }

    // ---------------------------------------------------------------- source blocks

    /** Puts a source block there (on whatever is under it) and remembers it. */
    static void source(ServerLevel level, GameState gs, BlockPos pos) {
        if (level.getBlockState(pos.below()).isAir()) level.setBlock(pos.below(), Blocks.STONE_BRICKS.defaultBlockState(), 2);
        gs.sources.add(pos.asLong());
        if (gs.tieredSources) Sources.begin(level, gs, pos);
        else OneBlock.regrow(level, gs, pos);
        label(level, pos.above(), "Source block", ChatFormatting.GREEN, false, LABEL_TAG);
        Sources.label(level, gs, pos);
        gs.setDirty();
    }

    static boolean isSource(GameState gs, BlockPos pos) {
        return !gs.sources.isEmpty() && gs.sources.contains(pos.asLong());
    }

    // ---------------------------------------------------------------- the vault and its guardian

    private static AABB vault(Structure s) {
        BlockPos p = at(s, -6, -3, -3), q = at(s, 1, 3, -1);
        return new AABB(Math.min(p.getX(), q.getX()), p.getY() - 0.5, Math.min(p.getZ(), q.getZ()),
                Math.max(p.getX(), q.getX()) + 1, q.getY() + 0.9, Math.max(p.getZ(), q.getZ()) + 1);
    }

    private static AABB towerFloor(Structure s, String kind) {
        boolean narrow = kind.equals("keep") || kind.equals("chapel");
        BlockPos p = at(s, -5, narrow ? -2 : -3, 1), q = at(s, kind.equals("keep") ? -1 : 1, narrow ? 2 : 3, 3);
        return new AABB(Math.min(p.getX(), q.getX()), p.getY(), Math.min(p.getZ(), q.getZ()),
                Math.max(p.getX(), q.getX()) + 1, q.getY() + 1, Math.max(p.getZ(), q.getZ()) + 1);
    }

    static void tick(ServerLevel level, GameState gs) {
        Sources.tick(level, gs);
        for (int i = 0; i < gs.sources.size(); i++) {
            BlockPos pos = BlockPos.of(gs.sources.get(i));
            if (level.isLoaded(pos) && level.getBlockState(pos).isAir()) {
                if (gs.tieredSources) Sources.mined(level, gs, pos);
                else OneBlock.regrow(level, gs, pos);
            }
        }
        long gt = level.getGameTime();
        if (gt % 10 != 0) return;
        for (Structure s : gs.structures) {
            if (!level.isPositionEntityTicking(s.center)) continue;
            if (s.state == 0) {
                String kind = kind(s);
                AABB vault = vault(s), floor = towerFloor(s, kind);
                String hint = switch (kind) {
                    case "chapel" -> "The bell rope rotted away long ago. The bell still hangs in the belfry...";
                    case "glasshouse" -> "A cold draught stirs the leaves of the big azalea...";
                    case "foundry" -> "Three cold levers once woke this furnace: one in the yard, one in here, one on the roof...";
                    case "crypt" -> "Steps behind the screen go down into the dark. Four candles were set out for the dead down there, and never lit...";
                    default -> "The floor sounds hollow in one corner...";
                };
                boolean inside = false;
                for (ServerPlayer p : level.players()) {
                    if (!p.isAlive() || p.isSpectator()) continue;
                    if (vault.contains(p.position())) {
                        // The crypt's undercroft is walked into down its steps: being there wakes nothing, the candles do.
                        if (!kind.equals("crypt")) inside = true;
                        else if (gt >= s.hintAt) {
                            p.displayClientMessage(Component.literal("Four cold candles wait somewhere in the dark. " + candlesLit(level, s) + " of " + CANDLES.length + " lit.")
                                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
                            s.hintAt = gt + 160;
                        }
                    }
                    else if (floor.contains(p.position()) && gt >= s.hintAt) {
                        p.displayClientMessage(Component.literal(hint).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
                        s.hintAt = gt + 160;
                    }
                }
                if (gt % 40 == 0 && !kind.equals("crypt")) {
                    BlockPos weak = at(s, -3, 2, kind.equals("glasshouse") ? 4 : 1);
                    level.sendParticles(ParticleTypes.SOUL, weak.getX() + 0.5, weak.getY() + 0.1, weak.getZ() + 0.5, 2, 0.2, 0.1, 0.2, 0.01);
                }
                if (kind.equals("crypt")) {
                    int done = candlesLit(level, s);
                    if (done != s.progress) {
                        s.progress = done;
                        for (ServerPlayer p : level.players()) {
                            if (p.blockPosition().distManhattan(s.center) > 40) continue;
                            p.displayClientMessage(Component.literal(done >= CANDLES.length ? "The last candle catches." : "A candle catches. " + done + " of " + CANDLES.length + ".")
                                    .withStyle(ChatFormatting.GOLD), true);
                        }
                        level.playSound(null, s.center, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 1.0F, 0.6F);
                    }
                    if (done >= CANDLES.length) {
                        openBars(level, s);
                        inside = true;
                    }
                }
                if (kind.equals("foundry")) {
                    int down = leversDown(level, s);
                    if (down != s.progress) {
                        s.progress = down;
                        for (ServerPlayer p : level.players()) {
                            if (p.blockPosition().distManhattan(s.center) > 40) continue;
                            p.displayClientMessage(Component.literal(down >= LEVERS.length ? "The last lever drops." : "A lever clunks. " + down + " of " + LEVERS.length + ".")
                                    .withStyle(ChatFormatting.GOLD), true);
                        }
                        level.playSound(null, s.center, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.0F, 0.6F);
                    }
                    if (down >= LEVERS.length) {
                        openHatch(level, s);
                        inside = true;
                    }
                }
                // With an arena: the way down counts as opened once the hatch is gone (the keep's brick dug, the bell
                // rung, the levers down; the glasshouse's is open from the start). 0.190.0: the keep's hatch is only a
                // brick to dig, so digging down any other way into its vault counts too (user 2027-01-02).
                if (!s.arena.isEmpty() && !s.opened && inside && kind.equals("keep")) openHatch(level, s);
                if (!s.arena.isEmpty() && !s.opened && level.getBlockState(at(s, -3, 2, 0)).isAir()) opened(level, gs, s);
                if (inside && s.arena.isEmpty()) wake(level, gs, s);
                else if (inside && gt >= s.hintAt) {
                    for (ServerPlayer p : level.players()) if (vault.contains(p.position())) {
                        p.displayClientMessage(Component.literal(Arena.vaultHint(s)).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
                    }
                    s.hintAt = gt + 160;
                }
            } else if (s.state == 1) {
                if (gt < s.wokeAt + 40) continue;
                List<? extends Mob> left = level.getEntities(EntityTypeTest.forClass(Mob.class),
                        m -> m.isAlive() && m.getTags().contains(TAG) && s.name.equals(m.getPersistentData().getString(OF)));
                if (left.isEmpty()) cleared(level, gs, s);
            }
        }
    }

    private static Mob spawn(ServerLevel level, Structure s, String id, BlockPos at) {
        ResourceLocation rl = ResourceLocation.tryParse(id == null ? "" : id);
        EntityType<?> type = rl != null && ForgeRegistries.ENTITY_TYPES.containsKey(rl) ? ForgeRegistries.ENTITY_TYPES.getValue(rl) : null;
        Entity e = type == null ? null : type.create(level);
        if (!(e instanceof Mob mob)) {
            if (e != null) e.discard();
            return null;
        }
        mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360F, 0);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null, null);
        mob.setPersistenceRequired();
        sunproof(mob);
        mob.addTag(TAG);
        mob.getPersistentData().putString(OF, s.name);
        level.addFreshEntity(mob);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 14, 0.3, 0.6, 0.3, 0.01);
        return mob;
    }

    /**
     * Structures and nests are explored by day, and a guard that burns up in the sun is no guard: something small on
     * its head keeps it from catching fire (and is not dropped).
     */
    static void sunproof(Mob mob) {
        if (!mob.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).isEmpty()) return;
        mob.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(net.minecraft.world.item.Items.STONE_BUTTON));
        mob.setDropChance(net.minecraft.world.entity.EquipmentSlot.HEAD, 0.0F);
    }

    private static void wake(ServerLevel level, GameState gs, Structure s) {
        StructureDef sd = def(s.name);
        s.state = 1;
        s.wokeAt = level.getGameTime();
        gs.setDirty();
        int n = 0;
        String who = "its guardian";
        if (sd != null) {
            // In the vault - but the furnace's master steps out of the furnace, into the hall: the vault is too low for a giant.
            Mob boss = spawn(level, s, sd.guardian, kind(sd).equals("foundry") ? at(s, -3, 0, 1) : at(s, 0, 0, -3));
            if (boss != null) {
                n++;
                if (sd.guardianName != null && !sd.guardianName.isEmpty()) {
                    who = sd.guardianName;
                    boss.setCustomName(Component.literal(sd.guardianName).withStyle(ChatFormatting.GOLD));
                    boss.setCustomNameVisible(true);
                }
                AttributeInstance hp = boss.getAttribute(Attributes.MAX_HEALTH);
                double health = sd.guardianHealth + sd.guardianHealthPerNight * gs.round;
                if (hp != null && health > 0) {
                    hp.setBaseValue(health);
                    boss.setHealth((float) health);
                }
                // A moment to see it and back off before it moves.
                boss.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 5, false, false));
                boss.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, false, false));
            }
            List<String> ids = new ArrayList<>();
            if (sd.guards != null) {
                ids.addAll(sd.guards);
                // More guards on later nights, but never a crowd: these are fought by day, with what the players have on them.
                if (sd.guardExtraNights > 0 && !sd.guards.isEmpty()) for (int k = Math.min(4, gs.round / sd.guardExtraNights); k > 0; k--) ids.add(sd.guards.get(0));
            }
            for (int i = 0; i < ids.size(); i++) {
                boolean below = kind(sd).equals("crypt");
                BlockPos at = below ? roomFor(level, s, i) : null;
                int[] p = YARD[i % YARD.length];
                if (spawn(level, s, ids.get(i), at != null ? at : at(s, p[0], p[1], 1)) != null) n++;
            }
        }
        if (n == 0) {
            cleared(level, gs, s);
            return;
        }
        String how = switch (kind(sd)) {
            case "chapel" -> "The bell of " + s.name + " tolls, and stone grinds in the chapel floor. ";
            case "glasshouse" -> "Something moves in the roots under " + s.name + ". ";
            case "foundry" -> "The furnace of " + s.name + " roars, and an iron plate drops out of the floor. ";
            case "crypt" -> "The last candle under " + s.name + " catches, and the bars before the dead sink into the floor. ";
            default -> "The vault of " + s.name + " was not empty. ";
        };
        Notices.all(level, Notices.card(Items.SKELETON_SKULL, ChatFormatting.RED, s.name + " wakes!", "Clear the place and what it guards is yours.", how + who + " wakes! Clear the place and what it guards is yours.").danger().at(s.center));
        level.playSound(null, s.center, SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 3.0F, 0.5F);
        level.playSound(null, at(s, 0, 0, -3), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.5F, 1.4F);
    }

    static void cleared(ServerLevel level, GameState gs, Structure s) {
        StructureDef sd = def(s.name);
        s.state = 2;
        gs.beaten.add(s.name);
        gs.setDirty();
        boolean key = sd == null || sd.key;
        // A key is only a key while there is a gate left for it.
        boolean useful = Grid.lockedZones(gs).size() > gs.keys;
        int stars = sd == null ? 0 : Math.max(0, sd.stars);
        if (key && !useful) stars += Math.max(0, NbConfig.settings.keyStars);
        for (ServerPlayer p : level.players()) if (stars > 0) {
            Looks.earn(Profiles.get(p), stars);
            Profiles.save(p.getUUID());
        }
        String earned = stars > 0 ? "+" + stars + (stars == 1 ? " star. " : " stars. ") : "";
        boolean engine = NbConfig.settings.wonderEngineInVaults;
        Notices.all(level, Notices.card(stars > 0 ? Items.NETHER_STAR : Items.SKELETON_SKULL, ChatFormatting.GREEN, s.name + " is quiet",
                earned + (engine ? "The Eclipse Nexus in its vault glows." : ""),
                s.name + " is quiet. " + (key && !useful ? "There was a key here, but no gate is left for it to open: its worth comes to you in stars. " : "") + earned
                        + (engine ? "The Eclipse Nexus in its vault glows: hold a gun and press F on it to make an Eclipse weapon (" + NbConfig.settings.wonderCost + " emeralds)." : "")).at(s.center));
        if (key && useful) giveKey(level, gs);
        level.playSound(null, s.center, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 2.0F, 1.0F);
        Game.guardianBeaten(level, gs, s.name);
    }

    /** For /nb debug quiet: every structure in the world not yet cleared is, as if its guardian were beaten. */
    static int debugClearAll(ServerLevel level, GameState gs) {
        int n = 0;
        for (Structure s : new ArrayList<>(gs.structures)) {
            if (s.state == 2) continue;
            cleared(level, gs, s);
            n++;
        }
        return n;
    }

    /** The team gets a key; the locked gates say so from now on. */
    static void giveKey(ServerLevel level, GameState gs) {
        gs.keys++;
        gs.setDirty();
        for (GameState.Tile t : gs.tiles) t.label = -1;
        Notices.all(level, Notices.card(ModContent.OLD_KEY.get(), ChatFormatting.GOLD, "You have a KEY", "It opens one locked gate: hold F on it.",
                "An old iron KEY is yours. It opens one locked gate, and only one: choose the gate and hold F on its lock.").map());
        for (ServerPlayer p : level.players()) {
            level.playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 1.0F);
        }
    }

    /**
     * True on a structure nobody is near: wave monsters do not appear there, since they could not reach anyone across
     * the gap and the night would never end.
     */
    static boolean idle(GameState gs, int x, int z, List<ServerPlayer> targets) {
        for (Structure s : gs.structures) {
            int dx = x - s.center.getX(), dz = z - s.center.getZ();
            if (Math.abs(dx) > HALF + 1 || Math.abs(dz) > HALF + 1) continue;
            for (ServerPlayer p : targets) {
                double px = p.getX() - (s.center.getX() + 0.5), pz = p.getZ() - (s.center.getZ() + 0.5);
                if (px * px + pz * pz <= (HALF + 6) * (HALF + 6)) return false;
            }
            return true;
        }
        return false;
    }

    static String debug(GameState gs) {
        StringBuilder sb = new StringBuilder("keys=" + gs.keys + " sources=" + gs.sources.size() + " zonesOpen=" + gs.zoneOpened.keySet());
        for (Structure s : gs.structures) sb.append(" | ").append(s.name).append(" at ").append(s.center.toShortString()).append(" side ").append(s.side).append(" state ").append(s.state);
        return sb.toString();
    }
}
