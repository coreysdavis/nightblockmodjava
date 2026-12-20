package dev.nightblock;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Draws the night traps (NightTrap) with GeckoLib: one model, texture and animation set per kind; the lamp glows. */
public class TrapRenderer extends GeoEntityRenderer<NightTrap> {
    public TrapRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model());
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        shadowRadius = 0.0F;
    }

    static final class Model extends GeoModel<NightTrap> {
        private static ResourceLocation rl(String path) {
            return new ResourceLocation(Nightblock.MODID, path);
        }

        @Override
        public ResourceLocation getModelResource(NightTrap t) {
            return rl("geo/" + t.kind().id + ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(NightTrap t) {
            return rl("textures/entity/" + t.kind().id + ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(NightTrap t) {
            return rl("animations/" + t.kind().id + ".animation.json");
        }
    }
}
