package dev.nightblock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.ContainerScreenEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.List;

/**
 * The gear panel right of the inventory (0.189.0, GearSlots): the active slot with the gear key over it, the passive slot,
 * and under them the Pack Frame's slots while it is worn. An empty gear slot shows a faint tool of its sort, so no reading
 * is needed to know which goes where.
 */
public final class GearSlotsClient {
    private GearSlotsClient() {}

    private static final int BG = 0xFFC6C6C6, LIGHT = 0xFFFFFFFF, DARK = 0xFF555555, SLOT = 0xFF8B8B8B, EDGE = 0xFF000000;

    static void init() {
        MinecraftForge.EVENT_BUS.register(GearSlotsClient.class);
    }

    /** How big the panel is now: the two gear slots, and the frame's columns when it is worn. */
    private static int[] size(InventoryScreen s) {
        int frame = 0;
        for (int i = GearSlots.FRAME; i < GearSlots.SIZE; i++) if (s.getMenu().slots.get(GearSlots.FIRST + i).isActive()) frame = i - GearSlots.FRAME + 1;
        int cols = (frame + GearSlots.ROWS - 1) / GearSlots.ROWS;
        int w = Math.max(16 + 18 * 3, 16 + 18 * cols), h = frame > 0 ? GearSlots.FRAME_Y + 18 * Math.min(frame, GearSlots.ROWS) + 7 : GearSlots.GEAR_Y + 18 + 7;
        return new int[]{w, h};
    }

    @SubscribeEvent
    public static void onBackground(ContainerScreenEvent.Render.Background e) {
        if (!(e.getContainerScreen() instanceof InventoryScreen s) || !GearSlots.in(s.getMenu())) return;
        GuiGraphics g = e.getGuiGraphics();
        int l = s.getGuiLeft(), t = s.getGuiTop(), x0 = l + GearSlots.PX, w = size(s)[0], h = size(s)[1];
        // A raised panel, as the game draws its own windows.
        g.fill(x0, t, x0 + w, t + h, BG);
        g.fill(x0, t, x0 + w - 1, t + 1, LIGHT);
        g.fill(x0, t, x0 + 1, t + h - 1, LIGHT);
        g.fill(x0 + 1, t + h - 1, x0 + w, t + h, DARK);
        g.fill(x0 + w - 1, t + 1, x0 + w, t + h, DARK);
        Minecraft mc = Minecraft.getInstance();
        for (int i = 0; i < GearSlots.SIZE; i++) {
            Slot sl = s.getMenu().slots.get(GearSlots.FIRST + i);
            if (!sl.isActive()) continue;
            int x = l + sl.x, y = t + sl.y;
            slot(g, x, y, i < GearSlots.FRAME);
            if (i < GearSlots.FRAME && !sl.hasItem()) ghost(g, i == GearSlots.ACTIVE ? Gear.Kind.GRAPPLE : Gear.Kind.BOOTS, x, y);
        }
        // The key over the active slot; a small ring over the passive one: it needs no key.
        String key = GearClient.KEY.getTranslatedKeyMessage().getString().toUpperCase();
        int ax = l + GearSlots.x(GearSlots.ACTIVE) + 8, px = l + GearSlots.x(GearSlots.PASSIVE) + 8, ky = t + GearSlots.GEAR_Y - 11;
        g.drawString(mc.font, key, ax - mc.font.width(key) / 2, ky, 0xFF404040, false);
        g.renderOutline(px - 3, ky + 1, 6, 6, 0xFF404040);
        if (h > GearSlots.GEAR_Y + 30) g.fill(x0 + 6, t + GearSlots.FRAME_Y - 7, x0 + w - 6, t + GearSlots.FRAME_Y - 6, 0xFF8B8B8B);
    }

    /** The game's sunken slot; the gear slots get a teal rim. */
    private static void slot(GuiGraphics g, int x, int y, boolean gear) {
        g.fill(x - 1, y - 1, x + 17, y + 17, SLOT);
        g.fill(x - 1, y - 1, x + 16, y, 0xFF373737);
        g.fill(x - 1, y - 1, x, y + 16, 0xFF373737);
        g.fill(x, y + 16, x + 17, y + 17, LIGHT);
        g.fill(x + 16, y, x + 17, y + 17, LIGHT);
        if (gear) g.renderOutline(x - 2, y - 2, 20, 20, 0xFF2E8C82);
    }

    /** A faint picture of what goes in an empty slot. */
    private static void ghost(GuiGraphics g, Gear.Kind k, int x, int y) {
        g.renderItem(new ItemStack(ModContent.GEAR.get(k.ordinal()).get()), x, y);
        g.pose().pushPose();
        g.pose().translate(0, 0, 250);
        g.fill(x, y, x + 16, y + 16, 0xB08B8B8B);
        g.pose().popPose();
    }

    /** Words for an empty gear slot, for whoever reads them. */
    @SubscribeEvent
    public static void onForeground(ContainerScreenEvent.Render.Foreground e) {
        if (!(e.getContainerScreen() instanceof InventoryScreen s) || !GearSlots.in(s.getMenu())) return;
        Slot hover = s.getSlotUnderMouse();
        if (hover == null || hover.hasItem() || hover.index < GearSlots.FIRST || hover.index > GearSlots.FIRST + GearSlots.PASSIVE) return;
        boolean active = hover.index == GearSlots.FIRST + GearSlots.ACTIVE;
        Minecraft mc = Minecraft.getInstance();
        var window = mc.getWindow();
        double mx = mc.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth(), my = mc.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight();
        e.getGuiGraphics().renderComponentTooltip(mc.font, List.of(
                Component.literal(active ? "Active slot" : "Passive slot"),
                Component.literal(active ? "A tool you use with the gear key" : "Gear that works by itself").withStyle(net.minecraft.ChatFormatting.GRAY)),
                (int) mx - s.getGuiLeft(), (int) my - s.getGuiTop());
    }

    /** A click on the panel between slots is not a click outside the window: nothing held is thrown away. */
    @SubscribeEvent
    public static void onClick(ScreenEvent.MouseButtonPressed.Pre e) {
        if (!(e.getScreen() instanceof InventoryScreen s) || !GearSlots.in(s.getMenu()) || s.getSlotUnderMouse() != null) return;
        int[] wh = size(s);
        double x = e.getMouseX() - s.getGuiLeft() - GearSlots.PX, y = e.getMouseY() - s.getGuiTop();
        if (x >= 0 && y >= 0 && x < wh[0] && y < wh[1]) e.setCanceled(true);
    }
}
