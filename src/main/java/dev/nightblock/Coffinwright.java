package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Coffinwright (0.47.0): a ghost that floats over the void after the players and lays coffin boards under itself
 * as it goes, a walkway the rest of the horde follows across gaps it could never otherwise cross. The boards are weak
 * (the horde claws through them in no time, an axe takes them down), they do not burn, and they rot away a few minutes
 * after they are laid. It carries only so many (coffinwrightBoards); after that it is just a cold, grasping thing that
 * drifts after you.
 *
 * Its deck stays level with the ground it left, stepping up or down one block at a time (every other board) towards
 * the floor its target stands on, so walking monsters can follow. Diagonal steps get a corner board, so the walkway is
 * never only joined at its corners.
 *
 * 0.155.0 (coffinwrightFlanks): it thinks about where its walkway should come in. When it leaves the ground it looks at
 * every side of the place its target stands on and takes the one that is open, behind their back, and not already
 * bridged or taken by another Coffinwright, as far as its boards reach. Somebody up a tower nothing can climb gets a
 * stair wound round it. And one that floats in over the void first goes to the horde, so its boards start where they stand.
 */
public class Coffinwright extends Monster {
    /** Entity event: it has just laid a board (the client plays the laying motion). */
    static final byte LAY_EVENT = 61;

    private int deckY = Integer.MIN_VALUE;
    private int boards = -1;
    private int laid;
    private long lastX = Long.MIN_VALUE, lastZ;
    private int touchCooldown;
    /** Where its walkway turns in, or null when it goes straight; the side of the target it chose (radians), NaN for none. */
    @javax.annotation.Nullable
    private Vec3 via, then;
    private double side = Double.NaN;
    private boolean planned, rooted, climbing;
    private int fetching;
    /** The squares round a tower its stair climbs over, the one it is at, which way round, and the floor it ends at. */
    private java.util.List<BlockPos> ring = java.util.List.of();
    private int step, turn, stairTop, nextLook;
    /** Client: the tick count it last laid a board, for the animation. */
    public int layTick = -1000;

    public Coffinwright(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setNoGravity(true);
        xpReward = 6;
    }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 18.0).add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FLYING_SPEED, 0.4).add(Attributes.FOLLOW_RANGE, 64.0);
    }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        return nav;
    }

    @Override
    public boolean causeFallDamage(float dist, float mult, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

    /** A ghost: the horde crowding round it does not shove it off its work. */
    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    public boolean isSensitiveToWater() {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    // ---------------------------------------------------------------- moving: it flies, nothing pulls it down

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) {
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.82));
        }
        calculateEntityAnimation(false);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (boards < 0) boards = Math.max(0, NbConfig.settings.coffinwrightBoards);
        ServerLevel level = (ServerLevel) level();
        LivingEntity t = getTarget();
        int ground = groundBelow(level, 5);
        if (ground != Integer.MIN_VALUE) rooted = true;
        if (!climbing && ground != Integer.MIN_VALUE && (deckY == Integer.MIN_VALUE || Math.abs(ground - deckY) <= 2)) deckY = ground;
        if (deckY == Integer.MIN_VALUE) deckY = Mth.floor(getY()) - 2;
        if (touchCooldown > 0) touchCooldown--;

        Vec3 v = getDeltaMovement();
        double wantY = deckY + 1.4 + 0.25 * Math.sin(tickCount * 0.09);
        double speed = 0.11;
        if (t != null && t.isAlive()) {
            double dx = t.getX() - getX(), dz = t.getZ() - getZ();
            double flat = Math.sqrt(dx * dx + dz * dz);
            lookAt(t, 30, 30);
            boolean building = ground == Integer.MIN_VALUE && boards > 0;
            if (NbConfig.settings.coffinwrightFlanks) tower(level, t, flat, building);
            if (flat < 2.2 && !climbing) {
                // Up close: it hangs at the player's face and reaches.
                wantY = t.getY() + 0.2;
                speed = 0.04;
                if (touchCooldown == 0 && getBoundingBox().inflate(0.6).intersects(t.getBoundingBox())) {
                    touchCooldown = 25;
                    if (doHurtTarget(t)) t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
                }
            } else if (ground == Integer.MIN_VALUE && boards == 0) {
                // Out of boards over the void: it rises to its target's height and drifts straight there.
                wantY = t.getY() + 1.0;
            }
            Vec3 way = flat < 2.2 && !climbing || !NbConfig.settings.coffinwrightFlanks ? null : way(level, t, flat, building);
            if (way != null) {
                dx = way.x - getX();
                dz = way.z - getZ();
            }
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > 0.01) {
                double s = flat < 2.2 && !climbing ? speed : speed + (building || climbing ? 0 : 0.05);
                v = v.add(dx / d * s * 0.35, 0, dz / d * s * 0.35);
            }
            // Bridging: over the void with boards left, lay one under itself, level with the deck. On a stair, over ground too.
            if (climbing) {
                wantY = deckY + 2.4;
                if (d < 0.6 && getY() > deckY + 1.9) climb(level);
            } else if (building && fetching <= 0 && flat > 1.5) bridge(level, t);
        }
        double dy = Mth.clamp(wantY - getY(), climbing ? -0.2 : -0.12, climbing ? 0.2 : 0.12);
        v = new Vec3(v.x, v.y * 0.5 + dy * 0.5, v.z);
        double h = Math.sqrt(v.x * v.x + v.z * v.z), max = climbing ? 0.16 : 0.2;
        if (h > max) v = new Vec3(v.x / h * max, v.y, v.z / h * max);
        setDeltaMovement(v);
        if (tickCount % 4 == 0) level.sendParticles(ParticleTypes.SOUL, getX(), getY() + 0.2, getZ(), 1, 0.2, 0.1, 0.2, 0.005);
    }

    /** The top of the ground within reach under it, or MIN_VALUE over the void. */
    private int groundBelow(ServerLevel level, int depth) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(getBlockX(), Mth.floor(getY()), getBlockZ());
        for (int i = 0; i <= depth; i++, m.move(0, -1, 0)) {
            if (!level.getBlockState(m).getCollisionShape(level, m).isEmpty()) return m.getY();
        }
        return Integer.MIN_VALUE;
    }

    private void bridge(ServerLevel level, LivingEntity t) {
        int x = getBlockX(), z = getBlockZ();
        if (lastX == x && lastZ == z) return;
        // Every other board, a step towards the floor its target stands on.
        int floor = Mth.floor(t.getY()) - 1;
        if (laid % 2 == 1 && floor != deckY) deckY += Integer.signum(floor - deckY);
        if (lastX != Long.MIN_VALUE && lastX != x && lastZ != z) lay(level, new BlockPos(x, deckY, (int) lastZ));
        lay(level, new BlockPos(x, deckY, z));
        lastX = x;
        lastZ = z;
    }

    // ---------------------------------------------------------------- where to come in

    /** Where to head now, or null for straight at the target. */
    @javax.annotation.Nullable
    private Vec3 way(ServerLevel level, LivingEntity t, double flat, boolean building) {
        // Floated in over the void: to the horde first, or its boards would lead from nowhere.
        if (!rooted && laid == 0 && fetching >= 0) {
            if (fetching == 0) fetching = 400;
            Mob near = null;
            for (Mob m : level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(48, 24, 48), x -> x != this && x.isAlive() && x.onGround()
                    && !x.isNoGravity() && x.getPersistentData().getBoolean(Game.WAVE) && x.distanceToSqr(t) > 64)) {
                if (near == null || m.distanceToSqr(this) < near.distanceToSqr(this)) near = m;
            }
            if (near != null && --fetching > 0) return near.position();
            fetching = -1;                 // nobody to fetch: as it was
        } else if (rooted) fetching = -1;

        int floor = Mth.floor(t.getY()) - 1;
        if (climbing) {
            BlockPos c = ring.get(step);
            // They came down, or went somewhere else: no use finishing it.
            if (Math.abs(floor - stairTop) > 2 || flat > 24) climbing = false;
            else return new Vec3(c.getX() + 0.5, getY(), c.getZ() + 0.5);
        }
        if (building && !planned) {
            planned = true;
            plan(level, t, floor);
        }
        if (via == null) return null;
        double dx = via.x - getX(), dz = via.z - getZ();
        // There, or the target has gone somewhere else: from here straight at them.
        if (dx * dx + dz * dz < 2.5 && then != null) {
            via = then;
            then = null;
            return via;
        }
        if (dx * dx + dz * dz < 2.5 || via.distanceToSqr(t.position().x, via.y, t.position().z) > 26 * 26) {
            via = null;
            return null;
        }
        return via;
    }

    /** A stair round the tower its target is on: the squares against its walls, in order, from the one nearest. */
    private void stair(ServerLevel level, LivingEntity t, int floor) {
        int[] reach = new int[4];
        for (int i = 0; i < 4; i++) {
            double e = edge(level, t, i * Math.PI / 2, floor);
            if (e < 0 || e > 9) return;          // joined to something on that side, or a whole island
            reach[i] = (int) Math.round(e);
        }
        int x = t.getBlockX(), z = t.getBlockZ();
        while (reach[0] > 0 && open(level, x + reach[0] + 0.5, z + 0.5, floor)) reach[0]--;
        while (reach[1] > 0 && open(level, x + 0.5, z + reach[1] + 0.5, floor)) reach[1]--;
        while (reach[2] > 0 && open(level, x - reach[2] + 0.5, z + 0.5, floor)) reach[2]--;
        while (reach[3] > 0 && open(level, x + 0.5, z - reach[3] + 0.5, floor)) reach[3]--;
        int x0 = x - reach[2] - 1, x1 = x + reach[0] + 1, z0 = z - reach[3] - 1, z1 = z + reach[1] + 1;
        java.util.List<BlockPos> l = new java.util.ArrayList<>();
        for (int i = x0; i < x1; i++) l.add(new BlockPos(i, 0, z0));
        for (int i = z0; i < z1; i++) l.add(new BlockPos(x1, 0, i));
        for (int i = x1; i > x0; i--) l.add(new BlockPos(i, 0, z1));
        for (int i = z1; i > z0; i--) l.add(new BlockPos(x0, 0, i));
        ring = l;
        step = 0;
        for (int i = 1; i < l.size(); i++) if (flat(l.get(i)) < flat(l.get(step))) step = i;
        turn = random.nextBoolean() ? 1 : -1;
        stairTop = floor;
        via = then = null;
        climbing = true;
    }

    private double flat(BlockPos p) {
        double dx = p.getX() + 0.5 - getX(), dz = p.getZ() + 0.5 - getZ();
        return dx * dx + dz * dz;
    }

    /** One step of the stair; at the top one more if that is a corner, so it always ends against the tower. */
    private void climb(ServerLevel level) {
        BlockPos c = ring.get(step);
        if (deckY < stairTop) deckY++;
        lay(level, new BlockPos(c.getX(), deckY, c.getZ()));
        BlockPos before = ring.get(Math.floorMod(step - 1, ring.size())), after = ring.get(Math.floorMod(step + 1, ring.size()));
        boolean corner = before.getX() != after.getX() && before.getZ() != after.getZ();
        step = Math.floorMod(step + turn, ring.size());
        if (deckY >= stairTop && !corner || boards <= 0) climbing = false;
    }

    /** Before anything else: is the target up something the horde cannot climb? Then a stair. */
    private void tower(ServerLevel level, LivingEntity t, double flat, boolean building) {
        int floor = Mth.floor(t.getY()) - 1, rise = floor - deckY;
        if (climbing || rise < 2 || boards <= rise || flat > 20 || tickCount < nextLook) return;
        double edge = Math.max(0, edge(level, t, Math.atan2(getZ() - t.getZ(), getX() - t.getX()), floor));
        if (flat > edge + (building ? 5 : 11)) return;
        nextLook = tickCount + 20;
        int walk = walkers(level, t);
        if (walk > 0) return;                  // they have a way up already
        if (building || walk < 0 && rise >= 3 || t instanceof net.minecraft.server.level.ServerPlayer p && Carrier.perch(level, GameState.get(level.getServer()), p) != null)
            stair(level, t, floor);
    }

    /** Whether the horde near it can walk to the target: 1 yes, -1 no, 0 nobody there to ask. */
    private int walkers(ServerLevel level, LivingEntity t) {
        int asked = 0;
        for (Mob m : level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(20, 10, 20), x -> x != this && x.isAlive() && x.onGround() && !x.isNoGravity()
                && x.getPersistentData().getBoolean(Game.WAVE))) {
            net.minecraft.world.level.pathfinder.Path p = m.getNavigation().createPath(t, 0);
            if (p != null && p.canReach()) return 1;
            if (++asked == 3) break;
        }
        return asked > 0 ? -1 : 0;
    }

    /** How far what the target stands on reaches that way: the first three open columns in a row; -1 when it is all ground. */
    private static double edge(ServerLevel level, LivingEntity t, double angle, int floor) {
        int open = 0;
        for (int i = 1; i <= 17; i++) {
            if (!open(level, t.getX() + Math.cos(angle) * i, t.getZ() + Math.sin(angle) * i, floor)) open = 0;
            else if (++open == 3) return i - 3;
        }
        return -1;
    }

    /** Nothing to stand on there, near the height of that floor. */
    private static boolean open(ServerLevel level, double x, double z, int floor) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(Mth.floor(x), floor + 2, Mth.floor(z));
        for (int i = 0; i < 6; i++, m.move(0, -1, 0)) if (!level.getBlockState(m).getCollisionShape(level, m).isEmpty()) return false;
        return true;
    }

    /** It has just left the ground: which side of them its walkway comes in on. */
    private void plan(ServerLevel level, LivingEntity t, int floor) {
        double front = Math.atan2(getZ() - t.getZ(), getX() - t.getX());
        Vec3 look = t.getViewVector(1F);
        double bestScore = -1.0E9;
        via = then = null;
        side = front;
        java.util.List<Coffinwright> others = level.getEntitiesOfClass(Coffinwright.class, t.getBoundingBox().inflate(64), o -> o != this && o.isAlive() && !Double.isNaN(o.side));
        for (int i = -3; i <= 4; i++) {
            double a = front + i * Math.PI / 4;
            double e = edge(level, t, a, floor);
            Vec3 at = null, first = null;
            double len;
            if (i == 0) len = Math.max(0, distanceTo(t) - Math.max(0, e));
            else {
                if (e < 0) continue;               // ground all the way: nothing to bridge on that side
                at = new Vec3(t.getX() + Math.cos(a) * (e + 3.5), getY(), t.getZ() + Math.sin(a) * (e + 3.5));
                // A walkway goes round by the squares it crosses, corners and all.
                len = 6;
                Vec3 from = position();
                if (Math.abs(i) > 1) {
                    // Wide of the near corner first.
                    double c = front + Integer.signum(i) * Math.PI / 4, ce = Math.max(edge(level, t, c, floor), e) + (Math.abs(i) > 2 ? 5 : 3.5);
                    first = new Vec3(t.getX() + Math.cos(c) * ce, getY(), t.getZ() + Math.sin(c) * ce);
                    if (Math.abs(i) > 2) {
                        // Round behind them: by way of the side.
                        c = front + Integer.signum(i) * Math.PI / 2;
                        ce = edge(level, t, c, floor) + 5;
                        first = new Vec3(t.getX() + Math.cos(c) * ce, getY(), t.getZ() + Math.sin(c) * ce);
                    }
                    if (crosses(level, from, first, floor)) continue;
                    len += Math.abs(first.x - from.x) + Math.abs(first.z - from.z);
                    from = first;
                }
                len += Math.abs(at.x - from.x) + Math.abs(at.z - from.z);
                if (len > boards - 3 || crosses(level, from, at, floor)) continue;
            }
            double score = -1.6 * (look.x * Math.cos(a) + look.z * Math.sin(a)) - len * 0.04 + random.nextDouble() * 0.5;
            if (i == 0) score -= 0.6;
            if (e < 0) score -= 1.5;               // a road or a bridge is there already
            for (Coffinwright o : others) if (Math.cos(o.side - a) > 0.7) score -= 2;
            if (score <= bestScore) continue;
            bestScore = score;
            via = first != null ? first : at;
            then = first != null ? at : null;
            side = a;
        }
    }

    /** Whether a walkway from there to there would run over, or right along, something to stand on (the horde would step off early). */
    private boolean crosses(ServerLevel level, Vec3 from, Vec3 to, int floor) {
        double dx = to.x - from.x, dz = to.z - from.z, d = Math.sqrt(dx * dx + dz * dz);
        if (d < 1) return false;
        dx /= d;
        dz /= d;
        for (double i = 0; i <= d; i++) {
            double x = from.x + dx * i, z = from.z + dz * i;
            // It leaves from solid ground.
            if ((x - getX()) * (x - getX()) + (z - getZ()) * (z - getZ()) < 16) continue;
            for (int s = -1; s <= 1; s++) if (!open(level, x - dz * s * 1.6, z + dx * s * 1.6, floor)) return true;
        }
        return false;
    }

    private void lay(ServerLevel level, BlockPos p) {
        if (boards <= 0 || !level.getBlockState(p).isAir() || !level.getBlockState(p.above()).isAir()) return;
        if (Areas.isProtected(level, p)) return;
        level.setBlock(p, ModContent.COFFIN_BOARD.get().defaultBlockState(), 3);
        boards--;
        laid++;
        level.broadcastEntityEvent(this, LAY_EVENT);
        level.playSound(null, p, SoundEvents.WOOD_PLACE, SoundSource.HOSTILE, 1.0F, 0.6F);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX() + 0.5, p.getY() + 1.0, p.getZ() + 0.5, 4, 0.3, 0.05, 0.3, 0.01);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == LAY_EVENT) layTick = tickCount;
        else super.handleEntityEvent(id);
    }

    // ---------------------------------------------------------------- saving, sounds

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("NbBoards", boards);
        tag.putInt("NbDeck", deckY);
        tag.putBoolean("NbPlanned", planned);
        tag.putBoolean("NbRooted", rooted || laid > 0);
        tag.putInt("NbLaid", laid);
        if (via != null) {
            tag.putDouble("NbViaX", via.x);
            tag.putDouble("NbViaZ", via.z);
            if (then != null) {
                tag.putDouble("NbThenX", then.x);
                tag.putDouble("NbThenZ", then.z);
            }
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("NbBoards")) boards = tag.getInt("NbBoards");
        if (tag.contains("NbDeck")) deckY = tag.getInt("NbDeck");
        planned = tag.getBoolean("NbPlanned");
        rooted = tag.getBoolean("NbRooted");
        laid = tag.getInt("NbLaid");
        via = tag.contains("NbViaX") ? new Vec3(tag.getDouble("NbViaX"), getY(), tag.getDouble("NbViaZ")) : null;
        then = tag.contains("NbThenX") ? new Vec3(tag.getDouble("NbThenX"), getY(), tag.getDouble("NbThenZ")) : null;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VEX_AMBIENT;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VEX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SOUL_ESCAPE;
    }

    @Override
    public float getVoicePitch() {
        return 0.55F + random.nextFloat() * 0.1F;
    }

    @Override
    public void playSound(SoundEvent s, float volume, float pitch) {
        super.playSound(Voices.voice(this, s), volume, pitch);
    }

    // ---------------------------------------------------------------- the board

    /** Players dropping through boards just now (shift + jump), until this game time. Both sides keep it. */
    static final java.util.Map<java.util.UUID, Long> DROPPING = new java.util.concurrent.ConcurrentHashMap<>();

    static boolean dropping(Player p) {
        Long until = DROPPING.get(p.getUUID());
        return until != null && p.level().getGameTime() <= until;
    }

    /**
     * Whether there is something to land on under the board at pos, close enough (boardDropMaxFall): dropping through
     * over the void is never allowed - on a sky map that would be a fall nobody comes back from.
     */
    static boolean safeBelow(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos m = pos.below().mutable();
        for (int i = 0; i < Math.max(1, NbConfig.settings.boardDropMaxFall); i++, m.move(0, -1, 0)) {
            BlockState st = level.getBlockState(m);
            if (st.getBlock() instanceof Board) continue;
            if (!st.getCollisionShape(level, m).isEmpty() || !st.getFluidState().isEmpty()) return true;
        }
        return false;
    }

    /** The board a player stands on, or null. */
    @javax.annotation.Nullable
    static BlockPos boardUnder(Player p) {
        BlockPos at = BlockPos.containing(p.getX(), p.getY() - 0.2, p.getZ());
        return p.level().getBlockState(at).getBlock() instanceof Board ? at : null;
    }

    /** Server: a player asked to drop through the board under them. */
    static void drop(net.minecraft.server.level.ServerPlayer p) {
        BlockPos b = boardUnder(p);
        if (b == null) return;
        if (!safeBelow(p.level(), b)) {
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("Only the void under these boards - they hold you.")
                    .withStyle(net.minecraft.ChatFormatting.GRAY), true);
            return;
        }
        DROPPING.put(p.getUUID(), p.level().getGameTime() + 20);
    }

    /**
     * A coffin board (0.47.0): pale, axe-cut, it will not burn, the horde claws through it in no time. The ones the
     * Coffinwright lays rot away coffinBoardLifeTicks later; the ones players put down (PLACED) stay. A player breaking
     * one gets it (loot table); claws and rot leave nothing. Players (only players) pass up through it from below, and
     * shift + jump drops them through it - when there is ground under it to land on.
     */
    public static class Board extends Block {
        public static final net.minecraft.world.level.block.state.properties.BooleanProperty PLACED =
                net.minecraft.world.level.block.state.properties.BooleanProperty.create("placed");

        public Board(Properties props) {
            super(props);
            registerDefaultState(stateDefinition.any().setValue(PLACED, false));
        }

        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> b) {
            b.add(PLACED);
        }

        @Override
        public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
            return defaultBlockState().setValue(PLACED, true);
        }

        @Override
        public net.minecraft.world.phys.shapes.VoxelShape getCollisionShape(BlockState st, net.minecraft.world.level.BlockGetter level, BlockPos pos,
                                                                           net.minecraft.world.phys.shapes.CollisionContext ctx) {
            if (ctx instanceof net.minecraft.world.phys.shapes.EntityCollisionContext ec && ec.getEntity() instanceof Player p) {
                // From below, players pass up through; standing on it, shift + jump lets them down.
                if (!ctx.isAbove(net.minecraft.world.phys.shapes.Shapes.block(), pos, true) || dropping(p))
                    return net.minecraft.world.phys.shapes.Shapes.empty();
            }
            return super.getCollisionShape(st, level, pos, ctx);
        }

        @Override
        public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
            super.onPlace(state, level, pos, old, moving);
            if (!level.isClientSide && !state.getValue(PLACED)) level.scheduleTick(pos, this, Math.max(20, NbConfig.settings.coffinBoardLifeTicks));
        }

        @Override
        public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rng) {
            if (state.getValue(PLACED)) return;
            level.sendParticles(ParticleTypes.SOUL, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 4, 0.3, 0.2, 0.3, 0.01);
            level.playSound(null, pos, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 0.6F, 0.6F);
            level.removeBlock(pos, false);
        }
    }
}
