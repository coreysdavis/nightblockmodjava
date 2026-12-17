package dev.nightblock;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Client side of hold-to-revive. Never loaded on a dedicated server.
 * The revive key is whatever the inventory key is bound to (E by default). While you stand at a downed
 * teammate, holding it revives them and the inventory is kept from opening; everywhere else E is untouched.
 */
public final class ClientHooks {
    private ClientHooks() {}

    private static boolean near;
    private static boolean sentHeld;
    private static int hintTick;
    /** Set by a reach-around placement and kept while the use key stays held: holding right-click keeps bridging. */
    private static boolean bridging;

    static void init() {
        MinecraftForge.EVENT_BUS.register(ClientHooks.class);
    }

    static void setNear(boolean value) {
        near = value;
    }

    public static String debugState() {
        return "reviveNear=" + near + " reviveKeySent=" + sentHeld;
    }

    private static boolean keyDown(Minecraft mc) {
        if (mc.options.keyInventory.isDown()) return true;
        InputConstants.Key key = mc.options.keyInventory.getKey();
        if (key.getType() != InputConstants.Type.KEYSYM || key.getValue() < 0) return false;
        return InputConstants.isKeyDown(mc.getWindow().getWindow(), key.getValue());
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (!mc.options.keyUse.isDown()) bridging = false;
        if (mc.player == null || mc.getConnection() == null) {
            near = false;
            sentHeld = false;
            return;
        }
        boolean held = near && mc.screen == null && keyDown(mc);
        if (held != sentHeld) {
            sentHeld = held;
            Net.CHANNEL.sendToServer(new Net.ReviveKey(held));
        }
        if (near && !held && mc.screen == null && ++hintTick % 20 == 0) {
            String key = mc.options.keyInventory.getTranslatedKeyMessage().getString().toUpperCase();
            mc.gui.setOverlayMessage(Component.literal("Hold [" + key + "] to revive").withStyle(ChatFormatting.YELLOW), false);
        }
    }

    /**
     * Reach-around placement (see Building): with a block in hand, aiming past the edge you stand at into empty air,
     * right-click asks the server to put the block against the side of the block under your feet.
     */
    @SubscribeEvent
    public static void onUseKey(InputEvent.InteractionKeyMappingTriggered e) {
        if (!e.isUseItem() || e.getHand() != InteractionHand.MAIN_HAND) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || p.isSpectator() || mc.getConnection() == null) return;
        if (!(p.getMainHandItem().getItem() instanceof BlockItem)) return;
        if (p.getXRot() < 10.0F) return; // aiming down past the edge, not at the sky
        BlockPos support = p.getOnPos();
        if (mc.level.getBlockState(support).getCollisionShape(mc.level, support).isEmpty()) return;
        boolean miss = mc.hitResult == null || mc.hitResult.getType() == HitResult.Type.MISS;
        // While bridging, aiming at the top of a block at your own level (the one just laid) continues the bridge
        // instead of stacking a block on it.
        boolean continuing = bridging && mc.hitResult instanceof BlockHitResult bh && bh.getType() == HitResult.Type.BLOCK
                && bh.getDirection() == Direction.UP && bh.getBlockPos().getY() == support.getY();
        if (!miss && !continuing) return;
        Direction dir = p.getDirection();
        BlockPos target = support.relative(dir);
        if (mc.level.getBlockState(target).canBeReplaced()) {
            Net.CHANNEL.sendToServer(new Net.ReachPlace(target, dir));
            bridging = true;
            e.setSwingHand(true);
        } else if (!continuing) {
            return;
        }
        // Walking onto the block just laid: do nothing this click rather than stack a block in your way.
        e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening e) {
        if (near && e.getNewScreen() instanceof EffectRenderingInventoryScreen<?>) e.setCanceled(true);
    }
}
