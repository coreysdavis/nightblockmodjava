package dev.nightblock;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Draws the Grinder (0.180.0) with GeckoLib, turned with its block; the lava, the fire and the hot lamp glow. */
public class GrinderRenderer extends GeoBlockRenderer<Grinder.Tile> {
    public GrinderRenderer() {
        super(new DefaultedBlockGeoModel<>(new ResourceLocation(Nightblock.MODID, "grinder")));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
