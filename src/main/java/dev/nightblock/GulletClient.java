package dev.nightblock;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Client only: the Coil's fight (Gullet). The fallen blade, and the Coil's head drawn round the box that is shot at: the
 * same head as on the sky and at a bite (CoilHead), posed from what the server says (which way, snout up or down, jaw).
 * Its eyes go red while it stares. Painted by tools/make_coil_blade.py.
 */
public final class GulletClient {
    private GulletClient() {}

    private static net.minecraft.client.CameraType before;

    /** 0.179.0: a lost fight is watched from behind yourself, the jaws coming down; then your own view comes back. */
    static void camera(boolean on) {
        Minecraft mc = Minecraft.getInstance();
        Nightblock.LOG.info("Nightblock: the Coil's camera {}", on ? "from behind" : "back");
        if (on) {
            if (before == null) before = mc.options.getCameraType();
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        } else if (before != null) {
            mc.options.setCameraType(before);
            before = null;
        }
    }

    static void init() {
        MinecraftForge.EVENT_BUS.register(GulletClient.class);
    }

    // ------------------------------------------------------------------ the blade

    static final ModelLayerLocation BLADE = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "coil_blade"), "main");

    static final class BladeModel extends HierarchicalModel<Gullet.Blade> {
        private final ModelPart root, blade;

        BladeModel(ModelPart root) {
            this.root = root;
            blade = root.getChild("blade");
        }

        static LayerDefinition create() {
            MeshDefinition mesh = new MeshDefinition();
            // point down in the ground, the broken root at the top; a quarter of a block a unit (drawn at 4x)
            PartDefinition b = mesh.getRoot().addOrReplaceChild("blade", CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-0.5F, -4, -0.5F, 1, 4, 1)
                    .texOffs(8, 0).addBox(-1, -10, -0.5F, 2, 6, 1)
                    .texOffs(16, 0).addBox(-1.5F, -18, -1, 3, 8, 2)
                    .texOffs(28, 0).addBox(-2, -26, -1, 4, 8, 2)
                    .texOffs(42, 0).addBox(-2.5F, -29, -1.5F, 5, 3, 3)
                    .texOffs(0, 12).addBox(1.2F, -25, -0.5F, 1, 21, 1), PartPose.offsetAndRotation(0, 24.5F, 0, 0, 0, 0.12F));
            b.addOrReplaceChild("shard", CubeListBuilder.create().texOffs(42, 8).addBox(-1, -3, -1, 2, 3, 2), PartPose.offsetAndRotation(1.2F, -28.5F, 0.3F, 0.3F, 0.2F, 0.5F));
            return LayerDefinition.create(mesh, 64, 64);
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(Gullet.Blade b, float limb, float amount, float age, float yaw, float pitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            // it trembles, humming
            blade.zRot = 0.12F + Mth.sin(age * 1.7F) * 0.004F;
            blade.xRot = Mth.sin(age * 1.3F + 1) * 0.004F;
        }
    }

    static final class BladeRenderer extends MobRenderer<Gullet.Blade, BladeModel> {
        private static final ResourceLocation SKIN = new ResourceLocation(Nightblock.MODID, "textures/entity/coil_blade.png");
        private static final RenderType GLOW = RenderType.eyes(new ResourceLocation(Nightblock.MODID, "textures/entity/coil_blade_glow.png"));

        BladeRenderer(EntityRendererProvider.Context c) {
            super(c, new BladeModel(c.bakeLayer(BLADE)), 0.0F);
            addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return GLOW;
                }
            });
        }

        @Override
        public ResourceLocation getTextureLocation(Gullet.Blade b) {
            return SKIN;
        }

        @Override
        protected void scale(Gullet.Blade b, PoseStack pose, float partial) {
            pose.scale(4, 4, 4);
        }

        @Override
        public boolean shouldRender(Gullet.Blade b, Frustum f, double x, double y, double z) {
            return b.shouldRender(x, y, z) && f.isVisible(b.getBoundingBox().inflate(2));
        }
    }

    // ------------------------------------------------------------------ the Coil

    /** Draws nothing itself: the head is drawn after the world (onRender), round the box. */
    static final class CoilRenderer extends EntityRenderer<Gullet.Coil> {
        CoilRenderer(EntityRendererProvider.Context c) {
            super(c);
        }

        @Override
        public boolean shouldRender(Gullet.Coil c, Frustum f, double x, double y, double z) {
            return false;
        }

        @Override
        public void render(Gullet.Coil c, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {}

        @Override
        public ResourceLocation getTextureLocation(Gullet.Coil c) {
            return new ResourceLocation("textures/misc/white.png");
        }
    }

    private static final Vector3f LIGHT = new Vector3f(0.3F, 1.0F, 0.2F).normalize();
    private static final float[] NO_HAZE = {0, 0, 0};
    private static final float[][] STARE = staring();

    private static float[][] staring() {
        float[][] p = new float[CoilHead.TRUE.length][];
        for (int i = 0; i < p.length; i++) p[i] = CoilHead.TRUE[i].clone();
        p[CoilHead.PUPIL] = new float[]{0.95F, 0.05F, 0.03F};
        p[CoilHead.EYE_RING] = new float[]{1.0F, 0.55F, 0.45F};
        return p;
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || !CoilHead.ready()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != Arena.REALM) return;
        float partial = e.getPartialTick();
        Vec3 cam = e.getCamera().getPosition();
        for (Gullet.Coil c : mc.level.getEntitiesOfClass(Gullet.Coil.class, new net.minecraft.world.phys.AABB(cam, cam).inflate(400))) draw(e, c, partial, cam);
    }

    private static void draw(RenderLevelStageEvent e, Gullet.Coil c, float partial, Vec3 cam) {
        double x = Mth.lerp(partial, c.xo, c.getX()), y = Mth.lerp(partial, c.yo, c.getY()), z = Mth.lerp(partial, c.zo, c.getZ());
        float yaw = Mth.rotLerp(partial, c.yRotO, c.getYRot()) * Mth.DEG_TO_RAD, pitch = c.pitch() * Mth.DEG_TO_RAD, open = c.jaw();
        Vector3f fwd = new Vector3f(-Mth.sin(yaw) * Mth.cos(pitch), Mth.sin(pitch), Mth.cos(yaw) * Mth.cos(pitch));
        Quaternionf turn = CoilHead.frame(fwd, new Vector3f(0, 1, 0));
        Vector3f at = c.anchor() == 1 ? Gullet.ROOF : Gullet.EYES;
        float size = Gullet.SIZE;
        Matrix4f base = new Matrix4f().translate((float) (x - cam.x), (float) (y + 0.5 - cam.y), (float) (z - cam.z)).rotate(turn).scale(size);
        Matrix4f neck = new Matrix4f(base).translate(-at.x, -at.y, -at.z);
        Matrix4f skull = new Matrix4f(neck).translate(CoilHead.HINGE).rotateZ(open * 0.4F * Mth.DEG_TO_RAD).translate(-CoilHead.HINGE.x, -CoilHead.HINGE.y, -CoilHead.HINGE.z);
        Matrix4f jaw = CoilHead.jaw(skull, open);
        float[][] palette = c.staring() ? STARE : CoilHead.TRUE;
        float none = (float) (Gullet.DECK - 50 - cam.y), full = (float) (Gullet.DECK - 20 - cam.y);

        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        CoilHead.draw(bb, e.getPoseStack().last().pose(), skull, jaw, neck, palette, LIGHT, 0.45F, NO_HAZE, 1, none, full, false);
        BufferUploader.drawWithShader(bb.end());
        RenderSystem.depthMask(false);
        bb.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        CoilHead.draw(bb, e.getPoseStack().last().pose(), skull, jaw, neck, palette, LIGHT, 0.45F, NO_HAZE, 1, none, full, true);
        BufferUploader.drawWithShader(bb.end());
        if (c.held()) boxes(e, c, cam);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
    }

    /** 0.182.0, /nb coil adjust: its hit boxes, seen through it: green on its eyes, gold in its mouth. */
    private static void boxes(RenderLevelStageEvent e, Gullet.Coil c, Vec3 cam) {
        Matrix4f pose = e.getPoseStack().last().pose();
        float r = c.anchor() == 1 ? 1.0F : 0.2F, g = c.anchor() == 1 ? 0.75F : 1.0F, b = 0.2F;
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        RenderSystem.disableDepthTest();
        for (int lines = 0; lines < 2; lines++) {
            bb.begin(lines == 1 ? VertexFormat.Mode.DEBUG_LINES : VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            for (var part : c.getParts()) {
                if (!part.isPickable()) continue;
                var x = part.getBoundingBox().move(-cam.x, -cam.y, -cam.z);
                float[][] p = new float[8][];
                for (int i = 0; i < 8; i++) p[i] = new float[]{(float) ((i & 1) == 0 ? x.minX : x.maxX), (float) ((i & 2) == 0 ? x.minY : x.maxY), (float) ((i & 4) == 0 ? x.minZ : x.maxZ)};
                int[] at = lines == 1 ? new int[]{0, 1, 2, 3, 4, 5, 6, 7, 0, 2, 1, 3, 4, 6, 5, 7, 0, 4, 1, 5, 2, 6, 3, 7}
                        : new int[]{0, 1, 3, 2, 4, 5, 7, 6, 0, 1, 5, 4, 2, 3, 7, 6, 0, 2, 6, 4, 1, 3, 7, 5};
                for (int i : at) bb.vertex(pose, p[i][0], p[i][1], p[i][2]).color(r, g, b, lines == 1 ? 1.0F : 0.13F).endVertex();
            }
            BufferUploader.drawWithShader(bb.end());
        }
        RenderSystem.enableDepthTest();
    }
}
