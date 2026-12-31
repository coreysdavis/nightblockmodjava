package dev.nightblock;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Draws the Skull Key Crucible (0.187.0); the molten copper, the coals and the candles glow. */
public class KeyForgeRenderer extends GeoBlockRenderer<KeyForge.Tile> {
    public KeyForgeRenderer() {
        super(new DefaultedBlockGeoModel<>(new ResourceLocation(Nightblock.MODID, "key_forge")));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
