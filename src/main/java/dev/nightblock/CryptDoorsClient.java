package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.data.ModelData;

/** What moves in the Crypt's doors (CryptDoors); the models are tools/make_undercroft.py's, front to the north, one block down. */
final class CryptDoorsClient implements BlockEntityRenderer<CryptDoors.Works> {
    private static final String[] PARTS = {"skull_door_left", "skull_door_right", "skull_door_jaw_left", "skull_door_jaw_right", "skull_door_eyes_left",
            "skull_door_eyes_right", "barred_arch_bars", "held_arch_bars", "held_arch_upper", "held_arch_fore", "held_arch_grip"};
    private static final float PX = 1 / 16F;

    static void models(ModelEvent.RegisterAdditional e) {
        for (String p : PARTS) e.register(id(p));
    }

    private static ResourceLocation id(String part) {
        return new ResourceLocation(Nightblock.MODID, "block/door/" + part);
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    private static float ease(float t, float from, float to) {
        float k = Mth.clamp((t - from) / (to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }

    @Override
    public void render(CryptDoors.Works be, float partial, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
        BlockState st = be.getBlockState();
        if (be.getLevel() == null || !(st.getBlock() instanceof CryptDoors.Door)) return;
        Direction f = st.getValue(Props.PropBlock.FACING);
        BlockPos middle = be.getBlockPos().above();
        // The brighter of its two sides: it stands in a wall, and one of them is often solid.
        int a = LevelRenderer.getLightColor(be.getLevel(), middle.relative(f)), b = LevelRenderer.getLightColor(be.getLevel(), middle);
        int lit = LightTexture.pack(Math.max(LightTexture.block(a), LightTexture.block(b)), Math.max(LightTexture.sky(a), LightTexture.sky(b)));
        float t = be.since(partial);
        pose.pushPose();
        pose.translate(0.5, 1, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-(f.toYRot() + 180)));
        pose.translate(-0.5, 0, -0.5);
        switch (be.name()) {
            case CryptDoors.SKULL -> {
                leaf("left", -9 * PX, -1, t, pose, buf, lit, overlay);
                leaf("right", 25 * PX, 1, t, pose, buf, lit, overlay);
                if (be.keyed && t < 17) key(be, t, partial, pose, buf, lit);
            }
            case CryptDoors.BARRED -> {
                if (t < CryptDoors.Works.TIME) {
                    // It jerks loose, then goes down notch by notch.
                    float k = Mth.clamp((t - 14) / (CryptDoors.Works.TIME - 16), 0, 1) * 9;
                    float down = (Mth.floor(k) + ease(k - Mth.floor(k), 0, 0.7F)) / 9;
                    pose.translate(t > 0 ? Mth.sin(t * 2.6F) * 0.25F * PX : 0, -down * 43 * PX, 0);
                    draw("barred_arch_bars", pose, buf, lit, overlay);
                }
            }
            default -> {
                draw("held_arch_bars", pose, buf, lit, overlay);
                arm(be.hide(partial), pose, buf, lit, overlay);
            }
        }
        pose.popPose();
    }

    /** The Skull Key goes crosswise between its teeth, and before the leaves part the skull has swallowed it (0.187.0). */
    private static void key(CryptDoors.Works be, float t, float partial, PoseStack pose, MultiBufferSource buf, int light) {
        pose.pushPose();
        pose.translate(8 * PX, -5.5F * PX, (1 + 3 * ease(t, 0, 4) + 6 * ease(t, 9, 16)) * PX);        // the models are one block down
        pose.mulPose(Axis.ZP.rotationDegrees(45 + 8 * Mth.sin(t * 1.3F) * ease(t, 3, 6)));          // crosswise in its teeth, and it bites
        pose.scale(0.6F, 0.6F, 0.6F);
        Minecraft.getInstance().getItemRenderer().renderStatic(new net.minecraft.world.item.ItemStack(ModContent.SKULL_KEY.get()), net.minecraft.world.item.ItemDisplayContext.NONE,
                light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, pose, buf, be.getLevel(), 0);
        pose.popPose();
    }

    private static void leaf(String side, float hinge, int way, float t, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
        pose.pushPose();
        pose.translate(hinge, 0, 10.5F * PX);
        pose.mulPose(Axis.YP.rotationDegrees(way * 94 * ease(t, 16, CryptDoors.Works.TIME)));
        pose.translate(-hinge, 0, -10.5F * PX);
        draw("skull_door_" + side, pose, buf, light, overlay);
        if (t > 8) draw("skull_door_eyes_" + side, pose, buf, LightTexture.FULL_BRIGHT, overlay);
        pose.translate(0, -4 * PX * ease(t, 0, 9), 0);
        draw("skull_door_jaw_" + side, pose, buf, light, overlay);
        pose.popPose();
    }

    /** The arm: it straightens, then is gone between the bars; coming back is the same thing, slowly. */
    private static void arm(float hide, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
        if (hide >= 1) return;
        light = LightTexture.pack((int) (LightTexture.block(light) * (1 - hide * 0.8F)), (int) (LightTexture.sky(light) * (1 - hide * 0.8F)));
        pose.pushPose();
        pose.translate(0, 0, ease(hide, 0, 0.6F) * 14 * PX);
        draw("held_arch_grip", pose, buf, light, overlay);
        pose.popPose();
        pose.pushPose();
        pose.translate(0, 0, ease(hide, 0.3F, 1) * 32 * PX);
        draw("held_arch_upper", pose, buf, light, overlay);
        pose.translate(0, 9.5F * PX, 5 * PX);
        pose.mulPose(Axis.XP.rotationDegrees(90 * ease(hide, 0, 0.45F)));
        pose.translate(0, -9.5F * PX, -5 * PX);
        draw("held_arch_fore", pose, buf, light, overlay);
        pose.popPose();
    }

    private static void draw(String part, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel m = mc.getModelManager().getModel(id(part));
        RenderType type = Sheets.cutoutBlockSheet();
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buf.getBuffer(type), null, m, 1, 1, 1, light, overlay, ModelData.EMPTY, null);
    }
}
