package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Client only: the Coffinwright (0.47.0). A hooded ghost with no legs: a body that thins into three trailing wisps, a
 * ragged shroud behind, two long arms with longer fingers held out in front of it. It bobs as it floats, its wisps
 * ripple and sway, it leans into its drift, and when it lays a board both arms sweep down to its feet and the hood
 * bows after them.
 */
public final class CoffinwrightModel extends EntityModel<Coffinwright> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "coffinwright"), "main");
    static final ResourceLocation TEXTURE = new ResourceLocation(Nightblock.MODID, "textures/entity/coffinwright.png");
    static final ResourceLocation EYES = new ResourceLocation(Nightblock.MODID, "textures/entity/coffinwright_eyes.png");

    private final ModelPart root, body, head, rightArm, leftArm, rightHand, leftHand, tail1, tail2, tail3, shroud;

    public CoffinwrightModel(ModelPart root) {
        super(RenderType::entityTranslucent);
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.rightArm = body.getChild("right_arm");
        this.leftArm = body.getChild("left_arm");
        this.rightHand = rightArm.getChild("fingers");
        this.leftHand = leftArm.getChild("fingers");
        this.tail1 = body.getChild("tail1");
        this.tail2 = tail1.getChild("tail2");
        this.tail3 = tail2.getChild("tail3");
        this.shroud = body.getChild("shroud");
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Model space: y down, 24 at the feet. Its hood tops out about 2 blocks up; the wisps trail to just off the ground.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 18).addBox(-4.0F, 0.0F, -2.5F, 8.0F, 10.0F, 5.0F),
                PartPose.offset(0.0F, -4.0F, 0.0F));
        body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -9.0F, -4.5F, 9.0F, 9.0F, 9.0F),
                PartPose.offset(0.0F, 0.5F, 0.0F));
        PartDefinition ra = body.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(36, 0).addBox(-2.0F, -1.0F, -1.5F, 3.0F, 14.0F, 3.0F),
                PartPose.offset(-5.0F, 1.5F, 0.0F));
        ra.addOrReplaceChild("fingers", CubeListBuilder.create().texOffs(36, 18).addBox(-2.0F, 0.0F, -1.5F, 3.0F, 5.0F, 1.0F)
                .texOffs(36, 18).addBox(-2.0F, 0.0F, 0.5F, 3.0F, 5.0F, 1.0F), PartPose.offset(0.0F, 12.5F, 0.0F));
        PartDefinition la = body.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(48, 0).mirror().addBox(-1.0F, -1.0F, -1.5F, 3.0F, 14.0F, 3.0F),
                PartPose.offset(5.0F, 1.5F, 0.0F));
        la.addOrReplaceChild("fingers", CubeListBuilder.create().texOffs(46, 18).mirror().addBox(-1.0F, 0.0F, -1.5F, 3.0F, 5.0F, 1.0F)
                .texOffs(46, 18).mirror().addBox(-1.0F, 0.0F, 0.5F, 3.0F, 5.0F, 1.0F), PartPose.offset(0.0F, 12.5F, 0.0F));
        PartDefinition t1 = body.addOrReplaceChild("tail1", CubeListBuilder.create().texOffs(0, 34).addBox(-3.5F, 0.0F, -2.0F, 7.0F, 6.0F, 4.0F),
                PartPose.offset(0.0F, 9.5F, 0.0F));
        PartDefinition t2 = t1.addOrReplaceChild("tail2", CubeListBuilder.create().texOffs(24, 34).addBox(-2.5F, 0.0F, -1.5F, 5.0F, 6.0F, 3.0F),
                PartPose.offset(0.0F, 5.5F, 0.0F));
        t2.addOrReplaceChild("tail3", CubeListBuilder.create().texOffs(42, 34).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 6.0F, 2.0F),
                PartPose.offset(0.0F, 5.5F, 0.0F));
        body.addOrReplaceChild("shroud", CubeListBuilder.create().texOffs(0, 46).addBox(-4.5F, 0.0F, 0.0F, 9.0F, 16.0F, 0.0F, new CubeDeformation(0.01F)),
                PartPose.offset(0.0F, -0.5F, 2.7F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(Coffinwright e, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        // Laying a board: 0 just laid, rising to 1 over 16 ticks; the arms sweep down and come back.
        float since = age - e.layTick;
        float lay = since >= 0 && since < 16 ? Mth.sin(since / 16.0F * Mth.PI) : 0;
        float drift = Mth.clamp(limbSwingAmount * 2.5F, 0, 1);
        float bob = Mth.sin(age * 0.09F);

        body.y = -4.0F + bob * 1.2F;
        body.xRot = 0.12F + drift * 0.32F + lay * 0.35F;
        body.zRot = Mth.sin(age * 0.05F) * 0.05F;

        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.7F + lay * 0.55F;
        head.zRot = Mth.sin(age * 0.037F) * 0.08F;

        // Arms held out in front, reaching, the fingers working; for a board they sweep down to its feet.
        float reach = -1.25F + Mth.sin(age * 0.07F) * 0.12F;
        rightArm.xRot = Mth.lerp(lay, reach + Mth.sin(age * 0.11F) * 0.08F, 0.35F);
        leftArm.xRot = Mth.lerp(lay, reach + Mth.sin(age * 0.11F + 1.7F) * 0.08F, 0.35F);
        rightArm.zRot = 0.12F + Mth.sin(age * 0.06F) * 0.05F - lay * 0.15F;
        leftArm.zRot = -0.12F - Mth.sin(age * 0.06F + 1) * 0.05F + lay * 0.15F;
        rightArm.yRot = -lay * 0.25F;
        leftArm.yRot = lay * 0.25F;
        rightHand.xRot = 0.25F + Mth.sin(age * 0.21F) * 0.3F + lay * 0.5F;
        leftHand.xRot = 0.25F + Mth.sin(age * 0.21F + 2.2F) * 0.3F + lay * 0.5F;

        // The wisps ripple back along themselves and trail behind as it drifts.
        float w = age * 0.13F;
        tail1.xRot = 0.15F + drift * 0.35F + Mth.sin(w) * 0.12F;
        tail2.xRot = 0.15F + drift * 0.25F + Mth.sin(w - 0.9F) * 0.18F;
        tail3.xRot = 0.15F + drift * 0.2F + Mth.sin(w - 1.8F) * 0.25F;
        tail1.zRot = Mth.sin(w * 0.7F) * 0.08F;
        tail2.zRot = Mth.sin(w * 0.7F - 0.9F) * 0.12F;
        tail3.zRot = Mth.sin(w * 0.7F - 1.8F) * 0.16F;
        shroud.xRot = 0.1F + drift * 0.45F + Mth.sin(age * 0.1F + 0.5F) * 0.08F;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buf, int light, int overlay, float r, float g, float b, float a) {
        root.render(pose, buf, light, overlay, r, g, b, a * 0.88F);
    }

    static final class Renderer extends MobRenderer<Coffinwright, CoffinwrightModel> {
        Renderer(EntityRendererProvider.Context ctx) {
            super(ctx, new CoffinwrightModel(ctx.bakeLayer(LAYER)), 0.0F);
            addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return RenderType.eyes(EYES);
                }
            });
        }

        @Override
        public ResourceLocation getTextureLocation(Coffinwright e) {
            return TEXTURE;
        }

        @Override
        protected void scale(Coffinwright e, PoseStack pose, float partialTick) {
            pose.scale(1.1F, 1.1F, 1.1F);
        }
    }
}
