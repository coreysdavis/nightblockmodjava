package dev.nightblock;

import dev.nightblock.Notices.Notice;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Client only (0.93.0): draws what Notices sends. Cards slide in at the right, two at most (0.175.0: was three), a few more wait their turn;
 * a line over the hotbar answers what the player just did; and under the night bar stands whatever is dangerous for as
 * long as it is: the Coil's countdown, and every friend who is down.
 */
public final class NoticeHud {
    private NoticeHud() {}

    private static final int WIDTH = 158, SHOWN = 2, WAITING = 4, SLIDE = 6, KEPT = 60;

    private static final class Card {
        Notice n;
        int age, times = 1;

        Card(Notice n) {
            this.n = n;
        }

        /** 0.182.0: only the title is read off a card now, so it need not stay up as long. */
        int life() {
            int l = 70 + (int) (n.title().getString().length() * 1.5F);
            return Math.min(l, 130);
        }
    }

    private static final List<Card> up = new ArrayList<>(), waiting = new ArrayList<>();
    /** The news so far, newest first, for the list on the map. */
    static final List<Notice> log = new ArrayList<>();
    private static Notice line;
    private static int lineLeft;

    static void init() {
        MinecraftForge.EVENT_BUS.register(NoticeHud.class);
    }

    public static String debugState() {
        StringBuilder s = new StringBuilder("cards=[");
        for (Card c : up) s.append(c.n.title().getString()).append(c.times > 1 ? " x" + c.times : "").append(" | ").append(c.n.line().getString()).append("; ");
        return s + "] waiting=" + waiting.size() + " log=" + log.size() + " line=" + (lineLeft > 0 ? "\"" + line.title().getString() + "\"" : "none") + " dangers=" + dangers();
    }

    static void receive(Notice n) {
        if (n.kind() == Notices.LINE) {
            line = n;
            lineLeft = Mth.clamp(40 + n.title().getString().length(), 50, 140);
            return;
        }
        log.add(0, n);
        while (log.size() > KEPT) log.remove(log.size() - 1);
        if (n.kind() == Notices.LOG) return;
        for (List<Card> l : List.of(up, waiting)) for (Card c : l) if (c.n.title().equals(n.title()) && c.n.kind() == n.kind()) {
            // The same again (or the same news with a new line): a count on the one that is there, saying the newest.
            c.times++;
            c.n = n;
            c.age = Math.min(c.age, SLIDE);
            return;
        }
        if (n.kind() == Notices.DANGER) waiting.add(0, new Card(n));
        else waiting.add(new Card(n));
        // Too much at once: the oldest plain news is left to the list on the map.
        for (int i = 0; waiting.size() > WAITING && i < waiting.size(); i++) if (waiting.get(i).n.kind() != Notices.DANGER) {
            waiting.remove(i);
            break;
        }
    }

    /** What the game itself would put in chat: who came and went, a pet's death, advancements. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onChat(ClientChatReceivedEvent.System e) {
        if (NbConfig.settings.newsInChat || e.isOverlay() || !(e.getMessage().getContents() instanceof TranslatableContents t)) return;
        String key = t.getKey();
        ItemStack icon;
        byte kind = Notices.CARD;
        int rgb = 0xFFE066;
        if (key.startsWith("multiplayer.player.")) {
            String who = t.getArgs().length > 0 ? t.getArgs()[0] instanceof Component c ? c.getString() : String.valueOf(t.getArgs()[0]) : "";
            icon = Notices.head(who);
        } else if (key.startsWith("death.")) {
            icon = new ItemStack(Items.BONE);
            rgb = 0xFF6A5A;
        } else if (key.startsWith("chat.type.advancement.")) {
            // Whoever earned it has the game's own pop-up.
            icon = new ItemStack(Items.EXPERIENCE_BOTTLE);
            kind = Notices.LOG;
        } else return;
        receive(new Notice(kind, icon, e.getMessage().copy().withStyle(ChatFormatting.RESET), Component.empty(), Component.empty(), rgb, false));
        e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut e) {
        up.clear();
        waiting.clear();
        log.clear();
        lineLeft = 0;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.isPaused() || mc.player == null) return;
        if (lineLeft > 0) lineLeft--;
        // They wait while the player is busy in a screen, and through the look back after a run.
        if (PostRunClient.active || mc.screen != null && !(mc.screen instanceof ChatScreen)) return;
        for (Card c : up) c.age++;
        up.removeIf(c -> c.age >= (waiting.isEmpty() ? c.life() : Math.min(c.life(), 60)));
        // Something urgent does not wait: the oldest plain news makes room for it.
        if (up.size() >= SHOWN && !waiting.isEmpty() && waiting.get(0).n.kind() == Notices.DANGER)
            for (Card c : up) if (c.n.kind() != Notices.DANGER) {
                up.remove(c);
                break;
            }
        while (up.size() < SHOWN && !waiting.isEmpty()) {
            Card c = waiting.remove(0);
            up.add(c);
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_IN, c.n.kind() == Notices.DANGER ? 0.7F : 1.1F, 0.5F));
        }
    }

    // ---------------------------------------------------------------- drawing

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || mc.options.renderDebug || PostRunClient.active || mc.screen instanceof MapScreen) return;
        GuiGraphics g = e.getGuiGraphics();
        dangers(g, mc);
        cards(g, mc, mc.isPaused() ? 0 : e.getPartialTick());
        if (!(mc.screen instanceof AbstractContainerScreen)) line(g, mc, g.guiHeight() - 74);
    }

    /** In a shop's or a machine's window the answer stands over the window. */
    @SubscribeEvent
    public static void onScreen(ScreenEvent.Render.Post e) {
        if (e.getScreen() instanceof AbstractContainerScreen) line(e.getGuiGraphics(), Minecraft.getInstance(), 14);
    }

    private static final net.minecraft.resources.ResourceLocation[] SYMBOLS = new net.minecraft.resources.ResourceLocation[Notices.TYPES.length];

    static {
        for (int i = 0; i < SYMBOLS.length; i++) SYMBOLS[i] = new net.minecraft.resources.ResourceLocation(Nightblock.MODID, "textures/gui/news/" + Notices.TYPES[i] + ".png");
    }

    /** 0.182.0: the symbol of a kind of news, 16 by 16. */
    static void symbol(GuiGraphics g, byte type, int x, int y) {
        int t = type >= 0 && type < SYMBOLS.length ? type : 0;
        g.blit(SYMBOLS[t], x, y, 0, 0, 16, 16, 16, 16);
    }

    /** The picture of a piece of news: an item, or a player's face. */
    static void icon(GuiGraphics g, ItemStack st, int x, int y) {
        Minecraft mc = Minecraft.getInstance();
        if (st.is(Items.PLAYER_HEAD) && st.hasTag() && st.getTag().contains(Notices.FACE) && mc.getConnection() != null) {
            PlayerInfo info = mc.getConnection().getPlayerInfo(st.getTag().getString(Notices.FACE));
            if (info != null) {
                PlayerFaceRenderer.draw(g, info.getSkinLocation(), x + 1, y + 1, 14);
                return;
            }
        }
        g.renderItem(st, x, y);
    }

    static float small() {
        double k = Minecraft.getInstance().getWindow().getGuiScale();
        return (float) (Math.max(1, Math.round(k * 0.75)) / k);
    }

    private static void line(GuiGraphics g, Minecraft mc, int bottom) {
        if (lineLeft <= 0 || line == null) return;
        List<FormattedCharSequence> l = mc.font.split(line.title(), Math.min(300, g.guiWidth() - 40));
        int w = 0;
        for (FormattedCharSequence s : l) w = Math.max(w, mc.font.width(s));
        int x = g.guiWidth() / 2, y = Math.max(5, bottom - l.size() * 10);
        g.pose().pushPose();
        g.pose().translate(0, 0, 450);
        g.fill(x - w / 2 - 5, y - 3, x + w / 2 + 5, y + l.size() * 10 + 1, 0xC8101118);
        for (FormattedCharSequence s : l) {
            g.drawString(mc.font, s, x - mc.font.width(s) / 2, y, 0xFF000000 | line.rgb(), true);
            y += 10;
        }
        g.pose().popPose();
    }

    private static void cards(GuiGraphics g, Minecraft mc, float partial) {
        Font font = mc.font;
        float k = small();
        // Under the potion icons, over the ammunition count.
        int y = Mth.clamp((int) (g.guiHeight() * 0.22F), 52, 80);
        // 0.182.0: a card is the news's symbol and its title; what it says in full is in the list on the map, which a small
        // key at the corner points to.
        Component key = Component.literal("[").append(MapClient.KEY.getTranslatedKeyMessage()).append("]");
        for (Card c : up) {
            Notice n = c.n;
            Component title = c.times > 1 ? n.title().copy().append(" x" + c.times) : n.title();
            List<FormattedCharSequence> head = font.split(title, WIDTH - 32);
            List<FormattedCharSequence> body = List.of();
            int h = Math.max(22, 6 + head.size() * 10 + 6);
            float in = Mth.clamp((c.age + partial) / SLIDE, 0, 1), out = Mth.clamp((c.life() - c.age - partial) / SLIDE, 0, 1), t = Math.min(in, out);
            t = t * t * (3 - 2 * t);
            int x = g.guiWidth() - (int) ((WIDTH + 4) * t);
            g.fill(x, y, x + WIDTH, y + h, 0xD0101118);
            g.fill(x, y, x + 2, y + h, 0xFF000000 | n.rgb());
            symbol(g, n.type(), x + 7, y + (h - 16) / 2);
            g.pose().pushPose();
            g.pose().translate(x + WIDTH - 3 - font.width(key) * k, y + h - 8 * k - 2, 0);
            g.pose().scale(k, k, 1);
            g.drawString(font, key, 0, 0, n.placed() ? 0xFFE8C860 : 0xFF6A6870, false);
            g.pose().popPose();
            int ty = y + 6;
            for (FormattedCharSequence s : head) {
                g.drawString(font, s, x + 28, ty, 0xFF000000 | n.rgb(), true);
                ty += 10;
            }
            g.pose().pushPose();
            g.pose().translate(x + 28, ty, 0);
            g.pose().scale(k, k, 1);
            for (int i = 0; i < body.size(); i++) g.drawString(font, body.get(i), 0, i * 10, 0xFFE4DFD4, true);
            g.pose().popPose();
            y += h + 3;
        }
    }

    private record Danger(ItemStack icon, String text, boolean now) {}

    private static List<Danger> dangers() {
        List<Danger> l = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return l;
        long left = MapClient.coilLeft();
        if (left >= 0) {
            boolean here = MapClient.onMarked();
            l.add(new Danger(new ItemStack(Items.ENDER_EYE), here ? "GET OFF! The Coil will swallow this ground: " + MapClient.clock(left)
                    : left == 0 ? "The Coil is swallowing " + MapClient.markedNames() + "!" : "The Coil will swallow " + MapClient.markedNames() + ": " + MapClient.clock(left), here));
        }
        for (WorldMap.Mate m : MapClient.mates) if (m.down() && !m.id().equals(mc.player.getUUID()))
            l.add(new Danger(Notices.head(m.name()), m.name() + " is down! Hold F at their marker", false));
        return l;
    }

    private static void dangers(GuiGraphics g, Minecraft mc) {
        int y = 22;
        float pulse = 0.5F + 0.5F * Mth.sin(net.minecraft.Util.getMillis() / 180F);
        for (Danger d : dangers()) {
            int w = mc.font.width(d.text()) + 20, x = (g.guiWidth() - w) / 2;
            int red = (int) (d.now() ? 0x70 + 0x80 * pulse : 0x48);
            g.fill(x - 4, y, x + w + 4, y + 15, 0xD8000000 | red << 16 | 0x0806);
            g.pose().pushPose();
            g.pose().translate(x, y + 1.5F, 0);
            g.pose().scale(0.75F, 0.75F, 1);
            icon(g, d.icon(), 0, 0);
            g.pose().popPose();
            g.drawString(mc.font, d.text(), x + 18, y + 4, d.now() ? 0xFFFFFFFF : 0xFFFFC8BC, true);
            y += 17;
        }
    }
}
