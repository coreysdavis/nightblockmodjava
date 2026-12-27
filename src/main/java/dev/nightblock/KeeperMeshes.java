package dev.nightblock;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Client only. The shopkeepers' boxes. Written by tools/make_keepers.py: change them there, not here. */
final class KeeperMeshes {
    private KeeperMeshes() {}

    static final String[] LOOKS = {"baker", "baker_cemetery", "baker_garden", "baker_foundry", "gardener", "mason", "fletcher", "painter", "smith", "brewer", "collector", "gardener_cemetery", "mason_cemetery", "fletcher_cemetery", "painter_cemetery", "smith_cemetery", "brewer_cemetery", "collector_cemetery", "gardener_garden", "mason_garden", "fletcher_garden", "painter_garden", "smith_garden", "brewer_garden", "collector_garden", "gardener_foundry", "mason_foundry", "fletcher_foundry", "painter_foundry", "smith_foundry", "brewer_foundry", "collector_foundry"};

    static LayerDefinition create(String look) {
        return switch (look) {
            case "baker" -> baker();
            case "baker_cemetery" -> baker_cemetery();
            case "baker_garden" -> baker_garden();
            case "baker_foundry" -> baker_foundry();
            case "gardener" -> gardener();
            case "mason" -> mason();
            case "fletcher" -> fletcher();
            case "painter" -> painter();
            case "smith" -> smith();
            case "brewer" -> brewer();
            case "collector" -> collector();
            case "gardener_cemetery" -> gardener_cemetery();
            case "mason_cemetery" -> mason_cemetery();
            case "fletcher_cemetery" -> fletcher_cemetery();
            case "painter_cemetery" -> painter_cemetery();
            case "smith_cemetery" -> smith_cemetery();
            case "brewer_cemetery" -> brewer_cemetery();
            case "collector_cemetery" -> collector_cemetery();
            case "gardener_garden" -> gardener_garden();
            case "mason_garden" -> mason_garden();
            case "fletcher_garden" -> fletcher_garden();
            case "painter_garden" -> painter_garden();
            case "smith_garden" -> smith_garden();
            case "brewer_garden" -> brewer_garden();
            case "collector_garden" -> collector_garden();
            case "gardener_foundry" -> gardener_foundry();
            case "mason_foundry" -> mason_foundry();
            case "fletcher_foundry" -> fletcher_foundry();
            case "painter_foundry" -> painter_foundry();
            case "smith_foundry" -> smith_foundry();
            case "brewer_foundry" -> brewer_foundry();
            case "collector_foundry" -> collector_foundry();
            default -> throw new IllegalArgumentException(look);
        };
    }

    /** Every part of a look by the way to it from the root, parents first: "body/head/jaw". */
    static String[] parts(String look) {
        return switch (look) {
            case "baker" -> new String[]{"legs", "body", "body/head", "body/head/jaw", "body/head/jaw/gullet", "body/head/whiskers", "body/head/hat", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/dough", "body/pin"};
            case "baker_cemetery" -> new String[]{"legs", "body", "body/head", "body/head/jaw", "body/head/whiskers", "body/head/hat", "body/head/hat/candle", "body/head/hat/candle/candle_b", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/dough", "counter/fire", "counter/fire/fire_b"};
            case "baker_garden" -> new String[]{"legs", "body", "body/head", "body/head/half_r", "body/head/half_l", "body/head/jaw", "body/head/hat", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/dough", "counter/frog", "counter/frog/throat"};
            case "baker_foundry" -> new String[]{"legs", "body", "body/head", "body/head/hat", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/dough", "body/fan", "body/fan/blades"};
            case "gardener" -> new String[]{"post", "body", "body/head", "body/head/skull", "body/head/hat", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "crow", "crow/crow_head", "counter", "counter/piece"};
            case "mason" -> new String[]{"body", "body/head", "body/head/brick", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/right_arm/right_fore/tool", "counter", "counter/piece"};
            case "fletcher" -> new String[]{"body", "body/neck", "body/neck/neck2", "body/neck/neck2/head", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece"};
            case "painter" -> new String[]{"body", "body/head", "body/head/calm", "body/head/scream", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/right_arm/right_fore/tool", "counter", "counter/piece"};
            case "smith" -> new String[]{"body", "body/head", "body/head/piece", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/right_arm/right_fore/tool", "counter"};
            case "brewer" -> new String[]{"body", "body/thing", "body/thing/lid", "body/thing/eye", "body/palm_r", "body/palm_l", "body/bubble0", "body/bubble1", "body/bubble2", "body/head", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/right_arm/right_fore/tool", "counter", "counter/piece"};
            case "collector" -> new String[]{"body", "body/head", "body/head/scream", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/right_arm2", "body/right_arm2/right_fore2", "body/left_arm2", "body/left_arm2/left_fore2", "body/right_arm3", "body/right_arm3/right_fore3", "body/left_arm3", "body/left_arm3/left_fore3", "counter", "counter/piece"};
            case "gardener_cemetery" -> new String[]{"mound", "stone", "body", "body/head", "body/head/skull", "body/head/skull/stalk_r", "body/head/skull/stalk_r/bud_r", "body/head/skull/stalk_r/bloom_r", "body/head/skull/stalk_l", "body/head/skull/stalk_l/bud_l", "body/head/skull/stalk_l/bloom_l", "body/head/wreath", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece"};
            case "mason_cemetery" -> new String[]{"body", "body/head", "body/head/blank", "body/head/named", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/right_arm/right_fore/tool", "counter", "counter/piece"};
            case "fletcher_cemetery" -> new String[]{"cage", "cage/body", "cage/body/head", "cage/body/head/jaw", "cage/body/right_arm", "cage/body/right_arm/right_fore", "cage/body/left_arm", "cage/body/left_arm/left_fore", "counter", "counter/piece"};
            case "painter_cemetery" -> new String[]{"body", "body/head", "body/head/eyes", "body/head/mask", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/right_arm/right_fore/tool", "counter", "counter/piece"};
            case "smith_cemetery" -> new String[]{"body", "body/inside", "body/inside/head", "body/inside/head/jaw", "body/lid", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/right_arm/right_fore/tool", "counter", "counter/piece"};
            case "brewer_cemetery" -> new String[]{"body", "body/head", "body/head/beak", "body/head/jaw", "body/head/jaw/tongue", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/right_arm/right_fore/tool", "counter", "counter/piece", "counter/jarred", "counter/jarred/awake"};
            case "collector_cemetery" -> new String[]{"body", "body/head", "sack", "sack/shut", "sack/agape", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece"};
            case "gardener_garden" -> new String[]{"pot", "body", "body/head", "body/head/lobe_t", "body/head/lobe_b", "body/head/lobe_t/hat", "body/head/lobe_b/left_in", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece", "counter/potted", "counter/potted/awake"};
            case "mason_garden" -> new String[]{"well", "well/roof_f", "well/roof_b", "body", "body/head", "body/head/fringe", "right_arm", "right_arm/right_fore", "left_arm", "left_arm/left_fore", "counter", "counter/piece"};
            case "fletcher_garden" -> new String[]{"body", "body/tail", "body/head", "body/head/feel_r", "body/head/fang_r", "body/head/feel_l", "body/head/fang_l", "body/right_arm", "body/right_arm/right_fore", "body/right_arm/right_fore/right_hook", "body/left_arm", "body/left_arm/left_fore", "body/left_arm/left_fore/left_hook", "counter", "counter/piece"};
            case "painter_garden" -> new String[]{"body", "body/head", "body/head/feel_r", "body/head/feel_l", "body/wing_r", "body/wing_r/spot_r", "body/wing_l", "body/wing_l/spot_l", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/right_arm/right_fore/tool", "counter", "counter/piece"};
            case "smith_garden" -> new String[]{"body", "body/leg_r0", "body/leg_r0/leg_r0b", "body/leg_r1", "body/leg_r1/leg_r1b", "body/leg_r2", "body/leg_r2/leg_r2b", "body/leg_l0", "body/leg_l0/leg_l0b", "body/leg_l1", "body/leg_l1/leg_l1b", "body/leg_l2", "body/leg_l2/leg_l2b", "body/face", "body/face/stalk_r", "body/face/whisk_r", "body/face/stalk_l", "body/face/whisk_l", "body/helm", "body/right_arm", "body/right_arm/right_fore", "body/right_arm/right_fore/nip_right", "body/left_arm", "body/left_arm/left_fore", "body/left_arm/left_fore/nip_left", "counter", "counter/piece"};
            case "brewer_garden" -> new String[]{"body", "body/head", "body/head/cells", "body/head/veil", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/right_arm/right_fore/tool", "body/bee0", "body/bee1", "body/bee2", "body/bee3", "counter", "counter/piece"};
            case "collector_garden" -> new String[]{"body", "body/jaw", "body/jaw/teeth_b", "body/brow", "body/brow/teeth_t", "body/brow/eyes", "body/brow/rod", "body/brow/rod/rod2", "body/brow/rod/rod2/string", "body/brow/rod/rod2/string/puppet", "body/brow/rod/rod2/string/puppet/nod", "body/brow/rod/rod2/string/puppet/nod/smile", "body/brow/rod/rod2/string/puppet/nod/slack", "body/brow/rod/rod2/string/puppet/wave_r", "body/brow/rod/rod2/string/puppet/wave_l", "counter", "counter/piece"};
            case "gardener_foundry" -> new String[]{"body", "body/leaf_r", "body/leaf_l", "body/head", "body/head/blade", "body/head/blade2", "body/head/shut", "body/head/awake", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/right_arm/right_fore/right_snip0", "body/right_arm/right_fore/right_snip1", "body/left_arm/left_fore/left_snip0", "body/left_arm/left_fore/left_snip1", "counter", "counter/piece"};
            case "mason_foundry" -> new String[]{"body", "body/head", "body/head/core", "body/head/core/drip0", "body/head/core/drip1", "body/head/core/drip2", "body/head/half_r", "body/head/half_l", "body/head/spout", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/right_arm/right_fore/tool", "counter", "counter/piece"};
            case "fletcher_foundry" -> new String[]{"body", "body/head", "body/head/slit", "body/head/nails", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece"};
            case "painter_foundry" -> new String[]{"scorch", "body", "body/head", "body/head/eyes", "body/head/grin", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece", "counter/brush"};
            case "smith_foundry" -> new String[]{"body", "body/head", "body/head/calm", "body/head/awake", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/right_arm/right_fore/tool", "counter", "counter/piece"};
            case "brewer_foundry" -> new String[]{"body", "body/lidtop", "body/glass", "body/glass/bubble0", "body/glass/bubble1", "body/glass/bubble2", "body/glass/face", "body/glass/palm", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/dial", "counter", "counter/piece"};
            case "collector_foundry" -> new String[]{"body", "body/head", "body/head/hour", "body/head/minute", "body/head/glare", "body/head/card", "body/head/bell", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece"};
            default -> new String[0];
        };
    }

    private static LayerDefinition baker() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition legs = root.addOrReplaceChild("legs", CubeListBuilder.create()
                .texOffs(58, 0).addBox(-6.0F, 0.0F, -4.0F, 12.0F, 11.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -10.0F, -7.0F, 16.0F, 11.0F, 13.0F, new CubeDeformation(0.0F))
                .texOffs(0, 42).addBox(-7.0F, -15.0F, -5.0F, 14.0F, 6.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(48, 42).addBox(-6.0F, -9.0F, -8.0F, 12.0F, 14.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 92).addBox(-5.0F, -14.0F, -6.0F, 10.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(90, 92).addBox(-7.0F, -4.0F, 5.0F, 14.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(72, 58).addBox(-5.0F, -17.0F, -5.0F, 10.0F, 3.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.06F, 0.12F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 24).addBox(-5.0F, -9.0F, -5.0F, 10.0F, 9.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(0, 99).addBox(-1.0F, -5.0F, -7.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(78, 92).addBox(-6.0F, -6.0F, -1.0F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(84, 92).addBox(5.0F, -6.0F, -1.0F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -15.0F, -1.0F, -0.05F, -0.12F, 0.0F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(76, 72).addBox(-4.0F, 0.0F, -6.6F, 8.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(0, 103).addBox(-3.0F, -1.0F, -6.4F, 6.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.0F, 2.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition gullet = jaw.addOrReplaceChild("gullet", CubeListBuilder.create()
                .texOffs(28, 72).addBox(-3.5F, -5.0F, -4.9F, 7.0F, 5.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition whiskers = head.addOrReplaceChild("whiskers", CubeListBuilder.create()
                .texOffs(8, 99).addBox(-5.0F, 0.0F, -1.6F, 5.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(22, 99).addBox(-6.0F, 1.0F, -1.4F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(28, 99).addBox(0.0F, 0.0F, -1.6F, 5.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(42, 99).addBox(4.0F, 1.0F, -1.4F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.6F, -5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition hat = head.addOrReplaceChild("hat", CubeListBuilder.create()
                .texOffs(32, 58).addBox(-5.0F, -2.0F, -5.0F, 10.0F, 3.0F, 10.0F, new CubeDeformation(0.2F))
                .texOffs(38, 24).addBox(-7.0F, -8.0F, -6.0F, 13.0F, 6.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -9.0F, 0.0F, -0.1F, 0.0F, 0.1F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(74, 42).addBox(-4.0F, -2.0F, -3.0F, 5.0F, 8.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.5F, -13.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(22, 92).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.5F))
                .texOffs(52, 72).addBox(-1.5F, 1.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(74, 83).addBox(-2.0F, 8.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.5F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(96, 42).addBox(-1.0F, -2.0F, -3.0F, 5.0F, 8.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.5F, -13.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(38, 92).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.5F))
                .texOffs(64, 72).addBox(-1.5F, 1.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(90, 83).addBox(-2.0F, 8.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.5F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(0, 83).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 58).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(34, 83).addBox(0.0F, -8.0F, -21.5F, 3.0F, 3.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(54, 92).addBox(3.0F, -8.0F, -21.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(66, 92).addBox(3.0F, -8.5F, -18.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 72).addBox(8.0F, -3.0F, -20.0F, 6.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(52, 83).addBox(9.0F, -6.0F, -19.0F, 5.0F, 3.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition dough = counter.addOrReplaceChild("dough", CubeListBuilder.create()
                .texOffs(106, 83).addBox(-3.0F, -3.0F, -2.5F, 6.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(48, 99).addBox(-2.0F, -4.0F, -1.5F, 4.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -14.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition pin = body.addOrReplaceChild("pin", CubeListBuilder.create()
                .texOffs(62, 99).addBox(-6.0F, -1.0F, 0.0F, 12.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(90, 99).addBox(-9.0F, -0.5F, 0.5F, 18.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 7.5F, 0.0F, 0.0F, 0.9F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition baker_cemetery() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition legs = root.addOrReplaceChild("legs", CubeListBuilder.create()
                .texOffs(90, 18).addBox(-4.0F, 0.0F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(98, 18).addBox(2.0F, 0.0F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(50, 0).addBox(-1.0F, -14.0F, 1.0F, 2.0F, 15.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(58, 0).addBox(-6.0F, -14.0F, -4.0F, 12.0F, 9.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(106, 57).addBox(-2.0F, -11.0F, -2.0F, 4.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(60, 46).addBox(-5.0F, -2.0F, -3.0F, 10.0F, 3.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(0, 46).addBox(-7.0F, -15.0F, -4.0F, 14.0F, 3.0F, 8.0F, new CubeDeformation(0.4F))
                .texOffs(32, 18).addBox(-6.0F, -4.0F, -5.0F, 12.0F, 13.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(68, 33).addBox(-5.0F, -17.0F, -5.0F, 10.0F, 3.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.06F, 0.12F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-4.0F, -9.0F, -5.0F, 8.0F, 7.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -15.0F, -1.0F, -0.05F, -0.12F, 0.0F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(60, 57).addBox(-3.0F, 0.0F, -6.0F, 6.0F, 2.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 1.0F, 0.12F, 0.0F, 0.0F));
        PartDefinition whiskers = head.addOrReplaceChild("whiskers", CubeListBuilder.create()
                .texOffs(84, 66).addBox(-5.0F, 0.0F, -1.6F, 5.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(98, 66).addBox(-6.0F, 1.0F, -1.4F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(104, 66).addBox(0.0F, 0.0F, -1.6F, 5.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(118, 66).addBox(4.0F, 1.0F, -1.4F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.4F, -5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition hat = head.addOrReplaceChild("hat", CubeListBuilder.create()
                .texOffs(0, 33).addBox(-5.0F, -2.0F, -5.0F, 10.0F, 3.0F, 10.0F, new CubeDeformation(0.2F))
                .texOffs(0, 0).addBox(-7.0F, -8.0F, -6.0F, 13.0F, 6.0F, 12.0F, new CubeDeformation(0.0F))
                .texOffs(0, 66).addBox(-1.0F, -12.0F, -1.0F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -9.0F, 0.0F, -0.1F, 0.0F, 0.1F));
        PartDefinition candle = hat.addOrReplaceChild("candle", CubeListBuilder.create()
                .texOffs(68, 66).addBox(-2.0F, -5.0F, 0.0F, 4.0F, 5.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.5F, -12.0F, 0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition candle_b = candle.addOrReplaceChild("candle_b", CubeListBuilder.create()
                .texOffs(76, 66).addBox(-2.0F, -5.0F, 0.0F, 4.0F, 5.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.5708F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(92, 46).addBox(-3.0F, -1.0F, -2.0F, 3.0F, 5.0F, 4.0F, new CubeDeformation(0.3F))
                .texOffs(106, 46).addBox(-2.5F, 0.0F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.0F, -13.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(44, 46).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(124, 66).addBox(-2.0F, 9.0F, -1.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 73).addBox(-0.5F, 9.0F, -1.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(4, 73).addBox(1.0F, 9.0F, -1.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.5F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(114, 46).addBox(0.0F, -1.0F, -2.0F, 3.0F, 5.0F, 4.0F, new CubeDeformation(0.3F))
                .texOffs(0, 57).addBox(0.5F, 0.0F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.0F, -13.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(52, 46).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(8, 73).addBox(-2.0F, 9.0F, -1.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(12, 73).addBox(-0.5F, 9.0F, -1.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(16, 73).addBox(1.0F, 9.0F, -1.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.5F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(8, 57).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(58, 18).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(42, 57).addBox(0.0F, -8.0F, -21.5F, 3.0F, 3.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(36, 66).addBox(3.0F, -8.0F, -21.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(48, 66).addBox(3.0F, -8.5F, -18.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(40, 33).addBox(8.0F, -6.0F, -20.0F, 7.0F, 6.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(60, 66).addBox(12.0F, -10.0F, -15.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition dough = counter.addOrReplaceChild("dough", CubeListBuilder.create()
                .texOffs(84, 57).addBox(-3.0F, -3.0F, -2.5F, 6.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(20, 73).addBox(-2.0F, -4.0F, -1.5F, 4.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -14.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition fire = counter.addOrReplaceChild("fire", CubeListBuilder.create()
                .texOffs(12, 66).addBox(-3.0F, -7.0F, 0.0F, 6.0F, 7.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(10.5F, -6.0F, -17.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition fire_b = fire.addOrReplaceChild("fire_b", CubeListBuilder.create()
                .texOffs(24, 66).addBox(-3.0F, -7.0F, 0.0F, 6.0F, 7.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.5708F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition baker_garden() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition legs = root.addOrReplaceChild("legs", CubeListBuilder.create()
                .texOffs(58, 0).addBox(-6.0F, 0.0F, -4.0F, 12.0F, 11.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -10.0F, -7.0F, 16.0F, 11.0F, 13.0F, new CubeDeformation(0.0F))
                .texOffs(20, 43).addBox(-7.0F, -15.0F, -5.0F, 14.0F, 6.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(68, 43).addBox(-6.0F, -9.0F, -8.0F, 12.0F, 14.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(94, 87).addBox(-5.0F, -14.0F, -6.0F, 10.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(62, 103).addBox(-7.0F, -4.0F, 5.0F, 14.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(0, 75).addBox(-5.0F, -17.0F, -5.0F, 10.0F, 3.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.12F, 0.12F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 43).addBox(-1.5F, -11.0F, -4.0F, 3.0F, 11.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(88, 96).addBox(-8.0F, -5.0F, 0.0F, 3.0F, 1.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(102, 96).addBox(5.0F, -7.0F, 1.0F, 3.0F, 1.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(0, 103).addBox(6.0F, -3.0F, -2.0F, 3.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -15.0F, -1.0F, -0.05F, -0.12F, 0.05F));
        PartDefinition half_r = head.addOrReplaceChild("half_r", CubeListBuilder.create()
                .texOffs(64, 24).addBox(-6.0F, -9.0F, -5.0F, 5.0F, 9.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, 0.0F, -0.17F));
        PartDefinition half_l = head.addOrReplaceChild("half_l", CubeListBuilder.create()
                .texOffs(92, 24).addBox(1.0F, -9.0F, -5.0F, 5.0F, 9.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, 0.0F, 0.17F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(62, 75).addBox(-4.0F, 0.0F, -6.0F, 8.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(62, 108).addBox(-3.0F, -2.0F, -5.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(94, 103).addBox(-4.0F, -3.0F, -6.0F, 3.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(106, 103).addBox(-1.0F, -3.0F, -5.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(110, 103).addBox(-2.0F, -4.0F, -6.0F, 3.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(66, 108).addBox(1.0F, -2.0F, -5.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 108).addBox(0.0F, -3.0F, -6.0F, 3.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.0F, 2.0F, 0.32F, 0.0F, 0.0F));
        PartDefinition hat = head.addOrReplaceChild("hat", CubeListBuilder.create()
                .texOffs(0, 24).addBox(-8.0F, -3.0F, -8.0F, 16.0F, 3.0F, 16.0F, new CubeDeformation(0.0F))
                .texOffs(54, 61).addBox(-5.0F, -6.0F, -5.0F, 10.0F, 3.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(14, 103).addBox(-7.0F, 0.0F, -7.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(116, 87).addBox(-3.0F, 0.0F, -8.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(12, 108).addBox(4.0F, 0.0F, -8.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(32, 96).addBox(7.0F, 0.0F, -5.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(36, 96).addBox(-8.0F, 0.0F, 1.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -11.0F, 0.0F, -0.14F, 0.0F, 0.14F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(94, 43).addBox(-4.0F, -2.0F, -3.0F, 5.0F, 8.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.5F, -13.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(0, 96).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.5F))
                .texOffs(38, 75).addBox(-1.5F, 1.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(18, 103).addBox(-2.0F, 8.0F, -1.5F, 4.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(16, 108).addBox(-2.0F, 10.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(32, 103).addBox(-0.95F, 10.0F, 0.1F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(36, 103).addBox(0.1F, 10.0F, 0.1F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(20, 108).addBox(1.15F, 10.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.5F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(0, 61).addBox(-1.0F, -2.0F, -3.0F, 5.0F, 8.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.5F, -13.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(16, 96).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.5F))
                .texOffs(50, 75).addBox(-1.5F, 1.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(40, 103).addBox(-2.0F, 8.0F, -1.5F, 4.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(24, 108).addBox(-2.0F, 10.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(54, 103).addBox(-0.95F, 10.0F, 0.1F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(58, 103).addBox(0.1F, 10.0F, 0.1F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(28, 108).addBox(1.15F, 10.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.5F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(92, 75).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(22, 61).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 87).addBox(0.0F, -8.0F, -21.5F, 3.0F, 3.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(40, 96).addBox(3.0F, -8.0F, -21.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(52, 96).addBox(3.0F, -8.5F, -18.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(18, 87).addBox(8.0F, -1.0F, -20.0F, 8.0F, 1.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition dough = counter.addOrReplaceChild("dough", CubeListBuilder.create()
                .texOffs(72, 87).addBox(-3.0F, -3.0F, -2.5F, 6.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(32, 108).addBox(-2.0F, -4.0F, -1.5F, 4.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -14.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition frog = counter.addOrReplaceChild("frog", CubeListBuilder.create()
                .texOffs(50, 87).addBox(-3.0F, -4.0F, -2.0F, 6.0F, 4.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(46, 108).addBox(-3.0F, -6.0F, -1.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(64, 96).addBox(-5.0F, -2.0F, 0.0F, 2.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(54, 108).addBox(1.0F, -6.0F, -1.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(76, 96).addBox(3.0F, -2.0F, 0.0F, 2.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(11.5F, -1.0F, -16.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition throat = frog.addOrReplaceChild("throat", CubeListBuilder.create()
                .texOffs(70, 108).addBox(-2.0F, -1.0F, -1.0F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -2.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition baker_foundry() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition legs = root.addOrReplaceChild("legs", CubeListBuilder.create()
                .texOffs(0, 24).addBox(-6.0F, 0.0F, -4.0F, 12.0F, 11.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -10.0F, -7.0F, 16.0F, 11.0F, 13.0F, new CubeDeformation(0.0F))
                .texOffs(0, 43).addBox(-7.0F, -15.0F, -5.0F, 14.0F, 6.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(52, 43).addBox(-6.0F, -9.0F, -8.0F, 12.0F, 14.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(58, 96).addBox(-5.0F, -14.0F, -6.0F, 10.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(60, 104).addBox(-7.0F, -4.0F, 5.0F, 14.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(40, 73).addBox(-5.0F, -17.0F, -5.0F, 10.0F, 3.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(78, 43).addBox(-4.0F, -14.0F, 6.0F, 8.0F, 11.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(48, 43).addBox(9.0F, -25.0F, 6.0F, 1.0F, 15.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 110).addBox(4.0F, -11.0F, 7.0F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(30, 86).addBox(9.0F, -25.0F, -2.0F, 1.0F, 1.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.06F, 0.12F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(58, 0).addBox(-5.0F, -10.0F, -5.0F, 10.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(0, 59).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(92, 104).addBox(-3.0F, -7.0F, -5.0F, 6.0F, 4.0F, 0.0F, new CubeDeformation(0.0F))
                .texOffs(12, 104).addBox(-2.0F, -3.0F, -7.0F, 4.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(78, 73).addBox(-6.0F, -13.0F, -1.0F, 1.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(84, 73).addBox(5.0F, -13.0F, -1.0F, 1.0F, 9.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -15.0F, -1.0F, -0.05F, -0.12F, 0.0F));
        PartDefinition hat = head.addOrReplaceChild("hat", CubeListBuilder.create()
                .texOffs(0, 73).addBox(-5.0F, -2.0F, -5.0F, 10.0F, 3.0F, 10.0F, new CubeDeformation(0.2F))
                .texOffs(40, 24).addBox(-7.0F, -8.0F, -6.0F, 13.0F, 6.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -10.0F, 0.0F, -0.1F, 0.0F, 0.1F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(32, 59).addBox(-4.0F, -2.0F, -3.0F, 5.0F, 8.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.5F, -13.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(80, 96).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.5F))
                .texOffs(90, 73).addBox(-1.5F, 1.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 96).addBox(-2.0F, 8.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.4F)), PartPose.offsetAndRotation(-1.5F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(54, 59).addBox(-1.0F, -2.0F, -3.0F, 5.0F, 8.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.5F, -13.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(96, 96).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.5F))
                .texOffs(102, 73).addBox(-1.5F, 1.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(16, 96).addBox(-2.0F, 8.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.4F)), PartPose.offsetAndRotation(1.5F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(70, 86).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(76, 59).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(104, 86).addBox(0.0F, -8.0F, -21.5F, 3.0F, 3.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(112, 96).addBox(3.0F, -8.0F, -21.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 104).addBox(3.0F, -8.5F, -18.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 86).addBox(8.0F, -2.0F, -20.0F, 7.0F, 2.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(24, 104).addBox(8.5F, -4.0F, -19.0F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(36, 104).addBox(11.5F, -4.0F, -19.0F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(48, 104).addBox(10.0F, -4.0F, -15.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition dough = counter.addOrReplaceChild("dough", CubeListBuilder.create()
                .texOffs(32, 96).addBox(-3.0F, -3.0F, -2.5F, 6.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(104, 104).addBox(-2.0F, -4.0F, -1.5F, 4.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -14.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition fan = body.addOrReplaceChild("fan", CubeListBuilder.create()
                .texOffs(50, 86).addBox(-5.0F, -5.0F, -2.0F, 10.0F, 10.0F, 0.0F, new CubeDeformation(0.0F))
                .texOffs(118, 104).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(12.0F, -23.0F, -3.0F, 0.0F, 0.95F, 0.0F));
        PartDefinition blades = fan.addOrReplaceChild("blades", CubeListBuilder.create()
                .texOffs(14, 110).addBox(-4.0F, -1.0F, 0.0F, 8.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
                .texOffs(54, 96).addBox(-1.0F, -4.0F, 0.0F, 2.0F, 8.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -1.5F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition gardener() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition post = root.addOrReplaceChild("post", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.0F, -31.0F, 4.0F, 2.0F, 31.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(58, 74).addBox(-16.0F, -25.0F, 4.0F, 32.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(8, 0).addBox(-6.0F, -14.0F, -4.0F, 12.0F, 18.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(84, 51).addBox(-5.0F, -16.0F, -3.5F, 10.0F, 3.0F, 7.0F, new CubeDeformation(0.3F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.05F, 0.08F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -15.0F, -1.0F, 0.0F, -0.08F, 0.0F));
        PartDefinition skull = head.addOrReplaceChild("skull", CubeListBuilder.create()
                .texOffs(0, 33).addBox(-4.5F, -4.5F, -4.5F, 9.0F, 9.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition hat = head.addOrReplaceChild("hat", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-9.0F, -1.0F, -9.0F, 18.0F, 1.0F, 18.0F, new CubeDeformation(0.0F))
                .texOffs(36, 33).addBox(-5.0F, -5.0F, -5.0F, 10.0F, 4.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -9.0F, 0.0F, -0.08F, 0.0F, 0.12F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(28, 51).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.5F, -12.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(44, 51).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(34, 74).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(38, 74).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(42, 74).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(56, 51).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.5F, -12.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(72, 51).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(46, 74).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(50, 74).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(54, 74).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition crow = root.addOrReplaceChild("crow", CubeListBuilder.create()
                .texOffs(24, 64).addBox(-1.5F, -4.0F, -2.0F, 3.0F, 3.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(0, 80).addBox(-1.0F, -3.5F, 4.0F, 2.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(12.0F, -1.0F, 5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition crow_head = crow.addOrReplaceChild("crow_head", CubeListBuilder.create()
                .texOffs(76, 64).addBox(-1.5F, -3.0F, -2.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(14, 80).addBox(-0.5F, -2.0F, -4.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, -1.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(42, 64).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(76, 33).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(88, 64).addBox(0.0F, -8.3F, -21.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(100, 64).addBox(3.5F, -8.3F, -21.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(112, 64).addBox(0.0F, -8.3F, -17.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 74).addBox(3.5F, -8.3F, -17.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 64).addBox(9.0F, -4.0F, -19.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(30, 74).addBox(11.5F, -9.0F, -16.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 51).addBox(8.5F, -14.0F, -19.5F, 7.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(12, 74).addBox(-2.5F, -2.0F, -2.0F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(10, 80).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(20, 80).addBox(-2.0F, -6.0F, -1.0F, 4.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition mason() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-9.0F, -14.0F, -6.0F, 18.0F, 25.0F, 12.0F, new CubeDeformation(0.0F))
                .texOffs(0, 37).addBox(-6.0F, -9.0F, -7.0F, 12.0F, 16.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.0F, 0.06F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(60, 0).addBox(-6.0F, -10.0F, -6.0F, 12.0F, 10.0F, 12.0F, new CubeDeformation(0.0F))
                .texOffs(90, 67).addBox(-5.0F, -8.0F, -4.5F, 10.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(26, 37).addBox(-6.5F, -12.0F, -6.5F, 13.0F, 2.0F, 13.0F, new CubeDeformation(0.0F))
                .texOffs(20, 85).addBox(-5.0F, -11.0F, -10.0F, 10.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -14.0F, 0.0F, 0.0F, -0.06F, 0.0F));
        PartDefinition brick = head.addOrReplaceChild("brick", CubeListBuilder.create()
                .texOffs(0, 85).addBox(-4.0F, -1.5F, -0.6F, 8.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.5F, -6.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 54).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-10.0F, -11.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(20, 54).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(0, 77).addBox(-2.5F, 8.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(36, 54).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(10.0F, -11.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(56, 54).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(20, 77).addBox(-2.5F, 8.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(40, 77).addBox(-0.5F, 9.0F, 0.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition tool = right_fore.addOrReplaceChild("tool", CubeListBuilder.create()
                .texOffs(72, 54).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(44, 67).addBox(-1.5F, -3.0F, -10.0F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.5F, 0.0F, -0.2F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(56, 67).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(78, 37).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(74, 77).addBox(0.0F, -9.0F, -21.0F, 6.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(92, 77).addBox(1.0F, -9.0F, -17.5F, 6.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(92, 54).addBox(8.0F, -3.0F, -20.0F, 4.0F, 3.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(0, 67).addBox(12.0F, -3.0F, -20.0F, 4.0F, 3.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(22, 67).addBox(10.0F, -6.0F, -20.0F, 4.0F, 3.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(54, 77).addBox(-3.0F, -3.0F, -2.0F, 6.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition fletcher() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -17.0F, -3.0F, 8.0F, 28.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(74, 34).addBox(-5.0F, -18.0F, -3.5F, 10.0F, 4.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(68, 0).addBox(1.0F, -20.0F, 3.0F, 4.0F, 13.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(58, 59).addBox(1.5F, -25.0F, 3.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(38, 59).addBox(3.5F, -27.0F, 4.0F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(62, 59).addBox(2.0F, -24.0F, 5.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.22F, 0.08F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(92, 48).addBox(-1.5F, -5.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -17.0F, -1.0F, 0.62F, 0.0F, 0.0F));
        PartDefinition neck2 = neck.addOrReplaceChild("neck2", CubeListBuilder.create()
                .texOffs(66, 34).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 10.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = neck2.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(84, 0).addBox(-3.0F, -8.0F, -4.0F, 6.0F, 8.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(66, 59).addBox(-0.5F, -5.0F, -6.0F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(32, 34).addBox(-4.0F, -10.0F, -4.5F, 8.0F, 4.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(0, 48).addBox(-1.0F, -11.5F, -3.0F, 2.0F, 2.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(62, 48).addBox(-4.0F, -15.0F, 1.0F, 0.0F, 7.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(28, 0).addBox(1.2F, -5.6F, -12.0F, 1.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
                .texOffs(96, 59).addBox(0.2F, -5.1F, -12.0F, 3.0F, 0.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(46, 59).addBox(1.7F, -6.6F, -12.0F, 0.0F, 3.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(110, 59).addBox(0.7F, -6.1F, 7.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, -0.8F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(22, 48).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -14.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(34, 48).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(72, 59).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(76, 59).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(80, 59).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(42, 48).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.5F, -14.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(54, 48).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(84, 59).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(88, 59).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(92, 59).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(0, 59).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 34).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(68, 48).addBox(9.0F, -5.0F, -19.0F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(42, 59).addBox(9.5F, -12.0F, -18.5F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(88, 48).addBox(12.0F, -14.0F, -18.0F, 1.0F, 9.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(54, 59).addBox(10.5F, -11.0F, -16.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(34, 59).addBox(12.5F, -13.0F, -15.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(8, 68).addBox(-4.0F, -1.0F, -0.5F, 9.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(118, 59).addBox(3.0F, -1.5F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(0, 68).addBox(-5.0F, -1.2F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition painter() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.0F, -13.0F, -5.0F, 14.0F, 24.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(84, 47).addBox(-5.0F, -15.0F, -4.0F, 10.0F, 2.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 76).addBox(-4.0F, -13.0F, -6.0F, 8.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.05F, 0.1F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(40, 69).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(48, 69).addBox(-7.0F, -17.0F, -1.5F, 14.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(82, 69).addBox(-7.0F, -4.0F, -1.5F, 14.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(48, 0).addBox(-7.0F, -15.0F, -1.5F, 2.0F, 11.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(58, 0).addBox(5.0F, -15.0F, -1.5F, 2.0F, 11.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(28, 34).addBox(-5.0F, -15.0F, 0.0F, 10.0F, 11.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 47).addBox(-7.0F, -19.0F, -4.0F, 12.0F, 3.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(40, 76).addBox(-2.0F, -20.0F, 0.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -14.0F, 0.0F, 0.04F, -0.1F, 0.05F));
        PartDefinition calm = head.addOrReplaceChild("calm", CubeListBuilder.create()
                .texOffs(50, 34).addBox(-5.0F, -15.0F, -0.6F, 10.0F, 11.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition scream = head.addOrReplaceChild("scream", CubeListBuilder.create()
                .texOffs(72, 34).addBox(-5.0F, -15.0F, -0.6F, 10.0F, 11.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(100, 0).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.5F, -11.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(42, 47).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(54, 59).addBox(-2.0F, 8.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(0, 34).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.5F, -11.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(54, 47).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(70, 59).addBox(-2.0F, 8.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(86, 59).addBox(-3.0F, 8.0F, -3.0F, 6.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition tool = right_fore.addOrReplaceChild("tool", CubeListBuilder.create()
                .texOffs(0, 59).addBox(-0.5F, -0.5F, -7.0F, 1.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(116, 69).addBox(-1.0F, -1.0F, -10.0F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, 0.2F, 0.0F, 0.2F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(20, 59).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(68, 0).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(100, 59).addBox(-0.5F, -9.0F, -21.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(112, 59).addBox(3.5F, -9.0F, -21.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 69).addBox(-0.5F, -9.0F, -17.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(12, 69).addBox(3.5F, -9.0F, -17.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(66, 47).addBox(8.0F, -11.0F, -17.0F, 8.0F, 10.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(20, 34).addBox(9.0F, -12.0F, -16.0F, 1.0F, 12.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(24, 34).addBox(14.0F, -12.0F, -16.0F, 1.0F, 12.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(18, 76).addBox(8.0F, -1.0F, -18.5F, 8.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(24, 69).addBox(-2.0F, -3.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition smith() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-9.0F, -14.0F, -5.0F, 18.0F, 13.0F, 11.0F, new CubeDeformation(0.0F))
                .texOffs(58, 0).addBox(-8.0F, -1.0F, -5.0F, 16.0F, 12.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(0, 24).addBox(-7.0F, -11.0F, -6.0F, 14.0F, 20.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(30, 24).addBox(-6.0F, -14.3F, -5.4F, 2.0F, 4.0F, 11.0F, new CubeDeformation(0.0F))
                .texOffs(56, 24).addBox(4.0F, -14.3F, -5.4F, 2.0F, 4.0F, 11.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.04F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(34, 59).addBox(-4.0F, -2.0F, -4.0F, 8.0F, 2.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 72).addBox(-3.0F, -5.0F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(82, 24).addBox(-5.0F, -11.0F, -5.0F, 10.0F, 6.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(66, 59).addBox(-8.0F, -11.0F, -3.0F, 3.0F, 4.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(84, 59).addBox(5.0F, -11.0F, -3.0F, 4.0F, 4.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(64, 72).addBox(9.0F, -11.0F, -2.0F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(106, 72).addBox(12.0F, -11.0F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -14.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = head.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(0, 81).addBox(-9.0F, -1.0F, -1.0F, 16.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(36, 81).addBox(7.0F, -1.0F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(78, 72).addBox(10.0F, -1.5F, -2.0F, 1.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(46, 81).addBox(11.0F, -1.0F, -1.0F, 4.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -11.0F, -1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 45).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-9.0F, -11.0F, 0.0F, 0.0F, 0.0F, 2.25F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(100, 45).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(24, 72).addBox(-2.5F, 8.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, 0.0F, 0.0F, 0.95F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(20, 45).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(9.0F, -11.0F, 0.0F, 0.0F, 0.0F, -2.25F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(0, 59).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(44, 72).addBox(-2.5F, 8.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, 0.0F, 0.0F, -0.95F));
        PartDefinition tool = right_fore.addOrReplaceChild("tool", CubeListBuilder.create()
                .texOffs(76, 81).addBox(-10.0F, -0.5F, -0.5F, 12.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(104, 59).addBox(-13.0F, -3.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.5F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(40, 45).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(72, 45).addBox(8.0F, -7.0F, -20.0F, 7.0F, 7.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(16, 59).addBox(11.0F, -10.0F, -20.0F, 1.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(58, 81).addBox(-8.0F, -1.0F, -18.0F, 7.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(88, 72).addBox(-8.0F, -1.0F, -14.5F, 6.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition brewer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(58, 0).addBox(-7.0F, -3.0F, -5.0F, 14.0F, 14.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(0, 0).addBox(-8.0F, -17.0F, -7.0F, 16.0F, 14.0F, 13.0F, new CubeDeformation(0.0F))
                .texOffs(0, 27).addBox(-7.0F, -16.0F, 2.0F, 14.0F, 13.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(48, 57).addBox(-7.0F, -4.0F, -6.0F, 14.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(66, 27).addBox(-8.0F, -19.0F, -6.0F, 16.0F, 3.0F, 11.0F, new CubeDeformation(0.3F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.05F, 0.06F, 0.0F));
        PartDefinition thing = body.addOrReplaceChild("thing", CubeListBuilder.create()
                .texOffs(0, 57).addBox(-4.5F, -4.0F, -2.5F, 9.0F, 7.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(16, 77).addBox(-2.0F, 3.0F, -1.0F, 4.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -11.0F, -1.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition lid = thing.addOrReplaceChild("lid", CubeListBuilder.create()
                .texOffs(66, 77).addBox(-2.5F, -2.4F, -2.7F, 5.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition eye = thing.addOrReplaceChild("eye", CubeListBuilder.create()
                .texOffs(38, 77).addBox(-3.0F, -3.2F, -2.8F, 6.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition palm_r = body.addOrReplaceChild("palm_r", CubeListBuilder.create()
                .texOffs(50, 77).addBox(-1.5F, -1.0F, 0.0F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(76, 77).addBox(-1.5F, -3.0F, 0.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(80, 77).addBox(-0.5F, -3.0F, 0.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(84, 77).addBox(0.5F, -3.0F, 0.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.0F, -11.0F, -6.1F, 0.0F, 0.0F, 0.0F));
        PartDefinition palm_l = body.addOrReplaceChild("palm_l", CubeListBuilder.create()
                .texOffs(58, 77).addBox(-1.5F, -1.0F, 0.0F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(88, 77).addBox(-1.5F, -3.0F, 0.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(92, 77).addBox(-0.5F, -3.0F, 0.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(96, 77).addBox(0.5F, -3.0F, 0.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.0F, -11.0F, -6.1F, 0.0F, 0.0F, 0.0F));
        PartDefinition bubble0 = body.addOrReplaceChild("bubble0", CubeListBuilder.create()
                .texOffs(8, 84).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -4.0F, -3.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition bubble1 = body.addOrReplaceChild("bubble1", CubeListBuilder.create()
                .texOffs(12, 84).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -4.0F, -1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition bubble2 = body.addOrReplaceChild("bubble2", CubeListBuilder.create()
                .texOffs(16, 84).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(34, 27).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(32, 43).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 7.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(92, 57).addBox(-2.0F, -10.0F, -1.0F, 4.0F, 3.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -18.0F, -2.0F, 0.62F, 0.0F, 0.16F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(56, 43).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-9.0F, -14.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(72, 43).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(98, 68).addBox(-2.0F, 8.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(84, 43).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(9.0F, -14.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(100, 43).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 77).addBox(-2.0F, 8.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition tool = right_fore.addOrReplaceChild("tool", CubeListBuilder.create()
                .texOffs(26, 57).addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, 0.1F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(0, 68).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 43).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(100, 77).addBox(0.5F, -7.0F, -21.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(108, 77).addBox(4.0F, -7.0F, -21.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(116, 77).addBox(0.5F, -7.0F, -17.5F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(0, 84).addBox(4.0F, -7.0F, -17.5F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(34, 68).addBox(8.0F, -2.0F, -20.0F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(82, 68).addBox(9.5F, -6.0F, -18.5F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(30, 77).addBox(10.5F, -9.0F, -17.5F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(62, 68).addBox(-2.5F, -3.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition collector() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, -15.0F, -4.0F, 12.0F, 26.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(70, 0).addBox(-8.0F, -17.0F, -6.0F, 16.0F, 2.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.05F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(40, 0).addBox(-4.0F, -9.0F, -3.0F, 8.0F, 9.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(0, 48).addBox(-4.0F, -9.0F, -4.0F, 8.0F, 9.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(32, 34).addBox(-4.5F, -11.0F, -4.5F, 9.0F, 2.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(54, 67).addBox(-4.0F, -14.0F, -4.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 67).addBox(-1.0F, -16.0F, -4.5F, 2.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(60, 67).addBox(2.0F, -14.0F, -4.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -17.0F, -0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition scream = head.addOrReplaceChild("scream", CubeListBuilder.create()
                .texOffs(50, 48).addBox(-4.0F, -9.0F, -4.1F, 8.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(68, 34).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.0F, -13.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(80, 34).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(18, 67).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(22, 67).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(26, 67).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(88, 34).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.0F, -13.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(100, 34).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(30, 67).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(34, 67).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(38, 67).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition right_arm2 = body.addOrReplaceChild("right_arm2", CubeListBuilder.create()
                .texOffs(66, 48).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(70, 58).addBox(-1.0F, 3.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.0F, -14.0F, 1.0F, -0.25F, 0.0F, 2.35F));
        PartDefinition right_fore2 = right_arm2.addOrReplaceChild("right_fore2", CubeListBuilder.create()
                .texOffs(18, 48).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(66, 67).addBox(-1.6F, 7.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(70, 67).addBox(-0.5F, 7.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(74, 67).addBox(0.6F, 7.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(114, 67).addBox(-1.0F, 9.5F, -1.6F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, -0.3F, 0.0F, 0.75F));
        PartDefinition left_arm2 = body.addOrReplaceChild("left_arm2", CubeListBuilder.create()
                .texOffs(78, 48).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(78, 58).addBox(-1.0F, 3.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.0F, -14.0F, 1.0F, -0.25F, 0.0F, -2.35F));
        PartDefinition left_fore2 = left_arm2.addOrReplaceChild("left_fore2", CubeListBuilder.create()
                .texOffs(26, 48).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(78, 67).addBox(-1.6F, 7.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(82, 67).addBox(-0.5F, 7.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(86, 67).addBox(0.6F, 7.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(120, 67).addBox(-1.0F, 9.5F, -1.6F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, -0.3F, 0.0F, -0.75F));
        PartDefinition right_arm3 = body.addOrReplaceChild("right_arm3", CubeListBuilder.create()
                .texOffs(90, 48).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(86, 58).addBox(-1.0F, 3.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.0F, -9.0F, 1.0F, -0.5F, 0.0F, 1.05F));
        PartDefinition right_fore3 = right_arm3.addOrReplaceChild("right_fore3", CubeListBuilder.create()
                .texOffs(34, 48).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(90, 67).addBox(-1.6F, 7.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(94, 67).addBox(-0.5F, 7.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(98, 67).addBox(0.6F, 7.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 73).addBox(-1.0F, 9.5F, -1.6F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, -0.9F, 0.0F, -0.75F));
        PartDefinition left_arm3 = body.addOrReplaceChild("left_arm3", CubeListBuilder.create()
                .texOffs(102, 48).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(94, 58).addBox(-1.0F, 3.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.0F, -9.0F, 1.0F, -0.5F, 0.0F, -1.05F));
        PartDefinition left_fore3 = left_arm3.addOrReplaceChild("left_fore3", CubeListBuilder.create()
                .texOffs(42, 48).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(102, 67).addBox(-1.6F, 7.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(106, 67).addBox(-0.5F, 7.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(110, 67).addBox(0.6F, 7.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(6, 73).addBox(-1.0F, 9.5F, -1.6F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, -0.9F, 0.0F, 0.75F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(0, 58).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 34).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(46, 58).addBox(0.0F, -7.5F, -21.0F, 6.0F, 2.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(34, 58).addBox(8.0F, -6.0F, -20.0F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(6, 67).addBox(12.0F, -3.0F, -20.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(114, 58).addBox(8.0F, -4.0F, -16.0F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(108, 34).addBox(12.0F, -8.0F, -16.0F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(102, 58).addBox(-3.5F, -4.0F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(42, 67).addBox(0.5F, -2.0F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition gardener_cemetery() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition mound = root.addOrReplaceChild("mound", CubeListBuilder.create()
                .texOffs(0, 30).addBox(-14.0F, 1.0F, -9.0F, 28.0F, 10.0F, 16.0F, new CubeDeformation(0.0F))
                .texOffs(0, 56).addBox(-10.0F, -3.0F, -7.0F, 20.0F, 4.0F, 13.0F, new CubeDeformation(0.0F))
                .texOffs(68, 73).addBox(-7.0F, -6.0F, -5.0F, 14.0F, 3.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition stone = root.addOrReplaceChild("stone", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-9.0F, -27.0F, 0.0F, 18.0F, 27.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 110).addBox(-7.0F, -30.0F, 0.0F, 14.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 6.0F, -0.05F, 0.0F, 0.09F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(66, 56).addBox(-6.0F, -11.0F, -3.0F, 12.0F, 10.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(32, 89).addBox(-7.0F, -12.0F, -3.5F, 14.0F, 4.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.0F, -1.0F, 0.1F, 0.06F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -12.0F, -1.0F, 0.0F, -0.06F, 0.0F));
        PartDefinition skull = head.addOrReplaceChild("skull", CubeListBuilder.create()
                .texOffs(0, 73).addBox(-4.5F, -9.0F, -5.0F, 9.0F, 7.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(34, 101).addBox(-3.5F, -2.0F, -5.0F, 7.0F, 2.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition stalk_r = skull.addOrReplaceChild("stalk_r", CubeListBuilder.create()
                .texOffs(60, 101).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.0F, -5.5F, -4.5F, 0.0F, 0.55F, 0.0F));
        PartDefinition bud_r = stalk_r.addOrReplaceChild("bud_r", CubeListBuilder.create()
                .texOffs(108, 110).addBox(-1.0F, -1.0F, -3.0F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition bloom_r = stalk_r.addOrReplaceChild("bloom_r", CubeListBuilder.create()
                .texOffs(74, 101).addBox(-3.5F, -3.5F, -0.6F, 7.0F, 7.0F, 0.0F, new CubeDeformation(0.0F))
                .texOffs(28, 121).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition stalk_l = skull.addOrReplaceChild("stalk_l", CubeListBuilder.create()
                .texOffs(88, 101).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.0F, -5.5F, -4.5F, 0.0F, -0.55F, 0.0F));
        PartDefinition bud_l = stalk_l.addOrReplaceChild("bud_l", CubeListBuilder.create()
                .texOffs(118, 110).addBox(-1.0F, -1.0F, -3.0F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition bloom_l = stalk_l.addOrReplaceChild("bloom_l", CubeListBuilder.create()
                .texOffs(102, 101).addBox(-3.5F, -3.5F, -0.6F, 7.0F, 7.0F, 0.0F, new CubeDeformation(0.0F))
                .texOffs(36, 121).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition wreath = head.addOrReplaceChild("wreath", CubeListBuilder.create()
                .texOffs(0, 116).addBox(3.1F, -1.5F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(12, 116).addBox(2.2215F, -1.9F, 1.2038F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(24, 116).addBox(-0.0785F, -2.3F, 2.8749F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(36, 116).addBox(-2.9215F, -1.5F, 2.8749F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(48, 116).addBox(-5.2215F, -1.9F, 1.2038F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(60, 116).addBox(-6.1F, -2.3F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(72, 116).addBox(-5.2215F, -1.5F, -4.2038F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(84, 116).addBox(-2.9215F, -1.9F, -5.8749F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(96, 116).addBox(-0.0785F, -2.3F, -5.8749F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(108, 116).addBox(2.2215F, -1.5F, -4.2038F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -9.0F, 0.0F, 0.0F, 0.0F, 0.05F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 89).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.5F, -10.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(74, 89).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(120, 116).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(124, 116).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 121).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(16, 89).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.5F, -10.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(82, 89).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(4, 121).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(8, 121).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(12, 121).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(0, 101).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(36, 73).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(34, 110).addBox(0.0F, -8.3F, -21.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(46, 110).addBox(3.5F, -8.3F, -21.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(58, 110).addBox(0.0F, -8.3F, -17.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(70, 110).addBox(3.5F, -8.3F, -17.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(90, 89).addBox(9.0F, -4.0F, -19.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(100, 110).addBox(9.5F, -9.0F, -16.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(116, 101).addBox(10.8F, -10.0F, -16.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(120, 101).addBox(12.1F, -10.0F, -16.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(104, 110).addBox(13.4F, -9.0F, -16.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(82, 110).addBox(-2.5F, -2.0F, -2.0F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(44, 121).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(16, 121).addBox(-1.5F, -7.0F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition mason_cemetery() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.0F, -13.0F, -5.0F, 14.0F, 24.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(0, 34).addBox(-8.0F, -15.0F, -5.5F, 16.0F, 5.0F, 11.0F, new CubeDeformation(0.0F))
                .texOffs(90, 0).addBox(-5.0F, -9.0F, -6.0F, 10.0F, 16.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.06F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-8.0F, -13.0F, -2.5F, 16.0F, 13.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(0, 73).addBox(-7.0F, -16.0F, -2.5F, 14.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(66, 73).addBox(-5.0F, -18.0F, -2.5F, 10.0F, 2.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(0, 63).addBox(-9.0F, -1.0F, -4.0F, 18.0F, 2.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -14.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition blank = head.addOrReplaceChild("blank", CubeListBuilder.create()
                .texOffs(44, 50).addBox(-5.5F, -14.0F, -2.7F, 11.0F, 11.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition named = head.addOrReplaceChild("named", CubeListBuilder.create()
                .texOffs(66, 50).addBox(-5.5F, -14.0F, -2.75F, 11.0F, 11.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(102, 34).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.5F, -11.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(20, 50).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(50, 81).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(54, 81).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(58, 81).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(0, 50).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(8.5F, -11.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(32, 50).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(62, 81).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(66, 81).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(70, 81).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(50, 73).addBox(-0.5F, 9.0F, -0.5F, 1.0F, 1.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition tool = right_fore.addOrReplaceChild("tool", CubeListBuilder.create()
                .texOffs(52, 63).addBox(-0.5F, -0.5F, -7.0F, 1.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(38, 73).addBox(-1.5F, -2.5F, -9.0F, 3.0F, 5.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.5F, 0.0F, -0.2F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(70, 63).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(70, 34).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(96, 73).addBox(0.0F, -11.0F, -20.5F, 6.0F, 5.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(90, 81).addBox(1.0F, -12.0F, -20.5F, 4.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(74, 81).addBox(0.5F, -8.0F, -17.0F, 5.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(54, 34).addBox(9.0F, -13.0F, -17.0F, 6.0F, 13.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(24, 81).addBox(8.0F, -1.0F, -18.5F, 8.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(0, 81).addBox(-3.5F, -2.0F, -2.5F, 7.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition fletcher_cemetery() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition cage = root.addOrReplaceChild("cage", CubeListBuilder.create()
                .texOffs(32, 74).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(78, 74).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(48, 84).addBox(-5.5F, 2.0F, -6.0F, 11.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 51).addBox(-6.0F, 2.0F, -5.5F, 1.0F, 1.0F, 11.0F, new CubeDeformation(0.0F))
                .texOffs(72, 84).addBox(-5.5F, 2.0F, 5.0F, 11.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(24, 51).addBox(5.0F, 2.0F, -5.5F, 1.0F, 1.0F, 11.0F, new CubeDeformation(0.0F))
                .texOffs(96, 84).addBox(-6.5F, 14.0F, -7.0F, 13.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(64, 0).addBox(-7.0F, 14.0F, -6.5F, 1.0F, 1.0F, 13.0F, new CubeDeformation(0.0F))
                .texOffs(0, 90).addBox(-6.5F, 14.0F, 6.0F, 13.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(92, 0).addBox(6.0F, 14.0F, -6.5F, 1.0F, 1.0F, 13.0F, new CubeDeformation(0.0F))
                .texOffs(28, 90).addBox(-6.5F, 26.0F, -7.0F, 13.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 37).addBox(-7.0F, 26.0F, -6.5F, 1.0F, 1.0F, 13.0F, new CubeDeformation(0.0F))
                .texOffs(56, 90).addBox(-6.5F, 26.0F, 6.0F, 13.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(28, 37).addBox(6.0F, 26.0F, -6.5F, 1.0F, 1.0F, 13.0F, new CubeDeformation(0.0F))
                .texOffs(84, 90).addBox(-5.0F, 37.0F, -5.5F, 10.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(48, 51).addBox(-5.5F, 37.0F, -5.0F, 1.0F, 1.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(106, 90).addBox(-5.0F, 37.0F, 4.5F, 10.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(70, 51).addBox(4.5F, 37.0F, -5.0F, 1.0F, 1.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(0, 0).addBox(-6.5F, 2.0F, -6.5F, 1.0F, 36.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(4, 0).addBox(5.5F, 2.0F, -6.5F, 1.0F, 36.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(8, 0).addBox(-6.5F, 2.0F, 5.5F, 1.0F, 36.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(12, 0).addBox(5.5F, 2.0F, 5.5F, 1.0F, 36.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(16, 0).addBox(-0.5F, 2.0F, 5.7F, 1.0F, 36.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(20, 0).addBox(-6.7F, 2.0F, -0.5F, 1.0F, 36.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(24, 0).addBox(5.7F, 2.0F, -0.5F, 1.0F, 36.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 63).addBox(-5.0F, 38.0F, -5.0F, 10.0F, 1.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -19.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition body = cage.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(28, 0).addBox(-1.0F, -18.0F, 1.0F, 2.0F, 18.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(36, 0).addBox(-4.0F, -18.0F, -2.5F, 8.0F, 9.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(40, 63).addBox(-4.0F, -5.0F, -2.5F, 8.0F, 6.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(0, 84).addBox(-3.5F, 1.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(8, 84).addBox(1.5F, 1.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 34.0F, 0.0F, 0.12F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(88, 37).addBox(-3.5F, -8.0F, -4.0F, 7.0F, 6.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(66, 63).addBox(-4.0F, -10.0F, -4.5F, 8.0F, 3.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -18.0F, -0.5F, 0.1F, 0.0F, 0.0F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(102, 74).addBox(-2.5F, 0.0F, -5.0F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 1.0F, 0.1F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(114, 63).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -16.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(98, 63).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(16, 84).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(20, 84).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(24, 84).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(0, 74).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -16.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(106, 63).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(28, 84).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(32, 84).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(36, 84).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(36, 74).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(56, 37).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(8, 74).addBox(9.0F, -5.0F, -19.0F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(74, 74).addBox(9.5F, -12.0F, -18.5F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(28, 74).addBox(12.0F, -14.0F, -18.0F, 1.0F, 9.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(122, 74).addBox(10.5F, -11.0F, -16.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(70, 74).addBox(12.5F, -13.0F, -15.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(0, 92).addBox(-4.0F, -1.0F, -0.5F, 9.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(40, 84).addBox(3.0F, -1.5F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition painter_cemetery() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.0F, -13.0F, -5.0F, 14.0F, 24.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(48, 0).addBox(-8.0F, -15.0F, -6.0F, 16.0F, 12.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.05F, 0.06F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 34).addBox(-5.0F, -13.0F, -4.0F, 10.0F, 13.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(82, 34).addBox(-6.0F, -14.0F, -5.0F, 12.0F, 3.0F, 11.0F, new CubeDeformation(0.0F))
                .texOffs(38, 34).addBox(-6.0F, -11.0F, -5.0F, 1.0F, 12.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(60, 34).addBox(5.0F, -11.0F, -5.0F, 1.0F, 12.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -14.0F, -0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition eyes = head.addOrReplaceChild("eyes", CubeListBuilder.create()
                .texOffs(100, 56).addBox(-4.0F, -11.0F, -4.2F, 8.0F, 11.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition mask = head.addOrReplaceChild("mask", CubeListBuilder.create()
                .texOffs(32, 56).addBox(-4.0F, 0.0F, -1.0F, 8.0F, 11.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(42, 81).addBox(-1.0F, 4.0F, -2.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -10.5F, -4.6F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(50, 56).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.5F, -11.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(116, 56).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(98, 70).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(102, 70).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(106, 70).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(66, 56).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.5F, -11.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(0, 70).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(110, 70).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(114, 70).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(118, 70).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition tool = right_fore.addOrReplaceChild("tool", CubeListBuilder.create()
                .texOffs(8, 70).addBox(-0.5F, -0.5F, -7.0F, 1.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(12, 81).addBox(-1.0F, -1.0F, -9.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, 0.2F, 0.0F, 0.2F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(28, 70).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 56).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(84, 70).addBox(0.0F, -11.0F, -21.0F, 6.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 81).addBox(1.5F, -9.5F, -17.0F, 5.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(82, 56).addBox(8.0F, -12.0F, -17.0F, 8.0F, 11.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(20, 81).addBox(8.0F, -1.0F, -18.5F, 8.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(62, 70).addBox(-2.5F, -1.0F, -3.0F, 5.0F, 1.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition smith_cemetery() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(40, 0).addBox(-8.0F, -23.0F, 4.0F, 16.0F, 34.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 0).addBox(-9.0F, -20.0F, -4.0F, 1.0F, 31.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(46, 40).addBox(-7.0F, -27.0F, -4.0F, 1.0F, 7.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(28, 74).addBox(-9.0F, -21.0F, -4.0F, 3.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(20, 0).addBox(8.0F, -20.0F, -4.0F, 1.0F, 31.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(66, 40).addBox(6.0F, -27.0F, -4.0F, 1.0F, 7.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(52, 74).addBox(6.0F, -21.0F, -4.0F, 3.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(76, 74).addBox(-7.0F, -28.0F, -4.0F, 14.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(74, 95).addBox(-7.0F, -27.0F, 4.0F, 14.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 40).addBox(-8.0F, -2.0F, -3.0F, 16.0F, 13.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 1.0F, -0.04F, 0.0F, 0.0F));
        PartDefinition inside = body.addOrReplaceChild("inside", CubeListBuilder.create()
                .texOffs(86, 40).addBox(-1.0F, -12.0F, 2.0F, 2.0F, 13.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(92, 40).addBox(-5.0F, -11.0F, -2.0F, 10.0F, 9.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(34, 95).addBox(-3.0F, -9.0F, -1.0F, 6.0F, 5.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = inside.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(32, 60).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(52, 95).addBox(-3.0F, 0.0F, -4.0F, 6.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 1.0F, 0.1F, 0.0F, 0.0F));
        PartDefinition lid = body.addOrReplaceChild("lid", CubeListBuilder.create()
                .texOffs(74, 0).addBox(-18.0F, -20.0F, -1.0F, 18.0F, 26.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(76, 85).addBox(-16.0F, -28.0F, -1.0F, 14.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(62, 60).addBox(-10.0F, -16.0F, -1.6F, 2.0F, 12.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(12, 104).addBox(-12.0F, -13.0F, -1.6F, 6.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(26, 104).addBox(-16.0F, -18.0F, -3.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(32, 104).addBox(-3.0F, -18.0F, -3.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(38, 104).addBox(-16.0F, 3.0F, -3.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(44, 104).addBox(-3.0F, 3.0F, -3.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(50, 104).addBox(-14.0F, -26.0F, -3.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(56, 104).addBox(-5.0F, -26.0F, -3.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(9.0F, 0.0F, -5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(84, 60).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 85).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-9.5F, -15.0F, 0.0F, -0.45F, 0.0F, 0.35F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(68, 60).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 10.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(104, 95).addBox(-1.5F, 8.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, -1.15F, 0.0F, -0.25F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(96, 60).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(20, 85).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(9.5F, -15.0F, 0.0F, -0.45F, 0.0F, -0.35F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(76, 60).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 10.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(116, 95).addBox(-1.5F, 8.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, -1.15F, 0.0F, 0.25F));
        PartDefinition tool = right_fore.addOrReplaceChild("tool", CubeListBuilder.create()
                .texOffs(40, 85).addBox(-0.5F, -0.5F, -7.0F, 1.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(60, 85).addBox(-2.0F, -3.0F, -10.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.5F, 0.0F, -0.2F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(0, 95).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 60).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 74).addBox(8.0F, -4.0F, -20.0F, 7.0F, 4.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(0, 104).addBox(9.0F, -7.0F, -18.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(4, 104).addBox(11.5F, -7.0F, -16.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(8, 104).addBox(13.0F, -7.0F, -18.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(62, 104).addBox(-3.0F, -1.0F, -0.5F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition brewer_cemetery() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.0F, -13.0F, -5.0F, 14.0F, 24.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(48, 0).addBox(-8.0F, -16.0F, -6.0F, 16.0F, 7.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.08F, 0.06F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 34).addBox(-4.5F, -9.0F, -4.0F, 9.0F, 9.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(0, 52).addBox(-8.0F, -10.0F, -8.0F, 16.0F, 1.0F, 16.0F, new CubeDeformation(0.0F))
                .texOffs(64, 52).addBox(-4.5F, -16.0F, -4.5F, 9.0F, 6.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -15.0F, -1.0F, 0.05F, -0.05F, 0.0F));
        PartDefinition beak = head.addOrReplaceChild("beak", CubeListBuilder.create()
                .texOffs(0, 105).addBox(-2.0F, -1.5F, -6.0F, 4.0F, 2.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(20, 105).addBox(-1.5F, -1.0F, -11.0F, 3.0F, 2.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(114, 105).addBox(-1.0F, 0.0F, -14.0F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(72, 69).addBox(-1.8F, 0.5F, -11.0F, 0.0F, 1.0F, 11.0F, new CubeDeformation(0.0F))
                .texOffs(94, 69).addBox(1.8F, 0.5F, -11.0F, 0.0F, 1.0F, 11.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(12, 83).addBox(-1.8F, 0.0F, -10.0F, 3.0F, 1.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(38, 83).addBox(-1.7F, -1.0F, -10.0F, 0.0F, 1.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(58, 83).addBox(1.1F, -1.0F, -10.0F, 0.0F, 1.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition tongue = jaw.addOrReplaceChild("tongue", CubeListBuilder.create()
                .texOffs(98, 83).addBox(-0.8F, -0.4F, -9.0F, 1.0F, 1.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -0.6F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(32, 69).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.5F, -12.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(116, 69).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(124, 105).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 113).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(4, 113).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(52, 69).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.5F, -12.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(0, 83).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(8, 113).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(12, 113).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(16, 113).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition tool = right_fore.addOrReplaceChild("tool", CubeListBuilder.create()
                .texOffs(0, 95).addBox(-0.5F, -0.5F, -7.0F, 1.0F, 1.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, 0.1F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(20, 95).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 69).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(36, 105).addBox(0.0F, -9.0F, -21.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(20, 113).addBox(0.5F, -10.0F, -20.5F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(48, 105).addBox(3.5F, -9.0F, -21.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(28, 113).addBox(4.0F, -10.0F, -20.5F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(60, 105).addBox(0.0F, -9.0F, -17.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(36, 113).addBox(0.5F, -10.0F, -17.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(72, 105).addBox(3.5F, -9.0F, -17.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(44, 113).addBox(4.0F, -10.0F, -17.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(36, 34).addBox(8.0F, -11.0F, -20.0F, 8.0F, 10.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(54, 95).addBox(8.0F, -12.0F, -20.0F, 8.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(86, 95).addBox(8.0F, -1.0F, -20.0F, 8.0F, 1.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(84, 105).addBox(-3.0F, -2.0F, -2.0F, 6.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition jarred = counter.addOrReplaceChild("jarred", CubeListBuilder.create()
                .texOffs(78, 83).addBox(-2.5F, -3.5F, -2.5F, 5.0F, 6.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(12.0F, -5.0F, -16.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition awake = jarred.addOrReplaceChild("awake", CubeListBuilder.create()
                .texOffs(104, 105).addBox(-2.5F, -3.5F, -2.65F, 5.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition collector_cemetery() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, -11.0F, -4.0F, 12.0F, 22.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(64, 30).addBox(-7.0F, -12.0F, -4.5F, 14.0F, 5.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.3F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 50).addBox(-3.5F, -6.0F, -4.0F, 7.0F, 7.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(0, 64).addBox(-4.5F, -7.0F, -6.0F, 9.0F, 2.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(50, 87).addBox(-3.5F, -9.0F, -3.0F, 7.0F, 2.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -11.0F, -3.0F, 0.55F, 0.0F, 0.1F));
        PartDefinition sack = root.addOrReplaceChild("sack", CubeListBuilder.create()
                .texOffs(40, 0).addBox(-11.0F, -12.0F, -4.0F, 22.0F, 20.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(0, 76).addBox(-9.0F, -15.0F, -3.0F, 18.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(60, 50).addBox(-9.0F, 8.0F, -3.0F, 18.0F, 5.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 30).addBox(-12.5F, -8.0F, -2.0F, 25.0F, 13.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(76, 87).addBox(-2.0F, -18.0F, -1.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(92, 87).addBox(-3.0F, -16.0F, -2.0F, 6.0F, 1.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition shut = sack.addOrReplaceChild("shut", CubeListBuilder.create()
                .texOffs(52, 76).addBox(-9.0F, -12.0F, -4.2F, 18.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition agape = sack.addOrReplaceChild("agape", CubeListBuilder.create()
                .texOffs(88, 76).addBox(-9.0F, -12.0F, -4.3F, 18.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(38, 64).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.5F, -9.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(54, 64).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(54, 96).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(58, 96).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(62, 96).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(66, 64).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.5F, -9.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(82, 64).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(66, 96).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(70, 96).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(74, 96).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(0, 87).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(28, 50).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 96).addBox(0.0F, -8.0F, -21.0F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(20, 96).addBox(-0.5F, -8.6F, -21.5F, 6.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(106, 96).addBox(-0.5F, -9.6F, -21.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(110, 96).addBox(2.0F, -9.6F, -21.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(114, 96).addBox(4.5F, -9.6F, -21.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(34, 87).addBox(9.0F, -5.0F, -19.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(90, 96).addBox(10.0F, -7.0F, -18.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(104, 0).addBox(14.0F, -22.0F, -14.0F, 1.0F, 22.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(44, 96).addBox(12.5F, -26.0F, -14.0F, 4.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(78, 96).addBox(-3.0F, -1.0F, -1.5F, 3.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(98, 96).addBox(0.5F, -1.0F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition gardener_garden() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition pot = root.addOrReplaceChild("pot", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -13.0F, -7.0F, 16.0F, 13.0F, 14.0F, new CubeDeformation(0.0F))
                .texOffs(60, 0).addBox(-9.0F, -16.0F, -8.0F, 18.0F, 4.0F, 16.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 24.0F, 1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 45).addBox(-1.5F, -13.0F, -1.5F, 3.0F, 14.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(68, 104).addBox(-9.0F, -3.0F, -3.0F, 8.0F, 1.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(94, 104).addBox(1.0F, -3.0F, -3.0F, 8.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.0F, 1.0F, 0.1F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -13.0F, 3.0F, 0.05F, 0.0F, 0.0F));
        PartDefinition lobe_t = head.addOrReplaceChild("lobe_t", CubeListBuilder.create()
                .texOffs(0, 27).addBox(-8.0F, -4.0F, -14.0F, 16.0F, 4.0F, 14.0F, new CubeDeformation(0.0F))
                .texOffs(0, 78).addBox(-7.0F, -6.0F, -12.0F, 14.0F, 2.0F, 11.0F, new CubeDeformation(0.0F))
                .texOffs(28, 119).addBox(-8.0F, 0.0F, -14.2F, 16.0F, 4.0F, 0.0F, new CubeDeformation(0.0F))
                .texOffs(76, 45).addBox(-8.2F, 0.0F, -13.0F, 0.0F, 4.0F, 12.0F, new CubeDeformation(0.0F))
                .texOffs(100, 45).addBox(8.2F, 0.0F, -13.0F, 0.0F, 4.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 2.0F, -0.1F, 0.0F, 0.0F));
        PartDefinition lobe_b = head.addOrReplaceChild("lobe_b", CubeListBuilder.create()
                .texOffs(60, 27).addBox(-8.0F, 0.0F, -14.0F, 16.0F, 4.0F, 14.0F, new CubeDeformation(0.0F))
                .texOffs(50, 78).addBox(-7.0F, 4.0F, -12.0F, 14.0F, 2.0F, 11.0F, new CubeDeformation(0.0F))
                .texOffs(60, 119).addBox(-8.0F, -4.0F, -14.2F, 16.0F, 4.0F, 0.0F, new CubeDeformation(0.0F))
                .texOffs(0, 62).addBox(-8.2F, -4.0F, -13.0F, 0.0F, 4.0F, 12.0F, new CubeDeformation(0.0F))
                .texOffs(24, 62).addBox(8.2F, -4.0F, -13.0F, 0.0F, 4.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 2.0F, 0.1F, 0.0F, 0.0F));
        PartDefinition hat = lobe_t.addOrReplaceChild("hat", CubeListBuilder.create()
                .texOffs(12, 45).addBox(-8.0F, -1.0F, -8.0F, 16.0F, 1.0F, 16.0F, new CubeDeformation(0.0F))
                .texOffs(0, 91).addBox(-4.5F, -5.0F, -4.5F, 9.0F, 4.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -6.0F, -7.0F, 0.0F, 0.0F, 0.1F));
        PartDefinition left_in = lobe_b.addOrReplaceChild("left_in", CubeListBuilder.create()
                .texOffs(58, 104).addBox(-1.5F, -5.0F, -1.0F, 3.0F, 5.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(92, 119).addBox(-1.5F, -7.0F, -1.0F, 3.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(106, 119).addBox(-1.5F, -9.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(110, 119).addBox(-0.5F, -9.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(114, 119).addBox(0.5F, -9.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0F, 0.0F, -6.0F, 0.0F, 0.0F, 0.12F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(100, 91).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -6.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(36, 91).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(0, 113).addBox(-1.5F, 8.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(24, 113).addBox(-3.0F, 8.0F, -2.5F, 6.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(108, 91).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -6.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(44, 91).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(12, 113).addBox(-1.5F, 8.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(46, 113).addBox(-3.0F, 8.0F, -2.5F, 6.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(0, 104).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(48, 62).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(68, 113).addBox(0.0F, -8.3F, -21.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(80, 113).addBox(3.5F, -8.3F, -21.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(92, 113).addBox(0.0F, -8.3F, -17.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(104, 113).addBox(3.5F, -8.3F, -17.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(52, 91).addBox(8.5F, -4.0F, -20.0F, 7.0F, 4.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(0, 119).addBox(-2.5F, -2.0F, -2.0F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(118, 119).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition potted = counter.addOrReplaceChild("potted", CubeListBuilder.create()
                .texOffs(80, 91).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 6.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(34, 104).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 2.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(102, 119).addBox(-0.5F, -10.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 125).addBox(-2.0F, -10.0F, -0.5F, 4.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(12.0F, -4.0F, -16.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition awake = potted.addOrReplaceChild("awake", CubeListBuilder.create()
                .texOffs(18, 119).addBox(-2.5F, -6.0F, -2.65F, 5.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition mason_garden() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition well = root.addOrReplaceChild("well", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-10.0F, -20.0F, -9.0F, 20.0F, 20.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(46, 32).addBox(-10.0F, -20.0F, 6.0F, 20.0F, 20.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 0).addBox(-10.0F, -20.0F, -6.0F, 3.0F, 20.0F, 12.0F, new CubeDeformation(0.0F))
                .texOffs(30, 0).addBox(7.0F, -20.0F, -6.0F, 3.0F, 20.0F, 12.0F, new CubeDeformation(0.0F))
                .texOffs(60, 0).addBox(-9.5F, -42.0F, -1.0F, 2.0F, 22.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(68, 0).addBox(7.5F, -42.0F, -1.0F, 2.0F, 22.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(16, 104).addBox(-8.0F, -40.0F, -0.5F, 16.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 72).addBox(-7.0F, -17.0F, -6.0F, 14.0F, 0.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 24.0F, 2.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition roof_f = well.addOrReplaceChild("roof_f", CubeListBuilder.create()
                .texOffs(0, 84).addBox(-11.0F, 0.0F, -10.0F, 22.0F, 1.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -46.0F, 0.0F, 0.62F, 0.0F, 0.0F));
        PartDefinition roof_b = well.addOrReplaceChild("roof_b", CubeListBuilder.create()
                .texOffs(64, 84).addBox(-11.0F, 0.0F, 0.0F, 22.0F, 1.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -46.0F, 0.0F, -0.62F, 0.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(68, 55).addBox(-4.0F, -1.0F, -2.0F, 8.0F, 9.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 12.0F, 2.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(92, 32).addBox(-4.0F, -9.0F, -4.0F, 8.0F, 9.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(52, 72).addBox(-4.6F, -10.0F, -4.0F, 9.0F, 3.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(76, 0).addBox(-5.0F, -9.0F, -4.4F, 2.0F, 15.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(98, 0).addBox(3.0F, -9.0F, -4.4F, 2.0F, 15.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(0, 55).addBox(-4.0F, -9.0F, 3.6F, 8.0F, 15.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition fringe = head.addOrReplaceChild("fringe", CubeListBuilder.create()
                .texOffs(88, 72).addBox(-3.0F, 0.0F, 0.0F, 6.0F, 12.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -9.0F, -4.4F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(20, 55).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 15.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.0F, 9.0F, -4.0F, -2.55F, 0.0F, -0.1F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(92, 55).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(90, 95).addBox(-1.5F, 9.0F, -1.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(100, 95).addBox(-1.9F, 12.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(104, 95).addBox(-0.9F, 12.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(108, 95).addBox(0.1F, 12.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(112, 95).addBox(1.1F, 12.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 14.0F, 0.0F, 2.05F, 0.0F, 0.0F));
        PartDefinition left_arm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(28, 55).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 15.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.0F, 9.0F, -4.0F, -2.55F, 0.0F, 0.1F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(100, 55).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(116, 95).addBox(-1.5F, 9.0F, -1.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(0, 104).addBox(-1.9F, 12.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(4, 104).addBox(-0.9F, 12.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(8, 104).addBox(0.1F, 12.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(12, 104).addBox(1.1F, 12.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 14.0F, 0.0F, 2.05F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(0, 95).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(36, 55).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(54, 95).addBox(0.0F, -9.0F, -21.0F, 6.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(72, 95).addBox(0.5F, -9.0F, -17.5F, 6.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(100, 72).addBox(9.0F, -6.0F, -19.0F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(34, 95).addBox(-3.0F, -3.0F, -2.0F, 6.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition fletcher_garden() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2.0F, -20.0F, -2.0F, 4.0F, 22.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(32, 26).addBox(-3.0F, -21.0F, -2.5F, 6.0F, 8.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(74, 26).addBox(-3.5F, -17.0F, -3.0F, 7.0F, 5.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 1.0F, 0.16F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(38, 0).addBox(-4.0F, 0.0F, -1.0F, 8.0F, 12.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(16, 0).addBox(-5.0F, -9.0F, 2.0F, 10.0F, 20.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 1.0F, 0.5F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(82, 40).addBox(-4.0F, -6.0F, -3.0F, 8.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(0, 51).addBox(-3.0F, -4.0F, -3.5F, 6.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(34, 51).addBox(-1.5F, -2.0F, -3.5F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(100, 26).addBox(-7.5F, -9.0F, -3.5F, 5.0F, 6.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(0, 40).addBox(2.5F, -9.0F, -3.5F, 5.0F, 6.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -21.0F, 0.0F, -0.12F, 0.0F, 0.0F));
        PartDefinition feel_r = head.addOrReplaceChild("feel_r", CubeListBuilder.create()
                .texOffs(62, 26).addBox(-0.5F, -11.0F, -0.5F, 1.0F, 11.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.5F, -6.0F, -2.5F, 0.5F, 0.0F, -0.35F));
        PartDefinition fang_r = head.addOrReplaceChild("fang_r", CubeListBuilder.create()
                .texOffs(80, 51).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.8F, 0.6F, -2.5F, 0.0F, 0.0F, 0.1F));
        PartDefinition feel_l = head.addOrReplaceChild("feel_l", CubeListBuilder.create()
                .texOffs(66, 26).addBox(-0.5F, -11.0F, -0.5F, 1.0F, 11.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.5F, -6.0F, -2.5F, 0.5F, 0.0F, 0.35F));
        PartDefinition fang_l = head.addOrReplaceChild("fang_l", CubeListBuilder.create()
                .texOffs(84, 51).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.8F, 0.6F, -2.5F, 0.0F, 0.0F, -0.1F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(68, 0).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 14.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.5F, -18.0F, -1.0F, -1.15F, 0.25F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(76, 0).addBox(-1.0F, 0.0F, -1.5F, 2.0F, 13.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(54, 26).addBox(0.0F, 1.0F, 1.5F, 0.0F, 11.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 2.65F, 0.0F, 0.0F));
        PartDefinition right_hook = right_fore.addOrReplaceChild("right_hook", CubeListBuilder.create()
                .texOffs(22, 51).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, -0.5F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(86, 0).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 14.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.5F, -18.0F, -1.0F, -1.15F, -0.25F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(94, 0).addBox(-1.0F, 0.0F, -1.5F, 2.0F, 13.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(58, 26).addBox(0.0F, 1.0F, 1.5F, 0.0F, 11.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 2.65F, 0.0F, 0.0F));
        PartDefinition left_hook = left_fore.addOrReplaceChild("left_hook", CubeListBuilder.create()
                .texOffs(26, 51).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, -0.5F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(44, 40).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 26).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(20, 40).addBox(9.0F, -5.0F, -19.0F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(78, 40).addBox(9.5F, -13.0F, -18.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(48, 51).addBox(9.0F, -16.0F, -19.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(70, 26).addBox(12.0F, -16.0F, -18.0F, 1.0F, 11.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(56, 51).addBox(11.5F, -19.0F, -18.5F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(30, 51).addBox(10.5F, -12.0F, -16.0F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(64, 51).addBox(10.0F, -15.0F, -16.5F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(40, 40).addBox(12.5F, -14.0F, -15.5F, 1.0F, 9.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(72, 51).addBox(12.0F, -17.0F, -16.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(96, 51).addBox(-4.0F, -1.0F, -0.5F, 9.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(88, 51).addBox(3.0F, -1.5F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition painter_garden() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(72, 0).addBox(-4.0F, -11.0F, -3.0F, 8.0F, 20.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(0, 30).addBox(-6.0F, -14.0F, -5.0F, 12.0F, 6.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.06F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(42, 30).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(0, 56).addBox(-5.0F, -9.0F, -3.0F, 10.0F, 3.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -13.0F, -1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition feel_r = head.addOrReplaceChild("feel_r", CubeListBuilder.create()
                .texOffs(20, 45).addBox(-3.5F, -10.0F, 0.0F, 7.0F, 10.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.5F, -8.0F, -2.0F, 0.25F, 0.0F, -0.55F));
        PartDefinition feel_l = head.addOrReplaceChild("feel_l", CubeListBuilder.create()
                .texOffs(34, 45).addBox(-3.5F, -10.0F, 0.0F, 7.0F, 10.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.5F, -8.0F, -2.0F, 0.25F, 0.0F, 0.55F));
        PartDefinition wing_r = body.addOrReplaceChild("wing_r", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-18.0F, -7.0F, 0.0F, 18.0F, 30.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.0F, -14.0F, 4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition spot_r = wing_r.addOrReplaceChild("spot_r", CubeListBuilder.create()
                .texOffs(66, 56).addBox(-4.0F, -4.0F, 0.0F, 8.0F, 8.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-11.0F, 5.0F, -0.15F, 0.0F, 0.0F, 0.0F));
        PartDefinition wing_l = body.addOrReplaceChild("wing_l", CubeListBuilder.create()
                .texOffs(36, 0).addBox(0.0F, -7.0F, 0.0F, 18.0F, 30.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.0F, -14.0F, 4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition spot_l = wing_l.addOrReplaceChild("spot_l", CubeListBuilder.create()
                .texOffs(82, 56).addBox(-4.0F, -4.0F, 0.0F, 8.0F, 8.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(11.0F, 5.0F, -0.15F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(104, 30).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -10.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(116, 30).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(48, 65).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(52, 65).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(56, 65).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(0, 45).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -10.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(12, 45).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(60, 65).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(64, 65).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(68, 65).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition tool = right_fore.addOrReplaceChild("tool", CubeListBuilder.create()
                .texOffs(48, 45).addBox(-0.5F, -0.5F, -7.0F, 1.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(72, 65).addBox(-1.0F, -1.0F, -9.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, 0.2F, 0.0F, 0.2F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(32, 56).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(72, 30).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 65).addBox(-0.5F, -8.0F, -21.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(12, 65).addBox(3.5F, -8.0F, -21.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(24, 65).addBox(-0.5F, -8.0F, -17.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(36, 65).addBox(3.5F, -8.0F, -17.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(68, 45).addBox(8.0F, -2.0F, -20.0F, 8.0F, 2.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(98, 56).addBox(-2.5F, -1.0F, -3.0F, 5.0F, 1.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition smith_garden() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -13.0F, -6.0F, 16.0F, 15.0F, 12.0F, new CubeDeformation(0.0F))
                .texOffs(0, 27).addBox(-7.0F, 2.0F, -5.0F, 14.0F, 5.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(0, 42).addBox(-5.0F, -15.0F, -5.0F, 10.0F, 3.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(96, 77).addBox(-7.0F, -11.0F, -7.5F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(106, 77).addBox(4.0F, -5.0F, -7.5F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(116, 77).addBox(-4.0F, -3.0F, -7.5F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(0, 86).addBox(6.0F, -9.0F, -7.5F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(10, 86).addBox(-6.0F, -7.5F, -7.5F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.04F, 0.0F, 0.0F));
        PartDefinition leg_r0 = body.addOrReplaceChild("leg_r0", CubeListBuilder.create()
                .texOffs(86, 55).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, 6.0F, -3.0F, 0.0F, 0.0F, 1.05F));
        PartDefinition leg_r0b = leg_r0.addOrReplaceChild("leg_r0b", CubeListBuilder.create()
                .texOffs(80, 67).addBox(-0.5F, -1.0F, -0.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, -1.15F));
        PartDefinition leg_r1 = body.addOrReplaceChild("leg_r1", CubeListBuilder.create()
                .texOffs(94, 55).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, 6.0F, 0.0F, 0.0F, 0.0F, 1.05F));
        PartDefinition leg_r1b = leg_r1.addOrReplaceChild("leg_r1b", CubeListBuilder.create()
                .texOffs(84, 67).addBox(-0.5F, -1.0F, -0.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, -1.15F));
        PartDefinition leg_r2 = body.addOrReplaceChild("leg_r2", CubeListBuilder.create()
                .texOffs(102, 55).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, 6.0F, 3.0F, 0.0F, 0.0F, 1.05F));
        PartDefinition leg_r2b = leg_r2.addOrReplaceChild("leg_r2b", CubeListBuilder.create()
                .texOffs(88, 67).addBox(-0.5F, -1.0F, -0.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, -1.15F));
        PartDefinition leg_l0 = body.addOrReplaceChild("leg_l0", CubeListBuilder.create()
                .texOffs(110, 55).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, 6.0F, -3.0F, 0.0F, 0.0F, -1.05F));
        PartDefinition leg_l0b = leg_l0.addOrReplaceChild("leg_l0b", CubeListBuilder.create()
                .texOffs(92, 67).addBox(-0.5F, -1.0F, -0.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 1.15F));
        PartDefinition leg_l1 = body.addOrReplaceChild("leg_l1", CubeListBuilder.create()
                .texOffs(118, 55).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, 6.0F, 0.0F, 0.0F, 0.0F, -1.05F));
        PartDefinition leg_l1b = leg_l1.addOrReplaceChild("leg_l1b", CubeListBuilder.create()
                .texOffs(96, 67).addBox(-0.5F, -1.0F, -0.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 1.15F));
        PartDefinition leg_l2 = body.addOrReplaceChild("leg_l2", CubeListBuilder.create()
                .texOffs(0, 67).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, 6.0F, 3.0F, 0.0F, 0.0F, -1.05F));
        PartDefinition leg_l2b = leg_l2.addOrReplaceChild("leg_l2b", CubeListBuilder.create()
                .texOffs(100, 67).addBox(-0.5F, -1.0F, -0.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 1.15F));
        PartDefinition face = body.addOrReplaceChild("face", CubeListBuilder.create()
                .texOffs(40, 42).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 6.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(42, 86).addBox(-3.0F, -1.0F, -5.0F, 6.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -13.0F, -1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition stalk_r = face.addOrReplaceChild("stalk_r", CubeListBuilder.create()
                .texOffs(104, 67).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(72, 77).addBox(-1.5F, -11.0F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.2F, -4.0F, -2.0F, 0.0F, 0.0F, -0.16F));
        PartDefinition whisk_r = face.addOrReplaceChild("whisk_r", CubeListBuilder.create()
                .texOffs(98, 42).addBox(-0.5F, -12.0F, 0.0F, 1.0F, 12.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.2F, -3.0F, -4.0F, 0.9F, 0.0F, -0.6F));
        PartDefinition stalk_l = face.addOrReplaceChild("stalk_l", CubeListBuilder.create()
                .texOffs(108, 67).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(84, 77).addBox(-1.5F, -11.0F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.2F, -4.0F, -2.0F, 0.0F, 0.0F, 0.16F));
        PartDefinition whisk_l = face.addOrReplaceChild("whisk_l", CubeListBuilder.create()
                .texOffs(100, 42).addBox(-0.5F, -12.0F, 0.0F, 1.0F, 12.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.2F, -3.0F, -4.0F, 0.9F, 0.0F, 0.6F));
        PartDefinition helm = body.addOrReplaceChild("helm", CubeListBuilder.create()
                .texOffs(56, 0).addBox(-5.0F, -10.0F, -5.0F, 10.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(48, 27).addBox(-1.0F, -13.0F, -5.0F, 2.0F, 4.0F, 11.0F, new CubeDeformation(0.0F))
                .texOffs(20, 86).addBox(2.5F, -7.0F, -6.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -14.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(38, 55).addBox(-3.0F, -3.0F, -3.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.3F))
                .texOffs(102, 42).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-9.0F, -10.0F, 0.0F, -0.7F, 0.0F, 0.2F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(8, 67).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 55).addBox(-3.5F, 5.0F, -3.0F, 7.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(20, 67).addBox(-3.5F, 10.0F, -3.0F, 2.0F, 6.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, -1.05F, 0.0F, -0.25F));
        PartDefinition nip_right = right_fore.addOrReplaceChild("nip_right", CubeListBuilder.create()
                .texOffs(32, 67).addBox(0.0F, 0.0F, -3.0F, 2.0F, 6.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.0F, 10.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(62, 55).addBox(-3.0F, -3.0F, -3.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.3F))
                .texOffs(26, 55).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(9.0F, -10.0F, 0.0F, -0.7F, 0.0F, -0.2F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(44, 67).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 77).addBox(-2.5F, 5.0F, -2.0F, 5.0F, 5.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(52, 77).addBox(-2.5F, 9.0F, -2.0F, 2.0F, 5.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, -1.05F, 0.0F, 0.25F));
        PartDefinition nip_left = left_fore.addOrReplaceChild("nip_left", CubeListBuilder.create()
                .texOffs(62, 77).addBox(0.0F, 0.0F, -2.0F, 2.0F, 5.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.0F, 9.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(18, 77).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(74, 27).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(56, 67).addBox(0.0F, -5.0F, -21.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(70, 42).addBox(8.0F, -6.0F, -20.0F, 7.0F, 6.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(30, 86).addBox(10.0F, -8.0F, -18.0F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(56, 86).addBox(-3.0F, -1.0F, -1.0F, 7.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition brewer_garden() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.0F, -13.0F, -5.0F, 14.0F, 24.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(0, 52).addBox(-8.0F, -14.0F, -5.5F, 16.0F, 4.0F, 11.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.05F, 0.05F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 34).addBox(-4.5F, -10.0F, -4.0F, 9.0F, 10.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(40, 92).addBox(-3.5F, -11.0F, -3.0F, 7.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(34, 34).addBox(-8.0F, -12.0F, -8.0F, 16.0F, 1.0F, 16.0F, new CubeDeformation(0.0F))
                .texOffs(86, 52).addBox(-4.5F, -16.0F, -4.5F, 9.0F, 4.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -14.0F, -0.5F, 0.02F, 0.0F, 0.0F));
        PartDefinition cells = head.addOrReplaceChild("cells", CubeListBuilder.create()
                .texOffs(28, 80).addBox(-4.5F, -10.0F, -4.15F, 9.0F, 10.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition veil = head.addOrReplaceChild("veil", CubeListBuilder.create()
                .texOffs(0, 80).addBox(-7.0F, 0.0F, 0.0F, 14.0F, 12.0F, 0.0F, new CubeDeformation(0.0F))
                .texOffs(48, 0).addBox(-7.0F, 0.0F, 0.0F, 0.0F, 12.0F, 13.0F, new CubeDeformation(0.0F))
                .texOffs(74, 0).addBox(7.0F, 0.0F, 0.0F, 0.0F, 12.0F, 13.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -11.0F, -7.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 67).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.0F, -11.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(20, 67).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(0, 92).addBox(-2.5F, 8.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(36, 67).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(8.0F, -11.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(56, 67).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(20, 92).addBox(-2.5F, 8.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition tool = right_fore.addOrReplaceChild("tool", CubeListBuilder.create()
                .texOffs(46, 80).addBox(-2.0F, -2.0F, -7.0F, 4.0F, 4.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(12, 100).addBox(-1.0F, -1.0F, -10.0F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, 0.1F, 0.0F, 0.0F));
        PartDefinition bee0 = body.addOrReplaceChild("bee0", CubeListBuilder.create()
                .texOffs(22, 100).addBox(-1.0F, -1.0F, -1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(74, 100).addBox(-2.0F, -1.3F, -0.5F, 4.0F, 0.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(8.0F, -10.0F, -7.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition bee1 = body.addOrReplaceChild("bee1", CubeListBuilder.create()
                .texOffs(32, 100).addBox(-1.0F, -1.0F, -1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(86, 100).addBox(-2.0F, -1.3F, -0.5F, 4.0F, 0.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.0F, -4.0F, -8.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition bee2 = body.addOrReplaceChild("bee2", CubeListBuilder.create()
                .texOffs(42, 100).addBox(-1.0F, -1.0F, -1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(98, 100).addBox(-2.0F, -1.3F, -0.5F, 4.0F, 0.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0F, -17.0F, -8.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition bee3 = body.addOrReplaceChild("bee3", CubeListBuilder.create()
                .texOffs(52, 100).addBox(-1.0F, -1.0F, -1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(110, 100).addBox(-2.0F, -1.3F, -0.5F, 4.0F, 0.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.0F, -14.0F, -6.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(66, 80).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(54, 52).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(88, 92).addBox(0.0F, -8.5F, -21.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(100, 92).addBox(3.5F, -8.5F, -21.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(112, 92).addBox(0.0F, -8.5F, -17.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 100).addBox(3.5F, -8.5F, -17.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(72, 67).addBox(8.0F, -5.0F, -20.0F, 8.0F, 5.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(100, 80).addBox(9.0F, -8.0F, -19.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(62, 100).addBox(10.5F, -10.0F, -17.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(66, 92).addBox(-3.0F, -2.0F, -2.5F, 6.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition collector_garden() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 51).addBox(-12.0F, -15.0F, -2.0F, 24.0F, 16.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 10.0F, 10.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition jaw = body.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(0, 27).addBox(-13.0F, 0.0F, -11.0F, 26.0F, 13.0F, 11.0F, new CubeDeformation(0.0F))
                .texOffs(0, 80).addBox(-12.0F, -0.1F, -10.5F, 24.0F, 0.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition teeth_b = jaw.addOrReplaceChild("teeth_b", CubeListBuilder.create()
                .texOffs(72, 99).addBox(-12.0F, -5.0F, 0.0F, 24.0F, 5.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -10.6F, 0.0F, 0.0F, 0.0F));
        PartDefinition brow = body.addOrReplaceChild("brow", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-13.0F, -16.0F, -11.0F, 26.0F, 16.0F, 11.0F, new CubeDeformation(0.0F))
                .texOffs(0, 68).addBox(-10.0F, -19.0F, -9.0F, 20.0F, 3.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition teeth_t = brow.addOrReplaceChild("teeth_t", CubeListBuilder.create()
                .texOffs(0, 105).addBox(-12.0F, 0.0F, 0.0F, 24.0F, 5.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -10.6F, 0.0F, 0.0F, 0.0F));
        PartDefinition eyes = brow.addOrReplaceChild("eyes", CubeListBuilder.create()
                .texOffs(0, 99).addBox(-11.0F, -12.0F, -11.2F, 22.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition rod = brow.addOrReplaceChild("rod", CubeListBuilder.create()
                .texOffs(34, 90).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -19.0F, -6.0F, 0.3F, 0.0F, 0.0F));
        PartDefinition rod2 = rod.addOrReplaceChild("rod2", CubeListBuilder.create()
                .texOffs(74, 27).addBox(-0.5F, -0.5F, -17.0F, 1.0F, 1.0F, 17.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -5.0F, 0.0F, 0.0F, 0.2F, 0.0F));
        PartDefinition string = rod2.addOrReplaceChild("string", CubeListBuilder.create()
                .texOffs(68, 80).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 9.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -16.5F, -0.3F, 0.0F, 0.0F));
        PartDefinition puppet = string.addOrReplaceChild("puppet", CubeListBuilder.create()
                .texOffs(94, 80).addBox(-2.5F, 5.0F, -1.5F, 5.0F, 6.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(44, 99).addBox(-2.0F, 11.0F, -1.0F, 1.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(50, 99).addBox(1.0F, 11.0F, -1.0F, 1.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition nod = puppet.addOrReplaceChild("nod", CubeListBuilder.create()
                .texOffs(72, 80).addBox(-3.0F, -5.0F, -2.5F, 6.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(38, 90).addBox(-3.5F, -6.0F, -3.0F, 7.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(56, 99).addBox(-2.0F, -8.0F, -2.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition smile = nod.addOrReplaceChild("smile", CubeListBuilder.create()
                .texOffs(48, 105).addBox(-3.0F, -5.0F, -2.65F, 6.0F, 5.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition slack = nod.addOrReplaceChild("slack", CubeListBuilder.create()
                .texOffs(60, 105).addBox(-3.0F, -5.0F, -2.65F, 6.0F, 5.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition wave_r = puppet.addOrReplaceChild("wave_r", CubeListBuilder.create()
                .texOffs(64, 90).addBox(-1.0F, 0.0F, -1.0F, 1.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.5F, 5.5F, 0.0F, 0.0F, 0.0F, 0.6F));
        PartDefinition wave_l = puppet.addOrReplaceChild("wave_l", CubeListBuilder.create()
                .texOffs(70, 90).addBox(0.0F, 0.0F, -1.0F, 1.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.5F, 5.5F, 0.0F, 0.0F, 0.0F, -0.6F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(0, 90).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(50, 51).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(76, 90).addBox(0.0F, -7.0F, -21.0F, 6.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(58, 68).addBox(8.0F, -3.0F, -20.0F, 8.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(92, 105).addBox(10.5F, -5.0F, -20.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(72, 105).addBox(-3.0F, -1.0F, -1.5F, 3.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(84, 105).addBox(1.0F, -1.0F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition gardener_foundry() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.0F, 0.0F, -5.0F, 14.0F, 11.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(0, 35).addBox(-6.0F, -1.0F, -4.0F, 12.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(88, 0).addBox(-1.5F, -14.0F, -1.5F, 3.0F, 14.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 44).addBox(-2.5F, -8.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 1.0F, 0.06F, 0.0F, 0.0F));
        PartDefinition leaf_r = body.addOrReplaceChild("leaf_r", CubeListBuilder.create()
                .texOffs(24, 44).addBox(-8.0F, 0.0F, -2.5F, 8.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.5F, -4.0F, 0.0F, 0.0F, 0.0F, 0.45F));
        PartDefinition leaf_l = body.addOrReplaceChild("leaf_l", CubeListBuilder.create()
                .texOffs(50, 44).addBox(0.0F, 0.0F, -2.5F, 8.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.5F, -4.0F, 0.0F, 0.0F, 0.0F, -0.45F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(98, 35).addBox(-3.0F, -3.0F, -2.5F, 6.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -16.0F, -1.5F, 0.05F, 0.0F, 0.0F));
        PartDefinition blade = head.addOrReplaceChild("blade", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-10.0F, -10.0F, 0.0F, 20.0F, 20.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition blade2 = head.addOrReplaceChild("blade2", CubeListBuilder.create()
                .texOffs(100, 0).addBox(-7.0F, -7.0F, 0.0F, 14.0F, 14.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition shut = head.addOrReplaceChild("shut", CubeListBuilder.create()
                .texOffs(76, 44).addBox(-3.0F, -3.0F, -2.7F, 6.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition awake = head.addOrReplaceChild("awake", CubeListBuilder.create()
                .texOffs(88, 44).addBox(-3.0F, -3.0F, -2.7F, 6.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(76, 21).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.0F, -9.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(60, 21).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(100, 44).addBox(-1.5F, 8.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(84, 21).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.0F, -9.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(68, 21).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(112, 44).addBox(-1.5F, 8.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition right_snip0 = right_fore.addOrReplaceChild("right_snip0", CubeListBuilder.create()
                .texOffs(40, 35).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.0F, 0.0F, 0.0F, 0.0F, -0.22F));
        PartDefinition right_snip1 = right_fore.addOrReplaceChild("right_snip1", CubeListBuilder.create()
                .texOffs(46, 35).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.0F, 0.0F, 0.0F, 0.0F, 0.22F));
        PartDefinition left_snip0 = left_fore.addOrReplaceChild("left_snip0", CubeListBuilder.create()
                .texOffs(52, 35).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.0F, 0.0F, 0.0F, 0.0F, -0.22F));
        PartDefinition left_snip1 = left_fore.addOrReplaceChild("left_snip1", CubeListBuilder.create()
                .texOffs(58, 35).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.0F, 0.0F, 0.0F, 0.0F, 0.22F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(64, 35).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 21).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 51).addBox(0.0F, -8.0F, -21.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(12, 51).addBox(3.5F, -8.0F, -21.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(24, 51).addBox(0.0F, -8.0F, -17.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(36, 51).addBox(3.5F, -8.0F, -17.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(32, 21).addBox(8.0F, -5.0F, -20.0F, 7.0F, 5.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(20, 44).addBox(11.0F, -11.0F, -17.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(70, 51).addBox(9.5F, -13.0F, -16.6F, 4.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(48, 51).addBox(-2.5F, -1.0F, -2.0F, 5.0F, 1.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(66, 51).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition mason_foundry() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -13.0F, -5.0F, 16.0F, 24.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.05F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -13.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition core = head.addOrReplaceChild("core", CubeListBuilder.create()
                .texOffs(0, 34).addBox(-4.0F, -11.0F, -4.0F, 8.0F, 11.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(32, 53).addBox(-4.0F, -11.0F, -4.2F, 8.0F, 11.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition drip0 = core.addOrReplaceChild("drip0", CubeListBuilder.create()
                .texOffs(118, 65).addBox(0.0F, 0.0F, 0.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.0F, -1.0F, -4.2F, 0.0F, 0.0F, 0.0F));
        PartDefinition drip1 = core.addOrReplaceChild("drip1", CubeListBuilder.create()
                .texOffs(40, 65).addBox(0.0F, 0.0F, 0.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.5F, -1.0F, -4.2F, 0.0F, 0.0F, 0.0F));
        PartDefinition drip2 = core.addOrReplaceChild("drip2", CubeListBuilder.create()
                .texOffs(122, 65).addBox(0.0F, 0.0F, 0.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.5F, -1.0F, -4.2F, 0.0F, 0.0F, 0.0F));
        PartDefinition half_r = head.addOrReplaceChild("half_r", CubeListBuilder.create()
                .texOffs(52, 0).addBox(0.0F, -14.0F, -11.0F, 7.0F, 14.0F, 12.0F, new CubeDeformation(0.0F))
                .texOffs(0, 73).addBox(5.0F, -12.0F, -12.0F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(6, 73).addBox(5.0F, -5.0F, -12.0F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.0F, 0.0F, 5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition half_l = head.addOrReplaceChild("half_l", CubeListBuilder.create()
                .texOffs(90, 0).addBox(-7.0F, -14.0F, -11.0F, 7.0F, 14.0F, 12.0F, new CubeDeformation(0.0F))
                .texOffs(12, 73).addBox(-7.0F, -12.0F, -12.0F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(18, 73).addBox(-7.0F, -5.0F, -12.0F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.0F, 0.0F, 5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition spout = head.addOrReplaceChild("spout", CubeListBuilder.create()
                .texOffs(104, 53).addBox(-2.5F, -3.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -14.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 53).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-9.0F, -11.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(64, 34).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(0, 65).addBox(-2.5F, 8.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(16, 53).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(9.0F, -11.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(80, 34).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(20, 65).addBox(-2.5F, 8.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition tool = right_fore.addOrReplaceChild("tool", CubeListBuilder.create()
                .texOffs(48, 53).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(44, 65).addBox(-2.0F, -2.0F, -11.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, 0.1F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(70, 53).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(32, 34).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(82, 65).addBox(0.0F, -9.0F, -21.0F, 6.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(100, 65).addBox(0.5F, -9.0F, -17.5F, 6.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(96, 34).addBox(8.0F, -7.0F, -20.0F, 6.0F, 7.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(60, 65).addBox(-3.5F, -3.0F, -2.0F, 7.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition fletcher_foundry() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, -13.0F, -4.0F, 12.0F, 24.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 32).addBox(-7.0F, -14.0F, -5.0F, 14.0F, 4.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.06F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(40, 0).addBox(-6.0F, -12.0F, -6.0F, 12.0F, 12.0F, 12.0F, new CubeDeformation(0.0F))
                .texOffs(48, 32).addBox(-6.5F, -7.0F, -6.5F, 13.0F, 1.0F, 13.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -14.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition slit = head.addOrReplaceChild("slit", CubeListBuilder.create()
                .texOffs(48, 85).addBox(-4.0F, -8.0F, -6.7F, 8.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition nails = head.addOrReplaceChild("nails", CubeListBuilder.create()
                .texOffs(42, 60).addBox(-5.0F, -11.0F, -11.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(56, 60).addBox(-2.0F, -11.0F, -11.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(70, 60).addBox(1.0F, -11.0F, -11.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(84, 60).addBox(4.0F, -11.0F, -11.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(98, 60).addBox(-4.0F, -8.0F, -11.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(112, 60).addBox(2.0F, -8.0F, -11.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(0, 69).addBox(-5.0F, -5.0F, -11.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(14, 69).addBox(-2.0F, -5.0F, -11.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(28, 69).addBox(1.0F, -5.0F, -11.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(42, 69).addBox(4.0F, -5.0F, -11.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(56, 69).addBox(-4.0F, -2.0F, -11.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(70, 69).addBox(-1.0F, -2.0F, -11.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(84, 69).addBox(2.0F, -2.0F, -11.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(86, 76).addBox(5.0F, -11.0F, -5.0F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(100, 76).addBox(-11.0F, -11.0F, -5.0F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(98, 69).addBox(-5.0F, -17.0F, -5.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(114, 76).addBox(5.0F, -11.0F, 1.0F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 83).addBox(-11.0F, -11.0F, 1.0F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(102, 69).addBox(1.0F, -17.0F, -5.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(14, 83).addBox(5.0F, -8.0F, -4.0F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(28, 83).addBox(-11.0F, -8.0F, -4.0F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(106, 69).addBox(-4.0F, -17.0F, -2.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(42, 83).addBox(5.0F, -8.0F, 2.0F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(56, 83).addBox(-11.0F, -8.0F, 2.0F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(110, 69).addBox(2.0F, -17.0F, -2.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(70, 83).addBox(5.0F, -5.0F, -2.0F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(84, 83).addBox(-11.0F, -5.0F, -2.0F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(114, 69).addBox(-2.0F, -17.0F, 1.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(98, 83).addBox(5.0F, -5.0F, 4.0F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(112, 83).addBox(-11.0F, -5.0F, 4.0F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(118, 69).addBox(4.0F, -17.0F, 1.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 85).addBox(5.0F, -2.0F, -1.0F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(14, 85).addBox(-11.0F, -2.0F, -1.0F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(122, 69).addBox(-1.0F, -17.0F, 4.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(80, 46).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.0F, -11.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(32, 46).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(8, 76).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(12, 76).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(16, 76).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(92, 46).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.0F, -11.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(44, 46).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(20, 76).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(24, 76).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(28, 76).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(0, 60).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 46).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(56, 46).addBox(9.0F, -6.0F, -19.0F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(0, 76).addBox(10.0F, -12.0F, -18.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(38, 76).addBox(9.0F, -13.0F, -19.0F, 3.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(34, 60).addBox(12.0F, -14.0F, -18.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(50, 76).addBox(11.0F, -15.0F, -19.5F, 3.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(4, 76).addBox(13.0F, -11.0F, -16.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(62, 76).addBox(12.0F, -12.0F, -17.0F, 3.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(38, 60).addBox(10.5F, -13.0F, -15.5F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(74, 76).addBox(9.5F, -14.0F, -16.5F, 3.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(28, 85).addBox(-4.0F, -1.0F, -0.5F, 9.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(32, 76).addBox(-5.0F, -1.5F, -1.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition painter_foundry() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition scorch = root.addOrReplaceChild("scorch", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-16.0F, -22.0F, 0.0F, 32.0F, 36.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 4.0F, 14.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(64, 0).addBox(-7.0F, -12.0F, 0.0F, 14.0F, 26.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 14.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(12, 36).addBox(-5.0F, -11.0F, 0.0F, 10.0F, 12.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition eyes = head.addOrReplaceChild("eyes", CubeListBuilder.create()
                .texOffs(32, 36).addBox(-5.0F, -11.0F, 0.0F, 10.0F, 12.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.15F, 0.0F, 0.0F, 0.0F));
        PartDefinition grin = head.addOrReplaceChild("grin", CubeListBuilder.create()
                .texOffs(52, 36).addBox(-5.0F, -11.0F, 0.0F, 10.0F, 12.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.15F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 36).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 13.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.5F, -9.0F, 0.05F, 0.0F, 0.0F, 0.55F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(72, 36).addBox(-1.0F, 0.0F, 0.0F, 2.0F, 11.0F, 0.0F, new CubeDeformation(0.0F))
                .texOffs(12, 49).addBox(-2.5F, 10.0F, 0.0F, 5.0F, 7.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 12.0F, 0.02F, 0.0F, 0.0F, -0.95F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(6, 36).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 13.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.5F, -9.0F, 0.05F, 0.0F, 0.0F, -0.55F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(76, 36).addBox(-1.0F, 0.0F, 0.0F, 2.0F, 11.0F, 0.0F, new CubeDeformation(0.0F))
                .texOffs(22, 49).addBox(-2.5F, 10.0F, 0.0F, 5.0F, 7.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 12.0F, 0.02F, 0.0F, 0.0F, 0.95F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(80, 36).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(92, 0).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(68, 49).addBox(-0.5F, -8.5F, -21.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(80, 49).addBox(3.5F, -8.5F, -21.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(92, 49).addBox(-0.5F, -8.5F, -17.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(104, 49).addBox(3.5F, -8.5F, -17.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 49).addBox(8.0F, -5.0F, -20.0F, 3.0F, 5.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(56, 49).addBox(12.0F, -4.0F, -18.0F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(32, 49).addBox(-3.0F, -1.0F, -3.0F, 6.0F, 1.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition brush = counter.addOrReplaceChild("brush", CubeListBuilder.create()
                .texOffs(114, 36).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(116, 49).addBox(-1.0F, 1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -3.0F, -13.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition smith_foundry() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-9.0F, -13.0F, -5.0F, 18.0F, 24.0F, 11.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.05F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(56, 50).addBox(-4.0F, -3.0F, -3.5F, 8.0F, 3.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(86, 50).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(0, 35).addBox(-7.0F, -13.0F, -4.5F, 14.0F, 6.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(0, 63).addBox(7.0F, -12.0F, -3.0F, 4.0F, 4.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(80, 73).addBox(11.0F, -11.5F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(34, 50).addBox(-10.0F, -12.0F, -4.0F, 3.0F, 3.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -13.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition calm = head.addOrReplaceChild("calm", CubeListBuilder.create()
                .texOffs(24, 73).addBox(-7.0F, -13.0F, -4.7F, 14.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition awake = head.addOrReplaceChild("awake", CubeListBuilder.create()
                .texOffs(52, 73).addBox(-7.0F, -13.0F, -4.7F, 14.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(58, 0).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 12.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-10.0F, -10.0F, 0.0F, -0.55F, 0.0F, 0.12F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(106, 35).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(20, 63).addBox(-2.5F, 7.0F, -2.5F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.0F, 0.0F, -0.95F, 0.0F, -0.2F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(78, 0).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 12.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(10.0F, -10.0F, 0.0F, -0.55F, 0.0F, -0.12F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(0, 50).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(40, 63).addBox(-2.5F, 7.0F, -2.5F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.0F, 0.0F, -0.95F, 0.0F, 0.2F));
        PartDefinition tool = right_fore.addOrReplaceChild("tool", CubeListBuilder.create()
                .texOffs(46, 35).addBox(-1.0F, -1.0F, -9.0F, 2.0F, 2.0F, 12.0F, new CubeDeformation(0.0F))
                .texOffs(16, 50).addBox(-2.5F, -4.0F, -12.0F, 5.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(86, 63).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(74, 35).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 73).addBox(0.0F, -8.0F, -21.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(60, 63).addBox(8.0F, -4.0F, -20.0F, 7.0F, 4.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(112, 73).addBox(9.0F, -5.0F, -19.0F, 5.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 82).addBox(9.0F, -5.0F, -17.0F, 5.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(92, 73).addBox(-4.0F, -1.0F, -1.0F, 8.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition brewer_foundry() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -21.0F, -7.0F, 16.0F, 32.0F, 14.0F, new CubeDeformation(0.0F))
                .texOffs(60, 0).addBox(-9.0F, -2.0F, -8.0F, 18.0F, 2.0F, 16.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition lidtop = body.addOrReplaceChild("lidtop", CubeListBuilder.create()
                .texOffs(12, 46).addBox(-6.0F, -4.0F, -5.0F, 12.0F, 4.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(0, 75).addBox(-1.5F, -9.0F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 83).addBox(-1.5F, -10.0F, -1.5F, 13.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 46).addBox(9.0F, -7.0F, -1.5F, 3.0F, 14.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -21.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition glass = body.addOrReplaceChild("glass", CubeListBuilder.create()
                .texOffs(24, 63).addBox(-5.0F, -6.0F, 0.0F, 10.0F, 11.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -14.5F, -7.4F, 0.0F, 0.0F, 0.0F));
        PartDefinition bubble0 = glass.addOrReplaceChild("bubble0", CubeListBuilder.create()
                .texOffs(66, 83).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.0F, 3.0F, -0.2F, 0.0F, 0.0F, 0.0F));
        PartDefinition bubble1 = glass.addOrReplaceChild("bubble1", CubeListBuilder.create()
                .texOffs(68, 83).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.0F, 2.0F, -0.2F, 0.0F, 0.0F, 0.0F));
        PartDefinition bubble2 = glass.addOrReplaceChild("bubble2", CubeListBuilder.create()
                .texOffs(70, 83).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.5F, 3.5F, -0.2F, 0.0F, 0.0F, 0.0F));
        PartDefinition face = glass.addOrReplaceChild("face", CubeListBuilder.create()
                .texOffs(68, 63).addBox(-4.0F, -5.0F, 0.0F, 8.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.3F, 0.0F, 0.0F, 0.0F));
        PartDefinition palm = glass.addOrReplaceChild("palm", CubeListBuilder.create()
                .texOffs(52, 83).addBox(1.5F, 0.0F, 0.0F, 4.0F, 5.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.35F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(12, 75).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(88, 46).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 10.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.0F, -5.0F, -2.0F, -0.65F, 0.0F, 0.12F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(44, 63).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(32, 83).addBox(-1.5F, 8.0F, -1.5F, 3.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.0F, 0.0F, -0.75F, 0.0F, -0.12F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(28, 75).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(100, 46).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 10.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(8.0F, -5.0F, -2.0F, -0.65F, 0.0F, -0.12F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(56, 63).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(42, 83).addBox(-1.5F, 8.0F, -1.5F, 3.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.0F, 0.0F, -0.75F, 0.0F, 0.12F));
        PartDefinition dial = body.addOrReplaceChild("dial", CubeListBuilder.create()
                .texOffs(60, 83).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.7F, -1.0F, -7.3F, 0.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(84, 63).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(56, 46).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(44, 75).addBox(0.0F, -9.0F, -21.0F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(56, 75).addBox(3.5F, -9.0F, -21.0F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(68, 75).addBox(0.0F, -9.0F, -17.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(80, 75).addBox(3.5F, -9.0F, -17.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 63).addBox(8.5F, -6.0F, -19.5F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(92, 75).addBox(-1.5F, -4.0F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition collector_foundry() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, -13.0F, -4.0F, 12.0F, 24.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(56, 32).addBox(-7.5F, -14.0F, -4.5F, 15.0F, 3.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.03F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(40, 0).addBox(-7.0F, -20.0F, -5.0F, 14.0F, 20.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(0, 32).addBox(-8.0F, -21.0F, -6.0F, 16.0F, 1.0F, 12.0F, new CubeDeformation(0.0F))
                .texOffs(0, 45).addBox(-6.0F, -23.0F, -5.0F, 12.0F, 2.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(44, 45).addBox(-6.0F, -19.0F, -5.3F, 12.0F, 12.0F, 0.0F, new CubeDeformation(0.0F))
                .texOffs(0, 74).addBox(-9.5F, -7.0F, -6.0F, 19.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -14.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition hour = head.addOrReplaceChild("hour", CubeListBuilder.create()
                .texOffs(50, 74).addBox(-0.5F, -3.0F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -13.0F, -5.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition minute = head.addOrReplaceChild("minute", CubeListBuilder.create()
                .texOffs(42, 68).addBox(-0.5F, -5.0F, 0.0F, 1.0F, 5.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -13.0F, -5.6F, 0.0F, 0.0F, 0.0F));
        PartDefinition glare = head.addOrReplaceChild("glare", CubeListBuilder.create()
                .texOffs(78, 57).addBox(-4.0F, -3.0F, 0.0F, 8.0F, 7.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -13.0F, -5.45F, 0.0F, 0.0F, 0.0F));
        PartDefinition card = head.addOrReplaceChild("card", CubeListBuilder.create()
                .texOffs(0, 68).addBox(-8.5F, 0.0F, 0.0F, 17.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -5.2F, -6.2F, 0.0F, 0.0F, 0.0F));
        PartDefinition bell = head.addOrReplaceChild("bell", CubeListBuilder.create()
                .texOffs(58, 57).addBox(-2.5F, -3.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -23.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 57).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.0F, -11.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(68, 45).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(44, 68).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(48, 68).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(52, 68).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(12, 57).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.0F, -11.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(80, 45).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(56, 68).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(60, 68).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(64, 68).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(24, 57).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(88, 0).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(68, 68).addBox(0.0F, -8.0F, -21.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(94, 57).addBox(3.0F, -10.0F, -21.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(34, 68).addBox(0.0F, -9.0F, -18.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(42, 74).addBox(3.5F, -7.0F, -17.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(92, 45).addBox(8.0F, -6.0F, -20.0F, 7.0F, 6.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(76, 68).addBox(-3.0F, -1.0F, -2.0F, 6.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
