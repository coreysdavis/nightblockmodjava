package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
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
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Client only: the Ferryman (0.157.0). A long black boat hung on two ropes from the haze, and at its stern a tall robed
 * figure with arms like poles, poling at nothing, whose head is a lantern with a face in its flame. Drawn at twice the
 * model's size. Painted by tools/make_ferryman.py (128x128; the lantern's flame and the prow lamp glow).
 */
public final class FerrymanModel extends HierarchicalModel<Ferryman.Boatman> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "ferryman"), "main");
    /** The boat, model units: its floor's top is at the figure's feet; the bow is FORE_Z ahead, the stern AFT_Z behind. */
    static final float FORE_Z = -50, AFT_Z = 12, POST_TOP = -14;   // 0.175.0: longer (was -30, 10)

    private final ModelPart root, boat, man, lantern, rightArm, leftArm, pole, lamp;

    FerrymanModel(ModelPart root) {
        this.root = root;
        boat = root.getChild("boat");
        man = boat.getChild("man");
        lantern = man.getChild("lantern");
        rightArm = man.getChild("right_arm");
        leftArm = man.getChild("left_arm");
        pole = rightArm.getChild("pole");
        lamp = boat.getChild("bow_post").getChild("lamp");
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        float q = Mth.HALF_PI;
        // floor top at the feet: the boat part sits a unit low
        PartDefinition boat = mesh.getRoot().addOrReplaceChild("boat", CubeListBuilder.create(), PartPose.offset(0, 25, 0));
        // Floor and sides in two lengths each, so the long boat still paints from the skin's 40-long planks.
        float seg = (AFT_Z - FORE_Z) / 2;
        for (int k = 0; k < 2; k++) {
            float mid = FORE_Z + seg * (k + 0.5F);
            boat.addOrReplaceChild("floor" + k, CubeListBuilder.create().texOffs(0, 0).addBox(-seg / 2, -1, -8, seg, 1, 16),
                    PartPose.offsetAndRotation(0, 0, mid, 0, q, 0));
            for (int s = -1; s <= 1; s += 2) {
                boat.addOrReplaceChild((s < 0 ? "side_r" : "side_l") + k, CubeListBuilder.create().texOffs(0, 17).addBox(-seg / 2, -6, -0.5F, seg, 6, 1),
                        PartPose.offsetAndRotation(8.5F * s, 0, mid, 0, q, 0));
            }
        }
        boat.addOrReplaceChild("bow", CubeListBuilder.create().texOffs(0, 24).addBox(-9, -7, -0.5F, 18, 7, 1), PartPose.offset(0, 0, FORE_Z));
        boat.addOrReplaceChild("stern", CubeListBuilder.create().texOffs(0, 24).addBox(-9, -6, -0.5F, 18, 6, 1), PartPose.offset(0, 0, AFT_Z));
        PartDefinition bowPost = boat.addOrReplaceChild("bow_post", CubeListBuilder.create().texOffs(40, 24).addBox(-1, POST_TOP, -1, 2, 14, 2),
                PartPose.offset(0, 0, FORE_Z - 1));
        bowPost.addOrReplaceChild("lamp", CubeListBuilder.create().texOffs(50, 24).addBox(-1.5F, 0, -1.5F, 3, 4, 3),
                PartPose.offset(0, POST_TOP + 1, -2.5F));
        boat.addOrReplaceChild("stern_post", CubeListBuilder.create().texOffs(40, 24).addBox(-1, POST_TOP, -1, 2, 14, 2), PartPose.offset(0, 0, AFT_Z + 1));

        PartDefinition man = boat.addOrReplaceChild("man", CubeListBuilder.create()
                .texOffs(64, 24).addBox(-3, -22, -2, 6, 22, 4)
                .texOffs(86, 24).addBox(-4, -6, -3, 8, 6, 6)
                .texOffs(86, 36).addBox(-4, -23, -2.5F, 8, 3, 5)
                .texOffs(0, 48).addBox(-1, -26, -1, 2, 3, 2), PartPose.offset(0, -1, 0));
        PartDefinition lantern = man.addOrReplaceChild("lantern", CubeListBuilder.create()
                .texOffs(50, 56).addBox(-3, -1, -3, 6, 1, 6)
                .texOffs(10, 48).addBox(-3, -8, -3, 1, 7, 1)
                .texOffs(10, 48).addBox(2, -8, -3, 1, 7, 1)
                .texOffs(10, 48).addBox(-3, -8, 2, 1, 7, 1)
                .texOffs(10, 48).addBox(2, -8, 2, 1, 7, 1)
                .texOffs(20, 48).addBox(-3.5F, -10, -3.5F, 7, 2, 7)
                .texOffs(92, 48).addBox(-2, -7, -2, 4, 5, 4), PartPose.offset(0, -25, 0));
        lantern.addOrReplaceChild("ring", CubeListBuilder.create().texOffs(10, 48).addBox(-0.5F, -13, -0.5F, 1, 3, 1), PartPose.ZERO);
        PartDefinition right = man.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(0, 60).addBox(-1.5F, 0, -1.5F, 3, 16, 3),
                PartPose.offset(-5.5F, -22, 0));
        right.addOrReplaceChild("pole", CubeListBuilder.create().texOffs(124, 0).addBox(-0.5F, -22, -0.5F, 1, 60, 1), PartPose.offset(0, 15, 0));
        man.addOrReplaceChild("left_arm", CubeListBuilder.create().mirror().texOffs(0, 60).addBox(-1.5F, 0, -1.5F, 3, 16, 3),
                PartPose.offset(5.5F, -22, 0));
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** How far the boat has risen on the swell, in model units. */
    static float bob(float age) {
        return Mth.sin(age * 0.05F) * 0.6F;
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Ferryman.Boatman b, float limb, float amount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boat.y -= bob(age);
        boat.zRot = Mth.sin(age * 0.037F) * 0.025F;
        boat.xRot = Mth.sin(age * 0.029F) * 0.015F;
        // He poles at nothing: a long slow push, the pole kept nearly upright.
        float c = Mth.sin(age * 0.045F);
        man.xRot = 0.08F + 0.05F * c;
        rightArm.xRot = -0.55F + 0.35F * c;
        rightArm.zRot = 0.12F;
        pole.xRot = -rightArm.xRot - man.xRot + 0.2F;
        leftArm.xRot = -0.95F + 0.3F * c;
        leftArm.zRot = -0.3F;
        leftArm.yRot = -0.35F;
        lantern.yRot = headYaw * Mth.DEG_TO_RAD;
        lantern.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F + 0.12F;
        lantern.zRot = Mth.sin(age * 0.07F) * 0.1F;
        lamp.xRot = -boat.xRot + Mth.sin(age * 0.09F) * 0.15F;
        lamp.zRot = Mth.sin(age * 0.07F + 1) * 0.12F;
    }

    static final class Renderer extends MobRenderer<Ferryman.Boatman, FerrymanModel> {
        private static final ResourceLocation TEXTURE = new ResourceLocation(Nightblock.MODID, "textures/entity/ferryman.png");
        private static final RenderType GLOW = RenderType.eyes(new ResourceLocation(Nightblock.MODID, "textures/entity/ferryman_glow.png"));
        /** A rope-coloured texel of the skin. */
        private static final float ROPE_U = 118 / 128F, ROPE_V = 62 / 128F;
        static final float SCALE = 2.0F, ROPE_UP = 44;

        Renderer(EntityRendererProvider.Context ctx) {
            super(ctx, new FerrymanModel(ctx.bakeLayer(LAYER)), 0.0F);
            addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return GLOW;
                }
            });
        }

        @Override
        public ResourceLocation getTextureLocation(Ferryman.Boatman b) {
            return TEXTURE;
        }

        @Override
        protected void scale(Ferryman.Boatman b, PoseStack pose, float partial) {
            pose.scale(SCALE, SCALE, SCALE);
        }

        /** The boat is far longer than the box he is clicked in, and its ropes go up into the haze. */
        @Override
        public boolean shouldRender(Ferryman.Boatman b, Frustum f, double x, double y, double z) {
            return b.shouldRender(x, y, z) && f.isVisible(b.getBoundingBox().inflate(9, 0, 9).expandTowards(0, ROPE_UP, 0));
        }

        @Override
        public void render(Ferryman.Boatman b, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            super.render(b, yaw, partial, pose, buffers, light);
            // Two ropes from the tops of its posts, straight up into the haze.
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partial, b.yBodyRotO, b.yBodyRot)));
            pose.scale(-1, -1, 1);
            pose.scale(SCALE, SCALE, SCALE);
            pose.translate(0, -1.501F, 0);
            float age = b.tickCount + partial;
            float topY = (25 - bob(age) + POST_TOP) / 16F;
            VertexConsumer v = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
            Matrix4f m = pose.last().pose();
            Matrix3f n = pose.last().normal();
            float up = ROPE_UP / SCALE;
            rope(v, m, n, (FORE_Z - 1) / 16F, topY, topY - up, light);
            rope(v, m, n, (AFT_Z + 1) / 16F, topY, topY - up, light);
            pose.popPose();
        }

        private static void rope(VertexConsumer v, Matrix4f m, Matrix3f n, float z, float y0, float y1, int light) {
            float w = 0.025F;
            quad(v, m, n, -w, z, w, z, y0, y1, light);
            quad(v, m, n, 0, z - w, 0, z + w, y0, y1, light);
        }

        private static void quad(VertexConsumer v, Matrix4f m, Matrix3f n, float x0, float z0, float x1, float z1, float y0, float y1, int light) {
            vertex(v, m, n, x0, y0, z0, light);
            vertex(v, m, n, x1, y0, z1, light);
            vertex(v, m, n, x1, y1, z1, light);
            vertex(v, m, n, x0, y1, z0, light);
        }

        private static void vertex(VertexConsumer v, Matrix4f m, Matrix3f n, float x, float y, float z, int light) {
            v.vertex(m, x, y, z).color(255, 255, 255, 255).uv(ROPE_U, ROPE_V).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                    .normal(n, 0, 1, 0).endVertex();
        }
    }
}
