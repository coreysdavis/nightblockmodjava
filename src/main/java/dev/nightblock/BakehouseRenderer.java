package dev.nightblock;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Draws the Bakehouse's oven and door (0.182.0) with GeckoLib, turned with their blocks; the oven's fire glows. */
public class BakehouseRenderer<T extends BlockEntity & GeoBlockEntity> extends GeoBlockRenderer<T> {
    public BakehouseRenderer(String model, boolean glows) {
        super(new DefaultedBlockGeoModel<>(new ResourceLocation(Nightblock.MODID, model)));
        if (glows) addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    /** The walk-ins' doors: each block its own model (0.184.0). */
    static final class Doors extends GeoBlockRenderer<Bakehouse.DoorTile> {
        Doors() {
            super(new software.bernie.geckolib.model.GeoModel<>() {
                @Override
                public ResourceLocation getModelResource(Bakehouse.DoorTile t) {
                    return new ResourceLocation(Nightblock.MODID, "geo/block/" + t.model + ".geo.json");
                }

                @Override
                public ResourceLocation getTextureResource(Bakehouse.DoorTile t) {
                    return new ResourceLocation(Nightblock.MODID, "textures/block/" + t.model + ".png");
                }

                @Override
                public ResourceLocation getAnimationResource(Bakehouse.DoorTile t) {
                    return new ResourceLocation(Nightblock.MODID, "animations/block/" + t.model + ".animation.json");
                }
            });
            // What burns or shines on them. GeckoLib refuses a texture that has no glow mask, so only those that have one.
            addRenderLayer(new AutoGlowingGeoLayer<>(this) {
                private final java.util.Map<String, Boolean> lit = new java.util.HashMap<>();

                @Override
                public void render(com.mojang.blaze3d.vertex.PoseStack pose, Bakehouse.DoorTile t, software.bernie.geckolib.cache.object.BakedGeoModel model, net.minecraft.client.renderer.RenderType type,
                                   net.minecraft.client.renderer.MultiBufferSource buffers, com.mojang.blaze3d.vertex.VertexConsumer buffer, float partial, int light, int overlay) {
                    if (lit.computeIfAbsent(t.model, m -> net.minecraft.client.Minecraft.getInstance().getResourceManager()
                            .getResource(new ResourceLocation(Nightblock.MODID, "textures/block/" + m + "_glowmask.png")).isPresent()))
                        super.render(pose, t, model, type, buffers, buffer, partial, light, overlay);
                }
            });
        }
    }
}
