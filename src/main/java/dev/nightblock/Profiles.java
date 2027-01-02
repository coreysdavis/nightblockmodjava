package dev.nightblock;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.UUID;

/**
 * Permanent per-player progress. Stored outside the world folder, in
 * <game folder>/nightblock/profiles/<uuid>.json, so it survives new worlds and new runs.
 * In singleplayer / open-to-LAN that is the host's .minecraft folder; on a dedicated server it is the server folder.
 */
public final class Profiles {
    private Profiles() {}

    public static class Profile {
        public String name = "";
        public int shards = 0;
        public int assist = 0;
        /** 0.180.0: their empty gun reloads by itself (AutoReload); the host's switch, next to the assist level but apart from it. */
        public boolean autoReload = false;
        public int bestNight = 0;
        public int totalKills = 0;
        public int runs = 0;
        /** Runs won (0.129.0: every boss beaten). */
        public int wins = 0;
        /** Stars earned towards the next prestige (Looks); -1: not counted yet, from before 0.142.0. How often; what was chosen; what is worn, by slot. */
        public int earned = -1;
        public int prestiges = 0;
        public LinkedHashSet<String> looks = new LinkedHashSet<>();
        public LinkedHashMap<String, String> wearing = new LinkedHashMap<>();
        /** 0.188.0: their outfit wears over the night (OutfitLife); their own choice, off until they turn it on. */
        public boolean outfitWear = false;
        public String loadout = "";
        public LinkedHashMap<String, Integer> upgrades = new LinkedHashMap<>();
        public LinkedHashSet<String> unlockedWeapons = new LinkedHashSet<>();
        /** 0.190.0: relic pets that are theirs for good (Pets.Kind ids). */
        public LinkedHashSet<String> pets = new LinkedHashSet<>();
        /** Hints this player has been shown, and how often (99: they have done the thing). */
        public LinkedHashMap<String, Integer> hints = new LinkedHashMap<>();

        public int level(String upgrade) {
            Integer v = upgrades.get(upgrade);
            return v == null ? 0 : v;
        }
    }

    private static final Map<UUID, Profile> CACHE = new HashMap<>();

    private static Path dir() {
        return FMLPaths.GAMEDIR.get().resolve("nightblock").resolve("profiles");
    }

    public static Profile get(ServerPlayer p) {
        Profile pr = get(p.getUUID());
        pr.name = p.getGameProfile().getName();
        refundRetired(p, pr);
        return pr;
    }

    /**
     * 0.110.0: a starting gun bought with stars that is no longer sold for stars (the bigger guns before 0.110.0) is
     * taken off the list and its stars come back, so nobody starts a run with a minigun.
     */
    private static void refundRetired(ServerPlayer p, Profile pr) {
        if (pr.unlockedWeapons.isEmpty()) return;
        int back = 0;
        List<String> names = new ArrayList<>();
        for (String id : pr.unlockedWeapons.toArray(new String[0])) {
            Integer old = Defaults.OLD_START_GUNS.get(id);
            NbConfig.WeaponDef d = Weapons.byId(id);
            if (old == null || d == null || d.shardCost > 0) continue;
            pr.unlockedWeapons.remove(id);
            if (id.equals(pr.loadout)) pr.loadout = "";
            back += old;
            names.add(d.name);
        }
        if (back == 0) return;
        pr.shards += back;
        save(p.getUUID());
        Game.tell(p, "Starting guns are handguns now: " + String.join(", ", names) + " came off your list, and their "
                + back + " stars came back to you.", net.minecraft.ChatFormatting.AQUA);
    }

    public static synchronized Profile get(UUID id) {
        return CACHE.computeIfAbsent(id, Profiles::read);
    }

    private static Profile read(UUID id) {
        Path f = dir().resolve(id + ".json");
        if (Files.exists(f)) {
            try (Reader r = Files.newBufferedReader(f)) {
                Profile p = NbConfig.GSON.fromJson(r, Profile.class);
                if (p != null) {
                    if (p.upgrades == null) p.upgrades = new LinkedHashMap<>();
                    if (p.unlockedWeapons == null) p.unlockedWeapons = new LinkedHashSet<>();
                    if (p.pets == null) p.pets = new LinkedHashSet<>();
                    if (p.loadout == null) p.loadout = "";
                    if (p.looks == null) p.looks = new LinkedHashSet<>();
                    if (p.wearing == null) p.wearing = new LinkedHashMap<>();
                    if (p.hints == null) p.hints = new LinkedHashMap<>();
                    return p;
                }
            } catch (Exception e) {
                Nightblock.LOG.error("Could not read profile {}", f, e);
            }
        }
        return new Profile();
    }

    public static synchronized void save(UUID id) {
        Profile p = CACHE.get(id);
        if (p == null) return;
        try {
            Files.createDirectories(dir());
            Path f = dir().resolve(id + ".json");
            Path tmp = dir().resolve(id + ".json.tmp");
            try (Writer w = Files.newBufferedWriter(tmp)) {
                NbConfig.GSON.toJson(p, w);
            }
            Files.move(tmp, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            Nightblock.LOG.error("Could not save profile {}", id, e);
        }
    }

    public static synchronized void saveAll() {
        for (UUID id : CACHE.keySet().toArray(new UUID[0])) save(id);
    }

    public static synchronized void clearCache() {
        CACHE.clear();
    }
}
