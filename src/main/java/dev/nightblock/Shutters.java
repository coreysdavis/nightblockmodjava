package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Shops have hours (0.148.0). Most shopkeepers shut at nightfall and open when the night is won; the dead of the Cemetery
 * (and the moth) keep the other hours: from two minutes before dark until shortly after dawn, so there is always a while in
 * which they can be reached in peace. Half a minute before it shuts a keeper says so and the shutter starts down; a trade
 * under way is finished first. Medicine is sold through a slot in the shutter at any hour. Machines never shut.
 * <p>
 * The keeper carries the shutter: its state is the keeper's (Keeper.shut), and the client draws it over the booth's opening
 * (ShutterRenderer). A shop that is built or modelled in some other way gets its own style here, and with it its own look
 * when it is shut.
 */
final class Shutters {
    private Shutters() {}

    static final int OPEN = 0, SOON = 1, SHUT = 2;
    /** Those who keep the night's hours: how long before dark they open, and how long after dawn they shut (ticks). */
    private static final int DUSK = 2400, DAWN = 600;
    /** A trade still going on when it is time to shut may take this long. */
    static final int PATIENCE = 900;

    /** What comes down in front: "wood", "cloth", "gate", "roots", "steel", "boards" or "slab". */
    static String style(String look) {
        if (look.isEmpty()) return "cloth";
        return look.endsWith("_cemetery") ? "gate" : look.endsWith("_garden") ? "roots" : look.endsWith("_foundry") ? "steel" : look.endsWith("_road") ? "boards" : look.endsWith("_crypt") ? "slab" : "wood";
    }

    /** Whether a shop is open, about to shut, or shut. hours is the island's own setting: "day", "night", "always", or empty for its keeper's habit. */
    /** /nb debug hours: every shop held open, about to shut or shut (-1: as the clock says). Not saved. */
    static int forced = -1;

    static int state(ServerLevel level, String name, String look, String hours) {
        if (forced >= 0) return forced;
        NbConfig.Settings s = NbConfig.settings;
        if (!s.shopsCloseAtNight || "always".equalsIgnoreCase(hours)) return OPEN;
        if (s.shopsAlwaysOpen != null) for (String o : s.shopsAlwaysOpen) if (o != null && o.equalsIgnoreCase(name)) return OPEN;
        GameState gs = GameState.get(level.getServer());
        long day = level.getServer().overworld().getDayTime() % 24000L, start = s.nightStartTime;
        boolean night = gs.roundActive || day >= start && day < 23000 && !gs.nightCleared;
        boolean nocturnal = hours == null || hours.isEmpty() ? look.endsWith("_cemetery") || look.equals("painter_garden") : "night".equalsIgnoreCase(hours);
        if (nocturnal) {
            if (night || day >= start - DUSK) return OPEN;
            long since = day - Game.morning();
            return gs.round > 0 && since >= 0 && since < DAWN ? SOON : SHUT;
        }
        return night ? SHUT : day < start && day >= start - s.shopWarnSeconds * 20L ? SOON : OPEN;
    }

    /** What a shut shop still sells: whatever heals or cures. */
    static NbConfig.IslandDef medicine(NbConfig.IslandDef d) {
        NbConfig.IslandDef m = NbConfig.copy(d);
        m.shop.removeIf(e -> !heals(e));
        m.desc = MEDICINE_SLOT;
        return m;
    }

    private static final Set<String> CURES = Set.of("minecraft:golden_apple", "minecraft:enchanted_golden_apple", "minecraft:honey_bottle", "minecraft:milk_bucket",
            "nightblock:royal_jelly", "nightblock:embalming_fluid");

    static boolean heals(NbConfig.ShopEntry e) {
        return e != null && (CURES.contains(e.item) || e.nbt != null && (e.nbt.contains("healing") || e.nbt.contains("regeneration")));
    }

    // ---------------------------------------------------------------- what they say

    // All of it is in data/nightblock/voices.json (Keepers.VOICES, checked when Keepers loads): each keeper's closing,
    // evicted and own knocked line, the shutters' knock answers, and the fallbacks.

    private static final Map<String, String> CLOSING = new HashMap<>();
    private static final Map<String, String> EVICTED = new HashMap<>();
    private static final Map<String, List<String>> KNOCKED = new HashMap<>();
    /** A keeper's own answer to a knock, in place of its shutter's (the moth's). */
    private static final Map<String, String> KNOCKED_OWN = new HashMap<>();
    /** voices.json evicted_default; if it is not there, this. */
    private static final String EVICTED_DEFAULT = Keepers.VOICES.has("evicted_default") ? Keepers.voiceText(Keepers.VOICES, "evicted_default", "")
            : "We're closing now, so you'll have to wait outside until morning.";
    private static final String CLOSING_DEFAULT = Keepers.voiceText(Keepers.VOICES, "closing_default", "");
    /** What a shut shop's slot says it sells. */
    private static final String MEDICINE_SLOT = Keepers.voiceText(Keepers.VOICES, "medicine_slot", "");

    static {
        com.google.gson.JsonObject all = Keepers.voiceSection(Keepers.VOICES, "keepers", "");
        for (String look : all.keySet()) {
            com.google.gson.JsonObject k = all.getAsJsonObject(look);
            String where = "keepers." + look + ".";
            if (k.has("closing")) CLOSING.put(look, Keepers.voiceText(k, "closing", where));
            if (k.has("evicted")) EVICTED.put(look, Keepers.voiceText(k, "evicted", where));
            if (k.has("knocked")) KNOCKED_OWN.put(look, Keepers.voiceText(k, "knocked", where));
        }
        com.google.gson.JsonObject knocked = Keepers.voiceSection(Keepers.VOICES, "knocked", "");
        for (String style : knocked.keySet()) KNOCKED.put(style, List.copyOf(Keepers.voiceTexts(knocked, style, "knocked.")));
    }

    private static void line(ServerPlayer p, Keepers.Keeper k, String line) {
        p.displayClientMessage(Component.literal(k.island + ": ").withStyle(ChatFormatting.GOLD).append(Component.literal(line).withStyle(ChatFormatting.WHITE)), true);
    }

    /** What a keeper says to somebody it puts out of its place at closing time (0.182.0: the walk-in bakehouse). */
    public static String evicted(String look) {
        return EVICTED.getOrDefault(look, EVICTED_DEFAULT);
    }

    static String closing(String voice) {
        return CLOSING.getOrDefault(voice, CLOSING_DEFAULT);
    }

    // ---------------------------------------------------------------- the keeper's side of it

    /** Every ten ticks, on the server. */
    static void tick(Keepers.Keeper k, ServerLevel level) {
        NbConfig.IslandDef d = Islands.def(k.island);
        int want = state(level, k.island, k.look(), d == null ? "" : d.hours), now = k.shut();
        if (k.tickCount <= 10) {                       // just built, or back from the disk: as it should be, without a sound
            k.shut(want);
            return;
        }
        if (want == SHUT && now != SHUT && k.dealing(k.late > PATIENCE)) {
            k.late += 10;
            want = SOON;
        }
        if (want != SHUT || now == SHUT) {
            if (want == OPEN) k.late = 0;
        } else k.late = 0;
        if (want != now) {
            k.shut(want);
            if (want == SHUT) k.falling = k.tickCount;
            else if (now == SHUT) sound(k, "open");
            if (want == SOON && now == OPEN || want == SHUT && now == OPEN) {
                k.say("close", 1.0F);
                if (want == SOON) sound(k, "rattle");
                for (ServerPlayer p : level.players()) if (!p.isSpectator() && p.distanceToSqr(k) < 16 * 16) line(p, k, closing(k.voice()));
            }
            return;
        }
        // Shut, and somebody is standing about in front of it.
        if (now == SHUT && k.falling < 0 && level.getGameTime() > k.knockAfter && k.getRandom().nextInt(24) == 0 && level.getNearestPlayer(k, 7) != null) {
            k.knockAfter = level.getGameTime() + 500;
            k.knocking = k.tickCount;
            k.peek();
        }
    }

    /** Every tick, on the server: the noise it makes on the way down, and the knocking from inside. */
    static void noise(Keepers.Keeper k) {
        if (k.falling >= 0) {
            int t = k.tickCount - k.falling;
            if (t == 1 || t == 5 || t == 9) sound(k, "rattle");
            if (t >= 13) {
                sound(k, "slam");
                k.falling = -1;
            }
        }
        if (k.knocking >= 0) {
            int t = k.tickCount - k.knocking;
            if (t == 2 || t == 9 || t == 16) sound(k, "knock");
            if (t > 16) k.knocking = -1;
        }
    }

    /** Somebody used a keeper whose shop is shut. */
    static void tried(Keepers.Keeper k, ServerPlayer p, NbConfig.IslandDef d) {
        k.peek();
        NbConfig.IslandDef m = d == null ? null : medicine(d);
        if (m != null && !m.shop.isEmpty() && NbConfig.settings.shopsNightMedicine) {
            k.say("trade", 0.6F);
            Menus.islandShop(p, m);
            return;
        }
        k.say("shut", 0.8F);
        sound(k, "knock");
        List<String> l = KNOCKED.get(style(k.look()));
        String own = KNOCKED_OWN.get(k.look());
        line(p, k, own != null ? own : l.get(k.getRandom().nextInt(l.size())));
    }

    /** The old market stall, which has nobody and no shutter: it only says so. True when it is shut. */
    static boolean stallShut(ServerPlayer p, NbConfig.IslandDef d) {
        if (state(p.serverLevel(), d.name, Keepers.look(d.keeper, d.name), d.hours) != SHUT) return false;
        NbConfig.IslandDef m = medicine(d);
        if (!m.shop.isEmpty() && NbConfig.settings.shopsNightMedicine) Menus.islandShop(p, m);
        else p.displayClientMessage(Component.literal("Nobody is trading at this hour.").withStyle(ChatFormatting.GRAY), true);
        return true;
    }

    private static final Map<String, SoundEvent> HEARD = new HashMap<>();

    /** nightblock:shutter_steel.slam and so on, so that a player can put a recording of their own in its place. */
    private static void sound(Keepers.Keeper k, String what) {
        String id = "shutter_" + style(k.look()) + "_" + what;
        SoundEvent s = HEARD.computeIfAbsent(id, i -> SoundEvent.createVariableRangeEvent(new net.minecraft.resources.ResourceLocation(Nightblock.MODID, i)));
        k.level().playSound(null, k.getX(), k.getEyeY(), k.getZ(), s, SoundSource.BLOCKS, what.equals("slam") ? 1.4F : 0.9F, 0.94F + k.getRandom().nextFloat() * 0.12F);
    }
}
