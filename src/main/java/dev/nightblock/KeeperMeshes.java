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

    static final String[] LOOKS = {"baker", "baker_cemetery", "baker_garden", "baker_foundry", "gardener", "mason", "fletcher", "painter", "smith", "brewer", "collector", "gardener_cemetery", "mason_cemetery", "fletcher_cemetery", "painter_cemetery", "smith_cemetery", "brewer_cemetery", "collector_cemetery", "gardener_garden", "mason_garden", "fletcher_garden", "painter_garden", "smith_garden", "brewer_garden", "collector_garden", "gardener_foundry", "mason_foundry", "fletcher_foundry", "painter_foundry", "smith_foundry", "brewer_foundry", "collector_foundry", "coachman", "drover", "landlord", "innkeeper", "sexton_cemetery", "digger_cemetery", "chaplain_cemetery", "vigil_cemetery", "family_cemetery", "mourner_cemetery", "grower_garden", "ferryman_garden", "topiary_garden", "pumper_garden", "florist_garden", "cook_foundry", "cribman_foundry", "foreman_foundry", "tapper_foundry", "tinker_foundry", "baker_road", "gardener_road", "mason_road", "fletcher_road", "painter_road", "smith_road", "brewer_road", "collector_road", "baker_crypt", "gardener_crypt", "mason_crypt", "fletcher_crypt", "painter_crypt", "smith_crypt", "brewer_crypt", "collector_crypt"};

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
            case "coachman" -> coachman();
            case "drover" -> drover();
            case "landlord" -> landlord();
            case "innkeeper" -> innkeeper();
            case "sexton_cemetery" -> sexton_cemetery();
            case "digger_cemetery" -> digger_cemetery();
            case "chaplain_cemetery" -> chaplain_cemetery();
            case "vigil_cemetery" -> vigil_cemetery();
            case "family_cemetery" -> family_cemetery();
            case "mourner_cemetery" -> mourner_cemetery();
            case "grower_garden" -> grower_garden();
            case "ferryman_garden" -> ferryman_garden();
            case "topiary_garden" -> topiary_garden();
            case "pumper_garden" -> pumper_garden();
            case "florist_garden" -> florist_garden();
            case "cook_foundry" -> cook_foundry();
            case "cribman_foundry" -> cribman_foundry();
            case "foreman_foundry" -> foreman_foundry();
            case "tapper_foundry" -> tapper_foundry();
            case "tinker_foundry" -> tinker_foundry();
            case "baker_road" -> baker_road();
            case "gardener_road" -> gardener_road();
            case "mason_road" -> mason_road();
            case "fletcher_road" -> fletcher_road();
            case "painter_road" -> painter_road();
            case "smith_road" -> smith_road();
            case "brewer_road" -> brewer_road();
            case "collector_road" -> collector_road();
            case "baker_crypt" -> baker_crypt();
            case "gardener_crypt" -> gardener_crypt();
            case "mason_crypt" -> mason_crypt();
            case "fletcher_crypt" -> fletcher_crypt();
            case "painter_crypt" -> painter_crypt();
            case "smith_crypt" -> smith_crypt();
            case "brewer_crypt" -> brewer_crypt();
            case "collector_crypt" -> collector_crypt();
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
            case "coachman" -> new String[]{"body", "body/head", "body/head/snout", "body/head/jaw", "body/head/rider", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/right_arm/right_fore/tool", "counter", "counter/piece"};
            case "drover" -> new String[]{"body", "body/bell", "body/bell/shell", "body/bell/head", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece"};
            case "landlord" -> new String[]{"legs", "body", "body/maw", "body/maw/guest", "body/lid_up", "body/lid_dn", "body/head", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/right_arm/right_fore/tool", "counter", "counter/piece"};
            case "innkeeper" -> new String[]{"body", "body/head", "body/head/lodger", "body/head/door", "body/head/door/keyhole", "body/head/grip", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/left_arm/left_fore/tool", "body/left_arm/left_fore/tool/candle", "body/left_arm/left_fore/tool/candle/candle_b", "counter", "counter/piece"};
            case "sexton_cemetery" -> new String[]{"hang", "hang/body", "hang/body/head", "hang/body/head/awake", "hang/body/right_arm", "hang/body/right_arm/right_fore", "hang/body/left_arm", "hang/body/left_arm/left_fore", "counter", "counter/piece"};
            case "digger_cemetery" -> new String[]{"body", "body/head", "body/head/mouth", "body/head/ray0", "body/head/ray0/finger0", "body/head/ray1", "body/head/ray1/finger1", "body/head/ray2", "body/head/ray2/finger2", "body/head/ray3", "body/head/ray3/finger3", "body/head/ray4", "body/head/ray4/finger4", "body/head/ray5", "body/head/ray5/finger5", "body/head/ray6", "body/head/ray6/finger6", "body/head/ray7", "body/head/ray7/finger7", "body/head/ray8", "body/head/ray8/finger8", "body/head/ray9", "body/head/ray9/finger9", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece"};
            case "chaplain_cemetery" -> new String[]{"body", "body/head", "body/head/wick0", "body/head/wick0/wick0_b", "body/head/wick1", "body/head/wick1/wick1_b", "body/head/wick2", "body/head/wick2/wick2_b", "body/head/wick3", "body/head/wick3/wick3_b", "body/head/wick4", "body/head/wick4/wick4_b", "body/head/face", "body/head/face/awake", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/left_arm/left_fore/tip0", "body/left_arm/left_fore/tip0/wick5", "body/left_arm/left_fore/tip0/wick5/wick5_b", "body/left_arm/left_fore/tip1", "body/left_arm/left_fore/tip1/wick6", "body/left_arm/left_fore/tip1/wick6/wick6_b", "body/left_arm/left_fore/tip2", "body/left_arm/left_fore/tip2/wick7", "body/left_arm/left_fore/tip2/wick7/wick7_b", "body/left_arm/left_fore/tip3", "body/left_arm/left_fore/tip3/wick8", "body/left_arm/left_fore/tip3/wick8/wick8_b", "counter", "counter/piece", "counter/wick9", "counter/wick9/wick9_b", "counter/wick10", "counter/wick10/wick10_b", "counter/wick11", "counter/wick11/wick11_b"};
            case "vigil_cemetery" -> new String[]{"body", "body/head", "body/head/ball_r", "body/head/ball_r/pupil_r", "body/head/lid_r", "body/hold_r", "body/hold_r/holdf_r", "body/head/ball_l", "body/head/ball_l/pupil_l", "body/head/lid_l", "body/hold_l", "body/hold_l/holdf_l", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece", "counter/wick0", "counter/wick0/wick0_b"};
            case "family_cemetery" -> new String[]{"body", "body/head", "body/head/head_eyes", "body/head2", "body/head2/head2_eyes", "body/head3", "body/head3/head3_eyes", "body/head3/wax", "body/head3/wax/candle", "body/head3/wax/candle/candle_b", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/right_arm2", "body/right_arm3", "body/left_arm2", "body/left_arm3", "counter", "counter/piece"};
            case "mourner_cemetery" -> new String[]{"body", "body/head", "body/head/digit0", "body/head/digit0/tipp0", "body/head/digit1", "body/head/digit1/tipp1", "body/head/digit2", "body/head/digit2/tipp2", "body/head/digit3", "body/head/digit3/tipp3", "body/head/thumb", "body/head/shut", "body/head/awake", "body/head/tear", "body/head/veil", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece"};
            case "grower_garden" -> new String[]{"body", "body/head", "body/head/leaf0", "body/head/leaf0/peel0", "body/head/leaf1", "body/head/leaf1/peel1", "body/head/leaf2", "body/head/leaf2/peel2", "body/head/leaf3", "body/head/leaf3/peel3", "body/head/leaf4", "body/head/leaf4/peel4", "body/head/leaf5", "body/head/leaf5/peel5", "body/head/leaf6", "body/head/leaf6/peel6", "body/head/leaf7", "body/head/leaf7/peel7", "body/head/leaf8", "body/head/leaf8/peel8", "body/head/leaf9", "body/head/leaf9/peel9", "body/head/leaf10", "body/head/leaf10/peel10", "body/head/leaf11", "body/head/leaf11/peel11", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece"};
            case "ferryman_garden" -> new String[]{"body", "body/head", "body/head/stalk_r", "body/head/feel_r0", "body/head/feel_r1", "body/head/stalk_l", "body/head/feel_l0", "body/head/feel_l1", "body/boat", "body/right_arm", "body/right_arm/right_fore", "body/right_arm/right_fore/claw_right_a", "body/right_arm/right_fore/claw_right_b", "body/left_arm", "body/left_arm/left_fore", "body/left_arm/left_fore/claw_left_a", "body/left_arm/left_fore/claw_left_b", "counter", "counter/piece"};
            case "topiary_garden" -> new String[]{"fan", "fan/plume0", "fan/plume0/wink0", "fan/plume1", "fan/plume1/wink1", "fan/plume2", "fan/plume2/wink2", "fan/plume3", "fan/plume3/wink3", "fan/plume4", "fan/plume4/wink4", "fan/plume5", "fan/plume5/wink5", "fan/plume6", "fan/plume6/wink6", "fan/plume7", "fan/plume7/wink7", "fan/plume8", "fan/plume8/wink8", "body", "body/head", "body/head/beak", "body/head/beak/mask", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece", "body/right_arm/right_fore/tool", "body/right_arm/right_fore/tool/snip0", "body/right_arm/right_fore/tool/snip1"};
            case "pumper_garden" -> new String[]{"legs", "body", "body/belly", "body/head", "body/head/jet", "pump", "pump/lever", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece"};
            case "florist_garden" -> new String[]{"body", "body/head", "body/head/face", "body/head/bloom0", "body/head/bloom1", "body/head/bloom2", "body/head/bloom3", "body/head/bloom4", "body/head/bloom5", "body/head/bloom6", "body/head/bloom7", "body/head/bloom8", "body/head/bloom9", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece"};
            case "cook_foundry" -> new String[]{"body", "body/head", "body/head/boiled", "body/head/lidd", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/right_arm/right_fore/tool", "counter", "counter/piece"};
            case "cribman_foundry" -> new String[]{"body", "body/drawer0", "body/drawer0/in0", "body/drawer1", "body/drawer1/in1", "body/drawer2", "body/drawer2/in2", "body/drawer3", "body/drawer3/in3", "body/drawer4", "body/drawer4/in4", "body/drawer5", "body/drawer5/in5", "body/head", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece"};
            case "foreman_foundry" -> new String[]{"hips", "waist", "body", "body/head", "body/head/crown", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/left_arm/left_fore/tool", "counter", "counter/piece"};
            case "tapper_foundry" -> new String[]{"body", "body/head", "body/head/jaw", "body/head/pour", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece", "bucket"};
            case "tinker_foundry" -> new String[]{"body", "body/head", "body/head/crank", "body/head/lidd", "body/head/spring", "body/head/jack", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece"};
            case "baker_road" -> new String[]{"body", "body/head", "body/head/bird0", "body/head/bird1", "body/head/bird2", "body/head/bird3", "body/head/bird4", "body/head/crust", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece"};
            case "gardener_road" -> new String[]{"body", "body/head", "body/head/twig0", "body/head/twig1", "body/head/captive", "body/head/captive/grip0", "body/head/captive/grip1", "body/head/door", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece"};
            case "mason_road" -> new String[]{"body", "body/chest", "body/chest/head", "body/chest/head/eye0", "body/chest/head/eye1", "body/chest/right_arm", "body/chest/right_arm/right_fore", "body/chest/left_arm", "body/chest/left_arm/left_fore", "counter", "counter/piece", "counter/roller"};
            case "fletcher_road" -> new String[]{"body", "body/head", "body/head/ball", "body/head/ball/pupil", "body/head/lid_up", "body/head/lid_down", "body/head/shaft0", "body/head/shaft1", "body/head/shaft2", "body/head/shaft3", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece"};
            case "painter_road" -> new String[]{"body", "body/head", "body/head/sheet0", "body/head/sheet1", "body/head/sheet2", "body/head/sheet3", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/right_arm/right_fore/tool", "counter", "counter/piece"};
            case "smith_road" -> new String[]{"body", "body/head", "body/head/jaw_front", "body/head/jaw_back", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/right_arm/right_fore/tool", "counter", "counter/piece"};
            case "brewer_road" -> new String[]{"body", "body/head", "body/head/leech0", "body/head/leech0/mid0", "body/head/leech0/mid0/end0", "body/head/leech1", "body/head/leech1/mid1", "body/head/leech1/mid1/end1", "body/head/leech2", "body/head/leech2/mid2", "body/head/leech2/mid2/end2", "body/head/leech3", "body/head/leech3/mid3", "body/head/leech3/mid3/end3", "body/head/leech4", "body/head/leech4/mid4", "body/head/leech4/mid4/end4", "body/head/leech5", "body/head/leech5/mid5", "body/head/leech5/mid5/end5", "body/head/leech6", "body/head/leech6/mid6", "body/head/leech6/mid6/end6", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece"};
            case "collector_road" -> new String[]{"body", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece", "counter/lidd", "counter/head"};
            case "baker_crypt" -> new String[]{"body", "body/head", "body/head/veil", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/dough"};
            case "gardener_crypt" -> new String[]{"body", "body/back", "body/back/up0", "body/back/up4", "body/back/up9", "body/back/up12", "body/head", "body/head/head_eyes", "body/head/head_jaw", "body/head/sprout0", "body/head/sprout0/twist0", "body/head/sprout0/twist0/feel0_0", "body/head/sprout0/twist0/feel0_1", "body/head/sprout0/twist0/feel0_2", "body/head/sprout1", "body/head/sprout1/twist1", "body/head/sprout1/twist1/feel1_0", "body/head/sprout1/twist1/feel1_1", "body/head/sprout1/twist1/feel1_2", "body/head/sprout2", "body/head/sprout2/twist2", "body/head/sprout2/twist2/feel2_0", "body/head/sprout2/twist2/feel2_1", "body/head/sprout2/twist2/feel2_2", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece"};
            case "mason_crypt" -> new String[]{"body", "body/head", "body/brick0", "body/brick1", "body/brick2", "body/brick3", "body/hole", "body/right_arm", "body/right_arm/right_fore", "body/right_arm/right_fore/tool", "counter", "counter/piece"};
            case "fletcher_crypt" -> new String[]{"body", "body/bow", "body/bow/limb_r", "body/bow/limb_r/tip_r", "body/bow/limb_r/tip_r/nock_r", "body/bow/limb_l", "body/bow/limb_l/tip_l", "body/bow/limb_l/tip_l/nock_l", "body/bow/arrow", "body/bow/arrow/cord_r", "body/bow/arrow/cord_l", "body/head", "body/head/head_eyes", "body/head/head_jaw", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece"};
            case "painter_crypt" -> new String[]{"body", "body/halo", "body/head", "body/head/within", "body/head/leaf_r", "body/head/leaf_r/grip_r0", "body/head/leaf_r/grip_r1", "body/head/leaf_r/grip_r2", "body/head/leaf_r/grip_r3", "body/head/leaf_l", "body/head/leaf_l/grip_l0", "body/head/leaf_l/grip_l1", "body/head/leaf_l/grip_l2", "body/head/leaf_l/grip_l3", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "body/right_arm/right_fore/tool", "counter", "counter/piece"};
            case "smith_crypt" -> new String[]{"tomb", "tomb/body", "tomb/body/head", "tomb/body/head/eyes", "tomb/body/right_arm", "tomb/body/right_arm/right_fore", "tomb/body/left_arm", "tomb/body/left_arm/left_fore", "counter"};
            case "brewer_crypt" -> new String[]{"body", "body/chest", "body/chest/maw_up", "body/chest/maw_down", "body/chest/head", "body/chest/head/peek", "body/chest/head/peek/eye0", "body/chest/head/peek/eye1", "body/chest/head/lid", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece", "counter/piece/beat", "counter/wave"};
            case "collector_crypt" -> new String[]{"body", "body/skull0", "body/skull0/skull0_eyes", "body/skull0/skull0_jaw", "body/skull1", "body/skull1/skull1_eyes", "body/skull1/skull1_jaw", "body/skull2", "body/skull2/skull2_eyes", "body/skull2/skull2_jaw", "body/skull3", "body/skull3/skull3_eyes", "body/skull3/skull3_jaw", "body/skull4", "body/skull4/skull4_eyes", "body/skull4/skull4_jaw", "body/head", "body/head/head_eyes", "body/head/head_jaw", "body/skull5", "body/skull5/skull5_eyes", "body/skull5/skull5_jaw", "body/skull6", "body/skull6/skull6_eyes", "body/skull6/skull6_jaw", "body/skull7", "body/skull7/skull7_eyes", "body/skull7/skull7_jaw", "body/skull8", "body/skull8/skull8_eyes", "body/skull8/skull8_jaw", "body/skull9", "body/skull9/skull9_eyes", "body/skull9/skull9_jaw", "body/skull10", "body/skull10/skull10_eyes", "body/skull10/skull10_jaw", "body/right_arm", "body/right_arm/right_fore", "body/left_arm", "body/left_arm/left_fore", "counter", "counter/piece"};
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

    private static LayerDefinition coachman() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -13.0F, -5.0F, 16.0F, 24.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(52, 0).addBox(-9.5F, -14.0F, -6.0F, 19.0F, 7.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.06F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(86, 34).addBox(-3.5F, -7.0F, -2.0F, 7.0F, 8.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(0, 34).addBox(-4.5F, -15.0F, -4.0F, 9.0F, 9.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(36, 34).addBox(-1.5F, -15.5F, 4.0F, 3.0F, 15.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(8, 90).addBox(-4.5F, -18.0F, 2.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(116, 80).addBox(-5.1F, -13.0F, -1.0F, 1.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(16, 90).addBox(2.5F, -18.0F, 2.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(0, 90).addBox(4.1F, -13.0F, -1.0F, 1.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 80).addBox(-5.0F, -16.0F, -4.0F, 10.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(62, 52).addBox(-3.5F, -22.0F, -2.5F, 7.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -13.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition snout = head.addOrReplaceChild("snout", CubeListBuilder.create()
                .texOffs(48, 34).addBox(-4.0F, -2.5F, -11.0F, 8.0F, 5.0F, 11.0F, new CubeDeformation(0.0F))
                .texOffs(52, 90).addBox(-3.5F, 2.5F, -10.6F, 7.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -12.0F, -3.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(90, 52).addBox(-3.5F, 0.0F, -10.0F, 7.0F, 3.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(68, 90).addBox(-3.0F, -1.0F, -9.6F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -9.0F, -3.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition rider = head.addOrReplaceChild("rider", CubeListBuilder.create()
                .texOffs(72, 67).addBox(-3.0F, -3.5F, -5.0F, 6.0F, 7.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -9.5F, -2.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 67).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.5F, -11.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(20, 67).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(72, 80).addBox(-2.5F, 8.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(36, 67).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(8.5F, -11.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(56, 67).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(92, 80).addBox(-2.5F, 8.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition tool = right_fore.addOrReplaceChild("tool", CubeListBuilder.create()
                .texOffs(0, 52).addBox(-0.5F, -0.5F, -13.0F, 1.0F, 1.0F, 14.0F, new CubeDeformation(0.0F))
                .texOffs(112, 80).addBox(-0.5F, 0.0F, -13.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.5F, 0.0F, 0.5F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(38, 80).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(30, 52).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(94, 67).addBox(9.0F, -7.0F, -19.0F, 5.0F, 7.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(44, 90).addBox(10.5F, -9.0F, -17.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(82, 90).addBox(-3.0F, -1.0F, -2.0F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(24, 90).addBox(-3.0F, -1.0F, -1.0F, 2.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(34, 90).addBox(1.0F, -1.0F, -1.0F, 2.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition drover() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -12.0F, -5.0F, 16.0F, 23.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(68, 62).addBox(-3.0F, -14.0F, -3.0F, 6.0F, 2.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(0, 71).addBox(-14.0F, -14.0F, -2.0F, 28.0F, 3.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(52, 0).addBox(-12.0F, -33.0F, -1.0F, 2.0F, 20.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(60, 0).addBox(10.0F, -33.0F, -1.0F, 2.0F, 20.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(0, 78).addBox(-13.0F, -35.0F, -1.5F, 26.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.05F, 0.0F, 0.0F));
        PartDefinition bell = body.addOrReplaceChild("bell", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -33.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition shell = bell.addOrReplaceChild("shell", CubeListBuilder.create()
                .texOffs(64, 71).addBox(-1.5F, -3.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(56, 50).addBox(-4.0F, 0.0F, -4.0F, 8.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(68, 0).addBox(-5.5F, 3.0F, -5.5F, 11.0F, 6.0F, 11.0F, new CubeDeformation(0.0F))
                .texOffs(0, 33).addBox(-7.0F, 9.0F, -7.0F, 14.0F, 3.0F, 14.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = bell.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(92, 62).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(56, 33).addBox(-4.0F, 6.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 62).addBox(-4.5F, 13.0F, -3.5F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(102, 78).addBox(-4.0F, 14.0F, -2.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(86, 78).addBox(-2.3F, 14.0F, 0.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(58, 78).addBox(-0.6F, 14.0F, -2.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(106, 78).addBox(1.1F, 14.0F, 0.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(90, 78).addBox(2.8F, 14.0F, -2.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 50).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.0F, -10.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(16, 50).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(62, 78).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(66, 78).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(70, 78).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(28, 50).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(8.0F, -10.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(44, 50).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(74, 78).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(78, 78).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(82, 78).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(34, 62).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(88, 33).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(88, 50).addBox(9.0F, -6.0F, -19.0F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(96, 62).addBox(8.0F, -1.0F, -20.0F, 7.0F, 1.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(94, 78).addBox(10.5F, -8.0F, -17.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(76, 71).addBox(-3.0F, -2.0F, -2.0F, 6.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition landlord() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition legs = root.addOrReplaceChild("legs", CubeListBuilder.create()
                .texOffs(0, 33).addBox(-7.0F, -2.0F, -5.0F, 14.0F, 13.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(56, 0).addBox(-10.0F, -17.0F, -7.0F, 20.0F, 13.0F, 14.0F, new CubeDeformation(0.0F))
                .texOffs(0, 0).addBox(-7.0F, -20.0F, -7.0F, 14.0F, 19.0F, 14.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition maw = body.addOrReplaceChild("maw", CubeListBuilder.create()
                .texOffs(48, 33).addBox(-9.0F, -8.5F, 0.0F, 18.0F, 17.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -10.5F, -7.1F, 0.0F, 0.0F, 0.0F));
        PartDefinition guest = maw.addOrReplaceChild("guest", CubeListBuilder.create()
                .texOffs(68, 80).addBox(-3.0F, -6.0F, 0.0F, 6.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.1F, 0.0F, 0.0F, 0.0F));
        PartDefinition lid_up = body.addOrReplaceChild("lid_up", CubeListBuilder.create()
                .texOffs(0, 70).addBox(-7.0F, 0.0F, -1.5F, 14.0F, 9.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(110, 80).addBox(-7.0F, 9.0F, -1.3F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(118, 80).addBox(-5.0F, 9.0F, -1.3F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 89).addBox(-3.0F, 9.0F, -1.3F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(8, 89).addBox(-1.0F, 9.0F, -1.3F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(16, 89).addBox(1.0F, 9.0F, -1.3F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(24, 89).addBox(3.0F, 9.0F, -1.3F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(32, 89).addBox(5.0F, 9.0F, -1.3F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(98, 80).addBox(-1.0F, 6.0F, -3.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(106, 80).addBox(-0.5F, 5.0F, -4.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -19.0F, -7.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition lid_dn = body.addOrReplaceChild("lid_dn", CubeListBuilder.create()
                .texOffs(62, 70).addBox(-7.0F, -8.0F, -1.5F, 14.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(114, 80).addBox(-6.0F, -10.0F, -1.7F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(122, 80).addBox(-4.0F, -10.0F, -1.7F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(4, 89).addBox(-2.0F, -10.0F, -1.7F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(12, 89).addBox(0.0F, -10.0F, -1.7F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(20, 89).addBox(2.0F, -10.0F, -1.7F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(28, 89).addBox(4.0F, -10.0F, -1.7F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(36, 89).addBox(6.0F, -10.0F, -1.7F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, -7.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 56).addBox(-3.5F, -7.0F, -3.5F, 7.0F, 7.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(30, 70).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 2.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -20.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(84, 33).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 10.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-10.0F, -15.0F, 0.0F, -0.55F, 0.0F, 0.15F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(60, 56).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(32, 80).addBox(-2.5F, 7.0F, -2.5F, 5.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, -0.85F, 0.0F, -0.25F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(104, 33).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 10.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(10.0F, -15.0F, 0.0F, -0.55F, 0.0F, -0.15F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(76, 56).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(50, 80).addBox(-2.5F, 7.0F, -2.5F, 5.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, -0.85F, 0.0F, 0.25F));
        PartDefinition tool = right_fore.addOrReplaceChild("tool", CubeListBuilder.create()
                .texOffs(92, 56).addBox(-2.5F, -3.0F, -2.5F, 5.0F, 6.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, 1.4F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(92, 70).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(28, 56).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 80).addBox(8.0F, -5.0F, -20.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(16, 80).addBox(12.0F, -5.0F, -18.5F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(80, 80).addBox(-2.5F, -1.0F, -2.0F, 5.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition innkeeper() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.5F, -13.0F, -4.0F, 11.0F, 24.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(32, 32).addBox(-6.5F, -14.0F, -4.5F, 13.0F, 4.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(0, 66).addBox(-3.0F, -7.0F, -5.0F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(116, 58).addBox(-3.0F, -6.0F, -5.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(48, 58).addBox(-1.0F, -6.0F, -5.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(120, 58).addBox(1.0F, -6.0F, -5.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.04F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(38, 0).addBox(-7.0F, -20.0F, -3.0F, 14.0F, 20.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(12, 46).addBox(-8.0F, -22.0F, -4.0F, 16.0F, 2.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -14.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition lodger = head.addOrReplaceChild("lodger", CubeListBuilder.create()
                .texOffs(62, 46).addBox(-4.0F, -7.0F, 0.0F, 8.0F, 11.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -6.0F, -3.1F, 0.0F, 0.0F, 0.0F));
        PartDefinition door = head.addOrReplaceChild("door", CubeListBuilder.create()
                .texOffs(80, 0).addBox(0.0F, -8.0F, -1.0F, 10.0F, 18.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(124, 58).addBox(8.0F, 1.0F, -2.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -10.0F, -3.2F, 0.0F, 0.0F, 0.0F));
        PartDefinition keyhole = door.addOrReplaceChild("keyhole", CubeListBuilder.create()
                .texOffs(14, 66).addBox(-0.5F, -1.0F, 0.0F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(8.5F, 4.5F, -1.1F, 0.0F, 0.0F, 0.0F));
        PartDefinition grip = head.addOrReplaceChild("grip", CubeListBuilder.create()
                .texOffs(16, 66).addBox(-1.5F, -3.0F, -0.6F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(26, 66).addBox(-1.5F, -1.3F, -0.6F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(36, 66).addBox(-1.5F, 0.4F, -0.6F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(46, 66).addBox(-1.5F, 2.1F, -0.6F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.5F, -5.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(76, 32).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.5F, -11.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(92, 32).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(52, 58).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(56, 58).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(60, 58).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(104, 32).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.5F, -11.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(0, 46).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(64, 58).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(68, 58).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(72, 58).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition tool = left_fore.addOrReplaceChild("tool", CubeListBuilder.create()
                .texOffs(76, 58).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 1.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(112, 46).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 10.0F, -1.0F, 1.55F, 0.0F, 0.0F));
        PartDefinition candle = tool.addOrReplaceChild("candle", CubeListBuilder.create()
                .texOffs(92, 58).addBox(-1.5F, -5.0F, 0.0F, 3.0F, 5.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition candle_b = candle.addOrReplaceChild("candle_b", CubeListBuilder.create()
                .texOffs(98, 58).addBox(-1.5F, -5.0F, 0.0F, 3.0F, 5.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.5708F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(78, 46).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 32).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 58).addBox(8.0F, -3.0F, -20.0F, 7.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(104, 58).addBox(10.0F, -5.0F, -18.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(24, 58).addBox(-3.5F, -1.0F, -2.5F, 7.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition sexton_cemetery() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition hang = root.addOrReplaceChild("hang", CubeListBuilder.create()
                .texOffs(42, 0).addBox(-1.5F, -8.0F, 0.0F, 3.0F, 26.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -25.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition body = hang.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.5F, -13.0F, -4.0F, 13.0F, 22.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(32, 30).addBox(-7.5F, -13.0F, -4.5F, 15.0F, 4.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(80, 30).addBox(-1.5F, -21.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(74, 44).addBox(-2.5F, -20.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 34.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(54, 0).addBox(-4.0F, -8.0F, -4.5F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(94, 44).addBox(-1.0F, -2.5F, -6.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -20.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition awake = head.addOrReplaceChild("awake", CubeListBuilder.create()
                .texOffs(58, 44).addBox(-4.0F, -8.0F, -4.7F, 8.0F, 8.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(86, 0).addBox(-1.5F, -2.0F, -2.0F, 3.0F, 10.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.5F, -11.0F, 0.0F, 0.0F, 0.0F, 0.06F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(0, 44).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(124, 44).addBox(-1.6F, 7.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 54).addBox(-0.5F, 7.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(4, 54).addBox(0.6F, 7.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(100, 0).addBox(-1.5F, -2.0F, -2.0F, 3.0F, 10.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.5F, -11.0F, 0.0F, 0.0F, 0.0F, -0.06F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(12, 44).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(8, 54).addBox(-1.6F, 7.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(12, 54).addBox(-0.5F, 7.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(16, 54).addBox(0.6F, 7.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(24, 44).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 30).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(92, 30).addBox(8.0F, -4.0F, -20.0F, 8.0F, 4.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(102, 44).addBox(9.0F, -5.0F, -19.0F, 6.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(20, 54).addBox(-3.0F, -2.0F, -1.5F, 6.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition digger_cemetery() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-10.0F, -13.0F, -6.0F, 20.0F, 27.0F, 13.0F, new CubeDeformation(0.0F))
                .texOffs(48, 40).addBox(-8.0F, -16.0F, -5.0F, 16.0F, 3.0F, 11.0F, new CubeDeformation(0.0F))
                .texOffs(104, 0).addBox(-5.0F, -8.0F, -7.0F, 10.0F, 16.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.0F, 1.0F, 0.16F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(66, 0).addBox(-5.0F, -7.0F, -5.0F, 10.0F, 9.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(74, 56).addBox(-3.5F, -5.0F, -9.0F, 7.0F, 6.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(0, 87).addBox(-2.5F, -4.0F, -11.0F, 5.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(32, 56).addBox(-6.0F, -9.0F, -4.0F, 12.0F, 2.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(22, 70).addBox(-5.0F, -11.0F, -3.0F, 10.0F, 2.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -14.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition mouth = head.addOrReplaceChild("mouth", CubeListBuilder.create()
                .texOffs(0, 80).addBox(-3.5F, -3.5F, 0.0F, 7.0F, 7.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, -11.2F, 0.0F, 0.0F, 0.0F));
        PartDefinition ray0 = head.addOrReplaceChild("ray0", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -2.0F, -11.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition finger0 = ray0.addOrReplaceChild("finger0", CubeListBuilder.create()
                .texOffs(14, 80).addBox(-1.0F, -6.0F, -0.5F, 2.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition ray1 = head.addOrReplaceChild("ray1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -2.0F, -11.0F, 0.0F, 0.0F, 0.6283F));
        PartDefinition finger1 = ray1.addOrReplaceChild("finger1", CubeListBuilder.create()
                .texOffs(20, 80).addBox(-1.0F, -6.0F, -0.5F, 2.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition ray2 = head.addOrReplaceChild("ray2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -2.0F, -11.0F, 0.0F, 0.0F, 1.2566F));
        PartDefinition finger2 = ray2.addOrReplaceChild("finger2", CubeListBuilder.create()
                .texOffs(26, 80).addBox(-1.0F, -6.0F, -0.5F, 2.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition ray3 = head.addOrReplaceChild("ray3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -2.0F, -11.0F, 0.0F, 0.0F, 1.885F));
        PartDefinition finger3 = ray3.addOrReplaceChild("finger3", CubeListBuilder.create()
                .texOffs(32, 80).addBox(-1.0F, -6.0F, -0.5F, 2.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition ray4 = head.addOrReplaceChild("ray4", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -2.0F, -11.0F, 0.0F, 0.0F, 2.5133F));
        PartDefinition finger4 = ray4.addOrReplaceChild("finger4", CubeListBuilder.create()
                .texOffs(38, 80).addBox(-1.0F, -6.0F, -0.5F, 2.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition ray5 = head.addOrReplaceChild("ray5", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -2.0F, -11.0F, 0.0F, 0.0F, 3.1416F));
        PartDefinition finger5 = ray5.addOrReplaceChild("finger5", CubeListBuilder.create()
                .texOffs(44, 80).addBox(-1.0F, -6.0F, -0.5F, 2.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition ray6 = head.addOrReplaceChild("ray6", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -2.0F, -11.0F, 0.0F, 0.0F, 3.7699F));
        PartDefinition finger6 = ray6.addOrReplaceChild("finger6", CubeListBuilder.create()
                .texOffs(50, 80).addBox(-1.0F, -6.0F, -0.5F, 2.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition ray7 = head.addOrReplaceChild("ray7", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -2.0F, -11.0F, 0.0F, 0.0F, 4.3982F));
        PartDefinition finger7 = ray7.addOrReplaceChild("finger7", CubeListBuilder.create()
                .texOffs(56, 80).addBox(-1.0F, -6.0F, -0.5F, 2.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition ray8 = head.addOrReplaceChild("ray8", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -2.0F, -11.0F, 0.0F, 0.0F, 5.0265F));
        PartDefinition finger8 = ray8.addOrReplaceChild("finger8", CubeListBuilder.create()
                .texOffs(62, 80).addBox(-1.0F, -6.0F, -0.5F, 2.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition ray9 = head.addOrReplaceChild("ray9", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -2.0F, -11.0F, 0.0F, 0.0F, 5.6549F));
        PartDefinition finger9 = ray9.addOrReplaceChild("finger9", CubeListBuilder.create()
                .texOffs(68, 80).addBox(-1.0F, -6.0F, -0.5F, 2.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 40).addBox(-3.0F, -2.0F, -3.0F, 6.0F, 10.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-10.5F, -9.0F, -2.0F, -1.0F, 0.0F, 0.1F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(96, 56).addBox(-4.0F, 0.0F, -1.5F, 8.0F, 7.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(22, 87).addBox(-4.2F, 7.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(74, 80).addBox(-2.45F, 7.0F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(78, 80).addBox(-0.7F, 7.0F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(82, 80).addBox(1.05F, 7.0F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(26, 87).addBox(2.8F, 7.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, -0.85F, 0.0F, -0.14F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(24, 40).addBox(-3.0F, -2.0F, -3.0F, 6.0F, 10.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(10.5F, -9.0F, -2.0F, -1.0F, 0.0F, -0.1F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(0, 70).addBox(-4.0F, 0.0F, -1.5F, 8.0F, 7.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(30, 87).addBox(-4.2F, 7.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(86, 80).addBox(-2.45F, 7.0F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(90, 80).addBox(-0.7F, 7.0F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(94, 80).addBox(1.05F, 7.0F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(34, 87).addBox(2.8F, 7.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, -0.85F, 0.0F, 0.14F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(56, 70).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 56).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(90, 70).addBox(8.0F, -3.0F, -20.0F, 7.0F, 3.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(38, 87).addBox(9.0F, -7.0F, -17.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(14, 87).addBox(10.5F, -8.0F, -17.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(42, 87).addBox(12.0F, -7.0F, -17.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(18, 87).addBox(13.5F, -8.0F, -17.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(98, 80).addBox(-3.0F, -2.0F, -2.5F, 6.0F, 2.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(46, 87).addBox(-1.0F, -3.0F, -1.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition chaplain_cemetery() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.0F, -13.0F, -5.0F, 14.0F, 24.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(0, 34).addBox(-8.0F, -15.0F, -6.0F, 16.0F, 8.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.04F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-4.5F, -11.0F, -4.5F, 9.0F, 12.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(56, 68).addBox(-4.5F, -14.0F, -4.5F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(8, 68).addBox(-1.0F, -16.0F, -5.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(104, 68).addBox(2.5F, -13.0F, -4.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(118, 54).addBox(-3.0F, -17.0F, 1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(16, 68).addBox(1.5F, -15.0F, 1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -14.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition wick0 = head.addOrReplaceChild("wick0", CubeListBuilder.create()
                .texOffs(80, 68).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.5F, -14.0F, -3.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition wick0_b = wick0.addOrReplaceChild("wick0_b", CubeListBuilder.create()
                .texOffs(86, 68).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.5708F, 0.0F));
        PartDefinition wick1 = head.addOrReplaceChild("wick1", CubeListBuilder.create()
                .texOffs(92, 68).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -16.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition wick1_b = wick1.addOrReplaceChild("wick1_b", CubeListBuilder.create()
                .texOffs(98, 68).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.5708F, 0.0F));
        PartDefinition wick2 = head.addOrReplaceChild("wick2", CubeListBuilder.create()
                .texOffs(112, 68).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.5F, -13.0F, -3.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition wick2_b = wick2.addOrReplaceChild("wick2_b", CubeListBuilder.create()
                .texOffs(118, 68).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.5708F, 0.0F));
        PartDefinition wick3 = head.addOrReplaceChild("wick3", CubeListBuilder.create()
                .texOffs(0, 76).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.0F, -17.0F, 2.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition wick3_b = wick3.addOrReplaceChild("wick3_b", CubeListBuilder.create()
                .texOffs(6, 76).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.5708F, 0.0F));
        PartDefinition wick4 = head.addOrReplaceChild("wick4", CubeListBuilder.create()
                .texOffs(12, 76).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.5F, -15.0F, 2.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition wick4_b = wick4.addOrReplaceChild("wick4_b", CubeListBuilder.create()
                .texOffs(18, 76).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.5708F, 0.0F));
        PartDefinition face = head.addOrReplaceChild("face", CubeListBuilder.create()
                .texOffs(56, 34).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 18.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -9.0F, -4.6F, 0.0F, 0.0F, 0.0F));
        PartDefinition awake = face.addOrReplaceChild("awake", CubeListBuilder.create()
                .texOffs(76, 34).addBox(-4.0F, 0.0F, 0.0F, 8.0F, 18.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -2.1F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(92, 34).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.5F, -11.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(52, 54).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(64, 68).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(68, 68).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(72, 68).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(0, 54).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.5F, -11.0F, 0.0F, -0.45F, 0.0F, -0.95F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(64, 54).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(24, 68).addBox(-3.0F, 8.0F, -1.0F, 6.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(76, 68).addBox(-3.0F, 12.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(40, 68).addBox(-1.2F, 12.0F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(44, 68).addBox(0.6F, 12.0F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(60, 76).addBox(2.2F, 12.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -0.5F, 0.0F, -1.9F));
        PartDefinition tip0 = left_fore.addOrReplaceChild("tip0", CubeListBuilder.create(), PartPose.offsetAndRotation(-2.5F, 16.0F, 0.0F, 3.1416F, 0.0F, 0.0F));
        PartDefinition wick5 = tip0.addOrReplaceChild("wick5", CubeListBuilder.create()
                .texOffs(24, 76).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition wick5_b = wick5.addOrReplaceChild("wick5_b", CubeListBuilder.create()
                .texOffs(30, 76).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.5708F, 0.0F));
        PartDefinition tip1 = left_fore.addOrReplaceChild("tip1", CubeListBuilder.create(), PartPose.offsetAndRotation(-0.7F, 17.0F, 0.0F, 3.1416F, 0.0F, 0.0F));
        PartDefinition wick6 = tip1.addOrReplaceChild("wick6", CubeListBuilder.create()
                .texOffs(36, 76).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition wick6_b = wick6.addOrReplaceChild("wick6_b", CubeListBuilder.create()
                .texOffs(42, 76).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.5708F, 0.0F));
        PartDefinition tip2 = left_fore.addOrReplaceChild("tip2", CubeListBuilder.create(), PartPose.offsetAndRotation(1.1F, 17.0F, 0.0F, 3.1416F, 0.0F, 0.0F));
        PartDefinition wick7 = tip2.addOrReplaceChild("wick7", CubeListBuilder.create()
                .texOffs(48, 76).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition wick7_b = wick7.addOrReplaceChild("wick7_b", CubeListBuilder.create()
                .texOffs(54, 76).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.5708F, 0.0F));
        PartDefinition tip3 = left_fore.addOrReplaceChild("tip3", CubeListBuilder.create(), PartPose.offsetAndRotation(2.7F, 15.0F, 0.0F, 3.1416F, 0.0F, 0.0F));
        PartDefinition wick8 = tip3.addOrReplaceChild("wick8", CubeListBuilder.create()
                .texOffs(64, 76).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition wick8_b = wick8.addOrReplaceChild("wick8_b", CubeListBuilder.create()
                .texOffs(70, 76).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.5708F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(84, 54).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(20, 54).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 68).addBox(9.0F, -6.0F, -19.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(76, 54).addBox(12.0F, -9.0F, -17.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(48, 68).addBox(13.0F, -4.0F, -20.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(0, 80).addBox(-4.0F, -2.0F, -1.0F, 8.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition wick9 = counter.addOrReplaceChild("wick9", CubeListBuilder.create()
                .texOffs(76, 76).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(10.0F, -6.0F, -18.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition wick9_b = wick9.addOrReplaceChild("wick9_b", CubeListBuilder.create()
                .texOffs(82, 76).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.5708F, 0.0F));
        PartDefinition wick10 = counter.addOrReplaceChild("wick10", CubeListBuilder.create()
                .texOffs(88, 76).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(13.0F, -9.0F, -16.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition wick10_b = wick10.addOrReplaceChild("wick10_b", CubeListBuilder.create()
                .texOffs(94, 76).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.5708F, 0.0F));
        PartDefinition wick11 = counter.addOrReplaceChild("wick11", CubeListBuilder.create()
                .texOffs(100, 76).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(14.0F, -4.0F, -19.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition wick11_b = wick11.addOrReplaceChild("wick11_b", CubeListBuilder.create()
                .texOffs(106, 76).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.5708F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition vigil_cemetery() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.0F, -13.0F, -4.5F, 14.0F, 24.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(0, 33).addBox(-8.0F, -14.0F, -5.0F, 16.0F, 5.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.08F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(46, 0).addBox(-5.5F, -11.0F, -4.0F, 11.0F, 11.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(12, 48).addBox(-6.0F, -12.0F, -3.0F, 12.0F, 3.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -14.0F, -1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition ball_r = head.addOrReplaceChild("ball_r", CubeListBuilder.create()
                .texOffs(60, 48).addBox(-3.0F, -3.0F, -3.0F, 6.0F, 6.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.2F, -6.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition pupil_r = ball_r.addOrReplaceChild("pupil_r", CubeListBuilder.create()
                .texOffs(114, 69).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 0.0F, new CubeDeformation(0.0F))
                .texOffs(102, 69).addBox(-1.5F, -1.5F, 0.05F, 3.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -3.1F, 0.0F, 0.0F, 0.0F));
        PartDefinition lid_r = head.addOrReplaceChild("lid_r", CubeListBuilder.create()
                .texOffs(74, 60).addBox(-3.5F, -1.0F, -3.4F, 7.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.2F, -9.6F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition hold_r = body.addOrReplaceChild("hold_r", CubeListBuilder.create()
                .texOffs(84, 0).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 14.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.0F, -13.0F, -2.0F, 0.0F, 0.0F, 2.52F));
        PartDefinition holdf_r = hold_r.addOrReplaceChild("holdf_r", CubeListBuilder.create()
                .texOffs(80, 48).addBox(-1.0F, -1.0F, -1.5F, 2.0F, 7.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 60).addBox(-1.5F, 5.0F, -7.0F, 3.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(42, 69).addBox(-1.5F, 5.0F, -9.0F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(48, 69).addBox(0.5F, 5.0F, -9.0F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 12.2F, 0.0F, 0.0F, 0.0F, 1.9F));
        PartDefinition ball_l = head.addOrReplaceChild("ball_l", CubeListBuilder.create()
                .texOffs(90, 48).addBox(-3.0F, -3.0F, -3.0F, 6.0F, 6.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.2F, -6.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition pupil_l = ball_l.addOrReplaceChild("pupil_l", CubeListBuilder.create()
                .texOffs(116, 69).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 0.0F, new CubeDeformation(0.0F))
                .texOffs(108, 69).addBox(-1.5F, -1.5F, 0.05F, 3.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -3.1F, 0.0F, 0.0F, 0.0F));
        PartDefinition lid_l = head.addOrReplaceChild("lid_l", CubeListBuilder.create()
                .texOffs(96, 60).addBox(-3.5F, -1.0F, -3.4F, 7.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.2F, -9.6F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition hold_l = body.addOrReplaceChild("hold_l", CubeListBuilder.create()
                .texOffs(96, 0).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 14.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.0F, -13.0F, -2.0F, 0.0F, 0.0F, -2.52F));
        PartDefinition holdf_l = hold_l.addOrReplaceChild("holdf_l", CubeListBuilder.create()
                .texOffs(110, 48).addBox(-1.0F, -1.0F, -1.5F, 2.0F, 7.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(20, 60).addBox(-1.5F, 5.0F, -7.0F, 3.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(54, 69).addBox(-1.5F, 5.0F, -9.0F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(60, 69).addBox(0.5F, 5.0F, -9.0F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 12.2F, 0.0F, 0.0F, 0.0F, -1.9F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(84, 33).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.5F, -10.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(100, 33).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(66, 69).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(70, 69).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(74, 69).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(112, 33).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.5F, -10.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(0, 48).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(78, 69).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(82, 69).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(86, 69).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(40, 60).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(52, 33).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(52, 48).addBox(9.0F, -9.0F, -18.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(0, 69).addBox(12.0F, -3.0F, -19.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(16, 69).addBox(-4.0F, -1.0F, -2.5F, 8.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition wick0 = counter.addOrReplaceChild("wick0", CubeListBuilder.create()
                .texOffs(90, 69).addBox(-1.5F, -5.0F, 0.0F, 3.0F, 5.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(10.0F, -9.0F, -17.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition wick0_b = wick0.addOrReplaceChild("wick0_b", CubeListBuilder.create()
                .texOffs(96, 69).addBox(-1.5F, -5.0F, 0.0F, 3.0F, 5.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.5708F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition family_cemetery() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -12.0F, -5.5F, 16.0F, 23.0F, 11.0F, new CubeDeformation(0.0F))
                .texOffs(0, 34).addBox(-9.0F, -13.0F, -6.0F, 18.0F, 4.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.03F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(54, 0).addBox(-5.0F, -9.0F, -4.5F, 10.0F, 9.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(0, 74).addBox(-4.0F, -1.0F, -6.0F, 8.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -13.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head_eyes = head.addOrReplaceChild("head_eyes", CubeListBuilder.create()
                .texOffs(22, 64).addBox(-5.0F, -9.0F, 0.0F, 10.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -4.65F, 0.0F, 0.0F, 0.0F));
        PartDefinition head2 = body.addOrReplaceChild("head2", CubeListBuilder.create()
                .texOffs(96, 34).addBox(-4.0F, -7.0F, -3.5F, 8.0F, 7.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(60, 34).addBox(-5.0F, -8.0F, -3.0F, 10.0F, 7.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -22.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head2_eyes = head2.addOrReplaceChild("head2_eyes", CubeListBuilder.create()
                .texOffs(20, 74).addBox(-4.0F, -7.0F, 0.0F, 8.0F, 7.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -3.65F, 0.0F, 0.0F, 0.0F));
        PartDefinition head3 = body.addOrReplaceChild("head3", CubeListBuilder.create()
                .texOffs(0, 64).addBox(-3.0F, -5.0F, -2.5F, 6.0F, 5.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -29.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head3_eyes = head3.addOrReplaceChild("head3_eyes", CubeListBuilder.create()
                .texOffs(56, 74).addBox(-3.0F, -5.0F, 0.0F, 6.0F, 5.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -2.65F, 0.0F, 0.0F, 0.0F));
        PartDefinition wax = head3.addOrReplaceChild("wax", CubeListBuilder.create()
                .texOffs(100, 74).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition candle = wax.addOrReplaceChild("candle", CubeListBuilder.create()
                .texOffs(108, 74).addBox(-1.5F, -3.0F, 0.0F, 3.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition candle_b = candle.addOrReplaceChild("candle_b", CubeListBuilder.create()
                .texOffs(114, 74).addBox(-1.5F, -3.0F, 0.0F, 3.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.5708F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(32, 50).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-9.0F, -11.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(72, 50).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(68, 74).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(72, 74).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(76, 74).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(52, 50).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(9.0F, -11.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(84, 50).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(80, 74).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(84, 74).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(88, 74).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition right_arm2 = body.addOrReplaceChild("right_arm2", CubeListBuilder.create()
                .texOffs(106, 64).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(120, 74).addBox(-1.5F, 7.0F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -22.0F, -1.0F, -0.8F, 0.0F, 0.6F));
        PartDefinition right_arm3 = body.addOrReplaceChild("right_arm3", CubeListBuilder.create()
                .texOffs(92, 74).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 81).addBox(-1.5F, 4.0F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.0F, -28.5F, -1.0F, -0.8F, 0.0F, 0.6F));
        PartDefinition left_arm2 = body.addOrReplaceChild("left_arm2", CubeListBuilder.create()
                .texOffs(110, 64).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(8, 81).addBox(-1.5F, 7.0F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -22.0F, -1.0F, -0.8F, 0.0F, -0.6F));
        PartDefinition left_arm3 = body.addOrReplaceChild("left_arm3", CubeListBuilder.create()
                .texOffs(96, 74).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(16, 81).addBox(-1.5F, 4.0F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0F, -28.5F, -1.0F, -0.8F, 0.0F, -0.6F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(42, 64).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 50).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(96, 50).addBox(8.0F, -6.0F, -20.0F, 7.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(76, 64).addBox(7.5F, -8.0F, -20.5F, 8.0F, 2.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(36, 74).addBox(-3.0F, -2.0F, -2.0F, 6.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition mourner_cemetery() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 29).addBox(-6.0F, -13.0F, -4.0F, 12.0F, 14.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(46, 0).addBox(-10.0F, -1.0F, -7.0F, 20.0F, 12.0F, 14.0F, new CubeDeformation(0.0F))
                .texOffs(40, 29).addBox(-8.0F, -14.0F, -5.0F, 16.0F, 6.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.05F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(74, 51).addBox(-2.0F, -5.0F, -1.5F, 4.0F, 6.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 51).addBox(-4.5F, -12.0F, -2.0F, 9.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -14.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition digit0 = head.addOrReplaceChild("digit0", CubeListBuilder.create()
                .texOffs(88, 63).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.4F, -12.0F, 0.0F, 0.0F, 0.0F, -0.135F));
        PartDefinition tipp0 = digit0.addOrReplaceChild("tipp0", CubeListBuilder.create()
                .texOffs(96, 63).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition digit1 = head.addOrReplaceChild("digit1", CubeListBuilder.create()
                .texOffs(56, 63).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.2F, -12.0F, 0.0F, 0.0F, 0.0F, -0.045F));
        PartDefinition tipp1 = digit1.addOrReplaceChild("tipp1", CubeListBuilder.create()
                .texOffs(64, 63).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition digit2 = head.addOrReplaceChild("digit2", CubeListBuilder.create()
                .texOffs(72, 63).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.2F, -12.0F, 0.0F, 0.0F, 0.0F, 0.045F));
        PartDefinition tipp2 = digit2.addOrReplaceChild("tipp2", CubeListBuilder.create()
                .texOffs(80, 63).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition digit3 = head.addOrReplaceChild("digit3", CubeListBuilder.create()
                .texOffs(104, 63).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.4F, -12.0F, 0.0F, 0.0F, 0.0F, 0.135F));
        PartDefinition tipp3 = digit3.addOrReplaceChild("tipp3", CubeListBuilder.create()
                .texOffs(112, 63).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition thumb = head.addOrReplaceChild("thumb", CubeListBuilder.create()
                .texOffs(24, 63).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.5F, -7.0F, 0.0F, 0.0F, 0.0F, 0.8F));
        PartDefinition shut = head.addOrReplaceChild("shut", CubeListBuilder.create()
                .texOffs(0, 76).addBox(-3.5F, -2.0F, 0.0F, 7.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -8.0F, -2.1F, 0.0F, 0.0F, 0.0F));
        PartDefinition awake = head.addOrReplaceChild("awake", CubeListBuilder.create()
                .texOffs(0, 71).addBox(-3.5F, -2.5F, 0.0F, 7.0F, 5.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -8.0F, -2.15F, 0.0F, 0.0F, 0.0F));
        PartDefinition tear = head.addOrReplaceChild("tear", CubeListBuilder.create()
                .texOffs(14, 76).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -5.5F, -2.2F, 0.0F, 0.0F, 0.0F));
        PartDefinition veil = head.addOrReplaceChild("veil", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.0F, 1.0F, -5.5F, 14.0F, 20.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(14, 71).addBox(-6.5F, -1.0F, -2.0F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(32, 63).addBox(-3.2F, -3.0F, -2.0F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(44, 63).addBox(0.2F, -3.0F, -2.0F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(26, 71).addBox(3.5F, -1.0F, -2.0F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -20.0F, 1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(50, 51).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.5F, -11.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(26, 51).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(38, 71).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(42, 71).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(46, 71).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(62, 51).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.5F, -11.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(38, 51).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(50, 71).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(54, 71).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(58, 71).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(88, 51).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(92, 29).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 63).addBox(9.0F, -7.0F, -19.0F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(82, 71).addBox(8.0F, -9.0F, -20.0F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(122, 51).addBox(11.5F, -8.0F, -18.0F, 1.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(94, 71).addBox(10.5F, -10.0F, -19.0F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(4, 63).addBox(10.0F, -7.0F, -16.5F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(106, 71).addBox(9.0F, -9.0F, -17.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(8, 63).addBox(9.0F, -4.0F, -19.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(62, 71).addBox(-3.0F, -1.0F, -2.0F, 6.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition grower_garden() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.0F, -13.0F, -5.0F, 14.0F, 24.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.06F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(100, 58).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(48, 0).addBox(-3.5F, -9.0F, -3.5F, 7.0F, 7.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -13.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leaf0 = head.addOrReplaceChild("leaf0", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition peel0 = leaf0.addOrReplaceChild("peel0", CubeListBuilder.create()
                .texOffs(108, 0).addBox(-3.5F, -10.0F, -1.0F, 7.0F, 11.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 68).addBox(-2.5F, -11.0F, -0.5F, 5.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leaf1 = head.addOrReplaceChild("leaf1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, 1.0472F, 0.0F));
        PartDefinition peel1 = leaf1.addOrReplaceChild("peel1", CubeListBuilder.create()
                .texOffs(0, 34).addBox(-3.5F, -10.0F, -1.0F, 7.0F, 11.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(20, 68).addBox(-2.5F, -11.0F, -0.5F, 5.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leaf2 = head.addOrReplaceChild("leaf2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, 2.0944F, 0.0F));
        PartDefinition peel2 = leaf2.addOrReplaceChild("peel2", CubeListBuilder.create()
                .texOffs(16, 34).addBox(-3.5F, -10.0F, -1.0F, 7.0F, 11.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(40, 68).addBox(-2.5F, -11.0F, -0.5F, 5.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leaf3 = head.addOrReplaceChild("leaf3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, 3.1416F, 0.0F));
        PartDefinition peel3 = leaf3.addOrReplaceChild("peel3", CubeListBuilder.create()
                .texOffs(32, 34).addBox(-3.5F, -10.0F, -1.0F, 7.0F, 11.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(60, 68).addBox(-2.5F, -11.0F, -0.5F, 5.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leaf4 = head.addOrReplaceChild("leaf4", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, 4.1888F, 0.0F));
        PartDefinition peel4 = leaf4.addOrReplaceChild("peel4", CubeListBuilder.create()
                .texOffs(48, 34).addBox(-3.5F, -10.0F, -1.0F, 7.0F, 11.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(80, 68).addBox(-2.5F, -11.0F, -0.5F, 5.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leaf5 = head.addOrReplaceChild("leaf5", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, 5.236F, 0.0F));
        PartDefinition peel5 = leaf5.addOrReplaceChild("peel5", CubeListBuilder.create()
                .texOffs(64, 34).addBox(-3.5F, -10.0F, -1.0F, 7.0F, 11.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(100, 68).addBox(-2.5F, -11.0F, -0.5F, 5.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leaf6 = head.addOrReplaceChild("leaf6", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, 0.5236F, 0.0F));
        PartDefinition peel6 = leaf6.addOrReplaceChild("peel6", CubeListBuilder.create()
                .texOffs(36, 46).addBox(-4.0F, -8.0F, -1.0F, 8.0F, 9.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leaf7 = head.addOrReplaceChild("leaf7", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, 1.5708F, 0.0F));
        PartDefinition peel7 = leaf7.addOrReplaceChild("peel7", CubeListBuilder.create()
                .texOffs(54, 46).addBox(-4.0F, -8.0F, -1.0F, 8.0F, 9.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leaf8 = head.addOrReplaceChild("leaf8", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, 2.618F, 0.0F));
        PartDefinition peel8 = leaf8.addOrReplaceChild("peel8", CubeListBuilder.create()
                .texOffs(72, 46).addBox(-4.0F, -8.0F, -1.0F, 8.0F, 9.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leaf9 = head.addOrReplaceChild("leaf9", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, 3.6652F, 0.0F));
        PartDefinition peel9 = leaf9.addOrReplaceChild("peel9", CubeListBuilder.create()
                .texOffs(90, 46).addBox(-4.0F, -8.0F, -1.0F, 8.0F, 9.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leaf10 = head.addOrReplaceChild("leaf10", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, 4.7124F, 0.0F));
        PartDefinition peel10 = leaf10.addOrReplaceChild("peel10", CubeListBuilder.create()
                .texOffs(108, 46).addBox(-4.0F, -8.0F, -1.0F, 8.0F, 9.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leaf11 = head.addOrReplaceChild("leaf11", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, 5.7596F, 0.0F));
        PartDefinition peel11 = leaf11.addOrReplaceChild("peel11", CubeListBuilder.create()
                .texOffs(0, 58).addBox(-4.0F, -8.0F, -1.0F, 8.0F, 9.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(80, 34).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.0F, -11.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(96, 34).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(120, 68).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(124, 68).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 74).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(108, 34).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.0F, -11.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(0, 46).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(4, 74).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(8, 74).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(12, 74).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(18, 58).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(76, 0).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(52, 58).addBox(0.0F, -10.0F, -21.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(68, 58).addBox(3.0F, -10.0F, -18.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(12, 46).addBox(8.0F, -5.0F, -20.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(16, 74).addBox(9.0F, -4.0F, -20.3F, 4.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(84, 58).addBox(-2.0F, -4.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition ferryman_garden() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -10.0F, -5.0F, 16.0F, 21.0F, 11.0F, new CubeDeformation(0.0F))
                .texOffs(0, 68).addBox(-6.0F, -12.0F, -6.0F, 12.0F, 5.0F, 11.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.08F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(96, 32).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 9.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -11.0F, -2.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition stalk_r = head.addOrReplaceChild("stalk_r", CubeListBuilder.create()
                .texOffs(108, 84).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(98, 96).addBox(-1.5F, -11.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.0F, -5.0F, -4.0F, 0.5F, 0.0F, -0.35F));
        PartDefinition feel_r0 = head.addOrReplaceChild("feel_r0", CubeListBuilder.create()
                .texOffs(110, 96).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.0F, -1.0F, -4.0F, -0.5F, 0.0F, 0.2F));
        PartDefinition feel_r1 = head.addOrReplaceChild("feel_r1", CubeListBuilder.create()
                .texOffs(114, 96).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.0F, -1.0F, -4.0F, -0.5F, 0.0F, 0.2F));
        PartDefinition stalk_l = head.addOrReplaceChild("stalk_l", CubeListBuilder.create()
                .texOffs(112, 84).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 105).addBox(-1.5F, -11.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.0F, -5.0F, -4.0F, 0.5F, 0.0F, 0.35F));
        PartDefinition feel_l0 = head.addOrReplaceChild("feel_l0", CubeListBuilder.create()
                .texOffs(12, 105).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.0F, -1.0F, -4.0F, -0.5F, 0.0F, -0.2F));
        PartDefinition feel_l1 = head.addOrReplaceChild("feel_l1", CubeListBuilder.create()
                .texOffs(16, 105).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.0F, -1.0F, -4.0F, -0.5F, 0.0F, -0.2F));
        PartDefinition boat = body.addOrReplaceChild("boat", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-16.0F, -5.0F, -14.0F, 32.0F, 3.0F, 16.0F, new CubeDeformation(0.0F))
                .texOffs(0, 51).addBox(-14.0F, -8.0F, -13.0F, 28.0F, 3.0F, 14.0F, new CubeDeformation(0.0F))
                .texOffs(0, 84).addBox(-11.0F, -10.0F, -11.0F, 22.0F, 2.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(74, 105).addBox(-13.0F, -11.0F, -6.5F, 26.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -14.0F, 5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(46, 68).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-9.0F, -7.0F, -2.0F, -1.35F, 0.0F, 0.3F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(0, 96).addBox(-3.0F, 0.0F, -2.0F, 6.0F, 5.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, -0.55F, 0.0F, -0.45F));
        PartDefinition claw_right_a = right_fore.addOrReplaceChild("claw_right_a", CubeListBuilder.create()
                .texOffs(84, 84).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.8F, 4.5F, 0.0F, 0.0F, 0.0F, 0.12F));
        PartDefinition claw_right_b = right_fore.addOrReplaceChild("claw_right_b", CubeListBuilder.create()
                .texOffs(20, 96).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.8F, 4.5F, 0.0F, 0.0F, 0.0F, -0.12F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(62, 68).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(9.0F, -7.0F, -2.0F, -1.35F, 0.0F, -0.3F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(32, 96).addBox(-3.0F, 0.0F, -2.0F, 6.0F, 5.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, -0.55F, 0.0F, 0.45F));
        PartDefinition claw_left_a = left_fore.addOrReplaceChild("claw_left_a", CubeListBuilder.create()
                .texOffs(52, 96).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.8F, 4.5F, 0.0F, 0.0F, 0.0F, 0.12F));
        PartDefinition claw_left_b = left_fore.addOrReplaceChild("claw_left_b", CubeListBuilder.create()
                .texOffs(96, 84).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.8F, 4.5F, 0.0F, 0.0F, 0.0F, -0.12F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(64, 96).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(78, 68).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(20, 105).addBox(0.0F, -8.0F, -21.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(36, 105).addBox(1.0F, -8.0F, -18.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(64, 84).addBox(9.0F, -7.0F, -18.0F, 5.0F, 7.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(52, 105).addBox(-4.0F, -2.0F, -1.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(68, 105).addBox(2.0F, -2.5F, -1.0F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition topiary_garden() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition fan = root.addOrReplaceChild("fan", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 5.0F, 5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition plume0 = fan.addOrReplaceChild("plume0", CubeListBuilder.create()
                .texOffs(88, 27).addBox(-1.0F, -15.0F, 0.0F, 2.0F, 15.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(34, 71).addBox(-3.5F, -20.0F, -0.4F, 7.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.6F, 0.0F, 0.0F, -1.32F));
        PartDefinition wink0 = plume0.addOrReplaceChild("wink0", CubeListBuilder.create()
                .texOffs(4, 88).addBox(-2.5F, -1.5F, 0.0F, 5.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -16.5F, -0.6F, 0.0F, 0.0F, 0.0F));
        PartDefinition plume1 = fan.addOrReplaceChild("plume1", CubeListBuilder.create()
                .texOffs(44, 27).addBox(-1.0F, -16.0F, 0.0F, 2.0F, 16.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(50, 71).addBox(-3.5F, -21.0F, -0.4F, 7.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.45F, 0.0F, 0.0F, -0.99F));
        PartDefinition wink1 = plume1.addOrReplaceChild("wink1", CubeListBuilder.create()
                .texOffs(14, 88).addBox(-2.5F, -1.5F, 0.0F, 5.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -17.5F, -0.6F, 0.0F, 0.0F, 0.0F));
        PartDefinition plume2 = fan.addOrReplaceChild("plume2", CubeListBuilder.create()
                .texOffs(82, 0).addBox(-1.0F, -18.0F, 0.0F, 2.0F, 18.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(66, 71).addBox(-3.5F, -23.0F, -0.4F, 7.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.3F, 0.0F, 0.0F, -0.66F));
        PartDefinition wink2 = plume2.addOrReplaceChild("wink2", CubeListBuilder.create()
                .texOffs(24, 88).addBox(-2.5F, -1.5F, 0.0F, 5.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -19.5F, -0.6F, 0.0F, 0.0F, 0.0F));
        PartDefinition plume3 = fan.addOrReplaceChild("plume3", CubeListBuilder.create()
                .texOffs(70, 0).addBox(-1.0F, -20.0F, 0.0F, 2.0F, 20.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(82, 71).addBox(-3.5F, -25.0F, -0.4F, 7.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.15F, 0.0F, 0.0F, -0.33F));
        PartDefinition wink3 = plume3.addOrReplaceChild("wink3", CubeListBuilder.create()
                .texOffs(34, 88).addBox(-2.5F, -1.5F, 0.0F, 5.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -21.5F, -0.6F, 0.0F, 0.0F, 0.0F));
        PartDefinition plume4 = fan.addOrReplaceChild("plume4", CubeListBuilder.create()
                .texOffs(64, 0).addBox(-1.0F, -21.0F, 0.0F, 2.0F, 21.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(98, 71).addBox(-3.5F, -26.0F, -0.4F, 7.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition wink4 = plume4.addOrReplaceChild("wink4", CubeListBuilder.create()
                .texOffs(44, 88).addBox(-2.5F, -1.5F, 0.0F, 5.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -22.5F, -0.6F, 0.0F, 0.0F, 0.0F));
        PartDefinition plume5 = fan.addOrReplaceChild("plume5", CubeListBuilder.create()
                .texOffs(76, 0).addBox(-1.0F, -20.0F, 0.0F, 2.0F, 20.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 80).addBox(-3.5F, -25.0F, -0.4F, 7.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.15F, 0.0F, 0.0F, 0.33F));
        PartDefinition wink5 = plume5.addOrReplaceChild("wink5", CubeListBuilder.create()
                .texOffs(54, 88).addBox(-2.5F, -1.5F, 0.0F, 5.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -21.5F, -0.6F, 0.0F, 0.0F, 0.0F));
        PartDefinition plume6 = fan.addOrReplaceChild("plume6", CubeListBuilder.create()
                .texOffs(88, 0).addBox(-1.0F, -18.0F, 0.0F, 2.0F, 18.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(16, 80).addBox(-3.5F, -23.0F, -0.4F, 7.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.3F, 0.0F, 0.0F, 0.66F));
        PartDefinition wink6 = plume6.addOrReplaceChild("wink6", CubeListBuilder.create()
                .texOffs(64, 88).addBox(-2.5F, -1.5F, 0.0F, 5.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -19.5F, -0.6F, 0.0F, 0.0F, 0.0F));
        PartDefinition plume7 = fan.addOrReplaceChild("plume7", CubeListBuilder.create()
                .texOffs(50, 27).addBox(-1.0F, -16.0F, 0.0F, 2.0F, 16.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(32, 80).addBox(-3.5F, -21.0F, -0.4F, 7.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.45F, 0.0F, 0.0F, 0.99F));
        PartDefinition wink7 = plume7.addOrReplaceChild("wink7", CubeListBuilder.create()
                .texOffs(74, 88).addBox(-2.5F, -1.5F, 0.0F, 5.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -17.5F, -0.6F, 0.0F, 0.0F, 0.0F));
        PartDefinition plume8 = fan.addOrReplaceChild("plume8", CubeListBuilder.create()
                .texOffs(94, 27).addBox(-1.0F, -15.0F, 0.0F, 2.0F, 15.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(48, 80).addBox(-3.5F, -20.0F, -0.4F, 7.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.6F, 0.0F, 0.0F, 1.32F));
        PartDefinition wink8 = plume8.addOrReplaceChild("wink8", CubeListBuilder.create()
                .texOffs(84, 88).addBox(-2.5F, -1.5F, 0.0F, 5.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -16.5F, -0.6F, 0.0F, 0.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-9.0F, -2.0F, -7.0F, 18.0F, 13.0F, 14.0F, new CubeDeformation(0.0F))
                .texOffs(0, 27).addBox(-6.0F, -10.0F, -5.0F, 12.0F, 8.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(0, 45).addBox(-7.0F, -12.0F, -5.0F, 14.0F, 5.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.03F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(64, 80).addBox(-1.5F, -4.0F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(56, 27).addBox(-4.0F, -12.0F, -4.0F, 8.0F, 9.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(80, 59).addBox(-3.0F, -15.0F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(104, 59).addBox(-3.5F, -11.0F, -5.0F, 7.0F, 8.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition beak = head.addOrReplaceChild("beak", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -6.0F, -5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition mask = beak.addOrReplaceChild("mask", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(78, 45).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.0F, -10.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(94, 45).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(108, 80).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(112, 80).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(116, 80).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(106, 45).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.0F, -10.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(0, 59).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(120, 80).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(124, 80).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 88).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(0, 71).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(46, 45).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(56, 59).addBox(8.0F, -4.0F, -20.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(92, 80).addBox(9.0F, -7.0F, -19.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(76, 80).addBox(-2.0F, -4.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition tool = right_fore.addOrReplaceChild("tool", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, 0.2F, 0.0F, 0.0F));
        PartDefinition snip0 = tool.addOrReplaceChild("snip0", CubeListBuilder.create()
                .texOffs(12, 59).addBox(-0.5F, -0.5F, -9.0F, 1.0F, 1.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.2F, 0.0F));
        PartDefinition snip1 = tool.addOrReplaceChild("snip1", CubeListBuilder.create()
                .texOffs(34, 59).addBox(-0.5F, -0.5F, -9.0F, 1.0F, 1.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.2F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition pumper_garden() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition legs = root.addOrReplaceChild("legs", CubeListBuilder.create()
                .texOffs(16, 29).addBox(-7.0F, 0.0F, -4.0F, 14.0F, 11.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 53).addBox(-8.0F, -14.0F, -5.0F, 16.0F, 6.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition belly = body.addOrReplaceChild("belly", CubeListBuilder.create()
                .texOffs(60, 0).addBox(-9.0F, -7.0F, -8.0F, 18.0F, 12.0F, 14.0F, new CubeDeformation(0.0F))
                .texOffs(0, 0).addBox(-7.0F, -8.0F, -9.0F, 14.0F, 13.0F, 16.0F, new CubeDeformation(0.0F))
                .texOffs(54, 91).addBox(-0.5F, 1.0F, -9.4F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(60, 29).addBox(-4.5F, -9.0F, -4.5F, 9.0F, 9.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(80, 69).addBox(-5.7F, -5.0F, -4.8F, 3.0F, 4.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(96, 69).addBox(2.7F, -5.0F, -4.8F, 3.0F, 4.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(0, 82).addBox(-4.0F, -10.0F, -4.0F, 8.0F, 1.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -13.0F, -1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition jet = head.addOrReplaceChild("jet", CubeListBuilder.create()
                .texOffs(84, 53).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 12.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.5F, -4.6F, -0.9F, 0.0F, 0.0F));
        PartDefinition pump = root.addOrReplaceChild("pump", CubeListBuilder.create()
                .texOffs(0, 29).addBox(-2.0F, -14.0F, -2.0F, 4.0F, 20.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(106, 82).addBox(-2.5F, -16.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(14, 91).addBox(-1.0F, -10.0F, -6.0F, 2.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(26, 91).addBox(-12.0F, -3.0F, 6.0F, 12.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(0, 91).addBox(-1.0F, -3.0F, 2.0F, 2.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(12.0F, 8.0F, -3.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition lever = pump.addOrReplaceChild("lever", CubeListBuilder.create()
                .texOffs(58, 91).addBox(-14.0F, -1.0F, -0.5F, 15.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -15.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(88, 53).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.0F, -11.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(108, 53).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(66, 82).addBox(-2.5F, 8.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(0, 69).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(8.0F, -11.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(20, 69).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(86, 82).addBox(-2.5F, 8.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(32, 82).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(52, 53).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(60, 69).addBox(8.0F, -5.0F, -21.0F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(36, 69).addBox(-3.0F, -4.0F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition florist_garden() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, -12.0F, -4.0F, 12.0F, 23.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(72, 31).addBox(-7.0F, -13.0F, -4.5F, 14.0F, 4.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.04F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 45).addBox(-3.0F, -4.0F, -3.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(92, 45).addBox(-3.5F, -4.0F, -3.5F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(0, 31).addBox(-5.0F, -8.0F, -5.0F, 10.0F, 4.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(40, 0).addBox(-6.5F, -12.0F, -6.5F, 13.0F, 4.0F, 13.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition face = head.addOrReplaceChild("face", CubeListBuilder.create()
                .texOffs(92, 0).addBox(-3.5F, -7.0F, -3.5F, 7.0F, 8.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition bloom0 = head.addOrReplaceChild("bloom0", CubeListBuilder.create()
                .texOffs(46, 56).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(50, 56).addBox(-2.0F, -8.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.3F, -8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition bloom1 = head.addOrReplaceChild("bloom1", CubeListBuilder.create()
                .texOffs(64, 45).addBox(-0.5F, -9.0F, -0.5F, 1.0F, 9.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(66, 56).addBox(-2.0F, -11.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0406F, -8.0F, 3.0406F, 0.0F, 0.0F, 0.0F));
        PartDefinition bloom2 = head.addOrReplaceChild("bloom2", CubeListBuilder.create()
                .texOffs(120, 45).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(82, 56).addBox(-2.0F, -10.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -8.0F, 4.3F, 0.0F, 0.0F, 0.0F));
        PartDefinition bloom3 = head.addOrReplaceChild("bloom3", CubeListBuilder.create()
                .texOffs(38, 56).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(98, 56).addBox(-2.0F, -9.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.0406F, -8.0F, 3.0406F, 0.0F, 0.0F, 0.0F));
        PartDefinition bloom4 = head.addOrReplaceChild("bloom4", CubeListBuilder.create()
                .texOffs(114, 56).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 65).addBox(-2.0F, -8.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.3F, -8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition bloom5 = head.addOrReplaceChild("bloom5", CubeListBuilder.create()
                .texOffs(68, 45).addBox(-0.5F, -9.0F, -0.5F, 1.0F, 9.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(16, 65).addBox(-2.0F, -11.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.0406F, -8.0F, -3.0406F, 0.0F, 0.0F, 0.0F));
        PartDefinition bloom6 = head.addOrReplaceChild("bloom6", CubeListBuilder.create()
                .texOffs(124, 45).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(32, 65).addBox(-2.0F, -10.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.0F, -8.0F, -4.3F, 0.0F, 0.0F, 0.0F));
        PartDefinition bloom7 = head.addOrReplaceChild("bloom7", CubeListBuilder.create()
                .texOffs(42, 56).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(48, 65).addBox(-2.0F, -9.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0406F, -8.0F, -3.0406F, 0.0F, 0.0F, 0.0F));
        PartDefinition bloom8 = head.addOrReplaceChild("bloom8", CubeListBuilder.create()
                .texOffs(72, 45).addBox(-0.5F, -9.0F, -0.5F, 1.0F, 9.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(64, 65).addBox(-2.0F, -11.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.5F, -8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition bloom9 = head.addOrReplaceChild("bloom9", CubeListBuilder.create()
                .texOffs(0, 56).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(80, 65).addBox(-2.0F, -10.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.8F, -8.0F, 1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(24, 45).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.0F, -10.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(36, 45).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(28, 72).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(32, 72).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(36, 72).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(44, 45).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.0F, -10.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(56, 45).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(40, 72).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(44, 72).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(48, 72).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(4, 56).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(40, 31).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(100, 65).addBox(0.0F, -9.0F, -21.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(112, 65).addBox(3.5F, -9.0F, -20.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 72).addBox(1.5F, -9.0F, -17.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(76, 45).addBox(9.0F, -6.0F, -19.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(52, 72).addBox(9.0F, -10.0F, -19.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(56, 72).addBox(8.0F, -12.0F, -20.0F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(96, 65).addBox(11.5F, -12.0F, -18.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(68, 72).addBox(10.5F, -14.0F, -19.0F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(24, 72).addBox(10.0F, -11.0F, -16.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(80, 72).addBox(9.0F, -13.0F, -17.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(92, 72).addBox(-4.0F, -1.0F, -0.5F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(12, 72).addBox(2.0F, -2.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition cook_foundry() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -13.0F, -5.0F, 16.0F, 24.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(36, 34).addBox(-6.0F, -4.0F, -6.0F, 12.0F, 15.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 79).addBox(-5.0F, -15.0F, -4.0F, 10.0F, 3.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.05F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(52, 0).addBox(-6.5F, -10.0F, -6.5F, 13.0F, 10.0F, 13.0F, new CubeDeformation(0.0F))
                .texOffs(62, 34).addBox(-7.0F, -10.0F, -7.0F, 14.0F, 1.0F, 14.0F, new CubeDeformation(0.0F))
                .texOffs(24, 98).addBox(-9.5F, -8.0F, -2.0F, 3.0F, 1.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(38, 98).addBox(6.5F, -8.0F, -2.0F, 3.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -14.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition boiled = head.addOrReplaceChild("boiled", CubeListBuilder.create()
                .texOffs(0, 34).addBox(-4.5F, 0.0F, -4.5F, 9.0F, 9.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(40, 90).addBox(-5.5F, 1.0F, -2.0F, 1.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(48, 90).addBox(4.5F, 1.0F, -2.0F, 1.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -10.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition lidd = head.addOrReplaceChild("lidd", CubeListBuilder.create()
                .texOffs(0, 52).addBox(-6.5F, -1.0F, -6.5F, 13.0F, 1.0F, 13.0F, new CubeDeformation(0.0F))
                .texOffs(36, 79).addBox(-4.0F, -3.0F, -4.0F, 8.0F, 2.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(52, 52).addBox(-5.0F, -7.0F, -5.0F, 10.0F, 4.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -10.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 66).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.5F, -11.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(20, 66).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(102, 79).addBox(-2.5F, 8.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(36, 66).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(8.5F, -11.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(56, 66).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(0, 90).addBox(-2.5F, 8.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition tool = right_fore.addOrReplaceChild("tool", CubeListBuilder.create()
                .texOffs(72, 66).addBox(-0.5F, -0.5F, -9.0F, 1.0F, 1.0F, 11.0F, new CubeDeformation(0.0F))
                .texOffs(56, 90).addBox(-2.0F, -1.0F, -12.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, 0.4F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(68, 79).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(92, 52).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(72, 90).addBox(8.0F, -2.0F, -20.0F, 6.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(96, 90).addBox(8.0F, -4.0F, -20.0F, 6.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(0, 98).addBox(8.0F, -6.0F, -20.0F, 6.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(56, 98).addBox(10.0F, -8.0F, -18.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(52, 98).addBox(12.0F, -9.0F, -17.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(20, 90).addBox(-2.5F, -3.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition cribman_foundry() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-9.0F, -19.0F, -4.0F, 18.0F, 30.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(0, 39).addBox(-10.0F, -20.0F, -5.5F, 20.0F, 1.0F, 11.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition drawer0 = body.addOrReplaceChild("drawer0", CubeListBuilder.create()
                .texOffs(36, 82).addBox(0.0F, 0.0F, -1.0F, 7.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 51).addBox(0.0F, 1.0F, 0.0F, 7.0F, 3.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.0F, -18.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition in0 = drawer0.addOrReplaceChild("in0", CubeListBuilder.create()
                .texOffs(58, 73).addBox(1.5F, 0.0F, 0.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition drawer1 = body.addOrReplaceChild("drawer1", CubeListBuilder.create()
                .texOffs(52, 82).addBox(0.0F, 0.0F, -1.0F, 7.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(30, 51).addBox(0.0F, 1.0F, 0.0F, 7.0F, 3.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.0F, -18.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition in1 = drawer1.addOrReplaceChild("in1", CubeListBuilder.create()
                .texOffs(74, 73).addBox(1.5F, 0.0F, 0.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition drawer2 = body.addOrReplaceChild("drawer2", CubeListBuilder.create()
                .texOffs(68, 82).addBox(0.0F, 0.0F, -1.0F, 7.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(60, 51).addBox(0.0F, 1.0F, 0.0F, 7.0F, 3.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.0F, -13.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition in2 = drawer2.addOrReplaceChild("in2", CubeListBuilder.create()
                .texOffs(108, 73).addBox(0.5F, 0.0F, 0.5F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(116, 73).addBox(2.7F, 0.0F, 0.5F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(0, 82).addBox(4.9F, 0.0F, 0.5F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition drawer3 = body.addOrReplaceChild("drawer3", CubeListBuilder.create()
                .texOffs(84, 82).addBox(0.0F, 0.0F, -1.0F, 7.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(90, 51).addBox(0.0F, 1.0F, 0.0F, 7.0F, 3.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.0F, -13.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition in3 = drawer3.addOrReplaceChild("in3", CubeListBuilder.create()
                .texOffs(90, 73).addBox(1.5F, 0.0F, 0.0F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(100, 82).addBox(2.0F, 0.4F, -4.0F, 3.0F, 1.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(8, 82).addBox(2.0F, 0.4F, -5.0F, 3.0F, 5.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition drawer4 = body.addOrReplaceChild("drawer4", CubeListBuilder.create()
                .texOffs(0, 88).addBox(0.0F, 0.0F, -1.0F, 7.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 62).addBox(0.0F, 1.0F, 0.0F, 7.0F, 3.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.0F, -8.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition in4 = drawer4.addOrReplaceChild("in4", CubeListBuilder.create()
                .texOffs(16, 82).addBox(0.8F, 0.0F, 0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(20, 82).addBox(2.3F, -1.0F, 0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(24, 82).addBox(3.8F, -1.0F, 0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(28, 82).addBox(5.3F, 0.0F, 0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition drawer5 = body.addOrReplaceChild("drawer5", CubeListBuilder.create()
                .texOffs(16, 88).addBox(0.0F, 0.0F, -1.0F, 7.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(30, 62).addBox(0.0F, 1.0F, 0.0F, 7.0F, 3.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.0F, -8.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition in5 = drawer5.addOrReplaceChild("in5", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(32, 88).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(54, 0).addBox(-4.0F, -10.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(60, 62).addBox(-4.5F, -11.0F, -4.5F, 9.0F, 2.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(72, 88).addBox(-4.0F, -9.6F, -7.0F, 8.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -20.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(62, 39).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-11.0F, -15.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(78, 39).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(44, 88).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(48, 88).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(52, 88).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(90, 39).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(11.0F, -15.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(106, 39).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(56, 88).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(60, 88).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(64, 88).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(0, 73).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(86, 0).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(32, 82).addBox(1.0F, -11.0F, -20.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(68, 88).addBox(4.0F, -10.0F, -19.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(34, 73).addBox(8.0F, -4.0F, -20.0F, 7.0F, 4.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(120, 88).addBox(10.0F, -6.0F, -18.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(104, 88).addBox(-4.0F, -1.0F, -0.5F, 7.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(94, 88).addBox(3.0F, -1.0F, -1.5F, 2.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition foreman_foundry() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.0F, -4.0F, -4.5F, 14.0F, 15.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition waist = root.addOrReplaceChild("waist", CubeListBuilder.create()
                .texOffs(36, 24).addBox(-7.0F, -5.0F, -4.5F, 14.0F, 5.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(46, 0).addBox(-8.0F, -7.0F, -5.0F, 16.0F, 7.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(0, 39).addBox(-8.5F, -7.5F, -5.5F, 17.0F, 2.0F, 11.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(74, 65).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(56, 39).addBox(-4.5F, -6.0F, -4.5F, 9.0F, 4.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -7.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition crown = head.addOrReplaceChild("crown", CubeListBuilder.create()
                .texOffs(0, 24).addBox(-4.5F, -6.0F, -4.5F, 9.0F, 6.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(0, 52).addBox(-5.0F, -9.0F, -5.0F, 10.0F, 3.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(0, 74).addBox(-4.5F, -6.5F, -8.0F, 9.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(40, 52).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.5F, -5.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(56, 52).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(26, 74).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(30, 74).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(34, 74).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(68, 52).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(8.5F, -5.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(84, 52).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(38, 74).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(42, 74).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(46, 74).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition tool = left_fore.addOrReplaceChild("tool", CubeListBuilder.create()
                .texOffs(96, 52).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, 1.4F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(0, 65).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(82, 24).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(50, 74).addBox(8.0F, -2.0F, -20.0F, 8.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(70, 74).addBox(8.0F, -2.0F, -16.0F, 8.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(34, 65).addBox(9.0F, -3.0F, -21.0F, 2.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(54, 65).addBox(13.0F, -3.0F, -21.0F, 2.0F, 1.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(90, 65).addBox(-3.0F, -1.0F, -2.5F, 6.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition tapper_foundry() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, -4.0F, -3.0F, 10.0F, 15.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(32, 0).addBox(-7.0F, -14.0F, -4.0F, 14.0F, 10.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(80, 35).addBox(-2.0F, -17.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.0F, 13.0F, 0.0F, 0.08F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(76, 0).addBox(-4.5F, -8.0F, -4.5F, 9.0F, 8.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(96, 35).addBox(-3.0F, -10.0F, -2.0F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(4, 44).addBox(1.0F, -9.0F, 0.0F, 3.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -16.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(0, 35).addBox(-4.0F, 0.0F, -6.5F, 8.0F, 2.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 2.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition pour = head.addOrReplaceChild("pour", CubeListBuilder.create()
                .texOffs(32, 21).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 10.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 1.0F, -7.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(42, 21).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.5F, -12.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(54, 21).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(106, 35).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(110, 35).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(114, 35).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(62, 21).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.5F, -12.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(74, 21).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(118, 35).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(122, 35).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 44).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(30, 35).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 21).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(108, 21).addBox(8.0F, -5.0F, -21.0F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(64, 35).addBox(12.0F, -5.0F, -16.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create(), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition bucket = root.addOrReplaceChild("bucket", CubeListBuilder.create()
                .texOffs(82, 21).addBox(-3.5F, -4.0F, -3.0F, 7.0F, 4.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, 8.0F, -11.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition tinker_foundry() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.0F, -13.0F, -5.0F, 14.0F, 24.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(0, 34).addBox(-8.0F, -14.0F, -5.5F, 16.0F, 4.0F, 11.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.04F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-6.0F, -10.0F, -6.0F, 12.0F, 10.0F, 12.0F, new CubeDeformation(0.0F))
                .texOffs(8, 77).addBox(-6.0F, -4.5F, -6.3F, 12.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -14.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition crank = head.addOrReplaceChild("crank", CubeListBuilder.create()
                .texOffs(54, 77).addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(122, 62).addBox(-2.5F, -0.5F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(60, 77).addBox(-4.5F, 3.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.0F, -5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition lidd = head.addOrReplaceChild("lidd", CubeListBuilder.create()
                .texOffs(0, 49).addBox(-6.0F, -1.0F, -12.0F, 12.0F, 1.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -10.0F, 6.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition spring = head.addOrReplaceChild("spring", CubeListBuilder.create()
                .texOffs(0, 71).addBox(-2.5F, -1.0F, -2.5F, 5.0F, 1.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(20, 71).addBox(-1.9F, -2.6F, -1.9F, 5.0F, 1.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(40, 71).addBox(-2.5F, -4.2F, -2.5F, 5.0F, 1.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(60, 71).addBox(-1.9F, -5.8F, -1.9F, 5.0F, 1.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(80, 71).addBox(-2.5F, -7.4F, -2.5F, 5.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -9.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition jack = head.addOrReplaceChild("jack", CubeListBuilder.create()
                .texOffs(54, 34).addBox(-3.5F, -7.0F, -3.5F, 7.0F, 7.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(0, 62).addBox(-5.0F, -1.0F, -4.0F, 10.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(84, 62).addBox(-5.0F, -8.0F, -1.0F, 2.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(94, 62).addBox(3.0F, -8.0F, -1.0F, 2.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -9.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(48, 49).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.5F, -11.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(64, 49).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(112, 71).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(116, 71).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(120, 71).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(76, 49).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.5F, -11.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(92, 49).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(124, 71).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 77).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(4, 77).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(36, 62).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(82, 34).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(70, 62).addBox(9.0F, -6.0F, -19.0F, 4.0F, 5.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(100, 71).addBox(9.5F, -9.0F, -19.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(32, 77).addBox(9.0F, -1.0F, -19.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(40, 77).addBox(12.0F, -1.0F, -19.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(48, 77).addBox(10.5F, -5.0F, -16.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(104, 62).addBox(-2.5F, -3.0F, -2.0F, 5.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition baker_road() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -12.0F, -5.0F, 16.0F, 23.0F, 11.0F, new CubeDeformation(0.0F))
                .texOffs(36, 68).addBox(-3.0F, -14.0F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.05F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(72, 34).addBox(-7.0F, -4.0F, -7.0F, 14.0F, 4.0F, 14.0F, new CubeDeformation(0.0F))
                .texOffs(54, 0).addBox(-8.0F, -8.0F, -8.0F, 16.0F, 4.0F, 16.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -13.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition bird0 = head.addOrReplaceChild("bird0", CubeListBuilder.create()
                .texOffs(60, 68).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(72, 68).addBox(-2.0F, -6.0F, -2.5F, 4.0F, 4.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(0, 99).addBox(-0.5F, -4.5F, -5.5F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -5.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition bird1 = head.addOrReplaceChild("bird1", CubeListBuilder.create()
                .texOffs(90, 68).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(102, 68).addBox(-2.0F, -6.0F, -2.5F, 4.0F, 4.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(8, 99).addBox(-0.5F, -4.5F, -5.5F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(110, 90).addBox(-1.5F, -5.5F, -8.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -5.0F, -5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition bird2 = head.addOrReplaceChild("bird2", CubeListBuilder.create()
                .texOffs(0, 81).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(12, 81).addBox(-2.0F, -6.0F, -2.5F, 4.0F, 4.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(16, 99).addBox(-0.5F, -4.5F, -5.5F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -5.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition bird3 = head.addOrReplaceChild("bird3", CubeListBuilder.create()
                .texOffs(30, 81).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(42, 81).addBox(-2.0F, -6.0F, -2.5F, 4.0F, 4.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(24, 99).addBox(-0.5F, -4.5F, -5.5F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.0F, -5.0F, 1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition bird4 = head.addOrReplaceChild("bird4", CubeListBuilder.create()
                .texOffs(60, 81).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(72, 81).addBox(-2.0F, -6.0F, -2.5F, 4.0F, 4.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(32, 99).addBox(-0.5F, -4.5F, -5.5F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0F, -5.0F, 1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition crust = head.addOrReplaceChild("crust", CubeListBuilder.create()
                .texOffs(0, 34).addBox(-9.0F, -2.0F, -17.0F, 18.0F, 2.0F, 18.0F, new CubeDeformation(0.0F))
                .texOffs(0, 54).addBox(-6.0F, -4.0F, -14.0F, 12.0F, 2.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -8.0F, 8.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(80, 54).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.0F, -10.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(100, 54).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(24, 90).addBox(-2.5F, 8.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(0, 68).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(8.0F, -10.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(20, 68).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(44, 90).addBox(-2.5F, 8.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(90, 81).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(48, 54).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(64, 90).addBox(0.0F, -8.0F, -21.0F, 6.0F, 2.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(0, 90).addBox(9.0F, -3.0F, -20.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(122, 90).addBox(11.0F, -7.0F, -17.5F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(88, 90).addBox(-3.0F, -2.0F, -2.5F, 6.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition gardener_road() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -12.0F, -5.0F, 16.0F, 23.0F, 11.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.04F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(54, 0).addBox(-8.0F, -17.0F, -5.0F, 1.0F, 17.0F, 11.0F, new CubeDeformation(0.0F))
                .texOffs(78, 0).addBox(7.0F, -17.0F, -5.0F, 1.0F, 17.0F, 11.0F, new CubeDeformation(0.0F))
                .texOffs(0, 34).addBox(-7.0F, -17.0F, 5.0F, 14.0F, 17.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 52).addBox(-8.0F, -18.0F, -6.0F, 16.0F, 2.0F, 12.0F, new CubeDeformation(0.0F))
                .texOffs(0, 66).addBox(-8.0F, -1.0F, -6.0F, 16.0F, 1.0F, 12.0F, new CubeDeformation(0.0F))
                .texOffs(80, 79).addBox(-3.5F, -23.0F, -1.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(12, 92).addBox(-4.0F, -25.0F, -1.5F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(58, 79).addBox(-1.5F, -25.0F, -1.0F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(20, 92).addBox(-2.0F, -27.0F, -1.5F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(62, 79).addBox(0.5F, -24.0F, -1.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(28, 92).addBox(0.0F, -26.0F, -1.5F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(84, 79).addBox(2.5F, -23.0F, -1.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(36, 92).addBox(2.0F, -25.0F, -1.5F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition twig0 = head.addOrReplaceChild("twig0", CubeListBuilder.create()
                .texOffs(16, 79).addBox(-0.5F, -9.0F, -0.5F, 1.0F, 9.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(30, 98).addBox(-4.5F, -5.0F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(68, 92).addBox(-4.5F, -8.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.0F, -18.0F, 0.0F, 0.0F, 0.0F, -0.45F));
        PartDefinition twig1 = head.addOrReplaceChild("twig1", CubeListBuilder.create()
                .texOffs(20, 79).addBox(-0.5F, -9.0F, -0.5F, 1.0F, 9.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(40, 98).addBox(0.5F, -5.0F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(72, 92).addBox(3.5F, -8.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.0F, -18.0F, 0.0F, 0.0F, 0.0F, 0.45F));
        PartDefinition captive = head.addOrReplaceChild("captive", CubeListBuilder.create()
                .texOffs(30, 34).addBox(-4.5F, -5.0F, -4.0F, 9.0F, 10.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition grip0 = captive.addOrReplaceChild("grip0", CubeListBuilder.create()
                .texOffs(76, 92).addBox(-1.5F, -3.0F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(86, 92).addBox(-1.5F, -1.5F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(96, 92).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(106, 92).addBox(-1.5F, 1.5F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.0F, 4.0F, -5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition grip1 = captive.addOrReplaceChild("grip1", CubeListBuilder.create()
                .texOffs(116, 92).addBox(-1.5F, -3.0F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(0, 98).addBox(-1.5F, -1.5F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(10, 98).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(20, 98).addBox(-1.5F, 1.5F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.0F, 4.0F, -5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition door = head.addOrReplaceChild("door", CubeListBuilder.create()
                .texOffs(64, 34).addBox(0.0F, -15.0F, -0.5F, 16.0F, 15.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.0F, -1.0F, -5.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(56, 66).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.5F, -10.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(76, 66).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(44, 92).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(48, 92).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(52, 92).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(92, 66).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(8.5F, -10.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(112, 66).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(56, 92).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(60, 92).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(64, 92).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(24, 79).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(56, 52).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(88, 79).addBox(0.0F, -8.3F, -21.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(100, 79).addBox(3.5F, -8.3F, -21.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(112, 79).addBox(0.0F, -8.3F, -17.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 92).addBox(3.5F, -8.3F, -17.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 79).addBox(9.0F, -9.0F, -19.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(50, 98).addBox(-3.5F, -1.0F, -1.0F, 7.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(66, 79).addBox(-1.0F, -1.3F, -3.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition mason_road() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-13.0F, -14.0F, 0.0F, 26.0F, 14.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 24.0F, 1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition chest = body.addOrReplaceChild("chest", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-14.0F, -13.0F, 0.0F, 28.0F, 13.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -14.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = chest.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(74, 44).addBox(-4.0F, -3.0F, 0.0F, 8.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(58, 16).addBox(-11.0F, -15.0F, 0.0F, 22.0F, 13.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -13.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition eye0 = head.addOrReplaceChild("eye0", CubeListBuilder.create()
                .texOffs(0, 44).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.0F, -10.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition eye1 = head.addOrReplaceChild("eye1", CubeListBuilder.create()
                .texOffs(14, 44).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.0F, -10.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(104, 16).addBox(-4.0F, -1.0F, 0.0F, 8.0F, 13.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-12.0F, -11.0F, -0.5F, -1.15F, 0.0F, -0.1F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(50, 30).addBox(-3.5F, 0.0F, 0.0F, 7.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(92, 44).addBox(-5.0F, 8.0F, 0.0F, 10.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(114, 44).addBox(-5.5F, 10.0F, 0.0F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(120, 44).addBox(-3.1F, 12.0F, 0.0F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 51).addBox(-0.7F, 12.0F, 0.0F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(6, 51).addBox(1.7F, 12.0F, 0.0F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(12, 51).addBox(4.1F, 10.0F, 0.0F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, -0.6F, 0.0F, -0.25F));
        PartDefinition left_arm = chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(0, 30).addBox(-4.0F, -1.0F, 0.0F, 8.0F, 13.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(12.0F, -11.0F, -0.5F, -1.15F, 0.0F, 0.1F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(66, 30).addBox(-3.5F, 0.0F, 0.0F, 7.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(18, 51).addBox(-5.0F, 8.0F, 0.0F, 10.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(40, 51).addBox(-5.5F, 10.0F, 0.0F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(46, 51).addBox(-3.1F, 12.0F, 0.0F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(52, 51).addBox(-0.7F, 12.0F, 0.0F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(58, 51).addBox(1.7F, 12.0F, 0.0F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(64, 51).addBox(4.1F, 10.0F, 0.0F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, -0.6F, 0.0F, 0.25F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(82, 30).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(18, 30).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(50, 44).addBox(0.0F, -8.0F, -21.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(62, 44).addBox(3.0F, -8.0F, -18.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(28, 44).addBox(-3.0F, -2.0F, -2.5F, 6.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition roller = counter.addOrReplaceChild("roller", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(12.0F, -4.0F, -17.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition fletcher_road() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.0F, -9.0F, -4.0F, 14.0F, 20.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.05F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(114, 62).addBox(-2.0F, 9.0F, -1.0F, 4.0F, 5.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(80, 0).addBox(-10.0F, -10.0F, -2.0F, 20.0F, 20.0F, 0.0F, new CubeDeformation(0.0F))
                .texOffs(0, 28).addBox(-10.0F, -10.0F, 2.1F, 20.0F, 20.0F, 0.0F, new CubeDeformation(0.0F))
                .texOffs(44, 0).addBox(-7.0F, -9.0F, -1.9F, 14.0F, 18.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(80, 28).addBox(-9.0F, -7.0F, -1.9F, 18.0F, 14.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(40, 28).addBox(-8.0F, -8.0F, -1.9F, 16.0F, 16.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -21.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition ball = head.addOrReplaceChild("ball", CubeListBuilder.create()
                .texOffs(0, 48).addBox(-7.0F, -7.0F, 0.0F, 14.0F, 14.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -2.2F, 0.0F, 0.0F, 0.0F));
        PartDefinition pupil = ball.addOrReplaceChild("pupil", CubeListBuilder.create()
                .texOffs(0, 72).addBox(-4.0F, -4.0F, 0.0F, 8.0F, 8.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.3F, 0.0F, 0.0F, 0.0F));
        PartDefinition lid_up = head.addOrReplaceChild("lid_up", CubeListBuilder.create()
                .texOffs(40, 72).addBox(-7.0F, 0.0F, 0.0F, 14.0F, 7.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -7.0F, -2.8F, 0.0F, 0.0F, 0.0F));
        PartDefinition lid_down = head.addOrReplaceChild("lid_down", CubeListBuilder.create()
                .texOffs(68, 72).addBox(-7.0F, -7.0F, 0.0F, 14.0F, 7.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 7.0F, -2.8F, 0.0F, 0.0F, 0.0F));
        PartDefinition shaft0 = head.addOrReplaceChild("shaft0", CubeListBuilder.create()
                .texOffs(0, 62).addBox(-0.5F, -0.5F, -9.0F, 1.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(96, 72).addBox(-0.5F, -1.5F, -10.0F, 1.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.0F, -4.0F, -2.0F, 0.25F, 0.5F, 0.0F));
        PartDefinition shaft1 = head.addOrReplaceChild("shaft1", CubeListBuilder.create()
                .texOffs(20, 62).addBox(-0.5F, -0.5F, -9.0F, 1.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(106, 72).addBox(-0.5F, -1.5F, -10.0F, 1.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.0F, -7.0F, -2.0F, 0.35F, -0.4F, 0.0F));
        PartDefinition shaft2 = head.addOrReplaceChild("shaft2", CubeListBuilder.create()
                .texOffs(40, 62).addBox(-0.5F, -0.5F, -9.0F, 1.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(116, 72).addBox(-0.5F, -1.5F, -10.0F, 1.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(8.0F, 4.0F, -2.0F, -0.2F, -0.5F, 0.0F));
        PartDefinition shaft3 = head.addOrReplaceChild("shaft3", CubeListBuilder.create()
                .texOffs(60, 62).addBox(-0.5F, -0.5F, -9.0F, 1.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(0, 80).addBox(-0.5F, -1.5F, -10.0F, 1.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.0F, 7.0F, -2.0F, -0.3F, 0.35F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(60, 48).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.5F, -7.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(76, 48).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(10, 80).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(14, 80).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(18, 80).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(88, 48).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.5F, -7.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(104, 48).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(22, 80).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(26, 80).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(30, 80).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(80, 62).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(28, 48).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(84, 80).addBox(0.0F, -8.0F, -21.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(34, 80).addBox(-1.0F, -10.0F, -21.0F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(88, 80).addBox(2.0F, -8.0F, -19.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(42, 80).addBox(1.0F, -10.0F, -19.0F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(92, 80).addBox(4.0F, -8.0F, -21.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(50, 80).addBox(3.0F, -10.0F, -21.0F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(96, 80).addBox(5.0F, -8.0F, -18.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(58, 80).addBox(4.0F, -10.0F, -18.0F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(100, 80).addBox(1.0F, -8.0F, -17.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(66, 80).addBox(0.0F, -10.0F, -17.0F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(16, 72).addBox(9.0F, -2.0F, -20.0F, 6.0F, 2.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(104, 80).addBox(-4.0F, -1.0F, 0.0F, 9.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(74, 80).addBox(4.0F, -1.0F, -1.0F, 2.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition painter_road() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.0F, -12.0F, -4.0F, 14.0F, 23.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.04F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 98).addBox(-3.0F, -2.0F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(46, 0).addBox(-7.0F, -18.0F, -5.0F, 14.0F, 16.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition sheet0 = head.addOrReplaceChild("sheet0", CubeListBuilder.create()
                .texOffs(94, 0).addBox(-8.5F, 0.0F, 0.0F, 17.0F, 18.0F, 0.0F, new CubeDeformation(0.0F))
                .texOffs(0, 32).addBox(-8.5F, 0.0F, 0.15F, 17.0F, 18.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -19.0F, -6.35F, 0.0F, 0.0F, 0.0F));
        PartDefinition sheet1 = head.addOrReplaceChild("sheet1", CubeListBuilder.create()
                .texOffs(34, 32).addBox(-8.5F, 0.0F, 0.0F, 17.0F, 18.0F, 0.0F, new CubeDeformation(0.0F))
                .texOffs(68, 32).addBox(-8.5F, 0.0F, 0.15F, 17.0F, 18.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -19.0F, -6.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition sheet2 = head.addOrReplaceChild("sheet2", CubeListBuilder.create()
                .texOffs(0, 50).addBox(-8.5F, 0.0F, 0.0F, 17.0F, 18.0F, 0.0F, new CubeDeformation(0.0F))
                .texOffs(34, 50).addBox(-8.5F, 0.0F, 0.15F, 17.0F, 18.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -19.0F, -5.65F, 0.0F, 0.0F, 0.0F));
        PartDefinition sheet3 = head.addOrReplaceChild("sheet3", CubeListBuilder.create()
                .texOffs(68, 50).addBox(-8.5F, 0.0F, 0.0F, 17.0F, 18.0F, 0.0F, new CubeDeformation(0.0F))
                .texOffs(0, 68).addBox(-8.5F, 0.0F, 0.15F, 17.0F, 18.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -19.0F, -5.3F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(66, 68).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.5F, -10.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(82, 68).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(100, 98).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(104, 98).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(108, 98).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(94, 68).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.5F, -10.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(110, 68).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(112, 98).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(116, 98).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(120, 98).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition tool = right_fore.addOrReplaceChild("tool", CubeListBuilder.create()
                .texOffs(96, 86).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(58, 98).addBox(-2.5F, -1.0F, -11.0F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.5F, 0.0F, 0.6F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(24, 98).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(34, 68).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 86).addBox(9.0F, -3.0F, -21.0F, 3.0F, 3.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(24, 86).addBox(12.0F, -3.0F, -21.0F, 3.0F, 3.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(48, 86).addBox(9.0F, -6.0F, -21.0F, 3.0F, 3.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(72, 86).addBox(12.0F, -6.0F, -21.0F, 3.0F, 3.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(76, 98).addBox(-3.5F, -1.0F, -2.5F, 7.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition smith_road() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-9.0F, -12.0F, -5.0F, 18.0F, 23.0F, 11.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.05F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(58, 0).addBox(-4.5F, -11.0F, -4.0F, 9.0F, 11.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(20, 34).addBox(-13.0F, -2.0F, -6.0F, 26.0F, 3.0F, 12.0F, new CubeDeformation(0.0F))
                .texOffs(110, 50).addBox(-15.0F, -3.0F, -2.0F, 3.0F, 5.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(0, 64).addBox(12.0F, -3.0F, -2.0F, 3.0F, 5.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition jaw_front = head.addOrReplaceChild("jaw_front", CubeListBuilder.create()
                .texOffs(96, 34).addBox(-13.0F, -13.0F, -1.0F, 2.0F, 13.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(88, 64).addBox(-11.0F, -16.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(110, 79).addBox(-11.0F, -12.0F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(48, 86).addBox(-8.0F, -11.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(118, 79).addBox(-11.0F, -8.0F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(54, 86).addBox(-8.0F, -7.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 83).addBox(-11.0F, -4.0F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(60, 86).addBox(-8.0F, -3.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(104, 34).addBox(11.0F, -13.0F, -1.0F, 2.0F, 13.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(96, 64).addBox(9.0F, -16.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(8, 83).addBox(8.0F, -12.0F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(66, 86).addBox(6.0F, -11.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(16, 83).addBox(8.0F, -8.0F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(72, 86).addBox(6.0F, -7.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(24, 83).addBox(8.0F, -4.0F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(78, 86).addBox(6.0F, -3.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(16, 73).addBox(-9.0F, -18.0F, -1.0F, 18.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(56, 73).addBox(-8.0F, -16.0F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(32, 83).addBox(-7.5F, -13.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(62, 73).addBox(-4.4F, -16.0F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(36, 83).addBox(-3.9F, -13.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(68, 73).addBox(-0.8F, -16.0F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(40, 83).addBox(-0.3F, -13.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(74, 73).addBox(2.8F, -16.0F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(44, 83).addBox(3.3F, -13.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(80, 73).addBox(6.4F, -16.0F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(48, 83).addBox(6.9F, -13.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.0F, -1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition jaw_back = head.addOrReplaceChild("jaw_back", CubeListBuilder.create()
                .texOffs(112, 34).addBox(-13.0F, -13.0F, -1.0F, 2.0F, 13.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(104, 64).addBox(-11.0F, -16.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(52, 83).addBox(-11.0F, -12.0F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(84, 86).addBox(-8.0F, -11.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(60, 83).addBox(-11.0F, -8.0F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(90, 86).addBox(-8.0F, -7.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(68, 83).addBox(-11.0F, -4.0F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(96, 86).addBox(-8.0F, -3.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(120, 34).addBox(11.0F, -13.0F, -1.0F, 2.0F, 13.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(112, 64).addBox(9.0F, -16.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(76, 83).addBox(8.0F, -12.0F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(102, 86).addBox(6.0F, -11.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(84, 83).addBox(8.0F, -8.0F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(108, 86).addBox(6.0F, -7.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(92, 83).addBox(8.0F, -4.0F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(114, 86).addBox(6.0F, -3.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(86, 73).addBox(-9.0F, -18.0F, -1.0F, 18.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(0, 79).addBox(-8.0F, -16.0F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(100, 83).addBox(-7.5F, -13.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(6, 79).addBox(-4.4F, -16.0F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(104, 83).addBox(-3.9F, -13.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(12, 79).addBox(-0.8F, -16.0F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(108, 83).addBox(-0.3F, -13.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(18, 79).addBox(2.8F, -16.0F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(112, 83).addBox(3.3F, -13.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(24, 79).addBox(6.4F, -16.0F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(116, 83).addBox(6.9F, -13.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.0F, 1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(94, 0).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 11.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-10.0F, -9.0F, 0.0F, -0.62F, 0.0F, 0.1F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(32, 50).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(14, 64).addBox(-2.5F, 7.0F, -2.5F, 5.0F, 4.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, -0.95F, 0.0F, -0.24F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(0, 34).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 11.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(10.0F, -9.0F, 0.0F, -0.62F, 0.0F, -0.1F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(48, 50).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(34, 64).addBox(-2.5F, 7.0F, -2.5F, 5.0F, 4.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, -0.95F, 0.0F, 0.24F));
        PartDefinition tool = right_fore.addOrReplaceChild("tool", CubeListBuilder.create()
                .texOffs(64, 50).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(0, 73).addBox(-2.5F, -1.5F, -10.0F, 5.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(54, 64).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 50).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 86).addBox(0.0F, -7.0F, -21.0F, 6.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(50, 79).addBox(0.0F, -7.0F, -19.0F, 2.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(60, 79).addBox(4.0F, -7.0F, -19.0F, 2.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(16, 86).addBox(0.0F, -8.0F, -20.0F, 6.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(70, 79).addBox(0.0F, -8.0F, -18.0F, 2.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(80, 79).addBox(4.0F, -8.0F, -18.0F, 2.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(32, 86).addBox(0.0F, -9.0F, -19.0F, 6.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(90, 79).addBox(0.0F, -9.0F, -17.0F, 2.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(100, 79).addBox(4.0F, -9.0F, -17.0F, 2.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(86, 50).addBox(9.0F, -4.0F, -20.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(0, 89).addBox(-3.0F, -1.0F, -2.0F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(30, 79).addBox(-3.0F, -1.0F, -1.0F, 2.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(40, 79).addBox(1.0F, -1.0F, -1.0F, 2.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition brewer_road() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.0F, -12.0F, -4.0F, 14.0F, 23.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(20, 77).addBox(-6.0F, 0.0F, -5.5F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(28, 77).addBox(-1.5F, 0.0F, -5.5F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(36, 77).addBox(3.0F, 0.0F, -5.5F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.04F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(46, 0).addBox(-4.0F, -11.0F, -4.0F, 8.0F, 11.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 32).addBox(-8.0F, -12.0F, -8.0F, 16.0F, 1.0F, 16.0F, new CubeDeformation(0.0F))
                .texOffs(78, 0).addBox(-5.0F, -21.0F, -5.0F, 10.0F, 9.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leech0 = head.addOrReplaceChild("leech0", CubeListBuilder.create()
                .texOffs(62, 61).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.0F, -11.0F, -3.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition mid0 = leech0.addOrReplaceChild("mid0", CubeListBuilder.create()
                .texOffs(56, 49).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition end0 = mid0.addOrReplaceChild("end0", CubeListBuilder.create()
                .texOffs(70, 61).addBox(-2.5F, -1.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leech1 = head.addOrReplaceChild("leech1", CubeListBuilder.create()
                .texOffs(90, 61).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.8F, -11.0F, -6.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition mid1 = leech1.addOrReplaceChild("mid1", CubeListBuilder.create()
                .texOffs(68, 49).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition end1 = mid1.addOrReplaceChild("end1", CubeListBuilder.create()
                .texOffs(98, 61).addBox(-2.5F, -1.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leech2 = head.addOrReplaceChild("leech2", CubeListBuilder.create()
                .texOffs(118, 61).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.3F, -11.0F, -7.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition mid2 = leech2.addOrReplaceChild("mid2", CubeListBuilder.create()
                .texOffs(80, 49).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition end2 = mid2.addOrReplaceChild("end2", CubeListBuilder.create()
                .texOffs(0, 70).addBox(-2.5F, -1.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leech3 = head.addOrReplaceChild("leech3", CubeListBuilder.create()
                .texOffs(20, 70).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.3F, -11.0F, -7.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition mid3 = leech3.addOrReplaceChild("mid3", CubeListBuilder.create()
                .texOffs(92, 49).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition end3 = mid3.addOrReplaceChild("end3", CubeListBuilder.create()
                .texOffs(28, 70).addBox(-2.5F, -1.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leech4 = head.addOrReplaceChild("leech4", CubeListBuilder.create()
                .texOffs(48, 70).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.8F, -11.0F, -6.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition mid4 = leech4.addOrReplaceChild("mid4", CubeListBuilder.create()
                .texOffs(104, 49).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition end4 = mid4.addOrReplaceChild("end4", CubeListBuilder.create()
                .texOffs(56, 70).addBox(-2.5F, -1.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leech5 = head.addOrReplaceChild("leech5", CubeListBuilder.create()
                .texOffs(76, 70).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.0F, -11.0F, -3.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition mid5 = leech5.addOrReplaceChild("mid5", CubeListBuilder.create()
                .texOffs(116, 49).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition end5 = mid5.addOrReplaceChild("end5", CubeListBuilder.create()
                .texOffs(84, 70).addBox(-2.5F, -1.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leech6 = head.addOrReplaceChild("leech6", CubeListBuilder.create()
                .texOffs(104, 70).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -11.0F, -5.2F, 0.0F, 0.0F, 0.0F));
        PartDefinition mid6 = leech6.addOrReplaceChild("mid6", CubeListBuilder.create()
                .texOffs(0, 61).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition end6 = mid6.addOrReplaceChild("end6", CubeListBuilder.create()
                .texOffs(0, 77).addBox(-2.5F, -1.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 49).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.5F, -10.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(16, 49).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(76, 77).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(80, 77).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(84, 77).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(28, 49).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.5F, -10.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(44, 49).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(88, 77).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(92, 77).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(96, 77).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(12, 61).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(88, 32).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(44, 77).addBox(0.0F, -10.0F, -21.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(100, 77).addBox(0.5F, -11.0F, -20.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(52, 77).addBox(3.0F, -10.0F, -21.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(104, 77).addBox(3.5F, -11.0F, -20.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(60, 77).addBox(1.0F, -10.0F, -18.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(108, 77).addBox(1.5F, -11.0F, -17.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(68, 77).addBox(4.0F, -10.0F, -18.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(112, 77).addBox(4.5F, -11.0F, -17.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(64, 32).addBox(9.0F, -9.0F, -20.0F, 6.0F, 9.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(46, 61).addBox(-2.0F, -4.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition collector_road() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -13.0F, -5.0F, 16.0F, 24.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(0, 34).addBox(-10.0F, -14.0F, -5.0F, 20.0F, 5.0F, 11.0F, new CubeDeformation(0.0F))
                .texOffs(62, 34).addBox(-6.5F, -20.0F, -4.0F, 1.0F, 7.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(82, 34).addBox(5.5F, -20.0F, -4.0F, 1.0F, 7.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(30, 79).addBox(-6.0F, -21.0F, 4.0F, 12.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(56, 79).addBox(-3.0F, -16.0F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.05F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(80, 50).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-9.0F, -10.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(100, 50).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(122, 79).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 89).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(4, 89).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(0, 66).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(9.0F, -10.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(20, 66).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(8, 89).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(12, 89).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(16, 89).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(80, 79).addBox(-14.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(20, 89).addBox(-13.0F, -4.0F, -18.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(28, 89).addBox(-10.5F, -3.0F, -17.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(114, 79).addBox(-8.0F, -5.0F, -18.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(52, 0).addBox(-4.0F, -8.0F, -22.0F, 14.0F, 8.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create(), PartPose.offsetAndRotation(-8.5F, -1.0F, -13.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition lidd = counter.addOrReplaceChild("lidd", CubeListBuilder.create()
                .texOffs(32, 50).addBox(-7.0F, -4.0F, -10.0F, 14.0F, 4.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0F, -8.0F, -12.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = counter.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 50).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(72, 66).addBox(-6.0F, -9.0F, -5.0F, 12.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(36, 89).addBox(-6.0F, -12.0F, -5.0F, 12.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(36, 66).addBox(-6.0F, -12.0F, -4.0F, 1.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(54, 66).addBox(5.0F, -12.0F, -4.0F, 1.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 79).addBox(-4.0F, -12.0F, -4.0F, 8.0F, 3.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0F, -2.0F, -17.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition baker_crypt() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.0F, -12.0F, -4.0F, 14.0F, 22.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(72, 53).addBox(-7.5F, 1.0F, -4.5F, 15.0F, 2.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.05F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(46, 0).addBox(-6.0F, -14.0F, -5.0F, 12.0F, 14.0F, 11.0F, new CubeDeformation(0.0F))
                .texOffs(0, 31).addBox(-5.0F, -13.0F, -4.0F, 10.0F, 13.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(0, 67).addBox(-4.5F, -12.5F, 3.5F, 9.0F, 12.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition veil = head.addOrReplaceChild("veil", CubeListBuilder.create()
                .texOffs(38, 31).addBox(-5.0F, 0.0F, 0.0F, 10.0F, 15.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -13.0F, -5.2F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(32, 53).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.5F, -9.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(58, 31).addBox(-3.0F, -1.0F, -3.0F, 6.0F, 9.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(18, 67).addBox(-3.5F, 8.0F, -3.5F, 7.0F, 3.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(52, 53).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.5F, -9.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(82, 31).addBox(-3.0F, -1.0F, -3.0F, 6.0F, 9.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(46, 67).addBox(-3.5F, 8.0F, -3.5F, 7.0F, 3.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(74, 67).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 53).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(108, 67).addBox(0.0F, -8.0F, -21.5F, 3.0F, 3.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(22, 79).addBox(3.0F, -8.0F, -21.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(34, 79).addBox(3.0F, -8.5F, -18.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition dough = counter.addOrReplaceChild("dough", CubeListBuilder.create()
                .texOffs(0, 79).addBox(-3.0F, -3.0F, -2.5F, 6.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(46, 79).addBox(-2.0F, -4.0F, -1.5F, 4.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(60, 79).addBox(-2.5F, -4.1F, -1.0F, 2.0F, 0.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(70, 79).addBox(0.5F, -4.1F, -1.0F, 2.0F, 0.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -14.5F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition gardener_crypt() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.5F, -13.0F, 1.0F, 3.0F, 24.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 40).addBox(-5.5F, -12.0F, -4.0F, 11.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(38, 40).addBox(-6.0F, -9.0F, -4.0F, 12.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(78, 40).addBox(-5.5F, -6.0F, -4.0F, 11.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 49).addBox(-5.0F, -3.0F, -4.0F, 10.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(36, 49).addBox(-4.5F, 0.0F, -4.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(20, 0).addBox(-4.5F, -11.5F, -3.0F, 9.0F, 14.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(46, 27).addBox(-5.0F, 3.0F, -3.5F, 10.0F, 3.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(104, 49).addBox(-5.0F, 5.0F, -2.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(112, 49).addBox(-2.0F, 5.0F, -4.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(120, 49).addBox(1.0F, 5.0F, -2.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(0, 58).addBox(4.0F, 5.0F, -4.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(8, 58).addBox(-3.0F, 5.0F, 2.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(16, 58).addBox(3.0F, 5.0F, 2.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.05F, 0.0F, 0.0F));
        PartDefinition back = body.addOrReplaceChild("back", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -12.0F, 3.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition up0 = back.addOrReplaceChild("up0", CubeListBuilder.create()
                .texOffs(58, 0).addBox(-1.0F, -15.0F, -1.0F, 2.0F, 15.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.6F, 0.0F, 0.0F, 0.0F, 0.0F, -0.22F));
        PartDefinition up4 = back.addOrReplaceChild("up4", CubeListBuilder.create()
                .texOffs(12, 0).addBox(-1.0F, -19.0F, -1.0F, 2.0F, 19.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.2F, 0.0F, 0.0F, 0.0F, 0.0F, -0.05F));
        PartDefinition up9 = back.addOrReplaceChild("up9", CubeListBuilder.create()
                .texOffs(50, 0).addBox(-1.0F, -17.0F, -1.0F, 2.0F, 17.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.8F, 0.0F, 0.0F, 0.0F, 0.0F, 0.12F));
        PartDefinition up12 = back.addOrReplaceChild("up12", CubeListBuilder.create()
                .texOffs(66, 0).addBox(-1.0F, -12.0F, -1.0F, 2.0F, 12.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.6F, 0.0F, 0.0F, 0.0F, 0.0F, 0.3F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 27).addBox(-4.0F, -8.0F, -3.5F, 8.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -13.0F, -0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition head_eyes = head.addOrReplaceChild("head_eyes", CubeListBuilder.create()
                .texOffs(32, 66).addBox(-4.0F, -8.0F, 0.0F, 8.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -3.62F, 0.0F, 0.0F, 0.0F));
        PartDefinition head_jaw = head.addOrReplaceChild("head_jaw", CubeListBuilder.create()
                .texOffs(92, 58).addBox(-3.0F, 0.0F, -5.6F, 6.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.4F, 2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition sprout0 = head.addOrReplaceChild("sprout0", CubeListBuilder.create()
                .texOffs(24, 58).addBox(-1.0F, -1.0F, -5.0F, 2.0F, 2.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.5F, -5.5F, -2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition twist0 = sprout0.addOrReplaceChild("twist0", CubeListBuilder.create()
                .texOffs(114, 58).addBox(-0.5F, -0.5F, -5.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition feel0_0 = twist0.addOrReplaceChild("feel0_0", CubeListBuilder.create()
                .texOffs(52, 66).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, 0.5F, -0.55F, 0.0F));
        PartDefinition feel0_1 = twist0.addOrReplaceChild("feel0_1", CubeListBuilder.create()
                .texOffs(62, 66).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, -0.3F, 0.0F, 0.0F));
        PartDefinition feel0_2 = twist0.addOrReplaceChild("feel0_2", CubeListBuilder.create()
                .texOffs(72, 66).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, -0.3F, 0.55F, 0.0F));
        PartDefinition sprout1 = head.addOrReplaceChild("sprout1", CubeListBuilder.create()
                .texOffs(40, 58).addBox(-1.0F, -1.0F, -5.0F, 2.0F, 2.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.5F, -5.5F, -2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition twist1 = sprout1.addOrReplaceChild("twist1", CubeListBuilder.create()
                .texOffs(0, 66).addBox(-0.5F, -0.5F, -5.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition feel1_0 = twist1.addOrReplaceChild("feel1_0", CubeListBuilder.create()
                .texOffs(82, 66).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, 0.5F, -0.55F, 0.0F));
        PartDefinition feel1_1 = twist1.addOrReplaceChild("feel1_1", CubeListBuilder.create()
                .texOffs(92, 66).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, -0.3F, 0.0F, 0.0F));
        PartDefinition feel1_2 = twist1.addOrReplaceChild("feel1_2", CubeListBuilder.create()
                .texOffs(102, 66).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, -0.3F, 0.55F, 0.0F));
        PartDefinition sprout2 = head.addOrReplaceChild("sprout2", CubeListBuilder.create()
                .texOffs(56, 58).addBox(-1.0F, -1.0F, -5.0F, 2.0F, 2.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.6F, -2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition twist2 = sprout2.addOrReplaceChild("twist2", CubeListBuilder.create()
                .texOffs(14, 66).addBox(-0.5F, -0.5F, -5.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition feel2_0 = twist2.addOrReplaceChild("feel2_0", CubeListBuilder.create()
                .texOffs(112, 66).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, 0.5F, -0.55F, 0.0F));
        PartDefinition feel2_1 = twist2.addOrReplaceChild("feel2_1", CubeListBuilder.create()
                .texOffs(0, 73).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, -0.3F, 0.0F, 0.0F));
        PartDefinition feel2_2 = twist2.addOrReplaceChild("feel2_2", CubeListBuilder.create()
                .texOffs(10, 73).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, -0.3F, 0.55F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(80, 27).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.5F, -11.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(30, 27).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(20, 73).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(24, 73).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(28, 73).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(88, 27).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.5F, -11.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(38, 27).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(32, 73).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(36, 73).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(40, 73).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(70, 49).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(74, 0).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(60, 73).addBox(9.0F, -6.0F, -20.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(64, 73).addBox(8.5F, -7.5F, -20.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(28, 66).addBox(12.0F, -9.0F, -18.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(72, 73).addBox(11.5F, -10.5F, -18.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(56, 73).addBox(14.0F, -7.0F, -21.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(80, 73).addBox(13.5F, -8.5F, -21.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(96, 27).addBox(9.0F, -3.0F, -21.0F, 6.0F, 3.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(72, 58).addBox(-2.5F, -3.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(48, 66).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(44, 73).addBox(-1.5F, -10.0F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition mason_crypt() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-17.0F, -24.0F, -3.0F, 34.0F, 24.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(80, 0).addBox(-17.0F, -36.0F, -3.0F, 11.0F, 12.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(0, 30).addBox(6.0F, -36.0F, -3.0F, 11.0F, 12.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(0, 48).addBox(-17.0F, -44.0F, -3.0F, 34.0F, 8.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(0, 62).addBox(-6.0F, -36.0F, 2.5F, 12.0F, 12.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(34, 30).addBox(-5.0F, -11.0F, -5.0F, 10.0F, 11.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -24.0F, 3.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition brick0 = body.addOrReplaceChild("brick0", CubeListBuilder.create()
                .texOffs(70, 62).addBox(-3.5F, -1.5F, -0.5F, 7.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-12.0F, -30.0F, -2.8F, 0.0F, 0.0F, 0.0F));
        PartDefinition brick1 = body.addOrReplaceChild("brick1", CubeListBuilder.create()
                .texOffs(92, 62).addBox(-3.5F, -1.5F, -0.5F, 7.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(12.0F, -33.0F, -2.8F, 0.0F, 0.0F, 0.0F));
        PartDefinition brick2 = body.addOrReplaceChild("brick2", CubeListBuilder.create()
                .texOffs(0, 74).addBox(-3.5F, -1.5F, -0.5F, 7.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.0F, -40.0F, -2.8F, 0.0F, 0.0F, 0.0F));
        PartDefinition brick3 = body.addOrReplaceChild("brick3", CubeListBuilder.create()
                .texOffs(22, 74).addBox(-3.5F, -1.5F, -0.5F, 7.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(11.0F, -20.0F, -2.8F, 0.0F, 0.0F, 0.0F));
        PartDefinition hole = body.addOrReplaceChild("hole", CubeListBuilder.create()
                .texOffs(44, 74).addBox(-3.5F, -3.5F, 0.0F, 7.0F, 7.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-10.5F, -17.0F, -3.1F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(66, 30).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 11.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-10.5F, -17.0F, -2.0F, -1.35F, -0.25F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(24, 62).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(58, 74).addBox(-2.0F, 7.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.5F, 0.0F, -0.1F, 0.0F, -0.45F));
        PartDefinition tool = right_fore.addOrReplaceChild("tool", CubeListBuilder.create()
                .texOffs(60, 81).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(74, 74).addBox(-2.5F, -0.5F, -10.0F, 5.0F, 1.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.0F, -1.0F, 0.5F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(36, 62).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(80, 48).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 81).addBox(8.0F, -3.0F, -21.0F, 7.0F, 3.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(22, 81).addBox(12.0F, -3.0F, -16.0F, 7.0F, 3.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(44, 81).addBox(9.0F, -6.0F, -20.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(96, 74).addBox(-3.5F, -3.0F, -2.0F, 7.0F, 3.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(72, 81).addBox(-3.0F, -4.0F, -1.5F, 6.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition fletcher_crypt() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.5F, -18.0F, 1.0F, 3.0F, 29.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(42, 45).addBox(-5.0F, -8.0F, -3.0F, 10.0F, 1.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(76, 45).addBox(-4.5F, -5.0F, -3.0F, 9.0F, 1.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(0, 55).addBox(-4.0F, -2.0F, -3.0F, 8.0F, 1.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(30, 55).addBox(-3.5F, 1.0F, -3.0F, 7.0F, 1.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(84, 32).addBox(-5.0F, 8.0F, -3.0F, 10.0F, 3.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(76, 55).addBox(-7.0F, -18.0F, -1.0F, 14.0F, 3.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(58, 55).addBox(-3.0F, -14.5F, -5.5F, 6.0F, 5.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.05F, 0.0F, 0.0F));
        PartDefinition bow = body.addOrReplaceChild("bow", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -12.0F, -4.0F, 0.0F, 0.0F, 0.55F));
        PartDefinition limb_r = bow.addOrReplaceChild("limb_r", CubeListBuilder.create()
                .texOffs(46, 63).addBox(-9.0F, -1.5F, -1.0F, 9.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.0F, 0.0F, 0.0F, 0.0F, -0.3F, -0.1F));
        PartDefinition tip_r = limb_r.addOrReplaceChild("tip_r", CubeListBuilder.create()
                .texOffs(4, 70).addBox(-8.0F, -1.0F, -1.0F, 8.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.5F, 0.0F, 0.0F, 0.0F, 0.75F, 0.0F));
        PartDefinition nock_r = tip_r.addOrReplaceChild("nock_r", CubeListBuilder.create()
                .texOffs(96, 70).addBox(-4.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.5F, 0.0F, 0.0F, 0.0F, -0.9F, 0.0F));
        PartDefinition limb_l = bow.addOrReplaceChild("limb_l", CubeListBuilder.create()
                .texOffs(68, 63).addBox(0.0F, -1.5F, -1.0F, 9.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.0F, 0.0F, 0.0F, 0.0F, 0.3F, 0.1F));
        PartDefinition tip_l = limb_l.addOrReplaceChild("tip_l", CubeListBuilder.create()
                .texOffs(24, 70).addBox(0.0F, -1.0F, -1.0F, 8.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(8.5F, 0.0F, 0.0F, 0.0F, -0.75F, 0.0F));
        PartDefinition nock_l = tip_l.addOrReplaceChild("nock_l", CubeListBuilder.create()
                .texOffs(106, 70).addBox(0.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.5F, 0.0F, 0.0F, 0.0F, 0.9F, 0.0F));
        PartDefinition arrow = bow.addOrReplaceChild("arrow", CubeListBuilder.create()
                .texOffs(12, 0).addBox(-0.5F, -0.5F, -13.0F, 1.0F, 1.0F, 15.0F, new CubeDeformation(0.0F))
                .texOffs(44, 70).addBox(-1.5F, -0.5F, -15.0F, 3.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(90, 63).addBox(-0.5F, -1.5F, -14.5F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 2.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition cord_r = arrow.addOrReplaceChild("cord_r", CubeListBuilder.create()
                .texOffs(68, 75).addBox(-16.0F, -0.5F, 0.0F, 16.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 2.0F, 0.0F, -0.12F, 0.0F));
        PartDefinition cord_l = arrow.addOrReplaceChild("cord_l", CubeListBuilder.create()
                .texOffs(0, 77).addBox(0.0F, -0.5F, 0.0F, 16.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 2.0F, 0.0F, 0.12F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(76, 0).addBox(-4.0F, -8.0F, -3.5F, 8.0F, 6.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(30, 32).addBox(-5.0F, -9.0F, -4.0F, 10.0F, 2.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -18.0F, 0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition head_eyes = head.addOrReplaceChild("head_eyes", CubeListBuilder.create()
                .texOffs(22, 63).addBox(-4.0F, -8.0F, 0.0F, 8.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -3.62F, 0.0F, 0.0F, 0.0F));
        PartDefinition head_jaw = head.addOrReplaceChild("head_jaw", CubeListBuilder.create()
                .texOffs(0, 63).addBox(-3.0F, 0.0F, -5.6F, 6.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.4F, 2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(118, 32).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.0F, -13.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(68, 32).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(96, 63).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(100, 63).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(104, 63).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(0, 45).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.0F, -13.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(76, 32).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(108, 63).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(112, 63).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(116, 63).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(8, 45).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(44, 0).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 32).addBox(8.0F, -6.0F, -22.0F, 8.0F, 6.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(120, 63).addBox(9.0F, -10.0F, -21.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(56, 70).addBox(8.5F, -12.0F, -21.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(38, 63).addBox(11.0F, -11.0F, -19.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(64, 70).addBox(10.5F, -13.0F, -19.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(124, 63).addBox(13.0F, -10.0F, -21.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(72, 70).addBox(12.5F, -12.0F, -21.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(42, 63).addBox(14.0F, -11.0F, -18.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(80, 70).addBox(13.5F, -13.0F, -18.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(0, 70).addBox(10.0F, -10.0F, -17.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(88, 70).addBox(9.5F, -12.0F, -17.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(20, 75).addBox(-0.5F, -7.0F, -20.0F, 7.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(36, 75).addBox(-0.5F, -8.0F, -18.0F, 7.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(52, 75).addBox(-0.5F, -9.0F, -16.0F, 7.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(0, 75).addBox(-4.0F, -1.0F, 0.0F, 9.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition painter_crypt() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.0F, -12.0F, -4.0F, 14.0F, 23.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(0, 32).addBox(-8.0F, -13.0F, -5.0F, 16.0F, 4.0F, 11.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.03F, 0.0F, 0.0F));
        PartDefinition halo = body.addOrReplaceChild("halo", CubeListBuilder.create()
                .texOffs(46, 0).addBox(-11.0F, -11.0F, 0.0F, 22.0F, 22.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -20.0F, 5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(90, 0).addBox(-5.0F, -13.0F, -3.0F, 10.0F, 13.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -13.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition within = head.addOrReplaceChild("within", CubeListBuilder.create()
                .texOffs(106, 59).addBox(-3.0F, -1.0F, 0.0F, 6.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -8.0F, -3.2F, 0.0F, 0.0F, 0.0F));
        PartDefinition leaf_r = head.addOrReplaceChild("leaf_r", CubeListBuilder.create()
                .texOffs(54, 32).addBox(0.0F, -13.0F, -1.0F, 5.0F, 13.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, 0.0F, -3.4F, 0.0F, 0.0F, 0.0F));
        PartDefinition grip_r0 = leaf_r.addOrReplaceChild("grip_r0", CubeListBuilder.create()
                .texOffs(118, 59).addBox(-3.0F, -0.5F, -1.2F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(42, 59).addBox(-0.5F, -0.5F, -1.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -10.5F, -0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition grip_r1 = leaf_r.addOrReplaceChild("grip_r1", CubeListBuilder.create()
                .texOffs(0, 65).addBox(-3.0F, -0.5F, -1.2F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(50, 59).addBox(-0.5F, -0.5F, -1.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -8.1F, -0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition grip_r2 = leaf_r.addOrReplaceChild("grip_r2", CubeListBuilder.create()
                .texOffs(8, 65).addBox(-3.0F, -0.5F, -1.2F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(58, 59).addBox(-0.5F, -0.5F, -1.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -5.7F, -0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition grip_r3 = leaf_r.addOrReplaceChild("grip_r3", CubeListBuilder.create()
                .texOffs(16, 65).addBox(-3.0F, -0.5F, -1.2F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(66, 59).addBox(-0.5F, -0.5F, -1.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -3.3F, -0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition leaf_l = head.addOrReplaceChild("leaf_l", CubeListBuilder.create()
                .texOffs(66, 32).addBox(-5.0F, -13.0F, -1.0F, 5.0F, 13.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, 0.0F, -3.4F, 0.0F, 0.0F, 0.0F));
        PartDefinition grip_l0 = leaf_l.addOrReplaceChild("grip_l0", CubeListBuilder.create()
                .texOffs(24, 65).addBox(0.0F, -0.5F, -1.2F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(74, 59).addBox(-0.5F, -0.5F, -1.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -10.5F, -0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition grip_l1 = leaf_l.addOrReplaceChild("grip_l1", CubeListBuilder.create()
                .texOffs(32, 65).addBox(0.0F, -0.5F, -1.2F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(82, 59).addBox(-0.5F, -0.5F, -1.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -8.1F, -0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition grip_l2 = leaf_l.addOrReplaceChild("grip_l2", CubeListBuilder.create()
                .texOffs(40, 65).addBox(0.0F, -0.5F, -1.2F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(90, 59).addBox(-0.5F, -0.5F, -1.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -5.7F, -0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition grip_l3 = leaf_l.addOrReplaceChild("grip_l3", CubeListBuilder.create()
                .texOffs(48, 65).addBox(0.0F, -0.5F, -1.2F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(98, 59).addBox(-0.5F, -0.5F, -1.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -3.3F, -0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(110, 32).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.5F, -10.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(0, 47).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(8, 59).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(12, 59).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(16, 59).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(12, 47).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.5F, -10.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(28, 47).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(20, 59).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(24, 59).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(28, 59).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition tool = right_fore.addOrReplaceChild("tool", CubeListBuilder.create()
                .texOffs(40, 47).addBox(-0.5F, -0.5F, -7.0F, 1.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(32, 59).addBox(-1.0F, -1.0F, -10.0F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.5F, 0.0F, 0.6F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(60, 47).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(78, 32).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(108, 47).addBox(9.0F, -4.0F, -20.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(116, 47).addBox(11.4F, -4.0F, -17.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(0, 59).addBox(13.8F, -4.0F, -20.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(94, 47).addBox(-3.0F, -6.0F, 0.0F, 6.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition smith_crypt() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition tomb = root.addOrReplaceChild("tomb", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-20.0F, -12.0F, -6.0F, 40.0F, 12.0F, 13.0F, new CubeDeformation(0.0F))
                .texOffs(0, 45).addBox(-21.0F, -15.0F, -7.0F, 42.0F, 3.0F, 15.0F, new CubeDeformation(0.0F))
                .texOffs(94, 63).addBox(-19.0F, -18.0F, -4.0F, 7.0F, 3.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(48, 90).addBox(4.0F, -19.0F, -3.5F, 12.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(114, 78).addBox(15.0F, -21.0F, -3.5F, 3.0F, 6.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(80, 90).addBox(4.0F, -19.0F, 1.5F, 12.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(0, 90).addBox(15.0F, -21.0F, 1.5F, 3.0F, 6.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(0, 63).addBox(1.0F, -20.0F, -4.0F, 5.0F, 5.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 24.0F, 1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition body = tomb.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 25).addBox(-6.0F, -14.0F, -3.0F, 12.0F, 14.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(0, 78).addBox(-7.5F, -14.5F, -3.5F, 4.0F, 5.0F, 7.0F, new CubeDeformation(0.0F))
                .texOffs(22, 78).addBox(3.5F, -14.5F, -3.5F, 4.0F, 5.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0F, -17.0F, 0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(36, 25).addBox(-4.5F, -11.0F, -4.5F, 9.0F, 11.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(44, 78).addBox(-1.0F, -13.0F, -4.0F, 2.0F, 2.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -14.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition eyes = head.addOrReplaceChild("eyes", CubeListBuilder.create()
                .texOffs(50, 100).addBox(-4.0F, -7.0F, 0.0F, 8.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -4.7F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(30, 63).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.0F, -12.0F, 0.0F, -0.55F, 0.0F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(66, 78).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(112, 90).addBox(-2.0F, 6.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, -1.75F, 0.0F, -0.75F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(46, 63).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.0F, -12.0F, 0.0F, -0.55F, 0.0F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(78, 78).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 100).addBox(-2.0F, 6.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, -1.75F, 0.0F, 0.75F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(14, 90).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(66, 100).addBox(-8.5F, -2.0F, -15.5F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(40, 100).addBox(-2.0F, -2.0F, -17.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(62, 63).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(16, 100).addBox(0.0F, -9.0F, -21.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(24, 100).addBox(3.0F, -9.0F, -20.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(32, 100).addBox(5.0F, -9.0F, -18.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(90, 78).addBox(9.0F, -5.0F, -20.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition brewer_crypt() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -4.0F, -6.0F, 16.0F, 15.0F, 12.0F, new CubeDeformation(0.0F))
                .texOffs(0, 44).addBox(-6.0F, -6.0F, -4.5F, 12.0F, 2.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.02F, 0.0F, 0.0F));
        PartDefinition chest = body.addOrReplaceChild("chest", CubeListBuilder.create()
                .texOffs(56, 0).addBox(-6.0F, -11.0F, -5.0F, 12.0F, 11.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(40, 55).addBox(-5.0F, -10.0F, 3.0F, 10.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition maw_up = chest.addOrReplaceChild("maw_up", CubeListBuilder.create()
                .texOffs(16, 66).addBox(-4.0F, -1.5F, -1.5F, 8.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -7.0F, -3.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition maw_down = chest.addOrReplaceChild("maw_down", CubeListBuilder.create()
                .texOffs(40, 66).addBox(-4.0F, -0.5F, -1.5F, 8.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.5F, -3.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = chest.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(32, 27).addBox(-5.0F, -8.0F, -4.0F, 10.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -11.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition peek = head.addOrReplaceChild("peek", CubeListBuilder.create()
                .texOffs(64, 66).addBox(-2.9F, 0.0F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(68, 66).addBox(1.9F, 0.0F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -7.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition eye0 = peek.addOrReplaceChild("eye0", CubeListBuilder.create()
                .texOffs(102, 55).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.4F, -1.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition eye1 = peek.addOrReplaceChild("eye1", CubeListBuilder.create()
                .texOffs(0, 66).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.4F, -1.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition lid = head.addOrReplaceChild("lid", CubeListBuilder.create()
                .texOffs(42, 44).addBox(-5.5F, -2.0F, -8.0F, 11.0F, 2.0F, 9.0F, new CubeDeformation(0.0F))
                .texOffs(82, 44).addBox(-3.0F, -7.0F, -6.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -8.0F, 3.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(106, 44).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.0F, -9.0F, 0.0F, -0.62F, -0.1F, 0.0F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(118, 44).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(84, 66).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(88, 66).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(92, 66).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(0, 55).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.0F, -9.0F, 0.0F, -0.62F, 0.62F, 0.0F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(12, 55).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(96, 66).addBox(-1.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(100, 66).addBox(-0.5F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(104, 66).addBox(0.6F, 8.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, -1.0F, 0.0F, 0.0F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(60, 55).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(68, 27).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 27).addBox(8.0F, -9.0F, -22.0F, 8.0F, 9.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(20, 55).addBox(-2.5F, -5.0F, -2.5F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition beat = piece.addOrReplaceChild("beat", CubeListBuilder.create()
                .texOffs(72, 66).addBox(-1.5F, -2.5F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.5F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition wave = counter.addOrReplaceChild("wave", CubeListBuilder.create()
                .texOffs(94, 55).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(108, 66).addBox(-2.0F, -9.0F, -1.0F, 4.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(120, 66).addBox(-2.0F, -11.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(124, 66).addBox(-0.9F, -12.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 74).addBox(0.2F, -12.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(4, 74).addBox(1.3F, -11.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(8, 74).addBox(2.0F, -8.0F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(12.0F, -7.0F, -18.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition collector_crypt() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-20.0F, -48.0F, 0.0F, 40.0F, 48.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(74, 66).addBox(-20.0F, -18.0F, -3.0F, 40.0F, 3.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(164, 86).addBox(-19.0F, -14.0F, -1.5F, 7.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(182, 86).addBox(-12.0F, -12.0F, -1.5F, 7.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(200, 86).addBox(-3.0F, -14.0F, -1.5F, 7.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(218, 86).addBox(4.0F, -12.0F, -1.5F, 7.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(236, 86).addBox(12.0F, -14.0F, -1.5F, 7.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 24.0F, 2.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull0 = body.addOrReplaceChild("skull0", CubeListBuilder.create()
                .texOffs(122, 0).addBox(-4.0F, -8.0F, -3.5F, 8.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-14.4F, -37.5F, -2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull0_eyes = skull0.addOrReplaceChild("skull0_eyes", CubeListBuilder.create()
                .texOffs(188, 79).addBox(-4.0F, -8.0F, 0.0F, 8.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -3.62F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull0_jaw = skull0.addOrReplaceChild("skull0_jaw", CubeListBuilder.create()
                .texOffs(162, 66).addBox(-3.0F, 0.0F, -5.6F, 6.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.4F, 2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull1 = body.addOrReplaceChild("skull1", CubeListBuilder.create()
                .texOffs(152, 0).addBox(-4.0F, -8.0F, -3.5F, 8.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.8F, -37.5F, -2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull1_eyes = skull1.addOrReplaceChild("skull1_eyes", CubeListBuilder.create()
                .texOffs(204, 79).addBox(-4.0F, -8.0F, 0.0F, 8.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -3.62F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull1_jaw = skull1.addOrReplaceChild("skull1_jaw", CubeListBuilder.create()
                .texOffs(184, 66).addBox(-3.0F, 0.0F, -5.6F, 6.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.4F, 2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull2 = body.addOrReplaceChild("skull2", CubeListBuilder.create()
                .texOffs(182, 0).addBox(-4.0F, -8.0F, -3.5F, 8.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.8F, -37.5F, -2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull2_eyes = skull2.addOrReplaceChild("skull2_eyes", CubeListBuilder.create()
                .texOffs(220, 79).addBox(-4.0F, -8.0F, 0.0F, 8.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -3.62F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull2_jaw = skull2.addOrReplaceChild("skull2_jaw", CubeListBuilder.create()
                .texOffs(206, 66).addBox(-3.0F, 0.0F, -5.6F, 6.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.4F, 2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull3 = body.addOrReplaceChild("skull3", CubeListBuilder.create()
                .texOffs(212, 0).addBox(-4.0F, -8.0F, -3.5F, 8.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(14.4F, -37.5F, -2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull3_eyes = skull3.addOrReplaceChild("skull3_eyes", CubeListBuilder.create()
                .texOffs(236, 79).addBox(-4.0F, -8.0F, 0.0F, 8.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -3.62F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull3_jaw = skull3.addOrReplaceChild("skull3_jaw", CubeListBuilder.create()
                .texOffs(228, 66).addBox(-3.0F, 0.0F, -5.6F, 6.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.4F, 2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull4 = body.addOrReplaceChild("skull4", CubeListBuilder.create()
                .texOffs(0, 53).addBox(-4.0F, -8.0F, -3.5F, 8.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-14.4F, -27.5F, -2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull4_eyes = skull4.addOrReplaceChild("skull4_eyes", CubeListBuilder.create()
                .texOffs(0, 86).addBox(-4.0F, -8.0F, 0.0F, 8.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -3.62F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull4_jaw = skull4.addOrReplaceChild("skull4_jaw", CubeListBuilder.create()
                .texOffs(0, 79).addBox(-3.0F, 0.0F, -5.6F, 6.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.4F, 2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(30, 53).addBox(-4.0F, -8.0F, -3.5F, 8.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.8F, -27.5F, -2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition head_eyes = head.addOrReplaceChild("head_eyes", CubeListBuilder.create()
                .texOffs(16, 86).addBox(-4.0F, -8.0F, 0.0F, 8.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -3.62F, 0.0F, 0.0F, 0.0F));
        PartDefinition head_jaw = head.addOrReplaceChild("head_jaw", CubeListBuilder.create()
                .texOffs(22, 79).addBox(-3.0F, 0.0F, -5.6F, 6.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.4F, 2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull5 = body.addOrReplaceChild("skull5", CubeListBuilder.create()
                .texOffs(60, 53).addBox(-4.0F, -8.0F, -3.5F, 8.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.8F, -27.5F, -2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull5_eyes = skull5.addOrReplaceChild("skull5_eyes", CubeListBuilder.create()
                .texOffs(32, 86).addBox(-4.0F, -8.0F, 0.0F, 8.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -3.62F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull5_jaw = skull5.addOrReplaceChild("skull5_jaw", CubeListBuilder.create()
                .texOffs(44, 79).addBox(-3.0F, 0.0F, -5.6F, 6.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.4F, 2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull6 = body.addOrReplaceChild("skull6", CubeListBuilder.create()
                .texOffs(90, 53).addBox(-4.0F, -8.0F, -3.5F, 8.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(14.4F, -27.5F, -2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull6_eyes = skull6.addOrReplaceChild("skull6_eyes", CubeListBuilder.create()
                .texOffs(48, 86).addBox(-4.0F, -8.0F, 0.0F, 8.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -3.62F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull6_jaw = skull6.addOrReplaceChild("skull6_jaw", CubeListBuilder.create()
                .texOffs(66, 79).addBox(-3.0F, 0.0F, -5.6F, 6.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.4F, 2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull7 = body.addOrReplaceChild("skull7", CubeListBuilder.create()
                .texOffs(120, 53).addBox(-4.0F, -8.0F, -3.5F, 8.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-14.4F, -17.5F, -2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull7_eyes = skull7.addOrReplaceChild("skull7_eyes", CubeListBuilder.create()
                .texOffs(64, 86).addBox(-4.0F, -8.0F, 0.0F, 8.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -3.62F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull7_jaw = skull7.addOrReplaceChild("skull7_jaw", CubeListBuilder.create()
                .texOffs(88, 79).addBox(-3.0F, 0.0F, -5.6F, 6.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.4F, 2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull8 = body.addOrReplaceChild("skull8", CubeListBuilder.create()
                .texOffs(150, 53).addBox(-4.0F, -8.0F, -3.5F, 8.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.8F, -17.5F, -2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull8_eyes = skull8.addOrReplaceChild("skull8_eyes", CubeListBuilder.create()
                .texOffs(80, 86).addBox(-4.0F, -8.0F, 0.0F, 8.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -3.62F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull8_jaw = skull8.addOrReplaceChild("skull8_jaw", CubeListBuilder.create()
                .texOffs(110, 79).addBox(-3.0F, 0.0F, -5.6F, 6.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.4F, 2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull9 = body.addOrReplaceChild("skull9", CubeListBuilder.create()
                .texOffs(180, 53).addBox(-4.0F, -8.0F, -3.5F, 8.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.8F, -17.5F, -2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull9_eyes = skull9.addOrReplaceChild("skull9_eyes", CubeListBuilder.create()
                .texOffs(96, 86).addBox(-4.0F, -8.0F, 0.0F, 8.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -3.62F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull9_jaw = skull9.addOrReplaceChild("skull9_jaw", CubeListBuilder.create()
                .texOffs(132, 79).addBox(-3.0F, 0.0F, -5.6F, 6.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.4F, 2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull10 = body.addOrReplaceChild("skull10", CubeListBuilder.create()
                .texOffs(210, 53).addBox(-4.0F, -8.0F, -3.5F, 8.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(14.4F, -17.5F, -2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull10_eyes = skull10.addOrReplaceChild("skull10_eyes", CubeListBuilder.create()
                .texOffs(112, 86).addBox(-4.0F, -8.0F, 0.0F, 8.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -3.62F, 0.0F, 0.0F, 0.0F));
        PartDefinition skull10_jaw = skull10.addOrReplaceChild("skull10_jaw", CubeListBuilder.create()
                .texOffs(154, 79).addBox(-3.0F, 0.0F, -5.6F, 6.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.4F, 2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(240, 53).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-17.0F, -26.0F, -1.0F, -0.75F, 0.0F, -0.12F));
        PartDefinition right_fore = right_arm.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(248, 53).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(128, 86).addBox(-1.6F, 9.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(132, 86).addBox(-0.5F, 9.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(136, 86).addBox(0.6F, 9.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, -0.85F, 0.0F, -0.55F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(0, 66).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(17.0F, -26.0F, -1.0F, -0.75F, 0.0F, 0.12F));
        PartDefinition left_fore = left_arm.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(8, 66).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(140, 86).addBox(-1.6F, 9.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(144, 86).addBox(-0.5F, 9.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(148, 86).addBox(0.6F, 9.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, -0.85F, 0.0F, 0.55F));
        PartDefinition counter = root.addOrReplaceChild("counter", CubeListBuilder.create()
                .texOffs(40, 66).addBox(-9.0F, -1.0F, -19.0F, 9.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(90, 0).addBox(-1.0F, -6.0F, -22.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(16, 66).addBox(9.0F, -4.0F, -20.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition piece = counter.addOrReplaceChild("piece", CubeListBuilder.create()
                .texOffs(176, 79).addBox(-3.5F, -4.0F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(152, 86).addBox(0.5F, -2.0F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -1.0F, -15.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 256);
    }
}
