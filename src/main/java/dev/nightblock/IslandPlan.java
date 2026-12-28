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
    /** Every gun the run's boards could hold, cheapest first: endless repeats are dealt from it. */
    private final List<String> gunsByPrice = new ArrayList<>();
    /** The pool of what may stand beside the home block on the first day (0.152.0); it is not part of the draw below. */
    static final String OPENING = "opening";
    private final long seed;

    private static IslandPlan cached;
    private static long cachedSeed;
    private static int cachedRun = Integer.MIN_VALUE, cachedConfig;
    private static boolean cachedVaried;

    static IslandPlan of(long worldSeed, int run, boolean varied) {
        int config = System.identityHashCode(NbConfig.islands) * 31 + System.identityHashCode(NbConfig.settings);
        if (cached == null || cachedSeed != worldSeed || cachedRun != run || cachedConfig != config || cachedVaried != varied) {
            cached = new IslandPlan(worldSeed * 31 + run * 0x9E3779B97F4A7C15L, varied);
            cachedVaried = varied;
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

    static boolean opening(IslandDef d) {
        return d != null && OPENING.equals(d.pool);
    }

    /** One of the designs a run draws its islands from: pooled, and not an opening. */
    static boolean drawn(IslandDef d) {
        return pooled(d) && !opening(d);
    }

    /** What stands beside the home block on the first day, besides the first shop, in the order to try them. */
    List<IslandDef> openings(String startZone) {
        List<IslandDef> from = new ArrayList<>(), out = new ArrayList<>();
        for (IslandDef d : NbConfig.islands) if (opening(d) && d.name != null && (d.zone == null || d.zone.isEmpty() || d.zone.equalsIgnoreCase(startZone))) from.add(d);
        Random rng = new Random(seed ^ 0x0DA71L);
        Collections.shuffle(from, rng);
        int least = Math.max(0, NbConfig.settings.openingsMin), n = least + rng.nextInt(Math.max(0, NbConfig.settings.openingsMax - least) + 1);
        boolean nest = false;
        for (IslandDef d : from) {
            if (out.size() >= n) break;
            boolean guarded = d.guards != null && !d.guards.isEmpty();
            if (guarded && nest) continue;
            nest |= guarded;
            out.add(d);
        }
        return out;
    }

    /** varied: the run began with 0.152.0 or later, and any of its shops may be the first. */
    private IslandPlan(long seed, boolean varied) {
        this.seed = seed;
        Random rng = new Random(seed);
        NbConfig.Settings s = NbConfig.settings;
        nights = s.islandNights == null ? new ArrayList<>() : s.islandNights;

        // 1. Which designs come: so many from each pool.
        LinkedHashMap<String, List<IslandDef>> pools = new LinkedHashMap<>();
        for (IslandDef d : NbConfig.islands) if (drawn(d) && d.name != null) pools.computeIfAbsent(d.pool, k -> new ArrayList<>()).add(d);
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
        if (varied) {
            List<IslandDef> armed = new ArrayList<>();
            for (IslandDef d : picked) if (d.guns != null && !d.guns.isEmpty()) armed.add(d);
            if (!armed.isEmpty()) {
                IslandDef first = armed.get(new Random(seed ^ 0xF1257L).nextInt(armed.size()));
                picked.remove(first);
                picked.add(0, first);
            }
        }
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
            if (!drawn(d)) continue;
            if (d.guns != null) for (String g : d.guns) {
                WeaponDef w = GunBoards.weapon(g);
                if (w != null && w.buyCost > 0 && Weapons.available(w)) gunPool.add(g);
            }
            if (d.machines != null) machinePool.addAll(d.machines);
        }
        machinePool.remove(Grenades.HEN_HOUSE);
        machinePool.remove(Gear.STAND);
        for (WeaponDef w : NbConfig.weapons) if (w != null && w.anyBoard && w.buyCost > 0 && Weapons.available(w)) gunPool.add(w.id);
        List<Integer> gunSlots = new ArrayList<>();   // one entry per slot: the island's index
        for (int i = 0; i < order.size(); i++) {
            IslandDef d = order.get(i);
            for (int k = 0; d.guns != null && k < d.guns.size(); k++) gunSlots.add(i);
        }
        List<String> byPrice = new ArrayList<>(gunPool);
        byPrice.sort((a, b) -> Double.compare(price(a), price(b)));
        gunsByPrice.addAll(byPrice);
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

        // 4. Machines (0.98.0): so many to an island (one, unless settings say otherwise), on every island of the plan.
        // The first island has a perk, the second or third the Amplifier, and the rest take turns: a perk, a gun
        // workshop. What is left over waits for the endless islands, which bring the designs this run did not pick.
        int each = Math.max(0, s.machinesPerIsland);
        List<String> perks = new ArrayList<>(), shops = new ArrayList<>(), all = new ArrayList<>();
        for (String id : machinePool) (id.contains("perk_") ? perks : shops).add(id);
        Collections.shuffle(perks, rng);
        Collections.shuffle(shops, rng);
        shops.sort((a, b) -> Integer.compare(late(a), late(b)));
        boolean amplifier = shops.remove("nightblock:amplifier");
        while (!perks.isEmpty() || !shops.isEmpty()) {
            if (!perks.isEmpty()) all.add(perks.remove(0));
            if (!shops.isEmpty()) all.add(shops.remove(0));
        }
        // Hen Houses (0.99.0; several since 0.105.0) are on later islands, a few islands apart.
        if (s.henHouse) for (int k = 0; k < s.henHouses; k++) all.add(Math.min(all.size(), each * (2 + 4 * k + rng.nextInt(3))), Grenades.HEN_HOUSE);
        if (amplifier) all.add(Math.min(all.size(), each * (1 + rng.nextInt(2))), "nightblock:amplifier");
        // Gear Stands (0.140.0): the first on the second island, so it comes early, the others well after it.
        if (s.gear) {
            Random own = new Random(seed ^ 0x6EA2L);
            for (int k = 0; k < s.gearStands; k++) all.add(Math.min(all.size(), each * (k == 0 ? 1 : 5 * k + own.nextInt(3))), Gear.STAND);
        }
        List<IslandDef> later = new ArrayList<>();
        for (IslandDef d : NbConfig.islands) if (drawn(d) && d.name != null && !order.contains(d)) later.add(d);
        Collections.shuffle(later, rng);
        List<IslandDef> hosts = new ArrayList<>(order);
        hosts.addAll(later);
        int next = 0;
        for (IslandDef d : hosts) {
            List<String> here = machines.computeIfAbsent(d.name, x -> new ArrayList<>());
            while (here.size() < each && next < all.size()) here.add(all.get(next++));
        }
    }

    /**
     * A zone's islands in the order they come (0.145.0): those without a pool all come; of each pool so many are drawn
     * ("islandPicks", all when it says nothing), and take turns with them so that no zone is one long market.
     */
    List<IslandDef> rooms(NbConfig.ZoneDef z) {
        List<IslandDef> always = new ArrayList<>(), drawn = new ArrayList<>(), out = new ArrayList<>();
        if (z == null || z.rooms == null) return out;
        LinkedHashMap<String, List<IslandDef>> pools = new LinkedHashMap<>();
        for (IslandDef d : z.rooms) {
            if (d == null || d.name == null || d.name.isEmpty()) continue;
            if (pooled(d)) pools.computeIfAbsent(d.pool, k -> new ArrayList<>()).add(d);
            else always.add(d);
        }
        Random rng = new Random(seed ^ z.name.hashCode() * 0x5DEECE66DL);
        for (Map.Entry<String, List<IslandDef>> e : pools.entrySet()) {
            Collections.shuffle(e.getValue(), rng);
            Integer n = NbConfig.settings.islandPicks == null ? null : NbConfig.settings.islandPicks.get(e.getKey());
            drawn.addAll(n == null ? e.getValue() : e.getValue().subList(0, Math.max(0, Math.min(e.getValue().size(), n))));
        }
        for (int i = 0; i < Math.max(always.size(), drawn.size()); i++) {
            if (i < always.size()) out.add(always.get(i));
            if (i < drawn.size()) out.add(drawn.get(i));
        }
        return out;
    }

    private static int late(String machine) {
        if (machine.contains("upgrade_tempest") || machine.contains("wonder_engine")) return 3;
        if (machine.contains("upgrade_ember")) return 2;
        if (machine.contains("gunsmith")) return 1;
        if (machine.contains("upgrade_") || machine.contains("amplifier")) return 1;
        return 0;
    }

    private static double price(String gun) {
        WeaponDef w = GunBoards.weapon(gun);
        return w == null ? 0 : w.tier * 1000.0 + w.buyCost;
    }

    /** The night after which the i-th pool island arrives. */
    int night(int i) {
        // The first shop is there from the start (0.98.0), and the rest take the listed nights in order.
        if (NbConfig.settings.startShop && --i < 0) return 0;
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

    /**
     * The design as this run has it: the same island, with this run's guns and machines. A repeat (endless islands,
     * "Name II") gets guns dealt afresh, the dearer half of the list as likely as the cheaper, and no machines: every
     * machine is already somewhere in the run.
     */
    IslandDef dressed(IslandDef d) {
        if (!pooled(d)) return d;
        IslandDef c = NbConfig.copy(d);
        c.shop = counter(d);
        if (repeatOf(d.name) > 0 && !guns.containsKey(d.name)) {
            int slots = d.guns == null ? 0 : d.guns.size();
            List<String> from = new ArrayList<>(gunsByPrice);
            Collections.shuffle(from, new Random(seed ^ (d.name.hashCode() * 0x9E3779B97F4A7C15L)));
            c.guns = from.isEmpty() ? new ArrayList<>(d.guns == null ? List.of() : d.guns) : new ArrayList<>(from.subList(0, Math.min(slots, from.size())));
            c.machines = new ArrayList<>();
            // The machines are all somewhere already, but another Hen House never hurts.
            if (NbConfig.settings.henHouse && new Random(seed ^ (d.name.hashCode() * 0x2545F4914F6CDD1DL)).nextDouble() < NbConfig.settings.henHouseRepeatChance) c.machines.add(Grenades.HEN_HOUSE);
            else if (NbConfig.settings.gear && new Random(seed ^ (d.name.hashCode() * 0x1F6A3B5D7L)).nextDouble() < NbConfig.settings.gearStandRepeatChance) c.machines.add(Gear.STAND);
            return c;
        }
        c.guns = new ArrayList<>(guns(d));
        // The first island always has a board for the pistol everyone starts with (0.99.0): it is where its ammo is.
        String own = NbConfig.settings.starterWeapon;
        WeaponDef starter = own == null || own.isEmpty() ? null : GunBoards.weapon(own);
        if (starter != null && !order.isEmpty() && order.get(0).name.equals(d.name) && !c.guns.contains(own)) c.guns.add(0, own);
        c.machines = new ArrayList<>(machines(d));
        int most = Math.max(0, NbConfig.settings.machinesPerIsland);
        if (c.machines.size() > most) c.machines = new ArrayList<>(c.machines.subList(0, most));
        return c;
    }

    /** What an island sells: the shop a run starts with always has a Moon Amulet, first on the counter (0.98.0). */
    List<NbConfig.ShopEntry> counter(IslandDef d) {
        List<NbConfig.ShopEntry> l = d.shop == null ? new ArrayList<>() : new ArrayList<>(d.shop);
        if (!NbConfig.settings.startShop || order.isEmpty() || !order.get(0).name.equals(d.name)) return l;
        NbConfig.ShopEntry amulet = null;
        for (NbConfig.ShopEntry e : l) if (e != null && "nightblock:moon_amulet".equals(e.item)) amulet = e;
        l.remove(amulet);
        l.add(0, amulet == null ? Defaults.moonAmulet() : amulet);
        return l;
    }

    // ---------------------------------------------------------------- endless islands (0.34.0)

    private static final int[] VAL = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
    private static final String[] SYM = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};

    static String roman(int n) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < VAL.length; i++) while (n >= VAL[i]) {
            b.append(SYM[i]);
            n -= VAL[i];
        }
        return b.toString();
    }

    /** A design's n-th coming in one run (n from 2): "Baker's Bluff II". */
    static String repeatName(String base, int n) {
        return base + " " + roman(n);
    }

    /** 2 or more for "Name II", "Name III"...: the number of a repeat; 0 for any other name. */
    static int repeatOf(String name) {
        int sp = name == null ? -1 : name.lastIndexOf(' ');
        if (sp <= 0) return 0;
        String tail = name.substring(sp + 1);
        if (tail.isEmpty() || !tail.matches("[MDCLXVI]+")) return 0;
        int n = 0;
        for (int i = 0; i < tail.length(); i++) {
            int v = "IVXLCDM".indexOf(tail.charAt(i));
            int[] w = {1, 5, 10, 50, 100, 500, 1000};
            int here = w[v], next = i + 1 < tail.length() ? w["IVXLCDM".indexOf(tail.charAt(i + 1))] : 0;
            n += here < next ? -here : here;
        }
        return n >= 2 && roman(n).equals(tail) ? n : 0;
    }

    /** The design a repeat's name comes from: "Baker's Bluff" for "Baker's Bluff II". */
    static String repeatBase(String name) {
        return name.substring(0, name.lastIndexOf(' '));
    }
}
