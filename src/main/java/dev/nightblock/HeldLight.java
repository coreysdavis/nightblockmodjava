package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A light that goes with you (0.172.0). Hold a torch, a lantern or anything else that shines, and the dark around you
 * lights up a little less than the thing itself would: an invisible light block rides at your head and moves when you
 * do, so it works with or without a shader. A child on a high assist (hidden, like the rest of it) carries a faint
 * glow of their own in the dark, torch or not.
 *
 * Only ever placed in air, never on the home block or a source block, and taken away again when you move, stop
 * holding it, go down, leave or the server stops.
 */
final class HeldLight {
    private HeldLight() {}

    private static final Map<UUID, BlockPos> AT = new HashMap<>();
    private static final Map<UUID, ServerLevel> IN = new HashMap<>();

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 2 != 0) return;
        GameState gs = GameState.get(server);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            int want = want(p, gs);
            BlockPos old = AT.get(p.getUUID());
            ServerLevel oldLevel = IN.get(p.getUUID());
            ServerLevel level = p.serverLevel();
            BlockPos spot = want > 0 ? spot(level, gs, p, old) : null;
            if (old != null && (spot == null || !old.equals(spot) || oldLevel != level)) {
                clear(oldLevel, old);
                AT.remove(p.getUUID());
                IN.remove(p.getUUID());
                old = null;
            }
            if (spot == null) continue;
            BlockState now = level.getBlockState(spot);
            if (old == null || !now.is(Blocks.LIGHT) || now.getValue(LightBlock.LEVEL) != want) {
                level.setBlock(spot, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, want), 3);
                AT.put(p.getUUID(), spot);
                IN.put(p.getUUID(), level);
            }
        }
        // Players who left without a logout event (a crash of theirs): put their lights out too.
        AT.keySet().removeIf(id -> {
            if (server.getPlayerList().getPlayer(id) != null) return false;
            clear(IN.remove(id), AT.get(id));
            return true;
        });
    }

    /** How bright this player's light should be: 0 for none. */
    private static int want(ServerPlayer p, GameState gs) {
        NbConfig.Settings s = NbConfig.settings;
        if (!p.isAlive() || p.isSpectator()) return 0;
        GameState.RunPlayer rp = gs.players.get(p.getUUID());
        if (rp != null && rp.downed) return 0;
        int n = 0;
        if (s.heldLight) n = Math.max(shine(p.getMainHandItem()), shine(p.getOffhandItem())) - (Dungeon.inside(gs, p.getX(), p.getY(), p.getZ()) != null ? 0 : s.heldLightDim);   // all of it down in the Crypt
        int assist = Profiles.get(p).assist;
        if (s.assistGlowLevel > 0 && assist >= s.assistGlowLevel) n = Math.max(n, s.assistGlowLight);
        return Math.max(0, Math.min(15, n));
    }

    private static int shine(ItemStack st) {
        if (st.isEmpty() || !(st.getItem() instanceof BlockItem bi)) return 0;
        return bi.getBlock().defaultBlockState().getLightEmission();
    }

    /** At the head if there is room, else at the feet; the same place as before if it is still good. */
    private static BlockPos spot(ServerLevel level, GameState gs, ServerPlayer p, BlockPos old) {
        BlockPos feet = p.blockPosition(), head = feet.above();
        for (BlockPos q : new BlockPos[]{head, feet}) {
            if (q.equals(gs.origin) || Structures.isSource(gs, q)) continue;
            BlockState st = level.getBlockState(q);
            if (st.isAir() || q.equals(old) && st.is(Blocks.LIGHT)) return q;
        }
        // In a shaft of daylight, which stays as it is (at night it gives nothing): just beside it.
        if (level.getBlockState(head).is(CryptBlocks.SHAFT.get())) for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            BlockPos q = head.relative(d);
            BlockState st = level.getBlockState(q);
            if (st.isAir() || q.equals(old) && st.is(Blocks.LIGHT)) return q;
        }
        return null;
    }

    private static void clear(ServerLevel level, BlockPos at) {
        if (level == null || at == null || !level.isLoaded(at)) return;
        if (level.getBlockState(at).is(Blocks.LIGHT)) level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
    }

    static void forget(ServerPlayer p) {
        BlockPos at = AT.remove(p.getUUID());
        clear(IN.remove(p.getUUID()), at);
    }

    static void clearAll() {
        for (UUID id : AT.keySet()) clear(IN.get(id), AT.get(id));
        AT.clear();
        IN.clear();
    }
}
