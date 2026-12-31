package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * DEV ONLY (excluded from the release jar): plays out the maps of many runs, a night a tick and with nobody in them, and logs
 * when each destination was due and when it came. The islands are really built, far off, so use a world to throw away. The maps start in
 * each zone by turns; a zone's gate opens every so many nights (PACE), and each structure counts as cleared by the next. Nothing is ever eaten by the Coil, so
 * these maps are fuller than a real run's. Started by /nb debug fitruns.
 */
public final class FitRuns {
    private final int from, to, nights, reach;
    private int run, night;
    private GameState gs;
    private long began;

    /** A gate opens every so many nights: by turns four maps at each pace. */
    private static final int[] PACE = {4, 2, 1};

    private FitRuns(int from, int to, int nights, int reach) {
        this.from = from;
        this.to = to;
        this.nights = nights;
        this.reach = reach;
        run = from - 1;
        night = nights;
    }

    /** Called reflectively from Commands. Runs from up to (not with) to; reach: Grid.ownRoad. */
    public static String start(MinecraftServer server, int from, int to, int nights, int reach) {
        FitRuns f = new FitRuns(from, to, nights, reach);
        f.began = System.currentTimeMillis();
        MinecraftForge.EVENT_BUS.register(f);
        return "Playing out " + (to - from) + " maps.";
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        ServerLevel level = e.getServer().overworld();
        int was = Grid.ownRoad;
        Grid.ownRoad = reach;
        try {
            step(level);
        } catch (RuntimeException ex) {
            Nightblock.LOG.error("FIT failed in run " + run + " night " + night, ex);
            night = nights;
        } finally {
            Grid.ownRoad = was;
            NbConfig.startAt(GameState.get(level).startZone);
        }
    }

    private void step(ServerLevel level) {
        if (night >= nights) {
            if (++run >= to) {
                Nightblock.LOG.info("FIT done in {} s", (System.currentTimeMillis() - began) / 1000);
                MinecraftForge.EVENT_BUS.unregister(this);
                return;
            }
            night = -1;
            NbConfig.startAt("");
            String[] zones = NbConfig.zones.stream().map(z -> z.name).filter(n -> !Dungeon.underground(n)).toArray(String[]::new);
            gs = new GameState();
            gs.initialized = gs.isVoid = gs.grid = gs.tieredSources = gs.variedStart = true;
            gs.run = run;
            gs.origin = new BlockPos(300_000 + run * 1500, NbConfig.settings.originY, 300_000 + reach * 3000 + 6000);
            gs.startZone = zones[run % zones.length];
        }
        NbConfig.startAt(gs.startZone);
        night++;
        gs.round = night;
        if (night > 0 && night % PACE[run / 4 % PACE.length] == 0) {
            for (GameState.Structure s : gs.structures) s.state = 2;
            Grid.forceOpen(level, gs);
        }
        Islands.afterNight(level, gs);
        for (int i = 0; i < NbConfig.zones.size(); i++) {
            NbConfig.ZoneDef z = NbConfig.zones.get(i);
            Integer since = i == 0 ? Integer.valueOf(0) : gs.zoneOpened.get(z.name);
            if (since == null || z.destinations == null) continue;
            for (NbConfig.DestinationDef d : z.destinations) {
                boolean here = Grid.hasSite(gs, d.name);
                if (here ? gs.placeNotes.containsKey("fit " + d.name) : night - since < d.afterNight) continue;
                if (here) gs.placeNotes.put("fit " + d.name, new java.util.ArrayList<>());
                if (here || night == nights) Nightblock.LOG.info("FIT reach {} run {} {} due {} {}", reach, run, d.name.replace(' ', '_'), since + d.afterNight, here ? "came " + night : "never");
            }
        }
    }
}
