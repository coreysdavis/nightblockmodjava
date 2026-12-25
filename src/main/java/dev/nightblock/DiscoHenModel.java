package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The Disco Hen (0.99.0, see Grenades): a tin hen in dark glasses and a party hat, with a key turning in her back. Skin: tools/make_grenades.py. */
final class DiscoHenModel extends HierarchicalModel<Grenades.DiscoHen> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "disco_hen"), "main");

    private final ModelPart root, hen, head, wingL, wingR, legL, legR, key, tail;

    DiscoHenModel(ModelPart root) {
        this.root = root;
        hen = root.getChild("hen");
        head = hen.getChild("head");
        wingL = hen.getChild("wing_l");
        wingR = hen.getChild("wing_r");
        key = hen.getChild("key");
        tail = hen.getChild("tail");
        legL = root.getChild("leg_l");
        legR = root.getChild("leg_r");
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition hen = root.addOrReplaceChild("hen", CubeListBuilder.create().texOffs(0, 0).addBox(-3, -3, -4, 6, 6, 8), PartPose.offset(0, 16, 0));
        hen.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 14).addBox(-2, -6, -2, 4, 6, 3)
                .texOffs(14, 14).addBox(-2, -4, -4, 4, 2, 2)
                .texOffs(14, 18).addBox(-1, -2, -3, 2, 2, 1)
                .texOffs(26, 14).addBox(-2.5F, -5.5F, -2.6F, 5, 2, 1)
                .texOffs(38, 14).addBox(-1.5F, -8, -2, 3, 2, 3)
                .texOffs(50, 14).addBox(-0.5F, -10, -1, 1, 2, 1), PartPose.offset(0, -1, -4));
        hen.addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(28, 0).addBox(0, 0, -2.5F, 1, 4, 5), PartPose.offset(3, -2, 0));
        hen.addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(28, 0).addBox(-1, 0, -2.5F, 1, 4, 5), PartPose.offset(-3, -2, 0));
        hen.addOrReplaceChild("key", CubeListBuilder.create().texOffs(12, 24).addBox(-0.5F, -2, -0.5F, 1, 2, 1)
                .texOffs(0, 24).addBox(-2.5F, -5, -0.5F, 5, 3, 1), PartPose.offset(0, -3, 1));
        hen.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(32, 24).addBox(-2, -3, 0, 4, 3, 2), PartPose.offsetAndRotation(0, -1, 3.5F, -0.4F, 0, 0));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(16, 24).addBox(-0.5F, 0, -0.5F, 1, 4, 1).texOffs(20, 24).addBox(-1.5F, 4, -2, 3, 1, 3);
        root.addOrReplaceChild("leg_l", leg, PartPose.offset(1.6F, 19, 0));
        root.addOrReplaceChild("leg_r", leg, PartPose.offset(-1.6F, 19, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Grenades.DiscoHen e, float limb, float limbAmount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float beat = age * Mth.PI * 0.15F;             // a step to each beat of hen_dance: 180 a minute
        float hop = Math.abs(Mth.sin(beat));
        hen.y -= hop * 1.5F;
        hen.zRot = Mth.sin(beat) * 0.22F;
        head.z -= Math.max(0, Mth.sin(beat * 2)) * 1.6F;
        head.xRot = Mth.sin(beat * 2) * 0.15F;
        wingL.zRot = -0.3F - hop * 1.2F;
        wingR.zRot = 0.3F + hop * 1.2F;
        tail.yRot = Mth.sin(beat * 2) * 0.5F;
        key.yRot = age * 0.35F;
        legL.y -= Math.max(0, Mth.sin(beat)) * 2;
        legR.y -= Math.max(0, -Mth.sin(beat)) * 2;
    }

    static final class Renderer extends MobRenderer<Grenades.DiscoHen, DiscoHenModel> {
        private static final ResourceLocation SKIN = new ResourceLocation(Nightblock.MODID, "textures/entity/disco_hen.png");

        Renderer(EntityRendererProvider.Context ctx) {
            super(ctx, new DiscoHenModel(ctx.bakeLayer(LAYER)), 0.35F);
        }

        @Override
        protected void setupRotations(Grenades.DiscoHen e, PoseStack pose, float age, float bodyYaw, float partial) {
            // A quarter turn on every other beat, with a full spin now and then.
            float step = age / 32F, f = step - Mth.floor(step);
            super.setupRotations(e, pose, age, bodyYaw + (Mth.floor(step) + Mth.clamp(f * 3, 0, 1)) * 90F, partial);
        }

        @Override
        public ResourceLocation getTextureLocation(Grenades.DiscoHen e) {
            return SKIN;
        }
    }
}
