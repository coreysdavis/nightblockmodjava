package dev.nightblock;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Charred wood (0.81.0): planks, a log, stairs, a slab and a fence, burnt black - for the ruins' burnt-out builds (a
 * roof fallen in, a barn gone up) and for anyone drawing a ruin: a destination's palette can name them, e.g.
 * "wall": "nightblock:charred_planks". Textures painted by tools/make_charred.py. They do not burn again.
 */
final class Charred {
    private Charred() {}

    static RegistryObject<Block> PLANKS, LOG, STAIRS, SLAB, FENCE;
    static final List<RegistryObject<Block>> ALL = new ArrayList<>();

    private static BlockBehaviour.Properties props() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(1.5F, 2.0F).sound(SoundType.WOOD);
    }

    private static RegistryObject<Block> add(String name, java.util.function.Supplier<Block> b) {
        RegistryObject<Block> r = ModContent.BLOCKS.register(name, b);
        ModContent.ITEMS.register(name, () -> new BlockItem(r.get(), new Item.Properties()));
        ALL.add(r);
        return r;
    }

    static void register() {
        PLANKS = add("charred_planks", () -> new Block(props()));
        LOG = add("charred_log", () -> new RotatedPillarBlock(props()));
        STAIRS = add("charred_stairs", () -> new StairBlock(() -> PLANKS.get().defaultBlockState(), props()));
        SLAB = add("charred_slab", () -> new SlabBlock(props()));
        FENCE = add("charred_fence", () -> new FenceBlock(props()));
    }

    /**
     * What a Lobber shell leaves of this block (0.140.0): logs, planks, wooden stairs, slabs and fences become their
     * charred kind, the way they faced; anything else (and charred wood itself) null.
     */
    static net.minecraft.world.level.block.state.BlockState burnt(net.minecraft.world.level.block.state.BlockState st) {
        if (PLANKS == null || is(st.getBlock())) return null;
        Block to = st.is(net.minecraft.tags.BlockTags.LOGS) ? LOG.get() : st.is(net.minecraft.tags.BlockTags.PLANKS) ? PLANKS.get()
                : st.is(net.minecraft.tags.BlockTags.WOODEN_STAIRS) ? STAIRS.get() : st.is(net.minecraft.tags.BlockTags.WOODEN_SLABS) ? SLAB.get()
                : st.is(net.minecraft.tags.BlockTags.WOODEN_FENCES) ? FENCE.get() : null;
        if (to == null) return null;
        net.minecraft.world.level.block.state.BlockState out = to.defaultBlockState();
        for (net.minecraft.world.level.block.state.properties.Property<?> pr : st.getProperties()) out = copy(st, out, pr);
        return out;
    }

    private static <T extends Comparable<T>> net.minecraft.world.level.block.state.BlockState copy(
            net.minecraft.world.level.block.state.BlockState from, net.minecraft.world.level.block.state.BlockState to,
            net.minecraft.world.level.block.state.properties.Property<T> pr) {
        return to.hasProperty(pr) ? to.setValue(pr, from.getValue(pr)) : to;
    }

    /** One of these: kept when a workshop build is saved (it drops the game's own blocks, not building stuff). */
    static boolean is(Block b) {
        for (RegistryObject<Block> r : ALL) if (r.isPresent() && r.get() == b) return true;
        return false;
    }
}
