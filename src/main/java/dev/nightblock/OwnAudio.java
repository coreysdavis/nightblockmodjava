package dev.nightblock;

import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.util.RandomSource;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * Client only. The player's own music and sound effects: .ogg files dropped into folders in the game folder
 * (nightblock/music/day/, nightblock/sounds/brute/hurt/, nightblock/sounds/minecraft/block.chest.open/...) are played
 * in place of the game's own. Nothing is shipped and nothing is sent anywhere: each player hears their own files.
 *
 * It works as a resource pack the game always has switched on, made on the spot from those folders every time
 * resources load (start, or F3+T), so volume sliders, subtitles and everything else about sounds keep working. Each
 * folder gets a NAMING.md that lists every name there is.
 */
public final class OwnAudio {
    private OwnAudio() {}

    static final String PACK_ID = "nightblock_own_audio";

    /** The music folders and what each stands in for. */
    private static final Map<String, ResourceLocation> MUSIC = new LinkedHashMap<>();
    private static final Map<String, String> MUSIC_WHEN = new LinkedHashMap<>();

    static {
        music("day", "nightblock:music_day", "By day, between nights, in every zone. One piece, then a quiet stretch of 45 to 90 seconds, then another.");
        music("night", "nightblock:music_night", "During a night. One piece after another until the night is cleared. With one file it loops.");
        music("boss", "nightblock:music_boss", "A night with a boss (or a pack) out. Empty: your night music, if you have any, or the game's boss music.");
        music("menu", "minecraft:music.menu", "The title screen and the menus before you join a world.");
    }

    private static void music(String folder, String id, String when) {
        MUSIC.put(folder, new ResourceLocation(id));
        MUSIC_WHEN.put(folder, when);
    }

    /** Folders under a creature that most people will not want: they are listed in NAMING.md but not made. */
    private static final Set<String> RARE = Set.of("attack_iron_door", "attack_wooden_door", "break_wooden_door", "converted_to_drowned", "destroy_egg", "infect");

    // ---------------------------------------------------------------- what the last scan found

    /** Every sound name that has the player's own files, and those files. */
    private static Map<ResourceLocation, List<Path>> found = new LinkedHashMap<>();
    private static final List<String> skipped = new ArrayList<>();
    private static final List<String> stereo = new ArrayList<>();
    private static int musicFiles, soundFiles;
    private static boolean told;

    static Path root() {
        return FMLPaths.GAMEDIR.get().resolve("nightblock");
    }

    /** True when the player has their own files for this sound name. */
    static boolean has(String key) {
        return found.containsKey(new ResourceLocation(Nightblock.MODID, key));
    }

    /** How many files of the player's own there are for this sound name. */
    static int count(String key) {
        List<Path> l = found.get(new ResourceLocation(Nightblock.MODID, key));
        return l == null ? 0 : l.size();
    }

    /** True when the player has their own music for the title screen (the game plays it, as its own menu music). */
    /** The player's own file a sound of the own pack plays (nbown/<event>/<n>), as a path in the sound folders; null if it is not one. */
    static synchronized String fileOf(ResourceLocation sound) {
        String path = sound.getPath();
        int cut = path.lastIndexOf('/');
        if (!path.startsWith("nbown/") || cut <= 6) return null;
        try {
            List<Path> files = found.get(new ResourceLocation(sound.getNamespace(), path.substring(6, cut)));
            int i = Integer.parseInt(path.substring(cut + 1));
            return files == null || i < 0 || i >= files.size() ? null : root().relativize(files.get(i)).toString().replace('\\', '/');
        } catch (RuntimeException ex) {
            return null;
        }
    }

    static boolean hasMenu() {
        return found.containsKey(MUSIC.get("menu"));
    }

    static void init(IEventBus modBus) {
        modBus.addListener(OwnAudio::packs);
        MinecraftForge.EVENT_BUS.register(OwnAudio.class);
    }

    private static void packs(AddPackFindersEvent e) {
        if (e.getPackType() != PackType.CLIENT_RESOURCES) return;
        e.addRepositorySource(add -> {
            Pack p = Pack.readMetaAndCreate(PACK_ID, Component.literal("Your own sounds and music"), true, OwnPack::new,
                    PackType.CLIENT_RESOURCES, Pack.Position.TOP, PackSource.BUILT_IN);
            if (p != null) add.accept(p);
        });
    }

    // ---------------------------------------------------------------- reading the folders

    private static synchronized void scan() {
        Map<ResourceLocation, List<Path>> out = new LinkedHashMap<>();
        skipped.clear();
        stereo.clear();
        musicFiles = soundFiles = 0;
        Path music = root().resolve("music"), sounds = root().resolve("sounds");
        try {
            setUp(music, sounds);
        } catch (Exception ex) {
            Nightblock.LOG.warn("Nightblock: could not set up the sound folders in {}: {}", root(), ex.toString());
        }
        for (Map.Entry<String, ResourceLocation> m : MUSIC.entrySet()) musicFiles += collect(music.resolve(m.getKey()), m.getValue(), out, true);
        for (String key : nightblockSounds().keySet()) {
            if (MUSIC.containsValue(new ResourceLocation(Nightblock.MODID, key))) continue;
            soundFiles += collect(sounds.resolve(key), new ResourceLocation(Nightblock.MODID, key), out, false);
        }
        for (String kind : Voices.BASE.keySet()) {
            for (String action : new TreeSet<>(Voices.table(kind).values())) soundFiles += collect(sounds.resolve(kind).resolve(action), Voices.id(kind, action), out, false);
        }
        for (String v : Keepers.LINES.keySet()) {
            for (String action : Voices.keeperActions(v)) soundFiles += collect(sounds.resolve("keeper_" + v).resolve(action), Voices.id("keeper_" + v, action), out, false);
        }
        // Any other mod's (or the game's own) sounds: sounds/<namespace>/<sound id>/.
        try (Stream<Path> top = Files.isDirectory(sounds) ? Files.list(sounds) : Stream.empty()) {
            for (Path ns : top.filter(Files::isDirectory).toList()) {
                String n = ns.getFileName().toString().toLowerCase(Locale.ROOT);
                if (n.equals(Nightblock.MODID) || nightblockSounds().containsKey(n) || Voices.BASE.containsKey(n) || n.startsWith("keeper_") || !ResourceLocation.isValidNamespace(n)) continue;
                try (Stream<Path> evs = Files.list(ns)) {
                    for (Path ev : evs.filter(Files::isDirectory).toList()) {
                        String path = ev.getFileName().toString().toLowerCase(Locale.ROOT);
                        if (!ResourceLocation.isValidPath(path)) {
                            skipped.add(sounds.relativize(ev) + " (not a sound name)");
                            continue;
                        }
                        soundFiles += collect(ev, new ResourceLocation(n, path), out, false);
                    }
                }
            }
        } catch (Exception ex) {
            Nightblock.LOG.warn("Nightblock: could not read {}: {}", sounds, ex.toString());
        }
        found = out;
        if (musicFiles + soundFiles > 0 || !skipped.isEmpty()) {
            Nightblock.LOG.info("Nightblock: your own audio: {} music file(s), {} sound file(s), {} skipped", musicFiles, soundFiles, skipped.size());
        }
    }

    private static int collect(Path dir, ResourceLocation id, Map<ResourceLocation, List<Path>> out, boolean music) {
        if (!Files.isDirectory(dir)) return 0;
        List<Path> files = new ArrayList<>();
        try (Stream<Path> s = Files.list(dir)) {
            for (Path f : s.filter(Files::isRegularFile).sorted().toList()) {
                String name = f.getFileName().toString();
                String lower = name.toLowerCase(Locale.ROOT);
                if (lower.endsWith(".md") || lower.endsWith(".txt") || lower.startsWith(".") || lower.equals("desktop.ini") || lower.equals("thumbs.db")) continue;
                if (!lower.endsWith(".ogg")) {
                    skipped.add(root().relativize(f) + " (not .ogg)");
                    continue;
                }
                int ch = channels(f);
                if (ch <= 0) {
                    skipped.add(root().relativize(f) + " (not Ogg Vorbis inside)");
                    continue;
                }
                if (!music && ch > 1) stereo.add(root().relativize(f).toString());
                files.add(f);
            }
        } catch (Exception ex) {
            Nightblock.LOG.warn("Nightblock: could not read {}: {}", dir, ex.toString());
        }
        if (!files.isEmpty()) out.put(id, files);
        return files.size();
    }

    /** How many channels an Ogg Vorbis file has (from its first header), or 0 if it is not one. */
    private static int channels(Path f) {
        try (InputStream in = Files.newInputStream(f)) {
            byte[] b = in.readNBytes(256);
            if (b.length < 40 || b[0] != 'O' || b[1] != 'g' || b[2] != 'g' || b[3] != 'S') return 0;
            for (int i = 0; i + 12 < b.length; i++) {
                if (b[i] == 1 && b[i + 1] == 'v' && b[i + 2] == 'o' && b[i + 3] == 'r' && b[i + 4] == 'b' && b[i + 5] == 'i' && b[i + 6] == 's') return b[i + 11] & 0xFF;
            }
        } catch (Exception ignored) {}
        return 0;
    }

    // ---------------------------------------------------------------- the folders and their naming files

    private static void setUp(Path music, Path sounds) throws Exception {
        Files.createDirectories(music);
        for (String m : MUSIC.keySet()) Files.createDirectories(music.resolve(m));
        Files.createDirectories(sounds.resolve("minecraft"));
        for (String k : nightblockSounds().keySet()) if (!k.startsWith("music_")) Files.createDirectories(sounds.resolve(k));
        for (String kind : Voices.BASE.keySet())
            for (String action : new TreeSet<>(Voices.table(kind).values())) if (!RARE.contains(action)) Files.createDirectories(sounds.resolve(kind).resolve(action));
        for (String v : Keepers.LINES.keySet()) for (String action : Voices.keeperActions(v)) Files.createDirectories(sounds.resolve("keeper_" + v).resolve(action));
        write(music.resolve("NAMING.md"), musicGuide());
        write(sounds.resolve("NAMING.md"), soundGuide());
    }

    private static void write(Path f, String text) throws Exception {
        if (Files.exists(f) && Files.readString(f, StandardCharsets.UTF_8).equals(text)) return;
        Files.writeString(f, text, StandardCharsets.UTF_8);
    }

    private static final String RULES = """
            - **Only `.ogg` files (Ogg Vorbis).** MP3, WAV and FLAC are skipped (the game tells you which). To convert one,
              open it in Audacity (free) and use File > Export Audio, choosing Ogg Vorbis.
            - **File names do not matter.** Put as many files in a folder as you like: one is picked at random each time.
            - **An empty folder means the game's own sound.** Delete your files to get it back.
            - **To hear a change:** restart, or press F3+T in game to reload sounds.
            - **Only you hear them.** Your files stay on your computer; friends hear their own (or the game's).
            - This file is written by the game each time it starts: notes you add here are lost. The folders you add are kept.
            """;

    private static String musicGuide() {
        StringBuilder s = new StringBuilder("# Your own music for Nightblock\n\nDrop music into these folders and it plays in place of the game's.\n\n");
        s.append(RULES).append("\n| Folder | When it plays |\n|---|---|\n");
        for (Map.Entry<String, String> m : MUSIC_WHEN.entrySet()) s.append("| `").append(m.getKey()).append("/` | ").append(m.getValue()).append(" |\n");
        s.append("\nMusic can be stereo. The Music slider in Options > Music & Sounds sets how loud it is, and `musicVolume` ")
                .append("in config/nightblock/settings.json sets Nightblock's share of that (`soundtrack: false` switches Nightblock's music off, yours too, except on the title screen).\n");
        return s.toString();
    }

    private static String soundGuide() {
        Map<String, String> ours = lang(Nightblock.MODID), vanilla = lang("minecraft");
        Map<ResourceLocation, String> subs = vanillaSubtitles();
        StringBuilder s = new StringBuilder("# Your own sound effects for Nightblock\n\nDrop sounds into these folders and they play in place of the game's.\n\n");
        s.append(RULES).append("""
                - **Sounds in the world should be mono.** A stereo file plays, but at the same loudness wherever it comes
                  from: you cannot tell where the monster is. (Audacity: Tracks > Mix > Mix Stereo Down to Mono.)
                - **Keep them short:** a step is a tenth of a second, a groan one to three seconds.

                ## Nightblock's own sounds

                Folder: `sounds/<name>/`.

                | Folder | What it is |
                |---|---|
                """);
        for (Map.Entry<String, String> k : nightblockSounds().entrySet()) {
            if (k.getKey().startsWith("music_")) continue;
            s.append("| `").append(k.getKey()).append("/` | ").append(ours.getOrDefault(k.getValue(), "")).append(" |\n");
        }
        s.append("""

                ## Creatures

                Each of Nightblock's creatures has its own folder, with a folder for each thing it does:
                `sounds/brute/hurt/` changes the Brute's sound when it is hit, and no other creature's. Until you give it
                your own, each one makes the sound in the last column (most monsters are zombies underneath). Folders for
                the rarer sounds are not made for you: make one with the name in the list.
                """);
        for (String kind : Voices.BASE.keySet()) {
            s.append("\n### ").append(ours.getOrDefault("entity.nightblock." + kind, kind)).append(" - `sounds/").append(kind).append("/`\n\n")
                    .append("| Folder | When | Sounds like now |\n|---|---|---|\n");
            Map<String, ResourceLocation> byAction = new LinkedHashMap<>();
            for (Map.Entry<ResourceLocation, String> e : Voices.table(kind).entrySet()) byAction.putIfAbsent(e.getValue(), e.getKey());
            for (Map.Entry<String, ResourceLocation> a : byAction.entrySet()) {
                String when = vanilla.getOrDefault(subs.getOrDefault(a.getValue(), ""), "");
                s.append("| `").append(a.getKey()).append("/` | ").append(when).append(" | `").append(a.getValue()).append("` |\n");
            }
        }
        s.append("""

                ## Shopkeepers

                Each keeper has a voice of its own, and every line it says has its own folder, so a recording always goes
                with its words. What has no recording falls back: a line on the keeper's `greet`, a zone's keeper on its
                trade's (`keeper_baker_foundry` on `keeper_baker`), and all of them on `keeper`, which is the villager.
                """);
        for (Map.Entry<String, List<String>> v : Keepers.LINES.entrySet()) {
            s.append("\n### `sounds/keeper_").append(v.getKey()).append("/`\n\n| Folder | When |\n|---|---|\n");
            for (int i = 0; i < v.getValue().size(); i++) s.append("| `line_").append(i + 1).append("/` | says: \"").append(v.getValue().get(i)).append(i == 0 ? "\" (when you first meet)" : "\"").append(" |\n");
            Voices.KEEPER_DOES.forEach((a, when) -> s.append("| `").append(a).append("/` | ").append(when).append(" |\n"));
        }
        s.append("""

                ## Any other sound

                Every other sound in the game can be changed the same way: `sounds/minecraft/<sound id>/`. For example
                `sounds/minecraft/block.chest.open/` for chests, `sounds/minecraft/entity.skeleton.ambient/` for skeletons
                (in Nightblock, the Cemetery's Bonewalkers), `sounds/minecraft/entity.generic.explode/` for explosions.
                That changes the sound everywhere it is used. The Minecraft Wiki's page "Sounds.json" lists every sound id.

                Another mod's sounds go in a folder named after that mod: `sounds/<mod id>/<sound id>/`. That only works
                for sounds the mod registers the usual way; Timeless and Classics Zero's gun sounds come from its gun
                packs instead, and cannot be changed here.
                """);
        return s.toString();
    }

    /** Nightblock's own sound names (from its sounds.json), with their subtitle key. */
    private static Map<String, String> nightblockSounds() {
        Map<String, String> out = new LinkedHashMap<>();
        try (InputStream in = OwnAudio.class.getResourceAsStream("/assets/nightblock/sounds.json")) {
            if (in == null) return out;
            JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : o.entrySet()) {
                JsonElement sub = e.getValue().getAsJsonObject().get("subtitle");
                out.put(e.getKey(), sub == null ? "" : sub.getAsString());
            }
        } catch (Exception ex) {
            Nightblock.LOG.warn("Nightblock: could not read its own sounds.json: {}", ex.toString());
        }
        for (String k : new String[]{"music_day", "music_night", "music_boss"}) out.putIfAbsent(k, "");      // the player's own, and settings.json's
        return out;
    }

    private static Map<String, String> lang(String ns) {
        Map<String, String> out = new HashMap<>();
        try (InputStream in = open(ns, "lang/en_us.json")) {
            if (in == null) return out;
            JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : o.entrySet()) if (e.getValue().isJsonPrimitive()) out.put(e.getKey(), e.getValue().getAsString());
        } catch (Exception ignored) {}
        return out;
    }

    private static Map<ResourceLocation, String> vanillaSubs;

    /** The subtitle key of each of the game's own sounds. */
    private static synchronized Map<ResourceLocation, String> vanillaSubtitles() {
        if (vanillaSubs != null) return vanillaSubs;
        Map<ResourceLocation, String> out = new HashMap<>();
        try (InputStream in = open("minecraft", "sounds.json")) {
            if (in != null) {
                JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                for (Map.Entry<String, JsonElement> e : o.entrySet()) {
                    JsonElement sub = e.getValue().getAsJsonObject().get("subtitle");
                    if (sub != null) out.put(new ResourceLocation("minecraft", e.getKey()), sub.getAsString());
                }
            }
        } catch (Exception ex) {
            Nightblock.LOG.warn("Nightblock: could not read the game's sounds.json: {}", ex.toString());
        }
        vanillaSubs = out;
        return out;
    }

    /** A file of the game's own (minecraft) or of this mod's. */
    private static InputStream open(String ns, String path) throws Exception {
        if (ns.equals("minecraft")) {
            IoSupplier<InputStream> s = Minecraft.getInstance().getVanillaPackResources().getResource(PackType.CLIENT_RESOURCES, new ResourceLocation("minecraft", path));
            return s == null ? null : s.get();
        }
        return OwnAudio.class.getResourceAsStream("/assets/" + ns + "/" + path);
    }

    // ---------------------------------------------------------------- the pack

    private static final class OwnPack extends AbstractPackResources {
        /** Generated files (sounds.json per namespace), and the player's files by the path they are served at. */
        private final Map<ResourceLocation, byte[]> made = new HashMap<>();
        private final Map<ResourceLocation, Path> files = new HashMap<>();

        OwnPack(String id) {
            super(id, true);
            scan();
            Map<ResourceLocation, String> subs = vanillaSubtitles();
            Map<String, JsonObject> defs = new LinkedHashMap<>();
            // Every creature sound name exists, playing its vanilla sound until the player gives it their own.
            for (String kind : Voices.BASE.keySet()) {
                for (Map.Entry<ResourceLocation, String> e : Voices.table(kind).entrySet()) {
                    ResourceLocation id2 = Voices.id(kind, e.getValue());
                    JsonObject o = defs.computeIfAbsent(Nightblock.MODID, k -> new JsonObject());
                    if (o.has(id2.getPath())) continue;
                    JsonObject def = new JsonObject();
                    JsonArray list = new JsonArray();
                    JsonObject ref = new JsonObject();
                    ref.addProperty("name", e.getKey().toString());
                    ref.addProperty("type", "event");
                    list.add(ref);
                    def.add("sounds", list);
                    String sub = subs.get(e.getKey());
                    if (sub != null) def.addProperty("subtitle", sub);
                    o.add(id2.getPath(), def);
                }
            }
            Map<String, String> ourSubs = nightblockSounds();
            // A keeper's sound that nobody has recorded plays the next one down the line, to the villager at the end. One that
            // comes with the mod (in its sounds.json) is left alone, or the two would be mixed.
            for (String v : Keepers.LINES.keySet()) {
                for (String action : Voices.keeperActions(v)) {
                    ResourceLocation id2 = Voices.id("keeper_" + v, action);
                    if (ourSubs.containsKey(id2.getPath())) continue;
                    JsonObject ref = new JsonObject();
                    ref.addProperty("name", Voices.next(v, action).toString());
                    ref.addProperty("type", "event");
                    JsonArray list = new JsonArray();
                    list.add(ref);
                    JsonObject def = new JsonObject();
                    def.add("sounds", list);
                    def.addProperty("subtitle", "subtitles.nightblock.keeper");
                    defs.computeIfAbsent(Nightblock.MODID, x -> new JsonObject()).add(id2.getPath(), def);
                }
            }
            for (Map.Entry<ResourceLocation, List<Path>> f : found.entrySet()) {
                ResourceLocation ev = f.getKey();
                boolean music = MUSIC.containsValue(ev);
                JsonObject o = defs.computeIfAbsent(ev.getNamespace(), k -> new JsonObject());
                JsonObject def = new JsonObject();
                def.addProperty("replace", true);
                JsonArray list = new JsonArray();
                for (int i = 0; i < f.getValue().size(); i++) {
                    String path = "nbown/" + ev.getPath() + "/" + i;
                    JsonObject snd = new JsonObject();
                    snd.addProperty("name", ev.getNamespace() + ":" + path);
                    if (music) snd.addProperty("stream", true);
                    list.add(snd);
                    files.put(new ResourceLocation(ev.getNamespace(), "sounds/" + path + ".ogg"), f.getValue().get(i));
                }
                def.add("sounds", list);
                String sub = ev.getNamespace().equals(Nightblock.MODID) ? ourSubs.get(ev.getPath()) : subs.get(ev);
                if (sub == null && o.has(ev.getPath()) && o.getAsJsonObject(ev.getPath()).has("subtitle")) sub = o.getAsJsonObject(ev.getPath()).get("subtitle").getAsString();
                if (sub != null && !sub.isEmpty()) def.addProperty("subtitle", sub);
                o.add(ev.getPath(), def);
            }
            for (Map.Entry<String, JsonObject> d : defs.entrySet()) made.put(new ResourceLocation(d.getKey(), "sounds.json"), d.getValue().toString().getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public IoSupplier<InputStream> getRootResource(String... path) {
            if (path.length == 1 && path[0].equals("pack.mcmeta")) {
                byte[] b = "{\"pack\":{\"pack_format\":15,\"description\":\"Music and sounds from your nightblock folder\"}}".getBytes(StandardCharsets.UTF_8);
                return () -> new ByteArrayInputStream(b);
            }
            return null;
        }

        @Override
        public IoSupplier<InputStream> getResource(PackType type, ResourceLocation loc) {
            if (type != PackType.CLIENT_RESOURCES) return null;
            byte[] b = made.get(loc);
            if (b != null) return () -> new ByteArrayInputStream(b);
            Path f = files.get(loc);
            return f == null ? null : () -> Files.newInputStream(f);
        }

        @Override
        public void listResources(PackType type, String ns, String path, ResourceOutput out) {
            if (type != PackType.CLIENT_RESOURCES) return;
            for (ResourceLocation r : files.keySet()) {
                if (r.getNamespace().equals(ns) && r.getPath().startsWith(path)) out.accept(r, getResource(type, r));
            }
        }

        @Override
        public Set<String> getNamespaces(PackType type) {
            Set<String> s = new TreeSet<>();
            if (type != PackType.CLIENT_RESOURCES) return s;
            for (ResourceLocation r : made.keySet()) s.add(r.getNamespace());
            return s;
        }

        @Override
        public void close() {}
    }

    // ---------------------------------------------------------------- telling the player

    @SubscribeEvent
    public static void onJoin(ClientPlayerNetworkEvent.LoggingIn e) {
        if (told || e.getPlayer() == null) return;
        told = true;
        if (musicFiles + soundFiles == 0 && skipped.isEmpty()) return;
        StringBuilder s = new StringBuilder("Your own audio: ");
        s.append(musicFiles).append(musicFiles == 1 ? " piece of music, " : " pieces of music, ").append(soundFiles).append(soundFiles == 1 ? " sound." : " sounds.");
        if (!stereo.isEmpty()) s.append(" ").append(stereo.size()).append(" sound(s) are stereo, so you cannot hear where they come from.");
        ItemStack disc = new ItemStack(Items.MUSIC_DISC_CAT);
        // All well: only in the list of news on the map. Files that do not play are worth a card.
        NoticeHud.receive(Notices.card(disc, ChatFormatting.GRAY, "Your own audio", Component.empty(), Component.literal(s.toString())).logOnly());
        if (!skipped.isEmpty()) {
            String list = String.join(", ", skipped.subList(0, Math.min(5, skipped.size()))) + (skipped.size() > 5 ? " and " + (skipped.size() - 5) + " more" : "");
            NoticeHud.receive(Notices.card(disc, ChatFormatting.GOLD, skipped.size() + (skipped.size() == 1 ? " sound file" : " sound files") + " skipped", Component.literal("Only .ogg files play."),
                    Component.literal("Skipped " + skipped.size() + ": " + list + ". Only .ogg files play: see NAMING.md in the folder.")));
        }
    }

    private static final java.util.Deque<String> heard = new java.util.ArrayDeque<>();

    /** For the test driver: the last few of Nightblock's own sound names the game was asked to play. */
    @SubscribeEvent
    public static void onSound(net.minecraftforge.client.event.sound.PlaySoundEvent e) {
        if (e.getSound() == null || !e.getSound().getLocation().getNamespace().equals(Nightblock.MODID)) return;
        synchronized (heard) {
            heard.remove(e.getSound().getLocation().getPath());
            heard.addFirst(e.getSound().getLocation().getPath());
            while (heard.size() > 8) heard.removeLast();
        }
    }

    /** For the test driver: how many names have the player's files, and how many of those the game really plays from them. */
    static String debugState() {
        Minecraft mc = Minecraft.getInstance();
        int live = 0;
        RandomSource r = RandomSource.create(1);
        for (ResourceLocation id : found.keySet()) {
            WeighedSoundEvents w = mc.getSoundManager().getSoundEvent(id);
            if (w == null) continue;
            Sound snd = w.getSound(r);
            if (snd != null && snd.getLocation().getPath().startsWith("nbown/")) live++;
        }
        WeighedSoundEvents brute = mc.getSoundManager().getSoundEvent(Voices.id("brute", "ambient"));
        StringBuilder keepers = new StringBuilder();
        for (String n : new String[]{"keeper_baker.line_3", "keeper_baker_foundry.line_2", "keeper_baker_garden.trade", "keeper_smith.line_2", "keeper_smith.work", "keeper_peddler.no"}) {
            WeighedSoundEvents w = mc.getSoundManager().getSoundEvent(new ResourceLocation(Nightblock.MODID, n));
            keepers.append(" ").append(n).append("=").append(w == null ? "missing" : w.getSound(r).getLocation());
        }
        return "ownAudio=" + found.size() + " ownLive=" + live + " ownSkipped=" + skipped.size() + " ownStereo=" + stereo.size()
                + " bruteVoice=" + (brute == null ? "missing" : brute.getSound(r).getLocation()) + " heard=" + String.join(",", heard) + keepers;
    }
}
