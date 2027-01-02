package dev.nightblock;

import dev.nightblock.GameState.RunPlayer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Telling people how the game works without making them read a manual.
 *
 * Hints: a card on the screen, to one player, at the moment it is of use ("Don't want to wait for dark? ..." when they have
 * stood about in daylight for a while). Each is shown a few times at most, and never again once the player has done
 * the thing. What has been shown is kept with the player's permanent progress.
 *
 * Tips: while a player is down, waiting to be picked up, one line at a time on their screen, changing every few
 * seconds.
 *
 * The words are in config/nightblock/hints.json; when a hint is due is decided here.
 */
final class Hints {
    private Hints() {}

    public static class Hint {
        public String id = "";
        public String text = "";
        /** false: never shown. */
        public boolean on = true;
        /** How many times a player is told before it stops for good (unless they do the thing first). */
        public int times = 2;

        Hint() {}

        Hint(String id, int times, String text) {
            this.id = id;
            this.times = times;
            this.text = text;
        }
    }

    public static class Book {
        public List<Hint> hints = new ArrayList<>();
        public List<String> tips = new ArrayList<>();
    }

    static Book book = defaults();

    private static final int DONE = 99;
    /** Seconds between two hints to the same player, and before the same hint comes again. */
    private static final int GAP = 40, AGAIN = 600;
    /** Seconds one tip stays up while down. */
    private static final int TIP_SECONDS = 7;

    private static final Map<UUID, Long> lastAny = new HashMap<>();
    private static final Map<String, Long> lastOne = new HashMap<>();
    private static final Map<UUID, Integer> idleDay = new HashMap<>();
    private static final Map<UUID, Integer> inNight = new HashMap<>();
    private static final Map<UUID, Integer> downFor = new HashMap<>();

    static Book defaults() {
        Book b = new Book();
        b.hints.add(new Hint("ready", 3, "Don't want to wait for dark? Use a bed or type /nb ready. Night falls when everyone has."));
        b.hints.add(new Hint("amulet", 3, "Don't want to wait for dark? A Moon Amulet brings the night at once. The shop beside the block sells them."));
        b.hints.add(new Hint("night", 1, "The night ends when every monster is dead. Then the sun comes straight up."));
        b.hints.add(new Hint("trade", 2, "Right-click the shopkeeper to see what they sell."));
        b.hints.add(new Hint("gunboard", 2, "Right-click a gun board to buy the gun on it with emeralds."));
        b.hints.add(new Hint("stars", 2, "You have stars. They are yours forever: spend them in /nb menu, or at the star stands on Star Isle once it has come."));
        b.hints.add(new Hint("props", 2, "Things standing about can be broken. Some hide loot, and now and then something else."));
        b.tips.addAll(List.of(
                "A friend can pick you up: they stand at your marker and hold F.",
                "Don't want to wait for dark? A Moon Amulet brings the night at once. The shop beside the block sells them.",
                "The night ends when every monster is dead, not when the sun comes up.",
                "Stars are yours forever. Spend them in /nb menu, or on Star Isle once it has come.",
                "Shopkeepers sell things you cannot get anywhere else. Right-click them.",
                "Islands do not come to you. Build a bridge out with blocks from the block.",
                "Every fifth night brings a boss.",
                "Things standing about can be broken. Some hide loot.",
                "Glowing things monsters drop are power-ups. Walk over them.",
                "The Amplifier makes the gun in your hand stronger.",
                "Every structure's vault has an Eclipse Nexus: it turns your gun into an Eclipse weapon.",
                "Second Wind, from Star Isle, gets you back up on your own.",
                "Quickhands makes every reload faster, shotgun shells too.",
                "Stay close together at night. It is easier to pick each other up.",
                "Emeralds are for this run. Stars are for always.",
                DUSK));
        return b;
    }

    private static final String DUSK = "In the last minute and a half of the day, gold and diamond source blocks drop twice.";

    /** Reads hints.json; hints this version knows and the file does not are added to it. */
    static void load() {
        Book def = defaults();
        Book b = NbConfig.read("hints.json", Book.class, def);
        if (b.hints == null) b.hints = new ArrayList<>();
        if (b.tips == null) b.tips = new ArrayList<>();
        boolean added = false;
        // 0.98.0: Star Isle comes later now. Lines nobody has reworded are brought up to date.
        for (Hint h : b.hints) if (h != null && "You have stars. They are yours forever: spend them at the star stands on Star Isle.".equals(h.text)) {
            for (Hint d : def.hints) if (d.id.equals(h.id)) h.text = d.text;
            added = true;
        }
        String amulet = "Don't want to wait for dark? A Moon Amulet brings the night at once. Some peddlers sell them.";
        for (Hint h : b.hints) if (h != null && amulet.equals(h.text)) {
            for (Hint d : def.hints) if (d.id.equals(h.id)) h.text = d.text;
            added = true;
        }
        if (b.tips.contains(amulet)) {
            b.tips.set(b.tips.indexOf(amulet), "Don't want to wait for dark? A Moon Amulet brings the night at once. The shop beside the block sells them.");
            added = true;
        }
        // 0.160.0: reviving has been on F, not E, since 0.153.0.
        // And the Dream Engine has been the Eclipse Nexus since 0.140.0.
        Map<String, String> stale = Map.of("A friend can pick you up: they stand at your marker and hold E.", "A friend can pick you up: they stand at your marker and hold F.",
                "Every structure's vault has a Dream Engine: it turns your gun into a wonder weapon.",
                "Every structure's vault has an Eclipse Nexus: it turns your gun into an Eclipse weapon.");
        for (int i = 0; i < b.tips.size(); i++) if (b.tips.get(i) != null && stale.containsKey(b.tips.get(i))) {
            b.tips.set(i, stale.get(b.tips.get(i)));
            added = true;
        }
        // 0.187.0: a new one, for a list nobody has cut or added to.
        if (b.tips.size() == def.tips.size() - 1 && !b.tips.contains(DUSK)) {
            b.tips.add(DUSK);
            added = true;
        }
        int old = b.tips.indexOf("Stars are yours forever. Spend them at the star stands on Star Isle.");
        if (old >= 0) {
            b.tips.set(old, "Stars are yours forever. Spend them in /nb menu, or on Star Isle once it has come.");
            added = true;
        }
        for (Hint d : def.hints) {
            boolean have = false;
            for (Hint h : b.hints) if (h != null && d.id.equals(h.id)) have = true;
            if (!have) {
                b.hints.add(d);
                added = true;
            }
        }
        if (added) NbConfig.write("hints.json", Book.class, b);
        book = b;
    }

    private static Hint find(String id) {
        for (Hint h : book.hints) if (h != null && id.equals(h.id)) return h;
        return null;
    }

    /** The player has done what the hint is about: it need not be said again. */
    static void done(ServerPlayer p, String id) {
        Profiles.Profile pr = Profiles.get(p);
        Integer n = pr.hints.get(id);
        if (n != null && n >= DONE) return;
        pr.hints.put(id, DONE);
        Profiles.save(p.getUUID());
    }

    /** Every hint may be shown to this player again. */
    static void reset(ServerPlayer p) {
        Profiles.get(p).hints.clear();
        Profiles.save(p.getUUID());
        lastAny.remove(p.getUUID());
        lastOne.keySet().removeIf(k -> k.startsWith(p.getUUID() + ":"));
    }

    private static boolean show(ServerPlayer p, String id, long now) {
        if (!NbConfig.settings.hints) return false;
        Hint h = find(id);
        if (h == null || !h.on || h.text == null || h.text.isBlank()) return false;
        Profiles.Profile pr = Profiles.get(p);
        int n = pr.hints.getOrDefault(id, 0);
        if (n >= h.times) return false;
        Long any = lastAny.get(p.getUUID());
        if (any != null && now - any < GAP * 20L) return false;
        String key = p.getUUID() + ":" + id;
        Long one = lastOne.get(key);
        if (one != null && now - one < AGAIN * 20L) return false;
        lastAny.put(p.getUUID(), now);
        lastOne.put(key, now);
        pr.hints.put(id, n + 1);
        Profiles.save(p.getUUID());
        Notices.to(p, card(h.text));
        p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.MASTER, 0.35F, 1.4F);
        return true;
    }

    /** Once a second. */
    static void tick(ServerLevel level, GameState gs, List<ServerPlayer> all) {
        long now = level.getGameTime();
        long dayTime = level.getDayTime() % 24000L;
        boolean day = !gs.roundActive && dayTime < NbConfig.settings.nightStartTime;
        for (ServerPlayer p : all) {
            UUID id = p.getUUID();
            RunPlayer rp = gs.players.get(id);
            if (rp == null) continue;
            if (rp.downed) {
                tip(p, downFor.merge(id, 1, Integer::sum));
                continue;
            }
            downFor.remove(id);
            if (p.isSpectator() || p.level() != level) continue;

            if (gs.roundActive) {
                idleDay.remove(id);
                if (inNight.merge(id, 1, Integer::sum) == 4) show(p, "night", now);
                continue;
            }
            inNight.remove(id);
            if (!day) continue;

            // Daylight, and a good while of it left: the wait is what the hint is for.
            int idle = idleDay.merge(id, 1, Integer::sum);
            if (idle >= 30 && idle % 15 == 0 && NbConfig.settings.nightStartTime - dayTime > 1200 && !Game.isReady(id)) show(p, Game.votes() ? "ready" : "amulet", now);

            if (!level.getEntitiesOfClass(Keepers.Keeper.class, p.getBoundingBox().inflate(5.0)).isEmpty()) show(p, "trade", now);

            BlockPos at = p.blockPosition();
            for (BlockPos b : gs.boards.keySet()) {
                if (b.distSqr(at) <= 16) {
                    show(p, "gunboard", now);
                    break;
                }
            }

            Profiles.Profile pr = Profiles.get(p);
            if (pr.shards > 0 && idle >= 20) {
                if (pr.upgrades.isEmpty()) show(p, "stars", now);
                else if (pr.hints.getOrDefault("stars", 0) < DONE) done(p, "stars");
            }

            if (idle % 2 == 0 && pr.hints.getOrDefault("props", 0) < Math.max(0, find("props") == null ? 0 : find("props").times) && nearProp(level, at)) show(p, "props", now);
        }
    }

    private static boolean nearProp(ServerLevel level, BlockPos at) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = -3; x <= 3; x++)
            for (int z = -3; z <= 3; z++)
                for (int y = -1; y <= 2; y++) {
                    m.set(at.getX() + x, at.getY() + y, at.getZ() + z);
                    if (level.getBlockState(m).getBlock() instanceof Props.PropBlock) return true;
                }
        return false;
    }

    /** When a run is lost, one tip on a card for everybody: a different one each run. Alone, nobody is ever down for long. */
    static void afterRun(ServerPlayer p, int runs) {
        if (!NbConfig.settings.downTips || book.tips.isEmpty()) return;
        String text = book.tips.get(Math.floorMod(p.getUUID().hashCode() + runs, book.tips.size()));
        if (text == null || text.isBlank()) return;
        Notices.to(p, card(text));
    }

    private static Notices.Notice card(String text) {
        return Notices.card(net.minecraft.world.item.Items.BOOK, ChatFormatting.GOLD, "Tip", text, "Tip: " + text);
    }

    /** One tip on the screen of somebody who is down; left alone while a friend's "reviving you" count is showing. */
    private static void tip(ServerPlayer p, int seconds) {
        if (!NbConfig.settings.downTips || book.tips.isEmpty() || Game.beingRevived(p.getUUID())) return;
        if (seconds < 3) return;                                   // let "you are down" be read first
        int n = book.tips.size();
        // Each time down starts somewhere else in the list, and goes through it in order.
        int start = Math.floorMod(p.getUUID().hashCode() + (int) (Profiles.get(p).totalKills * 7L + p.server.overworld().getGameTime() / 20 - seconds), n);
        String text = book.tips.get(Math.floorMod(start + (seconds - 3) / TIP_SECONDS, n));
        if (text == null || text.isBlank()) return;
        p.displayClientMessage(Component.literal("Tip: ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(text).withStyle(ChatFormatting.WHITE)), true);
    }
}
