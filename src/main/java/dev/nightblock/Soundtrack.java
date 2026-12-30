package dev.nightblock;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * The mod's music, on each player's own computer: pieces for the title screen, the day (with quiet between,
 * and the zones have a piece of their own), the first nights, the later nights, and a night with a boss. A zone's
 * day music is the pool named after its biome (foundry), its nights' that name with _night (foundry_night), and that of its
 * nights with a boss or a blood moon that name with _boss; without one, a zone has what everywhere has. A pack night has
 * the pool hounds in every zone. The Coil's
 * fight has a pool for each of its stages (coil_1 to coil_3), a moon trial the pool moon; the shops' tunes are in the pool shop (ShopMusic). A run that is lost has the pool game_over, and one won over the
 * Coil coil_slain: once, from the first beat. Which piece belongs where is in assets/nightblock/music_cast.json, written by
 * tools/make_music_cast.py. The player's own files (OwnAudio) and settings.json "sounds" come before any of it. Never loaded on a dedicated server.
 */
final class Soundtrack {
    private Soundtrack() {}

    /**
     * One piece of the cast: its name in sounds.json, and how long it is in ticks. A piece in two files (IntroLoopStream)
     * has both of them here, and repeats until the music changes; for the others they are null.
     */
    private record Piece(String key, int ticks, ResourceLocation intro, ResourceLocation loop, String tune) {}

    /** What a shop plays, and the tune it is a version of. */
    record ShopTune(SoundEvent event, String tune) {}

    private static final Map<String, List<Piece>> CAST = new HashMap<>();
    /** What is still to be played of each pool before any of it comes round again. */
    private static final Map<String, Deque<Piece>> BAGS = new HashMap<>();
    /** The pools that belong to a time, not a place. */
    private static final Set<String> HOURS = Set.of("menu", "game_over", "coil_slain", "moon", "none", "day", "early", "late", "boss", "hounds", "own music_night", "own music_boss");
    private static final RandomSource RNG = RandomSource.create();
    /** How much of the music goes at the counter of a shop that is playing. */
    private static final float SHOP_DIP = 0.7F;
    /** How long the camera has to be in (or out of) a zone before the music follows. */
    private static final int ZONE_HOLD = 80;

    /** The pools of a run's end: lost, and the Coil killed. Their one piece plays once, whatever the hour. */
    static final String GAME_OVER = "game_over", COIL_SLAIN = "coil_slain";
    /** A moon trial's pool; and what plays when nothing is to: there is no such pool. */
    static final String MOON = "moon", NONE = "none";

    private static Track track;
    /** What is playing: a pool of the cast, or "own ..." for the player's own files (or a sound settings.json names). null: the game's own music. */
    private static String playing;
    private static Piece last;
    private static ResourceLocation lastOwn;
    private static int rest;
    private static String zone = "", zoneSeen = "";
    private static int zoneTicks;
    private static int henTicks;
    /** /nbsong auto: say each new piece in the chat as it starts (for testing the music). */
    private static boolean announce;
    private static String pieceKey = "";
    /** 0.140.0: the guardian's fight the player is in, if any: its pool, and how fast and high it plays (phase two is quicker). */
    private static String guardian = "";
    private static float guardianPitch = 1.0F;

    /** GAME_OVER or COIL_SLAIN when the run has just ended so: its piece has the floor until it ends, the next run begins or night falls. Else null. */
    private static String ending;

    /** What the server says is to be heard whatever the hour: a guardian's pool, one of the Coil's, a moon trial's, GAME_OVER or COIL_SLAIN once when the run ends so, or "" for no more of it. */
    static void guardian(String pool, float pitch) {
        if (GAME_OVER.equals(pool) || COIL_SLAIN.equals(pool)) {
            if (!CAST.containsKey(pool) || !NbConfig.settings.soundtrack || NbConfig.settings.musicVolume <= 0) return;
            // Dead silent at once, also what is still fading out: the piece opens with a blow.
            Minecraft.getInstance().getSoundManager().stop(null, SoundSource.MUSIC);
            track = null;
            playing = null;
            guardian = "";
            ending = pool;
            return;
        }
        guardian = pool == null ? "" : pool;
        guardianPitch = Mth.clamp(pitch, 0.5F, 2.0F);
    }

    static void init() {
        try (InputStream in = Soundtrack.class.getResourceAsStream("/assets/nightblock/music_cast.json")) {
            JsonArray all = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray();
            for (JsonElement e : all) {
                JsonObject o = e.getAsJsonObject();
                CAST.computeIfAbsent(o.get("pool").getAsString(), k -> new ArrayList<>())
                        .add(new Piece(o.get("id").getAsString().replace('/', '_'), (int) (o.get("seconds").getAsDouble() * 20), file(o, "intro"), file(o, "loop"), o.has("tune") ? o.get("tune").getAsString() : o.get("id").getAsString()));
            }
            // A piece that repeats has its pool to itself: it never makes way, so another would only be heard now and then.
            for (List<Piece> pool : CAST.values()) if (pool.stream().anyMatch(p -> p.loop != null)) pool.removeIf(p -> p.loop == null);
        } catch (Exception ex) {
            Nightblock.LOG.warn("Nightblock: could not read its music list: {}", ex.toString());
        }
        MinecraftForge.EVENT_BUS.register(Soundtrack.class);
    }

    private static ResourceLocation file(JsonObject o, String part) {
        return o.has(part) ? new ResourceLocation(Nightblock.MODID, o.get(part).getAsString()) : null;
    }

    /** One piece playing: it fades in, and fades out when told to rather than stopping dead. */
    private static final class Track extends AbstractTickableSoundInstance {
        private final float step;
        /** In ticks: how long it has played, and when the next one is due (-1: not known, or it loops). */
        private int age, due;
        private float goal;
        /** The piece, when it is one in two files; else null. */
        private final Piece parts;
        /** How much quieter it gets each tick on its way out. */
        private float drop = 0.012F;
        /** It starts at full strength, and makes way for no hen. */
        private boolean whole;

        Track(SoundEvent event, boolean loop, float goal, boolean slowly, int due, Piece parts) {
            super(event, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
            this.looping = loop;
            this.delay = 0;
            this.volume = 0.02F;
            this.relative = true;
            this.attenuation = Attenuation.NONE;
            this.goal = goal;
            this.step = slowly ? 0.012F : 0.05F;
            this.due = due;
            this.parts = parts;
        }

        /** Playing its intro and then its loop: not when a resource pack or settings.json has put another sound in its place. */
        boolean repeats() {
            return parts != null && getSound() != null && getSound().getLocation().equals(parts.intro);
        }

        @Override
        public CompletableFuture<AudioStream> getStream(SoundBufferLibrary buffers, Sound sound, boolean looping) {
            if (!repeats()) return super.getStream(buffers, sound, looping);
            ResourceManager files = Minecraft.getInstance().getResourceManager();
            return CompletableFuture.supplyAsync(() -> {
                try {
                    return new IntroLoopStream(bytes(files, parts.intro), bytes(files, parts.loop));
                } catch (IOException ex) {
                    throw new CompletionException(ex);
                }
            }, Util.backgroundExecutor()).handle((s, ex) -> {
                if (ex == null) return CompletableFuture.<AudioStream>completedFuture(s);
                // Without its loop it plays its intro, and the next piece follows.
                Nightblock.LOG.warn("Nightblock: {} cannot repeat: {}", parts.key, ex.toString());
                return super.getStream(buffers, sound, false);
            }).thenCompose(f -> f);
        }

        private static byte[] bytes(ResourceManager files, ResourceLocation id) throws IOException {
            try (InputStream in = files.open(Sound.SOUND_LISTER.idToFile(id))) {
                return in.readAllBytes();
            }
        }

        /** Of the player's own files, not the one that has just played. */
        @Override
        public WeighedSoundEvents resolve(SoundManager manager) {
            WeighedSoundEvents w = super.resolve(manager);
            for (int i = 0; i < 12 && w != null && getSound() != null && getSound().getLocation().equals(lastOwn); i++) sound = w.getSound(random);
            return w;
        }

        @Override
        public void tick() {
            age++;
            if (goal > 0 && playing != null && playing.startsWith("guardian_")) pitch += (guardianPitch - pitch) * 0.05F;
            // Beside a shop with a tune of its own it goes down, not out.
            float to = henTicks > 0 && !whole ? 0 : goal * (1 - SHOP_DIP * ShopMusic.near());
            volume = to > volume ? Math.min(to, volume + step) : Math.max(to, volume - drop);
            if (goal <= 0 && volume <= 0.001F) stop();
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        Track whole() {
            whole = true;
            volume = goal;
            return this;
        }

        void fadeOut() {
            goal = 0;
        }

        void fadeOut(float drop) {
            this.drop = drop;
            goal = 0;
        }

        void aim(float g) {
            if (goal > 0) goal = g;
        }

        float level() {
            return volume;
        }
    }

    /** A Disco Hen is dancing within earshot: the music makes way for hers, and comes back when she is done. */
    static void henDances() {
        henTicks = 10;
    }

    static boolean henDancing() {
        return henTicks > 0;
    }

    static boolean ending() {
        return ending != null;
    }

    /** The tune of a shop, or null if there is none: its keeper's own (pool shop_ and their look), else its zone's (shop_ and the biome), else one of the pool shop. */
    static ShopTune shopTune(String look, String zone, int shop) {
        for (String pool : new String[]{"shop_" + look, "shop_" + zone, "shop"}) {
            List<Piece> all = CAST.get(pool);
            if (all == null || all.isEmpty()) continue;
            Piece p = all.get(Math.floorMod(shop, all.size()));
            return new ShopTune(Sfx.event(p.key), p.tune);
        }
        return null;
    }

    /** The next run has begun, or its night has: what is left of the Game Over piece fades out. */
    static void moveOn() {
        ending = null;
    }

    static void leave() {
        ending = null;
        if (track != null) track.fadeOut();
        track = null;
        playing = null;
        zone = zoneSeen = "";
        guardian = "";
    }

    /** True when settings.json "sounds" points this name somewhere else, or the player has their own files for it. */
    private static boolean own(String key) {
        String id = NbConfig.settings.sounds == null ? null : NbConfig.settings.sounds.get(key);
        return id != null && !id.isBlank() || OwnAudio.has(key);
    }

    /** What should be playing now. phase and night are what the server last said (Gloom). */
    private static String want(Minecraft mc, int phase, int night) {
        if (mc.level == null) return mc.getOverlay() != null || OwnAudio.hasMenu() ? null : "menu";
        if (ending != null) return ending;
        // On the moon there is its own piece while the trial is on, and otherwise nothing.
        if (mc.level.dimension().equals(Trials.MOON)) return MOON.equals(guardian) && NbConfig.settings.moonMusic && CAST.containsKey(MOON) ? MOON : NONE;
        if (!guardian.isEmpty() && CAST.containsKey(guardian)) return guardian;
        if (phase < 0) return null;
        if (phase == 0) return own("music_day") ? "own music_day" : CAST.containsKey(zone) ? zone : "day";
        if (phase >= 2 && own("music_boss")) return "own music_boss";
        if (own("music_night")) return "own music_night";
        // A pack night is the hounds' everywhere, before a zone's own worst nights.
        if (phase == 4 && CAST.containsKey("hounds")) return "hounds";
        String here = zone + (phase >= 2 ? "_boss" : "_night");
        if (CAST.containsKey(here)) return here;
        return phase >= 2 ? "boss" : night > NbConfig.settings.musicEarlyNights ? "late" : "early";
    }

    /** The zone the camera is in, if it has any music of its own, once it has been there (or out of it) for a few seconds. */
    private static void zone(Minecraft mc) {
        if (mc.level == null || mc.isPaused() || !mc.gameRenderer.getMainCamera().isInitialized()) return;
        String at = mc.level.getBiome(BlockPos.containing(mc.gameRenderer.getMainCamera().getPosition())).unwrapKey()
                .map(k -> k.location()).filter(r -> r.getNamespace().equals(Nightblock.MODID) && hasMusic(r.getPath())).map(ResourceLocation::getPath).orElse("");
        if (!at.equals(zoneSeen)) {
            zoneSeen = at;
            zoneTicks = 0;
        }
        if (++zoneTicks >= ZONE_HOLD) zone = at;
    }

    private static boolean hasMusic(String zone) {
        return CAST.containsKey(zone) || CAST.containsKey(zone + "_night") || CAST.containsKey(zone + "_boss");
    }

    /** The next piece of a pool: all of them in a random order before any comes again, and never one twice running. */
    private static Piece draw(String pool) {
        List<Piece> all = CAST.get(pool);
        if (all == null || all.isEmpty()) return null;
        Deque<Piece> bag = BAGS.computeIfAbsent(pool, k -> new ArrayDeque<>());
        if (bag.isEmpty()) {
            List<Piece> mix = new ArrayList<>(all);
            Collections.shuffle(mix, new Random(RNG.nextLong()));
            if (mix.size() > 1 && mix.get(0).equals(last)) Collections.swap(mix, 0, 1 + RNG.nextInt(mix.size() - 1));
            bag.addAll(mix);
        }
        return bag.poll();
    }

    static void tick(Minecraft mc, int phase, int night) {
        NbConfig.Settings s = NbConfig.settings;
        float vol = (float) Mth.clamp(s.musicVolume, 0.0, 1.0);
        zone(mc);
        if (henTicks > 0 && !mc.isPaused()) henTicks--;
        String want = !s.soundtrack || vol <= 0 ? null : want(mc, phase, night);
        if (want == null) ending = null;
        if (want != null && !want.equals(playing) && ending == null && track != null && track.goal > 0 && track.parts != null
                && CAST.getOrDefault(want, List.of()).contains(track.parts)) {
            playing = want;                         // another place, but the same piece belongs there: it plays on
        }
        if (want == null ? playing != null : !want.equals(playing)) {
            // The Coil's next stage: its piece opens with the change, so it comes in at once as the last one drops away.
            boolean stage = want != null && want.startsWith("coil_");
            boolean moon = MOON.equals(want);
            if (track != null) track.fadeOut(stage ? 0.07F : NONE.equals(want) ? 0.03F : 0.012F);
            track = null;
            // Day music waits a little before it starts; the night's comes straight in under the bell.
            rest = "own music_day".equals(want) || "day".equals(want) && (playing == null || HOURS.contains(playing) || playing.endsWith("_night") || playing.endsWith("_boss")) ? 100 : 30;
            if (ending != null || stage || moon) rest = 0;
            else if (GAME_OVER.equals(playing) || COIL_SLAIN.equals(playing)) rest = Math.max(rest, 60);   // it has faded out by then
            playing = want;
        }
        if (want == null || want.equals(NONE)) return;
        boolean own = want.startsWith("own ");
        if (track != null) {
            track.aim(vol);
            boolean active = mc.getSoundManager().isActive(track);
            if (active && (track.due < 0 || track.age < track.due)) return;
            if (ending != null) {
                ending = null;
                track = null;
                return;
            }
            // The piece is ending, or has ended (or the game dropped it, or could not play it).
            // A fight's piece is back soon: going to another dimension stops every sound.
            if (!active && track.age < 40) rest = want.startsWith("coil_") || want.equals(MOON) ? 20 : 200;
            else if (want.equals("own music_day") || want.equals("day")) rest = 900 + RNG.nextInt(900);
            else if (want.equals("menu")) rest = 300;
            else rest = 0;
            if (active) track.fadeOut(0.005F);
            track = null;
        }
        if (mc.isPaused() || henTicks > 0 && ending == null || --rest > 0) return;
        if (mc.options.getSoundSourceVolume(SoundSource.MUSIC) <= 0 || mc.options.getSoundSourceVolume(SoundSource.MASTER) <= 0) {
            rest = 40;
            ending = null;   // not heard now, so not later either
            return;
        }
        Track next;
        if (own) {
            String key = want.substring(4);
            SoundEvent se = Sfx.event(key);
            if (se == null) {
                rest = 200;
                return;
            }
            // At night one piece loops, unless the player has given several: then one follows another.
            next = new Track(se, !key.equals("music_day") && OwnAudio.count(key) < 2, vol, true, -1, null);
        } else {
            Piece p = draw(want);
            SoundEvent se = p == null ? null : Sfx.event(p.key);
            if (se == null) {
                ending = null;
                rest = 200;
                return;
            }
            last = p;
            pieceKey = p.key;
            // It has no end of its own, or plays to the one it has. But a day at home is long, and has one piece: twice through, then it is quiet for a while.
            int due = want.equals("day") && p.loop != null && !own(p.key) ? p.ticks * 2 : -1;
            next = new Track(se, false, vol, false, due, p.loop == null ? null : p);
            if (ending != null || want.startsWith("coil_") || want.equals(MOON)) next.whole();
        }
        mc.getMusicManager().stopPlaying();
        track = next;
        mc.getSoundManager().play(track);
        Sound snd = track.getSound();
        lastOwn = own && snd != null && OwnAudio.count(want.substring(4)) > 1 ? snd.getLocation() : null;
        if (own) pieceKey = want.substring(4);
        if (announce) say(mc, "Now playing: " + nowPlaying());
    }

    /** The piece playing, in words: the pool it is from, its name and its file, how far in it is. */
    static String nowPlaying() {
        if (henTicks > 0) return "a Disco Hen's song (the music waits until she is done)";
        if (playing == null) return "none of Nightblock's music (Minecraft's own music may play)";
        String pool = playing.startsWith("own ") ? "your own files, " + playing.substring(4) : playing;
        Minecraft mc = Minecraft.getInstance();
        if (track == null && (mc.options.getSoundSourceVolume(SoundSource.MUSIC) <= 0 || mc.options.getSoundSourceVolume(SoundSource.MASTER) <= 0))
            return "nothing: Minecraft's Music or Master volume is at 0 (pool: " + pool + ")";
        if (track == null && NbConfig.settings.musicVolume <= 0) return "nothing: musicVolume in settings.json is 0";
        if (track == null) return "nothing just now, between pieces (pool: " + pool + ", next in " + Math.max(0, rest / 20) + "s)";
        Sound snd = track.getSound();
        String own = snd == null ? null : OwnAudio.fileOf(snd.getLocation());
        String file = snd == null ? "?" : own != null ? own : snd.getLocation().toString();
        if (track.repeats()) file += " then " + track.parts.loop;
        String when = track.due < 0 ? secs(track.age) + (track.repeats() ? ", repeats" : "") : secs(track.age) + " of " + secs(track.due);
        return pieceKey + " (pool: " + pool + ", file: " + file + ", " + when + ")";
    }

    private static String secs(int ticks) {
        int s = Math.max(0, ticks) / 20;
        return s / 60 + ":" + String.format(java.util.Locale.ROOT, "%02d", s % 60);
    }

    private static void say(Minecraft mc, String text) {
        if (mc.player != null) mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal(text).withStyle(net.minecraft.ChatFormatting.GRAY), false);
    }

    /** /nbsong: which piece is playing, in the chat. /nbsong auto: say each new one as it starts (again: stop). Client-side only. */
    @SubscribeEvent
    public static void onCommands(net.minecraftforge.client.event.RegisterClientCommandsEvent e) {
        e.getDispatcher().register(net.minecraft.commands.Commands.literal("nbsong")
                .executes(c -> {
                    say(Minecraft.getInstance(), "Now playing: " + nowPlaying());
                    return 1;
                })
                .then(net.minecraft.commands.Commands.literal("auto").executes(c -> {
                    announce = !announce;
                    say(Minecraft.getInstance(), announce ? "Each new song will be said in the chat. /nbsong auto again to stop." : "Songs will no longer be said in the chat.");
                    return 1;
                })));
    }

    /** While our music has the floor, the game's own does not start. Records in a jukebox are not music to the game. */
    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent e) {
        if (playing == null || e.getSound() == null || e.getSound() instanceof Track) return;
        if (e.getSound().getSource() == SoundSource.MUSIC) e.setSound(null);
    }

    static String debugState() {
        return "music=" + (playing == null ? "none" : playing.replace(' ', ':')) + " musicVolume=" + (track == null ? "0" : String.format(java.util.Locale.ROOT, "%.2f", track.level()))
                + " musicFile=" + (track == null || track.getSound() == null ? "none" : track.getSound().getLocation().getPath())
                + " musicAge=" + (track == null ? 0 : track.age) + "/" + (track == null ? 0 : track.due) + " musicRest=" + rest + " playingNow=" + Minecraft.getInstance().getSoundManager().getDebugString().replace(' ', '_') + " musicHen=" + henTicks + " shopMusic=" + ShopMusic.debugState();
    }
}
