package dev.nightblock.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.nightblock.OutfitsClient;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 0.183.0: armor under an outfit is worn but not drawn. Named both ways, like LimbsMixin. */
@Mixin(HumanoidArmorLayer.class)
public abstract class ArmorLookMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V", remap = false,
            at = @At("HEAD"), cancellable = true)
    private void nightblock$dev(PoseStack pose, MultiBufferSource buf, int light, LivingEntity e, float a, float b, float c, float d, float f, float g, CallbackInfo ci) {
        if (OutfitsClient.hidesArmor(e)) ci.cancel();
    }

    @Inject(method = "m_6494_(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V", remap = false,
            at = @At("HEAD"), cancellable = true)
    private void nightblock$game(PoseStack pose, MultiBufferSource buf, int light, LivingEntity e, float a, float b, float c, float d, float f, float g, CallbackInfo ci) {
        if (OutfitsClient.hidesArmor(e)) ci.cancel();
    }
}
