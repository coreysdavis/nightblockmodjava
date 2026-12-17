package dev.nightblock;

import dev.nightblock.NbConfig.IslandDef;
import dev.nightblock.NbConfig.WeaponDef;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Which islands a run gets and what is on them. islands.json holds more island designs than one run shows: each
 * design names a pool, settings.json "islandPicks" says how many of each pool come, and "islandNights" when. With
 * "shuffleIslands" the gun boards and machines are dealt out afresh as well: cheap guns still come first.
 * Everything follows from the world's seed and the run number, so a run keeps its plan across restarts.
 */
final class IslandPlan {
    /** This run's pool islands, in the order they arrive. */
    final List<IslandDef> order = new ArrayList<>();
    private final Map<String, List<String>> guns = new HashMap<>(), machines = new HashMap<>();
    private final List<Integer> nights;

    private static IslandPlan cached;
    private static long cachedSeed;
    private static int cachedRun = Integer.MIN_VALUE, cachedConfig;

    static IslandPlan of(long worldSeed, int run) {
        int config = System.identityHashCode(NbConfig.islands) * 31 + System.identityHashCode(NbConfig.settings);
        if (cached == null || cachedSeed != worldSeed || cachedRun != run || cachedConfig != config) {
            cached = new IslandPlan(new Random(worldSeed * 31 + run * 0x9E3779B97F4A7C15L));
            cachedSeed = worldSeed;
            cachedRun = run;
            cachedConfig = config;
        }
        return cached;
    }

    /** The plan of the run being played, once anything has asked for it. */
    static IslandPlan current() {
        return cached;
    }

    /** A design with no pool always comes, on its own "afterNight", with exactly what its entry lists. */
    static boolean pooled(IslandDef d) {
        return d != null && d.pool != null && !d.pool.isEmpty();
    }

    private IslandPlan(Random rng) {
        NbConfig.Settings s = NbConfig.settings;
        nights = s.islandNights == null ? new ArrayList<>() : s.islandNights;

        // 1. Which designs come: so many from each pool.
        LinkedHashMap<String, List<IslandDef>> pools = new LinkedHashMap<>();
        for (IslandDef d : NbConfig.islands) if (pooled(d) && d.name != null) pools.computeIfAbsent(d.pool, k -> new ArrayList<>()).add(d);
        List<IslandDef> picked = new ArrayList<>();
        for (Map.Entry<String, List<IslandDef>> e : pools.entrySet()) {
            List<IslandDef> from = new ArrayList<>(e.getValue());
            Collections.shuffle(from, rng);
            Integer n = s.islandPicks == null ? null : s.islandPicks.get(e.getKey());
            int take = n == null ? from.size() : Math.max(0, Math.min(from.size(), n));
            picked.addAll(from.subList(0, take));
        }

        // 2. In what order: by each design's "afterNight" (now a hint: low comes early), loosely.
        Map<IslandDef, Double> rank = new HashMap<>();
        for (IslandDef d : picked) rank.put(d, d.afterNight + rng.nextDouble() * 3.0);
        picked.sort((a, b) -> Double.compare(rank.get(a), rank.get(b)));
        // The first island has to sell guns: nothing else does.
        for (int i = 0; i < picked.size(); i++) {
            if (picked.get(i).guns != null && !picked.get(i).guns.isEmpty()) {
                picked.add(0, picked.remove(i));
                break;
            }
        }
        order.addAll(picked);
        if (!s.shuffleIslands) return;

        // 3. Guns: one per board, drawn from every gun any design lists, cheapest first.
        LinkedHashSet<String> gunPool = new LinkedHashSet<>();
        LinkedHashSet<String> machinePool = new LinkedHashSet<>();
        for (IslandDef d : NbConfig.islands) {
            if (!pooled(d)) continue;
            if (d.guns != null) for (String g : d.guns) {
                WeaponDef w = GunBoards.weapon(g);
                if (w != null && w.buyCost > 0 && Weapons.available(w)) gunPool.add(g);
            }
            if (d.machines != null) machinePool.addAll(d.machines);
        }
        List<Integer> gunSlots = new ArrayList<>(), machineSlots = new ArrayList<>();   // one entry per slot: the island's index
        for (int i = 0; i < order.size(); i++) {
            IslandDef d = order.get(i);
            for (int k = 0; d.guns != null && k < d.guns.size(); k++) gunSlots.add(i);
            for (int k = 0; d.machines != null && k < d.machines.size(); k++) machineSlots.add(i);
        }
        List<String> byPrice = new ArrayList<>(gunPool);
        byPrice.sort((a, b) -> Double.compare(price(a), price(b)));
        List<String> dealt = new ArrayList<>();
        int want = Math.min(gunSlots.size(), byPrice.size());
        for (int k = 0; k < want; k++) {
            // One from each stretch of the price list, so every run has cheap, middling and dear guns.
            int from = k * byPrice.size() / want, to = Math.max(from + 1, (k + 1) * byPrice.size() / want);
            dealt.add(byPrice.get(from + rng.nextInt(to - from)));
        }
        for (int k = 0; k + 1 < dealt.size(); k++) if (rng.nextInt(4) == 0) Collections.swap(dealt, k, k + 1);
        for (int k = 0; k < dealt.size(); k++) guns.computeIfAbsent(order.get(gunSlots.get(k)).name, x -> new ArrayList<>()).add(dealt.get(k));
        for (IslandDef d : order) guns.putIfAbsent(d.name, new ArrayList<>());

        // 4. Machines: every machine any design lists gets a place, whichever islands came.
        List<String> all = new ArrayList<>(machinePool);
        Collections.shuffle(all, rng);
        // Loosely in order of strength: perk machines early, the gun workshops later.
        Map<String, Double> when = new HashMap<>();
        for (String id : all) when.put(id, late(id) + rng.nextDouble() * 1.5);
        all.sort((a, b) -> Double.compare(when.get(a), when.get(b)));
        List<Integer> hosts = new ArrayList<>();
        for (int i = 0; i < order.size(); i++) if (order.get(i).machines != null && !order.get(i).machines.isEmpty()) hosts.add(i);
        for (int k = 0; machineSlots.size() < all.size() && !hosts.isEmpty(); k++) machineSlots.add(hosts.get(k % hosts.size()));
        // More places than machines: the islands with the most places give one up, so none goes without.
        while (machineSlots.size() > all.size()) {
            int most = -1, n = 0;
            for (int host : hosts) {
                int have = Collections.frequency(machineSlots, host);
                if (have > n || (have == n && have > 0 && rng.nextBoolean())) {
                    most = host;
                    n = have;
                }
            }
            if (most < 0) break;
            machineSlots.remove(Integer.valueOf(most));
        }
        Collections.sort(machineSlots);
        // The Amplifier is the one machine a run should not wait long for: the second or third island that has machines.
        int amp = all.indexOf("nightblock:amplifier");
        if (amp >= 0 && hosts.size() > 1) {
            List<Integer> early = new ArrayList<>();
            for (int k = 0; k < machineSlots.size() && k < all.size(); k++) {
                int host = hosts.indexOf(machineSlots.get(k));
                if (host == 1 || host == 2) early.add(k);
            }
            if (!early.isEmpty()) Collections.swap(all, amp, early.get(rng.nextInt(early.size())));
        }
        for (int k = 0; k < all.size() && k < machineSlots.size(); k++) {
            machines.computeIfAbsent(order.get(machineSlots.get(k)).name, x -> new ArrayList<>()).add(all.get(k));
        }
        for (IslandDef d : order) machines.putIfAbsent(d.name, new ArrayList<>());
    }

    private static int late(String machine) {
        if (machine.contains("upgrade_tempest")) return 3;
        if (machine.contains("upgrade_ember")) return 2;
        if (machine.contains("upgrade_") || machine.contains("amplifier")) return 1;
        return 0;
    }

    private static double price(String gun) {
        WeaponDef w = GunBoards.weapon(gun);
        return w == null ? 0 : w.tier * 1000.0 + w.buyCost;
    }

    /** The night after which the i-th pool island arrives. */
    int night(int i) {
        if (nights.isEmpty()) return i + 1;
        if (i < nights.size()) return nights.get(i);
        return nights.get(nights.size() - 1) + 2 * (i - nights.size() + 1);
    }

    int index(IslandDef d) {
        return order.indexOf(d);
    }

    List<String> guns(IslandDef d) {
        List<String> l = guns.get(d.name);
        return l != null && pooled(d) ? l : d.guns == null ? new ArrayList<>() : d.guns;
    }

    List<String> machines(IslandDef d) {
        List<String> l = machines.get(d.name);
        return l != null && pooled(d) ? l : d.machines == null ? new ArrayList<>() : d.machines;
    }

    /** The design as this run has it: the same island, with this run's guns and machines. */
    IslandDef dressed(IslandDef d) {
        if (!pooled(d)) return d;
        IslandDef c = NbConfig.copy(d);
        c.guns = new ArrayList<>(guns(d));
        c.machines = new ArrayList<>(machines(d));
        return c;
    }
}
