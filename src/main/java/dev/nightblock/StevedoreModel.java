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
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;

/**
 * Client only: the Stevedore (0.177.0). Fists to the ground, a head far too small for him sunk in his chest, and over his
 * shoulders a beam with bodies on hooks, still moving. Painted by tools/make_stevedore.py (128x128), which also writes
 * the texture offsets in here, by the name behind each.
 */
public final class StevedoreModel extends HierarchicalModel<Stevedore.Boss> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "stevedore"), "main");

    private final ModelPart root, hips, body, head, jaw, rack;
    private final ModelPart[] arm = new ModelPart[2], fore = new ModelPart[2], fist = new ModelPart[2], leg = new ModelPart[2], stump = new ModelPart[2];
    private final ModelPart[] dead = new ModelPart[Stevedore.BODIES], deadHead = new ModelPart[Stevedore.BODIES];
    private final ModelPart[][] deadArm = new ModelPart[Stevedore.BODIES][2], deadLeg = new ModelPart[Stevedore.BODIES][2];
    private final float[] k = new float[Stevedore.STATES];

    StevedoreModel(ModelPart root) {
        this.root = root;
        hips = root.getChild("hips");
        body = hips.getChild("body");
        head = body.getChild("head");
        jaw = head.getChild("jaw");
        rack = body.getChild("rack");
        for (int i = 0; i < 2; i++) {
            arm[i] = body.getChild("arm" + i);
            fore[i] = arm[i].getChild("fore");
            fist[i] = fore[i].getChild("fist");
            leg[i] = root.getChild("leg" + i);
            stump[i] = body.getChild("stump" + i);
        }
        for (int i = 0; i < dead.length; i++) {
            dead[i] = rack.getChild("dead" + i);
            deadHead[i] = dead[i].getChild("head");
            for (int s = 0; s < 2; s++) {
                deadArm[i][s] = dead[i].getChild("arm" + s);
                deadLeg[i][s] = dead[i].getChild("leg" + s);
            }
        }
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition hips = root.addOrReplaceChild("hips", CubeListBuilder.create().texOffs(0, 59)/*pelvis*/.addBox(-6.5F, -4, -4.5F, 13, 6, 9), PartPose.offset(0, 6, 1));
        PartDefinition body = hips.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(66, 78)/*belly*/.addBox(-8, -11, -5, 16, 12, 10)
                .texOffs(0, 0)/*chest*/.addBox(-14, -26, -9, 28, 16, 15)
                .texOffs(0, 78)/*hump*/.addBox(-10, -32, -5, 20, 9, 13), PartPose.offset(0, -3, 0));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(22, 100)/*head*/.addBox(-3, -5, -6, 6, 7, 6), PartPose.offset(0, -22, -7));
        head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(70, 100)/*jaw*/.addBox(-2.5F, 0, -5, 5, 3, 5), PartPose.offset(0, 1.5F, -0.6F));
        for (int i = 0; i < 2; i++) {
            boolean l = i == 1;
            int s = l ? 1 : -1;
            PartDefinition arm = body.addOrReplaceChild("arm" + i, CubeListBuilder.create().mirror(l)
                    .texOffs(46, 31)/*shoulder*/.addBox(l ? -2 : -11, -6, -7, 13, 10, 14)
                    .texOffs(46, 55)/*upper*/.addBox(l ? 0 : -9, 2, -5, 9, 13, 10), PartPose.offset(14 * s, -21, -1));
            PartDefinition fore = arm.addOrReplaceChild("fore", CubeListBuilder.create().mirror(l)
                    .texOffs(0, 31)/*fore*/.addBox(-5.5F, -1, -6, 11, 16, 12), PartPose.offset(5 * s, 13, 0));
            fore.addOrReplaceChild("fist", CubeListBuilder.create().mirror(l).texOffs(84, 55)/*fist*/.addBox(-5, 0, -5.5F, 10, 8, 11), PartPose.offset(0, 14, -0.5F));
            body.addOrReplaceChild("stump" + i, CubeListBuilder.create().mirror(l)
                    .texOffs(100, 25)/*stump*/.addBox(l ? 0 : -4, -4, -4.5F, 4, 9, 9)
                    .texOffs(90, 100)/*bone*/.addBox(l ? 3 : -8, -1, -1.5F, 5, 3, 3), PartPose.offset(14 * s, -20, -1));
            root.addOrReplaceChild("leg" + i, CubeListBuilder.create().mirror(l).texOffs(86, 0)/*leg*/.addBox(-3.5F, 0, -3.5F, 7, 18, 7), PartPose.offset(4.5F * s, 6, 1));
        }
        PartDefinition rack = body.addOrReplaceChild("rack", CubeListBuilder.create()
                .texOffs(22, 113)/*beam*/.addBox(-25, -20, -1.5F, 50, 3, 3)
                .texOffs(114, 0)/*post*/.addBox(-3.5F, -18, -1.5F, 3, 19, 3)
                .texOffs(114, 0)/*post*/.addBox(0.5F, -18, -1.5F, 3, 19, 3), PartPose.offset(0, -31, 5));
        for (int i = 0; i < Stevedore.BODIES; i++) {
            float x = new float[]{-22, 22, -9.5F, 9.5F}[i];
            PartDefinition d = rack.addOrReplaceChild("dead" + i, CubeListBuilder.create()
                    .texOffs(124, 43)/*chain*/.addBox(-0.5F, 0, -0.5F, 1, 6, 1)
                    .texOffs(0, 100)/*dtorso*/.addBox(-3.5F, 6, -3.5F, 7, 10, 4), PartPose.offset(x, -17, 0));
            d.addOrReplaceChild("head", CubeListBuilder.create().texOffs(100, 43)/*dhead*/.addBox(-3, -5.5F, -4, 6, 6, 6), PartPose.offset(0, 6, -2.5F));
            for (int s = 0; s < 2; s++) {
                d.addOrReplaceChild("arm" + s, CubeListBuilder.create().mirror(s == 1).texOffs(46, 100)/*darm*/.addBox(-1.5F, -1, -1.5F, 3, 10, 3), PartPose.offset(s == 0 ? -4.5F : 4.5F, 8, -1.5F));
                d.addOrReplaceChild("leg" + s, CubeListBuilder.create().mirror(s == 1).texOffs(58, 100)/*dleg*/.addBox(-1.5F, 0, -1.5F, 3, 10, 3), PartPose.offset(s == 0 ? -1.8F : 1.8F, 16, -1.5F));
            }
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(Stevedore.Boss b, float limb, float amount, float partial) {
        for (int i = 0; i < k.length; i++) {
            float v = Mth.clamp(Mth.lerp(partial, b.poseO[i], b.pose[i]), 0, 1);
            k[i] = v * v * (3 - 2 * v);
        }
    }

    @Override
    public void setupAnim(Stevedore.Boss b, float limb, float amount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float lift = k[Stevedore.LIFTING], hold = k[Stevedore.AIMING], thrown = k[Stevedore.THROWN], smash = k[Stevedore.SMASHING], reel = k[Stevedore.REELING];
        float go = Math.min(1, amount * 2.2F), s = Mth.sin(limb * 0.55F) * go, breath = Mth.sin(age * 0.07F);
        boolean lefty = b.leftHanded();
        int gone = b.gone(), side = lefty ? 1 : -1;
        // He walks on his knuckles, rolling from side to side.
        leg[0].xRot = s * 0.55F;
        leg[1].xRot = -s * 0.55F;
        body.xRot = 0.20F + breath * 0.02F - 0.16F * lift - 0.26F * hold + 0.42F * thrown - 0.34F * smash + 0.22F * reel;
        body.zRot = s * 0.09F + side * (0.06F * hold - 0.10F * thrown) + 0.10F * reel * Mth.sin(age * 0.5F);
        body.yRot = -side * (0.30F * hold + 0.20F * lift) + side * 0.35F * thrown;
        head.xRot = -body.xRot + Mth.clamp(pitch, -30, 30) * Mth.DEG_TO_RAD * 0.6F + 0.5F * reel;
        head.yRot = Mth.clamp(yaw, -40, 40) * Mth.DEG_TO_RAD * 0.7F;
        jaw.xRot = 0.22F + 0.10F * breath + 0.5F * Math.max(Math.max(thrown, smash), reel);
        for (int i = 0; i < 2; i++) {
            int d = i == 0 ? 1 : -1;                                             // away from him is + for the right arm
            float swing = (i == 0 ? -s : s) * 0.45F, own = (i == 1) == lefty ? 1 : 0;
            float up = own * Math.max(lift * 0.9F, hold) + smash;
            arm[i].xRot = Mth.lerp(Math.min(1, up), -body.xRot + swing - 0.06F, -2.95F) + own * thrown * -0.95F + (1 - own) * -0.35F * hold;
            arm[i].zRot = d * (0.10F + 0.02F * breath + 0.12F * reel + own * 0.05F * hold);
            fore[i].xRot = -0.16F - own * 0.25F * lift - 0.2F * smash - 0.25F * Math.max(0, swing);
            fist[i].xRot = own * 0.5F * hold;
            boolean off = (gone & (i == 0 ? Stevedore.RIGHT : Stevedore.LEFT)) != 0;
            arm[i].visible = !off;
            stump[i].visible = off;
        }
        // The beam rides level, and what hangs on it hangs straight down, swings and reaches out in front.
        rack.xRot = -body.xRot * 0.6F;
        int load = b.load();
        for (int i = 0; i < dead.length; i++) {
            dead[i].visible = i < load;
            float t = age * (0.11F + i * 0.013F) + i * 2.1F, w = Mth.sin(t);
            dead[i].xRot = -body.xRot - rack.xRot + w * 0.07F - Mth.sin(limb * 0.55F + i) * go * 0.12F;
            dead[i].zRot = -body.zRot + Mth.cos(t * 0.8F) * 0.06F;
            deadHead[i].xRot = 0.35F + w * 0.12F;
            deadHead[i].zRot = Mth.sin(t * 0.6F + 1) * 0.35F;
            for (int q = 0; q < 2; q++) {
                deadArm[i][q].xRot = -1.35F + Mth.sin(t * 1.7F + q * 1.9F) * 0.28F;
                deadArm[i][q].yRot = (q == 0 ? 1 : -1) * 0.12F;
                deadLeg[i][q].xRot = Mth.sin(t * 1.3F + q * Mth.PI) * 0.30F;
            }
        }
    }

    static final class Renderer extends MobRenderer<Stevedore.Boss, StevedoreModel> {
        private static final ResourceLocation TEXTURE = new ResourceLocation(Nightblock.MODID, "textures/entity/stevedore.png");
        private static final RenderType EYES = RenderType.eyes(new ResourceLocation(Nightblock.MODID, "textures/entity/stevedore_eyes.png"));
        private static boolean listening;

        Renderer(EntityRendererProvider.Context ctx) {
            super(ctx, new StevedoreModel(ctx.bakeLayer(LAYER)), 1.2F);
            addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return EYES;
                }
            });
            if (listening) return;
            listening = true;
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, Renderer::flat);
            MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, Renderer::up);
        }

        /** Whoever is in his hand lies across it. */
        private static void flat(RenderLivingEvent.Pre<?, ?> e) {
            if (e.isCanceled() || !(e.getEntity().getVehicle() instanceof Stevedore.Boss b)) return;
            PoseStack p = e.getPoseStack();
            p.pushPose();
            p.mulPose(Axis.YP.rotationDegrees(-b.yBodyRot + 90));
            p.mulPose(Axis.XP.rotationDegrees(-90));
            p.translate(0, -e.getEntity().getBbHeight() * 0.55, 0);
            p.mulPose(Axis.YP.rotationDegrees(e.getEntity().yBodyRot));
        }

        private static void up(RenderLivingEvent.Post<?, ?> e) {
            if (e.getEntity().getVehicle() instanceof Stevedore.Boss) e.getPoseStack().popPose();
        }

        @Override
        public ResourceLocation getTextureLocation(Stevedore.Boss b) {
            return TEXTURE;
        }

        @Override
        public boolean shouldRender(Stevedore.Boss b, net.minecraft.client.renderer.culling.Frustum f, double x, double y, double z) {
            return super.shouldRender(b, f, x, y, z) || f.isVisible(b.getBoundingBoxForCulling().inflate(2));
        }
    }
}
