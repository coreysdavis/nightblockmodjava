package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.GlowSquid;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Things that burn light the dark as they go (0.173.0). Minecraft draws a blaze or a burning zombie bright but lets it
 * light nothing round it; here a mob on fire, a blaze, a magma cube, a glow squid, an allay and the Lamplighter while
 * his lamp burns carry an invisible light block, as a held torch does (HeldLight), so a burning thing coming down a
 * black passage lights the walls as it comes. Glowing eyes stay only eyes: they light nothing.
 *
 * Only mobs near a player, at most MAX of them (the nearest), and only into air, never on the home block or a source
 * block. Their lights go when they stop burning, die, move away from every player or the server stops.
 */
final class MobLight {
    private MobLight() {}

    static final int MAX = 32;
    static final double NEAR = 48;

    private record Lit(ServerLevel level, BlockPos at) {}

    private static final Map<Integer, Lit> LIT = new HashMap<>();

    /** How brightly this mob shines: 0 for not at all. */
    static int shine(Entity e) {
        if (!(e instanceof LivingEntity le) || !le.isAlive() || e instanceof Player) return 0;
        int n = 0;
        if (e instanceof Blaze) n = 12;
        else if (e instanceof MagmaCube) n = 9;
        else if (e instanceof Allay) n = 7;
        else if (e instanceof GlowSquid g && g.getDarkTicksRemaining() == 0) n = 6;
        else if (e instanceof Lamplighter.Boss b && b.lit()) n = 14;
        if (e.isOnFire() && !e.fireImmune()) n = Math.max(n, 12);
        return n;
    }

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 3 != 1) return;
        GameState gs = GameState.get(server);
        Set<Integer> seen = new HashSet<>();
        for (ServerLevel level : server.getAllLevels()) {
            List<ServerPlayer> players = level.players();
            if (players.isEmpty()) continue;
            Map<Integer, Entity> found = new HashMap<>();
            for (ServerPlayer p : players) {
                for (Entity e : level.getEntities((Entity) null, new AABB(p.blockPosition()).inflate(NEAR), x -> shine(x) > 0)) {
                    found.put(e.getId(), e);
                }
            }
            List<Entity> near = new ArrayList<>(found.values());
            if (near.size() > MAX) {
                near.sort(Comparator.comparingDouble(e -> players.stream().mapToDouble(p -> p.distanceToSqr(e)).min().orElse(1e9)));
                near = near.subList(0, MAX);
            }
            for (Entity e : near) {
                int want = shine(e);
                Lit old = LIT.get(e.getId());
                BlockPos spot = spot(level, gs, e, old);
                if (old != null && (spot == null || !old.at.equals(spot) || old.level != level)) {
                    clear(old);
                    LIT.remove(e.getId());
                    old = null;
                }
                if (spot == null) continue;
                seen.add(e.getId());
                BlockState now = level.getBlockState(spot);
                if (old == null || !now.is(Blocks.LIGHT) || now.getValue(LightBlock.LEVEL) != want) {
                    level.setBlock(spot, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, want), 3);
                    LIT.put(e.getId(), new Lit(level, spot));
                }
            }
        }
        LIT.entrySet().removeIf(en -> {
            if (seen.contains(en.getKey())) return false;
            clear(en.getValue());
            return true;
        });
    }

    /** At its eyes if there is room, else where it stands; the same place as before if it is still good. */
    private static BlockPos spot(ServerLevel level, GameState gs, Entity e, Lit old) {
        BlockPos eyes = BlockPos.containing(e.getEyePosition()), feet = e.blockPosition();
        for (BlockPos q : new BlockPos[]{eyes, feet}) {
            if (!level.isLoaded(q) || q.equals(gs.origin) || Structures.isSource(gs, q)) continue;
            BlockState st = level.getBlockState(q);
            if (st.isAir() || old != null && old.level == level && q.equals(old.at) && st.is(Blocks.LIGHT)) return q;
        }
        return null;
    }

    private static void clear(Lit lit) {
        if (lit == null || !lit.level.isLoaded(lit.at)) return;
        if (lit.level.getBlockState(lit.at).is(Blocks.LIGHT)) lit.level.setBlock(lit.at, Blocks.AIR.defaultBlockState(), 3);
    }

    static void clearAll() {
        for (Lit l : LIT.values()) clear(l);
        LIT.clear();
    }
}
