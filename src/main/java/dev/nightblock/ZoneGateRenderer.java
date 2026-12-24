package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.data.ModelData;

/** The moving parts of a zone's gate (ZoneGate): the lock falls, then the two leaves swing away into the zone. */
final class ZoneGateRenderer implements BlockEntityRenderer<ZoneGate.Leaves> {
    private static final String[] PARTS = {"left", "right", "lock"};

    static void models(ModelEvent.RegisterAdditional e) {
        for (ZoneGate.Style s : ZoneGate.Style.values()) for (String p : PARTS) e.register(id(s, p));
    }

    private static ResourceLocation id(ZoneGate.Style s, String part) {
        return new ResourceLocation(Nightblock.MODID, "block/gate/" + s.getSerializedName() + "_" + part);
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public void render(ZoneGate.Leaves be, float partial, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
        BlockState st = be.getBlockState();
        if (be.getLevel() == null || !st.is(ZoneGate.BLOCK.get())) return;
        ZoneGate.Style style = st.getValue(ZoneGate.STYLE);
        float t = be.since(partial);
        int lit = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().above());
        pose.pushPose();
        pose.translate(0.5, 1, 0.5);        // the models of the leaves start one block up
        pose.mulPose(Axis.YP.rotationDegrees(-st.getValue(ZoneGate.FACING).toYRot()));
        pose.translate(-0.5, 0, -0.5);
        float swing = Mth.clamp((t - 8) / (ZoneGate.Leaves.TIME - 8), 0, 1);
        swing = swing * swing * (3 - 2 * swing) * 100;
        leaf(id(style, "left"), -1, -1 + 0.03F, -swing, pose, buf, lit, overlay);
        leaf(id(style, "right"), 0.5F, 2 - 0.03F, swing, pose, buf, lit, overlay);
        if (t < 10) {
            float f = t / 10;
            pose.translate(0, -1.4F * f * f, 0);
            draw(id(style, "lock"), pose, buf, lit, overlay);
        }
        pose.popPose();
    }

    private static void leaf(ResourceLocation id, float x, float hinge, float angle, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
        pose.pushPose();
        pose.translate(hinge, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(angle));
        pose.translate(x - hinge, 0, -0.5);
        draw(id, pose, buf, light, overlay);
        pose.popPose();
    }

    private static void draw(ResourceLocation id, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel m = mc.getModelManager().getModel(id);
        RenderType type = Sheets.cutoutBlockSheet();
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buf.getBuffer(type), null, m, 1, 1, 1, light, overlay, ModelData.EMPTY, null);
    }
}
