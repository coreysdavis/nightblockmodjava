package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Client only: shift + jump on a coffin board drops you through it, when there is ground below (0.47.0). */
public final class BoardDropClient {
    private BoardDropClient() {}

    private static boolean jumpWas;

    static void init() {
        MinecraftForge.EVENT_BUS.register(BoardDropClient.class);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        // Before the player moves this tick: a jump pressed now has not lifted them off the board yet.
        if (e.phase != TickEvent.Phase.START) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.screen != null) {
            jumpWas = false;
            return;
        }
        boolean jump = mc.options.keyJump.isDown();
        boolean pressed = jump && !jumpWas;
        jumpWas = jump;
        if (!pressed || !mc.options.keyShift.isDown() || !p.onGround() || p.isSpectator()) return;
        BlockPos b = Coffinwright.boardUnder(p);
        if (b == null) return;
        if (!Coffinwright.safeBelow(mc.level, b)) {
            p.displayClientMessage(Component.literal("Only the void under these boards - they hold you.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        Coffinwright.DROPPING.put(p.getUUID(), mc.level.getGameTime() + 20);
        Net.CHANNEL.sendToServer(new Net.BoardDrop());
    }
}
