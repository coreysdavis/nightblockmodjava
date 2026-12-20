package dev.nightblock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Client only (0.65.0): the timed power-ups that are running - Double Emeralds and One-Shot - as their own icons
 * turning slowly beside the night bar at the top of the screen, each with the time it has left. The server sends what
 * is left every half second (Net.Powerups); in between the count runs down here.
 */
public final class PowerupHud {
    private PowerupHud() {}

    private static final String[] IDS = {"powerup_double", "powerup_one_shot"};
    private static final int[] left = new int[IDS.length];
    private static boolean registered;

    static void set(int doubleLeft, int instaLeft) {
        if (!registered) {
            registered = true;
            MinecraftForge.EVENT_BUS.register(PowerupHud.class);
        }
        left[0] = doubleLeft;
        left[1] = instaLeft;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || Minecraft.getInstance().isPaused()) return;
        for (int i = 0; i < left.length; i++) if (left[i] > 0) left[i]--;
    }

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Post e) {
        if (!e.getOverlay().id().equals(VanillaGuiOverlay.BOSS_EVENT_PROGRESS.id())) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null) return;
        GuiGraphics g = e.getGuiGraphics();
        int x = g.guiWidth() / 2 + 91 + 8, y = 3;
        float spin = (mc.player.tickCount + e.getPartialTick()) * 6F;
        for (int i = 0; i < IDS.length; i++) {
            if (left[i] <= 0) continue;
            Item it = ForgeRegistries.ITEMS.getValue(new ResourceLocation(Nightblock.MODID, IDS[i]));
            ItemStack stack = new ItemStack(it == null || it == Items.AIR ? Items.NETHER_STAR : it);
            g.pose().pushPose();
            // Turning like a coin: squeezed sideways (a true 3D turn would swing the item's own depth across the screen).
            float c = (float) Math.cos(Math.toRadians(spin));
            g.pose().translate(x + 8, y + 8, 0);
            g.pose().scale(Math.max(0.12F, Math.abs(c)), 1, 1);
            g.pose().translate(-8, -8, 0);
            g.renderItem(stack, 0, 0);
            g.pose().popPose();
            int secs = (left[i] + 19) / 20;
            String t = secs / 60 + ":" + String.format("%02d", secs % 60);
            int colour = secs <= 5 && (mc.player.tickCount / 5) % 2 == 0 ? 0xFF5555 : (i == 0 ? 0x55FF55 : 0xFF5555);
            g.drawString(mc.font, t, x + 19, y + 4, colour, true);
            x += 19 + mc.font.width(t) + 8;
        }
    }
}
