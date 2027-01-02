package dev.nightblock.mixin.tacz;

import dev.nightblock.Quickhands;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Quickhands (0.190.0): the reload clock of TaCZ 1.1.6. Every reload - TaCZ's default one for magazines and the gun
 * packs' Lua scripts (the M870's shell-by-shell one among them) - measures its progress with getReloadTime(), the ms
 * since it began; with the perk that reads Quickhands.speed times as much. adjustReloadTime (a script moving its own
 * clock) is scaled back to match, so a script that moves it by one shell's time still moves it by one shell.
 * Only loaded with TaCZ (nightblock.tacz.mixins.json, not required).
 */
@Mixin(targets = "com.tacz.guns.item.ModernKineticGunScriptAPI", remap = false)
public abstract class ReloadClockMixin {
    @Shadow private LivingEntity shooter;

    @Inject(method = "getReloadTime", at = @At("RETURN"), cancellable = true, remap = false)
    private void nightblock$quickhands(CallbackInfoReturnable<Long> cir) {
        float k = Quickhands.speed(shooter);
        if (k != 1F) cir.setReturnValue((long) (cir.getReturnValue() * (double) k));
    }

    @ModifyVariable(method = "adjustReloadTime", at = @At("HEAD"), argsOnly = true, remap = false)
    private long nightblock$quickhandsAdjust(long alpha) {
        float k = Quickhands.speed(shooter);
        return k != 1F ? (long) (alpha / (double) k) : alpha;
    }
}
