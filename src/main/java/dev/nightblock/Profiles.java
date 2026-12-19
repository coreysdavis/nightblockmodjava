package dev.nightblock;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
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
        public int bestNight = 0;
        public int totalKills = 0;
        public int runs = 0;
        public String loadout = "";
        public LinkedHashMap<String, Integer> upgrades = new LinkedHashMap<>();
        public LinkedHashSet<String> unlockedWeapons = new LinkedHashSet<>();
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
        return pr;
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
                    if (p.loadout == null) p.loadout = "";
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
