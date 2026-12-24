package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

import static dev.nightblock.WonderParts.GLOW;
import static dev.nightblock.WonderParts.at;
import static dev.nightblock.WonderParts.holder;
import static dev.nightblock.WonderParts.part;
import static dev.nightblock.WonderParts.puff;
import static dev.nightblock.WonderParts.rounds;
import static dev.nightblock.WonderParts.time;

/** What the wonder weapons of the second set (0.103.0) wear; WonderParts hangs it on their bones, tools/wonder_set_b.py makes the shapes. */
final class WonderLooks {
    private WonderLooks() {}

    static final String[] MODELS = {"life_insurance/slide", "life_insurance/frame", "life_insurance/ribs", "life_insurance/cloth", "life_insurance/needle", "life_insurance/mag",
            "ricochet_rabbit/slide", "ricochet_rabbit/ear", "ricochet_rabbit/frame", "ricochet_rabbit/mag",
            "locust/slide", "locust/frame", "locust/egg", "locust/wing_l", "locust/wing_r", "locust/insect", "locust/insect_glow", "locust/mag",
            "piledriver/frame", "piledriver/ram", "piledriver/hot", "piledriver/needle", "piledriver/mag",
            "roadrunner/frame", "roadrunner/wheel", "roadrunner/needle", "roadrunner/flame", "roadrunner/mag",
            "echo_chamber/frame", "echo_chamber/cone", "echo_chamber/reed", "echo_chamber/ghost", "echo_chamber/mag"};

    static void register(Map<String, Map<String, WonderParts.Look>> looks) {
        looks.put("life_insurance", Map.of("slide", Insurance::slide, "g17_default_gun", Insurance::frame, "magazine", plain("life_insurance/mag")));
        looks.put("ricochet_rabbit", Map.of("slide", Rabbit::slide, "lower", plain("ricochet_rabbit/frame"), "magazine", plain("ricochet_rabbit/mag")));
        looks.put("locust", Map.of("slide", Locust::slide, "default_gun", Locust::frame, "magazine", plain("locust/mag")));
        looks.put("piledriver", Map.of("Deagle", Piledriver::frame, "magazine", plain("piledriver/mag")));
        looks.put("roadrunner", Map.of("uzi", Roadrunner::frame, "magazine", plain("roadrunner/mag")));
        looks.put("echo_chamber", Map.of("sks_tac", Echo::frame, "magazine", plain("echo_chamber/mag")));
    }

    private static WonderParts.Look plain(String name) {
        return (gun, pose, buf, light, where) -> part(name, pose, buf, light, false);
    }

    /** When the one holding it last fired, as seen from the rounds left. */
    private static final class Shots {
        private int had = -1;
        private float shot = -1000, before;

        float since(ItemStack gun, ItemDisplayContext where) {
            if (!where.firstPerson()) return 1000;
            int n = rounds(gun);
            if (n < had) shot = time();
            had = n;
            float s = time() - shot;
            return s < 0 ? 1000 : s;
        }

        /** Ticks since this was last asked. */
        float passed() {
            float now = time(), p = Mth.clamp(now - before, 0, 5);
            before = now;
            return p;
        }
    }

    private static float fade(float since, float over) {
        return since > over * 8 ? 0 : (float) Math.exp(-since / over);
    }

    private static final RenderType LIT = RenderType.entityTranslucentEmissive(InventoryMenu.BLOCK_ATLAS);

    /** Glock 17. An umbrella round the muzzle that opens as the cover grows, and a dial on the left that says how much there is. */
    private static final class Insurance {
        private static final Shots shots = new Shots();
        private static float open;

        static void slide(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            part("life_insurance/slide", pose, buf, light, false);
        }

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            float kick = fade(shots.since(gun, where), 3);
            int who = holder(gun, where);
            float cover = Math.min(1, WonderFx.shield(who) / 100F), hit = fade(WonderFx.struck(who), 4);
            if (where.firstPerson()) open += (cover - open) * Math.min(1, shots.passed() * 0.2F);
            float o = where.firstPerson() ? open : cover;
            part("life_insurance/frame", pose, buf, light, false);
            // eight ribs, folded back along the barrel or spread
            for (int i = 0; i < 8; i++) {
                pose.pushPose();
                pose.translate(0, 3.3F / 16, -6.9F / 16);
                pose.mulPose(Axis.ZP.rotationDegrees(i * 45 + 22.5F));
                pose.mulPose(Axis.XP.rotationDegrees(-(8 + 62 * o + 9 * kick)));
                part("life_insurance/ribs", pose, buf, light, false);
                part("life_insurance/cloth", pose, buf, light, RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS), i % 2 == 0 ? 0.16F : 0.95F, i % 2 == 0 ? 0.28F : 0.93F, i % 2 == 0 ? 0.62F : 0.86F, false);
                pose.popPose();
            }
            if (o > 0.02F) puff(at(pose, 0, 3.3F, -7.4F), pose.last().pose(), GLOW, buf, 1.2F + 1.6F * o + 2 * hit, 0x7FC4FF, 0.25F + 0.35F * o + 0.4F * hit);
            pose.pushPose();
            pose.translate(-1.85F / 16, 4.9F / 16, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(120 - 240 * o + 2 * Mth.sin(time() * 0.9F)));
            pose.translate(1.85F / 16, -4.9F / 16, 0);
            part("life_insurance/needle", pose, buf, LightTexture.FULL_BRIGHT, false);
            pose.popPose();
            if (o > 0.97F) puff(at(pose, 1.85F, 4.9F, 3.7F), pose.last().pose(), GLOW, buf, 1.5F, 0xFFD98A, 0.35F + 0.1F * Mth.sin(time() * 0.4F));
        }
    }

    /** P320. Two long ears that a shot blows back, whiskers, a carrot under the barrel. */
    private static final class Rabbit {
        private static final Shots shots = new Shots();

        static void slide(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            float since = shots.since(gun, where);
            part("ricochet_rabbit/slide", pose, buf, light, false);
            for (int s = -1; s <= 1; s += 2) {
                float twitch = Mth.sin(time() * 0.07F + s) > 0.93F ? 9 * Mth.sin(time() * 1.6F) : 0;
                pose.pushPose();
                pose.translate(s * 0.72F / 16, 9.7F / 16, 3.4F / 16);
                pose.mulPose(Axis.ZP.rotationDegrees(-s * (24 + twitch)));
                pose.mulPose(Axis.XP.rotationDegrees(22 + 3 * Mth.sin(time() * 0.11F + s) + 62 * fade(since, 4) * Mth.cos(Math.min(since, 30) * 0.5F)));
                part("ricochet_rabbit/ear", pose, buf, light, false);
                pose.popPose();
            }
        }
    }

    /** CZ-75. A wasp's nest of a gun: wings that whirr as it fires, and an egg in the comb for every locust in the air. */
    private static final class Locust {
        private static final Shots shots = new Shots();

        static void slide(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            float kick = fade(shots.since(gun, where), 6);
            part("locust/slide", pose, buf, light, false);
            for (int s = -1; s <= 1; s += 2) {
                pose.pushPose();
                pose.translate(s * 0.62F / 16, 6.5F / 16, 0.6F / 16);
                pose.mulPose(Axis.ZP.rotationDegrees(s * (14 + 30 * kick * Mth.sin(time() * 3.3F) + 3 * Mth.sin(time() * 0.2F))));
                pose.mulPose(Axis.YP.rotationDegrees(s * 20));
                pose.scale(1.5F, 1.5F, 1.5F);
                part(s < 0 ? "locust/wing_l" : "locust/wing_r", pose, buf, light, true);
                pose.popPose();
            }
        }

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            part("locust/frame", pose, buf, light, false);
            int n = WonderFx.swarm(holder(gun, where));
            for (int i = 0; i < 8; i++) {
                float x = 1.72F + i % 2 * 0.86F, y = 2.55F + i / 2 * 0.86F;
                if (i >= n) continue;
                pose.pushPose();
                pose.translate(-x / 16, y / 16, 2.5F / 16);
                float beat = 1 + 0.1F * Mth.sin(time() * 0.5F + i * 1.3F);
                pose.scale(beat, beat, beat);
                part("locust/egg", pose, buf, light, true);
                pose.popPose();
                puff(at(pose, x, y, 2.85F), pose.last().pose(), GLOW, buf, 0.75F, 0xFFB02E, 0.5F);
            }
        }
    }

    /** Desert Eagle. A building site on top of a pistol: a steam hammer that comes down with every shot. */
    private static final class Piledriver {
        private static final Shots shots = new Shots();

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            float since = shots.since(gun, where), hot = fade(since, 12);
            part("piledriver/frame", pose, buf, light, false);
            // out at once, back slowly
            float out = since > 200 ? 0 : since < 1.5F ? since / 1.5F : Math.max(0, 1 - (since - 1.5F) / 7);
            pose.pushPose();
            pose.translate(0, 0, -3.4F * out / 16);
            part("piledriver/ram", pose, buf, light, false);
            if (hot > 0.05F) {
                part("piledriver/hot", pose, buf, light, LIT, hot, 0.5F * hot, 0.15F * hot, true);
                puff(at(pose, 0, 5.2F, -7.4F), pose.last().pose(), GLOW, buf, 1.2F + 1.8F * hot, 0xFF9A30, 0.8F * hot);
            }
            pose.popPose();
            if (since < 22) for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 4; i++) {
                float a = (since - i * 1.5F) / 15;
                if (a > 0 && a < 1) puff(at(pose, s * (1.5F + 3.4F * a), 5.6F + 2.2F * a, 4.4F + i * 0.5F), pose.last().pose(), WonderParts.SMOKE, buf, 0.4F + 1.3F * a, 0xE8E8EE, 0.5F * (1 - a));
            }
            pose.pushPose();
            pose.translate(-1.95F / 16, 6.0F / 16, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(115 - 230 * Math.min(1, hot * 1.1F) + 2 * Mth.sin(time())));
            pose.translate(1.95F / 16, -6.0F / 16, 0);
            part("piledriver/needle", pose, buf, LightTexture.FULL_BRIGHT, false);
            pose.popPose();
        }
    }

    /** Uzi. Chrome, exhausts and winged wheels: wheels, flames and the speedometer all go by how fast you run. */
    private static final class Roadrunner {
        private static final Shots shots = new Shots();
        private static float turned, speed;
        private static long asked;

        /** 0 to 1, as the server reckons it (WonderMore.drive). */
        private static float pace(ItemStack gun, ItemDisplayContext where) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return 0;
            var who = mc.level.getEntity(holder(gun, where));
            if (who == null) return 0;
            float now = (float) WonderMore.drive(Math.hypot(who.getX() - who.xOld, who.getZ() - who.zOld));
            if (who != mc.player) return now;
            if (mc.level.getGameTime() != asked) speed += (now - speed) * 0.25F;
            asked = mc.level.getGameTime();
            return speed;
        }

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            float s = pace(gun, where), kick = fade(shots.since(gun, where), 3);
            if (where.firstPerson()) turned = (turned + shots.passed() * (2 + 70 * s + 25 * kick)) % 360;
            part("roadrunner/frame", pose, buf, light, false);
            for (int side = -1; side <= 1; side += 2) {
                pose.pushPose();
                pose.translate(side * 1.75F / 16, 7.4F / 16, -4.4F / 16);
                pose.mulPose(Axis.XP.rotationDegrees(-turned));
                part("roadrunner/wheel", pose, buf, light, false);
                pose.popPose();
                for (int i = 0; i < 3; i++) {
                    float y = 8.9F - i * 0.95F, f = Math.max(s, 0.5F * kick) * (0.8F + 0.25F * Mth.sin(time() * 2.3F + i * 2));
                    if (f < 0.08F) continue;
                    pose.pushPose();
                    pose.translate(side * 1.6F / 16, y / 16, (5.5F + i * 0.5F) / 16);
                    pose.scale(1, 1, 0.3F + 1.5F * f);
                    part("roadrunner/flame", pose, buf, light, true);
                    pose.popPose();
                    puff(at(pose, side * 1.6F, y, 6.2F + i * 0.5F + f), pose.last().pose(), GLOW, buf, 0.6F + 0.9F * f, i == 1 ? 0x2FE6D0 : 0xFF7A2A, 0.7F * f);
                }
            }
            pose.pushPose();
            pose.translate(-2.55F / 16, 10.35F / 16, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(120 - 240 * s + 3 * s * Mth.sin(time() * 2.7F)));
            pose.translate(2.55F / 16, -10.35F / 16, 0);
            part("roadrunner/needle", pose, buf, LightTexture.FULL_BRIGHT, false);
            pose.popPose();
            puff(at(pose, 2.55F, 10.35F, 4.3F), pose.last().pose(), GLOW, buf, 1.5F, 0x2FE6D0, 0.12F + 0.4F * s);
        }
    }

    /** SKS. A gramophone's horn for a muzzle, and tuning forks that swell until the echo fires. */
    private static final class Echo {
        private static final Shots shots = new Shots();

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            float kick = fade(shots.since(gun, where), 5), wait = WonderFx.echo(holder(gun, where));
            part("echo_chamber/frame", pose, buf, light, false);
            pose.pushPose();
            pose.translate(0, 0, -14F / 16);
            pose.pushPose();
            pose.translate(0, 6.5F / 16, -10.5F / 16);
            pose.scale(1 + 0.16F * kick, 1 + 0.16F * kick, 1);
            pose.translate(0, -6.5F / 16, 10.5F / 16);
            part("echo_chamber/cone", pose, buf, light, false);
            pose.popPose();
            puff(at(pose, 0, 6.5F, -12.4F), pose.last().pose(), GLOW, buf, 1.6F + 2 * kick, 0x9C7CFF, 0.3F + 0.6F * kick);
            pose.popPose();
            for (int i = 0; i < 5; i++) {
                float ring = wait < 0 ? 0 : Mth.clamp(wait * 5 - i, 0, 1), shake = (0.5F * ring + kick) * 5 * Mth.sin(time() * 4 + i);
                pose.pushPose();
                pose.translate(-1.35F / 16, 6.9F / 16, (-3.0F - i * 1.5F) / 16);
                pose.mulPose(Axis.ZP.rotationDegrees(shake));
                pose.scale(1, 1.25F - 0.13F * i, 1);
                part("echo_chamber/reed", pose, buf, light, false);
                pose.popPose();
                if (ring > 0 || kick > 0.05F) puff(at(pose, 1.35F, 9.0F - 0.25F * i, -3.0F - i * 1.5F), pose.last().pose(), GLOW, buf, 0.8F, 0x9C7CFF, Math.max(0.8F * ring, kick));
            }
        }
    }
}
