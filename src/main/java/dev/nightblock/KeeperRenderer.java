package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.VillagerProfessionLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.npc.VillagerProfession;

/**
 * Client only: a shopkeeper is drawn as the Peddler (Nightblock's own figure, in a colour for its trade), or, when the
 * server's keeperLook setting says "villager", as a villager in its trade's clothes.
 */
public class KeeperRenderer extends EntityRenderer<Keepers.Keeper> {
    private final Peddler.Renderer<Keepers.Keeper> peddler;
    private final Plain plain;

    public KeeperRenderer(EntityRendererProvider.Context c) {
        super(c);
        this.peddler = new Peddler.Renderer<>(c, KeeperRenderer::look);
        this.plain = new Plain(c);
    }

    /** Which of the Peddler's colours goes with a trade. */
    static String look(Keepers.Keeper k) {
        VillagerProfession p = k.getVillagerData().getProfession();
        if (p == VillagerProfession.FARMER || p == VillagerProfession.BUTCHER || p == VillagerProfession.FISHERMAN || p == VillagerProfession.SHEPHERD) return "peddler_farmer";
        if (p == VillagerProfession.ARMORER || p == VillagerProfession.TOOLSMITH || p == VillagerProfession.WEAPONSMITH || p == VillagerProfession.MASON) return "peddler_smith";
        if (p == VillagerProfession.CLERIC) return "peddler_brewer";
        if (p == VillagerProfession.FLETCHER || p == VillagerProfession.LEATHERWORKER) return "peddler_gunner";
        if (p == VillagerProfession.LIBRARIAN || p == VillagerProfession.CARTOGRAPHER) return "peddler_star";
        return "peddler";
    }

    @Override
    public void render(Keepers.Keeper k, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (k.plain()) plain.render(k, yaw, partial, pose, buffers, light);
        else peddler.render(k, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(Keepers.Keeper k) {
        return k.plain() ? plain.getTextureLocation(k) : peddler.getTextureLocation(k);
    }

    private static final class Plain extends MobRenderer<Keepers.Keeper, VillagerModel<Keepers.Keeper>> {
        private static final ResourceLocation SKIN = new ResourceLocation("textures/entity/villager/villager.png");

        Plain(EntityRendererProvider.Context c) {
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
}
