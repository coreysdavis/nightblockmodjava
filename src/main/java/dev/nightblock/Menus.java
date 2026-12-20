package dev.nightblock;

import dev.nightblock.GameState.RunPlayer;
import dev.nightblock.NbConfig.MobEntry;
import dev.nightblock.NbConfig.PerkDef;
import dev.nightblock.NbConfig.Settings;
import dev.nightblock.NbConfig.UpgradeDef;
import dev.nightblock.NbConfig.WeaponDef;
import dev.nightblock.Profiles.Profile;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import net.minecraftforge.registries.ForgeRegistries;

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
            page.set(4, Gui.icon(Items.NETHER_STAR, pr.shards + " stars",
                    "Earned by surviving nights.", "Stars are kept forever, across runs and worlds."), null);
            page.set(10, Gui.icon(Items.NETHER_STAR, "Permanent Upgrades", "Spend stars on upgrades that last forever."), Menus::meta);
            page.set(12, Gui.icon(Items.CROSSBOW, "Starting Weapon", "Unlock weapons with stars and pick", "which one you start each run with."), Menus::loadout);
            page.set(14, Game.votes()
                    ? Gui.icon(Items.CLOCK, "Ready for Nightfall", "Skip the rest of the day.",
                            NbConfig.settings.nightVoteShare >= 1.0 ? "Everyone has to agree." : "Enough of you have to agree.")
                    : Gui.icon(Items.CLOCK, "Nightfall", "Night falls at dusk.", "Use a Moon Amulet from a peddler", "to bring it on at once."), pl -> {
                pl.closeContainer();
                Game.voteReady(pl);
            });
            WeaponDef side = Weapons.byId(NbConfig.settings.sidearm);
            if (side != null && Weapons.available(side) && NbConfig.settings.sidearmCost > 0) {
                ItemStack icon = Weapons.create(side);
                if (!icon.isEmpty()) page.set(18, Gui.decorate(icon, "Buy a " + side.name, "Cost: " + NbConfig.settings.sidearmCost + " emeralds",
                        "Your knife is free; a pistol is cheap."), pl -> {
                    if (!Game.pay(pl, NbConfig.settings.sidearmCost)) {
                        Game.tell(pl, "A " + side.name + " costs " + NbConfig.settings.sidearmCost + " emeralds.", net.minecraft.ChatFormatting.RED);
                        Gui.click(pl, false);
                        return;
                    }
                    Weapons.give(pl, side);
                    Gui.click(pl, true);
                });
            }
            if (!spareBenches(GameState.get(p.server)).isEmpty())
                page.set(20, Gui.icon(Items.CRAFTING_TABLE, "Spare Workbenches", "Lost one, or want one more?",
                        "Buy another of any the block has given this run."), Menus::spares);
            page.set(16, Gui.icon(Items.BOOK, "Stats", "Best run: " + pr.bestNight + " nights", "Kills: " + pr.totalKills, "Runs finished: " + pr.runs), null);
            if (canManage(p)) {
                page.set(22, Gui.icon(Items.GOLDEN_APPLE, "Player Assist", "Quietly give a player a helping hand.", "Only the host and operators see this."), Menus::assistList);
                page.set(24, Gui.icon(Items.ZOMBIE_HEAD, "Monster Roster", "Choose which monsters come at night,", "including monsters from other mods.", "Only the host and operators see this."), pl -> roster(pl, 0));
            }
        });
    }

    // ---------------------------------------------------------------- permanent upgrades

    public static void meta(ServerPlayer player) {
        Gui.open(player, "Permanent Upgrades", 4, (page, p) -> {
            Profile pr = Profiles.get(p);
            page.set(4, Gui.icon(Items.NETHER_STAR, pr.shards + " stars"), null);
            int slot = 10;
            for (Map.Entry<String, UpgradeDef> e : NbConfig.settings.metaUpgrades.entrySet()) {
                String id = e.getKey();
                UpgradeDef def = e.getValue();
                if (def == null) continue;
                int lvl = pr.level(id);
                boolean max = lvl >= def.maxLevel;
                int cost = def.cost(lvl);
                ItemStack icon = Gui.icon(def.icon, def.name + "  " + lvl + "/" + def.maxLevel, def.desc,
                        max ? "Fully upgraded" : "Next level: " + cost + " stars",
                        max ? null : (pr.shards >= cost ? "Click to buy" : "Not enough stars"));
                icon.setCount(Math.max(1, Math.min(64, lvl)));
                if (Machines.relicStands(GameState.get(p.server))) {
                    // Bought at the star stands on Star Isle; the menu only shows where you are.
                    Gui.decorate(icon, def.name + "  " + lvl + "/" + def.maxLevel, def.desc, max ? "Fully upgraded" : "Next level: " + cost + " stars",
                            "Buy it at its star stand on Star Isle.");
                    page.set(slot, icon, null);
                } else page.set(slot, icon, pl -> Gui.click(pl, buyMeta(pl, id)));
                slot++;
                if (slot % 9 == 8) slot += 2;
            }
            page.set(31, Gui.icon(Items.ARROW, "Back"), Menus::main);
        });
    }

    /** Buys the next level of a permanent upgrade for shards (the star stands, or /nb menu). */
    static boolean buyMeta(ServerPlayer pl, String id) {
        UpgradeDef def = NbConfig.settings.metaUpgrades.get(id);
        if (def == null) return false;
        Profile q = Profiles.get(pl);
        int cur = q.level(id);
        int c = def.cost(cur);
        if (cur >= def.maxLevel || q.shards < c) return false;
        q.shards -= c;
        q.upgrades.put(id, cur + 1);
        Sfx.to(pl, "star_buy", 1.0F, 1.0F);
        Profiles.save(pl.getUUID());
        GameState gs = GameState.get(pl.server);
        RunPlayer rp = gs.players.get(pl.getUUID());
        if (rp != null && id.equals("second_wind")) rp.selfRevives++;
        Game.applyAttributes(pl, gs);
        gs.setDirty();
        return true;
    }

    // ---------------------------------------------------------------- starting weapon

    public static void loadout(ServerPlayer player) {
        Gui.open(player, "Starting Weapon", 4, (page, p) -> {
            Profile pr = Profiles.get(p);
            page.set(4, Gui.icon(Items.NETHER_STAR, pr.shards + " stars"), null);
            int slot = 9;
            for (WeaponDef def : NbConfig.weapons) {
                if (def.shardCost <= 0 || slot >= 27) continue;
                ItemStack base = Weapons.create(def);
                if (base.isEmpty()) continue;
                boolean owned = pr.unlockedWeapons.contains(def.id);
                boolean selected = owned && def.id.equals(pr.loadout);
                ItemStack icon = Gui.decorate(base, def.name,
                        selected ? "Your starting weapon" : owned ? "Unlocked - click to start with this" : "Unlock: " + def.shardCost + " stars",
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

            page.set(26, Gui.icon(Items.IRON_BARS, "Defences", "Sentry guns, guards, barricades and traps", "for when the horde gets too big to shoot."), Menus::defences);

            slot = 36;
            int night = gs.round + 1;
            boolean sells = GunBoards.benchSellsGuns(gs);
            if (!sells) page.set(40, Gui.icon(Items.PAINTING, "Guns are sold off the wall", "Look for the chalk boards on the sky islands.",
                    "Right-click a board to buy its gun,", "and again later to refill its ammo."), null);
            for (WeaponDef def : NbConfig.weapons) {
                if (!sells || def.buyCost <= 0 || slot >= 54) continue;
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

            if (!Machines.benchUpgrades(GameState.get(p.server))) {
                page.set(11, Gui.icon(Items.ANVIL, "Upgrades", "Upgrades are done at the Amplifier,", Machines.whereIs("amplifier")), null);
            } else if (tier >= s.weaponTierCosts.length) {
                page.set(11, Gui.icon(Items.ANVIL, "Upgrade " + def.name, "Fully upgraded."), null);
            } else {
                page.set(11, Gui.icon(Items.ANVIL, "Upgrade " + def.name, "Level " + tier + " -> " + (tier + 1),
                        "+" + (int) Math.round(s.tierDamageBonus * 100) + "% damage per level", "Also refills its ammo.",
                        "Cost: " + s.weaponTierCosts[tier] + " emeralds"), pl -> {
                    if (!upgrade(pl, inv)) Gui.click(pl, false);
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
            int back = NbConfig.settings.weaponSellPerTier * Math.max(1, def.tier);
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
                    net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(pl, new ItemStack(Items.EMERALD, NbConfig.settings.weaponSellPerTier * Math.max(1, d.tier)));
                    Gui.click(pl, true);
                    arsenal(pl);
                });
            }
        });
    }

    // ---------------------------------------------------------------- monster roster (host only)

    private static final String[] ABILITIES = {"", "bomber", "wailer", "armored", "caller", "bile", "pounce", "slam", "bridge"};
    private static final int[] WEIGHTS = {1, 3, 5, 10, 20, 40, 60};
    private static final double[] HEALTHS = {0.05, 0.1, 0.25, 0.5, 1.0, 1.5, 2.0, 3.0, 5.0, 8.0};
    private static final double[] DAMAGES = {0.5, 1.0, 1.5, 2.0, 3.0};
    private static final double[] SPEEDS = {0.8, 1.0, 1.15, 1.3};
    private static final int[] PAYS = {0, 1, 2, 3, 5, 10, 25, 40};

    private static ItemStack mobIcon(String entityId) {
        ResourceLocation rl = ResourceLocation.tryParse(entityId == null ? "" : entityId);
        if (rl != null && ForgeRegistries.ENTITY_TYPES.containsKey(rl)) {
            net.minecraft.world.item.SpawnEggItem egg = net.minecraftforge.common.ForgeSpawnEggItem.fromEntityType(ForgeRegistries.ENTITY_TYPES.getValue(rl));
            if (egg != null) return new ItemStack(egg);
            return new ItemStack(Items.ZOMBIE_HEAD);
        }
        return new ItemStack(Items.BARRIER);
    }

    private static String label(MobEntry e) {
        if (e.name != null && !e.name.isEmpty()) return e.name;
        ResourceLocation rl = ResourceLocation.tryParse(e.entity == null ? "" : e.entity);
        return rl != null && ForgeRegistries.ENTITY_TYPES.containsKey(rl) ? ForgeRegistries.ENTITY_TYPES.getValue(rl).getDescription().getString() : String.valueOf(e.entity);
    }

    private static String role(MobEntry e) {
        return e.boss ? "Boss" : e.pack ? "Pack night" : e.special ? "Special (only a few at once)" : "Common";
    }

    private static String abilityName(String a) {
        if (a == null || a.isEmpty()) return "none";
        return switch (a) {
            case "bomber" -> "Bomber - runs in and explodes";
            case "wailer" -> "Wailer - its scream speeds up the others";
            case "armored" -> "Armoured - armour soaks damage, then breaks";
            case "caller" -> "Caller - raises minions until it dies";
            case "bile" -> "Bile - leaves a poison cloud when it dies";
            case "pounce" -> "Pounce - leaps at you from far away";
            case "bridge" -> "Bridge - lays boards over the void for the others";
            case "slam" -> "Slam - smashes the ground around it";
            default -> a;
        };
    }

    /** Monster types that could join the waves but have no entry yet: other mods first, then vanilla. */
    public static List<ResourceLocation> addable() {
        return unlisted();
    }

    private static List<ResourceLocation> unlisted() {
        java.util.Set<String> used = new java.util.HashSet<>();
        for (MobEntry e : NbConfig.mobs) if (e != null && e.entity != null) used.add(e.entity);
        List<ResourceLocation> modded = new ArrayList<>();
        List<ResourceLocation> vanilla = new ArrayList<>();
        for (Map.Entry<net.minecraft.resources.ResourceKey<net.minecraft.world.entity.EntityType<?>>, net.minecraft.world.entity.EntityType<?>> en : ForgeRegistries.ENTITY_TYPES.getEntries()) {
            ResourceLocation id = en.getKey().location();
            net.minecraft.world.entity.MobCategory cat = en.getValue().getCategory();
            if (used.contains(id.toString())) continue;
            if (id.getNamespace().equals("geckolib") || en.getValue() == ModMobs.RISEN.get()) continue;
            if (id.getNamespace().equals("minecraft")) {
                String p = id.getPath();
                if (cat != net.minecraft.world.entity.MobCategory.MONSTER || p.equals("ender_dragon") || p.equals("wither") || p.equals("warden") || p.equals("giant")) continue;
                vanilla.add(id);
            } else if (cat != net.minecraft.world.entity.MobCategory.MISC) {
                modded.add(id);
            }
        }
        java.util.Comparator<ResourceLocation> byId = java.util.Comparator.comparing(ResourceLocation::toString);
        modded.sort(byId);
        vanilla.sort(byId);
        modded.addAll(vanilla);
        return modded;
    }

    /** Adds a wave entry for an entity type with careful defaults. Returns null when the id is not a known entity. */
    public static MobEntry addMob(ServerLevel level, ResourceLocation id) {
        if (id == null || !ForgeRegistries.ENTITY_TYPES.containsKey(id)) return null;
        MobEntry e = Balance.planFor(level, id);
        if (e == null) {
            // Not something the balancer would pick (passive, a prop...). Asked for by hand, so add it carefully anyway.
            e = new MobEntry();
            e.entity = id.toString();
            e.name = ForgeRegistries.ENTITY_TYPES.getValue(id).getDescription().getString();
            e.weight = 3;
            e.minRound = 3;
            e.special = true;
            e.emeralds = 3;
        }
        NbConfig.mobs.add(e);
        NbConfig.saveMobs();
        if (NbConfig.imported.add(id.toString())) NbConfig.saveImported();
        return e;
    }

    // ---------------------------------------------------------------- defences

    private static ItemStack shopIcon(NbConfig.ShopEntry e) {
        ResourceLocation item = ResourceLocation.tryParse(e.summon == null || e.summon.isEmpty() ? e.item : e.icon);
        if (e.summon != null && !e.summon.isEmpty()) {
            ResourceLocation ent = ResourceLocation.tryParse(e.summon);
            if (ent == null || !ForgeRegistries.ENTITY_TYPES.containsKey(ent)) return ItemStack.EMPTY;
            return new ItemStack(item != null && ForgeRegistries.ITEMS.containsKey(item) ? ForgeRegistries.ITEMS.getValue(item) : Items.IRON_BLOCK);
        }
        if (item == null || !ForgeRegistries.ITEMS.containsKey(item)) return ItemStack.EMPTY;
        ItemStack st = new ItemStack(ForgeRegistries.ITEMS.getValue(item), Math.max(1, e.count));
        if (e.nbt != null && !e.nbt.isEmpty()) {
            try {
                st.setTag(net.minecraft.nbt.TagParser.parseTag(e.nbt));
            } catch (Exception ignored) { }
        }
        return st;
    }

    public static void defences(ServerPlayer player) {
        Gui.open(player, "Defences", 4, (page, p) -> {
            GameState gs = GameState.get(p.server);
            int night = gs.round + 1;
            page.set(4, Gui.icon(Items.EMERALD, Game.emeralds(p) + " emeralds", "Things that fight, block or slow the horde for you."), null);
            int slot = 9;
            for (NbConfig.ShopEntry e : NbConfig.shop) {
                if (e == null || slot >= 27) continue;
                ItemStack stock = shopIcon(e);
                if (stock.isEmpty()) continue;
                boolean open = night >= e.minNight;
                ItemStack icon = Gui.decorate(stock.copy(), e.name, e.desc, open ? "Cost: " + e.cost + " emeralds" : "Available from night " + e.minNight);
                page.set(slot++, icon, pl -> buy(pl, e));
            }
            page.set(31, Gui.icon(Items.ARROW, "Back"), Menus::arsenal);
        });
    }

    /** Spare workbenches (0.45.1): any the block has given this run, so one lost - or a big crowd - is no end of it. */
    public static void spares(ServerPlayer player) {
        Gui.open(player, "Spare Workbenches", 3, (page, p) -> {
            GameState gs = GameState.get(p.server);
            page.set(4, Gui.icon(Items.EMERALD, Game.emeralds(p) + " emeralds", "Another of any workbench the block has given this run."), null);
            int slot = 10;
            for (ItemStack bench : spareBenches(gs)) {
                if (slot > 16) break;
                int cost = NbConfig.settings.stationSpareCost;
                page.set(slot++, Gui.decorate(bench.copy(), "Spare " + bench.getHoverName().getString(),
                        "Another one, in case yours is lost or you want one more.", "Cost: " + cost + " emeralds"), pl -> {
                    if (!Game.pay(pl, cost)) {
                        Gui.click(pl, false);
                        return;
                    }
                    net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(pl, bench.copy());
                    Gui.click(pl, true);
                });
            }
            page.set(22, Gui.icon(Items.ARROW, "Back"), Menus::main);
        });
    }

    /** The workbenches the block's milestone chests have given so far this run. */
    static java.util.List<ItemStack> spareBenches(GameState gs) {
        java.util.List<ItemStack> out = new java.util.ArrayList<>();
        for (int i = 0; i <= gs.phaseIdx && i < NbConfig.phases.size(); i++) {
            NbConfig.Phase ph = NbConfig.phases.get(i);
            if (ph == null || ph.milestoneLoot == null) continue;
            for (NbConfig.Loot l : ph.milestoneLoot) {
                if (l == null || l.item == null) continue;
                net.minecraft.world.item.Item it = ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse(l.item));
                if (it instanceof net.minecraft.world.item.BlockItem bi && bi.getBlock() instanceof ModContent.StationBlock
                        && out.stream().noneMatch(x -> x.is(it))) out.add(new ItemStack(it));
            }
        }
        return out;
    }

    /** A sky island's market stall. */
    public static void islandShop(ServerPlayer player, NbConfig.IslandDef d) {
        Gui.open(player, d.name, 4, (page, p) -> {
            page.set(4, Gui.icon(Items.EMERALD, Game.emeralds(p) + " emeralds", d.desc), null);
            int slot = 9;
            for (NbConfig.ShopEntry e : d.shop) {
                if (e == null || slot >= 27) continue;
                if (Game.votes() && "nightblock:moon_amulet".equals(e.item)) continue;   // nights come by vote on this server
                ItemStack stock = shopIcon(e);
                if (stock.isEmpty()) continue;
                page.set(slot++, Gui.decorate(stock.copy(), e.name, e.desc, "Cost: " + e.cost + " emeralds"), pl -> buy(pl, e));
            }
        });
    }

    /** One purchase from the Defences page or an island stall: an item, or a helper that appears next to you. */
    private static void buy(ServerPlayer pl, NbConfig.ShopEntry e) {
        GameState g = GameState.get(pl.server);
        boolean helper = e.summon != null && !e.summon.isEmpty();
        ServerLevel level = pl.serverLevel();
        if (g.round + 1 < e.minNight) {
            Gui.click(pl, false);
            return;
        }
        if (helper && level.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(net.minecraft.world.entity.Mob.class),
                x -> x.isAlive() && x.getTags().contains("nightblock_guard")).size() >= NbConfig.settings.maxGuards) {
            pl.displayClientMessage(Component.literal("You already have " + NbConfig.settings.maxGuards + " helpers.").withStyle(net.minecraft.ChatFormatting.RED), true);
            Gui.click(pl, false);
            return;
        }
        if (!Game.pay(pl, e.cost)) {
            Gui.click(pl, false);
            return;
        }
        if (helper) {
            net.minecraft.world.entity.Entity ent = ForgeRegistries.ENTITY_TYPES.getValue(ResourceLocation.tryParse(e.summon)).create(level);
            if (ent != null) {
                ent.moveTo(pl.getX(), pl.getY(), pl.getZ(), pl.getYRot(), 0);
                ent.addTag("nightblock_guard");
                ent.setCustomName(Component.literal(e.name).withStyle(net.minecraft.ChatFormatting.AQUA));
                if (ent instanceof net.minecraft.world.entity.animal.IronGolem golem) golem.setPlayerCreated(true);
                if (ent instanceof Wardens.Warden w) w.setUp(pl);
                if (ent instanceof net.minecraft.world.entity.Mob mob) mob.setPersistenceRequired();
                level.addFreshEntity(ent);
            }
        } else {
            net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(pl, shopIcon(e));
        }
        Gui.click(pl, true);
    }

    public static void roster(ServerPlayer player, int pageIndex) {
        if (!canManage(player)) return;
        Gui.open(player, "Monster Roster", 6, (page, p) -> {
            List<MobEntry> listed = new ArrayList<>(NbConfig.mobs);
            List<ResourceLocation> extra = unlisted();
            int total = listed.size() + extra.size();
            int pages = Math.max(1, (total + 44) / 45);
            int pg = Math.max(0, Math.min(pages - 1, pageIndex));
            for (int slot = 0; slot < 45; slot++) {
                int i = pg * 45 + slot;
                if (i >= total) break;
                if (i < listed.size()) {
                    MobEntry e = listed.get(i);
                    if (e == null) continue;
                    boolean on = e.weight > 0;
                    ItemStack icon = Gui.decorate(mobIcon(e.entity), label(e) + (on ? "" : "  (off)"),
                            e.entity, on ? "In the night waves" : "Switched off", "Role: " + role(e), "Ability: " + abilityName(e.ability),
                            "From night " + e.minRound, "Click to change");
                    if (on) icon.getOrCreateTag().putBoolean("NbOn", true);
                    page.set(slot, icon, pl -> rosterEntry(pl, e, pg));
                } else {
                    ResourceLocation id = extra.get(i - listed.size());
                    String nm = ForgeRegistries.ENTITY_TYPES.getValue(id).getDescription().getString();
                    ItemStack icon = Gui.decorate(mobIcon(id.toString()), nm + "  (not used)", id.toString(),
                            id.getNamespace().equals("minecraft") ? "Vanilla monster" : "From the mod \"" + id.getNamespace() + "\"", "Click to add it to the night waves");
                    page.set(slot, icon, pl -> {
                        MobEntry e = addMob(pl.serverLevel(), id);
                        if (e == null) Gui.click(pl, false);
                        else rosterEntry(pl, e, pg);
                    });
                }
            }
            page.set(47, Gui.icon(Items.HOPPER, "Add every monster from other mods", "Each one is placed by its own health, damage and speed:",
                    "weak ones early as common monsters, strong ones later", "as specials, the biggest as bosses.", "Ones you removed before are not added again."), pl -> {
                java.util.Map<String, Integer> added = Balance.importMod(pl.serverLevel(), "all");
                pl.displayClientMessage(Component.literal(added.isEmpty() ? "Nothing new to add." : "Added: " + added), false);
                Gui.click(pl, !added.isEmpty());
                roster(pl, pg);
            });
            if (pg > 0) page.set(45, Gui.icon(Items.ARROW, "Previous page"), pl -> roster(pl, pg - 1));
            page.set(49, Gui.icon(Items.BOOK, "Page " + (pg + 1) + " of " + pages, "First: the monsters in your list.", "After them: monsters you could add,", "other mods first.", "Click to go back."), Menus::main);
            if (pg < pages - 1) page.set(53, Gui.icon(Items.ARROW, "Next page"), pl -> roster(pl, pg + 1));
        });
    }

    private static int next(int[] a, int cur) {
        for (int i = 0; i < a.length; i++) if (a[i] > cur) return a[i];
        return a[0];
    }

    private static double next(double[] a, double cur) {
        for (int i = 0; i < a.length; i++) if (a[i] > cur + 1.0E-6) return a[i];
        return a[0];
    }

    public static void rosterEntry(ServerPlayer player, MobEntry e, int backPage) {
        if (!canManage(player)) return;
        Gui.open(player, "Monster Roster", 4, (page, p) -> {
            page.set(31, Gui.icon(Items.ARROW, "Back"), pl -> roster(pl, backPage));
            if (!NbConfig.mobs.contains(e)) {
                page.set(13, Gui.icon(Items.BARRIER, "This entry is gone", "The mob list was reloaded or the entry removed."), null);
                return;
            }
            boolean on = e.weight > 0;
            String nm = label(e);
            page.set(4, Gui.decorate(mobIcon(e.entity), nm, e.entity, "Changes are saved to mobs.json straight away."), null);
            java.util.function.Consumer<ServerPlayer> saved = pl -> {
                NbConfig.saveMobs();
                Gui.click(pl, true);
            };
            page.set(10, Gui.icon(on ? Items.LIME_DYE : Items.GRAY_DYE, on ? "In the night waves" : "Switched off", "Click to switch " + (on ? "off" : "on")), pl -> {
                e.weight = e.weight > 0 ? -e.weight : e.weight < 0 ? -e.weight : 5;
                saved.accept(pl);
            });
            page.set(11, Gui.icon(Items.IRON_SWORD, "Role: " + role(e), "Common: any number at once.", "Special: only a few alive at once.",
                    "Boss: only on boss nights.", "Pack night: only on pack nights.", "Click to change"), pl -> {
                if (e.boss) { e.boss = false; e.pack = true; e.special = false; }
                else if (e.pack) { e.pack = false; e.special = false; }
                else if (e.special) { e.special = false; e.boss = true; }
                else e.special = true;
                saved.accept(pl);
            });
            page.set(12, Gui.icon(Items.BLAZE_POWDER, "Ability: " + abilityName(e.ability), "An extra trick this monster gets.", "Click for the next one"), pl -> {
                String cur = e.ability == null ? "" : e.ability;
                int at = 0;
                for (int i = 0; i < ABILITIES.length; i++) if (ABILITIES[i].equals(cur)) at = i;
                e.ability = ABILITIES[(at + 1) % ABILITIES.length];
                saved.accept(pl);
            });
            page.set(13, Gui.icon(Items.CLOCK, "First night: " + e.minRound, "It does not appear before this night.", "Click: one later (back to 1 after 20)"), pl -> {
                e.minRound = e.minRound >= 20 ? 1 : e.minRound + 1;
                saved.accept(pl);
            });
            page.set(14, Gui.icon(Items.WHEAT_SEEDS, "How common: " + Math.abs(e.weight), "Plain zombies are 60.", "Click to change"), pl -> {
                int w = next(WEIGHTS, Math.abs(e.weight));
                e.weight = e.weight < 0 ? -w : w;
                saved.accept(pl);
            });
            page.set(15, Gui.icon(Items.IRON_CHESTPLATE, "Health: x" + e.healthMult, "Click to change"), pl -> {
                e.healthMult = next(HEALTHS, e.healthMult);
                saved.accept(pl);
            });
            page.set(16, Gui.icon(Items.DIAMOND_SWORD, "Damage: x" + e.damageMult, "Click to change"), pl -> {
                e.damageMult = next(DAMAGES, e.damageMult);
                saved.accept(pl);
            });
            page.set(19, Gui.icon(Items.FEATHER, "Speed: x" + e.speedMult, "Click to change"), pl -> {
                e.speedMult = next(SPEEDS, e.speedMult);
                saved.accept(pl);
            });
            page.set(20, Gui.icon(Items.EMERALD, "Emeralds per kill: " + e.emeralds, "Click to change"), pl -> {
                e.emeralds = next(PAYS, e.emeralds);
                saved.accept(pl);
            });
            page.set(22, Gui.icon(Items.ENDER_EYE, "Try it now", "Spawns one near you so you can see it.", "Abilities only run during a night."), pl -> {
                ServerLevel level = pl.server.overworld();
                GameState gs = GameState.get(pl.server);
                Gui.click(pl, Game.spawnEntry(level, gs, Game.targets(level, gs), e, e.boss));
            });
            page.set(25, Gui.icon(Items.LAVA_BUCKET, "Remove from the list", "Deletes this entry from mobs.json.", "Switching it off is usually enough."), pl -> {
                NbConfig.mobs.remove(e);
                NbConfig.saveMobs();
                Gui.click(pl, true);
                roster(pl, backPage);
            });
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
                    if (!buyPerk(pl, id)) Gui.click(pl, false);
                });
            }
        });
    }

    /** Buys a perk for emeralds (the Perk Shrine and the perk machines). */
    static boolean buyPerk(ServerPlayer pl, String id) {
        PerkDef def = NbConfig.settings.perks.get(id);
        GameState g = GameState.get(pl.server);
        RunPlayer r = g.players.get(pl.getUUID());
        if (def == null || r == null) return false;
        boolean consumable = id.equals("second_wind");
        boolean has = consumable ? r.selfRevives >= 2 : r.perks.contains(id);
        if (has || !Game.pay(pl, def.cost)) return false;
        if (consumable) r.selfRevives++;
        else r.perks.add(id);
        Game.applyAttributes(pl, g);
        g.setDirty();
        pl.playNotifySound(SoundEvents.GENERIC_DRINK, SoundSource.MASTER, 0.5F, 1.0F);
        Sfx.to(pl, "perk_buy", 1.0F, 1.0F);
        Game.tell(pl, def.name + ": " + def.desc, ChatFormatting.GREEN);
        return true;
    }

    /** Upgrades the weapon in an inventory slot by one level (the Amplifier, or the bench when allowed). */
    static boolean upgrade(ServerPlayer pl, int inv) {
        Settings s = NbConfig.settings;
        ItemStack st = pl.getInventory().getItem(inv);
        int t = Weapons.tier(st);
        if (Weapons.of(st) == null || t >= s.weaponTierCosts.length || !Game.pay(pl, s.weaponTierCosts[t])) return false;
        st.getOrCreateTag().putInt(Weapons.TAG_TIER, t + 1);
        Weapons.name(st);
        Weapons.refill(st);
        Sfx.to(pl, "workshop_buy", 1.0F, 1.0F);
        return true;
    }

    // ---------------------------------------------------------------- mystery crate (emeralds)

    public static void mysteryCrate(ServerPlayer p, BlockPos pos) {
        mysteryRoll(p, pos, "crate");
    }

    /** One roll of the crate or the box: pays, gives a weapon. False if nothing happened. */
    /** The weapons a roll can give (crateWeight > 0 and available). */
    static List<WeaponDef> mysteryPool() {
        List<WeaponDef> pool = new ArrayList<>();
        for (WeaponDef def : NbConfig.weapons) if (def.crateWeight > 0 && Weapons.available(def)) pool.add(def);
        return pool;
    }

    /** One weighted pick for a player, against the gun in their hand, or null if nothing can be rolled. */
    static WeaponDef mysteryPick(ServerPlayer p) {
        return mysteryPick(Profiles.get(p).level("lucky"), Weapons.of(p.getMainHandItem()), Game.RNG, mysteryPool());
    }

    /**
     * The box against the gun being traded in: first a band is chosen, better (a higher tier) boxUpChance, the same tier
     * boxSameChance, worse boxDownChance; with nothing better, that share goes to the same tier, and an empty band's
     * share is spread over the rest. Then a weapon in the band by its crateWeight (Lucky tilts towards the best). The
     * same gun never comes back. So over many rolls the box trends to a trade-up. Empty-handed, everything is better.
     */
    static WeaponDef mysteryPick(int luck, WeaponDef held, java.util.Random rng, List<WeaponDef> pool) {
        Settings s = NbConfig.settings;
        double[] w = new double[pool.size()];
        int[] band = new int[pool.size()];
        double[] sum = new double[3];
        for (int i = 0; i < pool.size(); i++) {
            WeaponDef d = pool.get(i);
            if (held != null && d.id.equals(held.id)) continue;
            w[i] = d.crateWeight * (1.0 + 0.2 * luck * Math.max(0, d.tier - 1));
            int ht = held == null ? 0 : held.tier;
            band[i] = d.tier > ht ? 0 : d.tier == ht ? 1 : 2;
            sum[band[i]] += w[i];
        }
        double[] chance = {s.boxUpChance, s.boxSameChance, s.boxDownChance};
        if (sum[0] <= 0) {
            chance[1] += chance[0];
            chance[0] = 0;
        }
        double total = 0;
        for (int b = 0; b < 3; b++) if (sum[b] > 0) total += chance[b];
        if (total <= 0) return null;
        double r = rng.nextDouble() * total;
        WeaponDef last = null;
        for (int i = 0; i < pool.size(); i++) {
            if (w[i] <= 0) continue;
            double p = chance[band[i]] * w[i] / sum[band[i]];
            if (p <= 0) continue;
            last = pool.get(i);
            r -= p;
            if (r <= 0) return last;
        }
        return last;
    }

    /** Large-sample odds per traded-in gun, for /nb debug boxodds. */
    static List<String> mysteryOdds(int samples) {
        List<String> out = new ArrayList<>();
        java.util.Random rng = new java.util.Random(1);
        List<WeaponDef> pool = mysteryPool();
        List<WeaponDef> held = new ArrayList<>();
        held.add(null);
        for (WeaponDef d : NbConfig.weapons) if (Weapons.available(d)) held.add(d);
        for (WeaponDef h : held) {
            int up = 0, same = 0, down = 0;
            double tierSum = 0;
            for (int i = 0; i < samples; i++) {
                WeaponDef d = mysteryPick(0, h, rng, pool);
                if (d == null) continue;
                tierSum += d.tier;
                int ht = h == null ? 0 : h.tier;
                if (d.tier > ht) up++; else if (d.tier == ht) same++; else down++;
            }
            out.add(String.format("%-12s tier %d -> avg %.2f  up %d%%  same %d%%  down %d%%", h == null ? "(empty hand)" : h.id,
                    h == null ? 0 : h.tier, tierSum / samples, 100 * up / samples, 100 * same / samples, 100 * down / samples));
        }
        return out;
    }

    static boolean mysteryRoll(ServerPlayer p, BlockPos pos, String what) {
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
            Game.tell(p, "The " + what + " is empty. (No crate weapons are configured.)", ChatFormatting.RED);
            return false;
        }
        if (!Game.pay(p, s.mysteryCrateCost)) {
            Game.tell(p, "The " + what + " wants " + s.mysteryCrateCost + " emeralds.", ChatFormatting.RED);
            Gui.click(p, false);
            return false;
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
        Game.tell(p, "The " + what + " gives you: " + pick.name, color);
        if (p.level() instanceof ServerLevel level) {
            level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.8F, 0.8F);
            level.playSound(null, pos, pick.tier >= 3 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.8F, 1.0F);
            level.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 30, 0.3, 0.4, 0.3, 0.5);
        }
        return true;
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
