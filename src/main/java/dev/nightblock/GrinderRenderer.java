package dev.nightblock;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * Draws the Grinder (0.180.0) with GeckoLib, turned with its block; the fire and the hot lamp glow. The lava in its
 * trough is drawn by the parts along its front row (Grinder.Part), as terrain, so it is the same as a lava pool.
 */
public class GrinderRenderer extends GeoBlockRenderer<Grinder.Tile> {
    public GrinderRenderer() {
        super(new DefaultedBlockGeoModel<>(new ResourceLocation(Nightblock.MODID, "grinder")));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
