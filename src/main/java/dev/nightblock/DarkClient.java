package dev.nightblock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;

/**
 * Real darkness (0.172.0). Minecraft's brightness slider lifts even a room with no light at all out of black, so an
 * undercroft or a sealed tunnel never really goes dark. Where no sky light reaches the eye, the brightness the lightmap
 * is worked out with eases down to Moody over a couple of seconds, and back up when the sky is seen again. Torches,
 * candles and every other light still shine as they did: only the unlit dark goes black. The slider itself is never
 * touched, so nothing is saved.
 */
public final class DarkClient {
    private DarkClient() {}

    private static final OptionInstance<Double> DARK = new OptionInstance<>("options.gamma", OptionInstance.noTooltip(),
            (caption, v) -> caption, OptionInstance.UnitDouble.INSTANCE, 0.0, v -> {});
    private static double shut;
    private static long last;

    public static OptionInstance<Double> gamma(OptionInstance<Double> real) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.getCameraEntity() == null) return real;
        long now = mc.level.getGameTime();
        if (now != last) {
            last = now;
            BlockPos eye = BlockPos.containing(mc.getCameraEntity().getEyePosition());
            boolean under = mc.level.getBrightness(LightLayer.SKY, eye) <= 1 && (mc.player == null || !mc.player.isSpectator());
            shut = Math.max(0, Math.min(1, shut + (under ? 0.025 : -0.05)));
        }
        if (shut <= 0) return real;
        DARK.set(real.get() * (1 - shut));
        return DARK;
    }

    /**
     * The lightmap, just worked out: columns are block light, rows sky light. As the dark closes in, whatever is lit by
     * fire is lit a little better and more orange, and wavers slowly (a tenth at most: a flame, not a strobe).
     */
    public static void fire(com.mojang.blaze3d.platform.NativeImage px) {
        Minecraft mc = Minecraft.getInstance();
        if (shut <= 0 || px == null || mc.level == null) return;
        double t = mc.level.getGameTime() % 24000L;
        double waver = 0.05 * Math.sin(t * 0.37) + 0.03 * Math.sin(t * 0.83 + 1) + 0.02 * Math.sin(t * 1.61 + 2);
        for (int block = 1; block < 16; block++) {
            double w = block / 15.0 * shut, lift = 1 - 0.62 * w, k = 1 + waver * w;
            for (int sky = 0; sky < 16; sky++) {
                double s = 1 - sky / 15.0 * 0.7;                                      // daylight keeps its own colour
                int c = px.getPixelRGBA(block, sky);
                int r = channel(c & 255, lift, k * (1 + 0.10 * w * s)), g = channel(c >> 8 & 255, lift, k * (1 - 0.08 * w * s)), b = channel(c >> 16 & 255, lift, k * (1 - 0.42 * w * s));
                px.setPixelRGBA(block, sky, c & 0xFF000000 | b << 16 | g << 8 | r);
            }
        }
    }

    private static int channel(int v, double lift, double k) {
        return (int) Math.max(0, Math.min(255, Math.pow(v / 255.0, lift) * k * 255));
    }
}
