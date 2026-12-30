package dev.nightblock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Client only (0.182.0): the sliders of /nb coil adjust. The Coil holds still with its hit boxes drawn over it
 * (GulletClient), and they move as the sliders do; the server keeps the numbers (Gullet.adjusted).
 */
final class CoilAdjust extends Screen {
    private static final String[] NAMES = {"Forward / back", "Up / down", "Apart", "Width", "Height",
            "Forward / back", "Up / down", "Length", "Width", "Height"};

    private final float[] boxes;
    private int which;
    private float jaw;
    private boolean dirty;
    private Component note = Component.empty();

    private CoilAdjust(Net.CoilAdjust m) {
        super(Component.literal("The Coil's hit boxes"));
        boxes = Gullet.checked(m.boxes());
        which = m.which();
        jaw = m.jaw();
    }

    static void open(Net.CoilAdjust m) {
        Minecraft.getInstance().setScreen(new CoilAdjust(m));
    }

    private void send(int what) {
        dirty = false;
        Net.CHANNEL.sendToServer(new Net.CoilAdjusted((byte) what, (byte) which, jaw, boxes.clone()));
    }

    /** At most once a tick, however fast a slider is dragged. */
    @Override
    public void tick() {
        if (dirty) send(0);
    }

    @Override
    protected void init() {
        int x = 8, w = 150, h = 18, gap = 21, y = 24;
        addRenderableWidget(Button.builder(Component.literal(which == 1 ? "Eyes (click for mouth)" : "Mouth (click for eyes)"), b -> {
            which = 3 - which;
            jaw = which == 1 ? 4 : 45;
            send(0);
            rebuildWidgets();
        }).bounds(x, y, w, h).build());
        y += gap;
        int from = which == 1 ? 0 : 5;
        for (int k = from; k < from + 5; k++, y += gap) addRenderableWidget(new Slider(x, y, w, h, k));
        addRenderableWidget(new Slider(x, y, w, h, -1));
        y += gap + 4;
        addRenderableWidget(Button.builder(Component.literal("Save"), b -> {
            send(1);
            note = Component.literal("Saved on the server, for every fight from now on");
        }).bounds(x, y, 73, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Reset"), b -> {
            int at = which == 1 ? 0 : 5;
            System.arraycopy(Gullet.BOXES, at, boxes, at, 5);
            send(0);
            rebuildWidgets();
            note = Component.literal("Built-in numbers again (Save to keep them)");
        }).bounds(x + 77, y, 73, 20).build());
        y += 23;
        addRenderableWidget(Button.builder(Component.literal("Try shooting"), b -> onClose()).bounds(x, y, 73, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Copy numbers"), b -> {
            Minecraft.getInstance().keyboardHandler.setClipboard("coil hit boxes " + java.util.Arrays.toString(boxes));
            note = Component.literal("Copied: paste them to Claude to make them the default");
        }).bounds(x + 77, y, 73, 20).build());
        y += 23;
        addRenderableWidget(Button.builder(Component.literal("Finish and go back"), b -> {
            send(2);
            super.onClose();
        }).bounds(x, y, w, 20).build());
    }

    @Override
    public void onClose() {
        if (dirty) send(0);
        super.onClose();
        if (minecraft != null && minecraft.player != null)
            minecraft.player.displayClientMessage(Component.literal("Shoot it: it tells you what you hit. /nb coil adjust brings the sliders back."), true);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        // No dimmed background: the Coil shows through, and its boxes move as you drag.
        g.drawString(font, "The Coil's hit boxes, in blocks", 8, 8, 0xFFFFFF);
        g.drawString(font, note, 166, 8, 0xA0FFA0);
        super.render(g, mx, my, pt);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private final class Slider extends AbstractSliderButton {
        private final int index;
        private final float lo, hi;

        Slider(int x, int y, int w, int h, int index) {
            super(x, y, w, h, Component.empty(), 0);
            this.index = index;
            lo = index < 0 ? 0 : Gullet.BOX_LOW[index];
            hi = index < 0 ? 59 : Gullet.BOX_HIGH[index];
            value = ((index < 0 ? jaw : boxes[index]) - lo) / (hi - lo);
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(index < 0 ? "Jaw open: " + Math.round(jaw) : NAMES[index] + ": " + String.format(Locale.ROOT, "%.1f", boxes[index])));
        }

        @Override
        protected void applyValue() {
            float v = (float) (lo + value * (hi - lo));
            if (index < 0) jaw = v;
            else boxes[index] = Math.round(v * 10) / 10F;
            dirty = true;
        }
    }
}
