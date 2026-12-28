package dev.nightblock.mixin;

import dev.nightblock.WornHook;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 0.164.0: a crowd does not shove whoever wears Heavy Boots. Named both ways, like FlowingFluidMixin. */
@Mixin(LivingEntity.class)
public abstract class PushMixin {
    @Inject(method = {"isPushable", "m_6094_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void nightblock$isPushable(CallbackInfoReturnable<Boolean> ci) {
        if ((Object) this instanceof Player p && WornHook.planted(p)) ci.setReturnValue(false);
    }
}
