package dev.nightblock;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Hold to buy (0.148.0): players kept buying things by accident, so the vending machines (perks), the Amplifier, the
 * Hen House, the Mystery Box and the wall guns take F (or right-click) held for holdToBuyTicks before they charge.
 * A bar fills in the action bar with a tick at each step; let go early and nothing is bought. One hold buys once:
 * keep holding and nothing more happens until you let go and press again.
 *
 * How a hold is seen: a held right-click uses the block again every 4 ticks by itself; TaCZ's F (interact) key does
 * not, so ClientHooks.holdInteract sends the same uses while F is held on one of these blocks. Each use comes here as
 * press(); uses more than GAP ticks apart, or at another block, start a new hold. The machine's own code calls
 * ready() just before it would charge (after its refusals: being short of emeralds is said at once, without a hold),
 * and after() when it is done.
 */
final class Hold {
    private static final int GAP = 8;
    private static final Map<UUID, H> HOLDS = new HashMap<>();

    private static final class H {
        final BlockPos pos;
        final long start;
        long last;
        boolean finished, waiting;

        H(BlockPos pos, long now) {
            this.pos = pos;
            this.start = now;
            this.last = now;
        }
    }

    private Hold() {
    }

    /** A use of the block at pos. False when this hold has already bought (or been refused): then do nothing. */
    static boolean press(ServerPlayer p, BlockPos pos) {
        long now = p.serverLevel().getGameTime();
        H h = HOLDS.get(p.getUUID());
        if (h == null || !h.pos.equals(pos) || now - h.last > GAP || now < h.last) {
            h = new H(pos.immutable(), now);
            HOLDS.put(p.getUUID(), h);
        }
        h.last = now;
        h.waiting = false;
        return !h.finished;
    }

    /** Just before charging: true once held long enough; until then false, with the bar showing how far along. */
    static boolean ready(ServerPlayer p, String what) {
        int need = NbConfig.settings.holdToBuyTicks;
        H h = HOLDS.get(p.getUUID());
        if (need <= 0 || h == null) return true;
        long held = h.last - h.start;
        if (held >= need) return true;
        h.waiting = true;
        int steps = 10, done = (int) Math.min(steps, held * steps / need);
        p.displayClientMessage(Component.literal("Hold to buy " + what + "  ").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal("|".repeat(done * 2)).withStyle(ChatFormatting.GREEN))
                .append(Component.literal("|".repeat((steps - done) * 2)).withStyle(ChatFormatting.DARK_GRAY)), true);
        p.playNotifySound(SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.MASTER, 0.25F, 0.8F + 0.8F * held / need);
        return false;
    }

    /** When the machine is done with this use: unless it is still waiting for the hold, this hold is spent. */
    static void after(ServerPlayer p) {
        H h = HOLDS.get(p.getUUID());
        if (h != null && !h.waiting) h.finished = true;
    }

    /** Is this player part-way through a hold just now (the hints leave the action bar to the bar)? */
    static boolean busy(ServerPlayer p) {
        H h = HOLDS.get(p.getUUID());
        return h != null && h.waiting && !h.finished && p.serverLevel().getGameTime() - h.last <= GAP;
    }

    static void forget(ServerPlayer p) {
        HOLDS.remove(p.getUUID());
    }

    /** The blocks a held F is repeated on (ClientHooks.holdInteract). */
    static boolean buys(BlockState st) {
        Block b = st.getBlock();
        return b instanceof Machines.MachineBlock || b instanceof Machines.TopBlock || b instanceof GunBoards.BoardBlock
                || b instanceof GunBoards.PostBlock || (b instanceof Machines.BoxBlock && !(b instanceof AmmoCache.CacheBlock));
    }
}
