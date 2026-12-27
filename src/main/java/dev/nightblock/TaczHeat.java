package dev.nightblock;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Hot guns cool down in your pockets too (0.117.0).
 *
 * TaCZ's heat (the Minigun's, and any gun pack's that has it) only cools on the gun in the main hand: TaCZ ticks the
 * held item alone, so a Minigun put away hot, or locked by an overheat, came back out just as hot however long it had
 * been away. Here every other gun in a player's pockets cools as TaCZ would cool it in hand: after the gun's cooling
 * delay (its overheat time, when it is locked) from when it was put away, and faster the longer it rests, by TaCZ's own
 * sums; an overheat lock lifts once it is cold. The gun in hand is left to TaCZ.
 *
 * By reflection, like the rest of what Nightblock asks of TaCZ.
 */
final class TaczHeat {
    private TaczHeat() {}

    /** On a put-away hot gun: when it was put away, and when it was last cooled (ms). */
    private static final String AWAY = "nb_heat_away", LAST = "nb_heat_last";
    private static final int EVERY = 10;

    private static Method getIGun, getGunId, hasHeat, getHeat, setHeat, isLocked, setLocked, gunIndex, gunData, heatData;
    private static Method coolingDelay, overheatTime, coolingMult;
    private static boolean broken;

    static void init() {
        if (!ModList.get().isLoaded("tacz")) return;
        try {
            Class<?> iGun = Class.forName("com.tacz.guns.api.item.IGun");
            getIGun = iGun.getMethod("getIGunOrNull", ItemStack.class);
            getGunId = iGun.getMethod("getGunId", ItemStack.class);
            hasHeat = iGun.getMethod("hasHeatData", ItemStack.class);
            getHeat = iGun.getMethod("getHeatAmount", ItemStack.class);
            setHeat = iGun.getMethod("setHeatAmount", ItemStack.class, float.class);
            isLocked = iGun.getMethod("isOverheatLocked", ItemStack.class);
            setLocked = iGun.getMethod("setOverheatLocked", ItemStack.class, boolean.class);
            gunIndex = Class.forName("com.tacz.guns.api.TimelessAPI").getMethod("getCommonGunIndex", ResourceLocation.class);
            gunData = Class.forName("com.tacz.guns.resource.index.CommonGunIndex").getMethod("getGunData");
            heatData = Class.forName("com.tacz.guns.resource.pojo.data.gun.GunData").getMethod("getHeatData");
            Class<?> hd = Class.forName("com.tacz.guns.resource.pojo.data.gun.GunHeatData");
            coolingDelay = hd.getMethod("getCoolingDelay");
            overheatTime = hd.getMethod("getOverHeatTime");
            coolingMult = hd.getMethod("getCoolingMultiplier");
        } catch (ReflectiveOperationException | LinkageError e) {
            Nightblock.LOG.warn("Nightblock: this TaCZ keeps heat differently; put-away guns will not cool", e);
            return;
        }
        MinecraftForge.EVENT_BUS.addListener(TaczHeat::tick);
    }

    private static void tick(TickEvent.PlayerTickEvent e) {
        if (broken || e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % EVERY != 0) return;
        try {
            long now = System.currentTimeMillis();
            var inv = p.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack st = inv.getItem(i);
                if (st.isEmpty() || !st.hasTag()) continue;
                if (i == inv.selected && i != Gear.SLOT) {
                    // In hand: TaCZ's to cool. Forget when it was put away.
                    if (st.getTag().contains(AWAY)) {
                        st.getTag().remove(AWAY);
                        st.getTag().remove(LAST);
                    }
                    continue;
                }
                cool(st, now);
            }
        } catch (ReflectiveOperationException | RuntimeException ex) {
            broken = true;
            Nightblock.LOG.warn("Nightblock: cooling put-away guns stopped", ex);
        }
    }

    private static void cool(ItemStack st, long now) throws ReflectiveOperationException {
        Object g = getIGun.invoke(null, st);
        if (g == null || !Boolean.TRUE.equals(hasHeat.invoke(g, st))) return;
        float heat = (Float) getHeat.invoke(g, st);
        boolean locked = Boolean.TRUE.equals(isLocked.invoke(g, st));
        CompoundTag tag = st.getTag();
        if (heat <= 0 && !locked) {
            if (tag.contains(AWAY)) {
                tag.remove(AWAY);
                tag.remove(LAST);
            }
            return;
        }
        if (!tag.contains(AWAY)) {
            tag.putLong(AWAY, now);
            tag.putLong(LAST, now);
            return;
        }
        Object index = ((Optional<?>) gunIndex.invoke(null, getGunId.invoke(g, st))).orElse(null);
        Object hd = index == null ? null : heatData.invoke(gunData.invoke(index));
        if (hd == null) return;
        long wait = locked ? (Long) overheatTime.invoke(hd) : (Long) coolingDelay.invoke(hd);
        long last = tag.getLong(LAST);
        tag.putLong(LAST, now);
        if (now - tag.getLong(AWAY) < wait) return;
        // As TaCZ does in hand: every 50 ms past the wait it takes off (time since it stopped) / 10000 x the gun's
        // coolingMultiplier, so it cools faster the longer it rests. Put away counts as stopped.
        long from = Math.max(last, tag.getLong(AWAY) + wait);
        float rest = (now - tag.getLong(AWAY)) / 10000F;
        heat -= (now - from) / 50F * rest * (Float) coolingMult.invoke(hd);
        if (heat <= 0) {
            heat = 0;
            if (locked) setLocked.invoke(g, st, false);
            tag.remove(AWAY);
            tag.remove(LAST);
        }
        setHeat.invoke(g, st, heat);
    }
}
