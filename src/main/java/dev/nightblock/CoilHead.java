package dev.nightblock;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.logging.LogUtils;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.InputStream;

/**
 * The Coil's head (0.51.0): one modelled head, built in Blender by tools/coil/make_coil.py and read from
 * assets/nightblock/coil/head.bin. The same head is drawn small on the sky when it rises to stare (Colossus) and
 * enormous when it comes up to eat an island (DevourFx): only its size, pose and colours differ.
 *
 * Model space: x forward to the snout tip, y up the skull, z sideways; the head is 1 long, the back of the skull at x 0.
 * The lower jaw is stored about its hinge. Client only.
 */
final class CoilHead {
    private CoilHead() {}

    static final int SKULL = 0, JAW = 1, NECK = 2;
    static final int BODY = 0, BELLY = 1, LIP = 2, TOOTH = 3, MAW = 4, EYE_RING = 5, PUPIL = 6, SPINE = 7, COLOURS = 8;

    private static boolean tried, ok;
    private static byte[] part, colour;
    private static float[] pos;
    /** Where the jaw hinges, in model space. */
    static final Vector3f HINGE = new Vector3f();
    /** The two eyes (pupil centres), model space. */
    static float[][] eyes = new float[0][];
    /** One of the dagger blades down its back, side on, 1 long: x along it, y across, bending back towards +y. */
    static float[] blade = {0, -0.075F, 1, 0.12F, 0, 0.075F};

    static boolean ready() {
        if (!tried) load();
        return ok;
    }

    private static void load() {
        tried = true;
        try (InputStream raw = CoilHead.class.getResourceAsStream("/assets/nightblock/coil/head.bin")) {
            if (raw == null) throw new IllegalStateException("head.bin missing");
            DataInputStream in = new DataInputStream(new BufferedInputStream(raw));
            byte[] magic = new byte[4];
            in.readFully(magic);
            if (magic[0] != 'N' || magic[1] != 'B' || magic[2] != 'C' || magic[3] != '1') throw new IllegalStateException("not a Coil head");
            HINGE.set(in.readFloat(), in.readFloat(), in.readFloat());
            int ne = in.readInt();
            eyes = new float[ne][];
            for (int i = 0; i < ne; i++) eyes[i] = new float[]{in.readFloat(), in.readFloat(), in.readFloat()};
            int no = in.readInt();
            blade = new float[no * 2];
            for (int i = 0; i < no * 2; i++) blade[i] = in.readFloat();
            int n = in.readInt();
            part = new byte[n];
            colour = new byte[n];
            pos = new float[n * 9];
            for (int i = 0; i < n; i++) {
                part[i] = in.readByte();
                colour[i] = in.readByte();
                for (int k = 0; k < 9; k++) pos[i * 9 + k] = in.readShort() / 8192.0F;
            }
            ok = true;
        } catch (Exception e) {
            LogUtils.getLogger().warn("Nightblock: could not read the Coil's head: {}", e.toString());
        }
    }

    /** A rotation whose columns are where model x, y and z go; x and y are made square to each other. */
    static Quaternionf frame(Vector3f x, Vector3f y) {
        Vector3f fx = new Vector3f(x).normalize();
        Vector3f fz = new Vector3f(fx).cross(y).normalize();
        Vector3f fy = new Vector3f(fz).cross(fx).normalize();
        return new Matrix3f(fx, fy, fz).getNormalizedRotation(new Quaternionf());
    }

    /** The jaw's matrix from the skull's: about the hinge, dropped open by so many degrees. */
    static Matrix4f jaw(Matrix4f skull, float openDeg) {
        return new Matrix4f(skull).translate(HINGE).rotateZ(-openDeg * Mth.DEG_TO_RAD);
    }

    /**
     * Puts the head into bb (TRIANGLES, POSITION_COLOR). The matrices take model space to camera-relative world space
     * (the camera at 0, not turned), which pose then turns to the view; neck null leaves the neck out.
     * Each face is lit from light (world space, towards the light) by its own slope, then mixed towards haze by 1 - a.
     */
    static void draw(BufferBuilder bb, Matrix4f pose, Matrix4f skull, Matrix4f jaw, Matrix4f neck, float[][] palette,
                     Vector3f light, float ambient, float[] haze, float a) {
        draw(bb, pose, skull, jaw, neck, palette, light, ambient, haze, a, -2.0e6F, -1.0e6F, false);
    }

    /** The same, thinning away downwards (0.87.0): whole from height full up, nothing left of it at height none (camera at 0).
     * ghost: only the faces that are thinning, else only the whole ones. The thinning ones must be drawn without depth: a
     * shader takes whatever has depth for something solid, and would show its fading end pale against the dark void.
     */
    static void draw(BufferBuilder bb, Matrix4f pose, Matrix4f skull, Matrix4f jaw, Matrix4f neck, float[][] palette,
                     Vector3f light, float ambient, float[] haze, float a, float none, float full, boolean ghost) {
        if (!ready()) return;
        Vector3f p0 = new Vector3f(), p1 = new Vector3f(), p2 = new Vector3f(), e1 = new Vector3f(), e2 = new Vector3f();
        int n = part.length;
        for (int i = 0; i < n; i++) {
            Matrix4f m = part[i] == SKULL ? skull : part[i] == JAW ? jaw : neck;
            if (m == null) continue;
            int o = i * 9;
            m.transformPosition(pos[o], pos[o + 1], pos[o + 2], p0);
            m.transformPosition(pos[o + 3], pos[o + 4], pos[o + 5], p1);
            m.transformPosition(pos[o + 6], pos[o + 7], pos[o + 8], p2);
            float high = Math.max(p0.y, Math.max(p1.y, p2.y));
            if (high <= none || high < full != ghost) continue;
            // The face's slope, turned to whichever side faces the camera.
            p1.sub(p0, e1);
            p2.sub(p0, e2);
            e1.cross(e2);
            float len = e1.length();
            float lit = 1;
            if (len > 1.0e-9F) {
                e1.div(len);
                if (e1.dot(p0) > 0) e1.negate();
                lit = ambient + (1 - ambient) * Math.max(0, e1.dot(light));
            }
            int c = colour[i];
            if (c == LIP || c == TOOTH || c == EYE_RING) lit = 0.55F + 0.45F * lit;      // the pale parts stay pale
            float[] col = palette[c];
            float r = haze[0] + (col[0] * lit - haze[0]) * a, g = haze[1] + (col[1] * lit - haze[1]) * a, b = haze[2] + (col[2] * lit - haze[2]) * a;
            bb.vertex(pose, p0.x, p0.y, p0.z).color(r, g, b, rise(p0.y, none, full)).endVertex();
            bb.vertex(pose, p1.x, p1.y, p1.z).color(r, g, b, rise(p1.y, none, full)).endVertex();
            bb.vertex(pose, p2.x, p2.y, p2.z).color(r, g, b, rise(p2.y, none, full)).endVertex();
        }
    }

    private static float rise(float y, float none, float full) {
        float k = Mth.clamp((y - none) / (full - none), 0, 1);
        return k * k * (3 - 2 * k);
    }
}
