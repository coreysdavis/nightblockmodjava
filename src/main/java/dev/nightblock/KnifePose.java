package dev.nightblock;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Hand-tuning the knife in first person (0.62.0): the client command /knifepose opens a see-through screen of
 * sliders for where the knife sits in the fist (MeleeClient.REST) and where the arm sits under it (MeleeClient.ARM).
 * The knife in your hand moves as you drag. Save keeps the pose in config/nightblock-knife.json (yours only, read when
 * the game starts); Copy puts the numbers on the clipboard to send in; Reset goes back to the built-in pose.
 */
public final class KnifePose {
    private KnifePose() {}

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final float[] REST0 = MeleeClient.REST.clone(), ARM0 = MeleeClient.ARM.clone();
    private static boolean openNext;

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("nightblock-knife.json");
    }

    static void init() {
        load();
        MinecraftForge.EVENT_BUS.addListener(KnifePose::commands);
        MinecraftForge.EVENT_BUS.addListener(KnifePose::tick);
    }

    private static void commands(RegisterClientCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("knifepose").executes(c -> {
            openNext = true;   // the chat screen closes after the command runs: open on the next tick
            return 1;
        }));
    }

    private static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase == TickEvent.Phase.END && openNext) {
            openNext = false;
            open();
        }
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new PoseScreen());
    }

    static void load() {
        try {
            if (!Files.exists(file())) return;
            JsonObject o = GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8), JsonObject.class);
            read(o, "knife", MeleeClient.REST);
            read(o, "arm", MeleeClient.ARM);
        } catch (Exception ex) {
            Nightblock.LOG.warn("Could not read {}: {}", file(), ex.toString());
        }
    }

    private static void read(JsonObject o, String key, float[] to) {
        if (!o.has(key)) return;
        var a = o.getAsJsonArray(key);
        for (int k = 0; k < Math.min(a.size(), to.length); k++) to[k] = a.get(k).getAsFloat();
    }

    static String numbers() {
        return "knife " + list(MeleeClient.REST) + "\narm " + list(MeleeClient.ARM);
    }

    private static String list(float[] v) {
        StringBuilder sb = new StringBuilder("[");
        for (int k = 0; k < v.length; k++) sb.append(k > 0 ? ", " : "").append(String.format(Locale.ROOT, "%.3f", v[k]));
        return sb.append("]").toString();
    }

    static void save() {
        JsonObject o = new JsonObject();
        o.add("knife", GSON.toJsonTree(MeleeClient.REST));
        o.add("arm", GSON.toJsonTree(MeleeClient.ARM));
        try {
            Files.writeString(file(), GSON.toJson(o), StandardCharsets.UTF_8);
            Nightblock.LOG.info("Knife pose saved to {}: {}", file(), numbers().replace('\n', ' '));
        } catch (Exception ex) {
            Nightblock.LOG.warn("Could not write {}: {}", file(), ex.toString());
        }
    }

    private static final class PoseScreen extends Screen {
        private Component note = Component.empty();

        PoseScreen() {
            super(Component.literal("Knife pose"));
        }

        @Override
        protected void init() {
            String[] knife = {"Left / right", "Up / down", "Near / far", "Tip up / down", "Turn", "Roll", "Size"};
            String[] arm = {"Arm left / right", "Arm up / down", "Arm near / far", "Arm turn", "Arm tip", "Arm roll"};
            int y0 = 24, w = 150, h = 18, gap = 21;
            for (int k = 0; k < knife.length; k++) addRenderableWidget(new Slider(8, y0 + k * gap, w, h, knife[k], MeleeClient.REST, k));
            for (int k = 0; k < arm.length; k++) addRenderableWidget(new Slider(8 + w + 8, y0 + k * gap, w, h, arm[k], MeleeClient.ARM, k));
            int by = y0 + 7 * gap + 6;
            addRenderableWidget(Button.builder(Component.literal("Save"), b -> {
                save();
                note = Component.literal("Saved to config/nightblock-knife.json");
            }).bounds(8, by, 72, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Copy numbers"), b -> {
                Minecraft.getInstance().keyboardHandler.setClipboard(numbers());
                note = Component.literal("Copied - paste them to Claude to make them the default");
            }).bounds(84, by, 90, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Reset"), b -> {
                System.arraycopy(REST0, 0, MeleeClient.REST, 0, REST0.length);
                System.arraycopy(ARM0, 0, MeleeClient.ARM, 0, ARM0.length);
                rebuildWidgets();
                note = Component.literal("Back to the built-in pose (Save to keep it)");
            }).bounds(178, by, 60, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose()).bounds(242, by, 72, 20).build());
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float pt) {
            // No dimmed background: the knife in your hand shows through and moves as you drag.
            g.drawString(font, "Knife pose: drag, watch the knife, then Save", 8, 8, 0xFFFFFF);
            g.drawString(font, note, 8, 24 + 7 * 21 + 32, 0xA0FFA0);
            super.render(g, mx, my, pt);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }

    private static final class Slider extends AbstractSliderButton {
        private final String label;
        private final float[] into;
        private final int index;
        private final float lo, hi;

        Slider(int x, int y, int w, int h, String label, float[] into, int index) {
            super(x, y, w, h, Component.empty(), 0);
            this.label = label;
            this.into = into;
            this.index = index;
            boolean size = into == MeleeClient.REST && index == 6;
            boolean turn = into == MeleeClient.REST ? index >= 3 && index <= 5 : index >= 3;
            lo = size ? 0.3F : turn ? -180F : -1F;
            hi = size ? 1.5F : turn ? 180F : 1F;
            value = (into[index] - lo) / (hi - lo);
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(label + ": " + String.format(Locale.ROOT, Math.abs(hi) > 10 ? "%.0f" : "%.2f", into[index])));
        }

        @Override
        protected void applyValue() {
            into[index] = (float) (lo + value * (hi - lo));
        }
    }
}
