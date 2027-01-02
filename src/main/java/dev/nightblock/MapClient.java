package dev.nightblock;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** The map, the client's half (0.92.0): what the server last sent, and the key that opens it (M). */
public final class MapClient {
    private MapClient() {}

    static final KeyMapping KEY = new KeyMapping("key.nightblock.map", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, "key.categories.nightblock");

    static WorldMap.Data data = WorldMap.Data.NONE;
    static List<WorldMap.Mate> mates = List.of();

    static void init() {
        MinecraftForge.EVENT_BUS.register(MapClient.class);
    }

    static void keys(RegisterKeyMappingsEvent e) {
        e.register(KEY);
    }

    /** Ticks until the Coil rises; -1 when it has marked nothing. */
    static long coilLeft() {
        Minecraft mc = Minecraft.getInstance();
        return !data.open() || data.biteAt() < 0 || mc.level == null ? -1 : Math.max(0, data.biteAt() - mc.level.getGameTime());
    }

    static String clock(long ticks) {
        long s = (Math.max(0, ticks) + 19) / 20;
        return s <= 0 ? "NOW" : String.format("%d:%02d", s / 60, s % 60);
    }

    /** Whether the player stands on ground the Coil has marked. */
    static boolean onMarked() {
        var me = Minecraft.getInstance().player;
        if (me == null || !data.open()) return false;
        double gx = (me.getX() - 0.5 - data.origin().getX()) / data.cell(), gz = (me.getZ() - 0.5 - data.origin().getZ()) / data.cell();
        int storey = (int) Math.floor((me.getY() - 1 - data.origin().getY()) / data.levelHeight() + 0.35);
        for (WorldMap.Cell c : data.cells())
            if (c.marked() && Math.abs(gx - c.cx()) <= 0.5 && Math.abs(gz - c.cz()) <= 0.5 && Math.abs(storey - c.level()) <= (c.up() >= 0 ? 1 : 0)) return true;
        return false;
    }

    /** "Market Isle and some road"; HOME for the home island. */
    static String markedNames() {
        List<String> l = new java.util.ArrayList<>();
        boolean road = false;
        for (WorldMap.Cell c : data.cells()) {
            if (!c.marked()) continue;
            if (c.place() < 0) road = true;
            else {
                String n = data.places().get(c.place()).name();
                if (n.equals("Home")) return "HOME";
                if (!l.contains(n)) l.add(n);
            }
        }
        if (l.size() > 2) return l.size() + " places";
        if (road) l.add(l.isEmpty() ? "a piece of road" : "some road");
        return String.join(" and ", l);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        boolean pressed = false;
        while (KEY.consumeClick()) pressed = true;
        if (!pressed || mc.player == null || mc.screen != null || PostRunClient.active) return;
        if (data.open()) mc.setScreen(new MapScreen());
        else mc.gui.setOverlayMessage(Component.literal("There is no map of this run."), false);
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut e) {
        data = WorldMap.Data.NONE;
        mates = List.of();
        pings.clear();
        marks.clear();
    }

    // ---------------------------------------------------------------- pings and marks (0.126.0)

    /** A spot on the map someone pointed at for everyone, for a few seconds. Grid units, like the map's cells. */
    record Ping(String name, double gx, double gz, int level, long born) {}

    /** A spot you marked for yourself (grid units and storey). Yours alone, until you leave the world. */
    record Mark(double gx, double gz, int level) {}

    static final long PING_MS = 15_000;
    static final int MAX_MARKS = 16;
    static final java.util.List<Ping> pings = new java.util.ArrayList<>();
    static final java.util.List<Mark> marks = new java.util.ArrayList<>();

    /** Someone pinged the map: shown on it, a chime, and a word on screen if the map is shut. */
    static void pinged(Net.MapPinged m) {
        Minecraft mc = Minecraft.getInstance();
        long now = net.minecraft.Util.getMillis();
        // 0.178.0: one that stands (the Ferryman, the balloon) comes again and again, and says nothing.
        boolean standing = m.name().startsWith(Berth.MapClientNames.STANDING);
        String name = standing ? m.name().substring(1) : m.name();
        pings.removeIf(p -> p.name().equals(name) || now - p.born() > PING_MS);
        pings.add(new Ping(name, m.gx(), m.gz(), m.level(), now));
        if (standing) return;
        if (mc.player == null) return;
        mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(), 1.5F, 0.6F));
        boolean mine = m.name().equals(mc.player.getGameProfile().getName());
        if (!mine && !(mc.screen instanceof MapScreen))
            mc.gui.setOverlayMessage(Component.literal(m.name() + " pinged the map (").append(KEY.getTranslatedKeyMessage()).append(")"), false);
    }

    /** Marks a spot, or takes away a mark of yours close to it. */
    /** For tests: a mark dx, dz cells from where you stand. */
    public static void markNear(double dx, double dz) {
        var p = Minecraft.getInstance().player;
        if (p == null || !data.open()) return;
        toggleMark((p.getX() - 0.5 - data.origin().getX()) / data.cell() + dx, (p.getZ() - 0.5 - data.origin().getZ()) / data.cell() + dz, 0, 0.05);
    }

    // ---------------------------------------------------------------- what you chose on the map (0.190.0)

    /**
     * Kept on this computer, so they outlast leaving the world: the legend's lines you hid, its groups you folded and
     * opened, and the new ground you marked as seen (for each world, this run's only). nightblock/map.txt in the game folder.
     */
    static final java.util.Set<String> hidden = new java.util.LinkedHashSet<>(), folded = new java.util.LinkedHashSet<>(), opened = new java.util.LinkedHashSet<>();
    private static final java.util.Map<String, java.util.Set<String>> seen = new java.util.LinkedHashMap<>();
    private static boolean loaded;

    private static java.nio.file.Path file() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("nightblock").resolve("map.txt");
    }

    static void load() {
        if (loaded) return;
        loaded = true;
        folded.add("Machines");
        try {
            java.nio.file.Path f = file();
            if (!java.nio.file.Files.exists(f)) return;
            folded.clear();
            for (String line : java.nio.file.Files.readAllLines(f, java.nio.charset.StandardCharsets.UTF_8)) {
                String[] v = line.split("\t");
                switch (v[0]) {
                    case "hide" -> { if (v.length > 1) hidden.add(v[1]); }
                    case "fold" -> { if (v.length > 1) folded.add(v[1]); }
                    case "open" -> { if (v.length > 1) opened.add(v[1]); }
                    case "seen" -> { if (v.length > 2) seen.computeIfAbsent(v[1], k -> new java.util.HashSet<>()).add(v[2]); }
                    default -> {}
                }
            }
        } catch (Exception ex) {
            Nightblock.LOG.warn("Nightblock: could not read the map's choices: {}", ex.toString());
        }
    }

    static void save() {
        try {
            List<String> out = new java.util.ArrayList<>();
            for (String k : hidden) out.add("hide\t" + k);
            for (String k : folded) out.add("fold\t" + k);
            for (String k : opened) out.add("open\t" + k);
            for (var e : seen.entrySet()) for (String k : e.getValue()) out.add("seen\t" + e.getKey() + "\t" + k);
            java.nio.file.Path f = file();
            java.nio.file.Files.createDirectories(f.getParent());
            java.nio.file.Files.write(f, out, java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception ex) {
            Nightblock.LOG.warn("Nightblock: could not keep the map's choices: {}", ex.toString());
        }
    }

    /** This world, and which run of it: a world's own folder, or the server's address. */
    private static String world() {
        Minecraft mc = Minecraft.getInstance();
        String w;
        if (mc.getSingleplayerServer() != null) {
            java.nio.file.Path root = mc.getSingleplayerServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).toAbsolutePath().normalize();
            w = "world:" + root.getFileName();
        } else w = mc.getCurrentServer() != null ? "server:" + mc.getCurrentServer().ip : "server";
        return w.replace('\t', ' ') + "#" + data.run();
    }

    /** Where a cell is, and what place it is part of: a new piece drifting into the same spot is new again. */
    private static String cellKey(WorldMap.Cell c) {
        return c.cx() + "," + c.cz() + "," + c.level() + "," + (c.place() < 0 ? "" : data.places().get(c.place()).name());
    }

    /** New ground: nobody has stood on it, and you have not marked it as seen. */
    static boolean fresh(WorldMap.Cell c) {
        if (!c.fresh()) return false;
        load();
        java.util.Set<String> s = seen.get(world());
        return s == null || !s.contains(cellKey(c));
    }

    /** Marks these cells as seen: not new to you any more. An earlier run of the same world is forgotten. */
    static void markSeen(java.util.Collection<WorldMap.Cell> cells) {
        load();
        String w = world(), base = w.substring(0, w.lastIndexOf('#') + 1);
        seen.keySet().removeIf(k -> k.startsWith(base) && !k.equals(w));
        java.util.Set<String> s = seen.computeIfAbsent(w, k -> new java.util.HashSet<>());
        for (WorldMap.Cell c : cells) if (c.fresh()) s.add(cellKey(c));
        save();
    }

    static void toggleMark(double gx, double gz, int level, double near) {
        for (Mark k : marks) {
            if (k.level() == level && Math.abs(k.gx() - gx) < near && Math.abs(k.gz() - gz) < near) {
                marks.remove(k);
                return;
            }
        }
        if (marks.size() >= MAX_MARKS) marks.remove(0);
        marks.add(new Mark(gx, gz, level));
    }
}
