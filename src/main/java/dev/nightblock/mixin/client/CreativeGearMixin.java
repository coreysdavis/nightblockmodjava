package dev.nightblock.mixin.client;

import dev.nightblock.GearSlots;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 0.189.0: the creative inventory lays out every slot of the inventory's menu by number, and would put the gear slots on
 * top of the hotbar; the game also refuses creative changes past slot 45. So they are left out there (GearSlots).
 */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeGearMixin {
    @Inject(method = {"selectTab", "m_98560_"}, at = @At("TAIL"), remap = false)
    private void nightblock$noGearSlots(CreativeModeTab tab, CallbackInfo ci) {
        var menu = ((CreativeModeInventoryScreen) (Object) this).getMenu();
        menu.slots.removeIf(s -> s.index >= GearSlots.FIRST);
    }
}
