package dev.nightblock;

import dev.nightblock.GameState.Tile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Paints each zone's biome onto its own pieces of the map (0.41.0), so that the grass, leaves, water, sky and haze
 * take the zone's colours, its motes drift on the air, and the Nightblock PSX shader can tell which zone the camera is
 * in (it reads the biome's "downfall", which is set to a code for each zone and is used for nothing else here).
 * <p>
 * A biome covers a cube of 4 x 4 x 4 blocks, not a whole chunk, so islands stacked over each other keep their own
 * zones. Each little cube takes the zone of the piece of the map {@link Grid#tileAt} says it is in, the same rule
 * the zone banner uses; cubes over the open void are left alone. New pieces are painted a couple at a time as they
 * drift in, and the chunks round them are sent to players again.
 */
final class ZoneBiomes {
    private ZoneBiomes() {}

    private static final Map<String, Optional<Holder<Biome>>> CACHE = new HashMap<>();
    private static final Map<String, String> DEFAULTS = Map.of(
            "the old road", "nightblock:old_road",
            "the cemetery", "nightblock:cemetery",
            "the sunken garden", "nightblock:sunken_garden",
            "the foundry", "nightblock:foundry",
            "the crypt", "nightblock:crypt");

    static void clear() {
        CACHE.clear();
    }

    /** What lies on the ground in each zone's biome (zones.json "groundEffect"), for the players' GroundMist. */
    static Map<ResourceLocation, Net.GroundEffect> groundEffects(ServerLevel level) {
        Map<ResourceLocation, Net.GroundEffect> out = new HashMap<>();
        for (NbConfig.ZoneDef z : NbConfig.zones) {
            if (z == null) continue;
            String zone = z == NbConfig.zones.get(0) ? "" : z.name;
            Optional<Holder<Biome>> h = biome(level, zone);
            if (h.isEmpty()) continue;
            Optional<ResourceKey<Biome>> key = h.get().unwrapKey();
            if (key.isEmpty() || out.containsKey(key.get().location())) continue;
            String kind = z.groundEffect == null ? "mist" : z.groundEffect.trim().toLowerCase(java.util.Locale.ROOT);
            int k = kind.equals("sand") ? Net.GroundEffect.SAND : kind.equals("none") || kind.equals("off") ? Net.GroundEffect.NONE : Net.GroundEffect.MIST;
            int rgb = -1;
            String c = z.groundColor == null ? "" : z.groundColor.trim();
            if (c.startsWith("#")) c = c.substring(1);
            if (c.length() == 6) {
                try {
                    rgb = Integer.parseInt(c, 16);
                } catch (NumberFormatException ignored) {}
            }
            out.put(key.get().location(), new Net.GroundEffect(k, (float) Math.max(0, Math.min(2, z.groundDensity)), rgb));
        }
        return out;
    }

    static void sendGround(net.minecraft.server.level.ServerPlayer p) {
        Net.sendGround(p, groundEffects(p.serverLevel()));
    }

    static void tick(ServerLevel level, GameState gs) {
        if (!gs.grid || level.getGameTime() % 20 != 7) return;
        if (gs.themed > gs.tiles.size()) gs.themed = 0;
        for (int n = 0; n < 2 && gs.themed < gs.tiles.size(); n++) {
            paint(level, gs, gs.tiles.get(gs.themed));
            gs.themed++;
            gs.setDirty();
        }
    }

    /** The biome of a zone ("" is the zone round the home block), or empty to leave the place as it is. */
    private static Optional<Holder<Biome>> biome(ServerLevel level, String zone) {
        return CACHE.computeIfAbsent(zone == null ? "" : zone, k -> {
            NbConfig.ZoneDef z = NbConfig.zone(k);
            String id = z == null ? "" : z.biome == null ? "" : z.biome.trim();
            if (id.isEmpty() && z != null) id = DEFAULTS.getOrDefault(z.name.toLowerCase(java.util.Locale.ROOT), "none");
            if (id.isEmpty() || id.equalsIgnoreCase("none")) return Optional.empty();
            ResourceLocation rl = ResourceLocation.tryParse(id);
            Optional<Holder<Biome>> h = rl == null ? Optional.empty()
                    : level.registryAccess().registryOrThrow(Registries.BIOME).getHolder(ResourceKey.create(Registries.BIOME, rl)).map(r -> r);
            if (h.isEmpty()) Nightblock.LOG.warn("Nightblock: zone {} names biome {}, which is not known: left as it is", k, id);
            return h;
        });
    }

    /** For the test map: a box in one zone's biome (null: none). Nothing is sent when it is that already. */
    static void paintBox(ServerLevel level, String zone, BlockPos a, BlockPos b) {
        Holder<Biome> voidBiome = level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.THE_VOID);
        Holder<Biome> to = zone == null ? voidBiome : biome(level, zone).orElse(voidBiome);
        List<ChunkAccess> changed = new ArrayList<>();
        for (int chx = a.getX() >> 4; chx <= b.getX() >> 4; chx++) {
            for (int chz = a.getZ() >> 4; chz <= b.getZ() >> 4; chz++) {
                LevelChunk ch = level.getChunk(chx, chz);
                boolean[] any = {false};
                ch.fillBiomesFromNoise((qx, qy, qz, sampler) -> {
                    int bx = QuartPos.toBlock(qx) + 2, by = QuartPos.toBlock(qy) + 2, bz = QuartPos.toBlock(qz) + 2;
                    Holder<Biome> was = ch.getNoiseBiome(qx, qy, qz);
                    if (bx < a.getX() || bx > b.getX() || bz < a.getZ() || bz > b.getZ() || by < a.getY() || by > b.getY() || was.equals(to)) return was;
                    any[0] = true;
                    return to;
                }, level.getChunkSource().randomState().sampler());
                if (!any[0]) continue;
                ch.setUnsaved(true);
                changed.add(ch);
            }
        }
        if (!changed.isEmpty()) level.getChunkSource().chunkMap.resendBiomesForChunks(changed);
    }

    /** Paints the zones round one piece of the map: a cell and a half every way, and a few levels up and down. */
    static void paint(ServerLevel level, GameState gs, Tile t) {
        int cell = Grid.cell(), lh = Grid.levelHeight();
        BlockPos c = Grid.centre(gs, t.cx, t.cz, t.level);
        int r = cell * 3 / 2 + 2;
        int x0 = c.getX() - r, x1 = c.getX() + r, z0 = c.getZ() - r, z1 = c.getZ() + r;
        int y0 = Math.max(level.getMinBuildHeight(), c.getY() - 3 * lh), y1 = Math.min(level.getMaxBuildHeight() - 1, c.getY() + 3 * lh);
        Holder<Biome> voidBiome = level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.THE_VOID);
        List<ChunkAccess> changed = new ArrayList<>();
        for (int chx = x0 >> 4; chx <= x1 >> 4; chx++) {
            for (int chz = z0 >> 4; chz <= z1 >> 4; chz++) {
                LevelChunk ch = level.getChunk(chx, chz);
                ch.fillBiomesFromNoise((qx, qy, qz, sampler) -> {
                    int bx = QuartPos.toBlock(qx) + 2, by = QuartPos.toBlock(qy) + 2, bz = QuartPos.toBlock(qz) + 2;
                    Holder<Biome> was = ch.getNoiseBiome(qx, qy, qz);
                    if (bx < x0 || bx > x1 || bz < z0 || bz > z1 || by < y0 || by > y1) return was;
                    Tile at = Grid.tileAt(gs, bx, by, bz);
                    if (at == null) return was;
                    return biome(level, at.in).orElse(voidBiome);
                }, level.getChunkSource().randomState().sampler());
                ch.setUnsaved(true);
                changed.add(ch);
            }
        }
        level.getChunkSource().chunkMap.resendBiomesForChunks(changed);
    }
}
