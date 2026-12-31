package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Draws the moving pieces of the props (PropMotion). Their models face north, as the props' own do. */
final class PropMotionClient implements BlockEntityRenderer<PropMotion.Tile> {
    private static final float PX = 1 / 16F;
    /** Pieces smaller than this many sixteenths (flames, fingers) are not drawn from further than FAR_SMALL blocks. */
    private static final float SMALL = 8;
    private static final int FAR_SMALL = 64, FAR = 160;

    private record Piece(String motion, char axis, float amp, float secs, float x, float y, float z, float size, float scale, ResourceLocation[] models, int[][] cells) {}

    private static final Map<String, List<Piece>> PIECES = new HashMap<>();
    private static final Map<String, Float> SIZE = new HashMap<>();

    static {
        for (Object[] r : MotionList.ALL) {
            float[] v = (float[]) r[3];
            String[] names = (String[]) r[4];
            ResourceLocation[] ids = new ResourceLocation[names.length];
            for (int i = 0; i < ids.length; i++) ids[i] = new ResourceLocation(Nightblock.MODID, "block/moving/" + names[i]);
            PIECES.computeIfAbsent((String) r[0], k -> new ArrayList<>())
                    .add(new Piece((String) r[1], (Character) r[2], v[0], v[1], v[2] * PX, v[3] * PX, v[4] * PX, v[5], v[6], ids, (int[][]) r[5]));
            SIZE.merge((String) r[0], v[5], Math::max);
        }
    }

    static void models(ModelEvent.RegisterAdditional e) {
        for (List<Piece> l : PIECES.values()) for (Piece p : l) for (ResourceLocation id : p.models) e.register(id);
    }

    /** A world from before 0.186.0 has these props without their Tiles, and without one the piece would not be drawn at all: made as the chunk comes in. */
    static void onChunk(ChunkEvent.Load e) {
        if (!(e.getLevel() instanceof net.minecraft.client.multiplayer.ClientLevel) || !(e.getChunk() instanceof LevelChunk c)) return;
        LevelChunkSection[] all = c.getSections();
        for (int i = 0; i < all.length; i++) {
            LevelChunkSection s = all[i];
            if (s.hasOnlyAir() || !s.maybeHas(st -> st.getBlock() instanceof PropMotion.Moving)) continue;
            int y0 = c.getSectionYFromSectionIndex(i) << 4;
            for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++)
                if (s.getBlockState(x, y, z).getBlock() instanceof PropMotion.Moving)
                    c.getBlockEntity(new BlockPos(c.getPos().getMinBlockX() + x, y0 + y, c.getPos().getMinBlockZ() + z), LevelChunk.EntityCreationType.IMMEDIATE);
        }
    }

    private static String name(BlockState st) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(st.getBlock());
        return id == null ? "" : id.getPath();
    }

    @Override
    public int getViewDistance() {
        return FAR;
    }

    @Override
    public boolean shouldRender(PropMotion.Tile be, Vec3 cam) {
        return Vec3.atCenterOf(be.getBlockPos()).closerThan(cam, SIZE.getOrDefault(name(be.getBlockState()), 0F) < SMALL ? FAR_SMALL : FAR);
    }

    /** A tall prop is often seen when the sixteen blocks its foot is in are not. */
    @Override
    public boolean shouldRenderOffScreen(PropMotion.Tile be) {
        return be.getBlockState().getBlock() instanceof Props.BigProp;
    }

    /** 0 to 1, the same for the same k: what a raven does this time. */
    private static float roll(float seed, int k) {
        double v = Math.sin(seed * 12.9898 + k * 78.233) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static Axis axis(char a) {
        return a == 'x' ? Axis.XP : a == 'y' ? Axis.YP : Axis.ZP;
    }

    @Override
    public void render(PropMotion.Tile be, float partial, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
        BlockState st = be.getBlockState();
        List<Piece> pieces = PIECES.get(name(st));
        if (be.getLevel() == null || pieces == null || !st.hasProperty(HorizontalDirectionalBlock.FACING)) return;
        boolean far = !Vec3.atCenterOf(be.getBlockPos()).closerThan(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), FAR_SMALL);
        Direction f = st.getValue(HorizontalDirectionalBlock.FACING);
        float t = (be.getLevel().getGameTime() % 240000 + partial) / 20;
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-(f.toYRot() + 180)));
        pose.translate(-0.5, 0, -0.5);
        int lastUp = 0, lit = light;
        for (int i = 0; i < pieces.size(); i++) {
            Piece p = pieces.get(i);
            if (far && p.size < SMALL) continue;
            int up = Math.max(0, Mth.floor(p.y - 0.05F));
            if (up != lastUp) {                                                              // the light up where the piece is
                int a = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().above(up));
                lit = LightTexture.pack(Math.max(LightTexture.block(a), LightTexture.block(light)), Math.max(LightTexture.sky(a), LightTexture.sky(light)));
                lastUp = up;
            } else if (up == 0) lit = light;
            pose.pushPose();
            pose.translate(p.x, p.y, p.z);
            move(p, pose, t, be.phase, be.phase + i * 1.7F);
            if (p.scale != 1) {                                                              // drawn small, about the middle of its block
                pose.scale(p.scale, p.scale, p.scale);
                pose.translate(-0.5, -0.5, -0.5);
            } else pose.translate(-p.x, -p.y, -p.z);
            for (int k = 0; k < p.models.length; k++) {
                int[] c = p.cells[k];
                pose.pushPose();
                pose.translate(c[0], c[1], c[2]);
                Minecraft mc = Minecraft.getInstance();
                BakedModel m = mc.getModelManager().getModel(p.models[k]);
                mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buf.getBuffer(Sheets.cutoutBlockSheet()), null, m, 1, 1, 1, lit, overlay, ModelData.EMPTY, null);
                pose.popPose();
            }
            pose.popPose();
        }
        pose.popPose();
    }

    /** prop: the whole prop's own phase; own: this piece's. */
    private static void move(Piece p, PoseStack pose, float t, float prop, float own) {
        float w = t * Mth.TWO_PI / p.secs + own;
        switch (p.motion) {
            case "hang" -> {
                float gust = p.amp * (0.65F + 0.35F * Mth.sin(t * 0.23F + prop));
                pose.mulPose(axis(p.axis).rotationDegrees(gust * Mth.sin(w)));
                pose.mulPose((p.axis == 'x' ? Axis.ZP : Axis.XP).rotationDegrees(gust * 0.45F * Mth.sin(w * 0.73F + 1)));
            }
            case "hinge" -> pose.mulPose(axis(p.axis).rotationDegrees(p.amp * (0.65F + 0.35F * Mth.sin(t * 0.23F + prop)) * Mth.sin(w)));
            case "spin" -> pose.mulPose(axis(p.axis).rotationDegrees(-360 * ((t / p.secs) % 1)));
            case "look" -> {
                float u = t / p.secs + own;
                int k = Mth.floor(u);
                float from = roll(own, k - 1) * 2 - 1, to = roll(own, k) * 2 - 1;
                pose.mulPose(axis(p.axis).rotationDegrees(p.amp * Mth.lerp(ease((u - k) * 3.5F), from, to)));
            }
            case "twitch" -> {
                float u = t / p.secs + own;
                int k = Mth.floor(u);
                if (roll(own, k) < 0.6F) pose.mulPose(axis(p.axis).rotationDegrees(p.amp * Mth.square(Mth.sin(Mth.PI * Mth.clamp((u - k) * 3, 0, 1)))));
            }
            case "tremble" -> {
                float u = t / p.secs + own;
                int k = Mth.floor(u);
                float in = (u - k) * p.secs / 0.8F;
                if (in < 1 && roll(own, k) < 0.5F) pose.mulPose(axis(p.axis).rotationDegrees(p.amp * Mth.sin(t * 48) * Mth.sin(Mth.PI * in)));
            }
            case "blink" -> {
                float u = t / p.secs + prop, in = (u - Mth.floor(u)) * p.secs / 0.22F;
                if (in < 1) pose.scale(1, 1 - p.amp * Mth.sin(Mth.PI * in), 1);
            }
            case "flame" -> {
                float n = 0.5F * Mth.sin(w) + 0.3F * Mth.sin(w * 2.7F + 1) + 0.2F * Mth.sin(w * 6.1F);
                pose.mulPose(Axis.ZP.rotationDegrees(p.amp * 18 * Mth.sin(w * 0.61F)));
                pose.scale(1 - p.amp * 0.35F * n, 1 + p.amp * n, 1 - p.amp * 0.35F * n);
            }
            case "breathe" -> pose.scale(1, 1 - p.amp * breath(t, p.secs, prop), 1);
            case "dip" -> pose.translate(0, -p.amp * PX * breath(t, p.secs, prop), 0);
            case "float" -> pose.translate(0, p.amp * PX * Mth.sin(w), 0);
            default -> {}
        }
    }

    private static float breath(float t, float secs, float prop) {
        return 0.5F - 0.5F * Mth.cos(t * Mth.TWO_PI / secs + prop);
    }
}
