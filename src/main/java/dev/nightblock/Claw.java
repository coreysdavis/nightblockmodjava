package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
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
 * A blocked monster with nothing to claw (a gap, a pillar) arrives again somewhere else near its player.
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
    static int broken, arrivals, clawingNow;

    static void reset() {
        tracks.clear();
        wear.clear();
        broken = arrivals = clawingNow = 0;
    }

    static String debug() {
        return "clawing=" + clawingNow + " blocks worn=" + wear.size() + " broken=" + broken + " sent round=" + arrivals;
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
            if (!m.isAlive() || m instanceof FlyingMob || m.isPassenger()) continue;
            LivingEntity tgt = m.getTarget();
            if (!(tgt instanceof ServerPlayer) || !tgt.isAlive() || tgt.level() != level) continue;
            Track t = tracks.computeIfAbsent(m, k -> new Track());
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
                // Nothing to claw from here: a gap, a pillar, a machine. Round to another way in, now and then.
                if (gt - t.arrivedAt >= 120 && gt - t.bestAt >= blockedAfter + 60) {
                    BlockPos np = Game.findSpawn(level, gs, targets, (ServerPlayer) tgt);
                    m.teleportTo(np.getX() + 0.5, np.getY(), np.getZ() + 0.5);
                    level.sendParticles(ParticleTypes.SOUL, np.getX() + 0.5, np.getY() + 1.0, np.getZ() + 0.5, 10, 0.3, 0.5, 0.3, 0.02);
                    t.arrivedAt = gt;
                    t.best = Double.MAX_VALUE;
                    arrivals++;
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
        return t != null && t.clawing != null;
    }

    static boolean canClaw(ServerLevel level, GameState gs, Mob m, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        if (st.isAir() || st.getCollisionShape(level, pos).isEmpty()) return false;
        if (st.getDestroySpeed(level, pos) < 0) return false;          // machines, stalls, boards, bedrock
        if (pos.equals(gs.origin)) return false;
        ResourceLocation key = ForgeRegistries.BLOCKS.getKey(st.getBlock());
        if (key != null && key.getNamespace().equals(Nightblock.MODID)) return false; // stations, benches, anything of ours
        if (m.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 16.0 + m.getBbWidth() * m.getBbWidth() * 4) return false;
        if (islandGround(gs, pos)) return false;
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
