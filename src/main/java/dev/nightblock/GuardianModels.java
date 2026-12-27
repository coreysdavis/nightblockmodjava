package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.client.event.EntityRenderersEvent;

/**
 * Client only: the guardians' own bodies (0.140.0, see Guardians). Skins are painted by tools/make_wardens.py (128x64,
 * plus a "_eyes" glow layer). Model space as for mobs: y grows downwards and y=24 is the feet; drawn 1.4 times as big.
 */
public final class GuardianModels {
    private GuardianModels() {}

    private static final ModelLayerLocation TOLL = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "tollkeeper"), "main");

    private static ResourceLocation skin(String name) {
        return new ResourceLocation(Nightblock.MODID, "textures/entity/" + name + ".png");
    }

    static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(TOLL, GuardianModels::tollkeeper);
    }

    static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Guardians.TOLLKEEPER.get(), TollRenderer::new);
    }

    // ------------------------------------------------------------------ the Tollkeeper

    /**
     * Tall and gaunt in a long coat: a coin for a face under a wide iron hat, an iron toll box on his chest, a toll pole
     * in his right hand and a chain with a padlock hanging from his left.
     */
    private static LayerDefinition tollkeeper() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-5.0F, -12.0F, -3.0F, 10.0F, 12.0F, 6.0F), PartPose.offset(0.0F, 12.0F, 0.0F));
        body.addOrReplaceChild("box", CubeListBuilder.create().texOffs(32, 16).addBox(-3.0F, -10.0F, -5.5F, 6.0F, 5.0F, 3.0F), PartPose.ZERO);
        body.addOrReplaceChild("coat", CubeListBuilder.create().texOffs(52, 16).addBox(-5.5F, 0.0F, -3.5F, 11.0F, 9.0F, 7.0F), PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -7.0F, -3.5F, 7.0F, 7.0F, 7.0F),
                PartPose.offset(0.0F, 0.0F, -1.0F));
        head.addOrReplaceChild("mask", CubeListBuilder.create().texOffs(28, 0).addBox(-4.0F, -7.5F, -4.5F, 8.0F, 8.0F, 1.0F), PartPose.ZERO);
        head.addOrReplaceChild("brim", CubeListBuilder.create().texOffs(48, 0).addBox(-5.5F, -8.0F, -5.5F, 11.0F, 1.0F, 11.0F), PartPose.ZERO);
        head.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(92, 0).addBox(-3.5F, -11.0F, -3.5F, 7.0F, 3.0F, 7.0F), PartPose.ZERO);
        PartDefinition right = root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(0, 36).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 13.0F, 4.0F),
                PartPose.offset(-6.5F, 1.0F, 0.0F));
        right.addOrReplaceChild("pole", CubeListBuilder.create().texOffs(16, 36).addBox(-1.0F, -1.0F, -14.0F, 2.0F, 2.0F, 20.0F),
                PartPose.offsetAndRotation(0.0F, 11.0F, -3.0F, -Mth.HALF_PI + 0.2F, 0.0F, 0.0F));
        PartDefinition left = root.addOrReplaceChild("left_arm", CubeListBuilder.create().mirror().texOffs(0, 36).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 13.0F, 4.0F),
                PartPose.offset(6.5F, 1.0F, 0.0F));
        PartDefinition chain = left.addOrReplaceChild("chain", CubeListBuilder.create().texOffs(60, 36).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F),
                PartPose.offset(0.0F, 12.0F, 0.0F));
        chain.addOrReplaceChild("lock", CubeListBuilder.create().texOffs(68, 36).addBox(-2.0F, 0.0F, -1.5F, 4.0F, 4.0F, 3.0F),
                PartPose.offset(0.0F, 10.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(84, 36).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(-2.5F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(84, 36).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(2.5F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** 0 to 1 over a stretch of a move's progress, eased. */
    private static float span(float p, float from, float to) {
        float k = Mth.clamp((p - from) / (to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }

    private static final class TollModel extends HierarchicalModel<Guardians.Tollkeeper> {
        private final ModelPart root, body, head, rightArm, leftArm, pole, chain, rightLeg, leftLeg;

        TollModel(ModelPart root) {
            this.root = root;
            this.body = root.getChild("body");
            this.head = root.getChild("head");
            this.rightArm = root.getChild("right_arm");
            this.leftArm = root.getChild("left_arm");
            this.pole = rightArm.getChild("pole");
            this.chain = leftArm.getChild("chain");
            this.rightLeg = root.getChild("right_leg");
            this.leftLeg = root.getChild("left_leg");
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(Guardians.Tollkeeper t, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            float partial = age - t.tickCount;
            head.yRot = headYaw * Mth.DEG_TO_RAD;
            head.xRot = headPitch * Mth.DEG_TO_RAD + 0.12F;
            float walk = Mth.cos(limbSwing * 0.45F) * 0.9F * limbSwingAmount;
            rightLeg.xRot = walk;
            leftLeg.xRot = -walk;
            float breathe = Mth.sin(age * 0.05F) * 0.035F;
            body.xRot = 0.16F + breathe;
            rightArm.xRot = -walk * 0.35F - 0.15F;
            leftArm.xRot = walk * 0.35F + breathe;
            leftArm.zRot = -0.08F;
            chain.xRot = -leftArm.xRot * 0.8F + Mth.sin(age * 0.08F) * 0.06F;   // the chain hangs straight down whatever the arm does
            chain.zRot = -leftArm.zRot;

            float p = t.animProgress(partial);
            switch (t.anim()) {
                case Guardians.SWEEP -> {
                    // The chain arm swings out and back, then right across in front of him.
                    float up = span(p, 0.0F, 0.45F) * (1 - span(p, 0.85F, 1.0F));
                    leftArm.zRot = -0.08F - 1.45F * up;
                    leftArm.yRot = -0.9F * span(p, 0.0F, 0.6F) + 2.7F * span(p, 0.65F, 0.82F) - 1.8F * span(p, 0.85F, 1.0F);
                    leftArm.xRot = 0;
                    chain.xRot = 0;
                    chain.zRot = 0.3F * up;
                    body.yRot = -0.35F * span(p, 0.0F, 0.6F) + 0.8F * span(p, 0.65F, 0.82F) - 0.45F * span(p, 0.85F, 1.0F);
                }
                case Guardians.SLAM -> {
                    // The pole goes up behind his head, and comes down hard in front.
                    float lift = span(p, 0.0F, 0.55F), down = span(p, 0.58F, 0.66F), back = span(p, 0.8F, 1.0F);
                    rightArm.xRot = -0.15F - 2.9F * lift + 3.35F * down - 0.3F * back;
                    leftArm.xRot = rightArm.xRot * 0.8F;
                    leftArm.zRot = 0.3F * lift;
                    pole.xRot = (-Mth.HALF_PI + 0.2F) * (1 - span(p, 0.0F, 0.3F)) + (-Mth.HALF_PI + 0.2F) * back;
                    body.xRot = 0.16F - 0.25F * lift + 0.55F * down - 0.3F * back;
                    head.xRot += 0.4F * down * (1 - back);
                }
                case Guardians.CHARGE -> {
                    // Head down, pole levelled like a lance; winded at the end.
                    float set = span(p, 0.0F, 0.3F), done = span(p, 0.74F, 1.0F);
                    body.xRot = 0.16F + 0.45F * set * (1 - done) + 0.25F * done * (1 - span(p, 0.9F, 1.0F));
                    head.xRot += 0.35F * set * (1 - done);
                    rightArm.xRot = -0.15F - 0.5F * set * (1 - done);
                    pole.xRot = -Mth.HALF_PI + 0.2F + (Mth.HALF_PI - 0.05F) * set * (1 - done);
                    if (p > 0.36F && p < 0.74F) {
                        float run = Mth.cos(age * 1.3F) * 1.0F;
                        rightLeg.xRot = run;
                        leftLeg.xRot = -run;
                    }
                }
                case Guardians.ROAR -> {
                    float r = span(p, 0.0F, 0.2F) * (1 - span(p, 0.8F, 1.0F));
                    head.xRot -= 0.7F * r;
                    body.xRot = 0.16F - 0.3F * r;
                    rightArm.zRot = 1.1F * r;
                    leftArm.zRot = -1.1F * r;
                    rightArm.xRot = -0.6F * r;
                    leftArm.xRot = -0.6F * r;
                }
                case Guardians.STAMP -> {
                    float s = Mth.sin(p * Mth.PI);
                    rightLeg.xRot = -0.9F * s;
                    body.xRot = 0.16F - 0.15F * s;
                }
                default -> {}
            }
        }
    }

    private static final class TollRenderer extends MobRenderer<Guardians.Tollkeeper, TollModel> {
        private static final ResourceLocation TEXTURE = skin("tollkeeper");

        TollRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new TollModel(ctx.bakeLayer(TOLL)), 1.0F);
            addLayer(new Glow<>(this, "tollkeeper"));
        }

        @Override
        protected void scale(Guardians.Tollkeeper t, PoseStack pose, float partialTick) {
            pose.scale(1.4F, 1.4F, 1.4F);
        }

        @Override
        public ResourceLocation getTextureLocation(Guardians.Tollkeeper t) {
            return TEXTURE;
        }
    }

    /** Draws the model again, fully lit, with a skin that is blank except for the glowing bits. */
    private static final class Glow<T extends Entity, M extends EntityModel<T>> extends EyesLayer<T, M> {
        private final RenderType type;

        Glow(RenderLayerParent<T, M> parent, String name) {
            super(parent);
            this.type = RenderType.eyes(skin(name + "_eyes"));
        }

        @Override
        public RenderType renderType() {
            return type;
        }
    }
}
