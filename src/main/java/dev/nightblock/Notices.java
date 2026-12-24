package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/**
 * What the game tells the players, kept out of the chat box (0.93.0); NoticeHud draws it. Chat is for people talking, and
 * for the answers to typed commands. Everything else is one of:
 *
 *  - a line over the hotbar, to one player: the answer to what they just did ("That costs 5 emeralds");
 *  - a card at the right of the screen, a picture, a title and a few words: news;
 *  - only in the list of news on the map, for what the screen shows some other way.
 *
 * A card can carry a longer wording as well, which the list on the map gives in full.
 */
final class Notices {
    private Notices() {}

    static final String FACE = "NightblockFace";
    static final byte LINE = 0, CARD = 1, DANGER = 2, LOG = 3;

    record Notice(byte kind, ItemStack icon, Component title, Component line, Component full, int rgb, boolean onMap) {
        /** It jumps the queue, and rings a little deeper. */
        Notice danger() {
            return new Notice(DANGER, icon, title, line, full, rgb, onMap);
        }

        /** Says which key opens the map. */
        Notice map() {
            return new Notice(kind, icon, title, line, full, rgb, true);
        }

        /** Not on the screen: only in the list on the map. */
        Notice logOnly() {
            return new Notice(LOG, icon, title, line, full, rgb, onMap);
        }

        void write(FriendlyByteBuf b) {
            b.writeByte(kind);
            b.writeItem(icon);
            b.writeComponent(title);
            b.writeComponent(line);
            b.writeComponent(full);
            b.writeInt(rgb);
            b.writeBoolean(onMap);
        }

        static Notice read(FriendlyByteBuf b) {
            return new Notice(b.readByte(), b.readItem(), b.readComponent(), b.readComponent(), b.readComponent(), b.readInt(), b.readBoolean());
        }

        /** The longest wording there is of it. */
        Component whole() {
            if (!full.getString().isEmpty()) return full;
            if (line.getString().isEmpty()) return title;
            return title.copy().append(title.getString().endsWith("!") ? " " : ". ").append(line);
        }
    }

    private static int rgb(ChatFormatting c) {
        return c.getColor() == null ? 0xFFFFFF : c.getColor();
    }

    static Notice line(Component text, ChatFormatting colour) {
        return new Notice(LINE, ItemStack.EMPTY, text, Component.empty(), Component.empty(), rgb(colour), false);
    }

    static Notice card(ItemLike icon, ChatFormatting colour, String title, String line, String full) {
        return card(new ItemStack(icon), colour, title, Component.literal(line), Component.literal(full));
    }

    static Notice card(ItemStack icon, ChatFormatting colour, String title, Component line, Component full) {
        return new Notice(CARD, icon, Component.literal(title), line, full, rgb(colour), false);
    }

    /** A card with a player's own face on it. */
    static Notice about(ServerPlayer p, ChatFormatting colour, String title, String line, String full) {
        return card(head(p.getGameProfile().getName()), colour, title, Component.literal(line), Component.literal(full));
    }

    /**
     * Stands for a player's face: NoticeHud draws it from the skin the game already has. Not a SkullOwner, which would
     * have the game ask Mojang for the skin again for every new stack.
     */
    static ItemStack head(String name) {
        ItemStack st = new ItemStack(Items.PLAYER_HEAD);
        st.getOrCreateTag().putString(FACE, name);
        return st;
    }

    static void to(ServerPlayer p, Notice n) {
        if (NbConfig.settings.newsInChat) p.sendSystemMessage(n.whole().copy().withStyle(s -> s.withColor(n.rgb())));
        else Net.sendNotice(p, n);
    }

    static void all(ServerLevel level, Notice n) {
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) to(p, n);
    }
}
