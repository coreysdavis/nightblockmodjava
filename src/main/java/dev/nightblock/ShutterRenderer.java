package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;

/** Client only: the shutter over a booth's opening, and the slot somebody looks out of (Shutters, tools/make_shutters.py). */
final class ShutterRenderer {
    private ShutterRenderer() {}

    private static final Map<String, ResourceLocation> SKINS = new HashMap<>();
    /** The opening, in sixteenths from the middle of the booth: half its width, the counter's top, the beam, and just inside the front. */
    private static final float WIDE = 21, LOW = 16, HIGH = 49, FRONT = -23.2F;

    static void render(Keepers.Keeper k, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float down = k.shutter(partial);
        if (down <= 0.005F) return;
        String style = Shutters.style(k.look());
        ResourceLocation skin = SKINS.computeIfAbsent(style, s -> new ResourceLocation(Nightblock.MODID, "textures/entity/shutter_" + s + ".png"));
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - k.yBodyRot));
        pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
        float foot = HIGH - (HIGH - LOW) * down, tall = HIGH - foot;
        VertexConsumer b = buffers.getBuffer(RenderType.entityCutoutNoCull(skin));
        quad(b, pose.last(), WIDE, HIGH, -WIDE, foot, FRONT, 0, 33 - tall, 42, 33, light, -1);
        quad(b, pose.last(), WIDE, HIGH, -WIDE, foot, FRONT + 1, 0, 33 - tall, 42, 33, light, 1);
        float slot = k.slot(partial);
        if (slot > 0.02F && down > 0.95F && !style.equals("gate")) {
            float mid = 33, half = 3 * slot;
            quad(b, pose.last(), 8, mid + half, -8, mid - half, FRONT - 0.3F, 0, 40, 16, 46, light, -1);
            if (slot > 0.8F && (k.tickCount + k.getId() * 7) % 53 > 3) {
                float look = Mth.clamp(Mth.wrapDegrees(k.yHeadRot - k.yBodyRot) / 25F, -1.6F, 1.6F);
                VertexConsumer e = buffers.getBuffer(RenderType.eyes(skin));
                quad(e, pose.last(), 8 + look, mid + 3, -8 + look, mid - 3, FRONT - 0.5F, 0, 48, 16, 54, LightTexture.FULL_BRIGHT, -1);
            }
        }
        pose.popPose();
    }

    private static void quad(VertexConsumer b, PoseStack.Pose p, float x0, float y0, float x1, float y1, float z, float u0, float v0, float u1, float v1, int light, int face) {
        float[][] c = {{x0, y0, u0, v0}, {x0, y1, u0, v1}, {x1, y1, u1, v1}, {x1, y0, u1, v0}};
        for (float[] v : c) {
            b.vertex(p.pose(), v[0], v[1], z).color(255, 255, 255, 255).uv(v[2] / 64F, v[3] / 64F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                    .normal(p.normal(), 0, 0, face).endVertex();
        }
    }
}
