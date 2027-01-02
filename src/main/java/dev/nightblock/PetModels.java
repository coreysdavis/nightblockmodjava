package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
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
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

import java.util.EnumMap;
import java.util.Map;

/**
 * The relic pets (0.190.0, Pets). The Blind Dog: lean and dark, and from the ears forward bare pale skin where its eyes
 * should be. The Hand: a left hand that walks on its fingers, with a wedding ring on. The Lantern Moth: a sleeping human
 * face, and a light in its tail. The Pallid Hen: plucked, sewn up the breast, and something in it that moves. Every part is one box with its own
 * pivot, in lines that tools/make_pets.py reads too, to paint the skins and to draw a preview.
 */
final class PetModels {
    private PetModels() {}

    static final ModelLayerLocation DOG = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "blind_dog"), "main");
    static final ModelLayerLocation HAND = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "crawling_hand"), "main");

    static final ModelLayerLocation MOTH = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "lantern_moth"), "main");
    static final ModelLayerLocation HEN = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "pallid_hen"), "main");
    static final ModelLayerLocation SHEPHERD = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "german_shepherd"), "main");
    static final ModelLayerLocation PIT_BULL = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "pit_bull"), "main");

    /** One box: the pivot (x y z) and turn (rx ry rz) from its parent, where it is on the skin (u v), its corner (bx by bz) and size (w h d). */
    private static PartDefinition part(PartDefinition in, String name, double x, double y, double z, double rx, double ry, double rz,
                                       int u, int v, double bx, double by, double bz, int w, int h, int d) {
        return in.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u, v).addBox((float) bx, (float) by, (float) bz, w, h, d),
                PartPose.offsetAndRotation((float) x, (float) y, (float) z, (float) rx, (float) ry, (float) rz));
    }

    // ---------------------------------------------------------------- the Blind Dog

    static final class Dog extends HierarchicalModel<Pets.BlindDog> {
        private final ModelPart root, body, neck, head, jaw, earL, earR, tail, legFL, legFR, shinFL, shinFR, legBL, legBR;

        Dog(ModelPart root) {
            this.root = root;
            body = root.getChild("body");
            neck = body.getChild("neck");
            head = neck.getChild("head");
            jaw = head.getChild("jaw");
            earL = head.getChild("ear_l");
            earR = head.getChild("ear_r");
            tail = body.getChild("tail");
            legFL = root.getChild("leg_fl");
            legFR = root.getChild("leg_fr");
            shinFL = legFL.getChild("shin_fl");
            shinFR = legFR.getChild("shin_fr");
            legBL = root.getChild("leg_bl");
            legBR = root.getChild("leg_br");
        }

        static LayerDefinition create() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            PartDefinition body = part(root, "body", 0, 13, 0, 0, 0, 0, 0, 0, -3.5, -4, -9, 7, 8, 9);
            PartDefinition loin = part(body, "loin", 0, -1, -0.5, -0.05, 0, 0, 34, 0, -2.5, -2.5, 0, 5, 5, 9);
            PartDefinition neck = part(body, "neck", 0, -1.5, -7.5, -0.6, 0, 0, 64, 0, -2, -2.5, -6, 4, 5, 7);
            PartDefinition head = part(neck, "head", 0, -0.5, -5, 0.6, 0, 0, 88, 0, -3, -4, -5, 6, 6, 6);
            PartDefinition snout = part(head, "snout", 0, 0, -5, 0, 0, 0, 0, 18, -1.5, -1, -5, 3, 3, 5);
            PartDefinition nose = part(snout, "nose", 0, -0.5, -4.5, 0, 0, 0, 18, 18, -2, -1, -1.5, 4, 3, 2);
            PartDefinition jaw = part(head, "jaw", 0, 2, -4.5, 0, 0, 0, 32, 18, -1.5, 0, -4.5, 3, 1, 5);
            PartDefinition ear_l = part(head, "ear_l", 2.4, -3.3, 0, -0.35, 0, 0.8, 50, 18, -1, -4.5, -0.5, 2, 5, 1);
            PartDefinition ear_r = part(head, "ear_r", -2.4, -3.3, 0, -0.35, 0, -0.8, 50, 18, -1, -4.5, -0.5, 2, 5, 1);
            PartDefinition tail = part(body, "tail", 0, -2.5, 8, -0.7, 0, 0, 0, 28, -0.5, -0.5, 0, 1, 1, 9);
            PartDefinition leg_fl = part(root, "leg_fl", 2.6, 14.5, -6.5, 0, 0, 0, 58, 18, -1, -1, -1.5, 2, 6, 3);
            PartDefinition shin_fl = part(leg_fl, "shin_fl", 0, 4.5, 0.3, 0, 0, 0, 70, 18, -0.9, 0, -1, 2, 5, 2);
            PartDefinition paw_fl = part(shin_fl, "paw_fl", 0, 4, 0, 0, 0, 0, 80, 18, -1.5, 0, -2, 3, 1, 3);
            PartDefinition leg_fr = part(root, "leg_fr", -2.6, 14.5, -6.5, 0, 0, 0, 58, 18, -1, -1, -1.5, 2, 6, 3);
            PartDefinition shin_fr = part(leg_fr, "shin_fr", 0, 4.5, 0.3, 0, 0, 0, 70, 18, -1.1, 0, -1, 2, 5, 2);
            PartDefinition paw_fr = part(shin_fr, "paw_fr", 0, 4, 0, 0, 0, 0, 80, 18, -1.5, 0, -2, 3, 1, 3);
            PartDefinition leg_bl = part(root, "leg_bl", 2.2, 13, 7, -0.35, 0, 0, 94, 18, -1, -1, -2, 2, 7, 4);
            PartDefinition shin_bl = part(leg_bl, "shin_bl", 0, 5.5, 0.5, 0.8, 0, 0, 70, 18, -0.9, 0, -1, 2, 5, 2);
            PartDefinition paw_bl = part(shin_bl, "paw_bl", 0, 4.4, 0, -0.45, 0, 0, 80, 18, -1.5, 0, -2, 3, 1, 3);
            PartDefinition leg_br = part(root, "leg_br", -2.2, 13, 7, -0.35, 0, 0, 94, 18, -1, -1, -2, 2, 7, 4);
            PartDefinition shin_br = part(leg_br, "shin_br", 0, 5.5, 0.5, 0.8, 0, 0, 70, 18, -1.1, 0, -1, 2, 5, 2);
            PartDefinition paw_br = part(shin_br, "paw_br", 0, 4.4, 0, -0.45, 0, 0, 80, 18, -1.5, 0, -2, 3, 1, 3);
            return LayerDefinition.create(mesh, 128, 64);
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(Pets.BlindDog e, float limb, float amount, float age, float yaw, float pitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            float step = limb * 0.75F, swing = Math.min(1, amount * 1.3F);
            legFL.xRot += Mth.cos(step) * 0.8F * swing;
            legFR.xRot -= Mth.cos(step) * 0.8F * swing;
            legBL.xRot -= Mth.cos(step) * 0.7F * swing;
            legBR.xRot += Mth.cos(step) * 0.7F * swing;
            neck.yRot = Mth.clamp(yaw, -60, 60) * Mth.DEG_TO_RAD * 0.5F;
            head.yRot = neck.yRot;
            byte st = e.scent();
            if (st == Pets.BlindDog.CALM) {
                // Nose down when it goes, and sniffing in little bursts when it stands.
                float sniff = Mth.sin(age * 1.3F) * Math.max(0, Mth.sin(age * 0.06F)) * 0.05F;
                neck.xRot += 0.35F * swing + sniff;
                head.xRot += pitch * Mth.DEG_TO_RAD * 0.4F + sniff;
                tail.yRot = Mth.sin(age * 0.12F) * 0.15F + Mth.sin(step) * 0.25F * swing;
                earL.zRot += Mth.sin(age * 0.05F) * 0.06F;
                earR.zRot -= Mth.sin(age * 0.05F + 1) * 0.06F;
                return;
            }
            // Stiff as a gun dog: neck out, tail straight, one foot up. Closer, it bares its teeth and shakes.
            boolean near = st == Pets.BlindDog.SNARL;
            neck.xRot = 0.05F;
            head.xRot = -0.05F;
            tail.xRot = 0.12F;
            earL.zRot = 0.35F;
            earR.zRot = -0.35F;
            earL.xRot = earR.xRot = near ? -1.1F : 0.15F;
            if (amount < 0.1F) {
                legFR.xRot = -0.9F;
                shinFR.xRot = 1.7F;
            }
            jaw.xRot = near ? 0.42F + Mth.sin(age * 2.2F) * 0.05F : 0.1F;
            float shake = Mth.sin(age * 2.7F) * (near ? 0.16F : 0.05F);
            body.x += shake;
            head.zRot = shake * 0.15F;
        }
    }

    static final class DogRenderer extends MobRenderer<Pets.BlindDog, Dog> {
        private static final ResourceLocation SKIN = new ResourceLocation(Nightblock.MODID, "textures/entity/blind_dog.png");

        DogRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new Dog(ctx.bakeLayer(DOG)), 0.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(Pets.BlindDog e) {
            return SKIN;
        }
    }

    // ---------------------------------------------------------------- the Hand

    static final class Hand extends HierarchicalModel<Pets.CrawlingHand> {
        private static final String[] FINGERS = {"index", "middle", "ring", "small"};
        private final ModelPart root, palm, thumb;
        private final ModelPart[] one = new ModelPart[4], two = new ModelPart[4];

        Hand(ModelPart root) {
            this.root = root;
            palm = root.getChild("palm");
            thumb = palm.getChild("thumb");
            for (int i = 0; i < 4; i++) {
                one[i] = palm.getChild(FINGERS[i]);
                two[i] = one[i].getChild(FINGERS[i] + "2");
            }
        }

        static LayerDefinition create() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            PartDefinition palm = part(root, "palm", 0, 15, 2, 0.15, 0, 0, 0, 0, -4, -2, -5, 8, 4, 9);
            PartDefinition wrist = part(palm, "wrist", 0, -0.2, 3.5, 0.2, 0, 0, 34, 0, -3, -1.8, 0, 6, 4, 6);
            PartDefinition bone = part(wrist, "bone", 0, 0, 5.5, 0, 0, 0, 0, 14, -2, -1, 0, 2, 2, 2);
            PartDefinition bone2 = part(wrist, "bone2", 0, 0, 5.5, 0, 0, 0, 0, 14, 0.7, -0.6, -0.6, 2, 2, 2);
            PartDefinition index = part(palm, "index", -3, -0.5, -4.5, -0.3, 0.32, 0, 0, 20, -1, -1, -6, 2, 2, 6);
            PartDefinition index2 = part(index, "index2", 0, 0, -5.5, 1.2, 0, 0, 16, 20, -1, -1, -5, 2, 2, 5);
            PartDefinition index3 = part(index2, "index3", 0, 0, -4.5, 0.4, 0, 0, 30, 20, -1, -1, -4, 2, 2, 4);
            PartDefinition middle = part(palm, "middle", -1, -0.7, -4.5, -0.35, 0.08, 0, 0, 20, -1, -1, -7, 2, 2, 6);
            PartDefinition middle2 = part(middle, "middle2", 0, 0, -6.5, 1.2, 0, 0, 16, 20, -1, -1, -5, 2, 2, 5);
            PartDefinition middle3 = part(middle2, "middle3", 0, 0, -4.5, 0.4, 0, 0, 30, 20, -1, -1, -4, 2, 2, 4);
            PartDefinition ring = part(palm, "ring", 1, -0.6, -4.5, -0.33, -0.14, 0, 0, 20, -1, -1, -6, 2, 2, 6);
            PartDefinition band = part(ring, "band", 0, 0, -2.5, 0, 0, 0, 44, 20, -1.5, -1.5, -0.5, 3, 3, 1);
            PartDefinition ring2 = part(ring, "ring2", 0, 0, -5.5, 1.2, 0, 0, 16, 20, -1, -1, -5, 2, 2, 5);
            PartDefinition ring3 = part(ring2, "ring3", 0, 0, -4.5, 0.4, 0, 0, 30, 20, -1, -1, -4, 2, 2, 4);
            PartDefinition small = part(palm, "small", 3, -0.3, -4, -0.2, -0.42, 0, 0, 20, -1, -1, -5, 2, 2, 6);
            PartDefinition small2 = part(small, "small2", 0, 0, -4.5, 1.1, 0, 0, 16, 20, -1, -1, -5, 2, 2, 5);
            PartDefinition small3 = part(small2, "small3", 0, 0, -4.5, 0.4, 0, 0, 30, 20, -1, -1, -4, 2, 2, 4);
            PartDefinition thumb = part(palm, "thumb", -3, 0.5, 1, 0.45, 1.05, 0, 0, 34, -1.5, -1, -6, 3, 2, 6);
            PartDefinition thumb2 = part(thumb, "thumb2", 0, 0, -5.5, 0.55, -0.5, 0, 18, 34, -1, -1, -6, 2, 2, 6);
            return LayerDefinition.create(mesh, 64, 64);
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(Pets.CrawlingHand e, float limb, float amount, float age, float yaw, float pitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            float step = limb * 1.5F, swing = Math.min(1, amount * 1.6F);
            for (int i = 0; i < 4; i++) {
                float at = step + i * 1.7F;
                one[i].xRot -= Math.max(0, Mth.sin(at)) * 0.55F * swing;     // lifted
                one[i].yRot += Mth.cos(at) * 0.12F * swing;
                two[i].xRot += Mth.cos(at) * 0.35F * swing;                  // reaches, then pulls
            }
            thumb.yRot += Mth.sin(step) * 0.3F * swing;
            palm.y += Mth.sin(step * 2) * 0.35F * swing;
            palm.zRot = Mth.sin(step) * 0.07F * swing;
            if (swing > 0.1F) return;
            // Waiting, it drums its fingers, one after another.
            float beat = age % 90;
            for (int i = 0; i < 4; i++) {
                float t = beat - (3 - i) * 3;
                if (t > 0 && t < 7) one[i].xRot -= Mth.sin(t / 7 * Mth.PI) * 0.4F;
            }
        }
    }

    static final class HandRenderer extends MobRenderer<Pets.CrawlingHand, Hand> {
        private static final ResourceLocation SKIN = new ResourceLocation(Nightblock.MODID, "textures/entity/crawling_hand.png");

        HandRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new Hand(ctx.bakeLayer(HAND)), 0.35F);
            addLayer(new RenderLayer<>(this) {
                /** What it carries lies on its back. */
                @Override
                public void render(PoseStack pose, MultiBufferSource buffers, int light, Pets.CrawlingHand e, float limb, float amount, float partial, float age, float yaw, float pitch) {
                    ItemStack st = e.held();
                    if (st.isEmpty()) return;
                    pose.pushPose();
                    getParentModel().palm.translateAndRotate(pose);
                    pose.translate(0, -0.17, -0.02);
                    pose.mulPose(Axis.XP.rotationDegrees(90));
                    pose.scale(0.75F, 0.75F, 0.75F);
                    Minecraft.getInstance().getItemRenderer().renderStatic(st, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, e.level(), e.getId());
                    pose.popPose();
                }
            });
        }

        @Override
        protected void scale(Pets.CrawlingHand e, PoseStack pose, float partial) {
            pose.scale(0.75F, 0.75F, 0.75F);
        }

        @Override
        public ResourceLocation getTextureLocation(Pets.CrawlingHand e) {
            return SKIN;
        }
    }

    // ---------------------------------------------------------------- the Lantern Moth

    static final class Moth extends HierarchicalModel<Pets.LanternMoth> {
        private final ModelPart root, body, head, eyes, tail, antL, antR, wingL, wingR, lowL, lowR;

        Moth(ModelPart root) {
            this.root = root;
            body = root.getChild("body");
            head = body.getChild("head");
            eyes = head.getChild("eyes");
            antL = head.getChild("ant_l");
            antR = head.getChild("ant_r");
            tail = body.getChild("tail");
            wingL = body.getChild("wing_l");
            wingR = body.getChild("wing_r");
            lowL = body.getChild("low_l");
            lowR = body.getChild("low_r");
        }

        static LayerDefinition create() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            PartDefinition body = part(root, "body", 0, 16, 0, -0.35, 0, 0, 0, 0, -2, -2, -3, 4, 4, 6);
            PartDefinition head = part(body, "head", 0, -0.5, -2.5, 0.35, 0, 0, 20, 0, -2.5, -3.5, -3, 5, 6, 3);
            PartDefinition eyes = part(head, "eyes", 0, -1, -3, 0, 0, 0, 36, 0, -2.5, -0.5, -0.1, 5, 1, 1);
            PartDefinition ant_l = part(head, "ant_l", 1.3, -3.2, -1.5, -0.3, 0, 0.55, 48, 0, -0.5, -6, -0.5, 1, 6, 1);
            PartDefinition ant_r = part(head, "ant_r", -1.3, -3.2, -1.5, -0.3, 0, -0.55, 48, 0, -0.5, -6, -0.5, 1, 6, 1);
            PartDefinition tail = part(body, "tail", 0, 0, 2.5, -0.55, 0, 0, 0, 10, -2, -2, 0, 4, 4, 7);
            PartDefinition wing_l = part(body, "wing_l", 1.6, -1.6, -1, 0, 0.15, -0.25, 0, 24, 0, -0.5, -4, 11, 1, 8);
            PartDefinition wing_r = part(body, "wing_r", -1.6, -1.6, -1, 0, -0.15, 0.25, 0, 43, -11, -0.5, -4, 11, 1, 8);
            PartDefinition low_l = part(body, "low_l", 1.5, -1.1, 2, 0, -0.35, 0.05, 0, 34, 0, -0.5, -1, 8, 1, 7);
            PartDefinition low_r = part(body, "low_r", -1.5, -1.1, 2, 0, 0.35, -0.05, 0, 53, -8, -0.5, -1, 8, 1, 7);
            return LayerDefinition.create(mesh, 64, 64);
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(Pets.LanternMoth e, float limb, float amount, float age, float yaw, float pitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            boolean awake = e.mood() == Pets.LanternMoth.AWAKE;
            float beat = Mth.sin(age * (awake ? 1.5F : 0.85F));
            wingL.zRot -= beat * 0.75F;
            wingR.zRot += beat * 0.75F;
            lowL.zRot -= Mth.sin(age * (awake ? 1.5F : 0.85F) - 0.6F) * 0.5F;
            lowR.zRot += Mth.sin(age * (awake ? 1.5F : 0.85F) - 0.6F) * 0.5F;
            body.y -= beat * 0.4F;
            antL.zRot += Mth.sin(age * 0.13F) * 0.1F;
            antR.zRot -= Mth.sin(age * 0.13F + 1) * 0.1F;
            tail.xRot += Mth.sin(age * 0.07F) * 0.08F;
            eyes.visible = awake;
            // Asleep, the head hangs and rolls a little, as a sleeper's does.
            if (awake) head.xRot += 0.25F;
            else {
                head.xRot += 0.3F + Mth.sin(age * 0.05F) * 0.08F;
                head.zRot = Mth.sin(age * 0.031F) * 0.2F;
            }
        }
    }

    static final class MothRenderer extends MobRenderer<Pets.LanternMoth, Moth> {
        private static final ResourceLocation SKIN = new ResourceLocation(Nightblock.MODID, "textures/entity/lantern_moth.png");
        private static final RenderType GLOW = RenderType.eyes(new ResourceLocation(Nightblock.MODID, "textures/entity/lantern_moth_eyes.png"));

        MothRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new Moth(ctx.bakeLayer(MOTH)), 0.25F);
            addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return GLOW;
                }
            });
        }

        @Override
        protected void scale(Pets.LanternMoth e, PoseStack pose, float partial) {
            pose.scale(0.7F, 0.7F, 0.7F);
        }

        @Override
        public ResourceLocation getTextureLocation(Pets.LanternMoth e) {
            return SKIN;
        }
    }

    // ---------------------------------------------------------------- the Pallid Hen

    static final class Hen extends HierarchicalModel<Pets.PallidHen> {
        private final ModelPart root, body, neck, head, bulge, wingL, wingR, legL, legR;

        Hen(ModelPart root) {
            this.root = root;
            body = root.getChild("body");
            neck = body.getChild("neck");
            head = neck.getChild("head");
            bulge = body.getChild("bulge");
            wingL = body.getChild("wing_l");
            wingR = body.getChild("wing_r");
            legL = root.getChild("leg_l");
            legR = root.getChild("leg_r");
        }

        static LayerDefinition create() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            PartDefinition body = part(root, "body", 0, 14.5, 0, 0, 0, 0, 0, 6, -3.5, -4, -4.5, 7, 8, 9);
            PartDefinition bulge = part(body, "bulge", 1.9, 1, -0.5, 0, 0, 0, 32, 6, -1, -2.5, -2.5, 2, 5, 5);
            PartDefinition wing_l = part(body, "wing_l", 3.5, -3, -1, 0, 0, -0.15, 46, 6, 0, 0, -2, 1, 3, 5);
            PartDefinition wing_r = part(body, "wing_r", -3.5, -3, -1, 0, 0, 0.15, 46, 6, -1, 0, -2, 1, 3, 5);
            PartDefinition tail = part(body, "tail", 0, -2.6, 4, 0.5, 0, 0, 0, 24, -2, -1, 0, 4, 2, 4);
            PartDefinition neck = part(body, "neck", 0, -2.6, -3.4, 0.25, 0, 0, 16, 24, -1, -7, -1, 2, 8, 2);
            PartDefinition head = part(neck, "head", 0, -6.4, 0, -0.25, 0, 0, 24, 24, -1.5, -3, -2.5, 3, 3, 4);
            PartDefinition beak = part(head, "beak", 0, -1.2, -2.5, 0, 0, 0, 38, 24, -1, -0.5, -2, 2, 1, 2);
            PartDefinition comb = part(head, "comb", 0, -3, 0, 0, 0, 0, 46, 24, -0.5, -2, -2, 1, 2, 3);
            PartDefinition wattle = part(head, "wattle", 0, 0, -2, 0.1, 0, 0, 54, 24, -0.5, -0.3, -0.5, 1, 2, 1);
            PartDefinition leg_l = part(root, "leg_l", 1.8, 18, 0.5, 0, 0, 0, 0, 0, -0.5, 0, -0.5, 1, 5, 1);
            PartDefinition foot_l = part(leg_l, "foot_l", 0, 5, 0, 0, 0, 0, 4, 0, -1.5, 0, -2, 3, 1, 3);
            PartDefinition leg_r = part(root, "leg_r", -1.8, 18, 0.5, 0, 0, 0, 0, 0, -0.5, 0, -0.5, 1, 5, 1);
            PartDefinition foot_r = part(leg_r, "foot_r", 0, 5, 0, 0, 0, 0, 4, 0, -1.5, 0, -2, 3, 1, 3);
            return LayerDefinition.create(mesh, 64, 64);
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(Pets.PallidHen e, float limb, float amount, float age, float yaw, float pitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            float step = limb * 0.9F, swing = Math.min(1, amount * 1.4F);
            legL.xRot = Mth.cos(step) * 1.1F * swing;
            legR.xRot = -Mth.cos(step) * 1.1F * swing;
            // The neck pecks forward with each step, a beat late.
            neck.xRot += Mth.sin(step * 2) * 0.22F * swing + Mth.sin(age * 0.09F) * 0.04F;
            neck.yRot = Mth.clamp(yaw, -50, 50) * Mth.DEG_TO_RAD;
            head.xRot += pitch * Mth.DEG_TO_RAD * 0.6F;
            head.zRot = Mth.sin(age * 0.023F) > 0.93F ? 0.5F : 0;
            // Its own breath is quick and small...
            float own = Mth.sin(age * 0.33F) * 0.012F;
            body.xScale = 1 + own;
            body.yScale = 1 + own;
            // ...and the other's slow: now and then that pushes out at its side, slides along and sinks back.
            float other = Math.max(0, Mth.sin(age * 0.052F));
            bulge.x += 2.1F * other * other;
            bulge.z += Mth.sin(age * 0.021F) * 1.6F;
            bulge.y += Mth.sin(age * 0.034F) * 0.9F;
            wingL.zRot -= other * other * 0.35F;
        }
    }

    static final class HenRenderer extends MobRenderer<Pets.PallidHen, Hen> {
        private static final ResourceLocation SKIN = new ResourceLocation(Nightblock.MODID, "textures/entity/pallid_hen.png");

        HenRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new Hen(ctx.bakeLayer(HEN)), 0.35F);
        }

        @Override
        public ResourceLocation getTextureLocation(Pets.PallidHen e) {
            return SKIN;
        }
    }

    // ---------------------------------------------------------------- the good dogs

    /** How both of them move; only their shapes differ. Both are made of the same named parts. */
    abstract static class GoodDogModel extends HierarchicalModel<Pets.GoodDog> {
        private final ModelPart root, body, neck, head, jaw, tongue, earL, earR, tail, legFL, legFR, legBL, legBR, shinBL, shinBR, pawBL, pawBR;
        private float partial;

        GoodDogModel(ModelPart root) {
            this.root = root;
            body = root.getChild("body");
            neck = body.getChild("neck");
            head = neck.getChild("head");
            jaw = head.getChild("jaw");
            tongue = jaw.getChild("tongue");
            earL = head.getChild("ear_l");
            earR = head.getChild("ear_r");
            tail = body.getChild("tail");
            legFL = root.getChild("leg_fl");
            legFR = root.getChild("leg_fr");
            legBL = root.getChild("leg_bl");
            legBR = root.getChild("leg_br");
            shinBL = legBL.getChild("shin_bl");
            shinBR = legBR.getChild("shin_br");
            pawBL = shinBL.getChild("paw_bl");
            pawBR = shinBR.getChild("paw_br");
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void prepareMobModel(Pets.GoodDog e, float limb, float amount, float partial) {
            this.partial = partial;
        }

        @Override
        public void setupAnim(Pets.GoodDog e, float limb, float amount, float age, float yaw, float pitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            float step = limb * 0.75F, swing = Math.min(1, amount * 1.3F);
            legFL.xRot += Mth.cos(step) * 0.8F * swing;
            legFR.xRot -= Mth.cos(step) * 0.8F * swing;
            legBL.xRot -= Mth.cos(step) * 0.7F * swing;
            legBR.xRot += Mth.cos(step) * 0.7F * swing;
            float s = Mth.lerp(partial, e.sitO, e.sit);
            s = s * s * (3 - 2 * s);
            boolean happy = e.tickCount < e.happyUntil;
            if (s > 0) {
                body.xRot -= 0.5F * s;
                body.y += 3.2F * s;
                body.z += 1.0F * s;
                neck.xRot += 0.35F * s;
                head.xRot += 0.15F * s;
                legFL.z += 1.0F * s;
                legFR.z += 1.0F * s;
                fold(legBL, shinBL, pawBL, s);
                fold(legBR, shinBR, pawBR, s);
                tail.xRot += 0.55F * s;
            }
            // The tail says it all; when it is petted the whole dog wags.
            float wag = Mth.sin(age * (happy ? 1.5F : 0.55F)) * (happy ? 0.85F : 0.4F);
            tail.yRot = wag;
            if (happy) body.yRot += wag * 0.09F;
            neck.yRot = Mth.clamp(yaw, -60, 60) * Mth.DEG_TO_RAD * 0.5F;
            head.yRot = neck.yRot;
            head.xRot += pitch * Mth.DEG_TO_RAD * 0.6F;
            // Now and then it puts its head on one side.
            float tilt = Mth.clamp((Mth.sin(age * 0.031F) - 0.82F) * 9, 0, 1);
            head.zRot += 0.3F * tilt;
            boolean pant = happy || Mth.sin(age * 0.017F + e.getId()) > 0;
            jaw.xRot += pant ? 0.28F + Mth.sin(age * 0.9F) * 0.06F : 0.02F;
            tongue.visible = pant;
            earL.zRot += Mth.sin(age * 0.05F) * 0.05F;
            earR.zRot -= Mth.sin(age * 0.05F + 1) * 0.05F;
        }

        /** A back leg tucked under it: the haunch forward, the foot flat. */
        private static void fold(ModelPart leg, ModelPart shin, ModelPart paw, float s) {
            leg.y += 4.2F * s;
            leg.z -= 0.6F * s;
            leg.xRot = Mth.lerp(s, leg.xRot, -1.15F);
            shin.xRot = Mth.lerp(s, shin.xRot, 2.5F);
            paw.xRot = Mth.lerp(s, paw.xRot, -1.35F);
        }
    }

    static final class Shepherd extends GoodDogModel {
        Shepherd(ModelPart root) {
            super(root);
        }

        static LayerDefinition create() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            PartDefinition body = part(root, "body", 0, 12.5, 0, 0, 0, 0, 0, 0, -3.5, -4, -8, 7, 8, 9);
            PartDefinition loin = part(body, "loin", 0, -0.4, 0.5, -0.08, 0, 0, 34, 0, -3, -3.2, 0, 6, 7, 8);
            PartDefinition neck = part(body, "neck", 0, -1.5, -6.5, -0.75, 0, 0, 64, 0, -2.5, -3, -5, 5, 6, 7);
            PartDefinition collar = part(neck, "collar", 0, 0, -3, 0, 0, 0, 0, 44, -3, -3.5, -1, 6, 7, 1);
            PartDefinition tag = part(collar, "tag", 0, 3.5, -0.5, 0.75, 0, 0, 16, 44, -0.5, 0, -0.5, 1, 2, 1);
            PartDefinition head = part(neck, "head", 0, -0.8, -4.6, 0.75, 0, 0, 90, 0, -3, -4, -4.5, 6, 6, 6);
            PartDefinition snout = part(head, "snout", 0, 0, -4.5, 0.06, 0, 0, 0, 18, -1.5, -1, -4.5, 3, 2, 5);
            PartDefinition nose = part(snout, "nose", 0, -1, -4.5, 0, 0, 0, 18, 18, -1, -0.3, -0.5, 2, 1, 1);
            PartDefinition jaw = part(head, "jaw", 0, 1, -4, 0, 0, 0, 32, 18, -1, 0, -4, 2, 1, 4);
            PartDefinition tongue = part(jaw, "tongue", 0, -0.2, -2.8, 0.25, 0, 0, 46, 18, -0.5, 0, -2.6, 1, 1, 3);
            PartDefinition ear_l = part(head, "ear_l", 1.9, -3.6, 0, -0.05, 0, 0.14, 56, 18, -1.5, -3, -0.5, 3, 3, 1);
            PartDefinition ear_r = part(head, "ear_r", -1.9, -3.6, 0, -0.05, 0, -0.14, 56, 18, -1.5, -3, -0.5, 3, 3, 1);
            PartDefinition tail = part(body, "tail", 0, -2, 8, -0.95, 0, 0, 0, 27, -1.5, -1.5, 0, 3, 3, 9);
            PartDefinition leg_fl = part(root, "leg_fl", 2.2, 14.5, -5.8, 0, 0, 0, 64, 18, -1.2, -1, -1.5, 2, 10, 3);
            PartDefinition paw_fl = part(leg_fl, "paw_fl", 0, 8.5, 0, 0, 0, 0, 76, 18, -1.7, -1, -2.3, 3, 2, 4);
            PartDefinition leg_fr = part(root, "leg_fr", -2.2, 14.5, -5.8, 0, 0, 0, 64, 18, -0.8, -1, -1.5, 2, 10, 3);
            PartDefinition paw_fr = part(leg_fr, "paw_fr", 0, 8.5, 0, 0, 0, 0, 76, 18, -1.3, -1, -2.3, 3, 2, 4);
            PartDefinition leg_bl = part(root, "leg_bl", 2.2, 13.5, 6, -0.25, 0, 0, 92, 18, -1, -1.5, -2, 2, 7, 4);
            PartDefinition shin_bl = part(leg_bl, "shin_bl", 0, 5, 0.6, 0.55, 0, 0, 106, 18, -0.9, 0, -1, 2, 5, 2);
            PartDefinition paw_bl = part(shin_bl, "paw_bl", 0, 4.6, 0, -0.3, 0, 0, 76, 18, -1.4, -0.8, -2.3, 3, 2, 4);
            PartDefinition leg_br = part(root, "leg_br", -2.2, 13.5, 6, -0.25, 0, 0, 92, 18, -1, -1.5, -2, 2, 7, 4);
            PartDefinition shin_br = part(leg_br, "shin_br", 0, 5, 0.6, 0.55, 0, 0, 106, 18, -1.1, 0, -1, 2, 5, 2);
            PartDefinition paw_br = part(shin_br, "paw_br", 0, 4.6, 0, -0.3, 0, 0, 76, 18, -1.6, -0.8, -2.3, 3, 2, 4);
            return LayerDefinition.create(mesh, 128, 64);
        }
    }

    static final class PitBull extends GoodDogModel {
        PitBull(ModelPart root) {
            super(root);
        }

        static LayerDefinition create() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            PartDefinition body = part(root, "body", 0, 14, 0, 0, 0, 0, 0, 0, -4, -4, -7, 8, 8, 8);
            PartDefinition loin = part(body, "loin", 0, -0.6, 0.5, 0, 0, 0, 34, 0, -3, -3, 0, 6, 6, 7);
            PartDefinition neck = part(body, "neck", 0, -1.2, -5.8, -0.6, 0, 0, 64, 0, -3, -3, -4, 6, 6, 6);
            PartDefinition collar = part(neck, "collar", 0, 0, -2.2, 0, 0, 0, 0, 44, -3.5, -3.5, -1, 7, 7, 1);
            PartDefinition tag = part(collar, "tag", 0, 3.5, -0.5, 0.6, 0, 0, 18, 44, -0.5, 0, -0.5, 1, 2, 1);
            PartDefinition head = part(neck, "head", 0, -0.8, -3.6, 0.6, 0, 0, 90, 0, -4, -4, -5, 8, 6, 6);
            PartDefinition snout = part(head, "snout", 0, 0, -5, 0, 0, 0, 0, 18, -2.5, -1.2, -3, 5, 3, 3);
            PartDefinition nose = part(snout, "nose", 0, -1.2, -3, 0, 0, 0, 18, 18, -1, -0.2, -0.5, 2, 1, 1);
            PartDefinition jaw = part(head, "jaw", 0, 1.6, -4.6, 0, 0, 0, 32, 18, -2, 0, -3, 4, 1, 4);
            PartDefinition tongue = part(jaw, "tongue", 0, -0.2, -1.8, 0.25, 0, 0, 50, 18, -1, 0, -2.4, 2, 1, 3);
            PartDefinition ear_l = part(head, "ear_l", 3.4, -3.6, -1, 0.15, 0, 0.55, 62, 18, 0, -0.5, -1.5, 3, 1, 3);
            PartDefinition ear_r = part(head, "ear_r", -3.4, -3.6, -1, 0.15, 0, -0.55, 62, 18, -3, -0.5, -1.5, 3, 1, 3);
            PartDefinition tail = part(body, "tail", 0, -2.6, 7.3, -0.35, 0, 0, 0, 27, -0.5, -0.5, 0, 1, 1, 8);
            PartDefinition leg_fl = part(root, "leg_fl", 2.8, 16, -4.8, 0, 0, 0, 76, 18, -1.5, -1, -1.5, 3, 8, 3);
            PartDefinition paw_fl = part(leg_fl, "paw_fl", 0, 7, 0, 0, 0, 0, 90, 18, -2, -1, -2.3, 4, 2, 4);
            PartDefinition leg_fr = part(root, "leg_fr", -2.8, 16, -4.8, 0, 0, 0, 76, 18, -1.5, -1, -1.5, 3, 8, 3);
            PartDefinition paw_fr = part(leg_fr, "paw_fr", 0, 7, 0, 0, 0, 0, 90, 18, -2, -1, -2.3, 4, 2, 4);
            PartDefinition leg_bl = part(root, "leg_bl", 2.2, 14.5, 5.4, -0.25, 0, 0, 24, 27, -1, -1.5, -2, 3, 6, 4);
            PartDefinition shin_bl = part(leg_bl, "shin_bl", 0.5, 4.2, 0.5, 0.55, 0, 0, 40, 27, -1, 0, -1, 2, 5, 2);
            PartDefinition paw_bl = part(shin_bl, "paw_bl", 0, 4.6, 0, -0.3, 0, 0, 50, 27, -1.5, -0.8, -2.3, 3, 2, 4);
            PartDefinition leg_br = part(root, "leg_br", -2.2, 14.5, 5.4, -0.25, 0, 0, 24, 27, -2, -1.5, -2, 3, 6, 4);
            PartDefinition shin_br = part(leg_br, "shin_br", -0.5, 4.2, 0.5, 0.55, 0, 0, 40, 27, -1, 0, -1, 2, 5, 2);
            PartDefinition paw_br = part(shin_br, "paw_br", 0, 4.6, 0, -0.3, 0, 0, 50, 27, -1.5, -0.8, -2.3, 3, 2, 4);
            return LayerDefinition.create(mesh, 128, 64);
        }
    }

    static final class GoodDogRenderer extends MobRenderer<Pets.GoodDog, GoodDogModel> {
        private final ResourceLocation skin;

        GoodDogRenderer(EntityRendererProvider.Context ctx, GoodDogModel model, String name) {
            super(ctx, model, 0.45F);
            skin = new ResourceLocation(Nightblock.MODID, "textures/entity/" + name + ".png");
        }

        @Override
        public ResourceLocation getTextureLocation(Pets.GoodDog e) {
            return skin;
        }
    }

    // ---------------------------------------------------------------- on the shrine's page

    private static final Map<Pets.Kind, Pets.Pet> SHOWN = new EnumMap<>(Pets.Kind.class);

    /** It, turning slowly, standing at (x, y). */
    static void figure(GuiGraphics g, int x, int y, String id) {
        Minecraft mc = Minecraft.getInstance();
        Pets.Kind k = Pets.Kind.of(id);
        if (k == null || mc.level == null) return;
        Pets.Pet pet = SHOWN.get(k);
        if (pet == null || pet.level() != mc.level) {
            pet = Pets.type(k).create(mc.level);
            if (pet == null) return;
            SHOWN.put(k, pet);
        }
        float turn = net.minecraft.Util.getMillis() / 25F % 360;
        pet.yBodyRot = pet.yBodyRotO = pet.yHeadRot = pet.yHeadRotO = turn;
        pet.setYRot(turn);
        pet.tickCount = (int) (net.minecraft.Util.getMillis() / 50 % 72000);
        InventoryScreen.renderEntityInInventory(g, x, y, k == Pets.Kind.DOG ? 27 : k == Pets.Kind.SHEPHERD ? 28 : k == Pets.Kind.PIT_BULL ? 32 : k == Pets.Kind.HEN ? 36 : 44, new Quaternionf().rotateZ(Mth.PI).rotateX(-0.35F), null, pet);
    }
}
