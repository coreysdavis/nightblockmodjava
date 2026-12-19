package dev.nightblock;

import dev.nightblock.GameState.Tile;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * The Coil feeds (0.45.0). Now and then, at a dawn from night devourFromNight on, it marks a piece of the map - one
 * island or road piece, or a few side by side - and dives under the clouds. The marked ground shows it: souls rising
 * off its edges, a red haze, a rumble that grows; the chat warns. When the time is up it comes up from below, jaws
 * open, and swallows the marked pieces whole: every block and everything standing on them. What is left is a gap for
 * the players to bridge, and room on the map for new pieces to drift into.
 *
 * Players swallowed are downed (no revive marker they could reach); swallowed during a night, they lose what they
 * carry. Islands eaten come back to be dealt again after devourReturnNights; source blocks eaten grow back in their
 * old spot after devourSourceReturnTicks (a full day). The home island, Star Isle, structures and locked gates are
 * never eaten. When the map has no room left for a piece the game needs, the next dawn's feeding is a sure thing.
 */
final class Devour extends SavedData {
    private static final String ID = "nightblock_devour";
    private static final Random RNG = new Random();

    // ---------------------------------------------------------------- saved state (one run's)

    int run = -1;
    /** Marked pieces, as tile keys "cx,cz,level". */
    final List<String> marked = new ArrayList<>();
    long markAt = -1, biteAt = -1, markedAt = -1;
    int lastRound = -100;
    boolean needed;
    /** Island designs eaten, and the night after which they may be dealt again. */
    final Map<String, Integer> eaten = new HashMap<>();
    /** Source blocks eaten: where, and the game time they grow back. */
    final List<long[]> sourcesBack = new ArrayList<>();
    // transient: the bite in progress
    private List<AABB> boxes = List.of();
    private List<long[]> eatingLayers = new ArrayList<>();
    private boolean deepSent, warned30, warned10;

    static Devour get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(Devour::load, Devour::new, ID);
    }

    private static Devour load(CompoundTag t) {
        Devour d = new Devour();
        d.run = t.getInt("run");
        for (Tag x : t.getList("marked", Tag.TAG_STRING)) d.marked.add(x.getAsString());
        d.markAt = t.getLong("markAt");
        d.biteAt = t.getLong("biteAt");
        d.markedAt = t.getLong("markedAt");
        d.lastRound = t.getInt("lastRound");
        d.needed = t.getBoolean("needed");
        CompoundTag e = t.getCompound("eaten");
        for (String k : e.getAllKeys()) d.eaten.put(k, e.getInt(k));
        long[] s = t.getLongArray("sourcesBack");
        for (int i = 0; i + 1 < s.length; i += 2) d.sourcesBack.add(new long[]{s[i], s[i + 1]});
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        t.putInt("run", run);
        ListTag m = new ListTag();
        for (String k : marked) m.add(net.minecraft.nbt.StringTag.valueOf(k));
        t.put("marked", m);
        t.putLong("markAt", markAt);
        t.putLong("biteAt", biteAt);
        t.putLong("markedAt", markedAt);
        t.putInt("lastRound", lastRound);
        t.putBoolean("needed", needed);
        CompoundTag e = new CompoundTag();
        eaten.forEach(e::putInt);
        t.put("eaten", e);
        long[] s = new long[sourcesBack.size() * 2];
        for (int i = 0; i < sourcesBack.size(); i++) {
            s[2 * i] = sourcesBack.get(i)[0];
            s[2 * i + 1] = sourcesBack.get(i)[1];
        }
        t.putLongArray("sourcesBack", s);
        return t;
    }

    /** This run's state; a new run starts it fresh. */
    private static Devour of(ServerLevel level, GameState gs) {
        Devour d = get(level);
        if (d.run != gs.run) {
            d.run = gs.run;
            d.marked.clear();
            d.markAt = d.biteAt = -1;
            d.lastRound = -100;
            d.needed = false;
            d.eaten.clear();
            d.sourcesBack.clear();
            d.boxes = List.of();
            d.eatingLayers.clear();
            d.setDirty();
        }
        return d;
    }

    // ---------------------------------------------------------------- hooks from the rest of the game

    /** Eaten lately: the island counts as placed, so it is not dealt again until its nights are up. */
    static boolean resting(GameState gs, String island) {
        Devour d = current;
        if (d == null || d.run != gs.run) return false;
        Integer until = d.eaten.get(island);
        return until != null && gs.round < until;
    }

    /** The map has no room for a piece the game needs: the Coil will make some. */
    static void noRoom(ServerLevel level, GameState gs) {
        if (!NbConfig.settings.devour || !NbConfig.settings.devourWhenNoRoom) return;
        Devour d = of(level, gs);
        if (!d.needed) {
            d.needed = true;
            d.setDirty();
        }
    }

    @Nullable
    private static Devour current;

    /** At dawn: perhaps it means to feed today. */
    static void dawn(ServerLevel level, GameState gs) {
        NbConfig.Settings s = NbConfig.settings;
        Devour d = of(level, gs);
        current = d;
        if (!s.devour || !gs.grid || d.markAt >= 0 || !d.marked.isEmpty()) return;
        boolean due = d.needed || gs.round >= s.devourFromNight && gs.round - d.lastRound >= s.devourEveryNights && RNG.nextDouble() < s.devourChance;
        if (!due) return;
        // Some time into the day, so nobody wakes into a countdown.
        d.markAt = level.getGameTime() + 600 + RNG.nextInt(Math.max(1, s.devourMarkWithinTicks));
        d.setDirty();
    }

    // ---------------------------------------------------------------- ticking

    static void tick(ServerLevel level, GameState gs) {
        if (!gs.initialized) return;
        Devour d = of(level, gs);
        current = d;
        long now = level.getGameTime();
        // Source blocks it ate grow back where they were, a day later.
        if (now % 20 == 0 && !d.sourcesBack.isEmpty()) {
            for (int i = d.sourcesBack.size() - 1; i >= 0; i--) {
                long[] sb = d.sourcesBack.get(i);
                if (now < sb[1]) continue;
                BlockPos p = BlockPos.of(sb[0]);
                if (!level.isLoaded(p)) continue;
                d.sourcesBack.remove(i);
                if (!gs.sources.contains(sb[0])) Structures.source(level, gs, p);
                Game.broadcast(level, "A source block has grown back where the Coil fed.", ChatFormatting.GREEN);
                d.setDirty();
            }
        }
        if (!NbConfig.settings.devour) return;
        if (d.markAt >= 0 && d.marked.isEmpty() && now >= d.markAt) mark(level, gs, d, now);
        if (d.marked.isEmpty()) return;
        List<Tile> tiles = tiles(gs, d);
        if (tiles.isEmpty()) {
            clear(d);
            return;
        }
        if (d.boxes.isEmpty()) d.boxes = boxes(gs, tiles);
        long bite = d.biteAt;
        if (now < bite) warn(level, gs, d, tiles, now);
        else biting(level, gs, d, tiles, now - bite);
    }

    private static void clear(Devour d) {
        d.marked.clear();
        d.markAt = d.biteAt = -1;
        d.boxes = List.of();
        d.eatingLayers.clear();
        d.deepSent = d.warned30 = d.warned10 = false;
        d.setDirty();
    }

    // ---------------------------------------------------------------- choosing

    private static String key(Tile t) {
        return t.cx + "," + t.cz + "," + t.level;
    }

    private static List<Tile> tiles(GameState gs, Devour d) {
        List<Tile> out = new ArrayList<>();
        for (Tile t : gs.tiles) if (d.marked.contains(key(t))) out.add(t);
        return out;
    }

    static boolean edible(GameState gs, Tile t) {
        if (t.cx == 0 && t.cz == 0 && t.level == 0) return false;          // home
        switch (t.kind) {
            case "hall", "elbow", "tee", "cross", "stairs", "room" -> {}
            default -> { return false; }                                    // home, structures and their grounds
        }
        if (t.gate >= 0 && !t.opened) return false;                          // a locked gate keeps a zone's way in
        if (t.island != null && t.island.toLowerCase(java.util.Locale.ROOT).contains("star isle")) return false;
        // Nothing next to home: the home island keeps a way off it.
        return Math.abs(t.cx) + Math.abs(t.cz) > 1 || t.level != 0;
    }

    private static void mark(ServerLevel level, GameState gs, Devour d, long now) {
        NbConfig.Settings s = NbConfig.settings;
        d.markAt = -1;
        List<Tile> pool = new ArrayList<>();
        for (Tile t : gs.tiles) if (edible(gs, t)) pool.add(t);
        if (pool.isEmpty()) {
            d.setDirty();
            return;
        }
        // Rather far from home than near, and rather where nobody is standing.
        pool.sort((a, b) -> Integer.compare(Math.abs(b.cx) + Math.abs(b.cz), Math.abs(a.cx) + Math.abs(a.cz)));
        Tile start = pool.get(RNG.nextInt(Math.max(1, (pool.size() + 1) / 2)));
        int want = 1 + RNG.nextInt(Math.max(1, s.devourMaxTiles));
        List<Tile> pick = new ArrayList<>(List.of(start));
        for (int round = 0; round < 8 && pick.size() < want; round++) {
            for (Tile t : pool) {
                if (pick.size() >= want || pick.contains(t)) continue;
                for (Tile p : pick) {
                    if (t.level == p.level && Math.abs(t.cx - p.cx) + Math.abs(t.cz - p.cz) == 1) {
                        pick.add(t);
                        break;
                    }
                }
            }
        }
        for (Tile t : pick) d.marked.add(key(t));
        d.biteAt = now + Math.max(20, s.devourWarnSeconds) * 20L;
        d.markedAt = now;
        d.boxes = boxes(gs, pick);
        d.deepSent = d.warned30 = d.warned10 = false;
        d.setDirty();
        BlockPos c = middle(gs, pick);
        Game.broadcast(level, "The Coil has marked " + names(gs, pick) + " " + where(gs, c) + "! It is diving under the clouds. "
                + "Get off before it rises: in " + s.devourWarnSeconds / 60 + ":" + String.format("%02d", s.devourWarnSeconds % 60) + ".", ChatFormatting.DARK_RED);
        // Everybody looks up: its head, in that quarter of the sky, turned to stare.
        Game.sighting(level.getServer(), 2, bearing(gs, c));
        level.playSound(null, c, SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 8.0F, 0.5F);
    }

    private static String names(GameState gs, List<Tile> tiles) {
        List<String> n = new ArrayList<>();
        int roads = 0;
        for (Tile t : tiles) {
            if (t.kind.equals("room") && t.island != null && !t.island.isEmpty()) {
                if (!n.contains(t.island)) n.add(t.island);
            } else roads++;
        }
        if (roads > 0) n.add(roads == 1 ? "a piece of road" : roads + " pieces of road");
        return String.join(" and ", n);
    }

    private static String where(GameState gs, BlockPos c) {
        int dx = c.getX() - gs.origin.getX(), dz = c.getZ() - gs.origin.getZ();
        int dist = (int) Math.sqrt((double) dx * dx + (double) dz * dz);
        String ns = dz < -dist / 3 ? "north" : dz > dist / 3 ? "south" : "", ew = dx > dist / 3 ? "east" : dx < -dist / 3 ? "west" : "";
        String dir = ns.isEmpty() ? ew : ew.isEmpty() ? ns : ns + "-" + ew;
        return "(" + dist + " blocks " + (dir.isEmpty() ? "away" : "to the " + dir) + " of home)";
    }

    /** Compass bearing from home, as /nb coil takes it (0 south, 90 west, 180 north, 270 east). */
    private static float bearing(GameState gs, BlockPos c) {
        double dx = c.getX() - gs.origin.getX(), dz = c.getZ() - gs.origin.getZ();
        float deg = (float) Math.toDegrees(Math.atan2(-dx, dz));
        return (deg % 360 + 360) % 360;
    }

    static BlockPos middle(GameState gs, List<Tile> tiles) {
        long x = 0, y = 0, z = 0;
        for (Tile t : tiles) {
            BlockPos c = Grid.centre(gs, t.cx, t.cz, t.level);
            x += c.getX();
            y += c.getY();
            z += c.getZ();
        }
        int n = Math.max(1, tiles.size());
        return new BlockPos((int) (x / n), (int) (y / n), (int) (z / n));
    }

    /** Everything that is the piece: its cell, and for an island the island and its stepping stones. */
    private static List<AABB> boxes(GameState gs, List<Tile> tiles) {
        List<AABB> out = new ArrayList<>();
        int half = Grid.cell() / 2, lh = Grid.levelHeight();
        for (Tile t : tiles) {
            BlockPos c = Grid.centre(gs, t.cx, t.cz, t.level);
            int top = c.getY() + lh * (t.kind.equals("stairs") ? 2 : 1) + 10;
            out.add(new AABB(c.getX() - half, c.getY() - 16, c.getZ() - half, c.getX() + half, top, c.getZ() + half));
            if (t.kind.equals("room")) {
                GameState.Island isl = island(gs, t.island);
                if (isl != null) {
                    int r = isl.reach + 3;
                    out.add(new AABB(isl.center.getX() - r, isl.center.getY() - isl.radius - 9, isl.center.getZ() - r,
                            isl.center.getX() + r + 1, isl.center.getY() + 12, isl.center.getZ() + r + 1));
                }
            }
        }
        return out;
    }

    @Nullable
    private static GameState.Island island(GameState gs, String name) {
        if (name == null || name.isEmpty()) return null;
        for (GameState.Island i : gs.islands) if (i.name.equals(name)) return i;
        return null;
    }

    private static boolean inside(List<AABB> boxes, double x, double y, double z) {
        for (AABB b : boxes) if (x >= b.minX && x < b.maxX && y >= b.minY && y < b.maxY && z >= b.minZ && z < b.maxZ) return true;
        return false;
    }

    // ---------------------------------------------------------------- the countdown, in the world

    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(0.55F, 0.05F, 0.08F), 2.4F);

    private static void warn(ServerLevel level, GameState gs, Devour d, List<Tile> tiles, long now) {
        NbConfig.Settings s = NbConfig.settings;
        long total = Math.max(20, d.biteAt - d.markedAt);
        long left = d.biteAt - now;
        float p = Mth.clamp(1 - left / (float) total, 0, 1);
        if (now % 5 == 0) {
            for (Tile t : tiles) {
                BlockPos c = Grid.centre(gs, t.cx, t.cz, t.level);
                int half = Grid.cell() / 2;
                // Souls rising off the edges and up through the ground, more and faster as it comes.
                int n = 2 + (int) (p * p * 22);
                for (int i = 0; i < n; i++) {
                    double x = c.getX() + (RNG.nextDouble() * 2 - 1) * half, z = c.getZ() + (RNG.nextDouble() * 2 - 1) * half;
                    level.sendParticles(ParticleTypes.SOUL, x, c.getY() - 4 + RNG.nextDouble() * 6, z, 1, 0.1, 0.4, 0.1, 0.02 + 0.06 * p);
                }
                // A red haze over it, thickening.
                for (int i = 0; i < 1 + (int) (p * 8); i++) {
                    double x = c.getX() + (RNG.nextDouble() * 2 - 1) * half, z = c.getZ() + (RNG.nextDouble() * 2 - 1) * half;
                    level.sendParticles(RED, x, c.getY() + 1 + RNG.nextDouble() * 3, z, 1, 0.3, 0.2, 0.3, 0);
                }
            }
        }
        BlockPos c = middle(gs, tiles);
        // A rumble from underneath that comes closer together and louder.
        int every = (int) Mth.lerp(p, 120, 22);
        if (now % every == 0) {
            level.playSound(null, c.below(20), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 2.0F + 6.0F * p, 0.5F);
            if (p > 0.5F) level.playSound(null, c.below(24), SoundEvents.ELDER_GUARDIAN_AMBIENT, SoundSource.HOSTILE, 3.0F * p, 0.5F);
        }
        if (p > 0.55F && !d.deepSent) {
            // It passes below: the length of it, sliding under the clouds towards the marked ground.
            d.deepSent = true;
            Game.sighting(level.getServer(), 1, bearing(gs, c));
        }
        if (left <= 600 && !d.warned30) {
            d.warned30 = true;
            Game.broadcast(level, "The clouds under " + names(gs, tiles) + " are churning. 30 seconds.", ChatFormatting.RED);
        }
        if (left <= 200 && !d.warned10) {
            d.warned10 = true;
            Game.broadcast(level, "It is rising. Get off " + names(gs, tiles) + "!", ChatFormatting.DARK_RED);
            for (ServerPlayer pl : level.players()) if (inside(d.boxes, pl.getX(), pl.getY(), pl.getZ()))
                pl.displayClientMessage(net.minecraft.network.chat.Component.literal("GET OFF THIS ISLAND!").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), true);
        }
    }

    // ---------------------------------------------------------------- the bite

    /** Ticks from the bite's start: it rises (jaws open) until SNAP, snaps shut, swallows, and sinks away. */
    static final int SNAP = 50, GONE = 150;

    private static void biting(ServerLevel level, GameState gs, Devour d, List<Tile> tiles, long t) {
        BlockPos c = middle(gs, tiles);
        if (t == 0) {
            int radius = 0;
            for (AABB b : d.boxes) radius = Math.max(radius, (int) Math.max(Math.abs(b.maxX - c.getX()), Math.abs(b.minX - c.getX())));
            for (AABB b : d.boxes) radius = Math.max(radius, (int) Math.max(Math.abs(b.maxZ - c.getZ()), Math.abs(b.minZ - c.getZ())));
            int bottom = Integer.MAX_VALUE, top = Integer.MIN_VALUE;
            for (AABB b : d.boxes) {
                bottom = Math.min(bottom, (int) b.minY);
                top = Math.max(top, (int) b.maxY);
            }
            for (ServerPlayer p : level.players()) Net.sendDevour(p, c, radius, bottom, top);
            level.playSound(null, c.below(10), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 10.0F, 0.5F);
        }
        if (t == SNAP - 8) level.playSound(null, c, SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 12.0F, 0.5F);
        if (t == SNAP) {
            level.playSound(null, c, SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.HOSTILE, 12.0F, 0.5F);
            level.playSound(null, c, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 8.0F, 0.6F);
            swallow(level, gs, d);
            // The blocks go in layers over the next ticks, top down, so no one tick has to do it all.
            d.eatingLayers.clear();
            for (AABB b : d.boxes) for (int y = (int) b.maxY; y >= (int) b.minY; y--) d.eatingLayers.add(new long[]{d.boxes.indexOf(b), y});
            d.eatingLayers.sort((a, b) -> Long.compare(b[1], a[1]));
        }
        if (t >= SNAP && !d.eatingLayers.isEmpty()) {
            int per = Math.max(1, d.eatingLayers.size() / 24 + 1);
            for (int i = 0; i < per && !d.eatingLayers.isEmpty(); i++) {
                long[] layer = d.eatingLayers.remove(0);
                eatLayer(level, d.boxes.get((int) layer[0]), (int) layer[1]);
            }
        }
        if (t >= GONE && d.eatingLayers.isEmpty()) finish(level, gs, d, tiles);
    }

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private static void eatLayer(ServerLevel level, AABB b, int y) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = (int) Math.floor(b.minX); x < (int) Math.ceil(b.maxX); x++) {
            for (int z = (int) Math.floor(b.minZ); z < (int) Math.ceil(b.maxZ); z++) {
                p.set(x, y, z);
                if (!level.isLoaded(p) || level.getBlockState(p).isAir()) continue;
                level.removeBlockEntity(p);
                level.setBlock(p, AIR, 2 | 16);
            }
        }
    }

    /** Everything standing on the marked pieces goes down with them. */
    private static void swallow(ServerLevel level, GameState gs, Devour d) {
        List<Entity> in = new ArrayList<>();
        for (AABB b : d.boxes) for (Entity e : level.getEntities((Entity) null, b.inflate(0.5, 4, 0.5), e -> true)) if (!in.contains(e)) in.add(e);
        for (Entity e : in) {
            if (e instanceof ServerPlayer p) {
                if (p.isSpectator() || p.isCreative()) continue;
                boolean night = gs.roundActive;
                if (night) {
                    p.getInventory().clearContent();
                    p.containerMenu.broadcastChanges();
                }
                Game.broadcast(level, p.getGameProfile().getName() + " was swallowed whole" + (night ? ", and everything they carried with them." : "."), ChatFormatting.DARK_RED);
                Game.down(p, gs);
                continue;
            }
            // Pets and wardens bolt to their owner if they can.
            UUID owner = e instanceof TamableAnimal ta ? ta.getOwnerUUID() : e instanceof Wardens.Warden w ? w.ownerId() : null;
            if (owner != null) {
                ServerPlayer o = level.getServer().getPlayerList().getPlayer(owner);
                if (o != null && !inside(d.boxes, o.getX(), o.getY(), o.getZ())) {
                    e.teleportTo(o.getX(), o.getY(), o.getZ());
                    continue;
                }
            }
            e.discard();
        }
    }

    private static void finish(ServerLevel level, GameState gs, Devour d, List<Tile> tiles) {
        NbConfig.Settings s = NbConfig.settings;
        String what = names(gs, tiles);
        // The map forgets the pieces; what stood on them is remembered so it can come back.
        int removedBefore = 0;
        for (Tile t : tiles) {
            int idx = gs.tiles.indexOf(t);
            if (idx >= 0 && idx < gs.themed) removedBefore++;
        }
        gs.tiles.removeAll(tiles);
        gs.themed = Math.max(0, gs.themed - removedBefore);
        for (int i = gs.islands.size() - 1; i >= 0; i--) {
            GameState.Island isl = gs.islands.get(i);
            if (!inside(d.boxes, isl.center.getX() + 0.5, isl.center.getY() + 0.5, isl.center.getZ() + 0.5)) continue;
            gs.islands.remove(i);
            d.eaten.put(isl.name, gs.round + Math.max(0, s.devourReturnNights));
            Areas.removeRun(level.getServer(), isl.name + " shop");
        }
        gs.boards.keySet().removeIf(p -> inside(d.boxes, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5));
        if (gs.box != null && inside(d.boxes, gs.box.getX() + 0.5, gs.box.getY() + 0.5, gs.box.getZ() + 0.5)) gs.box = null;
        for (int i = gs.sources.size() - 1; i >= 0; i--) {
            BlockPos p = BlockPos.of(gs.sources.get(i));
            if (!inside(d.boxes, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5)) continue;
            gs.sources.remove(i);
            d.sourcesBack.add(new long[]{p.asLong(), level.getGameTime() + Math.max(20, s.devourSourceReturnTicks)});
        }
        gs.setDirty();
        d.lastRound = gs.round;
        d.needed = false;
        clear(d);
        Game.broadcast(level, "The Coil has devoured " + what + ". Where it stood there is only sky.", ChatFormatting.DARK_RED);
    }

    // ---------------------------------------------------------------- commands

    /** /nb devour: mark now, with a short countdown (seconds; 0: the setting's). */
    static String force(ServerLevel level, GameState gs, int seconds) {
        Devour d = of(level, gs);
        if (!d.marked.isEmpty()) {
            d.biteAt = Math.min(d.biteAt, level.getGameTime() + Math.max(1, seconds) * 20L);
            d.setDirty();
            return "It is already coming: the bite is brought forward.";
        }
        int keep = NbConfig.settings.devourWarnSeconds;
        if (seconds > 0) NbConfig.settings.devourWarnSeconds = Math.max(20, seconds);
        mark(level, gs, d, level.getGameTime());
        NbConfig.settings.devourWarnSeconds = keep;
        return d.marked.isEmpty() ? "Nothing on the map it could eat." : "Marked " + d.marked + ".";
    }
}
