package dev.nightblock;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Client only. The Peddler's boxes. Written by tools/make_peddler.py: change it there, not here. */
final class PeddlerMesh {
    private PeddlerMesh() {}

    static final String[] LOOKS = {"peddler", "peddler_smith", "peddler_brewer", "peddler_farmer", "peddler_gunner", "peddler_star"};

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition robe = root.addOrReplaceChild("robe", CubeListBuilder.create().texOffs(5, 0).addBox(-6.0F, -10.0F, -5.0F, 12.0F, 10.0F, 10.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition torso = root.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(89, 0).addBox(-5.0F, -10.0F, -4.0F, 10.0F, 10.0F, 8.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 14.0F, 0.0F, 0.22F, 0.0F, 0.0F));
        PartDefinition head = torso.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 34).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -10.0F, -1.0F, -0.12F, 0.0F, 0.0F));
        PartDefinition hood = head.addOrReplaceChild("hood", CubeListBuilder.create().texOffs(33, 34).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.9F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition hood_tip = head.addOrReplaceChild("hood_tip", CubeListBuilder.create().texOffs(75, 51).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 5.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -7.0F, 3.0F, -0.55F, 0.0F, 0.0F));
        PartDefinition scarf = head.addOrReplaceChild("scarf", CubeListBuilder.create().texOffs(0, 51).addBox(-5.0F, -2.0F, -5.0F, 10.0F, 3.0F, 10.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = torso.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(66, 34).addBox(-2.0F, -1.0F, -2.0F, 3.0F, 10.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-6.0F, -8.0F, 0.0F, -0.95F, 0.0F, 0.0F));
        PartDefinition staff = right_arm.addOrReplaceChild("staff", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -24.0F, -0.5F, 1.0F, 32.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-0.5F, 8.0F, 0.0F, 0.73F, 0.0F, 0.0F));
        PartDefinition hook = staff.addOrReplaceChild("hook", CubeListBuilder.create().texOffs(50, 65).addBox(-0.5F, 0.0F, -5.0F, 1.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -24.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition lantern = hook.addOrReplaceChild("lantern", CubeListBuilder.create().texOffs(37, 65).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 1.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition left_arm = torso.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(81, 34).addBox(-1.0F, -1.0F, -2.0F, 3.0F, 10.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(6.0F, -8.0F, 0.0F, -0.35F, 0.0F, 0.0F));
        PartDefinition pack = torso.addOrReplaceChild("pack", CubeListBuilder.create().texOffs(50, 0).addBox(-6.0F, -3.0F, 0.0F, 12.0F, 13.0F, 7.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -9.0F, 4.0F, -0.1F, 0.0F, 0.0F));
        PartDefinition bedroll = pack.addOrReplaceChild("bedroll", CubeListBuilder.create().texOffs(0, 65).addBox(-7.0F, -7.0F, 1.0F, 14.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition crate = pack.addOrReplaceChild("crate", CubeListBuilder.create().texOffs(41, 51).addBox(-4.0F, 1.0F, 7.0F, 8.0F, 7.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition pot = pack.addOrReplaceChild("pot", CubeListBuilder.create().texOffs(63, 65).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(7.0F, 1.0F, 3.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition pan = pack.addOrReplaceChild("pan", CubeListBuilder.create().texOffs(64, 51).addBox(-0.5F, 0.0F, -2.0F, 1.0F, 6.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-6.5F, 0.0F, 3.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
