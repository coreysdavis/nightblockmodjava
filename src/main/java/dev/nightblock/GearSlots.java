package dev.nightblock;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The active slot and the passive slot (0.189.0), and the Pack Frame's own slots, all in the player's inventory screen.
 *
 * They are slots of the inventory's own menu (InventoryMenuMixin adds them after the game's 46), so clicking, shift-clicking
 * and keeping the player's game up to date are all done by the game itself. What is in them is kept on the run player
 * (RunPlayer.gear, .passive and .pack), so it stays through being downed and dying as the run's other things do, and is
 * gone with them when the Coil eats you or a new run begins.
 *
 * The gear is a real item (Gear.Tool) that is carried like any other; in its slot it is only its kind.
 */
public final class GearSlots {
    private GearSlots() {}

    /** Where they begin in the inventory's menu: after the crafting grid, armour, pockets, hotbar and off hand. */
    public static final int FIRST = 46;
    static final int ACTIVE = 0, PASSIVE = 1, FRAME = 2;
    /** As many of the frame's slots as the setting can ask for (Worn.size): 6 rows of 9. */
    static final int PANEL = 54;
    public static final int SIZE = FRAME + PANEL;

    /** Where the panel is drawn, right of the inventory; the frame's slots go down in columns of ROWS. */
    static final int PX = 180, ROWS = 6, GEAR_Y = 20, FRAME_Y = 50;
    /** The player's own game: how many slots their frame has (the server says, GearClient). */
    static volatile int clientFrame = 18;

    static int x(int i) {
        return i == ACTIVE ? PX + 8 : i == PASSIVE ? PX + 8 + 18 + 18 : PX + 8 + (i - FRAME) / ROWS * 18;
    }

    static int y(int i) {
        return i < FRAME ? GEAR_Y : FRAME_Y + (i - FRAME) % ROWS * 18;
    }

    /** For the mixin: the slots to add to a player's inventory menu. */
    public static List<Slot> make(Player owner) {
        Container c = owner.level().isClientSide ? new SimpleContainer(SIZE) : new Held(owner);
        List<Slot> l = new ArrayList<>();
        l.add(new GearSlot(c, ACTIVE, false));
        l.add(new GearSlot(c, PASSIVE, true));
        for (int i = 0; i < PANEL; i++) l.add(new FrameSlot(c, FRAME + i));
        return l;
    }

    /** Which of the two slots this belongs in, or -1 for what is not gear. */
    public static int target(ItemStack st) {
        return st.getItem() instanceof Gear.Tool t ? t.kind.passive ? PASSIVE : ACTIVE : -1;
    }

    /** True when the menu really has them (another mod could have built it differently). */
    public static boolean in(AbstractContainerMenu m) {
        return m.slots.size() >= FIRST + SIZE && m.slots.get(FIRST) instanceof GearSlot;
    }

    static Slot slot(Player p, int i) {
        return in(p.inventoryMenu) ? p.inventoryMenu.slots.get(FIRST + i) : null;
    }

    /** Right-click with gear in hand: it goes into its slot, and what was there comes to hand. */
    static boolean equip(ServerPlayer p, net.minecraft.world.InteractionHand hand) {
        ItemStack st = p.getItemInHand(hand);
        if (!(st.getItem() instanceof Gear.Tool t)) return false;
        Slot s = slot(p, t.kind.passive ? PASSIVE : ACTIVE);
        if (s == null || !s.mayPlace(st)) return false;
        ItemStack was = s.getItem().copy();
        s.set(st.split(1));
        p.setItemInHand(hand, st.isEmpty() ? was : st);
        if (!st.isEmpty() && !was.isEmpty()) net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(p, was);
        return true;
    }

    // ------------------------------------------------------------------ the slots

    /** The active slot (X) or the passive one: gear of that sort only, one at a time. */
    static final class GearSlot extends Slot {
        final boolean passive;

        GearSlot(Container c, int i, boolean passive) {
            super(c, i, x(i), y(i));
            this.passive = passive;
        }

        @Override
        public boolean mayPlace(ItemStack st) {
            return st.getItem() instanceof Gear.Tool t && t.kind.passive == passive && (!(container instanceof Held h) || h.rp() != null);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    /** One of the Pack Frame's slots: there only while the frame is in the passive slot, and for supplies and blocks only. */
    static final class FrameSlot extends Slot {
        FrameSlot(Container c, int i) {
            super(c, i, x(i), y(i));
        }

        @Override
        public boolean isActive() {
            int n = getContainerSlot() - FRAME;
            if (container instanceof Held h) return h.frame() && n < Worn.size();
            return container.getItem(PASSIVE).getItem() instanceof Gear.Tool t && t.kind == Gear.Kind.FRAME && n < clientFrame;
        }

        @Override
        public boolean mayPlace(ItemStack st) {
            return isActive() && Worn.fits(st);
        }
    }

    // ------------------------------------------------------------------ what the server keeps

    /** The server's side: reads and writes the run player, so nothing is kept twice. */
    static final class Held implements Container {
        private final Player owner;
        /** The stacks shown for the two gear slots, made again when the kind changes. */
        private final ItemStack[] shown = {ItemStack.EMPTY, ItemStack.EMPTY};
        private final Gear.Kind[] shownKind = new Gear.Kind[2];

        Held(Player owner) {
            this.owner = owner;
        }

        GameState.RunPlayer rp() {
            return owner.getServer() == null ? null : GameState.get(owner.getServer()).players.get(owner.getUUID());
        }

        boolean frame() {
            GameState.RunPlayer rp = rp();
            return rp != null && Gear.Kind.FRAME.id.equals(rp.passive);
        }

        private static String kind(GameState.RunPlayer rp, int i) {
            return i == ACTIVE ? rp.gear : rp.passive;
        }

        @Override
        public int getContainerSize() {
            return SIZE;
        }

        @Override
        public boolean isEmpty() {
            for (int i = 0; i < SIZE; i++) if (!getItem(i).isEmpty()) return false;
            return true;
        }

        @Override
        public ItemStack getItem(int i) {
            GameState.RunPlayer rp = rp();
            if (rp == null || i < 0 || i >= SIZE) return ItemStack.EMPTY;
            if (i >= FRAME) {
                int n = i - FRAME;
                return frame() && n < Worn.size() && n < rp.pack.size() ? rp.pack.get(n) : ItemStack.EMPTY;
            }
            Gear.Kind k = Gear.Kind.of(kind(rp, i));
            ItemStack st = shown[i];
            if (k != null && shownKind[i] == k && st.isEmpty()) {
                // It was taken out of the very stack shown (the game splits it when moving it): the slot is empty now.
                put(rp, i, null);
                return ItemStack.EMPTY;
            }
            if (k == null) {
                shownKind[i] = null;
                return shown[i] = ItemStack.EMPTY;
            }
            if (shownKind[i] != k) {
                shown[i] = st = new ItemStack(item(k));
                shownKind[i] = k;
            }
            return st;
        }

        private static net.minecraft.world.item.Item item(Gear.Kind k) {
            return ModContent.GEAR.get(k.ordinal()).get();
        }

        @Override
        public ItemStack removeItem(int i, int n) {
            ItemStack st = getItem(i);
            if (st.isEmpty() || n <= 0) return ItemStack.EMPTY;
            if (i < FRAME) {
                ItemStack out = st.copy();
                setItem(i, ItemStack.EMPTY);
                return out;
            }
            ItemStack out = st.split(n);
            if (st.isEmpty()) setItem(i, ItemStack.EMPTY);
            else setChanged();
            return out;
        }

        @Override
        public ItemStack removeItemNoUpdate(int i) {
            return removeItem(i, Integer.MAX_VALUE);
        }

        @Override
        public void setItem(int i, ItemStack st) {
            GameState.RunPlayer rp = rp();
            if (rp == null || i < 0 || i >= SIZE) return;
            if (i >= FRAME) {
                int n = i - FRAME;
                while (rp.pack.size() <= n) rp.pack.add(ItemStack.EMPTY);
                rp.pack.set(n, st);
                setChanged();
                return;
            }
            put(rp, i, st.getItem() instanceof Gear.Tool t ? t.kind : null);
        }

        /** The gear in a slot changes: what comes off is put right, what goes on is heard. */
        private void put(GameState.RunPlayer rp, int i, Gear.Kind k) {
            String now = k == null ? "" : k.id;
            if (now.equals(kind(rp, i))) return;
            Gear.Kind was = Gear.Kind.of(kind(rp, i));
            if (i == ACTIVE) rp.gear = now;
            else rp.passive = now;
            shown[i] = k == null ? ItemStack.EMPTY : new ItemStack(item(k));
            shownKind[i] = k;
            setChanged();
            if (!(owner instanceof ServerPlayer p)) return;
            GameState gs = GameState.get(p.server);
            if (was != null) Gear.off(p, gs, rp, was);
            if (k != null) p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 0.8F, 1.1F);
            if (k != null) Sfx.at(p.serverLevel(), p.getX(), p.getY() + 1, p.getZ(), "gear_buckle", 0.6F, 1F);
        }

        @Override
        public void setChanged() {
            if (owner.getServer() != null) GameState.get(owner.getServer()).setDirty();
        }

        @Override
        public boolean stillValid(Player p) {
            return true;
        }

        @Override
        public void clearContent() {}
    }
}
