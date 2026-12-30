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

    /**
     * 0.183.0: the kind of news, which picks the symbol a card shows (textures/gui/news/<name>.png, tools/make_news_icons.py).
     * A card shows only its symbol and title; the words are in the list of news on the map.
     */
    static final byte NEWS = 0, PLACE = 1, THREAT = 2, GUARDIAN = 3, TEAM = 4, LOOT = 5, GEAR = 6, COIL = 7, BLOCK = 8, REWARD = 9, TIP = 10, CURSE = 11;
    static final String[] TYPES = {"news", "place", "danger", "guardian", "team", "loot", "gear", "coil", "block", "reward", "tip", "curse"};
    /** No place: the news is not about anywhere in particular. */
    static final long NOWHERE = Long.MIN_VALUE;

    /** type: one of NEWS..CURSE. where: a BlockPos as a long, the place it is about (the map offers a mark there), or NOWHERE. */
    record Notice(byte kind, ItemStack icon, Component title, Component line, Component full, int rgb, boolean onMap, byte type, long where) {
        Notice(byte kind, ItemStack icon, Component title, Component line, Component full, int rgb, boolean onMap) {
            this(kind, icon, title, line, full, rgb, onMap, guess(icon, kind), NOWHERE);
        }

        /** It jumps the queue, and rings a little deeper. */
        Notice danger() {
            return new Notice(DANGER, icon, title, line, full, rgb, onMap, type, where);
        }

        /** Says which key opens the map. */
        Notice map() {
            return new Notice(kind, icon, title, line, full, rgb, true, type, where);
        }

        /** Not on the screen: only in the list on the map. */
        Notice logOnly() {
            return new Notice(LOG, icon, title, line, full, rgb, onMap, type, where);
        }

        /** Of this kind, whatever its picture suggests. */
        Notice type(byte t) {
            return new Notice(kind, icon, title, line, full, rgb, onMap, t, where);
        }

        /** About this place: the list on the map offers to mark it. */
        Notice at(net.minecraft.core.BlockPos pos) {
            return new Notice(kind, icon, title, line, full, rgb, onMap, type, pos == null ? NOWHERE : pos.asLong());
        }

        boolean placed() {
            return where != NOWHERE;
        }

        void write(FriendlyByteBuf b) {
            b.writeByte(kind);
            b.writeItem(icon);
            b.writeComponent(title);
            b.writeComponent(line);
            b.writeComponent(full);
            b.writeInt(rgb);
            b.writeBoolean(onMap);
            b.writeByte(type);
            b.writeLong(where);
        }

        static Notice read(FriendlyByteBuf b) {
            return new Notice(b.readByte(), b.readItem(), b.readComponent(), b.readComponent(), b.readComponent(), b.readInt(), b.readBoolean(),
                    b.readByte(), b.readLong());
        }

        /** The longest wording there is of it. */
        Component whole() {
            if (!full.getString().isEmpty()) return full;
            if (line.getString().isEmpty()) return title;
            return title.copy().append(title.getString().endsWith("!") ? " " : ". ").append(line);
        }
    }

    /** The kind of news its picture suggests, for a card that does not say. */
    static byte guess(ItemStack icon, byte kind) {
        net.minecraft.world.item.Item i = icon.getItem();
        if (icon.isEmpty()) return NEWS;
        if (i == Items.PLAYER_HEAD) return TEAM;
        if (i == Items.ENDER_EYE || i == Items.ECHO_SHARD || i == Offering.ITEM.get()) return COIL;
        if (i == Items.NETHER_STAR) return REWARD;
        if (i == Items.GRASS_BLOCK) return BLOCK;
        if (i == Items.BOOK) return TIP;
        if (i == Tarot.ITEM.get()) return CURSE;
        if (i == Items.CHEST || i == ModContent.MYSTERY_BOX.get().asItem() || i == ModContent.AMMO_CACHE.get().asItem()) return LOOT;
        if (i == Items.CANDLE || i == Items.FILLED_MAP || i == Items.STONE_BRICKS || i == Items.IRON_DOOR || i == ModContent.OLD_KEY.get() || i == Items.EMERALD) return PLACE;
        if (i == Items.SKELETON_SKULL || i == Items.WITHER_SKELETON_SKULL || i == Items.ZOMBIE_HEAD || i instanceof net.minecraft.world.item.SpawnEggItem) return THREAT;
        if (i == Items.ANVIL || i == Items.SHIELD) return GEAR;
        return kind == DANGER ? THREAT : NEWS;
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
