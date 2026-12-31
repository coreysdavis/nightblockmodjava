package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * A Gnomling (0.185.0, Gnomlings): pointed floppy cap, a beard down to its belt, a long coat and boots. Built at twice
 * its size and drawn at half, so it can have small details. Skins: tools/make_gnomlings.py (128x64).
 */
final class GnomlingModel extends HierarchicalModel<Gnomlings.Gnomling> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "gnomling"), "main");

    private final ModelPart root, body, head, hat2, hat3, tip, armL, armR, legL, legR;

    GnomlingModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = body.getChild("head");
        ModelPart hat1 = head.getChild("hat1");
        hat2 = hat1.getChild("hat2");
        hat3 = hat2.getChild("hat3");
        tip = hat3.getChild("tip");
        armL = body.getChild("arm_l");
        armR = body.getChild("arm_r");
        legL = root.getChild("leg_l");
        legR = root.getChild("leg_r");
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 14).addBox(-4, -7, -2.5F, 8, 7, 5), PartPose.offset(0, 20, 0));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -7, -3.5F, 8, 7, 7)
                .texOffs(32, 8).addBox(-1, -3.5F, -6, 2, 3, 2)
                .texOffs(32, 0).addBox(-4, -2, -5.5F, 8, 6, 2), PartPose.offset(0, -7, 0));
        PartDefinition hat1 = head.addOrReplaceChild("hat1", CubeListBuilder.create().texOffs(54, 0).addBox(-4.5F, -1, -4, 9, 2, 8)
                .texOffs(54, 10).addBox(-3.5F, -5, -3.5F, 7, 4, 7), PartPose.offset(0, -7, 0));
        PartDefinition hat2 = hat1.addOrReplaceChild("hat2", CubeListBuilder.create().texOffs(88, 0).addBox(-2.5F, -4, -2.5F, 5, 4, 5),
                PartPose.offsetAndRotation(0, -5, 0.3F, -0.15F, 0, 0));
        PartDefinition hat3 = hat2.addOrReplaceChild("hat3", CubeListBuilder.create().texOffs(88, 10).addBox(-1.5F, -3, -1.5F, 3, 3, 3),
                PartPose.offsetAndRotation(0, -4, 0.3F, -0.3F, 0, 0));
        hat3.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(100, 10).addBox(-0.5F, -2, -0.5F, 1, 2, 1),
                PartPose.offsetAndRotation(0, -3, 0, -0.45F, 0, 0));
        body.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(0, 28).addBox(-1.5F, -1, -1.5F, 3, 7, 3), PartPose.offset(-5.5F, -6, 0));
        body.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(0, 28).mirror().addBox(-1.5F, -1, -1.5F, 3, 7, 3), PartPose.offset(5.5F, -6, 0));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(14, 28).addBox(-1.5F, 0, -1.5F, 3, 4, 3).texOffs(28, 28).addBox(-1.5F, 3, -3.5F, 3, 1, 2);
        root.addOrReplaceChild("leg_r", leg, PartPose.offset(-2, 20, 0));
        root.addOrReplaceChild("leg_l", leg, PartPose.offset(2, 20, 0));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Gnomlings.Gnomling e, float limb, float amount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        byte st = e.state();
        head.yRot = yaw * Mth.DEG_TO_RAD;
        head.xRot = pitch * Mth.DEG_TO_RAD;
        float step = limb * 0.9F, swing = Math.min(1, amount * 1.6F);
        legR.xRot = Mth.cos(step) * 1.1F * swing;
        legL.xRot = -Mth.cos(step) * 1.1F * swing;
        armR.xRot = -Mth.cos(step) * 0.9F * swing;
        armL.xRot = Mth.cos(step) * 0.9F * swing;
        body.y -= Math.abs(Mth.sin(step)) * 1.5F * swing + Mth.sin(age * 0.1F) * 0.25F;
        // the cap flops about
        float flop = Mth.sin(age * 0.15F + limb * 0.5F) * (0.06F + swing * 0.12F);
        hat2.zRot = flop;
        hat3.zRot = flop * 1.6F;
        tip.zRot = flop * 2.2F;
        hat3.xRot += -Math.abs(Mth.sin(step)) * 0.15F * swing;

        switch (st) {
            case Gnomlings.DAY -> {
                if (!e.onGround()) {                       // a happy bounce: arms up
                    armR.xRot = -2.6F; armR.zRot = 0.35F;
                    armL.xRot = -2.6F; armL.zRot = -0.35F;
                }
                if (e.waving()) {
                    armR.xRot = -2.8F;
                    armR.zRot = 0.3F + Mth.sin(age * 0.7F) * 0.45F;
                }
            }
            case Gnomlings.DUSK -> {                       // stops, looks up at the sky, trembles
                head.xRot = -0.75F;
                head.yRot *= 0.3F;
                armR.xRot = 0; armL.xRot = 0;
                armR.zRot = 0.08F + Mth.sin(age * 2.6F) * 0.05F;
                armL.zRot = -0.08F - Mth.sin(age * 2.6F) * 0.05F;
                legR.xRot = 0; legL.xRot = 0;
            }
            case Gnomlings.FLEE -> {                       // runs with its arms going everywhere
                body.xRot = 0.3F;
                armR.xRot = -1.6F + Mth.sin(age * 1.5F) * 0.9F;
                armL.xRot = -1.6F - Mth.sin(age * 1.5F) * 0.9F;
                armR.zRot = 0.4F; armL.zRot = -0.4F;
            }
            case Gnomlings.WARN -> {                       // crouched, hands out, shaking, staring
                body.y += 1.5F;
                body.xRot = 0.2F;
                head.xRot = pitch * Mth.DEG_TO_RAD - 0.2F;
                body.x += Mth.sin(age * 3.1F) * 0.25F;
                armR.xRot = -1.35F; armR.yRot = -0.25F;
                armL.xRot = -1.35F; armL.yRot = 0.25F;
                legR.xRot = -0.3F; legL.xRot = -0.3F;
            }
            case Gnomlings.LEAP -> {
                body.xRot = -0.3F;
                armR.xRot = -2.9F; armR.zRot = 0.5F;
                armL.xRot = -2.9F; armL.zRot = -0.5F;
                legR.xRot = 0.7F; legL.xRot = 0.6F;
            }
            default -> {}
        }
    }

    static final class Renderer extends MobRenderer<Gnomlings.Gnomling, GnomlingModel> {
        private static final ResourceLocation[] SKINS = new ResourceLocation[Gnomlings.VARIANTS];

        static {
            for (int i = 0; i < SKINS.length; i++) SKINS[i] = new ResourceLocation(Nightblock.MODID, "textures/entity/gnomling_" + i + ".png");
        }

        Renderer(EntityRendererProvider.Context ctx) {
            super(ctx, new GnomlingModel(ctx.bakeLayer(LAYER)), 0.3F);
            addLayer(new Eyes(this));
        }

        @Override
        protected void scale(Gnomlings.Gnomling e, PoseStack pose, float partial) {
            pose.scale(0.5F, 0.5F, 0.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(Gnomlings.Gnomling e) {
            return SKINS[e.variant()];
        }
    }

    /** The red eyes, glowing in the dark, for the moment before it leaps. */
    static final class Eyes extends RenderLayer<Gnomlings.Gnomling, GnomlingModel> {
        private static final RenderType GLOW = RenderType.eyes(new ResourceLocation(Nightblock.MODID, "textures/entity/gnomling_eyes.png"));

        Eyes(RenderLayerParent<Gnomlings.Gnomling, GnomlingModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Gnomlings.Gnomling e, float limb, float amount, float partial,
                           float age, float yaw, float pitch) {
            if (e.state() < Gnomlings.WARN) return;
            VertexConsumer vc = buffers.getBuffer(GLOW);
            getParentModel().renderToBuffer(pose, vc, 0xF00000, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        }
    }
}
