package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.VillagerProfessionLayer;
import net.minecraft.resources.ResourceLocation;

/** Client only: a shopkeeper looks like a villager in its trade's clothes (and takes on whatever a resource pack gives villagers). */
public class KeeperRenderer extends MobRenderer<Keepers.Keeper, VillagerModel<Keepers.Keeper>> {
    private static final ResourceLocation SKIN = new ResourceLocation("textures/entity/villager/villager.png");

    public KeeperRenderer(EntityRendererProvider.Context c) {
        super(c, new VillagerModel<>(c.bakeLayer(ModelLayers.VILLAGER)), 0.5F);
        addLayer(new CustomHeadLayer<>(this, c.getModelSet(), c.getItemInHandRenderer()));
        addLayer(new VillagerProfessionLayer<>(this, c.getResourceManager(), "villager"));
    }

    @Override
    public ResourceLocation getTextureLocation(Keepers.Keeper k) {
        return SKIN;
    }

    @Override
    protected void scale(Keepers.Keeper k, PoseStack pose, float partial) {
        pose.scale(0.9375F, 0.9375F, 0.9375F);
    }
}
