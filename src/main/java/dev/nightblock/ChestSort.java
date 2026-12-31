package dev.nightblock;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Chest buttons (0.185.0): with a chest, barrel, ender chest, chest boat or cart, or shulker box open, a row of small
 * buttons by its name (ChestSortClient) does, on the server:
 * <ul>
 * <li>SORT - put the chest in order, the same order as the pack's Sort button (InvSort);</li>
 * <li>DEPOSIT - put the whole pack (not the hotbar) into the chest;</li>
 * <li>MATCHING - put in only the pack's things the chest already holds;</li>
 * <li>RESTOCK - top up every stack you carry (hotbar too) from the chest;</li>
 * <li>TAKE - take everything out, into the pack and hotbar, as far as there is room;</li>
 * <li>PACK - sort your own pack, with the chest still open.</li>
 * </ul>
 * Only plain storage counts: Nightblock's own screens (Gui, the Pack Frame) are chest screens too, but not plain ones,
 * so the server tells the client which open screen may have the buttons.
 */
final class ChestSort {
    private ChestSort() {}

    static final byte SORT = 0, DEPOSIT = 1, MATCHING = 2, RESTOCK = 3, TAKE = 4, PACK = 5;

    /** A plain storage menu: exactly a chest's or a shulker box's, not one of the mod's own chest-shaped screens. */
    static boolean sortable(AbstractContainerMenu m) {
        return m != null && (m.getClass() == ChestMenu.class || m.getClass() == ShulkerBoxMenu.class);
    }

    @SubscribeEvent
    public static void onOpen(PlayerContainerEvent.Open e) {
        if (e.getEntity() instanceof ServerPlayer p && !p.isSpectator() && sortable(e.getContainer()))
            Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Net.ChestSortable(e.getContainer().containerId));
    }

    static void act(ServerPlayer p, int containerId, byte what) {
        AbstractContainerMenu m = p.containerMenu;
        if (p.isSpectator() || !p.isAlive() || m.containerId != containerId || !sortable(m) || !m.getCarried().isEmpty()) return;
        List<Slot> chest = new ArrayList<>(), pack = new ArrayList<>(), hotbar = new ArrayList<>();
        for (Slot s : m.slots) {
            if (!(s.container instanceof Inventory)) chest.add(s);
            else if (s.getContainerSlot() < 9) hotbar.add(s);
            else if (s.getContainerSlot() < 36) pack.add(s);
        }
        switch (what) {
            case SORT -> sortChest(p, chest);
            case DEPOSIT -> { for (Slot s : pack) moveOut(p, s, chest, false); }
            case MATCHING -> { for (Slot s : pack) moveOut(p, s, chest, true); }
            case RESTOCK -> restock(p, chest, hotbar, pack);
            case TAKE -> {
                List<Slot> mine = new ArrayList<>(hotbar);
                mine.addAll(pack);
                for (Slot s : chest) moveOut(p, s, mine, false);
            }
            case PACK -> { InvSort.sort(p); return; }
            default -> { return; }
        }
        m.broadcastChanges();
    }

    private static void sortChest(ServerPlayer p, List<Slot> chest) {
        List<ItemStack> now = new ArrayList<>();
        for (Slot s : chest) now.add(s.getItem());
        List<ItemStack> sorted = InvSort.joinAndSort(now);
        int k = 0;
        for (Slot s : chest) s.set(k < sorted.size() ? sorted.get(k++) : ItemStack.EMPTY);
    }

    /** Moves what is in one slot into others: onto stacks of the same thing first, then into empty slots. */
    private static void moveOut(ServerPlayer p, Slot from, List<Slot> into, boolean onlyMatching) {
        if (!from.hasItem() || !from.mayPickup(p)) return;
        ItemStack st = from.getItem().copy();
        if (onlyMatching && into.stream().noneMatch(s -> ItemStack.isSameItemSameTags(s.getItem(), st))) return;
        for (int pass = 0; pass < 2 && !st.isEmpty(); pass++) {
            for (Slot s : into) {
                if (st.isEmpty()) break;
                ItemStack there = s.getItem();
                if (pass == 0 ? there.isEmpty() || !ItemStack.isSameItemSameTags(there, st) : !there.isEmpty()) continue;
                if (!s.mayPlace(st)) continue;
                int room = Math.min(s.getMaxStackSize(st), st.getMaxStackSize()) - there.getCount();
                if (room <= 0) continue;
                int n = Math.min(room, st.getCount());
                if (there.isEmpty()) s.set(st.copyWithCount(n));
                else { there.grow(n); s.setChanged(); }
                st.shrink(n);
            }
        }
        from.set(st);
    }

    /** Tops up the stacks the player carries (hotbar first, then the pack) from the chest. */
    private static void restock(ServerPlayer p, List<Slot> chest, List<Slot> hotbar, List<Slot> pack) {
        List<Slot> mine = new ArrayList<>(hotbar);
        mine.addAll(pack);
        for (Slot s : mine) {
            ItemStack have = s.getItem();
            if (have.isEmpty() || !have.isStackable()) continue;
            int want = Math.min(s.getMaxStackSize(have), have.getMaxStackSize()) - have.getCount();
            for (Slot c : chest) {
                if (want <= 0) break;
                ItemStack there = c.getItem();
                if (there.isEmpty() || !ItemStack.isSameItemSameTags(there, have) || !c.mayPickup(p)) continue;
                int n = Math.min(want, there.getCount());
                have.grow(n);
                there.shrink(n);
                c.set(there.isEmpty() ? ItemStack.EMPTY : there);
                want -= n;
            }
            s.setChanged();
        }
    }
}
