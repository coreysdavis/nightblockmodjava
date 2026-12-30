package dev.nightblock;

import dev.nightblock.Arena.Fight;
import dev.nightblock.GameState.Structure;
import dev.nightblock.Guardians.Guardian;
import dev.nightblock.Guardians.Tollkeeper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static dev.nightblock.Arena.at;
import static dev.nightblock.Arena.centre;
import static dev.nightblock.Arena.pick;
import static dev.nightblock.Arena.set;

/**
 * The Toll Bridge (0.140.0), the Tollkeep's arena: out of the porch runs a great bridge over nothing, fifteen blocks
 * wide and forty long, to a dark gatehouse at the far end. The Tollkeeper (Guardians) stands at the toll gate halfway
 * along. Ringing a toll bell (one near each end) makes him turn and stamp towards it, and his back is open while he
 * goes. At half health the bridge's edges start to crumble away into the void, and his helpers come out of the far
 * gatehouse.
 */
final class TollBridge extends Arena.Kind {
    static final String ID = "toll_bridge";
    static final TollBridge KIND = new TollBridge();

    private TollBridge() {}

    private static final int LENGTH = 40, FAR_BACK = LENGTH + 6, GATE = 20, HALF = 7;
    private static final int[] BELL_U = {2, LENGTH - 3}, BELL_V = {-5, 5};

    private static final Block[] DECK = {Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS,
            Blocks.MOSSY_STONE_BRICKS, Blocks.ANDESITE};

    /** One fight's state: the bells' rest, and the crumbling edge (stretches still to go, the one cracking now and when it falls). */
    private static final class State {
        final long[] bellReady = new long[2];
        final List<int[]> crumble = new ArrayList<>();
        @Nullable
        int[] cracking;
        long fallsAt, nextCrack;
    }

    @Override
    String id() {
        return ID;
    }

    @Override
    String title() {
        return "The Toll Bridge";
    }

    @Override
    String subtitle() {
        return "Keeper of the Toll Bridge";
    }

    @Override
    String defaultName() {
        return "The Tollkeeper";
    }

    @Override
    String music() {
        return "guardian_tollkeeper";
    }

    @Override
    EntityType<? extends Guardian> boss() {
        return Guardians.TOLLKEEPER.get();
    }

    @Override
    int far() {
        return FAR_BACK;
    }

    @Override
    int half() {
        return HALF;
    }

    @Override
    Vec3 home(Structure s) {
        return centre(s, GATE, 0, s.deck + 1);
    }

    @Override
    String waits() {
        return "waits at his gate";
    }

    @Override
    String guardHint() {
        return "ring a toll bell";
    }

    @Override
    String hint() {
        return "A stair winds down into the dark. Far below, something waits on a bridge over nothing...";
    }

    @Override
    Object state() {
        return new State();
    }

    @Override
    boolean strayed(Structure s, double u, double v, double y) {
        return y < s.deck - 4 || u < 0 || u > LENGTH || Math.abs(v) > HALF + 1;
    }

    @Override
    double[] floor(Structure s, boolean phaseTwo) {
        return new double[]{2, LENGTH - 2, phaseTwo ? HALF - 3 : HALF - 1.5};
    }

    @Override
    void build(ServerLevel realm, Structure s) {
        Random rng = new Random(s.center.asLong() * 31 + 13);
        Arena.porch(realm, s, rng, LENGTH, FAR_BACK, false);
        mend(realm, s);
        for (int u = LENGTH; u <= FAR_BACK; u++) for (int v = -HALF; v <= HALF; v++) for (int y = s.deck + 1; y <= s.deck + 3; y++) Arena.fit(realm, at(s, u, v, y));
    }

    /**
     * The bridge itself, from the porch's mouth to the far gatehouse's: the deck, its low walls with lamp posts, the
     * piers hanging under it, the toll gate halfway, a fallen statue and an overturned cart for cover, and the two
     * toll bells. Always built the same for a structure, so it can be built again after a fight to mend the edges.
     */
    @Override
    void mend(ServerLevel level, Structure s) {
        Random rng = new Random(s.center.asLong() * 17 + 3);
        int d = s.deck;
        for (int u = 0; u < LENGTH; u++) for (int v = -HALF; v <= HALF; v++) {
            int av = Math.abs(v);
            set(level, at(s, u, v, d), v == 0 && u % 2 == 0 ? Blocks.POLISHED_ANDESITE : pick(DECK, rng));
            set(level, at(s, u, v, d - 1), av >= 6 ? Blocks.STONE_BRICKS : pick(DECK, rng));
            if (av >= 5) set(level, at(s, u, v, d - 2), av == 5 ? Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.StairBlock.HALF, net.minecraft.world.level.block.state.properties.Half.TOP)
                    .setValue(net.minecraft.world.level.block.StairBlock.FACING, Arena.sideways(v)) : Blocks.STONE_BRICKS.defaultBlockState());
            for (int y = d + 1; y <= d + 5; y++) {
                BlockPos p = at(s, u, v, y);
                if (!level.getBlockState(p).is(Blocks.CHEST)) set(level, p, Blocks.AIR);   // the prize chest stays
            }
            if (av == HALF) {
                boolean post = u % 5 == 2;
                if (post) {
                    set(level, at(s, u, v, d + 1), Blocks.STONE_BRICKS);
                    set(level, at(s, u, v, d + 2), Blocks.STONE_BRICKS);
                    set(level, at(s, u, v, d + 3), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
                } else if (rng.nextInt(8) != 0) {
                    set(level, at(s, u, v, d + 1), Blocks.STONE_BRICK_WALL);
                }
            }
        }
        // Piers: thick at the deck, narrowing as they hang down into the dark.
        for (int pu : new int[]{9, 19, 29}) for (int u = pu - 1; u <= pu + 1; u++) for (int k = 2; k <= 13; k++) {
            int w = 4 - k / 3;
            if (w < 0) break;
            for (int v = -w; v <= w; v++) set(level, at(s, u, v, d - k), k > 10 ? Blocks.MOSSY_STONE_BRICKS : pick(DECK, rng));
        }
        // The toll gate: a booth either side, roofed, and the old barrier pole broken across the way.
        for (int sideV : new int[]{-1, 1}) {
            for (int u = GATE - 1; u <= GATE + 1; u++) for (int v = 4; v <= 6; v++) {
                boolean corner = (u == GATE - 1 || u == GATE + 1) && (v == 4 || v == 6);
                for (int y = d + 1; y <= d + 4; y++) {
                    if (corner) set(level, at(s, u, v * sideV, y), Blocks.STONE_BRICKS);
                    else if (v == 6 || (y >= d + 3 && u != GATE)) set(level, at(s, u, v * sideV, y), Blocks.SPRUCE_PLANKS);
                }
            }
            for (int u = GATE - 2; u <= GATE + 2; u++) for (int v = 3; v <= HALF; v++) {
                set(level, at(s, u, v * sideV, d + 5), Blocks.DARK_OAK_SLAB);
            }
        }
        for (int v = -3; v <= -1; v++) set(level, at(s, GATE + 2, v, d + 1), Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Arena.AS % 2 == 0 ? Direction.Axis.X : Direction.Axis.Z));
        set(level, at(s, GATE + 3, 2, d + 1), Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Arena.AS % 2 == 0 ? Direction.Axis.Z : Direction.Axis.X));
        // A fallen statue: its plinth, its body lying along the bridge, its head rolled off.
        for (int v = -4; v <= -2; v++) set(level, at(s, 10, v, d + 1), Blocks.STONE_BRICKS);
        for (int u = 11; u <= 13; u++) set(level, at(s, u, -3, d + 1), Blocks.CHISELED_STONE_BRICKS);
        set(level, at(s, 12, -2, d + 1), Blocks.STONE_BRICK_SLAB);
        set(level, at(s, 12, -4, d + 1), Blocks.STONE_BRICK_SLAB);
        set(level, at(s, 15, -2, d + 1), Blocks.POLISHED_ANDESITE);
        // An overturned cart on its side, a wheel off.
        for (int u = 29; u <= 31; u++) for (int y = d + 1; y <= d + 2; y++) set(level, at(s, u, 3, y), Blocks.DARK_OAK_PLANKS);
        set(level, at(s, 29, 4, d + 1), Blocks.DARK_OAK_FENCE);
        set(level, at(s, 31, 4, d + 1), Blocks.DARK_OAK_FENCE);
        set(level, at(s, 33, 1, d + 1), Blocks.DARK_OAK_TRAPDOOR);
        set(level, at(s, 30, 2, d + 1), Blocks.BARREL);
        // The toll bells, one near each end, each under a little frame.
        for (int i = 0; i < 2; i++) {
            int u = BELL_U[i], v = BELL_V[i], out = v > 0 ? 1 : -1;
            for (int du : new int[]{-1, 1}) for (int y = d + 1; y <= d + 3; y++) set(level, at(s, u + du, v + out, y), Blocks.DARK_OAK_FENCE);
            for (int du = -1; du <= 1; du++) set(level, at(s, u + du, v + out, d + 4), Blocks.DARK_OAK_PLANKS);
            set(level, at(s, u, v, d + 4), Blocks.DARK_OAK_PLANKS);
            set(level, at(s, u, v, d + 3), Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING)
                    .setValue(BellBlock.FACING, Arena.sideways(1)));
        }
        for (int u = 0; u < LENGTH; u++) for (int v = -HALF; v <= HALF; v++) for (int y = d + 1; y <= d + 3; y++) Arena.fit(level, at(s, u, v, y));
    }

    // ---------------------------------------------------------------- the fight

    @Override
    void start(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here, String name) {
        Notices.all(level, Notices.card(Items.BELL, ChatFormatting.GOLD, name + " wakes",
                "Ring a toll bell and he turns to it: hit his back!",
                name + " wakes on the Toll Bridge. Right-click a toll bell (one at each end) and he stamps off towards it: while he goes, hits on his back count for more. "
                        + "If everyone inside goes down, the team falls back and he waits at his gate, whole again.").logOnly());
        for (ServerPlayer p : here) if (!p.isSpectator()) Notices.to(p, Notices.card(Items.BELL, ChatFormatting.GOLD, "Ring the toll bells",
                "He turns to a ringing bell: hit his back!", ""));
    }

    @Override
    void phaseTwo(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here) {
        State st = (State) f.st;
        // The stretches of edge that will fall, in a random order: both sides, five blocks at a time, clear of the ends and the bells.
        Random rng = new Random(level.getGameTime());
        for (int side : new int[]{-1, 1}) for (int u = 4; u + 4 < LENGTH - 3; u += 5) {
            if (u <= GATE + 2 && u + 4 >= GATE - 2) continue;
            st.crumble.add(new int[]{side, u});
        }
        java.util.Collections.shuffle(st.crumble, rng);
        st.nextCrack = level.getGameTime() + 60;
        for (ServerPlayer p : here) if (!p.isSpectator()) {
            Game.title(p, Component.empty(), Component.literal("The bridge is breaking up! Keep to the middle.").withStyle(ChatFormatting.RED));
        }
    }

    @Override
    void tick(ServerLevel level, GameState gs, Structure s, Fight f, Guardian boss, List<ServerPlayer> here) {
        if (f.phaseTwo && NbConfig.settings.arenaCrumble) crumble(level, s, (State) f.st, level.getGameTime());
    }

    /** One stretch of edge at a time: cracks and dust for two seconds, then it drops into the void. */
    private static void crumble(ServerLevel level, Structure s, State st, long gt) {
        int d = s.deck;
        if (st.cracking != null) {
            int side = st.cracking[0], u0 = st.cracking[1];
            if (gt % 4 == 0) for (int u = u0; u < u0 + 5; u++) for (int v = HALF - 1; v <= HALF; v++) {
                Vec3 c = centre(s, u, v * side, d + 1);
                level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.STONE_BRICKS.defaultBlockState()),
                        c.x, c.y + 0.1, c.z, 2, 0.4, 0.05, 0.4, 0);
                level.sendParticles(Guardians.warn(), c.x, c.y + 0.05, c.z, 1, 0.3, 0, 0.3, 0);
            }
            if (gt >= st.fallsAt) {
                level.playSound(null, at(s, u0 + 2, HALF * side, d), SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 3.0F, 0.5F);
                for (int u = u0; u < u0 + 5; u++) for (int v = HALF - 1; v <= HALF; v++) for (int y = d - 2; y <= d + 3; y++) {
                    BlockPos p = at(s, u, v * side, y);
                    BlockState bs = level.getBlockState(p);
                    if (bs.isAir() || bs.is(Blocks.LIGHT)) continue;
                    if (y == d || y == d + 1) {
                        FallingBlockEntity fb = FallingBlockEntity.fall(level, p, bs);
                        fb.dropItem = false;
                    } else level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                }
                st.cracking = null;
                st.nextCrack = gt + 20 * 4;
            }
            return;
        }
        if (gt < st.nextCrack || st.crumble.isEmpty()) return;
        st.cracking = st.crumble.remove(0);
        st.fallsAt = gt + 40;
        int side = st.cracking[0], u0 = st.cracking[1];
        for (int u = u0; u < u0 + 5; u++) for (int v = HALF - 1; v <= HALF; v++) {
            level.setBlock(at(s, u, v * side, d), Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), 2);
        }
        level.playSound(null, at(s, u0 + 2, HALF * side, d), SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 2.5F, 0.4F);
    }

    /** His helpers: a few weak husks, from behind his gate at first and from the dark far gatehouse once the bridge breaks. */
    @Override
    void helpers(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here, int n) {
        for (int i = 0; i < n; i++) {
            Vec3 at = f.phaseTwo ? centre(s, LENGTH + 3, -2 + level.random.nextInt(5), s.deck + 1)
                    : centre(s, GATE + 4, level.random.nextBoolean() ? -3 : 3, s.deck + 1);
            Arena.helper(level, s, at, here);
        }
    }

    /** A toll bell rung in a fight: the Tollkeeper turns and stamps towards it. */
    @Override
    boolean use(ServerLevel level, Structure s, Fight f, ServerPlayer p, BlockPos pos) {
        if (!level.getBlockState(pos).is(Blocks.BELL)) return false;
        State st = (State) f.st;
        int i = -1;
        for (int k = 0; k < 2; k++) if (at(s, BELL_U[k], BELL_V[k], s.deck + 3).equals(pos)) i = k;
        if (i < 0 || st == null) return false;
        long gt = level.getGameTime();
        if (gt < st.bellReady[i]) {
            p.displayClientMessage(Component.literal("The bell is still humming. Try the other one!").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        if (!(Arena.bossOf(level, f) instanceof Tollkeeper boss)) return false;
        st.bellReady[i] = gt + NbConfig.settings.arenaBellSeconds * 20L;
        boss.lure(centre(s, BELL_U[i], BELL_V[i] > 0 ? BELL_V[i] - 2 : BELL_V[i] + 2, s.deck + 1));
        level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 3.0F, 0.7F);
        for (ServerPlayer q : Arena.here(level, s)) {
            q.displayClientMessage(Component.literal(p.getGameProfile().getName() + " rang the toll bell! Hit his back!").withStyle(ChatFormatting.GOLD), true);
        }
        return false;   // the bell swings and rings as bells do
    }
}
