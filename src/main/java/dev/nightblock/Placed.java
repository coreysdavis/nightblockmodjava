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

    /** A Bomber went off there: players' blocks within the radius go (no drops). Returns how many. */
    static int blast(ServerLevel level, Vec3 c, double r) {
        GameState gs = GameState.get(level.getServer());
        if (gs.placedBlocks.isEmpty() || r <= 0) return 0;
        int n = 0, ir = (int) Math.ceil(r);
        BlockPos centre = BlockPos.containing(c);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -ir; dx <= ir; dx++) for (int dy = -ir; dy <= ir; dy++) for (int dz = -ir; dz <= ir; dz++) {
            m.set(centre.getX() + dx, centre.getY() + dy, centre.getZ() + dz);
            if (m.distToCenterSqr(c) > r * r) continue;
            long k = m.asLong();
            if (!gs.placedBlocks.contains(k)) continue;
            BlockState st = level.getBlockState(m);
            gs.placedBlocks.remove(k);
            if (st.isAir() || st.getDestroySpeed(level, m) < 0 || st.is(ModContent.BARRICADE.get())) continue;
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, st), m.getX() + 0.5, m.getY() + 0.5, m.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.1);
            level.destroyBlock(m, false);
            n++;
        }
        if (n > 0 || !gs.placedBlocks.isEmpty()) gs.setDirty();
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
