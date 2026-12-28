package dev.nightblock;

import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Client only: the Mourner's Bell (0.164.0, Worn). A monster that comes nearer out of sight behind its wearer is tolled for,
 * once each time it comes: from where it is, louder the closer, and the bell beside the hotbar swings with a mark on that side.
 */
final class BellClient {
    private BellClient() {}

    /** How far off each was, when last looked at; and when it was last tolled for. */
    private static final Map<Integer, Double> WAS = new HashMap<>();
    private static final Map<Integer, Long> TOLD = new HashMap<>();
    private static int swing, wait, side;

    /** range: 0 when it is not worn. */
    static void tick(Minecraft mc, LocalPlayer p, int range) {
        if (swing > 0) swing--;
        if (wait > 0) wait--;
        if (range <= 0 || p.isSpectator() || !p.isAlive()) {
            if (!WAS.isEmpty()) WAS.clear();
            if (!TOLD.isEmpty()) TOLD.clear();
            return;
        }
        if (p.tickCount % 4 != 0) return;
        long now = mc.level.getGameTime();
        float yaw = p.getYRot() * Mth.DEG_TO_RAD;
        double lx = -Math.sin(yaw), lz = Math.cos(yaw);
        Map<Integer, Double> seen = new HashMap<>();
        LivingEntity best = null;
        double near = Double.MAX_VALUE;
        for (LivingEntity m : mc.level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range, 5, range), x -> x instanceof Enemy && x.isAlive() && !x.isInvisible())) {
            double dx = m.getX() - p.getX(), dz = m.getZ() - p.getZ(), d = Math.hypot(dx, dz);
            if (d > range) continue;
            Double was = WAS.get(m.getId());
            seen.put(m.getId(), d);
            boolean behind = d > 0.3 && (dx * lx + dz * lz) / d < -0.25;          // more than 105 degrees off to either side
            // Seen in front, it is no surprise any more: the next time it gets behind them it is tolled for again.
            if (!behind) {
                if (d > 0.3 && (dx * lx + dz * lz) / d > 0.5) TOLD.remove(m.getId());
                continue;
            }
            if (was != null && d > was - 0.05 && d > 3) continue;                  // standing about, or on its way elsewhere
            if (now - TOLD.getOrDefault(m.getId(), -1000L) < 160 || d >= near) continue;
            near = d;
            best = m;
        }
        WAS.clear();
        WAS.putAll(seen);
        TOLD.values().removeIf(t -> now - t > 400 || now < t);
        if (best == null || wait > 0) return;
        TOLD.put(best.getId(), now);
        wait = 12;
        swing = 24;
        Vec3 to = best.position().subtract(p.position());
        side = to.x * -lz + to.z * lx > 0 ? 1 : -1;
        SoundEvent e = Sfx.event("gear_bell_toll");
        if (e == null) return;
        // From its own side, but never so far off that it is not heard.
        Vec3 at = p.getEyePosition().add(to.normalize().scale(Math.min(3, near)));
        mc.getSoundManager().play(new SimpleSoundInstance(e, SoundSource.PLAYERS, (float) Mth.clampedLerp(1.0, 0.55, near / range), near < 4 ? 1.12F : 1F,
                net.minecraft.client.resources.sounds.SoundInstance.createUnseededRandom(), at.x, at.y, at.z));
    }

    static void icon(GuiGraphics g, ItemStack bell, int x, int y, float part) {
        float left = Math.max(0, swing - part);
        g.pose().pushPose();
        g.pose().translate(x + 11, y + 4, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(26 * (left / 24F) * Mth.sin((24 - left) * 0.75F)));
        g.pose().translate(-8, -1, 0);
        g.renderItem(bell, 0, 0);
        g.pose().popPose();
        if (left <= 0) return;
        // A mark low on the side it comes from, where nothing is aimed at.
        int a = (int) (200 * Math.min(1, left / 12F)) << 24, w = g.guiWidth(), h = g.guiHeight(), cx = w / 2 + side * 74, cy = h / 2 + 50;
        for (int i = 0; i < 9; i++) {
            int px = cx + side * (8 - i), half = i;
            g.fill(px, cy - half, px + 1, cy + half + 1, a | 0xE8C27A);
        }
    }

    /** For the test driver. */
    static String state() {
        return "bell swing=" + swing + " side=" + side + " told=" + TOLD.size();
    }
}
