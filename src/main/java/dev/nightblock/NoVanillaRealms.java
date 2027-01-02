package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 0.190.0: the run is the whole world. A Nether portal frame never lights (obsidian stays a wall block), and nothing
 * (players, mobs or thrown things) goes to the Nether or the End. Creative and spectator players still can, for testing.
 * Anyone who logs in while still in one (from before this) is sent back to their island.
 * Nightblock's own realms (the guardians', the Moon's, the arena) are untouched.
 */
@Mod.EventBusSubscriber(modid = "nightblock")
final class NoVanillaRealms {
    private NoVanillaRealms() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPortal(BlockEvent.PortalSpawnEvent e) {
        e.setCanceled(true);
        if (e.getLevel() instanceof Level level && !level.isClientSide)
            for (Player p : level.getEntitiesOfClass(Player.class, new net.minecraft.world.phys.AABB(e.getPos()).inflate(6)))
                p.displayClientMessage(Component.literal("The frame stays dark. Nothing out there will answer.").withStyle(ChatFormatting.DARK_GRAY), true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTravel(EntityTravelToDimensionEvent e) {
        if (e.getDimension() != Level.NETHER && e.getDimension() != Level.END) return;
        if (e.getEntity() instanceof ServerPlayer p && (p.isCreative() || p.isSpectator())) return;
        e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.isCreative() || p.isSpectator()) return;
        if (p.level().dimension() != Level.NETHER && p.level().dimension() != Level.END) return;
        GameState gs = GameState.get(p.server);
        if (!gs.initialized) return;
        Nightblock.LOG.info("Nightblock: {} was in {}; back to the island", p.getGameProfile().getName(), p.level().dimension().location());
        Game.toIsland(p, p.server.overworld(), gs);
    }
}
