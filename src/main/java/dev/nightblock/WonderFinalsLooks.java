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

/** What the Eclipse weapons of the seventh set wear; tools/wonder_set_g.py makes the shapes. */
final class WonderFinalsLooks {
    private WonderFinalsLooks() {}

    static final String[] MODELS = {"bullet_garden/frame", "bullet_garden/can", "bullet_garden/mag", "bullet_garden/stem", "bullet_garden/bud", "bullet_garden/petal",
            "kaleidoscope/frame", "kaleidoscope/wedge", "kaleidoscope/bead", "kaleidoscope/gem", "kaleidoscope/ring",
            "horde_roller/frame", "horde_roller/machine", "horde_roller/knob", "horde_roller/globe", "horde_roller/head", "horde_roller/ball", "horde_roller/bit",
            "black_hole/frame", "black_hole/core", "black_hole/arc", "black_hole/coil", "black_hole/mag",
            "faultline/frame", "faultline/vein", "faultline/drum", "faultline/needle", "faultline/mag", "faultline/slab0", "faultline/slab1", "faultline/slab2", "faultline/lava", "faultline/chunk",
            "exit_wound/frame", "exit_wound/mag", "exit_wound/post", "exit_wound/leaf", "exit_wound/beyond", "exit_wound/sign", "exit_wound/lamp", "exit_wound/shred"};

    static void register(Map<String, Map<String, WonderParts.Look>> looks) {
        looks.put("bullet_garden", Map.of("m249_default", BulletGarden::frame, "magazine", plain("bullet_garden/mag")));
        looks.put("kaleidoscope", Map.of("main_body", Kaleidoscope::frame, "barrel_rotate", Kaleidoscope::ring));
        looks.put("horde_roller", Map.of("RPG", HordeRoller::frame, "rocket", HordeRoller::head));
        looks.put("black_hole", Map.of("scar_h", BlackHole::frame, "magazine", plain("black_hole/mag")));
        looks.put("faultline", Map.of("m107", Faultline::frame, "magazine", plain("faultline/mag")));
        looks.put("exit_wound", Map.of("m95", ExitWound::frame, "magzine", plain("exit_wound/mag")));
    }

    private static void lit(String name, PoseStack pose, MultiBufferSource buf, int rgb, float strength) {
        float k = 0.12F + 0.88F * Mth.clamp(strength, 0, 1);
        part(name, pose, buf, LightTexture.FULL_BRIGHT, LIT, (rgb >> 16 & 255) / 255F * k, (rgb >> 8 & 255) / 255F * k, (rgb & 255) / 255F * k, true);
    }

    private static void move(PoseStack pose, float x, float y, float z) {
        pose.translate(-x / 16, y / 16, z / 16);
    }

    private static void glow(PoseStack pose, MultiBufferSource buf, float x, float y, float z, float size, int color, float strength) {
        if (strength > 0.01F) puff(at(pose, x, y, z), pose.last().pose(), GLOW, buf, size, color, strength);
    }

    private static int bright(int light, int least) {
        return LightTexture.pack(Math.max(least, LightTexture.block(light)), LightTexture.sky(light));
    }

    /** M249. A window box: a flower for every eight that stand outside, and a watering can that tips when they are called on. */
    private static final class BulletGarden {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();
        private static final float[] grown = new float[8];

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int who = holder(gun, where), n = WonderFinalsFx.planted(who), lit = bright(light, 8);
            float kick = fade(shots.since(gun, where), 3), wet = WonderFinalsFx.watered(who), t = time(), passed = shots.passed();
            part("bullet_garden/frame", pose, buf, lit, false);
            for (int i = 0; i < 8; i++) {
                float to = Mth.clamp((n - i * 8) / 8F, 0, 1);
                if (where.firstPerson()) grown[i] += (to - grown[i]) * Math.min(1, passed * 0.12F);
                float k = where.firstPerson() ? grown[i] : to;
                pose.pushPose();
                move(pose, i % 2 == 0 ? 3.2F : 3.9F, 7.55F, -9.0F + i * 0.95F);
                pose.mulPose(Axis.ZP.rotationDegrees((i % 2 == 0 ? 5 : -7) + (2 + 12 * kick) * Mth.sin(t * 0.13F + i * 1.7F)));
                float s = 0.1F + 0.2F * k;
                pose.scale(s, s, s);
                WonderFinalsFx.petals(pose, buf, lit, WonderFinalsFx.PETALS[i % 6], Mth.clamp(k * 1.6F - 0.4F, 0, 1));
                pose.popPose();
            }
            float tip = wet < 40 ? Mth.sin(Mth.clamp(wet / 40F, 0, 1) * Mth.PI) : 0;
            pose.pushPose();
            move(pose, 4.6F - tip, 7.6F + 2.6F * tip, 1.2F - 0.8F * tip);
            pose.mulPose(Axis.XP.rotationDegrees(-34 * tip));
            pose.scale(0.8F, 0.8F, 0.8F);
            part("bullet_garden/can", pose, buf, lit, false);
            pose.popPose();
            if (tip > 0.4F) for (int i = 0; i < 9; i++) {
                float q = (t * 0.09F + i * 0.111F) % 1;
                glow(pose, buf, 3.6F + 0.4F * Mth.sin(i * 2.1F), 9.6F - 2.2F * q * q, -1.8F - 3.2F * q, 0.28F, 0x9AE0FF, 0.9F * (1 - q));
            }
        }
    }

    /** Minigun. You look into the end of it: six mirrored pairs of coloured glass, more of them lit the longer it fires. */
    private static final class Kaleidoscope {
        private static float angle;
        private static float asked;

        private static float turn(int who, ItemDisplayContext where) {
            if (!where.firstPerson()) return time() * 0.6F;
            float now = time(), d = Mth.clamp(now - asked, 0, 5);
            asked = now;
            return angle += d * (0.5F + 7 * WonderFinalsFx.wound(who));
        }

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int who = holder(gun, where);
            float k = WonderFinalsFx.wound(who), a = turn(who, where), kick = fade(WonderFinalsFx.streamed(who), 3);
            pose.pushPose();
            // low and small enough to see over
            move(pose, 0, 8.4F, 1.5F);
            pose.scale(0.66F, 0.66F, 0.66F);
            move(pose, 0, -8.4F, -1.5F);
            part("kaleidoscope/frame", pose, buf, bright(light, 8), false);
            pose.pushPose();
            move(pose, 0, 11.6F, 7.65F);
            for (int i = 0; i < 12; i++) {
                // each the mirror of its neighbour
                int s = i % 2 == 0 ? 1 : -1, c = (int) (a / 40) + i / 2 % 3;
                pose.pushPose();
                pose.mulPose(Axis.ZP.rotationDegrees(30 * i + 15 + s * 11 * Mth.sin(a * 0.06F)));
                float w = 0.75F + 0.35F * Mth.sin(a * 0.09F);
                pose.scale(w, 1, 1);
                lit("kaleidoscope/wedge", pose, buf, WonderFinalsFx.GLASS[Math.floorMod(c, 6)], 0.45F + 0.55F * k);
                lit("kaleidoscope/bead", pose, buf, WonderFinalsFx.GLASS[Math.floorMod(c + 2, 6)], 0.4F + 0.6F * Math.max(k, kick));
                pose.popPose();
            }
            pose.popPose();
            glow(pose, buf, 0, 11.6F, 8.0F, 1.0F + 1.4F * k, 0xFFFFFF, 0.2F + 0.35F * k);
            for (int i = 0; i < 6; i++) glow(pose, buf, 2.6F * k * Mth.cos(a * 0.05F + i * 1.047F), 11.6F + 2.6F * k * Mth.sin(a * 0.05F + i * 1.047F), 8.2F, 0.6F, WonderFinalsFx.GLASS[i], 0.5F * k);
            pose.popPose();
        }

        static void ring(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            float k = WonderFinalsFx.wound(holder(gun, where));
            part("kaleidoscope/ring", pose, buf, bright(light, 8), false);
            for (int i = 0; i < 12; i++) {
                float a = (i % 6) * Mth.PI / 3 + (i < 6 ? 0 : 0.5F);
                pose.pushPose();
                move(pose, 2.75F * Mth.cos(a), 2.5F + 2.75F * Mth.sin(a), i < 6 ? -15.6F : -11.6F);
                lit("kaleidoscope/gem", pose, buf, WonderFinalsFx.GLASS[i % 6], 0.5F + 0.5F * k);
                glow(pose, buf, 0, 0, 0, 0.9F + 0.8F * k, WonderFinalsFx.GLASS[i % 6], 0.2F + 0.6F * k);
                pose.popPose();
            }
        }
    }

    /** RPG-7. A gumball machine; its knob turns for each ball, and what it fires is one of its own. */
    private static final class HordeRoller {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int who = holder(gun, where), lit = bright(light, 9);
            float since = shots.since(gun, where), kick = fade(since, 5), pop = fade(WonderFinalsFx.popped(who), 6);
            part("horde_roller/frame", pose, buf, lit, false);
            pose.pushPose();
            // small, and far enough forward to see past it
            move(pose, 2.75F + 0.1F * kick * Mth.sin(time() * 2.6F), 5.4F, -5.0F);
            pose.scale(0.52F, 0.52F, 0.52F);
            move(pose, -3.7F, -5.8F, 0.4F);
            part("horde_roller/machine", pose, buf, lit, false);
            pose.pushPose();
            move(pose, 3.7F, 5.8F, 1.3F);
            pose.mulPose(Axis.ZP.rotationDegrees(since < 20 ? 360 * Mth.sin(since / 20 * Mth.HALF_PI) : 0));
            part("horde_roller/knob", pose, buf, lit, false);
            pose.popPose();
            part("horde_roller/globe", pose, buf, lit, LIT, 1, 1, 1, false);
            glow(pose, buf, 3.7F, 9.0F, 1.4F, 2.4F + 1.5F * pop, 0xFF9ACC, (WonderFinalsFx.rolls(who) ? 0.35F : 0.12F) + 0.5F * pop);
            pose.popPose();
        }

        static void head(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            pose.pushPose();
            move(pose, 0, 5.45F, -13.5F);
            float wob = 0.03F * Mth.sin(time() * 0.2F);
            pose.scale(1 + wob, 1 - wob, 1 + wob);
            part("horde_roller/head", pose, buf, bright(light, 9), false);
            pose.popPose();
        }
    }

    /** SCAR-H. A cage with a hole in it: the ring about it widens with every one that is out there. */
    private static final class BlackHole {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();
        private static float wide = 1;

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int who = holder(gun, where), n = Math.min(6, WonderFinalsFx.holes(who));
            float kick = fade(shots.since(gun, where), 5), t = time(), to = 1 + 0.07F * n;
            if (where.firstPerson()) wide += (to - wide) * Math.min(1, shots.passed() * 0.2F);
            float w = where.firstPerson() ? wide : to;
            part("black_hole/frame", pose, buf, bright(light, 8), false);
            pose.pushPose();
            move(pose, 4.0F, 9.8F, 0.4F);
            glow(pose, buf, 0, 0, -1.6F, 3.0F * w + 1.5F * kick, 0xFF8A40, 0.5F + 0.4F * kick);
            pose.pushPose();
            float c = w * (1 - 0.35F * kick);
            pose.scale(c, c, c);
            part("black_hole/core", pose, buf, 0, false);
            pose.popPose();
            // two rings: the inner one white-hot and fast, the outer one slower
            pose.mulPose(Axis.ZP.rotationDegrees(-18));
            pose.mulPose(Axis.XP.rotationDegrees(24));
            for (int k = 0; k < 3; k++) for (int i = 0; i < 8; i++) {
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(45 * i + t * (9 - 2.6F * k)));
                float s = w * (1.35F + 0.32F * k) + 0.5F * kick;
                pose.scale(s, 1, s);
                lit("black_hole/arc", pose, buf, k == 0 ? 0xFFF4DC : k == 1 ? 0xFFB45A : 0xD8406A, (i + k) % 3 == 0 ? 1 : 0.72F);
                pose.popPose();
            }
            // light that falls in
            for (int i = 0; i < 5; i++) {
                float q = 1 - (t * 0.05F + i * 0.2F) % 1, a = i * 2.4F + q * 3;
                glow(pose, buf, (0.8F + 2.6F * q) * Mth.cos(a), 0, (0.8F + 2.6F * q) * Mth.sin(a), 0.35F, 0xFFD8A0, 0.9F * (1 - q));
            }
            pose.popPose();
            for (int i = 0; i < 6; i++) {
                float q = (t * 0.1F + i / 6F) % 1;
                pose.pushPose();
                move(pose, 1.45F, 9.45F, -1.8F - i * 1.6F);
                lit("black_hole/coil", pose, buf, 0xFFA850, 0.25F + 0.75F * Math.max(kick, 1 - q));
                pose.popPose();
            }
            glow(pose, buf, 0, 9.35F, -15.6F, 1.0F + 2 * kick, 0xFF9A50, 0.2F + 0.7F * kick);
        }
    }

    /** M107. A seismograph: the needle swings with each shot and long after; the rock along the barrel glows from inside. */
    private static final class Faultline {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int who = holder(gun, where), lit = bright(light, 8);
            float quake = fade(Math.min(shots.since(gun, where), WonderFinalsFx.shook(who)), 14), t = time();
            pose.pushPose();
            move(pose, 0.09F * quake * Mth.sin(t * 3.1F), 0.09F * quake * Mth.cos(t * 2.7F), 0);
            part("faultline/frame", pose, buf, lit, false);
            lit("faultline/vein", pose, buf, 0xFF6A24, 0.35F + 0.1F * Mth.sin(t * 0.1F) + 0.65F * quake);
            pose.pushPose();
            move(pose, 3.65F, 10.4F, -0.4F);
            pose.mulPose(Axis.XP.rotationDegrees(t * (1 + 5 * quake)));
            part("faultline/drum", pose, buf, lit, false);
            pose.popPose();
            // it leans on the drum and swings from side to side
            pose.pushPose();
            move(pose, 3.7F, 9.5F, 1.9F);
            pose.mulPose(Axis.ZP.rotationDegrees(2 * Mth.sin(t * 0.31F) + 34 * quake * Mth.sin(t * 1.9F)));
            pose.mulPose(Axis.XP.rotationDegrees(-26));
            part("faultline/needle", pose, buf, lit, false);
            pose.popPose();
            pose.popPose();
            for (float z : new float[] {-9.5F, -4.3F}) glow(pose, buf, 1.7F, 7.6F, z, 1.8F + 1.6F * quake, 0xFF5A1E, 0.22F + 0.7F * quake);
        }
    }

    /** M95. A door on a bracket: ajar and lit while there is a way out, shut while there is none. */
    private static final class ExitWound {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();
        private static float open;

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int who = holder(gun, where);
            boolean way = WonderFinalsFx.marked(who);
            float slam = fade(WonderFinalsFx.left(who), 6), to = way ? 0.62F + 0.05F * Mth.sin(time() * 0.12F) : 0;
            if (where.firstPerson()) open += (to - open) * Math.min(1, shots.passed() * 0.25F);
            float k = where.firstPerson() ? open : to;
            part("exit_wound/frame", pose, buf, bright(light, 8), false);
            pose.pushPose();
            move(pose, 4.4F, 7.6F, -3.4F);
            pose.scale(0.15F, 0.15F, 0.15F);
            WonderFinalsFx.doorway(pose, buf, bright(light, 9), Math.max(k, slam), way || slam > 0.1F);
            pose.popPose();
            glow(pose, buf, 4.4F, 9.8F, -3.0F, 2.6F, 0x5AFFB0, 0.6F * k);
            glow(pose, buf, 4.4F, 12.8F, -2.8F, 1.6F + 2 * slam, 0x3CFF9A, (way ? 0.4F : 0.05F) + 0.5F * slam);
        }
    }
}
