package dev.nightblock.mixin;

import dev.nightblock.RopeHook;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 0.190.0: a web does not hold a player a rope is pulling (RopeHook). Named both ways, like FlowingFluidMixin. */
@Mixin(Entity.class)
public abstract class WebMixin {
    @Inject(method = {"makeStuckInBlock", "m_7601_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void nightblock$makeStuckInBlock(CallbackInfo ci) {
        if (RopeHook.onRope((Entity) (Object) this)) ci.cancel();
    }
}
