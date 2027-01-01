package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * GeckoLib's glow layer for a machine (0.189.0), lit as if a lamp stood on it. GeckoLib hands its glowing parts full sky
 * light and no block light. With no shader that does not matter (the emissive shader ignores light), but under a shader
 * pack Oculus draws a block entity's glow as an ordinary block entity, lit by the world: at night full sky light is all
 * but black, so the crucible's copper, the Grinder's fire and the presses' heat showed black. Full block light as well
 * keeps them bright under any pack. Mobs (the traps) go through the pack's eyes program and need none of this.
 */
public class GlowLayer<T extends GeoAnimatable> extends AutoGlowingGeoLayer<T> {
    public GlowLayer(GeoRenderer<T> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack pose, T animatable, BakedGeoModel model, RenderType type, MultiBufferSource buffers, VertexConsumer buffer,
                       float partial, int light, int overlay) {
        RenderType glow = getRenderType(animatable);
        getRenderer().reRender(model, pose, buffers, animatable, glow, buffers.getBuffer(glow), partial, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
    }
}
