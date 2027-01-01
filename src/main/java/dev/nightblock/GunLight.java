package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The gun flashlight (0.174.0). A gun with nightblock:gun_flashlight in its laser slot, held in the main hand, lights
 * what it points at: a bright pool where the look ray meets a block (or at the end of its reach), and a dimmer one
 * half way there, so the beam reads as a beam. Invisible light blocks, as HeldLight's, so everyone sees it, with or
 * without a shader.
 *
 * Only ever placed in air, never on the home block or a source block, and taken away again when the aim moves, the
 * gun goes away, its owner goes down, leaves, or the server stops.
 *
 * Its key (N, FlashClient) turns it off and on again. Every client is told whose flashlight is lit, so it can draw the
 * round spot of each beam where it lands (FlashClient), its own and its allies'.
 *
 * 0.189.0: a player whose client runs Nightblock Lite or High, in first person, has the shader draw their own beam as
 * a smooth cone (FlashClient, program/world.fsh.glsl), and says so: no light blocks are placed for them then. The
 * blocks came out in square patches, left dark spots on props and doors and jumped as the aim moved. Their allies
 * still see the round spot where the beam lands.
 */
final class GunLight {
    private GunLight() {}

    static final ResourceLocation FLASHLIGHT = new ResourceLocation(Nightblock.MODID, "gun_flashlight");
    /** How far it reaches, the pool's light and the beam's. */
    static final double REACH = 28;
    static final int POOL = 15, BEAM = 8;

    private record Lit(ServerLevel level, List<BlockPos> at) {}

    private static final Map<UUID, Lit> LIT = new HashMap<>();
    /** Who has switched theirs off. Kept for the server's life, so it stays off across deaths and nights. */
    private static final java.util.Set<UUID> OFF = new java.util.HashSet<>();
    /** Whose beam was lit at the last tick, as the clients were last told. */
    private static java.util.Set<UUID> told = new java.util.HashSet<>();
    /** Whose own client draws their beam with the shader (Net.FlashShader): no light blocks for them. */
    private static final java.util.Set<UUID> SHADER = new java.util.HashSet<>();

    static void shader(ServerPlayer p, boolean on) {
        if (on) SHADER.add(p.getUUID());
        else SHADER.remove(p.getUUID());
    }

    /** The key: off if it was on, on if it was off. Only says so while a flashlight is fitted. */
    static void toggle(ServerPlayer p) {
        if (!FLASHLIGHT.equals(Gunsmith.fittedIn(p.getMainHandItem(), "LASER"))) return;
        boolean off = !OFF.remove(p.getUUID());
        if (off) OFF.add(p.getUUID());
        p.displayClientMessage(net.minecraft.network.chat.Component.literal(off ? "Flashlight off" : "Flashlight on")
                .withStyle(net.minecraft.ChatFormatting.GRAY), true);
        p.serverLevel().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.LEVER_CLICK,
                net.minecraft.sounds.SoundSource.PLAYERS, 0.35F, off ? 1.4F : 1.8F);
    }

    /** Someone joined: everyone hears again whose beams are lit. */
    static void resend() {
        told = new java.util.HashSet<>(java.util.Set.of(new UUID(0, 0)));
    }

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 2 != 0) return;
        GameState gs = GameState.get(server);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            ServerLevel level = p.serverLevel();
            Lit old = LIT.get(p.getUUID());
            List<BlockPos> want = on(p, gs) && !SHADER.contains(p.getUUID()) ? spots(level, gs, p, old) : List.of();
            if (old != null && old.level == level && old.at.equals(want)) continue;
            if (old != null) clear(old);
            LIT.remove(p.getUUID());
            if (want.isEmpty()) continue;
            for (int i = 0; i < want.size(); i++) {
                int n = i == 0 ? Math.max(7, Math.min(13, (int) Math.round(6 + Math.sqrt(want.get(i).distToCenterSqr(p.getEyePosition())) * 0.3))) : BEAM;
                level.setBlock(want.get(i), Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, n), 3);
            }
            LIT.put(p.getUUID(), new Lit(level, want));
        }
        LIT.keySet().removeIf(id -> {
            if (server.getPlayerList().getPlayer(id) != null) return false;
            clear(LIT.get(id));
            return true;
        });
        java.util.Set<UUID> now = new java.util.HashSet<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) if (on(p, gs)) now.add(p.getUUID());
        if (!now.equals(told)) {
            told = now;
            Net.CHANNEL.send(net.minecraftforge.network.PacketDistributor.ALL.noArg(), new Net.FlashLit(new ArrayList<>(now)));
        }
    }

    private static boolean on(ServerPlayer p, GameState gs) {
        if (!p.isAlive() || p.isSpectator()) return false;
        GameState.RunPlayer rp = gs.players.get(p.getUUID());
        if (rp != null && rp.downed) return false;
        if (OFF.contains(p.getUUID())) return false;
        ItemStack gun = p.getMainHandItem();
        return FLASHLIGHT.equals(Gunsmith.fittedIn(gun, "LASER"));
    }

    /** The pool first, then the beam (when the pool is far enough away for a beam to show). */
    private static List<BlockPos> spots(ServerLevel level, GameState gs, ServerPlayer p, Lit old) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(REACH)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        double dist = hit.getType() == HitResult.Type.MISS ? REACH : hit.getLocation().distanceTo(eye);
        List<BlockPos> out = new ArrayList<>();
        // Step back from the hit until the light has an air block to sit in.
        for (double d = dist - 0.3; d > 1.5; d -= 0.5) {
            BlockPos q = BlockPos.containing(eye.add(look.scale(d)));
            if (fits(level, gs, q, old)) {
                out.add(q);
                break;
            }
        }
        if (out.isEmpty()) return out;
        if (dist > 9) {
            BlockPos mid = BlockPos.containing(eye.add(look.scale(dist * 0.5)));
            if (!mid.equals(out.get(0)) && fits(level, gs, mid, old)) out.add(mid);
        }
        return out;
    }

    private static boolean fits(ServerLevel level, GameState gs, BlockPos q, Lit old) {
        if (!level.isLoaded(q) || q.equals(gs.origin) || Structures.isSource(gs, q)) return false;
        BlockState st = level.getBlockState(q);
        // Only plain air, or a light of this beam's own: other lights (the shops', a structure's) are left alone.
        return st.isAir() || st.is(Blocks.LIGHT) && old != null && old.level == level && old.at.contains(q);
    }

    private static void clear(Lit lit) {
        if (lit == null) return;
        for (BlockPos at : lit.at) {
            if (lit.level.isLoaded(at) && lit.level.getBlockState(at).is(Blocks.LIGHT)) {
                lit.level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    static void forget(ServerPlayer p) {
        SHADER.remove(p.getUUID());
        clear(LIT.remove(p.getUUID()));
    }

    static void clearAll() {
        for (Lit l : LIT.values()) clear(l);
        LIT.clear();
    }
}
