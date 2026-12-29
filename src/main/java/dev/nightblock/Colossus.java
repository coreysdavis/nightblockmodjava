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
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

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
        stareFrom = 0.38F + r.nextFloat() * 0.12F;
        stareTo = stareFrom + 0.22F + r.nextFloat() * 0.08F;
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
        return "coil=" + (kind < 0 ? "none" : kind + " age " + age + "/" + life) + " " + DevourFx.debugState();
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
        // 0.179.0: not in the guardians' realm, where the Coil itself may be fought: there is only one of it.
        if (mc.level.dimension() == Arena.REALM) return;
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

        if (kind != DEEP) bank(t, env, dark);
        BufferUploader.drawWithShader(bb.end());
        if (headDue) {
            // The head is a solid model in front of all that: drawn with depth so that it hides itself properly,
            // then the depth is wiped again so that the world still draws over it - it is part of the sky.
            headDue = false;
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
            bb.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
            CoilHead.draw(bb, mat, headSkull, headJaw, null, headPalette, LIGHT, Mth.lerp(dark, 0.55F, 0.7F), fog, headA);
            BufferUploader.drawWithShader(bb.end());
            RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
            RenderSystem.depthMask(false);
            RenderSystem.enableBlend();
            if (eyesDue > 0) {
                bb.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
                for (int i = 0; i < eyesDue; i++) eye(eyeAt[i][0], eyeAt[i][1], eyeAt[i][2], eyeAt[i][3]);
                BufferUploader.drawWithShader(bb.end());
            }
        }
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        bb = null;
    }

    // ---------------------------------------------------------------- the modelled head (0.51.0, CoilHead)

    private static boolean headDue;
    private static final Matrix4f headSkull = new Matrix4f(), headJaw = new Matrix4f();
    private static final float[][] headPalette = new float[CoilHead.COLOURS][3];
    private static float headA;
    private static int eyesDue;
    private static final float[][] eyeAt = new float[2][4];
    private static final Vector3f LIGHT = new Vector3f(0.3F, 1.0F, 0.45F).normalize();

    /** A point on the sky as a direction (length 1). */
    private static Vector3f dir(float az, float el) {
        float c = Mth.cos(el);
        return new Vector3f(-Mth.sin(az) * c, Mth.sin(el), Mth.cos(az) * c);
    }

    /**
     * The head, set up to be drawn after the rest: at the end of the neck (hx, hy: degrees round and up from az0),
     * side on and tipped down at the islands, or, as stare goes to 1, turned to look straight at you.
     */
    private static void model(float hx, float hy, float jawDeg, float a, float stare, float still, float open, float dark, float t,
                              float br, float bg, float bb2) {
        float az = az0 + sign * hx * DEG, el = hy * DEG;
        Vector3f out = dir(az, el);
        Vector3f sx = new Vector3f(-Mth.cos(az), 0, -Mth.sin(az)).mul(sign);              // the way x runs on the sky
        Vector3f sy = new Vector3f(0, 1, 0).sub(new Vector3f(out).mul(out.y)).normalize(); // and up
        // Side on (as the old drawing): snout back over the way it came, tipped down at the islands.
        float fx = -0.93F, fy = -0.37F, c = Mth.cos(6 * DEG), sn = Mth.sin(6 * DEG);
        Vector3f px = new Vector3f(sx).mul(c * fx + sn * fy).add(new Vector3f(sy).mul(c * fy - sn * fx));
        Vector3f py = new Vector3f(sx).mul(-sn * fx + c * fy).add(new Vector3f(sy).mul(-sn * fy - c * fx));
        // Staring: its face to you, the snout tipped down past you so you see its brow, its eyes and the V of its grin.
        float tip = 20 * DEG;
        Vector3f qx = new Vector3f(out).mul(-Mth.cos(tip)).sub(new Vector3f(sy).mul(Mth.sin(tip)));
        Vector3f qy = new Vector3f(sy).mul(Mth.cos(tip)).sub(new Vector3f(out).mul(Mth.sin(tip)));
        Quaternionf turn = CoilHead.frame(px, py).slerp(CoilHead.frame(qx, qy), stare);
        // A little longer than the old flat head (16 degrees), so its face still reads that far off; leaning in as it stares.
        float len = R * 22.0F * DEG * size * (1 + 0.25F * stare);
        headSkull.identity().translate(out.x * R, out.y * R, out.z * R).rotate(turn).scale(len).translate(0, -0.05F, 0);
        headJaw.set(CoilHead.jaw(headSkull, jawDeg));
        // Its colours here: the body as the haze shows it, pale lips and teeth, a dark red mouth.
        float pr = Mth.lerp(dark, 0.93F, fog[0] + 0.42F), pg = Mth.lerp(dark, 0.91F, fog[1] + 0.40F), pb = Mth.lerp(dark, 0.86F, fog[2] + 0.40F);
        set(CoilHead.BODY, br, bg, bb2);
        set(CoilHead.BELLY, br * 1.12F, bg * 1.12F, bb2 * 1.12F);
        set(CoilHead.LIP, pr, pg, pb);
        set(CoilHead.TOOTH, pr * 0.95F, pg * 0.95F, pb * 0.95F);
        set(CoilHead.MAW, br * 0.45F + 0.06F, bg * 0.15F, bb2 * 0.18F);
        set(CoilHead.EYE_RING, pr, pg, pb);
        set(CoilHead.PUPIL, 0.02F, 0.015F, 0.015F);
        set(CoilHead.SPINE, br * 0.92F, bg * 0.92F, bb2 * 0.92F);
        headA = Mth.clamp(a * 1.25F, 0, 1);         // it is what the eye goes to: a shade clearer through the haze than the body
        headDue = true;
        // The eyes' glow, at night: a pinprick now and then when side on, burning while it stares. Only the ones facing you.
        eyesDue = 0;
        float glowSide = open * (0.55F + 0.45F * dark) * still, glowStare = a * (0.35F + 0.15F * Mth.sin(t * 0.13F)) * dark * stare;
        float g = Math.max(glowSide, glowStare);
        if (g <= 0.01F) return;
        Vector3f p = new Vector3f(), d = new Vector3f();
        for (float[] e : CoilHead.eyes) {
            if (eyesDue >= eyeAt.length) break;
            headSkull.transformPosition(e[0], e[1], e[2], p);
            headSkull.transformDirection(0.55F, 0.6F, Math.signum(e[2]) * 0.6F, d);
            if (d.dot(p) > 0) continue;
            float l = p.length();
            eyeAt[eyesDue++] = new float[]{(float) Math.atan2(-p.x, p.z), (float) Math.asin(p.y / l), g * sink((float) Math.asin(p.y / l)), 0.8F + 0.1F * stare};
        }
    }

    private static void set(int k, float r, float g, float b) {
        headPalette[k][0] = r;
        headPalette[k][1] = g;
        headPalette[k][2] = b;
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

    /** The haze's colour now, whoever set it: what the fog under the bite is made of (DevourFx). */
    static float[] haze() {
        return fog;
    }

    /** A bank of fog along the foot of it (0.87.0), slowly drifting: its body comes up out of this, not out of nothing. */
    private static void bank(float t, float env, float dark) {
        float k = 1 + 0.06F * (1 - dark), wide = kind == COILS ? 150 : 105, from = kind == COILS ? -36 : -22;
        cr = Math.min(1, fog[0] * k);
        cg = Math.min(1, fog[1] * k);
        cb = Math.min(1, fog[2] * k);
        int n = 9;
        for (int i = 0; i < n; i++) {
            float x = from + wide * i / (n - 1) + 4 * Mth.sin(t * 0.004F + i * 2.1F), y = -17 + 2.5F * Mth.sin(i * 1.7F + t * 0.003F);
            glow(az0 + sign * x * DEG, y * DEG, 21 * DEG, 12 * DEG, (0.85F - 0.4F * dark) * env);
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
        // Dagger blades along its back (0.51.0: the same blade as down the modelled neck), leaning the way they have
        // come, a long one and a shorter one beside it: they slide along the line, and that is how you see it move.
        float first = ((spineShift % spineGap) + spineGap) % spineGap;
        for (float f = first; f < Math.min(n - 2, spineTo); f += spineGap) {
            int i = (int) f;
            float u = f - i;
            float a = Mth.lerp(u, al[i], al[i + 1]), w = Mth.lerp(u, hw[i], hw[i + 1]);
            if (a <= 0.01F) continue;
            float sa = Mth.lerp(u, az[i], az[i + 1]), se = Mth.lerp(u, el[i], el[i + 1]);
            float mx = Mth.lerp(u, nx[i], nx[i + 1]), my = Mth.lerp(u, ny[i], ny[i + 1]);
            // Flat sky units here: round scaled by how high it is, and up.
            float ce = Math.max(0.25F, Mth.cos(se));
            float ox = mx * ce, oy = my, ol = Math.max(1.0e-6F, Mth.sqrt(ox * ox + oy * oy));
            float tx = (az[i + 1] - az[i]) * ce, ty = el[i + 1] - el[i], tl = Math.max(1.0e-6F, Mth.sqrt(tx * tx + ty * ty));
            ox /= ol;
            oy /= ol;
            tx /= tl;
            ty /= tl;
            float tall = 1.3F + 0.35F * Mth.sin((f - spineShift) * 2.7F);
            float bAz = sa + mx * w * 0.6F, bEl = se + my * w * 0.6F;
            dagger(bAz, bEl, ce, ox, oy, -tx, -ty, 0.75F, w * tall * 1.6F, a * 0.95F);
            dagger(bAz - tx * w * 0.8F / ce, bEl - ty * w * 0.8F, ce, ox, oy, -tx, -ty, 1.1F, w * tall * 0.85F, a * 0.9F);
        }
    }

    /**
     * One blade, flat on the sky: from (az, el), out along (ox, oy) leaned back along (bx, by) by lean, so long (radians).
     * The outline is CoilHead's, the same blade as down the modelled neck.
     */
    private static void dagger(float az, float el, float ce, float ox, float oy, float bx, float by, float lean, float len, float a) {
        float ux = ox + bx * lean, uy = oy + by * lean, ul = Math.max(1.0e-6F, Mth.sqrt(ux * ux + uy * uy));
        ux /= ul;
        uy /= ul;
        // Across the blade, towards the back, which it bends to.
        float px = -uy, py = ux;
        if (px * bx + py * by < 0) {
            px = -px;
            py = -py;
        }
        float[] o = CoilHead.blade;
        int pts = o.length / 2, half = (pts - 1) / 2;
        for (int k = 0; k < half; k++) {
            int d0 = k, d1 = k + 1, u0 = pts - 1 - k, u1 = pts - 2 - k;
            if (k == half - 1) {
                // the last: up to the point
                bladeTri(az, el, ce, ux, uy, px, py, len, o, d0, half, u0, a);
                continue;
            }
            bladeTri(az, el, ce, ux, uy, px, py, len, o, d0, d1, u1, a);
            bladeTri(az, el, ce, ux, uy, px, py, len, o, d0, u1, u0, a);
        }
    }

    private static void bladeTri(float az, float el, float ce, float ux, float uy, float px, float py, float len, float[] o, int i, int j, int k, float a) {
        for (int q : new int[]{i, j, k}) {
            float x = o[q * 2] * len, y = o[q * 2 + 1] * len;
            v(az + (ux * x + px * y) / ce, el + uy * x + py * y, cr, cg, cb, a);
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
            // Gone before either end, or the end shows as a cut (0.87.0).
            al[i] = alpha * sink(el[i]) * Mth.clamp(Math.min(i, n - 1 - i) / 12.0F, 0, 1);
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
        // Partway through it turns its face to you and stares (0.45.0); then it looks away again.
        float s0 = life * stareFrom, s1 = life * stareTo;
        float stare = Mth.clamp(Math.min((t - s0) / 60.0F, (s1 - t) / 45.0F), 0, 1) * up;
        stare = stare * stare * (3 - 2 * stare);
        float still = 1 - stare;
        float sway = 3.5F * Mth.sin(t * 0.011F) * still, nod = 2.5F * Mth.sin(t * 0.007F + 1) * still;
        // The neck, rising and curling over towards the islands. (degrees: round, up)
        float[] p0 = {0, -26}, p1 = {11, 6}, p2 = {9, 36}, p3 = {-7, 45};
        int n = 48;
        float[] az = new float[n], el = new float[n], hw = new float[n], al = new float[n];
        float hx = 0, hy = 0;
        for (int i = 0; i < n; i++) {
            float w = i / (float) (n - 1), iw = 1 - w;
            float x = iw * iw * iw * p0[0] + 3 * iw * iw * w * p1[0] + 3 * iw * w * w * p2[0] + w * w * w * p3[0];
            float y = iw * iw * iw * p0[1] + 3 * iw * iw * w * p1[1] + 3 * iw * w * w * p2[1] + w * w * w * p3[1];
            // Staring, the neck straightens up so the head hangs square in front of it.
            x = Mth.lerp(stare * w * w, x, 3.0F);
            float high = Mth.clamp((y + 26) / 60.0F, 0, 1);
            y = -26 + (y + 26) * (0.25F + 0.75F * up) + nod * high;
            x = x * size + sway * high * high;
            az[i] = az0 + sign * x * DEG;
            el[i] = y * DEG;
            hw[i] = Mth.lerp(w, 6.4F, 3.6F) * size * DEG;
            al[i] = alpha * sink(el[i]);
            hx = x;
            hy = y;
        }
        // Fins down the back of the neck.
        ribbon(n, az, el, hw, al, 3.4F, 1.0F, sign > 0, n - 4);
        // What it has behind it.
        arch(t, az0 + sign * 47 * size * DEG, -8, 17 * size, 4.6F * size, alpha * 0.85F, 0.04F);
        arch(t, az0 + sign * 83 * size * DEG, -7, 10.5F * size, 2.9F * size, alpha * 0.65F, 0.03F);

        float ha = alpha * sink(hy * DEG);
        float br = cr, bg = cg, bb2 = cb;
        // Its jaw works as it moves: slow, never quite shut, now and then a wide gape.
        float gape = 0.35F + 0.35F * (0.5F + 0.5F * Mth.sin(t * 0.021F)) + 0.3F * Math.max(0, Mth.sin(t * 0.0065F + 2.0F)) * 1.6F;
        float jaw = Mth.lerp(stare, Mth.clamp(gape, 0, 1) * 26.0F, 15.0F + 5.0F * Mth.sin(t * 0.05F));
        float open = Mth.clamp(Math.min((t - life * 0.2F) / 90.0F, (life * 0.85F - t) / 60.0F), 0, 1) * up * still;
        if (CoilHead.ready()) {
            // The modelled head (0.51.0): the same one that comes up to eat the islands.
            if (ha > 0.01F) model(hx, hy, jaw, ha, stare, still, open / Math.max(0.01F, still), dark, t, br, bg, bb2);
            return;
        }
        // Without it (the model failed to load), the old flat drawing.
        if (still > 0.01F) profile(hx, hy, jaw, ha * still, dark, br, bg, bb2);
        if (stare > 0.01F) face(hx, hy, jaw, ha * stare, dark, t, br, bg, bb2);

        // The eyes when it is not staring: a dim pinprick now and then, for the middle of its stay.
        if (open > 0.01F) {
            float[] e = local(hx, hy, 5.6F, 2.5F, 0);
            eye(e[0], e[1], open * (0.55F + 0.45F * dark), 0.8F);
        }
    }

    /** When, as shares of a head sighting, it turns to stare. Set from the seed, so everybody sees it at once. */
    private static float stareFrom = 0.45F, stareTo = 0.7F;

    /** Its head points down and away along its own line: local x forward (the snout), y up the skull. Degrees. */
    private static float[] local(float hx, float hy, float lx, float ly, float pitch) {
        float fx = -0.93F, fy = -0.37F;              // forward: back over the way it came, tipped down at the islands
        float c = Mth.cos(pitch * DEG), sn = Mth.sin(pitch * DEG);
        float rx = lx * c - ly * sn, ry = lx * sn + ly * c;
        float x = hx + (rx * fx + ry * fy) * size, y = hy + (rx * fy - ry * fx) * size;
        return new float[]{az0 + sign * x * DEG, y * DEG};
    }

    private static void fan(float[][] pts, float r, float g, float b, float a) {
        if (a <= 0.004F) return;
        float mx = 0, my = 0;
        for (float[] q : pts) {
            mx += q[0];
            my += q[1];
        }
        mx /= pts.length;
        my /= pts.length;
        for (int i = 0; i < pts.length; i++) {
            float[] q0 = pts[i], q1 = pts[(i + 1) % pts.length];
            v(mx, my, r, g, b, a);
            v(q0[0], q0[1], r, g, b, a);
            v(q1[0], q1[1], r, g, b, a);
        }
    }

    private static float[][] shape(float hx, float hy, float[][] loc, float pitch, float hingeX, float hingeY, float turn) {
        float[][] out = new float[loc.length][];
        float c = Mth.cos(turn * DEG), sn = Mth.sin(turn * DEG);
        for (int i = 0; i < loc.length; i++) {
            float lx = loc[i][0] - hingeX, ly = loc[i][1] - hingeY;
            out[i] = local(hx, hy, hingeX + lx * c - ly * sn, hingeY + lx * sn + ly * c, pitch);
        }
        return out;
    }

    private static void eye(float az, float el, float a, float big) {
        float sr = cr, sg = cg, sb = cb;
        cr = 1.0F;
        cg = 1.0F;
        cb = 0.97F;
        glow(az, el, 1.5F * size * big * DEG, 1.1F * size * big * DEG, 0.25F * a);
        glow(az, el, 0.5F * size * big * DEG, 0.4F * size * big * DEG, 1.0F * a);
        cr = sr;
        cg = sg;
        cb = sb;
    }

    /** Side on: a long narrow dark skull with white lips, a lower jaw hinged at the back, rows of needle teeth. */
    private static void profile(float hx, float hy, float jaw, float a, float dark, float br, float bg, float bb2) {
        if (a <= 0.004F) return;
        // Bone: paler than the haze by day, a ghost of grey in the dark.
        float pr = Mth.lerp(dark, 0.93F, fog[0] + 0.42F), pg = Mth.lerp(dark, 0.91F, fog[1] + 0.40F), pb = Mth.lerp(dark, 0.86F, fog[2] + 0.40F);
        float pitch = 6.0F;
        // The throat, dark, behind the open jaw.
        float[][] maw = {{1.5F, -0.6F}, {13.5F, -0.4F}, {13.0F, -0.9F}, {2.0F, -2.2F}};
        fan(shape(hx, hy, maw, pitch, 0, 0, 0), br * 0.35F, bg * 0.3F, bb2 * 0.32F, a * Math.min(1, jaw / 8.0F));
        // The skull: crown, brow, the long snout tapering to a point.
        float[][] skull = {{-1.5F, 0.2F}, {0.5F, 3.6F}, {3.5F, 4.4F}, {6.5F, 3.5F}, {10.0F, 1.9F}, {14.6F, 0.4F},
                {14.2F, -0.4F}, {8.0F, -0.7F}, {2.0F, -1.2F}, {-1.0F, -1.6F}};
        fan(shape(hx, hy, skull, pitch, 0, 0, 0), br, bg, bb2, a);
        // White lips along the mouth line (0.45.1: after the concept art the head is dark, its lips pale).
        float[][] lipUp = {{2.0F, -0.3F}, {8.0F, -0.1F}, {14.4F, 0.25F}, {14.1F, -0.5F}, {8.0F, -0.75F}, {2.2F, -1.1F}};
        fan(shape(hx, hy, lipUp, pitch, 0, 0, 0), pr, pg, pb, a * 0.95F);
        // The lower jaw, swinging open about its hinge.
        float[][] lower = {{1.0F, -1.3F}, {8.0F, -0.9F}, {14.0F, -0.7F}, {13.2F, -1.6F}, {7.5F, -2.5F}, {2.0F, -2.9F}};
        fan(shape(hx, hy, lower, pitch, 1.0F, -1.3F, -jaw), br * 0.92F, bg * 0.92F, bb2 * 0.92F, a);
        float[][] chin = {{4.0F, -1.0F}, {13.6F, -0.75F}, {13.0F, -1.3F}, {6.0F, -1.9F}};
        fan(shape(hx, hy, chin, pitch, 1.0F, -1.3F, -jaw), pr * 0.92F, pg * 0.92F, pb * 0.92F, a * 0.85F);
        // Needle teeth: down from the upper jaw, up from the lower.
        if (jaw > 2.0F) {
            for (float x = 3.0F; x < 13.6F; x += 0.95F) {
                float len = 0.75F + 0.35F * Mth.sin(x * 3.7F), wd = 0.22F, top = -0.55F - (x - 3) * 0.008F;
                float[][] tooth = {{x - wd, top}, {x + wd, top}, {x + 0.1F, top - len}};
                fan(shape(hx, hy, tooth, pitch, 0, 0, 0), pr, pg, pb, a);
                float[][] fang = {{x - wd + 0.4F, -0.9F}, {x + wd + 0.4F, -0.9F}, {x + 0.3F, -0.9F + len * 0.9F}};
                fan(shape(hx, hy, fang, pitch, 1.0F, -1.3F, -jaw), pr, pg, pb, a);
            }
        }
    }

    /**
     * Face on, staring (after the concept art, 0.45.1): a long dark head, rounded on top; the mouth a great V down it,
     * edged with jagged white lips, opening wider as the jaw drops; two small white-ringed eyes at the V's corners.
     */
    private static void face(float hx, float hy, float jaw, float a, float dark, float t, float br, float bg, float bb2) {
        if (a <= 0.004F) return;
        // The lips: bright, nearly white, by day; by night a pale ghost that still shows.
        float lr = Mth.lerp(dark, 0.93F, fog[0] + 0.42F), lg = Mth.lerp(dark, 0.91F, fog[1] + 0.40F), lb = Mth.lerp(dark, 0.86F, fog[2] + 0.40F);
        float s = size, base = hy;
        float x0 = az0 + sign * (hx) * DEG;
        float[][] head = {{-4.6F, 0}, {-4.4F, 4.0F}, {-3.0F, 6.0F}, {0, 6.7F}, {3.0F, 6.0F}, {4.4F, 4.0F}, {4.6F, 0},
                {4.1F, -6.0F}, {3.2F, -11.0F}, {2.1F, -13.6F}, {0, -14.3F}, {-2.1F, -13.6F}, {-3.2F, -11.0F}, {-4.1F, -6.0F}};
        fan(sky(x0, base, head, s), br * 0.9F, bg * 0.85F, bb2 * 0.85F, a);
        // The V: its top corners under the eyes, its point low on the snout. Wider and deeper as the jaw drops.
        float w = 3.0F + jaw * 0.05F, top = 1.8F, tip = -10.2F - jaw * 0.08F;
        fan(sky(x0, base, new float[][]{{-w, top}, {w, top}, {0, tip}}, s), br * 0.22F, bg * 0.08F, bb2 * 0.09F, a);
        // A slit on down from the point, where the lower jaw hangs.
        fan(sky(x0, base, new float[][]{{-0.22F, tip + 0.4F}, {0.22F, tip + 0.4F}, {0.12F, -13.6F}, {-0.12F, -13.6F}}, s), br * 0.2F, bg * 0.08F, bb2 * 0.09F, a);
        for (int side = -1; side <= 1; side += 2) {
            // The lip down this edge of the V: a white band, jagged on both sides.
            float ox = side * w, oy = top, dx = -ox, dy = tip - top;
            float len = (float) Math.sqrt(dx * dx + dy * dy), nx = -dy / len * side, ny = dx / len * side;   // outward
            if (nx * ox < 0) {
                nx = -nx;
                ny = -ny;
            }
            float band = 0.62F;
            fan(sky(x0, base, new float[][]{{ox, oy}, {ox + nx * band, oy + ny * band}, {nx * band, tip + ny * band}, {0, tip}}, s), lr, lg, lb, a);
            int n = 13;
            for (int i = 0; i < n; i++) {
                float u0 = (i + 0.1F) / n, u1 = (i + 0.9F) / n, um = (u0 + u1) / 2;
                float l = (0.8F + 0.45F * Mth.sin(i * 2.7F + side)) * (1 - um * 0.4F);
                float ax = ox + dx * u0, ay = oy + dy * u0, bx = ox + dx * u1, by = oy + dy * u1, mx = ox + dx * um, my = oy + dy * um;
                // inward, into the mouth
                fan(sky(x0, base, new float[][]{{ax, ay}, {bx, by}, {mx - nx * l, my - ny * l}}, s), lr, lg, lb, a);
                // and little jags outward along the lip's outer edge
                if (i % 2 == 0) fan(sky(x0, base, new float[][]{{ax + nx * band, ay + ny * band}, {bx + nx * band, by + ny * band}, {mx + nx * (band + l * 0.45F), my + ny * (band + l * 0.45F)}}, s), lr, lg, lb, a);
            }
            // The eye above this corner: a white ring, a black pupil, burning brighter the longer it looks.
            float ex = side * (w - 0.5F), ey = top + 1.7F;
            fan(sky(x0, base, ring(ex, ey, 0.85F), s), lr, lg, lb, a);
            fan(sky(x0, base, ring(ex, ey, 0.42F), s), 0.02F, 0.015F, 0.015F, a);
            float[][] e = sky(x0, base, new float[][]{{ex, ey}}, s);
            eye(e[0][0], e[0][1], a * (0.35F + 0.15F * Mth.sin(t * 0.13F)) * dark, 0.9F);
        }
    }

    private static float[][] ring(float cx, float cy, float r) {
        float[][] out = new float[10][];
        for (int i = 0; i < 10; i++) {
            double an = i * Math.PI * 2 / 10;
            out[i] = new float[]{cx + r * (float) Math.cos(an), cy + r * (float) Math.sin(an)};
        }
        return out;
    }

    private static float[][] sky(float x0, float base, float[][] loc, float s) {
        float[][] out = new float[loc.length][];
        for (int i = 0; i < loc.length; i++) out[i] = new float[]{x0 + loc[i][0] * s * DEG, (base + loc[i][1] * s) * DEG};
        return out;
    }
}
