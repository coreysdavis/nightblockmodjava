package dev.nightblock;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Client only: the gun flashlight's key and its round spot (0.174.0). The server lights the place (GunLight); this
 * draws the beam's own shape there: a round spot with a hot middle and a faint ring, cast like a slide from a
 * projector onto whatever the beam reaches - a wall, the floor, round a corner, over a step - so it bends over the
 * blocks as real light does and stops where they shadow it. It brightens what is under it rather than painting over
 * it, so a dark wall stays dark stone, only lit.
 *
 * Every lit beam is drawn, ours and our allies' (the server says whose are lit). Each tick a fan of rays from the gun
 * finds the block faces the beam falls on; each frame they are drawn with the spot projected onto them.
 *
 * 0.189.0: under Nightblock Lite or High, in first person, our own beam is the shader's instead (shaderBeam): a smooth
 * cone of light from the eye that lights props, doors and monsters. The shader hears of it through Oculus's
 * heldItemId (OculusHeldMixin sets it to FLASH_ID); the server places no light blocks for us then (Net.FlashShader).
 */
public final class FlashClient {
    private FlashClient() {}

    static final KeyMapping KEY = new KeyMapping("key.nightblock.flashlight", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, "key.categories.nightblock");
    private static final ResourceLocation SPOT = new ResourceLocation(Nightblock.MODID, "textures/misc/flashlight_spot.png");
    /** The beam's half-angle (its tangent) and reach; GunLight.REACH. */
    private static final double TAN = Math.tan(Math.toRadians(15)), REACH = GunLight.REACH;
    /** Rays across the fan, and how far from us other players' beams are still worked out. */
    private static final int RAYS = 15;
    private static final double SEE = 96;
    /** How finely each face is cut so the spot keeps its shape on it. */
    private static final int CUT = 4;
    /** The warm glow the spot adds of its own, on top of brightening what is there (0..1). */
    private static final double GLOW = 0.22;

    private record Face(BlockPos pos, Direction dir) {}

    /** heldItemId while the shader draws our beam; program/world.fsh.glsl looks for it. */
    public static final int FLASH_ID = 30001;

    private static Set<UUID> lit = new HashSet<>();
    /** Whether the shader draws our beam, as the server was last told. */
    private static boolean shaderTold;
    private static java.lang.reflect.Method irisInUse;
    private static Object irisApi;
    private static boolean irisLooked;
    private static final Map<UUID, Set<Face>> FACES = new HashMap<>();

    static void init() {
        MinecraftForge.EVENT_BUS.register(FlashClient.class);
    }

    static void keys(RegisterKeyMappingsEvent e) {
        e.register(KEY);
    }

    static void lit(List<UUID> who) {
        lit = new HashSet<>(who);
        FACES.keySet().retainAll(lit);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            FACES.clear();
            return;
        }
        while (KEY.consumeClick()) Net.CHANNEL.sendToServer(new Net.FlashKey());
        boolean sh = shaderBeam();
        if (sh != shaderTold) {
            shaderTold = sh;
            Net.CHANNEL.sendToServer(new Net.FlashShader(sh));
        }
        for (UUID u : lit) {
            if (sh && u.equals(mc.player.getUUID())) {
                FACES.remove(u);
                continue;
            }
            Player p = mc.level.getPlayerByUUID(u);
            if (p == null || p.distanceTo(mc.player) > SEE) {
                FACES.remove(u);
                continue;
            }
            FACES.put(u, faces(mc.level, p));
        }
    }

    /** Whether our own beam is lit and drawn by the shader: a shader pack in use, first person. */
    public static boolean shaderBeam() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !lit.contains(mc.player.getUUID()) || !mc.options.getCameraType().isFirstPerson()) return false;
        return shaderPackInUse();
    }

    /** Oculus (Iris's API), by reflection: the mod does not need it to run. */
    private static boolean shaderPackInUse() {
        if (!irisLooked) {
            irisLooked = true;
            try {
                Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                irisApi = c.getMethod("getInstance").invoke(null);
                irisInUse = c.getMethod("isShaderPackInUse");
            } catch (Throwable t) {
                irisApi = null;
            }
        }
        if (irisApi == null) return false;
        try {
            return (Boolean) irisInUse.invoke(irisApi);
        } catch (Throwable t) {
            return false;
        }
    }

    /** The block faces this player's beam falls on now. */
    private static Set<Face> faces(Level level, Player p) {
        Vec3 eye = p.getEyePosition(), look = p.getViewVector(1);
        Vec3[] axes = axes(look);
        Set<Face> out = new LinkedHashSet<>();
        for (int i = 0; i < RAYS; i++) {
            for (int j = 0; j < RAYS; j++) {
                double x = (i + 0.5) / RAYS * 2 - 1, y = (j + 0.5) / RAYS * 2 - 1;
                if (x * x + y * y > 1.1) continue;
                Vec3 dir = look.add(axes[0].scale(x * TAN)).add(axes[1].scale(y * TAN)).normalize();
                BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(dir.scale(REACH)),
                        ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p));
                if (hit.getType() == HitResult.Type.BLOCK) out.add(new Face(hit.getBlockPos(), hit.getDirection()));
            }
        }
        // Fill the gaps between rays: a lit face's neighbours in the same wall, where that face is open to the air.
        for (Face f : List.copyOf(out)) {
            for (Direction d : Direction.values()) {
                if (d.getAxis() == f.dir.getAxis()) continue;
                BlockPos n = f.pos.relative(d);
                if (!level.getBlockState(n).isAir() && level.getBlockState(n.relative(f.dir)).isAir()) out.add(new Face(n, f.dir));
            }
        }
        return out;
    }

    /** Right and up across a beam looking along `look`. */
    private static Vec3[] axes(Vec3 look) {
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        right = right.normalize();
        return new Vec3[]{right, right.cross(look).normalize()};
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || FACES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float part = e.getPartialTick();
        Vec3 cam = e.getCamera().getPosition();
        Matrix4f m = e.getPoseStack().last().pose();

        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enablePolygonOffset();
        RenderSystem.polygonOffset(-3, -3);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, SPOT);
        // Light, not paint: twice "what is there, plus what is there times the spot" (up to three times as bright where
        // the spot is hottest), then a little warm glow of its own added, so it shows even on black stone.
        for (int pass = 0; pass < 3; pass++) {
            if (pass < 2) RenderSystem.blendFunc(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ONE);
            else RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
            double strength = pass < 2 ? 1.0 : GLOW;
            BufferBuilder b = Tesselator.getInstance().getBuilder();
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            int quads = 0;
            for (Map.Entry<UUID, Set<Face>> en : FACES.entrySet()) {
                Player p = mc.level.getPlayerByUUID(en.getKey());
                if (p == null) continue;
                Vec3 eye = p.getEyePosition(part), look = p.getViewVector(part);
                Vec3[] axes = axes(look);
                for (Face f : en.getValue()) quads += face(b, m, cam, eye, look, axes, f, strength);
            }
            if (quads > 0) BufferUploader.drawWithShader(b.end());
            else b.end();
        }
        RenderSystem.polygonOffset(0, 0);
        RenderSystem.disablePolygonOffset();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    /** One face, cut into CUT x CUT pieces, the spot projected onto each corner. Returns how many pieces went in. */
    private static int face(BufferBuilder b, Matrix4f m, Vec3 cam, Vec3 eye, Vec3 look, Vec3[] axes, Face f, double strength) {
        Direction d = f.dir;
        Vec3 n = new Vec3(d.getStepX(), d.getStepY(), d.getStepZ());
        // The face's corner and its two edges.
        Vec3 c = Vec3.atLowerCornerOf(f.pos).add(d.getAxisDirection() == Direction.AxisDirection.POSITIVE ? n : Vec3.ZERO).add(n.scale(0.002));
        Vec3 ea, eb;
        switch (d.getAxis()) {
            case X -> { ea = new Vec3(0, 1, 0); eb = new Vec3(0, 0, 1); }
            case Y -> { ea = new Vec3(1, 0, 0); eb = new Vec3(0, 0, 1); }
            default -> { ea = new Vec3(1, 0, 0); eb = new Vec3(0, 1, 0); }
        }
        // Facing away from the light: not lit.
        Vec3 mid = c.add(ea.scale(0.5)).add(eb.scale(0.5));
        Vec3 toward = eye.subtract(mid);
        double facing = toward.normalize().dot(n);
        if (facing <= 0.02) return 0;
        double[][] su = new double[CUT + 1][CUT + 1], sv = new double[CUT + 1][CUT + 1], br = new double[CUT + 1][CUT + 1];
        boolean any = false;
        for (int i = 0; i <= CUT; i++) {
            for (int j = 0; j <= CUT; j++) {
                Vec3 v = c.add(ea.scale((double) i / CUT)).add(eb.scale((double) j / CUT)).subtract(eye);
                double along = v.dot(look);
                if (along < 0.3) return 0;
                double x = v.dot(axes[0]) / (along * TAN), y = v.dot(axes[1]) / (along * TAN);
                su[i][j] = 0.5 + 0.5 * x;
                sv[i][j] = 0.5 - 0.5 * y;
                if (x * x + y * y < 1.2) any = true;
                double dist = v.length();
                // Fainter with distance, and on surfaces it strikes at a slant.
                br[i][j] = Math.pow(Math.max(0, 1 - dist / REACH), 0.4) * (0.45 + 0.55 * Math.min(1, facing * 1.2));
            }
        }
        if (!any) return 0;
        int k = 0;
        for (int i = 0; i < CUT; i++) {
            for (int j = 0; j < CUT; j++) {
                int[][] q = {{i, j}, {i + 1, j}, {i + 1, j + 1}, {i, j + 1}};
                for (int[] w : q) {
                    Vec3 at = c.add(ea.scale((double) w[0] / CUT)).add(eb.scale((double) w[1] / CUT)).subtract(cam);
                    int g = (int) (255 * Math.min(1, br[w[0]][w[1]] * strength));
                    b.vertex(m, (float) at.x, (float) at.y, (float) at.z).uv((float) su[w[0]][w[1]], (float) sv[w[0]][w[1]])
                            .color(g, g, g, 255).endVertex();
                }
                k++;
            }
        }
        return k;
    }
}
