package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * Draws the Grinder (0.180.0) with GeckoLib, turned with its block; the fire and the hot lamp glow. The lava in its
 * trough is drawn by the parts along its front row (Grinder.Part), as terrain, so it is the same as a lava pool. Cold, it
 * wears a texture of its own: slag in the trough, dead coals, a dark screen, and nothing that glows.
 */
public class GrinderRenderer extends GeoBlockRenderer<Grinder.Tile> {
    public GrinderRenderer() {
        super(new DefaultedBlockGeoModel<>(new ResourceLocation(Nightblock.MODID, "grinder")));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    private static final ResourceLocation COLD = new ResourceLocation(Nightblock.MODID, "textures/block/grinder_cold.png");

    @Override
    public ResourceLocation getTextureLocation(Grinder.Tile t) {
        return t.getBlockState().getValue(Grinder.LIT) ? super.getTextureLocation(t) : COLD;
    }

    /** Cold, nothing on it glows, so the glow layer is left out. */
    @Override
    public void applyRenderLayers(PoseStack pose, Grinder.Tile t, BakedGeoModel model, RenderType type, MultiBufferSource buffers,
                                  VertexConsumer buffer, float partialTick, int light, int overlay) {
        if (t.getBlockState().getValue(Grinder.LIT)) super.applyRenderLayers(pose, t, model, type, buffers, buffer, partialTick, light, overlay);
    }
}
