package dev.nightblock;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * Draws an animated vending machine (0.182.0, Vending) with GeckoLib, turned with its block. Its texture is
 * textures/block/<model>_anim.png, so the flat model's own texture can stay as the item's picture; the tonic, the heart
 * and the lamp glow.
 */
public class VendingRenderer extends GeoBlockRenderer<Vending.Tile> {
    public VendingRenderer() {
        super(new DefaultedBlockGeoModel<Vending.Tile>(new ResourceLocation(Nightblock.MODID, "perk_vigor")) {
            @Override
            public ResourceLocation getModelResource(Vending.Tile t) {
                return new ResourceLocation(Nightblock.MODID, "geo/block/" + t.model + ".geo.json");
            }

            @Override
            public ResourceLocation getTextureResource(Vending.Tile t) {
                return new ResourceLocation(Nightblock.MODID, "textures/block/" + t.model + "_anim.png");
            }

            @Override
            public ResourceLocation getAnimationResource(Vending.Tile t) {
                return new ResourceLocation(Nightblock.MODID, "animations/block/" + t.model + ".animation.json");
            }
        });
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
