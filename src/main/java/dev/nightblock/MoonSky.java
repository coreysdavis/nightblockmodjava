package dev.nightblock;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import org.joml.Matrix4f;

/**
 * The moon's sky (0.140.0, client only): black, thick with stars, and the Earth hanging over the craters, dark and
 * cracked with glowing lava, a thin red ring of light around it. No clouds, no weather, no sun or moon. The Earth's
 * picture is painted by tools/make_moon.py.
 */
final class MoonSky extends DimensionSpecialEffects {
    static final ResourceLocation ID = new ResourceLocation(Nightblock.MODID, "moon");
    private static final ResourceLocation EARTH = new ResourceLocation(Nightblock.MODID, "textures/environment/earth.png");
    private static VertexBuffer stars;

    private MoonSky() {
        super(Float.NaN, false, SkyType.NONE, false, false);
    }

    static void register(RegisterDimensionSpecialEffectsEvent e) {
        e.register(ID, new MoonSky());
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 colour, float brightness) {
        return new Vec3(0.01, 0.01, 0.018);
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }

    @Override
    public float[] getSunriseColor(float timeOfDay, float partialTicks) {
        return null;
    }

    @Override
    public boolean renderClouds(ClientLevel level, int ticks, float partialTick, PoseStack pose, double x, double y, double z, Matrix4f projection) {
        return true;
    }

    @Override
    public boolean renderSnowAndRain(ClientLevel level, int ticks, float partialTick, net.minecraft.client.renderer.LightTexture light, double x, double y, double z) {
        return true;
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, PoseStack pose, Camera camera, Matrix4f projection, boolean foggy, Runnable setupFog) {
        if (stars == null) stars = buildStars();
        FogRenderer.setupNoFog();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // the stars, steady (no air to twinkle through)
        RenderSystem.setShaderColor(0.85F, 0.85F, 0.95F, 1F);
        stars.bind();
        stars.drawWithShader(pose.last().pose(), projection, GameRenderer.getPositionShader());
        VertexBuffer.unbind();

        // the Earth, high in the east (the way a trial faces), turning very slowly
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(-40F));
        pose.mulPose(Axis.YP.rotationDegrees((ticks + partialTick) * 0.01F));
        Matrix4f m = pose.last().pose();
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, EARTH);
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        float s = 34F;
        bb.vertex(m, -s, 100F, -s).uv(0F, 0F).endVertex();
        bb.vertex(m, s, 100F, -s).uv(1F, 0F).endVertex();
        bb.vertex(m, s, 100F, s).uv(1F, 1F).endVertex();
        bb.vertex(m, -s, 100F, s).uv(0F, 1F).endVertex();
        BufferUploader.drawWithShader(bb.end());
        pose.popPose();

        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        RenderSystem.depthMask(true);
        setupFog.run();
        return true;
    }

    /** As the game's own night sky does it: small quads scattered over a ball 100 out, a few more of them. */
    private static VertexBuffer buildStars() {
        VertexBuffer vb = new VertexBuffer(VertexBuffer.Usage.STATIC);
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        RandomSource r = RandomSource.create(4471L);
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        for (int i = 0; i < 2600; i++) {
            double x = r.nextFloat() * 2F - 1F, y = r.nextFloat() * 2F - 1F, z = r.nextFloat() * 2F - 1F;
            double size = 0.12F + r.nextFloat() * 0.14F;
            double len = x * x + y * y + z * z;
            if (len >= 1.0 || len <= 0.01) continue;
            len = 1.0 / Math.sqrt(len);
            x *= len;
            y *= len;
            z *= len;
            double px = x * 100, py = y * 100, pz = z * 100;
            double yaw = Math.atan2(x, z), ys = Math.sin(yaw), yc = Math.cos(yaw);
            double pitch = Math.atan2(Math.sqrt(x * x + z * z), y), ps = Math.sin(pitch), pc = Math.cos(pitch);
            double spin = r.nextDouble() * Math.PI * 2, ss = Math.sin(spin), sc = Math.cos(spin);
            for (int j = 0; j < 4; j++) {
                double a = ((j & 2) - 1) * size, b = ((j + 1 & 2) - 1) * size;
                double u = a * sc - b * ss, v = b * sc + a * ss;
                double up = u * ps, out = -u * pc;
                double ex = out * ys - v * yc, ez = v * ys + out * yc;
                bb.vertex(px + ex, py + up, pz + ez).endVertex();
            }
        }
        vb.bind();
        vb.upload(bb.end());
        VertexBuffer.unbind();
        return vb;
    }
}
