package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;

/**
 * What the Foundry's props (0.67.0) do besides stand there: the works still running with nobody in it. Steam from the
 * valve, the bellows sighing, smoke off metal that never cooled, green dripping from the drum and the burst pipe; the
 * Great Ladle's spill burns like magma (sneak across it); the Ember Furnace turns raw iron, copper or gold into an ingot.
 */
final class Foundry {
    private Foundry() {}

    private static final Map<Item, Item> SMELTS = Map.of(Items.RAW_IRON, Items.IRON_INGOT, Items.RAW_COPPER, Items.COPPER_INGOT,
            Items.RAW_GOLD, Items.GOLD_INGOT);

    /** A point of the model (in sixteenths, front to the north) where it stands, turned as the block is. */
    private static double[] at(BlockPos pos, BlockState st, double x, double y, double z) {
        Direction f = st.hasProperty(HorizontalDirectionalBlock.FACING) ? st.getValue(HorizontalDirectionalBlock.FACING) : Direction.NORTH;
        double tx = x, tz = z;
        switch (f) {
            case EAST -> { tx = 16 - z; tz = x; }
            case SOUTH -> { tx = 16 - x; tz = 16 - z; }
            case WEST -> { tx = z; tz = 16 - x; }
            default -> {}
        }
        return new double[]{pos.getX() + tx / 16, pos.getY() + y / 16, pos.getZ() + tz / 16};
    }

    /** A direction of the model, turned as the block is. */
    private static double[] way(BlockState st, double x, double z) {
        double[] p = at(BlockPos.ZERO, st, x * 16 + 8, 0, z * 16 + 8);
        return new double[]{p[0] - 0.5, p[2] - 0.5};
    }

    private static void puff(Level level, BlockState st, BlockPos pos, ParticleOptions type, double x, double y, double z, double vx, double vy, double vz) {
        double[] p = at(pos, st, x, y, z);
        double[] v = way(st, vx, vz);
        level.addParticle(type, p[0], p[1], p[2], v[0], vy, v[1]);
    }

    /** Client side, now and then: what each of them gives off. */
    static void tick(Block b, BlockState st, Level level, BlockPos pos, RandomSource rng) {
        if (b == Props.block("pressure_valve")) {
            if (rng.nextInt(3) == 0) puff(level, st, pos, ParticleTypes.CLOUD, 0.2, 11.5, 8, -0.06, 0.02, 0);
            if (rng.nextInt(30) == 0) level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.25F, 1.6F, false);
        } else if (b == Props.block("breathing_bellows")) {
            if (rng.nextInt(45) == 0) {
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.HORSE_BREATHE, SoundSource.BLOCKS, 0.5F, 0.45F, false);
                for (int i = 0; i < 6; i++) puff(level, st, pos, ParticleTypes.SMOKE, -9, 12, 8, -0.04 - rng.nextDouble() * 0.04, 0.01, 0);
            }
        } else if (b == Props.block("smokestack_stump")) {
            // 0.72.0: still warm. A thin smoke from the broken top, and now and then the clean-out door ticks as it cools.
            if (rng.nextInt(2) == 0) puff(level, st, pos, ParticleTypes.LARGE_SMOKE, -2 + rng.nextDouble() * 20, 94, -2 + rng.nextDouble() * 20, 0, 0.04, 0);
            if (rng.nextInt(90) == 0) level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.2F, 0.6F, false);
        } else if (b == Props.block("crane_hook")) {
            if (rng.nextInt(70) == 0) level.playLocalSound(pos.getX() + 0.5, pos.getY() + 3, pos.getZ() + 0.5, SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 0.35F, 0.5F, false);
        } else if (b == Props.block("leaking_drum")) {
            if (rng.nextInt(4) == 0) puff(level, st, pos, ParticleTypes.ITEM_SLIME, 8.5, 5, 3.6, 0, 0, 0);
        } else if (b == Props.block("spilled_crucible")) {
            if (rng.nextInt(4) == 0) puff(level, st, pos, ParticleTypes.SMOKE, 4 + rng.nextDouble() * 8, 1.2, 1 + rng.nextDouble() * 3, 0, 0.02, 0);
        } else if (b == Props.block("mould_tray")) {
            if (rng.nextInt(5) == 0) puff(level, st, pos, ParticleTypes.SMOKE, 12.5, 4.3, 10.7, 0, 0.02, 0);
        } else if (b == Props.block("struck_anvil")) {
            if (rng.nextInt(8) == 0) puff(level, st, pos, ParticleTypes.SMOKE, 8, 13.8, 8, 0, 0.015, 0);
        } else if (b == Props.block("ember_furnace")) {
            for (int i = 0; i < 2; i++) puff(level, st, pos, ParticleTypes.FLAME, 9 + rng.nextDouble() * 14, 4 + rng.nextDouble() * 6, 1.2, 0, 0.005, -0.01);
            if (rng.nextInt(2) == 0) puff(level, st, pos, ParticleTypes.LARGE_SMOKE, 21, 32.5, 19, 0, 0.06, 0);
            if (rng.nextInt(10) == 0) puff(level, st, pos, ParticleTypes.LAVA, 16, 6, 1, 0, 0, 0);
            if (rng.nextInt(12) == 0) level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1.0F, 0.8F, false);
        } else if (b == Props.block("great_ladle")) {
            for (int i = 0; i < 2; i++) puff(level, st, pos, ParticleTypes.SMOKE, -14 + rng.nextDouble() * 44, 4.3, -15 + rng.nextDouble() * 13, 0, 0.02, 0);
            if (rng.nextInt(8) == 0) puff(level, st, pos, ParticleTypes.LAVA, 7, 7.5, -10, 0, 0, 0);
            if (rng.nextInt(20) == 0) level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.5F, 0.7F, false);
        } else if (b == Props.block("burst_pipe_run")) {
            if (rng.nextInt(2) == 0) puff(level, st, pos, ParticleTypes.ITEM_SLIME, 10.5, 16, 8, 0, -0.05, 0);
            if (rng.nextInt(5) == 0) puff(level, st, pos, ParticleTypes.ITEM_SLIME, 25.5, 15, 8, 0, -0.05, 0);
        }
    }

    /** Standing in the Great Ladle's spill burns, as magma does; sneaking across it is safe. */
    static void burn(Level level, BlockPos pos, Entity e) {
        if (level.isClientSide || e.isSteppingCarefully() || e.getY() > pos.getY() + 0.3) return;
        if (e instanceof LivingEntity le && !EnchantmentHelper.hasFrostWalker(le)) e.hurt(level.damageSources().hotFloor(), 1.0F);
    }

    /** The Ember Furnace never went out: raw iron, copper or gold held to its mouth comes back an ingot. */
    static InteractionResult smelt(Level level, BlockPos pos, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        Item out = SMELTS.get(held.getItem());
        if (out == null) return InteractionResult.PASS;
        if (!level.isClientSide) {
            if (!player.getAbilities().instabuild) held.shrink(1);
            ItemStack ingot = new ItemStack(out);
            if (!player.getInventory().add(ingot)) player.drop(ingot, false);
            level.playSound(null, pos, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 1.4F);
            if (level instanceof ServerLevel sl) {
                double[] p = at(pos, level.getBlockState(pos), 16, 9, 0);
                sl.sendParticles(ParticleTypes.FLAME, p[0], p[1], p[2], 10, 0.3, 0.2, 0.1, 0.02);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
