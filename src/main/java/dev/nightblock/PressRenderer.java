package dev.nightblock;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Draws the Crypt's Cartridge Press (0.183.0) with GeckoLib; the molten copper, the candles and the skull's eyes glow. */
public class PressRenderer extends GeoBlockRenderer<Press.Tile> {
    public PressRenderer() {
        super(new DefaultedBlockGeoModel<>(new ResourceLocation(Nightblock.MODID, "press")));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
