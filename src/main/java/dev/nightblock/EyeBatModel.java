package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HierarchicalModel;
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
 * Client only: an Eyeball Bat (0.137.0). A bloodshot eyeball with a lid over it, two-jointed bat wings and a trailing
 * nerve. Painted by tools/make_eye_bat.py (64x64). The ball turns to look at what it is after; drawing itself up it
 * swells and lifts its wings, dashing it folds them back.
 */
public final class EyeBatModel extends HierarchicalModel<EyeBats.EyeBat> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "eye_bat"), "main");

    private final ModelPart root, eye, lid, right, left, rightTip, leftTip, nerve, nerveTip;
    private float drawn;

    EyeBatModel(ModelPart root) {
        this.root = root;
        eye = root.getChild("eye");
        lid = eye.getChild("lid");
        right = eye.getChild("right_wing");
        left = eye.getChild("left_wing");
        rightTip = right.getChild("tip");
        leftTip = left.getChild("tip");
        nerve = eye.getChild("nerve");
        nerveTip = nerve.getChild("tip");
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition eye = mesh.getRoot().addOrReplaceChild("eye", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -4, -4, 8, 8, 8)
                .texOffs(32, 0).addBox(-2, -2, -4.6F, 4, 4, 1), PartPose.offset(0, 19, 0));
        eye.addOrReplaceChild("lid", CubeListBuilder.create().texOffs(0, 16).addBox(-4, -4, -4, 8, 2, 8, new CubeDeformation(0.45F)), PartPose.ZERO);
        PartDefinition r = eye.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(0, 28).addBox(-8, -5, 0, 8, 9, 0), PartPose.offset(-4, -1, 1));
        r.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(16, 28).addBox(-8, -5, 0, 8, 9, 0), PartPose.offset(-8, 0, 0));
        PartDefinition l = eye.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 28).mirror().addBox(0, -5, 0, 8, 9, 0), PartPose.offset(4, -1, 1));
        l.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(16, 28).mirror().addBox(0, -5, 0, 8, 9, 0), PartPose.offset(8, 0, 0));
        PartDefinition n = eye.addOrReplaceChild("nerve", CubeListBuilder.create().texOffs(32, 16).addBox(-1, -1, 0, 2, 2, 5), PartPose.offset(0, 1, 4));
        n.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(46, 16).addBox(-0.5F, -0.5F, 0, 1, 1, 5), PartPose.offset(0, 0, 5));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(EyeBats.EyeBat b, float limb, float amount, float partial) {
        drawn = Mth.lerp(partial, b.drawnO, b.drawn);
    }

    @Override
    public void setupAnim(EyeBats.EyeBat b, float limb, float amount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float up = Math.max(0, drawn), dash = Math.max(0, -drawn) / 0.6F;
        float t = (age + b.getId() * 7) * (1.1F + up * 0.9F);
        eye.xRot = pitch * Mth.DEG_TO_RAD;
        eye.y += Mth.sin(t) * 0.7F * (1 - dash);
        float flap = Mth.cos(t) * 0.75F * (1 - dash);
        right.zRot = flap + 0.5F * up;
        left.zRot = -right.zRot;
        rightTip.zRot = Mth.cos(t - 0.9F) * 0.7F * (1 - dash);
        leftTip.zRot = -rightTip.zRot;
        right.yRot = 0.25F + dash * 1.0F;
        left.yRot = -right.yRot;
        nerve.xRot = 0.35F + Mth.sin(t * 0.4F) * 0.25F - dash * 0.35F;
        nerveTip.xRot = 0.3F + Mth.sin(t * 0.4F - 1) * 0.3F - dash * 0.3F;
        // The lid snaps wide open as it draws itself up, and now and then it blinks.
        boolean blink = (b.tickCount + b.getId() * 13) % 70 < 4;
        lid.xRot = up > 0.2F ? 0.55F * up : 0.1F;
        lid.y = blink && up < 0.2F ? 3 : 0;
        float big = 1 + up * 0.22F;
        eye.xScale = eye.yScale = big;
        eye.zScale = big * (1 + dash * 0.15F);
    }

    static final class Renderer extends MobRenderer<EyeBats.EyeBat, EyeBatModel> {
        private static final ResourceLocation TEXTURE = new ResourceLocation(Nightblock.MODID, "textures/entity/eye_bat.png");
        private static final RenderType GLOW = RenderType.eyes(new ResourceLocation(Nightblock.MODID, "textures/entity/eye_bat_eyes.png"));

        Renderer(EntityRendererProvider.Context ctx) {
            super(ctx, new EyeBatModel(ctx.bakeLayer(LAYER)), 0.25F);
            addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return GLOW;
                }
            });
        }

        @Override
        public ResourceLocation getTextureLocation(EyeBats.EyeBat b) {
            return TEXTURE;
        }

        /** Shot out of the air it does not lie down on its side: it spins and shrinks. */
        @Override
        protected void setupRotations(EyeBats.EyeBat b, PoseStack pose, float age, float yaw, float partial) {
            pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
            if (b.deathTime <= 0) return;
            float k = Math.min(1, (b.deathTime + partial) / 14F);
            pose.translate(0, 0.3, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(k * 300 * ((b.getId() & 1) == 0 ? 1 : -1)));
            pose.scale(1 - k * 0.8F, 1 - k * 0.8F, 1 - k * 0.8F);
            pose.translate(0, -0.3 - k * 0.5, 0);
        }
    }
}
