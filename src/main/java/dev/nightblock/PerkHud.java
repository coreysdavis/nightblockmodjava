package dev.nightblock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Your perks beside your inventory (0.117.0): open it (E) and down its left side stand the perks you hold this run, each
 * as its own machine in small, with its name and what it does. The server sends them with the stars (Net.Stars).
 */
public final class PerkHud {
    private PerkHud() {}

    private record Perk(ItemStack icon, String name, String desc) {}

    private static List<Perk> perks = List.of();
    private static boolean registered;

    /** From the server: "id\tname\twhat it does" for each perk. */
    static void set(List<String> lines) {
        if (!registered) {
            registered = true;
            MinecraftForge.EVENT_BUS.register(PerkHud.class);
        }
        List<Perk> l = new ArrayList<>();
        for (String line : lines) {
            String[] f = line.split("\t", 3);
            if (f.length < 3) continue;
            String id = f[0].startsWith("second_wind") ? "second_wind" : f[0];
            Item machine = ForgeRegistries.ITEMS.getValue(new ResourceLocation("nightblock", "perk_" + id));
            l.add(new Perk(new ItemStack(machine == null || machine == Items.AIR ? Items.POTION : machine), f[1], f[2]));
        }
        perks = l;
    }

    /** The perks' pictures, for the corner HUD (VitalsHud). */
    static List<ItemStack> icons() {
        List<ItemStack> l = new ArrayList<>();
        for (Perk p : perks) l.add(p.icon);
        return l;
    }

    public static String debugState() {
        return "perks=" + perks.size();
    }

    private static final int W = 112, ROW = 26;

    @SubscribeEvent
    public static void onScreen(ScreenEvent.Render.Post e) {
        if (!(e.getScreen() instanceof InventoryScreen || e.getScreen() instanceof CreativeModeInventoryScreen)) return;
        AbstractContainerScreen<?> s = (AbstractContainerScreen<?>) e.getScreen();
        if (s instanceof InventoryScreen inv && inv.getRecipeBookComponent().isVisible()) return;
        GuiGraphics g = e.getGuiGraphics();
        Font font = Minecraft.getInstance().font;
        int x = s.getGuiLeft() - W - 6, y = s.getGuiTop();
        if (x < 2) return;
        int h = 16 + Math.max(1, perks.size()) * ROW;
        g.fill(x - 1, y - 1, x + W + 1, y + h + 1, 0xFF4A3F2E);
        g.fill(x, y, x + W, y + h, 0xE6121014);
        g.drawString(font, "Perks", x + 6, y + 5, 0xFFE2B65A, false);
        if (perks.isEmpty()) {
            g.drawWordWrap(font, Component.literal("None yet. Perk machines on the islands sell them."), x + 6, y + 18, W - 12, 0xFF8F8778);
            return;
        }
        Perk over = null;
        int ry = y + 16;
        for (Perk p : perks) {
            g.pose().pushPose();
            g.pose().translate(x + 4, ry + 2, 0);
            g.pose().scale(1.375F, 1.375F, 1F);
            g.renderItem(p.icon, 0, 0);
            g.pose().popPose();
            g.drawString(font, cut(font, p.name, W - 34), x + 30, ry + 3, 0xFFE4DCCB, false);
            g.pose().pushPose();
            g.pose().translate(x + 30, ry + 14, 0);
            g.pose().scale(0.75F, 0.75F, 1F);
            g.drawString(font, cut(font, p.desc, (int) ((W - 34) / 0.75F)), 0, 0, 0xFF9C9486, false);
            g.pose().popPose();
            if (e.getMouseX() >= x && e.getMouseX() < x + W && e.getMouseY() >= ry && e.getMouseY() < ry + ROW) over = p;
            ry += ROW;
        }
        if (over != null) g.renderComponentTooltip(font, List.of(Component.literal(over.name).withStyle(net.minecraft.ChatFormatting.GOLD),
                Component.literal(over.desc)), e.getMouseX(), e.getMouseY());
    }

    private static String cut(Font font, String s, int most) {
        return font.width(s) <= most ? s : font.plainSubstrByWidth(s, most - 6) + "...";
    }
}
