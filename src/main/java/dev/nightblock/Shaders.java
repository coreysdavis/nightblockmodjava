package dev.nightblock;

import java.lang.reflect.Method;

/**
 * Whether a shader pack is in use (0.144.0), asked of Oculus (Iris's API) by reflection, so the mod needs neither.
 *
 * Why it matters: with a shader on, an added (additive) layer drawn on a held gun - RenderType.eyes, our glows and
 * the Nixie digits - goes to the shader's glowing-eyes program, which does not get the depth the hand is drawn at.
 * The gun's own parts then always win the depth test and cover it: halos showed only round the edges of what was in
 * front of them, the Quartermaster's digits not at all. Anything blended that is drawn on a held gun goes to the world's
 * programs the same way; only a cut-out stays with the gun. So with a shader on, those layers are drawn as cut-outs
 * (WonderParts.glowing).
 */
final class Shaders {
    private static boolean tried;
    private static Object api;
    private static Method inUse;

    private Shaders() {
    }

    static boolean on() {
        if (!tried) {
            tried = true;
            try {
                Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                api = c.getMethod("getInstance").invoke(null);
                inUse = c.getMethod("isShaderPackInUse");
            } catch (Throwable t) {
                api = null;
            }
        }
        if (api == null) return false;
        try {
            return (Boolean) inUse.invoke(api);
        } catch (Throwable t) {
            return false;
        }
    }
}
