package dev.nightblock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * The chest buttons (0.185.0, ChestSort): five small buttons by the chest's name - sort, put the pack in, put in what
 * the chest already holds, top up what you carry, take everything - and one by "Inventory" to sort your own pack. They
 * show only on screens the server said are plain storage (Net.ChestSortable).
 */
final class ChestSortClient {
    private ChestSortClient() {}

    private static final int SIZE = 11, STEP = 12;
    /** The open storage screen the server allowed buttons on; -1 for none. */
    private static int allowed = -1;

    static void init() {
        MinecraftForge.EVENT_BUS.register(ChestSortClient.class);
    }

    /** From the server, just after it opened the screen: the buttons may go on it. */
    static void allow(int containerId) {
        allowed = containerId;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof AbstractContainerScreen<?> s && s.getMenu().containerId == containerId)
            s.resize(mc, s.width, s.height);                   // builds the screen again, now with the buttons
    }

    @SubscribeEvent
    public static void onClose(ScreenEvent.Closing e) {
        if (e.getScreen() instanceof AbstractContainerScreen<?>) allowed = -1;
    }

    // Icons, 7 by 7, drawn in the button: our own, simple shapes.
    private static final String[] SORT_ICON = {
            "#######", "       ", "#####  ", "       ", "###    ", "       ", "#      "};
    private static final String[] DEPOSIT_ICON = {
            "   #   ", "  ###  ", " ##### ", "#######", "  ###  ", "  ###  ", "  ###  "};
    private static final String[] MATCHING_ICON = {
            "  #    ", " ###   ", "#####  ", " ###   ", " ### ##", "       ", "     ##"};
    private static final String[] RESTOCK_ICON = {
            " #   # ", "###  # ", " #   # ", "  #####", "   ### ", "    #  ", "       "};
    private static final String[] TAKE_ICON = {
            "  ###  ", "  ###  ", "  ###  ", "#######", " ##### ", "  ###  ", "   #   "};

    private static final class IconButton extends Button {
        private final String[] icon;

        IconButton(int x, int y, String[] icon, String tip, byte what, int containerId) {
            super(x, y, SIZE, SIZE, Component.empty(), b -> press(what, containerId), DEFAULT_NARRATION);
            this.icon = icon;
            setTooltip(Tooltip.create(Component.literal(tip)));
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            super.renderWidget(g, mx, my, pt);
            int ox = getX() + 2, oy = getY() + 2, col = isHoveredOrFocused() ? 0xFFFFFFA0 : 0xFFE0E0E0;
            for (int r = 0; r < icon.length; r++)
                for (int c = 0; c < icon[r].length(); c++)
                    if (icon[r].charAt(c) == '#') g.fill(ox + c, oy + r, ox + c + 1, oy + r + 1, col);
        }
    }

    private static void press(byte what, int containerId) {
        Net.CHANNEL.sendToServer(new Net.ChestAction(containerId, what));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BUNDLE_INSERT, 1.0F,
                what == ChestSort.TAKE || what == ChestSort.RESTOCK ? 0.8F : 0.6F));
    }

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post e) {
        if (!(e.getScreen() instanceof AbstractContainerScreen<?> s) || allowed < 0 || s.getMenu().containerId != allowed) return;
        if (!ChestSort.sortable(s.getMenu())) return;
        int id = allowed, left = s.getGuiLeft(), top = s.getGuiTop(), w = s.getXSize(), h = s.getYSize();
        String[][] icons = {SORT_ICON, DEPOSIT_ICON, MATCHING_ICON, RESTOCK_ICON, TAKE_ICON};
        String[] tips = {
                "Sort this chest",
                "Put your pack in (not the hotbar)",
                "Put in only what this chest already holds",
                "Top up the stacks you carry from this chest",
                "Take everything out"};
        byte[] whats = {ChestSort.SORT, ChestSort.DEPOSIT, ChestSort.MATCHING, ChestSort.RESTOCK, ChestSort.TAKE};
        int x0 = left + w - 7 - icons.length * STEP + 1;
        for (int i = 0; i < icons.length; i++)
            e.addListener(new IconButton(x0 + i * STEP, top + 4, icons[i], tips[i], whats[i], id));
        // by the "Inventory" label: sort your own pack without closing the chest
        e.addListener(new IconButton(left + w - 7 - SIZE, top + h - 97, SORT_ICON, "Sort your pack (not the hotbar)", ChestSort.PACK, id));
    }
}
