package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

/**
 * The endgame's first half (0.155.0; design in endgame-design.md). Once the team has beaten a guardian, the Ferryman comes
 * at nightfall on every odd night and stays until dawn: a boat on two ropes let down out of the haze beside the block,
 * poled by a tall figure with a lantern for a face. When every player who is up has stood in the boat for
 * ferryVoteSeconds, the run ends as a win (Game.extracted) and he pays what he said: nothing for the first key, then
 * ferryStarsPerKey for each key after it and ferryStarsPerNight for each night survived since the first guardian fell.
 * Downed players go home with the rest. He cannot be hurt, pushed or led away.
 * <p>
 * The boat is only a picture standing on the island's own ground. Where it lies along the island's edge, the part of its
 * floor over the void is held up by hidden barriers while he waits; they go when he does. Nothing else is built or broken.
 */
public final class Ferryman {
    private Ferryman() {}

    public static final RegistryObject<EntityType<Boatman>> TYPE = ModMobs.ENTITIES.register("ferryman",
            () -> EntityType.Builder.<Boatman>of(Boatman::new, MobCategory.MISC).sized(0.9F, 3.2F).clientTrackingRange(12).build("nightblock:ferryman"));

    /** Loads the class, which registers the entity: called from ModMobs while the registers are being filled. */
    static void init() {}

    /** The boat, in blocks from the figure, who stands at its stern: it reaches FORE ahead of him and AFT behind. */
    static final double FORE = 3.75, AFT = 1.25, HALF_WIDTH = 1.1;
    /** How high above its place it starts, and how long it takes to come down and to go back up. */
    static final double DROP = 36;
    static final int ARRIVE_TICKS = 140, LEAVE_TICKS = 110;

    private static int aboardTicks;
    private static long nextLook;

    /** /nb debug ferry: keys to count instead of the guardians beaten (-1: the real count). Not saved. */
    static int debugKeys = -1;

    /** Keys earned: guardians beaten (a key used on a gate still counts). */
    static int keys(GameState gs) {
        return debugKeys >= 0 ? debugKeys : Game.guardians(gs)[0];
    }

    /** What he pays each player to leave now. */
    static int pay(GameState gs) {
        NbConfig.Settings s = NbConfig.settings;
        int k = keys(gs);
        if (k < 1) return 0;
        int since = gs.firstKeyRound < 0 ? 0 : Math.max(0, gs.round - gs.firstKeyRound);
        return Math.max(0, s.ferryStarsPerKey) * (k - 1) + Math.max(0, s.ferryStarsPerNight) * since;
    }

    /** Tonight is one of his: a night is going on, its number is odd, and a guardian is down. */
    static boolean due(GameState gs) {
        return NbConfig.settings.ferryman && gs.initialized && !gs.over && gs.roundActive && (gs.round + 1) % 2 == 1 && keys(gs) >= 1;
    }

    static Boatman current(ServerLevel level, GameState gs) {
        if (gs.ferryId == null) return null;
        return level.getEntity(gs.ferryId) instanceof Boatman b && b.isAlive() ? b : null;
    }

    static boolean up(ServerPlayer p, GameState gs) {
        if (!p.isAlive() || p.isSpectator()) return false;
        GameState.RunPlayer rp = gs.players.get(p.getUUID());
        return rp == null || !rp.downed;
    }

    // ------------------------------------------------------------------ the game's side

    static void tick(ServerLevel level, GameState gs, List<ServerPlayer> all) {
        if (gs.firstKeyRound < 0 && gs.initialized && keys(gs) >= 1) {           // a run from before 0.155.0
            gs.firstKeyRound = gs.round;
            gs.setDirty();
        }
        Boatman b = current(level, gs);
        if (b == null && due(gs) && level.getGameTime() >= nextLook) {
            nextLook = level.getGameTime() + 20;
            arrive(level, gs, all);
            return;
        }
        if (b == null || b.leaving >= 0 || b.arriving < ARRIVE_TICKS || level.getGameTime() % 5 != 0) return;
        vote(level, gs, all, b);
    }

    /** He comes down beside the block. Waits while the ground there is not loaded. */
    private static void arrive(ServerLevel level, GameState gs, List<ServerPlayer> all) {
        if (all.isEmpty() || !level.isLoaded(gs.origin)) return;
        Spot spot = spot(level, gs.origin);
        Boatman b = TYPE.get().create(level);
        if (b == null) return;
        b.target = spot.pos;
        b.setYRot(spot.yaw);
        b.setYBodyRot(spot.yaw);
        b.setYHeadRot(spot.yaw);
        b.moveTo(spot.pos.x, spot.pos.y + DROP, spot.pos.z, spot.yaw, 0);
        level.addFreshEntity(b);
        gs.ferryId = b.getUUID();
        gs.setDirty();
        aboardTicks = 0;
        int pay = pay(gs);
        for (ServerPlayer p : all) {
            Game.sound(p, "minecraft:block.bell.resonate", 0.7F, 0.5F);
            Notices.to(p, Notices.card(net.minecraft.world.item.Items.LANTERN, ChatFormatting.GOLD, "The Ferryman is coming",
                    pay > 0 ? pay + " stars each to go home. Stand in his boat." : "He pays nothing yet. Stand in his boat to go home.",
                    "The Ferryman is coming down beside the block, and stays until dawn. Everyone who is up stands in his boat, and he takes the team home: the run is won"
                            + (pay > 0 ? ", and he pays " + pay + " stars each." : ", but he pays nothing yet.") + " Wait, and he pays more: every key and every night you hold out."));
        }
    }

    /** At dawn he goes back up. */
    static void dawn(ServerLevel level, GameState gs) {
        Boatman b = current(level, gs);
        gs.ferryId = null;
        gs.setDirty();
        aboardTicks = 0;
        if (b == null) return;
        b.leave();
        say(level, b, keys(gs) >= 1 ? "Two nights. Then I come again, and I pay more." : "Dawn. I don't wait.");
    }

    /** The run is over: he goes at once. */
    static void clear(ServerLevel level, GameState gs) {
        gs.ferryId = null;
        aboardTicks = 0;
        for (Boatman b : level.getEntities(TYPE.get(), x -> true)) b.discard();
    }

    private static void vote(ServerLevel level, GameState gs, List<ServerPlayer> all, Boatman b) {
        int need = 0, aboard = 0;
        for (ServerPlayer p : all) {
            if (!gs.players.containsKey(p.getUUID()) || !up(p, gs)) continue;
            need++;
            if (b.holds(p)) aboard++;
        }
        if (need == 0) return;
        int seconds = Math.max(1, NbConfig.settings.ferryVoteSeconds);
        if (aboard < need) {
            aboardTicks = 0;
            if (aboard > 0) for (ServerPlayer p : all) if (b.holds(p))
                p.displayClientMessage(Component.literal("In the boat: " + aboard + " of " + need + ". Everyone who is up must come.").withStyle(ChatFormatting.GOLD), true);
            return;
        }
        if (aboardTicks == 0) say(level, b, "Sit still. Don't look over the side.");
        aboardTicks += 5;
        int left = seconds - aboardTicks / 20;
        for (ServerPlayer p : all) if (b.holds(p))
            p.displayClientMessage(Component.literal(left > 0 ? "Leaving with the Ferryman in " + left + "..." : "Going home...").withStyle(ChatFormatting.GOLD), true);
        if (aboardTicks >= seconds * 20) {
            int stars = pay(gs);
            aboardTicks = 0;
            Game.extracted(level, gs, all, stars);
        }
    }

    /** One line from him, to everyone near enough to hear. */
    static void say(ServerLevel level, Boatman b, String line) {
        for (ServerPlayer p : level.players())
            if (p.distanceToSqr(b) < 64 * 64) p.sendSystemMessage(Component.literal("The Ferryman: ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(line).withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC)));
    }

    /** What he says to somebody who comes up to him or right-clicks him. */
    static String offer(GameState gs) {
        int pay = pay(gs);
        int later = pay + 2 * Math.max(0, NbConfig.settings.ferryStarsPerNight);
        if (pay <= 0) return "Nothing for you yet. Wait for me, and I'll pay you something.";
        return pay + " stars each, tonight. Wait two nights and it's " + later + ". More, with another key.";
    }

    // ------------------------------------------------------------------ where the boat lies

    record Spot(Vec3 pos, float yaw) {}

    /**
     * Where the boat lies: beside the block, its floor level with the island's top and room above it all. It may lie
     * along the island's edge with part of it over the void (the floor there is held up by hidden barriers while he
     * waits), but it needs ground under at least two of its cells so you can step aboard. The most ground under it wins,
     * then ground level with the block's (not a roof or a neighbour's wall), then the nearest. None, and it hangs just
     * beside the block.
     */
    static Spot spot(ServerLevel level, BlockPos home) {
        float[] yaws = {0, 90, 180, 270};
        Spot best = null;
        int bestKey = Integer.MIN_VALUE, bestScore = 0, level0 = home.getY() + 1;
        for (int r = 3; r <= 10; r++) {
            for (int a = 0; a < 16; a++) {
                double ang = a * Math.PI / 8;
                int x = home.getX() + (int) Math.round(Math.cos(ang) * r), z = home.getZ() + (int) Math.round(Math.sin(ang) * r);
                Integer y = ground(level, x, home.getY(), z);
                if (y == null) continue;
                for (float yaw : yaws) {
                    int score = score(level, x + 0.5, y, z + 0.5, yaw, home);
                    if (score < 2) continue;
                    int key = score * 100 - Math.abs(y - level0) * 60 - r * 3;
                    if (key > bestKey) {
                        bestKey = key;
                        bestScore = score;
                        best = new Spot(new Vec3(x + 0.5, y, z + 0.5), yaw);
                    }
                }
            }
            if (best != null && bestScore >= cells().size() && best.pos.y == level0) break;   // all on level ground: no need to look further
        }
        return best != null ? best : new Spot(new Vec3(home.getX() + 0.5, home.getY() + 1, home.getZ() + 3.5), 0);
    }

    /** The top of the ground at x z near y: a solid block with two free above, or null. */
    private static Integer ground(ServerLevel level, int x, int y, int z) {
        for (int i = 0; i <= 8; i++) {                                        // nearest the block's height first: 0, -1, +1, -2...
            int dy = i % 2 == 0 ? -(i / 2) : (i + 1) / 2;
            BlockPos p = new BlockPos(x, y + dy, z);
            if (level.getBlockState(p).isFaceSturdy(level, p, Direction.UP) && free(level, p.above()) && free(level, p.above(2))) return y + dy + 1;
        }
        return null;
    }

    private static boolean free(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getFluidState(p).isEmpty();
    }

    /** The boat's floor cells, as (along, across) in blocks from the figure. */
    static List<double[]> cells() {
        List<double[]> out = new java.util.ArrayList<>();
        for (double f = -AFT + 0.5; f <= FORE - 0.4; f += 1.0)
            for (double s = -HALF_WIDTH + 0.55; s <= HALF_WIDTH - 0.5; s += 1.0) out.add(new double[]{f, s});
        return out;
    }

    static BlockPos cell(double x, int y, double z, float yaw, double[] c) {
        double r = Math.toRadians(yaw), fx = -Math.sin(r), fz = Math.cos(r);
        return BlockPos.containing(x + fx * c[0] + fz * c[1], y - 1, z + fz * c[0] - fx * c[1]);
    }

    /** How many of the boat's cells have ground under them; 0 if it does not fit (blocks in the way, the block under it). */
    private static int score(ServerLevel level, double x, int y, double z, float yaw, BlockPos home) {
        int ground = 0;
        for (double[] c : cells()) {
            BlockPos p = cell(x, y, z, yaw, c);
            if (p.equals(home) || p.above().equals(home)) return 0;
            if (!free(level, p.above()) || !free(level, p.above(2))) return 0;
            BlockState under = level.getBlockState(p);
            if (under.isFaceSturdy(level, p, Direction.UP)) ground++;
            else if (!under.isAir()) return 0;                                   // a fence, a slab, water: not under a boat
        }
        return ground;
    }

    // ------------------------------------------------------------------ the figure

    public static class Boatman extends PathfinderMob {
        /** Where he stands once down. */
        Vec3 target;
        /** Ticks since he started down; ticks since he started back up (-1: not yet). */
        int arriving, leaving = -1;
        private final java.util.Map<java.util.UUID, Long> greeted = new java.util.HashMap<>();
        /** Barriers holding up the part of the floor over the void while he waits. */
        final List<BlockPos> floor = new java.util.ArrayList<>();

        public Boatman(EntityType<? extends Boatman> type, Level level) {
            super(type, level);
            setInvulnerable(true);
            setPersistenceRequired();
            setNoGravity(true);
            noPhysics = true;
            setCanPickUpLoot(false);
        }

        public static AttributeSupplier.Builder attributes() {
            return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.0)
                    .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 12.0);
        }

        @Override
        protected void registerGoals() {
            goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 10.0F, 1.0F));
        }

        /** The boat does not turn: only his lantern looks at people. */
        @Override
        protected net.minecraft.world.entity.ai.control.BodyRotationControl createBodyControl() {
            return new net.minecraft.world.entity.ai.control.BodyRotationControl(this) {
                @Override
                public void clientTick() {
                    yBodyRot = getYRot();
                    yHeadRot = net.minecraft.util.Mth.rotateIfNecessary(yHeadRot, yBodyRot, 75.0F);
                }
            };
        }

        void leave() {
            if (leaving < 0) leaving = 0;
            lift();
        }

        /** Puts barriers under the floor where there is no ground. */
        void lay() {
            if (target == null) return;
            for (double[] c : cells()) {
                BlockPos p = cell(target.x, (int) Math.round(target.y), target.z, getYRot(), c);
                if (level().getBlockState(p).isAir()) {
                    level().setBlock(p, Blocks.BARRIER.defaultBlockState(), 3);
                    floor.add(p);
                }
            }
        }

        /** Takes them away again. */
        void lift() {
            for (BlockPos p : floor) if (level().getBlockState(p).is(Blocks.BARRIER)) level().setBlock(p, Blocks.AIR.defaultBlockState(), 3);
            floor.clear();
        }

        @Override
        public void remove(RemovalReason reason) {
            if (!level().isClientSide && reason.shouldDestroy()) lift();
            super.remove(reason);
        }

        /** A player stands in the boat. */
        boolean holds(Player p) {
            double r = Math.toRadians(getYRot()), fx = -Math.sin(r), fz = Math.cos(r);
            double dx = p.getX() - getX(), dz = p.getZ() - getZ(), dy = p.getY() - getY();
            double f = dx * fx + dz * fz, s = dx * fz - dz * fx;
            return f >= -AFT && f <= FORE && Math.abs(s) <= HALF_WIDTH && dy > -1.5 && dy < 2.5;
        }

        @Override
        public void tick() {
            super.tick();
            if (level().isClientSide) return;
            ServerLevel sl = (ServerLevel) level();
            GameState gs = GameState.get(sl.getServer());
            if (leaving < 0 && !getUUID().equals(gs.ferryId)) {             // left over from another night or run
                discard();
                return;
            }
            if (target == null) target = position();
            if (leaving >= 0) {
                double t = Math.min(1, ++leaving / (double) LEAVE_TICKS);
                setPos(target.x, target.y + DROP * t * t, target.z);
                if (leaving >= LEAVE_TICKS) discard();
            } else if (arriving < ARRIVE_TICKS) {
                double t = Math.min(1, ++arriving / (double) ARRIVE_TICKS);
                double e = 1 - (1 - t) * (1 - t) * (1 - t);
                setPos(target.x, target.y + DROP * (1 - e), target.z);
                if (arriving == ARRIVE_TICKS) {
                    lay();
                    sl.playSound(null, getX(), getY(), getZ(), SoundEvents.WOOD_PLACE, SoundSource.NEUTRAL, 1.0F, 0.6F);
                    say(sl, this, offer(gs));
                    for (Player p : sl.players()) greeted.put(p.getUUID(), sl.getGameTime());
                }
            } else {
                setPos(target.x, target.y, target.z);
                if (tickCount % 20 == 0) for (Player p : sl.players()) {
                    if (p.distanceToSqr(this) > 25) continue;
                    Long last = greeted.get(p.getUUID());
                    if (last != null && sl.getGameTime() - last < 1200) continue;
                    greeted.put(p.getUUID(), sl.getGameTime());
                    if (p instanceof ServerPlayer sp) sp.sendSystemMessage(Component.literal("The Ferryman: ").withStyle(ChatFormatting.GOLD)
                            .append(Component.literal(offer(gs)).withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC)));
                }
            }
            setDeltaMovement(Vec3.ZERO);
        }

        @Override
        protected InteractionResult mobInteract(Player p, InteractionHand hand) {
            if (hand == InteractionHand.MAIN_HAND && p instanceof ServerPlayer sp) {
                GameState gs = GameState.get(sp.getServer());
                sp.sendSystemMessage(Component.literal("The Ferryman: ").withStyle(ChatFormatting.GOLD)
                        .append(Component.literal(offer(gs)).withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC)));
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            return source.is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD) && super.hurt(source, amount);
        }

        @Override
        public boolean isPushable() {
            return false;
        }

        @Override
        protected void doPush(net.minecraft.world.entity.Entity e) {}

        @Override
        public boolean canBeLeashed(Player p) {
            return false;
        }

        @Override
        public boolean removeWhenFarAway(double d) {
            return false;
        }

        @Override
        public boolean shouldRenderAtSqrDistance(double d) {
            return d < 256 * 256;
        }

        @Override
        public void addAdditionalSaveData(CompoundTag t) {
            super.addAdditionalSaveData(t);
            if (target != null) {
                t.putDouble("tx", target.x);
                t.putDouble("ty", target.y);
                t.putDouble("tz", target.z);
            }
            t.putInt("arriving", arriving);
            t.putInt("leaving", leaving);
            t.putLongArray("floor", floor.stream().mapToLong(BlockPos::asLong).toArray());
        }

        @Override
        public void readAdditionalSaveData(CompoundTag t) {
            super.readAdditionalSaveData(t);
            if (t.contains("tx")) target = new Vec3(t.getDouble("tx"), t.getDouble("ty"), t.getDouble("tz"));
            arriving = t.getInt("arriving");
            leaving = t.contains("leaving") ? t.getInt("leaving") : -1;
            floor.clear();
            for (long l : t.getLongArray("floor")) floor.add(BlockPos.of(l));
        }
    }
}
