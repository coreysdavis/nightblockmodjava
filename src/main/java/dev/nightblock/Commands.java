package dev.nightblock;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.nightblock.NbConfig.WeaponDef;
import dev.nightblock.NbConfig.WonderDef;
import dev.nightblock.Profiles.Profile;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

final class Commands {
    private static int nextShop;
    private Commands() {}

    private static boolean manager(CommandSourceStack src) {
        if (src.hasPermission(2)) return true;
        return src.getEntity() instanceof ServerPlayer sp && src.getServer().isSingleplayerOwner(sp.getGameProfile());
    }

    /** Debug: puts a prop down (a big one with its parts) at a spot, turned one way. */
    private static int tarotCmd(CommandContext<net.minecraft.commands.CommandSourceStack> c, String what, String card) {
        ServerLevel level = c.getSource().getServer().overworld();
        GameState gs = GameState.get(level);
        return say(c, gs.initialized ? Tarot.debug(level, gs, what, card) : "No run yet.");
    }

    private static int propCmd(com.mojang.brigadier.context.CommandContext<net.minecraft.commands.CommandSourceStack> c, String facing) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        String name = StringArgumentType.getString(c, "name");
        net.minecraft.core.BlockPos at = net.minecraft.commands.arguments.coordinates.BlockPosArgument.getLoadedBlockPos(c, "pos");
        net.minecraft.core.Direction f = net.minecraft.core.Direction.byName(facing);
        if (f == null || f.getAxis().isVertical()) f = net.minecraft.core.Direction.NORTH;
        ServerLevel level = c.getSource().getLevel();
        if (Props.big(name)) return say(c, Props.placeBig(level, at, name, f) ? "Placed " + name + "." : "No room for " + name + " there.");
        net.minecraft.world.level.block.state.BlockState st = Props.state(name, f);
        if (st == null) return say(c, "No prop called " + name + ".");
        level.setBlock(at, st, 3);
        return say(c, "Placed " + name + ".");
    }

    private static int say(CommandContext<CommandSourceStack> c, String msg) {
        c.getSource().sendSuccess(() -> Component.literal(msg), false);
        return 1;
    }

    static void register(CommandDispatcher<CommandSourceStack> d) {
        if (DebugBot.enabled()) registerDebug(d);

        d.register(literal("nb")
                .executes(c -> {
                    Relics.open(c.getSource().getPlayerOrException());
                    return 1;
                })
                .then(literal("menu").executes(c -> {
                    Relics.open(c.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(literal("hints").executes(c -> {
                    Hints.reset(c.getSource().getPlayerOrException());
                    return say(c, "Hints will be shown to you again from the start.");
                }))
                .then(literal("ready").executes(c -> {
                    Game.voteReady(c.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(literal("stats").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    Profile pr = Profiles.get(p);
                    GameState gs = GameState.get(p.server);
                    return say(c, "Run " + (gs.run + 1) + ", nights survived: " + gs.round + ", blocks mined: " + Math.max(0, gs.placed - 1)
                            + " | stars: " + pr.shards + ", best run: " + pr.bestNight + " nights, kills: " + pr.totalKills);
                }))
                .then(literal("assist").requires(Commands::manager)
                        .executes(c -> {
                            Menus.assistList(c.getSource().getPlayerOrException());
                            return 1;
                        })
                        .then(argument("player", EntityArgument.player())
                                .executes(c -> {
                                    ServerPlayer t = EntityArgument.getPlayer(c, "player");
                                    return say(c, t.getGameProfile().getName() + " assist level: " + Profiles.get(t).assist + ", auto reload " + (Profiles.get(t).autoReload ? "on" : "off"));
                                })
                                .then(literal("autoreload")
                                        .then(literal("on").executes(c -> autoReload(c, true)))
                                        .then(literal("off").executes(c -> autoReload(c, false))))
                                .then(argument("level", IntegerArgumentType.integer(0, Game.MAX_ASSIST)).executes(c -> {
                                    ServerPlayer t = EntityArgument.getPlayer(c, "player");
                                    int lvl = IntegerArgumentType.getInteger(c, "level");
                                    Profiles.get(t).assist = lvl;
                                    Profiles.save(t.getUUID());
                                    return say(c, t.getGameProfile().getName() + " assist level set to " + lvl);
                                }))))
                .then(literal("shards").requires(s -> s.hasPermission(2))
                        .then(argument("player", EntityArgument.player())
                                .then(argument("amount", IntegerArgumentType.integer()).executes(c -> {
                                    ServerPlayer t = EntityArgument.getPlayer(c, "player");
                                    Profile pr = Profiles.get(t);
                                    pr.shards = Math.max(0, pr.shards + IntegerArgumentType.getInteger(c, "amount"));
                                    Profiles.save(t.getUUID());
                                    return say(c, t.getGameProfile().getName() + " now has " + pr.shards + " stars");
                                }))))
                .then(literal("give").requires(s -> s.hasPermission(2))
                        .then(argument("weapon", StringArgumentType.word())
                                .suggests((c, b) -> {
                                    for (WeaponDef w : NbConfig.weapons) b.suggest(w.id);
                                    return b.buildFuture();
                                })
                                .executes(c -> giveWeapon(c, c.getSource().getPlayerOrException()))
                                .then(argument("player", EntityArgument.player())
                                        .executes(c -> giveWeapon(c, EntityArgument.getPlayer(c, "player"))))))
                .then(literal("wonders").requires(s -> s.hasPermission(2))
                        .executes(c -> giveWonders(c, c.getSource().getPlayerOrException(), null))
                        .then(argument("player", EntityArgument.player())
                                .executes(c -> giveWonders(c, EntityArgument.getPlayer(c, "player"), null))
                                .then(argument("wonder", StringArgumentType.word())
                                        .suggests((c, b) -> {
                                            if (NbConfig.settings.wonders != null) for (WonderDef w : NbConfig.settings.wonders) if (w != null) b.suggest(w.id);
                                            return b.buildFuture();
                                        })
                                        .executes(c -> giveWonders(c, EntityArgument.getPlayer(c, "player"), StringArgumentType.getString(c, "wonder"))))))
                .then(literal("powerup").requires(s -> s.hasPermission(2))
                        .then(argument("type", StringArgumentType.word())
                                .suggests((c, b) -> {
                                    for (Powerups.Type t : Powerups.Type.values()) b.suggest(t.name().toLowerCase());
                                    return b.buildFuture();
                                })
                                .executes(c -> {
                                    Powerups.Type t = Powerups.Type.byName(StringArgumentType.getString(c, "type"));
                                    if (t == null) return 0;
                                    Powerups.activate(c.getSource().getServer().overworld(), t);
                                    return 1;
                                })))
                .then(literal("mobs").requires(Commands::manager)
                        .executes(c -> {
                            Menus.roster(c.getSource().getPlayerOrException(), 0);
                            return 1;
                        })
                        .then(literal("import")
                                .executes(c -> {
                                    java.util.Map<String, Integer> added = Balance.importMod(c.getSource().getServer().overworld(), "all");
                                    c.getSource().sendSuccess(() -> Component.literal(added.isEmpty() ? "Nothing new to add." : "Added: " + added), true);
                                    return added.size();
                                })
                                .then(argument("mod", StringArgumentType.word()).executes(c -> {
                                    java.util.Map<String, Integer> added = Balance.importMod(c.getSource().getServer().overworld(), StringArgumentType.getString(c, "mod"));
                                    c.getSource().sendSuccess(() -> Component.literal(added.isEmpty() ? "Nothing new to add." : "Added: " + added), true);
                                    return added.size();
                                })))
                        .then(literal("audit").executes(c -> {
                            java.util.List<String> lines = Movement.audit(c.getSource().getServer().overworld());
                            for (String line : lines) {
                                if (line.contains("FAIL") || line == lines.get(0) || line == lines.get(lines.size() - 1)) c.getSource().sendSuccess(() -> Component.literal(line), false);
                            }
                            c.getSource().sendSuccess(() -> Component.literal("The whole table is in config/nightblock/movement-audit.txt"), false);
                            return 1;
                        }))
                        .then(literal("plan").then(argument("mod", StringArgumentType.word()).executes(c -> {
                            String mod = StringArgumentType.getString(c, "mod");
                            java.util.List<String> lines = Balance.report(c.getSource().getServer().overworld(), mod);
                            for (String line : lines) c.getSource().sendSuccess(() -> Component.literal(line), false);
                            c.getSource().sendSuccess(() -> Component.literal(lines.size() + " lines, also saved as config/nightblock/plan-" + mod + ".txt"), false);
                            return 1;
                        })))
                        .then(literal("list")
                                .executes(c -> {
                                    java.util.Map<String, Integer> count = new java.util.TreeMap<>();
                                    for (ResourceLocation id : Menus.addable()) count.merge(id.getNamespace(), 1, Integer::sum);
                                    c.getSource().sendSuccess(() -> Component.literal("Monsters you could add, by mod: " + count
                                            + ". /nb mobs list <mod> shows their ids."), false);
                                    return 1;
                                })
                                .then(argument("mod", StringArgumentType.word()).executes(c -> {
                                    String mod = StringArgumentType.getString(c, "mod");
                                    StringBuilder sb = new StringBuilder();
                                    for (ResourceLocation id : Menus.addable()) if (id.getNamespace().equals(mod)) sb.append(id.getPath()).append(' ');
                                    c.getSource().sendSuccess(() -> Component.literal(mod + ": " + sb), false);
                                    return 1;
                                })))
                        .then(literal("add").then(argument("entity", net.minecraft.commands.arguments.ResourceLocationArgument.id())
                                .suggests(net.minecraft.commands.synchronization.SuggestionProviders.SUMMONABLE_ENTITIES)
                                .executes(c -> {
                                    NbConfig.MobEntry m = Menus.addMob(c.getSource().getServer().overworld(), net.minecraft.commands.arguments.ResourceLocationArgument.getId(c, "entity"));
                                    if (m == null) {
                                        c.getSource().sendFailure(Component.literal("No such entity."));
                                        return 0;
                                    }
                                    c.getSource().sendSuccess(() -> Component.literal("Added " + m.name + " as a " + (m.boss ? "boss" : m.special ? "special" : "common monster") + " from night " + m.minRound
                                            + ". Tune it in /nb mobs."), true);
                                    return 1;
                                }))))
                .then(literal("limb").requires(s -> s.hasPermission(2))
                        .then(argument("who", net.minecraft.commands.arguments.EntityArgument.entities())
                                .then(argument("limb", StringArgumentType.word())
                                        .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(Limbs.NAMES, b))
                                        .executes(c -> {
                                            int limb = Limbs.named(StringArgumentType.getString(c, "limb"));
                                            int n = 0;
                                            for (var e : net.minecraft.commands.arguments.EntityArgument.getEntities(c, "who")) {
                                                if (limb == 0 || !(e instanceof net.minecraft.world.entity.Mob m) || !Limbs.loses(m)) continue;
                                                net.minecraft.world.entity.player.Player by = m.level().getNearestPlayer(m, 64);
                                                if (by instanceof ServerPlayer p) Limbs.sever(m, limb, m.position().subtract(p.position()).normalize(), p);
                                                n++;
                                            }
                                            return say(c, n + " monsters lost it.");
                                        }))))
                .then(literal("spawn").requires(s -> s.hasPermission(2))
                        .then(argument("mob", StringArgumentType.greedyString())
                                .suggests((c, b) -> {
                                    for (NbConfig.MobEntry m : NbConfig.mobs) {
                                        if (m != null && m.name != null && !m.name.isEmpty()) b.suggest(m.name.replace(" ", "_").toLowerCase());
                                    }
                                    return b.buildFuture();
                                })
                                .executes(c -> {
                                    ServerLevel level = c.getSource().getServer().overworld();
                                    GameState gs = GameState.get(level.getServer());
                                    NbConfig.MobEntry m = Game.entryByName(StringArgumentType.getString(c, "mob"));
                                    if (m != null && Carrier.NAME.equals(m.name)) {
                                        // It needs somewhere to go: the perch of whoever asks.
                                        java.util.List<ServerPlayer> all = Game.targets(level, gs);
                                        ServerPlayer at = c.getSource().getPlayer() != null ? c.getSource().getPlayer() : all.isEmpty() ? null : all.get(0);
                                        if (at != null && Carrier.summon(level, gs, all, at, m) != null) return say(c, "Spawned " + m.name);
                                        c.getSource().sendFailure(Component.literal("A Pallbearer only comes to a roof or platform that nothing can walk to."));
                                        return 0;
                                    }
                                    if (m == null || !Game.spawnEntry(level, gs, Game.targets(level, gs), m, m.boss)) {
                                        c.getSource().sendFailure(Component.literal("Could not spawn that (unknown name, or nobody to hunt)."));
                                        return 0;
                                    }
                                    c.getSource().sendSuccess(() -> Component.literal("Spawned " + m.name), true);
                                    return 1;
                                })))
                .then(literal("night").requires(s -> s.hasPermission(2))
                        .then(literal("start").executes(c -> {
                            ServerLevel level = c.getSource().getServer().overworld();
                            GameState gs = GameState.get(level);
                            if (gs.roundActive) return say(c, "A night is already running.");
                            long t = level.getDayTime();
                            level.setDayTime(t - (t % 24000L) + NbConfig.settings.nightStartTime);
                            return say(c, "Night falls.");
                        }))
                        .then(literal("clear").executes(c -> {
                            ServerLevel level = c.getSource().getServer().overworld();
                            GameState gs = GameState.get(level);
                            gs.toSpawn = 0;
                            gs.bossToSpawn = 0;
                            for (Mob m : Game.waveMobs(level)) m.discard();
                            gs.setDirty();
                            return say(c, "Night cleared.");
                        }))
                        .then(literal("set").then(argument("survived", IntegerArgumentType.integer(0, 999)).executes(c -> {
                            GameState gs = GameState.get(c.getSource().getServer());
                            gs.round = IntegerArgumentType.getInteger(c, "survived");
                            gs.setDirty();
                            return say(c, "Nights survived set to " + gs.round + ". The next night is " + (gs.round + 1) + ".");
                        }))))
                .then(literal("newrun").requires(s -> s.hasPermission(2)).executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    GameState gs = GameState.get(level);
                    if (!gs.initialized) return say(c, "No run yet.");
                    Game.gameOver(level, gs, new ArrayList<>(c.getSource().getServer().getPlayerList().getPlayers()));
                    return say(c, "Started a new run.");
                }))
                .then(literal("box").requires(s -> s.hasPermission(2)).executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    GameState gs = GameState.get(level);
                    if (!gs.initialized) return say(c, "No run yet.");
                    Machines.dusk(level, gs);
                    return say(c, gs.box == null ? "The Mystery Box has nowhere to stand yet." : "Mystery Box at " + gs.box.toShortString());
                }))
                .then(literal("tarot").requires(s -> s.hasPermission(2)).executes(c -> tarotCmd(c, "list", ""))
                        .then(argument("what", StringArgumentType.word()).suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(new String[]{"draw", "turn", "clear", "list"}, b))
                                .executes(c -> tarotCmd(c, StringArgumentType.getString(c, "what"), ""))
                                .then(argument("card", StringArgumentType.word()).suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(java.util.Arrays.stream(Tarot.ALL).map(Tarot.Card::id), b))
                                        .executes(c -> tarotCmd(c, StringArgumentType.getString(c, "what"), StringArgumentType.getString(c, "card"))))))
                .then(literal("balloon").requires(s -> s.hasPermission(2)).executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    GameState gs = GameState.get(level);
                    if (!gs.initialized) return say(c, "No run yet.");
                    return say(c, Balloons.send(level, gs) ? "A supply balloon is on its way down." : "No weapon in weapons.json has a balloonShards price.");
                }))
                .then(literal("prop").requires(s -> s.hasPermission(2))
                        .then(argument("name", StringArgumentType.word()).suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(Props.ALL.keySet(), b))
                                .then(argument("pos", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos())
                                        .executes(c -> propCmd(c, "north"))
                                        .then(argument("facing", StringArgumentType.word()).executes(c -> propCmd(c, StringArgumentType.getString(c, "facing")))))))
                .then(literal("opendoor").requires(s -> s.hasPermission(2))
                        .then(argument("pos", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos()).executes(c -> say(c,
                                CryptDoors.open(c.getSource().getLevel(), net.minecraft.commands.arguments.coordinates.BlockPosArgument.getBlockPos(c, "pos"))
                                        ? "It opens." : "No shut door there."))))
                .then(literal("islands").requires(s -> s.hasPermission(2)).executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    GameState gs = GameState.get(level);
                    if (!gs.initialized) return say(c, "No run yet.");
                    return say(c, "This run's islands:\n" + String.join("\n", Islands.describe(level, gs)));
                }))
                .then(literal("island").requires(s -> s.hasPermission(2)).executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    GameState gs = GameState.get(level);
                    if (!gs.initialized || !gs.isVoid) return say(c, "No void island run yet.");
                    return say(c, Islands.spawnNext(level, gs) ? "Something drifts in." : "Every island in islands.json is already here.");
                })
                        .then(literal("edit").then(argument("name", StringArgumentType.greedyString()).suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(Workshop.names(), b))
                                .executes(c -> say(c, Workshop.edit(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "name"), false)))))
                        .then(literal("new").then(argument("name", StringArgumentType.greedyString())
                                .executes(c -> say(c, Workshop.edit(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "name"), true)))))
                        .then(literal("save").executes(c -> say(c, Workshop.save(c.getSource().getPlayerOrException()))))
                        .then(literal("import").then(argument("file", StringArgumentType.word())
                                .executes(c -> say(c, Workshop.load(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "file"))))))
                        .then(literal("revert").then(argument("name", StringArgumentType.greedyString()).suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(Workshop.names(), b))
                                .executes(c -> say(c, Workshop.revert(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "name"))))))
                        .then(literal("leave").executes(c -> say(c, Workshop.leave(c.getSource().getPlayerOrException())))))
                .then(literal("destination").requires(s -> s.hasPermission(2))
                        .then(literal("edit").then(argument("name", StringArgumentType.greedyString()).suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(DestinationWorkshop.names(), b))
                                .executes(c -> say(c, DestinationWorkshop.edit(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "name"), false)))))
                        .then(literal("fresh").then(argument("name", StringArgumentType.greedyString()).suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(DestinationWorkshop.names(), b))
                                .executes(c -> say(c, DestinationWorkshop.edit(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "name"), true)))))
                        .then(literal("alternate").then(argument("alt", StringArgumentType.word()).then(argument("name", StringArgumentType.greedyString()).suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(DestinationWorkshop.names(), b))
                                .executes(c -> say(c, DestinationWorkshop.edit(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "name"), false, StringArgumentType.getString(c, "alt")))))))
                        .then(literal("save").executes(c -> say(c, DestinationWorkshop.save(c.getSource().getPlayerOrException()))))
                        .then(literal("revert").then(argument("name", StringArgumentType.greedyString()).suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(DestinationWorkshop.names(), b))
                                .executes(c -> say(c, DestinationWorkshop.revert(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "name"))))))
                        .then(literal("leave").executes(c -> say(c, Workshop.leave(c.getSource().getPlayerOrException())))))
                .then(literal("testmap").requires(s -> s.hasPermission(2))
                        .executes(c -> {
                            TestMap.go(c.getSource().getPlayerOrException(), null);
                            return 1;
                        })
                        .then(testmap("go", false, true, TestMap::go))
                        .then(testmap("open", true, false, TestMap::open))
                        .then(testmap("rebuild", false, false, TestMap::rebuild))
                        .then(literal("leave").executes(c -> {
                            TestMap.leave(c.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(literal("clear").executes(c -> {
                            TestMap.clear(c.getSource().getPlayerOrException());
                            return 1;
                        })))
                .then(literal("devour").requires(s -> s.hasPermission(2))
                        .executes(c -> devourCmd(c, 0, false))
                        .then(literal("home").executes(c -> devourCmd(c, 0, true))
                                .then(argument("seconds", IntegerArgumentType.integer(1, 3600)).executes(c -> devourCmd(c, IntegerArgumentType.getInteger(c, "seconds"), true))))
                        .then(argument("seconds", IntegerArgumentType.integer(1, 3600)).executes(c -> devourCmd(c, IntegerArgumentType.getInteger(c, "seconds"), false))))
                .then(literal("coil").requires(s -> s.hasPermission(2))
                        .executes(c -> say(c, COIL[Game.sighting(c.getSource().getServer(), -1, -1)]))
                        .then(literal("adjust").executes(c -> {
                            // 0.182.0: move the hit boxes of its eyes and mouth, watching them.
                            String no = Gullet.adjust(c.getSource().getPlayerOrException());
                            if (no != null) c.getSource().sendFailure(Component.literal(no));
                            return no == null ? 1 : 0;
                        }))
                        .then(coil("arches", 0)).then(coil("below", 1)).then(coil("head", 2)))
                .then(Repair.command())
                .then(literal("reload").requires(s -> s.hasPermission(2)).executes(c -> {
                    NbConfig.load();
                    for (net.minecraft.server.level.ServerPlayer p : c.getSource().getServer().getPlayerList().getPlayers()) ZoneBiomes.sendGround(p);
                    return say(c, "Nightblock config reloaded.");
                })));
    }

    /** /nb testmap <what> [name] (0.97.0). It answers with cards, not in the chat. */
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> testmap(String what, boolean opens, boolean needsName, java.util.function.BiConsumer<ServerPlayer, String> run) {
        var b = literal(what).then(argument("name", StringArgumentType.greedyString())
                .suggests((c, s) -> net.minecraft.commands.SharedSuggestionProvider.suggest(TestMap.names(c.getSource().getServer().overworld(), opens), s))
                .executes(c -> {
                    run.accept(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "name"));
                    return 1;
                }));
        return needsName ? b : b.executes(c -> {
            run.accept(c.getSource().getPlayerOrException(), null);
            return 1;
        });
    }

    /** /nb assist <player> autoreload on|off: only whoever runs it is told. */
    private static int autoReload(CommandContext<CommandSourceStack> c, boolean on) throws CommandSyntaxException {
        ServerPlayer t = EntityArgument.getPlayer(c, "player");
        Menus.autoReload(t.server, t.getUUID(), on);
        return say(c, t.getGameProfile().getName() + ": auto reload " + (on ? "on" : "off"));
    }

    /** /nb devour [seconds]: the Coil marks something now (or, already marked, bites sooner). */
    private static int devourCmd(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c, int seconds, boolean home) {
        ServerLevel level = c.getSource().getServer().overworld();
        GameState gs = GameState.get(level);
        if (!gs.initialized) return say(c, "No run yet.");
        return say(c, Devour.force(level, gs, seconds, home));
    }

    /** /nb coil <which> [compass bearing, as F3 shows it: 0 south, 90 west, 180 north, 270 east] */
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> coil(String name, int kind) {
        return literal(name).executes(c -> say(c, COIL[Game.sighting(c.getSource().getServer(), kind, -1)]))
                .then(argument("bearing", IntegerArgumentType.integer(0, 360))
                        .executes(c -> say(c, COIL[Game.sighting(c.getSource().getServer(), kind, IntegerArgumentType.getInteger(c, "bearing"))])));
    }

    private static final String[] COIL = {"Far off, the haze thins. Look to the horizon.", "Something is passing underneath. Look down, over the edge.",
            "Far off, something is rising to look."};

    /** /nb wonders [player] [wonder]: every Eclipse weapon (or one), for testing. What the pockets cannot hold lands at their feet. */
    private static int giveWonders(CommandContext<CommandSourceStack> c, ServerPlayer target, String only) {
        java.util.List<WonderDef> all = NbConfig.settings.wonders;
        if (all == null || all.isEmpty()) return say(c, "There are no Eclipse weapons in the settings.");
        int gave = 0;
        java.util.List<String> missed = new java.util.ArrayList<>();
        for (WonderDef w : all) {
            if (w == null || only != null && !only.equalsIgnoreCase(w.id)) continue;
            ItemStack st = Wonders.make(w);
            if (st.isEmpty()) {
                missed.add(w.name);
                continue;
            }
            net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(target, st);
            gave++;
        }
        if (only != null && gave == 0 && missed.isEmpty()) return say(c, "No Eclipse weapon is called " + only + ".");
        String who = target.getGameProfile().getName();
        return say(c, "Gave " + gave + " Eclipse weapon" + (gave == 1 ? "" : "s") + " to " + who
                + (gave > 1 ? " (any that did not fit are on the ground at their feet)" : "")
                + (missed.isEmpty() ? "." : ". Could not make (no gun for it, or TaCZ is missing): " + String.join(", ", missed)));
    }

    private static int giveWeapon(CommandContext<CommandSourceStack> c, ServerPlayer target) throws CommandSyntaxException {
        WeaponDef def = Weapons.byId(StringArgumentType.getString(c, "weapon"));
        if (def == null || !Weapons.available(def)) return say(c, "Unknown or unavailable weapon.");
        Weapons.give(target, def);
        return say(c, "Gave " + def.name + " to " + target.getGameProfile().getName());
    }

    /** Test helpers. Registered only when the JVM runs with -Dnightblock.debug=true. */
    private static void registerDebug(CommandDispatcher<CommandSourceStack> d) {
        d.register(literal("nb").then(literal("debug").requires(s -> s.hasPermission(4))
                .then(literal("spots").then(argument("at", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos()).executes(c -> {
                    String line = Game.spots(c.getSource().getLevel(), c.getSource().getPlayerOrException(), net.minecraft.commands.arguments.coordinates.BlockPosArgument.getBlockPos(c, "at"));
                    c.getSource().sendSuccess(() -> Component.literal(line), false);
                    return 1;
                })))
                .then(literal("sources").executes(c -> say(c, Sources.describe(GameState.get(c.getSource().getServer()))))
                        .then(argument("at", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos())
                                .then(argument("n", IntegerArgumentType.integer(1, 100000)).executes(c -> say(c, Sources.sample(c.getSource().getServer().overworld(),
                                        GameState.get(c.getSource().getServer()), net.minecraft.commands.arguments.coordinates.BlockPosArgument.getBlockPos(c, "at"),
                                        IntegerArgumentType.getInteger(c, "n")))))))
                .then(literal("wear").then(argument("player", EntityArgument.player()).then(argument("look", StringArgumentType.word()).executes(c -> {
                    ServerPlayer t = EntityArgument.getPlayer(c, "player");
                    Profile pr = Profiles.get(t);
                    Looks.Look l = Looks.Look.of(StringArgumentType.getString(c, "look"));
                    if (l == null) pr.wearing.clear();
                    else {
                        pr.looks.add(l.id());
                        pr.wearing.put(l.slot.name(), l.id());
                    }
                    Profiles.save(t.getUUID());
                    Looks.tell(t.server);
                    return 1;
                }))))
                .then(literal("gnomes").executes(c -> {
                    // A group of Gnomlings near you now, whatever the hour or the ground.
                    ServerPlayer t = c.getSource().getPlayerOrException();
                    int n = Gnomlings.spawnGroup(t.serverLevel(), t, 3, true);
                    return say(c, n == 0 ? "No grassy ground 8 to 20 blocks away." : n + " Gnomlings.");
                }))
                .then(literal("gnomedusk").executes(c -> {
                    // Every Gnomling about starts leaving now, as at dusk (the one beside you may leap).
                    Gnomlings.forceDusk(c.getSource().getPlayerOrException().serverLevel());
                    return say(c, "The Gnomlings are leaving.");
                }))
                .then(literal("pet").then(argument("kind", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(c -> {
                    // blind_dog or hand: beside you now, without a shrine or paying; off: it goes.
                    ServerPlayer t = c.getSource().getPlayerOrException();
                    Pets.Kind k = Pets.Kind.of(com.mojang.brigadier.arguments.StringArgumentType.getString(c, "kind"));
                    if (k == null) Pets.send(t);
                    else Pets.call(t, GameState.get(t.server), k);
                    return say(c, k == null ? "No pet." : k.title + ".");
                })))
                .then(literal("gunboard").then(argument("weapon", StringArgumentType.word()).executes(c -> {
                    // That gun's wall board on a wall two blocks south of you, and what it says of the gun.
                    ServerPlayer t = c.getSource().getPlayerOrException();
                    WeaponDef def = GunBoards.weapon(StringArgumentType.getString(c, "weapon"));
                    if (def == null) return say(c, "No such gun.");
                    net.minecraft.core.BlockPos at = t.blockPosition().offset(0, 0, 2);
                    for (net.minecraft.core.BlockPos q : net.minecraft.core.BlockPos.betweenClosed(at.offset(-1, 0, 1), at.offset(1, 2, 1))) t.serverLevel().setBlockAndUpdate(q, net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState());
                    boolean up = GunBoards.hang(t.serverLevel(), GameState.get(t.server), at, net.minecraft.core.Direction.NORTH, def);
                    return say(c, (up ? "" : "(not hung) ") + def.name + ": " + Weapons.describe(def));
                })))
                .then(literal("petegg").executes(c -> {
                    // Your Pallid Hen lays in a second.
                    ServerPlayer t = c.getSource().getPlayerOrException();
                    for (Pets.PallidHen h : t.serverLevel().getEntitiesOfClass(Pets.PallidHen.class, t.getBoundingBox().inflate(24))) h.soon();
                    return 1;
                }))
                .then(literal("petdeal").then(argument("kind", StringArgumentType.word()).then(argument("shrine", IntegerArgumentType.integer(0, 1)).executes(c -> {
                    // The big button for this pet, at a shrine (1) or from /nb menu (0), and what the page says after it.
                    ServerPlayer t = c.getSource().getPlayerOrException();
                    String kind = StringArgumentType.getString(c, "kind");
                    Relics.open(t, IntegerArgumentType.getInteger(c, "shrine") == 1);
                    Arsenal.act(t, new Arsenal.Act(Arsenal.BUY, Relics.PET, 0, kind));
                    Arsenal.View v = Relics.view(t, false);
                    for (Arsenal.Row r : v.rows()) if (r.kind() == Relics.PET && r.id().equals(kind))
                        return say(c, "petdeal " + kind + " up=" + r.up() + " cost=" + r.cost() + " no='" + r.no() + "' stars=" + v.stars() + " emeralds=" + v.emeralds());
                    return 0;
                }))))
                .then(literal("gnomescare").executes(c -> {
                    // The leap at your face, without a gnome.
                    Gnomlings.scare(c.getSource().getPlayerOrException(), 0);
                    return say(c, "Boo.");
                }))
                .then(literal("vend").executes(c -> {
                    // The animated machine looked at plays its vend, as if somebody had bought from it.
                    ServerPlayer t = c.getSource().getPlayerOrException();
                    net.minecraft.world.phys.HitResult hit = t.pick(6, 0, false);
                    if (!(hit instanceof net.minecraft.world.phys.BlockHitResult b)) return say(c, "Look at a machine.");
                    net.minecraft.core.BlockPos at = b.getBlockPos();
                    if (t.serverLevel().getBlockState(at).is(ModContent.MACHINE_TOP.get())) at = at.below();
                    Vending.vended(t.serverLevel(), at);
                    return say(c, "Vend at " + at.toShortString());
                }))
                .then(literal("hours").then(argument("state", IntegerArgumentType.integer(-1, 2)).executes(c -> {
                    // Every shop open (0), about to shut (1) or shut (2) whatever the hour; -1 hands it back to the clock.
                    Shutters.forced = IntegerArgumentType.getInteger(c, "state");
                    return say(c, "Shop hours forced to " + Shutters.forced);
                })))
                .then(literal("keeper").then(argument("look", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(c -> {
                    // A booth with that keeper in it, facing whoever asks from five blocks off.
                    ServerPlayer t = c.getSource().getPlayerOrException();
                    net.minecraft.core.Direction f = t.getDirection();
                    NbConfig.IslandDef isl = new NbConfig.IslandDef();
                    isl.name = "Test";
                    isl.keeper = "nightblock:" + com.mojang.brigadier.arguments.StringArgumentType.getString(c, "look");
                    isl.awningBlock = isl.keeper.endsWith("cemetery") ? "minecraft:light_blue_wool" : isl.keeper.endsWith("garden") ? "minecraft:green_wool" : isl.keeper.endsWith("foundry") ? "minecraft:orange_wool" : "minecraft:pink_wool";
                    Keepers.build(t.serverLevel(), t.blockPosition().relative(f, 5), isl, f.getOpposite());
                    return say(c, "A booth with " + isl.keeper);
                })))
                .then(literal("perch").executes(c -> {
                    ServerPlayer t = Game.targets(c.getSource().getServer().overworld(), GameState.get(c.getSource().getServer())).get(0);
                    boolean on = Carrier.perch(t.serverLevel(), GameState.get(t.server), t) != null;
                    return say(c, "perch " + on + ": " + Carrier.why);
                }))
                .then(literal("placed").then(argument("from", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos()).then(argument("to", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos()).executes(c -> {
                    GameState gs = GameState.get(c.getSource().getServer());
                    for (net.minecraft.core.BlockPos q : net.minecraft.core.BlockPos.betweenClosed(net.minecraft.commands.arguments.coordinates.BlockPosArgument.getBlockPos(c, "from"), net.minecraft.commands.arguments.coordinates.BlockPosArgument.getBlockPos(c, "to")))
                        gs.placedBlocks.add(q.asLong());
                    return say(c, "placed " + gs.placedBlocks.size());
                }))))
                .then(literal("earn").then(argument("stars", IntegerArgumentType.integer()).executes(c -> {
                    ServerPlayer t = c.getSource().getPlayerOrException();
                    Looks.earn(Profiles.get(t), IntegerArgumentType.getInteger(c, "stars"));
                    Profiles.save(t.getUUID());
                    return say(c, "earned " + Profiles.get(t).earned + ", stars " + Profiles.get(t).shards + ", prestiges " + Profiles.get(t).prestiges + ", " + Profiles.get(t).looks + " " + Profiles.get(t).wearing);
                })))
                .then(literal("gear").then(argument("kind", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(c -> {
                    GameState gs = GameState.get(c.getSource().getServer());
                    String k = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "kind");
                    Gear.Kind gk = Gear.Kind.of(k);
                    GameState.RunPlayer grp = gs.player(c.getSource().getPlayerOrException().getUUID());
                    if (gk == null) grp.gear = grp.passive = "";
                    else if (gk.passive) grp.passive = k;
                    else grp.gear = k;
                    gs.setDirty();
                    return say(c, Gear.describe(gs) + "; can be shoved " + c.getSource().getPlayerOrException().isPushable());
                })))
                .then(literal("feedhere").executes(c -> say(c, "summoned: " + Devour.summon(c.getSource().getPlayerOrException(), c.getSource().getServer().overworld(),
                        GameState.get(c.getSource().getServer())))))
                .then(literal("coilpace").executes(c -> {
                    StringBuilder b = new StringBuilder("COIL");
                    for (int n = 4; n <= 20; n++) {
                        NbConfig.DevourStep x = Devour.pace(n);
                        b.append(" ").append(n).append(x == null ? ":-" : ":" + x.every + "/" + x.chance);
                    }
                    return say(c, b.toString());
                }))
                .then(literal("trial").requires(s -> s.hasPermission(2)).then(argument("kind", StringArgumentType.word()).executes(c -> {
                    // Tries a moon trial of any kind with the held gun, free, day or night (for testing a crater).
                    net.minecraft.server.level.ServerPlayer p = c.getSource().getPlayerOrException();
                    Trials.Kind k = Trials.Kind.of(StringArgumentType.getString(c, "kind"));
                    NbConfig.WeaponDef def = Weapons.of(p.getMainHandItem());
                    NbConfig.WonderDef w = def == null ? null : Wonders.forGun(def);
                    if (k == null) return say(c, "Kinds: rush, file, brute, surrounded, hiding, far, run, building.");
                    if (w == null || Wonders.of(p.getMainHandItem()) != null) return say(c, "Hold a plain gun that has an Eclipse weapon.");
                    return Trials.start(p, w, 0, p.blockPosition(), k) ? 1 : say(c, "The moon is missing.");
                })))
                .then(literal("refit").then(argument("part", StringArgumentType.greedyString()).executes(c ->
                        say(c, "REFIT " + Gunsmith.refit(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "part"))))))
                .then(literal("undo").executes(c -> say(c, Wonders.checkUndo())))
                .then(literal("parts").executes(c -> {
                    for (String line : Gunsmith.check()) c.getSource().sendSuccess(() -> Component.literal("PARTS " + line), false);
                    return 1;
                }))
                .then(literal("mix").then(argument("night", IntegerArgumentType.integer(1, 200)).executes(c -> {
                    String line = Game.mix(IntegerArgumentType.getInteger(c, "night"));
                    c.getSource().sendSuccess(() -> Component.literal(line), false);
                    return 1;
                })))
                .then(literal("bench").then(argument("loadout", StringArgumentType.string()).then(argument("nights", StringArgumentType.greedyString()).executes(c -> {
                    // Dev-only measurement with a real loadout (BenchRun is not in the release jar).
                    try {
                        Object r = Class.forName("dev.nightblock.BenchRun").getMethod("start", net.minecraft.server.MinecraftServer.class, String.class, String.class)
                                .invoke(null, c.getSource().getServer(), StringArgumentType.getString(c, "loadout"), StringArgumentType.getString(c, "nights"));
                        return say(c, String.valueOf(r));
                    } catch (ReflectiveOperationException ex) {
                        return say(c, "The bench is only in development builds: " + ex.getCause());
                    }
                }))))
                .then(literal("fitruns").then(argument("from", IntegerArgumentType.integer(0)).then(argument("to", IntegerArgumentType.integer(1))
                        .then(argument("nights", IntegerArgumentType.integer(1, 60)).then(argument("reach", IntegerArgumentType.integer(-1, 6)).executes(c -> {
                    // Dev-only: many maps played out, to see where destinations find no room. Not in the release jar.
                    try {
                        Object r = Class.forName("dev.nightblock.FitRuns").getMethod("start", net.minecraft.server.MinecraftServer.class,
                                int.class, int.class, int.class, int.class).invoke(null, c.getSource().getServer(),
                                IntegerArgumentType.getInteger(c, "from"), IntegerArgumentType.getInteger(c, "to"),
                                IntegerArgumentType.getInteger(c, "nights"), IntegerArgumentType.getInteger(c, "reach"));
                        return say(c, String.valueOf(r));
                    } catch (ReflectiveOperationException ex) {
                        return say(c, "Only in development builds.");
                    }
                }))))))
                .then(literal("sim").then(argument("nights", IntegerArgumentType.integer(1, 60))
                        .then(argument("blocksPerDay", IntegerArgumentType.integer(0, 2000))
                        .then(argument("dpsBase", IntegerArgumentType.integer(1, 1000))
                        .then(argument("dpsPerNight", IntegerArgumentType.integer(0, 1000)).executes(c -> {
                    // Dev-only simulator; the class is not in the release jar.
                    try {
                        Object r = Class.forName("dev.nightblock.SimRun").getMethod("start", net.minecraft.server.MinecraftServer.class,
                                int.class, int.class, double.class, double.class).invoke(null, c.getSource().getServer(),
                                IntegerArgumentType.getInteger(c, "nights"), IntegerArgumentType.getInteger(c, "blocksPerDay"),
                                (double) IntegerArgumentType.getInteger(c, "dpsBase"), (double) IntegerArgumentType.getInteger(c, "dpsPerNight"));
                        return say(c, String.valueOf(r));
                    } catch (ReflectiveOperationException ex) {
                        return say(c, "The simulator is only in development builds.");
                    }
                }))))))
                .then(literal("bot").then(argument("name", StringArgumentType.word()).executes(c -> {
                    ServerPlayer bot = DebugBot.spawn(c.getSource().getServer(), StringArgumentType.getString(c, "name"));
                    return say(c, "Spawned " + bot.getGameProfile().getName());
                })))
                .then(literal("hold").then(argument("player", EntityArgument.player()).then(argument("on", IntegerArgumentType.integer(0, 1)).executes(c -> {
                    Game.setReviveKey(EntityArgument.getPlayer(c, "player"), IntegerArgumentType.getInteger(c, "on") == 1);
                    return 1;
                }))))
                .then(literal("open").then(argument("player", EntityArgument.player()).then(argument("menu", StringArgumentType.word()).executes(c -> {
                    ServerPlayer p = EntityArgument.getPlayer(c, "player");
                    switch (StringArgumentType.getString(c, "menu")) {
                        case "meta", "loadout" -> Relics.open(p);
                        case "arsenal" -> Menus.arsenal(p);
                        case "perks" -> Menus.perks(p);
                        case "assist" -> Menus.assistList(p);
                        case "roster" -> Menus.roster(p, 0);
                        case "defences" -> Menus.arsenal(p);
                        case "spares" -> Relics.open(p);
                        case "crate" -> Menus.mysteryCrate(p, p.blockPosition());
                        default -> {
                            // shop0, shop1...: every shop there is, in the order of the files; shop999: the bench's stock in one machine
                            String m = StringArgumentType.getString(c, "menu");
                            if (!m.matches("shop[0-9]{1,3}")) {
                                Relics.open(p);
                                break;
                            }
                            java.util.List<NbConfig.IslandDef> all = new java.util.ArrayList<>(NbConfig.islands);
                            for (NbConfig.ZoneDef z : NbConfig.zones) if (z != null && z.rooms != null) all.addAll(z.rooms);
                            all.removeIf(x -> x == null || x.shop == null || x.shop.isEmpty());
                            int n = Integer.parseInt(m.substring(4));
                            NbConfig.IslandDef isle = new NbConfig.IslandDef();
                            isle.name = "Everything";
                            isle.shop = NbConfig.shop;
                            if (n < all.size()) isle = all.get(n);
                            Menus.islandShop(p, isle);
                            return say(c, all.size() + " shops; " + isle.name + ": " + isle.shop.size());
                        }
                    }
                    StringBuilder sb = new StringBuilder(p.containerMenu.getClass().getSimpleName() + ":");
                    for (int i = 0; i < p.containerMenu.slots.size() - 36; i++) {
                        ItemStack st = p.containerMenu.getSlot(i).getItem();
                        if (!st.isEmpty()) sb.append(" [").append(i).append("] ").append(st.getHoverName().getString());
                    }
                    return say(c, sb.toString());
                }))))
                .then(literal("click").then(argument("player", EntityArgument.player()).then(argument("slot", IntegerArgumentType.integer(0)).executes(c -> {
                    ServerPlayer p = EntityArgument.getPlayer(c, "player");
                    int slot = IntegerArgumentType.getInteger(c, "slot");
                    p.containerMenu.clicked(slot, 0, ClickType.PICKUP, p);
                    ItemStack st = slot < p.containerMenu.slots.size() ? p.containerMenu.getSlot(slot).getItem() : ItemStack.EMPTY;
                    return say(c, "slot " + slot + " now: " + st.getHoverName().getString() + " "
                            + (st.hasTag() ? String.valueOf(st.getTag().getCompound("display").get("Lore")) : ""));
                }))))
                .then(literal("grid").executes(c -> {
                    GameState gs = GameState.get(c.getSource().getServer());
                    if (!gs.grid) return say(c, "This run's islands are not on the grid (settings.json islandLayout, read when a run begins).");
                    java.util.List<String> lines = new java.util.ArrayList<>(Grid.map(gs));
                    // Where each piece of a zone beyond the gates stands (x z, level): for going to look at one.
                    for (GameState.Tile t : gs.tiles) if (t.in != null && !t.in.isEmpty()) lines.add("  " + t.in + " " + t.kind + (t.island.isEmpty() ? "" : " " + t.island)
                            + " at " + (gs.origin.getX() + t.cx * Grid.cell()) + " " + (gs.origin.getZ() + t.cz * Grid.cell()) + " level " + t.level);
                    Nightblock.LOG.info("GRID\n{}", String.join("\n", lines));
                    return say(c, String.join("\n", lines));
                }))
                .then(literal("road").executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    GameState gs = GameState.get(level);
                    if (!gs.grid) return say(c, "This run's islands are not on the grid.");
                    return say(c, Grid.forceRoad(level, gs, null) ? "A piece of road drifts in." : "Nowhere to put one.");
                }).then(argument("kind", StringArgumentType.word()).executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    GameState gs = GameState.get(level);
                    if (!gs.grid) return say(c, "This run's islands are not on the grid.");
                    return say(c, Grid.forceRoad(level, gs, StringArgumentType.getString(c, "kind")) ? "A piece of road drifts in." : "Nowhere to put one (kinds: hall, elbow, tee, cross, stairs_up, stairs_down).");
                })))
                .then(literal("quiet").executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    int n = Structures.debugClearAll(level, GameState.get(level));
                    return say(c, n + " structure(s) cleared, as if their guardians were beaten.");
                }))
                .then(literal("dungeon").executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    return say(c, Dungeon.check(level, GameState.get(level)));
                }).then(literal("bend").executes(c -> {
                    Dungeon.bend = !Dungeon.bend;
                    return say(c, Dungeon.bend ? "The next stairs down to a dungeon have their passage go to a side." : "Stairs go straight on again.");
                })))
                .then(literal("structure").executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    GameState gs = GameState.get(level);
                    if (!gs.grid) return say(c, "This run's islands are not on the grid.");
                    if (!Grid.forceStructure(level, gs)) return say(c, "No structure left to bring in (or nowhere to put it).");
                    GameState.Structure s = gs.structures.get(gs.structures.size() - 1);
                    return say(c, "A structure drifts in: " + s.name + " at " + s.center.toShortString() + ", facing " + s.side + ".");
                }))
                .then(literal("revives").then(argument("n", IntegerArgumentType.integer(0, 999)).executes(c -> {
                    // Dev: how many times you get yourself back up (the bench leaves a pile of them).
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    GameState gs = GameState.get(c.getSource().getServer().overworld());
                    gs.player(p.getUUID()).selfRevives = IntegerArgumentType.getInteger(c, "n");
                    gs.setDirty();
                    return say(c, "Self-revives: " + gs.player(p.getUUID()).selfRevives);
                })))
                .then(literal("arena").executes(c -> {
                    // Dev: an arena under the nearest structure that has none (or, near one that has, ready again), for testing.
                    ServerLevel level = c.getSource().getServer().overworld();
                    GameState gs = GameState.get(level);
                    return say(c, Arena.debugBuild(level, gs, net.minecraft.core.BlockPos.containing(c.getSource().getPosition()), null));
                }).then(argument("kind", StringArgumentType.word()).executes(c -> {
                    // Dev: the same, of this kind (toll_bridge, sunken_nave).
                    ServerLevel level = c.getSource().getServer().overworld();
                    GameState gs = GameState.get(level);
                    return say(c, Arena.debugBuild(level, gs, net.minecraft.core.BlockPos.containing(c.getSource().getPosition()),
                            StringArgumentType.getString(c, "kind")));
                })))
                .then(literal("destination").executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    GameState gs = GameState.get(level);
                    if (!gs.grid) return say(c, "This run's islands are not on the grid.");
                    return say(c, Grid.forceDestination(level, gs, "") ? "A destination drifts in." : "No destination left to bring in (or nowhere to put it).");
                }).then(argument("name", StringArgumentType.greedyString()).executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    GameState gs = GameState.get(level);
                    if (!gs.grid) return say(c, "This run's islands are not on the grid.");
                    return say(c, Grid.forceDestination(level, gs, StringArgumentType.getString(c, "name")) ? "A destination drifts in." : "No destination of that name (or nowhere to put it).");
                })))
                .then(literal("destends").executes(c -> say(c, Destinations.checkEnds(c.getSource().getLevel(), GameState.get(c.getSource().getLevel())))))
                .then(literal("destshop").then(argument("n", IntegerArgumentType.integer(-1, 3)).executes(c -> {
                    Destinations.forceShop = IntegerArgumentType.getInteger(c, "n");
                    return say(c, "Destinations' shops: " + new String[]{"rolled", "a stall", "a vending machine", "weapon walls", "none"}[Destinations.forceShop + 1] + ".");
                })))
                .then(literal("bonus").executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    GameState gs = GameState.get(level);
                    if (!gs.grid) return say(c, "This run's islands are not on the grid.");
                    return say(c, Grid.forceBonus(level, gs) ? "A bonus drifts in." : "No bonus left (or nowhere to put it).");
                }))
                .then(literal("grinder").executes(c -> {
                    // 0.180.0: the Foundry's Grinder, built four blocks in front of you, facing you.
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    net.minecraft.core.Direction f = p.getDirection();
                    Grinder.build(p.serverLevel(), GameState.get(p.serverLevel()), p.blockPosition().relative(f, 5), f.getOpposite(), "Debug");
                    return say(c, "A Grinder stands in front of you.");
                }))
                .then(literal("keyforge").executes(c -> {                                            // 0.187.0
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    net.minecraft.core.Direction f = p.getDirection();
                    KeyForge.build(p.serverLevel(), GameState.get(p.serverLevel()), p.blockPosition().relative(f, 5), f.getOpposite(), "Debug");
                    return say(c, "A Skull Key Crucible stands in front of you.");
                }))
                .then(literal("press").executes(c -> press(c, "copper"))                            // 0.183.0
                        .then(argument("metal", StringArgumentType.word())
                                .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(List.of("copper", "iron", "gold", "diamond"), b))
                                .executes(c -> press(c, StringArgumentType.getString(c, "metal")))))
                .then(literal("coil").executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    GameState gs = GameState.get(level);
                    if (Gullet.active()) return say(c, "The Coil's fight: " + Gullet.status());
                    Gullet.begin(level, gs, new java.util.ArrayList<>(c.getSource().getServer().getPlayerList().getPlayers()));
                    return say(c, "Down to the Coil.");
                }).then(argument("health", IntegerArgumentType.integer(1, 100)).executes(c -> {
                    ServerLevel realm = Arena.realm(c.getSource().getServer());
                    if (!Gullet.active() || realm == null || !(realm.getEntity(Gullet.fight.coil) instanceof Gullet.Coil k)) return say(c, "No fight with the Coil is on.");
                    k.setHealth(k.getMaxHealth() * IntegerArgumentType.getInteger(c, "health") / 100F);
                    return say(c, "The Coil is at " + IntegerArgumentType.getInteger(c, "health") + "%.");
                })))
                .then(literal("guardianmove").then(argument("move", StringArgumentType.word()).executes(c -> {
                    // Dev: the nearest guardian does that move now, at you.
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    var gs = p.level().getEntitiesOfClass(Guardians.Guardian.class, p.getBoundingBox().inflate(64), e -> e.isAlive());
                    if (gs.isEmpty()) return say(c, "No guardian near.");
                    // "break": as if the arena's job had just been done, whatever his guard asks for.
                    if (StringArgumentType.getString(c, "move").equals("break")) {
                        gs.get(0).jobDone();
                        return say(c, "Done.");
                    }
                    return say(c, gs.get(0).force(StringArgumentType.getString(c, "move"), p) ? "Done." : "It cannot do that now.");
                })))
                .then(literal("guardianorder").then(argument("beaten", IntegerArgumentType.integer(-1, 10)).executes(c -> {
                    Arena.debugOrder = IntegerArgumentType.getInteger(c, "beaten");
                    return say(c, "Guardian fights now count " + Arena.order(GameState.get(c.getSource().getServer().overworld())) + " guardians beaten before them.");
                })))
                .then(literal("ferry").then(argument("keys", IntegerArgumentType.integer(-1, 10)).executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    GameState gs = GameState.get(level);
                    Ferryman.debugKeys = IntegerArgumentType.getInteger(c, "keys");
                    if (Ferryman.debugKeys >= 1 && gs.firstKeyRound < 0) gs.firstKeyRound = gs.round;
                    return say(c, "The Ferryman counts " + Ferryman.keys(gs) + " keys; he would pay " + Ferryman.pay(gs) + " stars.");
                })))
                .then(literal("key").executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    Structures.giveKey(level, GameState.get(level));
                    return 1;
                }))
                .then(literal("dropup").then(argument("type", StringArgumentType.word()).executes(c -> {   // 0.190.0
                    // Dev: a pickup on the ground three blocks in front of you, as a monster would leave it.
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    Powerups.Type t = Powerups.Type.byName(StringArgumentType.getString(c, "type"));
                    if (t == null) return say(c, "No such pickup.");
                    Powerups.drop(p.serverLevel(), p.position().add(p.getLookAngle().multiply(3, 0, 3)), t);
                    return say(c, "Dropped " + t.label + ".");
                })))
                .then(literal("gotovault").executes(c -> {                                          // 0.190.0
                    // Dev: into the vault of a keep whose way down is not open yet, past its hatch (as if dug in round it).
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    GameState gs = GameState.get(p.server.overworld());
                    for (GameState.Structure s : gs.structures) {
                        if (s.opened || s.arena.isEmpty() || !Structures.kind(s).equals("keep")) continue;
                        p.teleportTo(p.server.overworld(), s.center.getX() + 0.5, s.center.getY() - 3, s.center.getZ() + 0.5, p.getYRot(), 0F);
                        return say(c, "In the vault of " + s.name + ".");
                    }
                    return say(c, "No keep with its way down still shut.");
                }))
                .then(literal("gotogate").executes(c -> say(c, Grid.goToGate(c.getSource().getPlayerOrException()) ? "At a locked gate." : "No locked gate.")))
                .then(literal("gotoshop").executes(c -> {
                    // 0.182.0: in front of the next island's shop in turn, facing its keeper.
                    ServerPlayer t = c.getSource().getPlayerOrException();
                    GameState gs = GameState.get(c.getSource().getServer());
                    List<GameState.Island> shops = new ArrayList<>();
                    for (GameState.Island i : gs.islands) if (i.stall != null && !t.serverLevel().getEntitiesOfClass(Keepers.Keeper.class, new net.minecraft.world.phys.AABB(i.stall).inflate(1, 2, 1)).isEmpty()) shops.add(i);
                    if (shops.isEmpty()) return say(c, "No island shops.");
                    GameState.Island i = shops.get(Math.floorMod(nextShop++, shops.size()));
                    Keepers.Keeper k = t.serverLevel().getEntitiesOfClass(Keepers.Keeper.class, new net.minecraft.world.phys.AABB(i.stall).inflate(1, 2, 1)).get(0);
                    net.minecraft.core.Direction f = net.minecraft.core.Direction.fromYRot(k.getYRot());
                    net.minecraft.core.BlockPos at = i.stall.relative(f, 7);
                    t.teleportTo(t.serverLevel(), at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, f.getOpposite().toYRot(), 10);
                    return say(c, i.name);
                }))
                .then(literal("gate").executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    GameState gs = GameState.get(level);
                    return say(c, Grid.forceOpen(level, gs) ? "A gate opens." : "No locked gate to a zone of zones.json.");
                }))
                .then(literal("zone").executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    GameState gs = GameState.get(level);
                    return say(c, Grid.forceZone(level, gs) ? "Something drifts in behind the gate." : "No zone behind a gate is open (or nowhere to put anything).");
                }))
                .then(literal("crucified").executes(c -> {
                    // One comes down now, off a cross near a player.
                    ServerLevel level = c.getSource().getServer().overworld();
                    GameState gs = GameState.get(level);
                    java.util.List<net.minecraft.server.level.ServerPlayer> l = Game.targets(level, gs);
                    return say(c, !l.isEmpty() && Crucified.wake(level, gs, l, l.get(0)) ? "One comes down." : "No cross near enough (and far enough).");
                }))
                .then(literal("props").then(argument("pos", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos())
                        .then(argument("radius", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 96)).executes(c -> {
                    // Counts the props (and big props' parts) in a box around a spot: for checking what a zone put down.
                    ServerLevel level = c.getSource().getLevel();
                    net.minecraft.core.BlockPos at = net.minecraft.commands.arguments.coordinates.BlockPosArgument.getBlockPos(c, "pos");
                    int r = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "radius");
                    java.util.Map<String, Integer> n = new java.util.TreeMap<>();
                    for (net.minecraft.core.BlockPos q : net.minecraft.core.BlockPos.betweenClosed(at.offset(-r, -24, -r), at.offset(r, 24, r))) {
                        net.minecraft.world.level.block.Block b = level.getBlockState(q).getBlock();
                        if (b instanceof Props.PropBlock || b instanceof Props.Part)
                            n.merge(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(b).getPath(), 1, Integer::sum);
                    }
                    Nightblock.LOG.info("PROPS {} r{}: {}", at.toShortString(), r, n);
                    return say(c, "Props near " + at.toShortString() + ": " + n);
                }))))
                .then(literal("barricade").executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    return say(c, Gates.debug(level, GameState.get(level), -1));
                }).then(argument("planks", IntegerArgumentType.integer(0, Gates.PLANKS)).executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    return say(c, Gates.debug(level, GameState.get(level), IntegerArgumentType.getInteger(c, "planks")));
                })))
                .then(literal("isle").executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    for (GameState.Island i : GameState.get(level).islands) Nightblock.LOG.info("ISLE {}", String.join("\n", Islands.map(level, i)));
                    return say(c, "Island maps are in the log.");
                }))
                .then(literal("appetite").executes(c -> say(c, Devour.appetite(GameState.get(c.getSource().getServer()), 2000))))
                .then(literal("base").then(argument("blocks", IntegerArgumentType.integer(0, 5000)).executes(c -> {
                    // So many blocks counted as built by the players, in a square floor under whoever asks.
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    GameState gs = GameState.get(p.server);
                    int n = IntegerArgumentType.getInteger(c, "blocks"), side = (int) Math.ceil(Math.sqrt(n));
                    for (int i = 0; i < n; i++) {
                        net.minecraft.core.BlockPos at = p.blockPosition().offset(i % side - side / 2, -1, i / side - side / 2);
                        p.serverLevel().setBlock(at, net.minecraft.world.level.block.Blocks.COBBLESTONE.defaultBlockState(), 3);
                        gs.placedBlocks.add(at.asLong());
                    }
                    Heat.stale();
                    return say(c, "heat here " + String.format("%.2f", Heat.at(p.serverLevel(), gs, p.getX(), p.getZ())));
                })))
                .then(literal("boxodds").executes(c -> {
                    for (String line : Menus.mysteryOdds(100000)) say(c, line);
                    return 1;
                }))
                .then(literal("state").executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    GameState gs = GameState.get(level);
                    StringBuilder sb = new StringBuilder("run=" + gs.run + " origin=" + gs.origin.toShortString() + " nights=" + gs.round
                            + " active=" + gs.roundActive + " toSpawn=" + gs.toSpawn + " boss=" + gs.bossToSpawn + " alive=" + Game.waveMobs(level).size()
                            + " placed=" + gs.placed + " dayTime=" + (level.getDayTime() % 24000L) + " block=" + level.getBlockState(gs.origin).getBlock()
                            + " | " + Claw.debug() + " roadSpawns=" + Game.roadSpawns + " ambushSpawns=" + Game.ambushSpawns + " openSpawns=" + Game.openSpawns + " noRoom=" + Game.noRoomSpawns + " wrightSubs=" + Game.wrightSubstitutes + " lamps=" + gs.lamps.size() + " lampBreaches=" + Game.lampBreaches + " met=" + gs.met
                            + " placedBlocks=" + gs.placedBlocks.size() + " barricades=" + gs.barricades.size() + " boards=" + gs.barricades.keySet().stream().mapToInt(p -> {
                                var st = level.getBlockState(p);
                                return st.is(ModContent.BARRICADE.get()) ? st.getValue(Gates.BOARDS) : 0;
                            }).sum());
                    for (GameState.Island i : gs.islands) sb.append(" | island ").append(i.name).append(" at ").append(i.center.toShortString())
                            .append(" stall=").append(level.getBlockState(i.stall).getBlock());
                    for (ServerPlayer p : c.getSource().getServer().getPlayerList().getPlayers()) {
                        GameState.RunPlayer rp = gs.players.get(p.getUUID());
                        ItemStack held = p.getMainHandItem();
                        sb.append(" | ").append(p.getGameProfile().getName()).append(" pos=").append(p.blockPosition().toShortString())
                                .append(" hp=").append(p.getHealth()).append("/").append(p.getMaxHealth())
                                .append(" mode=").append(p.gameMode.getGameModeForPlayer().getName())
                                .append(" assist=").append(Profiles.get(p).assist).append("~").append(String.format("%.2f", Game.assist(p)))
                                .append(" emeralds=").append(Game.emeralds(p)).append(" shards=").append(Profiles.get(p).shards)
                                .append(rp == null ? " (not joined)" : " downed=" + rp.downed + " revives=" + rp.selfRevives + " perks=" + rp.perks)
                                .append(" held=").append(held).append(held.hasTag() ? held.getTag().toString() : "");
                    }
                    return say(c, sb.toString());
                }))));
    }

    /** A Cartridge Press for that metal, built in front of you, facing you. */
    private static int press(com.mojang.brigadier.context.CommandContext<net.minecraft.commands.CommandSourceStack> c, String metal)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        net.minecraft.core.Direction f = p.getDirection();
        Press.Metal m = Press.Metal.of(metal);
        Press.build(p.serverLevel(), GameState.get(p.serverLevel()), p.blockPosition().relative(f, 5), f.getOpposite(), "Debug", m);
        return say(c, "A Cartridge Press for " + m.one + "s stands in front of you.");
    }
}
