package dev.nightblock.mixin.oculus;

import dev.nightblock.FlashClient;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 0.189.0: tells our shader that it draws our own flashlight. Oculus gives shaders the main hand's item as heldItemId;
 * while FlashClient.shaderBeam() holds it reads FlashClient.FLASH_ID instead (our pack maps no items, so nothing else
 * has that number). Only loaded with Oculus (nightblock.oculus.mixins.json, not required).
 */
@Mixin(targets = "net.irisshaders.iris.uniforms.IdMapUniforms$HeldItemSupplier", remap = false)
public abstract class OculusHeldMixin {
    @Shadow private int intID;
    @Shadow @org.spongepowered.asm.mixin.Final private InteractionHand hand;

    @Inject(method = "update", at = @At("TAIL"), remap = false)
    private void nightblock$flash(CallbackInfo ci) {
        if (hand == InteractionHand.MAIN_HAND && FlashClient.shaderBeam()) intID = FlashClient.FLASH_ID;
    }
}
