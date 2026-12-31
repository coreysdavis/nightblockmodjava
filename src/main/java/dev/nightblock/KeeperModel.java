package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Client only: a shopkeeper with a trade of their own (0.144.0), and the way they work at their counter. The boxes and skins
 * come from tools/make_keepers.py, one set per look; parts a look does not have are simply not there.
 */
final class KeeperModel extends HierarchicalModel<Keepers.Keeper> {
    static ModelLayerLocation layer(String look) {
        return new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "keeper_" + look), "main");
    }

    private final ModelPart root;
    /** Every part by its name; one a look does not have is an empty part nobody sees. */
    private final Map<String, ModelPart> parts = new HashMap<>();
    private final String trade;

    KeeperModel(ModelPart root, String look) {
        this.root = root;
        trade = look.startsWith("baker") && !look.endsWith("_road") && !look.endsWith("_crypt") ? "baker" : look;             // the four bakers move alike; the others have each their own way
        Map<String, ModelPart> byWay = new HashMap<>();
        for (String way : KeeperMeshes.parts(look)) {
            int cut = way.lastIndexOf('/');
            ModelPart p = (cut < 0 ? root : byWay.get(way.substring(0, cut))).getChild(way.substring(cut + 1));
            byWay.put(way, p);
            parts.put(way.substring(cut + 1), p);
        }
    }

    private boolean has(String name) {
        return parts.containsKey(name);
    }

    private ModelPart p(String name) {
        return parts.computeIfAbsent("-" + name, n -> parts.getOrDefault(name, new ModelPart(List.of(), Map.of())));
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /** A blow: the arm goes slowly up to 1, comes down at once to 0 and rests there a moment. */
    private static float blow(float t, float period) {
        float a = t % period / period;
        return a < 0.70F ? Mth.sin(a / 0.70F * Mth.HALF_PI) : a < 0.80F ? 1 - (a - 0.70F) / 0.10F : 0;
    }

    /**
     * Each works at the counter until somebody is close (Keeper.stare). Then the work stops dead, and the one thing that is
     * wrong with them shows.
     */
    @Override
    public void setupAnim(Keepers.Keeper k, float swing, float amount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float t = (k.shutter(1) > 0.95F ? 0 : age) + k.getId() * 37 % 200;             // dead still behind a shut gate, until it sees you
        float stare = k.ownShutter() && java.util.Set.of("smith_crypt", "smith_cemetery", "mason_crypt", "brewer_crypt", "collector_crypt",
                "sexton_cemetery", "digger_cemetery", "chaplain_cemetery", "vigil_cemetery", "family_cemetery",
                "grower_garden", "ferryman_garden", "topiary_garden", "pumper_garden",
                "cook_foundry", "cribman_foundry", "foreman_foundry", "tapper_foundry").contains(trade) ? k.stare(age - k.tickCount) * (1 - k.shutter(1)) : k.stare(age - k.tickCount), work = 1 - stare;
        float yaw = Mth.clamp(headYaw, -60, 60) * Mth.DEG_TO_RAD * stare, pitch = Mth.clamp(headPitch, -30, 35) * Mth.DEG_TO_RAD * stare;
        float side = (k.getId() & 1) == 0 ? 1 : -1;
        ModelPart body = p("body"), head = p("head");
        body.xRot += Mth.sin(t * 0.05F) * 0.015F;
        switch (trade) {
            case "baker" -> baker(t, stare, yaw, pitch, side);
            case "gardener" -> {
                body.zRot += Mth.sin(t * 0.045F) * 0.04F;               // it hangs, and there is a wind
                head.yRot += yaw;
                head.xRot += 0.30F * work + pitch;
                p("skull").zRot = side * Mth.PI * stare * stare * (3 - 2 * stare);
                hands(t, work, 0.10F, 0.14F);
                p("crow_head").yRot = yaw + Mth.sin(t * 0.03F) * 0.9F * work;
                p("crow_head").xRot = Math.max(0, Mth.sin(t * 0.11F) - 0.7F) * 2.2F * work;
            }
            case "mason" -> {
                head.yRot += yaw * 0.5F;
                float up = blow(t, 34) * work + stare * 0.3F;
                p("tool").xRot += 1.15F - up * 1.35F;
                p("right_fore").xRot -= up * 0.45F;
                p("brick").z -= 2.4F * Math.min(1, stare * 2);
                p("brick").x += 7.5F * side * Math.max(0, stare * 2 - 1);
            }
            case "fletcher" -> {
                p("neck").xRot += 0.72F * stare;
                p("neck2").y -= 5.0F * stare;
                head.xRot += -0.40F * stare + 0.32F * work + pitch;
                head.yRot += yaw;
                head.zRot += side * 0.35F * stare;
                hands(t, work, 0.05F, 0.09F);
                p("piece").yRot = Mth.sin(t * 0.06F) * 0.12F * work;
            }
            case "painter" -> {
                boolean seen = stare > 0.55F;
                p("calm").visible = !seen;
                p("scream").visible = seen;
                head.yRot += yaw + (Mth.sin(t * 0.035F) * 0.25F + 0.15F) * work;
                head.xRot += pitch + 0.12F * work;
                head.z -= 3 * stare;
                if (seen) {
                    head.zRot += Mth.sin(t * 2.9F) * 0.035F;
                    head.yRot += Mth.sin(t * 3.7F) * 0.03F;
                }
                p("right_fore").xRot += Mth.sin(t * 0.21F) * 0.16F * work;
                p("right_arm").yRot += Mth.sin(t * 0.09F) * 0.16F * work;
            }
            case "smith" -> {
                float up = Math.max(blow(t, 26) * work, stare);          // and then he only holds it there
                p("right_fore").zRot -= up * 0.95F;
                p("right_arm").zRot -= up * 0.15F;
                head.yRot += yaw * 0.35F;
                float jolt = work * Math.max(0, 1 - Math.abs(t % 26 / 26 - 0.80F) * 18);
                p("piece").y -= jolt * 0.5F;
                head.y += jolt * 0.5F;
            }
            case "brewer" -> {
                head.zRot += Mth.sin(t * 0.04F) * 0.06F + side * 0.25F * stare;
                ModelPart thing = p("thing");
                thing.y += Mth.sin(t * 0.06F) * 0.8F;
                thing.zRot = Mth.sin(t * 0.045F) * 0.12F;
                thing.yRot = side * 2.7F * work + yaw * 0.4F;
                p("eye").visible = stare > 0.75F;
                p("lid").visible = stare <= 0.75F;
                for (String s : new String[]{"palm_r", "palm_l"}) {
                    p(s).visible = stare > 0.4F;
                    p(s).z += 3 * (1 - stare);
                }
                for (int i = 0; i < 3; i++) p("bubble" + i).y -= (t * (0.10F + i * 0.03F) + i * 3.3F) % 10;
                p("right_arm").yRot += Mth.sin(t * 0.14F) * 0.10F * work;
                p("right_arm").xRot += Mth.cos(t * 0.14F) * 0.08F * work;
            }
            case "collector" -> {
                p("scream").visible = stare > 0.5F;
                head.yRot += yaw + Mth.sin(t * 0.05F) * 0.20F * work;
                head.xRot += pitch + 0.22F * work;
                head.zRot += side * 0.22F * stare;
                hands(t, work, 0.16F, 0.22F);
                for (int n = 2; n <= 3; n++) {                           // the other four count too, until they reach for you
                    float c = Mth.sin(t * 0.17F * n + n) * work;
                    for (String s : new String[]{"right", "left"}) {
                        p(s + "_arm" + n).xRot += c * 0.12F - stare * (n == 2 ? 0.30F : 0.85F);
                        p(s + "_arm" + n).zRot += (s.equals("left") ? 1 : -1) * stare * (n == 2 ? 0.45F : -0.15F);
                        p(s + "_fore" + n).xRot += c * 0.25F - stare * (n == 2 ? 0.75F : 0.10F);
                        c = -c;
                    }
                }
                p("right_arm").xRot -= stare * 0.35F;
                p("left_arm").xRot -= stare * 0.35F;
                p("right_fore").xRot += stare * 0.40F;
                p("left_fore").xRot += stare * 0.40F;
            }
            // ---- those with a place of their own (0.149.0)
            case "coachman" -> {
                float chew = Math.max(0, Mth.sin(t * 0.13F)) * 0.10F * work, gape = stare * stare;
                head.yRot += yaw + Mth.sin(t * 0.03F) * 0.35F * work;
                head.xRot += pitch * 0.6F + 0.18F * work;
                p("snout").xRot -= 0.62F * gape;
                p("jaw").xRot += chew + 0.75F * gape;
                p("rider").z += 1.5F - 4.0F * gape;
                p("rider").visible = stare > 0.05F;
                p("rider").zRot = Mth.sin(t * 0.09F) * 0.05F;
                hands(t, work, 0.07F, 0.08F);
                p("tool").xRot += Math.max(0, Mth.sin(t * 0.06F) - 0.8F) * 3.0F * work;
                p("tool").visible = !(k.ownShutter() && k.shutter(1) > 0.5F);   // 0.185.0: not through his shut door
            }
            case "drover" -> {
                p("counter").visible = !(k.ownShutter() && k.shutter(1) > 0.5F);   // 0.185.0: cleared away for the night
                float ring = Mth.sin(t * 0.09F) * 0.16F * work;
                p("bell").zRot = ring + Mth.sin(t * 0.05F) * 0.03F;
                p("shell").y -= 6.5F * stare;                             // it is drawn up, and there is the clapper
                p("shell").xRot = -0.10F * stare;
                head.y += -7.0F * work - 2.5F * stare;
                head.yRot += yaw;
                head.zRot -= ring * 1.8F;
                head.xRot -= 0.12F * stare;
                hands(t, work, 0.08F, 0.10F);
            }
            case "landlord" -> {
                p("counter").visible = !(k.ownShutter() && k.shutter(1) > 0.5F);   // 0.185.0: cleared away for the night
                float gape = stare * stare, belch = Math.max(0, Mth.sin(t * 0.05F) - 0.85F) * 2.4F * work;
                p("lid_up").xRot -= 1.65F * gape + belch * 0.5F;
                p("lid_dn").xRot += 1.45F * gape + belch * 0.5F;
                p("maw").visible = stare > 0.02F || belch > 0;
                p("guest").xScale = p("guest").yScale = 0.4F + 0.9F * gape;
                p("guest").x += yaw * 2;
                head.zRot += side * 0.30F + Mth.sin(t * 0.05F) * 0.06F;      // asleep, whoever comes
                head.xRot += 0.25F + Mth.sin(t * 0.05F) * 0.05F;
                p("right_arm").xRot += Mth.sin(t * 0.15F) * 0.10F * work;
                p("left_arm").yRot += Mth.sin(t * 0.15F) * 0.14F * work;
            }
            case "innkeeper" -> {
                head.yRot += yaw * 0.6F + Mth.sin(t * 0.03F) * 0.12F * work;
                p("door").yRot += (stare > 0.02F ? 0.12F : 0) + 1.95F * stare * stare + Math.max(0, Mth.sin(t * 0.04F) - 0.9F) * 2.0F * work;
                p("keyhole").visible = t % 71 > 4 && stare < 0.3F;
                p("lodger").visible = stare > 0.03F || Mth.sin(t * 0.04F) > 0.9F;
                p("lodger").x += 2.5F * work + yaw * 1.5F;                     // leans into the doorway
                p("lodger").zRot = 0.22F * work - side * 0.10F * stare;
                p("grip").visible = stare > 0.45F;
                hands(t, work, 0.05F, 0.05F);
                lick(p("candle"), t, 0.8F);
            }
            case "sexton_cemetery" -> {
                p("counter").visible = !(k.ownShutter() && k.shutter(1) > 0.5F);   // 0.185.0: cleared away for the night
                float pull = Mth.sin(t * 0.07F);                          // up the rope, and down
                p("hang").y += (pull * 1.3F - 1) * work;
                p("hang").zRot = Mth.sin(t * 0.035F) * 0.07F * (0.3F + work);
                p("hang").yRot = Mth.sin(t * 0.017F) * 0.55F * work;
                p("right_arm").xRot -= 2.75F * work;
                p("right_fore").xRot -= (0.25F + pull * 0.2F) * work;
                p("left_arm").xRot -= (2.95F + pull * 0.1F) * work + 1.2F * stare;
                p("left_fore").xRot -= 0.15F * work + 0.35F * stare;
                head.zRot += side * 0.75F * work;                         // it lies on his shoulder until there is something to see
                head.xRot += 0.45F * work + pitch;
                head.yRot += yaw;
                p("awake").visible = stare > 0.7F;
            }
            case "digger_cemetery" -> {
                p("counter").visible = !(k.ownShutter() && k.shutter(1) > 0.5F);   // 0.185.0: cleared away for the night
                float dig = Mth.sin(t * 0.16F) * work;
                p("right_arm").xRot += dig * 0.28F - 0.25F * stare;
                p("left_arm").xRot -= dig * 0.28F + 0.25F * stare;
                body.zRot += dig * 0.03F;
                head.yRot += yaw * 0.8F + Mth.sin(t * 0.06F) * 0.25F * work;
                head.xRot += 0.15F * work + pitch - 0.10F * stare;
                for (int i = 0; i < 10; i++)                              // shut like a bud, and it opens to have a feel of you
                    p("finger" + i).xRot = 1.15F * work - 0.18F * stare + Mth.sin(t * 0.35F + i * 1.7F) * (0.10F + 0.16F * stare);
                p("mouth").xScale = p("mouth").yScale = 0.45F + 0.65F * stare + Mth.sin(t * 0.2F) * 0.08F * stare;
            }
            case "chaplain_cemetery" -> {
                p("counter").visible = !(k.ownShutter() && k.shutter(1) > 0.5F);   // 0.185.0: cleared away for the night
                head.yRot += yaw * 0.7F;
                head.xRot += 0.10F * work;
                p("face").yScale = 1.12F + Mth.sin(t * 0.02F) * 0.05F - 0.30F * stare;      // it pulls itself together for company
                p("face").y += 1.2F * work - 0.8F * stare;
                p("awake").visible = stare > 0.6F;
                for (int i = 0; i < 12; i++) lick(p("wick" + i), t + i * 17, 0.6F + i % 3 * 0.15F);
                p("right_arm").xRot += Mth.sin(t * 0.07F) * 0.12F * work;
                p("left_arm").zRot += Mth.sin(t * 0.04F) * 0.04F;
            }
            case "vigil_cemetery" -> {
                p("counter").visible = !(k.ownShutter() && k.shutter(1) > 0.5F);   // 0.185.0: cleared away for the night
                head.yRot += yaw * 0.35F;
                head.zRot += Mth.sin(t * 0.025F) * 0.05F;
                float nod = Math.max(0, Mth.sin(t * 0.03F)) * work;             // off he goes, and they pull him awake
                body.xRot += nod * 0.12F;
                for (String s : new String[]{"r", "l"}) {
                    float out = s.equals("r") ? -1 : 1;
                    p("lid_" + s).yScale = 0.35F + 1.5F * nod;
                    p("ball_" + s).z -= 1.8F * stare;
                    ModelPart pupil = p("pupil_" + s);
                    pupil.x += Mth.clamp(yaw * 2.2F, -1.4F, 1.4F) + Mth.sin(t * 0.11F) * 1.2F * work;
                    pupil.y += Mth.clamp(pitch * 2, -1, 1) + 1.0F * work;
                    pupil.xScale = pupil.yScale = 1 + 0.35F * work - 0.25F * stare + (stare > 0.9F ? Mth.sin(t * 2.7F) * 0.05F : 0);
                    p("hold_" + s).zRot += out * (0.10F * nod - 0.05F * stare);
                }
                hands(t, work, 0.05F, 0.06F);
                lick(p("wick0"), t, 0.7F);
            }
            case "family_cemetery" -> {                                 // three heads and one coat: no two look the same way, until they do
                p("counter").visible = !(k.ownShutter() && k.shutter(1) > 0.5F);   // 0.185.0: cleared away for the night
                ModelPart mother = p("head2"), child = p("head3");
                head.yRot += yaw + Mth.sin(t * 0.030F) * 0.5F * work;
                mother.yRot += yaw + Mth.sin(t * 0.041F + 2) * 0.8F * work;
                child.yRot += yaw + Mth.sin(t * 0.067F + 4) * 1.2F * work;
                head.xRot += 0.06F * work;
                float lean = Mth.sin(t * 0.035F) * 0.05F;
                mother.zRot += lean;
                mother.x += lean * 8;
                child.zRot += lean * 2 + side * 0.22F * stare;
                child.x += lean * 22;
                for (String s : new String[]{"head", "head2", "head3"}) p(s + "_eyes").visible = stare > 0.55F;
                hands(t, work, 0.07F, 0.10F);
                for (int n = 2; n <= 3; n++) {
                    p("right_arm" + n).xRot += Mth.sin(t * 0.09F * n) * 0.25F * work - 0.85F * stare;
                    p("left_arm" + n).xRot -= Mth.sin(t * 0.09F * n) * 0.25F * work + 0.85F * stare;
                }
                lick(p("candle"), t, 0.9F);
            }
            case "mourner_cemetery" -> {
                float sob = Math.max(0, Mth.sin(t * 0.09F)) * Math.max(0, Mth.sin(t * 0.9F)) * work;
                body.xRot += 0.05F * work + sob * 0.03F;
                float up = stare * stare * (3 - 2 * stare);
                p("veil").xRot += -2.05F * up;                               // back over
                p("veil").y -= 1.5F * up;
                p("veil").z += 2.0F * up;
                head.yRot += yaw;
                head.xRot += 0.10F * work + pitch * 0.5F;
                p("awake").visible = stare > 0.75F && t % 97 > 4;
                p("shut").visible = !p("awake").visible;
                p("tear").y += t * 0.12F % 7;
                for (int i = 0; i < 4; i++) {                             // the hand opens
                    p("digit" + i).y += 2.5F * (1 - up);
                    p("digit" + i).xRot += Mth.sin(t * 0.06F + i) * 0.08F * stare;
                    p("digit" + i).zRot += (i - 1.5F) * 0.10F * stare;
                    p("tipp" + i).xRot += Math.max(0, Mth.sin(t * 0.05F + i * 0.6F)) * 0.45F * stare;
                }
                p("thumb").zRot -= 1.0F * (1 - up);
                hands(t, work, 0.04F, 0.05F);
            }
            case "grower_garden" -> {
                p("counter").visible = !(k.ownShutter() && k.shutter(1) > 0.5F);   // 0.186.0: cleared away for the night
                float rustle = Mth.sin(t * 0.05F) * 0.03F;
                for (int i = 0; i < 12; i++)                              // it opens, the front ones furthest
                    p("peel" + i).xRot += (i >= 6 ? 1.9F : 1.7F) * stare * (i % 6 == 0 || i % 6 == 5 || i == 1 ? 1.3F : 0.85F) + rustle * (i % 3);
                head.yRot += yaw + Mth.sin(t * 0.03F) * 0.2F * work;
                head.xRot += pitch * 0.5F + 0.12F * work;
                hands(t, work, 0.10F, 0.14F);
            }
            case "ferryman_garden" -> {
                p("counter").visible = !(k.ownShutter() && k.shutter(1) > 0.5F);   // 0.186.0: cleared away for the night
                ModelPart boat = p("boat");                               // lies low over the counter, until it is tipped back
                boat.y += 5.5F * work;
                boat.xRot += 0.16F * work - 0.50F * stare;
                boat.zRot += Mth.sin(t * 0.04F) * 0.03F;
                head.y += 2 * work;
                head.yRot += yaw;
                head.xRot += pitch;
                for (String s : new String[]{"r", "l"}) {
                    float out = s.equals("r") ? -1 : 1;
                    p("stalk_" + s).xRot += 1.1F * work + Mth.sin(t * 0.08F + out) * 0.12F;
                    p("stalk_" + s).zRot += out * 0.25F * stare + Mth.sin(t * 0.06F + out * 2) * 0.12F;
                    for (int i = 0; i < 2; i++) p("feel_" + s + i).xRot += Mth.sin(t * 0.45F + i * 2 + out) * 0.35F;
                }
                float snap = Math.max(0, Mth.sin(t * 0.13F)) * work + 0.9F * stare * (0.6F + 0.4F * Mth.sin(t * 0.5F));
                for (String s : new String[]{"right", "left"}) {
                    p("claw_" + s + "_a").zRot += 0.40F * snap;
                    p("claw_" + s + "_b").zRot -= 0.40F * snap;
                    p(s + "_arm").xRot -= 0.35F * stare;
                }
            }
            case "topiary_garden" -> {
                p("counter").visible = !(k.ownShutter() && k.shutter(1) > 0.5F);   // 0.186.0: cleared away for the night
                float spread = 0.22F + 0.78F * stare;
                for (int i = 0; i < 9; i++) {
                    ModelPart plume = p("plume" + i);
                    plume.zRot *= spread;
                    plume.zRot += Mth.sin(t * 0.04F + i) * 0.015F;
                    p("wink" + i).visible = stare > 0.45F + Math.abs(i - 4) * 0.12F && (t + i * 23) % 90 > 4;
                    p("wink" + i).x += Mth.clamp(yaw * 1.5F, -1, 1);
                }
                p("fan").xRot -= 0.25F * work;
                p("fan").visible = !(k.ownShutter() && k.shutter(1) > 0.4F);      // it would stand out past the hedge
                head.yRot += yaw * 0.4F + Mth.sin(t * 0.035F) * 0.3F * work;
                float snip = Math.max(0, Mth.sin(t * 0.3F)) * 0.35F * work;
                p("snip0").yRot -= snip;
                p("snip1").yRot += snip;
                hands(t, work, 0.08F, 0.10F);
                p("right_fore").xRot -= 0.35F * work;
            }
            case "pumper_garden" -> {
                p("counter").visible = !(k.ownShutter() && k.shutter(1) > 0.5F);   // 0.186.0: cleared away for the night
                float pump = Mth.sin(t * 0.13F) * work, full = 0.5F + 0.5F * Mth.sin(t * 0.03F);
                p("lever").zRot += 0.28F * pump + 0.15F;
                p("left_arm").xRot -= 1.5F * work;
                p("left_fore").xRot += (0.35F + pump * 0.3F) * work;
                float gush = Math.max(0, stare - 0.75F) * 4, swell = stare * (1 + Mth.sin(t * 0.23F) * 0.03F);
                ModelPart belly = p("belly");
                belly.xScale = 1 + 0.03F * pump + 0.12F * swell;
                belly.zScale = 1 + 0.04F * pump + 0.12F * swell;
                belly.yScale = 1 + 0.05F * full * work + 0.10F * swell;
                head.xScale = head.zScale = 1 + 0.50F * swell;               // it comes up like a balloon
                head.yScale = 1 + 0.36F * swell;
                head.yRot += yaw;
                head.xRot += pitch * 0.4F + 0.15F * work;
                p("jet").visible = gush > 0.1F;
                p("jet").yScale = gush * (0.75F + 0.2F * Mth.sin(t * 0.9F));
                p("jet").yRot = Mth.sin(t * 0.37F) * 0.25F;
            }
            case "florist_garden" -> {
                float up = stare * stare * (3 - 2 * stare);
                p("face").y -= 10.0F * up;                                  // she comes up through them
                p("face").yRot = yaw;
                p("face").zRot = side * 0.20F * up;
                for (int i = 0; i < 10; i++) {
                    ModelPart b = p("bloom" + i);
                    b.zRot = Mth.clamp(b.x * 0.10F, -0.5F, 0.5F) * up + Mth.sin(t * 0.05F + i) * 0.05F;
                    b.xRot = -Mth.clamp(b.z * 0.10F, -0.5F, 0.5F) * up;
                    b.x *= 1 + 0.35F * up;
                    b.z *= 1 + 0.35F * up;
                    if (b.z < -1) b.y += 7.5F * up;                          // the ones in front duck
                }
                head.zRot += Mth.sin(t * 0.04F) * 0.06F;
                hands(t, work, 0.07F, 0.10F);
            }
            case "cook_foundry" -> {
                p("counter").visible = !(k.ownShutter() && k.shutter(1) > 0.5F);   // 0.186.0: cleared away for the night
                float boil = Math.max(0, Mth.sin(t * 0.7F)) * Math.max(0, Mth.sin(t * 0.08F)) * work, up = stare * stare * (3 - 2 * stare);
                p("lidd").y -= boil * 0.9F + 7.5F * up;                       // he wears it
                p("lidd").zRot = boil * 0.05F * side + 0.16F * side * up;
                p("boiled").y -= 7.5F * up;
                p("boiled").yRot = yaw;
                p("boiled").visible = stare > 0.02F;
                head.yRot += Mth.sin(t * 0.03F) * 0.15F * work;
                p("right_arm").yRot += Mth.sin(t * 0.11F) * 0.18F * work;
                p("right_arm").xRot += Mth.cos(t * 0.11F) * 0.10F * work;
                p("left_fore").xRot += Mth.sin(t * 0.09F) * 0.10F * work;
            }
            case "cribman_foundry" -> {
                body.visible = !(k.ownShutter() && k.shutter(1) > 0.9F);         // the drawer that comes open is not his
                p("counter").visible = !(k.ownShutter() && k.shutter(1) > 0.5F);   // 0.186.0: cleared away for the night
                float[] far = {6.0F, 5.0F, 2.5F, 4.0F, 3.0F, 1.0F};
                for (int i = 0; i < 6; i++) {                             // one at a time, as he looks for something; and then all of them
                    float own = Mth.clamp(stare * 1.6F - i * 0.12F, 0, 1), look = Math.max(0, Mth.sin(t * 0.045F + i * Mth.TWO_PI / 6) - 0.75F) * 4;
                    p("drawer" + i).z -= far[i] * own + 3.5F * look * work;
                    p("in" + i).y -= (i == 3 ? 1.3F : i == 5 ? 0 : 3.4F) * Mth.clamp(own * 2 - 1, 0, 1);
                    if (i < 2) p("in" + i).yRot = yaw * 0.4F;
                }
                head.yRot += yaw * 0.5F + Mth.sin(t * 0.04F) * 0.4F * work;
                head.xRot += 0.30F * work;
                head.zRot += side * 0.25F * stare;
                hands(t, work, 0.10F, 0.12F);
            }
            case "foreman_foundry" -> {
                p("counter").visible = !(k.ownShutter() && k.shutter(1) > 0.5F);   // 0.186.0: cleared away for the night
                float slip = stare * stare * (3 - 2 * stare) + Math.max(0, Mth.sin(t * 0.05F) - 0.9F) * 1.5F * work;
                p("waist").x -= side * 3.0F * slip;                          // each bit of him a little further along
                body.x += side * 3.5F * slip;
                head.x -= side * 7.0F * slip;
                p("crown").x += side * 6.0F * slip;
                p("crown").yRot = yaw * 0.6F;
                p("crown").y -= 0.4F * slip;
                head.yRot += yaw * 0.4F;
                hands(t, work, 0.08F, 0.10F);
                p("tool").xRot += Mth.sin(t * 0.06F) * 0.10F;
            }
            case "tapper_foundry" -> {
                p("counter").visible = !(k.ownShutter() && k.shutter(1) > 0.5F);   // 0.186.0: cleared away for the night
                float gape = Mth.clamp(stare * 1.4F, 0, 1), pour = Mth.clamp((stare - 0.6F) * 2.5F, 0, 1);
                head.yRot += yaw * 0.35F * (1 - pour) + Mth.sin(t * 0.03F) * 0.2F * work;
                head.xRot += 0.10F * work + 0.12F * pour;
                head.y -= 1.5F * gape;
                p("jaw").y += 1.0F * gape;
                p("jaw").xRot += 0.75F * gape + 0.05F * Mth.sin(t * 0.07F);
                p("pour").visible = pour > 0.05F;
                p("pour").yScale = pour * 1.05F;
                p("pour").xScale = 0.85F + 0.2F * Mth.sin(t * 0.6F);
                p("bucket").zRot = Mth.sin(t * 1.3F) * 0.02F * pour;
                hands(t, work, 0.09F, 0.12F);
            }
            case "tinker_foundry" -> {
                boolean sprung = stare > 0.6F;                              // nothing, and nothing, and then
                float since = Mth.clamp((stare - 0.6F) * 2.5F, 0, 1), bounce = sprung ? 1 + Mth.sin(t * 0.55F) * 0.06F + (1 - since) * 0.25F : 0;
                p("crank").xRot = t * 0.12F * (sprung ? 0 : 1);
                p("right_arm").xRot -= 0.55F * work;
                p("right_fore").xRot -= (0.7F + Mth.sin(t * 0.12F) * 0.2F) * work;
                p("lidd").xRot = sprung ? -2.1F : -Math.max(0, Mth.sin(t * 0.12F) - 0.92F) * 1.5F;
                p("jack").visible = p("spring").visible = sprung;
                p("spring").yScale = 0.75F * bounce;
                p("jack").y -= 5.8F * bounce;
                p("jack").zRot = sprung ? Mth.sin(t * 0.38F) * 0.14F + side * 0.12F : 0;
                p("jack").x += sprung ? Mth.sin(t * 0.38F) * 0.6F : 0;
                p("jack").yRot = yaw;
                head.yRot += yaw * 0.3F;
                p("left_arm").yRot += Mth.sin(t * 0.09F) * 0.10F * work;
            }
            // ---- the Crypt's own shops (0.172.0)
            case "baker_crypt" -> {
                float lift = stare * stare * (3 - 2 * stare), knead = Mth.sin(t * 0.17F) * work;
                p("veil").xRot = -2.95F * lift - Math.max(0, Mth.sin(t * 0.05F)) * 0.10F;  // the cloth goes up by itself, and there is nobody
                head.xRot += 0.30F * work + pitch * 0.5F;
                head.yRot += yaw * 0.8F;
                head.zRot += side * 0.14F * lift + Mth.sin(t * 0.04F) * 0.02F;
                body.xRot += Math.abs(knead) * 0.08F;
                p("dough").yScale = 1 - 0.18F * Math.abs(knead);
                hands(t, work, 0.16F, 0.18F);
                p("right_arm").xRot -= 0.35F * lift;
                p("left_arm").xRot -= 0.35F * lift;
            }
            case "gardener_crypt" -> {
                float out = stare * stare * (3 - 2 * stare);
                for (int i = 0; i < 3; i++) {
                    float own = Mth.clamp(out * 1.6F - i * 0.25F, 0, 1), slow = t * 0.13F + i * 2.1F;
                    ModelPart a = p("sprout" + i), b = p("twist" + i);
                    a.visible = own > 0.03F;
                    a.zScale = own;
                    a.yRot = (i == 0 ? 0.35F : i == 1 ? -0.35F : 0) * own + Mth.sin(slow) * 0.12F;
                    a.xRot = (i == 2 ? 0.30F : -0.20F) + Mth.cos(slow) * 0.10F;
                    b.yRot = Mth.sin(slow - 0.8F) * 0.35F + yaw * 0.3F;
                    b.xRot = Mth.cos(slow - 0.8F) * 0.25F;
                    for (int j = 0; j < 3; j++) p("feel" + i + "_" + j).xRot += Mth.sin(t * 0.3F + j * 2 + i) * 0.3F;
                }
                p("head_jaw").xRot = 0.75F * out;
                p("head_eyes").visible = false;
                head.zRot += side * (0.12F + 0.35F * out);                       // it hangs: they only wear it
                head.xRot += 0.45F * work;
                head.yRot += yaw * 0.6F;
                for (int i : new int[]{0, 4, 9, 12}) p("up" + i).zRot += Mth.sin(t * 0.04F + i) * 0.05F;
                body.y += Mth.sin(t * 0.06F) * 0.4F;
                hands(t, work, 0.09F, 0.13F);
            }
            case "mason_crypt" -> {
                float push = stare * stare * (3 - 2 * stare), shove = push > 0.9F ? Math.max(0, Mth.sin(t * 0.5F)) * 0.4F : 0;
                head.z += 3.5F * work - 2.2F * push - shove;                       // up against the hole
                head.zRot += side * 0.14F * push;
                head.yRot += yaw * 0.35F;
                for (int i = 0; i < 4; i++) {
                    ModelPart b = p("brick" + i);
                    b.z -= 1.5F * push + shove * (i % 2 == 0 ? 1.5F : 0.7F);
                    b.zRot = (i % 2 == 0 ? 0.10F : -0.13F) * push;
                }
                float lay = Mth.sin(t * 0.10F) * work;
                p("right_arm").yRot += lay * 0.20F - 0.25F * push;
                p("right_arm").xRot += 0.12F * push;
                p("right_fore").zRot += lay * 0.30F - 0.35F * push;
                p("tool").zRot = lay * 0.4F;
            }
            case "fletcher_crypt" -> {
                float draw = Mth.clamp(stare * 1.15F, 0, 1);
                draw = draw * draw * (3 - 2 * draw);
                float strain = draw > 0.95F ? Mth.sin(t * 2.3F) * 0.25F : 0;
                p("arrow").z += 5.5F * draw + strain;
                for (int i = 0; i < 2; i++) {
                    float s = i == 0 ? -1 : 1;
                    String o = i == 0 ? "r" : "l";
                    p("limb_" + o).yRot -= 0.32F * draw * s;                      // the ends come back with the string
                    p("tip_" + o).yRot -= 0.16F * draw * s;
                    p("cord_" + o).yRot = 0.40F * draw * s;
                }
                body.yRot = yaw * 0.5F;
                head.yRot += yaw * 0.4F;
                head.zRot += side * 0.22F * draw;
                p("head_jaw").xRot = 0.10F + 0.35F * draw;
                p("head_eyes").visible = stare > 0.3F;
                hands(t, work, 0.08F, 0.13F);
            }
            case "painter_crypt" -> {
                float open = stare < 0.35F ? 0 : Mth.clamp((stare - 0.35F) * 1.55F, 0, 1);
                float peek = Mth.clamp((stare - 0.12F) * 5, 0, 1), tremble = Mth.sin(t * 0.9F) * 0.03F * open;
                p("leaf_r").yRot = 1.75F * open + 0.05F * peek + tremble;
                p("leaf_l").yRot = -1.75F * open - 0.05F * peek + tremble;
                for (int i = 0; i < 4; i++) {                                     // the fingers come first
                    float own = Mth.clamp(stare * 7 - i * 0.7F, 0, 1);
                    for (String o : new String[]{"r", "l"}) {
                        ModelPart g = p("grip_" + o + i);
                        g.visible = own > 0.02F;
                        g.xScale = own;
                        g.y += Mth.sin(t * 0.35F + i * 1.4F) * 0.15F * open;
                    }
                }
                p("within").visible = open > 0.15F && (t + 11) % 83 > 4;
                p("within").x += Mth.clamp(yaw * 2, -1.2F, 1.2F);
                p("halo").zRot = t * 0.006F;
                head.yRot += yaw * 0.3F;
                head.xRot += 0.16F * work;
                p("right_arm").yRot += Mth.sin(t * 0.11F) * 0.18F * work;
                p("right_fore").xRot += Mth.cos(t * 0.11F) * 0.12F * work;
            }
            case "smith_crypt" -> {
                float sit = stare * stare * (3 - 2 * stare), lie = 1 - sit;
                body.xRot = -Mth.HALF_PI * lie;                                   // flat on his back, as he was carved
                body.yRot = -Mth.HALF_PI * lie;
                body.zRot = 0;
                body.y -= 1.5F * lie;
                float turn = Mth.clamp((stare - 0.55F) * 2.2F, 0, 1);
                head.yRot += yaw * turn;
                head.xRot += pitch * 0.5F * turn;
                p("eyes").visible = stare > 0.6F;
                for (int i = 0; i < 2; i++) {
                    float s = i == 0 ? -1 : 1;
                    String o = i == 0 ? "right" : "left";
                    p(o + "_arm").xRot += 0.50F * lie - 0.25F * sit;
                    p(o + "_arm").zRot = 0.10F * s * lie;
                    p(o + "_fore").xRot += -1.05F * lie + 0.75F * sit;
                    p(o + "_fore").zRot = (0.95F * lie + 0.15F * sit) * s;
                }
            }
            case "brewer_crypt" -> {
                float open = stare * stare * (3 - 2 * stare), rattle = Math.max(0, Mth.sin(t * 0.09F) - 0.75F) * 4 * work;
                p("lid").xRot = -1.35F * open - rattle * Math.abs(Mth.sin(t * 1.3F)) * 0.12F;
                p("peek").y += 7.0F - 9.5F * open;                                // the eyes come up to see who it is
                p("peek").visible = open > 0.05F;
                for (int i = 0; i < 2; i++) {
                    p("eye" + i).yRot = yaw + Mth.sin(t * 0.07F + i * 2) * 0.4F * (1 - open);
                    p("eye" + i).xRot = pitch;
                    p("eye" + i).y += Mth.sin(t * 0.11F + i * 1.7F) * 0.5F;
                }
                float talk = stare > 0.5F ? Math.max(0, Mth.sin(t * 0.45F)) * 0.9F : 0.1F + Math.max(0, Mth.sin(t * 0.04F)) * 0.3F;
                p("maw_up").y -= talk;
                p("maw_down").y += talk;
                float beat = (float) Math.pow(Math.max(0, Mth.sin(t * (0.16F + 0.14F * stare))), 6);
                p("beat").xScale = p("beat").yScale = p("beat").zScale = 1 + 0.35F * beat;
                p("wave").zRot = Mth.sin(t * 0.30F) * 0.45F * stare;
                p("wave").y += 6.0F * work;
                p("chest").yRot = Mth.sin(t * 0.05F) * 0.06F;
                head.yRot += yaw * 0.25F;
                hands(t, work, 0.10F, 0.15F);
            }
            case "collector_crypt" -> {
                int speaking = (int) (t / 14) * 7 % 12;                           // they finish each other's sentences
                for (int i = 0; i < 12; i++) {
                    String n = i == 5 ? "head" : "skull" + (i < 5 ? i : i - 1);
                    ModelPart s = p(n);
                    float idle = Mth.sin(t * 0.021F + i * 2.4F), own = Mth.clamp(stare * 2.0F - i * 7 % 12 * 0.08F, 0, 1);
                    boolean talks = !(k.ownShutter() && k.shutter(1) > 0.3F) && (stare > 0.4F ? i == speaking : (int) (t / 30) % 23 == i);   // 0.184.0: shut, not one of them
                    s.yRot = Mth.clamp(idle * 1.6F, -0.7F, 0.7F) * (1 - own) + Mth.clamp(yaw - (i % 4 - 1.5F) * 0.10F, -0.9F, 0.9F) * own;
                    s.xRot = pitch * 0.6F * own;
                    s.zRot = Mth.sin(t * 0.03F + i) * 0.05F + (talks ? Mth.sin(t * 0.6F) * 0.10F : 0);
                    s.z -= talks ? 1.6F * own : 0;
                    p(n + "_jaw").xRot = talks ? 0.12F + Math.abs(Mth.sin(t * 0.75F)) * 0.45F : 0.04F;
                    p(n + "_eyes").visible = talks || stare > 0.97F && (t % 160) < 12;     // and now and then all at once
                }
                hands(t, work, 0.10F, 0.14F);
                body.xRot = 0;
            }
            // ---- the Old Road's own shops (0.151.0)
            case "baker_road" -> {
                float open = stare * stare * (3 - 2 * stare), tap = Math.max(0, Mth.sin(t * 0.9F)) * Math.max(0, Mth.sin(t * 0.07F)) * work;
                p("crust").xRot = -1.05F * open - 0.10F * tap;                 // something knocks to be let out, and then it is
                p("crust").y -= 0.5F * tap;
                head.yRot += yaw * 0.5F;
                head.zRot += Mth.sin(t * 0.05F) * 0.04F;
                for (int i = 0; i < 5; i++) {
                    ModelPart b = p("bird" + i);
                    float own = Mth.clamp(open * 1.8F - i * 0.16F, 0, 1);
                    b.visible = own > 0.02F;
                    b.y += 5 - 9.0F * own + Mth.sin(t * 0.5F + i * 2) * 0.5F * own;
                    b.yRot = yaw * 0.6F + ((t * 0.05F + i * 0.37F) % 1 < 0.25F ? 0.7F * (i % 2 * 2 - 1) : 0);   // the way birds look: in jerks
                    b.zRot = Mth.clamp(b.x * 0.05F, -0.3F, 0.3F) * own;
                }
                hands(t, work, 0.11F, 0.15F);
            }
            case "gardener_road" -> {
                float open = stare * stare * (3 - 2 * stare), shake = stare > 0.6F ? Mth.sin(t * 1.9F) * 0.05F : 0;
                p("door").yRot = 1.95F * open + Math.max(0, Mth.sin(t * 0.7F)) * Math.max(0, Mth.sin(t * 0.06F) - 0.6F) * 0.35F * work;
                p("captive").z -= 5.0F * open;                                   // he gets as far as the sill
                p("captive").y += 0.8F * open + Mth.sin(t * 0.09F) * 0.3F;
                p("captive").yRot = yaw * 0.5F + shake * 2;
                p("captive").zRot = shake + side * 0.10F * open;
                p("grip0").visible = p("grip1").visible = open > 0.3F;
                head.yRot += yaw * 0.25F + Mth.sin(t * 0.03F) * 0.15F * work;
                p("twig0").zRot += Mth.sin(t * 0.05F) * 0.05F;
                p("twig1").zRot -= Mth.sin(t * 0.05F + 1) * 0.05F;
                hands(t, work, 0.08F, 0.12F);
            }
            case "mason_road" -> {
                float curl = stare * stare * (3 - 2 * stare), flap = Mth.sin(t * 0.08F);   // like a sheet of paper with a face on it
                body.xRot += 0.10F * work + 0.16F * curl + flap * 0.02F;
                p("chest").xRot += 0.10F * work + 0.30F * curl + flap * 0.03F;
                head.xRot += 0.15F * work - 0.42F * curl + flap * 0.05F;
                head.yRot += yaw * 0.3F;
                head.zRot += side * 0.16F * curl;
                for (int s = 0; s < 2; s++) {
                    ModelPart eye = p("eye" + s);
                    eye.xScale = eye.yScale = 0.8F + 0.45F * curl;
                    eye.zScale = 0.6F + 1.1F * curl;
                    eye.yRot = Mth.clamp(yaw, -0.6F, 0.6F) + (s == 0 ? 0.2F : -0.2F) * work;
                    eye.xRot = 0.35F * work;
                }
                p("roller").xRot = Mth.sin(t * 0.06F) * 1.2F * work;
                p("right_arm").xRot -= 0.45F * curl;
                p("left_arm").xRot -= 0.45F * curl;
                hands(t, work, 0.10F, 0.16F);
            }
            case "fletcher_road" -> {
                boolean blink = (t + 31) % 97 < 5;
                float open = blink ? 0 : Mth.clamp(stare * 1.5F - 0.1F, 0, 1);
                p("lid_up").yScale = p("lid_down").yScale = Math.max(0.04F, 1 - open);
                p("pupil").x += Mth.clamp(yaw * 4, -3, 3);
                p("pupil").y += Mth.clamp(pitch * 4, -2, 2);
                p("pupil").xScale = p("pupil").yScale = stare > 0.85F ? 0.72F + Mth.sin(t * 0.4F) * 0.04F : 1;
                head.yRot += yaw * 0.4F + Mth.sin(t * 0.035F) * 0.15F * work;
                head.zRot += side * 0.12F * stare;
                for (int i = 0; i < 4; i++) p("shaft" + i).zRot += Mth.sin(t * 1.7F + i) * 0.03F * stare;
                hands(t, work, 0.07F, 0.12F);
            }
            case "painter_road" -> {
                for (int i = 0; i < 4; i++) {                                 // one face after the other, and then the wall behind them
                    float off = Mth.clamp(stare * 2.6F - i * 0.52F, 0, 1);
                    ModelPart sheet = p("sheet" + i);
                    sheet.xRot = -2.75F * off - 0.03F - Math.max(0, Mth.sin(t * 0.06F + i * 0.4F)) * 0.05F;
                    sheet.zRot = off * (i % 2 == 0 ? 0.10F : -0.12F);
                }
                head.yRot += yaw * 0.7F;
                head.xRot += pitch * 0.6F + 0.10F * work;
                head.zRot += side * 0.10F * stare;
                p("right_arm").yRot += Mth.sin(t * 0.13F) * 0.22F * work;
                p("right_fore").xRot += Mth.cos(t * 0.13F) * 0.12F * work;
                p("left_fore").xRot += Mth.sin(t * 0.09F) * 0.08F * work;
            }
            case "smith_road" -> {
                float shut = stare < 0.45F ? 0 : Mth.clamp((stare - 0.45F) * 8, 0, 1);   // click
                float jolt = shut >= 1 && stare < 0.98F ? Mth.sin(t * 3) * 0.05F : 0;
                p("jaw_front").xRot = 1.22F * (1 - shut) + 0.10F * shut + jolt;
                p("jaw_back").xRot = -1.30F * (1 - shut) - 0.10F * shut - jolt;
                head.yRot += yaw * 0.4F;
                head.xRot += 0.12F * work + pitch * 0.3F;
                float up = blow(t, 32) * work;
                p("right_fore").xRot -= 0.9F * up;
                p("right_arm").xRot -= 0.25F * up;
                p("left_fore").xRot += Mth.sin(t * 0.08F) * 0.08F * work;
            }
            case "brewer_road" -> {
                float[] fan = {0.75F, 0.42F, 0.12F, -0.12F, -0.42F, -0.75F, 0};
                for (int i = 0; i < 7; i++) {                                 // they hang off him, until they have smelt somebody
                    float own = Mth.clamp(stare * 1.7F - i % 4 * 0.18F, 0, 1), slow = t * 0.09F + i * 1.3F;
                    ModelPart a = p("leech" + i), b = p("mid" + i), c = p("end" + i);
                    boolean high = i == 6;
                    a.xRot = -(high ? 2.5F : 1.05F) * own + Mth.sin(slow) * 0.06F;
                    b.xRot = (high ? 0.75F : -0.35F) * own + Mth.sin(slow - 0.7F) * 0.14F;
                    c.xRot = (high ? 0.25F : -0.15F) * own;
                    a.zRot = fan[i] * own * 0.9F + Mth.cos(slow) * 0.05F;
                    b.zRot = fan[i] * own * 0.4F + yaw * 0.3F * own;
                    float gulp = 1 + Math.max(0, Mth.sin(t * 0.25F + i)) * (0.12F + 0.12F * own);
                    c.xScale = c.zScale = gulp;
                }
                head.yRot += yaw * 0.6F;
                head.xRot += pitch * 0.5F + 0.10F * work;
                hands(t, work, 0.09F, 0.13F);
            }
            case "collector_road" -> {
                float open = Mth.clamp(stare * 1.6F, 0, 1), rise = Mth.clamp(stare * 1.8F - 0.6F, 0, 1);
                p("lidd").xRot = -1.9F * open - Math.max(0, Mth.sin(t * 0.08F) - 0.7F) * 0.5F * work;   // now and then he looks out
                head.visible = open > 0.04F || p("lidd").xRot < -0.02F;
                head.y -= 6.5F * rise - 3 * (1 - open);
                head.yRot = yaw + side * 0.1F;
                head.zRot = side * 0.14F * rise + Mth.sin(t * 0.06F) * 0.04F * rise;
                body.zRot += Mth.sin(t * 0.04F) * 0.02F;
                hands(t, work, 0.10F, 0.14F);
                p("left_arm").xRot -= 0.25F * stare;
            }
            // ---- the Cemetery's
            case "gardener_cemetery" -> {
                head.yRot += yaw;
                head.xRot += 0.34F * work + pitch;
                hands(t, work, 0.10F, 0.14F);
                float under = k.ownShutter() ? k.shutter(1) : 0;            // 0.184.0: she lies back down in her bed
                body.y += 24 * under;
                body.visible = under < 0.95F;
                boolean open = stare > 0.45F;
                for (String s : new String[]{"r", "l"}) {
                    float out = s.equals("r") ? 1 : -1;
                    p("bud_" + s).visible = !open;
                    p("bloom_" + s).visible = open;
                    p("bloom_" + s).yRot = -0.55F * out;                  // the stalks grow apart, the flowers both face you
                    p("bloom_" + s).zRot = Mth.sin(t * 0.04F) * 0.3F * out;
                    float grown = Mth.clamp((stare - 0.45F) * 2, 0.15F, 1);
                    p("bloom_" + s).xScale = grown;
                    p("bloom_" + s).yScale = grown;
                    p("stalk_" + s).xRot += 0.5F * work + Mth.sin(t * 0.07F + out) * 0.06F;
                }
            }
            case "mason_cemetery" -> {
                float up = blow(t, 30) * work;                            // he does it himself, chisel to the face
                p("left_arm").xRot -= 0.75F * work;
                p("left_fore").xRot -= 0.35F * work;
                p("left_arm").yRot += -0.35F * work;
                p("right_arm").xRot -= (0.70F + up * 0.25F) * work;
                p("right_fore").xRot -= (0.10F + up * 0.55F) * work;
                p("blank").visible = stare < 0.6F;
                p("named").visible = stare >= 0.6F;
                head.yRot += yaw * 0.7F;
                head.xRot += 0.12F * work + 0.10F * stare;
                head.z += Math.max(0, 1 - Math.abs(t % 30 / 30 - 0.80F) * 18) * 0.5F * work;
            }
            case "fletcher_cemetery" -> {
                ModelPart cage = p("cage");
                if (k.ownShutter()) cage.y -= 32 * k.shutter(1);              // 0.184.0: winched up, two blocks
                cage.zRot = Mth.sin(t * 0.045F) * 0.05F;
                cage.yRot = Mth.sin(t * 0.021F) * 0.25F * work;
                cage.xRot = 0.16F * stare + Mth.cos(t * 0.045F) * 0.02F;      // swings in to look at you
                head.yRot += yaw - cage.yRot;
                head.xRot += 0.35F * work + pitch;
                head.z -= 2.6F * stare;
                p("jaw").xRot += 0.45F * stare;
                hands(t, work, 0.08F, 0.12F);
                p("right_arm").xRot -= 0.55F * stare;
                p("left_arm").xRot -= 0.55F * stare;
                p("right_fore").xRot += 0.55F * stare;
                p("left_fore").xRot += 0.55F * stare;
            }
            case "painter_cemetery" -> {
                head.yRot += yaw + Mth.sin(t * 0.035F) * 0.15F * work;
                head.xRot += 0.16F * work + pitch;
                float off = stare * stare * (3 - 2 * stare);
                ModelPart mask = p("mask");
                mask.y += 9.5F * off;
                mask.x += 4.5F * side * off;
                mask.z -= 2.0F * off;
                mask.zRot = 0.45F * side * off;
                p("eyes").visible = stare > 0.25F && Mth.sin(t * 0.13F) > -0.97F;
                p("right_fore").xRot += Mth.sin(t * 0.21F) * 0.16F * work;
                p("right_arm").yRot += Mth.sin(t * 0.09F) * 0.16F * work;
            }
            case "smith_cemetery" -> {
                float up = blow(t, 28) * work;
                p("right_arm").xRot -= up * 0.45F;
                p("right_fore").xRot -= up * 0.75F;
                float open = stare * stare * (3 - 2 * stare);
                boolean in = k.ownShutter() && k.shutter(1) > 0.8F;           // 0.184.0: his arms go in before the lid does
                p("right_arm").visible = !in;
                p("left_arm").visible = !in;
                p("lid").yRot = 1.95F * open + (stare < 0.05F ? Math.max(0, Mth.sin(t * 0.23F)) * 0.04F : 0);
                p("inside").z -= 2.2F * open;
                p("inside").visible = stare > 0.02F;
                head.yRot += yaw;
                head.xRot += pitch;
                p("jaw").xRot += 0.40F * open;
            }
            case "brewer_cemetery" -> {
                head.yRot += yaw + Mth.sin(t * 0.04F) * 0.12F * work;
                head.xRot += 0.22F * work + pitch;
                head.zRot += side * 0.16F * stare;
                p("beak").xRot -= 0.42F * stare;
                p("jaw").xRot += 0.50F * stare;
                p("tongue").xRot = -0.22F * stare + Mth.sin(t * 0.25F) * 0.10F * stare;
                p("tongue").yRot = Mth.sin(t * 0.17F) * 0.14F * stare;
                p("tongue").visible = stare > 0.1F;
                p("awake").visible = stare > 0.5F;
                p("jarred").y += Mth.sin(t * 0.05F) * 0.5F;
                p("jarred").yRot = yaw * 0.6F;
                hands(t, work, 0.05F, 0.10F);
            }
            case "collector_cemetery" -> {
                head.zRot += Mth.sin(t * 0.05F) * 0.05F;                   // he does not look up; it does
                hands(t, work, 0.06F, 0.10F);
                boolean awake = stare > 0.4F;
                p("shut").visible = !awake;
                p("agape").visible = awake;
                ModelPart sack = p("sack");
                float breath = Mth.sin(t * 0.07F) * 0.015F;
                sack.xScale = 1 + breath;
                sack.yScale = 1 - breath;
                sack.xRot += 0.18F * stare;
                sack.yRot += yaw * 0.35F;
                sack.y -= 4.0F * stare;                                    // it rears up over him
            }
            // ---- the Sunken Garden's
            case "gardener_garden" -> {
                body.zRot += Mth.sin(t * 0.045F) * 0.06F;
                head.yRot += yaw;
                head.xRot += 0.30F * work + pitch * 0.6F;
                float chew = work * Math.max(0, Mth.sin(t * 0.09F)) * 0.10F, open = stare * stare * (3 - 2 * stare);
                p("lobe_t").xRot -= chew + 0.62F * open;
                p("lobe_b").xRot += chew * 0.5F + 0.42F * open;
                p("left_in").zRot += Mth.sin(t * 0.23F) * 0.25F;            // still waving
                p("left_in").visible = stare > 0.05F;
                p("awake").visible = stare > 0.4F;
                p("potted").zRot = Mth.sin(t * 1.9F) * 0.06F * stare;       // he shakes his head at you
                hands(t, work, 0.12F, 0.16F);
            }
            case "mason_garden" -> {
                float up = stare * stare * (3 - 2 * stare);
                body.y -= 12.5F * up;                                       // up she comes
                body.visible = stare > 0.02F;
                head.yRot += yaw * 0.8F;
                head.xRot += pitch + 0.25F * (1 - up);
                p("well").visible = !k.ownShutter();                        // 0.184.0: she has a proper one round her
                p("fringe").xRot = -0.05F;
                p("fringe").xScale = 1 - 0.85F * Mth.clamp((stare - 0.6F) * 2.5F, 0, 1);
                p("fringe").x += 3.4F * side * Mth.clamp((stare - 0.6F) * 2.5F, 0, 1);
                float pat = Mth.sin(t * 0.15F) * work;
                p("right_fore").xRot += pat * 0.16F;
                p("left_fore").xRot -= pat * 0.16F;
                p("right_arm").yRot += Mth.sin(t * 0.07F) * 0.10F * work;
                p("left_arm").yRot += Mth.cos(t * 0.07F) * 0.10F * work;
            }
            case "fletcher_garden" -> {
                body.zRot += Mth.sin(t * 0.06F) * 0.05F;                    // sways like something growing
                float snap = Math.max(0, Mth.sin(t * 0.037F) - 0.96F) * 25;
                head.yRot += yaw + (Mth.sin(t * 0.03F) > 0 ? 0.35F : -0.25F) * work;
                head.xRot += pitch + 0.25F * work;
                head.zRot += side * 0.75F * stare;                          // the head goes right over
                body.xRot += 0.24F * stare;
                for (String s : new String[]{"right", "left"}) {
                    float o = s.equals("left") ? 1 : -1;
                    p(s + "_arm").xRot -= 0.55F * stare + snap * 0.10F * work;
                    p(s + "_arm").zRot += -0.35F * o * stare;
                    p(s + "_fore").xRot -= 0.55F * stare;
                    p(s + "_hook").xRot -= 0.45F * stare + Mth.sin(t * 0.2F + o) * 0.12F;
                    p("fang_" + (o > 0 ? "l" : "r")).zRot += o * (0.12F + 0.22F * stare) * (1 + Mth.sin(t * 0.5F)) * 0.6F;
                    p("feel_" + (o > 0 ? "l" : "r")).xRot += Mth.sin(t * 0.13F + o * 1.7F) * 0.22F;
                }
            }
            case "painter_garden" -> {
                body.y -= 6.0F * stare;
                head.yRot += yaw * 0.4F;                                    // the face never quite looks; the wings do
                head.xRot += 0.18F * work + 0.30F * stare;
                float open = stare * stare * (3 - 2 * stare), beat = Mth.sin(t * 0.08F) * 0.05F;
                for (String s : new String[]{"r", "l"}) {
                    float o = s.equals("l") ? 1 : -1;
                    p("wing_" + s).yRot = o * (-1.12F * (1 - open) - beat + 0.10F * open);
                    p("spot_" + s).visible = stare > 0.35F;
                    p("spot_" + s).yScale = Mth.sin(t * 0.11F) > 0.975F ? 0.1F : Mth.clamp((stare - 0.35F) * 3, 0.1F, 1);
                    p("feel_" + s).xRot += Mth.sin(t * 0.16F + o) * 0.10F;
                }
                p("right_fore").xRot += Mth.sin(t * 0.21F) * 0.16F * work;
                p("right_arm").yRot += Mth.sin(t * 0.09F) * 0.16F * work;
            }
            case "smith_garden" -> {
                float up = blow(t, 30) * work, open = stare * stare * (3 - 2 * stare);
                p("right_arm").xRot -= up * 0.55F;
                p("right_fore").xRot -= up * 0.35F;
                p("helm").xRot = -0.95F * open;                             // tips the helmet back like a lid
                p("helm").z += 5.5F * open;
                p("helm").y -= 1.0F * open;
                p("face").y += 6.0F - 9.0F * open;
                p("face").yRot = yaw;
                p("face").visible = stare > 0.03F;
                for (String s : new String[]{"r", "l"}) {
                    float o = s.equals("l") ? 1 : -1;
                    p("stalk_" + s).zRot += Mth.sin(t * 0.09F + o * 2) * 0.16F;
                    p("stalk_" + s).xRot = Mth.cos(t * 0.07F + o) * 0.14F;
                    p("whisk_" + s).zRot += Mth.sin(t * 0.21F + o) * 0.25F;
                    for (int i = 0; i < 3; i++) p("leg_" + s + i).zRot += Math.max(0, Mth.sin(t * 0.12F + i * 2 + o)) * 0.14F * o * work;
                }
                p("nip_right").zRot = -0.45F * Math.max(0, Mth.sin(t * 0.30F)) * (0.3F + 0.7F * stare);
                p("nip_left").zRot = -0.45F * Math.max(0, Mth.sin(t * 0.30F + 2)) * (0.3F + 0.7F * stare);
            }
            case "brewer_garden" -> {
                float lift = stare * stare * (3 - 2 * stare);
                head.yRot += yaw + Mth.sin(t * 0.04F) * 0.15F * work;
                head.xRot += 0.20F * work + pitch * 0.5F;
                p("veil").yScale = 1 - 0.93F * lift;                          // the veil goes up by itself
                p("cells").visible = stare > 0.7F;
                p("cells").z += Mth.sin(t * 1.7F) * 0.05F * stare;
                for (int i = 0; i < 4; i++) {
                    ModelPart bee = p("bee" + i);
                    float a = t * (0.055F + i * 0.013F) + i * 1.7F, wide = 1 - 0.55F * stare;
                    bee.x += Mth.sin(a) * 6 * wide - bee.x * 0.4F * stare;
                    bee.y += Mth.sin(a * 1.7F) * 3;
                    bee.z += Mth.cos(a) * 3;
                    bee.yRot = a;
                }
                p("right_fore").xRot += Mth.sin(t * 0.18F) * 0.12F * work;
                hands(t, work, 0.05F, 0.08F);
            }
            case "collector_garden" -> {
                float open = stare * stare * (3 - 2 * stare);
                body.y -= 5.0F * open;
                p("brow").y -= 10.0F * open;                                // what you took for a rock behind the stall
                p("brow").xRot = -0.10F * open;
                p("jaw").y += 0.6F * open;
                p("teeth_b").visible = p("teeth_t").visible = stare > 0.08F;
                p("eyes").visible = stare > 0.45F && Mth.sin(t * 0.07F) > -0.985F;
                p("rod").xRot += Mth.sin(t * 0.05F) * 0.05F - 0.10F * open;
                p("rod2").yRot += Mth.sin(t * 0.04F) * 0.10F * work - 0.20F * open;     // hangs between the eyes
                ModelPart man = p("puppet");
                float jig = Mth.sin(t * 0.22F) * work;
                man.y += 6.5F * open - Math.abs(jig) * 1.5F;
                man.zRot = Mth.sin(t * 0.11F) * 0.14F * work;
                man.yRot = yaw * 0.6F + Mth.sin(t * 0.06F) * 0.4F * work;
                p("nod").xRot = Mth.sin(t * 0.22F) * 0.14F * work + 0.75F * open;     // and it goes limp
                p("nod").zRot = 0.35F * side * open;
                p("smile").visible = stare < 0.5F;
                p("slack").visible = stare >= 0.5F;
                p("wave_l").zRot = -0.6F - 1.5F * work - Mth.sin(t * 0.30F) * 0.5F * work + 0.55F * open;
                p("wave_r").zRot = 0.6F * work;
            }
            // ---- the Foundry's
            case "gardener_foundry" -> {
                body.zRot += Mth.sin(t * 0.04F) * 0.04F;
                head.yRot += yaw;
                head.xRot += 0.35F * work + pitch;
                p("blade").zRot = t * (0.02F + 0.75F * stare);               // it spins up when it sees you
                p("blade2").zRot = -t * (0.03F + 0.95F * stare);
                p("awake").visible = stare > 0.4F;
                p("shut").visible = stare <= 0.4F;
                head.x += Mth.sin(t * 2.7F) * 0.12F * stare;
                p("leaf_r").zRot += Mth.sin(t * 0.07F) * 0.08F + 0.35F * stare;
                p("leaf_l").zRot -= Mth.sin(t * 0.07F) * 0.08F + 0.35F * stare;
                hands(t, work, 0.10F, 0.14F);
                float snip = 0.10F + 0.30F * Math.max(0, Mth.sin(t * 0.33F));
                for (String s : new String[]{"right", "left"}) {
                    p(s + "_snip0").zRot = -snip;
                    p(s + "_snip1").zRot = snip;
                }
            }
            case "mason_foundry" -> {
                float open = stare * stare * (3 - 2 * stare);
                head.yRot += yaw * 0.7F;
                head.xRot += 0.10F * work + pitch * 0.5F;
                p("half_r").yRot = 1.55F * open;
                p("half_l").yRot = -1.55F * open;
                p("core").visible = stare > 0.02F;
                for (int i = 0; i < 3; i++) p("drip" + i).yScale = 0.4F + 0.9F * ((t * (0.012F + i * 0.004F) + i * 0.4F) % 1);
                hands(t, work, 0.06F, 0.10F);
                p("tool").zRot = Mth.sin(t * 0.08F) * 0.5F * work;             // pouring
            }
            case "fletcher_foundry" -> {
                head.yRot += yaw;
                head.xRot += 0.28F * work + pitch;
                float out = Mth.clamp((stare - 0.55F) * 5, 0, 1);             // all at once
                ModelPart nails = p("nails");
                nails.visible = out > 0.02F;
                nails.xScale = nails.zScale = 0.52F + 0.48F * out;
                nails.yScale = 0.70F + 0.30F * out;
                nails.y -= 1.8F * (1 - out);
                head.zRot += Mth.sin(t * 3.1F) * 0.02F * stare;
                hands(t, work, 0.09F, 0.16F);
                p("piece").yRot = Mth.sin(t * 0.05F) * 0.3F * work;
            }
            case "painter_foundry" -> {
                float near = stare * stare * (3 - 2 * stare);
                body.z -= 7.5F * near;                                      // it comes off the wall
                body.xScale = body.yScale = 1 + 0.10F * near;
                head.zRot += Mth.sin(t * 0.03F) * 0.08F + side * 0.42F * near;
                head.y -= 1.5F * near;
                p("eyes").visible = Mth.sin(t * 0.09F) > -0.97F;
                p("grin").visible = stare > 0.55F;
                p("right_arm").zRot += Mth.sin(t * 0.11F) * 0.22F * work - 1.05F * near;
                p("left_arm").zRot += Mth.cos(t * 0.09F) * 0.16F * work + 1.05F * near;
                p("right_fore").zRot += Mth.sin(t * 0.16F) * 0.25F * work - 0.9F * near;
                p("left_fore").zRot += 0.9F * near;
                ModelPart brush = p("brush");                                // paints by itself
                brush.x += Mth.sin(t * 0.16F) * 2.2F * work;
                brush.z += Mth.cos(t * 0.11F) * 1.4F * work;
                brush.zRot = Mth.sin(t * 0.16F) * 0.35F * work;
                brush.y += 1.6F * Math.min(1, stare * 4);
                brush.xRot = 1.45F * Math.min(1, stare * 4);                 // and is dropped
            }
            case "smith_foundry" -> {
                float up = blow(t, 32) * work, hit = work * Math.max(0, 1 - Math.abs(t % 32 / 32 - 0.80F) * 16);
                p("right_arm").xRot -= 1.25F * work - up * 0.15F;              // his own head is the anvil
                p("right_arm").zRot += 0.15F * work;
                p("right_fore").xRot -= 0.75F * work - up * 0.65F;
                p("right_fore").zRot += 0.45F * work;
                head.xRot += 0.30F * work + pitch + hit * 0.10F;
                head.y += hit * 1.2F;
                head.yRot += yaw;
                head.zRot += side * 0.14F * stare;
                p("calm").visible = stare <= 0.5F;
                p("awake").visible = stare > 0.5F;
            }
            case "brewer_foundry" -> {
                float rise = Mth.clamp(stare * 1.4F - 0.2F, 0, 1);
                p("face").visible = rise > 0.05F;
                p("face").xScale = p("face").yScale = 0.35F + 0.65F * rise;
                p("face").x += yaw * 1.6F;
                p("palm").visible = stare > 0.8F;
                for (int i = 0; i < 3; i++) p("bubble" + i).y -= (t * (0.09F + i * 0.03F) + i * 2.3F) % 7;
                body.xRot += Mth.sin(t * 1.3F) * 0.006F;                      // under pressure
                p("lidtop").y -= Math.max(0, Mth.sin(t * 0.5F)) * 0.5F * (0.3F + stare);
                hands(t, work, 0.10F, 0.14F);
                p("right_arm").xRot -= 0.45F * stare;
                p("left_arm").xRot -= 0.45F * stare;
            }
            case "collector_foundry" -> {
                head.yRot += yaw * 0.8F;
                head.xRot += 0.12F * work + pitch * 0.6F;
                float late = stare * stare * (3 - 2 * stare);
                p("minute").zRot = Mth.lerp(late, (float) Math.floor(t / 20) * 0.105F % Mth.TWO_PI, 0);
                p("hour").zRot = Mth.lerp(late, 2.1F, 0);                    // both hands to twelve
                p("glare").visible = stare > 0.6F;
                p("card").visible = stare > 0.05F;
                p("card").yScale = Math.max(0.02F, late);
                p("card").xRot = -0.16F - Mth.sin(t * 0.2F) * 0.04F;
                p("bell").zRot = Mth.sin(t * 2.4F) * 0.14F * (stare > 0.5F && stare < 1 ? 1 : 0);
                hands(t, work, 0.07F, 0.12F);
            }
            default -> head.yRot += yaw;
        }
    }

    /** Both hands busy over the counter, one and then the other. */
    private void hands(float t, float work, float upper, float lower) {
        float m = Mth.sin(t * 0.17F) * work;
        p("right_arm").xRot -= m * upper;
        p("left_arm").xRot += m * upper;
        p("right_fore").xRot += m * lower;
        p("left_fore").xRot -= m * lower;
    }

    private void baker(float t, float stare, float yaw, float pitch, float side) {
        float work = 1 - stare;
        ModelPart body = p("body"), head = p("head"), jaw = p("jaw"), dough = p("dough");
        // Kneading: the shoulders go into it, one hand and then the other, and the dough gives under them.
        float push = Mth.sin(t * 0.17F);
        body.xRot += Math.abs(push) * 0.09F * work;
        body.zRot += push * 0.03F * work;
        hands(t, work, 0.16F, 0.20F);
        float squash = Math.abs(push) * work;
        dough.yScale = 1.08F - squash * 0.30F;
        dough.xScale = 1 + squash * 0.14F;
        dough.zRot = push * 0.05F * work;

        // The head hangs over the work until someone is near. Then it comes up and round, too far over, and the jaw drops.
        head.xRot += 0.38F * work + pitch;
        head.yRot += yaw;
        float twitch = Mth.sin(t * 0.031F) > 0.93F ? Mth.sin(t * 2.6F) : 0;
        head.zRot += stare * 0.30F * side + twitch * 0.05F;
        if (has("gullet")) {                                // the head comes up off the collar and the jaw stays behind
            head.y -= stare * 3.5F;
            jaw.y += stare * 3.6F;
            jaw.z -= stare * 1.6F;
        }
        jaw.xRot += stare * 0.42F + Math.max(0, twitch) * 0.12F + Mth.sin(t * 0.05F) * 0.03F;
        float open = 0.05F * Mth.sin(t * 0.06F) + stare * 0.08F;            // what grew in the split head breathes on its own
        p("half_r").zRot -= open;
        p("half_l").zRot += open;
        lick(p("candle"), t, 0.9F);
        lick(p("fire"), t + 40, 0.55F);
        p("blades").zRot = t * 0.9F;
        p("fan").zRot += Mth.sin(t * 1.9F) * 0.02F;
        float gulp = Math.max(0, Mth.sin(t * 0.12F));
        p("throat").zScale = 1 + gulp * 2.0F;
        p("throat").xScale = 1 + gulp * 0.3F;
        p("frog").yRot += yaw * 0.7F;
    }

    private static void lick(ModelPart p, float t, float speed) {
        p.yScale = 1 + 0.16F * Mth.sin(t * speed) + 0.10F * Mth.sin(t * speed * 2.3F + 1);
        p.xScale = 1 - 0.10F * Mth.sin(t * speed + 0.6F);
        p.zRot = 0.09F * Mth.sin(t * speed * 0.7F);
    }

    static final class Renderer extends MobRenderer<Keepers.Keeper, KeeperModel> {
        private final ResourceLocation skin;

        Renderer(EntityRendererProvider.Context c, String look) {
            super(c, new KeeperModel(c.bakeLayer(layer(look)), look), 0.6F);
            skin = new ResourceLocation(Nightblock.MODID, "textures/entity/keeper_" + look + ".png");
            RenderType glow = RenderType.eyes(new ResourceLocation(Nightblock.MODID, "textures/entity/keeper_" + look + "_glow.png"));
            addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return glow;
                }
            });
        }

        @Override
        public ResourceLocation getTextureLocation(Keepers.Keeper k) {
            return skin;
        }

        /** The model is as big as it is drawn: what lies on the counter has to lie on the counter. */
        @Override
        protected void scale(Keepers.Keeper k, PoseStack pose, float partial) {}

        @Override
        public boolean shouldRender(Keepers.Keeper k, Frustum f, double x, double y, double z) {
            return k.shouldRender(x, y, z) && f.isVisible(k.getBoundingBox().inflate(1.6));
        }
    }
}
