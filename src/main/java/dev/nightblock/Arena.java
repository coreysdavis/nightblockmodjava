package dev.nightblock;

import dev.nightblock.GameState.RunPlayer;
import dev.nightblock.GameState.Structure;
import dev.nightblock.Guardians.Guardian;
import dev.nightblock.NbConfig.Settings;
import dev.nightblock.NbConfig.StructureDef;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * The guardians' arenas (0.141.0; the plan is boss-arena-design.md). They are built in a world of their own, the
 * guardians' realm (a dimension: forever dusk, an ashen haze, nothing else in it), each at its own place there, so an
 * arena has all the room it wants and nothing wanders in. The way there is a stair from the structure's vault, down
 * inside a stone tower under the island: at its foot, the mist takes you to the arena. Every arena starts the same: you
 * arrive in a gatehouse (the porch), with the stair's foot behind you, a lodestone that takes you back up to the yard,
 * and a mist across its mouth. What lies past the mist is the arena's own (a {@link Kind}): the Toll Bridge
 * (TollBridge), the Sunken Nave (SunkenNave), the Root Hall (RootHall), the Crucible (Crucible), the Belfry (Belfry), the Grave Pit (GravePit).
 *
 * Positions are given along the arena (u: 0 just past the porch's mouth, growing away from it) and across it (v).
 *
 * The fight: walking through the mist starts it, by day. The guardian's name, a bar, a sting and its music. Anyone can
 * walk in later to help, but nobody inside gets back out through the mist until it ends. Downs and revives work as at
 * night. If everyone inside is down, it is a retreat: all wake at the mist with a little health and the guardian is
 * back in its place, whole. Falling off is caught: you come back at the mist (downed, in a fight). The realm's blocks
 * cannot be broken or built on (Areas). At half health the guardian roars and the arena changes, as each kind says.
 */
final class Arena {
    private Arena() {}

    static final String BOSS = "nb_arena_boss", HELPER = "nb_arena_helper";
    /** The guardians' realm, where the arenas are. */
    static final ResourceKey<Level> REALM = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(Nightblock.MODID, "guardians"));
    /** Every arena's floor is at this height in the realm, each a long way from the next, and every one runs the same way. */
    static final int DECK_Y = 96, SPACING = 512, AS = 2, PX = AS % 2 == 0 ? 1 : 0, PZ = 1 - PX;
    /** How far the stair goes down under the vault, in the overworld, to the mist at its foot. */
    private static final int STAIR_DEPTH = 14;
    /** Where you arrive in the porch, by the stair's foot. */
    private static final int ARRIVE_U = -3, ARRIVE_V = -3;
    /** The porch, along u: its back wall, and its mouth (where the mist hangs). Half its width. */
    static final int BACK = -7, MOUTH = -1, PORCH_HALF = 7;
    /** The stair's middle post, in the porch (and, in the overworld, under the vault). */
    static final int STAIR_U = -4, STAIR_V = 0;
    static final int[][] RING = {{1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}};
    static final int LIFT_U = -6, LIFT_V = 5;
    /** How far past the mist the realm is cleared for a new arena, whatever its kind (so another kind's leftovers go too). */
    private static final int CLEAR_FAR = 60, CLEAR_HALF = 16;

    static final Block[] DARK = {Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS, Blocks.DEEPSLATE_TILES};

    // ---------------------------------------------------------------- the kinds of arena

    /** One kind of arena: what lies past the porch's mist, its guardian, and what changes in its fight. */
    abstract static class Kind {
        /** The structure def's "arena" for it. */
        abstract String id();
        /** "The Toll Bridge": over the mist, and in the messages. */
        abstract String title();
        /** Under the guardian's name on the title card. */
        abstract String subtitle();
        /** The guardian's name when the structure def gives none. */
        abstract String defaultName();
        /** The music pool its fight plays (Soundtrack). */
        abstract String music();
        abstract EntityType<? extends Guardian> boss();
        /** How far the arena goes along u, and half its width (for the region the fight is in). */
        abstract int far();
        abstract int half();
        /** Where the guardian waits (and the prize chest is left). */
        abstract Vec3 home(Structure s);
        /** "waits at his gate": what the guardian does after the team falls back. */
        abstract String waits();
        /** In the vault: what the stair down promises. */
        abstract String hint();

        /** Builds all of it but the porch and the stair (Arena builds those first). */
        abstract void build(ServerLevel realm, Structure s);
        /** Puts the arena past the mist back as it was built (after every fight, and once a server session). */
        abstract void mend(ServerLevel realm, Structure s);
        /** True when the guardian has got out of its arena and must be put back. */
        abstract boolean strayed(Structure s, double u, double v, double y);
        /** For the guardian's aims: the floor it keeps them on, {first u, last u, |v| at most}. */
        abstract double[] floor(Structure s, boolean phaseTwo);

        /** A fresh state for one fight, kept in Fight.st. */
        Object state() {
            return null;
        }

        /** The fight has just started: the tips for the arena's job. */
        void start(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here, String name) {}

        /** Half health: what changes in the room (Arena has already sent the guardian into its roar). */
        void phaseTwo(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here) {}

        /** 0.181.0: his guard broken the second time: the last third's change in the room (after its roar). */
        void phaseThree(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here) {}

        /** 0.181.0: on the bar while he guards, what breaks it. */
        String guardHint() {
            return "do the arena's job to break it";
        }

        /** Each tick of a fight. */
        void tick(ServerLevel level, GameState gs, Structure s, Fight f, Guardian boss, List<ServerPlayer> here) {}

        /** A player right-clicked a block in the arena while the fight is on; true when it was the arena's (the click goes no further). */
        boolean use(ServerLevel level, Structure s, Fight f, ServerPlayer p, BlockPos pos) {
            return false;
        }

        /** Time for helpers: bring in up to n of them (the Toll Bridge from behind the gate; the Nave from its graves). */
        void helpers(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here, int n) {}

        /** 0.181.0: a player's bullet hit a block in the arena while the fight is on (shootable parts). */
        void shot(ServerLevel level, Structure s, Fight f, ServerPlayer p, BlockPos pos) {}

        /** The fight is over (won or a retreat), before the arena is mended. */
        void end(ServerLevel level, Structure s, Fight f) {}
    }

    private static final Map<String, Kind> KINDS = new LinkedHashMap<>();

    static {
        KINDS.put(TollBridge.ID, TollBridge.KIND);
        KINDS.put(SunkenNave.ID, SunkenNave.KIND);
        KINDS.put(RootHall.ID, RootHall.KIND);
        KINDS.put(Crucible.ID, Crucible.KIND);
        KINDS.put(Belfry.ID, Belfry.KIND);
        KINDS.put(GravePit.ID, GravePit.KIND);
    }

    @Nullable
    static Kind kind(@Nullable String id) {
        return id == null ? null : KINDS.get(id);
    }

    @Nullable
    private static Kind kind(Structure s) {
        return kind(s.arena);
    }

    /** One arena's fight, while the server runs. */
    static final class Fight {
        boolean active, started, phaseTwo, phaseThree;
        /** What the bar last showed: guarded or not (so its name is only set when that changes). */
        boolean barGuarded;
        @Nullable
        UUID boss;
        /** The structure it was begun in, so it can be ended when that is gone from the map. */
        @Nullable
        Structure in;
        ServerBossEvent bar;
        /** Which side of the mist each player was on at the last look. */
        final Map<UUID, Boolean> inside = new HashMap<>();
        final Map<UUID, Integer> onLift = new HashMap<>();
        final Set<UUID> heard = new HashSet<>();
        int emptyTicks, helperIn;
        /** The kind's own state for this fight. */
        Object st;
    }

    private static final Map<String, Fight> FIGHTS = new HashMap<>();

    /** WonderShots: a player's bullet hit a block. In an arena with a fight on, the arena may care (a counterweight). */
    static void shot(ServerPlayer p, BlockPos pos) {
        if (!(p.level() instanceof ServerLevel level) || level.dimension() != REALM) return;
        Structure s = arenaOf(level.getServer(), p.getX());
        Kind k = s == null ? null : kind(s);
        Fight f = s == null ? null : FIGHTS.get(s.name);
        if (k == null || f == null || !f.active) return;
        k.shot(level, s, f, p, pos);
    }

    /** /nb debug guardianorder: the fights count this many guardians beaten before them (-1: the real count). Not saved. */
    static int debugOrder = -1;

    /** 0.181.0: how many guardians the team beat before this fight (the order sets how hard it is). */
    static int order(GameState gs) {
        return debugOrder >= 0 ? debugOrder : gs.beaten.size();
    }

    /** How much his hits on a player count (Events): his own, never capped like a night monster's, and more for later guardians. */
    static float hitMult(Guardian g) {
        Settings set = NbConfig.settings;
        double m = set.arenaDamageMult;
        if (Guardian.guards() && g.tier >= 2) m *= set.arenaOrderDamageMult;
        return (float) m;
    }

    // ---------------------------------------------------------------- where things are

    @Nullable
    static ServerLevel realm(MinecraftServer server) {
        return server.getLevel(REALM);
    }

    static boolean inRealm(Entity e) {
        return e.level().dimension() == REALM;
    }

    /** The stair post's place in the realm, for this structure's arena. */
    private static BlockPos origin(Structure s) {
        return new BlockPos(s.arenaSlot * SPACING, DECK_Y, 0);
    }

    /** A block of the arena in the realm: u along it, v across it, at height y. */
    static BlockPos at(Structure s, int u, int v, int y) {
        BlockPos o = origin(s);
        int du = u - STAIR_U, dv = v - STAIR_V;
        return new BlockPos(o.getX() + Grid.DX[AS] * du + PX * dv, y, o.getZ() + Grid.DZ[AS] * du + PZ * dv);
    }

    /** Where a point in the realm is, along and across the arena. */
    static double[] local(Structure s, double x, double z) {
        BlockPos o = origin(s);
        double rx = x - (o.getX() + 0.5), rz = z - (o.getZ() + 0.5);
        return new double[]{rx * Grid.DX[AS] + rz * Grid.DZ[AS] + STAIR_U, rx * PX + rz * PZ + STAIR_V};
    }

    /** A point in the realm from a place along and across the arena (fractions allowed; centre() for whole blocks). */
    static Vec3 world(Structure s, double u, double v, double y) {
        BlockPos o = origin(s);
        double du = u - STAIR_U, dv = v - STAIR_V;
        return new Vec3(o.getX() + 0.5 + Grid.DX[AS] * du + PX * dv, y, o.getZ() + 0.5 + Grid.DZ[AS] * du + PZ * dv);
    }

    static Vec3 centre(Structure s, int u, int v, int y) {
        BlockPos p = at(s, u, v, y);
        return new Vec3(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
    }

    /** The way along the arena (away from the porch), as a facing. */
    static float yawAlong(Structure s) {
        return (float) Math.toDegrees(Math.atan2(-Grid.DX[AS], Grid.DZ[AS]));
    }

    /** A facing across the arena, towards +v when v > 0. */
    static Direction sideways(int v) {
        Direction d = Direction.fromDelta(PX, 0, PZ);
        return v > 0 ? d : d.getOpposite();
    }

    /** The facing along the arena, away from the porch. */
    static Direction along() {
        return Direction.fromDelta(Grid.DX[AS], 0, Grid.DZ[AS]);
    }

    /** In the overworld: a block of the stair under the vault (where the structure's own frame puts a = -2, b = 0), dx/dz from its post. */
    private static BlockPos stair(Structure s, int dx, int dz, int y) {
        BlockPos o = Structures.at(s.center, s.side, -2, 0, 0);
        return new BlockPos(o.getX() + dx, y, o.getZ() + dz);
    }

    private static int stairTop(Structure s) {
        return s.center.getY() - 4;
    }

    private static int stairFoot(Structure s) {
        return stairTop(s) - STAIR_DEPTH;
    }

    /** True while a point in the realm is in this arena: the porch, what is past it, and the air round them. */
    private static boolean inRegion(Structure s, double x, double y, double z) {
        Kind k = kind(s);
        if (k == null) return false;
        double[] l = local(s, x, z);
        return l[0] >= BACK - 1 && l[0] <= k.far() + 1 && Math.abs(l[1]) <= k.half() + 2 && y >= s.deck - 40 && y <= s.deck + 26;
    }

    private static boolean pastMist(Structure s, double x, double z) {
        return local(s, x, z)[0] > MOUTH + 0.5;
    }

    /** The arena whose part of the realm a point is in (each has a stretch SPACING wide to itself). */
    @Nullable
    static Structure arenaOf(MinecraftServer server, double x) {
        GameState gs = GameState.get(server);
        int slot = (int) Math.floor((x + SPACING / 2.0) / SPACING);
        for (Structure s : gs.structures) if (kind(s) != null && s.arenaSlot == slot) return s;
        return null;
    }

    /** The players in the realm in this arena. */
    static List<ServerPlayer> here(ServerLevel realm, Structure s) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : realm.players()) if (inRegion(s, p.getX(), p.getY(), p.getZ())) out.add(p);
        return out;
    }

    static AABB box(Structure s) {
        Kind k = kind(s);
        int far = k == null ? 0 : k.far(), half = k == null ? PORCH_HALF : k.half();
        return new AABB(at(s, BACK, -half, s.deck - 16)).minmax(new AABB(at(s, far, half, s.deck + 26)));
    }

    // ---------------------------------------------------------------- building

    static boolean wants(StructureDef sd) {
        return NbConfig.settings.arenas && sd != null && kind(sd.arena) != null;
    }

    /**
     * The arena's place in the realm for a new structure at c, or -1 when it cannot have one: no realm (a world made
     * without it), or water or lava where the stair would go down under the vault.
     */
    static int place(ServerLevel level, GameState gs, BlockPos c, int side) {
        why = "";
        if (realm(level.getServer()) == null) {
            why = "this world has no guardians' realm";
            return -1;
        }
        BlockPos o = Structures.at(c, side, -2, 0, 0);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = c.getY() - 5 - STAIR_DEPTH - 2; y <= c.getY() - 5; y++) for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            m.set(o.getX() + dx, y, o.getZ() + dz);
            if (!level.getFluidState(m).isEmpty()) {
                why = "water or lava where the stair goes (" + m.toShortString() + ")";
                return -1;
            }
        }
        // Each run's arenas have places of their own, so nothing a past run left there is in the way.
        int n = 0;
        for (Structure s : gs.structures) if (!s.arena.isEmpty()) n++;
        return gs.run * 8 + n + 1;
    }

    /** Why the last place said no (for /nb debug arena). */
    private static String why = "";

    static void set(ServerLevel level, BlockPos p, BlockState st) {
        // No knock-on: rebuilding next to a lantern must not knock it off its post and drop it (fit joins walls up after).
        if (!level.getBlockState(p).equals(st)) level.setBlock(p, st, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    static void set(ServerLevel level, BlockPos p, Block b) {
        set(level, p, b.defaultBlockState());
    }

    static Block pick(Block[] from, Random rng) {
        return from[rng.nextInt(from.length)];
    }

    /** Walls, bars and panes join up with what is beside them. */
    static void fit(ServerLevel level, BlockPos p) {
        BlockState st = level.getBlockState(p);
        if (st.getBlock() instanceof net.minecraft.world.level.block.WallBlock || st.getBlock() instanceof net.minecraft.world.level.block.IronBarsBlock
                || st.getBlock() instanceof net.minecraft.world.level.block.FenceBlock) {
            set(level, p, Block.updateFromNeighbourShapes(st, level, p));
        }
    }

    static BlockState hanging(Block lantern) {
        return lantern.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    static BlockState light(int level) {
        return Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, level);
    }

    /** In the overworld, for a structure just recorded with its arena: the stair down from the vault to the mist. */
    static void build(ServerLevel level, Structure s) {
        Random rng = new Random(s.center.asLong() * 31 + 7);
        int top = stairTop(s), foot = stairFoot(s);
        steps(level, rng, top, foot - 1, (dx, dz, y) -> stair(s, dx, dz, y));
        // The tower round it, hanging under the island, with barred slits; a floor at its foot where the mist lies.
        for (int y = foot - 1; y <= s.center.getY() - 5; y++) for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            BlockPos p = stair(s, dx, dz, y);
            boolean ring = Math.abs(dx) == 2 || Math.abs(dz) == 2;
            if (y == foot - 1) {
                set(level, p, ring ? pick(DARK, rng) : Blocks.DEEPSLATE_TILES);
                continue;
            }
            if (!ring) continue;
            if (!level.getBlockState(p).isAir() && y >= s.center.getY() - 6) continue;   // the island's own rock
            boolean slit = (dx == 0 || dz == 0) && y > foot + 1 && (y - foot) % 5 == 0;
            set(level, p, slit ? Blocks.IRON_BARS.defaultBlockState() : pick(DARK, rng).defaultBlockState());
        }
        set(level, stair(s, 0, 0, foot - 2), Blocks.POLISHED_DEEPSLATE);
        for (int k = 0; k < 4; k++) {   // hanging stones under the tower's foot
            int[] r = RING[k * 2];
            if (rng.nextBoolean()) set(level, stair(s, r[0] * 2, r[1] * 2, foot - 2), Blocks.POINTED_DRIPSTONE.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.PointedDripstoneBlock.TIP_DIRECTION, Direction.DOWN));
        }
        for (int y = foot; y <= s.center.getY() - 5; y++) for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            if (Math.abs(dx) == 2 || Math.abs(dz) == 2) fit(level, stair(s, dx, dz, y));
        }
        Areas.addRun(level.getServer(), s.name + " - the stair", stair(s, -2, -2, foot - 1), stair(s, 2, 2, s.center.getY() - 5));
        BUILT.remove(s.name);
    }

    interface Where {
        BlockPos at(int dx, int dz, int y);
    }

    /** A winding stair down to a floor at foot: a post in the middle and a step on each of the eight blocks round it, one lower every time. */
    private static void steps(ServerLevel level, Random rng, int top, int foot, Where w) {
        for (int y = foot + 1; y <= top; y++) {
            for (int[] r : RING) set(level, w.at(r[0], r[1], y), Blocks.AIR);
            set(level, w.at(0, 0, y), y == top ? Blocks.DEEPSLATE_TILES : y % 4 == 0 ? Blocks.CHISELED_DEEPSLATE : Blocks.POLISHED_DEEPSLATE);
        }
        for (int k = 0; top - k > foot; k++) {
            int[] r = RING[k % 8];
            int y = top - k;
            set(level, w.at(r[0], r[1], y), k == 0 ? Blocks.DEEPSLATE_TILES : Blocks.POLISHED_DEEPSLATE);
            // A little light every so often, two blocks over a step.
            if (k % 4 == 2 && y + 2 <= top - 1) {
                BlockPos l = w.at(r[0], r[1], y + 2);
                if (level.getBlockState(l).isAir()) set(level, l, light(11));
            }
        }
    }

    /** The arenas built in the realm since the server started (each is built afresh once a server session, on first use). */
    private static final Set<String> BUILT = new HashSet<>();

    /** In the realm: the whole arena, porch, stair and all. */
    private static void buildRealm(ServerLevel realm, Structure s) {
        Kind k = kind(s);
        if (k == null || !BUILT.add(s.name)) return;
        Random rng = new Random(s.center.asLong() * 31 + 11);
        int d = s.deck;
        // Clear the air first: whatever a past run (or another kind of arena) left in this place is gone.
        for (int u = BACK - 2; u <= CLEAR_FAR; u++) for (int v = -CLEAR_HALF; v <= CLEAR_HALF; v++) for (int y = d - 16; y <= d + 26; y++) {
            BlockPos p = at(s, u, v, y);
            if (!realm.getBlockState(p).isAir()) realm.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        }
        porch(realm, s, rng, BACK, MOUTH, true);
        // The foot of the stair you came down, coming through the roof, and its tower rising into the haze above, broken off.
        steps(realm, rng, d + 6, d, (du, dv, y) -> at(s, STAIR_U + du, STAIR_V + dv, y));
        for (int y = d + 8; y <= d + 22; y++) for (int du = -2; du <= 2; du++) for (int dv = -2; dv <= 2; dv++) {
            if (Math.abs(du) != 2 && Math.abs(dv) != 2) continue;
            if (y > d + 16 && rng.nextInt(d + 23 - y) == 0) continue;
            boolean slit = du == 2 && dv == 0 && (y - d) % 5 == 0;
            set(realm, at(s, STAIR_U + du, STAIR_V + dv, y), slit ? Blocks.IRON_BARS.defaultBlockState() : pick(DARK, rng).defaultBlockState());
        }
        k.build(realm, s);
        for (int u = BACK; u <= MOUTH; u++) for (int v = -PORCH_HALF; v <= PORCH_HALF; v++) for (int y = d + 1; y <= d + 3; y++) fit(realm, at(s, u, v, y));
        for (int y = d + 8; y <= d + 22; y++) fit(realm, at(s, STAIR_U + 2, STAIR_V, y));
        for (Entity e : realm.getEntitiesOfClass(Entity.class, box(s).inflate(4),
                e -> e.getTags().contains(Structures.LABEL_TAG) || e instanceof net.minecraft.world.entity.item.ItemEntity)) e.discard();
        Structures.label(realm, at(s, MOUTH, 0, d + 6), k.title(), ChatFormatting.GOLD, true, Structures.LABEL_TAG);
        Structures.label(realm, at(s, LIFT_U, LIFT_V, d + 2), "Stand here to go back up", ChatFormatting.GRAY, false, Structures.LABEL_TAG);
    }

    /**
     * A gatehouse from u0 to u1: the porch every arena starts with (near, its mouth at u1, with the stair, the lift
     * and soul lanterns), or a dark one at the far end of an arena (its mouth at u0).
     */
    static void porch(ServerLevel level, Structure s, Random rng, int u0, int u1, boolean near) {
        int d = s.deck, mouth = near ? u1 : u0, back = near ? u0 : u1, half = PORCH_HALF;
        for (int u = u0; u <= u1; u++) for (int v = -half; v <= half; v++) {
            boolean stair = near && Math.abs(u - STAIR_U) <= 1 && Math.abs(v - STAIR_V) <= 1;
            set(level, at(s, u, v, d), Blocks.DEEPSLATE_TILES);
            set(level, at(s, u, v, d - 1), pick(DARK, rng));
            boolean wall = u == back || Math.abs(v) == half || (u == mouth && (Math.abs(v) >= 4));
            for (int y = d + 1; y <= d + 6; y++) {
                boolean arch = u == mouth && Math.abs(v) <= 3 && (y >= d + 5 || (y == d + 4 && Math.abs(v) == 3));
                if (stair) continue;   // the stair's own (built after)
                set(level, at(s, u, v, y), wall || arch ? pick(DARK, rng) : Blocks.AIR);
            }
            // The roof, with the stair coming down through it.
            if (!stair || u == STAIR_U && v == STAIR_V) set(level, at(s, u, v, d + 7), pick(DARK, rng));
        }
        if (near) {
            for (int[] l : new int[][]{{BACK + 1, -5}, {BACK + 1, 5}, {MOUTH - 1, -5}, {MOUTH - 1, 5}}) {
                set(level, at(s, l[0], l[1], d + 6), hanging(Blocks.SOUL_LANTERN));
            }
            set(level, at(s, LIFT_U, LIFT_V, d), Blocks.LODESTONE);
            set(level, at(s, ARRIVE_U, ARRIVE_V, d), Blocks.CHISELED_DEEPSLATE);
            for (int y = d + 4; y <= d + 6; y++) set(level, at(s, LIFT_U, LIFT_V, y), Blocks.CHAIN.defaultBlockState());
        } else {
            // The far one is dark: one lantern, deep inside.
            set(level, at(s, back - 1, 0, d + 6), hanging(Blocks.SOUL_LANTERN));
            for (int v : new int[]{-5, 5}) set(level, at(s, back - 1, v, d + 1), Blocks.COBWEB);
        }
        // Chains hanging from under the floor into the void.
        for (int i = 0; i < 4; i++) {
            int u = u0 + rng.nextInt(u1 - u0 + 1), v = -half + rng.nextInt(2 * half + 1);
            for (int k = 2; k <= 3 + rng.nextInt(4); k++) set(level, at(s, u, v, d - k), Blocks.CHAIN);
        }
    }

    // ---------------------------------------------------------------- the fight

    /** Each server tick, from Game (with the overworld): the stairs down, the fights in the realm, and anyone there. */
    static void tick(ServerLevel overworld, GameState gs) {
        ServerLevel realm = realm(overworld.getServer());
        if (realm == null) return;
        endLost(realm, gs);
        for (Structure s : gs.structures) {
            Kind k = kind(s);
            if (k == null) continue;
            stairTick(overworld, realm, gs, s);
            if (!realm.isPositionEntityTicking(BlockPos.containing(k.home(s)))) continue;
            Fight f = FIGHTS.computeIfAbsent(s.name, n -> new Fight());
            if (!f.started) {
                // Once a server session: mend anything a fight left half done before a restart.
                f.started = true;
                buildRealm(realm, s);
                k.mend(realm, s);
                clearHelpers(realm, s);
            }
            tick(realm, gs, s, k, f);
        }
        if (overworld.getGameTime() % 5 == 0 && !realm.players().isEmpty()) realmTick(overworld, realm, gs);
    }

    private static final Map<UUID, Long> TOLD = new HashMap<>();

    /** The stair under the vault: the mist at its foot, and anyone stepping into it. */
    private static void stairTick(ServerLevel overworld, ServerLevel realm, GameState gs, Structure s) {
        int foot = stairFoot(s);
        BlockPos post = stair(s, 0, 0, foot);
        if (!overworld.isPositionEntityTicking(post)) return;
        long gt = overworld.getGameTime();
        boolean anyone = false;
        for (ServerPlayer p : new ArrayList<>(overworld.players())) {
            double dx = p.getX() - (post.getX() + 0.5), dz = p.getZ() - (post.getZ() + 0.5);
            if (Math.abs(dx) > 24 || Math.abs(dz) > 24) continue;
            anyone = true;
            if (p.isSpectator() || Math.abs(dx) > 1.7 || Math.abs(dz) > 1.7 || p.getY() < foot - 0.5 || p.getY() > foot + 0.5) continue;
            if (!s.opened && s.state == 0 && Structures.kind(s).equals("keep")) {
                // 0.190.0: the keep's way down is only a brick to dig; whoever gets down here some other way has opened it.
                Structures.openHatch(overworld, s);
                Structures.opened(overworld, gs, s);
            }
            if (gs.roundActive || !s.opened) {
                Long t = TOLD.get(p.getUUID());
                if (t == null || gt - t > 60) {
                    TOLD.put(p.getUUID(), gt);
                    p.displayClientMessage(Component.literal(!s.opened
                            ? "The mist lies still. The way down was never opened from above: open the hatch up there first."
                            : "By night the mist lies still. It will take you down by day.").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
                }
                continue;
            }
            buildRealm(realm, s);
            Vec3 to = centre(s, ARRIVE_U, ARRIVE_V, s.deck + 1);
            p.teleportTo(realm, to.x, to.y, to.z, yawAlong(s), 0F);
            p.resetFallDistance();
            p.setDeltaMovement(Vec3.ZERO);
            realm.playSound(null, BlockPos.containing(to), SoundEvents.SOUL_ESCAPE, SoundSource.AMBIENT, 2.0F, 0.6F);
        }
        if (anyone && s.opened && gt % 4 == 0) {   // the mist stirs only once the way is opened
            for (int i = 0; i < 6; i++) {
                double x = post.getX() + 0.5 + overworld.random.nextDouble() * 3 - 1.5, z = post.getZ() + 0.5 + overworld.random.nextDouble() * 3 - 1.5;
                overworld.sendParticles(i % 3 == 0 ? ParticleTypes.SOUL : ParticleTypes.WHITE_ASH, x, foot + overworld.random.nextDouble() * 1.5, z, 2, 0.05, 0.05, 0.05, 0.002);
            }
            if (overworld.random.nextInt(3) == 0) overworld.sendParticles(ParticleTypes.CLOUD, post.getX() + 0.5, foot + 0.2, post.getZ() + 0.5, 1, 0.6, 0.02, 0.6, 0);
        }
    }

    /**
     * Anyone in the realm: caught if they fall, sent home if their arena is gone (a new run), and sent up to the yard
     * when night comes (the night waits for a fight, so nobody is fighting then).
     */
    private static void realmTick(ServerLevel overworld, ServerLevel realm, GameState gs) {
        for (ServerPlayer p : new ArrayList<>(realm.players())) {
            if (Gullet.active() && Gullet.inside(p.position())) continue;          // 0.157.0: in the Coil's fight (Gullet)
            Structure s = arenaOf(overworld.getServer(), p.getX());
            if (s == null) {
                if (!isDowned(gs, p)) leave(p, overworld, null, gs);
                continue;
            }
            if (!p.isSpectator() && !p.isCreative() && p.getY() < s.deck - 6) {
                catchFall(p, realm, gs, s);
                continue;
            }
            Fight f = FIGHTS.get(s.name);
            if (gs.roundActive && (f == null || !f.active) && !isDowned(gs, p)) {
                leave(p, overworld, s, gs);
                p.displayClientMessage(Component.literal("Night falls. The mist sends you back up.").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
            }
        }
    }

    private static boolean isDowned(GameState gs, ServerPlayer p) {
        RunPlayer rp = gs.players.get(p.getUUID());
        return rp != null && rp.downed;
    }

    /**
     * Back up to the structure's yard (or the island, with no structure to go to). Their Sentries in the realm come
     * with them, packed up, so none are left behind in a place they may never see again.
     */
    private static void leave(ServerPlayer p, ServerLevel overworld, @Nullable Structure s, GameState gs) {
        if (p.level() instanceof ServerLevel realm && realm.dimension() == REALM) {
            for (ModMobs.Sentry sentry : realm.getEntitiesOfClass(ModMobs.Sentry.class, p.getBoundingBox().inflate(SPACING),
                    e -> e.isAlive() && p.getUUID().equals(e.owner()))) {
                ItemStack kit = sentry.packed();
                sentry.discard();
                if (!p.getInventory().add(kit) && !kit.isEmpty()) p.drop(kit, false);
            }
        }
        if (s == null) {
            Game.toIsland(p, overworld, gs);
            return;
        }
        BlockPos up = Structures.at(s.center, s.side, 5, 0, 1);
        p.teleportTo(overworld, up.getX() + 0.5, up.getY(), up.getZ() + 0.5, p.getYRot(), p.getXRot());
        p.resetFallDistance();
        p.setDeltaMovement(Vec3.ZERO);
        overworld.playSound(null, up, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 1.0F, 0.8F);
    }

    private static void tick(ServerLevel level, GameState gs, Structure s, Kind k, Fight f) {
        long gt = level.getGameTime();
        List<ServerPlayer> here = here(level, s);
        boolean cleared = s.state == 2;

        if (!cleared && gt % 4 == 0 && !here.isEmpty()) mist(level, s, f.active);
        lift(level, gs, s, f, here);

        Guardian boss = cleared ? null : boss(level, s, k, f, !here.isEmpty() || f.active);
        for (ServerPlayer p : here) {
            boolean now = pastMist(s, p.getX(), p.getZ());
            Boolean was = f.inside.put(p.getUUID(), now);
            if (was == null || p.isSpectator() || cleared || was == now) continue;
            if (!was) {
                // Through the mist, into the arena.
                if (f.active) join(p, f);
                else {
                    String no = refusal(level.getServer().overworld(), gs, s);
                    if (no != null || boss == null) {
                        pushBack(s, p, false);
                        f.inside.put(p.getUUID(), false);
                        p.displayClientMessage(Component.literal(no != null ? no : "The mist will not part.").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
                    } else {
                        start(level, gs, s, k, f, boss, here);
                    }
                }
            } else if (f.active) {
                // Back through the mist, while the guardian is awake: it will not let them.
                pushBack(s, p, true);
                f.inside.put(p.getUUID(), true);
                p.displayClientMessage(Component.literal("The mist will not let you go.").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
            }
        }
        f.inside.keySet().removeIf(id -> here.stream().noneMatch(p -> p.getUUID().equals(id)));
        if (!f.active) return;

        if (boss == null || !boss.isAlive()) {
            win(level, gs, s, k, f);
            return;
        }
        // The bar, for everyone in the arena.
        for (ServerPlayer p : here) if (!f.bar.getPlayers().contains(p)) f.bar.addPlayer(p);
        for (ServerPlayer p : new ArrayList<>(f.bar.getPlayers())) if (!here.contains(p)) f.bar.removePlayer(p);
        f.bar.setProgress(Math.max(0F, Math.min(1F, boss.getHealth() / boss.getMaxHealth())));
        for (ServerPlayer p : here) if (f.heard.add(p.getUUID())) music(p, k, f);
        f.heard.removeIf(id -> {
            if (here.stream().anyMatch(p -> p.getUUID().equals(id))) return false;
            ServerPlayer gone = level.getServer().getPlayerList().getPlayer(id);
            if (gone != null) musicOff(gone);
            return true;
        });

        // Nobody standing inside (all down, gone or fallen): fall back.
        if (fighters(s, here).isEmpty()) {
            if (++f.emptyTicks >= 40) {
                retreat(level, gs, s, k, f, boss, here);
                return;
            }
        } else f.emptyTicks = 0;
        // It does not leave its arena.
        double[] bl = local(s, boss.getX(), boss.getZ());
        if (k.strayed(s, bl[0], bl[1], boss.getY())) {
            Vec3 g = k.home(s);
            boss.teleportTo(g.x, g.y, g.z);
            boss.setDeltaMovement(Vec3.ZERO);
        }
        // The bar says so while he guards, and what breaks it.
        if (boss.guarded != f.barGuarded) {
            f.barGuarded = boss.guarded;
            String nm = name(boss, k);
            f.bar.setName(boss.guarded
                    ? Component.literal(nm).withStyle(ChatFormatting.GOLD).append(Component.literal("  GUARDED: " + k.guardHint()).withStyle(ChatFormatting.WHITE))
                    : Component.literal(nm).withStyle(ChatFormatting.GOLD));
            f.bar.setColor(boss.guarded ? BossEvent.BossBarColor.WHITE : BossEvent.BossBarColor.RED);
            if (boss.guarded) {
                f.helperIn = Math.min(f.helperIn, 40);
                for (ServerPlayer p : here) {
                    if (p.isSpectator()) continue;
                    p.displayClientMessage(Component.literal(nm + " is guarded: " + k.guardHint() + "!").withStyle(ChatFormatting.WHITE), true);
                    Sfx.to(p, "guardian_stinger", 0.6F, 1.3F);
                }
            } else {
                for (ServerPlayer p : here) {
                    if (p.isSpectator()) continue;
                    Game.title(p, Component.literal("Guard broken!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                            Component.literal("Hit him now!").withStyle(ChatFormatting.YELLOW));
                }
            }
        }
        // With guards, the room changes when his guard breaks (once he has got over the stagger); without, at half health.
        boolean second = Guardian.guards() ? boss.guardBreaks >= 1 && boss.staggerTicks <= 0 : boss.getHealth() <= boss.getMaxHealth() * 0.5F;
        if (!f.phaseTwo && second) {
            f.phaseTwo = true;
            boss.enterPhaseTwo();
            f.helperIn = 20 * 3;
            for (ServerPlayer p : here) music(p, k, f);
            k.phaseTwo(level, s, f, boss, here);
        }
        if (Guardian.guards() && f.phaseTwo && !f.phaseThree && boss.guardBreaks >= 2 && boss.staggerTicks <= 0) {
            f.phaseThree = true;
            boss.enterPhaseThree();
            f.helperIn = 20 * 3;
            k.phaseThree(level, s, f, boss, here);
        }
        helpers(level, s, k, f, boss, here);
        k.tick(level, gs, s, f, boss, here);
    }

    /** Why the mist will not part now, or null. */
    @Nullable
    private static String refusal(ServerLevel level, GameState gs, Structure s) {
        if (gs.roundActive) return "Not by night. The mist will part again by day.";
        long t = level.getDayTime() % 24000L;
        int start = NbConfig.settings.nightStartTime;
        if (t >= start || start - t < NbConfig.settings.arenaNightMargin * 20L) return "Night is too close. The mist will part tomorrow.";
        if (Devour.closeOn(level, gs, s.name)) return "The Coil is right under this place. Get out!";
        return null;
    }

    /** The players inside the mist who are up and can fight. */
    static List<ServerPlayer> fighters(Structure s, List<ServerPlayer> here) {
        List<ServerPlayer> out = new ArrayList<>();
        GameState gs = null;
        for (ServerPlayer p : here) {
            if (p.isSpectator() || !p.isAlive() || p.isCreative() || !pastMist(s, p.getX(), p.getZ())) continue;
            if (gs == null) gs = GameState.get(p.server);
            RunPlayer rp = gs.players.get(p.getUUID());
            if (rp != null && rp.downed) continue;
            out.add(p);
        }
        return out;
    }

    /** For the guardian: who it may go after. */
    static List<ServerPlayer> fighters(Mob boss) {
        if (!(boss.level() instanceof ServerLevel level)) return List.of();
        Structure s = byName(level, boss.getPersistentData().getString(Structures.OF));
        if (s == null) return List.of();
        return fighters(s, here(level, s));
    }

    @Nullable
    private static Structure byName(ServerLevel level, String name) {
        return name == null || name.isEmpty() ? null : Structures.byName(GameState.get(level.getServer()), name);
    }

    /** For the guardian's charges and beams: the point kept on the arena's floor, a little in from its edges and ends. */
    static Vec3 keepOnDeck(Mob boss, Vec3 to) {
        if (!(boss.level() instanceof ServerLevel level)) return to;
        Structure s = byName(level, boss.getPersistentData().getString(Structures.OF));
        Kind k = s == null ? null : kind(s);
        if (k == null) return to;
        double[] a = local(s, boss.getX(), boss.getZ()), b = local(s, to.x, to.z);
        double[] lim = k.floor(s, FIGHTS.containsKey(s.name) && FIGHTS.get(s.name).phaseTwo);
        // Walk back along the line until the end is on the floor.
        double t = 1.0;
        for (int i = 0; i < 20; i++) {
            double u = a[0] + (b[0] - a[0]) * t, v = a[1] + (b[1] - a[1]) * t;
            if (u >= lim[0] && u <= lim[1] && Math.abs(v) <= lim[2]) break;
            t -= 0.05;
        }
        return boss.position().add(to.subtract(boss.position()).scale(Math.max(0, t)));
    }

    /** The guardian, found or made: asleep in its place until the fight starts. */
    @Nullable
    private static Guardian boss(ServerLevel level, Structure s, Kind k, Fight f, boolean wanted) {
        Entity e = f.boss == null ? null : level.getEntity(f.boss);
        if (e instanceof Guardian g && g.isAlive() && g.getType() == k.boss()) return g;
        if (!wanted) return null;
        Guardian found = null;
        for (Guardian g : level.getEntitiesOfClass(Guardian.class, box(s), Entity::isAlive)) {
            // One of a past run's (its place has been given to this one), another kind's, or a second one: gone.
            if (found != null || g.getType() != k.boss() || !s.name.equals(g.getPersistentData().getString(Structures.OF))) {
                g.discard();
                continue;
            }
            found = g;
        }
        if (found != null) {
            if (f.boss == null || !found.getUUID().equals(f.boss)) {
                f.boss = found.getUUID();
                if (!f.active) found.sleep(k.home(s), yawAlong(s) + 180F);
            }
            return found;
        }
        if (f.active) return null;   // killed (or gone) in the fight: the fight is won
        Guardian g = k.boss().create(level);
        if (g == null) return null;
        Vec3 h = k.home(s);
        StructureDef sd = Structures.def(s.name);
        g.moveTo(h.x, h.y, h.z, yawAlong(s) + 180F, 0);
        g.setYHeadRot(g.getYRot());
        g.setYBodyRot(g.getYRot());
        g.addTag(Structures.TAG);
        g.addTag(BOSS);
        g.getPersistentData().putString(Structures.OF, s.name);
        g.setCustomName(Component.literal(sd != null && sd.guardianName != null && !sd.guardianName.isEmpty() ? sd.guardianName : k.defaultName()).withStyle(ChatFormatting.GOLD));
        level.addFreshEntity(g);
        f.boss = g.getUUID();
        return g;
    }

    private static String name(Guardian boss, Kind k) {
        return boss.getCustomName() != null ? boss.getCustomName().getString() : k.defaultName();
    }

    private static void start(ServerLevel level, GameState gs, Structure s, Kind k, Fight f, Guardian boss, List<ServerPlayer> here) {
        Settings set = NbConfig.settings;
        StructureDef sd = Structures.def(s.name);
        String name = name(boss, k);
        int n = 0;
        for (ServerPlayer p : here) if (!p.isSpectator()) n++;
        double base = (sd == null ? 1000 : sd.arenaHealth) + (sd == null ? 60 : sd.arenaHealthPerNight) * gs.round;
        int order = order(gs);
        double later = Guardian.guards() ? 1 + set.arenaOrderHealthStep * Math.min(order, Math.max(0, set.arenaOrderHealthSteps)) : 1;
        double health = Math.max(20, base * later * (1 + set.arenaHealthPerPlayer * Math.max(0, n - 1)));
        boss.tier = order;
        // The game caps health at 1024: past that, less health and every hit divided the same (Guardian.hpScale).
        boss.hpScale = (float) Math.max(1.0, health / 1000.0);
        AttributeInstance hp = boss.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(health / boss.hpScale);
        boss.setHealth((float) (health / boss.hpScale));
        boss.wake();
        // A night monster to the game's eyes, so Sentries shoot it and the handicap counts; it pays nothing itself.
        boss.getPersistentData().putBoolean(Game.WAVE, true);
        boss.getPersistentData().putInt(Game.EMERALDS, 0);
        f.active = true;
        f.in = s;
        f.phaseTwo = false;
        f.phaseThree = false;
        f.barGuarded = false;
        f.emptyTicks = 0;
        f.helperIn = 20 * 6;
        f.heard.clear();
        f.st = k.state();
        if (f.bar != null) f.bar.removeAllPlayers();
        f.bar = new ServerBossEvent(Component.literal(name).withStyle(ChatFormatting.GOLD), BossEvent.BossBarColor.RED,
                Guardian.guards() ? BossEvent.BossBarOverlay.NOTCHED_6 : BossEvent.BossBarOverlay.NOTCHED_10);
        f.bar.setDarkenScreen(true);
        level.playSound(null, boss.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 3.0F, 0.5F);
        for (ServerPlayer p : here) {
            if (p.isSpectator()) continue;
            Game.title(p, Component.literal(name).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), Component.literal(k.subtitle()).withStyle(ChatFormatting.GRAY));
            Sfx.to(p, "guardian_stinger", 1.0F, 1.0F);
        }
        k.start(level, s, f, boss, here, name);
    }

    private static void join(ServerPlayer p, Fight f) {
        Game.title(p, Component.literal(f.bar.getName().getString()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                Component.literal("You join the fight").withStyle(ChatFormatting.GRAY));
        Sfx.to(p, "guardian_stinger", 0.8F, 1.0F);
    }

    private static void music(ServerPlayer p, Kind k, Fight f) {
        Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Net.ArenaMusic(k.music(), f.phaseTwo ? NbConfig.settings.arenaPhaseTwoPitch : 1.0F));
    }

    private static void musicOff(ServerPlayer p) {
        Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Net.ArenaMusic("", 1.0F));
    }

    /** Now and then, a few weak helpers: never more than so many at once. Where they come from is the kind's. */
    private static void helpers(ServerLevel level, Structure s, Kind k, Fight f, Guardian boss, List<ServerPlayer> here) {
        Settings set = NbConfig.settings;
        if (--f.helperIn > 0) return;
        // 0.181.0: while he guards they keep coming; from the third guardian on, in twos (and one more may be about).
        boolean later = Guardian.guards() && boss.tier >= 2;
        f.helperIn = 20 * (boss.guarded ? set.arenaGuardHelperSeconds : f.phaseTwo ? set.arenaHelperSecondsPhaseTwo : set.arenaHelperSeconds);
        int room = set.arenaHelperMax + (later ? 1 : 0) - helpersAlive(level, s);
        if (room <= 0) return;
        k.helpers(level, s, f, boss, here, Math.min(room, later ? 2 : 1 + level.random.nextInt(2)));
    }

    static int helpersAlive(ServerLevel level, Structure s) {
        return level.getEntitiesOfClass(Mob.class, box(s), m -> m.isAlive() && m.getTags().contains(HELPER)).size();
    }

    /**
     * 0.188.0: a follower with a job (a Stoker, a Ringer, a Keyman): no mind of its own, it fights nobody, it glows, and the
     * arena's kind walks it about. Told by its tag.
     */
    @javax.annotation.Nullable
    static net.minecraft.world.entity.Mob worker(ServerLevel level, Structure s, EntityType<? extends net.minecraft.world.entity.Mob> type, Vec3 at, String name,
                                                 ChatFormatting colour, String tag, double health, net.minecraft.world.item.ItemStack hand, int leather) {
        net.minecraft.world.entity.Mob m = type.create(level);
        if (m == null) return null;
        m.moveTo(at.x, at.y, at.z, 0, 0);
        m.goalSelector.removeAllGoals(q -> true);
        m.targetSelector.removeAllGoals(q -> true);
        net.minecraft.world.entity.ai.attributes.AttributeInstance hp = m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(health);
        m.setHealth((float) health);
        m.setCustomName(Component.literal(name).withStyle(colour));
        m.setGlowingTag(true);
        m.setPersistenceRequired();
        if (leather >= 0) for (net.minecraft.world.item.Item i : new net.minecraft.world.item.Item[]{net.minecraft.world.item.Items.LEATHER_CHESTPLATE,
                net.minecraft.world.item.Items.LEATHER_LEGGINGS, net.minecraft.world.item.Items.LEATHER_BOOTS}) {
            net.minecraft.world.item.ItemStack st = new net.minecraft.world.item.ItemStack(i);
            ((net.minecraft.world.item.DyeableLeatherItem) i).setColor(st, leather);
            m.setItemSlot(net.minecraft.world.entity.Mob.getEquipmentSlotForItem(st), st);
        }
        m.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, hand);
        for (net.minecraft.world.entity.EquipmentSlot e : net.minecraft.world.entity.EquipmentSlot.values()) m.setDropChance(e, 0F);
        m.addTag(HELPER);
        m.addTag(tag);
        m.getPersistentData().putString(Structures.OF, s.name);
        m.getPersistentData().putBoolean(Game.WAVE, true);
        m.getPersistentData().putInt(Game.EMERALDS, 3);
        level.addFreshEntity(m);
        return m;
    }

    /** One helper, of the structure's first guard kind (a husk if it has none), at a point in the arena. */
    static void helper(ServerLevel level, Structure s, Vec3 at, List<ServerPlayer> here) {
        Settings set = NbConfig.settings;
        StructureDef sd = Structures.def(s.name);
        String id = sd != null && sd.guards != null && !sd.guards.isEmpty() ? sd.guards.get(0) : "minecraft:husk";
        ResourceLocation rl = ResourceLocation.tryParse(id);
        EntityType<?> type = rl != null && ForgeRegistries.ENTITY_TYPES.containsKey(rl) ? ForgeRegistries.ENTITY_TYPES.getValue(rl) : EntityType.HUSK;
        Entity e = type.create(level);
        if (!(e instanceof Mob m)) {
            if (e != null) e.discard();
            return;
        }
        m.moveTo(at.x, at.y, at.z, yawAlong(s) + 180F, 0);
        m.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.EVENT, null, null);
        m.setPersistenceRequired();
        Structures.sunproof(m);
        m.addTag(HELPER);
        m.getPersistentData().putString(Structures.OF, s.name);
        m.getPersistentData().putBoolean(Game.WAVE, true);
        m.getPersistentData().putInt(Game.EMERALDS, set.arenaHelperEmeralds);
        List<ServerPlayer> fs = fighters(s, here);
        if (!fs.isEmpty()) m.setTarget(fs.get(level.random.nextInt(fs.size())));
        level.addFreshEntity(m);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 1, at.z, 14, 0.3, 0.6, 0.3, 0.01);
    }

    /** The structure a guardian (or helper) belongs to, if it is an arena's. */
    @Nullable
    static Structure structureOf(Mob m) {
        if (!(m.level() instanceof ServerLevel level)) return null;
        Structure s = byName(level, m.getPersistentData().getString(Structures.OF));
        return s != null && kind(s) != null ? s : null;
    }

    /** The fight on in that structure's arena, if one is. */
    @Nullable
    static Fight fightIn(Structure s) {
        Fight f = FIGHTS.get(s.name);
        return f != null && f.active ? f : null;
    }

    /** For a guardian that calls its helpers up itself (the Sexton): they come now, at these points. */
    static void risen(Guardian boss, List<Vec3> at) {
        if (!(boss.level() instanceof ServerLevel level)) return;
        Structure s = byName(level, boss.getPersistentData().getString(Structures.OF));
        Fight f = s == null ? null : FIGHTS.get(s.name);
        if (f == null || !f.active) return;
        List<ServerPlayer> here = here(level, s);
        int room = NbConfig.settings.arenaHelperMax - helpersAlive(level, s);
        for (Vec3 p : at) if (room-- > 0) helper(level, s, p, here);
    }

    static void clearHelpers(ServerLevel level, Structure s) {
        for (Mob m : level.getEntitiesOfClass(Mob.class, box(s).inflate(16, 40, 16), m -> m.getTags().contains(HELPER))) {
            level.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 1, m.getZ(), 8, 0.3, 0.5, 0.3, 0.02);
            m.discard();
        }
    }

    private static void end(ServerLevel level, Structure s, Kind k, Fight f, List<ServerPlayer> here) {
        k.end(level, s, f);
        f.active = false;
        f.phaseTwo = false;
        f.phaseThree = false;
        f.barGuarded = false;
        f.st = null;
        if (f.bar != null) f.bar.removeAllPlayers();
        for (ServerPlayer p : here) musicOff(p);
        for (UUID id : f.heard) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            if (p != null && !here.contains(p)) musicOff(p);
        }
        f.heard.clear();
        clearHelpers(level, s);
        k.mend(level, s);
        for (Entity e : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box(s).inflate(4))) e.discard();
    }

    /**
     * 0.179.0: fights whose structure is gone from the map (eaten by the Coil, or a new run) end, not won, or the night
     * would wait for them for ever. Whoever was in one comes home. How many there were.
     */
    private static int endLost(ServerLevel realm, GameState gs) {
        int n = 0;
        for (Fight f : new ArrayList<>(FIGHTS.values())) {
            Structure s = f.in;
            if (!f.active || s == null || gs.structures.contains(s)) continue;
            Kind k = kind(s);
            List<ServerPlayer> here = here(realm, s);
            Guardian boss = bossOf(realm, f);
            if (k != null) end(realm, s, k, f, here);
            f.active = false;
            if (boss != null) boss.discard();
            FIGHTS.values().remove(f);
            for (ServerPlayer p : here) {
                RunPlayer rp = gs.players.get(p.getUUID());
                if (rp != null && rp.downed) Game.revive(p, gs, false);
                else leave(p, realm.getServer().overworld(), null, gs);
            }
            n++;
        }
        return n;
    }

    /** For /nb fix fight: every fight that is on ends, not won, and can be begun again. How many there were. */
    static int callOff(MinecraftServer server, GameState gs) {
        ServerLevel realm = realm(server);
        int n = realm == null ? 0 : endLost(realm, gs);
        if (realm != null) for (Structure s : new ArrayList<>(gs.structures)) {
            Fight f = fightIn(s);
            Kind k = kind(s);
            if (f == null || k == null) continue;
            List<ServerPlayer> here = here(realm, s);
            Guardian boss = bossOf(realm, f);
            if (boss != null) retreat(realm, gs, s, k, f, boss, here);
            else {
                // Its guardian is gone: a new one comes when somebody goes down again.
                end(realm, s, k, f, here);
                f.boss = null;
                for (ServerPlayer p : here) {
                    RunPlayer rp = gs.players.get(p.getUUID());
                    if (rp != null && rp.downed) Game.revive(p, gs, false);
                    else Game.toIsland(p, server.overworld(), gs);
                }
            }
            n++;
        }
        return n;
    }

    /** Everyone inside went down: they all wake at the mist with a little health, and the guardian is whole again in its place. */
    private static void retreat(ServerLevel level, GameState gs, Structure s, Kind k, Fight f, Guardian boss, List<ServerPlayer> here) {
        end(level, s, k, f, here);
        boss.sleep(k.home(s), yawAlong(s) + 180F);
        boss.getPersistentData().remove(Game.WAVE);
        String name = name(boss, k);
        for (ServerPlayer p : here) {
            RunPlayer rp = gs.players.get(p.getUUID());
            Vec3 m = centre(s, MOUTH - 2, 0, s.deck + 1);
            if (rp != null && rp.downed) {
                rp.downPos = BlockPos.containing(m);
                rp.downDim = REALM.location().toString();
                Game.revive(p, gs, true);
            } else if (!p.isSpectator()) {
                p.teleportTo(level, m.x, m.y, m.z, yawAlong(s), 0);
            }
            p.setHealth(Math.min(p.getMaxHealth(), Math.max(1F, NbConfig.settings.arenaRetreatHealth)));
            p.resetFallDistance();
            f.inside.put(p.getUUID(), false);
            Game.title(p, Component.literal("You fell back").withStyle(ChatFormatting.GRAY),
                    Component.literal(name + " " + k.waits()).withStyle(ChatFormatting.DARK_GRAY));
        }
        Notices.all(level, Notices.card(net.minecraft.world.item.Items.SKELETON_SKULL, ChatFormatting.GRAY, "The team fell back",
                name + " " + k.waits() + ", whole again.", "Everyone in " + k.title() + " went down, so the team fell back to the mist. "
                        + name + " " + k.waits() + ", whole again: walk through the mist to try again.").logOnly().type(Notices.TEAM));
    }

    private static void win(ServerLevel level, GameState gs, Structure s, Kind k, Fight f) {
        List<ServerPlayer> here = here(level, s);
        end(level, s, k, f, here);
        f.boss = null;
        for (ServerPlayer p : here) {
            RunPlayer rp = gs.players.get(p.getUUID());
            if (rp != null && rp.downed) Game.revive(p, gs, true);
        }
        // What it kept: the vault's chest, where it stood.
        StructureDef sd = Structures.def(s.name);
        BlockPos chest = BlockPos.containing(k.home(s));
        if (sd != null) Structures.vault(level, chest, sd.vaultLoot);
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, chest.getX() + 0.5, chest.getY() + 1, chest.getZ() + 0.5, 60, 0.6, 1.0, 0.6, 0.3);
        Structures.cleared(level.getServer().overworld(), gs, s);
    }

    // ---------------------------------------------------------------- the mist, the lift, clicks

    /** A thin curtain of cold motes across the porch's mouth; blue and thicker while the fight is on. */
    private static void mist(ServerLevel level, Structure s, boolean closed) {
        for (int i = 0; i < 12; i++) {
            Vec3 c = centre(s, MOUTH, 0, s.deck + 1);
            double[] off = {level.random.nextDouble() * 7 - 3.5, level.random.nextDouble() * 3.8};
            BlockPos q = at(s, MOUTH, 0, s.deck + 1), r = at(s, MOUTH, 1, s.deck + 1);
            double ax = r.getX() - q.getX(), az = r.getZ() - q.getZ();
            double x = c.x + ax * off[0] + (level.random.nextDouble() - 0.5) * 0.3 * (1 - Math.abs(ax)), z = c.z + az * off[0] + (level.random.nextDouble() - 0.5) * 0.3 * (1 - Math.abs(az));
            level.sendParticles(closed ? (i % 3 == 0 ? ParticleTypes.SOUL : ParticleTypes.SOUL_FIRE_FLAME) : ParticleTypes.WHITE_ASH, x, c.y + off[1], z, closed ? 1 : 3, 0.05, 0.05, 0.05, 0.002);
        }
        if (level.random.nextInt(3) == 0) {
            Vec3 c = centre(s, MOUTH, -2 + level.random.nextInt(5), s.deck + 1);
            level.sendParticles(ParticleTypes.CLOUD, c.x, c.y + 0.3, c.z, 1, 0.2, 0.05, 0.2, 0.0);
        }
    }

    /** Standing on the lodestone in the porch for a second takes you back up to the structure's yard, in the overworld. */
    private static void lift(ServerLevel level, GameState gs, Structure s, Fight f, List<ServerPlayer> here) {
        BlockPos stone = at(s, LIFT_U, LIFT_V, s.deck);
        if (level.getGameTime() % 10 == 0) {
            level.sendParticles(ParticleTypes.ENCHANT, stone.getX() + 0.5, stone.getY() + 1.2, stone.getZ() + 0.5, 6, 0.3, 0.4, 0.3, 0.2);
        }
        for (ServerPlayer p : here) {
            if (p.isSpectator() || !p.blockPosition().below().equals(stone)) {
                f.onLift.remove(p.getUUID());
                continue;
            }
            int t = f.onLift.merge(p.getUUID(), 1, Integer::sum);
            if (t == 1) level.playSound(null, stone, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1.0F, 0.6F);
            if (t >= 25) {
                f.onLift.remove(p.getUUID());
                leave(p, level.getServer().overworld(), s, gs);
            }
        }
    }

    /** Sends p back out of (or into) the mist, a step from it. */
    private static void pushBack(Structure s, ServerPlayer p, boolean in) {
        double[] l = local(s, p.getX(), p.getZ());
        Vec3 to = centre(s, in ? MOUTH + 1 : MOUTH - 1, (int) Math.round(Math.max(-3, Math.min(3, l[1]))), (int) Math.floor(p.getY()));
        p.teleportTo(to.x, p.getY(), to.z);
        p.setDeltaMovement(Vec3.ZERO);
        p.hurtMarked = true;
    }

    /** A block right-clicked in a fight (a toll bell, a candle): the arena's to answer. */
    static void onRightClick(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel level) || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        if (level.dimension() != REALM) return;
        Structure s = arenaOf(level.getServer(), e.getPos().getX() + 0.5);
        Kind k = s == null ? null : kind(s);
        if (k == null) return;
        Fight f = FIGHTS.get(s.name);
        if (f == null || !f.active) return;
        if (k.use(level, s, f, p, e.getPos())) {
            e.setCanceled(true);
            e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        }
    }

    @Nullable
    static Guardian bossOf(ServerLevel level, Fight f) {
        Entity b = f.boss == null ? null : level.getEntity(f.boss);
        return b instanceof Guardian g && g.isAlive() ? g : null;
    }

    // ---------------------------------------------------------------- what the rest of the game asks

    /** True while any guardian fight is on: the night waits for it. */
    static boolean busy() {
        for (Fight f : FIGHTS.values()) if (f.active) return true;
        return false;
    }

    /**
     * For Game.down: where a player going down in a guardian fight lies (where they are, or at the mist if they fell),
     * or null when they are not in one.
     */
    @Nullable
    static BlockPos downSpot(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel level) || level.dimension() != REALM) return null;
        Structure s = arenaOf(level.getServer(), p.getX());
        Fight f = s == null ? null : FIGHTS.get(s.name);
        if (f == null || !f.active) return null;
        return p.getY() < s.deck - 1 || !inRegion(s, p.getX(), p.getY(), p.getZ()) ? BlockPos.containing(centre(s, MOUTH + 1, 0, s.deck + 1)) : p.blockPosition();
    }

    /**
     * For a self-revive in a fight: up again where they went down (0.181.0; it was the mist's inner side), or at the
     * mist if they fell. They stay in the fight either way.
     */
    static void upAt(ServerPlayer p, BlockPos at) {
        if (!(p.level() instanceof ServerLevel level) || level.dimension() != REALM) return;
        Structure s = arenaOf(level.getServer(), p.getX());
        if (s == null) return;
        if (p.blockPosition().equals(at)) {
            p.resetFallDistance();
            return;
        }
        p.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYRot(), p.getXRot());
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
    }

    /** Fallen off: back at the mist (and down, if they were in the fight), or outside it if not. */
    private static void catchFall(ServerPlayer p, ServerLevel realm, GameState gs, Structure s) {
        Fight f = FIGHTS.get(s.name);
        boolean fighting = f != null && f.active && Boolean.TRUE.equals(f.inside.get(p.getUUID()));
        Vec3 m = centre(s, fighting ? MOUTH + 1 : MOUTH - 2, 0, s.deck + 1);
        p.teleportTo(realm, m.x, m.y, m.z, yawAlong(s), 0);
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
        if (fighting) Game.down(p, gs);
        else p.displayClientMessage(Component.literal("You scramble back up.").withStyle(ChatFormatting.GRAY), true);
    }

    /** No fall damage in the realm, or on the stair down to it: it is open in the middle, and a child will jump down it. */
    static boolean softLanding(ServerPlayer p) {
        if (inRealm(p)) return true;
        if (!(p.level() instanceof ServerLevel level) || level != p.server.overworld()) return false;
        GameState gs = GameState.get(level.getServer());
        for (Structure s : gs.structures) {
            if (kind(s) == null) continue;
            BlockPos post = stair(s, 0, 0, 0);
            if (Math.abs(p.getX() - post.getX() - 0.5) <= 2.5 && Math.abs(p.getZ() - post.getZ() - 0.5) <= 2.5
                    && p.getY() >= stairFoot(s) - 1 && p.getY() <= s.center.getY() + 1) return true;
        }
        return false;
    }

    /** For Structures: the vault of a structure with an arena says what waits below instead of waking anything. */
    static String vaultHint(Structure s) {
        Kind k = kind(s);
        return k == null ? "A stair winds down into the dark." : k.hint();
    }

    /**
     * /nb debug arena [kind]: an arena for the nearest structure without one (its own kind, or the Toll Bridge), or,
     * near one that has it, ready again (and of the kind asked for, if one is), for testing.
     */
    static String debugBuild(ServerLevel level, GameState gs, BlockPos near, @Nullable String want) {
        if (want != null && kind(want) == null) return "No arena called " + want + ". There are: " + String.join(", ", KINDS.keySet()) + ".";
        Structure best = null;
        for (Structure s : gs.structures) {
            if (kind(s) != null && s.center.distSqr(near) < 80 * 80) {
                // Already has one, close by: wake it again, as if it had never been beaten.
                s.state = 0;
                s.opened = true;   // for testing: as if its hatch had been opened
                gs.setDirty();
                Fight old = FIGHTS.remove(s.name);
                if (old != null && old.bar != null) old.bar.removeAllPlayers();
                if (want != null && !want.equals(s.arena)) s.arena = want;
                if (s.deck != DECK_Y) {   // from before the realm (a test world): its new place, and the stair to it
                    s.deck = DECK_Y;
                    if (s.arenaSlot <= 0) s.arenaSlot = place(level, gs, s.center, s.side);
                }
                build(level, s);
                return s.name + "'s arena (" + kind(s).title() + ") is ready again: the stair's foot is at " + stair(s, 0, 0, stairFoot(s)).toShortString() + ".";
            }
            if (kind(s) != null) continue;   // any kind: all vaults are alike, so the stair fits under any of them
            if (best == null || s.center.distSqr(near) < best.center.distSqr(near)) best = s;
        }
        if (best == null) return "No structure without an arena.";
        int slot = place(level, gs, best.center, best.side);
        if (slot < 0) return "No arena for " + best.name + ": " + why + ".";
        StructureDef sd = Structures.def(best.name);
        String id = want != null ? want : sd != null && kind(sd.arena) != null ? sd.arena : TollBridge.ID;
        record(best, id, slot);
        if (best.state == 2) best.state = 0;
        best.opened = true;
        // Its vault chest (and the old ladder hatch) stay; the fight is in the realm from now on.
        build(level, best);
        gs.setDirty();
        return kind(id).title() + " is " + best.name + "'s now. The stair's foot: " + stair(best, 0, 0, stairFoot(best)).toShortString() + ".";
    }

    /** For Structures: where a new structure's arena goes in the realm, and its floor. */
    static void record(Structure s, String arena, int slot) {
        s.arena = arena;
        s.deck = DECK_Y;
        s.arenaSlot = slot;
    }

    /** A new run (or a fresh world): nothing carried over. */
    static void reset() {
        for (Fight f : FIGHTS.values()) if (f.bar != null) f.bar.removeAllPlayers();
        FIGHTS.clear();
        BUILT.clear();
    }

    /** Back in the world in the realm: home, unless their arena is still there (they can take the lift). */
    static void onLogin(ServerPlayer p) {
        if (!inRealm(p)) return;
        p.server.tell(new net.minecraft.server.TickTask(p.server.getTickCount() + 2, () -> {
            if (!inRealm(p)) return;
            GameState gs = GameState.get(p.server);
            Structure s = arenaOf(p.server, p.getX());
            if (s == null || gs.roundActive) leave(p, p.server.overworld(), s, gs);
        }));
    }

    /** Leaving the world: forget them in the fights (the client stops the music itself). */
    static void onLogout(ServerPlayer p) {
        for (Fight f : FIGHTS.values()) {
            f.heard.remove(p.getUUID());
            f.inside.remove(p.getUUID());
        }
    }
}
