package dev.nightblock;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderBlockScreenEffectEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 0.188.0: in the guardians' arenas, the flames of being on fire stay low on the screen, so they never hide the fight. */
@Mod.EventBusSubscriber(modid = "nightblock", value = Dist.CLIENT)
final class LowFire {
    private LowFire() {}

    @SubscribeEvent
    public static void onOverlay(RenderBlockScreenEffectEvent e) {
        if (e.getOverlayType() != RenderBlockScreenEffectEvent.OverlayType.FIRE) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.dimension().location().getPath().equals("guardians")) e.getPoseStack().translate(0.0F, -0.32F, 0.0F);
    }
}
