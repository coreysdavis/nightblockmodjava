package dev.nightblock;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;

import java.util.Random;

/**
 * The Coil: something far too big, far too far away. Now and then the haze thins in one quarter of the sky and there
 * it is - arches of a body thicker than the islands are wide, sliding through the fog; or a length of it passing
 * underneath, down in the void; or, some nights, a neck and a head, risen to look.
 *
 * It is painted on the sky, behind everything, in a fixed direction: it has no place in the world, so nobody can walk
 * towards it, and it does nothing. The server says when and where (so everybody sees the same thing at the same time);
 * the drawing is each player's own, and settings.json "theCoil": false on a player's computer turns it off for them.
 * Never loaded on a dedicated server.
 */
public final class Colossus {
    private Colossus() {}

    static final int COILS = 0, DEEP = 1, HEAD = 2;

    private static int kind = -1;
    private static float az0;
    private static int life, age, sign = 1;
    private static float size = 1;
    private static int flashAge = 1000, nextFlash = 60;
    private static float flashSide;
    private static final Random RNG = new Random();
    /** The haze's colour this frame, whoever set it. */
    private static final float[] fog = {0.5F, 0.54F, 0.46F};
    private static final float R = 90.0F;
    private static final float DEG = (float) (Math.PI / 180.0);

    static void init() {
        MinecraftForge.EVENT_BUS.register(Colossus.class);
    }

    /** The server's word: this, in that quarter of the sky (degrees), for so many ticks. */
    static void sight(int k, float azimuth, int seed, int ticks) {
        Minecraft mc = Minecraft.getInstance();
        if (!NbConfig.settings.theCoil || mc.level == null || k < 0 || k > HEAD) return;
        Random r = new Random(seed);
        kind = k;
        az0 = azimuth * DEG;
        life = Math.max(200, ticks);
        age = 0;
        sign = r.nextBoolean() ? 1 : -1;
        size = 0.9F + r.nextFloat() * 0.25F;
        flashAge = 1000;
        nextFlash = 70 + RNG.nextInt(60);
        SoundEvent se = Sfx.event("coil_call");
        float vol = (float) Mth.clamp(NbConfig.settings.gloom, 0.0, 1.0) * (k == HEAD ? 0.75F : 0.5F);
        if (se != null && vol > 0) {
            // From nowhere in particular: it does not get louder as you walk.
            mc.getSoundManager().playDelayed(new SimpleSoundInstance(se.getLocation(), SoundSource.AMBIENT, vol, k == DEEP ? 0.8F : 1.0F,
                    SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true), 100);
        }
    }

    static String debugState() {
        return "coil=" + (kind < 0 ? "none" : kind + " age " + age + "/" + life);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        kind = -1;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || kind < 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            kind = -1;
            return;
        }
        if (mc.isPaused()) return;
        age++;
        flashAge++;
        // Sheet lightning behind it, at night: silent, and what it shows is gone again at once.
        if (--nextFlash <= 0) {
            flashAge = 0;
            flashSide = RNG.nextFloat() * 2 - 1;
            nextFlash = 50 + RNG.nextInt(150);
        }
        if (age >= life) kind = -1;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFogColor(ViewportEvent.ComputeFogColor e) {
        fog[0] = e.getRed();
        fog[1] = e.getGreen();
        fog[2] = e.getBlue();
    }

    // ---------------------------------------------------------------- drawing

    private static BufferBuilder bb;
    private static Matrix4f mat;
    private static float cr, cg, cb;

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY || kind < 0 || !NbConfig.settings.theCoil) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || e.getCamera().getFluidInCamera() != FogType.NONE) return;
        float pt = mc.isPaused() ? 0 : e.getPartialTick();
        float t = age + pt;
        float env = Mth.clamp(Math.min(t / 260.0F, (life - t) / 260.0F), 0, 1);
        env = env * env * (3 - 2 * env);
        // The haze between here and there is never still: it shows a little more, a little less.
        float thin = 0.74F + 0.26F * (0.5F * Mth.sin(t * 0.031F) + 0.5F * Mth.sin(t * 0.017F + 1.7F));
        float dark = Gloom.darkness(pt);
        float a = flashAge + pt;
        float flash = dark < 0.5F ? 0 : a < 2 ? 1 : a < 4 ? 0.4F : a < 6 ? 0.9F : 0.9F * (float) Math.pow(0.84, a - 6);

        mat = e.getPoseStack().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

        // Behind it: by day the haze a shade thinner, at night the lightning.
        float gAz = az0 + sign * (kind == COILS ? 40 : 0) * DEG, gEl = (kind == DEEP ? -30 : 14) * DEG;
        if (dark < 0.5F) {
            cr = Math.min(1, fog[0] * 1.3F + 0.04F);
            cg = Math.min(1, fog[1] * 1.3F + 0.04F);
            cb = Math.min(1, fog[2] * 1.3F + 0.04F);
            glow(gAz, gEl, 100 * DEG, 46 * DEG, 0.30F * env * thin * (1 - dark * 2));
        } else if (flash > 0.01F) {
            cr = 0.60F;
            cg = 0.53F;
            cb = 0.90F;
            glow(gAz + 14 * DEG * flashSide, gEl, 95 * DEG, 44 * DEG, 0.36F * flash * env);
        }

        // The thing itself: by day a darker shape in the haze, at night a shade paler than the dark, black against the lightning.
        float day = 0.58F;
        cr = Mth.lerp(dark, fog[0] * day, fog[0] + 0.040F);
        cg = Mth.lerp(dark, fog[1] * day, fog[1] + 0.030F);
        cb = Mth.lerp(dark, fog[2] * day, fog[2] + 0.055F);
        float alpha = env * Mth.lerp(dark, 0.66F * thin, 0.9F);
        if (kind == COILS) coils(t, alpha);
        else if (kind == DEEP) deep(t, alpha);
        else head(t, alpha, dark);

        BufferUploader.drawWithShader(bb.end());
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        bb = null;
    }

    /** A point on the sky: so far round (radians, 0 south, a quarter turn is west), so far up. */
    private static void v(float az, float el, float r, float g, float b, float a) {
        float c = Mth.cos(el);
        bb.vertex(mat, -Mth.sin(az) * c * R, Mth.sin(el) * R, Mth.cos(az) * c * R).color(r, g, b, Mth.clamp(a, 0, 1)).endVertex();
    }

    private static void glow(float az, float el, float rx, float ry, float a) {
        if (a <= 0.004F) return;
        int seg = 28;
        for (int i = 0; i < seg; i++) {
            float p0 = Mth.TWO_PI * i / seg, p1 = Mth.TWO_PI * (i + 1) / seg;
            for (int ring = 0; ring < 2; ring++) {
                // Two rings, so that it fades off softly: full in the middle, half way out a third, nothing at the rim.
                float i0 = ring == 0 ? 0 : 0.5F, i1 = ring == 0 ? 0.5F : 1, a0 = ring == 0 ? a : a * 0.38F, a1 = ring == 0 ? a * 0.38F : 0;
                float e00 = Mth.clamp(el + Mth.sin(p0) * ry * i0, -1.5F, 1.5F), e01 = Mth.clamp(el + Mth.sin(p1) * ry * i0, -1.5F, 1.5F);
                float e10 = Mth.clamp(el + Mth.sin(p0) * ry * i1, -1.5F, 1.5F), e11 = Mth.clamp(el + Mth.sin(p1) * ry * i1, -1.5F, 1.5F);
                float z00 = az + Mth.cos(p0) * rx * i0, z01 = az + Mth.cos(p1) * rx * i0, z10 = az + Mth.cos(p0) * rx * i1, z11 = az + Mth.cos(p1) * rx * i1;
                v(z00, e00, cr, cg, cb, a0);
                v(z10, e10, cr, cg, cb, a1);
                v(z11, e11, cr, cg, cb, a1);
                v(z00, e00, cr, cg, cb, a0);
                v(z11, e11, cr, cg, cb, a1);
                v(z01, e01, cr, cg, cb, a0);
            }
        }
    }

    /** It thins away downwards, into the thicker fog below the horizon. */
    private static float sink(float el) {
        float k = Mth.clamp((el / DEG + 24) / 22.0F, 0, 1);
        return k * k * (3 - 2 * k);
    }

    /**
     * A length of body along a line of points on the sky: soft at both edges, a shade darker underneath.
     * spines: so far apart (in points), slid along by so much; 0 for none.
     */
    private static void ribbon(int n, float[] az, float[] el, float[] hw, float[] al, float spineGap, float spineShift, boolean flip, int spineTo) {
        float[] nx = new float[n], ny = new float[n];
        for (int i = 0; i < n; i++) {
            int p = Math.max(0, i - 1), q = Math.min(n - 1, i + 1);
            float ta = (az[q] - az[p]) * Mth.cos(el[i]), te = el[q] - el[p];
            float len = Math.max(1.0e-5F, Mth.sqrt(ta * ta + te * te)) * (flip ? -1 : 1);
            nx[i] = -te / len / Math.max(0.25F, Mth.cos(el[i]));
            ny[i] = ta / len;
        }
        float[] k = {-1, -0.7F, 0.7F, 1};
        float[] shade = {0.82F, 0.82F, 1, 1};
        for (int i = 0; i + 1 < n; i++) {
            if (al[i] <= 0.003F && al[i + 1] <= 0.003F) continue;
            for (int s = 0; s < 3; s++) {
                float a0 = s == 0 ? 0 : 1, a1 = s == 2 ? 0 : 1;
                edge(az[i] + nx[i] * hw[i] * k[s], el[i] + ny[i] * hw[i] * k[s], shade[s], al[i] * a0,
                        az[i] + nx[i] * hw[i] * k[s + 1], el[i] + ny[i] * hw[i] * k[s + 1], shade[s + 1], al[i] * a1,
                        az[i + 1] + nx[i + 1] * hw[i + 1] * k[s], el[i + 1] + ny[i + 1] * hw[i + 1] * k[s], al[i + 1] * a0,
                        az[i + 1] + nx[i + 1] * hw[i + 1] * k[s + 1], el[i + 1] + ny[i + 1] * hw[i + 1] * k[s + 1], al[i + 1] * a1);
            }
        }
        if (spineGap <= 0) return;
        // Fins along its back, leaning the way they have come: they slide along the line, and that is how you see it move.
        float first = ((spineShift % spineGap) + spineGap) % spineGap;
        for (float f = first; f < Math.min(n - 2, spineTo); f += spineGap) {
            int i = (int) f;
            float u = f - i;
            float a = Mth.lerp(u, al[i], al[i + 1]), w = Mth.lerp(u, hw[i], hw[i + 1]);
            if (a <= 0.01F) continue;
            int b0 = Math.max(0, i - 2), b1 = Math.min(n - 1, i + 2), tip = Math.max(0, i - 2);
            float sa = Mth.lerp(u, az[i], az[i + 1]), se = Mth.lerp(u, el[i], el[i + 1]);
            float mx = Mth.lerp(u, nx[i], nx[i + 1]), my = Mth.lerp(u, ny[i], ny[i + 1]);
            v(az[b0] + nx[b0] * hw[b0] * 0.72F, el[b0] + ny[b0] * hw[b0] * 0.72F, cr, cg, cb, a);
            v(az[b1] + nx[b1] * hw[b1] * 0.72F, el[b1] + ny[b1] * hw[b1] * 0.72F, cr, cg, cb, a);
            float tall = 1.28F + 0.3F * Mth.sin((f - spineShift) * 2.7F);
            v(Mth.lerp(0.4F, sa, az[tip]) + mx * w * tall, Mth.lerp(0.4F, se, el[tip]) + my * w * tall, cr, cg, cb, a * 0.9F);
        }
    }

    private static void edge(float z00, float e00, float s0, float a00, float z01, float e01, float s1, float a01,
                             float z10, float e10, float a10, float z11, float e11, float a11) {
        v(z00, e00, cr * s0, cg * s0, cb * s0, a00);
        v(z01, e01, cr * s1, cg * s1, cb * s1, a01);
        v(z11, e11, cr * s1, cg * s1, cb * s1, a11);
        v(z00, e00, cr * s0, cg * s0, cb * s0, a00);
        v(z11, e11, cr * s1, cg * s1, cb * s1, a11);
        v(z10, e10, cr * s0, cg * s0, cb * s0, a10);
    }

    /** One arch of it, up out of the fog and back down: so far round, so high and wide (degrees), so thick. */
    private static void arch(float t, float centre, float base, float radius, float thick, float alpha, float speed) {
        int n = 72;
        float[] az = new float[n], el = new float[n], hw = new float[n], al = new float[n];
        // It breathes: each arch rises and settles a little, in its own time.
        float lift = 3.0F * Mth.sin(t * 0.008F + centre * 3.1F);
        for (int i = 0; i < n; i++) {
            float p = (-28 + 236.0F * i / (n - 1)) * DEG;
            el[i] = (base + lift + radius * Mth.sin(p)) * DEG;
            az[i] = centre - sign * radius * 1.22F * DEG * Mth.cos(p) / Math.max(0.3F, Mth.cos(el[i]));
            hw[i] = thick * DEG;
            al[i] = alpha * sink(el[i]);
        }
        ribbon(n, az, el, hw, al, 4.6F, t * speed, sign < 0, n);
    }

    private static void coils(float t, float alpha) {
        // Three arches, each further off than the last: smaller, fainter, slower.
        float drift = sign * t * 0.0045F * DEG;
        arch(t, az0 + drift, -8, 31 * size, 6.0F * size, alpha, 0.050F);
        arch(t, az0 + drift + sign * 72 * size * DEG, -8, 21 * size, 4.2F * size, alpha * 0.8F, 0.040F);
        arch(t, az0 + drift + sign * 119 * size * DEG, -7, 13 * size, 2.7F * size, alpha * 0.62F, 0.032F);
    }

    private static void deep(float t, float alpha) {
        // A length of it, passing below: nothing of it comes above the horizon.
        int n = 120;
        float[] az = new float[n], el = new float[n], hw = new float[n], al = new float[n];
        for (int i = 0; i < n; i++) {
            float u = i / (float) (n - 1), x = (u - 0.5F) * 170;
            float ends = Mth.sin((float) Math.PI * u);
            az[i] = az0 + sign * x * DEG;
            el[i] = (-37 + 5.5F * Mth.sin(x * 0.045F + t * 0.006F) + 2.0F * Mth.sin(x * 0.11F - t * 0.004F)) * DEG;
            hw[i] = (2.5F + 7.0F * (float) Math.sqrt(ends)) * size * DEG;
            al[i] = alpha * Mth.clamp(ends * 2.2F, 0, 1);
        }
        ribbon(n, az, el, hw, al, 5.5F, t * 0.085F, sign < 0, n);
    }

    private static void head(float t, float alpha, float dark) {
        // It comes up out of the fog, holds, and goes back down.
        float up = Mth.clamp(Math.min(t / 420.0F, (life - t) / 420.0F), 0, 1);
        up = up * up * (3 - 2 * up);
        float sway = 3.5F * Mth.sin(t * 0.011F), nod = 2.5F * Mth.sin(t * 0.007F + 1);
        // The neck, then the skull and the snout turned down towards the islands: two curves, end to end. (degrees: round, up)
        float[][] c = {{0, -26}, {11, 6}, {9, 36}, {-7, 45}, {-17, 49.5F}, {-26, 46}, {-30.5F, 35.5F}};
        int n = 64;
        float[] az = new float[n], el = new float[n], hw = new float[n], al = new float[n];
        float eyeAz = 0, eyeEl = 0;
        for (int i = 0; i < n; i++) {
            float u = i / (float) (n - 1) * 2;
            int seg = u < 1 ? 0 : 1;
            float w = seg == 0 ? u : u - 1, iw = 1 - w;
            float[] p0 = c[seg * 3], p1 = c[seg * 3 + 1], p2 = c[seg * 3 + 2], p3 = c[seg * 3 + 3];
            float x = iw * iw * iw * p0[0] + 3 * iw * iw * w * p1[0] + 3 * iw * w * w * p2[0] + w * w * w * p3[0];
            float y = iw * iw * iw * p0[1] + 3 * iw * iw * w * p1[1] + 3 * iw * w * w * p2[1] + w * w * w * p3[1];
            float high = Mth.clamp((y + 26) / 60.0F, 0, 1);
            y = -26 + (y + 26) * (0.25F + 0.75F * up) + nod * high * (seg == 1 ? 1 + w : 1);
            x = x * size + sway * high * high;
            az[i] = az0 + sign * x * DEG;
            el[i] = y * DEG;
            // Thick at the root, a narrow neck, the swell of the skull, the snout.
            float thick = u < 1.0F ? Mth.lerp(u, 6.4F, 3.9F) : u < 1.35F ? Mth.lerp((u - 1) / 0.35F, 3.9F, 5.6F) : Mth.lerp((u - 1.35F) / 0.65F, 5.6F, 1.3F);
            hw[i] = thick * size * DEG;
            al[i] = alpha * sink(el[i]);
            if (i == (int) (n * 0.69F)) {
                eyeAz = az[i];
                eyeEl = el[i];
            }
        }
        // Fins down the back of the neck as far as the crown of the skull.
        ribbon(n, az, el, hw, al, 3.4F, 1.0F, sign > 0, (int) (n * 0.66F));
        // What it has behind it.
        arch(t, az0 + sign * 47 * size * DEG, -8, 17 * size, 4.6F * size, alpha * 0.85F, 0.04F);
        arch(t, az0 + sign * 83 * size * DEG, -7, 10.5F * size, 2.9F * size, alpha * 0.65F, 0.03F);

        // And the eye, when it opens: for the middle of its stay.
        float open = Mth.clamp(Math.min((t - life * 0.36F) / 90.0F, (life * 0.72F - t) / 60.0F), 0, 1) * up;
        if (open <= 0.01F) return;
        float lid = open * (0.75F + 0.25F * Mth.sin(t * 0.09F));
        cr = 1.0F;
        cg = Mth.lerp(dark, 0.80F, 0.72F);
        cb = Mth.lerp(dark, 0.42F, 0.28F);
        glow(eyeAz, eyeEl + 0.6F * DEG * size, 3.4F * size * DEG, 2.2F * size * DEG * lid, 0.34F * lid * (0.5F + 0.5F * dark));
        glow(eyeAz, eyeEl + 0.6F * DEG * size, 1.25F * size * DEG, 0.62F * size * DEG * lid, 0.95F * lid * (0.55F + 0.45F * dark));
    }
}
