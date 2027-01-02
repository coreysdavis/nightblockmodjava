package dev.nightblock;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * The Arsenal Bench's screen (0.98.0). Down the left, what you came for: your guns, helpers, traps, building, supplies.
 * In the middle, that page's things, each with its price - green when you can pay, red when you cannot, grey with the
 * night it comes. On the right, the one you point at or picked: big, what it does, and one button. The mouse wheel
 * scrolls, the arrow keys and Enter work too, a double click buys. Selling asks twice. The Relic Shrine is the same
 * screen in violet (0.107.0), with its own pages, and stars to spend on some of them. The Gunsmith is it in steel blue
 * (0.114.0): a page for each slot of the gun in hand, and one to sell the loose parts in your pockets.
 */
public final class ArsenalScreen extends Screen {
    private record Page(String id, String name, ItemStack icon) {}

    private static final int BACK = 0xF2100F14, PANEL = 0xFF1A181E, LINE = 0xFF3A3530, INK = 0xFFE4DCCB, DIM = 0xFF8F8778,
            GREEN = 0xFF5FE08A, RED = 0xFFE8705E;
    private static final int ROW = 24, RAIL = 82;

    /** The page last looked at, for the next visit. */
    private static final String[] LAST = {"guns", "forever", "SCOPE"};
    private String page;
    /** The bench's own colour, and the backs of what is picked. */
    private final int GOLD, LIT, EDGE, HERE;
    private final boolean relic, smith;

    private Arsenal.View view;
    private int picked, scroll;
    private long sure, lastClick;
    private int x0, y0, w, h;

    private ArsenalScreen(Arsenal.View v) {
        super(Component.literal(v.bench() == Arsenal.RELIC ? "Relic Shrine" : v.bench() == Arsenal.GUNSMITH ? "Gunsmith" : "Arsenal"));
        view = v;
        relic = v.bench() == Arsenal.RELIC;
        smith = v.bench() == Arsenal.GUNSMITH;
        page = LAST[v.bench()];
        GOLD = relic ? 0xFFC3A2FF : smith ? 0xFF86CBDA : 0xFFE2B65A;
        LIT = relic ? 0xFF2F2542 : smith ? 0xFF1E3239 : 0xFF3A3020;
        EDGE = relic ? 0xFF584680 : smith ? 0xFF3F6A75 : 0xFF6B5636;
        HERE = relic ? 0xFF2A2338 : smith ? 0xFF1B2A30 : 0xFF332A1C;
    }

    /** From the server. */
    static void receive(Arsenal.View v) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof ArsenalScreen s && s.view.bench() == v.bench()) s.update(v);
        else if (v.open()) mc.setScreen(new ArsenalScreen(v));
    }

    private void update(Arsenal.View v) {
        view = v;
        clamp();
    }

    @Override
    protected void init() {
        w = Math.min(width - 12, 424);
        h = Math.min(height - 12, 232);
        x0 = (width - w) / 2;
        y0 = (height - h) / 2;
        if (rows(page).isEmpty()) page = smith ? pages().get(0).id : relic ? "forever" : "guns";
        clamp();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        Net.CHANNEL.sendToServer(new Arsenal.Act(Arsenal.CLOSE, 0, 0, ""));
    }

    // ---------------------------------------------------------------- what is where

    private List<Page> pages() {
        List<Page> l = new ArrayList<>();
        if (relic) {
            List<Arsenal.Row> guns = rows("start");
            l.add(new Page("forever", "Upgrades", new ItemStack(Items.NETHER_STAR)));
            l.add(new Page("start", "First gun", guns.isEmpty() ? Gui.gunPicture() : guns.get(0).icon()));
            l.add(new Page("pets", "Pets", new ItemStack(Pets.ICONS.get(Pets.Kind.DOG).get())));
            l.add(new Page("looks", "Prestige", new ItemStack(ModContent.LOOKS.get(Looks.Look.HEN).get())));
            l.add(new Page("spares", "Spares", new ItemStack(ModContent.ARSENAL_BENCH.get())));
            l.add(new Page("record", "Record", new ItemStack(Items.WRITTEN_BOOK)));
            l.removeIf(p -> rows(p.id).isEmpty());
            return l;
        }
        if (smith) {
            String[][] slots = {{"SCOPE", "Sights"}, {"MUZZLE", "Muzzles"}, {"GRIP", "Grips"}, {"STOCK", "Stocks"}, {"LASER", "Lasers"}, {"EXTENDED_MAG", "Magazines"}};
            for (String[] s : slots) {
                List<Arsenal.Row> r = rows(s[0]);
                if (!r.isEmpty()) l.add(new Page(s[0], s[1], r.get(0).icon()));
            }
            l.add(new Page("sell", "Sell parts", new ItemStack(Items.EMERALD)));
            return l;
        }
        List<Arsenal.Row> mine = rows("guns");
        l.add(new Page("guns", "My guns", mine.isEmpty() ? Gui.gunPicture() : mine.get(0).icon()));
        l.add(new Page("sale", "Buy guns", Gui.gunPicture()));
        l.add(new Page("helpers", "Helpers", new ItemStack(ModMobs.SENTRY_KIT.get())));
        l.add(new Page("traps", "Traps", new ItemStack(NightTrap.KITS.get(0).get())));
        l.add(new Page("building", "Building", new ItemStack(Items.OAK_PLANKS)));
        l.add(new Page("supplies", "Supplies", new ItemStack(Items.GOLDEN_APPLE)));
        l.removeIf(p -> !p.id.equals("guns") && rows(p.id).isEmpty());
        return l;
    }

    private List<Arsenal.Row> rows(String page) {
        List<Arsenal.Row> l = new ArrayList<>();
        for (Arsenal.Row r : view.rows()) if (r.page().equals(page)) l.add(r);
        return l;
    }

    private int side() {
        return Mth.clamp(w * 34 / 100, 108, 146);
    }

    private int listX() {
        return x0 + RAIL + 6;
    }

    private int listW() {
        return w - RAIL - side() - 18;
    }

    private int top() {
        return y0 + 28;
    }

    private int shown() {
        return Math.max(1, (h - 36) / ROW);
    }

    private void clamp() {
        int n = rows(page).size();
        picked = Mth.clamp(picked, 0, Math.max(0, n - 1));
        scroll = Mth.clamp(scroll, 0, Math.max(0, n - shown()));
    }

    private Arsenal.Row row() {
        List<Arsenal.Row> l = rows(page);
        return l.isEmpty() ? null : l.get(Math.min(picked, l.size() - 1));
    }

    private int rowAt(double mx, double my) {
        if (mx < listX() || mx >= listX() + listW() || my < top() || my >= top() + shown() * ROW) return -1;
        int i = scroll + (int) (my - top()) / ROW;
        return i < rows(page).size() ? i : -1;
    }

    /** A line's name: the Gunsmith's are its parts' own (TaCZ names them on this side only). */
    private static String name(Arsenal.Row r) {
        if (!r.name().isEmpty()) return r.kind() == Arsenal.STOCK && r.icon().getCount() > 1 ? r.name() + " x" + r.icon().getCount() : r.name();
        String n = r.icon().getHoverName().getString();
        return r.kind() == Gunsmith.LOOSE && r.level() > 1 ? n + " x" + r.level() : n;
    }

    /** Waits for a later night. */
    private static boolean locked(Arsenal.Row r) {
        return r.kind() != Arsenal.GUN && (r.kind() < Relics.FOREVER || r.kind() == Gunsmith.PART || r.kind() == Relics.PET) && !r.no().isEmpty();
    }

    /** Asks twice before it goes. */
    private static boolean selling(Arsenal.Row r) {
        return r.kind() == Arsenal.GUN || r.kind() == Gunsmith.LOOSE;
    }

    /** Is it paid for in stars? */
    private static boolean stars(Arsenal.Row r) {
        return r.kind() == Relics.FOREVER || r.kind() == Relics.START || r.kind() == Relics.PET && r.up() == Relics.LOCKED;
    }

    private boolean canPay(Arsenal.Row r) {
        return stars(r) ? view.stars() >= r.cost() : canPay(r.cost());
    }

    private boolean canPay(int cost) {
        return view.emeralds() >= cost || minecraft.player != null && minecraft.player.isCreative();
    }

    // ---------------------------------------------------------------- drawing

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private String cut(String s, int most) {
        return font.width(s) <= most ? s : font.plainSubstrByWidth(s, most - 6) + "...";
    }

    private void icon(GuiGraphics g, ItemStack st, float cx, float cy, float size, boolean dark) {
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().scale(size / 16F, size / 16F, 1F);
        if (dark) RenderSystem.setShaderColor(0.4F, 0.4F, 0.45F, 1F);
        g.renderItem(st, -8, -8);
        g.flush();
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        g.pose().popPose();
    }

    private void price(GuiGraphics g, int cost, boolean stars, int right, int y, int colour) {
        String s = String.valueOf(cost);
        icon(g, new ItemStack(stars ? Items.NETHER_STAR : Items.EMERALD), right - 5, y + 4, 10, false);
        g.drawString(font, s, right - 12 - font.width(s), y, colour, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        g.fill(x0 - 1, y0 - 1, x0 + w + 1, y0 + h + 1, EDGE);
        g.fill(x0, y0, x0 + w, y0 + h, BACK);
        // The head: what this is, and what you have to spend.
        g.pose().pushPose();
        g.pose().translate(x0 + 8, y0 + (Fonts.on() ? 5 : 8), 0);
        if (Fonts.on()) g.pose().scale(2F, 2F, 1F);
        g.drawString(font, title.copy().withStyle(Fonts.style(Fonts.HEADING)), 0, 0, GOLD, false);
        g.pose().popPose();
        String purse = String.valueOf(view.emeralds());
        icon(g, new ItemStack(Items.EMERALD), x0 + w - 14, y0 + 12, 14, false);
        g.drawString(font, purse, x0 + w - 24 - font.width(purse), y0 + 8, GREEN, false);
        if (relic) {
            int sx = x0 + w - 34 - font.width(purse);
            String stars = String.valueOf(view.stars());
            icon(g, new ItemStack(Items.NETHER_STAR), sx - 6, y0 + 12, 14, false);
            g.drawString(font, stars, sx - 16 - font.width(stars), y0 + 8, 0xFFE6F2FF, false);
        }
        g.fill(x0 + 6, y0 + 22, x0 + w - 6, y0 + 23, LINE);

        // The pages.
        int y = top();
        for (Page p : pages()) {
            boolean here = p.id.equals(page), over = in(mx, my, x0 + 4, y, RAIL, 26);
            if (here || over) g.fill(x0 + 4, y, x0 + 4 + RAIL, y + 26, here ? HERE : 0xFF24212A);
            if (here) g.fill(x0 + 4, y, x0 + 6, y + 26, GOLD);
            icon(g, p.icon, x0 + 19, y + 13, 16, false);
            g.drawString(font, cut(p.name, RAIL - 32), x0 + 32, y + 9, here ? GOLD : INK, false);
            y += 28;
        }

        // The things on the page.
        List<Arsenal.Row> l = rows(page);
        int lx = listX(), lw = listW();
        for (int i = scroll; i < l.size() && i < scroll + shown(); i++) {
            Arsenal.Row r = l.get(i);
            int ry = top() + (i - scroll) * ROW;
            boolean locked = locked(r);
            g.fill(lx, ry, lx + lw, ry + ROW - 2, i == picked ? LIT : rowAt(mx, my) == i ? 0xFF2A2731 : PANEL);
            if (i == picked) g.renderOutline(lx, ry, lw, ROW - 2, GOLD);
            icon(g, r.icon(), lx + 12, ry + 11, 16, locked);
            int right = lx + lw - 5;
            if (r.kind() == Arsenal.GUN) {
                pips(g, r, right - r.levels() * 7, ry + 8);
                right -= r.levels() * 7 + 4;
            } else if (r.kind() == Relics.FOREVER || r.kind() == Relics.RECORD || r.kind() == Relics.START && r.up() > 0) {
                String s = r.kind() == Relics.RECORD ? r.no() : r.kind() == Relics.START ? r.up() == Relics.USED ? "In use" : "Yours" : r.level() + "/" + r.levels();
                boolean done = r.kind() == Relics.FOREVER && r.level() >= r.levels() || r.up() == Relics.USED;
                right -= font.width(s);
                g.drawString(font, s, right, ry + 7, done || r.kind() == Relics.RECORD ? GOLD : DIM, false);
                right -= 4;
            } else if (r.kind() == Relics.LOOK) {
                boolean wear = Looks.WEAR.equals(r.id());
                String s = r.up() == Relics.USED ? wear ? "On" : "Worn" : r.up() == Relics.OWNED ? wear ? "Off" : "Yours" : "";
                right -= font.width(s);
                g.drawString(font, s, right, ry + 7, r.up() == Relics.USED ? GOLD : DIM, false);
                right -= 4;
            } else if (r.kind() == Relics.PET && r.up() == Relics.USED) {
                right -= font.width("With you");
                g.drawString(font, "With you", right, ry + 7, GOLD, false);
                right -= 4;
            } else if (r.kind() == Gunsmith.PART && r.up() == Gunsmith.ON) {
                right -= font.width("Fitted");
                g.drawString(font, "Fitted", right, ry + 7, GOLD, false);
                right -= 4;
            } else if (locked) {
                right -= font.width(r.no());
                g.drawString(font, r.no(), right, ry + 7, DIM, false);
                right -= 4;
            } else {
                price(g, r.cost(), stars(r), right, ry + 7, canPay(r) ? GREEN : RED);
                right -= 16 + font.width(String.valueOf(r.cost()));
            }
            g.drawString(font, cut(name(r), right - lx - 26), lx + 25, ry + 7, locked ? DIM : INK, false);
        }
        if (l.isEmpty()) g.drawWordWrap(font, Component.literal(smith ? "No loose parts in your pockets. Parts you take off a gun, or find in an Attachment Case, can be sold here." + (pages().size() == 1 ? " Hold a gun to see what fits it." : "") : "You are not carrying a gun."), lx + 4, top() + 6, lw - 8, DIM);
        if (l.size() > shown()) {
            int all = shown() * ROW - 2, bar = Math.max(12, all * shown() / l.size());
            int by = top() + (all - bar) * scroll / (l.size() - shown());
            g.fill(lx + lw + 1, top(), lx + lw + 3, top() + all, 0xFF24212A);
            g.fill(lx + lw + 1, by, lx + lw + 3, by + bar, EDGE);
        }

        barTip = false;
        detail(g, mx, my);
        if (barTip) g.renderComponentTooltip(font, List.of(
                Component.literal("Toward your next prestige").withStyle(ChatFormatting.LIGHT_PURPLE),
                Component.literal("Every star you earn fills this bar,"),
                Component.literal("even the ones you spend."),
                Component.literal("When it is full, pick one look to keep for good."),
                Component.literal("Prestiging empties the bar."),
                Component.literal("Your stars stay yours to spend.").withStyle(ChatFormatting.GRAY)), mx, my);
    }

    /** The mouse is over a look's prestige bar: its tooltip goes on top of everything, last. */
    private boolean barTip;

    private void pips(GuiGraphics g, Arsenal.Row r, int x, int y) {
        for (int k = 0; k < r.levels(); k++) g.fill(x + k * 7, y, x + k * 7 + 5, y + 5, k < r.level() ? GOLD : 0xFF454049);
    }

    private int sideX() {
        return x0 + w - side() - 6;
    }

    private int buttonY() {
        return y0 + h - 28;
    }

    private void detail(GuiGraphics g, int mx, int my) {
        int x = sideX(), sw = side(), y = top();
        g.fill(x, y, x + sw, y0 + h - 6, PANEL);
        Arsenal.Row r = row();
        if (r == null) return;
        boolean gun = r.kind() == Arsenal.GUN, forever = r.kind() == Relics.FOREVER, record = r.kind() == Relics.RECORD, locked = !gun && !r.no().isEmpty();
        boolean loose = r.kind() == Gunsmith.LOOSE, part = r.kind() == Gunsmith.PART;
        boolean small = h < 215;
        boolean look = r.kind() == Relics.LOOK, figure = look && !small && LooksClient.hasFigure(r.id());
        if (figure) {
            // Myself with it on. A cape or a hat hides nothing of the rest: room above for the moon.
            g.flush();
            LooksClient.figure(g, x + sw / 2, y + 78, 28, r.id());
            y += 84;
        } else if (r.kind() == Relics.PET && !small) {
            g.flush();
            PetModels.figure(g, x + sw / 2, y + 48, r.id());
            y += 58;
        } else {
            icon(g, r.icon(), x + sw / 2F, y + (small ? 18 : 25), small ? 28 : 42, locked && !forever && !record);
            y += small ? 36 : 50;
        }
        for (FormattedCharSequence s : font.split(Component.literal(name(r)), sw - 12)) {
            g.drawString(font, s, x + (sw - font.width(s)) / 2, y, GOLD, false);
            y += 10;
        }
        if (gun || forever && r.levels() * 7 < sw - 8) {
            pips(g, r, x + (sw - r.levels() * 7 + 2) / 2, y + 1);
            y += 10;
        }
        if (record) {
            g.drawString(font, r.no(), x + (sw - font.width(r.no())) / 2, y + 1, 0xFFFFFFFF, false);
            y += 13;
        }
        y += 2;
        int end = (gun && r.up() > 0 ? buttonY() - 22 : look && r.up() == Relics.LOCKED ? buttonY() - 14 : buttonY()) - 3;
        List<String> lines = new ArrayList<>(r.notes());
        if (!r.desc().isEmpty()) lines.add(0, r.desc());
        for (String line : lines) {
            for (FormattedCharSequence s : font.split(Component.literal(line), sw - 12)) {
                if (y + 9 > end) break;
                g.drawString(font, s, x + 6, y, INK, false);
                y += 10;
            }
            y += 2;
        }
        if (record) return;
        if (look) {
            boolean ready = r.level() >= r.levels();
            if (r.up() == Relics.LOCKED) {
                int bx = x + 5, bw = sw - 10, by = buttonY() - 12;
                String s = r.level() + " / " + r.levels() + " to next prestige";
                g.fill(bx, by, bx + bw, by + 9, 0xFF24212A);
                g.fill(bx, by, bx + bw * Math.min(r.level(), r.levels()) / Math.max(1, r.levels()), by + 9, ready ? 0xFF7A5CC0 : EDGE);
                g.drawString(font, s, bx + (bw - font.width(s)) / 2, by + 1, 0xFFFFFFFF, false);
                if (mx >= bx && mx < bx + bw && my >= by && my < by + 9) barTip = true;
                button(g, mx, my, buttonY(), !ready ? "Earn " + (r.levels() - r.level()) + " more" : asking() ? "This one?" : "Prestige", -1, ready, asking() ? 0xFF6A4AB0 : 0xFF4A3580);
            } else if (Looks.WEAR.equals(r.id())) button(g, mx, my, buttonY(), r.up() == Relics.USED ? "Turn it off" : "Turn it on", -1, true, r.up() == Relics.USED ? 0xFF3A3345 : 0xFF2F4A35);
            else button(g, mx, my, buttonY(), r.up() == Relics.USED ? "Take it off" : "Wear it", -1, true, r.up() == Relics.USED ? 0xFF3A3345 : 0xFF2F4A35);
            return;
        }
        if (r.kind() == Relics.PET && r.up() > 0 && (r.up() == Relics.USED || r.no().isEmpty())) {
            boolean here = r.up() == Relics.USED;
            button(g, mx, my, buttonY(), here ? "With you" : canPay(r) ? "Call it" : "Too dear", here ? -1 : r.cost(), !here && canPay(r), 0xFF2F4A35);
        } else if (part && r.up() == Gunsmith.ON) {
            button(g, mx, my, buttonY(), "Take it off", -1, true, 0xFF2E3F4A);
        } else if (loose) {
            button(g, mx, my, buttonY(), asking() ? "Really sell?" : "Sell for", asking() ? -1 : r.cost(), true, asking() ? 0xFF6A2A22 : 0xFF4A3524);
        } else if (r.kind() == Relics.START && r.up() > 0) {
            button(g, mx, my, buttonY(), r.up() == Relics.USED ? "Use the pistol" : "Start with it", -1, true, r.up() == Relics.USED ? 0xFF3A3345 : 0xFF2F4A35);
        } else if (gun) {
            if (r.up() > 0) button(g, mx, my, buttonY() - 22, "Upgrade", r.up(), canPay(r.up()), 0xFF2F4A35);
            if (!r.no().isEmpty()) button(g, mx, my, buttonY(), r.no(), -1, false, 0);
            else button(g, mx, my, buttonY(), asking() ? "Really sell?" : "Sell for", asking() ? -1 : r.cost(), true, asking() ? 0xFF6A2A22 : 0xFF4A3524);
        } else if (locked) button(g, mx, my, buttonY(), r.no(), -1, false, 0);
        else button(g, mx, my, buttonY(), !canPay(r) ? "Too dear" : r.kind() == Relics.START ? "Unlock" : part ? "Fit it" : "Buy", r.cost(), canPay(r), 0xFF2F4A35);
    }

    private boolean asking() {
        return net.minecraft.Util.getMillis() < sure;
    }

    private void button(GuiGraphics g, int mx, int my, int y, String text, int cost, boolean on, int colour) {
        int x = sideX() + 5, bw = side() - 10;
        boolean over = on && in(mx, my, x, y, bw, 18);
        g.fill(x, y, x + bw, y + 18, on ? over ? colour + 0x00202018 : colour : 0xFF24212A);
        g.renderOutline(x, y, bw, 18, over ? GOLD : LINE);
        int tw = font.width(text) + (cost < 0 ? 0 : 18 + font.width(String.valueOf(cost)));
        int tx = x + (bw - tw) / 2;
        g.drawString(font, text, tx, y + 5, on ? 0xFFFFFFFF : DIM, false);
        if (cost >= 0) price(g, cost, row() != null && stars(row()), tx + tw, y + 5, on ? GREEN : RED);
    }

    // ---------------------------------------------------------------- hands

    private void tick(float pitch) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), pitch, 0.25F));
    }

    private void pick(int i) {
        picked = i;
        sure = 0;
        if (picked < scroll) scroll = picked;
        if (picked >= scroll + shown()) scroll = picked - shown() + 1;
        clamp();
    }

    private void turn(String to) {
        if (to.equals(page)) return;
        page = LAST[view.bench()] = to;
        scroll = 0;
        pick(0);
        tick(1.1F);
    }

    private void send(int what, Arsenal.Row r) {
        Net.CHANNEL.sendToServer(new Arsenal.Act(what, r.kind(), r.index(), r.id()));
    }

    /** The big button: buys, or sells (which asks first). */
    private void main() {
        Arsenal.Row r = row();
        if (r == null || !r.no().isEmpty() || r.kind() == Relics.PET && r.up() == Relics.USED) return;
        if (r.kind() == Relics.LOOK) {
            if (r.up() != Relics.LOCKED || asking()) {
                sure = 0;
                send(Arsenal.BUY, r);
            } else if (r.level() >= r.levels()) {
                sure = net.minecraft.Util.getMillis() + 3000;
                tick(0.8F);
            }
        } else if (r.kind() == Gunsmith.PART && r.up() == Gunsmith.ON) {
            send(Arsenal.UPGRADE, r);
        } else if (!selling(r)) {
            if (canPay(r) || r.kind() == Relics.START && r.up() > 0) send(Arsenal.BUY, r);
        } else if (asking()) {
            sure = 0;
            send(Arsenal.SELL, r);
        } else {
            sure = net.minecraft.Util.getMillis() + 3000;
            tick(0.8F);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        int y = top();
        for (Page p : pages()) {
            if (in(mx, my, x0 + 4, y, RAIL, 26)) {
                turn(p.id);
                return true;
            }
            y += 28;
        }
        int i = rowAt(mx, my);
        if (i >= 0) {
            long now = net.minecraft.Util.getMillis();
            boolean twice = i == picked && now - lastClick < 300;
            lastClick = twice ? 0 : now;
            Arsenal.Row r = rows(page).get(i);
            if (twice && !selling(r) && !(r.kind() == Gunsmith.PART && r.up() == Gunsmith.ON)) main();
            else if (i != picked) {
                pick(i);
                tick(1.2F);
            }
            return true;
        }
        int bx = sideX() + 5, bw = side() - 10;
        Arsenal.Row r = row();
        if (r != null && in(mx, my, bx, buttonY(), bw, 18)) {
            main();
            return true;
        }
        if (r != null && r.kind() == Arsenal.GUN && r.up() > 0 && in(mx, my, bx, buttonY() - 22, bw, 18)) {
            if (canPay(r.up())) send(Arsenal.UPGRADE, r);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        scroll -= (int) Math.signum(amount);
        clamp();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        int n = rows(page).size();
        List<Page> all = pages();
        int at = 0;
        for (int i = 0; i < all.size(); i++) if (all.get(i).id.equals(page)) at = i;
        switch (key) {
            case GLFW.GLFW_KEY_DOWN -> pick(Math.min(n - 1, picked + 1));
            case GLFW.GLFW_KEY_UP -> pick(Math.max(0, picked - 1));
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_TAB -> turn(all.get((at + 1) % all.size()).id);
            case GLFW.GLFW_KEY_LEFT -> turn(all.get((at + all.size() - 1) % all.size()).id);
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> main();
            default -> {
                return super.keyPressed(key, scan, mods);
            }
        }
        return true;
    }
}
