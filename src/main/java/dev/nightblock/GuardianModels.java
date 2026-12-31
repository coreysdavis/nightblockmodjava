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
import net.minecraft.client.renderer.MultiBufferSource;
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
    private static final ModelLayerLocation SEXTON = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "sexton"), "main");
    private static final ModelLayerLocation GARDENER = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "old_gardener"), "main");
    private static final ModelLayerLocation FURNACE = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "furnace_master"), "main");
    private static final ModelLayerLocation BELLRINGER = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "bellringer"), "main");
    private static final ModelLayerLocation WARDEN = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "grave_warden"), "main");

    private static ResourceLocation skin(String name) {
        return new ResourceLocation(Nightblock.MODID, "textures/entity/" + name + ".png");
    }

    static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(TOLL, GuardianModels::tollkeeper);
        e.registerLayerDefinition(SEXTON, GuardianModels::sexton);
        e.registerLayerDefinition(GARDENER, GuardianModels::gardener);
        e.registerLayerDefinition(FURNACE, GuardianModels::furnace);
        e.registerLayerDefinition(BELLRINGER, GuardianModels::bellringer);
        e.registerLayerDefinition(WARDEN, GuardianModels::warden);
    }

    static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Guardians.TOLLKEEPER.get(), TollRenderer::new);
        e.registerEntityRenderer(Guardians.SEXTON.get(), SextonRenderer::new);
        e.registerEntityRenderer(Guardians.GARDENER.get(), GardenerRenderer::new);
        e.registerEntityRenderer(Guardians.FURNACE_MASTER.get(), FurnaceRenderer::new);
        e.registerEntityRenderer(Guardians.BELLRINGER.get(), BellringerRenderer::new);
        e.registerEntityRenderer(Guardians.GRAVE_WARDEN.get(), WardenRenderer::new);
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
        PartDefinition box = body.addOrReplaceChild("box", CubeListBuilder.create().texOffs(32, 16).addBox(-3.0F, -10.0F, -5.5F, 6.0F, 5.0F, 3.0F), PartPose.ZERO);
        // 0.181.0: the box's lid, hinged at the bottom, falls open when he is winded; behind it, his takings glint.
        box.addOrReplaceChild("coins", CubeListBuilder.create().texOffs(30, 2).addBox(-2.5F, -9.5F, -5.75F, 5.0F, 4.0F, 0.25F), PartPose.ZERO);
        box.addOrReplaceChild("lid", CubeListBuilder.create().texOffs(32, 16).addBox(-3.0F, -5.0F, -0.6F, 6.0F, 5.0F, 0.6F), PartPose.offset(0.0F, -5.0F, -5.8F));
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
        private final ModelPart root, body, head, rightArm, leftArm, pole, chain, rightLeg, leftLeg, lid;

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
            this.lid = body.getChild("box").getChild("lid");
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

            // His toll box hangs open while he is winded (the weak point).
            lid.xRot = t.boxOpen() ? 1.45F + Mth.sin(age * 0.6F) * 0.06F : 0F;
            // Guarding: hunched over his toll box, both arms locked across it, head down.
            if (t.guarding() && t.anim() == 0) {
                body.xRot = 0.42F + breathe * 0.5F;
                head.xRot += 0.35F;
                rightArm.xRot = -1.15F;
                rightArm.yRot = -0.55F;
                rightArm.zRot = 0.1F;
                leftArm.xRot = -1.05F;
                leftArm.yRot = 0.6F;
                leftArm.zRot = -0.1F;
                chain.xRot = -leftArm.xRot * 0.8F;
                pole.xRot = -0.25F;
                rightLeg.xRot *= 0.3F;
                leftLeg.xRot *= 0.3F;
            }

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

    // ------------------------------------------------------------------ the Sexton (0.141.0)

    /**
     * Hunched and long-armed in a ragged cassock that reaches the floor: a pale long face in a pointed hood, a mantle
     * over his shoulders with a candle stub burning on each, a spade in his right hand and a lantern hanging from his left.
     */
    private static LayerDefinition sexton() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-5.0F, -12.0F, -3.0F, 10.0F, 12.0F, 6.0F), PartPose.offset(0.0F, 12.0F, 0.0F));
        PartDefinition mantle = body.addOrReplaceChild("mantle", CubeListBuilder.create().texOffs(88, 0).addBox(-6.0F, -12.5F, -3.5F, 12.0F, 3.0F, 7.0F), PartPose.ZERO);
        mantle.addOrReplaceChild("candle_r", CubeListBuilder.create().texOffs(70, 0).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offset(-4.5F, -12.5F, 0.5F));
        mantle.addOrReplaceChild("candle_l", CubeListBuilder.create().texOffs(70, 0).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(4.5F, -12.5F, 0.5F));
        root.addOrReplaceChild("skirt", CubeListBuilder.create().texOffs(32, 16).addBox(-5.5F, 0.0F, -3.5F, 11.0F, 11.0F, 7.0F),
                PartPose.offset(0.0F, 12.0F, 0.0F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offset(0.0F, 2.0F, -3.0F));
        head.addOrReplaceChild("face", CubeListBuilder.create().texOffs(32, 0).addBox(-3.0F, -7.0F, -4.4F, 6.0F, 7.0F, 1.0F), PartPose.ZERO);
        head.addOrReplaceChild("peak", CubeListBuilder.create().texOffs(48, 0).addBox(-2.0F, -10.0F, -1.0F, 4.0F, 3.0F, 5.0F),
                PartPose.rotation(-0.35F, 0.0F, 0.0F));
        PartDefinition right = root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(0, 36).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 14.0F, 4.0F),
                PartPose.offset(-6.5F, 2.0F, -1.0F));
        PartDefinition spade = right.addOrReplaceChild("spade", CubeListBuilder.create().texOffs(16, 36).addBox(-0.5F, -0.5F, -16.0F, 1.0F, 1.0F, 22.0F),
                PartPose.offsetAndRotation(0.0F, 12.0F, -1.0F, -Mth.HALF_PI + 0.2F, 0.0F, 0.0F));
        spade.addOrReplaceChild("blade", CubeListBuilder.create().texOffs(64, 36).addBox(-2.5F, -0.5F, 0.0F, 5.0F, 1.0F, 7.0F),
                PartPose.offset(0.0F, 0.0F, 5.0F));
        PartDefinition left = root.addOrReplaceChild("left_arm", CubeListBuilder.create().mirror().texOffs(0, 36).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 14.0F, 4.0F),
                PartPose.offset(6.5F, 2.0F, -1.0F));
        PartDefinition hook = left.addOrReplaceChild("hook", CubeListBuilder.create().texOffs(80, 16).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                PartPose.offset(0.0F, 13.0F, 0.0F));
        hook.addOrReplaceChild("lantern", CubeListBuilder.create().texOffs(68, 16).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F),
                PartPose.offset(0.0F, 4.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(100, 36).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(-2.5F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(100, 36).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(2.5F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    private static final class SextonModel extends HierarchicalModel<Guardians.Sexton> {
        private final ModelPart root, body, skirt, head, rightArm, leftArm, spade, hook, lantern, rightLeg, leftLeg;

        SextonModel(ModelPart root) {
            this.root = root;
            this.body = root.getChild("body");
            this.skirt = root.getChild("skirt");
            this.head = root.getChild("head");
            this.rightArm = root.getChild("right_arm");
            this.leftArm = root.getChild("left_arm");
            this.spade = rightArm.getChild("spade");
            this.hook = leftArm.getChild("hook");
            this.lantern = hook.getChild("lantern");
            this.rightLeg = root.getChild("right_leg");
            this.leftLeg = root.getChild("left_leg");
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(Guardians.Sexton t, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            float partial = age - t.tickCount;
            head.yRot = headYaw * Mth.DEG_TO_RAD;
            head.xRot = headPitch * Mth.DEG_TO_RAD + 0.25F;
            float walk = Mth.cos(limbSwing * 0.4F) * 0.7F * limbSwingAmount;
            rightLeg.xRot = walk;
            leftLeg.xRot = -walk;
            skirt.xRot = Math.abs(walk) * 0.15F;
            skirt.zRot = Mth.sin(limbSwing * 0.4F) * 0.04F * limbSwingAmount;
            float breathe = Mth.sin(age * 0.045F) * 0.04F;
            body.xRot = 0.38F + breathe;   // hunched
            rightArm.xRot = -walk * 0.3F - 0.2F;
            leftArm.xRot = walk * 0.3F + breathe - 0.1F;
            leftArm.zRot = -0.06F;
            hook.xRot = -leftArm.xRot + Mth.sin(age * 0.09F) * 0.08F;   // the lantern hangs straight down and sways
            hook.zRot = -leftArm.zRot;
            if (t.open()) {
                // His lantern swells and blazes while he swings it (the weak point).
                float big = 2.3F + Mth.sin(age * 0.7F) * 0.12F;
                lantern.xScale = lantern.yScale = lantern.zScale = big;
            }
            // Guarding: bent low behind the lantern, held out before him at arm's length, the spade across him.
            if (t.guarding() && t.anim() == 0) {
                body.xRot = 0.62F + breathe * 0.5F;
                head.xRot += 0.3F;
                leftArm.xRot = -1.65F + Mth.sin(age * 0.07F) * 0.05F;
                leftArm.yRot = 0.35F;
                hook.xRot = -leftArm.xRot;
                rightArm.xRot = -1.0F;
                rightArm.yRot = -0.6F;
                rightLeg.xRot *= 0.3F;
                leftLeg.xRot *= 0.3F;
            }

            float p = t.animProgress(partial);
            switch (t.anim()) {
                case Guardians.SWING -> {
                    // The lantern on its hook goes round in wide arcs in front of him, one side and then the other.
                    float tick = p * Guardians.Sexton.SWING_LENGTH;
                    float in = span(p, 0.0F, 0.12F) * (1 - span(p, 0.93F, 1.0F));
                    float side = 0;
                    for (int i = 0; i < Guardians.Sexton.SWINGS.length; i++) {
                        float hit = Guardians.Sexton.SWINGS[i], sign = i % 2 == 0 ? 1 : -1;
                        side += sign * (i == 0 ? 1 : 2) * span(tick, hit - 9, hit + 3);
                    }
                    side -= span(tick, 66, 78);
                    leftArm.xRot = -1.35F * in;
                    leftArm.yRot = side * 0.95F * in;
                    leftArm.zRot = 0;
                    hook.xRot = 1.35F * in - 0.5F * in;
                    hook.zRot = -side * 0.9F * in + Mth.sin(age * 0.25F) * 0.25F * in;
                    body.yRot = side * 0.3F * in;
                    body.xRot = 0.38F + 0.12F * in;
                    head.xRot += 0.15F * in;
                }
                case Guardians.TETHER -> {
                    // The lantern thrust up and forward, the other hand drawing the line in.
                    float in = span(p, 0.0F, 0.1F) * (1 - span(p, 0.9F, 1.0F));
                    leftArm.xRot = -0.1F - 2.1F * in;
                    hook.xRot = -leftArm.xRot;
                    rightArm.xRot = -1.2F * in + Mth.sin(age * 0.5F) * 0.25F * in;
                    rightArm.yRot = -0.45F * in;
                    spade.xRot = (-Mth.HALF_PI + 0.2F) + 1.0F * in;
                    body.xRot = 0.38F - 0.3F * in;
                    head.xRot -= 0.3F * in;
                }
                case Guardians.SPADE -> {
                    // The spade swings out wide, then right across in front of him.
                    float up = span(p, 0.0F, 0.45F) * (1 - span(p, 0.85F, 1.0F));
                    rightArm.zRot = 0.08F + 1.4F * up;
                    rightArm.yRot = 0.9F * span(p, 0.0F, 0.55F) - 2.7F * span(p, 0.58F, 0.72F) + 1.8F * span(p, 0.85F, 1.0F);
                    rightArm.xRot = -0.4F * up;
                    spade.xRot = (-Mth.HALF_PI + 0.2F) + 1.2F * up;
                    body.yRot = 0.35F * span(p, 0.0F, 0.55F) - 0.8F * span(p, 0.58F, 0.72F) + 0.45F * span(p, 0.85F, 1.0F);
                }
                case Guardians.BEAM -> {
                    // The lantern held up high in front of him while the light rolls out.
                    float lift = span(p, 0.0F, 0.2F) * (1 - span(p, 0.9F, 1.0F));
                    leftArm.xRot = -0.1F - 2.3F * lift;
                    leftArm.zRot = -0.06F + 0.15F * lift;
                    hook.xRot = -leftArm.xRot;
                    head.xRot -= 0.4F * lift;
                    body.xRot = 0.38F - 0.25F * lift;
                }
                case Guardians.RAISE -> {
                    // Both hands on the spade: up over his head, then driven down into the floor, and held there.
                    float lift = span(p, 0.0F, 0.5F), down = span(p, 0.6F, 0.68F), back = span(p, 0.88F, 1.0F);
                    rightArm.xRot = -0.2F - 2.8F * lift + 2.2F * down + 0.8F * back;
                    leftArm.xRot = rightArm.xRot;
                    leftArm.zRot = 0.35F * (1 - back);
                    rightArm.zRot = -0.2F * (1 - back);
                    spade.xRot = (-Mth.HALF_PI + 0.2F) * (1 - lift) + (Mth.HALF_PI * 0.15F) * lift * (1 - back) + (-Mth.HALF_PI + 0.2F) * back;
                    body.xRot = 0.38F - 0.2F * lift + 0.5F * down - 0.3F * back;
                    head.xRot += 0.35F * down * (1 - back);
                }
                case Guardians.COWER -> {
                    // Arms up over his face against the light, shaking.
                    float in = span(p, 0.0F, 0.08F);
                    float shake = Mth.sin(age * 1.6F) * 0.06F * in;
                    rightArm.xRot = -2.1F * in + shake;
                    leftArm.xRot = -2.1F * in - shake;
                    rightArm.zRot = -0.5F * in;
                    leftArm.zRot = 0.5F * in;
                    body.xRot = 0.38F - 0.3F * in;
                    head.xRot += 0.4F * in;
                    hook.xRot = -leftArm.xRot;
                }
                case Guardians.ROAR -> {
                    float r = span(p, 0.0F, 0.2F) * (1 - span(p, 0.8F, 1.0F));
                    head.xRot -= 0.8F * r;
                    body.xRot = 0.38F - 0.45F * r;
                    rightArm.zRot = 1.2F * r;
                    leftArm.zRot = -1.2F * r;
                    rightArm.xRot = -0.7F * r;
                    leftArm.xRot = -0.7F * r;
                    hook.xRot = -leftArm.xRot;
                }
                default -> {}
            }
        }
    }

    private static final class SextonRenderer extends MobRenderer<Guardians.Sexton, SextonModel> {
        private static final ResourceLocation TEXTURE = skin("sexton");

        SextonRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new SextonModel(ctx.bakeLayer(SEXTON)), 1.0F);
            addLayer(new Glow<>(this, "sexton"));
        }

        @Override
        protected void scale(Guardians.Sexton t, PoseStack pose, float partialTick) {
            pose.scale(1.4F, 1.4F, 1.4F);
        }

        /** The last rites: out of the light he is only a faint shape, and his eyes. */
        @Override
        protected boolean isBodyVisible(Guardians.Sexton t) {
            return !t.dark() && super.isBodyVisible(t);
        }

        @Override
        public ResourceLocation getTextureLocation(Guardians.Sexton t) {
            return TEXTURE;
        }
    }

    // ------------------------------------------------------------------ the Old Gardener (0.141.0)

    /**
     * Tall and stooped in a long coat gone to moss, roots trailing from its hem: a face of old bark under a wide, rotten
     * straw hat, two pale green lights deep in it, mushrooms growing on his shoulders, root fingers, and a rusted rake.
     */
    private static LayerDefinition gardener() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-5.0F, -12.0F, -3.0F, 10.0F, 12.0F, 6.0F), PartPose.offset(0.0F, 12.0F, 0.0F));
        PartDefinition stem = body.addOrReplaceChild("mushroom", CubeListBuilder.create().texOffs(68, 16).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(3.5F, -12.0F, 0.5F, 0.0F, 0.0F, 0.2F));
        stem.addOrReplaceChild("cap", CubeListBuilder.create().texOffs(76, 16).addBox(-2.0F, -3.0F, -2.0F, 4.0F, 1.0F, 4.0F), PartPose.ZERO);
        PartDefinition stem2 = body.addOrReplaceChild("mushroom2", CubeListBuilder.create().texOffs(68, 16).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(-4.0F, -11.5F, 1.5F, 0.15F, 0.0F, -0.35F));
        stem2.addOrReplaceChild("cap2", CubeListBuilder.create().texOffs(76, 16).addBox(-2.0F, -3.0F, -2.0F, 4.0F, 1.0F, 4.0F), PartPose.ZERO);
        PartDefinition coat = root.addOrReplaceChild("skirt", CubeListBuilder.create().texOffs(32, 16).addBox(-5.5F, 0.0F, -3.5F, 11.0F, 11.0F, 7.0F),
                PartPose.offset(0.0F, 12.0F, 0.0F));
        for (int i = 0; i < 3; i++) {
            coat.addOrReplaceChild("trail" + i, CubeListBuilder.create().texOffs(92, 16).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 6.0F, 1.0F),
                    PartPose.offsetAndRotation(-3.5F + 3.5F * i, 10.0F, 3.0F, 1.15F + 0.1F * i, 0.0F, 0.15F * (i - 1)));
        }
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offset(0.0F, 1.0F, -3.0F));
        head.addOrReplaceChild("brim", CubeListBuilder.create().texOffs(32, 0).addBox(-7.0F, -7.5F, -7.0F, 14.0F, 1.0F, 14.0F),
                PartPose.rotation(0.08F, 0.0F, 0.04F));
        head.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(88, 0).addBox(-4.0F, -11.5F, -4.0F, 8.0F, 4.0F, 8.0F),
                PartPose.rotation(0.0F, 0.0F, 0.1F));
        PartDefinition right = root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(0, 36).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 14.0F, 4.0F),
                PartPose.offset(-6.5F, 2.0F, -1.0F));
        PartDefinition left = root.addOrReplaceChild("left_arm", CubeListBuilder.create().mirror().texOffs(0, 36).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 14.0F, 4.0F),
                PartPose.offset(6.5F, 2.0F, -1.0F));
        for (PartDefinition arm : new PartDefinition[]{right, left}) for (int i = 0; i < 3; i++) {
            arm.addOrReplaceChild("finger" + i, CubeListBuilder.create().texOffs(86, 36).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                    PartPose.offsetAndRotation(-1.2F + 1.2F * i, 12.5F, -1.0F, -0.2F, 0.0F, 0.25F * (i - 1)));
        }
        PartDefinition rake = right.addOrReplaceChild("rake", CubeListBuilder.create().texOffs(16, 36).addBox(-0.5F, -0.5F, -18.0F, 1.0F, 1.0F, 24.0F),
                PartPose.offsetAndRotation(0.0F, 12.0F, -1.0F, -Mth.HALF_PI + 0.2F, 0.0F, 0.0F));
        PartDefinition rakeHead = rake.addOrReplaceChild("rake_head", CubeListBuilder.create().texOffs(66, 36).addBox(-4.5F, -0.5F, 0.0F, 9.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, 0.0F, 6.0F));
        rakeHead.addOrReplaceChild("tines", CubeListBuilder.create().texOffs(66, 40).addBox(-4.5F, 0.5F, 0.0F, 9.0F, 3.0F, 1.0F), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(100, 36).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(-2.5F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(100, 36).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(2.5F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    private static final class GardenerModel extends HierarchicalModel<Guardians.Gardener> {
        private final ModelPart root, body, skirt, head, rightArm, leftArm, rake, rightLeg, leftLeg, shroom, shroom2;

        GardenerModel(ModelPart root) {
            this.root = root;
            this.body = root.getChild("body");
            this.skirt = root.getChild("skirt");
            this.head = root.getChild("head");
            this.rightArm = root.getChild("right_arm");
            this.leftArm = root.getChild("left_arm");
            this.rake = rightArm.getChild("rake");
            this.shroom = body.getChild("mushroom");
            this.shroom2 = body.getChild("mushroom2");
            this.rightLeg = root.getChild("right_leg");
            this.leftLeg = root.getChild("left_leg");
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(Guardians.Gardener t, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            float partial = age - t.tickCount;
            head.yRot = headYaw * Mth.DEG_TO_RAD;
            head.xRot = headPitch * Mth.DEG_TO_RAD + 0.3F;
            float walk = Mth.cos(limbSwing * 0.35F) * 0.6F * limbSwingAmount;
            rightLeg.xRot = walk;
            leftLeg.xRot = -walk;
            skirt.xRot = Math.abs(walk) * 0.12F;
            float breathe = Mth.sin(age * 0.04F) * 0.035F;
            body.xRot = 0.32F + breathe;   // stooped
            body.zRot = Mth.sin(age * 0.023F) * 0.03F;
            rightArm.xRot = -walk * 0.25F - 0.25F;
            leftArm.xRot = walk * 0.4F + breathe;
            leftArm.zRot = -0.12F;
            if (t.open()) {
                // The mushrooms on his shoulders swell and throb before the spores fly (the weak point).
                float big = 1.4F + 2.4F * t.animProgress(partial) + Mth.sin(age * 0.9F) * 0.15F;
                for (ModelPart m : new ModelPart[]{shroom, shroom2}) m.xScale = m.yScale = m.zScale = big;
            }
            if (t.guarding() && t.anim() == 0) {
                // Curled up in his bark (the staves of it are a layer of their own).
                body.xRot = 0.6F + breathe * 0.4F;
                head.xRot += 0.35F;
                rightArm.xRot = -1.2F;
                rightArm.yRot = -0.7F;
                leftArm.xRot = -1.2F;
                leftArm.yRot = 0.7F;
            }

            float p = t.animProgress(partial);
            switch (t.anim()) {
                case Guardians.SHARE -> {
                    // One long arm held out, the root fingers spread at whoever carries the seed.
                    float in = span(p, 0.0F, 0.15F) * (1 - span(p, 0.88F, 1.0F));
                    leftArm.xRot = -1.55F * in + Mth.sin(age * 0.4F) * 0.05F * in;
                    leftArm.yRot = 0.1F * in;
                    head.xRot -= 0.2F * in;
                    body.yRot = 0.2F * in;
                }
                case Guardians.RAKE -> {
                    // The rake swung up and round, then dragged across in front of him.
                    float up = span(p, 0.0F, 0.5F) * (1 - span(p, 0.85F, 1.0F));
                    rightArm.zRot = 0.1F + 1.3F * up;
                    rightArm.yRot = 0.9F * span(p, 0.0F, 0.55F) - 2.6F * span(p, 0.58F, 0.72F) + 1.7F * span(p, 0.85F, 1.0F);
                    rightArm.xRot = -0.5F * up;
                    rake.xRot = (-Mth.HALF_PI + 0.2F) + 1.3F * up;
                    body.yRot = 0.35F * span(p, 0.0F, 0.55F) - 0.8F * span(p, 0.58F, 0.72F) + 0.45F * span(p, 0.85F, 1.0F);
                }
                case Guardians.SINK -> {
                    // Down into the roots, arms going up last.
                    root.y = 40.0F * p * p;
                    rightArm.xRot = -2.6F * p;
                    leftArm.xRot = -2.6F * p;
                    head.xRot += 0.5F * p;
                }
                case Guardians.EMERGE -> {
                    // Bursting up out of the floor, arms flung wide.
                    float in = span(p, 0.0F, 0.45F);
                    root.y = 40.0F * (1 - in);
                    float wide = (1 - span(p, 0.6F, 1.0F));
                    rightArm.zRot = 1.4F * wide;
                    leftArm.zRot = -1.4F * wide;
                    rightArm.xRot = -1.2F * wide;
                    leftArm.xRot = -1.2F * wide;
                    head.xRot -= 0.6F * wide;
                    body.xRot = 0.32F - 0.4F * wide;
                }
                case Guardians.SPORES -> {
                    // Bent double, shaking, and then the spores burst from his back.
                    float in = span(p, 0.0F, 0.3F) * (1 - span(p, 0.75F, 1.0F));
                    float shake = Mth.sin(age * 1.9F) * 0.05F * in;
                    body.xRot = 0.32F + 0.5F * in + shake;
                    head.xRot += 0.4F * in;
                    rightArm.zRot = 0.6F * in;
                    leftArm.zRot = -0.6F * in;
                    rightArm.xRot = -0.25F + 0.3F * in;
                    leftArm.xRot = 0.3F * in;
                }
                case Guardians.GRAB -> {
                    // Both hands plunged into the floor in front of him, and held there.
                    float down = span(p, 0.1F, 0.55F) * (1 - span(p, 0.85F, 1.0F));
                    body.xRot = 0.32F + 0.6F * down;
                    rightArm.xRot = -0.25F - 0.9F * down;
                    leftArm.xRot = -0.9F * down;
                    rightArm.zRot = 0.15F * down;
                    leftArm.zRot = -0.15F * down;
                    head.xRot += 0.2F * down;
                }
                case Guardians.SOAK -> {
                    // Arms over his hat against the water, shivering.
                    float in = span(p, 0.0F, 0.08F);
                    float shake = Mth.sin(age * 1.7F) * 0.06F * in;
                    rightArm.xRot = -2.4F * in + shake;
                    leftArm.xRot = -2.4F * in - shake;
                    rightArm.zRot = -0.4F * in;
                    leftArm.zRot = 0.4F * in;
                    head.xRot += 0.45F * in;
                    body.xRot = 0.32F + 0.25F * in;
                }
                case Guardians.ROAR -> {
                    float r = span(p, 0.0F, 0.2F) * (1 - span(p, 0.8F, 1.0F));
                    head.xRot -= 0.8F * r;
                    body.xRot = 0.32F - 0.45F * r;
                    rightArm.zRot = 1.3F * r;
                    leftArm.zRot = -1.3F * r;
                    rightArm.xRot = -0.8F * r;
                    leftArm.xRot = -0.8F * r;
                }
                default -> {}
            }
        }
    }

    /** His guard: staves of old bark closed round him, with gaps his eyes look out of. */
    private static final class Bark extends net.minecraft.client.renderer.entity.layers.RenderLayer<Guardians.Gardener, GardenerModel> {
        Bark(RenderLayerParent<Guardians.Gardener, GardenerModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buf, int light, Guardians.Gardener t, float limbSwing, float limbSwingAmount,
                           float partial, float age, float headYaw, float headPitch) {
            if (!t.guarding() || t.isInvisible()) return;
            net.minecraft.client.renderer.block.BlockRenderDispatcher blocks = net.minecraft.client.Minecraft.getInstance().getBlockRenderer();
            for (int i = 0; i < 7; i++) {
                pose.pushPose();
                pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(26F + i * 360F / 7F));
                // Leaning in at the top, breathing a little, each a different height.
                pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-9F + Mth.sin(age * 0.05F + i) * 1.2F));
                float tall = 2.0F + (i * 5 % 7) * 0.09F;
                pose.translate(-0.24F, 1.5F - tall, -0.86F);
                pose.scale(0.48F, tall, 0.2F);
                blocks.renderSingleBlock((i % 3 == 1 ? net.minecraft.world.level.block.Blocks.MANGROVE_WOOD : net.minecraft.world.level.block.Blocks.DARK_OAK_WOOD).defaultBlockState(),
                        pose, buf, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, net.minecraftforge.client.model.data.ModelData.EMPTY, null);
                pose.popPose();
            }
        }
    }

    private static final class GardenerRenderer extends MobRenderer<Guardians.Gardener, GardenerModel> {
        private static final ResourceLocation TEXTURE = skin("old_gardener");

        GardenerRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new GardenerModel(ctx.bakeLayer(GARDENER)), 1.0F);
            addLayer(new Glow<>(this, "old_gardener"));
            addLayer(new Bark(this));
        }

        @Override
        protected void scale(Guardians.Gardener t, PoseStack pose, float partialTick) {
            pose.scale(1.4F, 1.4F, 1.4F);
        }

        @Override
        public ResourceLocation getTextureLocation(Guardians.Gardener t) {
            return TEXTURE;
        }
    }

    // ------------------------------------------------------------------ the Furnace Master (0.141.0)

    /**
     * Huge and broad, bare-chested and burned, in a scorched leather apron: an iron smith's mask with one glowing slit,
     * scorched iron pauldrons, a little furnace chimney smoking on his back, forearms wrapped in leather, and a great
     * sledgehammer with a glowing crack in its head.
     */
    private static LayerDefinition furnace() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-7.0F, -13.0F, -4.0F, 14.0F, 13.0F, 8.0F), PartPose.offset(0.0F, 12.0F, 0.0F));
        body.addOrReplaceChild("apron", CubeListBuilder.create().texOffs(44, 16).addBox(-6.0F, 0.0F, 0.0F, 12.0F, 15.0F, 1.0F),
                PartPose.offset(0.0F, -6.0F, -4.6F));
        body.addOrReplaceChild("pipe", CubeListBuilder.create().texOffs(80, 0).addBox(-1.5F, -6.0F, -1.5F, 3.0F, 6.0F, 3.0F),
                PartPose.offsetAndRotation(3.0F, -12.0F, 3.0F, -0.15F, 0.0F, 0.1F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -7.0F, -4.0F, 8.0F, 7.0F, 8.0F),
                PartPose.offset(0.0F, 0.0F, -1.5F));
        head.addOrReplaceChild("mask", CubeListBuilder.create().texOffs(32, 0).addBox(-4.5F, -6.0F, -5.0F, 9.0F, 5.0F, 1.0F), PartPose.ZERO);
        PartDefinition right = root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(0, 37).addBox(-3.0F, -1.0F, -3.0F, 6.0F, 15.0F, 6.0F),
                PartPose.offset(-10.0F, 1.0F, 0.0F));
        PartDefinition left = root.addOrReplaceChild("left_arm", CubeListBuilder.create().mirror().texOffs(0, 37).addBox(-3.0F, -1.0F, -3.0F, 6.0F, 15.0F, 6.0F),
                PartPose.offset(10.0F, 1.0F, 0.0F));
        right.addOrReplaceChild("pauldron", CubeListBuilder.create().texOffs(52, 0).addBox(-4.0F, -3.0F, -4.0F, 6.0F, 4.0F, 8.0F),
                PartPose.rotation(0.0F, 0.0F, 0.25F));
        left.addOrReplaceChild("pauldron", CubeListBuilder.create().mirror().texOffs(52, 0).addBox(-2.0F, -3.0F, -4.0F, 6.0F, 4.0F, 8.0F),
                PartPose.rotation(0.0F, 0.0F, -0.25F));
        PartDefinition hammer = right.addOrReplaceChild("hammer", CubeListBuilder.create().texOffs(24, 37).addBox(-1.0F, -1.0F, -2.0F, 2.0F, 2.0F, 22.0F),
                PartPose.offsetAndRotation(0.0F, 13.0F, -1.0F, Mth.PI - 0.6F, 0.0F, 0.0F));   // forward and down, its head on the floor
        hammer.addOrReplaceChild("hammer_head", CubeListBuilder.create().texOffs(72, 37).addBox(-4.0F, -3.0F, 0.0F, 8.0F, 6.0F, 6.0F),
                PartPose.offset(0.0F, 0.0F, 15.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(100, 37).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 12.0F, 6.0F),
                PartPose.offset(-3.6F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(100, 37).mirror().addBox(-3.0F, 0.0F, -3.0F, 6.0F, 12.0F, 6.0F),
                PartPose.offset(3.6F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    private static final class FurnaceModel extends HierarchicalModel<Guardians.FurnaceMaster> {
        private final ModelPart root, body, head, rightArm, leftArm, hammer, rightLeg, leftLeg, pipe;

        FurnaceModel(ModelPart root) {
            this.root = root;
            this.body = root.getChild("body");
            this.head = root.getChild("head");
            this.rightArm = root.getChild("right_arm");
            this.leftArm = root.getChild("left_arm");
            this.hammer = rightArm.getChild("hammer");
            this.pipe = body.getChild("pipe");
            this.rightLeg = root.getChild("right_leg");
            this.leftLeg = root.getChild("left_leg");
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(Guardians.FurnaceMaster t, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            float partial = age - t.tickCount;
            head.yRot = headYaw * Mth.DEG_TO_RAD;
            head.xRot = headPitch * Mth.DEG_TO_RAD;
            float walk = Mth.cos(limbSwing * 0.3F) * 0.55F * limbSwingAmount;
            rightLeg.xRot = walk;
            leftLeg.xRot = -walk;
            float breathe = Mth.sin(age * 0.05F) * 0.04F;
            body.xRot = 0.12F + breathe;
            rightArm.xRot = -walk * 0.2F - 0.1F;
            leftArm.xRot = walk * 0.35F + breathe;
            rightArm.zRot = 0.08F;
            leftArm.zRot = -0.1F;
            if (t.open()) pipe.xScale = pipe.yScale = pipe.zScale = 2.0F + Mth.sin(age * 1.4F) * 0.2F;   // roaring (the weak point)
            if (t.guarding() && t.anim() == 0) {
                // Leaning on the hammer, heat rolling off him.
                body.xRot = 0.35F + breathe * 2;
                rightArm.xRot = -0.7F;
                leftArm.xRot = -0.7F;
                rightArm.zRot = -0.25F;
                leftArm.zRot = 0.3F;
            }

            float p = t.animProgress(partial);
            switch (t.anim()) {
                case Guardians.FORGE -> {
                    // Three blows on the beat, straight down in front of him.
                    float k = t.forgeSwing(partial);
                    float up = k < 0 ? 0 : span(k, 0.0F, 0.6F) * (1 - span(k, 0.8F, 1.0F)), down = k < 0 ? 0 : 1 - span(k, 0.05F, 0.5F) * (1 - span(k, 0.8F, 1.0F));
                    rightArm.xRot = -2.6F * up - 1.1F * down;
                    leftArm.xRot = -2.6F * up - 1.1F * down;
                    rightArm.zRot = -0.25F;
                    leftArm.zRot = 0.35F;
                    hammer.xRot = (Mth.PI - 0.6F) + 1.2F * up + 1.4F * down;
                    body.xRot = 0.12F - 0.2F * up + 0.4F * down;
                }
                case Guardians.CHASE -> {
                    // Head down, hammer dragged behind him, coming.
                    body.xRot = 0.45F;
                    head.xRot -= 0.3F;
                    rightArm.xRot = 0.8F;
                    leftArm.xRot = -0.9F + Mth.cos(age * 0.6F) * 0.5F;
                }
                case Guardians.HAMMER -> {
                    p = t.slamProgress(p);
                    // Both hands on the hammer, raised high overhead, then brought down hard in front of him.
                    float up = span(p, 0.0F, 0.55F) * (1 - span(p, 0.58F, 0.66F));
                    float down = span(p, 0.58F, 0.66F) * (1 - span(p, 0.85F, 1.0F));
                    rightArm.xRot = -3.0F * up - 1.1F * down;
                    leftArm.xRot = -3.0F * up - 1.1F * down;
                    rightArm.zRot = 0.08F - 0.35F * (up + down);
                    leftArm.zRot = -0.1F + 0.45F * (up + down);
                    hammer.xRot = (Mth.PI - 0.6F) + 1.2F * up + 1.4F * down;   // over his shoulder, then down in front
                    body.xRot = 0.12F - 0.25F * up + 0.45F * down;
                    head.xRot -= 0.3F * up;
                }
                case Guardians.SLAG -> {
                    // A scoop of slag from the floor with his free hand, then thrown overarm.
                    float scoop = span(p, 0.0F, 0.35F) * (1 - span(p, 0.4F, 0.6F));
                    float wind = span(p, 0.4F, 0.6F) * (1 - span(p, 0.62F, 0.75F));
                    float throwIt = span(p, 0.62F, 0.75F) * (1 - span(p, 0.85F, 1.0F));
                    leftArm.xRot = -0.9F * scoop - 2.9F * wind - 1.2F * throwIt;
                    leftArm.zRot = -0.1F - 0.2F * wind;
                    body.xRot = 0.12F + 0.5F * scoop - 0.2F * wind + 0.3F * throwIt;
                    body.yRot = -0.4F * wind + 0.3F * throwIt;
                }
                case Guardians.KICK -> {
                    // A great stamp of his boot, and a yank on the hammer as if on a chain.
                    float lift = span(p, 0.0F, 0.4F) * (1 - span(p, 0.42F, 0.5F));
                    float stamp = span(p, 0.42F, 0.5F) * (1 - span(p, 0.8F, 1.0F));
                    rightLeg.xRot = -1.1F * lift - 0.2F * stamp;
                    rightArm.xRot = -1.2F * lift + 0.4F * stamp;
                    body.xRot = 0.12F - 0.2F * lift + 0.2F * stamp;
                    head.xRot += 0.2F * stamp;
                }
                case Guardians.STEAM -> {
                    // Staggering, an arm over his mask against the steam.
                    float in = span(p, 0.0F, 0.08F);
                    float shake = Mth.sin(age * 1.6F) * 0.06F * in;
                    leftArm.xRot = -2.2F * in + shake;
                    leftArm.zRot = 0.5F * in;
                    rightArm.xRot = 0.3F * in;
                    body.xRot = 0.12F + 0.35F * in + shake;
                    body.zRot = Mth.sin(age * 0.4F) * 0.08F * in;
                    head.xRot += 0.4F * in;
                }
                case Guardians.ROAR -> {
                    float r = span(p, 0.0F, 0.2F) * (1 - span(p, 0.8F, 1.0F));
                    head.xRot -= 0.8F * r;
                    body.xRot = 0.12F - 0.4F * r;
                    rightArm.zRot = 1.2F * r;
                    leftArm.zRot = -1.2F * r;
                    rightArm.xRot = -0.6F * r;
                    leftArm.xRot = -0.6F * r;
                }
                default -> {}
            }
        }
    }

    private static final class FurnaceRenderer extends MobRenderer<Guardians.FurnaceMaster, FurnaceModel> {
        private static final ResourceLocation TEXTURE = skin("furnace_master");

        FurnaceRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new FurnaceModel(ctx.bakeLayer(FURNACE)), 1.2F);
            addLayer(new Glow<>(this, "furnace_master"));
            addLayer(new Hot(this));
        }

        @Override
        protected void scale(Guardians.FurnaceMaster t, PoseStack pose, float partialTick) {
            pose.scale(1.5F, 1.5F, 1.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(Guardians.FurnaceMaster t) {
            return TEXTURE;
        }
    }

    /** The Furnace Master white-hot (phase two): all of him glowing, only while it lasts. */
    private static final class Hot extends EyesLayer<Guardians.FurnaceMaster, FurnaceModel> {
        private static final RenderType TYPE = RenderType.eyes(skin("furnace_master_hot"));

        Hot(RenderLayerParent<Guardians.FurnaceMaster, FurnaceModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Guardians.FurnaceMaster t, float limbSwing, float limbSwingAmount,
                           float partial, float age, float headYaw, float headPitch) {
            if (t.hot()) super.render(pose, buffers, light, t, limbSwing, limbSwingAmount, partial, age, headYaw, headPitch);
        }

        @Override
        public RenderType renderType() {
            return TYPE;
        }
    }

    // ------------------------------------------------------------------ the Bellringer (0.141.0)

    /**
     * Tall and gaunt in a ragged grey robe: his head a great cracked bronze bell, two pale lights deep in its mouth and
     * the clapper hanging out under it like a tongue; long arms, bell rope coiled round one forearm and trailing from his
     * hand.
     */
    private static LayerDefinition bellringer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 16).addBox(-4.0F, -12.0F, -2.5F, 8.0F, 12.0F, 5.0F),
                PartPose.offset(0.0F, 12.0F, 0.0F));
        root.addOrReplaceChild("skirt", CubeListBuilder.create().texOffs(26, 16).addBox(-4.5F, 0.0F, -3.0F, 9.0F, 12.0F, 6.0F),
                PartPose.offset(0.0F, 12.0F, 0.0F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(72, 0).addBox(-4.5F, -2.0F, -4.5F, 9.0F, 2.0F, 9.0F)
                .texOffs(40, 0).addBox(-4.0F, -6.0F, -4.0F, 8.0F, 4.0F, 8.0F)
                .texOffs(16, 0).addBox(-3.0F, -9.0F, -3.0F, 6.0F, 3.0F, 6.0F)
                .texOffs(0, 0).addBox(-1.5F, -11.0F, -1.5F, 3.0F, 2.0F, 3.0F), PartPose.offset(0.0F, 0.5F, -0.5F));
        head.addOrReplaceChild("clapper", CubeListBuilder.create().texOffs(60, 16).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -1.5F, -1.5F, -0.25F, 0.0F, 0.0F));
        PartDefinition right = root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(0, 36).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 17.0F, 3.0F),
                PartPose.offset(-5.5F, 1.0F, 0.0F));
        PartDefinition left = root.addOrReplaceChild("left_arm", CubeListBuilder.create().mirror().texOffs(0, 36).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 17.0F, 3.0F),
                PartPose.offset(5.5F, 1.0F, 0.0F));
        left.addOrReplaceChild("coil", CubeListBuilder.create().texOffs(14, 36).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 4.0F, 4.0F), PartPose.offset(0.0F, 7.0F, 0.0F));
        right.addOrReplaceChild("rope", CubeListBuilder.create().texOffs(32, 36).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 14.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 15.5F, 0.0F, 0.15F, 0.0F, 0.0F));
        // 0.188.0: the skipping rope, both ends of it, out over the floor (seen only while he swings it).
        PartDefinition skip = root.addOrReplaceChild("skip", CubeListBuilder.create(), PartPose.offset(0.0F, 22.3F, 0.0F));
        for (int arm = 0; arm < 2; arm++) {
            CubeListBuilder len = CubeListBuilder.create();
            for (int i = 0; i < 7; i++) len.texOffs(32, 36).addBox(-0.5F, 2.0F + i * 14.0F, -0.5F, 1.0F, 14.0F, 1.0F);
            skip.addOrReplaceChild("arm" + arm, len, PartPose.rotation(arm == 0 ? Mth.HALF_PI : -Mth.HALF_PI, 0.0F, 0.0F));
        }
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(100, 36).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F),
                PartPose.offset(-2.0F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(100, 36).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F),
                PartPose.offset(2.0F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    private static final class BellringerModel extends HierarchicalModel<Guardians.Bellringer> {
        private final ModelPart root, body, skirt, head, clapper, rightArm, leftArm, rope, skip, rightLeg, leftLeg;

        BellringerModel(ModelPart root) {
            this.root = root;
            this.body = root.getChild("body");
            this.skirt = root.getChild("skirt");
            this.head = root.getChild("head");
            this.clapper = head.getChild("clapper");
            this.rightArm = root.getChild("right_arm");
            this.leftArm = root.getChild("left_arm");
            this.rope = rightArm.getChild("rope");
            this.skip = root.getChild("skip");
            this.rightLeg = root.getChild("right_leg");
            this.leftLeg = root.getChild("left_leg");
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(Guardians.Bellringer t, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            float partial = age - t.tickCount;
            head.yRot = headYaw * Mth.DEG_TO_RAD;
            head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F;
            float walk = Mth.cos(limbSwing * 0.4F) * 0.6F * limbSwingAmount;
            rightLeg.xRot = walk;
            leftLeg.xRot = -walk;
            skirt.xRot = Math.abs(walk) * 0.1F;
            float sway = Mth.sin(age * 0.05F);
            body.xRot = 0.08F;
            head.zRot = sway * 0.04F;
            clapper.xRot = -0.25F + Mth.sin(age * 0.11F) * 0.15F + walk * 0.3F;   // the tongue swings as he goes
            rightArm.xRot = -walk * 0.3F;
            leftArm.xRot = walk * 0.3F;
            rightArm.zRot = 0.06F;
            leftArm.zRot = -0.06F;
            rope.xRot = 0.15F + walk * 0.4F;

            float let = t.ropeOut(partial);
            skip.visible = let > 0;
            if (let > 0) {
                skip.yRot = t.ropeTurn(partial);
                skip.xScale = skip.zScale = let;
                skip.yScale = 1.0F;
                for (int i = 0; i < 2; i++) skip.getChild("arm" + i).xScale = skip.getChild("arm" + i).zScale = 2.6F;
            }
            if (t.guarding() && t.anim() == 0) {
                // Guarding: his bell of a head never stops ringing, his long hands spread out from it.
                head.zRot += Mth.sin(age * 1.3F) * 0.22F;
                clapper.xRot = Mth.sin(age * 1.3F) * 0.9F;
                rightArm.xRot = leftArm.xRot = -2.2F;
                rightArm.zRot = 0.75F;
                leftArm.zRot = -0.75F;
            }
            if (t.open()) {
                // The clapper hangs right out of him, far too long, swinging.
                clapper.xScale = clapper.zScale = 1.7F;
                clapper.yScale = 2.0F;
                clapper.z -= 4.5F;
                clapper.xRot = -0.35F + Mth.sin(age * 0.5F) * 0.35F;
            }
            float p = t.animProgress(partial);
            switch (t.anim()) {
                case Guardians.TOLL -> {
                    // Both hands raised, then brought down on his own head: it rings and shakes.
                    float on = Guardians.Guardian.guards() ? 0.1F : 0;
                    float up = span(p, 0.0F, 0.55F + on) * (1 - span(p, 0.6F + on, 0.66F + on));
                    float hit = span(p, 0.6F + on, 0.66F + on) * (1 - span(p, 0.9F, 1.0F));
                    rightArm.xRot = -2.9F * up - 2.3F * hit;
                    leftArm.xRot = -2.9F * up - 2.3F * hit;
                    rightArm.zRot = 0.06F - 0.5F * up - 0.25F * hit;
                    leftArm.zRot = -0.06F + 0.5F * up + 0.25F * hit;
                    head.zRot += Mth.sin(age * 2.2F) * 0.15F * hit;
                    clapper.xRot = -0.25F + Mth.sin(age * 2.6F) * 0.6F * hit;
                    body.xRot = 0.08F - 0.15F * up + 0.2F * hit;
                }
                case Guardians.ROPE -> {
                    // Bent low, arms wide, turning with the rope.
                    float in = span(p, 0.0F, 0.12F) * (1 - span(p, 0.94F, 1.0F));
                    rightArm.xRot = leftArm.xRot = -0.35F * in;
                    rightArm.zRot = 0.06F + 1.35F * in;
                    leftArm.zRot = -0.06F - 1.35F * in;
                    rope.zRot = -1.2F * in;
                    body.yRot = Mth.sin(age * Mth.PI * 2 / t.beat()) * 0.35F * in;
                    head.xRot += 0.25F * in;
                }
                case Guardians.RING -> {
                    // Both long arms swung back, and into the great bell in front of him.
                    float k = t.ringSwing(partial), back = k < 0.75F ? k / 0.75F : 1 - (k - 0.75F) / 0.25F;
                    rightArm.xRot = leftArm.xRot = -1.45F - 1.5F * back;
                    rightArm.zRot = 0.3F * back;
                    leftArm.zRot = -0.3F * back;
                    body.xRot = 0.2F - 0.35F * back;
                    head.zRot += Mth.sin(age * 2.0F) * 0.12F * (1 - back);
                }
                case Guardians.SHARE -> {
                    // One long finger pointed at whoever it tolls for.
                    float in = span(p, 0.0F, 0.15F) * (1 - span(p, 0.85F, 1.0F));
                    rightArm.xRot = -1.55F * in;
                    head.zRot += Mth.sin(age * 0.8F) * 0.2F * in;
                }
                case Guardians.LASH -> {
                    // The rope swung back over his shoulder, then whipped out in front.
                    float back = span(p, 0.0F, 0.55F) * (1 - span(p, 0.62F, 0.7F));
                    float out = span(p, 0.62F, 0.7F) * (1 - span(p, 0.85F, 1.0F));
                    rightArm.xRot = -2.6F * back - 1.5F * out;
                    rightArm.zRot = 0.06F - 0.3F * back;
                    rope.xRot = 0.15F + 1.4F * back - 1.2F * out;
                    body.yRot = 0.3F * back - 0.3F * out;
                }
                case Guardians.DROP -> {
                    // Reaching up as if for the ropes of the bells overhead, and hauling down hard.
                    float up = span(p, 0.0F, 0.45F) * (1 - span(p, 0.5F, 0.62F));
                    float down = span(p, 0.5F, 0.62F) * (1 - span(p, 0.85F, 1.0F));
                    rightArm.xRot = -3.0F * up - 1.0F * down;
                    leftArm.xRot = -3.0F * up - 1.0F * down;
                    head.xRot -= 0.4F * up;
                    body.xRot = 0.08F - 0.15F * up + 0.25F * down;
                }
                case Guardians.DEAF -> {
                    // Hands clamped over his bell, bent and shaking.
                    float in = span(p, 0.0F, 0.08F);
                    float shake = Mth.sin(age * 1.8F) * 0.07F * in;
                    rightArm.xRot = -2.7F * in + shake;
                    leftArm.xRot = -2.7F * in - shake;
                    rightArm.zRot = -0.35F * in;
                    leftArm.zRot = 0.35F * in;
                    body.xRot = 0.08F + 0.4F * in;
                    head.xRot += 0.35F * in;
                    head.zRot += shake;
                }
                case Guardians.ROAR -> {
                    float r = span(p, 0.0F, 0.2F) * (1 - span(p, 0.8F, 1.0F));
                    head.xRot -= 0.6F * r;
                    clapper.xRot = -0.25F + Mth.sin(age * 2.0F) * 0.5F * r;
                    rightArm.zRot = 1.3F * r;
                    leftArm.zRot = -1.3F * r;
                    rightArm.xRot = -0.6F * r;
                    leftArm.xRot = -0.6F * r;
                }
                default -> {}
            }
        }
    }

    private static final class BellringerRenderer extends MobRenderer<Guardians.Bellringer, BellringerModel> {
        private static final ResourceLocation TEXTURE = skin("bellringer");

        BellringerRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new BellringerModel(ctx.bakeLayer(BELLRINGER)), 0.9F);
            addLayer(new Glow<>(this, "bellringer"));
        }

        @Override
        protected void scale(Guardians.Bellringer t, PoseStack pose, float partialTick) {
            pose.scale(1.45F, 1.45F, 1.45F);
        }

        @Override
        public ResourceLocation getTextureLocation(Guardians.Bellringer t) {
            return TEXTURE;
        }
    }

    // ------------------------------------------------------------------ the Grave Warden (0.141.0)

    /**
     * A hulking gaoler: a heavy mourning cloak, a rusted iron cage of a helm over a dark head with two cold lights in it,
     * a whole tombstone strapped to his left arm as a shield and a long iron grave hook in his right.
     */
    private static LayerDefinition warden() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 18).addBox(-6.0F, -13.0F, -3.5F, 12.0F, 13.0F, 7.0F),
                PartPose.offset(0.0F, 12.0F, 0.0F));
        body.addOrReplaceChild("cloak", CubeListBuilder.create().texOffs(38, 27).addBox(-6.5F, 0.0F, 0.0F, 13.0F, 18.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -13.0F, 3.6F, 0.08F, 0.0F, 0.0F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -7.0F, -3.5F, 7.0F, 7.0F, 7.0F),
                PartPose.offset(0.0F, -1.0F, -1.0F));
        head.addOrReplaceChild("helm", CubeListBuilder.create().texOffs(28, 0).addBox(-4.5F, -8.0F, -4.5F, 9.0F, 9.0F, 9.0F), PartPose.ZERO);
        // 0.188.0: the great padlock at the back of the helm.
        head.addOrReplaceChild("lock", CubeListBuilder.create().texOffs(24, 50).addBox(-2.5F, -4.0F, 0.0F, 5.0F, 5.0F, 2.0F), PartPose.offset(0.0F, -1.5F, 4.5F));
        PartDefinition right = root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(0, 38).addBox(-2.5F, -1.0F, -2.5F, 5.0F, 14.0F, 5.0F),
                PartPose.offset(-8.5F, 1.0F, 0.0F));
        PartDefinition left = root.addOrReplaceChild("left_arm", CubeListBuilder.create().mirror().texOffs(0, 38).addBox(-2.5F, -1.0F, -2.5F, 5.0F, 14.0F, 5.0F),
                PartPose.offset(8.5F, 1.0F, 0.0F));
        left.addOrReplaceChild("shield", CubeListBuilder.create().texOffs(66, 28).addBox(-4.5F, -6.0F, -1.0F, 9.0F, 13.0F, 2.0F),
                PartPose.offsetAndRotation(2.5F, 7.0F, -1.0F, 0.0F, -Mth.HALF_PI, 0.0F));
        PartDefinition pole = right.addOrReplaceChild("hook", CubeListBuilder.create().texOffs(64, 0).addBox(-0.5F, -0.5F, -16.0F, 1.0F, 1.0F, 26.0F),
                PartPose.offsetAndRotation(0.0F, 12.0F, -1.0F, -Mth.HALF_PI + 0.15F, 0.0F, 0.0F));
        PartDefinition blade = pole.addOrReplaceChild("blade", CubeListBuilder.create().texOffs(88, 28).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                PartPose.offset(0.0F, 0.0F, -15.5F));
        blade.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(92, 28).addBox(-0.5F, 4.0F, -0.5F, 1.0F, 1.0F, 4.0F), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(100, 30).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 12.0F, 5.0F),
                PartPose.offset(-3.0F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(100, 30).mirror().addBox(-2.5F, 0.0F, -2.5F, 5.0F, 12.0F, 5.0F),
                PartPose.offset(3.0F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    private static final class WardenModel extends HierarchicalModel<Guardians.GraveWarden> {
        private final ModelPart root, body, head, rightArm, leftArm, hook, lock, rightLeg, leftLeg;

        WardenModel(ModelPart root) {
            this.root = root;
            this.body = root.getChild("body");
            this.head = root.getChild("head");
            this.lock = head.getChild("lock");
            this.rightArm = root.getChild("right_arm");
            this.leftArm = root.getChild("left_arm");
            this.hook = rightArm.getChild("hook");
            this.rightLeg = root.getChild("right_leg");
            this.leftLeg = root.getChild("left_leg");
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(Guardians.GraveWarden t, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            float partial = age - t.tickCount;
            head.yRot = headYaw * Mth.DEG_TO_RAD;
            head.xRot = headPitch * Mth.DEG_TO_RAD;
            float walk = Mth.cos(limbSwing * 0.3F) * 0.5F * limbSwingAmount;
            rightLeg.xRot = walk;
            leftLeg.xRot = -walk;
            float breathe = Mth.sin(age * 0.045F) * 0.03F;
            body.xRot = 0.1F + breathe;
            rightArm.xRot = -walk * 0.2F - 0.15F;
            leftArm.xRot = -0.55F + breathe;   // the tombstone held up before him
            leftArm.yRot = -0.25F;
            rightArm.zRot = 0.08F;

            if (t.guarding() && t.anim() == 0) {
                // Guarding: down behind the tombstone, held square before him.
                body.xRot = 0.35F + breathe;
                leftArm.xRot = -1.45F + breathe;
                leftArm.yRot = 0.55F;
                rightArm.xRot = 0.35F;
                head.xRot += 0.15F;
            }
            if (t.open()) {
                float beat = 1.35F + Mth.sin(age * 0.6F) * 0.2F;
                lock.xScale = lock.yScale = lock.zScale = beat;
            }
            float p = t.animProgress(partial);
            switch (t.anim()) {
                case Guardians.HOOK -> {
                    // The hook swung up and out to his side, then raked across in front of him.
                    float wind = span(p, 0.0F, 0.5F) * (1 - span(p, 0.56F, 0.68F));
                    float sweep = span(p, 0.56F, 0.68F) * (1 - span(p, 0.85F, 1.0F));
                    rightArm.zRot = 0.08F + 1.2F * wind;
                    rightArm.yRot = 0.8F * wind - 1.2F * sweep;
                    rightArm.xRot = -0.15F - 0.6F * wind - 1.2F * sweep;
                    body.yRot = 0.4F * wind - 0.5F * sweep;
                }
                case Guardians.BASH -> {
                    // Crouched behind the tombstone, then a lunge with it thrust out.
                    float crouch = span(p, 0.0F, 0.55F) * (1 - span(p, 0.6F, 0.68F));
                    float thrust = span(p, 0.6F, 0.68F) * (1 - span(p, 0.85F, 1.0F));
                    leftArm.xRot = -0.55F - 0.5F * crouch - 1.0F * thrust;
                    leftArm.yRot = -0.25F + 0.25F * (crouch + thrust);
                    body.xRot = 0.1F + 0.35F * crouch + 0.25F * thrust;
                    rightLeg.xRot = -0.5F * thrust;
                    leftLeg.xRot = 0.4F * thrust;
                }
                case Guardians.STONES -> {
                    // A great stamp, the hook's butt driven down into the earth beside it.
                    float lift = span(p, 0.0F, 0.6F) * (1 - span(p, 0.64F, 0.7F));
                    float stamp = span(p, 0.64F, 0.7F) * (1 - span(p, 0.9F, 1.0F));
                    rightLeg.xRot = -1.2F * lift;
                    rightArm.xRot = -0.15F - 1.4F * lift + 0.4F * stamp;
                    hook.xRot = (-Mth.HALF_PI + 0.15F) + 0.9F * lift;
                    body.xRot = 0.1F - 0.2F * lift + 0.35F * stamp;
                    head.xRot += 0.3F * stamp;
                }
                case Guardians.RUSH -> {
                    // Low behind the stone, one foot scraping; then running flat out.
                    float at = p * 74, go = Mth.clamp((at - 32) / 4F, 0, 1);
                    body.xRot = 0.45F + 0.2F * go;
                    leftArm.xRot = -1.5F;
                    leftArm.yRot = 0.4F;
                    rightArm.xRot = 0.5F + 0.6F * go;
                    head.xRot = 0.1F;
                    rightLeg.xRot = go > 0 ? Mth.sin(age * 0.9F) * 1.1F * go : Math.max(0, Mth.sin(age * 0.4F)) * 0.7F;
                    leftLeg.xRot = -Mth.sin(age * 0.9F) * 1.1F * go;
                }
                case Guardians.DAZED -> {
                    // Bent double, his helm hanging: the lock at the back of it turned up for anyone to see.
                    float in = span(p, 0.0F, 0.08F) * (1 - span(p, 0.92F, 1.0F));
                    body.xRot = 0.1F + 0.55F * in;
                    head.xRot = 0.95F * in;
                    head.z -= 5.0F * in;
                    head.y += 2.0F * in;
                    head.zRot = Mth.sin(age * 0.25F) * 0.15F * in;
                    rightArm.xRot = -0.7F * in;
                    leftArm.xRot = -0.3F * in;
                    leftArm.zRot = -0.2F * in;
                }
                case Guardians.SHARE -> {
                    // The hook lifted, pointing his dead at someone.
                    float in = span(p, 0.0F, 0.15F) * (1 - span(p, 0.85F, 1.0F));
                    rightArm.xRot = -1.7F * in;
                    body.xRot = 0.1F - 0.15F * in;
                }
                case Guardians.CAGED -> {
                    // Gripping the bars and shaking them.
                    float in = span(p, 0.0F, 0.06F);
                    float shake = Mth.sin(age * 1.5F) * 0.12F * in;
                    rightArm.xRot = -1.6F * in + shake;
                    leftArm.xRot = -1.6F * in - shake;
                    leftArm.yRot = -0.25F * (1 - in);
                    rightArm.zRot = 0.08F - 0.2F * in;
                    leftArm.zRot = 0.2F * in;
                    body.xRot = 0.1F + shake * 0.5F;
                    head.yRot += Mth.sin(age * 0.3F) * 0.4F * in;
                }
                case Guardians.ROAR -> {
                    float r = span(p, 0.0F, 0.2F) * (1 - span(p, 0.8F, 1.0F));
                    head.xRot -= 0.7F * r;
                    body.xRot = 0.1F - 0.4F * r;
                    rightArm.zRot = 1.2F * r;
                    leftArm.zRot = -1.2F * r;
                    rightArm.xRot = -0.6F * r;
                    leftArm.xRot = -0.6F * r;
                }
                default -> {}
            }
        }
    }

    private static final class WardenRenderer extends MobRenderer<Guardians.GraveWarden, WardenModel> {
        private static final ResourceLocation TEXTURE = skin("grave_warden");

        WardenRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new WardenModel(ctx.bakeLayer(WARDEN)), 1.2F);
            addLayer(new Glow<>(this, "grave_warden"));
        }

        @Override
        protected void scale(Guardians.GraveWarden t, PoseStack pose, float partialTick) {
            pose.scale(1.5F, 1.5F, 1.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(Guardians.GraveWarden t) {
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
