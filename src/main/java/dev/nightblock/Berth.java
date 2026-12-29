package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Where things from outside come to (0.178.0): the Ferryman and the supply balloon land at the end of a road that runs
 * off into empty sky, another one each time, and not beside the block. Their place is kept loaded while they are there,
 * and it is on everybody's map and compass bar. Settings: deadEndArrivals, deadEndMin.
 */
final class Berth {
    private Berth() {}

    /** It lapses by itself half a minute after the last time it was asked for: long enough for them to be gone. */
    private static final TicketType<ChunkPos> TICKET = TicketType.create("nightblock_berth", Comparator.comparingLong(ChunkPos::toLong), 600);

    private static BlockPos last;

    /** The road's top block near an end of a road, at random; beside the block when there is none (or it is turned off). */
    static BlockPos pick(ServerLevel level, GameState gs, BlockPos not) {
        if (!NbConfig.settings.deadEndArrivals) return gs.origin;
        List<BlockPos> open = new ArrayList<>(), barred = new ArrayList<>();
        for (Grid.Spot s : Grid.barricadeSpots(gs, 1.0)) {
            BlockPos p = s.columns().get(s.columns().size() / 2);
            if (Sources.distance(gs, p) < NbConfig.settings.deadEndMin || not != null && p.distSqr(not) < 24 * 24 || Devour.hunts(level, gs, p)) continue;
            (gs.barricades.containsValue(s.key()) ? barred : open).add(p);
        }
        List<BlockPos> from = open.isEmpty() ? barred : open;
        if (from.isEmpty()) return gs.origin;
        Collections.shuffle(from, Game.RNG);
        BlockPos to = from.get(0).equals(last) && from.size() > 1 ? from.get(1) : from.get(0);   // never the same twice running
        last = to;
        return to;
    }

    static void hold(ServerLevel level, BlockPos at) {
        ChunkPos c = new ChunkPos(at);
        level.getChunkSource().addRegionTicket(TICKET, c, 3, c);
    }

    /** Whether whoever is there would be found there by now. */
    static boolean ready(ServerLevel level, BlockPos at) {
        return level.isPositionEntityTicking(at) && level.areEntitiesLoaded(ChunkPos.asLong(at));
    }

    /** "beside the block", or "at a road's end, 120 blocks north-east". */
    static String where(GameState gs, BlockPos at) {
        double dx = at.getX() - gs.origin.getX(), dz = at.getZ() - gs.origin.getZ();
        int far = (int) Math.round(Math.sqrt(dx * dx + dz * dz) / 10) * 10;
        if (far < 20) return "beside the block";
        String[] names = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};
        return "at a road's end, " + far + " blocks " + names[Mth.floor(Math.toDegrees(Math.atan2(dx, -dz)) / 45 + 8.5) & 7];
    }

    static void tick(ServerLevel level, GameState gs) {
        long gt = level.getGameTime();
        if (gt % 20 == 0) {
            if (gs.ferryAt != null) hold(level, gs.ferryAt);
            if (gs.balloonAt != null) hold(level, gs.balloonAt);
        }
        if (gt % 60 == 0) {
            show(level, gs, "Ferryman", gs.ferryAt);
            show(level, gs, "Balloon", gs.balloonAt);
        }
        if (gt % 200 == 0) {
            // The game's own wandering trader and pillager patrols have no part in this.
            boolean on = NbConfig.settings.vanillaVisitors;
            level.getGameRules().getRule(GameRules.RULE_DO_TRADER_SPAWNING).set(on, level.getServer());
            level.getGameRules().getRule(GameRules.RULE_DO_PATROL_SPAWNING).set(on, level.getServer());
        }
    }

    /** A ping that stands: sent again before it fades, with no sound and no word (MapClient.pinged). */
    private static void show(ServerLevel level, GameState gs, String name, BlockPos at) {
        if (at == null || !gs.grid) return;
        double cell = Grid.cell();
        Net.MapPinged m = new Net.MapPinged(MapClientNames.STANDING + name, (at.getX() - gs.origin.getX()) / cell, (at.getZ() - gs.origin.getZ()) / cell,
                Math.round((at.getY() - gs.origin.getY()) / (float) Grid.levelHeight()));
        for (ServerPlayer p : level.players()) Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), m);
    }

    /** What both sides know of it. */
    static final class MapClientNames {
        static final String STANDING = "\u0001";
    }
}
