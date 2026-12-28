package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** A Spitter's puddle: one splat laid over the blocks under it, up and down steps, and cut off at an edge. Client only. */
final class GooRenderer extends EntityRenderer<Goo.Puddle> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(Nightblock.MODID, "textures/entity/goo_puddle.png"), GREEN = new ResourceLocation(Nightblock.MODID, "textures/entity/bile_puddle.png");

    GooRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public ResourceLocation getTextureLocation(Goo.Puddle p) {
        return p.green() ? GREEN : TEXTURE;
    }

    @Override
    public void render(Goo.Puddle g, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = g.tickCount + partial;
        float grow = Mth.clamp(age / 6F, 0.15F, 1F);
        float r = g.radius() * grow * (1 + 0.02F * Mth.sin(age * 0.25F)) * 1.12F;
        int alpha = (int) (235 * Mth.clamp((g.life() - age) / 25F, 0F, 1F));
        if (alpha <= 4) return;
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(getTextureLocation(g)));
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        // It gives off a little light of its own, so it can be seen in the dark.
        int lit = Math.max(light & 0xFFFF, 0x90) | light & 0xFFFF0000;
        double gx = g.getX(), gy = g.getY(), gz = g.getZ();
        for (int x = Mth.floor(gx - r); x <= Mth.floor(gx + r); x++) for (int z = Mth.floor(gz - r); z <= Mth.floor(gz + r); z++) {
            float top = top(g, x, z);
            if (Float.isNaN(top)) continue;
            float x0 = (float) Math.max(x - gx, -r), x1 = (float) Math.min(x + 1 - gx, r), z0 = (float) Math.max(z - gz, -r), z1 = (float) Math.min(z + 1 - gz, r);
            if (x1 <= x0 || z1 <= z0) continue;
            float y = (float) (top - gy) + 0.02F;
            corner(out, m, n, x0, y, z0, r, alpha, lit);
            corner(out, m, n, x0, y, z1, r, alpha, lit);
            corner(out, m, n, x1, y, z1, r, alpha, lit);
            corner(out, m, n, x1, y, z0, r, alpha, lit);
        }
    }

    private static void corner(VertexConsumer out, Matrix4f m, Matrix3f n, float x, float y, float z, float r, int alpha, int light) {
        out.vertex(m, x, y, z).color(255, 255, 255, alpha).uv(0.5F + x / (2 * r), 0.5F + z / (2 * r)).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light).normal(n, 0, 1, 0).endVertex();
    }

    /** The ground the splat lies on in that column: within a block of the middle's, or none. */
    private static float top(Goo.Puddle g, int x, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int y = Mth.floor(g.getY() + 0.01);
        for (int dy = 1; dy >= -2; dy--) {
            p.set(x, y + dy, z);
            VoxelShape s = g.level().getBlockState(p).getCollisionShape(g.level(), p);
            if (s.isEmpty()) continue;
            double top = p.getY() + s.max(Direction.Axis.Y);
            return Math.abs(top - g.getY()) <= 1.05 ? (float) top : Float.NaN;
        }
        return Float.NaN;
    }
}
