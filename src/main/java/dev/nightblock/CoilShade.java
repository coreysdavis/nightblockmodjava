package dev.nightblock;

import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

import static dev.nightblock.CoilHead.*;

/**
 * The Coil head's own shading (0.96.0): gives every corner of the head a colour of its own, worked out once when the head
 * is read, so the skin, lips, teeth and mouth are not each one flat colour. Anything painted in Blender's Vertex Paint
 * replaces this where it was painted (CoilHead.load).
 *
 * - Skin (body, belly, spine): mottled in large patches of grey-green rot and bruise, finely speckled, darker on top
 *   and paler underneath, and darker in the creases next to the lips and mouth.
 * - Lips: wet and darker where they meet the mouth and teeth, greyer where they meet the skin, pale between.
 * - Teeth: yellow-brown towards the gum, pale at the tips.
 * - Mouth: deep red at the back, brighter towards the lips.
 * - Eyes: the white a little yellowed and uneven.
 *
 * Which other colours meet a corner is found by matching corners at the same place on the same part. Client only.
 */
final class CoilShade {
    private CoilShade() {}

    static float[] bake(byte[] part, byte[] colour, float[] pos, short[] raw, Vector3f hinge, float[][] tru) {
        int n = part.length;
        // Which colour classes touch each place, per part.
        Map<Long, Integer> touch = new HashMap<>();
        for (int i = 0; i < n; i++)
            for (int k = 0; k < 3; k++) touch.merge(key(part[i], raw, i * 9 + k * 3), 1 << colour[i], (x, y) -> x | y);
        // How high the teeth reach on each part, to tell the gum end from the tip.
        float[] toothLo = {9, 9, 9}, toothHi = {-9, -9, -9};
        for (int i = 0; i < n; i++) {
            if (colour[i] != TOOTH) continue;
            for (int k = 0; k < 3; k++) {
                float y = pos[i * 9 + k * 3 + 1];
                toothLo[part[i]] = Math.min(toothLo[part[i]], y);
                toothHi[part[i]] = Math.max(toothHi[part[i]], y);
            }
        }
        float[] out = new float[n * 9];
        float[] c = new float[3];
        for (int i = 0; i < n; i++) {
            int p = part[i], col = colour[i];
            for (int k = 0; k < 3; k++) {
                int o = i * 9 + k * 3;
                float x = pos[o], y = pos[o + 1], z = pos[o + 2];
                float ty = y;
                if (p == JAW) {                    // the jaw is stored about its hinge: shade it where it sits, shut
                    x += hinge.x;
                    y += hinge.y;
                    z += hinge.z;
                }
                int t = touch.getOrDefault(key(p, raw, o), 0);
                shade(col, p, x, y, z, ty, t, toothLo[p], toothHi[p], tru, c);
                out[o] = c[0];
                out[o + 1] = c[1];
                out[o + 2] = c[2];
            }
        }
        return out;
    }

    private static boolean has(int touch, int colour) {
        return (touch & (1 << colour)) != 0;
    }

    private static void shade(int col, int part, float x, float y, float z, float localY, int touch, float tLo, float tHi,
                              float[][] tru, float[] c) {
        float[] base = tru[col];
        set(c, base[0], base[1], base[2]);
        float speck = noise(x * 55, y * 55, z * 55) - 0.5F;
        switch (col) {
            case BODY, BELLY, SPINE -> {
                float patch = smooth(fbm(x * 6 + 17, y * 6, z * 6));
                float blotch = fbm(x * 14, y * 14, z * 14);
                mix(c, 0.24F, 0.27F, 0.20F, 0.55F * patch);                  // grey-green rot
                mix(c, 0.36F, 0.17F, 0.16F, 0.45F * (1 - patch) * blotch);    // old bruising
                float m = 0.68F + 0.64F * blotch + 0.18F * speck;
                if (part != NECK) {
                    float up = clamp((y + 0.2F) / 0.45F);
                    m *= 1.12F + (0.86F - 1.12F) * up;                          // darker on top, paler under
                }
                if (has(touch, LIP) || has(touch, MAW)) m *= 0.7F;             // the creases round the mouth
                scale(c, m);
            }
            case LIP -> {
                if (has(touch, MAW) || has(touch, TOOTH)) set(c, 0.58F, 0.33F, 0.30F);           // wet, at the mouth
                else if (has(touch, BODY) || has(touch, BELLY)) mix(c, tru[BODY][0] * 1.6F, tru[BODY][1] * 1.6F, tru[BODY][2] * 1.6F, 0.4F);
                else set(c, 0.86F, 0.82F, 0.74F);
                scale(c, 0.94F + 0.12F * speck);
            }
            case TOOTH -> {
                float k = tHi > tLo ? clamp((localY - tLo) / (tHi - tLo)) : 0.5F;
                float gum = part == JAW ? 1 - k : k;                           // upper teeth hang down, lower ones stand up
                gum = gum * gum;
                if (has(touch, MAW) || has(touch, LIP) || has(touch, BODY)) gum = Math.max(gum, 0.8F);
                set(c, 0.93F, 0.90F, 0.82F);
                mix(c, 0.62F, 0.50F, 0.33F, gum);
                scale(c, 0.93F + 0.10F * noise(x * 30, y * 30, z * 30));
            }
            case MAW -> {
                float in = clamp((x - 0.2F) / 0.6F);                           // the back of the mouth is darker
                set(c, 0.14F, 0.02F, 0.03F);
                mix(c, 0.50F, 0.09F, 0.09F, in);
                if (has(touch, LIP) || has(touch, TOOTH)) scale(c, 1.15F);
                scale(c, 0.9F + 0.2F * fbm(x * 20, y * 20, z * 20));
            }
            case EYE_RING -> {
                mix(c, 0.90F, 0.84F, 0.58F, 0.22F * fbm(x * 40, y * 40, z * 40));
                scale(c, 0.95F + 0.08F * speck);
            }
            default -> {
            }
        }
        c[0] = clamp(c[0]);
        c[1] = clamp(c[1]);
        c[2] = clamp(c[2]);
    }

    private static long key(int part, short[] raw, int o) {
        return ((long) part << 48) ^ (((long) raw[o] & 0xFFFF) << 32) ^ (((long) raw[o + 1] & 0xFFFF) << 16) ^ ((long) raw[o + 2] & 0xFFFF);
    }

    private static void set(float[] c, float r, float g, float b) {
        c[0] = r;
        c[1] = g;
        c[2] = b;
    }

    private static void mix(float[] c, float r, float g, float b, float k) {
        c[0] += (r - c[0]) * k;
        c[1] += (g - c[1]) * k;
        c[2] += (b - c[2]) * k;
    }

    private static void scale(float[] c, float m) {
        c[0] *= m;
        c[1] *= m;
        c[2] *= m;
    }

    private static float clamp(float v) {
        return v < 0 ? 0 : v > 1 ? 1 : v;
    }

    private static float smooth(float v) {
        v = clamp((v - 0.35F) / 0.3F);
        return v * v * (3 - 2 * v);
    }

    private static float fbm(float x, float y, float z) {
        return (noise(x, y, z) * 0.6F + noise(x * 2.1F + 5, y * 2.1F, z * 2.1F) * 0.3F + noise(x * 4.3F, y * 4.3F + 9, z * 4.3F) * 0.1F);
    }

    /** Smooth value noise, 0-1. */
    private static float noise(float x, float y, float z) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y), zi = (int) Math.floor(z);
        float xf = x - xi, yf = y - yi, zf = z - zi;
        float u = xf * xf * (3 - 2 * xf), v = yf * yf * (3 - 2 * yf), w = zf * zf * (3 - 2 * zf);
        float a = lerp(u, hash(xi, yi, zi), hash(xi + 1, yi, zi)), b = lerp(u, hash(xi, yi + 1, zi), hash(xi + 1, yi + 1, zi));
        float d = lerp(u, hash(xi, yi, zi + 1), hash(xi + 1, yi, zi + 1)), e = lerp(u, hash(xi, yi + 1, zi + 1), hash(xi + 1, yi + 1, zi + 1));
        return lerp(w, lerp(v, a, b), lerp(v, d, e));
    }

    private static float lerp(float k, float a, float b) {
        return a + (b - a) * k;
    }

    private static float hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFFFF) / (float) 0xFFFFFF;
    }
}
