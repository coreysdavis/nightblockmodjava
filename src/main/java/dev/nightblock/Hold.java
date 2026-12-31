package dev.nightblock;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Hold to buy (0.153.0): players kept buying things by accident, so the vending machines (perks), the Amplifier, the
 * Hen House, the Mystery Box and the wall guns take F (or right-click) held for holdToBuyTicks before they charge.
 * A ring fills round a picture of it (HoldRing; until 0.178.0 a row of bars) with a tick at each step; let go early and nothing is bought. One hold buys once:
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

    /** Just before charging: true once held long enough; until then false, with the ring (HoldRing) showing how far along. */
    static boolean ready(ServerPlayer p, ItemStack icon) {
        return ready(p, icon, NbConfig.settings.holdToBuyTicks);
    }

    static boolean ready(ServerPlayer p, ItemStack icon, int need) {
        H h = HOLDS.get(p.getUUID());
        if (need <= 0 || h == null) return true;
        long held = h.last - h.start;
        if (held >= need) {
            show(p, icon, 2, need, need);
            return true;
        }
        h.waiting = true;
        show(p, icon, 1, (int) held, need);
        p.playNotifySound(SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.MASTER, 0.25F, 0.8F + 0.8F * held / need);
        return false;
    }

    /** How far along this player's hold is, 0 to 1, against need ticks (1: no hold going, or none needed). */
    static float progress(ServerPlayer p, int need) {
        H h = HOLDS.get(p.getUUID());
        return h == null || need <= 0 ? 1F : Math.min(1F, (h.last - h.start) / (float) need);
    }

    /** They look at something that wants the key held: the ring stands empty round it. cost: whether they can pay. */
    static void look(ServerPlayer p, ItemStack icon, int cost) {
        if (NbConfig.settings.holdToBuyTicks > 0 && !icon.isEmpty())
            show(p, icon, cost <= 0 || p.isCreative() || Game.emeralds(p) >= cost ? 0 : 3, 0, 1);
    }

    /** The same, paid for in something other than emeralds (the star stands' stars): canPay says whether they can. */
    static void look(ServerPlayer p, ItemStack icon, boolean canPay) {
        if (NbConfig.settings.holdToBuyTicks > 0 && !icon.isEmpty()) show(p, icon, canPay || p.isCreative() ? 0 : 3, 0, 1);
    }

    private static void show(ServerPlayer p, ItemStack icon, int state, int held, int need) {
        Net.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> p), new Net.HoldState((byte) state, (short) held, (short) need, icon));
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
                || b instanceof GunBoards.PostBlock || b instanceof ZoneGate.GateBlock || Press.is(st) || KeyForge.is(st) || (b instanceof Machines.BoxBlock && !(b instanceof AmmoCache.CacheBlock));
    }
}
