package dev.nightblock;

import dev.nightblock.Arena.Fight;
import dev.nightblock.GameState.Structure;
import dev.nightblock.Guardians.Gardener;
import dev.nightblock.Guardians.Guardian;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static dev.nightblock.Arena.at;
import static dev.nightblock.Arena.centre;
import static dev.nightblock.Arena.pick;
import static dev.nightblock.Arena.set;

/**
 * The Root Hall (0.141.0), the Overgrown Glasshouse's arena: past the porch's mist, a vast cavern held up by the roots
 * of something enormous. A dead giant tree stands in the middle with its bare branches spread across the roof, thick
 * roots come down from above like pillars, shafts of pale light fall through cracks in the roof, and shallow water lies
 * over half the floor. Along the walls, the gardener's old potting benches and pots, and three sprinkler valves, their
 * copper pipes running up the walls and out over the hall. The Old Gardener (Guardians) waits in front of his tree.
 *
 * The job: the three valves (right-click each lever). A running valve's sprinklers wash his spore clouds away under
 * them, and no cloud can settle there; each runs for a while, then shuts. All three running at once soak him: he
 * stands spluttering for a few seconds (hits count for more). His grabbing roots hold a player until someone else
 * right-clicks them away (or they let go by themselves). At half health the tree wakes: its eyes open, and from then
 * on its roots crawl across the floor towards you in slow, marked paths, staying a while as low walls before they
 * wither.
 */
final class RootHall extends Arena.Kind {
    static final String ID = "root_hall";
    static final RootHall KIND = new RootHall();

    private RootHall() {}

    /** The hall's floor runs along u from 0 to L - 1, its walls at |v| = WALL. Rock goes up to TOP over the floor; the roof is lower (roof()). */
    private static final int L = 40, WALL = 13, IN = WALL - 1, TOP = 23, PIPE = 13;
    private static final int TREE_U = 25, HOME_U = 17;
    private static final double TREE_R = 3.3;
    /** The valves' levers {u, v}, against the walls, and where each one's sprinklers are {u, v}. */
    private static final int[][] VALVES = {{10, -IN}, {10, IN}, {L - 1, 0}};
    private static final int[][] SPRINKLERS = {{10, -6}, {10, 6}, {33, 0}};
    private static final double SPRAY_R = 8.0;
    /** The great roots that come down from the roof, {u, v}: where they meet the floor. */
    private static final int[][] PILLARS = {{13, -8}, {13, 8}, {34, -9}, {35, 8}, {21, -10}, {29, 10}};
    /** The cracks in the roof that let the pale light down, {u, v}. */
    private static final int[][] SHAFTS = {{5, 5}, {16, -6}, {31, 7}, {36, -5}};

    private static final Block[] ROCK = {Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE, Blocks.TUFF, Blocks.DEEPSLATE, Blocks.ROOTED_DIRT,
            Blocks.MOSSY_COBBLESTONE, Blocks.DRIPSTONE_BLOCK};
    private static final Block[] GROUND = {Blocks.MOSS_BLOCK, Blocks.ROOTED_DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.MOSS_BLOCK,
            Blocks.PACKED_MUD, Blocks.ROOTED_DIRT};

    /** One fight's state: the valves, the tree's crawling roots. */
    private static final class State {
        /** Each valve runs until this tick (0: shut). */
        final long[] running = new long[3];
        long sparkleAt, nextCrawl;
        /** All three ran at once (he was soaked); again only after one has shut. */
        boolean soaked;
        final List<Crawl> crawls = new ArrayList<>();
        /** The crawled roots, {block, the tick it withers}. */
        final List<long[]> roots = new ArrayList<>();
    }

    /** One of the tree's roots crawling across the floor: its marked path, then the root itself, a little further each tick. */
    private static final class Crawl {
        Vec3 from = Vec3.ZERO, to = Vec3.ZERO;
        long at;
        final Set<UUID> struck = new HashSet<>();
        final Set<Long> done = new HashSet<>();
    }

    @Override
    String id() {
        return ID;
    }

    @Override
    String title() {
        return "The Root Hall";
    }

    @Override
    String subtitle() {
        return "Keeper of the Root Hall";
    }

    @Override
    String defaultName() {
        return "The Old Gardener";
    }

    @Override
    String music() {
        return "guardian_gardener";
    }

    @Override
    EntityType<? extends Guardian> boss() {
        return Guardians.GARDENER.get();
    }

    @Override
    int far() {
        return L + 1;
    }

    @Override
    int half() {
        return WALL + 1;
    }

    @Override
    Vec3 home(Structure s) {
        return centre(s, HOME_U, 0, s.deck + 1);
    }

    @Override
    String waits() {
        return "waits by his tree";
    }

    @Override
    String guardHint() {
        return "run all three sprinklers";
    }

    @Override
    String hint() {
        return "A stair winds down into the dark. Far below, something vast creaks, like an old tree in the wind...";
    }

    @Override
    Object state() {
        return new State();
    }

    @Override
    boolean strayed(Structure s, double u, double v, double y) {
        return y < s.deck - 4 || u < 0 || u > L || Math.abs(v) > IN + 0.5;
    }

    @Override
    double[] floor(Structure s, boolean phaseTwo) {
        return new double[]{1, L - 2, IN - 1};
    }

    // ---------------------------------------------------------------- the shape of it

    /** How high the roof is over the floor at (u, v): uneven, and coming down towards the walls. */
    private static int roof(int u, int v) {
        double h = 19.5 + 1.6 * Math.sin(u * 0.43 + 1.3) * Math.cos(v * 0.5) + 0.8 * Math.sin(u * 1.7 + v * 1.1);
        h -= Math.max(0, Math.abs(v) - 8) * 0.9;
        return (int) Math.max(PIPE + 3, Math.min(TOP - 1, Math.round(h)));
    }

    /** The shallow water: roughly the half of the floor on the -v side, its edge wandering; never at the door, the home spot or a valve. */
    private static boolean wet(int u, int v) {
        if (u < 3 || u > L - 3) return false;
        if (Math.abs(u - HOME_U) <= 1 && Math.abs(v) <= 2) return false;
        for (int[] va : VALVES) if (Math.abs(u - va[0]) <= 2 && Math.abs(v - va[1]) <= 2) return false;
        double edge = 0.5 + 2.4 * Math.sin(u * 0.31 + 0.7) + 0.9 * Math.sin(u * 0.83);
        return v < edge;
    }

    private static boolean trunk(int u, int v) {
        return Math.hypot(u - TREE_U, v) <= TREE_R;
    }

    // ---------------------------------------------------------------- building

    @Override
    void build(ServerLevel realm, Structure s) {
        Random rng = new Random(s.center.asLong() * 37 + 19);
        int d = s.deck;
        // The rock all round: under the floor, the walls, the front wall over the porch, the back wall, and above the roof up to TOP.
        for (int u = -1; u <= L; u++) for (int v = -WALL - 1; v <= WALL + 1; v++) {
            int av = Math.abs(v);
            set(realm, at(s, u, v, d - 1), pick(ROCK, rng));
            boolean inside = u >= 0 && u < L && av <= IN;
            int from = inside ? d + roof(u, v) : d;
            for (int y = from; y <= d + TOP; y++) {
                if (u == -1 && av <= Arena.PORCH_HALF && y <= d + 7) continue;   // the porch is there
                set(realm, at(s, u, v, y), pick(ROCK, rng));
            }
        }
        // The cracks in the roof, up to a pale light hidden at the top.
        for (int[] sh : SHAFTS) for (int du = 0; du <= 1; du++) for (int dv = 0; dv <= 1; dv++) {
            int u = sh[0] + du, v = sh[1] + dv;
            for (int y = d + roof(u, v); y < d + TOP; y++) set(realm, at(s, u, v, y), Blocks.AIR);
            set(realm, at(s, u, v, d + TOP), Blocks.SEA_LANTERN);
        }
        mend(realm, s);
        for (int u = -1; u <= L; u++) for (int v = -WALL - 1; v <= WALL + 1; v++) for (int y = d + 1; y <= d + 6; y++) {
            if (Math.abs(v) >= WALL || u == L || u == -1) Arena.fit(realm, at(s, u, v, y));
        }
    }

    /**
     * Everything inside the walls, always built the same for a structure: so after a fight the crawled roots are gone,
     * the tree's eyes shut and the valves are off again.
     */
    @Override
    void mend(ServerLevel level, Structure s) {
        Random rng = new Random(s.center.asLong() * 29 + 3);
        int d = s.deck;
        // The floor: moss, roots and earth on the dry side; the water, over mud brick and mossy stone, on the other.
        for (int u = 0; u < L; u++) for (int v = -IN; v <= IN; v++) {
            if (wet(u, v)) {
                Block slab = rng.nextInt(3) == 0 ? Blocks.MOSSY_COBBLESTONE_SLAB : Blocks.MUD_BRICK_SLAB;
                set(level, at(s, u, v, d), slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM).setValue(SlabBlock.WATERLOGGED, true));
            } else set(level, at(s, u, v, d), pick(GROUND, rng));
            int top = d + roof(u, v);
            boolean shaft = false;
            for (int[] sh : SHAFTS) if (u - sh[0] >= 0 && u - sh[0] <= 1 && v - sh[1] >= 0 && v - sh[1] <= 1) shaft = true;
            if (shaft) top = d + TOP;
            for (int y = d + 1; y < top; y++) {
                BlockPos p = at(s, u, v, y);
                if (!level.getBlockState(p).is(Blocks.CHEST)) set(level, p, Blocks.AIR);   // the prize chest stays
            }
        }
        tree(level, s, rng, false);
        pillars(level, s, rng);
        // Under the cracks in the roof: a patch of pale flowers growing in the light, and the light itself.
        for (int[] sh : SHAFTS) {
            for (int du = -1; du <= 2; du++) for (int dv = -1; dv <= 2; dv++) {
                int u = sh[0] + du, v = sh[1] + dv;
                if (u < 0 || u >= L || Math.abs(v) > IN || wet(u, v) || trunk(u, v)) continue;
                set(level, at(s, u, v, d), Blocks.MOSS_BLOCK);
                if (rng.nextInt(3) == 0) set(level, at(s, u, v, d + 1), rng.nextBoolean() ? Blocks.LILY_OF_THE_VALLEY : Blocks.AZURE_BLUET);
            }
            set(level, at(s, sh[0], sh[1], d + 4), Arena.light(13));
        }
        // From the roof: hanging roots, a few glowing berry vines and spore blossoms; dripstone here and there.
        for (int i = 0; i < 70; i++) {
            int u = rng.nextInt(L), v = rng.nextInt(2 * IN + 1) - IN;
            if (trunk(u, v)) continue;
            int r = roof(u, v);
            BlockPos p = at(s, u, v, d + r - 1);
            if (!level.getBlockState(p).isAir()) continue;
            int kind = rng.nextInt(10);
            if (kind < 5) set(level, p, Blocks.HANGING_ROOTS);
            else if (kind < 7) {
                int len = 2 + rng.nextInt(4);
                for (int k = 0; k < len; k++) {
                    BlockPos q = at(s, u, v, d + r - 1 - k);
                    boolean last = k == len - 1;
                    set(level, q, (last ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT).defaultBlockState().setValue(CaveVines.BERRIES, rng.nextInt(3) == 0));
                }
            } else if (kind < 8) set(level, p, Blocks.SPORE_BLOSSOM);
            else if (r > PIPE + 4) set(level, p, Blocks.POINTED_DRIPSTONE.defaultBlockState()
                    .setValue(BlockStateProperties.VERTICAL_DIRECTION, Direction.DOWN));
        }
        // Glow lichen on the walls, low down.
        for (int i = 0; i < 24; i++) {
            int u = 1 + rng.nextInt(L - 2), side = rng.nextBoolean() ? 1 : -1, y = d + 1 + rng.nextInt(6);
            BlockPos p = at(s, u, side * IN, y);
            if (!level.getBlockState(p).isAir()) continue;
            set(level, p, Blocks.GLOW_LICHEN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Arena.sideways(side)), true));
        }
        props(level, s, rng);
        for (int i = 0; i < 3; i++) valve(level, s, i, false);
        // A little hidden light to fight by: dim, the shafts and the berries do the rest.
        for (int u = 2; u < L; u += 6) for (int v : new int[]{-8, 0, 8}) {
            BlockPos p = at(s, u, v, d + 3);
            if (level.getBlockState(p).isAir()) set(level, p, Arena.light(8));
        }
        for (int u = 0; u < L; u++) for (int v = -IN; v <= IN; v++) for (int y = d + 1; y <= d + 3; y++) Arena.fit(level, at(s, u, v, y));
    }

    /** The dead giant tree: a great trunk to the roof, flaring at its foot, bare branches spread under the roof. Its eyes open in phase two. */
    private static void tree(ServerLevel level, Structure s, Random rng, boolean awake) {
        int d = s.deck;
        for (int u = TREE_U - 5; u <= TREE_U + 5; u++) for (int v = -5; v <= 5; v++) {
            double r = Math.hypot(u - TREE_U, v);
            int top = d + roof(u, v) + 1;
            for (int y = d; y <= top; y++) {
                double reach = y <= d + 1 ? TREE_R + 1.2 : y == d + 2 ? TREE_R + 0.5 : TREE_R;
                if (r > reach) continue;
                Block b = rng.nextInt(6) == 0 ? Blocks.STRIPPED_DARK_OAK_WOOD : rng.nextInt(9) == 0 ? Blocks.MANGROVE_WOOD : Blocks.DARK_OAK_WOOD;
                set(level, at(s, u, v, y), b);
            }
        }
        // Roots spreading from its foot over the floor, low enough to see over.
        for (int i = 0; i < 9; i++) {
            double a = Math.PI * 2 * i / 9 + rng.nextDouble() * 0.4;
            int len = 2 + rng.nextInt(3);
            for (int k = 0; k < len; k++) {
                double r = TREE_R + 1.5 + k;
                int u = TREE_U + (int) Math.round(Math.cos(a) * r), v = (int) Math.round(Math.sin(a) * r);
                if (Math.abs(v) > IN || Math.abs(u - HOME_U) <= 1 && Math.abs(v) <= 1) continue;
                set(level, at(s, u, v, d + 1), k == 0 ? Blocks.DARK_OAK_WOOD.defaultBlockState()
                        : Blocks.MANGROVE_ROOTS.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, false));
            }
        }
        // Bare branches, reaching out and up until they meet the roof.
        for (int i = 0; i < 7; i++) {
            double a = Math.PI * 2 * i / 7 + 0.3;
            for (int k = 0; k < 11; k++) {
                double r = TREE_R + k;
                int u = TREE_U + (int) Math.round(Math.cos(a) * r), v = (int) Math.round(Math.sin(a) * r);
                if (Math.abs(v) > IN || u < 0 || u >= L) break;
                int y = d + 11 + k / 2 + (i % 2);
                if (y >= d + roof(u, v)) break;
                set(level, at(s, u, v, y), Blocks.DARK_OAK_WOOD);
                if (k > 3 && rng.nextInt(4) == 0) set(level, at(s, u, v, y - 1), rng.nextBoolean() ? Blocks.COBWEB : Blocks.HANGING_ROOTS);
            }
        }
        eyes(level, s, awake);
    }

    private static void eyes(ServerLevel level, Structure s, boolean open) {
        for (int v : new int[]{-1, 1}) {
            set(level, at(s, TREE_U - 3, v, s.deck + 9), open ? Blocks.VERDANT_FROGLIGHT : Blocks.STRIPPED_DARK_OAK_WOOD);
        }
        set(level, at(s, TREE_U - 3, 0, s.deck + 7), open ? Blocks.BLACK_CONCRETE : Blocks.DARK_OAK_WOOD);   // and a mouth
    }

    /** The great roots from the roof: thick and leaning, coming down to the floor and spreading there. */
    private static void pillars(ServerLevel level, Structure s, Random rng) {
        int d = s.deck;
        for (int[] pl : PILLARS) {
            int lean = pl[1] > 0 ? 1 : -1;
            int top = d + roof(pl[0], pl[1]);
            for (int y = d + 1; y <= top; y++) {
                int shift = (y - d) / 6 * lean;   // leaning towards the wall as it goes up
                for (int du = 0; du <= 1; du++) for (int dv = 0; dv <= 1; dv++) {
                    int v = Math.max(-IN, Math.min(IN, pl[1] + dv + shift));
                    set(level, at(s, pl[0] + du, v, y), rng.nextInt(5) == 0 ? Blocks.MANGROVE_WOOD : Blocks.DARK_OAK_WOOD);
                }
            }
            for (int k = 0; k < 6; k++) {
                int u = pl[0] - 1 + rng.nextInt(4), v = pl[1] - 1 + rng.nextInt(4);
                if (Math.abs(v) > IN) continue;
                BlockPos p = at(s, u, v, d + 1);
                if (level.getBlockState(p).isAir()) set(level, p, Blocks.MANGROVE_ROOTS.defaultBlockState()
                        .setValue(BlockStateProperties.WATERLOGGED, false));
            }
        }
    }

    /** The gardener's old things along the walls by the door: benches, pots with dead plants, barrels, a cauldron for water. */
    private static void props(ServerLevel level, Structure s, Random rng) {
        int d = s.deck;
        for (int u = 2; u <= 6; u++) {
            set(level, at(s, u, IN, d + 1), u == 4 ? Blocks.COMPOSTER : Blocks.SPRUCE_PLANKS);
            if (u != 4) set(level, at(s, u, IN, d + 2), rng.nextInt(3) == 0 ? Blocks.POTTED_DEAD_BUSH
                    : rng.nextBoolean() ? Blocks.POTTED_WITHER_ROSE : Blocks.FLOWER_POT);
        }
        set(level, at(s, 2, IN - 1, d + 1), Blocks.BARREL);
        set(level, at(s, 7, IN, d + 1), Blocks.CAULDRON);
        set(level, at(s, 3, -IN, d + 1), Blocks.DECORATED_POT);
        set(level, at(s, 5, -IN, d + 1), Blocks.DECORATED_POT);
        set(level, at(s, 4, -IN, d + 1), Blocks.BARREL);
        set(level, at(s, L - 3, IN, d + 1), Blocks.DECORATED_POT);
        set(level, at(s, L - 4, IN, d + 1), Blocks.SPRUCE_PLANKS);
        set(level, at(s, L - 4, IN, d + 2), Blocks.POTTED_DEAD_BUSH);
        set(level, at(s, L - 3, -IN, d + 1), Blocks.BARREL);
        set(level, at(s, L - 3, -IN, d + 2), Blocks.SKELETON_SKULL);
    }

    /** Where a valve's lever is, and which way it faces (out of its wall). */
    private static BlockPos lever(Structure s, int i) {
        return at(s, VALVES[i][0], VALVES[i][1], s.deck + 2);
    }

    private static Direction out(int i) {
        return i == 2 ? Arena.along().getOpposite() : Arena.sideways(VALVES[i][1] > 0 ? -1 : 1);
    }

    /** A valve: its lever, the copper plate behind it, its pipe up the wall and out under the roof to its sprinklers. */
    private static void valve(ServerLevel level, Structure s, int i, boolean on) {
        int d = s.deck, u0 = VALVES[i][0], v0 = VALVES[i][1], su = SPRINKLERS[i][0], sv = SPRINKLERS[i][1];
        Direction out = out(i);
        set(level, lever(s, i), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL)
                .setValue(LeverBlock.FACING, out).setValue(LeverBlock.POWERED, on));
        // The plate behind it, in the wall.
        BlockPos plate = lever(s, i).relative(out.getOpposite());
        set(level, plate, Blocks.WAXED_EXPOSED_COPPER);
        set(level, plate.above(), Blocks.WAXED_EXPOSED_CUT_COPPER);
        set(level, plate.below(), Blocks.WAXED_EXPOSED_CUT_COPPER);
        BlockState up = Blocks.LIGHTNING_ROD.defaultBlockState().setValue(LightningRodBlock.FACING, Direction.UP);
        for (int y = d + 3; y < d + PIPE; y++) set(level, at(s, u0, v0, y), up);
        // Out along the roof to its sprinklers.
        if (i == 2) {
            BlockState run = Blocks.LIGHTNING_ROD.defaultBlockState().setValue(LightningRodBlock.FACING, out);
            for (int u = su; u <= u0; u++) set(level, at(s, u, v0, d + PIPE), run);
        } else {
            BlockState run = Blocks.LIGHTNING_ROD.defaultBlockState().setValue(LightningRodBlock.FACING, out);
            int step = sv > v0 ? 1 : -1;
            for (int v = v0; v != sv + step; v += step) set(level, at(s, u0, v, d + PIPE), run);
        }
        BlockState cross = Blocks.LIGHTNING_ROD.defaultBlockState().setValue(LightningRodBlock.FACING, Arena.along());
        for (int du = -2; du <= 2; du++) set(level, at(s, su + du, sv, d + PIPE), du == 0 && i != 2 ? Blocks.WAXED_CUT_COPPER.defaultBlockState() : cross);
        BlockState head = Blocks.LIGHTNING_ROD.defaultBlockState().setValue(LightningRodBlock.FACING, Direction.DOWN);
        for (int du : new int[]{-2, 0, 2}) set(level, at(s, su + du, sv, d + PIPE - 1), head);
    }

    // ---------------------------------------------------------------- the fight

    @Override
    void start(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here, String name) {
        Notices.all(level, Notices.card(Items.WATER_BUCKET, ChatFormatting.GOLD, name + " wakes",
                "Turn on the three valves: the water washes his spores away!",
                name + " wakes in the Root Hall. Right-click the three valve levers by the walls: their sprinklers wash his spore clouds away, "
                        + "and when all three run at once he is soaked (hits count for more). If the roots grab someone, anyone else can right-click "
                        + "the roots to tear them away. If everyone inside goes down, the team falls back and he waits by his tree, whole again.").logOnly().type(Notices.GUARDIAN));
        for (ServerPlayer p : here) if (!p.isSpectator()) Notices.to(p, Notices.card(Items.WATER_BUCKET, ChatFormatting.GOLD, "Turn on the three valves",
                "Right-click each valve lever by the walls!", "").type(Notices.GUARDIAN));
    }

    @Override
    void phaseTwo(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here) {
        State st = (State) f.st;
        eyes(level, s, true);
        Vec3 c = centre(s, TREE_U - 3, 0, s.deck + 8);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DARK_OAK_WOOD.defaultBlockState()), c.x, c.y, c.z, 60, 1.5, 3.0, 1.5, 0.1);
        level.playSound(null, BlockPos.containing(c), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.HOSTILE, 3.0F, 0.4F);
        level.playSound(null, BlockPos.containing(c), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 3.0F, 0.4F);
        st.nextCrawl = level.getGameTime() + 80;
        for (ServerPlayer p : here) if (!p.isSpectator()) {
            Game.title(p, Component.empty(), Component.literal("The tree wakes! Its roots crawl across the floor: watch the ground!").withStyle(ChatFormatting.RED));
        }
    }

    @Override
    void tick(ServerLevel level, GameState gs, Structure s, Fight f, Guardian boss, List<ServerPlayer> here) {
        State st = (State) f.st;
        long gt = level.getGameTime();
        int d = s.deck;
        Gardener g = boss instanceof Gardener gg ? gg : null;
        // The valves: water from the running ones, and each shuts in its time.
        List<double[]> zones = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            if (st.running[i] == 0) continue;
            if (gt >= st.running[i]) {
                st.running[i] = 0;
                st.soaked = false;
                valve(level, s, i, false);
                level.playSound(null, lever(s, i), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1.5F, 0.6F);
                for (ServerPlayer p : here) p.displayClientMessage(Component.literal("A valve shuts off with a clank. Turn it on again!").withStyle(ChatFormatting.GRAY), true);
                continue;
            }
            Vec3 c = centre(s, SPRINKLERS[i][0], SPRINKLERS[i][1], d + 1);
            zones.add(new double[]{c.x, c.z, SPRAY_R});
            if (gt % 2 == 0) {
                level.sendParticles(ParticleTypes.FALLING_WATER, c.x, d + PIPE - 1.2, c.z, 14, SPRAY_R * 0.4, 0.1, SPRAY_R * 0.4, 0);
                level.sendParticles(ParticleTypes.SPLASH, c.x, d + 1.1, c.z, 10, SPRAY_R * 0.4, 0.0, SPRAY_R * 0.4, 0.1);
            }
            if (gt % 30 == 0) level.playSound(null, BlockPos.containing(c.x, d + 3, c.z), SoundEvents.WEATHER_RAIN, SoundSource.BLOCKS, 1.2F, 0.8F);
        }
        if (g != null) g.wet(zones);
        // Valves still shut twinkle now and then, so nobody forgets them.
        if (gt >= st.sparkleAt) {
            st.sparkleAt = gt + 30;
            for (int i = 0; i < 3; i++) if (st.running[i] == 0) {
                BlockPos p = lever(s, i);
                level.sendParticles(ParticleTypes.END_ROD, p.getX() + 0.5, p.getY() + 0.6, p.getZ() + 0.5, 2, 0.15, 0.15, 0.15, 0.01);
            }
        }
        // Pale light falling through the cracks.
        if (gt % 8 == 0) for (int[] sh : SHAFTS) {
            Vec3 c = centre(s, sh[0], sh[1], d + 1).add(0.5 * Arena.along().getStepX() + 0.5 * Arena.sideways(1).getStepX(), 0,
                    0.5 * Arena.along().getStepZ() + 0.5 * Arena.sideways(1).getStepZ());
            level.sendParticles(ParticleTypes.WHITE_ASH, c.x, d + 8, c.z, 6, 0.6, 5.0, 0.6, 0);
        }
        // Phase two: the tree's roots crawl out after you.
        if (f.phaseTwo && g != null && gt >= st.nextCrawl) {
            st.nextCrawl = gt + NbConfig.settings.gardenerRootSeconds * 20L;
            List<ServerPlayer> fs = Arena.fighters(s, here);
            if (!fs.isEmpty()) {
                ServerPlayer p = fs.get(level.random.nextInt(fs.size()));
                Vec3 tree = centre(s, TREE_U, 0, d + 1);
                Vec3 dir = new Vec3(p.getX() - tree.x, 0, p.getZ() - tree.z);
                if (dir.lengthSqr() > 1) {
                    dir = dir.normalize();
                    Crawl c = new Crawl();
                    c.from = tree.add(dir.scale(TREE_R + 1.5));
                    c.to = Arena.keepOnDeck(g, tree.add(dir.scale(TREE_R + 1.5 + 22)));
                    c.to = new Vec3(c.to.x, d + 1, c.to.z);
                    c.at = gt;
                    st.crawls.add(c);
                    level.playSound(null, BlockPos.containing(c.from), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 2.5F, 0.4F);
                }
            }
        }
        crawl(level, s, st, gt, g, here);
        // Crawled roots wither when their time is up.
        st.roots.removeIf(r -> {
            if (gt < r[1]) return false;
            BlockPos p = BlockPos.of(r[0]);
            BlockState bs = level.getBlockState(p);
            if (bs.is(Blocks.MANGROVE_ROOTS)) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, bs), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.02);
            }
            return true;
        });
    }

    /** The crawling roots: their marked paths for a second and a half, then the roots themselves, half a block a tick. */
    private static void crawl(ServerLevel level, Structure s, State st, long gt, Gardener g, List<ServerPlayer> here) {
        if (g == null) return;
        int d = s.deck;
        for (int ci = st.crawls.size() - 1; ci >= 0; ci--) {
            Crawl c = st.crawls.get(ci);
            long t = gt - c.at;
            Vec3 run = c.to.subtract(c.from);
            double len = run.length();
            if (len < 1) {
                st.crawls.remove(ci);
                continue;
            }
            if (t < 30) {
                if (t % 3 == 0) Guardians.Guardian.lane(level, c.from, c.to, 1.0, t > 18);
                continue;
            }
            double front = (t - 30) * 0.5;
            if (front > len + 1) {
                st.crawls.remove(ci);
                continue;
            }
            Vec3 u = run.normalize(), side = new Vec3(-u.z, 0, u.x);
            Vec3 at = c.from.add(u.scale(Math.min(front, len)));
            BlockPos p = BlockPos.containing(at.x, d + 1, at.z);
            if (c.done.add(p.asLong())) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState()), at.x, d + 1.2, at.z, 8, 0.4, 0.2, 0.4, 0.1);
                if (t % 4 == 0) level.playSound(null, p, SoundEvents.MANGROVE_ROOTS_PLACE, SoundSource.HOSTILE, 1.5F, 0.6F);
                boolean blocked = !level.getEntitiesOfClass(LivingEntity.class, new AABB(p)).isEmpty() || !level.getBlockState(p).isAir();
                if (!blocked && st.roots.size() < 240) {
                    level.setBlock(p, Blocks.MANGROVE_ROOTS.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, false), 2);
                    st.roots.add(new long[]{p.asLong(), gt + 20L * 20});
                }
            }
            for (ServerPlayer pl : Arena.fighters(s, here)) {
                Vec3 rel = new Vec3(pl.getX() - c.from.x, 0, pl.getZ() - c.from.z);
                double along = rel.dot(u), across = rel.dot(side);
                if (Math.abs(across) > 1.2 || Math.abs(along - front) > 1.0 || !c.struck.add(pl.getUUID())) continue;
                if (pl.hurt(g.damageSources().mobAttack(g), (float) NbConfig.settings.gardenerRootDamage)) {
                    Vec3 push = side.scale(across >= 0 ? 0.7 : -0.7);
                    if (!Worn.steady(pl)) pl.push(push.x, 0.35, push.z);
                    pl.hurtMarked = true;
                }
            }
        }
    }

    /** His helpers: the drowned dead climbing up out of the water. */
    @Override
    void helpers(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here, int n) {
        Random rng = new Random(level.getGameTime() * 7 + 1);
        int made = 0;
        for (int tries = 0; tries < 40 && made < n; tries++) {
            int u = 4 + rng.nextInt(L - 8), v = rng.nextInt(2 * IN - 1) - IN + 1;
            if (!wet(u, v) || trunk(u, v)) continue;
            Vec3 at = centre(s, u, v, s.deck + 1);
            boolean near = false;
            for (ServerPlayer p : here) if (p.position().distanceToSqr(at) < 9) near = true;
            if (near || !level.getBlockState(BlockPos.containing(at)).isAir()) continue;
            level.sendParticles(ParticleTypes.SPLASH, at.x, at.y, at.z, 30, 0.6, 0.2, 0.6, 0.2);
            level.sendParticles(ParticleTypes.BUBBLE_POP, at.x, at.y, at.z, 12, 0.5, 0.1, 0.5, 0.05);
            level.playSound(null, BlockPos.containing(at), SoundEvents.DROWNED_AMBIENT_WATER, SoundSource.HOSTILE, 1.5F, 0.7F);
            Arena.helper(level, s, at, here);
            made++;
        }
    }

    /** A valve lever turned, or someone's roots torn away. */
    @Override
    boolean use(ServerLevel level, Structure s, Fight f, ServerPlayer p, BlockPos pos) {
        State st = (State) f.st;
        if (st == null) return false;
        Gardener g = Arena.bossOf(level, f) instanceof Gardener gg ? gg : null;
        if (level.getBlockState(pos).is(Blocks.MANGROVE_ROOTS)) return g != null && g.free(p, pos);
        int i = -1;
        for (int k = 0; k < 3; k++) if (lever(s, k).equals(pos)) i = k;
        if (i < 0) return level.getBlockState(pos).is(Blocks.LEVER);
        if (st.running[i] > 0) {
            p.displayClientMessage(Component.literal("This one is running. Turn the others!").withStyle(ChatFormatting.GRAY), true);
            return true;
        }
        long gt = level.getGameTime();
        st.running[i] = gt + NbConfig.settings.gardenerValveSeconds * 20L;
        valve(level, s, i, true);
        level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 1.0F, 0.6F);
        level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 2.0F, 0.7F);
        Vec3 c = centre(s, SPRINKLERS[i][0], SPRINKLERS[i][1], s.deck + 1);
        if (g != null) g.wash(c.x, c.z, SPRAY_R);
        int n = 0;
        for (long r : st.running) if (r > 0) n++;
        List<ServerPlayer> here = Arena.here(level, s);
        if (n < 3) {
            for (ServerPlayer q : here) q.displayClientMessage(Component.literal(p.getGameProfile().getName() + " turned on a valve: " + n + " of 3 running.").withStyle(ChatFormatting.GOLD), true);
            return true;
        }
        if (st.soaked) return true;
        // All three at once: the whole hall is raining, and he is soaked.
        st.soaked = true;
        level.playSound(null, at(s, L / 2, 0, s.deck + 2), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.BLOCKS, 3.0F, 0.6F);
        if (g != null) {
            for (int k = 0; k < 3; k++) {
                Vec3 w = centre(s, SPRINKLERS[k][0], SPRINKLERS[k][1], s.deck + 1);
                g.wash(w.x, w.z, SPRAY_R);
            }
            g.soak(NbConfig.settings.gardenerSoakSeconds * 20);
        }
        for (ServerPlayer q : here) {
            q.displayClientMessage(Component.literal("All three valves run! The spores wash away and he is soaked: hit him now!").withStyle(ChatFormatting.GOLD), true);
        }
        return true;
    }
}
