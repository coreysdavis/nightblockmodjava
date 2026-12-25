package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Blocks the players built (0.64.0, gates step 3). Every block a player puts down in the overworld is remembered for
 * the run (GameState.placed); breaking it forgets it. A Bomber's blast tears out remembered blocks near it - walls,
 * towers, bridges - but never the islands, the roads, machines or barricades, which are not players' blocks. So a
 * thick wall is no longer the safe answer: a barricade, which only loses boards, is.
 */
public final class Placed {
    private Placed() {}

    static void init() {
        MinecraftForge.EVENT_BUS.register(Placed.class);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlace(BlockEvent.EntityPlaceEvent e) {
        if (!(e.getEntity() instanceof Player) || !(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        GameState gs = GameState.get(level.getServer());
        if (!gs.initialized) return;
        if (gs.placedBlocks.add(e.getPos().asLong())) gs.setDirty();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        GameState gs = GameState.get(level.getServer());
        if (gs.placedBlocks.remove(e.getPos().asLong())) gs.setDirty();
    }

    /** Every way out from a blast, as TNT sends them: one through each cell on the surface of a 16-cell cube. */
    private static final List<Vec3> RAYS = new ArrayList<>();
    static {
        for (int i = 0; i < 16; i++) for (int j = 0; j < 16; j++) for (int k = 0; k < 16; k++) {
            if (i != 0 && i != 15 && j != 0 && j != 15 && k != 0 && k != 15) continue;
            RAYS.add(new Vec3(i / 15.0 * 2 - 1, j / 15.0 * 2 - 1, k / 15.0 * 2 - 1).normalize());
        }
    }

    /**
     * A Bomber went off there (0.112.0: like TNT). Rays of strength power (give or take 30%) go out; every 0.3 of a
     * block costs them 0.225 and, inside a block, (its blast resistance + 0.3) x 0.3. A players' block they reach
     * with strength left goes (no drops); nothing further than r. Blocks the players did not place never go, but
     * still soak up the rays. Returns how many went.
     */
    static int blast(ServerLevel level, Vec3 c, double r, double power) {
        GameState gs = GameState.get(level.getServer());
        if (gs.placedBlocks.isEmpty() || r <= 0 || power <= 0) return 0;
        Set<BlockPos> hit = new HashSet<>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (Vec3 dir : RAYS) {
            double left = power * (0.7 + Game.RNG.nextDouble() * 0.6);
            for (double d = 0; d <= r && left > 0; d += 0.3) {
                double x = c.x + dir.x * d, y = c.y + dir.y * d, z = c.z + dir.z * d;
                m.set(x, y, z);
                BlockState st = level.getBlockState(m);
                if (!st.isAir() || !st.getFluidState().isEmpty())
                    left -= (Math.max(st.getExplosionResistance(level, m, null), st.getFluidState().getExplosionResistance(level, m, null)) + 0.3F) * 0.3F;
                if (left > 0 && !st.isAir() && gs.placedBlocks.contains(m.asLong())) hit.add(m.immutable());
                left -= 0.225F;
            }
        }
        int n = 0;
        for (BlockPos p : hit) {
            BlockState st = level.getBlockState(p);
            if (st.isAir()) {
                gs.placedBlocks.remove(p.asLong());
                continue;
            }
            if (st.getDestroySpeed(level, p) < 0 || st.is(ModContent.BARRICADE.get())) continue;
            gs.placedBlocks.remove(p.asLong());
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, st), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.1);
            level.destroyBlock(p, false);
            n++;
        }
        if (n > 0) gs.setDirty();
        return n;
    }

    /** A player's block within reach of that spot. */
    static boolean near(ServerLevel level, GameState gs, Vec3 at, double r) {
        if (gs.placedBlocks.isEmpty()) return false;
        int ir = (int) Math.ceil(r);
        BlockPos centre = BlockPos.containing(at);
        for (int dx = -ir; dx <= ir; dx++) for (int dy = 0; dy <= 2; dy++) for (int dz = -ir; dz <= ir; dz++) {
            BlockPos p = centre.offset(dx, dy, dz);
            if (p.distToCenterSqr(at.x, at.y + 0.5, at.z) <= (r + 0.5) * (r + 0.5) && gs.placedBlocks.contains(p.asLong()) && !level.getBlockState(p).isAir()) return true;
        }
        return false;
    }
}
