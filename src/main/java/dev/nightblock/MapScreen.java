package dev.nightblock;

import dev.nightblock.WorldMap.Cell;
import dev.nightblock.WorldMap.Data;
import dev.nightblock.WorldMap.Place;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

/**
 * The map (0.92.0), north at the top. Every piece of the run in its zone's colour; pictures and names for the places on
 * it; gold round what nobody has set foot on yet; red, with the time left, on what the Coil will swallow. The game goes
 * on behind it. Drag to move it, the wheel zooms, pointing at a place says what is there.
 *
 * A cell is drawn 32 units wide, whatever the zoom. The run has storeys: the one the player is on is bright, the others
 * lie faint over and under it, and the arrows (or Page Up and Down) look at another.
 *
 * 0.107.0: a click on a place opens a panel at the right with everything it has, each thing turning on a stand, until
 * the X or another place is clicked. The legend's pictures can be clicked too: the map glides to the nearest of that
 * sort, and at the next click to the one after. The box over it finds guns, and anything else there is, by name.
 */
public final class MapScreen extends Screen {
    private static final int U = 32;
    /** The empty sky; other storeys fade towards it. */
    private static final int SKY = 0x0B0C12;
    /** Pixels a cell takes; remembered while the game runs. */
    private static float zoom = 52;

    /** The spot of the grid in the middle of the screen. */
    private double midX, midZ;
    private int storey, lowest, highest;
    private Button up, down;
    /** The list of news at the side, and how far down it is scrolled (lines). */
    private static boolean news;
    private int scroll, newsRows;
    /** 0.183.0: where each piece of news in the list was drawn, to know which was clicked: top, bottom, the news. */
    private final List<Object[]> newsAt = new ArrayList<>();
    /** Where the mouse was when the map opened; it points at nothing until it has moved. */
    private int mouseX = -1, mouseY = -1;
    private boolean moved;

    /** The place in the panel (null: no panel), what is on its stand, and how far that has been turned by hand. */
    private String chosen;
    private int shown;
    private float turned;
    /** Where the map is gliding to. */
    private double goX, goZ;
    private boolean gliding;
    /** The place, or the cell, that is blinking because the map went to it. */
    private double[] blink;
    private long blinkUntil;
    /** The legend's picture last clicked, and which of its places that was. */
    private String lastKey = "";
    private int lastOf;
    private net.minecraft.client.gui.components.EditBox search;
    private Button find, newsButton, turnButton, allSeen;
    /** 0.190.0: how far down the legend is scrolled, in lines, when it is longer than the screen; where "Mark as seen" was drawn. */
    private int legendScroll;
    private int[] seenAt;
    /**
     * The map turned so that the way you face is up (0.176.0), to the nearest of north, east, south and west: the map
     * is drawn in whole cells, so it turns in quarters, and names and pictures stay upright. Kept while the game runs.
     */
    private static boolean facing;
    /** The button went down on the map itself, and has gone this far since. */
    private boolean held, turning;
    private double dragged;
    private static final int LEGEND = 124;

    public MapScreen() {
        super(Component.literal("Map"));
    }

    @Override
    protected void init() {
        toMe();
        String was = search == null ? "" : search.getValue();
        MapClient.load();
        search = addRenderableWidget(new net.minecraft.client.gui.components.EditBox(font, 5, 5, LEGEND - 10, 14, Component.literal("Find anything")));
        search.setHint(Component.literal("Find anything...").withStyle(ChatFormatting.DARK_GRAY));
        search.setMaxLength(32);
        search.setValue(was);
        find = addRenderableWidget(Button.builder(Component.literal("Find me"), b -> {
            gliding = false;
            toMe();
        }).bounds(width - 62, height - 24, 56, 18).build());
        newsButton = addRenderableWidget(Button.builder(Component.literal("News"), b -> {
            news = !news;
            if (news) chosen = null;
            scroll = 0;
        }).bounds(width - 62, 24, 56, 18).build());
        turnButton = addRenderableWidget(Button.builder(Component.literal(facing ? "North up" : "My way up"), b -> {
            facing = !facing;
            b.setMessage(Component.literal(facing ? "North up" : "My way up"));
        }).bounds(width - 62, 46, 56, 18).build());
        // 0.190.0: everything new on the map, marked as seen at once (only for you).
        allSeen = addRenderableWidget(Button.builder(Component.literal("All seen"), b -> {
            MapClient.markSeen(data().cells());
            click(1.3F);
        }).bounds(width - 62, 68, 56, 18).build());
        up = addRenderableWidget(Button.builder(Component.literal("▲"), b -> storey++).bounds(width - 24, height - 66, 18, 18).build());
        down = addRenderableWidget(Button.builder(Component.literal("▼"), b -> storey--).bounds(width - 24, height - 46, 18, 18).build());
    }

    private Data data() {
        return MapClient.data;
    }

    private double gridX(double x) {
        return (x - 0.5 - data().origin().getX()) / data().cell();
    }

    private double gridZ(double z) {
        return (z - 0.5 - data().origin().getZ()) / data().cell();
    }

    private int storeyOf(double y) {
        return (int) Math.floor((y - 1 - data().origin().getY()) / data().levelHeight() + 0.35);
    }

    private int panel() {
        return Mth.clamp(width * 36 / 100, 150, 200);
    }

    /** Where the panel begins; the edge of the screen when there is none. */
    private int right() {
        return chosen == null ? width : width - panel();
    }

    /** The middle of what is left of the screen for the map. */
    private double mid() {
        return chosen == null ? width / 2.0 : (LEGEND + right()) / 2.0;
    }

    private void toMe() {
        if (minecraft == null || minecraft.player == null || !data().open()) return;
        midX = gridX(minecraft.player.getX());
        midZ = gridZ(minecraft.player.getZ());
        storey = storeyOf(minecraft.player.getY());
        range();
        storey = Mth.clamp(storey, lowest, highest);
    }

    private void range() {
        lowest = 0;
        highest = 0;
        for (Cell c : data().cells()) {
            lowest = Math.min(lowest, c.level());
            highest = Math.max(highest, c.level());
        }
    }

    private boolean on(Cell c, int level) {
        return c.level() == level || c.level() + 1 == level && c.up() >= 0;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (search.isFocused()) {
            // What is typed is a name, not the key that shuts the map.
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
                search.setValue("");
                setFocused(null);
            } else if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER || key == org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER) {
                List<Hit> l = hits();
                if (!l.isEmpty()) take(l.get(0));
            } else search.keyPressed(key, scan, mods);
            return true;
        }
        if (MapClient.KEY.matches(key, scan) || minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_UP && storey < highest) storey++;
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_DOWN && storey > lowest) storey--;
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (super.mouseDragged(x, y, button, dx, dy)) return true;
        if (turning) turned += (float) dx * 1.6F;
        if (!held) return true;
        dragged += Math.abs(dx) + Math.abs(dy);
        if (dragged < 4) return true;
        gliding = false;
        shift(-dx, -dy);
        return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        held = turning = false;
        dragged = 0;
        if (super.mouseClicked(x, y, button)) return true;
        setFocused(null);
        if (button == 1 && x < right() && !(x < LEGEND && y < legendEnd) && !overNews(x, y)) {
            double hx = hx(x, y), hz = hz(x, y);
            if (hasShiftDown()) {
                MapClient.toggleMark(hx, hz, storey, Math.max(0.15, 8.0 / zoom));
                click(1.6F);
            } else Net.ping(hx, hz, storey);
            return true;
        }
        if (button != 0) return false;
        if (chosen != null && x >= right()) {
            panelClick(x, y);
            return true;
        }
        if (overNews(x, y)) {
            newsClick(y);
            return true;
        }
        if (x < LEGEND && y < legendEnd) {
            legendClick(x, y);
            return true;
        }
        held = true;
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (held && dragged < 4 && button == 0) {
            Cell c = under(x, y);
            if (c != null && c.place() >= 0) choose(data().places().get(c.place()).name(), 0);
        }
        held = turning = false;
        return super.mouseReleased(x, y, button);
    }

    private void click(float pitch) {
        minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), pitch, 0.25F));
    }

    private void choose(String place, int thing) {
        // The map stays where it is while the panel comes in beside it.
        double was = mid();
        chosen = place;
        shown = thing;
        turned = 0;
        news = false;
        shift(mid() - was, 0);
        click(1.2F);
    }

    private void shut() {
        double was = mid();
        chosen = null;
        shift(mid() - was, 0);
        click(0.9F);
    }

    private Cell under(double x, double y) {
        double hx = hx(x, y), hz = hz(x, y);
        Cell over = null;
        for (Cell c : data().cells()) {
            if (Math.abs(c.cx() - hx) > 0.5 || Math.abs(c.cz() - hz) > 0.5) continue;
            if (over == null || on(c, storey) && !on(over, storey)) over = c;
        }
        return over;
    }

    // ---------------------------------------------------------------- finding things

    /** The middle of a place, in cells, and its storey. */
    private double[] middle(int place) {
        double x0 = 1e9, x1 = -1e9, z0 = 1e9, z1 = -1e9, level = 0;
        for (Cell c : data().cells()) {
            if (c.place() != place || c.kind() == WorldMap.ANNEX) continue;
            x0 = Math.min(x0, c.cx());
            x1 = Math.max(x1, c.cx());
            z0 = Math.min(z0, c.cz());
            z1 = Math.max(z1, c.cz());
            level = c.level();
        }
        return x0 > x1 ? null : new double[]{(x0 + x1) / 2, (z0 + z1) / 2, level, (x1 - x0) / 2 + 0.44, (z1 - z0) / 2 + 0.44};
    }

    private double far(double[] at) {
        var me = minecraft.player;
        return me == null ? 0 : Math.hypot(at[0] - gridX(me.getX()), at[1] - gridZ(me.getZ())) + Math.abs(at[2] - storeyOf(me.getY())) * 0.5;
    }

    private void glide(double[] at) {
        goX = at[0];
        goZ = at[1];
        gliding = true;
        storey = (int) at[2];
        if (zoom < 34) zoom = 34;
        blink = at;
        blinkUntil = net.minecraft.Util.getMillis() + 3500;
    }

    /**
     * A line of the legend. places: where there is one, the nearest first. id: what it is called for good (the name of
     * Gates changes with the keys); a line under another (0.190.0) is "its id/the item". kids: the lines under it.
     */
    private record Key(String id, String name, ItemStack icon, List<double[]> places, List<Key> kids) {
        Key(String name, ItemStack icon, List<double[]> places) {
            this(name, name, icon, places, List.of());
        }
    }

    /**
     * The legend in folding groups (0.175.0): a heading line is a group's name, its count and an arrow; clicking it
     * folds or opens the group. 0.190.0: a line can have lines under it (each perk machine found, each press, each
     * sort of source block), opened with its arrow; the eye at the end of a line hides it on the map, or shows it again.
     * What is folded, opened and hidden is kept on this computer (MapClient).
     */
    private static final String[][] GROUPS = {
            {"Places", "Home", "New", "Gates", "Vaults", "Nests", "Source blocks"},
            {"Shopping", "Shops", "Guns", "Ammo Cache", "Mystery Box", "Star stands"},
            {"Machines", "Perk machines", "Presses", "Amplifier", "Eclipse Nexus", "Hen House", "Gear Stand"}};

    /** A legend line: a group's heading (key null) or one of its keys; depth 0 heading, 1 key, 2 a key's own line. */
    private record Line(String group, Key key, int count, int depth) {}

    private static String groupOf(String id) {
        int slash = id.indexOf('/');
        String top = slash < 0 ? id : id.substring(0, slash);
        for (String[] g : GROUPS) for (int i = 1; i < g.length; i++) if (top.equals(g[i])) return g[0];
        return GROUPS[0][0];
    }

    /** Hidden on the map: itself, the line it is under, or its whole group. */
    private static boolean hidden(String id) {
        if (MapClient.hidden.contains(id)) return true;
        int slash = id.indexOf('/');
        if (slash >= 0 && MapClient.hidden.contains(id.substring(0, slash))) return true;
        String g = groupOf(id);
        return !g.equals(id) && MapClient.hidden.contains(g);
    }

    private static void toggleHidden(String id) {
        if (hidden(id)) {
            MapClient.hidden.remove(id);
            int slash = id.indexOf('/');
            if (slash >= 0) MapClient.hidden.remove(id.substring(0, slash));
            if (!groupOf(id).equals(id)) MapClient.hidden.remove(groupOf(id));
        } else MapClient.hidden.add(id);
        MapClient.save();
    }

    private List<Line> lines() {
        List<Key> keys = keys();
        List<Line> l = new ArrayList<>();
        for (String[] g : GROUPS) {
            List<Key> in = new ArrayList<>();
            for (Key k : keys) if (groupOf(k.id()).equals(g[0])) in.add(k);
            if (in.isEmpty()) continue;
            l.add(new Line(g[0], null, in.size(), 0));
            if (MapClient.folded.contains(g[0])) continue;
            for (Key k : in) {
                l.add(new Line(g[0], k, 0, 1));
                if (MapClient.opened.contains(k.id())) for (Key kid : k.kids()) l.add(new Line(g[0], kid, 0, 2));
            }
        }
        return l;
    }

    private List<Key> keys() {
        List<Key> l = new ArrayList<>();
        Data d = data();
        List<double[]> fresh = new ArrayList<>(), gates = new ArrayList<>();
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        for (Cell c : d.cells()) {
            if (c.gate() >= 0) gates.add(new double[]{c.cx() + Grid.DX[c.gate()] * 0.45, c.cz() + Grid.DZ[c.gate()] * 0.45, c.level(), 0.25, 0.25});
            if (MapClient.fresh(c) && c.kind() != WorldMap.ANNEX && (c.place() < 0 || seen.add(c.place())))
                fresh.add(c.place() >= 0 && middle(c.place()) != null ? middle(c.place()) : new double[]{c.cx(), c.cz(), c.level(), 0.44, 0.44});
        }
        l.add(new Key("Home", new ItemStack(Items.GRASS_BLOCK), where(p -> p.name().equals("Home"))));
        l.add(new Key("New", ItemStack.EMPTY, fresh));
        l.add(new Key("Shops", new ItemStack(Items.EMERALD), icon(WorldMap.SHOP)));
        l.add(new Key("Guns", Gui.gunPicture(), icon(WorldMap.GUNS)));
        l.add(new Key("Ammo Cache", new ItemStack(ModContent.AMMO_CACHE.get()), icon(WorldMap.CACHE)));
        l.add(new Key("Mystery Box", new ItemStack(ModContent.MYSTERY_BOX.get()), icon(WorldMap.BOX)));
        l.add(parent("Perk machines", "Perk machines", new ItemStack(ModContent.PERK_VIGOR.get()), null, MapScreen::perk));
        l.add(parent("Presses", "Cartridge Presses", new ItemStack(Items.ANVIL), null, t -> t.sort() == WorldMap.PRESS_MACHINE));
        l.add(new Key("Amplifier", new ItemStack(ModContent.AMPLIFIER.get()), has("nightblock:amplifier")));
        l.add(new Key("Eclipse Nexus", new ItemStack(ModContent.WONDER_ENGINE.get()), has("nightblock:wonder_engine")));
        l.add(new Key("Hen House", new ItemStack(ModContent.HEN_HOUSE.get()), has(Grenades.HEN_HOUSE)));
        l.add(new Key("Gear Stand", new ItemStack(ModContent.GEAR_STAND.get()), has(Gear.STAND)));
        l.add(parent("Star stands", "Star stands", new ItemStack(Items.NETHER_STAR), icon(WorldMap.STARS), MapScreen::relic));
        l.add(new Key("Nests", new ItemStack(Items.ZOMBIE_HEAD), icon(WorldMap.NEST)));
        l.add(new Key("Vaults", new ItemStack(ModContent.OLD_KEY.get()), icon(WorldMap.VAULT)));
        l.add(parent("Source blocks", "Source blocks", new ItemStack(Items.STONE_PICKAXE), null, t -> t.sort() == WorldMap.SOURCE_BLOCK));
        l.add(new Key("Gates", d.keys() == 0 ? "Gates" : d.keys() == 1 ? "Gates: 1 key" : "Gates: " + d.keys() + " keys", new ItemStack(Items.IRON_DOOR), gates, List.of()));
        l.removeIf(k -> k.places().isEmpty());
        for (Key k : l) {
            k.places().sort(java.util.Comparator.comparingDouble(this::far));
            for (Key kid : k.kids()) kid.places().sort(java.util.Comparator.comparingDouble(this::far));
        }
        return l;
    }

    private static String path(WorldMap.Thing t) {
        int c = t.item().indexOf(':');
        return c < 0 ? t.item() : t.item().substring(c + 1);
    }

    private static boolean perk(WorldMap.Thing t) {
        return t.sort() == WorldMap.MACHINE && path(t).startsWith("perk_");
    }

    private static boolean relic(WorldMap.Thing t) {
        return t.sort() == WorldMap.MACHINE && path(t).startsWith("relic_");
    }

    /**
     * A line with a line under it for each sort of thing found (0.190.0): each perk machine, each press, each source
     * block's block, with its own picture. places: where the line itself goes (null: wherever one of its things is).
     */
    private Key parent(String id, String name, ItemStack icon, List<double[]> places, java.util.function.Predicate<WorldMap.Thing> is) {
        java.util.Map<String, Key> by = new java.util.LinkedHashMap<>();
        List<double[]> all = new ArrayList<>();
        for (int i = 0; i < data().places().size(); i++) {
            double[] at = middle(i);
            if (at == null) continue;
            java.util.Set<String> here = new java.util.HashSet<>();
            for (WorldMap.Thing t : data().places().get(i).things()) {
                if (!is.test(t) || !here.add(t.item())) continue;
                if (here.size() == 1) all.add(at);
                by.computeIfAbsent(t.item(), k -> new Key(id + "/" + k, t.name().endsWith(" Machine") ? t.name().substring(0, t.name().length() - 8) : t.name(), t.stack(), new ArrayList<>(), List.of())).places().add(at);
            }
        }
        List<Key> kids = new ArrayList<>(by.values());
        kids.sort(java.util.Comparator.comparing(Key::name));
        return new Key(id, name, icon, places != null ? places : all, kids);
    }

    /** The line of the legend a thing is under (null: none), for hiding it on the map. */
    private static String keyOf(WorldMap.Thing t) {
        if (t.sort() == WorldMap.SOURCE_BLOCK) return "Source blocks/" + t.item();
        if (t.sort() == WorldMap.PRESS_MACHINE) return "Presses/" + t.item();
        if (perk(t)) return "Perk machines/" + t.item();
        if (relic(t)) return "Star stands/" + t.item();
        if (t.sort() != WorldMap.MACHINE) return null;
        if (t.item().equals("nightblock:amplifier")) return "Amplifier";
        if (t.item().equals("nightblock:wonder_engine")) return "Eclipse Nexus";
        if (t.item().equals(Grenades.HEN_HOUSE)) return "Hen House";
        if (t.item().equals(Gear.STAND)) return "Gear Stand";
        return null;
    }

    /** Whether a picture of a place stays on the map: what it stands for is not all hidden. */
    private static boolean shows(Place p, String top, java.util.function.Predicate<WorldMap.Thing> is) {
        boolean any = false;
        for (WorldMap.Thing t : p.things()) {
            if (!is.test(t)) continue;
            String k = keyOf(t);
            if (k == null) continue;
            any = true;
            if (!hidden(k)) return true;
        }
        return !any && !hidden(top);
    }

    private List<double[]> icon(int bit) {
        return where(p -> (p.icons() & bit) != 0);
    }

    private List<double[]> has(String item) {
        return where(p -> p.things().stream().anyMatch(t -> t.item().equals(item)));
    }

    private List<double[]> where(java.util.function.Predicate<Place> is) {
        List<double[]> l = new ArrayList<>();
        for (int i = 0; i < data().places().size(); i++) {
            double[] at = is.test(data().places().get(i)) ? middle(i) : null;
            if (at != null) l.add(at);
        }
        return l;
    }

    /** Something found by its name. */
    private record Hit(int place, int thing, WorldMap.Thing what, double[] at) {}

    /** Other words a thing is found by (0.190.0): "source", "stamp", "bullet", "perk", "vending"... */
    private static String also(WorldMap.Thing t) {
        if (t.sort() == WorldMap.SOURCE_BLOCK) return "source block";
        if (t.sort() == WorldMap.PRESS_MACHINE) return "cartridge press bullet stamp ammo machine";
        if (perk(t)) return "perk machine vending";
        if (relic(t)) return "star stand";
        if (t.sort() == WorldMap.GUN) return "gun weapon";
        if (t.sort() == WorldMap.MACHINE) return "machine";
        if (t.sort() == WorldMap.STOCK) return "shop";
        return "";
    }

    /** Every word asked for is in its name or its other words; "stamps" finds "stamp". */
    private static boolean matches(WorldMap.Thing t, String[] words) {
        String hay = (t.name() + " " + also(t)).toLowerCase(java.util.Locale.ROOT);
        for (String w : words) {
            String one = w.length() > 3 && w.endsWith("s") ? w.substring(0, w.length() - 1) : w;
            if (!hay.contains(one)) return false;
        }
        return true;
    }

    private List<Hit> hits() {
        List<Hit> l = new ArrayList<>();
        String q = search.getValue().trim().toLowerCase(java.util.Locale.ROOT);
        if (q.isEmpty()) return l;
        String[] words = q.split("\\s+");
        for (int i = 0; i < data().places().size(); i++) {
            List<WorldMap.Thing> things = data().places().get(i).things();
            double[] at = middle(i);
            for (int k = 0; at != null && k < things.size(); k++) if (matches(things.get(k), words)) l.add(new Hit(i, k, things.get(k), at));
        }
        // Guns first, then those that begin with it, then the nearest.
        l.sort(java.util.Comparator.<Hit>comparingInt(h -> h.what().sort() == WorldMap.GUN ? 0 : 1)
                .thenComparingInt(h -> h.what().name().toLowerCase(java.util.Locale.ROOT).startsWith(q) ? 0 : 1).thenComparingDouble(h -> far(h.at())));
        return l;
    }

    private void take(Hit h) {
        choose(data().places().get(h.place()).name(), h.thing());
        glide(h.at());
        setFocused(null);
    }

    private int legendEnd, rowH = 13;

    /** The first legend line shown, and how many fit. */
    private int legendFrom, legendRows;

    private void legendClick(double x, double y) {
        int i = (int) Math.floor((y - 23) / rowH);
        if (y < 23) return;
        if (!search.getValue().isBlank()) {
            List<Hit> l = hits();
            if (i < l.size()) take(l.get(i));
            return;
        }
        List<Line> ls = lines();
        i += legendFrom;
        if (i >= ls.size()) return;
        Line line = ls.get(i);
        String id = line.key() == null ? line.group() : line.key().id();
        if (x >= LEGEND - 13) {
            toggleHidden(id);
            click(hidden(id) ? 0.8F : 1.0F);
            return;
        }
        if (line.key() == null) {
            if (!MapClient.folded.remove(line.group())) MapClient.folded.add(line.group());
            MapClient.save();
            click(MapClient.folded.contains(line.group()) ? 0.8F : 1.0F);
            return;
        }
        Key k = line.key();
        if (!k.kids().isEmpty() && (x < 22 || k.places().isEmpty())) {
            if (!MapClient.opened.remove(k.id())) MapClient.opened.add(k.id());
            MapClient.save();
            click(MapClient.opened.contains(k.id()) ? 1.0F : 0.8F);
            return;
        }
        if (k.places().isEmpty()) return;
        lastOf = k.id().equals(lastKey) ? (lastOf + 1) % k.places().size() : 0;
        lastKey = k.id();
        glide(k.places().get(Math.min(lastOf, k.places().size() - 1)));
        click(1.1F);
    }

    /** The eye at the end of a line: open, or shut with a stroke through it. */
    private void eye(GuiGraphics g, int x, int y, boolean open, boolean hover) {
        int c = open ? hover ? 0xFFFFFFFF : 0xFFB9B4C8 : hover ? 0xFFB9B4C8 : 0xFF55535C;
        g.fill(x + 2, y, x + 7, y + 1, c);
        g.fill(x + 1, y + 1, x + 2, y + 2, c);
        g.fill(x + 7, y + 1, x + 8, y + 2, c);
        g.fill(x, y + 2, x + 1, y + 3, c);
        g.fill(x + 8, y + 2, x + 9, y + 3, c);
        g.fill(x + 1, y + 3, x + 2, y + 4, c);
        g.fill(x + 7, y + 3, x + 8, y + 4, c);
        g.fill(x + 2, y + 4, x + 7, y + 5, c);
        if (open) g.fill(x + 3, y + 1, x + 6, y + 4, c);
        else for (int i = 0; i < 7; i++) g.fill(x + 1 + i, y + 5 - i, x + 2 + i, y + 6 - i, 0xFFE06050);
    }

    private void legend(GuiGraphics g, int mx, int my) {
        boolean asked = !search.getValue().isBlank();
        List<Line> keys = lines();
        List<Hit> hits = hits();
        int zones = data().zones().size() * 11 + 8, room = height - 23 - zones - 4;
        rowH = asked ? 21 : Mth.clamp(room / Math.max(1, keys.size()), 10, 14);
        legendRows = Math.max(1, room / rowH);
        legendScroll = Mth.clamp(legendScroll, 0, Math.max(0, keys.size() - legendRows));
        legendFrom = asked ? 0 : legendScroll;
        int n = asked ? Math.min(hits.size(), legendRows) : Math.min(keys.size() - legendFrom, legendRows);
        legendEnd = 23 + Math.max(1, n) * rowH + 3;
        g.fill(0, 0, LEGEND, legendEnd, 0xE6101118);
        float k = small();
        int over = mx < LEGEND && my >= 23 && my < legendEnd ? (my - 23) / rowH : -1;
        for (int i = 0; i < n; i++) {
            int y = 23 + i * rowH;
            if (i == over) g.fill(0, y, LEGEND, y + rowH, 0xFF2A2B38);
            if (asked) {
                Hit h = hits.get(i);
                item(g, h.what().stack(), 12, y + 10, 16);
                g.drawString(font, cut(h.what().name(), LEGEND - 26), 23, y + 2, h.what().sort() == WorldMap.GUN ? 0xFFFFE9B0 : 0xFFD8D2C4);
                g.pose().pushPose();
                g.pose().translate(23, y + 12, 0);
                g.pose().scale(k, k, 1);
                g.drawString(font, cut((h.what().cost() > 0 ? h.what().cost() + "  " : "") + data().places().get(h.place()).name(), (int) ((LEGEND - 26) / k)), 0, 0, 0xFF8A8890);
                g.pose().popPose();
                continue;
            }
            Line line = keys.get(legendFrom + i);
            boolean eyeOver = i == over && mx >= LEGEND - 13;
            String id = line.key() == null ? line.group() : line.key().id();
            boolean off = hidden(id);
            eye(g, LEGEND - 12, y + (rowH - 5) / 2, !off, eyeOver);
            if (line.key() == null) {
                g.fill(2, y + rowH - 1, LEGEND - 2, y + rowH, 0xFF33323C);
                String arrow = MapClient.folded.contains(line.group()) ? "+ " : "- ";
                g.drawString(font, arrow + line.group(), 5, y + (rowH - 8) / 2, off ? 0xFF6A6870 : i == over ? 0xFFFFFFFF : 0xFFE8C77A);
                String many = String.valueOf(line.count());
                g.drawString(font, many, LEGEND - 16 - font.width(many), y + (rowH - 8) / 2, 0xFF77757A);
                continue;
            }
            Key e = line.key();
            int in = line.depth() == 2 ? 9 : 0;
            if (line.depth() == 2) g.fill(5, y, 6, y + rowH, 0xFF33323C);
            if (!e.kids().isEmpty()) g.drawString(font, MapClient.opened.contains(e.id()) ? "▾" : "▸", 1, y + (rowH - 8) / 2, i == over && mx < 22 ? 0xFFFFFFFF : 0xFFE8C77A);
            if (e.icon().isEmpty()) {
                g.fill(8 + in, y + rowH / 2 - 4, 16 + in, y + rowH / 2 + 4, 0xFFFFD84A);
                g.fill(10 + in, y + rowH / 2 - 2, 14 + in, y + rowH / 2 + 2, 0xFF0B0C12);
            } else item(g, e.icon(), 12 + in, y + rowH / 2F, Math.min(12, rowH - 1));
            if (off) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 160);
                g.fill(5 + in, y, 19 + in, y + rowH, 0xB0101118);
                g.pose().popPose();
            }
            String many = e.places().size() > 1 ? String.valueOf(e.places().size()) : "";
            int room2 = LEGEND - 22 - in - 16 - (many.isEmpty() ? 0 : font.width(many) + 3);
            g.drawString(font, cut(e.name(), room2), 22 + in, y + (rowH - 8) / 2, off ? 0xFF6A6870 : i == over ? 0xFFFFFFFF : 0xFFD8D2C4);
            if (!many.isEmpty()) g.drawString(font, many, LEGEND - 16 - font.width(many), y + (rowH - 8) / 2, 0xFF77757A);
        }
        if (!asked && keys.size() > legendRows) {
            // More than fits: a bar shows how far down it is; the wheel scrolls it.
            int top = 23, h = n * rowH, bar = Math.max(8, h * legendRows / keys.size()), at = top + (h - bar) * legendFrom / Math.max(1, keys.size() - legendRows);
            g.fill(LEGEND - 2, top, LEGEND - 1, top + h, 0xFF2A2B38);
            g.fill(LEGEND - 2, at, LEGEND - 1, at + bar, 0xFF8A8890);
        }
        if (asked && hits.isEmpty()) g.drawString(font, "Not out here yet", 6, 28, 0xFF8A8890);
    }

    private String cut(String s, int most) {
        return font.width(s) <= most ? s : font.plainSubstrByWidth(s, most - 6) + "...";
    }

    // ---------------------------------------------------------------- the panel

    private Place place() {
        for (Place p : data().places()) if (p.name().equals(chosen)) return p;
        return null;
    }

    private static final int BOX = 25;

    private int across() {
        return (panel() - 10) / BOX;
    }

    private int gridTop(Place p) {
        return height - 6 - Math.min(4, (p.things().size() + across() - 1) / across()) * (BOX + 1);
    }

    private int thingAt(Place p, double x, double y) {
        int c = (int) Math.floor((x - right() - 6) / BOX), row = (int) Math.floor((y - gridTop(p)) / (BOX + 1));
        int i = row * across() + c;
        return c < 0 || c >= across() || row < 0 || i >= p.things().size() ? -1 : i;
    }

    private void panelClick(double x, double y) {
        Place p = place();
        if (p == null || x >= width - 19 && y < 19) {
            shut();
            return;
        }
        if (seenAt != null && x >= seenAt[0] && x < seenAt[2] && y >= seenAt[1] && y < seenAt[3]) {
            List<Cell> mine = new ArrayList<>();
            for (Cell c : data().cells()) if (c.place() >= 0 && data().places().get(c.place()).name().equals(p.name())) mine.add(c);
            MapClient.markSeen(mine);
            click(1.3F);
            return;
        }
        int i = thingAt(p, x, y);
        if (i >= 0) {
            shown = i;
            turned = 0;
            click(1.2F);
        } else turning = true;
    }

    /** Everything a place has: what is picked turns on a stand, the rest wait in rows under it. */
    private void panel(GuiGraphics g, Place p, long left, int mx, int my) {
        int x = right(), w = panel(), y = 7;
        float k = small();
        Cell cell = null;
        boolean marked = false, fresh = false;
        for (Cell c : data().cells()) if (c.place() >= 0 && data().places().get(c.place()).name().equals(p.name())) {
            if (cell == null || c.kind() != WorldMap.ANNEX) cell = c;
            marked |= c.marked();
            fresh |= MapClient.fresh(c);
        }
        g.fill(x, 0, width, height, 0xF6100F14);
        g.fill(x - 1, 0, x, height, 0xFF6B5636);
        boolean cross = mx >= width - 19 && my < 19;
        g.fill(width - 18, 4, width - 4, 18, cross ? 0xFF7A2A22 : 0xFF2A2731);
        g.drawCenteredString(font, "✕", width - 11, 7, 0xFFFFFFFF);
        for (FormattedCharSequence l : font.split(Component.literal(p.name()), w - 28)) {
            g.drawString(font, l, x + 7, y, 0xFFE2B65A);
            y += 10;
        }
        if (cell != null) {
            WorldMap.Zone z = data().zones().get(cell.zone());
            y = small(g, z.name(), x + 7, y, w - 14, 0xFF000000 | mix(z.rgb(), 0xFFFFFF, 0.25F), 1) + 1;
        }
        if (marked) y = small(g, "The Coil will swallow this in " + MapClient.clock(left) + "!", x + 7, y, w - 14, 0xFFFF6A5A, 2) + 1;
        seenAt = null;
        if (fresh) {
            y = small(g, "New: nobody has been there yet.", x + 7, y, w - 14, 0xFFFFD84A, 1) + 1;
            // 0.190.0: not new to you any more.
            String s = "Mark as seen";
            int bw = font.width(s) + 8;
            seenAt = new int[]{x + 7, y, x + 7 + bw, y + 13};
            boolean on = mx >= seenAt[0] && mx < seenAt[2] && my >= seenAt[1] && my < seenAt[3];
            g.fill(seenAt[0], seenAt[1], seenAt[2], seenAt[3], on ? 0xFF5A4A1A : 0xFF3A3020);
            g.renderOutline(seenAt[0], seenAt[1], bw, 13, 0xFFE2B65A);
            g.drawString(font, s, x + 11, y + 3, 0xFFFFE9B0);
            y += 16;
        }
        for (String l : p.lines()) if (!l.startsWith("Guns:") && !l.startsWith("Machines:") && !l.endsWith(" stands there.")) y = small(g, l, x + 7, y, w - 14, 0xFFC8C4BC, 4) + 1;

        shown = Mth.clamp(shown, 0, Math.max(0, p.things().size() - 1));
        WorldMap.Thing t = p.things().isEmpty() ? null : p.things().get(shown);
        int bottom = gridTop(p) - 4;
        List<ItemStack> own = icons(p);
        ItemStack st = t != null ? t.stack() : own.isEmpty() ? ItemStack.EMPTY : own.get(0);
        int words = t == null ? 0 : 13 + Math.round(10 * k) * Math.min(3, font.split(Component.literal(t.about()), (int) ((w - 14) / k)).size()) + (t.cost() >= 0 || t.stars() ? 12 : 0);
        int end = bottom - words;
        if (end - y > 24) {
            g.fillGradient(x + 6, y + 2, width - 6, end, 0xFF17151C, 0xFF262230);
            stage(g, st, x + w / 2F, (y + 2 + end) / 2F, Math.min(end - y - 8, w - 40), t != null && t.sort() == WorldMap.GUN);
        }
        if (t != null) {
            y = end + 3;
            g.drawString(font, cut(t.name(), w - 14), x + 7, y, 0xFFFFFFFF);
            y += 11;
            if (t.cost() >= 0) {
                String c = t.cost() == 0 ? "Free" : String.valueOf(t.cost());
                g.drawString(font, c, x + 7, y, 0xFF5FE08A);
                if (t.cost() > 0) item(g, new ItemStack(Items.EMERALD), x + 14 + font.width(c), y + 4, 10);
                y += 12;
            }
            small(g, t.about(), x + 7, y, w - 14, 0xFFC8C4BC, 3);
        }
        int over = thingAt(p, mx, my);
        for (int i = 0; i < p.things().size(); i++) {
            int bx = x + 6 + i % across() * BOX, by = gridTop(p) + i / across() * (BOX + 1);
            if (by + BOX > height) break;
            WorldMap.Thing e = p.things().get(i);
            g.fill(bx, by, bx + BOX - 1, by + BOX, i == shown ? 0xFF3A3020 : i == over ? 0xFF2A2731 : 0xFF1A181E);
            if (i == shown) g.renderOutline(bx, by, BOX - 1, BOX, 0xFFE2B65A);
            item(g, e.stack(), bx + BOX / 2F - 0.5F, by + (e.cost() > 0 ? 9 : BOX / 2F), 16);
            if (e.cost() > 0) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 60);
                text(g, String.valueOf(e.cost()), bx + BOX / 2F, by + 17, 0xFF5FE08A);
                g.pose().popPose();
            }
        }
    }

    /** Small lines, at most so many; gives back where the next may go. */
    private int small(GuiGraphics g, String s, int x, int y, int w, int colour, int most) {
        float k = small();
        for (FormattedCharSequence l : font.split(Component.literal(s), (int) (w / k))) {
            if (most-- <= 0) break;
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(k, k, 1);
            g.drawString(font, l, 0, 0, colour);
            g.pose().popPose();
            y += Math.round(10 * k);
        }
        return y;
    }

    /** The thing itself, turning. */
    private void stage(GuiGraphics g, ItemStack st, float x, float y, float size, boolean gun) {
        if (st.isEmpty()) return;
        g.flush();
        g.pose().pushPose();
        g.pose().translate(x, y, 200);
        float k = size * (gun ? 1.0F : 0.95F);
        g.pose().scale(k, -k, k);
        g.pose().mulPose(com.mojang.math.Axis.XP.rotationDegrees(14));
        g.pose().mulPose(com.mojang.math.Axis.YP.rotationDegrees(net.minecraft.Util.getMillis() % 9000 / 25F + turned));
        com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
        minecraft.getItemRenderer().renderStatic(st, net.minecraft.world.item.ItemDisplayContext.FIXED, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, g.pose(), g.bufferSource(), minecraft.level, 0);
        g.flush();
        g.pose().popPose();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double amount) {
        if (overNews(x, y)) {
            scroll = Mth.clamp(scroll - (int) Math.signum(amount) * 3, 0, Math.max(0, newsRows - 4));
            return true;
        }
        if (x < LEGEND && y < legendEnd) {
            if (search.getValue().isBlank()) legendScroll -= (int) Math.signum(amount) * 2;
            return true;
        }
        if (x >= right()) return true;
        gliding = false;
        double gx = hx(x, y), gz = hz(x, y);
        zoom = Mth.clamp(zoom * (float) Math.pow(1.18, amount), 14, 130);
        midX = gx - gridDx((x - mid()) / zoom, (y - height / 2.0) / zoom);
        midZ = gz - gridDz((x - mid()) / zoom, (y - height / 2.0) / zoom);
        return true;
    }

    /** Quarter turns of the map: 0 with north up, 1 east, 2 south, 3 west. */
    private int turn() {
        if (!facing || minecraft == null || minecraft.player == null) return 0;
        return Math.floorMod(Math.round((minecraft.player.getYRot() + 180) / 90F), 4);
    }

    /** Across the screen, for a step on the grid. */
    private double across(double dx, double dz) {
        return switch (turn()) { case 1 -> dz; case 2 -> -dx; case 3 -> -dz; default -> dx; };
    }

    /** Down the screen, for a step on the grid. */
    private double downward(double dx, double dz) {
        return switch (turn()) { case 1 -> -dx; case 2 -> -dz; case 3 -> dx; default -> dz; };
    }

    /** The step on the grid (x) for a step on the screen. */
    private double gridDx(double u, double v) {
        return switch (turn()) { case 1 -> -v; case 2 -> -u; case 3 -> v; default -> u; };
    }

    private double gridDz(double u, double v) {
        return switch (turn()) { case 1 -> u; case 2 -> -v; case 3 -> -u; default -> v; };
    }

    private float sx(double cx, double cz) {
        return (float) (mid() + across(cx - midX, cz - midZ) * zoom);
    }

    private float sy(double cx, double cz) {
        return (float) (height / 2.0 + downward(cx - midX, cz - midZ) * zoom);
    }

    /** The grid under a spot of the screen. */
    private double hx(double x, double y) {
        return midX + gridDx((x - mid()) / zoom, (y - height / 2.0) / zoom);
    }

    private double hz(double x, double y) {
        return midZ + gridDz((x - mid()) / zoom, (y - height / 2.0) / zoom);
    }

    /** The map moved across the screen by so many pixels. */
    private void shift(double u, double v) {
        midX += gridDx(u, v) / zoom;
        midZ += gridDz(u, v) / zoom;
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        Data d = data();
        if (!d.open()) {
            onClose();
            return;
        }
        if (mouseX < 0) {
            mouseX = mx;
            mouseY = my;
        }
        moved |= mx != mouseX || my != mouseY;
        range();
        storey = Mth.clamp(storey, lowest, highest);
        up.visible = down.visible = highest > lowest;
        up.active = storey < highest;
        down.active = storey > lowest;
        if (chosen != null && place() == null) chosen = null;       // the Coil has had it
        find.setX(right() - 62);
        newsButton.setX(right() - 62);
        turnButton.setX(right() - 62);
        turnButton.visible = !news;                                 // the news list hangs there
        allSeen.setX(right() - 62);
        allSeen.visible = !news && d.cells().stream().anyMatch(MapClient::fresh);
        up.setX(right() - 24);
        down.setX(right() - 24);
        if (gliding) {
            double k = 1 - Math.pow(0.86, minecraft.getDeltaFrameTime() * 3);
            midX += (goX - midX) * k;
            midZ += (goZ - midZ) * k;
            if (Math.abs(goX - midX) + Math.abs(goZ - midZ) < 0.004) gliding = false;
        }
        long ms = net.minecraft.Util.getMillis();
        float pulse = 0.5F + 0.5F * Mth.sin(ms / 220F);
        long left = MapClient.coilLeft();

        g.fill(0, 0, width, height, 0xF60B0C12);
        dots(g);
        for (int away = highest - lowest; away >= 0; away--) {
            for (int side = -1; side <= 1; side += 2) {
                if (away == 0 && side > 0) continue;
                int lv = storey + side * away;
                if (lv < lowest || lv > highest) continue;
                float a = away == 0 ? 1 : 0.3F;
                // Three bands, outside in (0.126.0): the rim (gold round new ground, red where the Coil will strike),
                // the zone's own border colour, then its fill - two tones per zone, so many zones stay apart.
                for (Cell c : d.cells()) if (c.level() == lv) shape(g, d, c, 3.4F, c.marked() ? argb(1, 0xFF3020) : argb(1, mix(SKY, MapClient.fresh(c) && !hidden("New") ? mix(0x8A6A18, 0xFFD84A, pulse) : 0x24232B, a)));
                for (Cell c : d.cells()) if (c.level() == lv) {
                    int edge = d.zones().get(c.zone()).edge();
                    if (c.kind() == WorldMap.ROAD) edge = mix(edge, 0x101014, 0.25F);
                    shape(g, d, c, 1.7F, argb(1, mix(SKY, edge, a)));
                }
                for (Cell c : d.cells()) if (c.level() == lv) {
                    int rgb = d.zones().get(c.zone()).rgb();
                    if (c.kind() == WorldMap.ROAD) rgb = mix(rgb, 0x101014, 0.3F);
                    if (c.marked()) rgb = mix(rgb, 0xC01810, 0.45F + 0.45F * pulse);
                    shape(g, d, c, 0, argb(1, c.marked() ? rgb : mix(SKY, rgb, a)));
                    if (c.up() >= 0) steps(g, c, argb(1, mix(SKY, 0xF0E6C8, a)));
                }
            }
        }

        boolean onMap = mx < right() && !(mx < LEGEND && my < legendEnd);
        Cell over = moved && onMap ? under(mx, my) : null;
        gates(g, d);
        places(g, d, over, left);
        found(g, pulse);
        marks(g, ms);
        players(g, d);
        pings(g, ms);
        if (blink != null && ms < blinkUntil) {
            float a = Math.min(1, (blinkUntil - ms) / 500F), m = 2 + 3 * pulse;
            float ax = sx(blink[0] - blink[3], blink[1] - blink[4]), ay = sy(blink[0] - blink[3], blink[1] - blink[4]);
            float cx2 = sx(blink[0] + blink[3], blink[1] + blink[4]), cy2 = sy(blink[0] + blink[3], blink[1] + blink[4]);
            int bx = Math.round(Math.min(ax, cx2) - m), by = Math.round(Math.min(ay, cy2) - m), ex = Math.round(Math.max(ax, cx2) + m), ey = Math.round(Math.max(ay, cy2) + m);
            for (int i = 0; i < 2; i++) g.renderOutline(bx + i, by + i, ex - bx - 2 * i, ey - by - 2 * i, argb(a, 0xFFFFFF));
        }
        frame(g, d, left, pulse);
        g.pose().pushPose();
        g.pose().translate(0, 0, 310);
        legend(g, mx, my);
        if (chosen != null) panel(g, place(), left, mx, my);
        g.pose().translate(0, 0, 20);
        super.render(g, mx, my, partial);
        g.pose().popPose();
        if (chosen != null) {
            Place p = place();
            int i = mx < right() ? -1 : thingAt(p, mx, my);
            if (i >= 0) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 400);
                g.renderTooltip(font, Component.literal(p.things().get(i).name()), mx, my);
                g.pose().popPose();
            }
        }
        if (news) news(g);
        if (over != null && !overButton(mx, my) && !overNews(mx, my) && (chosen == null || over.place() < 0 || !d.places().get(over.place()).name().equals(chosen))) tooltip(g, d, over, left, mx, my);
    }

    /** 0.190.0: while something is asked for, every place that has it glows. */
    private void found(GuiGraphics g, float pulse) {
        if (search.getValue().isBlank()) return;
        java.util.Set<Integer> done = new java.util.HashSet<>();
        for (Hit h : hits()) {
            if (!done.add(h.place()) || (int) h.at()[2] != storey) continue;
            double[] at = h.at();
            float m = 2 + 2 * pulse;
            float ax = sx(at[0] - at[3], at[1] - at[4]), ay = sy(at[0] - at[3], at[1] - at[4]), bx = sx(at[0] + at[3], at[1] + at[4]), by = sy(at[0] + at[3], at[1] + at[4]);
            int x0 = Math.round(Math.min(ax, bx) - m), y0 = Math.round(Math.min(ay, by) - m), x1 = Math.round(Math.max(ax, bx) + m), y1 = Math.round(Math.max(ay, by) + m);
            g.pose().pushPose();
            g.pose().translate(0, 0, 230);
            for (int i = 0; i < 2; i++) g.renderOutline(x0 + i, y0 + i, x1 - x0 - 2 * i, y1 - y0 - 2 * i, argb(0.55F + 0.45F * pulse, 0x5FE8F0));
            g.pose().popPose();
        }
    }

    private boolean overButton(int mx, int my) {
        return children().stream().anyMatch(w -> w.isMouseOver(mx, my));
    }

    private int newsLeft() {
        return width - Math.min(210, width / 2);
    }

    private boolean overNews(double x, double y) {
        return news && x >= newsLeft() && y >= 46 && y < height - 70;
    }

    /** A piece of news about a place, clicked in the list: a mark of your own there (or off again), and the map goes to it. */
    private void newsClick(double y) {
        for (Object[] r : newsAt) {
            if (y < (int) r[0] || y >= (int) r[1] || !(r[2] instanceof Notices.Notice n) || !n.placed()) continue;
            net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.of(n.where());
            double gx = gridX(at.getX() + 0.5), gz = gridZ(at.getZ() + 0.5);
            int level = storeyOf(at.getY());
            MapClient.toggleMark(gx, gz, level, 0.05);
            midX = gx;
            midZ = gz;
            storey = Mth.clamp(level, lowest, highest);
            news = false;
            click(1.6F);
            return;
        }
    }

    private boolean marked(Notices.Notice n) {
        net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.of(n.where());
        double gx = gridX(at.getX() + 0.5), gz = gridZ(at.getZ() + 0.5);
        int level = storeyOf(at.getY());
        for (MapClient.Mark m : MapClient.marks) if (m.level() == level && Math.abs(m.gx() - gx) < 0.05 && Math.abs(m.gz() - gz) < 0.05) return true;
        return false;
    }

    /** What has happened, newest first (NoticeHud keeps it). */
    private void news(GuiGraphics g) {
        int x = newsLeft(), top = 46, bottom = height - 70, y = top + 5, row = 0;
        float k = small();
        g.pose().pushPose();
        g.pose().translate(0, 0, 320);
        g.fill(x, top, width - 6, bottom, 0xF0101118);
        if (NoticeHud.log.isEmpty()) g.drawString(font, "Nothing yet.", x + 8, y, 0xFF8A8890);
        g.enableScissor(x, top + 2, width - 6, bottom - 2);
        newsAt.clear();
        for (Notices.Notice n : NoticeHud.log) {
            Component text = n.whole();
            // 0.183.0: news about a place offers to mark it.
            if (n.placed()) text = text.copy().append(Component.literal(marked(n) ? "  [Marked: click to clear]" : "  [Click to mark it on the map]").withStyle(ChatFormatting.YELLOW));
            List<FormattedCharSequence> l = font.split(text, (int) ((width - 6 - x - 30) / k));
            int from = row, y0 = y;
            row += l.size() + 1;
            if (row <= scroll || y >= bottom) continue;
            if (from >= scroll) NoticeHud.symbol(g, n.type(), x + 5, y - 2);
            for (int i = Math.max(0, scroll - from); i < l.size(); i++) {
                g.pose().pushPose();
                g.pose().translate(x + 26, y, 0);
                g.pose().scale(k, k, 1);
                g.drawString(font, l.get(i), 0, 0, 0xFF000000 | n.rgb());
                g.pose().popPose();
                y += Math.round(10 * k);
            }
            y += l.size() == 1 ? 12 : 6;
            newsAt.add(new Object[]{y0 - 3, y - 3, n});
        }
        g.disableScissor();
        newsRows = row;
        g.pose().popPose();
    }

    /** A dot at every corner of the grid: the empty sky between things. */
    private void dots(GuiGraphics g) {
        if (zoom < 20) return;
        double r = Math.max(width, height) / zoom + 1;
        for (int x = (int) Math.floor(midX - r); x <= midX + r; x++)
            for (int z = (int) Math.floor(midZ - r); z <= midZ + r; z++) {
                int px = (int) sx(x + 0.5, z + 0.5), py = (int) sy(x + 0.5, z + 0.5);
                if (px < 0 || py < 0 || px > width || py > height) continue;
                g.fill(px, py, px + 1, py + 1, 0xFF2A2C38);
            }
    }

    private static int argb(float a, int rgb) {
        return Mth.clamp((int) (a * 255), 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    private static int mix(int a, int b, float t) {
        int r = 0;
        for (int s = 0; s <= 16; s += 8) r |= (int) Mth.lerp(t, a >> s & 255, b >> s & 255) << s;
        return r;
    }

    /** A rectangle in a cell's own units, its middle at 0, 0. Rounded to whole pixels here so that neighbours meet. */
    private void rect(GuiGraphics g, Cell c, float x0, float z0, float x1, float z1, int colour) {
        double ox = sx(c.cx(), c.cz()), oy = sy(c.cx(), c.cz()), k = zoom / U;
        double u0 = across(x0, z0), v0 = downward(x0, z0), u1 = across(x1, z1), v1 = downward(x1, z1);
        g.fill((int) Math.round(ox + Math.min(u0, u1) * k), (int) Math.round(oy + Math.min(v0, v1) * k), (int) Math.round(ox + Math.max(u0, u1) * k), (int) Math.round(oy + Math.max(v0, v1) * k), colour);
    }

    /**
     * The outline of one cell's piece, m units wider all round. In strips that never overlap: for each
     * row, how far it reaches left and right.
     */
    private void shape(GuiGraphics g, Data d, Cell c, float m, int colour) {
        float arm = (float) U * d.arm() / d.cell();
        List<float[]> parts = new ArrayList<>();
        float road = 4.5F;
        boolean way = c.kind() == WorldMap.ROAD || c.kind() == WorldMap.ROOM || c.kind() == WorldMap.SITE || c.kind() == WorldMap.STRUCTURE;
        for (int s = 0; s < 4; s++) {
            boolean join = (c.joined() & 1 << s) != 0;
            if (!join && (!way || (c.open() & 1 << s) == 0)) continue;
            // An outlying lobe's neck of land runs on into the place it belongs to.
            float len = c.kind() == WorldMap.ANNEX ? U - 9 : join ? U / 2F : arm + m, w = (c.kind() == WorldMap.ROAD ? road : 6) + m;
            if (c.kind() != WorldMap.ROAD && c.kind() != WorldMap.ANNEX && !join) w = road + m;
            parts.add(switch (s) {
                case 0 -> new float[]{-w, -len, w, 0};
                case 1 -> new float[]{0, -w, len, w};
                case 2 -> new float[]{-w, 0, w, len};
                default -> new float[]{-len, -w, 0, w};
            });
        }
        switch (c.kind()) {
            case WorldMap.ROAD -> parts.add(new float[]{-road - m, -road - m, road + m, road + m});
            case WorldMap.HOME -> {
                parts.add(new float[]{-9 - m, -6 - m, 9 + m, 6 + m});
                parts.add(new float[]{-6 - m, -9 - m, 6 + m, 9 + m});
            }
            case WorldMap.ROOM, WorldMap.ANNEX -> {
                parts.add(new float[]{-11 - m, -6 - m, 11 + m, 6 + m});
                parts.add(new float[]{-9 - m, -9 - m, 9 + m, 9 + m});
                parts.add(new float[]{-6 - m, -11 - m, 6 + m, 11 + m});
            }
            case WorldMap.SITE -> parts.add(new float[]{(c.joined() & 8) != 0 ? -16 : -13 - m, (c.joined() & 1) != 0 ? -16 : -13 - m,
                    (c.joined() & 2) != 0 ? 16 : 13 + m, (c.joined() & 4) != 0 ? 16 : 13 + m});
            default -> {
                parts.add(new float[]{-9 - m, -9 - m, 9 + m, 9 + m});
                for (int i = 0; i < 4; i++) {
                    int x = (i & 1) == 0 ? -9 : 9, z = i < 2 ? -9 : 9;
                    parts.add(new float[]{x - 3 - m, z - 3 - m, x + 3 + m, z + 3 + m});
                }
            }
        }
        // Rows between every two edges; in each, the parts that cross it, merged.
        float[] rows = new float[parts.size() * 2];
        for (int i = 0; i < parts.size(); i++) {
            rows[2 * i] = parts.get(i)[1];
            rows[2 * i + 1] = parts.get(i)[3];
        }
        java.util.Arrays.sort(rows);
        for (int i = 0; i + 1 < rows.length; i++) {
            float z0 = rows[i], z1 = rows[i + 1], mid = (z0 + z1) / 2;
            if (z1 - z0 < 0.01F) continue;
            List<float[]> in = new ArrayList<>();
            for (float[] p : parts) if (p[1] < mid && p[3] > mid) in.add(p);
            in.sort((a, b) -> Float.compare(a[0], b[0]));
            float from = Float.NaN, to = 0;
            for (float[] p : in) {
                if (Float.isNaN(from)) {
                    from = p[0];
                    to = p[2];
                } else if (p[0] <= to) to = Math.max(to, p[2]);
                else {
                    rect(g, c, from, z0, to, z1, colour);
                    from = p[0];
                    to = p[2];
                }
            }
            if (!Float.isNaN(from)) rect(g, c, from, z0, to, z1, colour);
        }
    }

    /** A stairway: bars across it, wider towards the top. */
    private void steps(GuiGraphics g, Cell c, int colour) {
        for (int i = -2; i <= 2; i++) {
            float w = 2 + (i + 2) * 0.6F, at = i * 4;
            switch (c.up()) {
                case 0 -> rect(g, c, -w, -at - 0.6F, w, -at + 0.6F, colour);
                case 1 -> rect(g, c, at - 0.6F, -w, at + 0.6F, w, colour);
                case 2 -> rect(g, c, -w, at - 0.6F, w, at + 0.6F, colour);
                default -> rect(g, c, -at - 0.6F, -w, -at + 0.6F, w, colour);
            }
        }
    }

    private void item(GuiGraphics g, ItemStack st, float x, float y, float size) {
        g.pose().pushPose();
        g.pose().translate(x - size / 2, y - size / 2, 0);
        g.pose().scale(size / 16, size / 16, 1);
        g.renderItem(st, 0, 0);
        g.pose().popPose();
    }

    /** Small lettering whose pixels stay whole on the screen. */
    private float small() {
        double k = minecraft.getWindow().getGuiScale();
        return (float) (Math.max(1, Math.round(k * 0.75)) / k);
    }

    private void text(GuiGraphics g, String s, float x, float y, int colour) {
        float k = small();
        g.pose().pushPose();
        g.pose().translate(x, y, 200);
        g.pose().scale(k, k, 1);
        g.drawString(font, s, -font.width(s) / 2, 0, colour);
        g.pose().popPose();
    }

    /** Labels already drawn: x0, y0, x1, y1. */
    private final List<float[]> taken = new ArrayList<>();

    /** Draws the lines, centred, unless another label is in the way. */
    private boolean label(GuiGraphics g, List<String> lines, float x, float y, int colour, boolean always) {
        float k = small(), w = 0;
        for (String s : lines) w = Math.max(w, font.width(s) * k);
        float[] box = {x - w / 2 - 1, y - 1, x + w / 2 + 1, y + lines.size() * 9 * k};
        if (!always) for (float[] t : taken) if (box[0] < t[2] && box[2] > t[0] && box[1] < t[3] && box[3] > t[1]) return false;
        taken.add(box);
        g.pose().pushPose();
        g.pose().translate(0, 0, 190);
        g.fill((int) box[0], (int) box[1], (int) Math.ceil(box[2]), (int) Math.ceil(box[3]), 0x90101014);
        g.pose().popPose();
        for (int i = 0; i < lines.size(); i++) text(g, lines.get(i), x, y + i * 9 * k, colour);
        return true;
    }

    private List<String> wrap(String name, float room) {
        List<String> out = new ArrayList<>();
        for (String w : name.split(" ")) {
            String last = out.isEmpty() ? null : out.get(out.size() - 1);
            if (last != null && font.width(last + " " + w) * small() <= room) out.set(out.size() - 1, last + " " + w);
            else out.add(w);
        }
        return out;
    }

    private void gates(GuiGraphics g, Data d) {
        taken.clear();
        if (zoom < 24 || hidden("Gates")) return;
        for (Cell c : d.cells()) {
            if (c.gate() < 0 || !on(c, storey)) continue;
            double gx = c.cx() + Grid.DX[c.gate()] * 0.45, gz = c.cz() + Grid.DZ[c.gate()] * 0.45;
            float x = sx(gx, gz), y = sy(gx, gz);
            item(g, new ItemStack(Items.IRON_DOOR), x, y, Mth.clamp(zoom * 0.3F, 9, 16));
        }
    }

    private List<ItemStack> icons(Place p) {
        List<ItemStack> l = new ArrayList<>();
        int i = p.icons();
        if (p.name().equals("Home")) l.add(new ItemStack(Items.GRASS_BLOCK));
        if ((i & WorldMap.NEST) != 0) l.add(new ItemStack(Items.ZOMBIE_HEAD));
        if ((i & WorldMap.VAULT) != 0) l.add(new ItemStack(ModContent.OLD_KEY.get()));
        if ((i & WorldMap.STARS) != 0) l.add(new ItemStack(Items.NETHER_STAR));
        if ((i & WorldMap.SHOP) != 0) l.add(new ItemStack(Items.EMERALD));
        if ((i & WorldMap.GUNS) != 0) l.add(Gui.gunPicture());
        if ((i & WorldMap.MACHINES) != 0) l.add(new ItemStack(ModContent.PERK_VIGOR.get()));
        if ((i & WorldMap.CACHE) != 0) l.add(new ItemStack(ModContent.AMMO_CACHE.get()));
        if ((i & WorldMap.BOX) != 0) l.add(new ItemStack(ModContent.MYSTERY_BOX.get()));
        if ((i & WorldMap.PRESS) != 0) l.add(new ItemStack(Items.ANVIL));
        if ((i & WorldMap.SOURCE) != 0) l.add(new ItemStack(Items.STONE_PICKAXE));
        return l;
    }

    /** The pictures of a place on the map: those the legend has not hidden (0.190.0). */
    private List<ItemStack> shown(Place p) {
        List<ItemStack> l = new ArrayList<>();
        int i = p.icons();
        if (p.name().equals("Home") && !hidden("Home")) l.add(new ItemStack(Items.GRASS_BLOCK));
        if ((i & WorldMap.NEST) != 0 && !hidden("Nests")) l.add(new ItemStack(Items.ZOMBIE_HEAD));
        if ((i & WorldMap.VAULT) != 0 && !hidden("Vaults")) l.add(new ItemStack(ModContent.OLD_KEY.get()));
        if ((i & WorldMap.STARS) != 0 && shows(p, "Star stands", MapScreen::relic)) l.add(new ItemStack(Items.NETHER_STAR));
        if ((i & WorldMap.SHOP) != 0 && !hidden("Shops")) l.add(new ItemStack(Items.EMERALD));
        if ((i & WorldMap.GUNS) != 0 && !hidden("Guns")) l.add(Gui.gunPicture());
        if ((i & WorldMap.MACHINES) != 0 && shows(p, "Perk machines", t -> t.sort() == WorldMap.MACHINE && !relic(t))) l.add(new ItemStack(ModContent.PERK_VIGOR.get()));
        if ((i & WorldMap.PRESS) != 0 && shows(p, "Presses", t -> t.sort() == WorldMap.PRESS_MACHINE)) l.add(new ItemStack(Items.ANVIL));
        if ((i & WorldMap.CACHE) != 0 && !hidden("Ammo Cache")) l.add(new ItemStack(ModContent.AMMO_CACHE.get()));
        if ((i & WorldMap.BOX) != 0 && !hidden("Mystery Box")) l.add(new ItemStack(ModContent.MYSTERY_BOX.get()));
        if ((i & WorldMap.SOURCE) != 0 && shows(p, "Source blocks", t -> t.sort() == WorldMap.SOURCE_BLOCK)) l.add(new ItemStack(Items.STONE_PICKAXE));
        return l;
    }

    private void places(GuiGraphics g, Data d, Cell over, long left) {
        record Spot(int place, float x, float y, float top, float bottom, boolean here, boolean fresh, boolean marked) {}
        List<Spot> spots = new ArrayList<>();
        for (int i = 0; i < d.places().size(); i++) {
            // Its middle: the middle of its cells, but an outlying lobe does not count.
            double x0 = 1e9, x1 = -1e9, z0 = 1e9, z1 = -1e9;
            boolean here = false, fresh = false, marked = false;
            for (Cell c : d.cells()) {
                if (c.place() != i) continue;
                marked |= c.marked();
                if (c.kind() == WorldMap.ANNEX) continue;
                x0 = Math.min(x0, c.cx());
                x1 = Math.max(x1, c.cx());
                z0 = Math.min(z0, c.cz());
                z1 = Math.max(z1, c.cz());
                here |= on(c, storey);
                fresh |= MapClient.fresh(c) && !hidden("New");
            }
            if (x0 > x1) continue;
            float ya = sy(x0, z0), yb = sy(x1, z1);
            spots.add(new Spot(i, sx((x0 + x1) / 2, (z0 + z1) / 2), sy((x0 + x1) / 2, (z0 + z1) / 2), Math.min(ya, yb) - zoom * 0.36F - 6 * small(), Math.max(ya, yb) + zoom * 0.36F, here, fresh, marked));
        }
        // What matters most gets its name down first.
        spots.sort(java.util.Comparator.comparingInt(s -> s.marked() ? 0 : over != null && over.place() == s.place() ? 1 : !s.here() ? 5 : s.fresh() ? 2 : 3));
        for (Spot s : spots) {
            if (!s.here() || s.x() < -80 || s.x() > width + 80) continue;
            List<ItemStack> l = shown(d.places().get(s.place()));
            float size = Mth.clamp(zoom * 0.3F, 7, 20);
            if (l.size() == 1) item(g, l.get(0), s.x(), s.y(), size * 1.3F);
            else for (int i = 0; i < l.size(); i++) {
                int rows = (l.size() + 1) / 2, row = i / 2, in = row == rows - 1 && l.size() % 2 == 1 ? 1 : 2;
                item(g, l.get(i), s.x() + (in == 1 ? 0 : (i % 2 - 0.5F) * size), s.y() + (row - (rows - 1) / 2F) * size, size);
            }
        }
        for (Spot s : spots) {
            boolean hover = over != null && over.place() == s.place();
            if (zoom < 24 && !s.marked() && !hover && !s.fresh()) continue;
            String name = d.places().get(s.place()).name();
            int colour = s.marked() ? 0xFFFF6A5A : s.fresh() ? 0xFFFFE07A : s.here() ? 0xFFF0E8D8 : 0xFF77757A;
            List<String> lines = new ArrayList<>(wrap(name, Math.max(46, zoom * 1.1F)));
            if (s.marked() && left >= 0) lines.add(MapClient.clock(left));
            label(g, lines, s.x(), s.bottom(), colour, s.marked());
        }
        for (Spot s : spots) if (s.fresh() && !s.marked()) label(g, List.of("NEW"), s.x(), s.top(), 0xFFFFE07A, false);
        for (Cell c : d.cells()) {
            if (c.gate() < 0 || !on(c, storey) || zoom < 34 || hidden("Gates")) continue;
            label(g, wrap(ZoneBanner.zoneName(c.gateZone()), 60), sx(c.cx() + Grid.DX[c.gate()] * 0.75, c.cz() + Grid.DZ[c.gate()] * 0.75), sy(c.cx() + Grid.DX[c.gate()] * 0.75, c.cz() + Grid.DZ[c.gate()] * 0.75) - 4, 0xFFB9B4C8, false);
        }
        // A marked piece of road has no name to carry the clock.
        for (Cell c : d.cells()) if (c.marked() && c.place() < 0) label(g, List.of(MapClient.clock(left)), sx(c.cx(), c.cz()), sy(c.cx(), c.cz()) - 3, 0xFFFFD0C8, true);
    }

    private void players(GuiGraphics g, Data d) {
        var me = minecraft.player;
        for (WorldMap.Mate m : MapClient.mates) {
            if (me != null && m.id().equals(me.getUUID())) continue;
            float x = sx(gridX(m.x()), gridZ(m.z())), y = sy(gridX(m.x()), gridZ(m.z()));
            PlayerInfo info = minecraft.getConnection() == null ? null : minecraft.getConnection().getPlayerInfo(m.id());
            g.pose().pushPose();
            g.pose().translate(0, 0, 250);
            int px = Math.round(x) - 4, py = Math.round(y) - 4;
            g.fill(px - 1, py - 1, px + 9, py + 9, m.down() ? 0xFFFF3020 : 0xFFFFFFFF);
            if (info != null) PlayerFaceRenderer.draw(g, info.getSkinLocation(), px, py, 8);
            g.pose().popPose();
            text(g, m.down() ? m.name() + " is down!" : m.name(), x, y + 6, m.down() ? 0xFFFF6A5A : 0xFFFFFFFF);
        }
        if (me == null) return;
        // You (0.105.0): a light spreading out the way you look, and in front of a round body one long, white-tipped
        // point. Nothing behind has a corner, so there is only one end it could be facing.
        float x = sx(gridX(me.getX()), gridZ(me.getZ())), y = sy(gridX(me.getX()), gridZ(me.getZ()));
        g.pose().pushPose();
        g.pose().translate(x, y, 260);
        g.pose().mulPose(new Quaternionf().rotationZ((float) Math.toRadians(me.getYRot() + 180 - turn() * 90)));
        g.flush();
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        com.mojang.blaze3d.systems.RenderSystem.disableCull();
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
        org.joml.Matrix4f m = g.pose().last().pose();
        fan(m, 0, 0, 34, -28, 28, 0xB040E0FF, 0x0040E0FF);
        for (int pass = 0; pass < 2; pass++) {
            float o = pass == 0 ? 1.4F : 0;
            int c = pass == 0 ? 0xFF001018 : 0xFF28C8F0, tip = pass == 0 ? c : 0xFFFFFFFF;
            fan(m, 0, 0, 4.2F + o, 0, 360, c, c);
            var b = com.mojang.blaze3d.vertex.Tesselator.getInstance().getBuilder();
            b.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.TRIANGLES, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
            b.vertex(m, 0, -13 - o * 1.8F, 0).color(tip).endVertex();
            b.vertex(m, -3.9F - o, -1.5F, 0).color(c).endVertex();
            b.vertex(m, 3.9F + o, -1.5F, 0).color(c).endVertex();
            com.mojang.blaze3d.vertex.Tesselator.getInstance().end();
        }
        com.mojang.blaze3d.systems.RenderSystem.enableCull();
        g.pose().popPose();
    }

    /** A compass under the buttons (0.176.0): the four letters where those ways lie on the map, north in red. */
    private void compass(GuiGraphics g, int cx, int cy) {
        g.fill(cx - 15, cy - 15, cx + 16, cy + 16, 0xC0101118);
        g.renderOutline(cx - 15, cy - 15, 31, 31, 0xFF3A3A48);
        g.fill(cx - 9, cy, cx + 10, cy + 1, 0xFF3A3A48);
        g.fill(cx, cy - 9, cx + 1, cy + 10, 0xFF3A3A48);
        String[] names = {"N", "E", "S", "W"};
        for (int s = 0; s < 4; s++) {
            int u = (int) Math.round(across(Grid.DX[s], Grid.DZ[s]) * 10), v = (int) Math.round(downward(Grid.DX[s], Grid.DZ[s]) * 10);
            g.drawCenteredString(font, names[s], cx + u + 1, cy + v - 3, s == 0 ? 0xFFFF5A48 : 0xFFB9B4C8);
        }
    }

    /** Your own marks (0.126.0): a teal pin, a diamond on a short stem, fainter on other storeys. */
    private void marks(GuiGraphics g, long ms) {
        for (MapClient.Mark k : MapClient.marks) {
            float a = k.level() == storey ? 1F : 0.35F, x = sx(k.gx(), k.gz()), y = sy(k.gx(), k.gz());
            g.pose().pushPose();
            g.pose().translate(x, y, 240);
            g.fill(-1, -6, 1, 0, argb(a, 0x0A1A1C));
            g.pose().translate(0, -9, 0);
            g.pose().mulPose(new Quaternionf().rotationZ((float) Math.toRadians(45)));
            g.fill(-4, -4, 4, 4, argb(a, 0x0A1A1C));
            g.fill(-3, -3, 3, 3, argb(a, 0x3FD8C8));
            g.fill(-1, -1, 1, 1, argb(a, 0xE8FFFA));
            g.pose().popPose();
        }
    }

    /**
     * Pings everyone can see (0.126.0): rings spreading out from the spot again and again, a bright middle and the
     * name of who pinged; they fade over their last seconds and are gone after {@link MapClient#PING_MS}.
     */
    private void pings(GuiGraphics g, long ms) {
        MapClient.pings.removeIf(p -> ms - p.born() > MapClient.PING_MS);
        if (MapClient.pings.isEmpty()) return;
        g.flush();
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        com.mojang.blaze3d.systems.RenderSystem.disableCull();
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
        for (MapClient.Ping p : MapClient.pings) {
            long age = ms - p.born();
            float fade = Math.min(1F, (MapClient.PING_MS - age) / 2500F) * (p.level() == storey ? 1F : 0.4F);
            float x = sx(p.gx(), p.gz()), y = sy(p.gx(), p.gz());
            g.pose().pushPose();
            g.pose().translate(x, y, 270);
            org.joml.Matrix4f m = g.pose().last().pose();
            for (int i = 0; i < 2; i++) {
                float t = ((age + i * 600) % 1200) / 1200F;
                ring(m, 3 + t * 16, 1.6F, argb(fade * (1 - t), 0xFFC040));
            }
            fan(m, 0, 0, 4.2F, 0, 360, argb(fade, 0x201004), argb(fade, 0x201004));
            fan(m, 0, 0, 3F, 0, 360, argb(fade, 0xFFF0C0), argb(fade, 0xFFB030));
            g.pose().popPose();
        }
        com.mojang.blaze3d.systems.RenderSystem.enableCull();
        for (MapClient.Ping p : MapClient.pings) {
            float fade = Math.min(1F, (MapClient.PING_MS - (ms - p.born())) / 2500F);
            if (fade > 0.1F) text(g, p.name(), sx(p.gx(), p.gz()), sy(p.gx(), p.gz()) + 6, argb(Math.max(0.3F, fade), 0xFFD890));
        }
    }

    /** A thin ring round 0, 0. */
    private static void ring(org.joml.Matrix4f m, float r, float w, int argb) {
        var b = com.mojang.blaze3d.vertex.Tesselator.getInstance().getBuilder();
        b.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.TRIANGLE_STRIP, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i <= 32; i++) {
            double k = Math.PI * 2 * i / 32;
            float c = (float) Math.cos(k), sn = (float) Math.sin(k);
            b.vertex(m, c * (r + w), sn * (r + w), 0).color(argb).endVertex();
            b.vertex(m, c * r, sn * r, 0).color(argb).endVertex();
        }
        com.mojang.blaze3d.vertex.Tesselator.getInstance().end();
    }

    /** A slice of a disc, from one bearing to another (degrees, 0 up), one colour in the middle and one at the rim. */
    private static void fan(org.joml.Matrix4f m, float x, float y, float r, float from, float to, int in, int out) {
        var b = com.mojang.blaze3d.vertex.Tesselator.getInstance().getBuilder();
        b.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.TRIANGLE_FAN, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
        b.vertex(m, x, y, 0).color(in).endVertex();
        for (int i = 0; i <= 24; i++) {
            double k = Math.toRadians(from + (to - from) * i / 24);
            b.vertex(m, x + (float) Math.sin(k) * r, y - (float) Math.cos(k) * r, 0).color(out).endVertex();
        }
        com.mojang.blaze3d.vertex.Tesselator.getInstance().end();
    }

    private void frame(GuiGraphics g, Data d, long left, float pulse) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        if (!news) compass(g, right() - 34, 112);
        boolean onIt = left >= 0 && MapClient.onMarked();
        if (left >= 0) {
            String s = onIt ? "The Coil is coming for the ground you stand on: " + MapClient.clock(left) : "The Coil strikes the red ground in " + MapClient.clock(left);
            int w = font.width(s);
            int cx = Math.max((int) mid(), LEGEND + w / 2 + 8);
            g.fill(cx - w / 2 - 6, 5, cx + w / 2 + 6, 20, argb(0.85F, mix(0x3A0806, 0x8A140C, pulse)));
            g.drawCenteredString(font, s, cx, 9, 0xFFFFE8E0);
        }
        int x = 6, y = height - 8 - d.zones().size() * 11, zw = 0, zonesTop = y - 5;
        for (WorldMap.Zone z : d.zones()) zw = Math.max(zw, font.width(z.name()));
        g.fill(0, y - 5, zw + 24, height, 0xD0101118);
        for (WorldMap.Zone z : d.zones()) {
            g.fill(x - 1, y - 1, x + 9, y + 9, 0xFF000000 | z.edge());
            g.fill(x + 1, y + 1, x + 7, y + 7, 0xFF000000 | z.rgb());
            g.drawString(font, z.name(), x + 12, y, 0xFFD8D2C4);
            y += 11;
        }
        Component how = Component.literal("Click a place, drag, wheel to zoom, ").append(MapClient.KEY.getTranslatedKeyMessage()).append(" to close").withStyle(ChatFormatting.GRAY);
        Component how2 = Component.literal("Right-click: ping everyone   Shift + right-click: your own mark").withStyle(ChatFormatting.GRAY);
        if (chosen == null) {
            int hw = Math.max(font.width(how), font.width(how2));
            // On a narrow screen the hints would run into the zone list: then they sit over it instead.
            int bottom = width - 74 - hw < zw + 24 ? zonesTop : height;
            g.fill(width - 74 - hw, bottom - 39, width - 64, bottom, 0xD0101118);
            g.drawString(font, how2, width - 68 - font.width(how2), bottom - 30, 0xFF8A8890);
            g.drawString(font, how, width - 68 - font.width(how), bottom - 19, 0xFF8A8890);
        }
        if (highest > lowest) {
            String s = storey == 0 ? "Home's height" : storey > 0 ? storey + " up" : -storey + " down";
            g.drawString(font, s, right() - 30 - font.width(s), height - 51, 0xFFD8D2C4);
        }
        g.pose().popPose();
    }

    private void tooltip(GuiGraphics g, Data d, Cell c, long left, int mx, int my) {
        List<FormattedCharSequence> out = new ArrayList<>();
        WorldMap.Zone z = d.zones().get(c.zone());
        Place p = c.place() < 0 ? null : d.places().get(c.place());
        add(out, p == null ? c.up() >= 0 ? "A stairway" : "Road" : p.name(), 0xFFE9B0);
        add(out, z.name(), z.rgb());
        if (c.marked()) add(out, "The Coil will swallow this in " + MapClient.clock(left) + "!", 0xFF6A5A);
        if (MapClient.fresh(c)) add(out, "New: nobody has been there yet.", 0xFFD84A);
        if (p != null) for (String s : p.lines()) add(out, s, 0xC8C4BC);
        if (c.gate() >= 0) add(out, "A locked gate to " + c.gateZone() + ". A key opens it.", 0xB9B4C8);
        g.pose().pushPose();
        g.pose().translate(0, 0, 100);
        g.renderTooltip(font, out, mx, my);
        g.pose().popPose();
    }

    private void add(List<FormattedCharSequence> out, String s, int rgb) {
        out.addAll(font.split(Component.literal(s).withStyle(st -> st.withColor(rgb)), 210));
    }
}
