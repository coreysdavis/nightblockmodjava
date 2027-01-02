package dev.nightblock.mixin.client;

import dev.nightblock.PickupLabels;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * 0.190.0: a pickup is drawn fully lit, as if it gave its own light: in the dark it still shows, and Nightblock Lite and
 * High take full light on an entity as glowing (and give it a halo on High), as they do a machine's glow. Named both
 * ways, like LimbsMixin.
 */
@Mixin(ItemEntityRenderer.class)
public abstract class PickupGlowMixin {
    @ModifyVariable(method = {"render(Lnet/minecraft/world/entity/item/ItemEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            "m_7392_(Lnet/minecraft/world/entity/item/ItemEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
            at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false)
    private int nightblock$light(int light, ItemEntity item) {
        return PickupLabels.pickup(item) ? 0xF000F0 : light;
    }
}
