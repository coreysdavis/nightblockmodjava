package dev.nightblock;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What each player earns and spends, day by day (0.117.0), so the shop's prices can be set from how the money really
 * comes in. At every dawn each player gets a line in &lt;game folder&gt;/nightblock/economy.csv: the night, how many
 * played it, the emeralds that came from kills (and kills by helpers), those that came any other way (chests, vaults,
 * the block, power-ups, selling), what was spent, and what is left in the pockets. A spreadsheet opens it.
 */
final class Ledger {
    private Ledger() {}

    private static final class Day {
        double kills;
        int spent;
        int heldBefore = -1;
    }

    private static final Map<UUID, Day> DAYS = new HashMap<>();

    static void earned(ServerPlayer p, double amount) {
        DAYS.computeIfAbsent(p.getUUID(), u -> new Day()).kills += amount;
    }

    static void spent(ServerPlayer p, int amount) {
        DAYS.computeIfAbsent(p.getUUID(), u -> new Day()).spent += amount;
    }

    /** A run starts: everybody from nothing. */
    static void reset() {
        DAYS.clear();
    }

    /** Dawn: a line for each player, then a fresh day. */
    static void dawn(int night, List<ServerPlayer> all) {
        StringBuilder sb = new StringBuilder();
        String when = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        for (ServerPlayer p : all) {
            Day d = DAYS.computeIfAbsent(p.getUUID(), u -> new Day());
            int held = Game.emeralds(p);
            int kills = (int) Math.round(d.kills);
            // Before the first dawn there is nothing to compare with: what they hold then counts as "other".
            int other = held - Math.max(0, d.heldBefore) + d.spent - kills;
            sb.append(when).append(',').append(night).append(',').append(all.size()).append(',').append(p.getGameProfile().getName())
                    .append(',').append(kills).append(',').append(other).append(',').append(d.spent).append(',').append(held).append('\n');
            Nightblock.LOG.info("Nightblock economy: night {} {}: kills {}, other {}, spent {}, holding {}", night, p.getGameProfile().getName(), kills, other, d.spent, held);
            d.kills = 0;
            d.spent = 0;
            d.heldBefore = held;
        }
        try {
            Path f = FMLPaths.GAMEDIR.get().resolve("nightblock").resolve("economy.csv");
            Files.createDirectories(f.getParent());
            if (!Files.exists(f)) Files.writeString(f, "time,night,players,player,from kills,from other,spent,holding\n", StandardCharsets.UTF_8);
            Files.writeString(f, sb, StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        } catch (IOException e) {
            Nightblock.LOG.warn("Nightblock: could not write economy.csv", e);
        }
    }
}
