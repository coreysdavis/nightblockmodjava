package dev.nightblock;

import net.minecraft.world.item.Items;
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
 * Players swallowed are downed (no revive marker they could reach) and start over from nothing (0.108.0, Game.eaten):
 * only their stars, and what stars bought, are left. Islands eaten come back to be dealt again after devourReturnNights; source blocks eaten grow back in their
 * old spot after devourSourceReturnTicks (a full day). Locked gates are never eaten. When
 * the map has no room left for a piece the game needs, the next dawn's feeding is a sure thing.
 *
 * 0.45.1: it eats at most devourGrowthShare of what drifted in since it last fed, so the map keeps growing. Home can be
 * eaten (later in a run, now and then, with a long countdown): the home block grows back a day later, and until then
 * "home" for getting up and falling off is Star Isle. Workbenches it swallows (Arsenal Bench, Relic Shrine...) it spits
 * out again onto Star Isle. A source block that grew back where it fed goes when a new piece drifts into that spot.
 *
 * 0.105.0: nothing is safe but a locked gate. Star Isle and structures are on the menu too (they come again later, a
 * structure with its vault shut once more, so no key is ever lost), home is one piece among the others, and what the
 * players have built on draws it (Heat). A Moon Amulet under a blood moon calls it to where its user stands (summon).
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
    /** How many map pieces there were just after it last fed: it eats only from what has come since. */
    int tilesAfter = -1;
    /** Home was eaten: the game time the home block grows back (-1: home is there). */
    long homeBackAt = -1;
    /** Source blocks that grew back where it fed, still floating there: a new piece in that spot takes them away. */
    final List<Long> drift = new ArrayList<>();
    private final List<net.minecraft.world.item.ItemStack> spat = new ArrayList<>();
    /** Coil Offerings standing on the map, oldest first (0.170.0). */
    final List<Long> offerings = new ArrayList<>();
    /** What is marked is an offering's piece: once fed, it is full for longer. */
    boolean offered;
    /** Its jaws have shut on what is marked: whoever stood there is swallowed, and the ground is going (0.87.0). */
    private boolean snapped;
    // transient: the bite in progress
    private List<AABB> boxes = List.of();
    @Nullable
    private BiteShape shape;
    private boolean deepSent, warned30, warned10, waiting;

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
        d.tilesAfter = t.contains("tilesAfter") ? t.getInt("tilesAfter") : -1;
        d.homeBackAt = t.contains("homeBackAt") ? t.getLong("homeBackAt") : -1;
        for (long x : t.getLongArray("drift")) d.drift.add(x);
        d.snapped = t.getBoolean("snapped");
        for (Tag x : t.getList("spat", Tag.TAG_COMPOUND)) d.spat.add(net.minecraft.world.item.ItemStack.of((CompoundTag) x));
        for (long x : t.getLongArray("offerings")) d.offerings.add(x);
        d.offered = t.getBoolean("offered");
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
        t.putInt("tilesAfter", tilesAfter);
        t.putLong("homeBackAt", homeBackAt);
        t.putLongArray("drift", drift.stream().mapToLong(Long::longValue).toArray());
        t.putBoolean("snapped", snapped);
        ListTag sp = new ListTag();
        for (net.minecraft.world.item.ItemStack st : spat) sp.add(st.save(new CompoundTag()));
        t.put("spat", sp);
        t.putLongArray("offerings", offerings.stream().mapToLong(Long::longValue).toArray());
        t.putBoolean("offered", offered);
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
            d.tilesAfter = -1;
            d.homeBackAt = -1;
            d.drift.clear();
            d.boxes = List.of();
            d.shape = null;
            d.snapped = false;
            d.spat.clear();
            d.offerings.clear();
            d.offered = false;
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

    /** Home was eaten and its block has not grown back yet. */
    static boolean homeGone(ServerLevel level, GameState gs) {
        return gs.initialized && of(level, gs).homeBackAt >= 0;
    }

    private static boolean starIsle(GameState gs) {
        return gs.islands.stream().anyMatch(i -> i.name.toLowerCase(java.util.Locale.ROOT).contains("star isle"));
    }

    /** Where "home" is while home is gone: Star Isle's top, or else the top of the nearest piece of the map. */
    static BlockPos refuge(ServerLevel level, GameState gs) {
        List<BlockPos> tries = new ArrayList<>();
        for (GameState.Island i : gs.islands) if (i.name.toLowerCase(java.util.Locale.ROOT).contains("star isle")) tries.add(i.center);
        List<Tile> near = new ArrayList<>(gs.tiles);
        near.removeIf(t -> t.cx == 0 && t.cz == 0 && t.level == 0);
        near.sort((a, b) -> Integer.compare(Math.abs(a.cx) + Math.abs(a.cz) + Math.abs(a.level), Math.abs(b.cx) + Math.abs(b.cz) + Math.abs(b.level)));
        for (Tile t : near) tries.add(Grid.centre(gs, t.cx, t.cz, t.level));
        for (BlockPos c : tries) {
            for (int[] o : new int[][]{{0, 0}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}, {3, 3}, {-3, -3}}) {
                BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(c.getX() + o[0], c.getY() + 14, c.getZ() + o[1]);
                for (int k = 0; k < 30; k++, m.move(0, -1, 0)) {
                    if (!level.isLoaded(m)) break;
                    if (!level.getBlockState(m).getCollisionShape(level, m).isEmpty()
                            && level.getBlockState(m.above()).getCollisionShape(level, m.above()).isEmpty()
                            && level.getBlockState(m.above(2)).getCollisionShape(level, m.above(2)).isEmpty()) return m.above().immutable();
                }
            }
        }
        // Nothing anywhere: a little glass floor where home was.
        BlockPos o = gs.origin;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
            if (level.getBlockState(o.offset(dx, 0, dz)).isAir()) level.setBlock(o.offset(dx, 0, dz), Blocks.GLASS.defaultBlockState(), 3);
        return o.above();
    }

    /**
     * A new piece is coming into this spot: source blocks that grew back here after a feeding, and those still to,
     * go (0.45.1). r: how far out from c, across.
     */
    static void purgeNear(ServerLevel level, GameState gs, BlockPos c, int r) {
        Devour d = current;
        if (d == null || d.run != gs.run) return;
        boolean any = d.sourcesBack.removeIf(sb -> near(BlockPos.of(sb[0]), c, r));
        for (int i = d.drift.size() - 1; i >= 0; i--) {
            BlockPos p = BlockPos.of(d.drift.get(i));
            if (!near(p, c, r)) continue;
            d.drift.remove(i);
            any = true;
            gs.sources.remove(Long.valueOf(p.asLong()));
            gs.sourceLeft.remove(p.asLong());
            level.setBlock(p, AIR, 3);
            if (level.getBlockState(p.below()).is(Blocks.STONE_BRICKS)) level.setBlock(p.below(), AIR, 3);
            for (Entity e : level.getEntities((Entity) null, new AABB(p).inflate(1.5, 2.5, 1.5), e -> e.getTags().contains(Structures.LABEL_TAG))) e.discard();
            gs.setDirty();
        }
        if (any) d.setDirty();
    }

    private static boolean near(BlockPos p, BlockPos c, int r) {
        return Math.abs(p.getX() - c.getX()) <= r && Math.abs(p.getZ() - c.getZ()) <= r;
    }

    /** How many pieces it may eat now: a share of what has drifted in since it last fed. */
    private static int budget(GameState gs, Devour d) {
        if (d.tilesAfter < 0) {
            d.tilesAfter = 0;
            d.setDirty();
        }
        return (int) Math.floor(Math.max(0, gs.tiles.size() - d.tilesAfter) * Mth.clamp(NbConfig.settings.devourGrowthShare, 0, 1));
    }

    /** How often it feeds after that many nights (settings "devourSteps", 0.137.0); null: not yet. */
    static NbConfig.DevourStep pace(int nights) {
        NbConfig.Settings s = NbConfig.settings;
        if (nights < s.devourFromNight) return null;
        NbConfig.DevourStep now = new NbConfig.DevourStep(s.devourFromNight, s.devourEveryNights, s.devourChance);
        for (NbConfig.DevourStep x : s.devourSteps) if (x.night <= nights && x.night >= now.night) now = x;
        return now;
    }

    /** At dawn: perhaps it means to feed today. */
    static void dawn(ServerLevel level, GameState gs) {
        NbConfig.Settings s = NbConfig.settings;
        Devour d = of(level, gs);
        current = d;
        if (!s.devour || !gs.grid || d.markAt >= 0 || !d.marked.isEmpty()) return;
        NbConfig.DevourStep pace = pace(gs.round);
        boolean due = d.needed || pace != null && gs.round - d.lastRound >= pace.every && RNG.nextDouble() < pace.chance;
        if (!due || !d.needed && budget(gs, d) < 1) return;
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
        if (d.homeBackAt >= 0 && now >= d.homeBackAt && level.isLoaded(gs.origin)) {
            // The home block grows back where it always was (OneBlock puts it there now that it may).
            d.homeBackAt = -1;
            d.setDirty();
            Notices.all(level, Notices.card(Items.GRASS_BLOCK, ChatFormatting.GREEN, "The home block is back", "Build out from it again.", "The block at home has grown back, alone in the sky where home was. Build out from it again."));
        }
        // Source blocks it ate grow back where they were, a day later.
        if (now % 20 == 0 && !d.sourcesBack.isEmpty()) {
            for (int i = d.sourcesBack.size() - 1; i >= 0; i--) {
                long[] sb = d.sourcesBack.get(i);
                if (now < sb[1]) continue;
                BlockPos p = BlockPos.of(sb[0]);
                if (!level.isLoaded(p)) continue;
                d.sourcesBack.remove(i);
                if (!gs.sources.contains(sb[0])) {
                    Structures.source(level, gs, p);
                    d.drift.add(sb[0]);
                }
                Notices.all(level, Notices.card(Items.GRASS_BLOCK, ChatFormatting.GREEN, "A source block is back", "It grew again where the Coil fed.", ""));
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
        waitForFight(level, gs, d, tiles, now);
        long bite = d.biteAt;
        if (now < bite) warn(level, gs, d, tiles, now);
        else biting(level, gs, d, tiles, now - bite);
    }

    /** The least it still takes to come once the fight it waited for is over, in ticks. */
    private static final int AFTER_FIGHT = 60 * 20;

    /** 0.179.0: while the guardian of a structure it has marked is being fought, its countdown stops at a minute. */
    private static void waitForFight(ServerLevel level, GameState gs, Devour d, List<Tile> tiles, long now) {
        if (d.snapped) return;
        boolean fight = false;
        for (Tile t : tiles) if (t.kind.equals("structure")) {
            GameState.Structure s = Structures.byName(gs, t.island);
            fight |= s != null && Arena.fightIn(s) != null;
        }
        if (!fight) {
            d.waiting = false;
            return;
        }
        long more = now + AFTER_FIGHT - d.biteAt;
        if (more <= 0) return;
        d.biteAt += more;
        d.markedAt += more;
        d.warned30 = d.warned10 = false;
        d.setDirty();
        if (d.waiting) return;
        d.waiting = true;
        Notices.all(level, Notices.card(Items.ENDER_EYE, ChatFormatting.RED, "The Coil waits", "It takes " + names(gs, tiles) + " once the fight below is over.", ""));
    }

    /** 0.179.0: it is all but there for that structure (or biting it): no fight with its guardian may begin now. */
    static boolean closeOn(ServerLevel level, GameState gs, String structure) {
        Devour d = of(level, gs);
        if (d.marked.isEmpty() || d.biteAt - level.getGameTime() > 200) return false;
        for (Tile t : tiles(gs, d)) if (t.kind.equals("structure") && structure.equals(t.island)) return true;
        return false;
    }

    private static void clear(Devour d) {
        d.marked.clear();
        d.markAt = d.biteAt = -1;
        d.boxes = List.of();
        d.shape = null;
        d.snapped = false;
        d.deepSent = d.warned30 = d.warned10 = false;
        d.offered = d.waiting = false;
        d.setDirty();
    }

    // ---------------------------------------------------------------- offerings (0.170.0)

    /** The piece of the map an offering stands on, if the Coil could eat it; null: none. */
    @Nullable
    private static Tile offeredTile(GameState gs, BlockPos pos) {
        if (!gs.grid) return null;
        Tile t = Grid.tileAt(gs, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        return t == null || isHome(t) || !edible(gs, t) ? null : t;
    }

    /** The whole of the place an offering stands on, however many pieces of the map it takes up. */
    private static List<Tile> place(GameState gs, Tile t) {
        List<Tile> pick = new ArrayList<>(List.of(t));
        if (t.kind.equals("site")) for (Tile o : gs.tiles) if (o != t && o.kind.equals("site") && o.island.equals(t.island)) pick.add(o);
        return pick;
    }

    /** A Coil Offering is set down. Null if it may stand there, else why not (it then goes back to the hand). */
    @Nullable
    static String offer(ServerLevel level, GameState gs, BlockPos pos, @Nullable ServerPlayer by) {
        if (!gs.initialized || !gs.grid || !NbConfig.settings.devour) return "The Coil does not feed in this world.";
        Tile t = gs.grid ? Grid.tileAt(gs, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) : null;
        if (t == null) return "Set it on an island or a road, where the Coil could reach it.";
        if (isHome(t)) return "Not at home: set it on the island you want the Coil to eat instead.";
        if (!edible(gs, t)) return "The locked gate keeps the Coil away from here. Set it somewhere else.";
        Devour d = of(level, gs);
        current = d;
        long now = level.getGameTime();
        if (!d.offerings.contains(pos.asLong())) d.offerings.add(pos.asLong());
        d.setDirty();
        level.playSound(null, pos, SoundEvents.WARDEN_NEARBY_CLOSER, SoundSource.BLOCKS, 1.5F, 0.6F);
        List<Tile> pick = place(gs, t);
        String where = names(gs, pick);
        if (!d.marked.isEmpty()) {
            boolean already = false;
            for (Tile p : pick) already |= d.marked.contains(key(p));
            if (already) {
                d.offered = true;
                Offering.take(level, pos);
                if (by != null) Game.tell(by, "The Coil is coming for " + where + " already. It will be full for longer.", ChatFormatting.DARK_RED);
                return null;
            }
            if (d.snapped || now >= d.biteAt) return null;   // too late: it is biting; this one waits for next time
            turn(level, gs, d, pick, now, pos);
            return null;
        }
        Notices.all(level, Notices.card(Offering.ITEM.get(), ChatFormatting.DARK_RED, "An offering for the Coil", "When it next feeds, it will take " + where + ".",
                (by == null ? "Someone" : by.getGameProfile().getName()) + " has set an offering on " + where + ". The next time the Coil feeds it will swallow "
                        + where + " and nothing else."));
        return null;
    }

    /** The Coil was hunting something else: it turns to the offering, and what it had marked is spared. */
    private static void turn(ServerLevel level, GameState gs, Devour d, List<Tile> pick, long now, BlockPos pos) {
        NbConfig.Settings s = NbConfig.settings;
        String spared = names(gs, tiles(gs, d));
        long total = Math.max(20, d.biteAt - d.markedAt);
        long left = Math.max(d.biteAt - now, Math.max(20, s.devourOfferingTurnSeconds) * 20L);
        d.marked.clear();
        d.boxes = List.of();
        d.shape = null;
        lobes(gs, pick);
        for (Tile t : pick) d.marked.add(key(t));
        d.biteAt = now + left;
        d.markedAt = d.biteAt - Math.max(total, left);
        d.deepSent = false;
        d.warned30 = left <= 600;
        d.warned10 = left <= 200;
        d.offered = true;
        d.setDirty();
        Offering.take(level, pos);
        String where = names(gs, pick);
        Notices.all(level, Notices.card(Offering.ITEM.get(), ChatFormatting.DARK_RED, "The Coil turns to the offering", "It spares " + spared + ". Keep off " + where + ".",
                "The Coil has turned away from " + spared + " to the offering on " + where + ". It rises under " + where + " instead.").danger().map());
        Game.sighting(level.getServer(), 2, bearing(gs, middle(gs, pick)));
        level.playSound(null, pos, SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 8.0F, 0.6F);
    }

    /** A Coil Offering is gone (broken, or eaten). */
    static void withdrawn(ServerLevel level, GameState gs, BlockPos pos) {
        Devour d = current != null && current.run == gs.run ? current : of(level, gs);
        if (d.offerings.remove(Long.valueOf(pos.asLong()))) d.setDirty();
    }

    /** The oldest offering still standing on something the Coil could eat, with its place; it is taken. Null: none. */
    @Nullable
    private static List<Tile> offered(ServerLevel level, GameState gs, Devour d) {
        for (int i = 0; i < d.offerings.size(); i++) {
            BlockPos p = BlockPos.of(d.offerings.get(i));
            if (level.isLoaded(p) && !level.getBlockState(p).is(Offering.BLOCK.get())) {
                d.offerings.remove(i--);
                d.setDirty();
                continue;
            }
            Tile t = offeredTile(gs, p);
            if (t == null) continue;
            Offering.take(level, p);
            d.offered = true;
            return place(gs, t);
        }
        return null;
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

    static boolean isHome(Tile t) {
        return t.cx == 0 && t.cz == 0 && t.level == 0;
    }

    /** 0.178.0: whether the Coil is after the piece of the map there just now. */
    static boolean hunts(ServerLevel level, GameState gs, BlockPos p) {
        Tile t = Grid.tileAt(gs, p.getX(), p.getY(), p.getZ());
        return t != null && get(level).marked.contains(key(t));
    }

    static boolean edible(GameState gs, Tile t) {
        // 0.178.0: not the road's end where the Ferryman or the supply balloon is (Berth).
        for (BlockPos p : new BlockPos[]{gs.ferryAt, gs.balloonAt}) if (p != null && Grid.tileAt(gs, p.getX(), p.getY(), p.getZ()) == t) return false;
        if (isHome(t)) return false;                                         // home: only on its own (see mark)
        switch (t.kind) {
            case "hall", "elbow", "tee", "cross", "stairs", "room", "site", "structure", "annex" -> {}
            default -> { return false; }
        }
        return t.gate < 0 || t.opened;                                       // a locked gate keeps a zone's way in
    }

    private static void mark(ServerLevel level, GameState gs, Devour d, long now) {
        mark(level, gs, d, now, false, Integer.MAX_VALUE);
    }

    private static void mark(ServerLevel level, GameState gs, Devour d, long now, boolean forceHome, int cap) {
        NbConfig.Settings s = NbConfig.settings;
        d.markAt = -1;
        int allowed = Math.min(cap, d.needed ? Math.max(1, s.devourMaxTiles) : budget(gs, d));
        // Home, now and then, later in a run - on its own, and with a long countdown to carry things off it.
        Tile home = null;
        for (Tile t : gs.tiles) if (isHome(t)) home = t;
        // Only where the countdown ends by day: nobody should have to carry their base off in the dark.
        boolean daylight = level.getDayTime() % 24000L + Math.max(20, s.devourHomeWarnSeconds) * 20L + 600 < s.nightStartTime;
        boolean homeOk = home != null && d.homeBackAt < 0 && gs.tiles.size() > 1 && allowed >= 1 && (forceHome || s.devourHome && daylight && !gs.roundActive);
        if (!forceHome && allowed >= 1) {
            // An offering: it takes that, and only that (0.170.0).
            List<Tile> fed = offered(level, gs, d);
            if (fed != null) {
                devourMark(level, gs, d, now, fed);
                return;
            }
        }
        if (forceHome) {
            if (homeOk) {
                markHome(level, gs, d, now, home);
                return;
            }
            d.setDirty();
            return;
        }
        List<Tile> pool = new ArrayList<>();
        for (Tile t : gs.tiles) if (edible(gs, t)) pool.add(t);
        if (homeOk) pool.add(home);
        if (pool.isEmpty() || allowed < 1) {
            d.setDirty();
            return;
        }
        Tile start = choose(gs, pool);
        if (start == null) {
            d.setDirty();
            return;
        }
        if (start == home) {
            markHome(level, gs, d, now, home);
            return;
        }
        pool.remove(home);
        pool.removeIf(t -> t.kind.equals("annex"));
        int want = Math.min(allowed, 1 + RNG.nextInt(Math.max(1, s.devourMaxTiles)));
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
        devourMark(level, gs, d, now, pick);
    }

    /** It goes for what the players have built (Heat); all else being equal, rather far from home than near. */
    @Nullable
    private static Tile choose(GameState gs, List<Tile> pool) {
        int far = 1;
        for (Tile t : pool) far = Math.max(far, Math.abs(t.cx) + Math.abs(t.cz));
        double[] want = new double[pool.size()];
        double total = 0;
        for (int i = 0; i < want.length; i++) {
            Tile t = pool.get(i);
            // An outlying lobe goes with its island, so it is not a pick of its own.
            want[i] = t.kind.equals("annex") ? 0 : 0.4 + 0.6 * (Math.abs(t.cx) + Math.abs(t.cz)) / far + Math.max(0, NbConfig.settings.devourHeat) * Heat.tile(gs, t);
            total += want[i];
        }
        double roll = RNG.nextDouble() * total;
        Tile got = null;
        for (int i = 0; i < want.length; i++) {
            if (want[i] <= 0) continue;
            got = pool.get(i);
            if ((roll -= want[i]) <= 0) break;
        }
        return got;
    }

    /** For /nb debug appetite: how often each piece would be the one it goes for, out of n. */
    static String appetite(GameState gs, int n) {
        List<Tile> pool = new ArrayList<>();
        for (Tile t : gs.tiles) if (edible(gs, t) || isHome(t)) pool.add(t);
        Map<String, Integer> got = new java.util.TreeMap<>();
        for (int i = 0; i < n; i++) {
            Tile t = choose(gs, pool);
            if (t != null) got.merge((isHome(t) ? "HOME" : t.kind + " " + t.island) + " @" + key(t) + String.format(" heat %.2f", Heat.tile(gs, t)), 1, Integer::sum);
        }
        return got.toString();
    }

    /** An island or a structure goes with its outlying lobes and its grounds. */
    private static void lobes(GameState gs, List<Tile> pick) {
        for (Tile p : new ArrayList<>(pick)) {
            if (p.island == null || p.island.isEmpty() || p.kind.equals("site")) continue;
            for (Tile t : gs.tiles) if (t.island.equals(p.island) && !t.kind.equals("site") && !pick.contains(t)) pick.add(t);
        }
    }

    private static void devourMark(ServerLevel level, GameState gs, Devour d, long now, List<Tile> pick) {
        NbConfig.Settings s = NbConfig.settings;
        lobes(gs, pick);
        for (Tile t : pick) d.marked.add(key(t));
        d.biteAt = now + Math.max(20, s.devourWarnSeconds) * 20L;
        d.markedAt = now;
        d.boxes = boxes(gs, pick);
        d.deepSent = d.warned30 = d.warned10 = false;
        d.setDirty();
        BlockPos c = middle(gs, pick);
        String when = s.devourWarnSeconds / 60 + ":" + String.format("%02d", s.devourWarnSeconds % 60);
        // The countdown stands on every screen until it rises (NoticeHud.dangers).
        Notices.all(level, Notices.card(Items.ENDER_EYE, ChatFormatting.RED, "The Coil is hunting", (gs.grid ? "" : "In " + when + ": ") + "Keep off " + names(gs, pick) + ".",
                "The Coil has marked " + names(gs, pick) + ". It rises " + when + " after that.").danger().map());
        // Everybody looks up: its head, in that quarter of the sky, turned to stare.
        Game.sighting(level.getServer(), 2, bearing(gs, c));
        level.playSound(null, c, SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 8.0F, 0.5F);
    }

    /** A Moon Amulet held up under a blood moon: it comes for the ground that player stands on. False: nothing spent. */
    static boolean summon(ServerPlayer p, ServerLevel level, GameState gs) {
        Devour d = of(level, gs);
        current = d;
        if (!d.marked.isEmpty()) {
            Machines.refuse(p, "The Coil is coming already.");
            return false;
        }
        Tile t = p.level() == level ? Grid.tileAt(gs, p.getX(), p.getY(), p.getZ()) : null;
        double cell = Grid.cell();
        if (t == null || Math.abs((p.getX() - gs.origin.getX()) / cell - t.cx) > 0.6 || Math.abs((p.getZ() - gs.origin.getZ()) / cell - t.cz) > 0.6) {
            Machines.refuse(p, "Stand on the ground the Coil should come for.");
            return false;
        }
        if (isHome(t) ? d.homeBackAt >= 0 : !edible(gs, t)) {
            Machines.refuse(p, isHome(t) ? "Home is gone already." : "The locked gate keeps the Coil away from here.");
            return false;
        }
        long now = level.getGameTime();
        d.markAt = -1;
        level.playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 0.4F);
        if (isHome(t)) {
            markHome(level, gs, d, now, t);
            return true;
        }
        // The whole of the place, however many pieces of the map it takes up.
        List<Tile> pick = new ArrayList<>(List.of(t));
        if (t.kind.equals("site")) for (Tile o : gs.tiles) if (o != t && o.kind.equals("site") && o.island.equals(t.island)) pick.add(o);
        devourMark(level, gs, d, now, pick);
        return true;
    }

    private static void markHome(ServerLevel level, GameState gs, Devour d, long now, Tile home) {
        NbConfig.Settings s = NbConfig.settings;
        int secs = Math.max(20, s.devourHomeWarnSeconds);
        d.marked.add(key(home));
        d.biteAt = now + secs * 20L;
        d.markedAt = now;
        d.boxes = boxes(gs, List.of(home));
        d.deepSent = d.warned30 = d.warned10 = false;
        d.setDirty();
        String when = secs / 60 + ":" + String.format("%02d", secs % 60);
        Notices.all(level, Notices.card(Items.ENDER_EYE, ChatFormatting.RED, "The Coil will eat HOME!", (gs.grid ? "" : "In " + when + ". ") + "Carry what you need to another island.",
                "The Coil has marked HOME. In " + when + " it will swallow the home island whole - the block, your base, your chests and everything in them. "
                + "Carry what you need over to another island. Workbenches it swallows it will spit out onto " + (starIsle(gs) ? "Star Isle" : "the nearest island") + "; "
                + "the home block grows back a day later.").danger());
        Game.sighting(level.getServer(), 2, 0);
        level.playSound(null, gs.origin, SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 8.0F, 0.5F);
    }

    private static String names(GameState gs, List<Tile> tiles) {
        List<String> n = new ArrayList<>();
        for (Tile t : tiles) if (isHome(t)) return "the home island";
        int roads = 0;
        for (Tile t : tiles) {
            if (!t.kind.equals("home") && t.island != null && !t.island.isEmpty()) {
                if (!n.contains(t.island)) n.add(t.island);
            } else roads++;
        }
        if (roads > 0) n.add(roads == 1 ? "a piece of road" : roads + " pieces of road");
        return String.join(" and ", n);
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
        // A piece that is not marked may hang right above or below a marked one, nearer than the boxes reach: it keeps
        // what is its own, from 5 under its road to 7 over it (0.87.0).
        for (Tile t : tiles) {
            BlockPos c = Grid.centre(gs, t.cx, t.cz, t.level);
            int lo = Integer.MIN_VALUE, hi = Integer.MAX_VALUE, lh = Grid.levelHeight();
            for (Tile o : gs.tiles) {
                if (o.cx != t.cx || o.cz != t.cz || o.level == t.level || tiles.contains(o)) continue;
                int y = gs.origin.getY() + o.level * lh;
                if (o.level > t.level) hi = Math.min(hi, y - 5);
                else lo = Math.max(lo, y + lh * (o.up >= 0 || o.kind.equals("structure") ? 1 : 0) + 7);
            }
            for (AABB b : whole(gs, t)) {
                double y0 = Math.max(b.minY, lo), y1 = Math.min(b.maxY, hi);
                if (y0 <= c.getY() && y1 > c.getY()) out.add(new AABB(b.minX, y0, b.minZ, b.maxX, y1, b.maxZ));
            }
        }
        return out;
    }

    private static List<AABB> whole(GameState gs, Tile t) {
        List<AABB> out = new ArrayList<>();
        int half = Grid.cell() / 2, lh = Grid.levelHeight();
        BlockPos c = Grid.centre(gs, t.cx, t.cz, t.level);
        int top = c.getY() + lh * (t.kind.equals("stairs") ? 2 : 1) + 10;
        out.add(new AABB(c.getX() - half, c.getY() - 16, c.getZ() - half, c.getX() + half, top, c.getZ() + half));
        // 0.173.0: the ground over the Crypt rolls out past its edge where nothing is beyond it.
        if (t.deep) for (int side = 0; side < 4; side++) {
            int nx = t.cx + Grid.DX[side], nz = t.cz + Grid.DZ[side];
            Tile n = Grid.at(gs, nx, nz, t.level), over = Grid.at(gs, nx, nz, t.level + 1);
            if (n != null && n.deep || over != null && over.deep) continue;
            int w = n != null || over != null ? 4 : 6;
            int x = c.getX() + Grid.DX[side] * half, z = c.getZ() + Grid.DZ[side] * half, rx = Grid.DX[side] == 0 ? half : w, rz = Grid.DZ[side] == 0 ? half : w;
            out.add(new AABB(x - rx, c.getY() - 10, z - rz, x + rx, top, z + rz));
        }
        if (t.kind.equals("site")) {
            // A way in that something meets runs on past its own cell, over the gap to where the next road's arm ends:
            // five to walk on and a rail either side (Destinations.causeway), a block off the middle when it is turned.
            for (int side = 0; side < 4; side++) {
                int dx = Grid.DX[side], dz = Grid.DZ[side];
                Tile next = Grid.at(gs, t.cx + dx, t.cz + dz, t.level);
                if ((t.open & 1 << side) == 0 || next != null && (next.kind.equals("site") || (next.joined & 1 << (side + 2 & 3)) != 0)) continue;
                // North and west the last of it lies where the next road's own arm ends, if there is one: that is the road's.
                int gap = Grid.gap() / 2 - (dx + dz < 0 && next != null ? 1 : 0);
                int ex = c.getX() + dx * half, ez = c.getZ() + dz * half;
                GameState.Island isl = next != null && next.kind.equals("room") ? island(gs, next.island) : null;
                if (isl != null) gap = Math.min(gap, Math.abs(dx != 0 ? isl.center.getX() - ex : isl.center.getZ() - ez) - isl.reach - 1);
                if (gap <= 0) continue;
                int x0 = dx == 0 ? ex - 4 : dx < 0 ? ex - gap : ex, z0 = dz == 0 ? ez - 4 : dz < 0 ? ez - gap : ez;
                out.add(new AABB(x0, c.getY() - 4, z0, x0 + (dx == 0 ? 8 : gap), c.getY() + 3, z0 + (dz == 0 ? 8 : gap)));
            }
        }
        if (t.kind.equals("room")) {
            GameState.Island isl = island(gs, t.island);
            if (isl != null) {
                int r = isl.reach + 3;
                out.add(new AABB(isl.center.getX() - r, isl.center.getY() - isl.radius - 9, isl.center.getZ() - r,
                        isl.center.getX() + r + 1, isl.center.getY() + 12, isl.center.getZ() + r + 1));
            }
        }
        return out;
    }

    /** The boxes of what is marked now (for the checks of SimRunBite). */
    static List<AABB> boxesNow(ServerLevel level, GameState gs) {
        return boxes(gs, tiles(gs, of(level, gs)));
    }

    /** Whether the bite takes what is there. */
    static boolean eats(ServerLevel level, GameState gs, List<AABB> boxes, BlockPos p) {
        return inside(boxes, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5);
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
            // With a map there is a countdown on the screen already.
            if (!gs.grid) Notices.all(level, Notices.card(Items.ENDER_EYE, ChatFormatting.RED, "The Coil: 30 seconds", "The clouds churn under " + names(gs, tiles) + ".", "").danger());
        }
        if (left <= 200 && !d.warned10) {
            d.warned10 = true;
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
            for (AABB b : d.boxes) if (b.getYsize() > 10) radius = Math.max(radius, (int) Math.max(Math.abs(b.maxX - c.getX()), Math.abs(b.minX - c.getX())));
            for (AABB b : d.boxes) if (b.getYsize() > 10) radius = Math.max(radius, (int) Math.max(Math.abs(b.maxZ - c.getZ()), Math.abs(b.minZ - c.getZ())));
            int bottom = Integer.MAX_VALUE, top = Integer.MIN_VALUE;
            for (AABB b : d.boxes) {
                bottom = Math.min(bottom, (int) b.minY);
                top = Math.max(top, (int) b.maxY);
            }
            for (ServerPlayer p : level.players()) Net.sendDevour(p, c, radius, bottom, top);
            level.playSound(null, c.below(10), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 10.0F, 0.5F);
        }
        if (t < SNAP) {
            // Nobody need be near enough to keep the marked ground loaded: it is held ready, or the bite would miss it.
            if (t % 40 == 0) hold(level, d);
            if (t == SNAP - 8) level.playSound(null, c, SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 12.0F, 0.5F);
            return;
        }
        if (!d.snapped) {
            d.snapped = true;
            d.setDirty();
            level.playSound(null, c, SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.HOSTILE, 12.0F, 0.5F);
            level.playSound(null, c, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 8.0F, 0.6F);
            // Home is gone from this moment: nobody gets up there, and its block does not grow back mid-bite.
            if (tiles.stream().anyMatch(Devour::isHome)) d.homeBackAt = level.getGameTime() + Math.max(20, NbConfig.settings.devourSourceReturnTicks);
            swallow(level, gs, d);
            eatSources(level, gs, d);
        }
        // The blocks go over the next ticks, first the mouthful, then the ragged rest of it (BiteShape), so no one tick
        // has to do it all. After a restart mid-bite this starts over, and passes quickly over what is gone already.
        if (d.shape == null) {
            hold(level, d);
            List<BlockPos> middles = new ArrayList<>();
            for (Tile tile : tiles) middles.add(Grid.centre(gs, tile.cx, tile.cz, tile.level));
            d.shape = new BiteShape(d.boxes, middles, Grid.cell(), d.markedAt);
        }
        if (!d.shape.done()) {
            List<Net.Crumb> crumbs = new ArrayList<>();
            d.shape.eat(t - SNAP, (x, z, y0, y1, all) -> eatColumn(level, d, x, z, y0, y1, all, crumbs));
            if (!crumbs.isEmpty()) {
                for (ServerPlayer p : level.players()) if (p.distanceToSqr(c.getX(), p.getY(), c.getZ()) < 200 * 200) Net.sendCrumbs(p, crumbs);
            }
            // Breaking off, it cracks and rumbles.
            if (t >= SNAP + BiteShape.HANG && t % 7 == 0) level.playSound(null, c, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 5.0F, 0.5F + 0.2F * RNG.nextFloat());
        }
        if (t >= GONE && d.shape.done()) finish(level, gs, d, tiles);
    }

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    /** At most so many blocks a tick are shown falling. */
    private static final int CRUMBS = 48;

    /** Keeps the chunks under the marked pieces loaded for the bite (the tickets run out by themselves). */
    private static void hold(ServerLevel level, Devour d) {
        for (AABB b : d.boxes) {
            for (int x = Mth.floor(b.minX) >> 4; x <= Mth.floor(b.maxX) >> 4; x++) {
                for (int z = Mth.floor(b.minZ) >> 4; z <= Mth.floor(b.maxZ) >> 4; z++) {
                    net.minecraft.world.level.ChunkPos cp = new net.minecraft.world.level.ChunkPos(x, z);
                    level.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.PORTAL, cp, 2, cp.getWorldPosition());
                }
            }
        }
    }

    private static void eatColumn(ServerLevel level, Devour d, int x, int z, int y0, int y1, boolean all, List<Net.Crumb> crumbs) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = y1; y >= y0; y--) {
            p.set(x, y, z);
            BlockState st = level.getBlockState(p);
            if (st.isAir() || !all && !d.shape.mouthful(x, y, z)) continue;
            // Workbenches it cannot stomach: they come back out (0.45.1).
            if (st.getBlock() instanceof ModContent.StationBlock && st.getBlock() != ModContent.MARKET_STALL.get() || st.is(ModContent.HALLOW_LAMP.get())) {
                d.spat.add(new net.minecraft.world.item.ItemStack(st.getBlock()));
                d.setDirty();
            }
            // What breaks off is seen to fall, and a splinter here and there of what is torn out: only a picture on
            // each player's computer (DevourFx), so nothing can come down on the islands below.
            if (crumbs.size() < CRUMBS && st.getRenderShape() == net.minecraft.world.level.block.RenderShape.MODEL && (all ? RNG.nextInt(3) > 0 : RNG.nextInt(14) == 0))
                crumbs.add(new Net.Crumb(p.immutable(), net.minecraft.world.level.block.Block.getId(st), !all));
            level.removeBlockEntity(p);
            level.setBlock(p, AIR, 2 | 16);
        }
    }

    /** Source blocks go with the rest, or they would grow back at once in the middle of the bite; they return a day later. */
    private static void eatSources(ServerLevel level, GameState gs, Devour d) {
        for (int i = gs.sources.size() - 1; i >= 0; i--) {
            BlockPos p = BlockPos.of(gs.sources.get(i));
            if (!inside(d.boxes, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5)) continue;
            gs.sources.remove(i);
            gs.sourceLeft.remove(p.asLong());
            level.setBlock(p, AIR, 2 | 16);
            d.sourcesBack.add(new long[]{p.asLong(), level.getGameTime() + Math.max(20, NbConfig.settings.devourSourceReturnTicks)});
            gs.setDirty();
            d.setDirty();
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
                Notices.all(level, Notices.about(p, ChatFormatting.RED, p.getGameProfile().getName() + " was swallowed whole", "And everything they had.", ""));
                Notices.to(p, Notices.card(net.minecraft.world.item.Items.NETHER_STAR, ChatFormatting.RED, "The Coil took everything", "You start over" + (night ? " at dawn" : "") + ". Your stars are safe.",
                        "You start over from the beginning. Your stars, and what they bought, are safe.").danger());
                Game.eaten(p, gs);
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
        boolean homeEaten = tiles.stream().anyMatch(Devour::isHome);
        // Home keeps its place on the map (the block grows back there); everything else is forgotten.
        List<Tile> gone = new ArrayList<>(tiles);
        gone.removeIf(Devour::isHome);
        for (Tile t : gone) {
            int idx = gs.tiles.indexOf(t);
            if (idx >= 0 && idx < gs.themed) removedBefore++;
        }
        gs.tiles.removeAll(gone);
        // An eaten destination rests like an island before it may come again (0.69.0).
        for (Tile t : gone) if (t.kind.equals("site") && t.island != null && !t.island.isEmpty()) {
            d.eaten.put(t.island, gs.round + Math.max(0, s.devourReturnNights));
            gs.sites.remove(t.island);
        }
        // A structure too: it comes again with its vault shut, so the key in it is never lost for good.
        for (Tile t : gone) if (t.kind.equals("structure")) {
            d.eaten.put(t.island, gs.round + Math.max(0, s.devourReturnNights));
            gs.structures.removeIf(x -> x.name.equals(t.island));
        }
        if (gs.placedBlocks.removeIf((long k) -> inside(d.boxes, BlockPos.getX(k) + 0.5, BlockPos.getY(k) + 0.5, BlockPos.getZ(k) + 0.5))) Heat.stale();
        if (homeEaten && d.homeBackAt < 0) d.homeBackAt = level.getGameTime() + Math.max(20, s.devourSourceReturnTicks);
        gs.themed = Math.max(0, gs.themed - removedBefore);
        for (int i = gs.islands.size() - 1; i >= 0; i--) {
            GameState.Island isl = gs.islands.get(i);
            if (!inside(d.boxes, isl.center.getX() + 0.5, isl.center.getY() + 0.5, isl.center.getZ() + 0.5)) continue;
            gs.islands.remove(i);
            d.eaten.put(isl.name, gs.round + Math.max(0, s.devourReturnNights));
            Areas.removeRun(level.getServer(), isl.name + " shop");
        }
        gs.boards.keySet().removeIf(p -> inside(d.boxes, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5));
        gs.machines.keySet().removeIf(p -> inside(d.boxes, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5));
        gs.lamps.removeIf(p -> inside(d.boxes, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5));
        if (gs.cache != null && inside(d.boxes, gs.cache.getX() + 0.5, gs.cache.getY() + 0.5, gs.cache.getZ() + 0.5)) gs.cache = null;
        if (gs.box != null && inside(d.boxes, gs.box.getX() + 0.5, gs.box.getY() + 0.5, gs.box.getZ() + 0.5)) gs.box = null;
        eatSources(level, gs, d);
        d.drift.removeIf(x -> inside(d.boxes, BlockPos.of(x).getX() + 0.5, BlockPos.of(x).getY() + 0.5, BlockPos.of(x).getZ() + 0.5));
        gs.setDirty();
        // Fed an offering, it is full for longer (0.170.0).
        d.lastRound = gs.round + (d.offered ? Math.max(0, NbConfig.settings.devourOfferingRestNights) : 0);
        d.needed = false;
        d.tilesAfter = gs.tiles.size();
        if (!d.spat.isEmpty()) {
            BlockPos to = refuge(level, gs);
            for (net.minecraft.world.item.ItemStack st : d.spat) {
                net.minecraft.world.entity.item.ItemEntity it = new net.minecraft.world.entity.item.ItemEntity(level, to.getX() + 0.5, to.getY() + 0.5, to.getZ() + 0.5, st);
                it.setUnlimitedLifetime();
                level.addFreshEntity(it);
            }
            Notices.all(level, Notices.card(d.spat.get(0).getItem(), ChatFormatting.GOLD, "The Coil spat something out", (d.spat.size() == 1 ? d.spat.get(0).getHoverName().getString() : d.spat.size() + " things") + (starIsle(gs) ? ", onto Star Isle." : ", at " + to.getX() + ", " + to.getY() + ", " + to.getZ() + "."),
                    "It could not stomach " + (d.spat.size() == 1 ? d.spat.get(0).getHoverName().getString() : d.spat.size() + " things")
                    + ": it spat " + (d.spat.size() == 1 ? "it" : "them") + " out at " + to.getX() + ", " + to.getY() + ", " + to.getZ() + "."));
            d.spat.clear();
        }
        clear(d);
        Notices.all(level, Notices.card(Items.ENDER_EYE, ChatFormatting.RED, "The Coil has fed", (homeEaten ? "Home is gone. Its block grows back in a day." : "Gone: " + what + "."),
                "The Coil has devoured " + what + ". Where it stood there is only sky." + (homeEaten ? " Until the home block grows back, you get up on " + (starIsle(gs) ? "Star Isle." : "the nearest island.") : "")));
    }

    // ---------------------------------------------------------------- commands

    /** /nb devour: mark now, with a short countdown (seconds; 0: the setting's). */
    static String force(ServerLevel level, GameState gs, int seconds) {
        return force(level, gs, seconds, false);
    }

    static String force(ServerLevel level, GameState gs, int seconds, boolean home) {
        Devour d = of(level, gs);
        if (!d.marked.isEmpty()) {
            d.biteAt = Math.min(d.biteAt, level.getGameTime() + Math.max(1, seconds) * 20L);
            d.setDirty();
            return "It is already coming for " + d.marked + (d.offered ? " (an offering)" : "") + ": the bite is brought forward.";
        }
        int keep = NbConfig.settings.devourWarnSeconds, keepHome = NbConfig.settings.devourHomeWarnSeconds;
        if (seconds > 0) NbConfig.settings.devourWarnSeconds = NbConfig.settings.devourHomeWarnSeconds = Math.max(20, seconds);
        boolean need = d.needed;
        d.needed = true;                       // the command ignores the share it may eat
        mark(level, gs, d, level.getGameTime(), home, Integer.MAX_VALUE);
        d.needed = need;
        NbConfig.settings.devourWarnSeconds = keep;
        NbConfig.settings.devourHomeWarnSeconds = keepHome;
        return d.marked.isEmpty() ? "Nothing on the map it could eat." : "Marked " + d.marked + ".";
    }
}
