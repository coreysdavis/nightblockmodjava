package dev.nightblock;

import dev.nightblock.GameState.RunPlayer;
import dev.nightblock.NbConfig.PerkDef;
import dev.nightblock.NbConfig.Settings;
import dev.nightblock.NbConfig.UpgradeDef;
import dev.nightblock.NbConfig.WeaponDef;
import dev.nightblock.Profiles.Profile;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Every screen in the mod. All of them are chest menus driven from the server. */
public final class Menus {
    private Menus() {}

    public static boolean canManage(ServerPlayer p) {
        return p.hasPermissions(2) || p.server.isSingleplayerOwner(p.getGameProfile());
    }

    // ---------------------------------------------------------------- main

    public static void main(ServerPlayer player) {
        Gui.open(player, "Nightblock", 3, (page, p) -> {
            Profile pr = Profiles.get(p);
            page.set(4, Gui.icon(Items.AMETHYST_SHARD, pr.shards + " shards",
                    "Earned by surviving nights.", "Shards are kept forever, across runs and worlds."), null);
            page.set(10, Gui.icon(Items.NETHER_STAR, "Permanent Upgrades", "Spend shards on upgrades that last forever."), Menus::meta);
            page.set(12, Gui.icon(Items.CROSSBOW, "Starting Weapon", "Unlock weapons with shards and pick", "which one you start each run with."), Menus::loadout);
            page.set(14, Gui.icon(Items.CLOCK, "Ready for Nightfall", "Skip the rest of the day.", "Everyone has to agree."), pl -> {
                pl.closeContainer();
                Game.voteReady(pl);
            });
            page.set(16, Gui.icon(Items.BOOK, "Stats", "Best run: " + pr.bestNight + " nights", "Kills: " + pr.totalKills, "Runs finished: " + pr.runs), null);
            if (canManage(p)) {
                page.set(22, Gui.icon(Items.GOLDEN_APPLE, "Player Assist", "Quietly give a player a helping hand.", "Only the host and operators see this."), Menus::assistList);
            }
        });
    }

    // ---------------------------------------------------------------- permanent upgrades

    public static void meta(ServerPlayer player) {
        Gui.open(player, "Permanent Upgrades", 4, (page, p) -> {
            Profile pr = Profiles.get(p);
            page.set(4, Gui.icon(Items.AMETHYST_SHARD, pr.shards + " shards"), null);
            int slot = 10;
            for (Map.Entry<String, UpgradeDef> e : NbConfig.settings.metaUpgrades.entrySet()) {
                String id = e.getKey();
                UpgradeDef def = e.getValue();
                if (def == null) continue;
                int lvl = pr.level(id);
                boolean max = lvl >= def.maxLevel;
                int cost = def.cost(lvl);
                ItemStack icon = Gui.icon(def.icon, def.name + "  " + lvl + "/" + def.maxLevel, def.desc,
                        max ? "Fully upgraded" : "Next level: " + cost + " shards",
                        max ? null : (pr.shards >= cost ? "Click to buy" : "Not enough shards"));
                icon.setCount(Math.max(1, Math.min(64, lvl)));
                page.set(slot, icon, pl -> {
                    Profile q = Profiles.get(pl);
                    int cur = q.level(id);
                    int c = def.cost(cur);
                    if (cur >= def.maxLevel || q.shards < c) {
                        Gui.click(pl, false);
                        return;
                    }
                    q.shards -= c;
                    q.upgrades.put(id, cur + 1);
                    Profiles.save(pl.getUUID());
                    GameState gs = GameState.get(pl.server);
                    RunPlayer rp = gs.players.get(pl.getUUID());
                    if (rp != null && id.equals("second_wind")) rp.selfRevives++;
                    Game.applyAttributes(pl, gs);
                    gs.setDirty();
                    Gui.click(pl, true);
                });
                slot++;
                if (slot % 9 == 8) slot += 2;
            }
            page.set(31, Gui.icon(Items.ARROW, "Back"), Menus::main);
        });
    }

    // ---------------------------------------------------------------- starting weapon

    public static void loadout(ServerPlayer player) {
        Gui.open(player, "Starting Weapon", 4, (page, p) -> {
            Profile pr = Profiles.get(p);
            page.set(4, Gui.icon(Items.AMETHYST_SHARD, pr.shards + " shards"), null);
            int slot = 9;
            for (WeaponDef def : NbConfig.weapons) {
                if (def.shardCost <= 0 || slot >= 27) continue;
                ItemStack base = Weapons.create(def);
                if (base.isEmpty()) continue;
                boolean owned = pr.unlockedWeapons.contains(def.id);
                boolean selected = owned && def.id.equals(pr.loadout);
                ItemStack icon = Gui.decorate(base, def.name,
                        selected ? "Your starting weapon" : owned ? "Unlocked - click to start with this" : "Unlock: " + def.shardCost + " shards",
                        selected ? "Click to go back to the default" : null);
                page.set(slot++, icon, pl -> {
                    Profile q = Profiles.get(pl);
                    if (q.unlockedWeapons.contains(def.id)) {
                        q.loadout = def.id.equals(q.loadout) ? "" : def.id;
                    } else if (q.shards >= def.shardCost) {
                        q.shards -= def.shardCost;
                        q.unlockedWeapons.add(def.id);
                        q.loadout = def.id;
                    } else {
                        Gui.click(pl, false);
                        return;
                    }
                    Profiles.save(pl.getUUID());
                    Gui.click(pl, true);
                });
            }
            page.set(31, Gui.icon(Items.ARROW, "Back"), Menus::main);
        });
    }

    // ---------------------------------------------------------------- arsenal bench (emeralds)

    public static void arsenal(ServerPlayer player) {
        Gui.open(player, "Arsenal Bench", 6, (page, p) -> {
            Settings s = NbConfig.settings;
            GameState gs = GameState.get(p.server);
            page.set(4, Gui.icon(Items.EMERALD, Game.emeralds(p) + " emeralds",
                    "Top row: the weapons you carry.", "Click one to upgrade, refill or sell it.", "Bottom rows: weapons for sale."), null);

            // The weapons you carry, whatever is in your hand right now.
            int slot = 9;
            int refillAll = 0;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack st = p.getInventory().getItem(i);
                WeaponDef def = Weapons.of(st);
                if (def == null) continue;
                if (def.reserveAmmo > 0) refillAll += s.ammoRefillCost * Math.max(1, def.tier);
                if (slot >= 18) continue;
                final int inv = i;
                page.set(slot++, Gui.decorate(st.copy(), def.name, "Upgrade level " + Weapons.tier(st), "Click to upgrade, refill or sell."),
                        pl -> weapon(pl, inv));
            }
            if (slot == 9) {
                page.set(13, Gui.icon(Items.BARRIER, "No weapons", "You are not carrying a weapon."), null);
            } else {
                final int cost = refillAll;
                page.set(22, Gui.icon(Items.GUNPOWDER, "Refill All Ammo", "Tops up every weapon you carry.", "Cost: " + cost + " emeralds"), pl -> {
                    if (!Game.pay(pl, cost)) {
                        Gui.click(pl, false);
                        return;
                    }
                    for (ItemStack st : pl.getInventory().items) {
                        if (Weapons.refill(st) && st.getTag().getBoolean(Weapons.TAG_FALLBACK)) {
                            net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(pl, new ItemStack(Items.ARROW, 16));
                        }
                    }
                    Gui.click(pl, true);
                });
            }

            slot = 36;
            int night = gs.round + 1;
            for (WeaponDef def : NbConfig.weapons) {
                if (def.buyCost <= 0 || slot >= 54) continue;
                ItemStack base = Weapons.create(def);
                if (base.isEmpty()) continue;
                boolean open = night >= def.buyMinNight;
                ItemStack icon = Gui.decorate(base, "Buy " + def.name, open ? "Cost: " + def.buyCost + " emeralds" : "Available from night " + def.buyMinNight);
                page.set(slot++, icon, pl -> {
                    GameState g = GameState.get(pl.server);
                    if (g.round + 1 < def.buyMinNight || !Game.pay(pl, def.buyCost)) {
                        Gui.click(pl, false);
                        return;
                    }
                    Weapons.give(pl, def);
                    Gui.click(pl, true);
                });
            }
        });
    }

    /** Upgrade / refill / sell for one carried weapon, picked by inventory slot. */
    private static void weapon(ServerPlayer player, int inv) {
        Gui.open(player, "Arsenal Bench", 3, (page, p) -> {
            Settings s = NbConfig.settings;
            page.set(22, Gui.icon(Items.ARROW, "Back"), Menus::arsenal);
            ItemStack held = p.getInventory().getItem(inv);
            WeaponDef def = Weapons.of(held);
            if (def == null) {
                page.set(13, Gui.icon(Items.BARRIER, "That weapon is gone"), null);
                return;
            }
            int tier = Weapons.tier(held);
            page.set(4, Gui.decorate(held.copy(), def.name, "Upgrade level " + tier, Game.emeralds(p) + " emeralds"), null);

            if (tier >= s.weaponTierCosts.length) {
                page.set(11, Gui.icon(Items.ANVIL, "Upgrade " + def.name, "Fully upgraded."), null);
            } else {
                page.set(11, Gui.icon(Items.ANVIL, "Upgrade " + def.name, "Level " + tier + " -> " + (tier + 1),
                        "+" + (int) Math.round(s.tierDamageBonus * 100) + "% damage per level", "Also refills its ammo.",
                        "Cost: " + s.weaponTierCosts[tier] + " emeralds"), pl -> {
                    ItemStack st = pl.getInventory().getItem(inv);
                    int t = Weapons.tier(st);
                    if (Weapons.of(st) == null || t >= s.weaponTierCosts.length || !Game.pay(pl, s.weaponTierCosts[t])) {
                        Gui.click(pl, false);
                        return;
                    }
                    st.getOrCreateTag().putInt(Weapons.TAG_TIER, t + 1);
                    Weapons.refill(st);
                    pl.playNotifySound(SoundEvents.ANVIL_USE, SoundSource.MASTER, 0.6F, 1.2F);
                });
            }

            int refill = s.ammoRefillCost * Math.max(1, def.tier);
            page.set(13, Gui.icon(Items.GUNPOWDER, "Refill " + def.name, "Tops the reserve back up.", "Cost: " + refill + " emeralds"), pl -> {
                ItemStack st = pl.getInventory().getItem(inv);
                WeaponDef d = Weapons.of(st);
                if (d == null || !Game.pay(pl, s.ammoRefillCost * Math.max(1, d.tier))) {
                    Gui.click(pl, false);
                    return;
                }
                Weapons.refill(st);
                if (st.getTag().getBoolean(Weapons.TAG_FALLBACK)) {
                    net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(pl, new ItemStack(Items.ARROW, 16));
                }
                Gui.click(pl, true);
            });

            int carried = 0;
            for (ItemStack st : p.getInventory().items) if (Weapons.isWeapon(st)) carried++;
            int back = 5 * Math.max(1, def.tier);
            if (carried <= 1) {
                page.set(15, Gui.icon(Items.BARRIER, "Sell " + def.name, "This is your only weapon."), null);
            } else {
                page.set(15, Gui.icon(Items.EMERALD, "Sell " + def.name, "Pays back " + back + " emeralds.", "You lose the weapon."), pl -> {
                    ItemStack st = pl.getInventory().getItem(inv);
                    WeaponDef d = Weapons.of(st);
                    if (d == null) {
                        Gui.click(pl, false);
                        return;
                    }
                    st.shrink(1);
                    net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(pl, new ItemStack(Items.EMERALD, 5 * Math.max(1, d.tier)));
                    Gui.click(pl, true);
                    arsenal(pl);
                });
            }
        });
    }

    // ---------------------------------------------------------------- perk shrine (emeralds)

    public static void perks(ServerPlayer player) {
        Gui.open(player, "Perk Shrine", 3, (page, p) -> {
            GameState gs = GameState.get(p.server);
            RunPlayer rp = gs.players.get(p.getUUID());
            page.set(4, Gui.icon(Items.EMERALD, Game.emeralds(p) + " emeralds", "Perks last until the run ends."), null);
            int slot = 10;
            for (Map.Entry<String, PerkDef> e : NbConfig.settings.perks.entrySet()) {
                String id = e.getKey();
                PerkDef def = e.getValue();
                if (def == null || slot > 16) continue;
                boolean consumable = id.equals("second_wind");
                boolean owned = rp != null && (consumable ? rp.selfRevives > 0 : rp.perks.contains(id));
                ItemStack icon = Gui.icon(def.icon, def.name, def.desc,
                        consumable && rp != null ? "You have: " + rp.selfRevives : null,
                        owned && !consumable ? "Owned" : "Cost: " + def.cost + " emeralds");
                page.set(slot++, icon, pl -> {
                    GameState g = GameState.get(pl.server);
                    RunPlayer r = g.players.get(pl.getUUID());
                    if (r == null) return;
                    boolean has = consumable ? r.selfRevives >= 2 : r.perks.contains(id);
                    if (has || !Game.pay(pl, def.cost)) {
                        Gui.click(pl, false);
                        return;
                    }
                    if (consumable) r.selfRevives++;
                    else r.perks.add(id);
                    Game.applyAttributes(pl, g);
                    g.setDirty();
                    pl.playNotifySound(SoundEvents.GENERIC_DRINK, SoundSource.MASTER, 0.8F, 1.0F);
                });
            }
        });
    }

    // ---------------------------------------------------------------- mystery crate (emeralds)

    public static void mysteryCrate(ServerPlayer p, BlockPos pos) {
        Settings s = NbConfig.settings;
        int luck = Profiles.get(p).level("lucky");
        List<WeaponDef> pool = new ArrayList<>();
        List<Double> weights = new ArrayList<>();
        double total = 0;
        for (WeaponDef def : NbConfig.weapons) {
            if (def.crateWeight <= 0 || !Weapons.available(def)) continue;
            double w = def.crateWeight * (1.0 + 0.2 * luck * Math.max(0, def.tier - 1));
            pool.add(def);
            weights.add(w);
            total += w;
        }
        if (pool.isEmpty()) {
            Game.tell(p, "The crate is empty. (No crate weapons are configured.)", ChatFormatting.RED);
            return;
        }
        if (!Game.pay(p, s.mysteryCrateCost)) {
            Game.tell(p, "The crate wants " + s.mysteryCrateCost + " emeralds.", ChatFormatting.RED);
            Gui.click(p, false);
            return;
        }
        double r = Game.RNG.nextDouble() * total;
        WeaponDef pick = pool.get(pool.size() - 1);
        for (int i = 0; i < pool.size(); i++) {
            r -= weights.get(i);
            if (r <= 0) {
                pick = pool.get(i);
                break;
            }
        }
        Weapons.give(p, pick);
        ChatFormatting color = pick.tier >= 4 ? ChatFormatting.GOLD : pick.tier == 3 ? ChatFormatting.LIGHT_PURPLE : pick.tier == 2 ? ChatFormatting.AQUA : ChatFormatting.WHITE;
        Game.tell(p, "The crate gives you: " + pick.name, color);
        if (p.level() instanceof ServerLevel level) {
            level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.8F, 0.8F);
            level.playSound(null, pos, pick.tier >= 3 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.8F, 1.0F);
            level.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 30, 0.3, 0.4, 0.3, 0.5);
        }
    }

    // ---------------------------------------------------------------- assist (hidden handicap)

    public static void assistList(ServerPlayer player) {
        if (!canManage(player)) return;
        Gui.open(player, "Player Assist", 3, (page, p) -> {
            int slot = 0;
            for (ServerPlayer other : p.server.getPlayerList().getPlayers()) {
                if (slot >= 18) break;
                ItemStack head = new ItemStack(Items.PLAYER_HEAD);
                head.getOrCreateTag().putString("SkullOwner", other.getGameProfile().getName());
                int lvl = Profiles.get(other).assist;
                Gui.decorate(head, other.getGameProfile().getName(), "Assist: " + (lvl == 0 ? "off" : lvl + " / " + Game.MAX_ASSIST), "Click to change");
                UUID id = other.getUUID();
                page.set(slot++, head, pl -> assistSlider(pl, id));
            }
            page.set(22, Gui.icon(Items.ARROW, "Back"), Menus::main);
        });
    }

    public static void assistSlider(ServerPlayer player, UUID target) {
        if (!canManage(player)) return;
        Gui.open(player, "Assist Level", 3, (page, p) -> {
            Settings s = NbConfig.settings;
            Profile pr = Profiles.get(target);
            int lvl = pr.assist;
            ServerPlayer online = p.server.getPlayerList().getPlayer(target);
            String nowLine = lvl > 0 && s.assistDynamic && online != null
                    ? "Right now it is working at " + String.format("%.1f", Game.assist(online)) : null;
            page.set(4, Gui.icon(Items.GOLDEN_APPLE, pr.name + ": " + (lvl == 0 ? "off" : "level " + lvl),
                    "About " + (int) Math.round(s.assistDamageTakenPerLevel * lvl * 100) + "% less damage taken",
                    "About " + (int) Math.round(s.assistDamageDealtPerLevel * lvl * 100) + "% more damage dealt",
                    lvl > 0 && s.assistDynamic ? "Adapts by itself: more when hurt, swarmed," : null,
                    lvl > 0 && s.assistDynamic ? "recently downed or the last one standing;" : null,
                    lvl > 0 && s.assistDynamic ? "less when healthy and during the day." : null,
                    nowLine,
                    lvl > 0 ? "Slowly heals on their own" : null,
                    lvl > 0 && lvl >= s.assistVoidRescueLevel ? "Caught when they fall off the island" : null,
                    lvl >= s.assistNoHungerLevel ? "Never goes hungry" : null,
                    lvl >= s.assistFreeReviveLevel ? "Gets back up once per night for free" : null,
                    lvl > 0 ? "Monsters pick on them less" : null,
                    "They are never told about any of this."), null);
            for (int i = 0; i <= Game.MAX_ASSIST; i++) {
                int level = i;
                ItemStack pane = Gui.icon(i == 0 ? Items.WHITE_STAINED_GLASS_PANE : i <= lvl ? Items.LIME_STAINED_GLASS_PANE : Items.GRAY_STAINED_GLASS_PANE,
                        i == 0 ? "Off" : "Level " + i, i == lvl ? "Current" : "Click to set");
                pane.setCount(Math.max(1, i));
                page.set(9 + i, pane, pl -> {
                    Profiles.get(target).assist = level;
                    Profiles.save(target);
                    Gui.click(pl, true);
                });
            }
            page.set(22, Gui.icon(Items.ARROW, "Back"), Menus::assistList);
        });
    }
}
