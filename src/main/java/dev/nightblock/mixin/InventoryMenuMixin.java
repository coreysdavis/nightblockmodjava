package dev.nightblock.mixin;

import dev.nightblock.GearSlots;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 0.189.0: the active slot, the passive slot and the Pack Frame's slots, after the game's own 46 (GearSlots). Shift-click
 * puts gear into its slot, as it puts armour on; out of them it goes back into the pockets. Named both ways, like PushMixin.
 */
@Mixin(InventoryMenu.class)
public abstract class InventoryMenuMixin extends AbstractContainerMenu {
    protected InventoryMenuMixin(MenuType<?> type, int id) {
        super(type, id);
    }

    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    private void nightblock$gearSlots(Inventory inv, boolean active, Player owner, CallbackInfo ci) {
        if (slots.size() != GearSlots.FIRST) return;            // built differently by someone else: leave it be
        for (Slot s : GearSlots.make(owner)) addSlot(s);
    }

    @Inject(method = {"quickMoveStack", "m_7648_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void nightblock$quickMove(Player p, int index, CallbackInfoReturnable<ItemStack> ci) {
        if (!GearSlots.in(this) || index < 0 || index >= slots.size()) return;
        Slot from = slots.get(index);
        ItemStack st = from.getItem();
        if (st.isEmpty()) return;
        int to;
        if (index >= GearSlots.FIRST) {
            ItemStack was = st.copy();
            if (!moveItemStackTo(st, 9, 45, false)) {
                ci.setReturnValue(ItemStack.EMPTY);
                return;
            }
            if (st.isEmpty()) from.setByPlayer(ItemStack.EMPTY);
            else from.setChanged();
            from.onTake(p, was);
            ci.setReturnValue(was);
        } else if (index >= 9 && index < 45 && (to = GearSlots.target(st)) >= 0) {
            Slot into = slots.get(GearSlots.FIRST + to);
            if (into.hasItem() || !into.mayPlace(st)) return;   // taken: the game moves it between pockets and hotbar as ever
            ItemStack was = st.copy();
            if (!moveItemStackTo(st, GearSlots.FIRST + to, GearSlots.FIRST + to + 1, false)) return;
            if (st.isEmpty()) from.setByPlayer(ItemStack.EMPTY);
            else from.setChanged();
            ci.setReturnValue(was);
        }
    }
}
