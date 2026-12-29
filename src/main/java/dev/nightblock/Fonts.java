package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

/**
 * The mod's three typefaces, defined in assets/nightblock/font:
 * <ul>
 * <li>title: Manuskript Gothisch (blackletter), for a few large words that matter: the night titles, Game Over, a
 * power-up's name, the name of a zone when you walk into it;</li>
 * <li>heading: Cinzel (Roman capitals), for the name of a structure when you step into it;</li>
 * <li>body: Imperator (book serif), for the line under a title.</li>
 * </ul>
 * Small text (chat, hints, counters) stays in the game's own pixel font. Characters a typeface lacks fall back to the
 * game's font. With fancyFonts off, everything is the game's font again, and titles go back to bold capitals.
 * The font travels inside the text itself, so the server's setting decides for titles and the player's own for
 * the place banner.
 */
public final class Fonts {
    private Fonts() {}

    public static final ResourceLocation TITLE = new ResourceLocation(Nightblock.MODID, "title");
    public static final ResourceLocation HEADING = new ResourceLocation(Nightblock.MODID, "heading");
    public static final ResourceLocation BODY = new ResourceLocation(Nightblock.MODID, "body");
    /** Little pictures for text (0.175.0): \uE100 is an emerald. */
    public static final ResourceLocation ICONS = new ResourceLocation(Nightblock.MODID, "icons");

    /** An emerald, in its own colours, to sit in a line of text. */
    static MutableComponent emerald() {
        return net.minecraft.network.chat.Component.literal("\uE100").withStyle(Style.EMPTY.withFont(ICONS).withColor(ChatFormatting.WHITE));
    }

    static boolean on() {
        return NbConfig.settings.fancyFonts;
    }

    /** A big title: "Night 1" in blackletter, or NIGHT 1 in bold capitals when fancy fonts are off. */
    static MutableComponent title(String text, ChatFormatting colour) {
        if (!on()) return Component.literal(text.toUpperCase()).withStyle(colour, ChatFormatting.BOLD);
        return Component.literal(text).withStyle(st -> st.withFont(TITLE).withColor(colour));
    }

    /** The line under a title, in the body face. */
    static MutableComponent body(String text, ChatFormatting colour) {
        MutableComponent c = Component.literal(text).withStyle(colour);
        return on() ? c.withStyle(st -> st.withFont(BODY)) : c;
    }

    /** The style for a face, or the plain style when fancy fonts are off. */
    static Style style(ResourceLocation font) {
        return on() ? Style.EMPTY.withFont(font) : Style.EMPTY;
    }
}
