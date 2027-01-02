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
 * silhouette - TaCZ's own picture of it, the one its ammo box used; red when the magazine is empty. 0.122.0: the
 * perks as a row of icons under the health bar, and food as a ring round a drumstick with saturation upright beside it.
 * 0.123.0: everything stands on a slanted, brushed dark plate; the bars and numbers lean forward; the fire mode sits
 * over the spare rounds and the grenades you carry are counted left of the gun.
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

    /** What eating it does (0.159.0). */
    @SubscribeEvent
    public static void onTooltip(net.minecraftforge.event.entity.player.ItemTooltipEvent e) {
        // What a gun is, for whoever does not know an AA-12 from an AWP (0.176.0). The wands say so themselves.
        if (!(e.getItemStack().getItem() instanceof RayGun)) {
            String about = Weapons.describe(e.getItemStack());
            if (!about.isEmpty()) e.getToolTip().add(1, net.minecraft.network.chat.Component.literal(about).withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        String line = Meals.line(e.getItemStack());
        if (!line.isEmpty()) e.getToolTip().add(net.minecraft.network.chat.Component.literal(line).withStyle(net.minecraft.ChatFormatting.GOLD));
    }

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Pre e) {
        var id = e.getOverlay().id();
        if (id.equals(VanillaGuiOverlay.PLAYER_HEALTH.id()) || id.equals(VanillaGuiOverlay.ARMOR_LEVEL.id()) || id.equals(VanillaGuiOverlay.FOOD_LEVEL.id())
                || id.equals(TACZ_HUD)) e.setCanceled(true);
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

        ItemStack held = p.getMainHandItem();
        ResourceLocation pic = picture(held);
        java.util.List<ItemStack> perks = PerkHud.icons();
        int armour = p.getArmorValue();
        int[] ammo = ammo(held);
        int frags = 0, hens = 0;
        for (ItemStack st : p.getInventory().items) {
            if (st.is(Grenades.FRAG.get())) frags += st.getCount();
            else if (st.is(Grenades.HEN.get())) hens += st.getCount();
        }
        boolean nades = frags + hens > 0;

        // Layout, bottom up (0.123.0: the column now stands on a slanted, brushed plate).
        int gunW = cw - 24, gh = Math.max(14, gunW / 3);
        int bottom = h - 6;
        int gunTop = pic != null || nades ? bottom - gh : bottom;
        int y = gunTop - (gunTop < bottom ? 3 : 0);
        int perkTop = perks.isEmpty() ? y : y - 13;
        y = perks.isEmpty() ? y : perkTop - 2;
        int hpTop = y - 6;
        y = hpTop - 2;
        int arTop = armour > 0 ? y - 4 : y;
        y = armour > 0 ? arTop - 2 : y;
        int ammoTop = y - 18;

        plate(g, left - 10, ammoTop - 5, w, h, now);

        // The gun, and the grenades on its left.
        if (pic != null) {
            RenderSystem.enableBlend();
            if (empty(held)) RenderSystem.setShaderColor(1F, 0.3F, 0.25F, 0.85F);     // empty: red, time to reload
            else RenderSystem.setShaderColor(1F, 1F, 1F, 0.9F);
            g.blit(WHITE_GUN ? white(pic) : pic, right - gunW, gunTop, 0, 0, gunW, gh, gunW, gh);
            RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        }
        int ny = gunTop + (gh - (frags > 0 && hens > 0 ? 24 : 12)) / 2;
        if (frags > 0) { nade(g, font, new ItemStack(Grenades.FRAG.get()), frags, left, ny); ny += 12; }
        if (hens > 0) nade(g, font, new ItemStack(Grenades.HEN.get()), hens, left, ny);

        // The perks, a row under the health bar (0.122.0).
        if (!perks.isEmpty()) {
            int size = 12, step = 13;
            int px = right - perks.size() * step + 1;
            for (ItemStack icon : perks) {
                g.pose().pushPose();
                g.pose().translate(px, perkTop, 0);
                g.pose().scale(size / 16F, size / 16F, 1F);
                g.renderItem(icon, 0, 0);
                g.pose().popPose();
                px += step;
            }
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
        // 0.190.0: the numbers too (user 2027-01-02), at the plate's left end with the bars shortened to make room:
        // "17/20" by the health, and by the armour its number (after the "+4" of any absorption, in gold's place).
        String hpText = (int) Math.ceil(hp) + "/" + (int) Math.ceil(max), goldText = gold > 0 ? "+" + (int) Math.ceil(gold) + " " : "";
        int nw = (int) Math.ceil(Math.max(font.width(hpText), font.width(goldText + armour)) * SMALL) + 4;
        int bl = left + nw, bw = cw - nw;
        int bh = 6, all = bw - 2;
        lean(g, hpTop + bh, BAR_LEAN);
        bar(g, bl, hpTop, bw, bh, 0xFF2A0E10);
        int lost = (int) (all * Math.min(1F, lostHp / max)), now2 = (int) (all * shownHp / max);
        if (lost > now2) g.fill(bl + 1 + now2, hpTop + 1, bl + 1 + lost, hpTop + bh - 1, 0xFFE8A0A0);
        boolean low = hp <= max * 0.3F;
        int red = low && (now / 250_000_000L) % 2 == 0 ? 0xFFFF4A4A : 0xFFD8302E;
        g.fill(bl + 1, hpTop + 1, bl + 1 + now2, hpTop + bh - 1, red);
        g.fill(bl + 1, hpTop + 1, bl + 1 + now2, hpTop + 2, 0x55FFFFFF);
        g.fill(bl + 1, hpTop + bh - 2, bl + 1 + now2, hpTop + bh - 1, 0x33000000);
        if (gold > 0) {
            int gw = Math.min(all, (int) (all * gold / max));
            g.fill(bl + 1 + all - gw, hpTop + 1, bl + 1 + all, hpTop + bh - 1, 0xFFF2C640);
        }
        small(g, font, hpText, bl - 3, hpTop, bh, low ? red : 0xFFF0D8D0);
        g.pose().popPose();

        // Armour.
        if (armour > 0) {
            int ah = 4;
            lean(g, arTop + ah, BAR_LEAN);
            bar(g, bl, arTop, bw, ah, 0xFF0E1A2A);
            int aw = (int) (all * Math.min(1F, armour / 20F));
            g.fill(bl + 1, arTop + 1, bl + 1 + aw, arTop + ah - 1, 0xFF3F8FE8);
            g.fill(bl + 1, arTop + 1, bl + 1 + aw, arTop + 2, 0x44FFFFFF);
            small(g, font, String.valueOf(armour), bl - 3, arTop, ah, 0xFF9CC8F4);
            if (!goldText.isEmpty()) small(g, font, goldText, bl - 3 - (int) Math.ceil(font.width(String.valueOf(armour)) * SMALL), arTop, ah, 0xFFF2C640);
            g.pose().popPose();
        }

        // Rounds, leaning like the bars, with the fire mode over the spare; the healing ring on their left (0.159.0).
        food(g, p, left, ammoTop, now);
        if (ammo != null) {
            String mag = String.valueOf(ammo[0]);
            String spare = ammo[1] < 0 ? "" : "/ " + ammo[1];
            String mode = fireMode();
            int sw = Math.max(font.width(spare), (int) Math.ceil(font.width(mode) * 0.75F));
            lean(g, ammoTop + 16, TEXT_LEAN);
            g.pose().pushPose();
            g.pose().translate(right - sw - 3 - font.width(mag) * 2, ammoTop, 0);
            g.pose().scale(2F, 2F, 1F);
            g.drawString(font, mag, 0, 0, ammo[0] == 0 ? 0xFFFF5A4A : 0xFFFFFFFF, true);
            g.pose().popPose();
            g.drawString(font, spare, right - font.width(spare), ammoTop + 9, 0xFFBDB6AA, true);
            if (!mode.isEmpty()) {
                g.pose().pushPose();
                g.pose().translate(right - font.width(mode) * 0.75F, ammoTop + 1, 0);
                g.pose().scale(0.75F, 0.75F, 1F);
                g.drawString(font, mode, 0, 0, 0xFFE0C070, true);
                g.pose().popPose();
            }
            g.pose().popPose();
        }
    }

    /** How big the numbers beside the bars are. */
    private static final float SMALL = 0.75F;

    /** A small number ending at x, centred on a bar that starts at y and is h tall. */
    private static void small(GuiGraphics g, Font font, String text, int x, int y, int h, int colour) {
        g.pose().pushPose();
        g.pose().translate(x - font.width(text) * SMALL, y + (h - 7 * SMALL) / 2F, 0);
        g.pose().scale(SMALL, SMALL, 1F);
        g.drawString(font, text, 0, 0, colour, true);
        g.pose().popPose();
    }

    /**
     * Draw the gun as a pure white silhouette (0.125.0+): some gun packs' HUD pictures are in colour, and tinting can
     * only darken them. false puts back the pictures as the packs drew them (still tinted red when empty).
     */
    private static final boolean WHITE_GUN = true;
    private static final java.util.Map<ResourceLocation, ResourceLocation> WHITE = new java.util.HashMap<>();
    private static final java.util.Map<ResourceLocation, Integer> WHITE_FROM = new java.util.HashMap<>();

    /**
     * A white copy of a texture with its alpha kept, made once (read back from the GPU, so it works whatever loaded
     * the picture) and remade if the original is reloaded. Falls back to the original if it cannot be read.
     */
    private static ResourceLocation white(ResourceLocation pic) {
        Minecraft mc = Minecraft.getInstance();
        try {
            var tex = mc.getTextureManager().getTexture(pic);
            int id = tex.getId();
            ResourceLocation done = WHITE.get(pic);
            if (done != null && Integer.valueOf(id).equals(WHITE_FROM.get(pic))) return done;
            RenderSystem.bindTexture(id);
            int tw = org.lwjgl.opengl.GL11.glGetTexLevelParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0, org.lwjgl.opengl.GL11.GL_TEXTURE_WIDTH);
            int th = org.lwjgl.opengl.GL11.glGetTexLevelParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0, org.lwjgl.opengl.GL11.GL_TEXTURE_HEIGHT);
            if (tw <= 0 || th <= 0) return pic;
            var img = new com.mojang.blaze3d.platform.NativeImage(tw, th, false);
            img.downloadTexture(0, false);
            for (int yy = 0; yy < th; yy++)
                for (int xx = 0; xx < tw; xx++) img.setPixelRGBA(xx, yy, img.getPixelRGBA(xx, yy) | 0x00FFFFFF);
            ResourceLocation out = new ResourceLocation("nightblock", "hud_white/" + pic.getNamespace() + "/" + pic.getPath().replaceAll("[^a-z0-9/._-]", "_"));
            mc.getTextureManager().register(out, new net.minecraft.client.renderer.texture.DynamicTexture(img));
            WHITE.put(pic, out);
            WHITE_FROM.put(pic, id);
            return out;
        } catch (RuntimeException e) {
            return pic;
        }
    }

    /** How far the bars and the numbers lean forward, as a slope (ZA-style; 0.123.0). */
    private static final float BAR_LEAN = 0.75F, TEXT_LEAN = 0.2F, PLATE_LEAN = 0.3F;

    /** Pushes a shear: everything drawn until the pop leans right, rows above {@code pivotY} the more. */
    private static void lean(GuiGraphics g, float pivotY, float k) {
        g.pose().pushPose();
        g.pose().mulPoseMatrix(new org.joml.Matrix4f().translate(0, pivotY, 0).mul(new org.joml.Matrix4f().m10(-k)).translate(0, -pivotY, 0));
    }

    /**
     * The backing plate: a dark slanted slab running off the bottom-right corner, its face brushed with faint
     * horizontal streaks (fixed, so they do not crawl), a thin light edge along the top and a darker one down the
     * slanted side.
     */
    private static void plate(GuiGraphics g, int x, int top, int w, int h, long now) {
        lean(g, h, PLATE_LEAN);
        int right = w + 40;
        g.fill(x, top, right, h, 0x8C0C0C0E);
        for (int row = top + 1; row < h; row++) {
            int hsh = row * 0x9E3779B1;
            hsh ^= hsh >>> 15;
            int span = right - x;
            for (int k = 0; k < 2; k++) {
                hsh = hsh * 0x85EBCA6B + 0x632BE5AB;
                int a = (hsh >>> 8) & 255;
                int start = x + Math.floorMod(hsh, span), len = 6 + ((hsh >>> 16) & 31);
                int alpha = 0x08 + (a & 0x0F);
                g.fill(start, row, Math.min(right, start + len), row + 1, (alpha << 24) | 0xD8D8DC);
            }
        }
        g.fill(x, top, right, top + 1, 0x44FFFFFF);
        g.fill(x, top, x + 1, h, 0x66000000);
        g.fill(x + 1, top + 1, x + 2, h, 0x22FFFFFF);
        g.pose().popPose();
    }

    /** One kind of grenade: its picture and how many you carry. */
    private static void nade(GuiGraphics g, Font font, ItemStack icon, int count, int x, int y) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(0.75F, 0.75F, 1F);
        g.renderItem(icon, 0, 0);
        g.pose().popPose();
        g.drawString(font, "x" + count, x + 12, y + 2, 0xFFE8E2D6, true);
    }

    /** From the server (0.159.0): the meal that counts until dawn, and when the last hurt was. */
    private static int meal = -1, healDelay;
    private static long hurtNanos;

    static void meal(Meals.State m) {
        meal = m.meal();
        healDelay = m.delay();
        hurtNanos = System.nanoTime() - m.ago() * 50_000_000L;
    }

    /**
     * Healing (0.159.0; the food ring before): the meal you have eaten, or a heart, in a ring that fills while you go unhurt.
     * Full, you heal by yourself, and it glows as long as there is anything to heal. Nothing eaten and nothing to heal: not there.
     */
    private static void food(GuiGraphics g, LocalPlayer p, int x, int y, long now) {
        boolean hurt = p.getHealth() < p.getMaxHealth();
        if (meal < 0 && !hurt) return;
        float part = !hurt || healDelay <= 0 ? 1F : Math.min(1F, (now - hurtNanos) / 50_000_000F / healDelay);
        float cx = x + 9, cy = y + 9;
        g.flush();
        ring(g, cx, cy, 6.5F, 9F, 1F, 0xAA000000);
        int colour = part < 1 ? 0xFF9A8F80 : !hurt ? 0xFFE0A040 : (now / 500_000_000L) % 2 == 0 ? 0xFF7FD86A : 0xFF5FB84E;
        ring(g, cx, cy, 7F, 8.5F, part, colour);
        if (meal < 0 || meal >= Meals.Meal.values().length) {
            g.blit(new net.minecraft.resources.ResourceLocation("textures/gui/icons.png"), x + 5, y + 5, 53, 1, 7, 7);
            return;
        }
        g.pose().pushPose();
        g.pose().translate(cx - 5, cy - 5, 0);
        g.pose().scale(10 / 16F, 10 / 16F, 1F);
        g.renderItem(new ItemStack(Meals.Meal.values()[meal].icon()), 0, 0);
        g.pose().popPose();
    }

    /** A ring (part of one: from the top, clockwise) between two radii. */
    static void ring(GuiGraphics g, float cx, float cy, float r0, float r1, float part, int argb) {
        if (part <= 0) return;
        var m = g.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
        var buf = com.mojang.blaze3d.vertex.Tesselator.getInstance().getBuilder();
        buf.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.TRIANGLE_STRIP, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
        int a = argb >>> 24, r = argb >> 16 & 255, gr = argb >> 8 & 255, b = argb & 255;
        int steps = Math.max(2, (int) (48 * part));
        for (int i = 0; i <= steps; i++) {
            double t = -Math.PI / 2 + 2 * Math.PI * part * i / steps;
            float c = (float) Math.cos(t), sn = (float) Math.sin(t);
            buf.vertex(m, cx + c * r1, cy + sn * r1, 0).color(r, gr, b, a).endVertex();
            buf.vertex(m, cx + c * r0, cy + sn * r0, 0).color(r, gr, b, a).endVertex();
        }
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(buf.end());
        RenderSystem.enableDepthTest();
    }

    private static void bar(GuiGraphics g, int x, int y, int w, int h, int back) {
        g.fill(x, y, x + w, y + h, 0xAA000000);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, back);
    }

    // ---------------------------------------------------------------- TaCZ, by reflection

    private static boolean tried, ok;
    private static Method getIGun, display, hudTexture, current, barrel, useDummy, dummy, fireMode;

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
            fireMode = iGun.getMethod("getMainHandFireMode", net.minecraft.world.entity.LivingEntity.class);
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

    /** The held gun's fire mode as a word (AUTO, SEMI, BURST), or "" for none. */
    private static String fireMode() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || !tacz() || fireMode == null) return "";
        try {
            Object m = fireMode.invoke(null, p);
            String n = m == null ? "" : ((Enum<?>) m).name();
            return "UNKNOWN".equals(n) ? "" : n;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return "";
        }
    }

    private static boolean empty(ItemStack st) {
        int[] a = ammo(st);
        return a != null && a[0] == 0;
    }
}
