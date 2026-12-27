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
        trade = look.contains("_") ? look.substring(0, look.indexOf('_')) : look;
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
        float t = age + k.getId() * 37 % 200;
        float stare = k.stare(age - k.tickCount), work = 1 - stare;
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
