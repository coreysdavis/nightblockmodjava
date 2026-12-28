package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Client only: the Eclipse Axe spinning through the air (EclipseTools.Thrown). */
public final class EclipseToolsClient {
    private EclipseToolsClient() {}

    static final class ThrownRenderer extends EntityRenderer<EclipseTools.Thrown> {
        private final ItemRenderer items;
        private ItemStack axe;

        ThrownRenderer(EntityRendererProvider.Context c) {
            super(c);
            items = c.getItemRenderer();
        }

        @Override
        public void render(EclipseTools.Thrown t, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            if (axe == null) axe = new ItemStack(EclipseTools.AXE.get());
            pose.pushPose();
            pose.translate(0, 0.45, 0);
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.mulPose(Axis.ZP.rotationDegrees((t.tickCount + partial) * -45));
            pose.scale(0.9F, 0.9F, 0.9F);
            items.renderStatic(axe, ItemDisplayContext.FIXED, 0xF000F0, OverlayTexture.NO_OVERLAY, pose, buffers, t.level(), t.getId());
            pose.popPose();
            super.render(t, yaw, partial, pose, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(EclipseTools.Thrown t) {
            return new ResourceLocation("textures/misc/white.png");
        }
    }
}
