package dev.nightblock;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/**
 * /nb fix (0.177.0): what a server's operator needs to get a run going again that has got stuck, without a restart and
 * without the debug commands. They work from the console too. Only who asked is answered; each use is in the log.
 */
final class Repair {
    private Repair() {}

    static LiteralArgumentBuilder<CommandSourceStack> command() {
        return literal("fix").requires(s -> s.hasPermission(2))
                .executes(c -> say(c, report(level(c), GameState.get(level(c))), false))
                .then(literal("key").executes(c -> key(c, 1))
                        .then(argument("count", IntegerArgumentType.integer(1, 10)).executes(c -> key(c, IntegerArgumentType.getInteger(c, "count")))))
                .then(literal("gate").then(argument("zone", StringArgumentType.greedyString())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Grid.lockedZones(GameState.get(level(c))), b))
                        .executes(c -> say(c, gate(level(c), GameState.get(level(c)), StringArgumentType.getString(c, "zone")), true))))
                .then(literal("zone").then(argument("zone", StringArgumentType.greedyString())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(GameState.get(level(c)).zoneOpened.keySet(), b))
                        .executes(c -> say(c, zone(level(c), GameState.get(level(c)), StringArgumentType.getString(c, "zone")), true))))
                .then(literal("beaten").then(argument("structure", StringArgumentType.greedyString())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(standing(GameState.get(level(c))), b))
                        .executes(c -> say(c, beaten(level(c), GameState.get(level(c)), StringArgumentType.getString(c, "structure")), true))))
                .then(literal("fight").executes(c -> say(c, fight(level(c), GameState.get(level(c))), true)))
                .then(literal("player").then(argument("players", EntityArgument.players()).executes(c -> {
                    StringBuilder b = new StringBuilder();
                    for (ServerPlayer p : EntityArgument.getPlayers(c, "players")) b.append(b.length() == 0 ? "" : "\n").append(player(level(c), GameState.get(level(c)), p));
                    return say(c, b.toString(), true);
                })));
    }

    private static ServerLevel level(CommandContext<CommandSourceStack> c) {
        return c.getSource().getServer().overworld();
    }

    private static int say(CommandContext<CommandSourceStack> c, String msg, boolean log) {
        if (log) Nightblock.LOG.info("/{} by {}: {}", c.getInput().replaceFirst("^/", ""), c.getSource().getTextName(), msg);
        c.getSource().sendSuccess(() -> Component.literal(msg), false);
        return 1;
    }

    // ------------------------------------------------------------------ what is the matter

    private static String report(ServerLevel level, GameState gs) {
        if (!gs.initialized) return "No run yet.";
        List<String> l = new ArrayList<>();
        l.add("Nights survived: " + gs.round + ". Keys: " + gs.keys + ".");
        if (gs.roundActive) l.add("A night is on: " + Game.waveMobs(level).size() + " monsters here, " + (gs.toSpawn + gs.bossToSpawn) + " to come. If it cannot end: /nb night clear");
        for (var e : gs.zoneOpened.entrySet()) {
            NbConfig.ZoneDef z = NbConfig.zone(e.getKey());
            int pieces = 0, nights = gs.round - e.getValue();
            for (GameState.Tile t : gs.tiles) if (e.getKey().equalsIgnoreCase(t.in)) pieces++;
            String s = e.getKey() + ": " + pieces + (pieces == 1 ? " piece" : " pieces") + ", open for " + nights + (nights == 1 ? " night" : " nights");
            if (z != null && z.structure != null && z.structure.name != null && !z.structure.name.isEmpty()) {
                GameState.Structure st = Structures.byName(gs, z.structure.name);
                if (st != null) s += "; " + st.name + (st.state == 2 ? " is beaten" : " is here, not beaten");
                else if (nights > z.structure.afterNight) s += "; " + z.structure.name + " is LATE (due after " + z.structure.afterNight + "). Try: /nb fix zone " + e.getKey();
                else s += "; " + z.structure.name + " comes after " + z.structure.afterNight;
            }
            l.add(s);
        }
        List<String> shut = gs.grid ? Grid.lockedZones(gs) : List.of();
        if (!shut.isEmpty()) l.add("Still locked: " + String.join(", ", shut));
        if (Arena.busy()) l.add("A guardian fight is on, and the night waits for it. If it hangs: /nb fix fight");
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            GameState.RunPlayer rp = gs.players.get(p.getUUID());
            if (rp != null && rp.downed) l.add(p.getGameProfile().getName() + " is down. If nobody can reach them: /nb fix player " + p.getGameProfile().getName());
        }
        l.add("Fixes: /nb fix key [count] | gate <zone> | zone <zone> | beaten <structure> | fight | player <name>");
        return String.join("\n", l);
    }

    // ------------------------------------------------------------------ the fixes

    private static int key(CommandContext<CommandSourceStack> c, int count) {
        ServerLevel level = level(c);
        GameState gs = GameState.get(level);
        if (!gs.initialized) return say(c, "No run yet.", false);
        gs.keys += count - 1;
        Structures.giveKey(level, gs);
        return say(c, "The team has " + gs.keys + (gs.keys == 1 ? " key." : " keys."), true);
    }

    private static String gate(ServerLevel level, GameState gs, String zone) {
        for (String z : Grid.lockedZones(gs)) if (z.equalsIgnoreCase(zone.trim()))
            return Grid.unlock(level, gs, z) ? "The gate to " + z + " is open. No key was used." : "No gate to " + z + " stands yet. One comes with the roads: /nb island brings the next piece.";
        return "No locked zone called \"" + zone.trim() + "\". Locked: " + String.join(", ", Grid.lockedZones(gs));
    }

    private static String zone(ServerLevel level, GameState gs, String zone) {
        for (String z : new ArrayList<>(gs.zoneOpened.keySet())) {
            if (!z.equalsIgnoreCase(zone.trim())) continue;
            int had = gs.tiles.size(), got = Grid.nudge(level, gs, z);
            if (got == 0) return z + " is finished: everything that belongs there has come.";
            if (got == 1 || gs.tiles.size() > had) return "Something came to " + z + ". Use it again for more.";
            return "Nothing could come to " + z + ": no free place for it. Its key can be given with /nb fix key.";
        }
        return "No open zone called \"" + zone.trim() + "\". Open: " + String.join(", ", gs.zoneOpened.keySet());
    }

    private static List<String> standing(GameState gs) {
        List<String> out = new ArrayList<>();
        for (GameState.Structure s : gs.structures) if (s.state != 2) out.add(s.name);
        return out;
    }

    private static String beaten(ServerLevel level, GameState gs, String name) {
        for (GameState.Structure s : new ArrayList<>(gs.structures)) {
            if (!s.name.equalsIgnoreCase(name.trim())) continue;
            if (s.state == 2) return s.name + " is beaten already.";
            if (Arena.fightIn(s) != null) return "The fight in " + s.name + " is on. Call it off first: /nb fix fight";
            Structures.cleared(level, gs, s);
            return s.name + " counts as beaten, with its key and its stars.";
        }
        return "No structure called \"" + name.trim() + "\" has come. Not beaten yet: " + String.join(", ", standing(gs));
    }

    private static String fight(ServerLevel level, GameState gs) {
        int n = Arena.callOff(level.getServer(), gs);
        return n == 0 ? "No guardian fight is on." : "Fight called off. The guardian waits, whole again, and the team is back at the mist.";
    }

    /** Back on their feet at home, from wherever they are. */
    private static String player(ServerLevel level, GameState gs, ServerPlayer p) {
        String name = p.getGameProfile().getName();
        if (!gs.initialized) return "No run yet.";
        if (Trials.absorb(p)) return name + "'s moon trial ends, not won. They come home in a moment, with everything they had.";
        if (Gullet.active() && Gullet.team((ServerLevel) p.level()).contains(p)) return name + " is in the Coil's fight, which ends by itself when the team is down.";
        if (Workshop.came.containsKey(p.getUUID())) return name + " is in the workshop: they use /nb island leave.";
        GameState.RunPlayer rp = gs.players.get(p.getUUID());
        if (rp != null && rp.downed) {
            Game.revive(p, gs, false);
            return name + " is back on their feet, at home.";
        }
        Game.toIsland(p, level, gs);
        return name + " is at home.";
    }
}
