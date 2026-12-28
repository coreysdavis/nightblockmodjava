package dev.nightblock;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Each of Nightblock's creatures has its own sound names: a Brute groans as nightblock:brute.ambient, not as a plain
 * zombie. By default each name just plays the vanilla sound it stands for (the creature sounds as before); a player can
 * give any one of them their own recording by putting files in their sounds folder (see OwnAudio), and only that
 * creature changes.
 *
 * Runs the same on the server and the client: both build the same table from the same registry, so a name the server
 * sends is always one the client knows.
 */
public final class Voices {
    private Voices() {}

    /** Each creature, and the vanilla creature whose sounds it uses. */
    static final Map<String, String> BASE = new LinkedHashMap<>();
    /** Sounds a creature makes that are not its base creature's, and what to call them. */
    private static final Map<String, Map<String, String>> EXTRA = new HashMap<>();

    static {
        for (String z : List.of("bomber", "rotgut", "wailer", "brute", "gravecaller", "risen", "juggernaut", "reaper_king",
                "spitter", "broodmother", "broodling", "lanternjaw", "hollow", "grave_knight")) BASE.put(z, "zombie");
        BASE.put("rattler", "skeleton");
        BASE.put("gravebow", "skeleton");
        BASE.put("night_hound", "wolf");
        BASE.put("coffinwright", "vex");
        BASE.put("eye_bat", "bat");
        BASE.put("pallbearer", "phantom");
        BASE.put("lamplighter", "zombie");
        BASE.put("choir", "zombie");
        BASE.put("tamed_night_hound", "wolf");
        BASE.put("leaper", "spider");
        BASE.put("keeper", "villager");
        BASE.put("sentry", "iron_golem");
        BASE.put("stonewarden", "iron_golem");
        BASE.put("frostwarden", "snow_golem");
        EXTRA.put("sentry", Map.of("entity.firework_rocket.blast", "shoot", "block.dispenser.fail", "empty",
                "item.armor.equip_chain", "refill", "block.smithing_table.use", "upgrade"));
        EXTRA.put("eye_bat", Map.of("entity.slime.attack", "bash"));
        EXTRA.put("stonewarden", Map.of("block.deepslate.break", "hurt"));
        EXTRA.put("frostwarden", Map.of("block.amethyst_block.hit", "hurt", "block.glass.break", "death",
                "block.powder_snow.step", "step"));
    }

    /** What a shopkeeper does that can be heard, besides its lines, and when. */
    static final Map<String, String> KEEPER_DOES = new LinkedHashMap<>();
    /** The villager at the same kind of work, for each trade. */
    private static final Map<String, String> WORK = Map.ofEntries(Map.entry("baker", "work_farmer"), Map.entry("gardener", "work_farmer"), Map.entry("mason", "work_mason"),
            Map.entry("fletcher", "work_fletcher"), Map.entry("painter", "work_shepherd"), Map.entry("smith", "work_armorer"), Map.entry("brewer", "work_cleric"),
            Map.entry("collector", "work_librarian"), Map.entry("coachman", "work_leatherworker"), Map.entry("drover", "work_butcher"), Map.entry("landlord", "work_cleric"),
            Map.entry("innkeeper", "work_librarian"), Map.entry("sexton_cemetery", "work_mason"), Map.entry("digger_cemetery", "work_farmer"),
            Map.entry("chaplain_cemetery", "work_cleric"), Map.entry("vigil_cemetery", "work_librarian"), Map.entry("family_cemetery", "work_mason"),
            Map.entry("mourner_cemetery", "work_shepherd"),
            Map.entry("grower_garden", "work_farmer"),
            Map.entry("ferryman_garden", "work_fisherman"),
            Map.entry("topiary_garden", "work_shepherd"),
            Map.entry("pumper_garden", "work_leatherworker"),
            Map.entry("florist_garden", "work_farmer"),
            Map.entry("cook_foundry", "work_butcher"),
            Map.entry("cribman_foundry", "work_toolsmith"),
            Map.entry("foreman_foundry", "work_cartographer"),
            Map.entry("tapper_foundry", "work_armorer"),
            Map.entry("tinker_foundry", "work_toolsmith"));

    static {
        KEEPER_DOES.put("greet", "Somebody walks up (any line that has no recording of its own)");
        KEEPER_DOES.put("trade", "Its shop opens");
        KEEPER_DOES.put("yes", "Something is bought");
        KEEPER_DOES.put("no", "It will not sell: too few emeralds, or too early");
        KEEPER_DOES.put("close", "It is about to shut up shop, and says so");
        KEEPER_DOES.put("shut", "Somebody tries it while it is shut");
        KEEPER_DOES.put("work", "At work, while nobody is close");
    }

    /** Everything a keeper's voice has a name for: its lines first, then the rest. */
    static List<String> keeperActions(String voice) {
        List<String> l = new java.util.ArrayList<>();
        for (int i = 1; i <= Keepers.LINES.get(voice).size(); i++) l.add("line_" + i);
        l.addAll(KEEPER_DOES.keySet());
        return l;
    }

    /**
     * What a keeper's sound falls back on while nobody has recorded it: a line on its greeting; a zone's version on its
     * trade's; a trade's on the shopkeepers' in general (nightblock:keeper.*), which are the villager's.
     */
    static ResourceLocation next(String voice, String action) {
        if (action.startsWith("line_")) return id("keeper_" + voice, "greet");
        int cut = voice.indexOf('_');
        if (cut > 0 && Keepers.LINES.containsKey(voice.substring(0, cut))) return id("keeper_" + voice.substring(0, cut), action);
        return id("keeper", action.equals("greet") ? "ambient" : action.equals("work") ? WORK.getOrDefault(voice, "work_farmer") : action.equals("close") || action.equals("shut") ? "no" : action);
    }

    static SoundEvent keeper(String voice, String action) {
        synchronized (EVENTS) {
            return EVENTS.computeIfAbsent(id("keeper_" + voice, action), SoundEvent::createVariableRangeEvent);
        }
    }

    private static final Map<String, Map<ResourceLocation, String>> TABLES = new HashMap<>();
    private static final Map<ResourceLocation, SoundEvent> EVENTS = new HashMap<>();

    /** For one creature: the vanilla sound it would make, and the action name it gets instead ("ambient", "hurt"...). */
    static synchronized Map<ResourceLocation, String> table(String kind) {
        Map<ResourceLocation, String> t = TABLES.get(kind);
        if (t != null) return t;
        t = new LinkedHashMap<>();
        String base = BASE.get(kind);
        if (base != null) {
            String prefix = "entity." + base + ".";
            for (ResourceLocation id : ForgeRegistries.SOUND_EVENTS.getKeys()) {
                if (id.getNamespace().equals("minecraft") && id.getPath().startsWith(prefix)) t.put(id, id.getPath().substring(prefix.length()));
            }
            for (Map.Entry<String, String> x : EXTRA.getOrDefault(kind, Map.of()).entrySet()) t.put(new ResourceLocation("minecraft", x.getKey()), x.getValue());
        }
        // Sorted, so the list in the naming file reads well; the same on both sides.
        Map<ResourceLocation, String> sorted = new LinkedHashMap<>();
        t.entrySet().stream().sorted(Map.Entry.comparingByValue()).forEach(e -> sorted.put(e.getKey(), e.getValue()));
        TABLES.put(kind, sorted);
        return sorted;
    }

    /** The name a creature's sound plays under: nightblock:brute.ambient. */
    static ResourceLocation id(String kind, String action) {
        return new ResourceLocation(Nightblock.MODID, kind + "." + action);
    }

    /** The sound this creature should make instead of s: its own name for it, or s itself when it has none. */
    public static SoundEvent voice(Entity e, SoundEvent s) {
        if (s == null || e == null) return s;
        ResourceLocation type = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
        if (type == null || !type.getNamespace().equals(Nightblock.MODID) || !BASE.containsKey(type.getPath())) return s;
        String action = table(type.getPath()).get(s.getLocation());
        if (action == null) return s;
        ResourceLocation id = id(type.getPath(), action);
        synchronized (EVENTS) {
            return EVENTS.computeIfAbsent(id, SoundEvent::createVariableRangeEvent);
        }
    }
}
