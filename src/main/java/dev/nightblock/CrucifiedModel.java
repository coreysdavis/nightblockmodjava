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

/**
 * Client only: the Crucified (0.174.0), the body of the prop "crucified" box for box, so that nobody can tell it from one.
 * Its arms stay spread as it walks. Painted by tools/make_nomans.py (64x64).
 */
public final class CrucifiedModel extends HierarchicalModel<Crucified.Walker> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "crucified_walker"), "main");
    private static final float OUT = Mth.HALF_PI;

    private final ModelPart root, body, head, rightArm, leftArm, rightHand, leftHand, rightLeg, leftLeg;

    CrucifiedModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = body.getChild("head");
        rightArm = body.getChild("right_arm");
        leftArm = body.getChild("left_arm");
        rightHand = rightArm.getChild("hand");
        leftHand = leftArm.getChild("hand");
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 23).addBox(-4.5F, -17, -2, 9, 17, 4)
                .texOffs(26, 12).addBox(-5, -2, -2.5F, 10, 7, 5), PartPose.offset(0, 2, 0));
        body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.5F, -6, -4, 7, 8, 7)
                .texOffs(28, 0).addBox(-4, -7, -3, 8, 5, 7)
                .texOffs(0, 15).addBox(-2.5F, 3, -4, 5, 3, 5), PartPose.offset(0, -18, -1));
        for (int s = -1; s <= 1; s += 2) {
            boolean l = s > 0;
            String side = l ? "left_" : "right_";
            PartDefinition arm = body.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(l).texOffs(26, 24).addBox(-1.5F, -1, -1.5F, 3, 17, 3),
                    PartPose.offset(5 * s, -18.5F, 1));
            arm.addOrReplaceChild("hand", CubeListBuilder.create().mirror(l)
                    .texOffs(42, 44).addBox(-1.5F, -2.5F, -2, 3, 5, 3)
                    .texOffs(50, 24).addBox(-1.5F, 2.5F, -1.5F, 1, 4, 1)
                    .texOffs(50, 24).addBox(-0.5F, 2.5F, -1.5F, 1, 5, 1)
                    .texOffs(50, 24).addBox(0.5F, 2.5F, -1.5F, 1, 4, 1)
                    .texOffs(50, 32).addBox(-0.5F, -0.5F, -3, 1, 1, 6), PartPose.offset(0, 16.5F, 0));
            root.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(l)
                    .texOffs(38, 24).addBox(-1.5F, 0, -1.5F, 3, 15, 3)
                    .texOffs(26, 44).addBox(-1.5F, 15, -3, 3, 3, 5), PartPose.offset(l ? 2 : -2.5F, 6, 0.5F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    private final float[] k = new float[5];

    @Override
    public void prepareMobModel(Crucified.Walker w, float limb, float amount, float partial) {
        for (int i = 0; i < 5; i++) {
            float v = Mth.clamp(Mth.lerp(partial, w.poseO[i], w.pose[i]), 0, 1);
            k[i] = v * v * (3 - 2 * v);
        }
    }

    @Override
    public void setupAnim(Crucified.Walker w, float limb, float amount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float hang = k[Crucified.HANGING], walk = 1 - hang, reach = k[Crucified.REACHING], hold = k[Crucified.HOLDING], reel = k[Crucified.REELING];
        float s = Mth.sin(limb * 0.7F) * Math.min(1, amount * 1.8F);
        // Stiff legs that have not been stood on for a long time; the whole of it tips from side to side with each step.
        rightLeg.xRot = s * 0.6F * walk;
        leftLeg.xRot = -rightLeg.xRot;
        body.zRot = s * 0.13F * walk;
        body.xRot = 0.10F * walk - 0.22F * reach + 0.12F * hold - 0.30F * reel;
        // Hung forward on the cross; walking, it lolls on one shoulder, and comes up only for somebody close.
        float up = Math.max(reach, hold);
        head.xRot = Mth.lerp(hang, Mth.lerp(up, 0.35F, -0.15F), 0.3927F) - 0.5F * reel;
        head.zRot = walk * (0.42F * (1 - up) + s * 0.12F);
        head.yRot = walk * up * Mth.clamp(yaw, -50, 50) * Mth.DEG_TO_RAD;
        float sway = Mth.sin(age * 0.05F) * 0.04F * walk;
        for (int i = 0; i < 2; i++) {
            int d = i == 0 ? 1 : -1;
            ModelPart arm = i == 0 ? rightArm : leftArm, hand = i == 0 ? rightHand : leftHand;
            // Out along a beam that is not there any more, tipping with the walk; drawn back; then shut round somebody.
            float out = OUT + walk * (sway - 0.06F) + 0.18F * reach - 0.35F * reel;
            arm.zRot = d * Mth.lerp(hold, out, 0.35F);
            arm.xRot = Mth.lerp(hold, 0, -1.45F);
            arm.yRot = d * (0.75F * reach - 0.75F * hold + 0.3F * reel);
            hand.zRot = -d * Mth.lerp(Math.max(hold, reach), OUT, 0.35F);
        }
    }

    static final class Renderer extends MobRenderer<Crucified.Walker, CrucifiedModel> {
        private static final ResourceLocation TEXTURE = new ResourceLocation(Nightblock.MODID, "textures/entity/crucified_walker.png");

        Renderer(EntityRendererProvider.Context ctx) {
            super(ctx, new CrucifiedModel(ctx.bakeLayer(LAYER)), 0.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(Crucified.Walker w) {
            return TEXTURE;
        }

        /** No shadow under it until it is down: that would tell. */
        @Override
        public void render(Crucified.Walker w, float yaw, float partial, PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buf, int light) {
            shadowRadius = w.state() == Crucified.HANGING ? 0 : 0.5F;
            super.render(w, yaw, partial, pose, buf, light);
        }

        /** Still up on its cross, a block behind where it will land. */
        @Override
        protected void scale(Crucified.Walker w, PoseStack pose, float partial) {
            float h = Mth.clamp(Mth.lerp(partial, w.poseO[0], w.pose[0]), 0, 1);
            pose.translate(0, -h * 6 / 16F, h * 0.875F);
        }
    }
}
