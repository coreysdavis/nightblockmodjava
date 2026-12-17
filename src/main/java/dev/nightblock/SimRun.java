package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * DEV ONLY (excluded from the release jar): plays a run with a stand-in player through the real game code and writes
 * a report. Each day the block is mined a set number of times and what comes out is tallied; each night the stand-in
 * "shoots" wave monsters at a damage per second of base + perNight * (night - 1). Started by /nb debug sim.
 */
public final class SimRun {
    private static SimRun current;

    private final int nights, blocksPerDay;
    private final double dpsBase, dpsPerNight;
    private ServerPlayer bot;
    private int night = 0;
    private boolean inDay = true;
    private int mined = 0;
    private long nightStart;
    private int tick;

    private final List<String> lines = new ArrayList<>();
    // per-day tallies
    private int chestEmeralds, chests, guns;
    private final Map<String, Integer> gunNames = new TreeMap<>();
    private int emeraldsBefore, shardsBefore;
    private long totalKillEmeralds, totalChestEmeralds;

    private SimRun(int nights, int blocksPerDay, double dpsBase, double dpsPerNight) {
        this.nights = nights;
        this.blocksPerDay = blocksPerDay;
        this.dpsBase = dpsBase;
        this.dpsPerNight = dpsPerNight;
    }

    /** Called reflectively from Commands. */
    public static String start(MinecraftServer server, int nights, int blocksPerDay, double dpsBase, double dpsPerNight) {
        if (current != null) return "A simulation is already running.";
        SimRun s = new SimRun(nights, blocksPerDay, dpsBase, dpsPerNight);
        s.bot = DebugBot.spawn(server, "Sim");
        current = s;
        MinecraftForge.EVENT_BUS.register(s);
        s.lines.add(String.format("Simulated run: %d nights, %d blocks mined per day, damage per second %.0f + %.0f x (night - 1)",
                nights, blocksPerDay, dpsBase, dpsPerNight));
        s.lines.add("night | mobs | boss | pack | night length s | kill emeralds | chest emeralds | chests | guns found | shards | total emeralds | arrivals");
        return "Simulation started.";
    }

    private ServerLevel level() {
        return bot.server.overworld();
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        tick++;
        ServerLevel level = level();
        GameState gs = GameState.get(level);
        if (!gs.initialized || !gs.players.containsKey(bot.getUUID())) return;
        if (tick % 100 == 1) {
            bot.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 255, false, false));
            bot.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 4, false, false));
            bot.getFoodData().setFoodLevel(20);
        }
        if (tick == 5) floor(level, gs.origin);
        if (tick < 40) return;

        if (inDay) {
            if (gs.roundActive) {
                // A night began on its own (dusk came before the mining was done).
                beginNight(level, gs);
                return;
            }
            if (mined < blocksPerDay) {
                if (!level.getBlockState(gs.origin).isAir()) {
                    if (level.getBlockState(gs.origin).is(Blocks.CHEST)) chests++;
                    level.destroyBlock(gs.origin, true, bot);
                    mined++;
                }
                collect(level, gs.origin);
                return;
            }
            collect(level, gs.origin);
            if (!gs.roundActive) Game.voteReady(bot);
            if (gs.roundActive) beginNight(level, gs);
            return;
        }

        // night
        if (gs.roundActive) {
            if (tick % 10 == 0) shoot(level, gs);
            if (tick - nightStart > 20 * 600) {
                lines.add("night " + (gs.round + 1) + ": not finished after 10 minutes, cleared by force");
                gs.toSpawn = 0;
                gs.bossToSpawn = 0;
                for (Mob m : Game.waveMobs(level)) m.discard();
            }
            return;
        }
        endNight(level, gs);
    }

    private void beginNight(ServerLevel level, GameState gs) {
        inDay = false;
        nightStart = tick;
        night = gs.round + 1;
    }

    private void endNight(ServerLevel level, GameState gs) {
        int killEmeralds = takeEmeralds() ;
        int shards = Profiles.get(bot).shards - shardsBefore;
        totalKillEmeralds += killEmeralds;
        totalChestEmeralds += chestEmeralds;
        boolean boss = NbConfig.settings.bossEvery > 0 && night % NbConfig.settings.bossEvery == 0;
        StringBuilder arrivals = new StringBuilder();
        if (!gs.islands.isEmpty()) {
            GameState.Island last = gs.islands.get(gs.islands.size() - 1);
            if (!lastIslandSeen.equals(last.name)) {
                arrivals.append("island ").append(last.name).append(" ");
                lastIslandSeen = last.name;
            }
        }
        if (!level.getEntities(ModMobs.SKY_BALLOON.get(), x -> true).isEmpty()) arrivals.append("balloon");
        lines.add(String.format("%5d | %4d | %4s | %4s | %14.0f | %13d | %14d | %6d | %10s | %6d | %14d | %s",
                night, gs.roundTotal, boss ? "yes" : "", Game.isPackNight(night) ? "yes" : "", (tick - nightStart) / 20.0,
                killEmeralds, chestEmeralds, chests, guns + (gunNames.isEmpty() ? "" : " " + gunNames), shards,
                totalKillEmeralds + totalChestEmeralds, arrivals.toString().trim()));
        chestEmeralds = 0;
        chests = 0;
        guns = 0;
        gunNames.clear();
        shardsBefore = Profiles.get(bot).shards;
        mined = 0;
        inDay = true;
        if (night >= nights) finish(gs);
    }

    private String lastIslandSeen = "";

    private void finish(GameState gs) {
        lines.add(String.format("Totals: %d emeralds from kills, %d from chests; %d shards; blocks placed in all: %d (phase now %s)",
                totalKillEmeralds, totalChestEmeralds, Profiles.get(bot).shards, gs.placed, OneBlock.phaseFor(gs.placed).name));
        try {
            Files.write(NbConfig.dir().resolve("sim-report.txt"), lines);
        } catch (Exception ex) {
            Nightblock.LOG.error("sim report", ex);
        }
        for (String l : lines) Nightblock.LOG.info("SIM {}", l);
        MinecraftForge.EVENT_BUS.unregister(this);
        current = null;
    }

    private void shoot(ServerLevel level, GameState gs) {
        double dps = dpsBase + dpsPerNight * (night - 1);
        List<? extends Mob> wave = Game.waveMobs(level);
        Mob target = null;
        double best = Double.MAX_VALUE;
        for (Mob m : wave) {
            if (!m.isAlive()) continue;
            double d = m.distanceToSqr(bot);
            if (d < best) {
                best = d;
                target = m;
            }
        }
        if (target == null) return;
        target.invulnerableTime = 0;
        target.hurt(level.damageSources().playerAttack(bot), (float) (dps / 2.0));
    }

    private int takeEmeralds() {
        int n = 0;
        for (int i = 0; i < bot.getInventory().getContainerSize(); i++) {
            ItemStack st = bot.getInventory().getItem(i);
            if (st.is(Items.EMERALD)) {
                n += st.getCount();
                bot.getInventory().setItem(i, ItemStack.EMPTY);
            }
        }
        return n;
    }

    private void collect(ServerLevel level, BlockPos o) {
        for (ItemEntity it : level.getEntitiesOfClass(ItemEntity.class, new AABB(o).inflate(4.0))) {
            ItemStack st = it.getItem();
            if (st.is(Items.EMERALD)) chestEmeralds += st.getCount();
            else if (Weapons.isWeapon(st)) {
                guns++;
                gunNames.merge(Weapons.of(st) == null ? "?" : Weapons.of(st).id, 1, Integer::sum);
            }
            it.discard();
        }
    }

    /** A built-up island around the block, as players would have: room for monsters to arrive and walk in. */
    private static void floor(ServerLevel level, BlockPos o) {
        for (int dx = -12; dx <= 12; dx++)
            for (int dz = -12; dz <= 12; dz++) {
                if (dx == 0 && dz == 0) continue;
                BlockPos p = o.offset(dx, 0, dz);
                if (level.getBlockState(p).isAir()) level.setBlockAndUpdate(p, Blocks.STONE.defaultBlockState());
            }
    }
}
