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
    static int state(ServerLevel level, String name, String look, String hours) {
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
        m.desc = "Through the slot. Medicine only, until the shop opens.";
        return m;
    }

    private static final Set<String> CURES = Set.of("minecraft:golden_apple", "minecraft:enchanted_golden_apple", "minecraft:honey_bottle", "minecraft:milk_bucket",
            "nightblock:royal_jelly", "nightblock:embalming_fluid");

    static boolean heals(NbConfig.ShopEntry e) {
        return e != null && (CURES.contains(e.item) || e.nbt != null && (e.nbt.contains("healing") || e.nbt.contains("regeneration")));
    }

    // ---------------------------------------------------------------- what they say

    private static final Map<String, String> CLOSING = new HashMap<>();
    private static final Map<String, List<String>> KNOCKED = Map.of(
            "wood", List.of("We're shut.", "Not tonight. Not for anybody.", "Go home. Quietly.", "I can hear you breathing out there."),
            "cloth", List.of("Shut. Keep moving.", "Don't lift the cloth.", "It's not me they're after."),
            "gate", List.of("Too early. The sun is still on you.", "Come back when it's dark.", "We don't get up for the living.", "Wait. We did."),
            "roots", List.of("It's all grown over. It does that at night.", "Shh. They're feeding.", "Don't pull at them. They pull back."),
            "boards", List.of("Nailed up. From the inside.", "Keep to the road. Keep walking.", "There's no room at any inn.", "Was that you, or was that behind you?"),
            "slab", List.of("Sealed. Come back in a thousand years, or at sunrise.", "Don't knock. You'll wake the others.", "We're all lying down in here.", "It's heavier from this side."),
            "steel", List.of("Shift's over.", "Door's locked for your safety. And ours.", "Nobody comes in after the whistle.", "Hands off. It's still hot."));

    static {
        String[][] l = {{"baker", "That's the last of the bread. Get indoors."}, {"gardener", "They come up at night. I don't."}, {"mason", "I'm bricking up. You should too."},
                {"fletcher", "Dark soon. Take what you need and run."}, {"painter", "The light's going. So am I."}, {"smith", "Fire's out. Mind yourself."},
                {"brewer", "Last orders. It might be yours."}, {"collector", "Closing. Everything out there is free tonight."},
                {"baker_cemetery", "Sun's up. Back in the oven."}, {"gardener_cemetery", "Morning. I'd better lie down."}, {"mason_cemetery", "Daylight. It hurts the letters."},
                {"fletcher_cemetery", "Lower the gate. I can't reach."}, {"painter_cemetery", "Don't look at us in this light."}, {"smith_cemetery", "Lid down. Good day."},
                {"brewer_cemetery", "You'll turn in this heat. So will I."}, {"collector_cemetery", "He sleeps now. I just wait."},
                {"baker_garden", "We close at dark. We close over everything."}, {"gardener_garden", "It's shutting. Mind your fingers."}, {"mason_garden", "Going down now. Leave the rope."},
                {"fletcher_garden", "I hunt at night. Off you go. Quickly."}, {"painter_garden", "It's so bright. I have to go in."}, {"smith_garden", "Tide's coming in. Lid's coming down."},
                {"brewer_garden", "We all go home at dusk. All of us. In here."}, {"collector_garden", "Good night, friend! It will keep a light on!"},
                {"baker_foundry", "Oven's banked. Don't stand near the door."}, {"gardener_foundry", "It folds up at dark. Mind the edges."}, {"mason_foundry", "I have to set. Don't jog me."},
                {"fletcher_foundry", "Doors. I get prickly at night."}, {"painter_foundry", "No light, no me. Hurry."}, {"smith_foundry", "That's the whistle. My head's killing me."},
                {"brewer_foundry", "Pressure's up. Shutting the valve."}, {"collector_foundry", "Clocking off. You're not."}, {"coachman", "No more coaches tonight. He's gone quiet."},
                {"drover", "That's the evening bell. Get in the pen."},
                {"landlord", "Time, please. Time. I'm corking it."},
                {"innkeeper", "I'm locking the door. Both of them."},
                {"sexton_cemetery", "Morning bell. I'll just hang about."},
                {"digger_cemetery", "Sun. I can smell it. Down I go."},
                {"chaplain_cemetery", "It's getting warm. I'd better set."},
                {"vigil_cemetery", "Light. Now I can rest my hands. Not my eyes."},
                {"family_cemetery", "Bedtime. Shut the lid, Father. Yes. Yes!"},
                {"mourner_cemetery", "I can't be out after dark. He'll want his hand back."},
                {"grower_garden", "Folding up for the night. Good night. Good night, Mother."},
                {"ferryman_garden", "Tide's in. I'm pulling the boat down."},
                {"topiary_garden", "Night. I shut some of them, at night."},
                {"pumper_garden", "I've got to let some of this out. Alone."},
                {"florist_garden", "We close at dusk. Tuck your fingers in."},
                {"cook_foundry", "Lid's going on. I'm stopping in."},
                {"cribman_foundry", "Everything back in its drawer. Everything."},
                {"foreman_foundry", "Last train. Don't wave at it."},
                {"tapper_foundry", "Banking it down. It'll be up again by morning."},
                {"tinker_foundry", "Back in the box with us."},
                {"baker_road", "Lid's going on. They sleep if it's dark."},
                {"gardener_road", "Bar the door. He walks about at night."},
                {"mason_road", "I'll slide under. You run."},
                {"fletcher_road", "No more shooting. I need to shut it."},
                {"painter_road", "Taking the faces in. The damp gets them."},
                {"smith_road", "I'm setting it for the night. Don't put your hand in."},
                {"brewer_road", "Feeding time. Off you go."},
                {"collector_road", "Dark soon. That's when I ride."},
                {"baker_crypt", "I'm folding myself up. Good night."},
                {"gardener_crypt", "Down again. We grow at night."},
                {"mason_crypt", "I'll put the last one in. Mind your fingers."},
                {"fletcher_crypt", "I'd stand to one side. It's letting go."},
                {"painter_crypt", "The doors are closing. Fingers in."},
                {"smith_crypt", "I'm lying down. Wake me if it's the end."},
                {"brewer_crypt", "Lids on. Count us, would you? Five."},
                {"collector_crypt", "Shh. Shh. Shh. They're shutting us. Shh."},
                {"peddler", "I'm packing up. You should be running."}};
        for (String[] x : l) CLOSING.put(x[0], x[1]);
    }

    private static void line(ServerPlayer p, Keepers.Keeper k, String line) {
        p.displayClientMessage(Component.literal(k.island + ": ").withStyle(ChatFormatting.GOLD).append(Component.literal(line).withStyle(ChatFormatting.WHITE)), true);
    }

    static String closing(String voice) {
        return CLOSING.getOrDefault(voice, "Not tonight.");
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
        line(p, k, k.look().equals("painter_garden") ? "Too bright. Too bright. Come after dark." : l.get(k.getRandom().nextInt(l.size())));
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
