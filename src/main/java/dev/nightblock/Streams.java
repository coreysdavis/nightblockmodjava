package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.material.FluidState;

/**
 * Streams over the void (0.144.0). Water or lava that runs over an island's edge used to fall for ever, a thin line
 * down into the void. Now a stream falls at most {@code fluidFallLimit} blocks; if nothing lies within
 * {@code fluidLandingRange} blocks below it there, it goes no further and its end breaks up into spray (mist and drips,
 * or embers and smoke). With ground in range (a lower island, a ledge) it falls on and lands as ever. Only in the
 * islands' world (the overworld); 0 as the limit is vanilla. The hook is FlowingFluidMixin.
 */
public final class Streams {
    private Streams() {
    }

    /** Called as a fluid at pos's top is about to fall into pos: whether it stops instead. */
    public static boolean stop(LevelAccessor la, BlockPos pos, FluidState fluid) {
        if (!(la instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return false;
        int limit = NbConfig.settings.fluidFallLimit;
        if (limit <= 0) return false;
        // How far it has fallen already: the run of the same fluid straight up from here.
        int fallen = 0;
        BlockPos.MutableBlockPos p = pos.mutable();
        while (fallen <= limit) {
            p.move(0, 1, 0);
            if (!level.getFluidState(p).getType().isSame(fluid.getType())) break;
            fallen++;
        }
        if (fallen < limit) return false;
        // Somewhere to land within range: anything but air below.
        int range = Math.max(0, NbConfig.settings.fluidLandingRange);
        p.set(pos);
        for (int k = 0; k <= range && p.getY() > level.getMinBuildHeight(); k++) {
            if (!level.getBlockState(p).isAir()) return false;
            p.move(0, -1, 0);
        }
        // It stops: the spray at its end, and another look in a while so the spray keeps coming (and the stream picks
        // up again if ground comes under it).
        boolean lava = fluid.is(FluidTags.LAVA);
        double x = pos.getX() + 0.5, y = pos.getY() + 0.9, z = pos.getZ() + 0.5;
        if (lava) {
            level.sendParticles(ParticleTypes.FALLING_LAVA, x, y, z, 3, 0.3, 0.1, 0.3, 0);
            level.sendParticles(ParticleTypes.SMOKE, x, y, z, 2, 0.25, 0.1, 0.25, 0.01);
            if (level.random.nextInt(4) == 0) level.sendParticles(ParticleTypes.LAVA, x, y, z, 1, 0.2, 0.1, 0.2, 0);
        } else {
            level.sendParticles(ParticleTypes.FALLING_WATER, x, y, z, 6, 0.35, 0.1, 0.35, 0);
            level.sendParticles(ParticleTypes.SPLASH, x, y + 0.1, z, 4, 0.3, 0.05, 0.3, 0);
            level.sendParticles(ParticleTypes.CLOUD, x, y, z, 1, 0.3, 0.1, 0.3, 0.005);
        }
        level.scheduleTick(pos.above(), fluid.getType(), lava ? 20 : 10);
        return true;
    }
}
