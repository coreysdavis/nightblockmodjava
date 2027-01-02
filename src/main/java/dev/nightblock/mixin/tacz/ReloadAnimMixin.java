package dev.nightblock.mixin.tacz;

import dev.nightblock.Quickhands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Quickhands (0.190.0): the hands. TaCZ plays a gun's first-person animations through ObjectAnimationRunner, moving
 * each on by the real time since its last frame; a reload animation ("reload_empty", "reload_tactical", a shotgun's
 * "reload_intro" / "reload_loop" / "reload_end", a pack's own "reload...") moves as fast as the held gun's reload
 * (Quickhands.clientSpeed(stack): the shell speed for a gun that loads shell by shell).
 * Sounds keyed to the animation come on its faster timeline too. The blend into and out of it is left as it is.
 * TaCZ is not compiled against, so the animation's name is read once per runner by reflection.
 */
@Mixin(targets = "com.tacz.guns.api.client.animation.ObjectAnimationRunner", remap = false)
public abstract class ReloadAnimMixin {
    @Unique private static java.lang.reflect.Field nightblock$animation, nightblock$name;
    @Unique private static boolean nightblock$broken;
    /** 0 not yet known, 1 a reload animation, 2 any other. */
    @Unique private byte nightblock$reload;

    @ModifyVariable(method = "updateProgress", at = @At("HEAD"), argsOnly = true, remap = false)
    private long nightblock$quickhands(long alpha) {
        if ((Quickhands.clientSpeed == 1F && Quickhands.clientShellSpeed == 1F) || alpha <= 0) return alpha;
        if (nightblock$reload == 0) nightblock$reload = nightblock$isReload() ? (byte) 1 : (byte) 2;
        if (nightblock$reload != 1) return alpha;
        net.minecraft.client.player.LocalPlayer p = net.minecraft.client.Minecraft.getInstance().player;
        float k = p == null ? 1F : Quickhands.clientSpeed(p.getMainHandItem());
        return k != 1F ? (long) (alpha * (double) k) : alpha;
    }

    @Unique
    private boolean nightblock$isReload() {
        if (nightblock$broken) return false;
        try {
            if (nightblock$animation == null) {
                java.lang.reflect.Field a = Class.forName("com.tacz.guns.api.client.animation.ObjectAnimationRunner").getDeclaredField("animation");
                a.setAccessible(true);
                java.lang.reflect.Field n = a.getType().getField("name");
                nightblock$name = n;
                nightblock$animation = a;
            }
            Object anim = nightblock$animation.get(this);
            Object name = anim == null ? null : nightblock$name.get(anim);
            return name instanceof String s && s.startsWith("reload");
        } catch (ReflectiveOperationException | RuntimeException e) {
            nightblock$broken = true;
            dev.nightblock.Nightblock.LOG.warn("Quickhands: TaCZ's animation runner is not as expected, reload animations keep their speed ({})", e.toString());
            return false;
        }
    }
}
