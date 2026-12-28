package dev.nightblock.mixin.client;

import dev.nightblock.DarkClient;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** 0.172.0: where no sky reaches, the lightmap is worked out with the brightness DarkClient gives. Named both ways, like LimbsMixin. */
@Mixin(LightTexture.class)
public abstract class DarkMixin {
    @Redirect(method = "updateLightTexture(F)V", remap = false,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;gamma()Lnet/minecraft/client/OptionInstance;", remap = false))
    private OptionInstance<Double> nightblock$dev(Options o) {
        return DarkClient.gamma(o.gamma());
    }

    @Redirect(method = "m_109881_(F)V", remap = false,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;m_231927_()Lnet/minecraft/client/OptionInstance;", remap = false))
    private OptionInstance<Double> nightblock$game(Options o) {
        return DarkClient.gamma(o.gamma());
    }

    /** 0.173.0: down in the dark, firelight is warmer, reaches further and is never quite still. */
    @Redirect(method = "updateLightTexture(F)V", remap = false,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/DynamicTexture;upload()V", remap = false))
    private void nightblock$devFire(DynamicTexture t) {
        DarkClient.fire(t.getPixels());
        t.upload();
    }

    @Redirect(method = "m_109881_(F)V", remap = false,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/DynamicTexture;m_117985_()V", remap = false))
    private void nightblock$gameFire(DynamicTexture t) {
        DarkClient.fire(t.getPixels());
        t.upload();
    }
}
