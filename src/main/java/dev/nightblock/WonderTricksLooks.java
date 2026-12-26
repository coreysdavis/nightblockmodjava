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
import static dev.nightblock.WonderParts.SMOKE;
import static dev.nightblock.WonderParts.at;
import static dev.nightblock.WonderParts.holder;
import static dev.nightblock.WonderParts.part;
import static dev.nightblock.WonderParts.puff;
import static dev.nightblock.WonderParts.time;

/** What the Eclipse weapons of the fifth set (0.124.0) wear; tools/wonder_set_e.py makes the shapes. */
final class WonderTricksLooks {
    private WonderTricksLooks() {}

    static final String[] MODELS = {"turncoat/frame", "turncoat/flag", "turncoat/medal", "turncoat/mag", "turncoat/pole", "turncoat/cloth", "turncoat/cloth_star", "turncoat/cloth_end",
            "hot_potato/frame", "hot_potato/fire", "hot_potato/needle", "hot_potato/spit", "hot_potato/mag", "hot_potato/potato", "hot_potato/heat", "hot_potato/crumb",
            "jackpot/frame", "jackpot/reel", "jackpot/seven", "jackpot/bell", "jackpot/cherry", "jackpot/gem", "jackpot/arm", "jackpot/bulb", "jackpot/mag", "jackpot/coin",
            "wormhole/frame", "wormhole/hole", "wormhole/shard", "wormhole/stone", "wormhole/crystal", "wormhole/mag",
            "reapers_garden/frame", "reapers_garden/scythe", "reapers_garden/bud", "reapers_garden/bloom", "reapers_garden/mag",
            "reapers_garden/mound", "reapers_garden/leaf", "reapers_garden/stem", "reapers_garden/jaw", "reapers_garden/petal",
            "phantom/frame", "phantom/cloak", "phantom/lining", "phantom/tatter", "phantom/mask", "phantom/eyes", "phantom/mag"};

    static void register(Map<String, Map<String, WonderParts.Look>> looks) {
        looks.put("turncoat", Map.of("g36k", Turncoat::frame, "magazine", plain("turncoat/mag")));
        looks.put("hot_potato", Map.of("scar_h", HotPotato::frame, "magazine", plain("hot_potato/mag")));
        looks.put("jackpot", Map.of("m16a4", Jackpot::frame, "magazine", plain("jackpot/mag")));
        looks.put("wormhole", Map.of("qbz95", Wormhole::frame, "magazine", plain("wormhole/mag")));
        looks.put("reapers_garden", Map.of("type81", Garden::frame, "magazine", plain("reapers_garden/mag")));
        looks.put("phantom", Map.of("416d", Phantom::frame, "magazine", plain("phantom/mag")));
    }

    private static float r(int rgb, int shift) {
        return (rgb >> shift & 255) / 255F;
    }

    private static void lit(String name, PoseStack pose, MultiBufferSource buf, int rgb, float strength) {
        float k = 0.12F + 0.88F * Mth.clamp(strength, 0, 1);
        part(name, pose, buf, LightTexture.FULL_BRIGHT, LIT, r(rgb, 16) * k, r(rgb, 8) * k, r(rgb, 0) * k, true);
    }

    private static void tint(String name, PoseStack pose, MultiBufferSource buf, int light, int c) {
        part(name, pose, buf, light, RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS), r(c, 16), r(c, 8), r(c, 0), false);
    }

    private static int mix(int a, int b, float k) {
        int o = 0;
        for (int s = 0; s <= 16; s += 8) o |= Math.round(Mth.lerp(k, a >> s & 255, b >> s & 255)) << s;
        return o;
    }

    private static void move(PoseStack pose, float x, float y, float z) {
        pose.translate(-x / 16, y / 16, z / 16);
    }

    private static void glow(PoseStack pose, MultiBufferSource buf, float x, float y, float z, float size, int color, float strength) {
        if (strength > 0.01F) puff(at(pose, x, y, z), pose.last().pose(), GLOW, buf, size, color, strength);
    }

    /** G36K. An officer's coat: the flag on its staff goes from red to blue when a monster turns, and a medal lights for each. */
    private static final class Turncoat {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int who = holder(gun, where), n = WonderTricksFx.allies(who);
            float kick = fade(shots.since(gun, where), 5), since = WonderTricksFx.turned(who), glad = fade(since, 10);
            part("turncoat/frame", pose, buf, light, false);
            pose.pushPose();
            move(pose, 2.65F, 11.0F, -14.5F);
            for (int i = 0; i < 7; i++) {
                pose.mulPose(Axis.YP.rotationDegrees((i == 0 ? -34 : 0) + (9 + 14 * kick + 10 * glad) * Mth.sin(time() * 0.35F - i * 0.9F)));
                // the new colour runs along it from the staff
                float blue = n > 0 ? Mth.clamp(since * 0.6F - i, 0, 1) : 0;
                tint("turncoat/flag", pose, buf, light, mix(0xC03034, 0x3C6CD8, blue));
                move(pose, 0, 0, 1.3F);
            }
            pose.popPose();
            for (int i = 0; i < 4; i++) {
                boolean on = i < n;
                pose.pushPose();
                move(pose, 1.75F, 8.8F, 1.5F + i * 1.25F);
                pose.mulPose(Axis.XP.rotationDegrees(5 * Mth.sin(time() * 0.2F + i) + 30 * kick * Mth.sin(time() * 0.9F + i)));
                if (on) lit("turncoat/medal", pose, buf, 0xFFD870, 0.8F + 0.2F * glad);
                else tint("turncoat/medal", pose, buf, light, 0x5A4E4A);
                if (on) glow(pose, buf, 0.3F, -1.3F, 0, 1.0F + glad, 0x6AA4FF, 0.45F);
                pose.popPose();
            }
        }
    }

    /** SCAR-L. A camp oven: the fire is up while a potato is about, the timer runs with the one nearest to bursting. */
    private static final class HotPotato {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();
        private static float needle;

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            float kick = fade(shots.since(gun, where), 4), hot = WonderTricksFx.hottest(), beat = 0.85F + 0.15F * Mth.sin(time() * (0.5F + 2 * hot));
            if (where.firstPerson()) needle += (hot * 320 - needle) * Math.min(1, 0.3F * shots.passed());
            part("hot_potato/frame", pose, buf, light, false);
            pose.pushPose();
            move(pose, 0, 7.3F, 0);
            pose.scale(1, 1 + 1.1F * hot + 0.7F * kick + 0.2F * Mth.sin(time() * 0.8F), 1);
            move(pose, 0, -7.3F, 0);
            part("hot_potato/fire", pose, buf, light, true);
            pose.popPose();
            pose.pushPose();
            move(pose, 3.05F, 8.2F, -1.5F);
            pose.mulPose(Axis.YP.rotationDegrees(time() * (3 + 9 * hot)));
            part("hot_potato/spit", pose, buf, LightTexture.pack(13, 0), false);
            pose.popPose();
            glow(pose, buf, 3.05F, 8.4F, 0.3F, 2.0F + 0.6F * hot + 0.5F * kick, 0xFF8A2A, (0.3F + 0.4F * hot + 0.3F * kick) * beat);
            pose.pushPose();
            move(pose, 3.3F, 7.7F, 5.64F);
            pose.scale(0.72F, 0.72F, 1);
            pose.mulPose(Axis.ZP.rotationDegrees((where.firstPerson() ? needle : hot * 320) + (hot > 0 ? 6 * Mth.sin(time() * 3) : 0)));
            part("hot_potato/needle", pose, buf, light, false);
            pose.popPose();
            glow(pose, buf, 0, 9.35F, -15.6F, 1.3F + 1.5F * kick, 0xFF8A2A, 0.25F + 0.6F * kick);
            // smoke out of the pipe
            for (int i = 0; i < 3; i++) {
                float q = (time() * 0.02F + i / 3F) % 1;
                puff(at(pose, 1.2F + 0.4F * Mth.sin(q * 6 + i), 9.6F + 0.9F * q, -14.6F + 3 * q), pose.last().pose(), SMOKE, buf, 0.25F + 0.5F * q, 0x9A9090, 0.3F * Mth.sin(q * Mth.PI));
            }
        }
    }

    /** M16A4. A one-armed bandit: the arm goes down with a burst, the reels turn, and stop on what it won. */
    private static final class Jackpot {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();
        private static final String[] PICTURE = {"jackpot/cherry", "jackpot/bell", "jackpot/gem", "jackpot/seven"};
        private static final int[] COLOR = {0xFF6A5A, 0xFF5A4A, 0xFFC840, 0x5CD8FF, 0xFFD24A};

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int who = holder(gun, where), won = WonderTricksFx.won(who);
            boolean turning = WonderTricksFx.turning(who), top = won >= WonderTricks.MOST_WON;
            float shot = shots.since(gun, where), pull = fade(shot, 5), settled = WonderTricksFx.settled(who), glad = WonderTricksFx.lost(who) ? 0 : fade(settled, 7);
            part("jackpot/frame", pose, buf, light, false);
            for (int i = 0; i < 3; i++) {
                // they stop one after another
                float left = turning ? 1 : Math.max(0, 1 - settled / (3 + 3 * i));
                // the faces show the four pictures twice over; nothing won: each stops on another
                int face = won > 0 ? won - 1 : i == 1 ? 1 : i;
                float turn = turning ? time() * (47 + 9 * i) : face * 45 + 540 * left * left;
                pose.pushPose();
                move(pose, 2.1F + 1.2F * i, 9.0F, 0.0F);
                pose.mulPose(Axis.XP.rotationDegrees(turn));
                int bright = top || glad > 0.1F ? LightTexture.FULL_BRIGHT : LightTexture.pack(Math.max(11, LightTexture.block(light)), LightTexture.sky(light));
                part("jackpot/reel", pose, buf, bright, false);
                for (int k = 0; k < 8; k++) {
                    pose.pushPose();
                    pose.mulPose(Axis.XP.rotationDegrees(-45 * k));
                    part(PICTURE[k % 4], pose, buf, bright, false);
                    pose.popPose();
                }
                pose.popPose();
            }
            pose.pushPose();
            move(pose, 5.45F, 8.6F, 0);
            pose.mulPose(Axis.XP.rotationDegrees(-12 + 95 * pull));
            part("jackpot/arm", pose, buf, light, false);
            pose.popPose();
            for (int i = 0; i < 9; i++) {
                boolean on = top ? (i + (int) (time() * 0.5F)) % 3 != 0 : turning ? (i + (int) (time() * 0.7F)) % 3 == 0 : i < won * 2 + 1;
                pose.pushPose();
                move(pose, 1.5F + i * 0.45F, 10.65F, 1.6F);
                lit("jackpot/bulb", pose, buf, COLOR[won], on ? 1 : 0.12F);
                if (on) glow(pose, buf, 0, 0, 0.3F, 0.6F + 0.5F * glad, COLOR[won], 0.6F);
                pose.popPose();
            }
            glow(pose, buf, 3.3F, 9.0F, 2.0F, 2.6F, COLOR[won], 0.5F * glad + (top ? 0.12F + 0.06F * Mth.sin(time()) : 0));
        }
    }

    /** QBZ-95. A hole in a claw: stones circle into it, five crystals fill, and while the other end is open it gapes. */
    private static final class Wormhole {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int who = holder(gun, where), n = WonderTricksFx.charge(who);
            float open = WonderTricksFx.hole(who), kick = fade(shots.since(gun, where), 4), full = Math.min(1, n / (float) WonderTricks.EVERY);
            float r = 0.72F + 0.22F * full + 0.3F * open + 0.12F * kick;
            part("wormhole/frame", pose, buf, light, false);
            pose.pushPose();
            move(pose, 3.9F, 9.6F, -3.4F);
            glow(pose, buf, 0, 0, -0.3F, 2.5F * r + 0.8F * kick, 0x9A5CFF, 0.6F + 0.3F * open);
            pose.pushPose();
            pose.scale(r, r, 1);
            part("wormhole/hole", pose, buf, light, false);
            pose.popPose();
            // light that winds into it
            for (int i = 0; i < 24; i++) {
                float q = (i / 24F + time() * (0.012F + 0.03F * open)) % 1, a = i * 2.1F + q * 5 - time() * 0.12F, d = 1.15F * r * (1 + 0.75F * (1 - q));
                glow(pose, buf, d * Mth.cos(a), d * Mth.sin(a), 0.15F, 0.3F, i % 3 == 0 ? 0xFFFFFF : i % 2 == 0 ? 0xFF9A4A : 0x9A5CFF, 0.75F * q);
            }
            for (int i = 0; i < 5; i++) {
                float a = i * 1.257F + time() * (0.05F + 0.12F * open), d = 1.75F - 0.45F * open;
                pose.pushPose();
                move(pose, d * Mth.cos(a), d * Mth.sin(a), 0.5F * Mth.sin(a * 2));
                pose.mulPose(Axis.ZP.rotationDegrees(time() * 6 + i * 70));
                part("wormhole/stone", pose, buf, light, false);
                pose.popPose();
            }
            pose.popPose();
            for (int i = 0; i < WonderTricks.EVERY; i++) {
                boolean on = i < n;
                pose.pushPose();
                move(pose, 1.9F, 9.9F, 0.0F + i * 1.35F);
                lit("wormhole/crystal", pose, buf, open > 0 ? 0xFF9A4A : 0xB07AFF, on ? 0.85F + 0.15F * Mth.sin(time() * 0.4F + i) : 0.12F);
                if (on) glow(pose, buf, 0.4F, 0, 0, 0.9F, open > 0 ? 0xFF9A4A : 0x9A5CFF, 0.5F);
                pose.popPose();
            }
            // plates of the front that have come loose
            for (int i = 0; i < 6; i++) {
                int s = i % 2 == 0 ? 1 : -1;
                float off = 0.25F + 0.5F * open + 0.3F * kick + 0.1F * Mth.sin(time() * 0.11F + i * 2);
                pose.pushPose();
                move(pose, s * (1.7F + off), 9.3F + 0.25F * Mth.sin(time() * 0.09F + i), -6.6F - (i / 2) * 2.3F - 0.5F * open);
                if (s < 0) pose.mulPose(Axis.ZP.rotationDegrees(180));
                pose.mulPose(Axis.XP.rotationDegrees(7 * Mth.sin(time() * 0.07F + i * 1.7F)));
                part("wormhole/shard", pose, buf, light, false);
                pose.popPose();
            }
            glow(pose, buf, 0, 9.6F, -17.4F, 1.0F + 1.5F * kick, 0x9A5CFF, 0.3F + 0.6F * kick);
        }
    }

    /** Type 81. Overgrown: a small hungry flower in a skull that snaps when those outside do, and a bud opens for each of them. */
    private static final class Garden {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int who = holder(gun, where), n = WonderTricksFx.plants(who);
            float kick = fade(shots.since(gun, where), 5), snap = WonderTricksFx.snapped(who), bite = snap < 8 ? Mth.sin(Mth.clamp(snap / 6, 0, 1) * Mth.PI) : 0, t = time();
            part("reapers_garden/frame", pose, buf, light, false);
            pose.pushPose();
            move(pose, 0, 0, -12);
            part("reapers_garden/scythe", pose, buf, light, false);
            pose.popPose();
            // the flower: it turns its head to the one who holds it now and then
            pose.pushPose();
            move(pose, 3.0F, 8.7F, -1.2F);
            pose.scale(0.2F, 0.2F, 0.2F);
            pose.mulPose(Axis.YP.rotationDegrees(-35 + 30 * Mth.sin(t * 0.03F) + 18 * Mth.sin(t * 0.071F)));
            for (int i = 0; i < 3; i++) {
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(i * 120 + 40));
                part("reapers_garden/leaf", pose, buf, light, false);
                pose.popPose();
            }
            for (int i = 0; i < 2; i++) {
                pose.mulPose(Axis.XP.rotationDegrees(6 * Mth.sin(t * 0.13F + i) + 14 * kick - 22 * bite));
                part("reapers_garden/stem", pose, buf, light, false);
                pose.translate(0, 4.2F / 16, 0);
            }
            pose.mulPose(Axis.XP.rotationDegrees(-6 + 24 * bite));
            float open = snap < 3 ? 55 : snap < 9 ? 3 : 20 + 9 * Mth.sin(t * 0.16F) + 25 * kick;
            for (int i = 0; i < 6; i++) {
                pose.pushPose();
                pose.mulPose(Axis.ZP.rotationDegrees(i * 60));
                part("reapers_garden/petal", pose, buf, light, false);
                pose.popPose();
            }
            for (int i = 0; i < 2; i++) {
                pose.pushPose();
                pose.mulPose(Axis.ZP.rotationDegrees(180 * i));
                pose.mulPose(Axis.XP.rotationDegrees(open));
                part("reapers_garden/jaw", pose, buf, light, false);
                pose.popPose();
            }
            pose.popPose();
            glow(pose, buf, 3.0F, 10.4F, -0.8F, 1.4F, 0xE05AC8, 0.18F + 0.45F * bite);
            for (int i = 0; i < 6; i++) {
                boolean on = i < n;
                pose.pushPose();
                move(pose, 1.95F, 10.3F + 0.25F * (i % 2), 2.0F + i * 1.6F);
                pose.mulPose(Axis.ZP.rotationDegrees(38 + 5 * Mth.sin(t * 0.1F + i)));
                part("reapers_garden/bud", pose, buf, light, false);
                if (on) part("reapers_garden/bloom", pose, buf, light, false);
                if (on) glow(pose, buf, 0, 0.5F, 0, 0.8F, 0xE05AC8, 0.35F);
                pose.popPose();
            }
            // pollen that drifts back along the barrel
            for (int i = 0; i < 7; i++) {
                float q = (t * 0.012F + i / 7F) % 1;
                glow(pose, buf, 1.8F + 0.7F * Mth.sin(i * 2 + q * 6), 8.4F + 1.8F * Mth.sin(i * 1.3F + q * 3), -14 + 14 * q, 0.16F, 0x9AF07A, 0.8F * Mth.sin(q * Mth.PI));
            }
        }
    }

    /** HK416D. Organ pipes, a cloak that streams back, and a mask whose eyes light when a wall hides something. */
    private static final class Phantom {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int who = holder(gun, where);
            float t = time(), kick = fade(shots.since(gun, where), 6), sees = Math.min(1, WonderTricksFx.hidden(who) / 2F), pale = fade(WonderTricksFx.curtain(who), 5);
            part("phantom/frame", pose, buf, light, false);
            pose.pushPose();
            move(pose, 3.7F, 9.5F + 0.15F * Mth.sin(t * 0.08F), -0.7F);
            pose.mulPose(Axis.YP.rotationDegrees(12 + 8 * Mth.sin(t * 0.05F) * (1 - sees)));
            pose.mulPose(Axis.ZP.rotationDegrees(8 * Mth.sin(t * 0.06F) + 12 * kick));
            pose.scale(0.5F, 0.5F, 0.5F);
            part("phantom/mask", pose, buf, LightTexture.pack(Math.max(9, LightTexture.block(light)), LightTexture.sky(light)), false);
            if (sees > 0) {
                part("phantom/eyes", pose, buf, light, true);
                for (int s = -1; s <= 1; s += 2) glow(pose, buf, s * 0.95F, 0.4F, 0.6F, 1.3F, 0xF02848, 0.5F * sees);
            }
            glow(pose, buf, 0, 0, -0.8F, 4.0F, 0xE8E4FF, 0.12F + 0.4F * pale);
            pose.popPose();
            // three tails of silk from the clasp, back along the gun
            for (int c = 0; c < 3; c++) {
                pose.pushPose();
                move(pose, 1.9F + 0.12F * c, 10.4F - 1.15F * c, 0.3F);
                pose.mulPose(Axis.YP.rotationDegrees(-6));
                for (int i = 0; i < 7; i++) {
                    pose.mulPose(Axis.YP.rotationDegrees((6 + 9 * kick) * Mth.sin(t * 0.22F - i * 0.8F + c)));
                    pose.mulPose(Axis.XP.rotationDegrees(1.5F + 3 * Mth.sin(t * 0.17F - i * 0.7F + c * 2)));
                    part(i == 6 ? "phantom/tatter" : c == 1 ? "phantom/lining" : "phantom/cloak", pose, buf, light, false);
                    move(pose, 0, 0, 1.3F);
                }
                pose.popPose();
            }
            // a breath out of each pipe
            for (int i = 0; i < 6; i++) {
                float q = Math.min(1, shots.since(gun, where) / 14 + i * 0.05F);
                if (q < 1) puff(at(pose, 2.1F + 0.3F * q, 8.1F + i * 0.58F + 1.0F * q, -10.6F + i * 1.05F + 1.5F * q), pose.last().pose(), SMOKE, buf, 0.3F + 0.7F * q, 0xE8E4FF, 0.4F * (1 - q));
            }
            glow(pose, buf, 0, 9.6F, -14.6F, 1.2F + 1.6F * kick, 0xE8E4FF, 0.2F + 0.6F * kick);
        }
    }
}
