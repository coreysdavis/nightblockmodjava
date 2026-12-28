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
}
