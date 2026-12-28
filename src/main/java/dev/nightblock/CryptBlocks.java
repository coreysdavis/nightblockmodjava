package dev.nightblock;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

/**
 * The Crypt's own stone (0.172.0): big grey-blue blocks, the same gone damp and cracked, square flags for the floors,
 * terracotta trim and carved terracotta. None of it can be dug, blasted or clawed, like bedrock (the user's wish), though
 * the Coil still eats it with the island it is on. Building stuff like the charred wood: a zone's paving, a structure or a
 * destination's palette can name them ("nightblock:crypt_stone"). Painted by tools/make_cryptstone.py.
 */
final class CryptBlocks {
    private CryptBlocks() {}

    static RegistryObject<Block> STONE, STAIRS, SLAB, WALL, DAMP, FLAGSTONE, TRIM, TRIM_STAIRS, TRIM_SLAB, CARVED, EARTH, SHAFT;
    static final List<RegistryObject<Block>> ALL = new ArrayList<>();

    private static BlockBehaviour.Properties props(MapColor c) {
        return BlockBehaviour.Properties.of().mapColor(c).strength(-1.0F, 3600000.0F).noLootTable().sound(SoundType.DEEPSLATE_BRICKS);
    }

    private static RegistryObject<Block> add(String name, java.util.function.Supplier<Block> b) {
        RegistryObject<Block> r = ModContent.BLOCKS.register(name, b);
        ModContent.ITEMS.register(name, () -> new BlockItem(r.get(), new Item.Properties()));
        ALL.add(r);
        return r;
    }

    static void register() {
        MapColor grey = MapColor.STONE, red = MapColor.TERRACOTTA_RED;
        STONE = add("crypt_stone", () -> new Block(props(grey)));
        STAIRS = add("crypt_stone_stairs", () -> new StairBlock(() -> STONE.get().defaultBlockState(), props(grey)));
        SLAB = add("crypt_stone_slab", () -> new SlabBlock(props(grey)));
        WALL = add("crypt_stone_wall", () -> new WallBlock(props(grey)));
        DAMP = add("damp_crypt_stone", () -> new Block(props(grey)));
        FLAGSTONE = add("crypt_flagstone", () -> new Block(props(grey)));
        TRIM = add("crypt_terracotta", () -> new Block(props(red)));
        TRIM_STAIRS = add("crypt_terracotta_stairs", () -> new StairBlock(() -> TRIM.get().defaultBlockState(), props(red)));
        TRIM_SLAB = add("crypt_terracotta_slab", () -> new SlabBlock(props(red)));
        EARTH = add("cursed_gravedirt", CursedEarth::new);
        SHAFT = ModContent.BLOCKS.register("light_shaft", LightShaft::new);
        CARVED = add("carved_terracotta", () -> new Block(props(red)));
    }

    /** The ground of the no man's land over the Crypt (0.173.0): it cannot be dug, and it eats at whoever stands on it (Dungeon.tick). */
    static final class CursedEarth extends Block {
        CursedEarth() {
            super(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BLACK).strength(-1.0F, 3600000.0F).noLootTable().sound(SoundType.SOUL_SOIL));
        }

        @Override
        public void animateTick(net.minecraft.world.level.block.state.BlockState s, net.minecraft.world.level.Level l, net.minecraft.core.BlockPos p, net.minecraft.util.RandomSource r) {
            if (r.nextInt(90) == 0 && l.getBlockState(p.above()).isAir())
                l.addParticle(net.minecraft.core.particles.ParticleTypes.SOUL, p.getX() + r.nextDouble(), p.getY() + 1.05, p.getZ() + r.nextDouble(), 0, 0.02, 0);
        }
    }

    /**
     * Daylight falling through a hole in the Crypt's roof (0.173.0): a pale beam, only to look at. It is lit by the light
     * that is really there, so it is bright at noon and all but gone at night. Anything can be put where it is.
     */
    static final class LightShaft extends Block {
        static final net.minecraft.world.level.block.state.properties.BooleanProperty FOOT = net.minecraft.world.level.block.state.properties.BooleanProperty.create("foot");

        LightShaft() {
            super(BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(-1.0F, 3600000.0F).noLootTable().noCollission().noOcclusion().replaceable());
            registerDefaultState(defaultBlockState().setValue(FOOT, false));
        }

        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, net.minecraft.world.level.block.state.BlockState> b) {
            b.add(FOOT);
        }

        @Override
        public net.minecraft.world.phys.shapes.VoxelShape getShape(net.minecraft.world.level.block.state.BlockState s, net.minecraft.world.level.BlockGetter l, net.minecraft.core.BlockPos p, net.minecraft.world.phys.shapes.CollisionContext c) {
            return net.minecraft.world.phys.shapes.Shapes.empty();
        }

        @Override
        public boolean propagatesSkylightDown(net.minecraft.world.level.block.state.BlockState s, net.minecraft.world.level.BlockGetter l, net.minecraft.core.BlockPos p) {
            return true;
        }

        @Override
        public float getShadeBrightness(net.minecraft.world.level.block.state.BlockState s, net.minecraft.world.level.BlockGetter l, net.minecraft.core.BlockPos p) {
            return 1.0F;
        }
    }

    /** One of these: kept when a workshop build is saved, like the charred wood. */
    static boolean is(Block b) {
        for (RegistryObject<Block> r : ALL) if (r.isPresent() && r.get() == b) return true;
        return false;
    }
}
