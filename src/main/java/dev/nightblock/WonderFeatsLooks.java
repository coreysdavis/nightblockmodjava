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
import static dev.nightblock.WonderParts.rounds;
import static dev.nightblock.WonderParts.time;

/** What the Eclipse weapons of the fourth set (0.120.0) wear; tools/wonder_set_d.py makes the shapes. */
final class WonderFeatsLooks {
    private WonderFeatsLooks() {}

    static final String[] MODELS = {"switchboard/frame", "switchboard/dial", "switchboard/lamp", "switchboard/plug", "switchboard/mag", "switchboard/post", "switchboard/horn", "switchboard/bell",
            "overclock/frame", "overclock/fan", "overclock/tube", "overclock/bar", "overclock/coil", "overclock/mag",
            "centipede/frame", "centipede/gun_leg", "centipede/feeler", "centipede/mandible", "centipede/eyes", "centipede/mag",
            "centipede/head", "centipede/head_eyes", "centipede/jaw", "centipede/joint", "centipede/joint_glow", "centipede/leg",
            "rainmaker/frame", "rainmaker/vane", "rainmaker/water", "rainmaker/glass", "rainmaker/needle", "rainmaker/spout", "rainmaker/mag",
            "midas_touch/slide", "midas_touch/frame", "midas_touch/crown", "midas_touch/ruby", "midas_touch/finger", "midas_touch/mag", "midas_touch/shard",
            "metronome/frame", "metronome/arm", "metronome/key", "metronome/black", "metronome/note", "metronome/fork", "metronome/mag"};

    static void register(Map<String, Map<String, WonderParts.Look>> looks) {
        looks.put("switchboard", Map.of("m4a1", Switchboard::frame, "magazine", plain("switchboard/mag")));
        looks.put("overclock", Map.of("Victor45", Overclock::frame, "magzine", plain("overclock/mag")));
        looks.put("centipede", Map.of("fn_p90", Centipede::frame, "p90_mag_standard", plain("centipede/mag")));
        looks.put("rainmaker", Map.of("AA12_all", Rainmaker::frame, "magazine", plain("rainmaker/mag")));
        looks.put("midas_touch", Map.of("slide2", Midas::slide, "Deagle_golden", Midas::frame, "magazine", plain("midas_touch/mag")));
        looks.put("metronome", Map.of("gun", Metronome::frame, "magazine", plain("metronome/mag")));
    }

    private static java.lang.reflect.Method operator, aiming;
    private static boolean noAim;

    /** How far the holder has the sights up, 0 to 1. */
    private static float aimed(ItemDisplayContext where) {
        net.minecraft.client.player.LocalPlayer p = net.minecraft.client.Minecraft.getInstance().player;
        if (noAim || p == null || !where.firstPerson()) return 0;
        try {
            if (aiming == null) {
                Class<?> c = Class.forName("com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator");
                operator = c.getMethod("fromLocalPlayer", net.minecraft.client.player.LocalPlayer.class);
                aiming = c.getMethod("getClientAimingProgress", float.class);
            }
            return (Float) aiming.invoke(operator.invoke(null, p), net.minecraft.client.Minecraft.getInstance().getFrameTime());
        } catch (ReflectiveOperationException | RuntimeException e) {
            noAim = true;
            return 0;
        }
    }

    private static float r(int rgb, int shift) {
        return (rgb >> shift & 255) / 255F;
    }

    private static void tinted(String name, PoseStack pose, MultiBufferSource buf, int rgb, float strength) {
        float k = 0.12F + 0.88F * Mth.clamp(strength, 0, 1);
        part(name, pose, buf, LightTexture.FULL_BRIGHT, LIT, r(rgb, 16) * k, r(rgb, 8) * k, r(rgb, 0) * k, true);
    }

    private static void turned(String name, PoseStack pose, MultiBufferSource buf, int light, float x, float y, float z, Axis about, float degrees) {
        pose.pushPose();
        pose.translate(-x / 16, y / 16, z / 16);
        pose.mulPose(about.rotationDegrees(degrees));
        part(name, pose, buf, light, false);
        pose.popPose();
    }

    /** M4A1. A telephone exchange: a lamp and a cord for each box that is up, and a dial that runs back after a shot. */
    private static final class Switchboard {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();
        private static float turn;

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int who = holder(gun, where), up = WonderFeatsFx.boxes(who);
            float kick = fade(shots.since(gun, where), 4), call = fade(WonderFeatsFx.called(who), 4);
            if (where.firstPerson()) {
                float dt = shots.passed();
                if (kick > 0.6F) turn = Math.min(300, turn + 60 * dt);
                else turn = Math.max(0, turn - 14 * dt);
            }
            part("switchboard/frame", pose, buf, light, false);
            turned("switchboard/dial", pose, buf, light, 2.55F, 8.9F, 1.05F, Axis.ZP, -turn);
            puff(at(pose, 2.55F, 8.9F, 1.6F), pose.last().pose(), GLOW, buf, 1.1F, 0xFFD890, 0.15F + 0.25F * kick);
            for (int i = 0; i < 5; i++) {
                boolean lit = i < up;
                int c = i < 3 ? WonderFeatsFx.CORDS[i] : 0xFFC060;
                float on = lit ? 0.75F + 0.25F * call : i >= 3 ? 0.25F + 0.5F * call * (0.5F + 0.5F * Mth.sin(time() * 2 + i * 3)) : 0.1F;
                float z = -1.0F - i * 1.55F;
                pose.pushPose();
                pose.translate(-1.75F / 16, 10.35F / 16, z / 16);
                tinted("switchboard/lamp", pose, buf, c, on);
                puff(at(pose, 0.2F, 0, 0.1F), pose.last().pose(), GLOW, buf, 0.6F + (lit ? 0.7F : 0), c, on * 0.7F);
                pose.popPose();
                if (i >= 3) continue;
                // the plug sits in its jack, or hangs below by the cord
                pose.pushPose();
                pose.translate(-1.75F / 16, (lit ? 9.1F : 6.7F) / 16, z / 16);
                pose.mulPose(Axis.XP.rotationDegrees(lit ? 0 : 6 * Mth.sin(time() * 0.12F + i) + 25 * kick));
                tint("switchboard/plug", pose, buf, light, c);
                pose.popPose();
            }
        }
    }

    private static void tint(String name, PoseStack pose, MultiBufferSource buf, int light, int c) {
        part(name, pose, buf, light, RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS), r(c, 16), r(c, 8), r(c, 0), false);
    }

    /** Vector .45. A cooled engine: tubes that change colour with the heat, a bar that fills, coils that open, steam. */
    private static final class Overclock {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();
        private static float spun;

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int who = holder(gun, where);
            float h = WonderFeatsFx.heat(who), kick = fade(shots.since(gun, where), 3), beat = 0.9F + 0.1F * Mth.sin(time() * (0.3F + 2 * h));
            if (where.firstPerson()) spun = (spun + shots.passed() * (7 + 75 * h)) % 360;
            int c = WonderFeatsFx.hot(h);
            part("overclock/frame", pose, buf, light, false);
            tinted("overclock/tube", pose, buf, c, (0.55F + 0.45F * h) * beat);
            turned("overclock/fan", pose, buf, light, 1.75F, 9.0F, -3.0F, Axis.XP, where.firstPerson() ? spun : time() * 9);
            for (int i = 0; i < 9; i++) {
                boolean on = h * 9 > i + 0.3F;
                pose.pushPose();
                pose.translate(-2.35F / 16, (8.6F + i * 0.62F) / 16, 2.6F / 16);
                tinted("overclock/bar", pose, buf, WonderFeatsFx.hot(i / 8F), on ? beat : 0.07F);
                if (on) puff(at(pose, 0, 0.2F, 0.2F), pose.last().pose(), GLOW, buf, 1.2F, WonderFeatsFx.hot(i / 8F), 0.3F);
                pose.popPose();
            }
            // three coils before the muzzle that come apart as it warms
            for (int i = 0; i < 3; i++) {
                float z = -12.6F - i * (0.9F + 0.9F * h);
                pose.pushPose();
                pose.translate(0, 11.25F / 16, z / 16);
                pose.mulPose(Axis.ZP.rotationDegrees((i % 2 == 0 ? 1 : -1) * (where.firstPerson() ? spun * 1.0F : 0)));
                float s = 1 + 0.12F * i + 0.1F * kick;
                pose.scale(s, s, 1);
                part("overclock/coil", pose, buf, light, false);
                pose.popPose();
                puff(at(pose, 0, 11.25F, z), pose.last().pose(), GLOW, buf, 1.2F + 1.4F * h, c, 0.2F + 0.55F * h);
            }
            if (h > 0.45F) for (int i = 0; i < 5; i++) {
                float age = (time() * 0.07F + i * 0.2F) % 1;
                puff(at(pose, 1.6F + 0.5F * Mth.sin(i * 2.1F + age * 3), 12.5F + 4.5F * age, 1.5F - i * 1.9F), pose.last().pose(), SMOKE, buf, 0.5F + 1.3F * age, 0xE8F0FF, 0.35F * (h - 0.45F) * (1 - age) * 2);
            }
        }
    }

    /** P90. It is alive: legs that run along it, feelers, jaws round the muzzle that snap. */
    private static final class Centipede {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();
        private static float run;

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            float kick = fade(shots.since(gun, where), 5), out = Math.min(1, WonderFeatsFx.worm(holder(gun, where)) / 12F);
            if (where.firstPerson()) run += shots.passed() * (0.06F + 0.75F * Math.max(kick, out * 0.6F));
            float walk = where.firstPerson() ? run : time() * 0.08F;
            part("centipede/frame", pose, buf, light, false);
            for (int i = 0; i < 8; i++) for (int s = -1; s <= 1; s += 2) {
                pose.pushPose();
                pose.translate(-s * 1.55F / 16, 8.35F / 16, (-0.6F + i * 1.85F) / 16);
                pose.mulPose(Axis.YP.rotationDegrees(24 * Mth.sin(walk * 2 - i * 0.85F + (s > 0 ? 0 : Mth.PI))));
                pose.mulPose(Axis.ZP.rotationDegrees(-s * 9 * Math.max(0, Mth.cos(walk * 2 - i * 0.85F))));
                pose.scale(s, 1, 1);
                part("centipede/gun_leg", pose, buf, light, RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS), 1, 1, 1, false);
                pose.popPose();
            }
            for (int s = -1; s <= 1; s += 2) {
                pose.pushPose();
                pose.translate(-s * 1.0F / 16, 9.3F / 16, -5.3F / 16);
                pose.mulPose(Axis.YP.rotationDegrees(-s * (16 + 7 * Mth.sin(time() * 0.13F + s) + 14 * kick)));
                pose.mulPose(Axis.XP.rotationDegrees(24 + 6 * Mth.sin(time() * 0.17F + s * 2)));
                part("centipede/feeler", pose, buf, light, false);
                pose.popPose();
                pose.pushPose();
                pose.translate(-s * 1.2F / 16, 7.5F / 16, -6.1F / 16);
                pose.mulPose(Axis.YP.rotationDegrees(-s * (8 + 3 * Mth.sin(time() * 0.2F) + 34 * kick)));
                pose.scale(s, 1, 1);
                part("centipede/mandible", pose, buf, light, RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS), 1, 1, 1, false);
                pose.popPose();
            }
            tinted("centipede/eyes", pose, buf, 0xFF7A2A, 0.7F + 0.3F * kick);
            for (int s = -1; s <= 1; s += 2) puff(at(pose, s * 1.55F, 9.1F, -4.1F), pose.last().pose(), GLOW, buf, 1.0F + 0.9F * kick, 0xFF6A20, 0.4F + 0.4F * kick);
            // a glow that wanders down its back
            for (int i = 0; i < 6; i++) {
                float wave = 0.5F + 0.5F * Mth.sin(walk * 3 - i * 1.1F);
                puff(at(pose, 1.5F, 9.35F, 2.4F + i * 2.1F), pose.last().pose(), GLOW, buf, 0.8F, 0xFFB040, 0.12F + 0.4F * wave * (0.4F + 0.6F * Math.max(kick, out)));
            }
        }
    }

    /** AA-12. A weather station: vane, barometer, a glass whose water is what is left, and a small cloud of its own. */
    private static final class Rainmaker {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();
        private static float swing, speed;

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            float since = shots.since(gun, where), kick = fade(since, 7), full = Mth.clamp(rounds(gun) / 8F, 0, 1);
            if (where.firstPerson()) {
                float dt = shots.passed();
                speed += ((since < 5 ? 38 : 1.5F) - speed) * Math.min(1, dt * (since < 5 ? 0.5F : 0.05F));
                swing = (swing + dt * speed) % 360;
            }
            part("rainmaker/frame", pose, buf, light, false);
            turned("rainmaker/vane", pose, buf, light, 2.6F, 12.9F, -11.5F, Axis.YP, where.firstPerson() ? swing : 25 * Mth.sin(time() * 0.04F));
            turned("rainmaker/needle", pose, buf, LightTexture.FULL_BRIGHT, 2.75F, 9.1F, 4.75F, Axis.ZP, 70 - 140 * kick + 4 * Mth.sin(time() * 0.2F));
            if (full > 0.02F) {
                pose.pushPose();
                pose.translate(-2.75F / 16, 8.15F / 16, -1.4F / 16);
                pose.scale(1, full * (1 + 0.03F * Mth.sin(time() * 0.4F)), 1);
                part("rainmaker/water", pose, buf, light, true);
                pose.popPose();
                puff(at(pose, 2.75F, 8.4F + 4 * full, -1.4F), pose.last().pose(), GLOW, buf, 1.5F, 0x38D8E8, 0.25F + 0.3F * kick);
            }
            pose.pushPose();
            pose.translate(0, 0, -12F / 16);
            part("rainmaker/spout", pose, buf, light, false);
            puff(at(pose, 0.2F, 10.0F, -12.2F), pose.last().pose(), GLOW, buf, 1.8F + 2.6F * kick, 0x38D8E8, 0.2F + 0.7F * kick);
            pose.popPose();
            // the cloud, and what falls out of it
            boolean flash = kick > 0.35F || Mth.sin(time() * 0.31F) * Mth.sin(time() * 0.83F) > 0.93F;
            for (int i = 0; i < 6; i++) {
                float a = i * 1.05F + time() * 0.015F, x = 4.9F + 0.8F * Mth.cos(a), y = 13.6F + 0.35F * Mth.sin(i * 1.9F) + 0.2F * Mth.sin(time() * 0.05F), z = -4F + 1.3F * Mth.sin(a);
                puff(at(pose, x, y, z), pose.last().pose(), SMOKE, buf, 1.25F, i % 2 == 0 ? 0x8494B4 : 0xB4C2DC, 0.8F);
            }
            if (flash) puff(at(pose, 4.9F, 13.4F, -4F), pose.last().pose(), GLOW, buf, 1.8F, 0xCFE8FF, 0.6F);
            for (int i = 0; i < 7; i++) {
                float s = (time() * 0.09F + i * 0.37F) % 1;
                puff(at(pose, 4.9F + 0.9F * Mth.sin(i * 2.4F), 12.8F - 3.4F * s, -4F + 1.2F * Mth.cos(i * 1.7F)), pose.last().pose(), GLOW, buf, 0.2F, 0x9AD8FF, 0.8F * (1 - s));
            }
            part("rainmaker/glass", pose, buf, light, RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS), 1, 1, 1, false);
        }
    }

    /** Golden Deagle. A king's: laurels, a crown whose rubies are the statues that stand, a hand of gold whose finger points. */
    private static final class Midas {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();

        static void slide(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            float glad = fade(WonderFeatsFx.gilded(holder(gun, where)), 10);
            part("midas_touch/slide", pose, buf, light, false);
            // out of the way of the sights: it slips down over the left side of the slide
            float up = aimed(where);
            pose.pushPose();
            pose.translate(-1.9F * up / 16, -2.2F * up / 16, 0);
            pose.pushPose();
            pose.translate(0, (7.15F + 0.08F * Mth.sin(time() * 0.12F) + 0.5F * glad) / 16, 7.7F / 16);
            pose.mulPose(Axis.YP.rotationDegrees(time() * 1.6F + 360 * glad));
            pose.scale(0.62F, 0.62F, 0.62F);
            part("midas_touch/crown", pose, buf, Math.max(light, LightTexture.pack(8, 0)), false);
            int stand = WonderFeatsFx.statues();
            for (int i = 0; i < 5; i++) {
                double a = i * 2 * Math.PI / 5;
                boolean lit = i < stand;
                pose.pushPose();
                pose.mulPose(Axis.YP.rotation((float) a));
                pose.translate(0, 0.25F / 16, -1.05F / 16);
                tinted("midas_touch/ruby", pose, buf, lit ? 0xFF3040 : 0xA02038, lit ? 1 : 0.35F);
                if (lit) puff(at(pose, 0, 0, 0), pose.last().pose(), GLOW, buf, 0.6F, 0xFF4050, 0.7F);
                pose.popPose();
            }
            pose.popPose();
            puff(at(pose, 0, 7.4F, 7.7F), pose.last().pose(), GLOW, buf, (1.9F + 2.5F * glad) * (1 - 0.6F * up), 0xFFC840, 0.22F + 0.6F * glad);
            pose.popPose();
        }

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            float kick = fade(shots.since(gun, where), 5), glad = fade(WonderFeatsFx.gilded(holder(gun, where)), 10);
            part("midas_touch/frame", pose, buf, light, false);
            // the other fingers close when it fires
            for (int i = 0; i < 3; i++) {
                pose.pushPose();
                pose.translate((-0.72F + i * 0.5F) / 16, 2.75F / 16, -2.3F / 16);
                pose.mulPose(Axis.XP.rotationDegrees(38 + 7 * i + 5 * Mth.sin(time() * 0.09F + i) + 45 * kick));
                part("midas_touch/finger", pose, buf, light, false);
                pose.popPose();
            }
            puff(at(pose, -0.72F, 3.2F, -5.6F), pose.last().pose(), GLOW, buf, 0.8F + 1.8F * kick + glad, 0xFFD860, 0.45F + 0.5F * kick);
            for (int i = 0; i < 6; i++) {
                float s = (time() * 0.03F + i / 6F) % 1;
                puff(at(pose, 1.2F * Mth.sin(i * 2.4F + s * 2), 2.4F + 5.5F * s, -4F + i * 1.9F), pose.last().pose(), GLOW, buf, 0.22F + 0.3F * glad, 0xFFE080, 0.7F * Mth.sin(s * Mth.PI));
            }
        }
    }

    /** AUG. A piano and a metronome: the arm swings with the beat, keys go down with it, a note lights for each in the row. */
    private static final class Metronome {
        private static final WonderLooks.Shots shots = new WonderLooks.Shots();

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int who = holder(gun, where), row = WonderFeatsFx.row(who);
            float beats = WonderFeatsFx.beats(), to = beats % 1, pulse = (float) Math.exp(-to * 4), hit = fade(WonderFeatsFx.struck(who), 5), kick = fade(shots.since(gun, where), 5);
            part("metronome/frame", pose, buf, light, false);
            // from one side to the other in a beat, at the end of its way on it
            float swing = Mth.cos(beats * Mth.PI) * 30;
            pose.pushPose();
            pose.translate(-5F / 16, 6.92F / 16, 1.15F / 16);
            pose.scale(0.72F, 0.72F, 1);
            pose.mulPose(Axis.ZP.rotationDegrees(swing));
            part("metronome/arm", pose, buf, light, false);
            pose.popPose();
            double a = Math.toRadians(swing);
            puff(at(pose, 5F + (float) Math.sin(a) * 2.6F, 6.92F + (float) Math.cos(a) * 2.6F, 1.5F), pose.last().pose(), GLOW, buf, 0.9F + 0.9F * pulse, row >= 4 ? 0xFFD24A : 0xFFE9B8, 0.3F + 0.6F * pulse);
            // the keys along the stock: a run up and down, more of them the longer the row
            int beat = (int) Math.floor(beats);
            for (int i = 0; i < 10; i++) {
                boolean played = Math.floorMod(i * 3 + beat * (1 + row % 3), 10) < 1 + row / 2;
                float down = played ? 0.28F * pulse : 0;
                pose.pushPose();
                pose.translate(-1.45F / 16, (9.95F - down) / 16, (2.6F + i * 0.94F) / 16);
                part("metronome/key", pose, buf, light, false);
                if (i % 7 != 2 && i % 7 != 6 && i < 9) part("metronome/black", pose, buf, light, false);
                pose.popPose();
                if (played && row > 0) puff(at(pose, 2.1F, 10.3F, 2.6F + i * 0.94F), pose.last().pose(), GLOW, buf, 0.9F, row >= 4 ? 0xFFD24A : 0x7AD0FF, 0.6F * pulse);
            }
            // eight notes on their staff, one for each in the row
            for (int i = 0; i < 8; i++) {
                boolean on = i < row;
                float hop = on ? 0.25F * Math.max(0, Mth.sin((beats + i * 0.125F) * Mth.TWO_PI)) : 0;
                pose.pushPose();
                pose.translate(-1.55F / 16, (7.0F + 0.32F * (i * 3 % 5) + hop) / 16, (-3.4F - i * 1.05F) / 16);
                tinted("metronome/note", pose, buf, on ? i >= 3 ? 0xFFD24A : 0xFFF0C8 : 0x6A5A48, on ? 0.8F + 0.2F * pulse : 0.3F);
                if (on) puff(at(pose, 0, 0.1F, 0), pose.last().pose(), GLOW, buf, 0.7F + hit, i >= 3 ? 0xFFD24A : 0xFFE9B8, 0.4F + 0.4F * pulse);
                pose.popPose();
            }
            pose.pushPose();
            pose.translate((0.25F * Mth.sin(time() * 5) * kick) / 16, 0, -12F / 16);
            part("metronome/fork", pose, buf, light, false);
            puff(at(pose, 0, 8.9F, -7.5F), pose.last().pose(), GLOW, buf, 1.2F + 2.4F * hit, row >= 4 ? 0xFFD24A : 0xFFE9B8, 0.2F + 0.7F * hit);
            pose.popPose();
        }
    }
}
