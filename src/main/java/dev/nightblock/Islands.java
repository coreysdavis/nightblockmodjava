package dev.nightblock;

import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import dev.nightblock.NbConfig.IslandDef;
import dev.nightblock.NbConfig.Loot;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Sky islands: after some nights an island drifts in at a distance, further out each time. Most have a market stall
 * (things the bench does not sell), gun boards and machines; some are something else: a pasture, an ore outcrop, a
 * treasure islet, a monsters' nest. Reaching one means building out to it.
 * islands.json holds the designs; IslandPlan decides which of them a run gets and what stands on them; IslandShape
 * and IslandDecor make each one look different. Which islands this run already has is in GameState.
 */
final class Islands {
    private Islands() {}

    static final String LABEL_TAG = "nightblock_island";
    /** On the monsters guarding a nest island; their island's name is in their data under NEST_OF. */
    static final String NEST_TAG = "nightblock_nest";
    private static final String NEST_OF = "NbNest";
    static final int NEST_ASLEEP = 1, NEST_AWAKE = 2, NEST_CLEARED = 3;
    static final String[] COMPASS = {"east", "south-east", "south", "south-west", "west", "north-west", "north", "north-east"};

    static IslandPlan plan(ServerLevel level, GameState gs) {
        return IslandPlan.of(level.getSeed(), gs.run, gs.variedStart);
    }

    /** After a night is survived: the islands whose night has come drift in (one from the run's plan per night at most). */
    static void afterNight(ServerLevel level, GameState gs) {
        if (!NbConfig.settings.skyIslands || !gs.isVoid) {
            Machines.deliverWithoutIsland(level, gs);
            return;
        }
        if (gs.grid) {
            Grid.afterNight(level, gs);
            return;
        }
        Machines.catchUp(level, gs);
        // Designs without a pool: night-0 ones (Star Isle) are always there, the others come one a night, in list order.
        for (IslandDef d : NbConfig.islands) {
            if (d != null && d.name != null && !IslandPlan.pooled(d) && d.afterNight <= 0 && !has(gs, d.name)) spawn(level, gs, d, -1);
        }
        for (IslandDef d : NbConfig.islands) {
            if (d == null || d.name == null || IslandPlan.pooled(d) || d.afterNight <= 0 || d.afterNight > gs.round || has(gs, d.name)) continue;
            spawn(level, gs, d, -1);
            break;
        }
        IslandPlan plan = plan(level, gs);
        for (int i = 0; i < plan.order.size(); i++) {
            IslandDef d = plan.order.get(i);
            if (has(gs, d.name)) continue;
            if (plan.night(i) <= gs.round) spawn(level, gs, plan.dressed(d), i);
            break;
        }
        if (endlessDue(level, gs)) {
            IslandDef e = endlessNext(level, gs, seeded(level, gs, gs.round));
            if (e != null) spawn(level, gs, e, -1);
        }
    }

    /**
     * Endless islands (0.34.0): once every island of the run's plan is here, one more comes every endlessIslandEvery
     * nights, counted from the night the last planned one was due.
     */
    static boolean endlessDue(ServerLevel level, GameState gs) {
        NbConfig.Settings s = NbConfig.settings;
        if (!s.endlessIslands || gs.round <= 0) return false;
        IslandPlan plan = plan(level, gs);
        for (IslandDef d : plan.order) if (!has(gs, d.name)) return false;
        int last = plan.order.isEmpty() ? 0 : night(gs, plan, plan.order.size() - 1);
        int every = Math.max(1, s.endlessIslandEvery);
        return gs.round > last && (gs.round - last) % every == 0;
    }

    /** The next endless island: a pooled design this run has not had yet, or else one again, as "Name II", "Name III"... */
    static IslandDef endlessNext(ServerLevel level, GameState gs, Random rng) {
        IslandPlan plan = plan(level, gs);
        List<IslandDef> spare = new ArrayList<>(), all = new ArrayList<>();
        for (IslandDef d : NbConfig.islands) {
            if (d == null || d.name == null || !IslandPlan.drawn(d)) continue;
            all.add(d);
            if (!has(gs, d.name)) spare.add(d);
        }
        if (!spare.isEmpty()) return plan.dressed(spare.get(rng.nextInt(spare.size())));
        if (all.isEmpty()) return null;
        // The design seen the fewest times comes again, so the repeats go round them all.
        int fewest = Integer.MAX_VALUE;
        List<IslandDef> pick = new ArrayList<>();
        for (IslandDef d : all) {
            int n = comings(gs, d.name);
            if (n < fewest) {
                fewest = n;
                pick.clear();
            }
            if (n == fewest) pick.add(d);
        }
        IslandDef b = pick.get(rng.nextInt(pick.size()));
        int n = 2;
        while (has(gs, IslandPlan.repeatName(b.name, n))) n++;
        IslandDef d = def(IslandPlan.repeatName(b.name, n));
        return d == null ? null : plan.dressed(d);
    }

    private static int comings(GameState gs, String base) {
        int n = 0;
        for (GameState.Island i : gs.islands) {
            if (i.name.equals(base) || (IslandPlan.repeatOf(i.name) > 0 && IslandPlan.repeatBase(i.name).equals(base))) n++;
        }
        return n;
    }

    private static Random seeded(ServerLevel level, GameState gs, int night) {
        return new Random(level.getSeed() * 31 + gs.run * 1_000_003L + night * 7_919L + 0x5EED);
    }

    /** The night after which the plan's i-th island comes: on the grid the first road comes first, so a night later. */
    static int night(GameState gs, IslandPlan plan, int i) {
        int n = plan.night(i);
        return n <= 0 ? 0 : n + (gs.grid ? Math.max(0, NbConfig.settings.gridRoomDelay) : 0);
    }

    /** For /nb island: brings in the next island now, whatever the night. */
    static boolean spawnNext(ServerLevel level, GameState gs) {
        if (gs.grid) return Grid.force(level, gs);
        for (IslandDef d : NbConfig.islands) {
            if (d == null || d.name == null || IslandPlan.pooled(d) || has(gs, d.name)) continue;
            spawn(level, gs, d, -1);
            return true;
        }
        IslandPlan plan = plan(level, gs);
        for (int i = 0; i < plan.order.size(); i++) {
            IslandDef d = plan.order.get(i);
            if (has(gs, d.name)) continue;
            spawn(level, gs, plan.dressed(d), i);
            return true;
        }
        if (NbConfig.settings.endlessIslands) {
            IslandDef e = endlessNext(level, gs, seeded(level, gs, gs.islands.size()));
            if (e != null) {
                spawn(level, gs, e, -1);
                return has(gs, e.name);
            }
        }
        return false;
    }

    /** The islands whose night is exactly this one, as this run has them (for worlds where they cannot be built). */
    static List<IslandDef> arriving(ServerLevel level, GameState gs) {
        List<IslandDef> out = new ArrayList<>();
        for (IslandDef d : NbConfig.islands) {
            if (d != null && d.name != null && !IslandPlan.pooled(d) && d.afterNight > 0 && d.afterNight == gs.round) out.add(d);
        }
        IslandPlan plan = plan(level, gs);
        for (int i = 0; i < plan.order.size(); i++) if (night(gs, plan, i) == gs.round) out.add(plan.dressed(plan.order.get(i)));
        return out;
    }

    /** For /nb islands: what this run's plan holds, one line per island. */
    static List<String> describe(ServerLevel level, GameState gs) {
        List<String> out = new ArrayList<>();
        IslandPlan plan = plan(level, gs);
        for (IslandDef d : NbConfig.islands) {
            if (d != null && d.name != null && !IslandPlan.pooled(d)) out.add(line(gs, d, d.afterNight, d));
        }
        for (int i = 0; i < plan.order.size(); i++) out.add(line(gs, plan.order.get(i), night(gs, plan, i), plan.dressed(plan.order.get(i))));
        int designs = 0;
        for (IslandDef d : NbConfig.islands) if (IslandPlan.drawn(d)) designs++;
        out.add(plan.order.size() + " of " + designs + " pooled designs come this run"
                + (NbConfig.settings.shuffleIslands ? "; guns and machines are dealt afresh each run." : "; each brings what islands.json lists."));
        int extra = 0;
        for (GameState.Island i : gs.islands) {
            IslandDef d = def(i.name);
            if (d == null || !IslandPlan.pooled(d) || plan.order.contains(d)) continue;
            out.add(line(gs, d, 0, plan.dressed(d)) + " (extra)");
            extra++;
        }
        if (NbConfig.settings.endlessIslands) {
            int last = plan.order.isEmpty() ? 0 : night(gs, plan, plan.order.size() - 1);
            out.add("Endless islands: after night " + last + ", one more every " + Math.max(1, NbConfig.settings.endlessIslandEvery)
                    + " nights, for as long as the run lasts (" + extra + " extra so far).");
        }
        return out;
    }

    private static String line(GameState gs, IslandDef d, int night, IslandDef dressed) {
        List<String> bits = new ArrayList<>();
        if (dressed.guns != null && !dressed.guns.isEmpty()) bits.add("guns " + String.join(", ", dressed.guns));
        if (dressed.machines != null && !dressed.machines.isEmpty()) {
            List<String> m = new ArrayList<>();
            for (String id : dressed.machines) m.add(id.replace("nightblock:", ""));
            bits.add("machines " + String.join(", ", m));
        }
        long animals = d.animals == null ? 0 : d.animals.stream().filter(x -> !Meals.gone(x)).count();
        if (animals > 0) bits.add(animals + " animals");
        if (d.guards != null && !d.guards.isEmpty()) bits.add("a nest");
        if (d.ores != null && !d.ores.isEmpty()) bits.add("ores");
        return (has(gs, d.name) ? "[here] " : "[night " + night + "] ") + d.name + (bits.isEmpty() ? "" : ": " + String.join("; ", bits));
    }

    static boolean has(GameState gs, String name) {
        for (GameState.Island i : gs.islands) if (i.name.equals(name)) return true;
        return Devour.resting(gs, name); // eaten by the Coil lately (0.45.0): not dealt again yet
    }

    static IslandDef def(String name) {
        IslandDef d = exact(name);
        if (d != null || IslandPlan.repeatOf(name) == 0) return d;
        // An endless repeat: the design it comes from, under its own name.
        IslandDef b = exact(IslandPlan.repeatBase(name));
        if (b == null || !IslandPlan.pooled(b)) return null;
        IslandDef c = NbConfig.copy(b);
        c.name = name;
        return c;
    }

    private static IslandDef exact(String name) {
        for (IslandDef d : NbConfig.islands) if (d != null && name.equals(d.name)) return d;
        for (NbConfig.ZoneDef z : NbConfig.zones) {
            if (z != null && z.rooms != null) for (IslandDef d : z.rooms) if (d != null && name.equals(d.name)) return d;
            // A destination's stall goes by the destination's name (0.69.0).
            if (z != null && z.destinations != null) for (NbConfig.DestinationDef dd : z.destinations) {
                if (dd != null && dd.stall != null && name.equals(dd.name)) return Destinations.stallDef(dd);
            }
        }
        return null;
    }

    /** The design as this run has it (its guns and machines are this run's), or null. */
    static IslandDef dressed(ServerLevel level, GameState gs, String name) {
        IslandDef d = def(name);
        return d == null ? null : plan(level, gs).dressed(d);
    }

    /** Where a machine is this run, for hints: "on Smithy Crag, which arrives after night 3." */
    static String whereIs(String machine) {
        for (IslandDef d : NbConfig.islands) {
            if (d == null || IslandPlan.pooled(d) || d.machines == null) continue;
            for (String m : d.machines) if (m != null && m.endsWith(machine)) return "on " + d.name + (d.afterNight > 0 ? ", which arrives after night " + d.afterNight + "." : ".");
        }
        IslandPlan plan = IslandPlan.current();
        for (int i = 0; plan != null && i < plan.order.size(); i++) {
            for (String m : plan.machines(plan.order.get(i))) {
                if (m != null && m.endsWith(machine)) return "on " + plan.order.get(i).name + (plan.night(i) <= 0 ? "." : ", which arrives after night "
                        + (plan.night(i) + ("grid".equalsIgnoreCase(NbConfig.settings.islandLayout) ? Math.max(0, NbConfig.settings.gridRoomDelay) : 0)) + ".");
            }
        }
        return "a machine on one of the sky islands.";
    }

    private static Random seeded(ServerLevel level, GameState gs, IslandDef d) {
        return new Random(level.getSeed() * 31 + gs.run * 1_000_003L + d.name.hashCode());
    }

    /**
     * For the grid: builds this island with its centre in that column, its top "height" above "base", if the space is
     * empty. The stepping stones lead from "from" (the end of the road it hangs off, or the home block).
     */
    static boolean spawnAt(ServerLevel level, GameState gs, IslandDef d, int index, BlockPos base, BlockPos from) {
        Devour.purgeNear(level, gs, base, Grid.cell() / 2 + 4);
        Random rng = seeded(level, gs, d);
        int r = radius(d);
        IslandShape sh = IslandShape.make(d.shape, r, rng);
        StructureTemplate saved = Workshop.template(level, d);
        int reach = saved != null ? Workshop.reach(d, saved) : reach(sh);
        rng.nextInt(3);
        BlockPos c = base.above(index < 0 ? d.height : d.height + rng.nextInt(3) - 1);
        if (saved != null ? !Workshop.clear(level, d, saved, c) : !clear(level, c, reach, r)) return false;
        place(level, gs, d, rng, sh, r, reach, c, from);
        return true;
    }

    /** True when there is empty space for an outlying lobe with its top at c. */
    static boolean roomFor(ServerLevel level, BlockPos c) {
        return clear(level, c, 8, 5);
    }

    /**
     * An outlying lobe of an island, in the next cell of the map: more of the same ground (and ore, and decoration),
     * joined on by an isthmus from the last lobe.
     */
    static void outlier(ServerLevel level, IslandDef d, BlockPos from, BlockPos c, Random rng) {
        IslandShape sh = IslandShape.make("rugged", 4 + rng.nextInt(2), rng);
        IslandDecor.ground(level, c, sh, d, rng);
        net.minecraft.world.level.block.Block top = IslandDecor.block(d.topBlock, Blocks.GRASS_BLOCK), fill = IslandDecor.block(d.fillBlock, Blocks.DIRT);
        int dx = from.getX() - c.getX(), dz = from.getZ() - c.getZ(), n = Math.max(1, Math.max(Math.abs(dx), Math.abs(dz)));
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        double phase = rng.nextDouble() * Math.PI * 2;
        for (int i = 0; i <= n; i++) {
            // Not a ruler-straight causeway: it sways a little on the way over.
            int sway = (int) Math.round(2.2 * Math.sin(Math.PI * 2 * i / n + phase) * Math.sin(Math.PI * i / n));
            int x = c.getX() + Math.round((float) dx * i / n) + (Math.abs(dx) >= Math.abs(dz) ? 0 : sway);
            int z = c.getZ() + Math.round((float) dz * i / n) + (Math.abs(dx) >= Math.abs(dz) ? sway : 0);
            for (int ox = -1; ox <= 1; ox++) for (int oz = -1; oz <= 1; oz++) {
                if (ox != 0 && oz != 0 && rng.nextInt(3) == 0) continue;
                int depth = ox == 0 && oz == 0 ? 3 : 1 + rng.nextInt(2);
                for (int y = 0; y > -depth; y--) {
                    m.set(x + ox, c.getY() + y, z + oz);
                    if (level.getBlockState(m).isAir()) level.setBlock(m, (y == 0 ? top : fill).defaultBlockState(), 2);
                }
            }
        }
        IslandDecor.decorate(level, c, sh, d, rng, null, 0);
        level.sendParticles(ParticleTypes.CLOUD, c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, 60, 4, 1.5, 4, 0.02);
    }

    /** How far this design's ground will reach from its centre this run. */
    /** The island's core radius, 2-6; an arena with a stall is at least arenaRadius across (0.70.0), so it has a middle. */
    static int radius(IslandDef d) {
        int r = Math.max(2, Math.min(6, d.radius));
        if (NbConfig.settings.islandArenas && d.stall) r = Math.max(r, Math.max(2, Math.min(6, NbConfig.settings.arenaRadius)));
        return r;
    }

    static int reachOf(ServerLevel level, GameState gs, IslandDef d) {
        StructureTemplate saved = Workshop.template(level, d);
        if (saved != null) return Workshop.reach(d, saved);
        return reach(IslandShape.make(d.shape, radius(d), seeded(level, gs, d)));
    }

    /** index: the island's place in the run's plan (it sets the distance), or -1 for a design without a pool. */
    static void spawn(ServerLevel level, GameState gs, IslandDef d, int index) {
        NbConfig.Settings s = NbConfig.settings;
        BlockPos o = gs.origin;
        Random rng = seeded(level, gs, d);
        int r = radius(d);
        IslandShape sh = IslandShape.make(d.shape, r, rng);
        StructureTemplate saved = Workshop.template(level, d);
        int reach = saved != null ? Workshop.reach(d, saved) : reach(sh);
        int k = gs.islands.size();
        // Spread around the home island: each island at the golden angle from the one before.
        double angle = Math.toRadians(gs.run * 53 + k * 137.5);
        int want = index < 0 ? d.distance : s.islandFirstDistance + index * s.islandDistanceStep + rng.nextInt(3);
        int height = index < 0 ? d.height : d.height + rng.nextInt(3) - 1;
        BlockPos c = null;
        for (int tries = 0; tries < 8 && c == null; tries++) {
            int dist = Math.max(reach + 6, want) + tries * 5;
            BlockPos at = new BlockPos(o.getX() + (int) Math.round(Math.cos(angle) * dist), o.getY() + height,
                    o.getZ() + (int) Math.round(Math.sin(angle) * dist));
            if (saved != null ? Workshop.clear(level, d, saved, at) : clear(level, at, reach, r)) c = at;
        }
        if (c == null) {
            Nightblock.LOG.warn("Nightblock: no room for sky island {}", d.name);
            Devour.noRoom(level, gs);
            return;
        }
        place(level, gs, d, rng, sh, r, reach, c, o);
    }

    /** An island of an underground zone (0.173.0): its stall and what goes with it, set up in a chamber that is already there. */
    static void chamber(ServerLevel level, GameState gs, IslandDef d, BlockPos c, BlockPos stall, Direction front) {
        boolean nest = d.guards != null && !d.guards.isEmpty();
        if (d.stall && NbConfig.settings.shopkeepers) {
            Keepers.build(level, stall, d, front);
            BlockPos[] b = Keepers.box(stall, front, d);
            Areas.addRun(level.getServer(), d.name + " shop", b[0], b[1]);
        } else if (d.stall) buildStall(level, stall, d);
        if (!nest) chest(level, d.stall ? Keepers.beside(stall, front, d) : stall, d);
        GameState.Island isl = new GameState.Island();
        isl.name = d.name;
        isl.center = c;
        isl.radius = isl.reach = 8;
        isl.nest = nest ? NEST_ASLEEP : 0;
        isl.stall = stall;
        isl.arena = front;
        gs.islands.add(isl);
        List<String> machines = Machines.furnish(level, gs, isl, d);
        GunBoards.build(level, gs, isl, d);
        isl.arena = null;
        isl.animalDay = gs.round + 1;
        gs.setDirty();
        WorldMap.note(gs, d.name, d.desc, machines.isEmpty() ? "" : "Machines: " + String.join(", ", machines) + ".", "", "");
        Notices.all(level, Notices.card(Items.CANDLE, ChatFormatting.AQUA, d.name, d.desc, "A wall has come down: " + d.name + " is open. " + d.desc).map());
    }

    private static void place(ServerLevel level, GameState gs, IslandDef d, Random rng, IslandShape sh, int r, int reach, BlockPos c, BlockPos from) {
        NbConfig.Settings s = NbConfig.settings;
        BlockPos o = gs.origin;
        boolean nest = d.guards != null && !d.guards.isEmpty();
        Arena a = arena(level, gs, c, sh, r, d, from);
        build(level, c, sh, d, rng, !nest, a);
        GameState.Island isl = new GameState.Island();
        isl.name = d.name;
        isl.center = c;
        isl.radius = r;
        isl.reach = reach;
        isl.nest = nest ? NEST_ASLEEP : 0;
        isl.stall = a.stall();
        isl.arena = a.middle() ? a.front() : null;
        if (Workshop.template(level, d) != null) {
            isl.turn = Workshop.turn(a.front());
            isl.faces = a.front();
            Nightblock.LOG.info("Saved island {} at {} turned {} to face {}", d.name, c.toShortString(), isl.turn, a.front());
        }
        gs.islands.add(isl);
        // A shop booth is kept whole for the rest of the run.
        if (d.stall && NbConfig.settings.shopkeepers && Workshop.template(level, d) == null) {
            BlockPos[] b = Keepers.box(a.stall(), a.front(), d);
            Areas.addRun(level.getServer(), d.name + " shop", b[0], b[1]);
        }
        gs.setDirty();
        List<String> machines = new ArrayList<>(Machines.furnish(level, gs, isl, d));
        int stands = (int) machines.stream().filter(n -> n.endsWith("Star Stand")).count();
        if (stands > 1) {
            machines.removeIf(n -> n.endsWith("Star Stand"));
            machines.add(0, stands + " star stands");
        }
        List<String> guns = GunBoards.build(level, gs, isl, d);
        // Decoration goes on last, into whatever room the stall, the machines and the boards left.
        if (Workshop.template(level, d) == null) IslandDecor.decorate(level, c, sh, d, rng, isl.arena, a.room());
        // 0.182.0: now and then a bench to take home, for anybody who would rather not mine a source block for one.
        if (Workshop.template(level, d) == null && !nest) {
            String bench = IslandDecor.bench(level, c, sh, isl.arena);
            if (bench != null) machines.add(bench + " (yours to take)");
        }
        isl.arena = null;
        // Star Isle and the like never bring the first one while the starting shop can.
        boolean source = Sources.island(level, gs, c, r + 2, a.stall(), IslandPlan.drawn(d) || !IslandPlan.opening(d) && (gs.round > 0 || !s.startShop), rng);
        int animals = IslandDecor.creatures(level, c, sh, d.animals, rng).size();
        isl.animalDay = gs.round + 1;
        if (s.steppingStones) for (BlockPos stone : IslandDecor.stones(level, from, c, reach, d, rng)) isl.stones.add(stone.asLong());

        int dx = c.getX() - o.getX(), dz = c.getZ() - o.getZ();
        int octant = Math.floorMod((int) Math.round(Math.atan2(dz, dx) / (Math.PI / 4)), 8);
        int dist = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
        int up = c.getY() - o.getY();
        WorldMap.note(gs, d.name, d.desc, machines.isEmpty() ? "" : "Machines: " + String.join(", ", machines) + ".",
                animals > 0 ? "Animals live there." : "", source ? "It has a source block." : "");
        // 0.92.0: with the map there, chat only says that it came. Runs from before the grid have no map.
        // Runs from before the grid have no map, so their card keeps the way there.
        String way = dist + " blocks to the " + COMPASS[octant]
                + (up >= 6 ? ", high above" : up <= -6 ? ", down below" : "") + ".";
        String full = d.name + " has drifted in" + (gs.grid ? ". " + d.desc : ", " + way + " " + d.desc
                + (machines.isEmpty() ? "" : " Machines: " + String.join(", ", machines) + ".")
                + (guns.isEmpty() ? "" : " Guns on the wall: " + String.join(", ", guns) + ".")
                + (animals > 0 ? " Animals live there." : "")
                + (nest ? " Something is asleep on it." : ""));
        // Gun upgrades are easy to miss, so when it has any the card is about them.
        List<String> forGuns = new ArrayList<>();
        if (d.machines != null) for (String id : d.machines) {
            if (id == null || !(id.contains("upgrade_") || id.contains("amplifier") || id.contains("gunsmith") || id.contains("wonder_engine"))) continue;
            net.minecraft.resources.ResourceLocation rl = net.minecraft.resources.ResourceLocation.tryParse(id);
            if (rl != null && net.minecraftforge.registries.ForgeRegistries.BLOCKS.containsKey(rl)) {
                forGuns.add(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(rl).getName().getString());
            }
        }
        boolean upgrades = !forGuns.isEmpty() && !machines.isEmpty();
        if (upgrades) full += " For your guns: " + String.join(", ", forGuns) + ". Hold a gun and press F on one.";
        String said = upgrades ? "For your guns: " + String.join(", ", forGuns) + "." : d.desc;
        if (d.machines != null && d.machines.contains(Grenades.HEN_HOUSE)) {
            said = "A Hen House is here: it sells Disco Hens. " + said;
            full += " A Hen House is here: it sells Disco Hens, a little dearer each time. Monsters cannot resist them.";
        }
        if (d.machines != null && d.machines.contains(Gear.STAND)) {
            said = "A Gear Stand is here: one tool or piece of gear to wear. " + said;
            full += " A Gear Stand is here. Everyone can wear one tool for getting about: a zipline launcher, a grapple or a foam gun.";
        }
        Notices.Notice card = Notices.card(nest ? Items.ZOMBIE_HEAD : upgrades ? Items.ANVIL : Items.FILLED_MAP, ChatFormatting.AQUA, d.name, gs.grid ? said : way + " " + said, full).at(c);
        // 0.152.0: what stands beside the block on the first day is there to be found, and it is on the map: no card.
        if (!IslandPlan.opening(d)) Notices.all(level, gs.grid ? card.map() : card);
        Machines.placeBoxIfNone(level, gs);
        level.playSound(null, c, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 2.0F, 0.7F);
        level.sendParticles(ParticleTypes.CLOUD, c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, 80, r, 1.5, r, 0.02);
    }

    /**
     * For the island workshop: the island as it would arrive, with its middle at c, but not part of the run - nobody is
     * told, nothing is remembered. "isl" is a stand-in for the machines and boards to be hung on.
     */
    static String preview(ServerLevel level, GameState gs, IslandDef d, GameState.Island isl, BlockPos c) {
        Random rng = seeded(level, gs, d);
        int r = radius(d);
        IslandShape sh = IslandShape.make(d.shape, r, rng);
        StructureTemplate saved = Workshop.template(level, d);
        isl.radius = r;
        isl.reach = saved != null ? Workshop.reach(d, saved) : reach(sh);
        build(level, c, sh, d, rng, d.guards == null || d.guards.isEmpty(), plain(c, gs.origin));
        Machines.furnish(level, gs, isl, d);
        GunBoards.build(level, gs, isl, d);
        if (saved == null) IslandDecor.decorate(level, c, sh, d, rng, null, 0);
        return saved != null ? "its saved build" : "grown from its recipe (each run grows it a little differently; once saved it stays as it is)";
    }

    /** How far the island's ground reaches from its centre, in blocks. */
    private static int reach(IslandShape sh) {
        double far = sh.r;
        for (int dx = -sh.ext; dx <= sh.ext; dx++)
            for (int dz = -sh.ext; dz <= sh.ext; dz++)
                if (sh.has(dx, dz)) far = Math.max(far, Math.sqrt(dx * dx + dz * dz));
        return (int) Math.ceil(far);
    }

    private static boolean clear(ServerLevel level, BlockPos c, int reach, int r) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -reach - 2; dx <= reach + 2; dx++)
            for (int dz = -reach - 2; dz <= reach + 2; dz++)
                for (int dy = -r - 5; dy <= 6; dy++) {
                    m.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz);
                    if (!level.getBlockState(m).isAir()) return false;
                }
        return true;
    }

    /**
     * Where the stall goes and which way it faces. As an arena (0.70.0): on the rim across from the way in ("from", the
     * road's end), facing it, as far back as the flat core allows; "room" is how far its counter stands from the middle,
     * and "middle" is true when that leaves the middle free for a set-piece.
     */
    record Arena(BlockPos stall, Direction front, boolean middle, int room) {}

    private static Arena plain(BlockPos c, BlockPos home) {
        return new Arena(c.above(), Keepers.front(c, home), false, 0);
    }

    private static Arena arena(ServerLevel level, GameState gs, BlockPos c, IslandShape sh, int r, IslandDef d, BlockPos from) {
        // A saved build (0.73.0): its stall stays in the middle, and the whole build turns so that its front - the
        // south side in the workshop, where the stall faces - looks down the road it hangs off.
        if (Workshop.template(level, d) != null) return from == null ? plain(c, gs.origin) : new Arena(c.above(), Keepers.front(c, from), false, 0);
        if (!NbConfig.settings.islandArenas || !d.stall || from == null) return plain(c, gs.origin);
        Direction front = Keepers.front(c, from), back = front.getOpposite(), right = front.getClockWise();
        for (int k = r - 1; k >= 2; k--) {
            boolean ok = true;
            // The booth (3 across, from a step behind to two in front), the chest to its left and a step round it.
            for (int x = -2; x <= 2 && ok; x++)
                for (int f = -1; f <= 2 && ok; f++) {
                    int dx = back.getStepX() * k + right.getStepX() * x + front.getStepX() * f;
                    int dz = back.getStepZ() * k + right.getStepZ() * x + front.getStepZ() * f;
                    ok = sh.has(dx, dz) && sh.top(dx, dz) == 0;
                }
            if (ok) return new Arena(c.above().relative(back, k), front, k - 2 >= 2, k - 2);
        }
        return plain(c, gs.origin);
    }

    private static void build(ServerLevel level, BlockPos c, IslandShape sh, IslandDef d, Random rng, boolean chest, Arena a) {
        // A build saved in the island workshop stands in for the ground, the tree and (later) the decoration.
        StructureTemplate saved = Workshop.template(level, d);
        if (saved != null) Workshop.place(level, d, saved, c, Workshop.turn(a.front()));
        else IslandDecor.ground(level, c, sh, d, rng);
        // The stall: the counter, two posts and an awning.
        BlockPos s = a.stall();
        boolean booth = d.stall && saved == null && NbConfig.settings.shopkeepers;
        Direction front = a.front();
        boolean moved = !s.equals(c.above());
        if (booth) Keepers.build(level, s, d, front);
        else if (d.stall) buildStall(level, s, d);
        else level.setBlock(c, Blocks.GLOWSTONE.defaultBlockState(), 2); // a light at the centre instead

        // Beside a booth rather than in front of its counter.
        if (chest) chest(level, booth ? Keepers.beside(s, front, d) : moved ? s.relative(front.getCounterClockWise(), 2)
                : saved != null ? c.above().relative(front, 2) : c.offset(0, 1, 2), d);
        if (saved == null && d.tree != null && !d.tree.isEmpty()) {
            ResourceLocation id = ResourceLocation.tryParse(d.tree);
            // Clear of the stall: a tree needs free space around its trunk. In an arena it stands on the rim to the
            // stall's right, out of the middle.
            BlockPos at = moved ? treeSpot(c, sh, front) : c.offset(-2, 1, -2);
            // 0.184.0: a larger shop's place may stand where the tree would: then there is no tree.
            boolean room = true;
            if (booth) {
                BlockPos[] b = Keepers.box(s, front, d);
                room = !new net.minecraft.world.phys.AABB(b[0]).minmax(new net.minecraft.world.phys.AABB(b[1])).inflate(1, 0, 1).contains(at.getCenter());
            }
            if (id != null && room) {
                level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                        .getHolder(ResourceKey.create(Registries.CONFIGURED_FEATURE, id))
                        .ifPresent(h -> {
                            ConfiguredFeature<?, ?> f = h.value();
                            f.place(level, level.getChunkSource().getGenerator(), level.getRandom(), at);
                        });
            }
        }
        // A name over the stall, readable from home.
        ArmorStand label = EntityType.ARMOR_STAND.create(level);
        if (label != null) {
            label.moveTo(s.getX() + 0.5, s.getY() + (booth ? Keepers.labelY(d) : 2.2), s.getZ() + 0.5);
            label.setInvisible(true);
            label.setNoGravity(true);
            label.setInvulnerable(true);
            label.setCustomName(Component.literal(d.name).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            label.setCustomNameVisible(true);
            net.minecraft.nbt.CompoundTag t = label.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            t.putBoolean("Marker", true);
            label.load(t);
            label.addTag(LABEL_TAG);
            level.addFreshEntity(label);
        }
    }

    static void chest(ServerLevel level, BlockPos at, IslandDef d) {
        if (d.chestLoot == null || d.chestLoot.isEmpty()) return;
        level.setBlock(at, Blocks.CHEST.defaultBlockState(), 3);
        if (level.getBlockEntity(at) instanceof ChestBlockEntity cb) {
            int slot = 0;
            for (Loot l : OneBlock.noFood(d.chestLoot)) {
                ItemStack st = OneBlock.stack(l);
                if (!st.isEmpty() && slot * 2 < cb.getContainerSize()) cb.setItem(slot++ * 2, st);
            }
            Offering.maybe(cb, NbConfig.settings.offeringChestChance);   // 0.170.0
        }
    }

    private static BlockPos treeSpot(BlockPos c, IslandShape sh, Direction front) {
        Direction right = front.getClockWise();
        for (int k = sh.r - 1; k >= 2; k--) {
            int dx = right.getStepX() * k, dz = right.getStepZ() * k;
            if (sh.has(dx, dz) && sh.top(dx, dz) == 0) return c.offset(dx, 1, dz);
        }
        return c.offset(-2, 1, -2);
    }

    private static void buildStall(ServerLevel level, BlockPos s, IslandDef d) {
        level.setBlock(s, ModContent.MARKET_STALL.get().defaultBlockState(), 3);
        Block post = Blocks.OAK_FENCE, awning = IslandDecor.block(d.awningBlock, Blocks.RED_WOOL);
        for (int side : new int[]{-1, 1}) {
            level.setBlock(s.offset(side, 0, 0), post.defaultBlockState(), 3);
            level.setBlock(s.offset(side, 1, 0), post.defaultBlockState(), 3);
        }
        for (int dx = -1; dx <= 1; dx++) level.setBlock(s.offset(dx, 2, 0), awning.defaultBlockState(), 3);
        level.setBlock(s.offset(0, 1, 0), Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true), 3);
    }

    /** A market stall was used: open its island's shop. */
    static void openStall(ServerPlayer p, BlockPos pos) {
        GameState gs = GameState.get(p.server);
        for (GameState.Island i : gs.islands) {
            if (!i.stall.equals(pos)) continue;
            IslandDef d = selling(p, i.name);
            if (d != null) {
                if (!Shutters.stallShut(p, d)) Menus.islandShop(p, d);
                return;
            }
        }
        Game.tell(p, "Nobody is minding this stall.", ChatFormatting.GRAY);
    }

    /** An island with what its shop sells in this run, whether the stall or its keeper is asked. */
    static IslandDef selling(ServerPlayer p, String name) {
        IslandDef d = def(name);
        if (d == null || !IslandPlan.pooled(d)) return d;
        d = NbConfig.copy(d);
        d.shop = plan(p.server.overworld(), GameState.get(p.server)).counter(d);
        return d;
    }

    // ------------------------------------------------------------------ nests

    /**
     * 0.99.0: on every odd-numbered day an island that came with animals gets one more, while fewer than
     * animalsPerIsland live there. It waits until the island is loaded, or its animals could not be counted.
     */
    private static void newAnimals(ServerLevel level, GameState gs) {
        int day = gs.round + 1, most = NbConfig.settings.animalsPerIsland;
        if (most <= 0 || day % 2 == 0 || gs.roundActive || gs.over) return;
        for (GameState.Island i : gs.islands) {
            if (i.animalDay >= day) continue;
            IslandDef d = dressed(level, gs, i.name);
            if (d == null || d.animals == null || d.animals.stream().allMatch(Meals::gone)) continue;
            int r = Math.max(i.radius, i.reach) + 2, half = Grid.cell() / 2;
            // The island itself, and the cells of its outlying lobes: its animals wander over to those.
            net.minecraft.world.phys.AABB own = new net.minecraft.world.phys.AABB(i.center).inflate(r, 14, r), box = own;
            for (GameState.Tile t : gs.tiles) if (i.name.equals(t.island))
                box = box.minmax(new net.minecraft.world.phys.AABB(Grid.centre(gs, t.cx, t.cz, t.level)).inflate(half, 14, half));
            boolean loaded = true;
            for (int x = (int) box.minX >> 4; loaded && x <= (int) box.maxX >> 4; x++)
                for (int z = (int) box.minZ >> 4; loaded && z <= (int) box.maxZ >> 4; z++)
                    loaded = level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(x, z));
            if (!loaded) continue;
            i.animalDay = day;
            gs.setDirty();
            if (level.getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class, box,
                    a -> a.isAlive() && (own.intersects(a.getBoundingBox()) || WorldMap.under(gs, a.blockPosition(), i.name))).size() >= most) continue;
            BlockPos at = grazing(level, i, r);
            net.minecraft.world.entity.EntityType<?> type = net.minecraft.world.entity.EntityType.byString(d.animals.get(Game.RNG.nextInt(d.animals.size()))).orElse(null);
            if (at == null || type == null || !NbConfig.settings.farmAnimals && Meals.farm(type)) continue;
            if (type.spawn(level, at, net.minecraft.world.entity.MobSpawnType.EVENT) instanceof net.minecraft.world.entity.Mob m) m.setPersistenceRequired();
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.getX() + 0.5, at.getY() + 0.7, at.getZ() + 0.5, 12, 0.4, 0.4, 0.4, 0);
        }
    }

    /** Open ground on an island, or null. */
    private static BlockPos grazing(ServerLevel level, GameState.Island i, int r) {
        for (int n = 0; n < 60; n++) {
            BlockPos at = i.center.offset(Game.RNG.nextInt(2 * r + 1) - r, 0, Game.RNG.nextInt(2 * r + 1) - r);
            at = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
            if (Math.abs(at.getY() - i.center.getY()) > 5 || !level.getBlockState(at).getCollisionShape(level, at).isEmpty() || !level.getFluidState(at).isEmpty()) continue;
            net.minecraft.world.level.block.state.BlockState on = level.getBlockState(at.below());
            if (on.is(net.minecraft.tags.BlockTags.DIRT) || on.is(net.minecraft.tags.BlockTags.ANIMALS_SPAWNABLE_ON)) return at;
        }
        return null;
    }

    /** Twice a second: a nest wakes when someone sets foot on its island, and pays out when its monsters are gone. */
    static void tick(ServerLevel level, GameState gs) {
        if (level.getGameTime() % 10 != 0) return;
        if (level.getGameTime() % 100 == 0) {
            Keepers.upgrade(level, gs);
            newAnimals(level, gs);
        }
        for (GameState.Island i : gs.islands) {
            if (i.nest == NEST_ASLEEP) {
                int reach = Math.max(i.radius, i.reach);
                for (ServerPlayer p : level.players()) {
                    if (!p.isAlive() || p.isSpectator()) continue;
                    double dx = p.getX() - (i.center.getX() + 0.5), dz = p.getZ() - (i.center.getZ() + 0.5);
                    if (dx * dx + dz * dz <= (reach + 0.5) * (reach + 0.5) && Math.abs(p.getY() - i.center.getY()) < 6) {
                        wake(level, gs, i);
                        break;
                    }
                }
            } else if (i.nest == NEST_AWAKE) {
                // Only judged while the island is loaded, or monsters in an unloaded chunk would count as gone.
                if (level.getGameTime() < i.nestAt + 40 || !level.isPositionEntityTicking(i.center)) continue;
                List<? extends Mob> left = level.getEntities(EntityTypeTest.forClass(Mob.class),
                        m -> m.isAlive() && m.getTags().contains(NEST_TAG) && i.name.equals(m.getPersistentData().getString(NEST_OF)));
                if (left.isEmpty()) cleared(level, gs, i);
            }
        }
    }

    private static void wake(ServerLevel level, GameState gs, GameState.Island i) {
        IslandDef d = def(i.name);
        List<String> ids = new ArrayList<>();
        if (d != null && d.guards != null) {
            ids.addAll(d.guards);
            if (d.guardExtraNights > 0 && !d.guards.isEmpty()) for (int n = gs.round / d.guardExtraNights; n > 0; n--) ids.add(d.guards.get(0));
        }
        int n = 0;
        List<BlockPos> spots = groundSpots(level, i);
        Random rng = new Random(level.getGameTime());
        java.util.Collections.shuffle(spots, rng);
        for (String id : ids) {
            ResourceLocation rl = ResourceLocation.tryParse(id == null ? "" : id);
            EntityType<?> type = rl != null && net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.containsKey(rl)
                    ? net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(rl) : null;
            net.minecraft.world.entity.Entity e = type == null ? null : type.create(level);
            if (!(e instanceof Mob mob)) {
                if (e != null) e.discard();
                continue;
            }
            BlockPos at = spots.isEmpty() ? i.center.above(2) : spots.get(n % spots.size());
            mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, rng.nextFloat() * 360F, 0);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), net.minecraft.world.entity.MobSpawnType.EVENT, null, null);
            mob.setPersistenceRequired();
            Structures.sunproof(mob);
            mob.addTag(NEST_TAG);
            mob.getPersistentData().putString(NEST_OF, i.name);
            level.addFreshEntity(mob);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 12, 0.3, 0.6, 0.3, 0.01);
            n++;
        }
        i.nest = NEST_AWAKE;
        i.nestAt = level.getGameTime();
        gs.setDirty();
        if (n == 0) {
            cleared(level, gs, i);
            return;
        }
        Notices.all(level, Notices.card(Items.ZOMBIE_HEAD, ChatFormatting.RED, i.name + " wakes up!", "Clear out its " + n + " monsters for the treasure.", "").danger().at(i.center));
        level.playSound(null, i.center, SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 2.5F, 0.6F);
    }

    private static void cleared(ServerLevel level, GameState gs, GameState.Island i) {
        i.nest = NEST_CLEARED;
        gs.setDirty();
        IslandDef d = def(i.name);
        BlockPos at = i.center.offset(0, 1, 2);
        if (!level.getBlockState(at).canBeReplaced() || level.getBlockState(at.below()).isAir()) {
            List<BlockPos> spots = groundSpots(level, i);
            if (!spots.isEmpty()) at = spots.get(0);
        }
        if (d != null) chest(level, at, d);
        Notices.all(level, Notices.card(Items.CHEST, ChatFormatting.GREEN, i.name + " is quiet", "Its treasure chest is waiting there.", "").at(at));
        level.playSound(null, i.center, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 2.0F, 1.0F);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 40, 1.5, 1.0, 1.5, 0.02);
    }

    /** Free standing room on an island as it is now: solid ground with two blocks of air above, nearest the middle first. */
    private static List<BlockPos> groundSpots(ServerLevel level, GameState.Island i) {
        List<BlockPos> out = new ArrayList<>();
        int reach = Math.max(i.radius, i.reach);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) continue;
                for (int dy = 3; dy >= 0; dy--) {
                    m.set(i.center.getX() + dx, i.center.getY() + dy, i.center.getZ() + dz);
                    if (level.getBlockState(m).getCollisionShape(level, m).isEmpty()) continue;
                    if (level.getBlockState(m.above()).isAir() && level.getBlockState(m.above(2)).isAir()
                            && level.getBlockState(m).isCollisionShapeFullBlock(level, m)) out.add(m.above().immutable());
                    break;
                }
            }
        }
        out.sort(java.util.Comparator.comparingDouble(p -> p.distSqr(i.center)));
        return out;
    }

    /** For /nb debug isle: the island seen from above (one letter per column's highest block) and what it is made of. */
    static List<String> map(ServerLevel level, GameState.Island i) {
        List<String> out = new ArrayList<>();
        int reach = Math.max(i.radius, i.reach) + 1;
        java.util.TreeMap<String, Integer> count = new java.util.TreeMap<>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int columns = 0;
        for (int dz = -reach; dz <= reach; dz++) {
            StringBuilder row = new StringBuilder();
            for (int dx = -reach; dx <= reach; dx++) {
                char ch = ' ';
                boolean ground = false;
                for (int dy = 9; dy >= -reach - 8; dy--) {
                    m.set(i.center.getX() + dx, i.center.getY() + dy, i.center.getZ() + dz);
                    net.minecraft.world.level.block.state.BlockState st = level.getBlockState(m);
                    if (st.isAir()) continue;
                    String id = String.valueOf(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(st.getBlock()));
                    count.merge(id, 1, Integer::sum);
                    if (ch != ' ') continue;
                    int lift = dy;
                    boolean own = id.startsWith("nightblock:");
                    ch = own ? '#' : id.contains("leaves") || id.contains("log") ? 'T' : id.contains("chest") ? 'C' : id.contains("water") ? '~'
                            : st.isCollisionShapeFullBlock(level, m) ? (lift <= 0 ? '.' : lift == 1 ? '1' : lift == 2 ? '2' : '^') : '*';
                    ground = true;
                }
                if (ground) columns++;
                row.append(ch);
            }
            out.add(row.toString());
        }
        out.add(0, i.name + " at " + i.center.toShortString() + ": radius " + i.radius + ", reach " + i.reach + ", " + columns + " columns, "
                + i.stones.size() + " stepping stones, nest " + i.nest);
        out.add(count.toString());
        return out;
    }

    /**
     * True when (x, z) is on an island, or on one of its stepping stones, that nobody is standing on: wave monsters
     * do not appear there, since they could not reach anyone and the night would never end.
     */
    static boolean idle(GameState gs, int x, int z, List<ServerPlayer> targets) {
        if (Grid.idle(gs, x, z, targets)) return true;
        for (GameState.Island i : gs.islands) {
            for (long packed : i.stones) {
                if (BlockPos.getX(packed) != x || BlockPos.getZ(packed) != z) continue;
                for (ServerPlayer p : targets) {
                    double px = p.getX() - (x + 0.5), pz = p.getZ() - (z + 0.5);
                    if (px * px + pz * pz <= 9) return false;
                }
                return true;
            }
            int reach = Math.max(i.radius, i.reach);
            int dx = x - i.center.getX(), dz = z - i.center.getZ();
            if (dx * dx + dz * dz > (reach + 1) * (reach + 1)) continue;
            for (ServerPlayer p : targets) {
                double px = p.getX() - (i.center.getX() + 0.5), pz = p.getZ() - (i.center.getZ() + 0.5);
                if (px * px + pz * pz <= (reach + 3) * (reach + 3)) return false;
            }
            return true;
        }
        return false;
    }
}
