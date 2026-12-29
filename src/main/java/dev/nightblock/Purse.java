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
        if (sweep(p)) return;
        if (!NbConfig.settings.emeraldsToBlocks || p.isCreative() || p.isSpectator() || !p.isAlive()) return;
        if (p.containerMenu != p.inventoryMenu || !p.inventoryMenu.getCarried().isEmpty()) return;
        tidy(p.getInventory().items);
    }

    // ------------------------------------------------------------------ the Miser's Purse (0.178.0): gear that holds them all

    static final int HANDFUL = 10;

    private static GameState.RunPlayer wearer(ServerPlayer p) {
        GameState.RunPlayer rp = GameState.get(p.server).players.get(p.getUUID());
        return rp != null && Gear.Kind.PURSE.id.equals(rp.gear) ? rp : null;
    }

    static int in(ServerPlayer p) {
        GameState.RunPlayer rp = wearer(p);
        return rp == null ? 0 : rp.purse;
    }

    /** Takes up to that many out to pay with; how many it was. */
    static int take(ServerPlayer p, int want) {
        GameState.RunPlayer rp = wearer(p);
        int n = rp == null ? 0 : Math.min(want, rp.purse);
        if (n > 0) {
            rp.purse -= n;
            GameState.get(p.server).setDirty();
        }
        return n;
    }

    /** What lies in the pockets goes into the purse; not what is in hand (to give away, or to feed a Sentry). True: they wear one. */
    private static boolean sweep(ServerPlayer p) {
        GameState.RunPlayer rp = wearer(p);
        if (rp == null) return false;
        if (p.isCreative() || p.isSpectator() || !p.isAlive() || Trials.trying(p) || p.containerMenu != p.inventoryMenu || !p.inventoryMenu.getCarried().isEmpty()) return true;
        NonNullList<ItemStack> items = p.getInventory().items;
        int n = 0;
        for (int i = 0; i < items.size(); i++) {
            ItemStack st = items.get(i);
            if (i == p.getInventory().selected || !plain(st, false) && !plain(st, true)) continue;
            n += st.getCount() * (plain(st, true) ? 9 : 1);
            items.set(i, ItemStack.EMPTY);
        }
        if (n > 0) {
            rp.purse += n;
            GameState.get(p.server).setDirty();
        }
        return true;
    }

    /** The gear key: a handful comes out, into an empty hand, else thrown in front of them (for a friend). */
    static void handful(ServerPlayer p, GameState gs, GameState.RunPlayer rp) {
        int n = Math.min(HANDFUL, rp.purse);
        if (n <= 0 || Trials.trying(p)) return;
        rp.purse -= n;
        gs.setDirty();
        ItemStack out = new ItemStack(Items.EMERALD, n), hand = p.getMainHandItem();
        if (hand.isEmpty() && !Gear.drawn(p)) p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, out);
        else if (plain(hand, false) && hand.getCount() + n <= hand.getMaxStackSize()) hand.grow(n);
        else p.drop(out, false, true);
        p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.BONE_BLOCK_HIT, net.minecraft.sounds.SoundSource.PLAYERS, 0.7F, 0.7F);
    }

    /** It comes off: all of it goes back into the pockets, as blocks and what is left over. */
    static void empty(ServerPlayer p, GameState.RunPlayer rp) {
        int n = rp.purse;
        rp.purse = 0;
        for (int b = n / 9; b > 0; b -= 64) net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Items.EMERALD_BLOCK, Math.min(64, b)));
        if (n % 9 > 0) net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Items.EMERALD, n % 9));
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
