package dev.nightblock;

import dev.nightblock.Arsenal.Row;
import dev.nightblock.NbConfig.Settings;
import dev.nightblock.NbConfig.UpgradeDef;
import dev.nightblock.NbConfig.WeaponDef;
import dev.nightblock.Profiles.Profile;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The Relic Shrine, and /nb menu (0.107.0: the same kind of screen as the Arsenal Bench, ArsenalScreen draws both). What
 * is yours for good: the star upgrades, the gun you start with, your record; and spare workbenches for this run. What was
 * only for whoever runs the game is not here any more: /nb assist and /nb mobs open those.
 */
final class Relics {
    private Relics() {}

    static final int FOREVER = 3, START = 4, SPARE = 5, SIDEARM = 6, RECORD = 7, LOOK = 8, PET = 12;
    /** Row.up of a starting gun: not unlocked yet, unlocked, the one in use. */
    static final int LOCKED = 0, OWNED = 1, USED = 2;

    /** Who has it open at a shrine that stands there, not from /nb menu: a pet is only called at one (0.190.0). */
    private static final java.util.Set<java.util.UUID> AT_SHRINE = new java.util.HashSet<>();

    static void open(ServerPlayer p) {
        open(p, false);
    }

    static void open(ServerPlayer p, boolean shrine) {
        p.closeContainer();
        if (shrine) AT_SHRINE.add(p.getUUID());
        else AT_SHRINE.remove(p.getUUID());
        Arsenal.OPEN.put(p.getUUID(), p.position());
        Net.sendArsenal(p, view(p, true));
    }

    private static ItemStack icon(String id, Item other) {
        net.minecraft.resources.ResourceLocation rl = net.minecraft.resources.ResourceLocation.tryParse(id == null ? "" : id);
        return new ItemStack(rl != null && ForgeRegistries.ITEMS.containsKey(rl) ? ForgeRegistries.ITEMS.getValue(rl) : other);
    }

    private static Row record(Item icon, String name, String value, String about) {
        return new Row(RECORD, 0, name, "record", new ItemStack(icon), name, about, 0, value, 0, 0, 0, List.of());
    }

    static Arsenal.View view(ServerPlayer p, boolean open) {
        Settings s = NbConfig.settings;
        GameState gs = GameState.get(p.server);
        Profile pr = Profiles.get(p);
        List<Row> rows = new ArrayList<>();
        boolean stands = Machines.relicStands(gs);
        for (Map.Entry<String, UpgradeDef> e : s.metaUpgrades.entrySet()) {
            UpgradeDef def = e.getValue();
            if (def == null) continue;
            int level = pr.level(e.getKey());
            boolean max = level >= def.maxLevel;
            List<String> notes = new ArrayList<>();
            if (!max && stands) notes.add("Its star stand on Star Isle sells the next level.");
            else if (!max) notes.add("Yours for good, in every run and every world.");
            rows.add(new Row(FOREVER, 0, e.getKey(), "forever", icon(def.icon, Items.NETHER_STAR), def.name, def.desc, max ? 0 : def.cost(level),
                    max ? "Complete" : stands ? "On Star Isle" : "", level, def.maxLevel, 0, notes));
        }
        // Cheapest first (0.110.0).
        List<WeaponDef> starts = new ArrayList<>(NbConfig.weapons);
        starts.removeIf(d -> d == null || d.shardCost <= 0);
        starts.sort(java.util.Comparator.comparingInt(d -> d.shardCost));
        for (WeaponDef def : starts) {
            ItemStack st = Weapons.create(def);
            if (st.isEmpty()) continue;
            boolean owned = pr.unlockedWeapons.contains(def.id), used = owned && def.id.equals(pr.loadout);
            rows.add(new Row(START, 0, def.id, "start", st, def.name, "", def.shardCost, "", 0, 0, used ? USED : owned ? OWNED : LOCKED,
                    List.of(used ? "You begin every run with this one." : owned ? "Unlocked for good." : "Unlock it once, and begin any run with it from then on.")));
        }
        for (ItemStack bench : Menus.spareBenches(gs))
            rows.add(new Row(SPARE, 0, String.valueOf(ForgeRegistries.ITEMS.getKey(bench.getItem())), "spares", bench.copy(), bench.getHoverName().getString(),
                    "Another one, in case yours is lost or you want one more.", s.stationSpareCost, "", 0, 0, 0, List.of()));
        // For someone who has lost every gun: the pistol is what a run starts with (0.98.0).
        WeaponDef side = Weapons.byId(s.sidearm);
        if (side != null && Weapons.available(side) && s.sidearmCost > 0 && p.getInventory().items.stream().noneMatch(Weapons::isWeapon)) {
            ItemStack st = Weapons.create(side);
            if (!st.isEmpty()) rows.add(new Row(SIDEARM, 0, side.id, "spares", st, side.name, "No gun left? Start again with this one.", s.sidearmCost, "", 0, 0, 0, List.of()));
        }
        if (s.relicPets) for (Pets.Kind k : Pets.Kind.values()) {
            boolean owned = pr.pets.contains(k.id), here = owned && Pets.out(p, gs) == k;
            rows.add(new Row(PET, 0, k.id, "pets", new ItemStack(Pets.ICONS.get(k).get()), k.title, k.about, owned ? s.petCallCost : k.stars(),
                    !owned || here ? "" : notNow(p, gs), 0, 0, here ? USED : owned ? OWNED : LOCKED,
                    List.of(here ? "It is with you. Use it to make it wait, and again to bring it along." : owned ? "Yours for good. Call it at a shrine, once each run."
                            : "Yours for good, once bought. Each run you call it again with " + s.petCallCost + " emeralds.")));
        }
        Looks.rows(pr, rows);
        rows.add(record(Items.CLOCK, "Best run", pr.bestNight + (pr.bestNight == 1 ? " night" : " nights"), "The most nights you have lived through in one run."));
        rows.add(record(Items.ZOMBIE_HEAD, "Monsters killed", String.valueOf(pr.totalKills), "In all your runs together."));
        rows.add(record(Items.GRASS_BLOCK, "Runs finished", String.valueOf(pr.runs), "Every one of them left you stars."));
        if (Looks.need() > 0) rows.add(record(ModContent.LOOKS.get(Looks.Look.HEN).get(), "Prestiges", String.valueOf(pr.prestiges), "Each one gave you something to wear."));
        return new Arsenal.View(open, Arsenal.RELIC, Game.emeralds(p), pr.shards, rows);
    }

    /** Why a pet cannot be called now; empty: it can. */
    private static String notNow(ServerPlayer p, GameState gs) {
        return !AT_SHRINE.contains(p.getUUID()) ? "Only at a shrine" : Pets.mourning(p, gs) ? "In the morning" : "";
    }

    /** A click; the bench has made sure that they stand at it. */
    static void act(ServerPlayer p, Arsenal.Act a) {
        if (a.what() != Arsenal.BUY) return;
        Settings s = NbConfig.settings;
        GameState gs = GameState.get(p.server);
        Profile pr = Profiles.get(p);
        boolean ok = false;
        switch (a.kind()) {
            case FOREVER -> ok = !Machines.relicStands(gs) && Menus.buyMeta(p, a.id());
            case START -> {
                WeaponDef def = Weapons.byId(a.id());
                if (def == null || def.shardCost <= 0) break;
                if (pr.unlockedWeapons.contains(def.id)) pr.loadout = def.id.equals(pr.loadout) ? "" : def.id;
                else if (pr.shards >= def.shardCost) {
                    pr.shards -= def.shardCost;
                    pr.unlockedWeapons.add(def.id);
                    pr.loadout = def.id;
                } else break;
                Profiles.save(p.getUUID());
                ok = true;
            }
            case PET -> {
                Pets.Kind k = Pets.Kind.of(a.id());
                if (k == null || !s.relicPets) break;
                if (!pr.pets.contains(k.id)) {
                    if (pr.shards < k.stars()) break;
                    pr.shards -= k.stars();
                    pr.pets.add(k.id);
                    Profiles.save(p.getUUID());
                    ok = true;
                } else if (Pets.out(p, gs) != k && notNow(p, gs).isEmpty() && Game.pay(p, s.petCallCost)) {
                    Pets.call(p, gs, k);
                    ok = true;
                }
            }
            case LOOK -> ok = Looks.act(p, a.id());
            case SPARE -> {
                for (ItemStack bench : Menus.spareBenches(gs)) {
                    if (!a.id().equals(String.valueOf(ForgeRegistries.ITEMS.getKey(bench.getItem())))) continue;
                    ok = Game.pay(p, s.stationSpareCost);
                    if (ok) ItemHandlerHelper.giveItemToPlayer(p, bench.copy());
                    break;
                }
            }
            case SIDEARM -> {
                WeaponDef side = Weapons.byId(s.sidearm);
                if (side == null || s.sidearmCost <= 0 || p.getInventory().items.stream().anyMatch(Weapons::isWeapon)) break;
                ok = Game.pay(p, s.sidearmCost);
                if (ok) Weapons.give(p, side);
            }
            default -> {
                return;
            }
        }
        Gui.click(p, ok);
    }
}
