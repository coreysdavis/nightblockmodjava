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
 * By reflection, like the rest of what Nightblock asks of TaCZ.
 */
final class TaczUnstick {
    private TaczUnstick() {}

    /**
     * TaCZ's "shot recorded" flag comes back within 50 ms of a shot; left down this long it is simply put back (ms).
     * Anything else: the trigger held (or pulled) for one of the gun's own shot intervals and SLACK more with nothing
     * fired, and the gun is drawn again; not again within AGAIN, and never while it is still being drawn.
     */
    private static final long FLAG = 100L, SLACK = 150L, MIN = 250L, AGAIN = 1200L;

    private static KeyMapping shootKey;
    private static Method fromLocal, draw, fromLiving, synReload, isReloading, synBolt, synDraw, synShootCd, synMelee, synSprint;
    private static Method getIGun, ammoCount, inBarrel, useInventory, invAmmo, overheated, fireMode;
    private static Method gunId, gunIndex, gunData, shootInterval, drawTime;
    private static Field dataField, shotAt, recorded, locked, lockedWhy, drawnAt;
    private static boolean broken;

    private static long pressAt = -1, shotAtPress = -1, lastFix = -1, flagDownAt = -1, flagShot = -1;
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
            if (pressed) {
                pressAt = now;
                shotAtPress = last;
            }
            if (pressAt < 0) return;
            if (last > shotAtPress) {
                // It fired: all is well.
                pressAt = -1;
                return;
            }
            Object mode = fireMode.invoke(g, gun);
            boolean auto = "AUTO".equals(String.valueOf(mode));
            if (auto && !down) {
                pressAt = -1;
                return;
            }
            Object index = ((java.util.Optional<?>) gunIndex.invoke(null, gunId.invoke(g, gun))).orElse(null);
            if (index == null) return;
            Object d = gunData.invoke(index);
            long wait = Math.max(MIN, (long) shootInterval.invoke(d, p, mode, gun) + SLACK);
            // A last shot "in the future" (a clock that jumped) holds the trigger for good: that one is stuck too.
            if (now - pressAt < wait || last <= now + 1000 && now - last < wait || lastFix >= 0 && now - lastFix < AGAIN) return;
            // Still being drawn (just switched to, or just drawn again): that is not stuck.
            long drawn = drawnAt.getLong(data);
            if (drawn >= 0 && now - drawn < (long) ((float) drawTime.invoke(d) * 1000F) + SLACK) return;
            String why = heldBack(p, g, gun);
            pressAt = -1;
            if (why != null) return;
            lastFix = now;
            String state = state(p, g, gun, data, auto);
            report("drew it again", state);
            draw.invoke(fromLocal.invoke(null, p), gun);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            broken = true;
            Nightblock.LOG.warn("Nightblock: the stuck-gun watch stopped", ex);
        }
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
