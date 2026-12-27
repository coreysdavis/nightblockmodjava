package dev.nightblock.mixin;

import dev.nightblock.Streams;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 0.144.0: the one hook into a fluid's spreading (Streams has the rule). The mod is built without Mixin's annotation
 * processor, so the target is named both ways, as in the dev client (spreadTo) and in a released game (m_6364_).
 */
@Mixin(FlowingFluid.class)
public abstract class FlowingFluidMixin {
    @Inject(method = {"spreadTo", "m_6364_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void nightblock$spreadTo(LevelAccessor level, BlockPos pos, BlockState state, Direction dir, FluidState fluid, CallbackInfo ci) {
        if (dir == Direction.DOWN && Streams.stop(level, pos, fluid)) ci.cancel();
    }
}
