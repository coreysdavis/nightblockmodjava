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
import net.minecraft.world.item.Items;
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
    private final Deque<String> nights;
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

    private BenchRun(ServerPlayer p, String loadout, Deque<String> nights) {
        this.p = p;
        this.loadout = loadout;
        this.nights = nights;
        this.stand = p.blockPosition();
        this.assistWas = Profiles.get(p).assist;
        this.devourWas = NbConfig.settings.devour;
    }

    /**
     * Called reflectively from Commands. loadout: max (an HK416), max:<weapon id>, starter (the M1911, nothing else),
     * wonder:<id>, or bare:<weapon id|bow|crossbow> (that alone: no level, perks or Sentries). nights: "1,10,15", and
     * "lineN" for N monsters standing in a row in front of the player, to see how many one arrow goes through.
     */
    public static String start(MinecraftServer server, String loadout, String list) {
        if (current != null) return "A bench run is already going.";
        if (server.getPlayerList().getPlayers().isEmpty()) return "Nobody to test with.";
        Deque<String> nights = new ArrayDeque<>();
        for (String s : list.split(",")) {
            String t = s.trim();
            if (!t.startsWith("line") && !t.startsWith("boss:")) Integer.parseInt(t);   // "boss:Juggernaut:10": that boss as on night 10      // a night, or "line5": five monsters in a row (Archery's piercing)
            nights.add(t);
        }
        BenchRun b = new BenchRun(server.getPlayerList().getPlayers().get(0), loadout, nights);
        String err = b.equip();
        if (err != null) return err;
        Profiles.get(b.p).assist = 0;   // the hidden handicap stays out of the numbers
        NbConfig.settings.devour = false; // the Coil would reset the loadout
        current = b;
        MinecraftForge.EVENT_BUS.register(b);
        b.write("== " + loadout + " | nights " + list + " | max health " + b.p.getMaxHealth() + " | perks " + b.run().perks
                + " | sentries " + b.sentries.size() + " | gun " + Weapons.displayName(b.p.getMainHandItem()) + " level " + Weapons.tier(b.p.getMainHandItem()));
        if (ToolAmp.kind(b.p.getMainHandItem()) != null) b.write("Amplifier says: " + ToolAmp.hint(b.p, b.p.getMainHandItem()));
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
        } else if (loadout.startsWith("bare:")) {
            // bare:<what>@<level>: a bow or crossbow at that level of the Amplifier for tools, a gun at that weapon level.
            String what = loadout.substring(5);
            int lvl = 0;
            if (what.contains("@")) {
                lvl = Integer.parseInt(what.substring(what.indexOf('@') + 1));
                what = what.substring(0, what.indexOf('@'));
            }
            gun = switch (what) {
                case "bow" -> new ItemStack(Items.BOW);
                case "crossbow" -> new ItemStack(Items.CROSSBOW);
                case "eclipse_bow" -> new ItemStack(EclipseBows.BOW.get());
                case "eclipse_crossbow" -> new ItemStack(EclipseBows.CROSSBOW.get());
                default -> Weapons.create(Weapons.byId(what));
            };
            if (lvl > 0 && ToolAmp.kind(gun) != null && Weapons.of(gun) == null) {
                java.util.Map<net.minecraft.world.item.enchantment.Enchantment, Integer> m = new java.util.LinkedHashMap<>();
                for (int i = 1; i <= lvl; i++) m.putAll(ToolAmp.gives(ToolAmp.kind(gun), i, false));
                net.minecraft.world.item.enchantment.EnchantmentHelper.setEnchantments(m, gun);
                gun.getOrCreateTag().putInt(ToolAmp.TAG, lvl);
            } else if (lvl > 0) {
                gun.getOrCreateTag().putInt(Weapons.TAG_TIER, lvl);
                Weapons.name(gun);
            }
        } else {
            gun = Weapons.create(Weapons.byId(loadout.equals("starter") ? "m1911" : loadout.startsWith("max:") ? loadout.substring(4) : "hk416"));
        }
        if (gun.isEmpty()) return "Could not make the gun (is TaCZ here?).";
        boolean max = !loadout.equals("starter") && !loadout.startsWith("bare:");
        if (max) {
            gun.getOrCreateTag().putInt(Weapons.TAG_TIER, NbConfig.settings.weaponTierCosts.length);
            Weapons.name(gun);
            rp.perks.addAll(List.of("vigor", "ironskin", "deadeye", "swift", "scavenger"));
        }
        Weapons.refill(gun);
        p.getInventory().setItem(0, gun);
        arrows();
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
            Weapons.refill(p.getMainHandItem());   // a player keeps buying ammo
            arrows();
        }
        if (line != 0) {
            lineTick(level);
            return;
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
            String next = nights.poll();
            if (next == null) {
                finish();
                return;
            }
            if (next.startsWith("boss:")) {
                String[] b = next.split(":");
                bossStart(level, gs, b[1].replace('_', ' '), b.length > 2 ? Integer.parseInt(b[2]) : 5);
                return;
            }
            if (next.startsWith("line")) {
                String spec = next.substring(4);
                double far = 10;
                if (spec.contains("d")) {
                    far = Double.parseDouble(spec.substring(spec.indexOf('d') + 1));
                    spec = spec.substring(0, spec.indexOf('d'));
                }
                String[] nh = spec.split("x");
                lineStart(level, Integer.parseInt(nh[0]), nh.length > 1 ? Float.parseFloat(nh[1]) : 60F, far);
                return;
            }
            int n = Integer.parseInt(next);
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
            ttk.clear();
            bossTtk.clear();
            firstHit.clear();
            struck.clear();
            arrowDamage.clear();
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
        write("        " + kills());
    }

    // ------------------------------------------------------------ Archery (0.189.0): time to kill, and arrows through monsters

    /** Game time a monster was first hurt by the player; seconds from then to its death, for plain monsters and bosses. */
    private final java.util.Map<java.util.UUID, Long> firstHit = new java.util.HashMap<>();
    private final java.util.Map<java.util.UUID, Float> firstHealth = new java.util.HashMap<>();
    private final List<double[]> ttk = new ArrayList<>(), bossTtk = new ArrayList<>();
    /** For each arrow, the monsters it hurt. */
    private final java.util.Map<Integer, java.util.Set<Integer>> struck = new java.util.HashMap<>();
    private final List<Float> arrowDamage = new ArrayList<>();
    private int line, lineStart;
    private final List<Mob> lineMobs = new ArrayList<>();

    /** A bow or crossbow's arrows are kept topped up, as a gun's rounds are. */
    private void arrows() {
        ItemStack held = p.getInventory().getItem(0);
        if (!(held.getItem() instanceof net.minecraft.world.item.ProjectileWeaponItem)) return;
        ItemStack a = p.getInventory().getItem(1);
        if (a.isEmpty() || a.is(Items.ARROW)) p.getInventory().setItem(1, new ItemStack(Items.ARROW, 64));
    }

    private static String avg(List<double[]> l) {
        if (l.isEmpty()) return "none";
        double t = 0, hp = 0;
        for (double[] d : l) {
            t += d[0];
            hp += d[1];
        }
        return String.format(Locale.ROOT, "%d, %.2f s each for %.0f health (%.0f a second)", l.size(), t / l.size(), hp / l.size(), t <= 0 ? 0 : hp / t);
    }

    private String kills() {
        int[] through = new int[8];
        for (java.util.Set<Integer> v : struck.values()) through[Math.min(7, v.size())]++;
        StringBuilder b = new StringBuilder("kills " + avg(ttk) + " | bosses " + avg(bossTtk));
        if (!struck.isEmpty()) {
            b.append(" | arrows that hurt 1/2/3/4+ monsters: ").append(through[1]).append('/').append(through[2]).append('/').append(through[3]).append('/')
                    .append(through[4] + through[5] + through[6] + through[7]);
            double d = 0;
            for (float f : arrowDamage) d += f;
            b.append(String.format(Locale.ROOT, " | %.1f a hit before armour", arrowDamage.isEmpty() ? 0 : d / arrowDamage.size()));
        }
        return b.toString();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onHurtArrow(net.minecraftforge.event.entity.living.LivingHurtEvent e) {
        if (e.getEntity() == p || !(e.getEntity() instanceof Mob m) || e.isCanceled() || e.getSource().getEntity() != p) return;
        firstHit.putIfAbsent(m.getUUID(), (long) tick);
        firstHealth.putIfAbsent(m.getUUID(), m.getHealth());
        if (e.getSource().getDirectEntity() instanceof net.minecraft.world.entity.projectile.AbstractArrow a) {
            struck.computeIfAbsent(a.getId(), k -> new java.util.HashSet<>()).add(m.getId());
            arrowDamage.add(e.getAmount());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onKill(net.minecraftforge.event.entity.living.LivingDeathEvent e) {
        if (e.isCanceled() || !(e.getEntity() instanceof Mob m) || e.getSource().getEntity() != p) return;
        Long t0 = firstHit.remove(m.getUUID());
        Float hp = firstHealth.remove(m.getUUID());
        if (t0 == null) return;
        double[] row = {(tick - t0) / 20.0 + 0.05, hp == null ? m.getMaxHealth() : hp};   // + half a tick: the killing hit's own
        (m.getPersistentData().getBoolean(Game.BOSS) || m instanceof Guardians.Guardian ? bossTtk : ttk).add(row);
    }

    /** lineN, lineNxH or lineNxHdD: N husks (zombies that do not burn by day) that do not move, one behind another, 10 (or D) blocks east of the player, each with 60 (or H) health. */
    private void lineStart(ServerLevel level, int n, float health, double far) {
        ttk.clear();
        bossTtk.clear();
        firstHit.clear();
        struck.clear();
        arrowDamage.clear();
        p.teleportTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5);
        morning(level);
        for (int i = 0; i < n; i++) {
            net.minecraft.world.entity.monster.Zombie z = net.minecraft.world.entity.EntityType.HUSK.create(level);
            if (z == null) continue;
            z.moveTo(stand.getX() + 0.5 + far + i * 0.9, stand.getY(), stand.getZ() + 0.5, 90, 0);
            z.setNoAi(true);
            z.setSilent(true);
            z.setPersistenceRequired();
            java.util.Objects.requireNonNull(z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)).setBaseValue(health);
            z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);
            z.setHealth(health);
            level.addFreshEntity(z);
            lineMobs.add(z);
        }
        line = n;
        lineStart = tick;
        write("line of " + n + " husks (" + health + " health, no armour) " + far + " blocks east");
    }

    /** boss:Name:N: that boss alone, spawned as the game spawns one on night N, coming for the player (kept healed). */
    private void bossStart(ServerLevel level, GameState gs, String name, int n) {
        ttk.clear();
        bossTtk.clear();
        firstHit.clear();
        struck.clear();
        arrowDamage.clear();
        morning(level);
        gs.round = n - 1;
        NbConfig.MobEntry e = Game.entryByName(name);
        int before = Game.waveMobs(level).size();
        if (e == null || !Game.spawnEntry(level, gs, List.of(p), e, true)) {
            write("  could not spawn " + name);
            pause = 20;
            return;
        }
        for (Mob m : Game.waveMobs(level)) if (m.getPersistentData().getBoolean(Game.BOSS)) lineMobs.add(m);
        line = -1;
        lineStart = tick;
        write(String.format(Locale.ROOT, "%s as on night %d (%d spawned, %.0f health)", name, n, Game.waveMobs(level).size() - before,
                lineMobs.isEmpty() ? 0F : lineMobs.get(0).getMaxHealth()));
    }

    private void morning(ServerLevel level) {
        long t = level.getDayTime();
        level.setDayTime(t - (t % 24000L) + 1000);
    }

    private void lineTick(ServerLevel level) {
        if (line < 0) {
            p.setHealth(p.getMaxHealth());
            run().downed = false;
        }
        lineMobs.removeIf(m -> !m.isAlive());
        if (!lineMobs.isEmpty() && tick - lineStart < 20 * 90) return;
        for (Mob m : lineMobs) m.discard();
        lineMobs.clear();
        write(String.format(Locale.ROOT, "  %s: %.1f s | %s", line < 0 ? "boss" : "line of " + line, (tick - lineStart) / 20.0, kills()));
        line = 0;
        pause = 60;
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
