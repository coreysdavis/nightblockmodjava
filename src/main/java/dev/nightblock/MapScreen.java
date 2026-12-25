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
    /** Where the mouse was when the map opened; it points at nothing until it has moved. */
    private int mouseX = -1, mouseY = -1;
    private boolean moved;

    public MapScreen() {
        super(Component.literal("Map"));
    }

    @Override
    protected void init() {
        toMe();
        addRenderableWidget(Button.builder(Component.literal("Find me"), b -> toMe()).bounds(width - 62, height - 24, 56, 18).build());
        addRenderableWidget(Button.builder(Component.literal("News"), b -> {
            news = !news;
            scroll = 0;
        }).bounds(width - 62, 24, 56, 18).build());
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
        midX -= dx / zoom;
        midZ -= dy / zoom;
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double amount) {
        if (overNews(x, y)) {
            scroll = Mth.clamp(scroll - (int) Math.signum(amount) * 3, 0, Math.max(0, newsRows - 4));
            return true;
        }
        double gx = midX + (x - width / 2.0) / zoom, gz = midZ + (y - height / 2.0) / zoom;
        zoom = Mth.clamp(zoom * (float) Math.pow(1.18, amount), 14, 130);
        midX = gx - (x - width / 2.0) / zoom;
        midZ = gz - (y - height / 2.0) / zoom;
        return true;
    }

    private float sx(double cx) {
        return (float) (width / 2.0 + (cx - midX) * zoom);
    }

    private float sy(double cz) {
        return (float) (height / 2.0 + (cz - midZ) * zoom);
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
                for (Cell c : d.cells()) if (c.level() == lv) shape(g, d, c, 1.6F, c.marked() ? argb(1, 0xFF3020) : argb(1, mix(SKY, c.fresh() ? mix(0x8A6A18, 0xFFD84A, pulse) : 0x24232B, a)));
                for (Cell c : d.cells()) if (c.level() == lv) {
                    int rgb = d.zones().get(c.zone()).rgb();
                    if (c.kind() == WorldMap.ROAD) rgb = mix(rgb, 0x101014, 0.3F);
                    if (c.marked()) rgb = mix(rgb, 0xC01810, 0.45F + 0.45F * pulse);
                    shape(g, d, c, 0, argb(1, c.marked() ? rgb : mix(SKY, rgb, a)));
                    if (c.up() >= 0) steps(g, c, argb(1, mix(SKY, 0xF0E6C8, a)));
                }
            }
        }

        Cell over = null;
        double hx = midX + (mx - width / 2.0) / zoom, hz = midZ + (my - height / 2.0) / zoom;
        if (moved) for (Cell c : d.cells()) {
            if (Math.abs(c.cx() - hx) > 0.5 || Math.abs(c.cz() - hz) > 0.5) continue;
            if (over == null || on(c, storey) && !on(over, storey)) over = c;
        }
        gates(g, d);
        places(g, d, over, left);
        players(g, d);
        frame(g, d, left, pulse);
        super.render(g, mx, my, partial);
        if (news) news(g);
        if (over != null && !overButton(mx, my) && !overNews(mx, my)) tooltip(g, d, over, left, mx, my);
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

    /** What has happened, newest first (NoticeHud keeps it). */
    private void news(GuiGraphics g) {
        int x = newsLeft(), top = 46, bottom = height - 70, y = top + 5, row = 0;
        float k = small();
        g.pose().pushPose();
        g.pose().translate(0, 0, 320);
        g.fill(x, top, width - 6, bottom, 0xF0101118);
        if (NoticeHud.log.isEmpty()) g.drawString(font, "Nothing yet.", x + 8, y, 0xFF8A8890);
        g.enableScissor(x, top + 2, width - 6, bottom - 2);
        for (Notices.Notice n : NoticeHud.log) {
            List<FormattedCharSequence> l = font.split(n.whole(), (int) ((width - 6 - x - 30) / k));
            int from = row;
            row += l.size() + 1;
            if (row <= scroll || y >= bottom) continue;
            if (from >= scroll) NoticeHud.icon(g, n.icon(), x + 5, y - 2);
            for (int i = Math.max(0, scroll - from); i < l.size(); i++) {
                g.pose().pushPose();
                g.pose().translate(x + 26, y, 0);
                g.pose().scale(k, k, 1);
                g.drawString(font, l.get(i), 0, 0, 0xFF000000 | n.rgb());
                g.pose().popPose();
                y += Math.round(10 * k);
            }
            y += l.size() == 1 ? 12 : 6;
        }
        g.disableScissor();
        newsRows = row;
        g.pose().popPose();
    }

    /** A dot at every corner of the grid: the empty sky between things. */
    private void dots(GuiGraphics g) {
        if (zoom < 20) return;
        for (int x = (int) Math.floor(midX - width / 2.0 / zoom); x <= midX + width / 2.0 / zoom + 1; x++)
            for (int z = (int) Math.floor(midZ - height / 2.0 / zoom); z <= midZ + height / 2.0 / zoom + 1; z++) {
                int px = (int) sx(x + 0.5), py = (int) sy(z + 0.5);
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
        double ox = sx(c.cx()), oy = sy(c.cz()), k = zoom / U;
        g.fill((int) Math.round(ox + x0 * k), (int) Math.round(oy + z0 * k), (int) Math.round(ox + x1 * k), (int) Math.round(oy + z1 * k), colour);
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
        if (zoom < 24) return;
        for (Cell c : d.cells()) {
            if (c.gate() < 0 || !on(c, storey)) continue;
            float x = sx(c.cx() + Grid.DX[c.gate()] * 0.45), y = sy(c.cz() + Grid.DZ[c.gate()] * 0.45);
            item(g, new ItemStack(Items.IRON_DOOR), x, y, Mth.clamp(zoom * 0.3F, 9, 16));
        }
    }

    private List<ItemStack> icons(Place p) {
        List<ItemStack> l = new ArrayList<>();
        int i = p.icons();
        if (p.name().equals("Home")) l.add(new ItemStack(Items.GRASS_BLOCK));
        if ((i & WorldMap.NEST) != 0) l.add(new ItemStack(Items.ZOMBIE_HEAD));
        if ((i & WorldMap.VAULT) != 0) l.add(new ItemStack(Items.TRIPWIRE_HOOK));
        if ((i & WorldMap.STARS) != 0) l.add(new ItemStack(Items.NETHER_STAR));
        if ((i & WorldMap.SHOP) != 0) l.add(new ItemStack(Items.EMERALD));
        if ((i & WorldMap.GUNS) != 0) l.add(new ItemStack(Items.CROSSBOW));
        if ((i & WorldMap.MACHINES) != 0) l.add(new ItemStack(ModContent.PERK_VIGOR.get()));
        if ((i & WorldMap.BOX) != 0) l.add(new ItemStack(ModContent.MYSTERY_BOX.get()));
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
                fresh |= c.fresh();
            }
            if (x0 > x1) continue;
            spots.add(new Spot(i, sx((x0 + x1) / 2), sy((z0 + z1) / 2), sy(z0) - zoom * 0.36F - 6 * small(), sy(z1) + zoom * 0.36F, here, fresh, marked));
        }
        // What matters most gets its name down first.
        spots.sort(java.util.Comparator.comparingInt(s -> s.marked() ? 0 : over != null && over.place() == s.place() ? 1 : !s.here() ? 5 : s.fresh() ? 2 : 3));
        for (Spot s : spots) {
            if (!s.here() || s.x() < -80 || s.x() > width + 80) continue;
            List<ItemStack> l = icons(d.places().get(s.place()));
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
            if (c.gate() < 0 || !on(c, storey) || zoom < 34) continue;
            label(g, wrap(ZoneBanner.zoneName(c.gateZone()), 60), sx(c.cx() + Grid.DX[c.gate()] * 0.75), sy(c.cz() + Grid.DZ[c.gate()] * 0.75) - 4, 0xFFB9B4C8, false);
        }
        // A marked piece of road has no name to carry the clock.
        for (Cell c : d.cells()) if (c.marked() && c.place() < 0) label(g, List.of(MapClient.clock(left)), sx(c.cx()), sy(c.cz()) - 3, 0xFFFFD0C8, true);
    }

    private void players(GuiGraphics g, Data d) {
        var me = minecraft.player;
        for (WorldMap.Mate m : MapClient.mates) {
            if (me != null && m.id().equals(me.getUUID())) continue;
            float x = sx(gridX(m.x())), y = sy(gridZ(m.z()));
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
        float x = sx(gridX(me.getX())), y = sy(gridZ(me.getZ()));
        g.pose().pushPose();
        g.pose().translate(x, y, 260);
        g.pose().mulPose(new Quaternionf().rotationZ((float) Math.toRadians(me.getYRot() + 180)));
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
        boolean onIt = left >= 0 && MapClient.onMarked();
        if (left >= 0) {
            String s = onIt ? "The Coil is coming for the ground you stand on: " + MapClient.clock(left) : "The Coil strikes the red ground in " + MapClient.clock(left);
            int w = font.width(s);
            g.fill(width / 2 - w / 2 - 6, 5, width / 2 + w / 2 + 6, 20, argb(0.85F, mix(0x3A0806, 0x8A140C, pulse)));
            g.drawCenteredString(font, s, width / 2, 9, 0xFFFFE8E0);
        }
        int x = 6, y = height - 8 - d.zones().size() * 11, zw = 0;
        for (WorldMap.Zone z : d.zones()) zw = Math.max(zw, font.width(z.name()));
        g.fill(0, y - 5, zw + 24, height, 0xD0101118);
        for (WorldMap.Zone z : d.zones()) {
            g.fill(x, y, x + 8, y + 8, 0xFF000000 | z.rgb());
            g.drawString(font, z.name(), x + 12, y, 0xFFD8D2C4);
            y += 11;
        }
        boolean fresh = d.cells().stream().anyMatch(Cell::fresh);
        int ky = left >= 0 ? 28 : 8;
        int tops = (d.keys() > 0 ? 1 : 0) + (fresh ? 1 : 0);
        if (tops > 0) g.fill(0, ky - 6, 28 + Math.max(fresh ? font.width("New: nobody has been there") : 0, d.keys() > 0 ? font.width("9 keys: each opens a locked gate") : 0), ky - 2 + tops * 13, 0xD0101118);
        if (d.keys() > 0) {
            item(g, new ItemStack(Items.TRIPWIRE_HOOK), 12, ky + 4, 12);
            g.drawString(font, d.keys() == 1 ? "1 key: it opens a locked gate" : d.keys() + " keys: each opens a locked gate", 22, ky, 0xFFFFE07A);
            ky += 13;
        }
        if (fresh) {
            g.fill(6, ky, 14, ky + 8, 0xFFFFD84A);
            g.fill(8, ky + 2, 12, ky + 6, 0xFF0B0C12);
            g.drawString(font, "New: nobody has been there", 22, ky, 0xFFD8D2C4);
        }
        Component how = Component.literal("Drag to move, wheel to zoom, ").append(MapClient.KEY.getTranslatedKeyMessage()).append(" to close").withStyle(ChatFormatting.GRAY);
        g.fill(width - 74 - font.width(how), height - 28, width - 64, height, 0xD0101118);
        g.drawString(font, how, width - 68 - font.width(how), height - 19, 0xFF8A8890);
        if (highest > lowest) {
            String s = storey == 0 ? "Home's height" : storey > 0 ? storey + " up" : -storey + " down";
            g.drawString(font, s, width - 30 - font.width(s), height - 51, 0xFFD8D2C4);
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
        if (c.fresh()) add(out, "New: nobody has been there yet.", 0xFFD84A);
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
