package dev.nightblock.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.nightblock.LimbsClient;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 0.154.0: the same for a second skin worn over the first (a drowned's weeds): it has a model of its own. */
@Mixin(RenderLayer.class)
public abstract class LimbsLayerMixin {
    @Inject(method = "coloredCutoutModelCopyLayerRender", remap = false,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V", shift = At.Shift.AFTER, remap = false))
    private static void nightblock$dev(EntityModel<?> parent, EntityModel<?> own, ResourceLocation skin, PoseStack pose, MultiBufferSource buf, int light, LivingEntity e,
                                       float a, float b, float c, float d, float f, float partial, float r, float g, float bl, CallbackInfo ci) {
        LimbsClient.pose(e, own, partial, null);
    }

    @Inject(method = "m_117359_", remap = false,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;m_6973_(Lnet/minecraft/world/entity/Entity;FFFFF)V", shift = At.Shift.AFTER, remap = false))
    private static void nightblock$game(EntityModel<?> parent, EntityModel<?> own, ResourceLocation skin, PoseStack pose, MultiBufferSource buf, int light, LivingEntity e,
                                        float a, float b, float c, float d, float f, float partial, float r, float g, float bl, CallbackInfo ci) {
        LimbsClient.pose(e, own, partial, null);
    }
}
