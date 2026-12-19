package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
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
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.client.event.EntityRenderersEvent;

/**
 * Client only: the Stonewarden and the Frostwarden. Skins are painted by tools/make_wardens.py (128x64 each, plus a
 * "_eyes" glow layer). Model space as for mobs: y grows downwards and y=24 is the feet.
 */
public final class WardenModels {
    private WardenModels() {}

    private static final ModelLayerLocation STONE = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "stonewarden"), "main");
    private static final ModelLayerLocation FROST = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "frostwarden"), "main");

    private static ResourceLocation skin(String name) {
        return new ResourceLocation(Nightblock.MODID, "textures/entity/" + name + ".png");
    }

    static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(STONE, WardenModels::stonewarden);
        e.registerLayerDefinition(FROST, WardenModels::frostwarden);
    }

    static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Wardens.STONEWARDEN.get(), StoneRenderer::new);
        e.registerEntityRenderer(Wardens.FROSTWARDEN.get(), FrostRenderer::new);
    }

    // ------------------------------------------------------------------ Stonewarden

    /**
     * A hunched guardian of grave-stone: a broad cracked body with an iron chest plate, an old headstone strapped to
     * its back, a low head under an iron helm with an amber eye-slit, and long arms that end in great stone fists.
     */
    private static LayerDefinition stonewarden() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-8.0F, -14.0F, -5.0F, 16.0F, 14.0F, 10.0F), PartPose.offset(0.0F, 13.0F, 0.0F));
        body.addOrReplaceChild("chest", CubeListBuilder.create().texOffs(52, 16).addBox(-7.0F, -12.5F, -6.5F, 14.0F, 8.0F, 2.0F), PartPose.ZERO);
        body.addOrReplaceChild("belt", CubeListBuilder.create().texOffs(52, 26).addBox(-6.0F, -3.0F, -5.5F, 12.0F, 3.0F, 11.0F), PartPose.ZERO);
        body.addOrReplaceChild("headstone", CubeListBuilder.create().texOffs(84, 0).addBox(-6.0F, -19.0F, 4.0F, 12.0F, 12.0F, 3.0F),
                PartPose.rotation(-0.12F, 0.0F, 0.0F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -7.0F, -5.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offset(0.0F, 0.0F, -2.0F));
        head.addOrReplaceChild("helm", CubeListBuilder.create().texOffs(32, 0).addBox(-4.5F, -7.5F, -5.5F, 9.0F, 3.0F, 9.0F), PartPose.ZERO);
        armSet(root, "right_arm", -10.0F, false);
        armSet(root, "left_arm", 10.0F, true);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(84, 40).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 11.0F, 6.0F),
                PartPose.offset(-4.5F, 13.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(84, 40).mirror().addBox(-3.0F, 0.0F, -3.0F, 6.0F, 11.0F, 6.0F),
                PartPose.offset(4.5F, 13.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    private static void armSet(PartDefinition root, String name, float x, boolean mirror) {
        CubeListBuilder arm = CubeListBuilder.create().mirror(mirror)
                .texOffs(0, 40).addBox(-3.0F, -2.0F, -3.0F, 6.0F, 18.0F, 6.0F)
                .texOffs(24, 40).addBox(-3.5F, 15.0F, -3.5F, 7.0F, 6.0F, 7.0F)
                .texOffs(52, 40).addBox(mirror ? -3.5F : -4.5F, -3.5F, -4.0F, 8.0F, 5.0F, 8.0F);
        root.addOrReplaceChild(name, arm, PartPose.offset(x, 2.0F, 0.0F));
    }

    private static final class StoneModel extends HierarchicalModel<Wardens.Stonewarden> {
        private final ModelPart root, body, head, rightArm, leftArm, rightLeg, leftLeg;

        StoneModel(ModelPart root) {
            this.root = root;
            this.body = root.getChild("body");
            this.head = root.getChild("head");
            this.rightArm = root.getChild("right_arm");
            this.leftArm = root.getChild("left_arm");
            this.rightLeg = root.getChild("right_leg");
            this.leftLeg = root.getChild("left_leg");
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(Wardens.Stonewarden w, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
            float partial = age - w.tickCount;
            head.yRot = headYaw * Mth.DEG_TO_RAD;
            head.xRot = headPitch * Mth.DEG_TO_RAD;
            float walk = Mth.cos(limbSwing * 0.5F) * 1.1F * limbSwingAmount;
            rightLeg.xRot = walk;
            leftLeg.xRot = -walk;
            float breathe = Mth.sin(age * 0.06F) * 0.04F;
            float armR = -walk * 0.5F + breathe, armL = walk * 0.5F + breathe;
            body.xRot = 0.08F;
            float punch = w.punch(partial);
            if (punch > 0) {
                float swing = Mth.sin(punch * Mth.PI) * 1.7F;
                armR -= swing;
                armL -= swing * 0.6F;
            }
            float slam = w.slamTicks(partial);
            if (slam > 0) {
                float lift;
                if (slam < 10) lift = slam / 10.0F;                       // both fists go up...
                else if (slam < 13) lift = 1.0F - (slam - 10) / 3.0F * 1.15F; // ...come down hard...
                else lift = -0.15F * (1.0F - (slam - 13) / 7.0F);         // ...and settle.
                armR = -2.9F * lift;
                armL = -2.9F * lift;
                body.xRot = 0.08F + (lift < 0 ? 0.35F : -0.15F * lift);
            }
            rightArm.xRot = armR;
            leftArm.xRot = armL;
            rightArm.zRot = 0.06F;
            leftArm.zRot = -0.06F;
        }
    }

    private static final class StoneRenderer extends MobRenderer<Wardens.Stonewarden, StoneModel> {
        private static final ResourceLocation TEXTURE = skin("stonewarden");

        StoneRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new StoneModel(ctx.bakeLayer(STONE)), 0.9F);
            addLayer(new Glow<>(this, "stonewarden"));
        }

        @Override
        protected void scale(Wardens.Stonewarden w, PoseStack pose, float partialTick) {
            pose.scale(1.15F, 1.15F, 1.15F);
        }

        @Override
        public ResourceLocation getTextureLocation(Wardens.Stonewarden w) {
            return TEXTURE;
        }
    }

    // ------------------------------------------------------------------ Frostwarden

    /**
     * A hooded sentinel of ice that floats a hand above the ground: a long robe that ends in icicles, a mantle with
     * ice spikes, a dark face under the hood with pale blue eyes and a crown of icicles, and both hands held out to a
     * frost crystal that turns in the air before it.
     */
    private static LayerDefinition frostwarden() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition core = root.addOrReplaceChild("core", CubeListBuilder.create(), PartPose.ZERO);
        core.addOrReplaceChild("robe", CubeListBuilder.create().texOffs(0, 34).addBox(-5.0F, 8.0F, -4.0F, 10.0F, 14.0F, 8.0F), PartPose.ZERO);
        PartDefinition torso = core.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(36, 16).addBox(-4.0F, -4.0F, -3.0F, 8.0F, 12.0F, 6.0F), PartPose.ZERO);
        torso.addOrReplaceChild("mantle", CubeListBuilder.create().texOffs(64, 0).addBox(-6.0F, -4.5F, -4.0F, 12.0F, 3.0F, 8.0F), PartPose.ZERO);
        torso.addOrReplaceChild("spike_right", CubeListBuilder.create().texOffs(48, 34).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(-5.0F, -4.0F, 0.0F, 0.0F, 0.0F, -0.35F));
        torso.addOrReplaceChild("spike_left", CubeListBuilder.create().texOffs(48, 34).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(5.0F, -4.0F, 0.0F, 0.0F, 0.0F, 0.35F));
        PartDefinition head = core.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offset(0.0F, -4.0F, 0.0F));
        head.addOrReplaceChild("hood", CubeListBuilder.create().texOffs(0, 16).addBox(-4.5F, -8.5F, -4.5F, 9.0F, 9.0F, 9.0F), PartPose.ZERO);
        head.addOrReplaceChild("crown", CubeListBuilder.create()
                .texOffs(56, 34).addBox(-3.5F, -11.0F, -2.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(56, 34).addBox(2.5F, -11.0F, -2.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(60, 34).addBox(-0.5F, -12.5F, -3.0F, 1.0F, 4.0F, 1.0F), PartPose.ZERO);
        core.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(36, 34).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 13.0F, 3.0F),
                PartPose.offset(-5.5F, -2.0F, 0.0F));
        core.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(36, 34).mirror().addBox(-1.5F, -1.0F, -1.5F, 3.0F, 13.0F, 3.0F),
                PartPose.offset(5.5F, -2.0F, 0.0F));
        PartDefinition crystal = core.addOrReplaceChild("crystal", CubeListBuilder.create().texOffs(64, 16).addBox(-2.0F, -3.0F, -2.0F, 4.0F, 6.0F, 4.0F),
                PartPose.offset(0.0F, 4.0F, -10.0F));
        crystal.addOrReplaceChild("shard", CubeListBuilder.create().texOffs(80, 16).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.rotation(0.0F, 0.0F, Mth.PI / 4));
        return LayerDefinition.create(mesh, 128, 64);
    }

    private static final class FrostModel extends HierarchicalModel<Wardens.Frostwarden> {
        private final ModelPart root, core, head, rightArm, leftArm, crystal, robe;

        FrostModel(ModelPart root) {
            this.root = root;
            this.core = root.getChild("core");
            this.head = core.getChild("head");
            this.rightArm = core.getChild("right_arm");
            this.leftArm = core.getChild("left_arm");
            this.crystal = core.getChild("crystal");
            this.robe = core.getChild("robe");
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(Wardens.Frostwarden w, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
            float partial = age - w.tickCount;
            head.yRot = headYaw * Mth.DEG_TO_RAD;
            head.xRot = headPitch * Mth.DEG_TO_RAD;
            core.y = Mth.sin(age * 0.08F) * 0.8F - 0.5F;   // it floats, rising and sinking a little
            robe.xRot = Mth.clamp(limbSwingAmount, 0.0F, 1.0F) * 0.25F;   // the robe trails when it glides along
            float cast = w.cast(partial);
            float reach = -0.95F - Mth.sin(cast * Mth.PI) * 0.6F;
            rightArm.xRot = reach + Mth.sin(age * 0.08F) * 0.05F;
            leftArm.xRot = reach - Mth.sin(age * 0.08F) * 0.05F;
            rightArm.zRot = -0.3F;
            leftArm.zRot = 0.3F;
            rightArm.yRot = 0.25F;
            leftArm.yRot = -0.25F;
            crystal.yRot = age * 0.07F + cast * 2.0F;
            crystal.y = 4.0F + Mth.sin(age * 0.12F) * 0.8F - cast * 1.5F;
        }
    }

    private static final class FrostRenderer extends MobRenderer<Wardens.Frostwarden, FrostModel> {
        private static final ResourceLocation TEXTURE = skin("frostwarden");

        FrostRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new FrostModel(ctx.bakeLayer(FROST)), 0.5F);
            addLayer(new Glow<>(this, "frostwarden"));
        }

        @Override
        protected void scale(Wardens.Frostwarden w, PoseStack pose, float partialTick) {
            pose.scale(1.1F, 1.1F, 1.1F);
        }

        @Override
        public ResourceLocation getTextureLocation(Wardens.Frostwarden w) {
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
