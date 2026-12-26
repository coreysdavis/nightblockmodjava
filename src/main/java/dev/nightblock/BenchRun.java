package dev.nightblock;

import dev.nightblock.GameState.RunPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * DEV ONLY (excluded from the release jar): measures real nights with a real loadout. The first player gets the loadout
 * (a gun at an Amplifier level, perks, fully upgraded Sentries), and the test client (ClientDriver "autofire") aims at
 * the nearest monster it can see and fires the real gun through TaCZ. Each night of the list is started in turn and
 * measured: how long it takes, damage the player took, the hits that would have downed them (healed instead, so the run
 * goes on), and who did the killing. Started by /nb debug bench; the report is config/nightblock/bench-report.txt.
 */
public final class BenchRun {
    private static BenchRun current;

    private final String loadout;
    private final Deque<Integer> nights;
    private final ServerPlayer p;
    private final BlockPos stand;
    private final int assistWas;
    private final boolean devourWas;
    private final List<Mob> sentries = new ArrayList<>();

    private int night, tick, pause = 60;
    private boolean running, seenActive;
    private long start;
    private double taken, byGun, bySentry, byOther, peakAlive, aliveSum;
    private int hits, downs, aliveSamples;
    /** Second Winds given at each nightfall, so a down is counted (and got up from) instead of ending the run. */
    private static final int REVIVES = 999;

    private BenchRun(ServerPlayer p, String loadout, Deque<Integer> nights) {
        this.p = p;
        this.loadout = loadout;
        this.nights = nights;
        this.stand = p.blockPosition();
        this.assistWas = Profiles.get(p).assist;
        this.devourWas = NbConfig.settings.devour;
    }

    /** Called reflectively from Commands. loadout: max (an HK416), max:<weapon id>, starter (the M1911, nothing else), or wonder:<id>. nights: "1,10,15". */
    public static String start(MinecraftServer server, String loadout, String list) {
        if (current != null) return "A bench run is already going.";
        if (server.getPlayerList().getPlayers().isEmpty()) return "Nobody to test with.";
        Deque<Integer> nights = new ArrayDeque<>();
        for (String s : list.split(",")) nights.add(Integer.parseInt(s.trim()));
        BenchRun b = new BenchRun(server.getPlayerList().getPlayers().get(0), loadout, nights);
        String err = b.equip();
        if (err != null) return err;
        Profiles.get(b.p).assist = 0;   // the hidden handicap stays out of the numbers
        NbConfig.settings.devour = false; // the Coil would reset the loadout
        current = b;
        MinecraftForge.EVENT_BUS.register(b);
        b.write("== " + loadout + " | nights " + list + " | max health " + b.p.getMaxHealth() + " | perks " + b.run().perks
                + " | sentries " + b.sentries.size() + " | gun " + Weapons.displayName(b.p.getMainHandItem()) + " level " + Weapons.tier(b.p.getMainHandItem()));
        b.write("night | boss | monsters | seconds | peak alive | avg alive | damage taken | hits | downs | by gun | by sentries | by other");
        return "Bench started: " + loadout + ", nights " + list + ". Turn on autofire in the client.";
    }

    private RunPlayer run() {
        return GameState.get(p.server).players.computeIfAbsent(p.getUUID(), k -> new RunPlayer());
    }

    private String equip() {
        // "max/rtl": the Sentries' kinds, one letter each (r Rattler, t Thumper, l Lobber). Plain: three Rattlers.
        String kinds = "rrr";
        String loadout = this.loadout;
        int slash = loadout.indexOf('/');
        if (slash >= 0) {
            kinds = (loadout.substring(slash + 1) + "rrr").substring(0, 3);
            loadout = loadout.substring(0, slash);
        }
        ServerLevel level = p.serverLevel();
        GameState gs = GameState.get(level);
        p.getInventory().clearContent();
        RunPlayer rp = run();
        rp.perks.clear();
        ItemStack gun;
        if (loadout.startsWith("wonder:")) {
            NbConfig.WonderDef w = Wonders.byId(loadout.substring(7));
            if (w == null) return "No such Eclipse weapon.";
            gun = Wonders.make(w);
        } else {
            gun = Weapons.create(Weapons.byId(loadout.equals("starter") ? "m1911" : loadout.startsWith("max:") ? loadout.substring(4) : "hk416"));
        }
        if (gun.isEmpty()) return "Could not make the gun (is TaCZ here?).";
        boolean max = !loadout.equals("starter");
        if (max) {
            gun.getOrCreateTag().putInt(Weapons.TAG_TIER, NbConfig.settings.weaponTierCosts.length);
            Weapons.name(gun);
            rp.perks.addAll(List.of("vigor", "ironskin", "deadeye", "swift", "scavenger"));
        }
        Weapons.refill(gun);
        p.getInventory().setItem(0, gun);
        p.getInventory().selected = 0;
        Game.applyAttributes(p, gs);
        p.setHealth(p.getMaxHealth());
        for (Mob m : level.getEntities(ModMobs.SENTRY.get(), e -> true)) m.discard();
        if (max) {
            int[][] at = {{3, 0}, {-2, 2}, {-2, -3}};
            for (int si = 0; si < at.length; si++) {
                int[] o = at[si];
                ModMobs.Sentry s = ModMobs.SENTRY.get().create(level);
                if (s == null) continue;
                CompoundTag t = new CompoundTag();
                s.addAdditionalSaveData(t);
                t.putIntArray("NbLevels", new int[]{NbConfig.settings.sentryUpgradeCosts.size(), NbConfig.settings.sentryUpgradeCosts.size(),
                        NbConfig.settings.sentryUpgradeCosts.size(), NbConfig.settings.sentryUpgradeCosts.size(), NbConfig.settings.sentryHeavyCosts.size(), NbConfig.settings.sentryPlatingCosts.size()});
                t.putUUID("NbOwner", p.getUUID());
                t.putInt("NbKind", "rtl".indexOf(kinds.charAt(si)) < 0 ? 0 : "rtl".indexOf(kinds.charAt(si)));
                t.remove("NbAmmo");
                t.putInt("NbAmmo", 0);
                s.readAdditionalSaveData(t);
                s.setAmmo(s.maxAmmo());
                s.moveTo(stand.getX() + o[0] + 0.5, stand.getY(), stand.getZ() + o[1] + 0.5, 0, 0);
                s.finalizeSpawn(level, level.getCurrentDifficultyAt(s.blockPosition()), MobSpawnType.COMMAND, null, null);
                level.addFreshEntity(s);
                sentries.add(s);
            }
        }
        return null;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        tick++;
        ServerLevel level = p.serverLevel();
        GameState gs = GameState.get(level);
        if (tick % 100 == 0) {
            p.getFoodData().setFoodLevel(20);
            Weapons.refill(p.getMainHandItem());   // a player keeps buying ammo
        }
        if (!running) {
            if (gs.roundActive) {
                // a night left over (or not yet over): let it end before the next is measured
                gs.toSpawn = 0;
                gs.bossToSpawn = 0;
                for (Mob m : Game.waveMobs(level)) m.discard();
                pause = Math.max(pause, 40);
                return;
            }
            if (--pause > 0) return;
            Integer n = nights.poll();
            if (n == null) {
                finish();
                return;
            }
            night = n;
            gs.toSpawn = 0;
            gs.bossToSpawn = 0;
            for (Mob m : Game.waveMobs(level)) m.discard();
            gs.round = n - 1;
            gs.setDirty();
            p.teleportTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5);
            p.setHealth(p.getMaxHealth());
            run().selfRevives = REVIVES;
            run().downed = false;
            for (Mob s : sentries) {
                if (s instanceof ModMobs.Sentry st && s.isAlive()) {
                    st.setAmmo(st.maxAmmo());
                    s.setHealth(s.getMaxHealth());
                }
            }
            long t = level.getDayTime();
            level.setDayTime(t - (t % 24000L) + NbConfig.settings.nightStartTime);
            taken = byGun = bySentry = byOther = peakAlive = aliveSum = 0;
            hits = downs = aliveSamples = 0;
            seenActive = false;
            running = true;
            start = tick;
            return;
        }
        if (gs.roundActive) {
            seenActive = true;
            if (tick % 20 == 0) {
                int alive = Game.waveMobs(level).size();
                peakAlive = Math.max(peakAlive, alive);
                aliveSum += alive;
                aliveSamples++;
            }
            if (tick - start > 20 * 900) {
                endNight(gs, "not done after 15 minutes");
                gs.toSpawn = 0;
                gs.bossToSpawn = 0;
                for (Mob m : Game.waveMobs(level)) m.discard();
            }
            return;
        }
        if (seenActive) endNight(gs, "");
        else if (tick - start > 400) endNight(gs, "the night never started");
    }

    private void endNight(GameState gs, String note) {
        running = false;
        downs = REVIVES - run().selfRevives;
        run().selfRevives = 0;
        pause = 100;
        boolean boss = NbConfig.settings.bossEvery > 0 && night % NbConfig.settings.bossEvery == 0;
        write(String.format(Locale.ROOT, "%5d | %4s | %8d | %7.0f | %10.0f | %9.1f | %12.0f | %4d | %5d | %6.0f | %11.0f | %8.0f %s",
                night, boss ? "yes" : "", gs.roundTotal, (tick - start) / 20.0, peakAlive, aliveSamples == 0 ? 0 : aliveSum / aliveSamples,
                taken, hits, downs, byGun, bySentry, byOther, note));
    }

    /** What the player takes, after armour and perks; a hit that would down them is counted, and healed instead. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDamage(LivingDamageEvent e) {
        if (!running) return;
        if (e.getEntity() == p) {
            if (e.isCanceled() || e.getAmount() <= 0) return;
            taken += e.getAmount();
            hits++;
            return;
        }
        if (!(e.getEntity() instanceof Mob) || e.isCanceled()) return;
        Entity by = e.getSource().getEntity();
        double dealt = Math.min(e.getAmount(), e.getEntity().getHealth());
        // A Sentry's shot counts as its owner's attack: told apart while it lands.
        if (ModMobs.Sentry.firing || by instanceof ModMobs.Sentry) bySentry += dealt;
        else if (by == p) byGun += dealt;
        else if (by instanceof ModMobs.Sentry) bySentry += dealt;
        else byOther += dealt;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onDeath(net.minecraftforge.event.entity.living.LivingDeathEvent e) {
        if (running && e.getEntity() == p) {
            Entity by = e.getSource().getEntity();
            write("  down on night " + night + ": " + e.getSource().getMsgId() + (by == null ? "" : " by " + by.getName().getString()));
        }
    }

    private void finish() {
        Profiles.get(p).assist = assistWas;
        NbConfig.settings.devour = devourWas;
        for (Mob s : sentries) s.discard();
        MinecraftForge.EVENT_BUS.unregister(this);
        current = null;
        write("== done");
    }

    private void write(String line) {
        Nightblock.LOG.info("BENCH {}", line);
        try {
            Files.writeString(NbConfig.dir().resolve("bench-report.txt"), line + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Exception ex) {
            Nightblock.LOG.error("bench report", ex);
        }
    }
}
