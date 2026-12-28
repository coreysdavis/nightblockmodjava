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
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Client only: the Lamplighter (0.161.0). A thin man of twice a man's height in a long coat, a street lamp on his bent neck
 * with a face behind the glass, and a pole with a snuffing bell that is longer than he is tall. Painted by
 * tools/make_lamplighter.py (128x128). The lamp burns while he can be hurt.
 */
public final class LamplighterModel extends HierarchicalModel<Lamplighter.Boss> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "lamplighter"), "main");

    private final ModelPart root, torso, neck, head, rightArm, leftArm, rightFore, leftFore, pole, rightLeg, leftLeg, rightShin, leftShin, rightCoat, leftCoat;

    LamplighterModel(ModelPart root) {
        this.root = root;
        torso = root.getChild("torso");
        neck = torso.getChild("neck");
        head = neck.getChild("head");
        rightArm = torso.getChild("right_arm");
        leftArm = torso.getChild("left_arm");
        rightFore = rightArm.getChild("fore");
        leftFore = leftArm.getChild("fore");
        pole = rightFore.getChild("pole");
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
        rightShin = rightLeg.getChild("shin");
        leftShin = leftLeg.getChild("shin");
        rightCoat = root.getChild("right_coat");
        leftCoat = root.getChild("left_coat");
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition torso = root.addOrReplaceChild("torso", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-4, -19, -2.5F, 8, 19, 5)
                .texOffs(54, 42).addBox(-5, -20, -3.5F, 10, 5, 7), PartPose.offset(0, -2, 0));
        PartDefinition neck = torso.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(50, 16).addBox(-1.5F, -7, -1.5F, 3, 8, 3), PartPose.offset(0, -19.5F, -0.5F));
        neck.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(68, 0).addBox(-4, -1, -4, 8, 1, 8)
                .texOffs(0, 0).addBox(-3.5F, -9, -3.5F, 7, 8, 7)
                .texOffs(28, 0).addBox(-5, -11, -5, 10, 2, 10)
                .texOffs(100, 0).addBox(-2.5F, -14, -2.5F, 5, 3, 5)
                .texOffs(120, 0).addBox(-1, -16, -1, 2, 2, 2), PartPose.offset(0, -6.5F, 0));
        for (int s = -1; s <= 1; s += 2) {
            boolean l = s > 0;
            String side = l ? "left_" : "right_";
            PartDefinition arm = torso.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(l).texOffs(86, 16).addBox(-1.5F, -1, -1.5F, 3, 16, 3),
                    PartPose.offset(5.5F * s, -17.5F, 0));
            PartDefinition fore = arm.addOrReplaceChild("fore", CubeListBuilder.create().mirror(l)
                    .texOffs(98, 16).addBox(-1, 0, -1, 2, 16, 2)
                    .texOffs(106, 16).addBox(-1.5F, 15, -1.5F, 3, 4, 3)
                    .texOffs(118, 16).addBox(-1.4F, 19, -1.2F, 1, 5, 1)
                    .texOffs(118, 16).addBox(0.4F, 19, -1.2F, 1, 5, 1)
                    .texOffs(118, 16).addBox(-0.5F, 19, 0.3F, 1, 4, 1), PartPose.offset(0, 14.5F, 0));
            if (!l) fore.addOrReplaceChild("pole", CubeListBuilder.create()
                    .texOffs(0, 42).addBox(-0.5F, -46, -0.5F, 1, 64, 1)
                    .texOffs(24, 42).addBox(-1.5F, -48, -1.5F, 3, 2, 3)
                    .texOffs(4, 42).addBox(-2.5F, -52, -2.5F, 5, 4, 5), PartPose.offset(0, 17.5F, -1.5F));
            PartDefinition leg = root.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(l).texOffs(62, 16).addBox(-1.5F, 0, -1.5F, 3, 13, 3),
                    PartPose.offset(2.2F * s, -2, 0));
            leg.addOrReplaceChild("shin", CubeListBuilder.create().mirror(l)
                    .texOffs(74, 16).addBox(-1.5F, 0, -1.5F, 3, 13, 3, new net.minecraft.client.model.geom.builders.CubeDeformation(-0.05F))
                    .texOffs(36, 42).addBox(-1.5F, 11.05F, -4.5F, 3, 2, 6), PartPose.offset(0, 13, 0));
            root.addOrReplaceChild(side + "coat", CubeListBuilder.create().mirror(l).texOffs(26, 16).addBox(l ? -0.2F : -4.8F, 0, -3.5F, 5, 17, 7), PartPose.offset(0, -3, 0));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    private float reach, blow;

    @Override
    public void prepareMobModel(Lamplighter.Boss b, float limb, float amount, float partial) {
        reach = Mth.lerp(partial, b.reachO, b.reach);
        reach = reach * reach * (3 - 2 * reach);
        blow = Mth.lerp(partial, b.blowO, b.blow);
    }

    @Override
    public void setupAnim(Lamplighter.Boss b, float limb, float amount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // Long slow steps, the knees coming up high.
        float w = Math.min(1, amount * 1.6F), a = limb * 0.42F, s = Mth.sin(a);
        rightLeg.xRot = s * 0.55F * w;
        leftLeg.xRot = -rightLeg.xRot;
        rightShin.xRot = Math.max(0, Mth.cos(a)) * 0.75F * w;
        leftShin.xRot = Math.max(0, -Mth.cos(a)) * 0.75F * w;
        rightCoat.xRot = rightLeg.xRot * 0.45F;
        leftCoat.xRot = leftLeg.xRot * 0.45F;
        float sway = Mth.sin(age * 0.045F);
        torso.xRot = 0.10F + 0.03F * sway - 0.05F * reach + 0.35F * blow;
        torso.zRot = 0.04F * s * w;
        // The neck is bent under the weight of the lamp; the lamp hangs straight and turns to whom he looks at.
        neck.xRot = 0.5F + 0.04F * sway;
        head.xRot = -0.52F - torso.xRot + Mth.clamp(pitch, -30, 40) * Mth.DEG_TO_RAD * 0.7F;
        head.yRot = Mth.clamp(yaw, -60, 60) * Mth.DEG_TO_RAD;
        head.zRot = 0.07F * Mth.sin(age * 0.07F);
        leftArm.xRot = -rightLeg.xRot * 0.5F - 0.12F - 0.5F * reach;
        leftArm.zRot = -0.10F - 0.03F * sway;
        leftFore.xRot = -0.25F;
        // The pole stands upright in his hand; over a light it leans out, on somebody it comes down hard.
        rightArm.xRot = -0.45F - 0.55F * reach - 1.1F * blow;
        rightArm.zRot = 0.14F;
        rightFore.xRot = -0.95F + 0.35F * reach + 0.4F * blow;
        pole.xRot = -(rightArm.xRot + rightFore.xRot + torso.xRot) + 0.06F * s * w + (1.35F + Mth.clamp(pitch, -40, 60) * Mth.DEG_TO_RAD * 0.9F) * reach + 1.5F * blow;     // down onto what he looks at
        pole.zRot = -0.14F;
    }

    static final class Renderer extends MobRenderer<Lamplighter.Boss, LamplighterModel> {
        private static final ResourceLocation TEXTURE = new ResourceLocation(Nightblock.MODID, "textures/entity/lamplighter.png");
        private static final ResourceLocation LIT = new ResourceLocation(Nightblock.MODID, "textures/entity/lamplighter_lit.png");
        private static final RenderType EYES = RenderType.eyes(new ResourceLocation(Nightblock.MODID, "textures/entity/lamplighter_eyes.png"));

        Renderer(EntityRendererProvider.Context ctx) {
            super(ctx, new LamplighterModel(ctx.bakeLayer(LAYER)), 0.7F);
            addLayer(new Lamp(this));
        }

        @Override
        public ResourceLocation getTextureLocation(Lamplighter.Boss b) {
            return TEXTURE;
        }

        /** Two pale points in the dark; the whole pane alight, face and all, while he can be hurt. */
        private static final class Lamp extends RenderLayer<Lamplighter.Boss, LamplighterModel> {
            Lamp(RenderLayerParent<Lamplighter.Boss, LamplighterModel> r) {
                super(r);
            }

            @Override
            public void render(PoseStack pose, MultiBufferSource buf, int light, Lamplighter.Boss b, float limb, float amount, float part, float age, float yaw, float pitch) {
                if (b.isInvisible()) return;
                float k = Mth.lerp(part, b.glowO, b.glow);
                getParentModel().renderToBuffer(pose, buf.getBuffer(EYES), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
                if (k <= 0.02F) return;
                k *= 0.88F + 0.12F * Mth.sin(age * 0.9F) * Mth.sin(age * 0.37F);
                getParentModel().renderToBuffer(pose, buf.getBuffer(RenderType.entityTranslucentEmissive(LIT)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, k);
                Vec at = new Vec(pose, getParentModel());
                glow(at.pose, buf, GLOW, 1.5F * k, 1F, 0.62F, 0.22F, 0.75F * k);
                at.done();
            }
        }

        /** The middle of the lamp, with the picture's own turning taken out. */
        private record Vec(PoseStack pose) {
            Vec(PoseStack pose, LamplighterModel m) {
                this(pose);
                pose.pushPose();
                m.torso.translateAndRotate(pose);
                m.neck.translateAndRotate(pose);
                m.head.translateAndRotate(pose);
                pose.translate(0, -5 / 16F, 0);
            }

            void done() {
                pose.popPose();
            }
        }
    }

    private static final RenderType GLOW = RenderType.eyes(new ResourceLocation(Nightblock.MODID, "textures/entity/flare_glow.png"));

    /** A soft round light facing whoever looks, at the pose's middle. */
    static void glow(PoseStack pose, MultiBufferSource buf, RenderType type, float size, float r, float g, float b, float a) {
        // Only where it is, never how it is turned.
        org.joml.Vector3f at = pose.last().pose().getTranslation(new org.joml.Vector3f());
        org.joml.Quaternionf cam = net.minecraft.client.Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation();
        pose.pushPose();
        pose.last().pose().identity().translate(at).mul(new Matrix4f(base(cam)));
        Matrix4f m = pose.last().pose();
        VertexConsumer v = buf.getBuffer(type);
        float[][] c = {{-1, -1, 0, 1}, {1, -1, 1, 1}, {1, 1, 1, 0}, {-1, 1, 0, 0}, {-1, 1, 0, 0}, {1, 1, 1, 0}, {1, -1, 1, 1}, {-1, -1, 0, 1}};     // both sides
        for (float[] x : c) v.vertex(m, x[0] * size, x[1] * size, 0).color(r * a, g * a, b * a, 1F).uv(x[2], x[3]).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
        pose.popPose();
    }

    /** The world is drawn already turned to the camera: what faces it is turned by the view and back again. */
    private static Matrix4f base(org.joml.Quaternionf cam) {
        var c = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera();
        Matrix4f view = new Matrix4f().rotateX(c.getXRot() * Mth.DEG_TO_RAD).rotateY((c.getYRot() + 180F) * Mth.DEG_TO_RAD);
        return view.rotate(cam);
    }

    static final class FlareRenderer extends EntityRenderer<Flares.Flare> {
        FlareRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public void render(Flares.Flare f, float yaw, float part, PoseStack pose, MultiBufferSource buf, int light) {
            pose.pushPose();
            pose.translate(0, 0.12, 0);
            float t = f.tickCount + part, k = 0.85F + 0.15F * Mth.sin(t * 1.9F) * Mth.sin(t * 0.7F);
            glow(pose, buf, GLOW, 2.6F * k, 1F, 0.16F, 0.08F, 0.8F);
            glow(pose, buf, GLOW, 0.6F * k, 1F, 0.8F, 0.6F, 1F);
            pose.popPose();
        }

        @Override
        public ResourceLocation getTextureLocation(Flares.Flare f) {
            return new ResourceLocation(Nightblock.MODID, "textures/entity/flare_glow.png");
        }
    }
}
