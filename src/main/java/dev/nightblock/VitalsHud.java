package dev.nightblock;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Health, armour and the gun in hand, bottom right (0.120.0), in place of Minecraft's hearts and armour icons and
 * TaCZ's ammo box. From the top: the rounds in the magazine (and spare), a blue armour bar, a red health bar (what a
 * hit just took fades out in a paler red; absorption shows gold on the end), and the gun in hand as a white
 * silhouette - TaCZ's own picture of it, the one its ammo box used; red when the magazine is empty. The food bar stays
 * where it was.
 */
public final class VitalsHud {
    private VitalsHud() {}

    private static final ResourceLocation TACZ_HUD = new ResourceLocation("tacz", "tac_gun_hud_overlay");

    static void init() {
        MinecraftForge.EVENT_BUS.register(VitalsHud.class);
    }

    /** What the bars show, eased towards the truth; the pale "just lost" part of the health bar. */
    private static float shownHp = -1, lostHp, lostHold;
    private static long lastNanos;

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Pre e) {
        var id = e.getOverlay().id();
        if (id.equals(VanillaGuiOverlay.PLAYER_HEALTH.id()) || id.equals(VanillaGuiOverlay.ARMOR_LEVEL.id()) || id.equals(TACZ_HUD)) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.options.hideGui || p.isSpectator() || mc.gameMode == null || !mc.gameMode.canHurtPlayer()) return;
        GuiGraphics g = e.getGuiGraphics();
        Font font = mc.font;
        int w = g.guiWidth(), h = g.guiHeight();
        // A column right of the hotbar (182 wide, centred).
        int room = w / 2 - 91 - 10;
        int cw = Mth.clamp(room, 64, 132);
        int right = w - 6, left = right - cw;

        long now = System.nanoTime();
        float dt = lastNanos == 0 ? 0 : Math.min(0.1F, (now - lastNanos) / 1e9F);
        lastNanos = now;

        // The gun, bottom of the column.
        int y = h - 6;
        ItemStack held = p.getMainHandItem();
        ResourceLocation pic = picture(held);
        if (pic != null) {
            int gh = cw / 3;
            y -= gh;
            RenderSystem.enableBlend();
            if (empty(held)) RenderSystem.setShaderColor(1F, 0.3F, 0.25F, 0.85F);     // empty: red, time to reload
            else RenderSystem.setShaderColor(1F, 1F, 1F, 0.9F);
            g.blit(pic, left, y, 0, 0, cw, gh, cw, gh);
            RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
            y -= 3;
        }

        // Health.
        float max = Math.max(1F, p.getMaxHealth()), hp = Mth.clamp(p.getHealth(), 0, max), gold = p.getAbsorptionAmount();
        if (shownHp < 0) shownHp = hp;
        if (hp < shownHp) {
            lostHp = Math.max(lostHp, shownHp);
            lostHold = 0.6F;
        }
        shownHp = hp > shownHp ? Math.min(hp, shownHp + max * dt * 0.8F) : hp;
        if (lostHold > 0) lostHold -= dt;
        else lostHp = Math.max(shownHp, lostHp - max * dt * 0.6F);
        int bh = 6;
        y -= bh;
        bar(g, left, y, cw, bh, 0xFF2A0E10);
        int all = cw - 2;
        int lost = (int) (all * Math.min(1F, lostHp / max)), now2 = (int) (all * shownHp / max);
        if (lost > now2) g.fill(left + 1 + now2, y + 1, left + 1 + lost, y + bh - 1, 0xFFE8A0A0);
        boolean low = hp <= max * 0.3F;
        int red = low && (now / 250_000_000L) % 2 == 0 ? 0xFFFF4A4A : 0xFFD8302E;
        g.fill(left + 1, y + 1, left + 1 + now2, y + bh - 1, red);
        g.fill(left + 1, y + 1, left + 1 + now2, y + 2, 0x55FFFFFF);
        if (gold > 0) {
            int gw = Math.min(all, (int) (all * gold / max));
            g.fill(left + 1 + all - gw, y + 1, left + 1 + all, y + bh - 1, 0xFFF2C640);
        }
        y -= 2;

        // Armour.
        int armour = p.getArmorValue();
        if (armour > 0) {
            int ah = 4;
            y -= ah;
            bar(g, left, y, cw, ah, 0xFF0E1A2A);
            g.fill(left + 1, y + 1, left + 1 + (int) (all * Math.min(1F, armour / 20F)), y + ah - 1, 0xFF3F8FE8);
            y -= 2;
        }

        // Rounds.
        int[] ammo = ammo(held);
        if (ammo != null) {
            String mag = String.valueOf(ammo[0]);
            String spare = ammo[1] < 0 ? "" : " / " + ammo[1];
            int sw = font.width(spare);
            y -= 18;
            g.pose().pushPose();
            g.pose().translate(right - sw - font.width(mag) * 2, y, 0);
            g.pose().scale(2F, 2F, 1F);
            g.drawString(font, mag, 0, 0, ammo[0] == 0 ? 0xFFFF5A4A : 0xFFFFFFFF, true);
            g.pose().popPose();
            g.drawString(font, spare, right - sw, y + 8, 0xFFBDB6AA, true);
        }
    }

    private static void bar(GuiGraphics g, int x, int y, int w, int h, int back) {
        g.fill(x, y, x + w, y + h, 0xAA000000);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, back);
    }

    // ---------------------------------------------------------------- TaCZ, by reflection

    private static boolean tried, ok;
    private static Method getIGun, display, hudTexture, current, barrel, useDummy, dummy;

    private static boolean tacz() {
        if (tried) return ok;
        tried = true;
        try {
            Class<?> iGun = Class.forName("com.tacz.guns.api.item.IGun");
            getIGun = iGun.getMethod("getIGunOrNull", ItemStack.class);
            current = iGun.getMethod("getCurrentAmmoCount", ItemStack.class);
            barrel = iGun.getMethod("hasBulletInBarrel", ItemStack.class);
            useDummy = iGun.getMethod("useDummyAmmo", ItemStack.class);
            dummy = iGun.getMethod("getDummyAmmoAmount", ItemStack.class);
            display = Class.forName("com.tacz.guns.api.TimelessAPI").getMethod("getGunDisplay", ItemStack.class);
            hudTexture = Class.forName("com.tacz.guns.client.resource.GunDisplayInstance").getMethod("getHUDTexture");
            ok = true;
        } catch (ReflectiveOperationException | LinkageError e) {
            Nightblock.LOG.warn("Nightblock: the gun silhouette needs TaCZ's display API ({})", e.toString());
        }
        return ok;
    }

    private static ResourceLocation picture(ItemStack st) {
        if (st.isEmpty() || !tacz()) return null;
        try {
            if (getIGun.invoke(null, st) == null) return null;
            Object d = ((Optional<?>) display.invoke(null, st)).orElse(null);
            return d == null ? null : (ResourceLocation) hudTexture.invoke(d);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** Rounds in the gun (one in the barrel counted) and spare (-1 when it keeps none of its own). */
    private static int[] ammo(ItemStack st) {
        if (st.isEmpty() || !tacz()) return null;
        try {
            Object g = getIGun.invoke(null, st);
            if (g == null) return null;
            int in = (Integer) current.invoke(g, st) + (Boolean.TRUE.equals(barrel.invoke(g, st)) ? 1 : 0);
            int spare = Boolean.TRUE.equals(useDummy.invoke(g, st)) ? (Integer) dummy.invoke(g, st) : -1;
            return new int[]{in, spare};
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static boolean empty(ItemStack st) {
        int[] a = ammo(st);
        return a != null && a[0] == 0;
    }
}
