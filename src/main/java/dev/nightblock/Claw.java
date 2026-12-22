package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Monsters that cannot get to their player claw through what is in the way.
 * A wall does not make a base safe: it buys time, more of it the tougher the block, and less of it every night.
 * The block drops as an item when it gives, so nothing is lost and the wall can be mended by day.
 * Never clawed: the home block, machines and stalls (unbreakable anyway), the ground of the sky islands, and a floor
 * with only the void under it (monsters do not dig themselves into the void).
 * A blocked monster with nothing to claw (a gap, a platform hanging in the air, a ring of machines) gathers itself for
 * a second - a growl, a glow, dust at its feet - and leaps at its player. One too far off to leap arrives again
 * somewhere else near them.
 */
final class Claw {
    private Claw() {}

    /** How often this runs, in ticks. */
    static final int STEP = 10;
    /** How far a monster reaches to claw, on top of its own width. */
    private static final double REACH = 2.3;

    /** What one monster has been up to. */
    private static final class Track {
        double best = Double.MAX_VALUE;   // the closest it has been to its target since the target last moved
        long bestAt;                      // when it last got closer
        Vec3 targetAt = Vec3.ZERO;        // where the target stood then
        Vec3 stoodAt = Vec3.ZERO;         // where the monster itself was when it last moved on
        long movedAt;
        BlockPos clawing;                 // the block it is working on
        long arrivedAt;                   // when it was last sent round to another spot
        long leapAt;                      // when the leap it is gathering for goes off (0: not gathering)
        long leaptAt = -10000;            // when it last leapt
        long growlAt = -1;                // when its warning growl starts (a second before it goes)
    }

    /** A block being clawed: how far gone it is (0..1), when it was last hit, and how many hit it this step. */
    private static final class Wear {
        float done;
        long touched;
        int hands;
        long step;
    }

    private static final Map<Mob, Track> tracks = new WeakHashMap<>();
    private static final Map<BlockPos, Wear> wear = new HashMap<>();
    /** Per player: when the next monster may start a leap at them, so they come one after another and not all at once. */
    private static final Map<java.util.UUID, Long> leapGate = new HashMap<>();
    private static final java.util.Set<java.util.UUID> told = new java.util.HashSet<>();
    static int broken, arrivals, clawingNow, leaps;

    static void reset() {
        tracks.clear();
        wear.clear();
        leapGate.clear();
        told.clear();
        broken = arrivals = clawingNow = leaps = 0;
    }

    static String debug() {
        return "clawing=" + clawingNow + " blocks worn=" + wear.size() + " broken=" + broken + " sent round=" + arrivals + " leaps=" + leaps;
    }

    static void tick(ServerLevel level, GameState gs, List<? extends Mob> wave, List<ServerPlayer> targets) {
        NbConfig.Settings s = NbConfig.settings;
        long gt = level.getGameTime();
        if (!s.clawing) {
            if (!wear.isEmpty()) clear(level);
            return;
        }
        int clawers = 0;
        long blockedAfter = Math.max(20, Math.round(s.clawBlockedSeconds * 20));
        for (Mob m : wave) {
            if (!m.isAlive() || m instanceof FlyingMob || m.isNoGravity() || m.isPassenger()) continue;
            LivingEntity tgt = m.getTarget();
            if (!(tgt instanceof ServerPlayer) || !tgt.isAlive() || tgt.level() != level) continue;
            Track t = tracks.computeIfAbsent(m, k -> new Track());
            if (Gates.held(level, gs, m)) {
                // Pulling at a barricade (Gates): that is its way through, not a reason to leap or go round.
                t.bestAt = gt;
                t.movedAt = gt;
                t.clawing = null;
                continue;
            }
            double d = m.distanceTo(tgt);
            if (t.best == Double.MAX_VALUE || tgt.position().distanceToSqr(t.targetAt) > 4.0) {
                // The target moved on: the chase starts over.
                t.best = d;
                t.bestAt = gt;
                t.targetAt = tgt.position();
            } else if (d < t.best - 0.75) {
                t.best = d;
                t.bestAt = gt;
            }
            if (m.position().distanceToSqr(t.stoodAt) > 2.25) {
                t.stoodAt = m.position();
                t.movedAt = gt;
            }
            boolean inReach = d <= 1.6 + m.getBbWidth() + tgt.getBbWidth() * 0.5;
            boolean shooting = m instanceof RangedAttackMob && m.hasLineOfSight(tgt);
            if (inReach || shooting) {
                t.bestAt = gt;
                t.movedAt = gt;
                t.clawing = null;
                t.leapAt = 0;
                continue;
            }
            if (t.leapAt > 0) {
                // Gathering itself: it holds still and stares, then goes.
                m.getNavigation().stop();
                m.getLookControl().setLookAt(tgt, 30, 30);
                if (t.growlAt >= 0 && gt >= t.growlAt) {
                    t.growlAt = -1;
                    boolean boss = m.getPersistentData().getBoolean(Game.BOSS);
                    Sfx.at(level, m.getX(), m.getY(), m.getZ(), "monster_leap", 1.6F, boss ? 0.55F : 0.95F + level.random.nextFloat() * 0.15F);
                }
                if (gt < t.leapAt) {
                    level.sendParticles(ParticleTypes.CLOUD, m.getX(), m.getY() + 0.1, m.getZ(), 6, m.getBbWidth() * 0.4, 0.05, m.getBbWidth() * 0.4, 0.02);
                    continue;
                }
                t.leapAt = 0;
                if (leap(level, m, tgt)) {
                    t.leaptAt = gt;
                    t.arrivedAt = gt;
                    t.best = Double.MAX_VALUE;
                    leaps++;
                }
                continue;
            }
            Path path = m.getNavigation().getPath();
            boolean routed = path != null && path.canReach() && !m.getNavigation().isDone();
            // On its way along a real route: only counts as blocked when it has not moved at all for a good while (jammed).
            boolean blocked = routed ? gt - t.movedAt >= blockedAfter + 60 && gt - t.bestAt >= blockedAfter + 60
                    : gt - t.bestAt >= blockedAfter;
            if (!blocked) {
                t.clawing = null;
                continue;
            }
            if (t.clawing == null || !canClaw(level, gs, m, t.clawing)) t.clawing = pick(level, gs, m, tgt);
            if (t.clawing == null) {
                // Nothing to claw from here: a gap, a platform in the air, a machine. Close enough, it leaps.
                ServerPlayer sp = (ServerPlayer) tgt;
                long cooldown = Math.round(s.leapCooldownTicks * (1.0 + Game.assist(sp) * s.assistLeapEasePerLevel));
                boolean rested = gt - t.leaptAt >= cooldown;
                if (s.leaping && rested && m.onGround() && d <= s.leapRange && arc(level, m, m.position(), tgt) != null) {
                    gather(level, m, t, sp, gt);
                    continue;
                }
                // No leap from here (too far, or right underneath): round to another spot, now and then - one it can
                // leap from, if there is one.
                if (gt - t.arrivedAt >= 120 && gt - t.bestAt >= blockedAfter + 60) {
                    BlockPos np = null;
                    boolean launch = false;
                    for (int i = 0; s.leaping && rested && i < 10 && !launch; i++) {
                        BlockPos c = Game.findSpawn(level, gs, targets, sp);
                        if (c == null) break;
                        Vec3 from = Vec3.atBottomCenterOf(c);
                        if (from.distanceTo(tgt.position()) <= s.leapRange && arc(level, m, from, tgt) != null) {
                            np = c;
                            launch = true;
                        }
                    }
                    if (np == null) np = Game.findSpawn(level, gs, targets, sp);
                    if (np == null) {
                        t.arrivedAt = gt;      // nowhere fair to go round to: it keeps at it here
                        continue;
                    }
                    m.teleportTo(np.getX() + 0.5, np.getY(), np.getZ() + 0.5);
                    level.sendParticles(ParticleTypes.SOUL, np.getX() + 0.5, np.getY() + 1.0, np.getZ() + 0.5, 10, 0.3, 0.5, 0.3, 0.02);
                    t.arrivedAt = gt;
                    t.best = Double.MAX_VALUE;
                    arrivals++;
                    if (launch) gather(level, m, t, sp, gt);
                }
                continue;
            }
            clawers++;
            hit(level, gs, m, t.clawing, gt);
        }
        clawingNow = clawers;
        // Blocks nobody is clawing any more mend themselves.
        for (Iterator<Map.Entry<BlockPos, Wear>> it = wear.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, Wear> e = it.next();
            if (gt - e.getValue().touched > 100) {
                level.destroyBlockProgress(id(e.getKey()), e.getKey(), -1);
                it.remove();
            }
        }
    }

    private static void clear(ServerLevel level) {
        for (BlockPos p : wear.keySet()) level.destroyBlockProgress(id(p), p, -1);
        wear.clear();
    }

    /** A leap: speed along the ground, speed upward, how many ticks it is in the air, and where it comes down. */
    private record Arc(double along, double up, int ticks, Vec3 to) {}

    /**
     * The leap that lands this monster on its player from that spot, or null if there is none. Worked out from how the
     * game moves a body through the air (each tick it moves, then loses 0.08 downward and keeps 98% of its rise or fall
     * and 91% of its speed along the ground): the flattest arc that comes down onto the spot from above, with nothing
     * in the way of the monster's whole body along it. From right underneath a platform there is no such arc.
     */
    private static Arc arc(ServerLevel level, Mob m, Vec3 from, LivingEntity tgt) {
        // Come down just short of the player rather than on their head, if there is floor there.
        Vec3 to = tgt.position();
        Vec3 back = new Vec3(from.x - to.x, 0, from.z - to.z);
        if (back.lengthSqr() > 1.0) {
            Vec3 shy = to.add(back.normalize().scale(0.8));
            BlockPos under = BlockPos.containing(shy.x, to.y - 0.2, shy.z);
            if (!level.getBlockState(under).getCollisionShape(level, under).isEmpty()) to = shy;
        }
        double dx = to.x - from.x, dz = to.z - from.z;
        double flat = Math.sqrt(dx * dx + dz * dz), dy = to.y - from.y + 0.35;
        if (flat < 1.0 && dy > 1.0) return null; // straight up into the floor it wants to be on
        double ux = flat < 1.0E-4 ? 0 : dx / flat, uz = flat < 1.0E-4 ? 0 : dz / flat;
        for (int ticks = 9; ticks <= 40; ticks++) {
            double reach = (1 - Math.pow(0.91, ticks)) / 0.09;       // ground covered per unit of starting speed
            double rise = 0, fall = 0, up = 1, down = 0;
            for (int k = 0; k < ticks; k++) {                         // height gained per unit of upward speed, and height lost to gravity
                rise += up;
                fall += down;
                up *= 0.98;
                down = (down - 0.08) * 0.98;
            }
            double vy = (dy - fall) / rise, vh = flat / reach;
            double arriving = vy * up + down;                         // its rise or fall as it gets there
            if (vh > 1.5 || vy < 0.3 || vy > 1.45 || arriving > -0.12) continue;
            // Fly it: is the way clear for the whole body?
            double x = from.x, y = from.y, z = from.z, h = vh, v = vy;
            boolean clear = true;
            for (int k = 1; k < ticks && clear; k++) {
                x += ux * h;
                y += v;
                z += uz * h;
                h *= 0.91;
                v = (v - 0.08) * 0.98;
                clear = level.noCollision(m, m.getDimensions(m.getPose()).makeBoundingBox(x, y, z).deflate(0.03));
            }
            if (clear) return new Arc(vh, vy, ticks, to);
        }
        return null;
    }

    private static boolean leap(ServerLevel level, Mob m, LivingEntity tgt) {
        m.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        Arc a = arc(level, m, m.position(), tgt);
        if (a == null) return false;
        double dx = a.to.x - m.getX(), dz = a.to.z - m.getZ();
        double flat = Math.max(1.0E-4, Math.sqrt(dx * dx + dz * dz));
        m.getNavigation().stop();
        m.setOnGround(false);   // or the ground's grip takes half the push in the first instant
        m.setDeltaMovement(dx / flat * a.along, a.up, dz / flat * a.along);
        m.hasImpulse = true;
        m.fallDistance = 0;
        level.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 0.2, m.getZ(), 12, 0.3, 0.1, 0.3, 0.05);
        return true;
    }

    /** It gathers itself: rooted to the spot, glowing, growling. The leap goes off when the time is up. */
    private static void gather(ServerLevel level, Mob m, Track t, ServerPlayer sp, long gt) {
        NbConfig.Settings s = NbConfig.settings;
        boolean boss = m.getPersistentData().getBoolean(Game.BOSS);
        int wind = Math.max(STEP, s.leapWindupTicks) * (boss ? 2 : 1);
        long start = Math.max(gt, leapGate.getOrDefault(sp.getUUID(), 0L));
        start += (STEP - start % STEP) % STEP;
        t.leapAt = start + wind;
        leapGate.put(sp.getUUID(), start + Math.max(STEP, s.leapGapTicks));
        int held = (int) (t.leapAt - gt);
        m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, held + 5, 10, false, false));
        m.addEffect(new MobEffectInstance(MobEffects.GLOWING, held + 30, 0, false, false));
        t.growlAt = t.leapAt - wind;
        if (told.add(sp.getUUID())) {
            sp.displayClientMessage(Component.literal("They can't reach you - so they jump!").withStyle(ChatFormatting.GOLD), true);
        }
    }

    /** The crack overlay wants a number per breaker; negative ones never clash with a real entity. */
    private static int id(BlockPos p) {
        return -1 - (p.hashCode() & 0x3FFFFFFF);
    }

    /** One step of clawing by one monster. */
    private static void hit(ServerLevel level, GameState gs, Mob m, BlockPos pos, long gt) {
        NbConfig.Settings s = NbConfig.settings;
        BlockState st = level.getBlockState(pos);
        Wear w = wear.computeIfAbsent(pos.immutable(), k -> new Wear());
        if (w.step != gt) {
            w.step = gt;
            w.hands = 0;
        }
        m.getNavigation().stop();
        m.getLookControl().setLookAt(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        m.swing(InteractionHand.MAIN_HAND);
        w.touched = gt;
        if (++w.hands > 3) return; // only so many fit at one block
        double night = 1.0 + Math.max(0, gs.round - 1) * s.clawNightScale;
        double power = Mth.clamp(0.6 + m.getMaxHealth() / 50.0, 1.0, 4.0);
        // Quietly slower when it is after a player who is being helped along.
        if (m.getTarget() instanceof ServerPlayer sp) power /= 1.0 + Game.assist(sp) * s.assistClawEasePerLevel;
        w.done += (float) ((STEP / 20.0) / seconds(st, st.getDestroySpeed(level, pos)) * night * power * s.clawSpeed);
        boolean wood = st.is(BlockTags.MINEABLE_WITH_AXE);
        if (w.hands == 1 && (gt / STEP) % 2 == 0) {
            level.playSound(null, pos, wood ? SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR : SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.HOSTILE,
                    wood ? 0.9F : 0.6F, wood ? 1.0F : 0.75F);
        }
        if (w.done >= 1.0F) {
            level.destroyBlockProgress(id(pos), pos, -1);
            wear.remove(pos);
            level.destroyBlock(pos, true, m);
            if (wood) level.playSound(null, pos, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.HOSTILE, 0.8F, 1.0F);
            broken++;
        } else {
            level.destroyBlockProgress(id(pos), pos, Mth.clamp((int) (w.done * 10), 0, 9));
        }
    }

    /** How long one ordinary monster takes on the first night, in seconds. */
    static double seconds(BlockState st, float hardness) {
        if (hardness <= 0) return 1.5;
        double sec = st.is(BlockTags.MINEABLE_WITH_AXE) ? 5.0 * hardness : st.is(BlockTags.MINEABLE_WITH_PICKAXE) ? 12.0 * hardness : 6.0 * hardness;
        return Mth.clamp(sec, 1.5, 180.0);
    }

    /** The block between this monster and its player that it can get its claws on, or null. */
    private static BlockPos pick(ServerLevel level, GameState gs, Mob m, LivingEntity tgt) {
        Vec3 eye = m.getEyePosition();
        Vec3 goal = tgt.position().add(0, tgt.getBbHeight() * 0.5, 0);
        Vec3 flat = new Vec3(goal.x - m.getX(), 0, goal.z - m.getZ());
        Vec3 dir = flat.lengthSqr() < 0.01 ? Vec3.ZERO : flat.normalize();
        double dy = tgt.getY() - m.getY();
        // Whatever its body would run into if it took one more step towards the player (a wall, a trapdoor at head
        // height, the roof it stands on when the player is underneath).
        AABB body = m.getBoundingBox().inflate(0.05).expandTowards(dir.scale(0.7));
        if (dy > 1.5) body = body.expandTowards(0, 0.8, 0);
        if (dy < -1.5) body = body.expandTowards(0, -0.8, 0);
        BlockPos best = null;
        double bestSq = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(Mth.floor(body.minX), Mth.floor(body.minY), Mth.floor(body.minZ),
                Mth.floor(body.maxX), Mth.floor(body.maxY), Mth.floor(body.maxZ))) {
            VoxelShape shape = level.getBlockState(p).getCollisionShape(level, p);
            if (shape.isEmpty() || !shape.bounds().move(p).intersects(body)) continue;
            boolean floor = p.getY() + shape.max(Direction.Axis.Y) <= m.getY() + 0.01;
            if (floor && dy >= -1.5) continue;
            if (!canClaw(level, gs, m, p)) continue;
            double sq = p.distToCenterSqr(eye.x, eye.y, eye.z);
            if (sq < bestSq) {
                bestSq = sq;
                best = p.immutable();
            }
        }
        if (best != null) return best;
        // Otherwise whatever is in the line from its eyes to the player, if it is close enough to touch.
        double reach = REACH + m.getBbWidth();
        Vec3 line = goal.subtract(eye);
        Vec3 to = line.length() > reach ? eye.add(line.normalize().scale(reach)) : goal;
        BlockHitResult hit = level.clip(new ClipContext(eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, m));
        if (hit.getType() == HitResult.Type.BLOCK && canClaw(level, gs, m, hit.getBlockPos())) return hit.getBlockPos().immutable();
        return null;
    }

    /** This monster is at work on a block. */
    static boolean busy(Mob m) {
        Track t = tracks.get(m);
        return t != null && (t.clawing != null || t.leapAt > 0);
    }

    static boolean canClaw(ServerLevel level, GameState gs, Mob m, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        if (st.isAir() || st.getCollisionShape(level, pos).isEmpty()) return false;
        if (st.getDestroySpeed(level, pos) < 0) return false;          // machines, stalls, boards, bedrock
        if (pos.equals(gs.origin)) return false;
        if (Areas.isProtected(level, pos)) return false;               // a protected area: shops, houses
        ResourceLocation key = ForgeRegistries.BLOCKS.getKey(st.getBlock());
        if (key != null && key.getNamespace().equals(Nightblock.MODID)) return false; // stations, benches, anything of ours
        if (m.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 16.0 + m.getBbWidth() * m.getBbWidth() * 4) return false;
        if (islandGround(gs, pos) || Grid.ground(gs, pos) || Structures.isSource(gs, pos)) return false;
        if (pos.getY() < m.getY() - 0.01) {
            // A floor: only when there is a room or ground under it. Nobody digs themselves into the void.
            BlockPos.MutableBlockPos below = pos.mutable();
            for (int i = 0; i < 6; i++) {
                below.move(0, -1, 0);
                if (!level.getBlockState(below).getCollisionShape(level, below).isEmpty()) return true;
            }
            return false;
        }
        return true;
    }

    /** Part of a sky island as it drifted in: its ground up to the surface, and its stepping stones. */
    private static boolean islandGround(GameState gs, BlockPos pos) {
        long packed = pos.asLong();
        for (GameState.Island i : gs.islands) {
            if (i.stones.contains(packed)) return true;
            for (long stone : i.stones) {
                if (BlockPos.getX(stone) == pos.getX() && BlockPos.getZ(stone) == pos.getZ() && pos.getY() <= BlockPos.getY(stone)) return true;
            }
            int reach = Math.max(i.radius, i.reach) + 1;
            int dx = pos.getX() - i.center.getX(), dz = pos.getZ() - i.center.getZ();
            if (dx * dx + dz * dz <= reach * reach && pos.getY() <= i.center.getY()) return true;
        }
        return false;
    }
}
