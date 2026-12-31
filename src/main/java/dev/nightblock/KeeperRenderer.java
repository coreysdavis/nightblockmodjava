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
    /** Only its face is wanted, for a picture: no shutter, no name. */
    static boolean portrait;
    /** One for every look that has a body of its own. */
    private final java.util.Map<String, KeeperModel.Renderer> own = new java.util.HashMap<>();

    public KeeperRenderer(EntityRendererProvider.Context c) {
        super(c);
        this.peddler = new Peddler.Renderer<>(c, KeeperRenderer::look);
        this.plain = new Plain(c);
        for (String look : KeeperMeshes.LOOKS) own.put(look, new KeeperModel.Renderer(c, look));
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
        // 0.184.0: the leech doctor steps back from his counter, wares and all, as the wagon's side folds up in front of him.
        boolean place = !portrait && k.ownShutter();              // in the menu (KeeperScreen) he stands as he is
        float back = place && "brewer_road".equals(k.look()) ? k.shutter(partial) * 0.8F : 0;
        pose.pushPose();
        // The well mason goes back down, arms and all, before the lid goes on.
        float sunk = place && "mason_garden".equals(k.look()) ? k.shutter(partial) * 1.6F : 0;
        // The tinker goes back down in his box. The shadow is on his wall, which stands further back than a booth's, and goes out with the light.
        if (place && ("tinker_foundry".equals(k.look()) || "collector_cemetery".equals(k.look()))) sunk = k.shutter(partial) * ("tinker_foundry".equals(k.look()) ? 1.7F : 2.0F);   // and the grave robber under his boards
        if (place && "painter_foundry".equals(k.look())) {
            if (k.shutter(partial) > 0.9F) {
                pose.popPose();
                return;
            }
            back = 0.57F;
        }
        pose.translate(-k.front().getStepX() * back, -sunk, -k.front().getStepZ() * back);
        if (k.plain()) plain.render(k, yaw, partial, pose, buffers, light);
        else if (own.containsKey(k.look())) own.get(k.look()).render(k, yaw, partial, pose, buffers, light);
        else peddler.render(k, yaw, partial, pose, buffers, light);
        pose.popPose();
        if (!portrait && !place) ShutterRenderer.render(k, partial, pose, buffers, light);   // 0.184.0: a place of its own does its own shutting (Closings)
    }

    @Override
    public boolean shouldRender(Keepers.Keeper k, net.minecraft.client.renderer.culling.Frustum f, double x, double y, double z) {
        KeeperModel.Renderer r = k.plain() ? null : own.get(k.look());
        return r == null ? k.shouldRender(x, y, z) && f.isVisible(k.getBoundingBox().inflate(1.6)) : r.shouldRender(k, f, x, y, z);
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
