package dev.nightblock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * The compass bar (0.176.0): a strip over the experience bar that turns as you do, with N, E, S and W on it, a tall
 * mark halfway between them and a short one at the quarters; on it, where the team's pings are (gold, the pinger's
 * initial over it) and your own map marks (teal). One off the edge of the strip sits at its end, pointing the way.
 * 0.190.0: your own face over the middle of it, where you are, and your team's faces on it, the way each of them is.
 */
public final class CompassHud {
    private CompassHud() {}

    /** Half the strip's width in pixels, and how many degrees either side of straight ahead it shows. */
    private static final int HALF = 90;
    private static final float SPAN = 80F;

    static void init() {
        MinecraftForge.EVENT_BUS.register(CompassHud.class);
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.options.hideGui || p.isSpectator() || !NbConfig.settings.compassBar) return;
        GuiGraphics g = e.getGuiGraphics();
        Font font = mc.font;
        int cx = g.guiWidth() / 2, top = g.guiHeight() - 50, mid = top + 6;
        float heading = Mth.wrapDegrees(p.getYRot() + 180);             // 0 north, 90 east
        // The plate, fading out at both ends.
        for (int x = -HALF; x < HALF; x++) {
            float a = 1 - Math.max(0, (Math.abs(x + 0.5F) - HALF * 0.6F) / (HALF * 0.4F));
            g.fill(cx + x, top, cx + x + 1, top + 12, (int) (a * 0xB8) << 24 | 0x0B0C12);
        }
        String[] names = {"N", "E", "S", "W"};
        for (int i = 0; i < 16; i++) {
            float at = offset(i * 22.5F, heading);
            if (Math.abs(at) > HALF - 3) continue;
            int x = cx + Math.round(at);
            int fade = fade(at);
            if (i % 4 == 0) {
                int c = i == 0 ? 0xFF5A48 : 0xE8E2D4;
                g.drawCenteredString(font, names[i / 4], x + 1, top + 2, fade << 24 | c);
            } else if (i % 2 == 0) g.fill(x, top + 2, x + 1, top + 10, fade << 24 | 0xB9B4C8);
            else g.fill(x, top + 4, x + 1, top + 8, (fade * 3 / 4) << 24 | 0x8A8890);
        }
        // Straight ahead: you, your face over the middle.
        g.fill(cx - 5, top - 12, cx + 6, top - 1, 0xFF0B0C12);
        g.fill(cx - 4, top - 11, cx + 5, top - 2, 0xFFFFFFFF);
        net.minecraft.client.gui.components.PlayerFaceRenderer.draw(g, p.getSkinTextureLocation(), cx - 4, top - 11, 8);
        g.fill(cx, top - 1, cx + 1, top, 0xFFFFFFFF);
        g.fill(cx, top + 12, cx + 1, top + 14, 0xFFFFFFFF);

        WorldMap.Data d = MapClient.data;
        if (!d.open()) return;
        long now = net.minecraft.Util.getMillis();
        for (MapClient.Mark m : MapClient.marks) pin(g, cx, mid, heading, p, d, m.gx(), m.gz(), 0x3FD8C8, null, 1F);
        for (MapClient.Ping q : MapClient.pings) {
            long age = now - q.born();
            if (age > MapClient.PING_MS) continue;
            float a = Math.min(1F, (MapClient.PING_MS - age) / 3000F);
            pin(g, cx, mid, heading, p, d, q.gx(), q.gz(), 0xFFD84A, q.name().isEmpty() ? null : q.name().substring(0, 1), Math.max(0.35F, a));
        }
        for (WorldMap.Mate m : MapClient.mates) if (!m.id().equals(p.getUUID())) mate(g, cx, mid, heading, p, m);
    }

    /** A teammate: their face on the strip the way they are (red round it when they are down), or an arrow at its end. */
    private static void mate(GuiGraphics g, int cx, int mid, float heading, LocalPlayer p, WorldMap.Mate m) {
        double dx = m.x() - p.getX(), dz = m.z() - p.getZ();
        if (dx * dx + dz * dz < 4) return;
        float at = offset((float) Math.toDegrees(Math.atan2(dx, -dz)), heading);
        int rim = m.down() ? 0xFFFF3020 : 0xFFE8E2D4;
        g.pose().pushPose();
        g.pose().translate(0, 0, 60);
        if (Math.abs(at) > HALF - 6) {
            int x = cx + (at > 0 ? HALF - 3 : -HALF + 3), s = at > 0 ? 1 : -1;
            for (int k = 0; k < 4; k++) g.fill(x - s * k, mid - 3 + k, x - s * k + 1, mid + 4 - k, rim);
        } else {
            var info = Minecraft.getInstance().getConnection() == null ? null : Minecraft.getInstance().getConnection().getPlayerInfo(m.id());
            int x = cx + Math.round(at) - 3, y = mid - 3;
            g.fill(x - 1, y - 1, x + 7, y + 7, rim);
            if (info != null) net.minecraft.client.gui.components.PlayerFaceRenderer.draw(g, info.getSkinLocation(), x, y, 6);
            else g.fill(x, y, x + 6, y + 6, 0xFF3A3A48);
        }
        g.pose().popPose();
    }

    /** One thing on the strip: a diamond where it lies, or a small arrow at the end when it is behind. */
    private static void pin(GuiGraphics g, int cx, int mid, float heading, LocalPlayer p, WorldMap.Data d, double gx, double gz, int rgb, String letter, float alpha) {
        double wx = d.origin().getX() + 0.5 + gx * d.cell(), wz = d.origin().getZ() + 0.5 + gz * d.cell();
        double dx = wx - p.getX(), dz = wz - p.getZ();
        if (dx * dx + dz * dz < 4) return;                               // standing on it
        float bearing = (float) Math.toDegrees(Math.atan2(dx, -dz));
        float at = offset(bearing, heading);
        int col = (int) (alpha * 255) << 24 | rgb;
        g.pose().pushPose();
        g.pose().translate(0, 0, 50);
        if (Math.abs(at) > HALF - 4) {
            int x = cx + (at > 0 ? HALF - 3 : -HALF + 3), s = at > 0 ? 1 : -1;
            for (int k = 0; k < 4; k++) g.fill(x - s * k, mid - 3 + k, x - s * k + 1, mid + 4 - k, col);
        } else {
            int x = cx + Math.round(at);
            for (int k = 0; k <= 3; k++) g.fill(x - k, mid - 3 + k, x + k + 1, mid + 4 - k, 0xFF000000 & col | 0x101014);
            for (int k = 0; k <= 2; k++) g.fill(x - k, mid - 2 + k, x + k + 1, mid + 3 - k, col);
            if (letter != null) {
                g.pose().pushPose();
                g.pose().translate(x + 0.5F, mid - 11, 0);
                g.pose().scale(0.75F, 0.75F, 1);
                g.drawCenteredString(Minecraft.getInstance().font, letter, 0, 0, col);
                g.pose().popPose();
            }
        }
        g.pose().popPose();
    }

    /** Pixels from the middle of the strip for a bearing (0 north, 90 east). */
    private static float offset(float bearing, float heading) {
        return Mth.wrapDegrees(bearing - heading) / SPAN * HALF;
    }

    private static int fade(float at) {
        return (int) (255 * Mth.clamp(1 - (Math.abs(at) - HALF * 0.55F) / (HALF * 0.45F), 0.15F, 1));
    }
}
