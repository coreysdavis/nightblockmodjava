package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.RegistryObject;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The Coil Offering (0.166.0): a bone altar you set on any piece of the map but home. At its next feeding the Coil eats
 * that piece, and only that, instead of choosing for itself (Devour.mark); set down while the Coil is already hunting
 * somewhere else, it turns to the offering, and whatever it had marked is spared (Devour.offer). Once the Coil has
 * turned to it the offering is taken: breaking it gives nothing back and changes nothing. Fed an offering, the Coil is
 * full for longer (devourOfferingRestNights). Never sold: found now and then in chests, most often in a vault's prize
 * chest (offeringVaultChance, offeringChestChance), so it is a lucky find to spend well.
 */
final class Offering {
    private Offering() {}

    /** The Coil has turned to it: it is spent, and glows red. */
    static final BooleanProperty TAKEN = BooleanProperty.create("taken");

    static final RegistryObject<Block> BLOCK = ModContent.BLOCKS.register("coil_offering", () -> new OfferingBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(0.8F, 3600000.0F).sound(SoundType.BONE_BLOCK).noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK).lightLevel(s -> 6)));
    static final RegistryObject<Item> ITEM = ModContent.ITEMS.register("coil_offering", () -> new OfferingItem(BLOCK.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));

    /** Touch the class so the registrations above run. */
    static void init() {
    }

    /** Found, not bought: perhaps one in this chest, in a free slot. */
    static void maybe(net.minecraft.world.level.block.entity.ChestBlockEntity cb, double chance) {
        if (chance <= 0 || Game.RNG.nextDouble() >= chance) return;
        for (int i = 1; i < cb.getContainerSize(); i += 2) {
            if (cb.getItem(i).isEmpty()) {
                cb.setItem(i, new ItemStack(ITEM.get()));
                return;
            }
        }
    }

    /** Mark it spent, if it is still there. */
    static void take(ServerLevel level, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        if (st.is(BLOCK.get()) && !st.getValue(TAKEN)) level.setBlock(pos, st.setValue(TAKEN, true), 3);
    }

    public static class OfferingBlock extends Block {
        private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 12, 14);
        private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(0.6F, 0.05F, 0.05F), 1.2F);

        OfferingBlock(Properties props) {
            super(props);
            registerDefaultState(stateDefinition.any().setValue(TAKEN, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(TAKEN);
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState st, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return SHAPE;
        }

        @Override
        public void setPlacedBy(Level level, BlockPos pos, BlockState st, @Nullable LivingEntity by, ItemStack stack) {
            super.setPlacedBy(level, pos, st, by, stack);
            if (!(level instanceof ServerLevel sl)) return;
            String no = level.dimension() != Level.OVERWORLD ? "The Coil only feeds in the sky over the clouds."
                    : Devour.offer(sl, GameState.get(sl), pos, by instanceof ServerPlayer p ? p : null);
            if (no == null) return;
            // Not here: it comes back to the hand.
            level.removeBlock(pos, false);
            if (by instanceof ServerPlayer p) {
                Machines.refuse(p, no);
                if (!p.getAbilities().instabuild && !p.getInventory().add(new ItemStack(ITEM.get()))) p.drop(new ItemStack(ITEM.get()), false);
            }
        }

        @Override
        @SuppressWarnings("deprecation")
        public void onRemove(BlockState st, Level level, BlockPos pos, BlockState now, boolean moving) {
            super.onRemove(st, level, pos, now, moving);
            if (level instanceof ServerLevel sl && !now.is(this)) Devour.withdrawn(sl, GameState.get(sl), pos);
        }

        @Override
        public void animateTick(BlockState st, Level level, BlockPos pos, RandomSource rng) {
            double x = pos.getX() + 0.5, y = pos.getY() + 0.8, z = pos.getZ() + 0.5;
            if (st.getValue(TAKEN)) {
                for (int i = 0; i < 3; i++) level.addParticle(RED, x + rng.nextGaussian() * 0.3, y + rng.nextDouble() * 0.8, z + rng.nextGaussian() * 0.3, 0, 0.02, 0);
                if (rng.nextInt(3) == 0) level.addParticle(ParticleTypes.SOUL, x, y, z, rng.nextGaussian() * 0.02, 0.05, rng.nextGaussian() * 0.02);
            } else if (rng.nextInt(2) == 0) {
                level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x + rng.nextGaussian() * 0.08, y + 0.05, z + rng.nextGaussian() * 0.08, 0, 0.01, 0);
            }
        }
    }

    public static class OfferingItem extends BlockItem {
        OfferingItem(Block block, Properties props) {
            super(block, props);
        }

        @Override
        public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
            tip.add(Component.literal("Set it on any island but home: the Coil").withStyle(ChatFormatting.GRAY));
            tip.add(Component.literal("eats that island next, and only that.").withStyle(ChatFormatting.GRAY));
            tip.add(Component.literal("Set it while the Coil hunts, and it turns to it.").withStyle(ChatFormatting.DARK_RED));
        }
    }
}
