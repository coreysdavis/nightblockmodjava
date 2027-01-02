package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/**
 * Client (0.190.0): a pickup's name, with its countdown, floats over the pickup, not across it. Minecraft puts an
 * item's name just over its little box, and the pickups' models are far bigger than an item, so the model covered the
 * middle of it ("One-   0:24").
 */
@Mod.EventBusSubscriber(modid = "nightblock", value = Dist.CLIENT)
public final class PickupLabels {
    private PickupLabels() {}

    /** How far over the item's own box the name goes, in blocks. */
    private static final float ABOVE = 0.6F;

    /** One of Nightblock's pickups (PickupGlowMixin draws them fully lit). */
    public static boolean pickup(ItemEntity item) {
        return item.getItem().hasTag() && item.getItem().getTag().contains(Powerups.TAG);
    }

    @SubscribeEvent
    public static void onNameTag(RenderNameTagEvent e) {
        if (!(e.getEntity() instanceof ItemEntity item) || !pickup(item)) return;
        e.setResult(Event.Result.DENY);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.distanceToSqr(item) > 64 * 64) return;
        Component name = e.getContent();
        PoseStack pose = e.getPoseStack();
        pose.pushPose();
        pose.translate(0, item.getBbHeight() + 0.5F + ABOVE, 0);
        pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(-0.025F, -0.025F, 0.025F);
        Matrix4f m = pose.last().pose();
        Font font = mc.font;
        float x = -font.width(name) / 2F;
        int back = (int) (mc.options.getBackgroundOpacity(0.25F) * 255F) << 24;
        font.drawInBatch(name, x, 0, 0x20FFFFFF, false, m, e.getMultiBufferSource(), Font.DisplayMode.SEE_THROUGH, back, e.getPackedLight());
        font.drawInBatch(name, x, 0, -1, false, m, e.getMultiBufferSource(), Font.DisplayMode.NORMAL, 0, e.getPackedLight());
        pose.popPose();
    }
}
