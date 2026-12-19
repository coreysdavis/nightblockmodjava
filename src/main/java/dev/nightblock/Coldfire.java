package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Coldfire (0.50.0). Coffin boards give no heat - a furnace burns them up all the same, but what comes out is Psycoke,
 * a lump of the cold that was in the wood. Psycoke on a stick makes Coldfire Torches: a green flame that lights a little
 * less than a torch, and that shows the horde up - every wave monster within coldfireRadius (6) of one glows, so it can
 * be seen through walls and in the dark.
 */
final class Coldfire {
    private Coldfire() {}

    static final int EVERY = 20;

    /** Mark the horde near a torch at pos, and come back in a second. */
    static void mark(ServerLevel level, BlockPos pos, net.minecraft.world.level.block.Block self) {
        int r = NbConfig.settings.coldfireRadius;
        if (r > 0) {
            for (Mob m : level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(r),
                    m -> m.isAlive() && m.getPersistentData().getBoolean(Game.WAVE))) {
                m.addEffect(new MobEffectInstance(MobEffects.GLOWING, EVERY * 2 + 5, 0, false, false));
            }
        }
        level.scheduleTick(pos, self, EVERY);
    }

    static void flame(Level level, double x, double y, double z, RandomSource rng) {
        level.addParticle(ModContent.BOARD_WISP.get(), x, y, z, 0, 0.004 + rng.nextDouble() * 0.006, 0);
        if (rng.nextInt(3) == 0) level.addParticle(ParticleTypes.SMOKE, x, y, z, 0, 0, 0);
    }

    static final class Torch extends TorchBlock {
        Torch(Properties p) {
            super(p, ParticleTypes.SOUL_FIRE_FLAME);
        }

        @Override
        public void onPlace(BlockState st, Level level, BlockPos pos, BlockState old, boolean moving) {
            super.onPlace(st, level, pos, old, moving);
            if (!level.isClientSide) level.scheduleTick(pos, this, EVERY);
        }

        @Override
        public void tick(BlockState st, ServerLevel level, BlockPos pos, RandomSource rng) {
            mark(level, pos, this);
        }

        @Override
        public void animateTick(BlockState st, Level level, BlockPos pos, RandomSource rng) {
            flame(level, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, rng);
        }
    }

    static final class WallTorch extends WallTorchBlock {
        WallTorch(Properties p) {
            super(p, ParticleTypes.SOUL_FIRE_FLAME);
        }

        @Override
        public void onPlace(BlockState st, Level level, BlockPos pos, BlockState old, boolean moving) {
            super.onPlace(st, level, pos, old, moving);
            if (!level.isClientSide) level.scheduleTick(pos, this, EVERY);
        }

        @Override
        public void tick(BlockState st, ServerLevel level, BlockPos pos, RandomSource rng) {
            mark(level, pos, this);
        }

        @Override
        public void animateTick(BlockState st, Level level, BlockPos pos, RandomSource rng) {
            net.minecraft.core.Direction d = st.getValue(FACING).getOpposite();
            flame(level, pos.getX() + 0.5 + 0.27 * d.getStepX(), pos.getY() + 0.92, pos.getZ() + 0.5 + 0.27 * d.getStepZ(), rng);
        }
    }
}
