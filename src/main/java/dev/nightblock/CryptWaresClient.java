package dev.nightblock;

import net.minecraft.world.entity.Display;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client only: somebody who has turned to stone (CryptWares.Effigy) is the statue standing where they stood, and nothing else. */
@Mod.EventBusSubscriber(modid = Nightblock.MODID, value = Dist.CLIENT)
final class CryptWaresClient {
    private CryptWaresClient() {}

    @SubscribeEvent
    public static void onRender(RenderPlayerEvent.Pre e) {
        for (Display.BlockDisplay d : e.getEntity().level().getEntitiesOfClass(Display.BlockDisplay.class, e.getEntity().getBoundingBox().inflate(1))) {
            double dx = d.getX() + 0.5 - e.getEntity().getX(), dz = d.getZ() + 0.5 - e.getEntity().getZ();
            if (dx * dx + dz * dz > 0.09) continue;
            var s = d.renderState() == null ? null : d.blockRenderState();
            if (s != null && s.blockState().is(CryptWares.STATUE_BLOCK.get())) {
                e.setCanceled(true);
                return;
            }
        }
    }
}
