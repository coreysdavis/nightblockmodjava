package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Client only: the Choir (0.169.0). Five singers in one gown, sewn together with black thread, sharing two arms and one hymn
 * book. Those that sing have their eyes shut and their mouths far too wide, alight inside; one that was silenced has its
 * mouth sewn up and its eyes open, and they are on whoever looks. Painted by tools/make_choir.py (128x128).
 */
public final class ChoirModel extends HierarchicalModel<Choir.Boss> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "choir"), "main");

    private static final int[][] CRANIUM = {{0, 0}, {28, 0}, {56, 0}, {84, 0}, {0, 13}}, JAW = {{28, 13}, {56, 13}, {84, 13}, {0, 26}, {28, 26}};

    private final ModelPart root, gown, rightArm, leftArm, rightBook, leftBook;
    private final ModelPart[] neck = new ModelPart[Choir.HEADS], head = new ModelPart[Choir.HEADS], top = new ModelPart[Choir.HEADS], jaw = new ModelPart[Choir.HEADS],
            throat = new ModelPart[Choir.HEADS], sewn = new ModelPart[Choir.HEADS], feet = new ModelPart[Choir.HEADS];

    ChoirModel(ModelPart root) {
        this.root = root;
        gown = root.getChild("gown");
        rightArm = gown.getChild("right_arm");
        leftArm = gown.getChild("left_arm");
        rightBook = rightArm.getChild("book");
        leftBook = leftArm.getChild("book");
        for (int i = 0; i < Choir.HEADS; i++) {
            neck[i] = gown.getChild("neck" + i);
            head[i] = neck[i].getChild("head");
            top[i] = head[i].getChild("top");
            jaw[i] = head[i].getChild("jaw");
            throat[i] = head[i].getChild("throat");
            sewn[i] = top[i].getChild("sewn");
            feet[i] = root.getChild("feet" + i);
        }
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Five of them side by side, none as tall as the next.
        PartDefinition gown = root.addOrReplaceChild("gown", CubeListBuilder.create()
                .texOffs(0, 36).addBox(-3, -31, -7.5F, 6, 31, 12)
                .texOffs(38, 36).addBox(8.4F, -28, -6, 6, 28, 12)
                .texOffs(38, 36).addBox(-14.4F, -28, -6.6F, 6, 28, 12)
                .texOffs(38, 80).addBox(2.7F, -32, -5.4F, 6, 32, 12)
                .texOffs(0, 80).addBox(-8.7F, -30, -6, 6, 30, 12), PartPose.offset(0, 23, 0));
        for (int i = 0; i < Choir.HEADS; i++) {
            float[] at = Choir.AT[i];
            CubeListBuilder n = CubeListBuilder.create();
            for (float up = 6; up < at[3] + 6; up += 6) n.texOffs(82, 36).addBox(-1.5F, -Math.min(up, at[3] + 1), -1.5F, 3, 6, 3);
            n.texOffs(96, 72).addBox(-2.5F, -1, -2.5F, 5, 1, 5);
            // The gown's own middle is 23 down.
            PartDefinition neck = gown.addOrReplaceChild("neck" + i, n, PartPose.offset(at[0], at[1] - 23, at[2]));
            PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0, -at[3], 0));
            CubeListBuilder t = CubeListBuilder.create().texOffs(CRANIUM[i][0], CRANIUM[i][1]).addBox(-3.5F, -6, -6, 7, 6, 7);
            if (i == 1) t.texOffs(56, 26).addBox(-3.5F, -5.5F, 0.6F, 7, 9, 1);
            PartDefinition top = head.addOrReplaceChild("top", t, PartPose.offset(0, -3, 2.5F));
            top.addOrReplaceChild("sewn", CubeListBuilder.create()
                    .texOffs(38, 50).addBox(-3.5F, -4.2F, -6.06F, 7, 3, 0, CubeDeformation.NONE, 0.5F, 0.5F)          // two dots of paint to each of the others
                    .texOffs(38, 54).addBox(-3.5F, -2.2F, -6.1F, 7, 4, 0, CubeDeformation.NONE, 0.5F, 0.5F), PartPose.ZERO);
            top.addOrReplaceChild("teeth", CubeListBuilder.create().texOffs(112, 13).addBox(-3.5F, 0, -5.8F, 7, 1, 0), PartPose.ZERO);
            CubeListBuilder j = CubeListBuilder.create().texOffs(JAW[i][0], JAW[i][1]).addBox(-3.5F, 0, -6, 7, 3, 7);
            if (i == 2) j.texOffs(76, 26).addBox(-2.5F, 1.5F, -7, 5, 5, 1);
            head.addOrReplaceChild("jaw", j, PartPose.offset(0, -3, 2.5F))
                    .addOrReplaceChild("teeth", CubeListBuilder.create().texOffs(112, 15).addBox(-3.5F, -1, -5.8F, 7, 1, 0), PartPose.ZERO);
            head.addOrReplaceChild("throat", CubeListBuilder.create().texOffs(104, 84).addBox(-2.5F, -1.5F, -4, 5, 3, 4), PartPose.offset(0, -3, 2.4F));
        }
        for (int s = -1; s <= 1; s += 2) {
            boolean l = s > 0;
            PartDefinition arm = gown.addOrReplaceChild(l ? "left_arm" : "right_arm", CubeListBuilder.create().mirror(l)
                    .texOffs(96, 36).addBox(-2.5F, -1, -2.5F, 5, 9, 5)
                    .texOffs(82, 54).addBox(-1.5F, 6, -1.5F, 3, 15, 3), PartPose.offset(14 * s, -25, -1));
            arm.addOrReplaceChild("book", CubeListBuilder.create().mirror(l).texOffs(96, 52).addBox(l ? -8 : 0, -5, -0.5F, 8, 10, 1), PartPose.offset(-0.5F * s, 20.5F, -1.5F));
        }
        for (int i = 0; i < Choir.HEADS; i++) {
            root.addOrReplaceChild("feet" + i, CubeListBuilder.create()
                    .texOffs(96, 64).addBox(-3.2F, -2, -4, 3, 2, 5)
                    .texOffs(96, 64).addBox(0.2F, -2, -4, 3, 2, 5), PartPose.offset(-11.4F + 5.7F * i, 24, -4));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    private float part;

    @Override
    public void prepareMobModel(Choir.Boss b, float limb, float amount, float partial) {
        part = partial;
    }

    @Override
    public void setupAnim(Choir.Boss b, float limb, float amount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float clap = Mth.lerp(part, b.clapO, b.clap), breath = Mth.lerp(part, b.breathO, b.breath), hush = Mth.lerp(part, b.hushedO, b.hushed);
        float w = Math.min(1, amount * 2.5F), sway = Mth.sin(age * 0.05F);
        // Ten small feet, never in step.
        for (int i = 0; i < Choir.HEADS; i++) {
            float k = limb * 1.5F + i * 2.1F;
            feet[i].z += Mth.sin(k) * 2.2F * w;
            feet[i].y -= Math.max(0, Mth.cos(k)) * 1.6F * w;
        }
        gown.zRot = 0.035F * sway + 0.05F * Mth.sin(limb * 0.75F) * w;
        gown.xRot = 0.04F - 0.12F * breath + 0.20F * hush + 0.12F * clap;
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        float body = Mth.rotLerp(part, b.yBodyRotO, b.yBodyRot);
        for (int i = 0; i < Choir.HEADS; i++) {
            float open = Mth.lerp(part, b.openO[i], b.open[i]);
            boolean sings = b.sings(i) && b.isAlive();
            neck[i].zRot = Choir.AT[i][0] * 0.012F + 0.05F * Mth.sin(age * 0.06F + i * 1.7F);
            neck[i].xRot = -0.06F * breath;
            if (sings) {
                head[i].xRot = -0.10F - 0.12F * breath + Mth.clamp(pitch, -25, 25) * Mth.DEG_TO_RAD * 0.5F;
                head[i].yRot = Mth.clamp(yaw, -40, 40) * Mth.DEG_TO_RAD * 0.6F + 0.10F * Mth.sin(age * 0.045F + i * 2.3F);
                head[i].zRot = 0.10F * Mth.sin(age * 0.055F + i * 1.3F);
            } else {
                // It cannot sing. It can look at you.
                Vec3 d = eye.subtract(b.head(i));
                float to = Mth.wrapDegrees((float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90 - body);
                head[i].yRot = Mth.clamp(to, -100, 100) * Mth.DEG_TO_RAD;
                head[i].xRot = Mth.clamp((float) -Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)), -0.6F, 0.6F) - gown.xRot;
                head[i].zRot = 0.22F * (i % 2 == 0 ? 1 : -1);
            }
            top[i].xRot = -0.38F * open;
            jaw[i].xRot = 0.42F * open;
            throat[i].visible = open > 0.12F;
            top[i].getChild("teeth").visible = jaw[i].getChild("teeth").visible = open > 0.3F;
            throat[i].yScale = Math.min(1.5F, open);
            sewn[i].visible = !sings;
        }
        // The hymn book, a half in each hand; it claps shut on whoever comes too near.
        float hold = 1 - 0.75F * hush;
        rightArm.xRot = leftArm.xRot = (-1.05F + 0.04F * sway - 0.45F * clap) * hold;
        rightArm.yRot = -0.54F * hold - 0.08F * clap;
        leftArm.yRot = -rightArm.yRot;
        rightBook.xRot = leftBook.xRot = 0.45F;
        rightBook.yRot = -0.25F - 1.2F * clap - 0.5F * hush;
        leftBook.yRot = -rightBook.yRot;
    }

    static final class Renderer extends MobRenderer<Choir.Boss, ChoirModel> {
        private static final ResourceLocation TEXTURE = new ResourceLocation(Nightblock.MODID, "textures/entity/choir.png");
        private static final RenderType GLOW = RenderType.eyes(new ResourceLocation(Nightblock.MODID, "textures/entity/choir_glow.png"));

        Renderer(EntityRendererProvider.Context ctx) {
            super(ctx, new ChoirModel(ctx.bakeLayer(LAYER)), 1.0F);
            addLayer(new Mouths(this));
        }

        @Override
        public ResourceLocation getTextureLocation(Choir.Boss b) {
            return TEXTURE;
        }

        @Override
        public void render(Choir.Boss b, float yaw, float part, PoseStack pose, MultiBufferSource buf, int light) {
            super.render(b, yaw, part, pose, buf, light);
            Vec3 at = b.getPosition(part), eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            for (int i = 0; i < Choir.HEADS; i++) {
                BlockPos to = b.pull(i);
                if (to != null) thread(pose.last().pose(), buf.getBuffer(RenderType.leash()), b.head(i).subtract(b.position()), Vec3.atBottomCenterOf(to).add(0, 0.15, 0).subtract(at),
                        eye.subtract(at), b.tickCount + part);
            }
        }

        /** The red thread between a mouth and what it pulls up: taut, and shaking. */
        private static void thread(Matrix4f m, VertexConsumer v, Vec3 a, Vec3 b, Vec3 eye, float t) {
            Vec3 way = b.subtract(a);
            for (int i = 0; i <= 24; i++) {
                float k = i / 24F;
                double slack = Math.sin(k * Math.PI);
                Vec3 p = a.add(way.scale(k)).add(0, -0.12 * slack + 0.03 * slack * Mth.sin(t * 2.3F + k * 20), 0);
                Vec3 side = way.cross(eye.subtract(p)).normalize().scale(0.035);
                int r = i % 2 == 0 ? 205 : 160;
                v.vertex(m, (float) (p.x + side.x), (float) (p.y + side.y), (float) (p.z + side.z)).color(r, 16, 24, 255).uv2(LightTexture.FULL_BRIGHT).endVertex();
                v.vertex(m, (float) (p.x - side.x), (float) (p.y - side.y), (float) (p.z - side.z)).color(r, 16, 24, 255).uv2(LightTexture.FULL_BRIGHT).endVertex();
            }
        }

        private static final class Mouths extends RenderLayer<Choir.Boss, ChoirModel> {
            Mouths(RenderLayerParent<Choir.Boss, ChoirModel> r) {
                super(r);
            }

            @Override
            public void render(PoseStack pose, MultiBufferSource buf, int light, Choir.Boss b, float limb, float amount, float part, float age, float yaw, float pitch) {
                if (!b.isInvisible()) getParentModel().renderToBuffer(pose, buf.getBuffer(GLOW), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            }
        }
    }

    /** Its song, on each player's own computer: it comes from the Choir, and grows thinner with every mouth that is shut. */
    static final class Song extends AbstractTickableSoundInstance {
        private final Choir.Boss b;

        private Song(SoundEvent event, Choir.Boss b) {
            super(event, SoundSource.HOSTILE, SoundInstance.createUnseededRandom());
            this.b = b;
            looping = true;
            delay = 0;
            volume = 0.05F;
            x = b.getX();
            y = b.getY() + 2.6;
            z = b.getZ();
        }

        static void start(Choir.Boss b) {
            SoundEvent e = Sfx.event("choir_song");
            if (e != null) Minecraft.getInstance().getSoundManager().play(new Song(e, b));
        }

        @Override
        public void tick() {
            if (b.isRemoved() || !b.isAlive()) {
                stop();
                return;
            }
            x = b.getX();
            y = b.getY() + 2.6;
            z = b.getZ();
            int mouths = Choir.HEADS - Integer.bitCount(b.silent());
            float want = mouths == 0 ? 0.001F : b.act() == 2 ? 0.05F : 0.45F + 0.11F * mouths;      // never quite nothing: the engine drops what is
            volume = Mth.approach(volume, want, 0.08F);
            pitch = Mth.approach(pitch, 0.88F + 0.024F * mouths, 0.01F);
        }
    }
}
