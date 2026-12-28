package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** How the Midwife and her sacks look (0.170.0). */
final class MidwifeClient {
    private MidwifeClient() {}

    private static final ResourceLocation SKIN = new ResourceLocation(Nightblock.MODID, "textures/entity/midwife.png");

    /** Tall and thin, on the plain human body, in her own clothes. */
    static final class Renderer extends HumanoidMobRenderer<Midwife.Boss, HumanoidModel<Midwife.Boss>> {
        Renderer(EntityRendererProvider.Context ctx) {
            super(ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.ZOMBIE)), 0.45F);
        }

        @Override
        protected void scale(Midwife.Boss m, PoseStack pose, float partial) {
            pose.scale(0.92F, 1.32F, 0.92F);
        }

        @Override
        public ResourceLocation getTextureLocation(Midwife.Boss m) {
            return SKIN;
        }
    }

    /** A sack: swells as it comes due, and throbs faster. */
    static final class SackRenderer extends EntityRenderer<Midwife.Sack> {
        SackRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
            shadowRadius = 0.4F;
        }

        @Override
        public void render(Midwife.Sack k, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light) {
            float age = k.age(), t = k.tickCount + partial;
            float beat = 1 + Mth.sin(t * (0.15F + age * 0.6F)) * (0.03F + age * 0.06F);
            float grow = 0.75F + age * 0.55F;
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-k.getYRot()));
            pose.scale(grow * beat * 2, grow * (2 - beat) * 2, grow * beat * 2);
            pose.translate(0, 0.25, 0);
            Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(Midwife.SACK_LOOK.get()), ItemDisplayContext.FIXED, light,
                    LivingEntityRenderer.getOverlayCoords(k, 0), pose, buf, k.level(), k.getId());
            pose.popPose();
            super.render(k, yaw, partial, pose, buf, light);
        }

        @Override
        @SuppressWarnings("deprecation")
        public ResourceLocation getTextureLocation(Midwife.Sack k) {
            return TextureAtlas.LOCATION_BLOCKS;
        }
    }
}
