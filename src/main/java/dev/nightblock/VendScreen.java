package dev.nightblock;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Quaternionf;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The vending screen (0.156.0). Along the top everything the machine has; beneath, behind the glass, the one you picked,
 * turning on a butcher's hook, with its neighbours waiting either side. The arrows, the wheel, the arrow
 * keys or a click on the row turn it; the big button (or Enter) buys. Then the hook tips and it falls into the bin.
 */
public final class VendScreen extends Screen {
    private static final ResourceLocation HOOK = new ResourceLocation(Nightblock.MODID, "textures/gui/vend_hook.png");
    private static final int HW = 32, HH = 64;
    private static final int INK = 0xFFE4DCCB, DIM = 0xFF8F8778, GREEN = 0xFF5FE08A, RED = 0xFFE8705E, WHITE = 0xFFFFFFFF;
    private static final int CELL = 24, BUTTON = 26;
    /** After a sale: the hook tips, it falls, and the hook comes back down with another (milliseconds). */
    private static final int LETS_GO = 120, FALLS = 520, BACK = 900;

    /** Trim, frame, cabinet, glass from top to bottom, picked cell: one set for each style. */
    private static final int[][] COLOURS = {
            {0xFFE2B65A, 0xFF6B4A2C, 0xF5201712, 0xFF2C2620, 0xFF0D0B0C, 0xFF3F3020},
            {0xFFD79AE8, 0xFF5E3A72, 0xF51A121F, 0xFF2D2036, 0xFF0C080F, 0xFF3B2548},
            {0xFF9ED2E8, 0xFF8A3A34, 0xF5181A22, 0xFF26323E, 0xFF090C11, 0xFF2A3F4C}};

    private Vend.View view;
    /** The shopkeeper's menu it was opened from, to go back to (0.182.0), or null. */
    private KeeperScreen menu;
    /** Which one, counted without end in either direction so the carousel always turns the short way; and where it has turned to. */
    private int target;
    private double at;
    private long lastFrame, sold = -10_000, refused = -10_000;
    /** Something has been asked for and not answered yet, until this time at the latest. */
    private long waiting;
    private boolean landed = true;
    private int x0, y0, w, h, first;
    private net.minecraft.world.phys.Vec3 from;
    private final Map<String, LivingEntity> helpers = new HashMap<>();

    private VendScreen(Vend.View v) {
        super(Component.literal(v.title()));
        view = v;
    }

    /** From the server. */
    static void receive(Vend.View v) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof VendScreen s && s.view.serial() == v.serial()) s.update(v);
        else if (v.open()) {
            VendScreen s = new VendScreen(v);
            s.menu = KeeperScreen.from();
            mc.setScreen(s);
        }
    }

    private void update(Vend.View v) {
        int was = picked();
        String name = view.rows().isEmpty() ? "" : view.rows().get(was).name();
        boolean moved = v.rows().size() != view.rows().size();
        view = v;
        waiting = 0;
        if (moved) {
            // Something came or went: stay on the same thing if it is still there.
            int now = 0;
            for (int i = 0; i < v.rows().size(); i++) if (v.rows().get(i).name().equals(name)) now = i;
            target = now;
            at = now;
        }
        if (v.got() >= 0 && v.got() == picked()) {
            sold = Util.getMillis();
            landed = false;
        } else if (v.got() < 0) refused = Util.getMillis();
    }

    @Override
    protected void init() {
        w = Math.min(width - 12, 350);
        h = Math.min(height - 8, 230);
        x0 = (width - w) / 2;
        y0 = (height - h) / 2;
    }

    /** Knocked away from the machine: it does no more deals from here, so it shuts. */
    @Override
    public void tick() {
        if (minecraft.player == null) return;
        if (from == null) from = minecraft.player.position();
        else if (from.distanceToSqr(minecraft.player.position()) > 60) onClose();
    }

    @Override
    public void onClose() {
        if (menu != null && menu.stands()) minecraft.setScreen(menu);
        else super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        Net.CHANNEL.sendToServer(new Vend.Act(view.serial(), Vend.CLOSE, 0, ""));
    }

    // ---------------------------------------------------------------- what is where

    private int size() {
        return view.rows().size();
    }

    private int picked() {
        return size() == 0 ? 0 : Math.floorMod(target, size());
    }

    private Vend.Row row() {
        return size() == 0 ? null : view.rows().get(picked());
    }

    private int shown() {
        return Math.max(1, Math.min(size(), (w - 24) / CELL));
    }

    private int rowX() {
        return x0 + (w - shown() * CELL) / 2;
    }

    private int rowY() {
        return y0 + 26;
    }

    private int stageY() {
        return y0 + 54;
    }

    private int stageH() {
        return Math.max(50, h - 54 - 86);
    }

    private int buttonY() {
        return y0 + h - BUTTON - 7;
    }

    private int cellAt(double mx, double my) {
        if (my < rowY() || my >= rowY() + CELL || mx < rowX() || mx >= rowX() + shown() * CELL) return -1;
        int i = first + (int) (mx - rowX()) / CELL;
        return i < size() ? i : -1;
    }

    /** The arrows are the whole height of the glass, for small hands. */
    private int arrowAt(double mx, double my) {
        if (size() < 2 || my < stageY() || my >= stageY() + stageH()) return 0;
        return mx >= x0 + 6 && mx < x0 + 36 ? -1 : mx >= x0 + w - 36 && mx < x0 + w - 6 ? 1 : 0;
    }

    private boolean both(Vend.Row r) {
        return r.cost() > 0 && r.stars() > 0;
    }

    /** Left edge and width of the button that takes emeralds or stars; width 0: there is none. */
    private int[] button(Vend.Row r, int what) {
        boolean has = what == Vend.STARS ? r.stars() > 0 : r.cost() > 0 || r.stars() == 0;
        if (!has || !r.no().isEmpty() && what == Vend.STARS && r.cost() > 0) return new int[]{0, 0};
        if (both(r) && r.no().isEmpty()) {
            int bw = (w - 24) / 2;
            return new int[]{what == Vend.STARS ? x0 + 8 : x0 + w - 8 - bw, bw};
        }
        int bw = Math.min(w - 40, 190);
        return new int[]{x0 + (w - bw) / 2, bw};
    }

    private boolean canPay(Vend.Row r, int what) {
        if (what == Vend.STARS) return view.stars() >= r.stars();
        return view.emeralds() >= r.cost() || minecraft.player != null && minecraft.player.isCreative();
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ---------------------------------------------------------------- drawing

    private void icon(GuiGraphics g, ItemStack st, float cx, float cy, float size, float light) {
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().scale(size / 16F, size / 16F, 1F);
        RenderSystem.setShaderColor(light, light, light, 1F);
        g.renderItem(st, -8, -8);
        g.flush();
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        g.pose().popPose();
    }

    /** The thing itself, turning. */
    private void model(GuiGraphics g, Vend.Row r, float cx, float cy, float size, float turn, float light) {
        LivingEntity helper = r.entity().isEmpty() ? null : helper(r.entity());
        RenderSystem.setShaderColor(light, light, light, 1F);
        if (helper != null) {
            g.flush();
            int scale = Math.max(4, (int) (size * 0.95F / Math.max(helper.getBbHeight(), helper.getBbWidth() * 1.2F)));
            g.pose().pushPose();
            g.pose().translate(0, 0, 60);
            InventoryScreen.renderEntityInInventory(g, (int) cx, (int) (cy + helper.getBbHeight() * scale / 2F), scale,
                    new Quaternionf().rotateZ(Mth.PI).rotateX(-0.12F).rotateY(turn * Mth.DEG_TO_RAD), null, helper);
            g.pose().popPose();
        } else {
            BakedModel m = minecraft.getItemRenderer().getModel(r.icon(), minecraft.level, minecraft.player, 0);
            boolean block = m.isGui3d() && !m.isCustomRenderer();
            // A gun is far longer than a square picture: smaller, and smaller still while it waits its turn.
            float s = size * (block ? 1.35F : m.isCustomRenderer() ? size > 40 ? 0.72F : 0.6F : 1.05F);
            // A flat picture shows no more than its edge half way round: it sways to and fro instead.
            if (!m.isGui3d()) turn = 48F * Mth.sin(turn * Mth.DEG_TO_RAD);
            g.flush();
            g.pose().pushPose();
            g.pose().translate(cx, cy, 150);
            g.pose().scale(s, -s, s);
            g.pose().mulPose(Axis.XP.rotationDegrees(block ? 20 : 8));
            g.pose().mulPose(Axis.YP.rotationDegrees(turn));
            if (m.usesBlockLight()) Lighting.setupFor3DItems();
            else Lighting.setupForFlatItems();
            minecraft.getItemRenderer().render(r.icon(), ItemDisplayContext.FIXED, false, g.pose(), g.bufferSource(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, m);
            g.flush();
            Lighting.setupFor3DItems();
            g.pose().popPose();
        }
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
    }

    /** How far above the middle of the glass its middle hangs, so that the hook is through the top of it. */
    private float hang(Vend.Row r) {
        if (!r.entity().isEmpty() && helper(r.entity()) != null) return 0;
        BakedModel m = minecraft.getItemRenderer().getModel(r.icon(), minecraft.level, minecraft.player, 0);
        if (m.isCustomRenderer()) return 13;
        if (m.isGui3d()) return 2;
        // A flat picture: the first row with anything in it, about the middle.
        var pic = m.getParticleIcon(net.minecraftforge.client.model.data.ModelData.EMPTY).contents();
        int pw = pic.width(), ph = pic.height(), top = 0;
        look:
        for (; top < ph / 2; top++) for (int x = pw * 6 / 16; x < pw * 10 / 16; x++) if (!pic.isTransparent(0, x, top)) break look;
        return 54F * top / ph - 3;
    }

    private LivingEntity helper(String id) {
        return helpers.computeIfAbsent(id, k -> {
            try {
                var t = ForgeRegistries.ENTITY_TYPES.getValue(ResourceLocation.tryParse(k));
                return t != null && t.create(minecraft.level) instanceof LivingEntity e ? e : null;
            } catch (RuntimeException e) {
                return null;                 // it will not stand in a shop window: its picture will do
            }
        });
    }

    /** The hook on its chain: swung by so many degrees about its top. */
    private void hook(GuiGraphics g, float cx, int y, float swing, boolean front) {
        g.flush();
        g.pose().pushPose();
        g.pose().translate(cx, y, front ? 330 : 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(swing));
        RenderSystem.enableBlend();
        g.blit(HOOK, -HW / 2, 0, front ? HW : 0, 0, HW, HH, HW * 2, HH);
        g.pose().popPose();
    }

    private void purse(GuiGraphics g, int[] c) {
        int x = x0 + w - 9;
        String s = String.valueOf(view.emeralds());
        icon(g, new ItemStack(Items.EMERALD), x - 7, y0 + 12, 14, 1F);
        x -= 17 + font.width(s);
        g.drawString(font, s, x, y0 + 8, GREEN, false);
        if (view.style() == Vend.BALLOON) {
            s = String.valueOf(view.stars());
            icon(g, new ItemStack(Items.NETHER_STAR), x - 14, y0 + 12, 14, 1F);
            g.drawString(font, s, x - 24 - font.width(s), y0 + 8, 0xFFE6F2FF, false);
        }
    }

    private void cabinet(GuiGraphics g, int[] c) {
        g.fill(x0 - 2, y0 - 2, x0 + w + 2, y0 + h + 2, 0xFF0B090B);
        g.fill(x0 - 1, y0 - 1, x0 + w + 1, y0 + h + 1, c[1]);
        g.fill(x0 + 2, y0 + 2, x0 + w - 2, y0 + h - 2, c[2]);
        for (int i = 0; i < 4; i++) {                       // four screws
            int x = i % 2 == 0 ? x0 + 4 : x0 + w - 7, y = i < 2 ? y0 + 4 : y0 + h - 7;
            g.fill(x, y, x + 3, y + 3, c[1]);
            g.fill(x + 1, y + 1, x + 2, y + 2, 0xFF0B090B);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        long now = Util.getMillis();
        double dt = lastFrame == 0 ? 0 : Math.min(0.1, (now - lastFrame) / 1000.0);
        lastFrame = now;
        at += (target - at) * (1 - Math.exp(-dt * 11));
        if (Math.abs(target - at) < 0.004) at = target;

        int[] c = COLOURS[Mth.clamp(view.style(), 0, COLOURS.length - 1)];
        cabinet(g, c);
        g.pose().pushPose();
        g.pose().translate(x0 + 11, y0 + (Fonts.on() ? 5 : 8), 0);
        if (Fonts.on()) g.pose().scale(2F, 2F, 1F);
        g.drawString(font, title.copy().withStyle(Fonts.style(Fonts.HEADING)), 0, 0, c[0], false);
        g.pose().popPose();
        purse(g, c);

        // The row of everything.
        int n = size(), p = picked();
        first = Mth.clamp(first, Math.max(0, p - shown() + 1), Math.min(p, Math.max(0, n - shown())));
        int over = cellAt(mx, my);
        for (int i = first; i < Math.min(n, first + shown()); i++) {
            Vend.Row r = view.rows().get(i);
            int x = rowX() + (i - first) * CELL, y = rowY();
            g.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, i == p ? c[5] : i == over ? 0xFF2F2A31 : 0xFF17141A);
            g.renderOutline(x + 1, y + 1, CELL - 2, CELL - 2, i == p ? c[0] : i == over ? c[1] : 0xFF2C2730);
            icon(g, r.icon(), x + CELL / 2F, y + CELL / 2F, 16, r.no().isEmpty() ? 1F : 0.35F);
            if (r.icon().getCount() > 1) {
                String many = String.valueOf(r.icon().getCount());
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.drawString(font, many, x + CELL - 2 - font.width(many), y + CELL - 10, 0xFFFFFFFF, true);
                g.pose().popPose();
            }
        }
        if (first > 0) g.drawString(font, "<", rowX() - 7, rowY() + 8, c[0], false);
        if (first + shown() < n) g.drawString(font, ">", rowX() + shown() * CELL + 2, rowY() + 8, c[0], false);

        stage(g, mx, my, now, c);

        Vend.Row r = row();
        int cx = x0 + w / 2, y = stageY() + stageH() + 5;
        if (r == null) {
            g.drawCenteredString(font, "Sold out.", cx, y, DIM);
            return;
        }
        String name = r.icon().getCount() > 1 ? r.name() + " x" + r.icon().getCount() : r.name();
        if (!r.note().isEmpty()) name += "  (" + r.note() + ")";
        g.drawCenteredString(font, name, cx, y, c[0]);
        int lines = 0;
        for (FormattedCharSequence s : font.split(Component.literal(r.desc()), w - 20)) {
            if (++lines > 3) break;
            g.drawString(font, s, cx - font.width(s) / 2, y + 2 + lines * 10, INK, false);
        }
        press(g, mx, my, now, r, Vend.STARS, c);
        press(g, mx, my, now, r, Vend.EMERALDS, c);
    }

    private void stage(GuiGraphics g, int mx, int my, long now, int[] c) {
        int x = x0 + 6, y = stageY(), sw = w - 12, sh = stageH(), cx = x0 + w / 2, n = size();
        g.fill(x - 1, y - 1, x + sw + 1, y + sh + 1, c[1]);
        g.fillGradient(x, y, x + sw, y + sh, c[3], c[4]);
        g.enableScissor(x, y, x + sw, y + sh);
        // The bin it falls into.
        g.fill(cx - 46, y + sh - 7, cx + 46, y + sh, 0xFF050405);
        g.fill(cx - 46, y + sh - 8, cx + 46, y + sh - 7, c[1]);
        if (n > 0) {
            long t = now - sold;
            double off = Math.min(1, Math.abs(target - at) * 1.6);
            // While it turns the hook is up out of the way; after a sale it goes to fetch the next.
            double lift = off, drop = 0;
            // It is never quite still. Turning the carousel sets it swinging.
            float swing = 2.2F * Mth.sin(now % 3600L / 3600F * Mth.TWO_PI) + (float) Mth.clamp((target - at) * 9, -14, 14), tip = 0;
            boolean held = true;
            if (t < LETS_GO) tip = 24F * t / LETS_GO;
            else if (t < FALLS) {
                tip = 24F * (1 - (float) (t - LETS_GO) / (FALLS - LETS_GO));
                drop = Math.pow((t - LETS_GO) / 1000.0, 2) * 900;
                if (!landed && drop > sh * 0.6) {
                    landed = true;
                    play(SoundEvents.DISPENSER_DISPENSE, 0.7F, 0.7F);
                }
            } else if (t < BACK) {
                lift = Math.max(off, 1 - (double) (t - FALLS) / (BACK - FALLS));
                lift *= lift;
                held = false;
            }
            int hookY = y - 24 - (int) (lift * HH);
            float midY = y + 49, turn = (now % 5200L) / 5200F * 360F;
            if (now - refused < 350) cx += (int) (Math.sin((now - refused) * 0.05) * 3 * (1 - (now - refused) / 350.0));

            // The neighbours, small and dim, coming round.
            for (int i = (int) Math.floor(at) - 2; i <= (int) Math.ceil(at) + 2; i++) {
                double d = i - at;
                if (Math.abs(d) > (n == 1 ? 0.5 : n < 4 ? 1.4 : 2.3) || i == target && off < 0.02) continue;
                double near = Math.max(0, 1 - Math.abs(d));
                float px = cx + (float) (Math.sin(Mth.clamp(d, -2.4, 2.4) * 0.62) * (sw / 2.0 - 34) * 1.05);
                model(g, view.rows().get(Math.floorMod(i, n)), px, midY + 8 - (float) near * 8, (float) (30 + 22 * near), turn, (float) (0.6 + 0.4 * near));
            }
            hook(g, cx, hookY, swing + tip, false);
            if (off < 0.02) {
                Vend.Row r = row();
                float rest = midY - hang(r), iy = held ? rest + (float) drop : rest - (float) (lift * (HH + 24));
                // What hangs there swings along with it; once let go it falls straight.
                float ix = cx - (drop > 0 ? 0 : (float) Math.tan(swing * Mth.DEG_TO_RAD) * (iy - hookY));
                model(g, r, ix, iy, 52, turn, r.no().isEmpty() ? 1F : 0.45F);
            }
            hook(g, cx, hookY, swing + tip, true);
        }
        g.disableScissor();
        if (n > 1) {
            int over = arrowAt(mx, my);
            for (int s = -1; s <= 1; s += 2) {
                int ax = s < 0 ? x0 + 6 : x0 + w - 36, ay = y + sh / 2;
                g.pose().pushPose();
                g.pose().translate(0, 0, 340);
                if (over == s) g.fill(ax, y, ax + 30, y + sh, 0x30FFFFFF);
                for (int k = 0; k < 11; k++) {              // a solid arrowhead
                    int ex = s < 0 ? ax + 9 + k : ax + 20 - k;
                    g.fill(ex, ay - k, ex + 1, ay + k + 1, over == s ? WHITE : c[0]);
                }
                g.pose().popPose();
            }
        }
    }

    private void press(GuiGraphics g, int mx, int my, long now, Vend.Row r, int what, int[] c) {
        int[] b = button(r, what);
        if (b[1] == 0) return;
        int x = b[0], bw = b[1], y = buttonY();
        boolean open = r.no().isEmpty(), pays = open && canPay(r, what), over = pays && in(mx, my, x, y, bw, BUTTON);
        int down = now - sold < 150 ? 1 : 0;
        g.fill(x, y + 2, x + bw, y + BUTTON + 2, 0xFF0B090B);
        g.fill(x, y + down, x + bw, y + BUTTON + down, !pays ? 0xFF26222A : over ? 0xFF3F8A52 : 0xFF2C6A3D);
        if (pays) g.fill(x + 1, y + 1 + down, x + bw - 1, y + 3 + down, over ? 0xFF6CC584 : 0xFF459A5B);
        g.renderOutline(x, y + down, bw, BUTTON, over ? WHITE : pays ? c[0] : 0xFF3A353D);
        int ty = y + 9 + down;
        if (!open) {
            g.drawCenteredString(font, r.no(), x + bw / 2, ty, DIM);
            return;
        }
        String word = pays ? "BUY" : "Not enough", cost = String.valueOf(what == Vend.STARS ? r.stars() : r.cost());
        int tw = font.width(word) + 8 + font.width(cost) + 17, tx = x + (bw - tw) / 2;
        g.drawString(font, word, tx, ty, pays ? WHITE : DIM, pays);
        tx += font.width(word) + 8;
        g.drawString(font, cost, tx, ty, pays ? WHITE : RED, pays);
        icon(g, new ItemStack(what == Vend.STARS ? Items.NETHER_STAR : Items.EMERALD), tx + font.width(cost) + 10, y + BUTTON / 2F + down, 14, pays ? 1F : 0.6F);
    }

    // ---------------------------------------------------------------- hands

    private void play(SoundEvent s, float pitch, float volume) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(s, pitch, volume));
    }

    private void step(int by) {
        if (size() < 2 || by == 0) return;
        target += by;
        sold = -10_000;
        play(SoundEvents.UI_BUTTON_CLICK.value(), 1.3F, 0.25F);
    }

    /** To one in the row, whichever way round is shorter. */
    private void go(int i) {
        int n = size(), d = Math.floorMod(i - picked(), n);
        step(d > n / 2 ? d - n : d);
    }

    private void buy(int what) {
        Vend.Row r = row();
        // Not while the last one is still falling: a double click buys one.
        if (r == null || !r.no().isEmpty() || Util.getMillis() - sold < FALLS || Util.getMillis() < waiting) return;
        if (!canPay(r, what)) {
            refused = Util.getMillis();
            play(SoundEvents.UI_BUTTON_CLICK.value(), 0.6F, 0.25F);
            return;
        }
        waiting = Util.getMillis() + 2000;
        Net.CHANNEL.sendToServer(new Vend.Act(view.serial(), what, picked(), r.name()));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        int i = cellAt(mx, my), a = arrowAt(mx, my);
        if (i >= 0) go(i);
        else if (a != 0) step(a);
        else {
            Vend.Row r = row();
            for (int what = Vend.EMERALDS; r != null && what <= Vend.STARS; what++) {
                int[] b = button(r, what);
                if (b[1] > 0 && in(mx, my, b[0], buttonY(), b[1], BUTTON)) {
                    buy(what);
                    return true;
                }
            }
            return super.mouseClicked(mx, my, button);
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        step(-(int) Math.signum(amount));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        switch (key) {
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D, GLFW.GLFW_KEY_TAB -> step(1);
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> step(-1);
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
                Vend.Row r = row();
                if (r != null && !both(r)) buy(r.cost() > 0 || r.stars() == 0 ? Vend.EMERALDS : Vend.STARS);
            }
            default -> {
                return super.keyPressed(key, scan, mods);
            }
        }
        return true;
    }
}
