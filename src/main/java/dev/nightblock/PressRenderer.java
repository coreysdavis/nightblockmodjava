package dev.nightblock;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

import java.util.EnumMap;
import java.util.Map;

/** Draws the Cartridge Presses (0.183.0) with GeckoLib, one model with a texture for each metal; the molten copper, the candles and the skull's eyes glow. */
public class PressRenderer extends GeoBlockRenderer<Press.Tile> {
    private static final Map<Press.Metal, ResourceLocation> TEXTURES = new EnumMap<>(Press.Metal.class);

    static {
        for (Press.Metal m : Press.Metal.values()) TEXTURES.put(m, new ResourceLocation(Nightblock.MODID,
                "textures/block/press" + (m == Press.Metal.COPPER ? "" : "_" + m.id) + ".png"));
    }

    public PressRenderer() {
        super(new DefaultedBlockGeoModel<Press.Tile>(new ResourceLocation(Nightblock.MODID, "press")) {
            @Override
            public ResourceLocation getTextureResource(Press.Tile t) {
                BlockState st = t.getBlockState();
                return TEXTURES.get(st.hasProperty(Press.METAL) ? st.getValue(Press.METAL) : Press.Metal.COPPER);
            }
        });
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
