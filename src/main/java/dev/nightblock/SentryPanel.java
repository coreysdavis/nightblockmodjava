package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** The Sentry Gun's panel (0.42.0): refill, mend, upgrades, pack up. Opened by right-clicking a Sentry empty-handed. */
final class SentryPanel {
    private SentryPanel() {}

    private static final net.minecraft.world.level.ItemLike[] ICONS = {Items.SPYGLASS, Items.HOPPER, Items.PACKED_ICE, Items.BARREL, Items.IRON_BLOCK};
    private static final String[] WHAT = {
            "Shoots further: +%s blocks a level.",
            "Shoots faster: %s fewer ticks between shots a level.",
            "Its hits slow monsters down.",
            "Holds %s more shots a level.",
            "Hits harder: +%s damage a shot a level."};

    static void open(ServerPlayer player, ModMobs.Sentry sentry) {
        Gui.open(player, "Sentry Gun", 3, (page, p) -> {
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
                    case 0 -> fmt(s.sentryRangePerLevel);
                    case 1 -> String.valueOf(s.sentryIntervalPerLevel);
                    case 3 -> String.valueOf(s.sentryAmmoPerDrum);
                    case 4 -> fmt(s.sentryDamagePerLevel);
                    default -> "";
                });
                page.set(13 + i, Gui.icon(ICONS[i], upgradeName(i) + "  " + lvl + "/" + max, what,
                        cost < 0 ? "Fully upgraded." : "Next level: " + cost + " emeralds"), q -> sentry.upgrade(q, u));
            }
            page.set(22, Gui.icon(ModMobs.SENTRY_KIT.get(), "Pack it up", "Back into your pockets, upgrades and all.",
                    "Shortcut: sneak + right-click."), q -> {
                q.closeContainer();
                net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(q, sentry.packed());
                sentry.discard();
                q.displayClientMessage(net.minecraft.network.chat.Component.literal("Sentry packed up.").withStyle(ChatFormatting.GRAY), true);
            });
        });
    }

    private static String upgradeName(int i) {
        return ModMobs.Sentry.UPGRADE_NAMES[i];
    }

    private static String fmt(double d) {
        return d == Math.rint(d) ? String.valueOf((int) d) : String.valueOf(d);
    }
}
