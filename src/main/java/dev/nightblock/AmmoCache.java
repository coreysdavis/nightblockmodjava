package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/**
 * The Ammo Cache (0.107.0): an army crate that wanders like the Mystery Box. At every nightfall it turns up on another
 * island and its lid opens; until dawn each player can fill every gun they carry at it, once, for nothing. By day it is
 * shut. So a night has a place worth crossing the dark for.
 */
final class AmmoCache {
    private AmmoCache() {}

    /** Its spots on an island, from the middle; the Mystery Box has 2, 0. */
    private static final int[][] SLOTS = {{0, 2}, {-2, 0}, {1, 2}, {-2, 1}, {2, 1}, {3, 1}, {-3, 1}};

    public static class CacheBlock extends Machines.BoxBlock {
        CacheBlock(Properties props) {
            super(props);
        }

        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) fill(sl, sp, pos, state);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    private static boolean here(ServerLevel level, GameState gs) {
        return gs.cache != null && level.getBlockState(gs.cache).is(ModContent.AMMO_CACHE.get());
    }

    static String hint(GameState gs, ServerPlayer p, BlockState st) {
        if (!st.getValue(CacheBlock.OPEN)) return "Ammo Cache: opens at nightfall, on another island";
        GameState.RunPlayer rp = gs.players.get(p.getUUID());
        if (rp != null && rp.cacheNight == gs.round + 1) return "Ammo Cache: you have had yours for tonight";
        return "Ammo Cache: fill every gun, free, once a night: press F";
    }

    private static void fill(ServerLevel level, ServerPlayer p, BlockPos pos, BlockState state) {
        GameState gs = GameState.get(level);
        GameState.RunPlayer rp = gs.players.get(p.getUUID());
        if (rp == null || p.isSpectator()) return;
        if (!state.getValue(CacheBlock.OPEN)) {
            Machines.refuse(p, "It opens at nightfall.");
            return;
        }
        if (rp.cacheNight == gs.round + 1) {
            Machines.refuse(p, "You have had yours for tonight.");
            return;
        }
        // Nothing to fill: it is not used up for that.
        boolean any = false, gun = false;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (!Weapons.isWeapon(st)) continue;
            gun = true;
            ItemStack was = st.copy();
            Weapons.refill(st);
            any |= !ItemStack.matches(was, st);
        }
        if (!any) {
            Machines.refuse(p, gun ? "Your guns are full." : "You have no gun to fill.");
            return;
        }
        rp.cacheNight = gs.round + 1;
        gs.setDirty();
        level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_IRON, SoundSource.BLOCKS, 1.0F, 0.8F);
        level.playSound(null, pos, SoundEvents.CROSSBOW_LOADING_END, SoundSource.BLOCKS, 1.0F, 0.9F);
        level.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 16, 0.4, 0.2, 0.4, 0.5);
        p.displayClientMessage(net.minecraft.network.chat.Component.literal("Every gun filled").withStyle(ChatFormatting.AQUA), true);
    }

    /** Nightfall: somewhere else, and open. */
    static void dusk(ServerLevel level, GameState gs) {
        NbConfig.Settings s = NbConfig.settings;
        if (!s.ammoCache || gs.round < s.ammoCacheAfterNight) return;
        BlockPos from = here(level, gs) ? gs.cache : null;
        List<Machines.Place> places = List.of();
        for (int[] slot : SLOTS) {
            places = Machines.places(level, gs, from, slot);
            // Another island than the last one, if there is one; and home only when nothing else will do.
            String at = from == null ? "" : where(gs, from);
            if (from != null) places.removeIf(p -> p.pos().equals(from) || (p.home() ? "Home" : p.where()).equals(at));
            if (places.stream().anyMatch(p -> !p.home())) places.removeIf(Machines.Place::home);
            if (!places.isEmpty()) break;
        }
        if (from != null) {
            if (places.isEmpty()) {
                open(level, gs, true);
                return;
            }
            level.sendParticles(ParticleTypes.CLOUD, from.getX() + 0.5, from.getY() + 0.5, from.getZ() + 0.5, 20, 0.4, 0.4, 0.4, 0.05);
            level.setBlock(from, Blocks.AIR.defaultBlockState(), 3);
        }
        gs.cache = null;
        gs.setDirty();
        if (places.isEmpty()) return;
        Machines.Place to = places.get(Game.RNG.nextInt(places.size()));
        Machines.put(level, to.pos(), ModContent.AMMO_CACHE.get(), Machines.facingTowards(to.pos(), to.home() ? to.pos().north() : gs.origin));
        gs.cache = to.pos();
        open(level, gs, true);
        Notices.all(level, Notices.card(ModContent.AMMO_CACHE.get(), ChatFormatting.GREEN, "Ammo Cache", (to.home() ? "At home" : "On " + to.where()) + ", until dawn. Free, once each.", "").map().at(to.pos()));
    }

    private static String where(GameState gs, BlockPos p) {
        if (WorldMap.under(gs, p, "Home")) return "Home";
        for (GameState.Island i : gs.islands) if (WorldMap.under(gs, p, i.name)) return i.name;
        return "";
    }

    /** Dawn: the lid comes down. */
    static void dawn(ServerLevel level, GameState gs) {
        open(level, gs, false);
    }

    private static void open(ServerLevel level, GameState gs, boolean open) {
        if (!here(level, gs)) return;
        level.setBlock(gs.cache, level.getBlockState(gs.cache).setValue(CacheBlock.OPEN, open), 3);
        level.playSound(null, gs.cache, open ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1.2F, 0.7F);
    }

    static void clear(ServerLevel level, GameState gs) {
        if (here(level, gs)) level.setBlock(gs.cache, Blocks.AIR.defaultBlockState(), 3);
        gs.cache = null;
    }
}
