package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Client only: the Pallbearer (0.143.0). A long ribcage in a rotten shroud, a coffin lid for a back, a hooded bird's
 * skull with a lantern under it, two-jointed wings of torn cloth, and chains with hooks for those it carries. Painted by
 * tools/make_pallbearer.py (128x128).
 */
public final class CarrierModel extends HierarchicalModel<Carrier.Bearer> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "pallbearer"), "main");

    private final ModelPart root, body, neck, lantern, right, left, rightTip, leftTip;
    private final ModelPart[] chains = new ModelPart[6], tails = new ModelPart[2];
    private float brake;

    CarrierModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        neck = body.getChild("neck");
        lantern = neck.getChild("lantern");
        right = body.getChild("right_wing");
        left = body.getChild("left_wing");
        rightTip = right.getChild("tip");
        leftTip = left.getChild("tip");
        for (int i = 0; i < 6; i++) chains[i] = body.getChild("chain" + i);
        for (int i = 0; i < 2; i++) tails[i] = body.getChild("tail" + i);
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5, -4, -10, 10, 8, 20)
                .texOffs(0, 28).addBox(-6, -6.2F, -11, 12, 2, 22), PartPose.offset(0, 12, 0));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(62, 0).addBox(-3, -3, -7, 6, 6, 7)
                .texOffs(90, 0).addBox(-1.5F, -0.5F, -15, 3, 3, 8), PartPose.offset(0, -1, -10));
        neck.addOrReplaceChild("lantern", CubeListBuilder.create().texOffs(82, 14).addBox(-2, 0, -2, 4, 5, 4), PartPose.offset(0, 2.2F, -13));
        for (int s = -1; s <= 1; s += 2) {
            boolean l = s > 0;
            PartDefinition w = body.addOrReplaceChild(l ? "left_wing" : "right_wing", CubeListBuilder.create().mirror(l)
                    .texOffs(70, 28).addBox(l ? 0 : -18, -1, -1, 18, 2, 2)
                    .texOffs(-16, 54).addBox(l ? 0 : -18, 0, 0, 18, 0, 16), PartPose.offset(5 * s, -3, -7));
            w.addOrReplaceChild("tip", CubeListBuilder.create().mirror(l)
                    .texOffs(70, 28).addBox(l ? 0 : -18, -0.9F, -0.9F, 18, 2, 2, new net.minecraft.client.model.geom.builders.CubeDeformation(-0.2F))
                    .texOffs(-14, 72).addBox(l ? 0 : -18, 0, 0, 18, 0, 14), PartPose.offset(18 * s, 0, 0));
            body.addOrReplaceChild("tail" + (l ? 1 : 0), CubeListBuilder.create().mirror(l)
                    .texOffs(58, 54).addBox(-3.5F, 0, 0, 7, 0, 16), PartPose.offset(2.6F * s, -1 + 0.3F * s, 10));
        }
        for (int i = 0; i < 6; i++) body.addOrReplaceChild("chain" + i, CubeListBuilder.create()
                .texOffs(62, 14).addBox(-0.5F, 0, -0.5F, 1, 7, 1)
                .texOffs(68, 14).addBox(-1.5F, 6, -1.5F, 3, 3, 3), PartPose.offset(i % 2 == 0 ? -4 : 4, 3, (i / 2 - 1) * 7));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(Carrier.Bearer b, float limb, float amount, float partial) {
        brake = Mth.lerp(partial, b.brakeO, b.brake);
    }

    @Override
    public void setupAnim(Carrier.Bearer b, float limb, float amount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float t = age * 0.26F + b.getId();
        // A slow row of the wings; coming down it rears up and beats faster, against the air.
        float beat = Mth.lerp(brake, Mth.sin(t), Mth.sin(age * 0.45F + b.getId()));
        body.y -= beat * 1.2F;
        body.xRot = -0.35F * brake + 0.03F * Mth.sin(t * 0.5F);
        right.zRot = 0.12F + beat * (0.5F + 0.2F * brake);
        left.zRot = -right.zRot;
        rightTip.zRot = -0.18F + Mth.lerp(brake, Mth.sin(t - 1.1F), Mth.sin(age * 0.45F + b.getId() - 1.1F)) * 0.55F;
        leftTip.zRot = -rightTip.zRot;
        right.yRot = 0.12F;
        left.yRot = -right.yRot;
        rightTip.yRot = 0.3F;
        leftTip.yRot = -rightTip.yRot;
        neck.xRot = 0.3F + 0.35F * brake + 0.06F * Mth.sin(t * 0.5F + 1);
        neck.yRot = 0.2F * Mth.sin(age * 0.035F + b.getId());
        lantern.xRot = -neck.xRot + 0.18F * Mth.sin(age * 0.11F);
        lantern.zRot = 0.14F * Mth.sin(age * 0.083F + 2);
        for (int i = 0; i < 6; i++) {
            chains[i].xRot = -body.xRot + 0.1F * Mth.sin(age * 0.1F + i);
            chains[i].zRot = 0.08F * Mth.sin(age * 0.13F + i * 2);
        }
        for (int i = 0; i < 2; i++) tails[i].xRot = -0.15F + 0.2F * Mth.sin(t * 0.6F - 1 - i * 0.7F);
    }

    static final class Renderer extends MobRenderer<Carrier.Bearer, CarrierModel> {
        private static final ResourceLocation TEXTURE = new ResourceLocation(Nightblock.MODID, "textures/entity/pallbearer.png");
        private static final RenderType GLOW = RenderType.eyes(new ResourceLocation(Nightblock.MODID, "textures/entity/pallbearer_eyes.png"));

        Renderer(EntityRendererProvider.Context ctx) {
            super(ctx, new CarrierModel(ctx.bakeLayer(LAYER)), 2.0F);
            addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return GLOW;
                }
            });
        }

        @Override
        public ResourceLocation getTextureLocation(Carrier.Bearer b) {
            return TEXTURE;
        }

        @Override
        protected void scale(Carrier.Bearer b, PoseStack pose, float partial) {
            pose.scale(1.4F, 1.4F, 1.4F);
        }

        /** Its wings reach well past the box it is hit in. */
        @Override
        public boolean shouldRender(Carrier.Bearer b, Frustum f, double x, double y, double z) {
            return super.shouldRender(b, f, x, y, z) || b.shouldRender(x, y, z) && f.isVisible(b.getBoundingBox().inflate(3.5));
        }

        @Override
        protected void setupRotations(Carrier.Bearer b, PoseStack pose, float age, float yaw, float partial) {
            pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
            if (b.deathTime <= 0) return;
            // Shot down: it rolls over as it falls.
            float k = Math.min(1, (b.deathTime + partial) / 20F);
            pose.translate(0, 0.7, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(k * k * 200 * ((b.getId() & 1) == 0 ? 1 : -1)));
            pose.mulPose(Axis.XP.rotationDegrees(-k * 35));
            pose.translate(0, -0.7, 0);
        }
    }
}
