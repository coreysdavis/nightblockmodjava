package dev.nightblock;

import dev.nightblock.GameState.RunPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The look back after a run (0.49.0). When everyone is down, the run does not roll straight over into the next: each
 * player gets a screen with everybody's numbers (kills, downs, revives, emeralds) while the camera drifts slowly over the
 * map they built, and a Ready button. The next run begins when everyone is ready, or after postRunSeconds.
 * GameState.over keeps it across a restart; while it is set, nothing else in the game moves.
 */
final class PostRun {
    private PostRun() {}

    /** Players looking back, and whether each has pressed Ready. */
    private static final Map<UUID, Boolean> HELD = new LinkedHashMap<>();
    private static List<Net.PostRunRow> rows = new ArrayList<>();
    private static List<BlockPos> sights = new ArrayList<>();
    private static long endsAt = -1;

    /** The run just ended: gather its numbers and hold everyone here. False when the screen is turned off. */
    static boolean start(ServerLevel level, GameState gs, List<ServerPlayer> all) {
        if (!NbConfig.settings.postRunScreen) return false;
        gs.over = true;
        gs.roundActive = false;
        gs.setDirty();
        // Daylight, to see it all by.
        long t = level.getDayTime();
        level.setDayTime(t - (t % 24000L) + 24000L + Game.morning());
        gather(level, gs);
        endsAt = -1;
        for (ServerPlayer p : all) hold(p, level, gs);
        return true;
    }

    private static void gather(ServerLevel level, GameState gs) {
        rows = new ArrayList<>();
        for (Map.Entry<UUID, RunPlayer> e : gs.players.entrySet()) {
            RunPlayer rp = e.getValue();
            ServerPlayer on = level.getServer().getPlayerList().getPlayer(e.getKey());
            String name = on != null ? on.getGameProfile().getName()
                    : level.getServer().getProfileCache() == null ? "?" : level.getServer().getProfileCache().get(e.getKey()).map(g -> g.getName()).orElse("?");
            rows.add(new Net.PostRunRow(name, rp.kills, rp.downs, rp.revives, (int) Math.floor(rp.emeralds), false));
        }
        rows.sort(Comparator.comparingInt(Net.PostRunRow::kills).reversed());
        // What the camera looks at: home first, then the tiles and islands nearest it.
        sights = new ArrayList<>();
        sights.add(gs.origin);
        List<BlockPos> more = new ArrayList<>();
        for (GameState.Tile t : gs.tiles) more.add(Grid.centre(gs, t.cx, t.cz, t.level));
        more.removeIf(b -> b.distSqr(gs.origin) < 4);
        more.sort(Comparator.comparingDouble(b -> b.distSqr(gs.origin)));
        for (BlockPos b : more) {
            if (sights.size() >= 10) break;
            sights.add(b);
        }
    }

    private static void hold(ServerPlayer p, ServerLevel level, GameState gs) {
        if (p.isCreative() || HELD.containsKey(p.getUUID())) return;
        HELD.put(p.getUUID(), false);
        // join() puts them back on their feet in survival when the next run starts.
        p.getPersistentData().putBoolean(Game.DOWNED, true);
        p.setGameMode(GameType.SPECTATOR);
        // Up out of the camera's way; the chunks around them are the ones it can show.
        p.teleportTo(level, gs.origin.getX() + 0.5, gs.origin.getY() + 45, gs.origin.getZ() + 0.5, 0F, 90F);
    }

    static void tick(ServerLevel level, GameState gs, List<ServerPlayer> all) {
        long gt = level.getGameTime();
        if (rows.isEmpty() && !gs.players.isEmpty()) gather(level, gs);   // a restart in the middle of it
        if (endsAt < 0) endsAt = gt + Math.max(5, NbConfig.settings.postRunSeconds) * 20L;
        boolean fresh = false;
        for (ServerPlayer p : all) {
            if (!p.isCreative() && !HELD.containsKey(p.getUUID())) {
                hold(p, level, gs);
                fresh = true;
            }
        }
        boolean anyone = false, allReady = true;
        for (ServerPlayer p : all) {
            Boolean r = HELD.get(p.getUUID());
            if (r == null) continue;
            anyone = true;
            if (!r) allReady = false;
        }
        if (!NbConfig.settings.postRunScreen || (anyone && allReady) || gt >= endsAt || (!anyone && !all.isEmpty())) {
            release(level, gs, all);
            return;
        }
        if (fresh || gt % 20 == 0) send(level, gs, all, true);
    }

    /** A player pressed (or un-pressed) Ready. */
    static void ready(ServerPlayer p, boolean ready) {
        if (!HELD.containsKey(p.getUUID())) return;
        HELD.put(p.getUUID(), ready);
        ServerLevel level = p.server.overworld();
        send(level, GameState.get(level), new ArrayList<>(p.server.getPlayerList().getPlayers()), true);
    }

    private static void release(ServerLevel level, GameState gs, List<ServerPlayer> all) {
        HELD.clear();
        rows = new ArrayList<>();
        endsAt = -1;
        send(level, gs, all, false);
        Game.nextRun(level, gs);
    }

    private static void send(ServerLevel level, GameState gs, List<ServerPlayer> all, boolean open) {
        int seconds = endsAt < 0 ? 0 : (int) Math.max(0, (endsAt - level.getGameTime()) / 20);
        List<Net.PostRunRow> out = new ArrayList<>();
        for (Net.PostRunRow r : rows) {
            boolean ready = false;
            for (ServerPlayer p : all) if (p.getGameProfile().getName().equals(r.name())) ready = Boolean.TRUE.equals(HELD.get(p.getUUID()));
            out.add(new Net.PostRunRow(r.name(), r.kills(), r.downs(), r.revives(), r.emeralds(), ready));
        }
        String title = "", line = "";
        if ("extracted".equals(gs.ending)) {
            int keys = Ferryman.keys(gs);
            title = "YOU GOT AWAY";
            line = "The Ferryman took you home on night " + (gs.round + 1) + ", with " + keys + (keys == 1 ? " key" : " keys");
        } else if ("coil_won".equals(gs.ending)) {
            title = "THE COIL IS SLAIN";
            line = "You killed the Coil on night " + (gs.round + 1);
        } else if ("coil_lost".equals(gs.ending)) {
            title = "THE COIL HAS YOU";
            line = "It got the whole team on night " + (gs.round + 1);
        }
        Net.PostRun msg = new Net.PostRun(open, gs.round, gs.placed, gs.tiles.size(), seconds, out, sights, gs.won, title, line);
        for (ServerPlayer p : all) {
            // The night is over: no more gloom over the fly-by (the game's own tick, which would say so, is held).
            if (open) Net.sendMood(p, 0, gs.round + 1);
            Net.sendPostRun(p, msg);
        }
    }
}
