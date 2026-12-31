package dev.nightblock;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Sort (0.183.0): the inventory screen's Sort button puts the pack (not the hotbar, armour or off hand) in order on the
 * server: stacks of the same thing are joined, then guns, their ammo and attachments, grenades, other weapons, tools,
 * emeralds, keys and keepsakes, food and medicine, odds and ends, and blocks last. Within a sort, by name.
 */
final class InvSort {
    private InvSort() {}

    /** The pack: the 27 slots above the hotbar. */
    private static final int FIRST = 9, LAST = 35;

    private static final Set<String> KEEPSAKES = Set.of("old_key", "gate_key_turn", "tarot_card", "moon_amulet", "night_bone",
            "coil_offering", "moon_dust", "attachment_case", "sentry_kit", "midwife_sack");

    static void sort(ServerPlayer p) {
        // 0.185.0: also with a chest open (ChestSort's "sort my pack" button)
        if (p.isSpectator() || !p.isAlive() || p.containerMenu != p.inventoryMenu && !ChestSort.sortable(p.containerMenu)) return;
        List<ItemStack> items = p.getInventory().items;
        List<ItemStack> all = joinAndSort(items.subList(FIRST, LAST + 1));
        for (int i = FIRST; i <= LAST; i++) {
            int k = i - FIRST;
            items.set(i, k < all.size() ? all.get(k) : ItemStack.EMPTY);
        }
        p.containerMenu.broadcastChanges();
    }

    /** Copies of the stacks given, the same things joined into full stacks, in the sorting order. */
    static List<ItemStack> joinAndSort(List<ItemStack> stacks) {
        List<ItemStack> all = new ArrayList<>();
        for (ItemStack st : stacks) {
            if (st.isEmpty()) continue;
            ItemStack left = st.copy();
            for (ItemStack into : all) {                       // join it to a stack of the same thing with room
                if (left.isEmpty()) break;
                if (ItemStack.isSameItemSameTags(into, left) && into.getCount() < into.getMaxStackSize()) {
                    int move = Math.min(left.getCount(), into.getMaxStackSize() - into.getCount());
                    into.grow(move);
                    left.shrink(move);
                }
            }
            if (!left.isEmpty()) all.add(left);
        }
        all.sort(Comparator.comparingInt(InvSort::group)
                .thenComparing(st -> st.getHoverName().getString())
                .thenComparing(st -> BuiltInRegistries.ITEM.getKey(st.getItem()).toString())
                .thenComparingInt(ItemStack::getDamageValue)
                .thenComparing(Comparator.comparingInt(ItemStack::getCount).reversed()));
        return all;
    }

    /** Which shelf a thing goes on: lower comes first. */
    static int group(ItemStack st) {
        Item it = st.getItem();
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(it);
        String ns = id.getNamespace(), path = id.getPath();
        if (ns.equals("tacz")) {
            if (path.contains("gun")) return 0;
            if (path.contains("ammo")) return 1;
            return 2;                                          // attachments and the rest of TaCZ
        }
        if (it instanceof Grenades.GrenadeItem || it instanceof EclipseGrenades.Nade) return 3;
        if (it instanceof SwordItem || it instanceof ProjectileWeaponItem || it instanceof TridentItem
                || ns.equals(Nightblock.MODID) && (path.equals("night_knife") || path.equals("sparkcaster") || path.equals("frostbloom"))) return 4;
        if (it instanceof DiggerItem || it instanceof ShearsItem || it instanceof FishingRodItem || it instanceof FlintAndSteelItem
                || path.equals("surveyors_rod")) return 5;
        if (it == Items.EMERALD || it == Items.EMERALD_BLOCK) return 6;
        if (ns.equals(Nightblock.MODID) && (KEEPSAKES.contains(path) || path.startsWith("powerup_"))) return 7;
        if (st.isEdible() || it instanceof PotionItem || it instanceof MilkBucketItem || path.equals("psycoke")) return 8;
        if (it instanceof BlockItem && !(it instanceof ItemNameBlockItem)) return 10;   // string and seeds are not "blocks"
        return 9;
    }
}
