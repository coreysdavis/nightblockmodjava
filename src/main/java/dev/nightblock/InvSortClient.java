package dev.nightblock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * The Sort button (0.183.0, InvSort) on the inventory screen, under the crafting arrow; it follows the panel when the
 * recipe book opens. The server does the sorting.
 */
final class InvSortClient {
    private InvSortClient() {}

    /** Where it sits in the panel, from its top left corner (the crafting result is at 154, 28; the pack starts at y 84). */
    private static final int X = 134, Y = 63, W = 36, H = 14;
    private static Button button;

    static void init() {
        MinecraftForge.EVENT_BUS.register(InvSortClient.class);
    }

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post e) {
        if (!(e.getScreen() instanceof InventoryScreen s)) return;
        button = Button.builder(Component.literal("Sort"), b -> {
                    Net.CHANNEL.sendToServer(new Net.SortInventory());
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BUNDLE_INSERT, 1.0F, 0.6F));
                })
                .bounds(s.getGuiLeft() + X, s.getGuiTop() + Y, W, H)
                .tooltip(Tooltip.create(Component.literal("Put your pack in order (not the hotbar)")))
                .build();
        e.addListener(button);
    }

    /** The recipe book moves the panel: keep the button with it. */
    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Pre e) {
        if (e.getScreen() instanceof InventoryScreen s && button != null) button.setPosition(s.getGuiLeft() + X, s.getGuiTop() + Y);
    }
}
