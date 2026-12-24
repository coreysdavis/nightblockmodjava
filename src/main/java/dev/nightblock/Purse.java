package dev.nightblock;

import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Nine loose emeralds in the pockets become an emerald block by themselves (0.98.0), so a rich player's pockets do not
 * fill up. Everything that takes emeralds takes blocks as well and gives change (Game.pay). It waits while a chest or a
 * crafting table is open, so nothing moves under the mouse.
 */
final class Purse {
    @SubscribeEvent
    public void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 10 != 0) return;
        if (!NbConfig.settings.emeraldsToBlocks || p.isCreative() || p.isSpectator() || !p.isAlive()) return;
        if (p.containerMenu != p.inventoryMenu || !p.inventoryMenu.getCarried().isEmpty()) return;
        tidy(p.getInventory().items);
    }

    /** All or nothing: when the blocks would not fit, the emeralds stay as they are. */
    static boolean tidy(NonNullList<ItemStack> items) {
        int loose = 0;
        for (ItemStack st : items) if (plain(st, false)) loose += st.getCount();
        int blocks = loose / 9;
        if (blocks == 0) return false;
        int take = blocks * 9, room = 0;
        // What would be free afterwards: blocks go onto the stacks there are, then into empty places.
        int left = take;
        for (ItemStack st : items) {
            if (st.isEmpty()) room += 64;
            else if (plain(st, true)) room += st.getMaxStackSize() - st.getCount();
            else if (plain(st, false)) {
                int n = Math.min(left, st.getCount());
                left -= n;
                if (n == st.getCount()) room += 64;
            }
        }
        if (room < blocks) return false;
        for (int i = 0; i < items.size() && take > 0; i++) {
            ItemStack st = items.get(i);
            if (!plain(st, false)) continue;
            int n = Math.min(take, st.getCount());
            take -= n;
            st.shrink(n);
            if (st.isEmpty()) items.set(i, ItemStack.EMPTY);
        }
        for (ItemStack st : items) {
            if (blocks == 0) break;
            if (!plain(st, true)) continue;
            int n = Math.min(blocks, st.getMaxStackSize() - st.getCount());
            st.grow(n);
            blocks -= n;
        }
        for (int i = 0; i < items.size() && blocks > 0; i++) {
            if (!items.get(i).isEmpty()) continue;
            int n = Math.min(blocks, 64);
            items.set(i, new ItemStack(Items.EMERALD_BLOCK, n));
            blocks -= n;
        }
        return true;
    }

    private static boolean plain(ItemStack st, boolean block) {
        return st.is(block ? Items.EMERALD_BLOCK : Items.EMERALD) && !st.hasTag();
    }
}
