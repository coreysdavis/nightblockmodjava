package dev.nightblock;

import dev.nightblock.NbConfig.Settings;
import dev.nightblock.NbConfig.ShopEntry;
import dev.nightblock.NbConfig.WeaponDef;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Arsenal Bench (its own screen since 0.98.0: ArsenalScreen). The server works out every line of it and does every
 * deal; the screen only shows what it was sent and says what was clicked. It sells no ammo: that is the gun boards, the
 * Full Ammo drop and, for the gun a player started with, the dawn.
 */
final class Arsenal {
    private Arsenal() {}

    static final int GUN = 0, STOCK = 1, GUN_FOR_SALE = 2;
    /** Which bench it is: this one, or the Relic Shrine (Relics). */
    static final int ARSENAL = 0, RELIC = 1, GUNSMITH = 2;
    static final int BUY = 0, SELL = 1, UPGRADE = 2, CLOSE = 3;

    /**
     * One line. index: the pocket a gun is in, or the place in the list it comes from; id: what must still be there.
     * no: why it cannot be done now (empty: it can, emeralds aside). For a gun, cost is what it sells for, and up the
     * price of its next level here (0: not here).
     */
    record Row(int kind, int index, String id, String page, ItemStack icon, String name, String desc, int cost, String no,
               int level, int levels, int up, List<String> notes) {
        void write(FriendlyByteBuf b) {
            b.writeByte(kind);
            b.writeVarInt(index);
            b.writeUtf(id);
            b.writeUtf(page);
            b.writeItem(icon);
            b.writeUtf(name);
            b.writeUtf(desc);
            b.writeVarInt(cost);
            b.writeUtf(no);
            b.writeVarInt(level);
            b.writeVarInt(levels);
            b.writeVarInt(up);
            b.writeCollection(notes, FriendlyByteBuf::writeUtf);
        }

        static Row read(FriendlyByteBuf b) {
            return new Row(b.readByte(), b.readVarInt(), b.readUtf(), b.readUtf(), b.readItem(), b.readUtf(), b.readUtf(), b.readVarInt(), b.readUtf(),
                    b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readList(FriendlyByteBuf::readUtf));
        }
    }

    /** Server to client: the bench as it is now. open: put the screen up; otherwise only bring one that is up to date. */
    record View(boolean open, int bench, int emeralds, int stars, List<Row> rows) {
        static void write(View v, FriendlyByteBuf b) {
            b.writeBoolean(v.open);
            b.writeByte(v.bench);
            b.writeVarInt(v.emeralds);
            b.writeVarInt(v.stars);
            b.writeCollection(v.rows, (o, r) -> r.write(o));
        }

        static View read(FriendlyByteBuf b) {
            return new View(b.readBoolean(), b.readByte(), b.readVarInt(), b.readVarInt(), b.readList(Row::read));
        }
    }

    /** Client to server: a click on one line of it. */
    record Act(int what, int kind, int index, String id) {
        static void write(Act a, FriendlyByteBuf b) {
            b.writeByte(a.what);
            b.writeByte(a.kind);
            b.writeVarInt(a.index);
            b.writeUtf(a.id);
        }

        static Act read(FriendlyByteBuf b) {
            return new Act(b.readByte(), b.readByte(), b.readVarInt(), b.readUtf());
        }
    }

    /** Who has the bench open, and where they stood: walk off and it does no more deals. */
    static final Map<UUID, Vec3> OPEN = new HashMap<>();

    static void open(ServerPlayer p) {
        p.closeContainer();
        OPEN.put(p.getUUID(), p.position());
        Net.sendArsenal(p, view(p, true));
    }

    static void forget(UUID id) {
        OPEN.remove(id);
    }

    // ---------------------------------------------------------------- what is on it

    private static View view(ServerPlayer p, boolean open) {
        Settings s = NbConfig.settings;
        GameState gs = GameState.get(p.server);
        int night = gs.round + 1;
        List<Row> rows = new ArrayList<>();
        int carried = 0;
        for (ItemStack st : p.getInventory().items) if (Weapons.isWeapon(st)) carried++;
        boolean upgrades = Machines.benchUpgrades(gs);
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack st = p.getInventory().getItem(i);
            WeaponDef def = Weapons.of(st);
            if (def == null) continue;
            int level = Weapons.tier(st), most = Math.max(level, s.weaponTierCosts.length);
            List<String> notes = new ArrayList<>();
            if (level > 0) notes.add("+" + (int) Math.round(level * s.tierDamageBonus * 100) + "% damage");
            for (String mod : new String[]{GunMods.STOCKPILE, GunMods.EMBER, GunMods.TEMPEST}) if (GunMods.has(st, mod)) notes.add(GunMods.name(mod) + ": " + GunMods.desc(mod));
            if (def.reserveAmmo > 0 && def.ammoTag != null && !def.ammoTag.isEmpty() && !st.getTag().getBoolean(Weapons.TAG_FALLBACK))
                notes.add("Spare ammo: " + st.getTag().getInt(def.ammoTag) + " of " + GunMods.reserve(st, def));
            boolean own = def.id.equals(s.starterWeapon) || def.id.equals(Profiles.get(p).loadout);
            notes.add(own ? "More ammo: the pistol board at the first shop, or a Full Ammo drop." : "More ammo: its gun board, or a Full Ammo drop.");
            if (level < s.weaponTierCosts.length && !upgrades) notes.add("Next level: at the Amplifier, " + amplifier(p, gs));
            rows.add(new Row(GUN, i, def.id, "guns", st.copy(), Weapons.displayName(st), Weapons.describe(st), s.weaponSellPerTier * Math.max(1, def.tier),
                    carried <= 1 ? "Your only gun" : "", level, most, upgrades && level < s.weaponTierCosts.length ? s.weaponTierCosts[level] : 0, notes));
        }
        if (GunBoards.benchSellsGuns(gs)) for (int i = 0; i < NbConfig.weapons.size(); i++) {
            WeaponDef def = NbConfig.weapons.get(i);
            if (def == null || def.buyCost <= 0) continue;
            ItemStack icon = Weapons.create(def);
            if (icon.isEmpty()) continue;
            rows.add(new Row(GUN_FOR_SALE, i, def.id, "sale", icon, def.name, Weapons.describe(def), def.buyCost, night >= def.buyMinNight ? "" : "From night " + def.buyMinNight, 0, 0, 0, List.of()));
        }
        for (int i = 0; i < NbConfig.shop.size(); i++) {
            ShopEntry e = NbConfig.shop.get(i);
            if (e == null) continue;
            ItemStack icon = Menus.shopIcon(e);
            if (icon.isEmpty()) continue;
            rows.add(new Row(STOCK, i, e.name, page(e), icon, e.name, Menus.uncounted(e), e.cost, night >= e.minNight ? "" : "From night " + e.minNight, 0, 0, 0, List.of()));
        }
        return new View(open, ARSENAL, Game.emeralds(p), Profiles.get(p).shards, rows);
    }

    /** Where the Amplifier is, or when its island comes. */
    private static String amplifier(ServerPlayer p, GameState gs) {
        for (GameState.Island i : gs.islands) {
            NbConfig.IslandDef d = Islands.dressed(p.server.overworld(), gs, i.name);
            if (d != null && d.machines != null && d.machines.contains("nightblock:amplifier")) return "on " + i.name + ".";
        }
        return Machines.whereIs("amplifier");
    }

    /** Which page a thing for sale belongs on. */
    static String page(ShopEntry e) {
        if (e.category != null && !e.category.isEmpty()) return e.category;
        String id = e.item == null ? "" : e.item;
        if (e.summon != null && !e.summon.isEmpty() || id.contains("sentry") || id.contains("turret") || id.contains("night_bone")) return "helpers";
        if (id.contains("plate") && id.startsWith("nightblock:") || id.contains("trap") || id.contains("barbed") || id.contains("cobweb")) return "traps";
        net.minecraft.resources.ResourceLocation rl = net.minecraft.resources.ResourceLocation.tryParse(id);
        return rl != null && BuiltInRegistries.ITEM.get(rl) instanceof BlockItem ? "building" : "supplies";
    }

    // ---------------------------------------------------------------- deals

    static void act(ServerPlayer p, Act a) {
        if (a.what == CLOSE) {
            forget(p.getUUID());
            return;
        }
        Vec3 at = OPEN.get(p.getUUID());
        if (at == null || !p.isAlive() || p.isSpectator() || at.distanceToSqr(p.position()) > 64) return;
        if (a.kind == Gunsmith.PART || a.kind == Gunsmith.LOOSE) {
            Gunsmith.act(p, a);
            Net.sendArsenal(p, Gunsmith.view(p, false));
            return;
        }
        if (a.kind >= Relics.FOREVER) {
            Relics.act(p, a);
            Net.sendArsenal(p, Relics.view(p, false));
            return;
        }
        switch (a.kind) {
            case STOCK -> {
                ShopEntry e = a.index >= 0 && a.index < NbConfig.shop.size() ? NbConfig.shop.get(a.index) : null;
                if (a.what == BUY && e != null && a.id.equals(e.name)) Menus.buy(p, e);
            }
            case GUN_FOR_SALE -> {
                GameState gs = GameState.get(p.server);
                WeaponDef def = a.index >= 0 && a.index < NbConfig.weapons.size() ? NbConfig.weapons.get(a.index) : null;
                if (a.what != BUY || def == null || !a.id.equals(def.id) || !GunBoards.benchSellsGuns(gs)) break;
                boolean ok = def.buyCost > 0 && gs.round + 1 >= def.buyMinNight && Game.pay(p, def.buyCost);
                if (ok) Weapons.give(p, def);
                Gui.click(p, ok);
            }
            case GUN -> gun(p, a);
            default -> { }
        }
        Net.sendArsenal(p, view(p, false));
    }

    private static void gun(ServerPlayer p, Act a) {
        if (a.index < 0 || a.index >= p.getInventory().getContainerSize()) return;
        ItemStack st = p.getInventory().getItem(a.index);
        WeaponDef def = Weapons.of(st);
        if (def == null || !def.id.equals(a.id)) return;
        if (a.what == UPGRADE) {
            if (!Machines.benchUpgrades(GameState.get(p.server)) || !Menus.upgrade(p, a.index)) Gui.click(p, false);
        } else if (a.what == SELL) {
            int carried = 0;
            for (ItemStack x : p.getInventory().items) if (Weapons.isWeapon(x)) carried++;
            if (carried <= 1) {
                Gui.click(p, false);
                return;
            }
            st.shrink(1);
            ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Items.EMERALD, NbConfig.settings.weaponSellPerTier * Math.max(1, def.tier)));
            Gui.click(p, true);
        }
    }
}
