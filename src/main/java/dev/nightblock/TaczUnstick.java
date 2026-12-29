package dev.nightblock;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * A gun that will not fire is put away and drawn again by itself (0.140.0), on the player's own game.
 *
 * Players online still found a TaCZ gun "freezing" now and then: the trigger did nothing until they switched to another
 * item and back. TaczJam (0.106.0) answered one cause of that on the server; something else still sticks, and drawing
 * the gun again clears every one of TaCZ's states on both sides, so that is what happens here once the trigger has been
 * pulled for a while with rounds in the gun and nothing to hold it back (no reload, no bolt, no overheat, no sprint,
 * no knife on V).
 *
 * Each time, what TaCZ's states were is sent to the server, which writes them in its log with its own side of them,
 * so the cause can be found from a playtest.
 *
 * 0.175.0: one pull that fired nothing is not a stuck gun. TaCZ rightly ignores a pull made faster than the gun's fire
 * rate (or while it is drawn, or a knife swing), and redrawing on that put semi-automatics away in plain use. Now a gun
 * is stuck only after MISSES pulls in a row, each made once the gun was ready, fired nothing; or an automatic's trigger
 * held for HOLD with nothing fired. Any shot clears the count.
 *
 * By reflection, like the rest of what Nightblock asks of TaCZ.
 */
final class TaczUnstick {
    private TaczUnstick() {}

    /**
     * TaCZ's "shot recorded" flag comes back within 50 ms of a shot; left down this long it is simply put back (ms).
     * Anything else: the trigger held (or pulled) for one of the gun's own shot intervals and SLACK more with nothing
     * fired, and the gun is drawn again; not again within AGAIN, and never while it is still being drawn.
     */
    private static final long FLAG = 100L, SLACK = 150L, MIN = 250L, AGAIN = 3000L;
    /** Pulls in a row that fired nothing, all within WINDOW ms, before the gun counts as stuck. */
    private static final int MISSES = 3;
    private static final long WINDOW = 5000L;
    /** An automatic held this long (ms, or four of its shot intervals if longer) with nothing fired is stuck. */
    private static final long HOLD = 1000L;

    private static KeyMapping shootKey;
    private static Method fromLocal, draw, fromLiving, synReload, isReloading, synBolt, synDraw, synShootCd, synMelee, synSprint;
    private static Method getIGun, ammoCount, inBarrel, useInventory, invAmmo, overheated, fireMode;
    private static Method gunId, gunIndex, gunData, shootInterval, drawTime;
    private static Field dataField, shotAt, recorded, locked, lockedWhy, drawnAt;
    private static boolean broken;

    private static long pressAt = -1, shotAtPress = -1, lastFix = -1, flagDownAt = -1, flagShot = -1;
    private static long firstMissAt = -1, seenShot = -1;
    private static int misses;
    private static boolean wasDown;

    static void init() {
        if (!ModList.get().isLoaded("tacz")) return;
        try {
            shootKey = (KeyMapping) Class.forName("com.tacz.guns.client.input.ShootKey").getField("SHOOT_KEY").get(null);
            Class<?> cop = Class.forName("com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator");
            fromLocal = cop.getMethod("fromLocalPlayer", LocalPlayer.class);
            draw = cop.getMethod("draw", ItemStack.class);
            Class<?> op = Class.forName("com.tacz.guns.api.entity.IGunOperator");
            fromLiving = op.getMethod("fromLivingEntity", LivingEntity.class);
            synReload = op.getMethod("getSynReloadState");
            isReloading = Class.forName("com.tacz.guns.api.entity.ReloadState$StateType").getMethod("isReloading");
            synBolt = op.getMethod("getSynIsBolting");
            synDraw = op.getMethod("getSynDrawCoolDown");
            synShootCd = op.getMethod("getSynShootCoolDown");
            synMelee = op.getMethod("getSynMeleeCoolDown");
            synSprint = op.getMethod("getSynSprintTime");
            Class<?> iGun = Class.forName("com.tacz.guns.api.item.IGun");
            getIGun = iGun.getMethod("getIGunOrNull", ItemStack.class);
            ammoCount = iGun.getMethod("getCurrentAmmoCount", ItemStack.class);
            inBarrel = iGun.getMethod("hasBulletInBarrel", ItemStack.class);
            useInventory = iGun.getMethod("useInventoryAmmo", ItemStack.class);
            invAmmo = iGun.getMethod("hasInventoryAmmo", LivingEntity.class, ItemStack.class, boolean.class);
            overheated = iGun.getMethod("isOverheatLocked", ItemStack.class);
            fireMode = iGun.getMethod("getFireMode", ItemStack.class);
            gunId = iGun.getMethod("getGunId", ItemStack.class);
            gunIndex = Class.forName("com.tacz.guns.api.TimelessAPI").getMethod("getCommonGunIndex", net.minecraft.resources.ResourceLocation.class);
            gunData = Class.forName("com.tacz.guns.resource.index.CommonGunIndex").getMethod("getGunData");
            Class<?> gd = Class.forName("com.tacz.guns.resource.pojo.data.gun.GunData");
            shootInterval = gd.getMethod("getShootInterval", LivingEntity.class, Class.forName("com.tacz.guns.api.item.gun.FireMode"), ItemStack.class);
            drawTime = gd.getMethod("getDrawTime");
            Class<?> holder = Class.forName("com.tacz.guns.client.gameplay.LocalPlayerDataHolder");
            for (Field f : LocalPlayer.class.getDeclaredFields()) if (f.getType() == holder) dataField = f;
            if (dataField == null) throw new NoSuchFieldException("LocalPlayerDataHolder");
            dataField.setAccessible(true);
            shotAt = holder.getField("clientShootTimestamp");
            recorded = holder.getField("isShootRecorded");
            locked = holder.getField("clientStateLock");
            lockedWhy = holder.getField("lockedCondition");
            drawnAt = holder.getField("clientDrawTimestamp");
        } catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
            Nightblock.LOG.warn("Nightblock: this TaCZ keeps its trigger differently; stuck guns are not redrawn", e);
            return;
        }
        MinecraftForge.EVENT_BUS.addListener(TaczUnstick::tick);
    }

    private static void tick(TickEvent.ClientTickEvent e) {
        if (broken || e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        try {
            boolean down = shootKey.isDown();
            boolean pressed = down && !wasDown;
            wasDown = down;
            if (p == null || mc.screen != null || p.isSpectator() || !p.isAlive()) {
                pressAt = -1;
                return;
            }
            ItemStack gun = p.getMainHandItem();
            Object g = getIGun.invoke(null, gun);
            if (g == null) {
                pressAt = -1;
                flagDownAt = -1;
                return;
            }
            Object data = dataField.get(p);
            long last = shotAt.getLong(data), now = System.currentTimeMillis();
            // TaCZ's own flag left down after a shot: put back at once, nothing to draw.
            // (Down for each shot of an automatic for a moment: only down that long for one and the same shot counts.)
            if (!recorded.getBoolean(data)) {
                if (flagDownAt < 0 || last != flagShot) {
                    flagDownAt = now;
                    flagShot = last;
                }
                else if (now - flagDownAt >= FLAG) {
                    String state = state(p, g, gun, data, "AUTO".equals(String.valueOf(fireMode.invoke(g, gun))));
                    recorded.setBoolean(data, true);
                    flagDownAt = -1;
                    report("put TaCZ's shot flag back", state);
                }
            } else flagDownAt = -1;
            if (last != seenShot) {
                // Any shot at all: the gun works.
                seenShot = last;
                misses = 0;
                firstMissAt = -1;
            }
            Object mode = fireMode.invoke(g, gun);
            boolean auto = "AUTO".equals(String.valueOf(mode));
            Object index = ((java.util.Optional<?>) gunIndex.invoke(null, gunId.invoke(g, gun))).orElse(null);
            if (index == null) return;
            Object d = gunData.invoke(index);
            long interval = (long) shootInterval.invoke(d, p, mode, gun);
            long wait = Math.max(MIN, interval + SLACK);
            long drawn = drawnAt.getLong(data);
            boolean drawing = drawn >= 0 && now - drawn < (long) ((float) drawTime.invoke(d) * 1000F) + SLACK;
            if (pressed) {
                // A pull before the gun is ready again (faster than its fire rate, a clock that jumped ahead, still
                // being drawn) is rightly ignored by TaCZ: it is not watched.
                boolean ready = !drawing && (last > now + 1000 || now - last >= interval + SLACK);
                // The pull before, still waiting and nothing fired since: a miss (pulls quicker than `wait` apart).
                if (ready && pressAt >= 0 && last == shotAtPress && heldBack(p, g, gun) == null && miss(now)) {
                    pressAt = -1;
                    fix(p, g, gun, data, auto, now);
                    return;
                }
                pressAt = ready ? now : -1;
                shotAtPress = last;
            }
            if (pressAt < 0) return;
            if (last > shotAtPress) {
                pressAt = -1;
                return;
            }
            if (drawing) {
                pressAt = -1;
                return;
            }
            boolean holding = auto && down;
            if (holding) {
                // An automatic held: stuck only once held a good while with nothing fired.
                if (now - pressAt < Math.max(HOLD, interval * 4)) return;
            } else {
                if (now - pressAt < wait) return;
                // One pull that fired nothing: counted, not acted on alone.
                pressAt = -1;
                if (heldBack(p, g, gun) != null || !miss(now)) return;
            }
            pressAt = -1;
            fix(p, g, gun, data, auto, now);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            broken = true;
            Nightblock.LOG.warn("Nightblock: the stuck-gun watch stopped", ex);
        }
    }

    /** Counts one pull that fired nothing; true once there have been MISSES of them within WINDOW. */
    private static boolean miss(long now) {
        if (firstMissAt < 0 || now - firstMissAt > WINDOW) {
            firstMissAt = now;
            misses = 0;
        }
        return ++misses >= MISSES;
    }

    /** Draws the gun again, unless it was just done or something rightly holds the gun back. */
    private static void fix(LocalPlayer p, Object g, ItemStack gun, Object data, boolean auto, long now) throws ReflectiveOperationException {
        misses = 0;
        firstMissAt = -1;
        if (lastFix >= 0 && now - lastFix < AGAIN || heldBack(p, g, gun) != null) return;
        lastFix = now;
        report("drew it again", state(p, g, gun, data, auto));
        draw.invoke(fromLocal.invoke(null, p), gun);
    }

    private static void report(String what, String state) {
        Nightblock.LOG.info("Nightblock: the gun in hand would not fire; {} ({})", what, state);
        Net.CHANNEL.sendToServer(new Net.GunStuck(what + ": " + state));
    }

    /** Why the gun is right not to fire just now, or null when nothing should be holding it back. */
    private static String heldBack(LocalPlayer p, Object g, ItemStack gun) throws ReflectiveOperationException {
        if (MeleeClient.quick()) return "knife";
        if (p.isSprinting()) return "sprint";
        if ((boolean) overheated.invoke(g, gun)) return "overheat";
        boolean barrel = (boolean) inBarrel.invoke(g, gun);
        boolean rounds = (boolean) useInventory.invoke(g, gun)
                ? barrel || (boolean) invAmmo.invoke(g, p, gun, true)
                : barrel || (int) ammoCount.invoke(g, gun) > 0;
        if (!rounds) return "empty";
        Object op = fromLiving.invoke(null, p);
        Object reload = synReload.invoke(op);
        Object type = reload.getClass().getMethod("getStateType").invoke(reload);
        if ((boolean) isReloading.invoke(type)) return "reload";
        if ((boolean) synBolt.invoke(op)) return "bolt";
        return null;
    }

    private static String state(LocalPlayer p, Object g, ItemStack gun, Object data, boolean auto) throws ReflectiveOperationException {
        Object op = fromLiving.invoke(null, p);
        String s = (auto ? "auto" : "single") + " " + gun.getItem() + " ammo=" + ammoCount.invoke(g, gun)
                + " recorded=" + recorded.getBoolean(data) + " lock=" + locked.getBoolean(data) + (lockedWhy.get(data) != null ? "+cond" : "")
                + " drawCd=" + synDraw.invoke(op) + " shootCd=" + synShootCd.invoke(op) + " meleeCd=" + synMelee.invoke(op)
                + " sprintT=" + synSprint.invoke(op);
        return s.length() > 380 ? s.substring(0, 380) : s;
    }
}
