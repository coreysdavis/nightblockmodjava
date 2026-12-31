package dev.nightblock;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/**
 * The Gnomling that leaps at your face (0.185.0, GnomeScareClient): only ever seen from a hand's breadth away, so it is
 * built big and close-up. A head with an angry brow, glowing eyes in black pits, a bulb of a nose and a moustache over
 * a row of crooked teeth; a jaw hinged at the back that drops on its own row of teeth and a tongue, with the beard hanging
 * off it in three tiers; the cap flopping back over the top; and two arms coming up from below with grabbing hands, every
 * finger in two joints. Skins: tools/make_gnomlings.py (gnomling_scare_N.png, 128x128).
 */
final class GnomeScareModel {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "gnomling_scare"), "main");

    final ModelPart root, head, jaw, eyeL, eyeR, hat2, hat3, tip, beard1, beard2, beard3, armL, armR, handL, handR;
    final ModelPart[][] fingers = new ModelPart[2][8];      // [hand][finger * 2 + joint]
    final ModelPart[] thumbs = new ModelPart[2];

    GnomeScareModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        jaw = head.getChild("jaw");
        eyeL = head.getChild("eye_l");
        eyeR = head.getChild("eye_r");
        ModelPart hat1 = head.getChild("brim").getChild("hat1");
        hat2 = hat1.getChild("hat2");
        hat3 = hat2.getChild("hat3");
        tip = hat3.getChild("tip");
        beard1 = jaw.getChild("beard1");
        beard2 = beard1.getChild("beard2");
        beard3 = beard2.getChild("beard3");
        armL = root.getChild("arm_l");
        armR = root.getChild("arm_r");
        handL = armL.getChild("hand");
        handR = armR.getChild("hand");
        ModelPart[] hands = {handL, handR};
        for (int h = 0; h < 2; h++) {
            for (int f = 0; f < 4; f++) {
                fingers[h][f * 2] = hands[h].getChild("finger" + f);
                fingers[h][f * 2 + 1] = fingers[h][f * 2].getChild("tip");
            }
            thumbs[h] = hands[h].getChild("thumb");
        }
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-8, -7, -7, 16, 14, 14), PartPose.ZERO);
        // brows, eyes, nose, moustache
        head.addOrReplaceChild("brow_l", CubeListBuilder.create().texOffs(104, 36).addBox(-3, -1, -1.5F, 6, 2, 3),
                PartPose.offsetAndRotation(4, -3.6F, -7.3F, 0, 0, -0.38F));
        head.addOrReplaceChild("brow_r", CubeListBuilder.create().texOffs(104, 36).mirror().addBox(-3, -1, -1.5F, 6, 2, 3),
                PartPose.offsetAndRotation(-4, -3.6F, -7.3F, 0, 0, 0.38F));
        head.addOrReplaceChild("eye_l", CubeListBuilder.create().texOffs(48, 48).addBox(-1.5F, -1.5F, -0.5F, 3, 3, 1), PartPose.offset(4, -0.8F, -7.05F));
        head.addOrReplaceChild("eye_r", CubeListBuilder.create().texOffs(48, 48).addBox(-1.5F, -1.5F, -0.5F, 3, 3, 1), PartPose.offset(-4, -0.8F, -7.05F));
        head.addOrReplaceChild("nose", CubeListBuilder.create().texOffs(110, 20).addBox(-2, -2, -3.5F, 4, 5, 4), PartPose.offsetAndRotation(0, 1.5F, -7, -0.18F, 0, 0));
        head.addOrReplaceChild("moustache", CubeListBuilder.create().texOffs(0, 48).addBox(-9, -2, -2, 18, 4, 4), PartPose.offset(0, 4.5F, -7.6F));
        CubeListBuilder upper = CubeListBuilder.create();
        for (int i = 0; i < 9; i++) {
            float x = -6 + i * 1.5F, len = i % 2 == 0 ? 3 : 2;
            upper.texOffs(44, 48).addBox(x - 0.5F, 0, -0.5F + Math.abs(x) * 0.12F, 1, len, 1);
        }
        head.addOrReplaceChild("upper_teeth", upper, PartPose.offset(0, 6.6F, -6.2F));
        head.addOrReplaceChild("throat", CubeListBuilder.create().texOffs(56, 48).addBox(-6.5F, 0, -1, 13, 8, 2), PartPose.offset(0, 7, 4));
        // the jaw, hinged at the back of the head, and the beard off it
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(0, 64).addBox(-7, 0, -12, 14, 4, 12)
                .texOffs(72, 76).addBox(-3, -1, -9, 6, 2, 7), PartPose.offset(0, 7, 5));
        CubeListBuilder lower = CubeListBuilder.create();
        for (int i = 0; i < 8; i++) {
            float x = -5.25F + i * 1.5F, len = i % 2 == 0 ? 2.5F : 3;
            lower.texOffs(44, 48).addBox(x - 0.5F, -len, -0.5F + Math.abs(x) * 0.12F, 1, len, 1);
        }
        jaw.addOrReplaceChild("lower_teeth", lower, PartPose.offset(0, 0, -11.2F));
        PartDefinition b1 = jaw.addOrReplaceChild("beard1", CubeListBuilder.create().texOffs(52, 64).addBox(-8, 0, -2, 16, 7, 4), PartPose.offset(0, 3, -11));
        PartDefinition b2 = b1.addOrReplaceChild("beard2", CubeListBuilder.create().texOffs(92, 64).addBox(-6, 0, -1.5F, 12, 6, 3), PartPose.offset(0, 6.5F, 0.3F));
        b2.addOrReplaceChild("beard3", CubeListBuilder.create().texOffs(52, 76).addBox(-4, 0, -1, 8, 5, 2), PartPose.offset(0, 5.5F, 0.2F));
        // the cap
        PartDefinition brim = head.addOrReplaceChild("brim", CubeListBuilder.create().texOffs(0, 28).addBox(-9, -3, -8, 18, 3, 16), PartPose.offset(0, -6, 0));
        PartDefinition hat1 = brim.addOrReplaceChild("hat1", CubeListBuilder.create().texOffs(60, 0).addBox(-7, -6, -7, 14, 6, 14), PartPose.offset(0, -3, 0.5F));
        PartDefinition hat2 = hat1.addOrReplaceChild("hat2", CubeListBuilder.create().texOffs(68, 20).addBox(-5, -6, -5, 10, 6, 10),
                PartPose.offsetAndRotation(0, -5.5F, 0.6F, -0.2F, 0, 0));
        PartDefinition hat3 = hat2.addOrReplaceChild("hat3", CubeListBuilder.create().texOffs(68, 36).addBox(-3, -5, -3, 6, 5, 6),
                PartPose.offsetAndRotation(0, -5.5F, 0.5F, -0.35F, 0, 0));
        hat3.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(92, 36).addBox(-1.5F, -4, -1.5F, 3, 4, 3),
                PartPose.offsetAndRotation(0, -4.5F, 0, -0.5F, 0, 0));
        // the arms, coming up from below toward you, and the hands
        for (int side = -1; side <= 1; side += 2) {
            CubeListBuilder arm = CubeListBuilder.create().texOffs(0, 80);
            if (side < 0) arm.mirror();
            PartDefinition a = root.addOrReplaceChild(side > 0 ? "arm_l" : "arm_r", arm.addBox(-2.5F, -2.5F, -14, 5, 5, 14),
                    PartPose.offset(side * 16, 13, 2));
            PartDefinition hand = a.addOrReplaceChild("hand", CubeListBuilder.create().texOffs(40, 84).addBox(-3.5F, -3.5F, -1.5F, 7, 7, 3),
                    PartPose.offset(0, 0, -15));
            for (int f = 0; f < 4; f++) {
                PartDefinition fin = hand.addOrReplaceChild("finger" + f, CubeListBuilder.create().texOffs(60, 84).addBox(-0.9F, -4, -0.9F, 1.8F, 4, 1.8F),
                        PartPose.offset(-2.7F + f * 1.8F, -3.3F, 0));
                fin.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(60, 84).addBox(-0.8F, -3.5F, -0.8F, 1.6F, 3.5F, 1.6F), PartPose.offset(0, -3.8F, 0));
            }
            hand.addOrReplaceChild("thumb", CubeListBuilder.create().texOffs(60, 84).addBox(-0.9F, -3.5F, -0.9F, 1.8F, 3.5F, 1.8F),
                    PartPose.offsetAndRotation(side * -3.6F, 0.5F, 0, 0, 0, side * -0.9F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }
}
