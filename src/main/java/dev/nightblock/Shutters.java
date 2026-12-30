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
        m.desc = "Only medicine is sold through the slot until the shop opens again.";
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
            "wood", List.of("We're shut for the night, and the door stays shut until morning.", "Not tonight, not for anybody, and least of all for you.", "Go home, and go quietly. They follow noise.", "I can hear you breathing on the other side of the boards."),
            "cloth", List.of("I'm closed for the night. Keep moving, and keep your lantern low.", "Please don't lift the cloth. You won't like what's sitting behind it.", "It isn't me they're hunting tonight, so please don't make it me."),
            "gate", List.of("It's too early. The sun is still on your skin.", "Come back when it's properly dark, and we'll open for you.", "We don't get up for the living. We hardly get up at all.", "Wait for the dark. We waited much longer than you will."),
            "roots", List.of("It's all grown over. It does that at night, and it doesn't like to be disturbed.", "Hush. The roots are feeding, and they don't share.", "Don't pull at the roots. They pull back, and they're stronger than you."),
            "boards", List.of("It's nailed shut, and the nails were driven in from the inside.", "Keep to the road and keep walking. Don't stop for anything that calls you.", "There's no room at any inn tonight, not anywhere on this road.", "Was that you knocking, or was it something standing behind you?"),
            "slab", List.of("The tomb is sealed. Come back in a thousand years, or at sunrise.", "Please don't knock. You'll wake the others, and they're less patient than I am.", "We're all lying down in here, the way we're meant to.", "The slab is much heavier from this side than it looks from yours."),
            "steel", List.of("The shift is over, and the roller stays down until the morning whistle.", "The door is locked for your safety, and for ours.", "Nobody comes onto the floor once the whistle has gone.", "Keep your hands off the shutter. It's still hot from the day."));

    static {
        String[][] l = {
                {"baker", "The iron door shuts at dark. Step outside now, or spend the night in the oven with me."},
                {"gardener", "Things come up out of these beds at night, and I'd rather you weren't standing on them."},
                {"mason", "I'm bricking up the gap for the night. You should find a wall of your own."},
                {"fletcher", "It'll be dark soon, so take what you need and run while you can still see the road."},
                {"painter", "The light is going, and I won't paint by what comes out after dark."},
                {"smith", "I'm banking the forge for the night. Mind yourself; nothing gets mended until morning."},
                {"brewer", "Last orders before dark, and the last order might well be yours."},
                {"collector", "I'm closing the vault. Everything out there tonight is free for the taking, you included."},
                {"baker_cemetery", "The sun is coming up, so I'm going back into the oven where it's dark."},
                {"gardener_cemetery", "It's morning, so I'd better lie back down before anybody sees me sitting up."},
                {"mason_cemetery", "Daylight blurs the letters on my face. I'll carve again once it's dark."},
                {"fletcher_cemetery", "Lower the gate for me, would you? My arms won't reach the latch."},
                {"painter_cemetery", "Please don't look at us in this light. None of us was painted for the sun."},
                {"smith_cemetery", "I'm pulling the lid down for the day. Good morning to you, and good rest."},
                {"brewer_cemetery", "You'll start to turn in this heat, and so will I. Off you go."},
                {"collector_cemetery", "He sleeps through the day now, so I just lie in the sack and wait."},
                {"baker_garden", "We close at dark, and when we close, we close over everything inside."},
                {"gardener_garden", "The flower is folding up for the night. Mind your fingers in the petals."},
                {"mason_garden", "I'm going back down for the night. Please leave the rope where it is."},
                {"fletcher_garden", "I hunt at night, so you had better go now, and go quickly."},
                {"painter_garden", "It's so bright out here. I have to go back inside the cocoon."},
                {"smith_garden", "The tide is coming in, and I'm pulling the lid down over my shell."},
                {"brewer_garden", "We all go home at dusk, every one of us, and home is in here."},
                {"collector_garden", "Good night, friend! It will keep the light on for you! It always does!"},
                {"baker_foundry", "The ovens are banked for the night. Don't stand anywhere near the door."},
                {"gardener_foundry", "It folds itself up when it gets dark, so keep well clear of the edges."},
                {"mason_foundry", "I have to set overnight. Please don't jog the mould on your way past."},
                {"fletcher_foundry", "I'm closing the doors. I get prickly at night, and I can't help where it goes."},
                {"painter_foundry", "When the light goes, so do I. Hurry along before I fade."},
                {"smith_foundry", "That's the whistle for the end of the shift. My head is ringing like a bell."},
                {"brewer_foundry", "The pressure is rising, so I'm shutting the valve until morning."},
                {"collector_foundry", "The office is clocking off for the night. You, I'm afraid, are not."},
                {"coachman", "There are no more coaches tonight. He's gone very quiet in the saddle."},
                {"drover", "That was the evening bell. Get into the pen with the others, quickly."},
                {"landlord", "Time, ladies and gentlemen, time. I'm putting the cork back in for the night."},
                {"innkeeper", "I'm locking the front door now, and the door to your room as well."},
                {"sexton_cemetery", "That's the morning bell. I'll just hang about up here until dark."},
                {"digger_cemetery", "I can smell the sun coming, so down into the earth I go."},
                {"chaplain_cemetery", "It's getting warm in here, and I'd better set before I run."},
                {"vigil_cemetery", "It's light now, so I can rest my hands, though never my eyes."},
                {"family_cemetery", "It's bedtime for all of us. Shut the lid, Father. Yes, shut it now!"},
                {"mourner_cemetery", "I can't be out after dark. He'll want his hand back."},
                {"grower_garden", "I'm folding my leaves up for the night. Good night, and good night, Mother."},
                {"ferryman_garden", "The tide is in, so I'm pulling the boat down over me."},
                {"topiary_garden", "It's night now. I close some of my eyes at night, but never all of them."},
                {"pumper_garden", "I've got to let some of this water out now, and I'd rather be alone for it."},
                {"florist_garden", "We close at dusk, so tuck your fingers in as the petals come down."},
                {"cook_foundry", "The lid is going on the pot, and I'm stopping inside it for the night."},
                {"cribman_foundry", "Everything goes back into its drawer at night, and I do mean everything."},
                {"foreman_foundry", "That's the last train of the night. Whatever you do, don't wave at it."},
                {"tapper_foundry", "I'm banking the furnace down. It'll be rising again by morning."},
                {"tinker_foundry", "Back into the box we go. Nobody turn the handle while we're sleeping."},
                {"baker_road", "The lid is going on the pie. The birds stay asleep as long as it's dark."},
                {"gardener_road", "Bar your door tonight. The wicker man walks about after dark."},
                {"mason_road", "I'll slide under the boards for the night. You had better run."},
                {"fletcher_road", "There's no more shooting tonight. I have to shut my eye."},
                {"painter_road", "I'm taking the faces in for the night. The damp ruins them."},
                {"smith_road", "I'm setting the trap for the night. Don't put your hand anywhere near it."},
                {"brewer_road", "It's feeding time for the leeches, so off you go before they notice you."},
                {"collector_road", "It'll be dark soon, and that's when I ride. Get off my road."},
                {"baker_crypt", "I'm folding myself up for the night. Good night to you."},
                {"gardener_crypt", "We're going back down into the soil. We do our growing at night."},
                {"mason_crypt", "I'm putting the last brick in for the night. Mind your fingers."},
                {"fletcher_crypt", "I'd stand well to one side. The bow is letting go."},
                {"painter_crypt", "The doors of her shrine are closing. Keep your fingers clear."},
                {"smith_crypt", "I'm lying down on my tomb again. Wake me only if it's the last day."},
                {"brewer_crypt", "The lids are going on for the night. Count us, would you? There should be five."},
                {"collector_crypt", "Hush, all of you, hush. They're sealing up the wall for the night."},
                {"peddler", "I'm packing up for the night, and you should be running for shelter."}};
        for (String[] x : l) CLOSING.put(x[0], x[1]);
    }

    private static void line(ServerPlayer p, Keepers.Keeper k, String line) {
        p.displayClientMessage(Component.literal(k.island + ": ").withStyle(ChatFormatting.GOLD).append(Component.literal(line).withStyle(ChatFormatting.WHITE)), true);
    }

    private static final Map<String, String> EVICTED = new HashMap<>();

    static {
        EVICTED.put("baker", "Nobody sleeps in my oven. The door doesn't care who's still standing in it.");
        EVICTED.put("gardener", "Off the beds with you. Nothing that stays here overnight is still itself by morning.");
        EVICTED.put("mason", "I'm sealing the gap now, and I won't be walling anybody in with me again.");
        EVICTED.put("fletcher", "Down the ladder with you. I can't watch the road and you at the same time.");
        EVICTED.put("painter", "Leave the studio, please. The portraits get restless when somebody watches them at night.");
        EVICTED.put("smith", "Away from the forge. I don't strike anything at night that I'd want to see by day.");
        EVICTED.put("brewer", "Out of the cask with you, quickly. He gets thirsty in his sleep.");
        EVICTED.put("collector", "The vault is closing, and I'm not adding you to the collection tonight.");
        EVICTED.put("smith_crypt", "Leave my tomb now. I sleep with the sword drawn.");
    }

    /** What a keeper says to somebody it puts out of its place at closing time (0.182.0: the walk-in bakehouse). */
    public static String evicted(String look) {
        return EVICTED.getOrDefault(look, "We're closing now, so you'll have to wait outside until morning.");
    }

    static String closing(String voice) {
        return CLOSING.getOrDefault(voice, "We're shut for the night, and I'd get indoors if I were you.");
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
        line(p, k, k.look().equals("painter_garden") ? "It's far too bright out there. Please come back after dark, when I can bear it." : l.get(k.getRandom().nextInt(l.size())));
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
