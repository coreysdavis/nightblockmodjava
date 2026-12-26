package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

import static dev.nightblock.WonderLooks.LIT;
import static dev.nightblock.WonderLooks.fade;
import static dev.nightblock.WonderLooks.plain;
import static dev.nightblock.WonderParts.GLOW;
import static dev.nightblock.WonderParts.at;
import static dev.nightblock.WonderParts.holder;
import static dev.nightblock.WonderParts.part;
import static dev.nightblock.WonderParts.puff;
import static dev.nightblock.WonderParts.time;

/** What the Eclipse weapons of the sixth set wear; tools/wonder_set_f.py makes the shapes. */
final class WonderActsLooks {
    private WonderActsLooks() {}

    static final String[] MODELS = {"glassmaker/frame", "glassmaker/petal", "glassmaker/mag", "glassmaker/splinter", "glassmaker/core",
            "debt_collector/frame", "debt_collector/bead", "debt_collector/tape", "debt_collector/stamp", "debt_collector/mag", "debt_collector/bill", "debt_collector/scrap",
            "marionette/frame", "marionette/lamp", "marionette/body", "marionette/head", "marionette/arm", "marionette/leg", "marionette/cord", "marionette/mag", "marionette/cross",
            "sentry_box/frame", "sentry_box/pip", "sentry_box/mag", "sentry_box/hut", "sentry_box/guard", "sentry_box/face", "sentry_box/musket",
            "block_party/frame", "block_party/tile", "block_party/ball", "block_party/round", "block_party/block0", "block_party/block1", "block_party/block2", "block_party/block3", "block_party/block4",
            "block_party/chip0", "block_party/chip1", "block_party/chip2", "block_party/chip3", "block_party/chip4",
            "stasis/frame", "stasis/jar", "stasis/fly", "stasis/left", "stasis/right", "stasis/bar", "stasis/light", "stasis/mag"};

    static void register(Map<String, Map<String, WonderParts.Look>> looks) {
        looks.put("glassmaker", Map.of("G3_default_gun", Glassmaker::frame, "magazine", plain("glassmaker/mag")));
        looks.put("debt_collector", Map.of("mk14_default", DebtCollector::frame, "magazine", plain("debt_collector/mag")));
        looks.put("marionette", Map.of("main_body", Marionette::frame, "magazine", plain("marionette/mag")));
        looks.put("sentry_box", Map.of("default_gun", SentryBox::frame, "magazine", plain("sentry_box/mag")));
        looks.put("block_party", Map.of("gun", BlockParty::frame, "round", plain("block_party/round")));
        looks.put("stasis", Map.of("AWP_body", Stasis::frame, "magzine", plain("stasis/mag")));
    }

    private static void lit(String name, PoseStack pose, MultiBufferSource buf, int rgb, float strength) {
        float k = 0.12F + 0.88F * Mth.clamp(strength, 0, 1);
        part(name, pose, buf, LightTexture.FULL_BRIGHT, LIT, (rgb >> 16 & 255) / 255F * k, (rgb >> 8 & 255) / 255F * k, (rgb & 255) / 255F * k, true);
    }

    private static void tint(String name, PoseStack pose, MultiBufferSource buf, int light, int c) {
        part(name, pose, buf, light, RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS), (c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F, false);
    }

    private static void move(PoseStack pose, float x, float y, float z) {
        pose.translate(-x / 16, y / 16, z / 16);
    }

    private static void glow(PoseStack pose, MultiBufferSource buf, float x, float y, float z, float size, int color, float strength) {
        if (strength > 0.01F) puff(at(pose, x, y, z), pose.last().pose(), GLOW, buf, size, color, strength);
    }

    /** G3. A church window: the rose lights a quarter for each coat of glass, and all of it blazes while a core is out. */
    private static final class Glassmaker {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int who = holder(gun, where);
            float k = WonderActsFx.glazed(who), kick = fade(shots.since(gun, where), 5), burst = fade(WonderActsFx.broke(who), 12), beat = 0.5F + 0.5F * Mth.sin(time() * 0.5F);
            boolean out = k >= 1;
            part("glassmaker/frame", pose, buf, LightTexture.pack(Math.max(8, LightTexture.block(light)), LightTexture.sky(light)), false);
            pose.pushPose();
            move(pose, 3.5F, 9.7F, 5.0F);
            for (int i = 0; i < 4; i++) {
                float on = burst > 0 ? burst : out ? 0.75F + 0.25F * beat : k * 4 > i + 0.01F ? 0.85F : 0.22F;
                pose.pushPose();
                pose.mulPose(Axis.ZP.rotationDegrees(-90 * i));
                lit("glassmaker/petal", pose, buf, WonderActsFx.STAINED[i], on);
                glow(pose, buf, 0, 0.9F, 0.3F, 1.0F, WonderActsFx.STAINED[i], 0.55F * on);
                pose.popPose();
            }
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(time() * (out ? 12 : 3)));
            float s = 0.15F + (out ? 0.05F * beat : 0) + 0.12F * burst;
            pose.scale(s, s, s);
            part("glassmaker/core", pose, buf, light, true);
            pose.popPose();
            glow(pose, buf, 0, 0, 0.5F, 1.6F + 2.5F * burst, 0xD8FBFF, out ? 0.4F + 0.4F * beat : 0.2F + burst);
            pose.popPose();
            // light that wanders through the panes
            float q = (time() * 0.02F) % 1;
            glow(pose, buf, 1.7F, 9.8F, -8 + 13 * q, 1.6F, 0xD8FBFF, 0.3F * Mth.sin(q * Mth.PI));
            glow(pose, buf, 0, 9.85F, -14.2F, 1.1F + 1.6F * kick, 0x9AF4FF, 0.3F + 0.6F * kick);
        }
    }

    /** Mk 14. A counting house: a bead goes over for each shot that is owed, the tape grows, and the stamp comes down when it is paid. */
    private static final class DebtCollector {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();
        private static final float[] over = new float[15];

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int who = holder(gun, where), n = WonderActsFx.owed(who);
            float kick = fade(shots.since(gun, where), 4), since = WonderActsFx.paid(who), t = time();
            int bright = LightTexture.pack(Math.max(9, LightTexture.block(light)), LightTexture.sky(light));
            part("debt_collector/frame", pose, buf, bright, false);
            for (int i = 0; i < 15; i++) {
                float to = i < n ? 1 : 0;
                if (where.firstPerson()) over[i] += (to - over[i]) * Math.min(1, 0.45F * shots.passed());
                float k = where.firstPerson() ? over[i] : to;
                int c = i % 5;
                pose.pushPose();
                // over: to the left, the first ones furthest
                move(pose, Mth.lerp(k, 2.2F + (4 - c) * 0.36F, 4.8F - c * 0.36F), 7.9F - i / 5, 0);
                tint("debt_collector/bead", pose, buf, bright, i < n ? 0xE04038 : i / 5 % 2 == 0 ? 0x4AA878 : 0xE8D8A8);
                pose.popPose();
            }
            if (n > 0) glow(pose, buf, 3.5F, 7.4F, 0.6F, 2.6F, 0xFF5A40, 0.12F + 0.03F * Math.min(15, n));
            // the tape: out of the till, over to the left, and down
            int l = Math.min(9, n);
            pose.pushPose();
            move(pose, 1.9F, 5.8F, 4.0F);
            pose.mulPose(Axis.YP.rotationDegrees(25));
            for (int i = 0; i < l; i++) {
                pose.mulPose(Axis.ZP.rotationDegrees((i == 0 ? 18 : 21) + (4 + 9 * kick) * Mth.sin(t * 0.25F - i * 0.9F)));
                part("debt_collector/tape", pose, buf, bright, false);
                pose.translate(0, 1 / 16F, 0);
            }
            pose.popPose();
            pose.pushPose();
            move(pose, 3.5F, 8.8F + (since < 4 ? 2.4F * Mth.sin(since / 4 * Mth.PI) : 0), 0);
            part("debt_collector/stamp", pose, buf, bright, false);
            pose.popPose();
            glow(pose, buf, 3.5F, 8.8F, 0.4F, 2.6F, 0xFF3028, 0.8F * (since < 4 ? 0 : fade(since - 4, 8)));
        }
    }

    /** M700. A theatre: the puppet dances for as long as others do outside, leaps at every shot, and hangs limp when there are none. */
    private static final class Marionette {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int who = holder(gun, where), n = WonderActsFx.puppets(who);
            float t = time(), leap = Math.max(fade(shots.since(gun, where), 9), fade(WonderActsFx.jerked(who), 8)), live = n > 0 ? 1 : 0.18F, b = t * 0.32F;
            part("marionette/frame", pose, buf, light, false);
            int stage = LightTexture.pack(Math.max(12, LightTexture.block(light)), LightTexture.sky(light));
            float up = 7.0F + 0.25F * live * Math.abs(Mth.sin(b)) + 0.5F * Mth.sin(leap * Mth.PI), s = 0.15F;
            pose.pushPose();
            move(pose, 3.6F + 0.25F * live * Mth.sin(b * 0.5F), up, -0.3F);
            pose.pushPose();
            pose.scale(s, s, s);
            pose.mulPose(Axis.YP.rotationDegrees(35 * live * Mth.sin(b * 0.5F)));
            pose.mulPose(Axis.ZP.rotationDegrees(8 * live * Mth.sin(b)));
            part("marionette/body", pose, buf, stage, false);
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(14 * live * Mth.sin(b * 0.5F) + (n > 0 ? 0 : 16)));
            part("marionette/head", pose, buf, stage, false);
            pose.popPose();
            for (int k = -1; k <= 1; k += 2) {
                pose.pushPose();
                move(pose, 2.4F * k, -0.5F, 0);
                pose.mulPose(Axis.ZP.rotationDegrees(-k * (12 + 75 * leap + live * (45 + 40 * Mth.sin(b + k)))));
                pose.mulPose(Axis.XP.rotationDegrees(-20 * live * Mth.sin(b * 2 + k)));
                part("marionette/arm", pose, buf, stage, false);
                pose.popPose();
                pose.pushPose();
                move(pose, 1.0F * k, -6.4F, 0);
                pose.mulPose(Axis.ZP.rotationDegrees(-k * (3 + 38 * leap + live * 10 * Math.max(0, Mth.sin(b + k)))));
                pose.mulPose(Axis.XP.rotationDegrees(-live * 40 * Math.max(0, Mth.sin(b + k * 1.6F))));
                part("marionette/leg", pose, buf, stage, false);
                pose.popPose();
            }
            pose.popPose();
            for (int k = -1; k <= 1; k++) {
                pose.pushPose();
                move(pose, 0.42F * k, k == 0 ? 0.7F : -0.1F, k == 0 ? 0 : 0.15F);
                pose.scale(1, Math.max(0.1F, 8.6F - up - (k == 0 ? 0.7F : -0.1F)), 1);
                part("marionette/cord", pose, buf, stage, false);
                pose.popPose();
            }
            pose.popPose();
            // footlights: one for each puppet outside
            for (int i = 0; i < 4; i++) {
                pose.pushPose();
                move(pose, 2.3F + i * 0.87F, 4.7F, 1.15F);
                lit("marionette/lamp", pose, buf, 0xFFE09A, i < n ? 1 : 0.15F);
                if (i < n) glow(pose, buf, 0, 0, 0.4F, 1.3F, 0xFFD080, 0.6F);
                pose.popPose();
            }
            glow(pose, buf, 3.6F, 6.8F, 0.2F, 2.6F, 0xFFD8A0, 0.14F + 0.2F * live + 0.2F * leap);
        }
    }

    /** RPK. A toy fort: the guard stands in his box until a reload sends him out; the row shows how much he would take along. */
    private static final class SentryBox {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int who = holder(gun, where), out = WonderActsFx.posted(who);
            float t = time(), kick = fade(shots.since(gun, where), 4), s = 0.15F;
            int bright = LightTexture.pack(Math.max(10, LightTexture.block(light)), LightTexture.sky(light));
            part("sentry_box/frame", pose, buf, light, false);
            pose.pushPose();
            move(pose, 3.4F, 6.2F, -1.2F);
            pose.scale(s, s, s);
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(4 * kick * Mth.sin(t * 2)));
            part("sentry_box/hut", pose, buf, bright, false);
            pose.popPose();
            if (out > 12) {
                boolean away = out < 1000;
                // away: only his bearskin hangs there; else he stands to attention and rattles along
                pose.pushPose();
                if (!away) {
                    move(pose, 0, 1.4F + 0.5F * kick * Math.abs(Mth.sin(t * 2)), 0.5F);
                    pose.mulPose(Axis.YP.rotationDegrees(8 * Mth.sin(t * 0.06F)));
                    part("sentry_box/guard", pose, buf, bright, false);
                    pose.pushPose();
                    pose.translate(0, 0, 0);
                    pose.mulPose(Axis.YP.rotationDegrees(22 * Mth.sin(t * 0.045F)));
                    part("sentry_box/face", pose, buf, bright, false);
                    pose.popPose();
                    move(pose, 0, 11, 0);
                    pose.mulPose(Axis.XP.rotationDegrees(-70));
                    part("sentry_box/musket", pose, buf, bright, false);
                }
                pose.popPose();
            } else {
                // he marches out
                pose.pushPose();
                move(pose, 0, 1.4F + 1.5F * Math.abs(Mth.sin(out * 0.9F)), 0.5F + out * 1.3F);
                float gone = 1 - out / 13F;
                pose.scale(gone, gone, gone);
                part("sentry_box/guard", pose, buf, bright, false);
                part("sentry_box/face", pose, buf, bright, false);
                pose.popPose();
            }
            pose.popPose();
            glow(pose, buf, 3.4F, 8.6F, 0.4F, 2.0F, 0xFFDC90, out < 1000 ? 0.35F + 0.1F * Mth.sin(t * 0.3F) : 0.12F);
            int full = Math.max(1, Gunsmith.magazine(gun)), left = WonderParts.rounds(gun);
            for (int i = 0; i < 8; i++) {
                boolean on = left * 8 > i * full;
                pose.pushPose();
                move(pose, 1.25F, 9.2F, 1.8F + i * 0.85F);
                if (on) lit("sentry_box/pip", pose, buf, 0xFFCC50, 0.85F);
                else tint("sentry_box/pip", pose, buf, light, 0x4A3A30);
                pose.popPose();
            }
        }
    }

    /** M320. A toy box: nine tiles that change to a beat, faster while a wall dances, and a mirror ball. */
    private static final class BlockParty {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int who = holder(gun, where);
            boolean on = WonderActsFx.party(who);
            float t = time(), beat = t / (on ? WonderActs.BEAT : 24), in = 1 - beat % 1, kick = fade(shots.since(gun, where), 8);
            int step = (int) beat, bright = LightTexture.pack(Math.max(11, LightTexture.block(light)), LightTexture.sky(light));
            part("block_party/frame", pose, buf, bright, false);
            for (int i = 0; i < 9; i++) {
                int c = WonderActsFx.TOYS[Math.floorMod(i * 2 + step * 3 + (i / 3) * step, 5)];
                float k = (i + step) % 2 == 0 ? 0.55F + 0.45F * in : on ? 0.4F : 0.22F;
                pose.pushPose();
                move(pose, 3.5F + (i % 3) * 1.1F, 10.0F + (i / 3) * 1.1F, -4.5F + 0.15F * k + 0.3F * kick * Mth.sin(i * 2 + t));
                lit("block_party/tile", pose, buf, c, Math.max(k, kick));
                glow(pose, buf, 0, 0, 0.4F, 1.2F, c, 0.45F * k * (on ? 1 : 0.6F));
                pose.popPose();
            }
            pose.pushPose();
            move(pose, 5.6F, 13.5F + 0.2F * Mth.sin(beat * Mth.TWO_PI) * (on ? 1 : 0.3F), 0.4F);
            pose.mulPose(Axis.YP.rotationDegrees(t * (on ? 11 : 3)));
            pose.scale(0.5F, 0.5F, 0.5F);
            part("block_party/ball", pose, buf, LightTexture.FULL_BRIGHT, false);
            pose.popPose();
            for (int i = 0; i < 7; i++) {
                float a = i * 0.9F + t * (on ? 0.12F : 0.03F), r = 1.4F + 0.9F * (i % 3);
                glow(pose, buf, 5.6F + 0.7F * r * Mth.cos(a), 13.5F + 0.5F * r * Mth.sin(a * 1.3F), -3.2F, 0.45F, WonderActsFx.TOYS[i % 5], on ? 0.8F : 0.35F);
            }
        }
    }

    /** AWP. A cold cabinet: the coils turn and the butterfly beats its wings, until something is held; then both stand still. */
    private static final class Stasis {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();
        private static float angle;

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int who = holder(gun, where);
            boolean held = WonderActsFx.cells(who) > 0;
            float kick = fade(shots.since(gun, where), 8);
            if (where.firstPerson()) angle += held ? 0 : shots.passed();
            float t = where.firstPerson() ? angle : held ? 0 : time(), flap = held ? 28 : 12 + 48 * Mth.sin(t * 0.55F);
            int bright = LightTexture.pack(Math.max(9, LightTexture.block(light)), LightTexture.sky(light));
            part("stasis/frame", pose, buf, bright, false);
            for (int k = 0; k < 6; k++) {
                float size = k < 3 ? 1.65F : 1.0F, y = k < 3 ? 7.05F : 7.7F, z = k < 3 ? -6.2F - 2.2F * k : -16.5F - 3 * (k - 3);
                pose.pushPose();
                move(pose, 0, y, z);
                pose.mulPose(Axis.ZP.rotationDegrees((k % 2 == 0 ? 1 : -1) * t * 3 + 30 * (k % 2)));
                pose.scale(size, size, 1);
                for (int i = 0; i < 6; i++) {
                    pose.pushPose();
                    pose.mulPose(Axis.ZP.rotationDegrees(60 * i));
                    lit("stasis/bar", pose, buf, held ? 0xC8FFFA : 0x4AD8D0, held ? 1 : 0.55F + 0.45F * kick);
                    pose.popPose();
                }
                pose.popPose();
            }
            pose.pushPose();
            move(pose, 3.2F, 8.0F + 0.35F * Mth.sin(t * 0.11F), 3.4F);
            pose.mulPose(Axis.YP.rotationDegrees(40 + 30 * Mth.sin(t * 0.035F)));
            pose.mulPose(Axis.XP.rotationDegrees(38));
            pose.scale(0.85F, 0.85F, 0.85F);
            int glows = held ? LightTexture.FULL_BRIGHT : LightTexture.pack(13, LightTexture.sky(light));
            part("stasis/fly", pose, buf, glows, false);
            for (int k = -1; k <= 1; k += 2) {
                pose.pushPose();
                pose.mulPose(Axis.ZP.rotationDegrees(-k * flap));
                part(k > 0 ? "stasis/left" : "stasis/right", pose, buf, glows, false);
                pose.popPose();
            }
            pose.popPose();
            glow(pose, buf, 3.2F, 8.0F, 3.6F, 2.4F, 0x6AF0E6, held ? 0.7F : 0.22F);
            pose.pushPose();
            move(pose, 3.2F, 6.15F, 3.4F);
            part("stasis/jar", pose, buf, bright, LIT, 1, 1, 1, false);
            pose.popPose();
            int n = WonderParts.rounds(gun);
            for (int i = 0; i < 6; i++) {
                pose.pushPose();
                move(pose, 1.15F, 6.6F, 1.0F + i * 0.75F);
                lit("stasis/light", pose, buf, 0x6AF0E6, i < n ? 0.9F : 0.1F);
                pose.popPose();
            }
            if (held) {
                // frost on the air round the jar
                for (int i = 0; i < 6; i++) glow(pose, buf, 3.2F + 1.8F * Mth.cos(i * 1.05F), 8.0F + 1.6F * Mth.sin(i * 1.9F), 4.0F, 0.3F, 0xFFFFFF, 0.7F);
            }
            glow(pose, buf, 0, 7.7F, -26, 1.2F + 2.5F * kick, 0x6AF0E6, 0.25F + 0.7F * kick);
        }
    }
}
