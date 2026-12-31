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

import dev.nightblock.NbConfig.Settings;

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
    /** 0.181.0: where the bridge breaks in the last third: two gaps, each two blocks along, right across. */
    private static final int[] GAP = {7, 33};
    /** The toll gate's striped pole, raised across the way at the gate, and its counterweight hanging by the booth. */
    private static final int POLE_V0 = -3, POLE_V1 = 2, WEIGHT_V = 3;
    static final String BEARER = "nb_coin_bearer";

    private static final Block[] DECK = {Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS,
            Blocks.MOSSY_STONE_BRICKS, Blocks.ANDESITE};

    /** One fight's state: the bells' rest, and the crumbling edge (stretches still to go, the one cracking now and when it falls). */
    private static final class State {
        final long[] bellReady = new long[2];
        final List<int[]> crumble = new ArrayList<>();
        @Nullable
        int[] cracking;
        long fallsAt, nextCrack;
        // 0.181.0: the last bell rung (while he guards, the other must follow quickly), the pole (0 up, 1 creaking,
        // 2 down) and when it next changes, when the bridge breaks in two (0: not yet), and the next Coin-Bearer.
        int lastBell = -1;
        long lastBellAt, poleAt, gapsAt, nextBearer;
        int pole;
        boolean gapsOpen;
    }

    // ---------------------------------------------------------------- the stretches (0.181.0)

    /** Which stretch of the broken bridge a place along it is on: 0 by the porch, 1 the middle, 2 by the far gatehouse. */
    static int stretch(double u) {
        return u < GAP[0] + 1 ? 0 : u < GAP[1] + 1 ? 1 : 2;
    }

    private static double[] bounds(int stretch) {
        return switch (stretch) {
            case 0 -> new double[]{1.0, GAP[0] - 0.7};
            case 1 -> new double[]{GAP[0] + 2.7, GAP[1] - 0.7};
            default -> new double[]{GAP[1] + 2.7, LENGTH - 1.0};
        };
    }

    static int stretchOf(net.minecraft.world.entity.Mob boss, Vec3 p) {
        Structure s = Arena.structureOf(boss);
        return s == null ? 1 : stretch(Arena.local(s, p.x, p.z)[0]);
    }

    /** For his charge once the bridge is broken: kept on the stretch he starts on. */
    static Vec3 keepOnStretch(net.minecraft.world.entity.Mob boss, Vec3 from, Vec3 to) {
        Structure s = Arena.structureOf(boss);
        if (s == null) return to;
        double[] b = bounds(stretch(Arena.local(s, from.x, from.z)[0])), l = Arena.local(s, to.x, to.z);
        return Arena.world(s, Math.max(b[0], Math.min(b[1], l[0])), l[1], to.y);
    }

    /** Where his leap towards a place comes down: on that place's stretch, in from the edges. */
    @Nullable
    static Vec3 landing(net.minecraft.world.entity.Mob boss, Vec3 to) {
        Structure s = Arena.structureOf(boss);
        if (s == null) return null;
        double[] l = Arena.local(s, to.x, to.z), b = bounds(stretch(l[0]));
        return Arena.world(s, Math.max(b[0], Math.min(b[1], l[0])), Math.max(-(HALF - 3), Math.min(HALF - 3, l[1])), s.deck + 1);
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
        return "ring both toll bells, quickly";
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
        raisePole(level, s);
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

    /** The striped pole raised across the way at the gate, hung from the booth by a chain with its counterweight. */
    private static void raisePole(ServerLevel level, Structure s) {
        int d = s.deck;
        for (int v = POLE_V0; v <= POLE_V1; v++) {
            set(level, at(s, GATE, v, d + 1), Blocks.AIR);
            set(level, at(s, GATE, v, d + 4), (v & 1) == 0 ? Blocks.WHITE_WOOL : Blocks.RED_WOOL);
        }
        set(level, at(s, GATE, WEIGHT_V, d + 4), Blocks.CHAIN);
        set(level, at(s, GATE, WEIGHT_V, d + 3), Blocks.LODESTONE);
    }

    /** The pole down across the deck (a low wall for a while), the counterweight swung up under the roof. */
    private static void dropPole(ServerLevel level, Structure s) {
        int d = s.deck;
        for (int v = POLE_V0; v <= POLE_V1; v++) {
            set(level, at(s, GATE, v, d + 4), Blocks.AIR);
            set(level, at(s, GATE, v, d + 1), (v & 1) == 0 ? Blocks.WHITE_WOOL : Blocks.RED_WOOL);
        }
        set(level, at(s, GATE, WEIGHT_V, d + 3), Blocks.AIR);
        set(level, at(s, GATE, WEIGHT_V, d + 4), Blocks.LODESTONE);
    }

    private static boolean isPole(Structure s, BlockPos pos) {
        int d = s.deck;
        if (pos.equals(at(s, GATE, WEIGHT_V, d + 3)) || pos.equals(at(s, GATE, WEIGHT_V, d + 4))) return true;
        for (int v = POLE_V0; v <= POLE_V1; v++) if (pos.equals(at(s, GATE, v, d + 4))) return true;
        return false;
    }

    // ---------------------------------------------------------------- the fight

    @Override
    void start(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here, String name) {
        State st = (State) f.st;
        st.nextBearer = level.getGameTime() + 20L * 12;
        boolean guards = Guardian.guards();
        Notices.all(level, Notices.card(Items.BELL, ChatFormatting.GOLD, name + " wakes",
                guards ? "When he guards, ring both toll bells quickly!" : "Ring a toll bell and he turns to it: hit his back!",
                name + " wakes on the Toll Bridge. Shoot or right-click a toll bell (one at each end) and he stamps off towards it: while he goes, hits on his back count for more. "
                        + (guards ? "When he guards, ring both bells, one soon after the other, to break his guard. When he is winded after a charge, shoot the open toll box on his chest. "
                        + "Shoot the counterweight by the gate to drop the striped pole on him. Stop the Coin-Bearers before they reach him: they heal him. " : "")
                        + "If everyone inside goes down, the team falls back and he waits at his gate, whole again.").logOnly().type(Notices.GUARDIAN));
        for (ServerPlayer p : here) if (!p.isSpectator()) Notices.to(p, Notices.card(Items.BELL, ChatFormatting.GOLD, "Ring the toll bells",
                guards ? "Guarded? Ring both bells, quickly!" : "He turns to a ringing bell: hit his back!", "").type(Notices.GUARDIAN));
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

    /** The last third: the bridge cracks right across in two places, then breaks there. */
    @Override
    void phaseThree(ServerLevel level, Structure s, Fight f, Guardian boss, List<ServerPlayer> here) {
        State st = (State) f.st;
        st.gapsAt = level.getGameTime() + 60;
        int d = s.deck;
        for (int g : GAP) for (int u = g; u <= g + 1; u++) for (int v = -HALF; v <= HALF; v++) {
            if (!level.getBlockState(at(s, u, v, d)).isAir()) level.setBlock(at(s, u, v, d), Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), 2);
        }
        level.playSound(null, at(s, GATE, 0, d), SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 4.0F, 0.4F);
        for (ServerPlayer p : here) if (!p.isSpectator()) {
            Game.title(p, Component.empty(), Component.literal("The bridge is breaking in two! Get off the cracks!").withStyle(ChatFormatting.RED));
        }
    }

    @Override
    void tick(ServerLevel level, GameState gs, Structure s, Fight f, Guardian boss, List<ServerPlayer> here) {
        State st = (State) f.st;
        long gt = level.getGameTime();
        if (f.phaseTwo && NbConfig.settings.arenaCrumble) crumble(level, s, st, gt);
        if (!Guardian.guards()) return;
        gaps(level, s, st, gt, boss);
        pole(level, s, st, gt, boss, here);
        bearers(level, s, st, gt, boss, here);
    }

    private static void gaps(ServerLevel level, Structure s, State st, long gt, Guardian boss) {
        if (st.gapsAt <= 0 || st.gapsOpen) return;
        int d = s.deck;
        if (gt < st.gapsAt) {
            if (gt % 4 == 0) for (int g : GAP) for (int u = g; u <= g + 1; u++) for (int v = -HALF; v <= HALF; v += 2) {
                Vec3 c = centre(s, u, v, d + 1);
                level.sendParticles(Guardians.warn(), c.x, c.y + 0.05, c.z, 1, 0.4, 0, 0.4, 0);
                level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.STONE_BRICKS.defaultBlockState()),
                        c.x, c.y + 0.1, c.z, 1, 0.4, 0.05, 0.4, 0);
            }
            return;
        }
        st.gapsOpen = true;
        for (int g : GAP) {
            level.playSound(null, at(s, g, 0, d), SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 3.0F, 0.5F);
            for (int u = g; u <= g + 1; u++) for (int v = -HALF; v <= HALF; v++) for (int y = d - 3; y <= d + 5; y++) {
                BlockPos p = at(s, u, v, y);
                BlockState bs = level.getBlockState(p);
                if (bs.isAir() || bs.is(Blocks.CHEST)) continue;
                if (y == d && (v & 1) == 0) {
                    FallingBlockEntity fb = FallingBlockEntity.fall(level, p, bs);
                    fb.dropItem = false;
                } else level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
            }
        }
        if (boss instanceof Tollkeeper t) t.split = true;
    }

    /** The pole: shot down, it creaks a moment (its lane marked), then crashes across the deck; raised again later. */
    private static void pole(ServerLevel level, Structure s, State st, long gt, Guardian boss, List<ServerPlayer> here) {
        Settings set = NbConfig.settings;
        int d = s.deck;
        if (st.pole == 1) {
            if (gt % 3 == 0) Guardian.lane(level, centre(s, GATE, POLE_V0 - 1, d + 1), centre(s, GATE, POLE_V1 + 1, d + 1), 0.9, gt + 6 >= st.poleAt);
            if (gt < st.poleAt) return;
            dropPole(level, s);
            st.pole = 2;
            st.poleAt = gt + set.tollPoleRearmSeconds * 20L;
            Vec3 mid = centre(s, GATE, 0, d + 1);
            level.playSound(null, BlockPos.containing(mid), SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 3.0F, 0.4F);
            level.playSound(null, BlockPos.containing(mid), SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 3.0F, 0.5F);
            level.sendParticles(ParticleTypes.EXPLOSION, mid.x, mid.y + 0.5, mid.z, 3, 0.2, 0.1, 2.5, 0);
            for (ServerPlayer p : Arena.fighters(s, here)) {
                double[] l = Arena.local(s, p.getX(), p.getZ());
                if (Math.abs(l[0] - GATE) <= 1.0 && l[1] >= POLE_V0 - 0.6 && l[1] <= POLE_V1 + 0.6) {
                    p.hurt(level.damageSources().fallingBlock(null), (float) set.tollPoleDamage);
                }
            }
            double[] b = Arena.local(s, boss.getX(), boss.getZ());
            if (boss instanceof Tollkeeper t && Math.abs(b[0] - GATE) <= 1.8 && b[1] >= POLE_V0 - 1.2 && b[1] <= POLE_V1 + 1.2) {
                t.poleHit(set.tollPoleShare, set.tollPoleStagger * 20);
                for (ServerPlayer p : here) p.displayClientMessage(Component.literal("The toll pole came down on him!").withStyle(ChatFormatting.GOLD), true);
            }
        } else if (st.pole == 2 && gt >= st.poleAt) {
            raisePole(level, s);
            st.pole = 0;
            level.playSound(null, at(s, GATE, WEIGHT_V, d + 3), SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 2.0F, 0.6F);
        } else if (st.pole == 0 && gt % 20 == 0) {
            // A glint on the counterweight now and then, so it reads as something to shoot.
            Vec3 w = centre(s, GATE, WEIGHT_V, d + 3);
            level.sendParticles(ParticleTypes.WAX_ON, w.x, w.y + 0.5, w.z, 2, 0.3, 0.3, 0.3, 0);
        }
    }

    @Override
    void shot(ServerLevel level, Structure s, Fight f, ServerPlayer p, BlockPos pos) {
        State st = (State) f.st;
        if (st == null) return;
        // 0.185.0: a shot rings a toll bell too. The rest of the same burst says nothing, or it would hide what the first one did.
        for (int k = 0; k < 2; k++) if (at(s, BELL_U[k], BELL_V[k], s.deck + 3).equals(pos)) {
            long rang = st.bellReady[k] - NbConfig.settings.arenaBellSeconds * 20L;
            if (level.getGameTime() >= st.bellReady[k] || level.getGameTime() > rang + 30) use(level, s, f, p, pos);
            return;
        }
        if (st.pole != 0 || !Guardian.guards() || !isPole(s, pos)) return;
        st.pole = 1;
        st.poleAt = level.getGameTime() + 12;
        level.playSound(null, pos, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 2.5F, 0.6F);
        level.playSound(null, pos, SoundEvents.WOODEN_DOOR_OPEN, SoundSource.BLOCKS, 2.0F, 0.4F);
    }

    /**
     * Coin-Bearers: now and then one comes walking to him with his toll, on his own stretch of the bridge, a sack in
     * hand and a gold glow on it. It fights nobody. If it reaches him he is paid: healed.
     */
    private static void bearers(ServerLevel level, Structure s, State st, long gt, Guardian boss, List<ServerPlayer> here) {
        Settings set = NbConfig.settings;
        List<net.minecraft.world.entity.Mob> walking = level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, boss.getBoundingBox().inflate(80, 30, 80),
                m -> m.isAlive() && m.getTags().contains(BEARER));
        // Stretches only matter once the bridge has broken.
        boolean split = boss instanceof Tollkeeper tk && tk.split;
        int boss1 = stretchOf(boss, boss.position());
        for (net.minecraft.world.entity.Mob m : walking) {
            m.setTarget(null);
            if (gt % 2 == 0 && m.tickCount % 20 == 0) level.sendParticles(Guardians.GOLD, m.getX(), m.getY() + 1.2, m.getZ(), 3, 0.3, 0.4, 0.3, 0);
            if (split && stretchOf(boss, m.position()) != boss1) {
                m.getNavigation().stop();
                continue;
            }
            if (m.distanceTo(boss) < 2.6) {
                if (boss instanceof Tollkeeper t) t.paid(set.tollBearerHeal);
                level.sendParticles(new net.minecraft.core.particles.ItemParticleOption(ParticleTypes.ITEM, new net.minecraft.world.item.ItemStack(Items.GOLD_NUGGET)),
                        m.getX(), m.getY() + 1, m.getZ(), 20, 0.4, 0.4, 0.4, 0.15);
                m.discard();
                for (ServerPlayer p : here) p.displayClientMessage(Component.literal("A Coin-Bearer paid his toll: he heals!").withStyle(ChatFormatting.RED), true);
                continue;
            }
            if (gt % 10 == 0) m.getNavigation().moveTo(boss, 0.9);
        }
        if (gt < st.nextBearer || boss.guarded && boss.staggerTicks > 0) return;
        st.nextBearer = gt + set.tollBearerSeconds * 20L;
        if (walking.size() >= (boss.tier >= 2 ? 2 : 1)) return;
        // From somewhere on his own stretch, well away from him.
        List<Vec3> from = new ArrayList<>();
        for (int[] c : new int[][]{{GATE + 7, -4}, {GATE + 7, 4}, {GATE - 7, -4}, {GATE - 7, 4}, {LENGTH - 2, -3}, {LENGTH - 2, 3}, {3, -3}, {3, 3}}) {
            Vec3 at = centre(s, c[0], c[1], s.deck + 1);
            if ((!split || stretch(c[0]) == boss1) && at.distanceTo(boss.position()) >= 8 && level.getBlockState(at(s, c[0], c[1], s.deck)).isSolid()) from.add(at);
        }
        if (from.isEmpty()) return;
        Vec3 at = from.get(level.random.nextInt(from.size()));
        net.minecraft.world.entity.monster.Husk m = EntityType.HUSK.create(level);
        if (m == null) return;
        m.moveTo(at.x, at.y, at.z, 0, 0);
        m.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), net.minecraft.world.entity.MobSpawnType.EVENT, null, null);
        m.goalSelector.removeAllGoals(g -> true);
        m.targetSelector.removeAllGoals(g -> true);
        m.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(Items.BUNDLE));
        m.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(Items.GOLDEN_HELMET));
        m.setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0F);
        m.setDropChance(net.minecraft.world.entity.EquipmentSlot.HEAD, 0F);
        m.setCustomName(Component.literal("Coin-Bearer").withStyle(ChatFormatting.GOLD));
        m.setGlowingTag(true);
        m.setPersistenceRequired();
        Structures.sunproof(m);
        m.addTag(Arena.HELPER);
        m.addTag(BEARER);
        m.getPersistentData().putString(Structures.OF, s.name);
        m.getPersistentData().putBoolean(Game.WAVE, true);
        m.getPersistentData().putInt(Game.EMERALDS, 3);
        level.addFreshEntity(m);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 1, at.z, 14, 0.3, 0.6, 0.3, 0.01);
        for (ServerPlayer p : here) {
            p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.HOSTILE, 1.2F, 0.6F);
            p.displayClientMessage(Component.literal("A Coin-Bearer brings him his toll: stop it!").withStyle(ChatFormatting.GOLD), true);
        }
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
        // 0.181.0: while he guards, it takes both bells, one soon after the other.
        if (Guardian.guards() && boss.guarded) {
            int window = boss.guardBreaks == 0 ? NbConfig.settings.tollBellWindow : NbConfig.settings.tollBellWindowSecond;
            boolean pair = st.lastBell == 1 - i && gt - st.lastBellAt <= window * 20L;
            st.lastBell = i;
            st.lastBellAt = gt;
            boss.lure(centre(s, BELL_U[i], BELL_V[i] > 0 ? BELL_V[i] - 2 : BELL_V[i] + 2, s.deck + 1));
            level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 3.0F, 0.7F);
            if (pair) {
                st.lastBell = -1;
                boss.jobDone();
            } else {
                st.bellReady[1 - i] = Math.min(st.bellReady[1 - i], gt);   // the other is ready for the pair
                for (ServerPlayer q : Arena.here(level, s)) {
                    q.displayClientMessage(Component.literal(p.getGameProfile().getName() + " rang one bell! Ring the other within " + window + " seconds!").withStyle(ChatFormatting.GOLD), true);
                    q.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.0F, 1.2F);
                }
            }
            return false;
        }
        boss.lure(centre(s, BELL_U[i], BELL_V[i] > 0 ? BELL_V[i] - 2 : BELL_V[i] + 2, s.deck + 1));
        level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 3.0F, 0.7F);
        for (ServerPlayer q : Arena.here(level, s)) {
            q.displayClientMessage(Component.literal(p.getGameProfile().getName() + " rang the toll bell! Hit his back!").withStyle(ChatFormatting.GOLD), true);
        }
        return false;   // the bell swings and rings as bells do
    }
}
