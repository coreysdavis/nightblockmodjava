package dev.nightblock;

import dev.nightblock.Arena.Fight;
import dev.nightblock.GameState.Structure;
import dev.nightblock.Guardians.Guardian;
import dev.nightblock.Guardians.Sexton;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static dev.nightblock.Arena.at;
import static dev.nightblock.Arena.centre;
import static dev.nightblock.Arena.pick;
import static dev.nightblock.Arena.set;

/**
 * The Sunken Nave (0.141.0), the Hollow Chapel's arena: past the porch's mist, a buried cathedral nave, dim and huge.
 * Rows of tall pillars (two broken off), a few pews by the door, open coffins standing in niches along the walls,
 * barred windows high up with the realm's red dusk behind them, a smashed altar on a dais at the far end under a
 * round window, and over the middle of it all a giant bronze bell, hanging on rotten chains. Old graves are set in
 * the floor. The Sexton (Guardians) waits before the altar.
 *
 * The job: four candle stands along the walls. Lighting all four (right-click each) drives back his risen dead: they
 * crumble, he cowers from the light for a few seconds (hits count for more), and he can raise no more until the
 * candles gutter out. At half health he cuts the bell down: its shadow spreads on the floor for three seconds, then
 * it crashes down and stays there as a great piece of cover, the candles go out, and the lamps die, so the nave is
 * dark but for the candles you light again.
 */
final class SunkenNave extends Arena.Kind {
    static final String ID = "sunken_nave";
    static final SunkenNave KIND = new SunkenNave();

    private SunkenNave() {}

    /** The nave's floor runs along u from 0 to L - 1; its walls are at |v| = WALL, the niches go one deeper. Its ceiling's height over the floor. */
    private static final int L = 36, WALL = 10, IN = WALL - 1, CEIL = 17;
    private static final int BELL_U = 18, BELL_BOTTOM = 9, BELL_DROP = 8;
    private static final int HOME_U = L - 9, DAIS_U = L - 6;
    private static final int[] PILLAR_U = {4, 10, 16, 22, 28};
    /** The candle stands, {u, v}, against the walls. */
    private static final int[][] CANDLES = {{9, -IN}, {9, IN}, {27, -IN}, {27, IN}};
    /** The graves in the floor, {u, v} of the head stone (the foot stone is at u + 1). */
    private static final int[][] GRAVES = {{6, -8}, {12, 8}, {12, -8}, {24, 8}, {24, -8}, {30, -8}, {30, 8}, {11, 2}, {25, -2}, {29, 2}};
    private static final int[] NICHE_U = {7, 13, 19, 25, 31};

    private static final Block[] FLOOR = {Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES,
            Blocks.DEEPSLATE_BRICKS, Blocks.POLISHED_DEEPSLATE};
    private static final DustParticleOptions SHADOW = new DustParticleOptions(new Vector3f(0.02F, 0.01F, 0.03F), 2.4F);

    /** One fight's state: the candles, the bell and the dark. */
    private static final class State {
        final boolean[] lit = new boolean[4];
        /** While the light holds (all four candles lit), until this tick; 0 for not. */
        long lightUntil;
        long sparkleAt;
        /** The bell: 0 hanging, 1 its shadow spreading, 2 falling, 3 down. */
        int bell;
        long bellAt;
        int bellY;
    }

    @Override
    String id() {
        return ID;
    }

    @Override
    String title() {
        return "The Sunken Nave";
    }

    @Override
    String subtitle() {
        return "Sexton of the Sunken Nave";
    }

    @Override
    String defaultName() {
        return "The Sexton";
    }

    @Override
    String music() {
        return "guardian_sexton";
    }

    @Override
    EntityType<? extends Guardian> boss() {
        return Guardians.SEXTON.get();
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
        return "waits by his altar";
    }

    @Override
    String guardHint() {
        return "light all four candles";
    }

    @Override
    String hint() {
        return "A stair winds down into the dark. Far below, a great bell sways on its chains...";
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

    // ---------------------------------------------------------------- building

    @Override
    void build(ServerLevel realm, Structure s) {
        Random rng = new Random(s.center.asLong() * 31 + 17);
        int d = s.deck;
        // The shell: floor, walls with niches and windows, the front wall over the porch, the back wall with its round window, the ceiling.
        for (int u = -1; u <= L; u++) for (int v = -WALL - 1; v <= WALL + 1; v++) {
            int av = Math.abs(v);
            set(realm, at(s, u, v, d - 1), pick(Arena.DARK, rng));
            if (u >= 0 && u < L && av <= IN) continue;   // inside: mend's
            boolean front = u == -1, back = u == L;
            for (int y = d; y <= d + CEIL; y++) {
                if (front && av <= Arena.PORCH_HALF && y <= d + 7) continue;   // the porch is there
                BlockPos p = at(s, u, v, y);
                Block b = pick(Arena.DARK, rng);
                if (av == WALL + 1 || back || front) {
                    set(realm, p, b);
                    continue;
                }
                // The side walls (|v| = WALL): a niche between each pair of pillars, a window over it.
                int niche = nicheAt(u);
                if (niche >= 0 && y >= d + 1 && y <= d + 3) continue;   // the niche itself, filled in below
                if (niche >= 0 && y >= d + 10 && y <= d + 13) {
                    set(realm, p, y == d + 10 || y == d + 13 ? Blocks.IRON_BARS : Blocks.RED_STAINED_GLASS_PANE);
                    continue;
                }
                set(realm, p, y == d + 4 && niche >= 0 ? Blocks.CHISELED_DEEPSLATE : b);
            }
        }
        // The niches: an open coffin standing in each, its lid gone, cobwebs and a skull.
        for (int u : NICHE_U) for (int side : new int[]{-1, 1}) {
            for (int y = d + 1; y <= d + 3; y++) {
                set(realm, at(s, u, side * (WALL + 1), y), y == d + 3 ? Blocks.DARK_OAK_SLAB.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP)
                        : Blocks.DARK_OAK_PLANKS.defaultBlockState());
                set(realm, at(s, u, side * WALL, y), Blocks.AIR);
            }
            set(realm, at(s, u, side * (WALL + 1), d + 3), Blocks.DARK_OAK_PLANKS);
            set(realm, at(s, u, side * WALL, d), Blocks.DARK_OAK_PLANKS);
            set(realm, at(s, u, side * WALL, d + 3), Blocks.COBWEB);
            if (rng.nextInt(3) > 0) set(realm, at(s, u, side * WALL, d + 1), Blocks.SKELETON_SKULL.defaultBlockState()
                    .setValue(SkullBlock.ROTATION, rng.nextInt(16)));
        }
        // The round window behind the altar: red glass in an iron frame.
        int cy = d + 11;
        for (int v = -5; v <= 5; v++) for (int y = cy - 5; y <= cy + 5; y++) {
            double r = Math.sqrt(v * v + (y - cy) * (y - cy));
            BlockPos p = at(s, L, v, y);
            if (r <= 2.2) set(realm, p, Blocks.BLACK_STAINED_GLASS_PANE);
            else if (r <= 4.0) set(realm, p, (v == 0 || y == cy || Math.abs(v) == Math.abs(y - cy)) ? Blocks.IRON_BARS : Blocks.RED_STAINED_GLASS_PANE);
            else if (r <= 4.9) set(realm, p, Blocks.POLISHED_DEEPSLATE);
        }
        // The ceiling.
        for (int u = -1; u <= L; u++) for (int v = -WALL; v <= WALL; v++) set(realm, at(s, u, v, d + CEIL), Blocks.DEEPSLATE_TILES);
        mend(realm, s);
        for (int u = -1; u <= L; u++) for (int v = -WALL - 1; v <= WALL + 1; v++) for (int y = d + 1; y <= d + CEIL; y++) {
            if (Math.abs(v) >= WALL || u == L || u == -1) Arena.fit(realm, at(s, u, v, y));
        }
    }

    private static int nicheAt(int u) {
        for (int i = 0; i < NICHE_U.length; i++) if (NICHE_U[i] == u) return i;
        return -1;
    }

    /**
     * Everything inside the walls, always built the same for a structure: so after a fight it puts the bell back up,
     * clears its wreck away and lights the lamps again.
     */
    @Override
    void mend(ServerLevel level, Structure s) {
        Random rng = new Random(s.center.asLong() * 23 + 5);
        int d = s.deck;
        for (int u = 0; u < L; u++) for (int v = -IN; v <= IN; v++) {
            set(level, at(s, u, v, d), Math.abs(v) <= 1 && u < DAIS_U ? (u % 3 == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_TILES) : pick(FLOOR, rng));
            for (int y = d + 1; y < d + CEIL; y++) {
                BlockPos p = at(s, u, v, y);
                if (!level.getBlockState(p).is(Blocks.CHEST)) set(level, p, Blocks.AIR);   // the prize chest stays
            }
        }
        // A worn black funeral runner down the middle to the dais, with holes in it (dark, so the guardian's warnings show on it).
        for (int u = 0; u < DAIS_U; u++) for (int v = -1; v <= 1; v++) {
            if (rng.nextInt(6) == 0) continue;
            set(level, at(s, u, v, d + 1), Math.abs(v) == 1 && rng.nextInt(3) == 0 ? Blocks.GRAY_CARPET : Blocks.BLACK_CARPET);
        }
        // The pillars: two rows of square columns up to the vault, with an arcade between them; two are broken off.
        for (int pu : PILLAR_U) for (int side : new int[]{-1, 1}) {
            boolean broken = (pu == 10 && side < 0) || (pu == 28 && side > 0);
            int top = broken ? d + 7 + rng.nextInt(3) : d + CEIL - 1;
            for (int du = 0; du <= 1; du++) for (int dv = 5; dv <= 6; dv++) for (int y = d + 1; y <= top; y++) {
                Block b = y == d + 1 ? Blocks.POLISHED_BLACKSTONE_BRICKS : y == d + 12 ? Blocks.CHISELED_DEEPSLATE : Blocks.POLISHED_DEEPSLATE;
                if (broken && y == top && rng.nextBoolean()) b = Blocks.COBBLED_DEEPSLATE_SLAB;
                set(level, at(s, pu + du, side * dv, y), b);
            }
            if (broken) {
                // Its fallen top, lying in the aisle.
                for (int k = 0; k < 4; k++) set(level, at(s, pu - 1 + rng.nextInt(4), side * (7 + rng.nextInt(2)), d + 1),
                        rng.nextBoolean() ? Blocks.COBBLED_DEEPSLATE_SLAB : Blocks.POLISHED_DEEPSLATE);
            }
            // Ribs across the vault from each pillar, and the arcade along the rows.
            if (!broken) for (int v = -IN; v <= IN; v++) set(level, at(s, pu, v, d + CEIL - 1), Blocks.POLISHED_DEEPSLATE);
        }
        for (int side : new int[]{-1, 1}) for (int u = PILLAR_U[0]; u <= PILLAR_U[PILLAR_U.length - 1] + 1; u++) for (int dv = 5; dv <= 6; dv++) {
            for (int y = d + 14; y < d + CEIL; y++) {
                BlockPos p = at(s, u, side * dv, y);
                if (level.getBlockState(p).isAir()) set(level, p, y == d + 14 ? Blocks.DEEPSLATE_BRICK_SLAB.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP)
                        : Blocks.DEEPSLATE_BRICKS.defaultBlockState());
            }
        }
        // A few rows of pews by the door, facing the altar, one fallen over.
        for (int u = 2; u <= 6; u += 2) for (int side : new int[]{-1, 1}) for (int v = 2; v <= 4; v++) {
            if (u == 4 && side > 0 && v == 4) continue;
            set(level, at(s, u, side * v, d + 1), Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Arena.along().getOpposite()));
        }
        set(level, at(s, 5, 4, d + 1), Blocks.DARK_OAK_SLAB);
        // The dais and its smashed altar, candles knocked over.
        for (int u = DAIS_U; u < L; u++) for (int v = -6; v <= 6; v++) {
            boolean edge = u == DAIS_U;
            set(level, at(s, u, v, d + 1), edge ? Blocks.POLISHED_DEEPSLATE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Arena.along())
                    : Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        }
        for (int v = -2; v <= 2; v++) {
            set(level, at(s, L - 3, v, d + 2), v == 1 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICKS);
            if (v != 2 && v != 0) set(level, at(s, L - 3, v, d + 3), Blocks.POLISHED_BLACKSTONE_SLAB);
        }
        set(level, at(s, L - 5, 3, d + 2), Blocks.POLISHED_BLACKSTONE_SLAB);
        set(level, at(s, L - 4, -3, d + 2), Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 2));
        set(level, at(s, L - 3, -2, d + 3), Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3));
        // The graves in the floor: a carved head stone and a plain foot stone, some cracked.
        for (int[] g : GRAVES) {
            set(level, at(s, g[0], g[1], d), Blocks.CHISELED_POLISHED_BLACKSTONE);
            set(level, at(s, g[0] + 1, g[1], d), rng.nextInt(3) == 0 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : Blocks.POLISHED_BLACKSTONE);
            set(level, at(s, g[0], g[1], d + 1), Blocks.AIR);
            set(level, at(s, g[0] + 1, g[1], d + 1), Blocks.AIR);
        }
        // The candle stands, unlit.
        for (int[] c : CANDLES) {
            set(level, at(s, c[0], c[1], d + 1), Blocks.POLISHED_BLACKSTONE);
            set(level, at(s, c[0], c[1], d + 2), Blocks.POLISHED_BLACKSTONE_WALL);
            set(level, at(s, c[0], c[1], d + 3), candle(false));
        }
        hangBell(level, s);
        lamps(level, s, true);
        for (int u = 0; u < L; u++) for (int v = -IN; v <= IN; v++) for (int y = d + 1; y <= d + 3; y++) Arena.fit(level, at(s, u, v, y));
    }

    private static BlockState candle(boolean lit) {
        return Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 4).setValue(CandleBlock.LIT, lit);
    }

    /** The lamps: soul lanterns on long chains, and a little hidden light, bright enough to fight by; or, after the bell falls, only a glimmer. */
    private static void lamps(ServerLevel level, Structure s, boolean on) {
        int d = s.deck;
        for (int u : new int[]{7, 13, 23, 29}) for (int v : new int[]{-3, 3}) {
            for (int y = d + 10; y < d + CEIL - 1; y++) set(level, at(s, u, v, y), on ? Blocks.CHAIN : Blocks.AIR);
            if (!on && level.getBlockState(at(s, u, v, d + 9)).is(Blocks.SOUL_LANTERN)) {
                Vec3 c = centre(s, u, v, d + 9);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y + 0.4, c.z, 6, 0.15, 0.2, 0.15, 0.01);
            }
            set(level, at(s, u, v, d + 9), on ? Arena.hanging(Blocks.SOUL_LANTERN) : Blocks.AIR.defaultBlockState());
        }
        for (int u = 2; u < L; u += 6) for (int v : new int[]{-8, 0, 8}) {
            BlockPos p = at(s, u, v, d + 3);
            BlockState st = level.getBlockState(p);
            if (st.isAir() || st.is(Blocks.LIGHT)) set(level, p, Arena.light(on ? 10 : 3));
        }
    }

    /** The bell's blocks, bottom up, as {du, dv, dy}, with what each is made of. */
    private static List<int[]> bellShape() {
        List<int[]> out = new ArrayList<>();
        // A flared lip, a narrower waist, round shoulders and a crown on top.
        int[] radius = {3, 2, 2, 2, 2, 1, 0};
        for (int dy = 0; dy < radius.length; dy++) {
            int r = radius[dy];
            for (int du = -r; du <= r; du++) for (int dv = -r; dv <= r; dv++) {
                if (Math.abs(du) + Math.abs(dv) > r + (r >= 1 ? 1 : 0)) continue;
                out.add(new int[]{du, dv, dy});
            }
        }
        return out;
    }

    private static Block bellBlock(int dy, int du, int dv) {
        // Old bronze, dark and streaked green, with a band of verdigris round its waist.
        return switch (dy) {
            case 0 -> Blocks.WAXED_EXPOSED_CUT_COPPER;
            case 2 -> Blocks.WAXED_OXIDIZED_CUT_COPPER;
            case 6 -> Blocks.POLISHED_BLACKSTONE;
            default -> (du * 3 + dv * 5 + dy) % 4 == 0 ? Blocks.WAXED_OXIDIZED_COPPER : Blocks.WAXED_WEATHERED_COPPER;
        };
    }

    private static final List<int[]> BELL = bellShape();

    private static void hangBell(ServerLevel level, Structure s) {
        int d = s.deck;
        placeBell(level, s, d + BELL_BOTTOM);
        // The chains it hangs from: the crown's, and four rotten ones from its shoulders.
        int top = d + BELL_BOTTOM + 6;
        for (int y = top + 1; y < d + CEIL; y++) set(level, at(s, BELL_U, 0, y), Blocks.CHAIN);
        for (int[] r : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) for (int y = top; y < d + CEIL; y++) {
            set(level, at(s, BELL_U + r[0], r[1], y), Blocks.CHAIN);
        }
    }

    private static void placeBell(ServerLevel level, Structure s, int bottom) {
        for (int[] b : BELL) set(level, at(s, BELL_U + b[0], b[1], bottom + b[2]), bellBlock(b[2], b[0], b[1]));
    }

    private static void clearBell(ServerLevel level, Structure s, int bottom) {
        for (int[] b : BELL) set(level, at(s, BELL_U + b[0], b[1], bottom + b[2]), Blocks.AIR);
    }

    // ---------------------------------------------------------------- the fight

    @Override
    void start(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here, String name) {
        Notices.all(level, Notices.card(Items.CANDLE, ChatFormatting.GOLD, name + " wakes",
                "Light all four candle stands: his dead crumble!",
                name + " wakes in the Sunken Nave. Right-click the four candle stands along the walls: when all four burn, his risen dead crumble, "
                        + "he cowers from the light (hits count for more), and he cannot raise more until they gutter out. "
                        + "If everyone inside goes down, the team falls back and he waits by his altar, whole again.").logOnly().type(Notices.GUARDIAN));
        for (ServerPlayer p : here) if (!p.isSpectator()) Notices.to(p, Notices.card(Items.CANDLE, ChatFormatting.GOLD, "Light the four candles",
                "Right-click each candle stand by the walls!", "").type(Notices.GUARDIAN));
    }

    @Override
    void phaseTwo(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here) {
        State st = (State) f.st;
        // He goes back to his altar in a swirl of grave dust, and cuts the bell down from there.
        level.sendParticles(ParticleTypes.LARGE_SMOKE, boss.getX(), boss.getY() + 1.5, boss.getZ(), 30, 0.5, 1.0, 0.5, 0.02);
        Vec3 h = home(s);
        boss.teleportTo(h.x, h.y, h.z);
        boss.setYRot(Arena.yawAlong(s) + 180F);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, h.x, h.y + 1.5, h.z, 30, 0.5, 1.0, 0.5, 0.02);
        st.bell = 1;
        st.bellAt = level.getGameTime();
        level.playSound(null, at(s, BELL_U, 0, s.deck + CEIL - 2), SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 3.0F, 0.5F);
        for (ServerPlayer p : here) if (!p.isSpectator()) {
            Game.title(p, Component.empty(), Component.literal("The great bell is coming down! Get out from under it!").withStyle(ChatFormatting.RED));
        }
    }

    @Override
    void tick(ServerLevel level, GameState gs, Structure s, Fight f, Guardian boss, List<ServerPlayer> here) {
        State st = (State) f.st;
        long gt = level.getGameTime();
        int d = s.deck;
        bell(level, s, f, st, gt, here);
        // The light runs out: the candles gutter, all at once.
        if (st.lightUntil > 0 && gt >= st.lightUntil) {
            snuff(level, s, st);
            for (ServerPlayer p : here) p.displayClientMessage(Component.literal("The candles gutter out. Light them again!").withStyle(ChatFormatting.GRAY), true);
        }
        // Unlit candles twinkle now and then, so nobody forgets them.
        if (gt >= st.sparkleAt) {
            st.sparkleAt = gt + 30;
            for (int i = 0; i < 4; i++) if (!st.lit[i]) {
                Vec3 c = centre(s, CANDLES[i][0], CANDLES[i][1], d + 3);
                level.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 0.6, c.z, 2, 0.15, 0.15, 0.15, 0.01);
            }
        }
        // The light holds: his dead cannot stand in it.
        if (st.lightUntil > 0 && gt % 10 == 0) {
            for (Mob m : level.getEntitiesOfClass(Mob.class, Arena.box(s), m -> m.isAlive() && m.getTags().contains(Arena.HELPER))) crumble(level, m);
        }
    }

    /** The bell coming down: its shadow on the floor, growing darker; then the drop, a block a tick; then the crash, and the dark. */
    private static void bell(ServerLevel level, Structure s, Fight f, State st, long gt, List<ServerPlayer> here) {
        int d = s.deck;
        if (st.bell == 1) {
            long t = gt - st.bellAt;
            if (t % 3 == 0) {
                Vec3 c = centre(s, BELL_U, 0, d + 1);
                Guardians.Guardian.ring(level, c, 3.8, t > 40);
                level.sendParticles(SHADOW, c.x, c.y + 0.1, c.z, 10 + (int) t / 2, 1.6, 0.0, 1.6, 0);
                if (t % 12 == 0) level.playSound(null, at(s, BELL_U, 0, d + CEIL - 2), SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 3.0F, 0.4F);
            }
            if (t >= 60) {
                st.bell = 2;
                st.bellY = d + BELL_BOTTOM;
                for (int y = st.bellY + 6; y < d + CEIL; y++) for (int[] r : new int[][]{{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    BlockPos p = at(s, BELL_U + r[0], r[1], y);
                    if (level.getBlockState(p).is(Blocks.CHAIN)) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CHAIN.defaultBlockState()), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 4, 0.2, 0.2, 0.2, 0);
                    }
                }
                level.playSound(null, at(s, BELL_U, 0, d + CEIL - 2), SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 3.0F, 0.6F);
            }
            return;
        }
        if (st.bell != 2) return;
        clearBell(level, s, st.bellY);
        st.bellY = Math.max(d + 1, st.bellY - 1);
        placeBell(level, s, st.bellY);
        if (st.bellY > d + 1) return;
        // Down. Anyone under it is struck and thrown clear; the dead under it are gone.
        st.bell = 3;
        Vec3 c = centre(s, BELL_U, 0, d + 1);
        level.playSound(null, BlockPos.containing(c), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 4.0F, 0.3F);
        level.playSound(null, BlockPos.containing(c), SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 3.0F, 0.4F);
        level.playSound(null, BlockPos.containing(c), SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 2.0F, 0.5F);
        level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + 0.5, c.z, 6, 2.5, 0.3, 2.5, 0);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE_TILES.defaultBlockState()), c.x, c.y + 0.3, c.z, 80, 3.5, 0.2, 3.5, 0.1);
        for (ServerPlayer p : here) {
            Vec3 off = new Vec3(p.getX() - c.x, 0, p.getZ() - c.z);
            if (off.length() > 4.2 || p.getY() > d + 8 || p.isSpectator()) continue;
            Vec3 out = off.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : off.normalize();
            p.hurt(level.damageSources().fallingBlock(null), (float) NbConfig.settings.sextonBellDamage);
            Vec3 to = c.add(out.scale(5.0));
            p.teleportTo(to.x, d + 1, to.z);
            p.setDeltaMovement(out.x * 0.4, 0.3, out.z * 0.4);
            p.hurtMarked = true;
        }
        for (Mob m : level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(c.add(-4, -1, -4), c.add(4, 8, 4)),
                m -> m.getTags().contains(Arena.HELPER))) crumble(level, m);
        // The lamps go out, and the candles with them.
        lamps(level, s, false);
        snuff(level, s, st);
        level.playSound(null, BlockPos.containing(c), SoundEvents.SOUL_ESCAPE, SoundSource.AMBIENT, 3.0F, 0.5F);
        for (ServerPlayer p : here) if (!p.isSpectator()) {
            Game.title(p, Component.empty(), Component.literal("The lamps are out! Light the candles again!").withStyle(ChatFormatting.GOLD));
        }
    }

    private static void snuff(ServerLevel level, Structure s, State st) {
        st.lightUntil = 0;
        for (int i = 0; i < 4; i++) {
            BlockPos p = at(s, CANDLES[i][0], CANDLES[i][1], s.deck + 3);
            if (st.lit[i]) level.sendParticles(ParticleTypes.SMOKE, p.getX() + 0.5, p.getY() + 0.6, p.getZ() + 0.5, 6, 0.1, 0.1, 0.1, 0.01);
            st.lit[i] = false;
            set(level, p, candle(false));
        }
        level.playSound(null, at(s, L / 2, 0, s.deck + 2), SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 2.0F, 0.6F);
    }

    private static void crumble(ServerLevel level, Mob m) {
        level.sendParticles(ParticleTypes.SOUL, m.getX(), m.getY() + 1, m.getZ(), 8, 0.3, 0.6, 0.3, 0.02);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()), m.getX(), m.getY() + 1, m.getZ(), 16, 0.3, 0.6, 0.3, 0.1);
        level.playSound(null, m.blockPosition(), SoundEvents.SKELETON_DEATH, SoundSource.HOSTILE, 1.0F, 0.7F);
        m.discard();
    }

    /** His helpers: the dead he raises from the graves in the floor, if the candles' light does not hold them down. */
    @Override
    void helpers(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here, int n) {
        State st = (State) f.st;
        if (st.lightUntil > 0) return;
        List<int[]> graves = new ArrayList<>(List.of(GRAVES));
        java.util.Collections.shuffle(graves, new Random(level.getGameTime()));
        List<Vec3> at = new ArrayList<>();
        for (int[] g : graves) {
            if (at.size() >= n) break;
            if (st.bell == 3 && Math.abs(g[0] - BELL_U) <= 4 && Math.abs(g[1]) <= 4) continue;   // under the bell now
            at.add(centre(s, g[0], g[1], s.deck + 1).add(Arena.along().getStepX() * 0.5, 0, Arena.along().getStepZ() * 0.5));
        }
        if (boss instanceof Sexton sx) sx.raise(at);
        else Arena.risen(boss, at);
    }

    /** A candle stand lit: when all four burn, the light drives his dead back. */
    @Override
    boolean use(ServerLevel level, Structure s, Fight f, ServerPlayer p, BlockPos pos) {
        State st = (State) f.st;
        if (st == null) return false;
        int i = -1;
        for (int k = 0; k < 4; k++) if (at(s, CANDLES[k][0], CANDLES[k][1], s.deck + 3).equals(pos)) i = k;
        if (i < 0) return level.getBlockState(pos).getBlock() instanceof CandleBlock;   // the altar's own: nothing, and no lighting or snuffing them
        if (st.lit[i]) {
            p.displayClientMessage(Component.literal("This one is burning. Light the others!").withStyle(ChatFormatting.GRAY), true);
            return true;
        }
        st.lit[i] = true;
        set(level, pos, candle(true));
        level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 6, 0.15, 0.1, 0.15, 0.01);
        int n = 0;
        for (boolean b : st.lit) if (b) n++;
        List<ServerPlayer> here = Arena.here(level, s);
        if (n < 4) {
            for (ServerPlayer q : here) q.displayClientMessage(Component.literal(p.getGameProfile().getName() + " lit a candle: " + n + " of 4.").withStyle(ChatFormatting.GOLD), true);
            return true;
        }
        // All four: the light holds for a while.
        st.lightUntil = level.getGameTime() + NbConfig.settings.sextonCandleSeconds * 20L;
        level.playSound(null, at(s, L / 2, 0, s.deck + 2), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 3.0F, 0.7F);
        for (int k = 0; k < 4; k++) {
            Vec3 c = centre(s, CANDLES[k][0], CANDLES[k][1], s.deck + 3);
            level.sendParticles(ParticleTypes.FLAME, c.x, c.y + 0.6, c.z, 20, 0.3, 0.4, 0.3, 0.03);
        }
        for (Mob m : level.getEntitiesOfClass(Mob.class, Arena.box(s), m -> m.isAlive() && m.getTags().contains(Arena.HELPER))) crumble(level, m);
        if (Arena.bossOf(level, f) instanceof Sexton sx) sx.cower(NbConfig.settings.sextonCowerSeconds * 20);
        for (ServerPlayer q : here) {
            q.displayClientMessage(Component.literal("All four candles burn! His dead crumble and he cowers: hit him now!").withStyle(ChatFormatting.GOLD), true);
        }
        return true;
    }

}
