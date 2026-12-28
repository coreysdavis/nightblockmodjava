package dev.nightblock.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.nightblock.LimbsClient;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 0.154.0: a monster's model has just taken its pose; LimbsClient takes off what it has lost. Named both ways, like FlowingFluidMixin. */
@Mixin(LivingEntityRenderer.class)
public abstract class LimbsMixin {
    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", remap = false,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V", shift = At.Shift.AFTER, remap = false))
    private void nightblock$dev(LivingEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light, CallbackInfo ci) {
        nightblock$pose(e, partial, pose);
    }

    @Inject(method = "m_7392_(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", remap = false,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;m_6973_(Lnet/minecraft/world/entity/Entity;FFFFF)V", shift = At.Shift.AFTER, remap = false))
    private void nightblock$game(LivingEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light, CallbackInfo ci) {
        nightblock$pose(e, partial, pose);
    }

    private void nightblock$pose(LivingEntity e, float partial, PoseStack pose) {
        EntityModel<?> m = ((LivingEntityRenderer<?, ?>) (Object) this).getModel();
        LimbsClient.pose(e, m, partial, pose);
    }
}
