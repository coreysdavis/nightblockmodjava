package dev.nightblock;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Keeps TaCZ guns from "jamming" online (0.106.0).
 *
 * TaCZ times each shot by the player's game clock, counted from a starting point the server and the game agree on.
 * When lag makes a shot look too early or too late (about 0.3 s either way), TaCZ's server drops the shot and the two
 * agree on a new starting point. It does not move the time of the player's last shot with it, so that shot now looks
 * far in the future and the gun stays "cooling down" for as long as the old clock had run: nothing fires until the
 * player switches guns (drawing a gun clears that time). Zero ping never trips it, which is why it only shows online.
 *
 * Two answers, both on the server:
 *  - TaCZ's own check that starts those re-syncs is turned off, unless `taczShotNetworkCheck` is "keep" (TaCZ's
 *    own note on it says to close it "when you can't shoot at all sometimes").
 *  - Every tick, a last shot that sits more than a second ahead of the player's clock is forgotten, as drawing a
 *    gun would do. That catches a re-sync from anywhere else (logging in, changing dimension) too.
 *
 * By reflection, like the rest of what Nightblock asks of TaCZ: it is not needed to build or to start the mod.
 */
final class TaczJam {
    private TaczJam() {}

    private static Method fromLiving, getData;
    private static Field base, shoot;
    private static boolean broken;

    static void init() {
        if (!ModList.get().isLoaded("tacz")) return;
        try {
            Class<?> op = Class.forName("com.tacz.guns.api.entity.IGunOperator");
            fromLiving = op.getMethod("fromLivingEntity", LivingEntity.class);
            getData = op.getMethod("getDataHolder");
            Class<?> holder = Class.forName("com.tacz.guns.entity.shooter.ShooterDataHolder");
            base = holder.getField("baseTimestamp");
            shoot = holder.getField("shootTimestamp");
        } catch (ReflectiveOperationException | LinkageError e) {
            Nightblock.LOG.warn("Nightblock: this TaCZ times shots differently; the jam guard is off", e);
            return;
        }
        MinecraftForge.EVENT_BUS.addListener(TaczJam::started);
        MinecraftForge.EVENT_BUS.addListener(TaczJam::tick);
    }

    private static void started(ServerStartedEvent e) {
        if ("keep".equalsIgnoreCase(NbConfig.settings.taczShotNetworkCheck)) return;
        try {
            Object v = Class.forName("com.tacz.guns.config.sync.SyncConfig").getField("SERVER_SHOOT_NETWORK_V").get(null);
            if (v instanceof net.minecraftforge.common.ForgeConfigSpec.BooleanValue b && b.get()) {
                b.set(false);
                Nightblock.LOG.info("Nightblock: TaCZ's ServerShootNetworkCheck turned off, so lag cannot jam guns (taczShotNetworkCheck)");
            }
        } catch (ReflectiveOperationException | LinkageError | IllegalStateException ex) {
            Nightblock.LOG.warn("Nightblock: could not turn off TaCZ's ServerShootNetworkCheck", ex);
        }
    }

    /** A player's game found their gun would not fire and drew it again (TaczUnstick): the log gets both sides of TaCZ's states. */
    static void stuck(ServerPlayer p, String client) {
        StringBuilder b = new StringBuilder();
        try {
            Object data = getData.invoke(fromLiving.invoke(null, p));
            long now = System.currentTimeMillis();
            Class<?> c = data.getClass();
            long since = base.getLong(data);
            long draw = c.getField("drawTimestamp").getLong(data);
            b.append("lastShot=").append(shoot.getLong(data)).append(" clock=").append(now - since)
                    .append(" drawAgo=").append(draw < 0 ? "never" : String.valueOf(now - draw))
                    .append(" reload=").append(c.getField("reloadStateType").get(data))
                    .append(" bolting=").append(c.getField("isBolting").getBoolean(data))
                    .append(" sprintT=").append(c.getField("sprintTimeS").getFloat(data))
                    .append(" sprinting=").append(p.isSprinting())
                    .append(" drawn=").append(c.getField("currentGunItem").get(data) != null);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            b.append("(could not read: ").append(ex).append(")");
        }
        Nightblock.LOG.info("Nightblock: {}'s gun would not fire, so their game fixed it. Their game: {}. Server: {}",
                p.getGameProfile().getName(), client, b);
    }

    private static void tick(TickEvent.PlayerTickEvent e) {
        if (broken || e.phase != TickEvent.Phase.START || !(e.player instanceof ServerPlayer p)) return;
        try {
            Object data = getData.invoke(fromLiving.invoke(null, p));
            if (data == null) return;
            long last = shoot.getLong(data);
            if (last < 0) return;
            long now = System.currentTimeMillis() - base.getLong(data);
            if (last > now + 1000) shoot.setLong(data, -1L);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            broken = true;
            Nightblock.LOG.warn("Nightblock: the TaCZ jam guard stopped", ex);
        }
    }
}
