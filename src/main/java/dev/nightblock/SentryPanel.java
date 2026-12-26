package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** The Sentry Gun's panel (0.42.0): refill, mend, upgrades, pack up. Opened by right-clicking a Sentry empty-handed. */
final class SentryPanel {
    private SentryPanel() {}

    private static final net.minecraft.world.level.ItemLike[] ICONS = {Items.SPYGLASS, Items.HOPPER, Items.PACKED_ICE, Items.BARREL, Items.IRON_BLOCK, Items.IRON_CHESTPLATE};
    private static final String[] WHAT = {
            "Shoots further: +%s blocks a level.",
            "Shoots faster: %s shots a second now.",
            "Its hits slow monsters down.",
            "Holds %s more shots a level.",
            "Hits harder: +%s damage a shot a level.",
            "Tougher: +%s health a level."};

    static void open(ServerPlayer player, ModMobs.Sentry sentry) {
        Gui.open(player, sentry.kindName() + " Sentry", 3, (page, p) -> {
            if (!sentry.isAlive()) {
                p.closeContainer();
                return;
            }
            NbConfig.Settings s = NbConfig.settings;
            int refill = sentry.refillCost(), mend = sentry.repairCost();
            page.set(10, Gui.icon(Items.GUNPOWDER, "Refill ammo", "Ammo: " + sentry.ammo() + " / " + sentry.maxAmmo(),
                    refill == 0 ? "The drum is full." : "Cost: " + refill + " emeralds", "Shortcut: right-click it holding emeralds."),
                    q -> sentry.refill(q));
            page.set(11, Gui.icon(Items.IRON_INGOT, "Mend", "Health: " + (int) Math.ceil(sentry.getHealth()) + " / " + (int) sentry.getMaxHealth(),
                    mend == 0 ? "It is in one piece." : "Cost: " + mend + " emeralds", "Or right-click it holding iron ingots."),
                    q -> sentry.repair(q));
            for (int i = 0; i < ModMobs.Sentry.UPGRADES.length; i++) {
                final int u = i;
                int lvl = sentry.level(i), max = ModMobs.Sentry.upgradeLevels(i), cost = sentry.upgradeCost(i);
                String what = String.format(WHAT[i], switch (i) {
                    case 0 -> fmt(Math.round(s.sentryRangePerLevel * sentry.def().rangeMult * 10) / 10.0);
                    case 1 -> fmt(Math.round(200.0 / sentry.interval()) / 10.0);
                    case 3 -> String.valueOf(s.sentryAmmoPerDrum);
                    case 4 -> fmt(Math.round(s.sentryDamagePerLevel * sentry.def().damageMult * 10) / 10.0);
                    case 5 -> fmt(s.sentryPlatingPerLevel);
                    default -> "";
                });
                page.set(i < 5 ? 13 + i : 12, Gui.icon(ICONS[i], upgradeName(i) + "  " + lvl + "/" + max, what,
                        cost < 0 ? "Fully upgraded." : "Next level: " + cost + " emeralds"), q -> sentry.upgrade(q, u));
            }
            page.set(4, Gui.icon(Items.BOOK, sentry.kindName(), about(sentry)), q -> {});
            page.set(22, Gui.icon(ModMobs.SENTRY_KIT.get(), "Pack it up", "Back into your pockets, upgrades and all.",
                    "Shortcut: sneak + right-click."), q -> {
                q.closeContainer();
                net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(q, sentry.packed());
                sentry.discard();
                q.displayClientMessage(net.minecraft.network.chat.Component.literal("Sentry packed up.").withStyle(ChatFormatting.GRAY), true);
            });
        });
    }

    /** What its kind is good at, and its numbers now. */
    private static String[] about(ModMobs.Sentry sentry) {
        NbConfig.SentryKind d = sentry.def();
        int nights = GameState.get(sentry.getServer()).round;
        String what = d.splashRadius > 0 ? "Lobs shells that blast every monster near where they land. It cannot hit anything closer than " + fmt(d.minRange) + " blocks."
                : d.armorPierce > 0 || d.knockback > 0 ? "Heavy shots that go through armour and knock monsters back."
                : "Quick light shots, and it swings to the next monster at once.";
        return new String[]{what, "Damage " + fmt(Math.round(sentry.shotDamage(nights) * 10) / 10.0) + " a shot, "
                + fmt(Math.round(200.0 / sentry.interval()) / 10.0) + " shots a second, range " + fmt(Math.round(sentry.range() * 10) / 10.0) + "."};
    }

    private static String upgradeName(int i) {
        return ModMobs.Sentry.UPGRADE_NAMES[i];
    }

    private static String fmt(double d) {
        return d == Math.rint(d) ? String.valueOf((int) d) : String.valueOf(d);
    }
}
