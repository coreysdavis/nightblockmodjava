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
import static dev.nightblock.WonderParts.rounds;
import static dev.nightblock.WonderParts.time;

/** What the Eclipse weapons of the third set (0.104.0) wear; tools/wonder_set_c.py makes the shapes. */
final class WonderWorksLooks {
    private WonderWorksLooks() {}

    static final String[] MODELS = {"trinity/slide", "trinity/frame", "trinity/head", "trinity/jaw", "trinity/eyes", "trinity/mag", "trinity/chain", "trinity/chain_glow",
            "timekeeper/slide", "timekeeper/frame", "timekeeper/gear", "timekeeper/hour", "timekeeper/minute", "timekeeper/glass", "timekeeper/sand", "timekeeper/pendulum", "timekeeper/mag",
            "snowball/frame", "snowball/fan", "snowball/globe", "snowball/flakes", "snowball/scarf", "snowball/mag", "snowball/ball",
            "inhale_exhale/front", "inhale_exhale/horns", "inhale_exhale/fold", "inhale_exhale/board", "inhale_exhale/rear", "inhale_exhale/cheek",
            "spectrum/frame", "spectrum/crystal", "spectrum/prism", "spectrum/mag",
            "harvester/frame", "harvester/blade", "harvester/ear", "harvester/face", "harvester/crow", "harvester/crow_head", "harvester/wing"};

    static void register(Map<String, Map<String, WonderParts.Look>> looks) {
        looks.put("trinity", Map.of("upper", plain("trinity/slide"), "B93R", Trinity::frame, "mag_standard", plain("trinity/mag")));
        looks.put("timekeeper", Map.of("slide", plain("timekeeper/slide"), "gun", Timekeeper::frame, "magazine", plain("timekeeper/mag")));
        looks.put("snowball", Map.of("ump45", Snowball::frame, "magazine", Snowball::magazine));
        looks.put("inhale_exhale", Map.of("barrel", Breath::front, "rear_part", Breath::rear));
        looks.put("spectrum", Map.of("m16a1", Spectrum::frame, "magazine", plain("spectrum/mag")));
        looks.put("harvester", Map.of("gun", Harvester::frame));
    }

    private static float r(int rgb, int shift) {
        return (rgb >> shift & 255) / 255F;
    }

    private static void tinted(String name, PoseStack pose, MultiBufferSource buf, int rgb, float strength) {
        float k = 0.12F + 0.88F * strength;
        part(name, pose, buf, LightTexture.FULL_BRIGHT, LIT, r(rgb, 16) * k, r(rgb, 8) * k, r(rgb, 0) * k, true);
    }

    /** Beretta 93R. A hound with three heads: they bite one after another, blue, gold, red. */
    private static final class Trinity {
        private static final int[] EYES = {0x4AA8FF, 0xFFC23C, 0xFF4A2A};
        private static final float[][] AT = {{2.2F, 8.5F, -2.6F, 48}, {0, 7.0F, -3.0F, 0}, {-2.2F, 8.5F, -2.6F, -48}};
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();
        private static final float[] bit = {-1000, -1000, -1000};
        private static int next, had = -1;

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            part("trinity/frame", pose, buf, light, false);
            if (where.firstPerson()) {
                int n = rounds(gun);
                float quiet = Math.min(time() - bit[0], Math.min(time() - bit[1], time() - bit[2]));
                if (quiet > 5 || quiet < 0) next = 0;
                for (int i = n; i < had && i < n + 3; i++) {
                    bit[next % 3] = time();
                    next++;
                }
                had = n;
            }
            for (int i = 0; i < 3; i++) {
                float since = where.firstPerson() ? time() - bit[i] : 1000, snap = since < 0 ? 0 : fade(since, 4), breath = 0.5F + 0.5F * Mth.sin(time() * 0.12F + i * 2.1F);
                float[] a = AT[i];
                pose.pushPose();
                pose.translate(-a[0] / 16, a[1] / 16, (a[2] - 1.6F * snap) / 16);
                pose.mulPose(Axis.YP.rotationDegrees(a[3] + 3 * Mth.sin(time() * 0.05F + i * 1.9F)));
                pose.mulPose(Axis.XP.rotationDegrees(4 * breath + 14 * snap));
                part("trinity/head", pose, buf, light, false);
                tinted("trinity/eyes", pose, buf, EYES[i], 0.55F + 0.15F * breath + 0.3F * snap);
                pose.pushPose();
                pose.translate(0, -0.35F / 16, -0.5F / 16);
                pose.mulPose(Axis.XP.rotationDegrees(-6 - 5 * breath - 32 * snap));
                part("trinity/jaw", pose, buf, light, false);
                pose.popPose();
                puff(at(pose, 0, 1.0F, 0.75F), pose.last().pose(), GLOW, buf, 0.9F + 1.1F * snap, EYES[i], 0.4F + 0.15F * breath + 0.45F * snap);
                if (snap > 0.05F) puff(at(pose, 0, 0.1F, -3.1F), pose.last().pose(), GLOW, buf, 1.2F + 2 * snap, EYES[i], snap);
                pose.popPose();
            }
        }
    }

    /** Timeless .50. A clockmaker's bench: gears, a clock that keeps the world's time, an hourglass for a magazine count. */
    private static final class Timekeeper {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();
        private static float wound;

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            float since = shots.since(gun, where), kick = fade(since, 9);
            if (where.firstPerson()) wound += shots.passed() * (0.35F + 9 * kick);
            part("timekeeper/frame", pose, buf, light, false);
            // gears that mesh, by jerks as a clock's do
            float beat = (float) Math.floor(time() / 10) * 9 + Math.min(1, time() % 10 / 2) * 9;
            for (int side = -1; side <= 1; side += 2) for (int i = 0; i < 2; i++) {
                pose.pushPose();
                pose.translate(side * (0.78F + 0.2F * i) / 16, (i == 0 ? 7.15F : 6.7F) / 16, (i == 0 ? -0.2F : -1.75F) / 16);
                pose.mulPose(Axis.XP.rotationDegrees((i == 0 ? 1 : -1.5F) * (beat + wound) + 15 * i));
                float s = i == 0 ? 1 : 0.68F;
                pose.scale(1, s, s);
                part("timekeeper/gear", pose, buf, light, false);
                pose.popPose();
            }
            // the time of day; a shot throws the hands round
            long day = net.minecraft.client.Minecraft.getInstance().level == null ? 0 : net.minecraft.client.Minecraft.getInstance().level.getDayTime();
            float hours = (day % 24000) / 1000F + 6, spin = 360 * kick;
            hand("timekeeper/hour", hours * 30 + spin, pose, buf);
            hand("timekeeper/minute", hours * 360 + spin * 3, pose, buf);
            puff(at(pose, 2.35F, 8.3F, 4.1F), pose.last().pose(), GLOW, buf, 2.0F + 1.5F * kick, 0xFFE9B8, 0.16F + 0.5F * kick);
            // sand: what is left above, what is spent below
            float full = Mth.clamp(rounds(gun) / 9F, 0, 1);
            for (int i = 0; i < 2; i++) {
                float h = i == 0 ? full : 1 - full;
                if (h < 0.04F) continue;
                pose.pushPose();
                pose.translate(0, (i == 0 ? 5.75F : 4.15F) / 16, -3.2F / 16);
                pose.scale(1, h, 1);
                part("timekeeper/sand", pose, buf, light, true);
                pose.popPose();
            }
            puff(at(pose, 0, 5.6F, -3.2F), pose.last().pose(), GLOW, buf, 1.3F + 1.2F * kick, 0xFFC860, 0.3F + 0.5F * kick);
            part("timekeeper/glass", pose, buf, light, RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS), 1, 1, 1, false);
            pose.pushPose();
            pose.translate(1.35F / 16, 7.9F / 16, 2.2F / 16);
            pose.mulPose(Axis.XP.rotationDegrees(20 * Mth.sin(time() * Mth.PI / 20)));
            part("timekeeper/pendulum", pose, buf, light, false);
            pose.popPose();
        }

        private static void hand(String name, float turn, PoseStack pose, MultiBufferSource buf) {
            pose.pushPose();
            pose.translate(-2.35F / 16, 8.3F / 16, 4.0F / 16);
            pose.mulPose(Axis.ZP.rotationDegrees(-turn));
            part(name, pose, buf, LightTexture.FULL_BRIGHT, false);
            pose.popPose();
        }
    }

    /** UMP45. A snow cannon: the fan at the muzzle runs up as it fires, the globe is shaken. */
    private static final class Snowball {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();
        private static float turned, speed, shaken;

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            float since = shots.since(gun, where), kick = fade(since, 4);
            if (where.firstPerson()) {
                float dt = shots.passed();
                speed += ((since < 6 ? 62 : 5) - speed) * Math.min(1, dt * (since < 6 ? 0.35F : 0.05F));
                shaken = Math.max(shaken - dt * 0.012F, since < 6 ? 1 : 0);
                turned = (turned + dt * speed) % 360;
            }
            part("snowball/frame", pose, buf, light, false);
            pose.pushPose();
            pose.translate(0, 10.5F / 16, -12.3F / 16);
            pose.mulPose(Axis.ZP.rotationDegrees(where.firstPerson() ? turned : time() * 5));
            part("snowball/fan", pose, buf, light, false);
            pose.popPose();
            puff(at(pose, 0, 10.5F, -13.6F), pose.last().pose(), GLOW, buf, 1.6F + 2.2F * kick, 0x8CD0FF, 0.3F + 0.6F * kick);
            for (int i = 0; i < 3; i++) {
                pose.pushPose();
                pose.translate(-2.75F / 16, 10.9F / 16, 3.4F / 16);
                pose.mulPose(Axis.YP.rotationDegrees(time() * (1.2F + 5 * shaken) + i * 120));
                pose.mulPose(Axis.XP.rotationDegrees(i * 60 + time() * (0.7F + 7 * shaken) * (i == 1 ? -1 : 1)));
                part("snowball/flakes", pose, buf, light, true);
                pose.popPose();
            }
            puff(at(pose, 2.75F, 10.9F, 3.4F), pose.last().pose(), GLOW, buf, 1.9F, 0xA8DCFF, 0.22F + 0.4F * shaken);
            part("snowball/globe", pose, buf, light, RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS), 1, 1, 1, false);
        }

        static void magazine(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            part("snowball/mag", pose, buf, light, false);
            for (int i = 0; i < 2; i++) {
                pose.pushPose();
                pose.translate(-0.95F / 16, 6.6F / 16, (0.3F - i * 0.7F) / 16);
                pose.mulPose(Axis.ZP.rotationDegrees(-10 - 7 * Mth.sin(time() * 0.13F + i) - 0.35F * speed));
                pose.mulPose(Axis.XP.rotationDegrees(8 * Mth.sin(time() * 0.09F + i * 2) + 0.4F * speed));
                part("snowball/scarf", pose, buf, light, false);
                pose.popPose();
            }
        }
    }

    /** Double-barrel. Bellows that fill and empty, and a cloud that holds its breath. */
    private static final class Breath {
        private static float air = 0.45F;
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();

        /** 0 empty, 1 full. */
        private static float air(int who, ItemDisplayContext where) {
            int doing = WonderWorksFx.breath(who);
            float since = WonderWorksFx.breathed(who), rest = 0.45F + 0.05F * Mth.sin(time() * 0.07F);
            float want = doing == 1 ? 1 : doing == 2 && since < 9 ? 0 : rest;
            if (!where.firstPerson()) return want;
            float dt = shots.passed();
            air += (want - air) * Math.min(1, dt * (doing == 1 ? 0.22F : doing == 2 && since < 9 ? 0.7F : 0.08F));
            return air;
        }

        static void front(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int who = holder(gun, where), doing = WonderWorksFx.breath(who);
            float a = air(who, where), blown = doing == 2 ? fade(WonderWorksFx.breathed(who), 5) : 0, tremble = doing == 1 ? 0.03F * Mth.sin(time() * 2.6F) : 0;
            part("inhale_exhale/front", pose, buf, light, false);
            float each = 0.35F + 0.75F * a + tremble;
            for (int i = 0; i < 4; i++) {
                pose.pushPose();
                pose.translate(0, (7.1F - i * each) / 16, 0);
                pose.scale(1 + 0.07F * a, each, 1);
                part("inhale_exhale/fold", pose, buf, light, false);
                pose.popPose();
            }
            pose.pushPose();
            pose.translate(0, (7.1F - 4 * each) / 16, 0);
            part("inhale_exhale/board", pose, buf, light, false);
            pose.popPose();
            pose.pushPose();
            pose.translate(0, 0, -12F / 16);
            part("inhale_exhale/horns", pose, buf, light, false);
            puff(at(pose, 1.15F, 8.75F, -13.2F), pose.last().pose(), GLOW, buf, doing == 1 ? 2.6F : 1.4F, 0x5CB4FF, doing == 1 ? 0.8F : 0.35F);
            puff(at(pose, -1.15F, 8.75F, -13.2F), pose.last().pose(), GLOW, buf, 1.4F + 2.4F * blown, 0xFF8A4A, (doing == 1 ? 0.6F : 0.35F) + 0.6F * blown);
            pose.popPose();
        }

        static void rear(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int who = holder(gun, where);
            float a = where.firstPerson() ? air : WonderWorksFx.breath(who) == 1 ? 1 : 0.45F;
            part("inhale_exhale/rear", pose, buf, light, false);
            for (int s = -1; s <= 1; s += 2) {
                pose.pushPose();
                pose.translate(-(2.75F + s * 0.95F) / 16, 8.35F / 16, 3.0F / 16);
                float big = 0.72F + 0.62F * a;
                pose.scale(big, big, 0.7F + 0.7F * a);
                part("inhale_exhale/cheek", pose, buf, light, false);
                pose.popPose();
            }
            if (a > 0.8F) puff(at(pose, 2.75F, 8.5F, 3.6F), pose.last().pose(), GLOW, buf, 2.4F, 0xBFE4FF, (a - 0.8F) * 1.6F);
        }
    }

    /** M16A1. Glass and mother of pearl: of five crystals the next colour stands lit, and the prism shows it too. */
    private static final class Spectrum {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();
        private static float turned;

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            float kick = fade(shots.since(gun, where), 4);
            if (where.firstPerson()) turned = (turned + shots.passed() * (2 + 24 * kick)) % 360;
            int n = rounds(gun), next = Math.floorMod(n, 5);
            part("spectrum/frame", pose, buf, light, false);
            // a fan, from the right over the top to the left: red, yellow, green, blue, violet
            for (int i = 0; i < 5; i++) {
                int c = WonderWorks.COLOURS[4 - i];
                boolean lit = n > 0 && 4 - i == next;
                float turn = -34 + i * 38, tall = lit ? 1.3F + 0.05F * Mth.sin(time() * 0.4F) : 0.85F;
                pose.pushPose();
                pose.translate(-2.1F / 16, 9.6F / 16, -0.55F / 16);
                pose.mulPose(Axis.ZP.rotationDegrees(turn));
                pose.translate(0, 1.15F / 16, 0);
                pose.scale(tall, tall, tall);
                tinted("spectrum/crystal", pose, buf, c, lit ? 1 : 0.55F);
                puff(at(pose, 0, 1.0F, 0.4F), pose.last().pose(), GLOW, buf, lit ? 2.0F : 0.8F, c, lit ? 0.8F : 0.16F);
                pose.popPose();
            }
            pose.pushPose();
            pose.translate(0, 0, -12F / 16);
            int now = WonderWorks.COLOURS[next];
            pose.pushPose();
            pose.translate(0, 9.55F / 16, -11.6F / 16);
            pose.mulPose(Axis.ZP.rotationDegrees(where.firstPerson() ? turned : time() * 2));
            tinted("spectrum/prism", pose, buf, 0xE8F4FF, 0.75F + 0.25F * kick);
            for (int i = 0; i < 5; i++) {
                double a = i * 2 * Math.PI / 5;
                puff(at(pose, (float) Math.cos(a) * 1.1F, (float) Math.sin(a) * 1.1F, -0.6F), pose.last().pose(), GLOW, buf, 0.7F + 0.8F * kick, WonderWorks.COLOURS[i], 0.45F + 0.4F * kick);
            }
            pose.popPose();
            puff(at(pose, 0, 9.55F, -12.6F), pose.last().pose(), GLOW, buf, 1.3F + 2 * kick, now, 0.35F + 0.6F * kick);
            pose.popPose();
        }
    }

    /** Springfield 1873. Harvest time: the pumpkin burns by the kills in a row, an ear of wheat ripens for each, and the crow is pleased. */
    private static final class Harvester {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int who = holder(gun, where), streak = WonderWorksFx.streak(who);
            float glad = fade(WonderWorksFx.reaped(who), 9), kick = fade(shots.since(gun, where), 6), flame = 0.9F + 0.1F * Mth.sin(time() * 0.9F) * Mth.sin(time() * 0.37F);
            part("harvester/frame", pose, buf, light, false);
            pose.pushPose();
            pose.translate(0, 0, -16F / 16);
            part("harvester/blade", pose, buf, light, false);
            if (streak > 0) for (int i = 0; i < 3; i++) puff(at(pose, 0, 5.4F + i * 0.9F, -13F + i * 2.2F), pose.last().pose(), GLOW, buf, 0.9F + 0.15F * streak + glad, 0x9CFFB0, 0.08F * streak + 0.4F * glad);
            pose.popPose();
            float heat = Math.min(1, (0.25F + 0.125F * streak + 0.6F * glad) * flame);
            tinted("harvester/face", pose, buf, streak >= 4 ? 0xFFE070 : 0xFFA030, heat);
            puff(at(pose, 2.45F, 9.3F, 3.5F), pose.last().pose(), GLOW, buf, 2.0F + 0.35F * streak + 1.5F * glad, 0xFF8A20, 0.25F + 0.75F * heat);
            for (int i = 0; i < 6; i++) {
                boolean ripe = i < streak;
                float z = -2.6F - i * 1.5F;
                pose.pushPose();
                pose.translate(-1.25F / 16, 9.6F / 16, z / 16);
                pose.mulPose(Axis.ZP.rotationDegrees((ripe ? 16 : 34) + 3 * Mth.sin(time() * 0.08F + i * 0.8F) + 10 * kick));
                int c = ripe ? 0xFFD050 : 0x8A7A58;
                part("harvester/ear", pose, buf, ripe ? LightTexture.FULL_BRIGHT : light, RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS), r(c, 16), r(c, 8), r(c, 0), false);
                pose.popPose();
                if (ripe) puff(at(pose, 1.9F, 11.6F, z), pose.last().pose(), GLOW, buf, 0.9F, 0xFFC040, 0.35F + 0.4F * glad);
            }
            // the crow: looks about, hops at a kill, ducks at a shot
            float look = 28 * Mth.sin((float) Math.floor(time() / 26) * 2.1F), hop = Math.abs(Mth.sin(WonderWorksFx.reaped(who) * 0.55F)) * glad;
            pose.pushPose();
            pose.translate(1.3F / 16, (10.55F + 0.9F * hop - 0.4F * kick) / 16, -5.4F / 16);
            part("harvester/crow", pose, buf, light, false);
            for (int s = -1; s <= 1; s += 2) {
                pose.pushPose();
                pose.translate(s * 0.45F / 16, 1.45F / 16, 0);
                pose.mulPose(Axis.ZP.rotationDegrees(s * (-78 + 95 * glad * Math.abs(Mth.sin(time() * 1.1F)))));
                pose.scale(s, 1, 1);
                part("harvester/wing", pose, buf, light, RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS), 1, 1, 1, false);
                pose.popPose();
            }
            pose.translate(0, 1.75F / 16, -0.55F / 16);
            pose.mulPose(Axis.YP.rotationDegrees(look));
            part("harvester/crow_head", pose, buf, light, false);
            pose.popPose();
        }
    }
}
