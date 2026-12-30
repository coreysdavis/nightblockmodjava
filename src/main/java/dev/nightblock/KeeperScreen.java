package dev.nightblock;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * What comes up when you use a shopkeeper (0.182.0): their face and name, and what you can do with them, one line under
 * another. The world stays in view behind it. What they say when talked to is written out below.
 */
public final class KeeperScreen extends Screen {
    private static final int TRIM = 0xFFE2B65A, FRAME = 0xFF6B4A2C, CABINET = 0xF01A130F, INK = 0xFFE4DCCB, DIM = 0xFF8F8778, BLACK = 0xFF0B090B;
    private static final int HEAD = 46, ROW = 25, TALK = 46, LEAVE = -1;

    private record Choice(int what, String text) {}

    private Talk.View view;
    private final List<Choice> choices = new ArrayList<>();
    private int picked, x0, y0, w, h;
    private String line = "";
    private long said, pressed = -10_000;
    private double mouseX = -1, mouseY = -1;
    /** The menu to go back to when the shop that was opened from it is shut, and until when a shop counts as opened from it. */
    private static KeeperScreen came;
    private static long until;

    private KeeperScreen(Talk.View v) {
        super(Component.literal(v.name()));
        take(v);
    }

    private void take(Talk.View v) {
        view = v;
        choices.clear();
        if (v.wares()) choices.add(new Choice(Talk.WARES, "Browse Wares"));
        choices.add(new Choice(Talk.SUPPLIES, "Tools and Benches"));
        choices.add(new Choice(Talk.CHAT, "Talk"));
        choices.add(new Choice(LEAVE, "Leave"));
        picked = Math.min(picked, choices.size() - 1);
        if (!v.line().isEmpty()) {
            line = v.line();
            said = Util.getMillis();
        }
    }

    /** From the server. */
    static void receive(Talk.View v) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof KeeperScreen s && s.view.keeper() == v.keeper()) s.take(v);
        else if (v.open()) mc.setScreen(new KeeperScreen(v));
    }

    /** The menu this shop was opened from, or null: asked once, as the shop comes up. */
    static KeeperScreen from() {
        KeeperScreen s = Util.getMillis() < until ? came : null;
        came = null;
        return s;
    }

    private Keepers.Keeper keeper() {
        return minecraft.level != null && minecraft.level.getEntity(view.keeper()) instanceof Keepers.Keeper k ? k : null;
    }

    /** Still there, still open, and near enough to talk to. */
    boolean stands() {
        Keepers.Keeper k = keeper();
        return k != null && minecraft.player != null && minecraft.player.isAlive() && k.shut() != Shutters.SHUT && k.distanceToSqr(minecraft.player) < 60;
    }

    @Override
    protected void init() {
        w = Math.min(width - 16, 178);
        h = HEAD + 14 + choices.size() * ROW;
        // At the right edge, so the keeper is still to be seen beside it.
        x0 = width - w - 10;
        y0 = Math.max(4, (height - h - TALK - 6) / 2);
    }

    @Override
    public void tick() {
        if (!stands()) onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int rowY(int i) {
        return y0 + HEAD + 7 + i * ROW;
    }

    private int rowAt(double mx, double my) {
        if (mx < x0 + 6 || mx >= x0 + w - 6) return -1;
        for (int i = 0; i < choices.size(); i++) if (my >= rowY(i) && my < rowY(i) + ROW) return i;
        return -1;
    }

    // ---------------------------------------------------------------- drawing

    private void panel(GuiGraphics g, int x, int y, int pw, int ph) {
        g.fill(x - 2, y - 2, x + pw + 2, y + ph + 2, BLACK);
        g.fill(x - 1, y - 1, x + pw + 1, y + ph + 1, FRAME);
        g.fill(x + 1, y + 1, x + pw - 1, y + ph - 1, CABINET);
        for (int i = 0; i < 4; i++) {                       // four screws, as on the shop itself
            int sx = i % 2 == 0 ? x + 3 : x + pw - 6, sy = i < 2 ? y + 3 : y + ph - 6;
            g.fill(sx, sy, sx + 3, sy + 3, FRAME);
            g.fill(sx + 1, sy + 1, sx + 2, sy + 2, BLACK);
        }
    }

    private void words(GuiGraphics g, String s, float x, float y, float scale, int colour, net.minecraft.resources.ResourceLocation font) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        if (Fonts.on()) g.pose().scale(scale, scale, 1F);
        g.drawString(this.font, Component.literal(s).withStyle(Fonts.style(font)), 0, 0, colour, false);
        g.pose().popPose();
    }

    private int wide(String s, float scale, net.minecraft.resources.ResourceLocation font) {
        return (int) (this.font.width(Component.literal(s).withStyle(Fonts.style(font))) * (Fonts.on() ? scale : 1F));
    }

    /** The keeper's face, looking out of a small frame: the keeper itself, turned square to it for as long as it is drawn. */
    private void face(GuiGraphics g, int x, int y, int size) {
        g.fill(x - 1, y - 1, x + size + 1, y + size + 1, FRAME);
        g.fillGradient(x, y, x + size, y + size, 0xFF3A2C20, 0xFF0D0B0C);
        Keepers.Keeper k = keeper();
        if (k == null) return;
        float body = k.yBodyRot, bodyO = k.yBodyRotO, head = k.yHeadRot, headO = k.yHeadRotO, yaw = k.getYRot(), yawO = k.yRotO, tilt = k.getXRot(), tiltO = k.xRotO;
        k.yBodyRot = k.yBodyRotO = k.yHeadRot = k.yHeadRotO = k.yRotO = 180;
        k.setYRot(180);
        k.setXRot(0);
        k.xRotO = 0;
        int scale = size * 3 / 5;          // some have their face well above where eyes should be
        g.enableScissor(x, y, x + size, y + size);
        g.pose().pushPose();
        g.pose().translate(0, 0, 40);
        KeeperRenderer.portrait = true;
        try {
            InventoryScreen.renderEntityInInventory(g, x + size / 2, (int) (y + size / 2F + (k.getEyeHeight() + 0.2F) * scale), scale, new Quaternionf().rotateZ(Mth.PI).rotateY(-0.3F), null, k);
        } finally {
            KeeperRenderer.portrait = false;
            k.yBodyRot = body;
            k.yBodyRotO = bodyO;
            k.yHeadRot = head;
            k.yHeadRotO = headO;
            k.setYRot(yaw);
            k.yRotO = yawO;
            k.setXRot(tilt);
            k.xRotO = tiltO;
        }
        g.pose().popPose();
        g.disableScissor();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        // Only a mouse that moves takes the pick from the keys.
        if (mx != mouseX || my != mouseY) {
            int over = rowAt(mx, my);
            if (over >= 0 && mouseX >= 0) picked = over;
            mouseX = mx;
            mouseY = my;
        }
        long now = Util.getMillis();
        panel(g, x0, y0, w, h);
        face(g, x0 + 10, y0 + 8, 36);
        words(g, view.name(), x0 + 54, y0 + (Fonts.on() ? 10 : 14), 2F, TRIM, Fonts.HEADING);
        g.drawString(font, view.place(), x0 + 54, y0 + 31, DIM, false);

        for (int i = 0; i < choices.size(); i++) {
            int y = rowY(i), left = x0 + 12, right = x0 + w - 12, mid = (left + right) / 2;
            if (i == picked) {                              // an ember behind it, brightest in the middle
                float glow = 0.78F + 0.22F * Mth.sin(now % 2400L / 2400F * Mth.TWO_PI);
                if (now - pressed < 140) glow = 1.35F;
                for (int x = left; x < right; x += 2) {
                    float d = 1 - Math.abs(x + 1 - mid) / (float) (mid - left);
                    int a = (int) Mth.clamp(150 * d * glow, 0, 220);
                    g.fillGradient(x, y + 2, x + 2, y + ROW - 1, a / 3 << 24 | 0xB4501E, a << 24 | 0xC8641E);
                }
            }
            g.fill(left, y + ROW - 1, right, y + ROW, i == picked ? TRIM : 0xFF4A3A2A);
            String s = choices.get(i).text;
            words(g, s, mid - wide(s, 1.75F, Fonts.HEADING) / 2F, y + (Fonts.on() ? 7 : 9), 1.75F, i == picked ? 0xFFFFF3D6 : INK, Fonts.HEADING);
        }

        if (!line.isEmpty()) {
            int y = y0 + h + 6;
            List<FormattedCharSequence> all = font.split(Component.literal(line), w - 20);
            int th = Math.max(TALK - 10, 14 + all.size() * 10);
            y = Math.min(y, height - th - 4);
            panel(g, x0, y, w, th);
            // It is written out as it is said.
            String part = line.substring(0, (int) Math.min(line.length(), (now - said) / 28));
            int ty = y + 8;
            int done = part.length();
            for (FormattedCharSequence s : all) {
                int[] n = {0};
                s.accept((i, style, c) -> {
                    n[0] += Character.charCount(c);
                    return true;
                });
                int show = Math.min(done, n[0]);
                StringBuilder b = new StringBuilder();
                s.accept((i, style, c) -> {
                    if (b.length() < show) b.appendCodePoint(c);
                    return true;
                });
                g.drawString(font, b.toString(), x0 + 10, ty, INK, false);
                done -= n[0] + 1;
                if (done <= 0) break;
                ty += 10;
            }
        }
    }

    // ---------------------------------------------------------------- hands

    private void click(float pitch) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), pitch, 0.25F));
    }

    private void step(int by) {
        picked = Math.floorMod(picked + by, choices.size());
        click(1.3F);
    }

    private void choose(int i) {
        if (i < 0 || i >= choices.size()) return;
        picked = i;
        // One press, one shop: a double click does not ask twice.
        if (Util.getMillis() - pressed < 350) return;
        pressed = Util.getMillis();
        click(1F);
        int what = choices.get(i).what;
        if (what == LEAVE) {
            onClose();
            return;
        }
        if (what != Talk.CHAT) {
            came = this;
            until = Util.getMillis() + 3000;
        }
        Net.CHANNEL.sendToServer(new Talk.Act(view.keeper(), what));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int i = button == 0 ? rowAt(mx, my) : -1;
        if (i < 0) return super.mouseClicked(mx, my, button);
        choose(i);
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
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_TAB -> step(1);
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> step(-1);
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> choose(picked);
            default -> {
                return super.keyPressed(key, scan, mods);
            }
        }
        return true;
    }
}
