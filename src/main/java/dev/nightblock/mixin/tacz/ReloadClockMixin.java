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
 * clock) is scaled back to match, so a script that moves it by one shell's time still moves it by one shell. A gun
 * that reloads shell by shell (Quickhands.shellByShell) takes the shell speed.
 * Only loaded with TaCZ (nightblock.tacz.mixins.json, not required).
 */
@Mixin(targets = "com.tacz.guns.item.ModernKineticGunScriptAPI", remap = false)
public abstract class ReloadClockMixin {
    @Shadow private LivingEntity shooter;

    @org.spongepowered.asm.mixin.Unique private static java.lang.reflect.Method nightblock$gunIndex;

    @org.spongepowered.asm.mixin.Unique
    private float nightblock$speed() {
        if (shooter == null) return 1F;
        Object index;
        try {
            if (nightblock$gunIndex == null) nightblock$gunIndex = Class.forName("com.tacz.guns.item.ModernKineticGunScriptAPI").getMethod("getGunIndex");
            index = nightblock$gunIndex.invoke(this);
        } catch (ReflectiveOperationException | RuntimeException e) {
            index = null;
        }
        return Quickhands.speed(shooter, Quickhands.shellByShell(index));
    }

    @Inject(method = "getReloadTime", at = @At("RETURN"), cancellable = true, remap = false)
    private void nightblock$quickhands(CallbackInfoReturnable<Long> cir) {
        float k = nightblock$speed();
        if (k != 1F) cir.setReturnValue((long) (cir.getReturnValue() * (double) k));
    }

    @ModifyVariable(method = "adjustReloadTime", at = @At("HEAD"), argsOnly = true, remap = false)
    private long nightblock$quickhandsAdjust(long alpha) {
        float k = nightblock$speed();
        return k != 1F ? (long) (alpha / (double) k) : alpha;
    }
}
