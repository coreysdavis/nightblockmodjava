package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.IllagerModel;
import net.minecraft.client.model.SpiderModel;
import net.minecraft.client.model.WitchModel;
import net.minecraft.client.model.WolfModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Client only: monsters with parts missing (0.154.0, see Limbs): the gap, the bone in it, the crawl, and the limb flying off. */
public final class LimbsClient {
    private LimbsClient() {}

    private static final ResourceLocation MEAT = new ResourceLocation(Nightblock.MODID, "textures/entity/stump.png");
    /** Shared model parts hidden for the monster being drawn, and whether they were showing. */
    private static final Map<ModelPart, Boolean> hidden = new IdentityHashMap<>();
    private static final List<Gib> gibs = new ArrayList<>();
    /** How the parts stood before we moved them: a spider's or a hound's are not all set anew each time. */
    private static final Map<ModelPart, PartPose> moved = new IdentityHashMap<>();
    /** The parts of models that do not hand theirs out (the hounds'; ClientModels fills it). */
    static final Map<EntityModel<?>, ModelPart> roots = new java.util.WeakHashMap<>();

    private static final class Gib {
        List<ModelPart> parts;
        Shape shape;
        ResourceLocation skin;
        ItemStack held = ItemStack.EMPTY;
        int limb, age;
        float yaw, spin, turn, turnBefore, scale;
        boolean bony;
        double floor = Double.NaN;
        Vec3 at, before, going;
    }

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((RenderLivingEvent.Post<?, ?> e) -> {
            hidden.forEach((p, v) -> p.visible = v);
            hidden.clear();
            moved.forEach(ModelPart::loadPose);
            moved.clear();
        });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END && !Minecraft.getInstance().isPaused()) tick();
        });
        MinecraftForge.EVENT_BUS.addListener(LimbsClient::render);
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            gibs.clear();
            Limbs.SEEN.clear();
        });
    }

    private static boolean full() {
        return "full".equalsIgnoreCase(NbConfig.settings.gore);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void layers(EntityRenderersEvent.AddLayers e) {
        for (var type : ForgeRegistries.ENTITY_TYPES.getValues()) {
            if (type == net.minecraft.world.entity.EntityType.PLAYER || type == net.minecraft.world.entity.EntityType.ARMOR_STAND) continue;
            EntityRenderer<?> r;
            try {
                r = e.getRenderer((net.minecraft.world.entity.EntityType) type);
            } catch (ClassCastException not) {
                continue;
            }
            if (r instanceof LivingEntityRenderer lr && shape(lr.getModel()) != null) lr.addLayer(new Stumps(lr));
        }
    }

    // ------------------------------------------------------------------ the monster

    /** How a body is put together. */
    private enum Shape { MAN, ROBED, WITCH, HOUND, SPIDER }

    private static Shape shape(EntityModel<?> m) {
        if (m instanceof HumanoidModel) return Shape.MAN;
        if (m instanceof IllagerModel) return Shape.ROBED;
        if (m instanceof WitchModel) return Shape.WITCH;
        if (m instanceof SpiderModel) return Shape.SPIDER;
        return m instanceof WolfModel && roots.containsKey(m) ? Shape.HOUND : null;
    }

    /** A Hexer's own arms are one folded piece: these are two, from the same skin. */
    private static ModelPart hexRight, hexLeft;

    private static ModelPart hexArm(boolean right) {
        if (hexRight == null) {
            MeshDefinition mesh = new MeshDefinition();
            for (int s = -1; s <= 1; s += 2)
                mesh.getRoot().addOrReplaceChild(s < 0 ? "r" : "l", CubeListBuilder.create().mirror(s > 0).texOffs(44, 22).addBox(s < 0 ? -3 : -1, -2, -2, 4, 8, 4)
                        .texOffs(40, 38).addBox(s < 0 ? -3 : -1, 6, -2, 4, 4, 4), PartPose.offset(s * 5, 2, 0));
            ModelPart root = LayerDefinition.create(mesh, 64, 128).bakeRoot();
            hexRight = root.getChild("r");
            hexLeft = root.getChild("l");
        }
        return right ? hexRight : hexLeft;
    }

    private static List<ModelPart> parts(EntityModel<?> m, int limb) {
        Shape shape = shape(m);
        boolean right = (limb & (Limbs.ARM_R | Limbs.LEG_R)) != 0, arm = (limb & Limbs.ARMS) != 0;
        if (m instanceof HumanoidModel<?> h) return List.of(limb == Limbs.HEAD ? h.head : arm ? right ? h.rightArm : h.leftArm : right ? h.rightLeg : h.leftLeg);
        ModelPart root = m instanceof HierarchicalModel<?> h ? h.root() : roots.get(m);
        if (limb == Limbs.HEAD) return List.of(root.getChild("head"));
        String s = right ? "right_" : "left_";
        return switch (shape) {
            case WITCH -> List.of(arm ? hexArm(right) : root.getChild(s + "leg"));
            case HOUND -> List.of(root.getChild(s + (arm ? "front_leg" : "hind_leg")));
            case SPIDER -> List.of(root.getChild(s + (arm ? "front_leg" : "hind_leg")), root.getChild(s + (arm ? "middle_front_leg" : "middle_hind_leg")));
            default -> List.of(root.getChild(s + (arm ? "arm" : "leg")));
        };
    }

    /** Called with a model just posed (LimbsMixin). pose is null for a second skin, which is drawn inside the first one's. */
    public static void pose(LivingEntity e, EntityModel<?> model, float partial, PoseStack pose) {
        int mask = Limbs.SEEN.isEmpty() ? 0 : Limbs.SEEN.getOrDefault(e, 0);
        Shape shape = mask == 0 ? null : shape(model);
        if (shape == null) return;
        if (shape == Shape.HOUND || shape == Shape.SPIDER) {
            beast(e, model, shape, mask, partial, pose);
            return;
        }
        HumanoidModel<?> h = model instanceof HumanoidModel<?> x ? x : null;
        ModelPart head = parts(model, Limbs.HEAD).get(0), rightArm = parts(model, Limbs.ARM_R).get(0), leftArm = parts(model, Limbs.ARM_L).get(0),
                rightLeg = parts(model, Limbs.LEG_R).get(0), leftLeg = parts(model, Limbs.LEG_L).get(0);
        if (h == null) {
            // Its folded arms come apart.
            for (ModelPart p : List.of(head, rightArm, leftArm, rightLeg, leftLeg)) moved.putIfAbsent(p, p.storePose());
            hide(((HierarchicalModel<?>) model).root().getChild("arms"));
            for (ModelPart p : List.of(rightArm, leftArm)) {
                hidden.putIfAbsent(p, p.visible);
                p.visible = true;
            }
            if (shape == Shape.WITCH) {
                rightArm.xRot = leftArm.xRot = -0.55F - 0.12F * Mth.sin((e.tickCount + partial) * 0.09F);
                rightArm.zRot = 0.08F;
                leftArm.zRot = -0.08F;
                rightArm.yRot = leftArm.yRot = 0;
            }
        }
        if ((mask & Limbs.ARM_R) != 0) hide(rightArm);
        if ((mask & Limbs.ARM_L) != 0) hide(leftArm);
        if ((mask & Limbs.LEG_R) != 0) hide(rightLeg);
        if ((mask & Limbs.LEG_L) != 0) hide(leftLeg);
        if ((mask & Limbs.HEAD) != 0) {
            hide(head);
            if (h != null) hide(h.hat);
        }
        float walk = e.walkAnimation.position(partial), pace = Math.min(1.0F, e.walkAnimation.speed(partial) * 2.5F);
        if (Limbs.down(e, mask) && e.deathTime == 0) {
            if (pose != null) {
                // Down on its chest, head first.
                pose.translate(0, 1.34, 0.35);
                pose.mulPose(Axis.XP.rotationDegrees(80));
                pose.translate(0, -0.75, 0);
            }
            float reach = Mth.sin(walk * 1.6F) * pace;
            head.xRot = Mth.clamp(head.xRot, -0.5F, 0.4F) - 1.2F;
            if (h != null) h.hat.copyFrom(head);
            rightArm.xRot = -2.55F - 0.45F * reach;
            leftArm.xRot = -2.55F + 0.45F * reach;
            rightArm.yRot = leftArm.yRot = 0;
            rightArm.zRot = -0.25F - 0.15F * Math.max(0, reach);
            leftArm.zRot = 0.25F + 0.15F * Math.max(0, -reach);
            if (e.getMainHandItem().getItem() instanceof net.minecraft.world.item.ProjectileWeaponItem) {
                // An archer on the ground still shoots: the bow held out before it.
                rightArm.xRot = -2.75F;
                leftArm.xRot = -2.65F;
                rightArm.zRot = 0.1F;
                leftArm.zRot = -0.35F;
            }
            rightLeg.xRot = 0.12F + 0.10F * reach;
            leftLeg.xRot = 0.12F - 0.10F * reach;
        } else if ((mask & Limbs.HEAD) != 0) {
            // Feeling its way: arms wide and never still.
            float t = (e.tickCount + partial) * 0.18F;
            rightArm.xRot = -1.35F + 0.35F * Mth.sin(t);
            leftArm.xRot = -1.35F + 0.35F * Mth.cos(t * 1.3F);
            rightArm.yRot = 0.55F * Mth.sin(t * 0.8F) + 0.35F;
            leftArm.yRot = 0.55F * Mth.sin(t * 0.7F + 1) - 0.35F;
        }
    }

    /** A leg short it limps, low on that side; two short it drags itself along on its belly. */
    private static void beast(LivingEntity e, EntityModel<?> model, Shape shape, int mask, float partial, PoseStack pose) {
        boolean hound = shape == Shape.HOUND, down = Limbs.down(e, mask);
        float walk = e.walkAnimation.position(partial), pace = Math.min(1.0F, e.walkAnimation.speed(partial) * 2.5F);
        int right = 0, fore = 0;
        for (int limb : new int[]{Limbs.ARM_R, Limbs.ARM_L, Limbs.LEG_R, Limbs.LEG_L, Limbs.HEAD}) {
            boolean arm = (limb & Limbs.ARMS) != 0, on = (limb & (Limbs.ARM_R | Limbs.LEG_R)) != 0;
            List<ModelPart> l = parts(model, limb);
            if ((mask & limb) != 0) {
                l.forEach(LimbsClient::hide);
                if (limb == Limbs.HEAD) continue;
                right += on ? 1 : -1;
                fore += arm ? 1 : -1;
            } else if (hound && down && limb != Limbs.HEAD) for (ModelPart p : l) {
                moved.putIfAbsent(p, p.storePose());
                p.xRot = (arm ? -1.25F : 1.3F) + 0.4F * pace * Mth.sin(walk * 1.4F + (on ? 0 : 2));
                p.zRot = on ? 0.35F : -0.35F;
            }
        }
        if (pose == null || e.deathTime > 0 || (mask & 15) == 0) return;
        float dip = Math.abs(Mth.sin(walk * 0.7F)) * pace;
        pose.translate(0, down ? hound ? 0.38 : 0.24 : 0.03 + 0.07 * dip, 0);
        pose.translate(0, 1.3, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(-right * (hound ? down ? 6 : 7 : 9)));
        pose.mulPose(Axis.XP.rotationDegrees(fore * (down ? 4 : 6)));
        pose.translate(0, -1.3, 0);
    }

    private static void hide(ModelPart p) {
        hidden.putIfAbsent(p, p.visible);
        p.visible = false;
    }

    /** Meat where the limb was, and the end of the bone. */
    private static final class Stumps extends RenderLayer<LivingEntity, EntityModel<LivingEntity>> {
        Stumps(net.minecraft.client.renderer.entity.RenderLayerParent<LivingEntity, EntityModel<LivingEntity>> r) {
            super(r);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buf, int light, LivingEntity e, float a, float b, float partial, float c, float d, float f) {
            int mask = Limbs.SEEN.isEmpty() ? 0 : Limbs.SEEN.getOrDefault(e, 0);
            if (mask == 0 || e.isInvisible()) return;
            EntityModel<LivingEntity> model = getParentModel();
            Shape shape = shape(model);
            if (shape == Shape.WITCH) for (int limb : new int[]{Limbs.ARM_R, Limbs.ARM_L}) if ((mask & limb) == 0)
                hexArm(limb == Limbs.ARM_R).render(pose, buf.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(e))), light, LivingEntityRenderer.getOverlayCoords(e, 0));
            VertexConsumer out = buf.getBuffer(RenderType.entityCutoutNoCull(MEAT));
            pose.pushPose();
            if (e.isBaby()) {
                pose.scale(0.5F, 0.5F, 0.5F);
                pose.translate(0, 1.5F, 0);
            }
            boolean bone = full();
            if (shape == Shape.HOUND || shape == Shape.SPIDER) {
                torn(pose, out, light, mask, shape == Shape.HOUND, bone);
                pose.popPose();
                return;
            }
            if (model instanceof HumanoidModel<?> h) h.body.translateAndRotate(pose);
            // A robe hangs over the hips: what is left of the leg shows below its hem.
            float hem = shape == Shape.MAN ? 0 : 5.6F;
            if (Limbs.bony(e)) {
                bones(pose, out, light, mask);
                pose.popPose();
                return;
            }
            if ((mask & Limbs.HEAD) != 0) {
                box(pose, out, light, -2.5F, -1.2F, -1.8F, 2.5F, 0.1F, 1.8F, false);
                if (bone) box(pose, out, light, -0.8F, -3.6F, -0.4F, 0.8F, -1.0F, 1.2F, true);
            }
            for (int s = -1; s <= 1; s += 2) {
                if ((mask & (s < 0 ? Limbs.ARM_R : Limbs.ARM_L)) != 0) {
                    box(pose, out, light, Math.min(s * 3.9F, s * 5.3F), 0.4F, -1.7F, Math.max(s * 3.9F, s * 5.3F), 3.8F, 1.7F, false);
                    if (bone) box(pose, out, light, Math.min(s * 5.0F, s * 7.4F), 1.4F, -0.7F, Math.max(s * 5.0F, s * 7.4F), 2.8F, 0.7F, true);
                }
                if ((mask & (s < 0 ? Limbs.LEG_R : Limbs.LEG_L)) != 0) {
                    box(pose, out, light, s * 2 - 1.7F, 11.9F + hem, -1.7F, s * 2 + 1.7F, 13.6F + hem * 1.35F, 1.7F, false);
                    if (bone) box(pose, out, light, s * 2 - 0.7F, 13.4F + hem * 1.3F, -0.7F, s * 2 + 0.7F, 16.4F + hem * 1.15F, 0.7F, true);
                }
            }
            pose.popPose();
        }
    }

    /** The same on a beast: under a hound's shoulders and hips, along a Leaper's sides. */
    private static void torn(PoseStack pose, VertexConsumer out, int light, int mask, boolean hound, boolean bone) {
        if ((mask & Limbs.HEAD) != 0) {
            if (hound) box(pose, out, light, -2.4F, 11, -7.3F, 2.4F, 16, -5, false);
            else box(pose, out, light, -2.2F, 13, -4, 2.2F, 17, -2.5F, false);
            if (bone) box(pose, out, light, -0.8F, hound ? 12.6F : 14.2F, hound ? -9.6F : -5.6F, 0.8F, hound ? 14.2F : 15.8F, hound ? -7.1F : -3.8F, true);
        }
        for (int limb : new int[]{Limbs.ARM_R, Limbs.ARM_L, Limbs.LEG_R, Limbs.LEG_L}) {
            if ((mask & limb) == 0) continue;
            int s = (limb & (Limbs.ARM_R | Limbs.LEG_R)) != 0 ? -1 : 1;
            boolean fore = (limb & Limbs.ARMS) != 0;
            if (hound) {
                float x = s * 1.5F, z = fore ? -4 : 7;
                box(pose, out, light, x - 1.3F, 15.4F, z - 1.3F, x + 1.3F, 17.6F, z + 1.3F, false);
                if (bone) box(pose, out, light, x - 0.5F, 17.4F, z - 0.5F, x + 0.5F, 19.6F, z + 0.5F, true);
            } else {
                float z = fore ? -1.4F : 1.9F;
                box(pose, out, light, Math.min(s * 2.6F, s * 4.6F), 13.7F, z - 1.5F, Math.max(s * 2.6F, s * 4.6F), 16.3F, z + 1.5F, false);
                if (bone) box(pose, out, light, Math.min(s * 4.4F, s * 6.4F), 14.4F, z - 0.6F, Math.max(s * 4.4F, s * 6.4F), 15.6F, z + 0.6F, true);
            }
        }
    }

    /** A skeleton has no meat: snapped ends of bone. */
    private static void bones(PoseStack pose, VertexConsumer out, int light, int mask) {
        if ((mask & Limbs.HEAD) != 0) box(pose, out, light, -0.8F, -2.4F, -0.8F, 0.8F, 0.1F, 0.8F, true, DRY);
        for (int s = -1; s <= 1; s += 2) {
            if ((mask & (s < 0 ? Limbs.ARM_R : Limbs.ARM_L)) != 0)
                box(pose, out, light, Math.min(s * 3.9F, s * 5.8F), 1.1F, -0.8F, Math.max(s * 3.9F, s * 5.8F), 2.7F, 0.8F, true, DRY);
            if ((mask & (s < 0 ? Limbs.LEG_R : Limbs.LEG_L)) != 0) box(pose, out, light, s * 2 - 0.8F, 11.9F, -0.8F, s * 2 + 0.8F, 14.4F, 0.8F, true, DRY);
        }
    }

    /** A box in model pixels; the left half of stump.png is meat, the right half bone. */
    private static void box(PoseStack pose, VertexConsumer out, int light, float x0, float y0, float z0, float x1, float y1, float z1, boolean bone) {
        box(pose, out, light, x0, y0, z0, x1, y1, z1, bone, 1);
    }

    /** How much of the bone's picture is clean bone: below that it is red, which a skeleton has none of. */
    private static final float DRY = 0.5F;

    private static void box(PoseStack pose, VertexConsumer out, int light, float x0, float y0, float z0, float x1, float y1, float z1, boolean bone, float v1) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float u0 = bone ? 0.5F : 0, u1 = u0 + 0.5F, k = 1 / 16F;
        float[][] c = {{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}};
        int[][] faces = {{0, 1, 2, 3}, {5, 4, 7, 6}, {4, 0, 3, 7}, {1, 5, 6, 2}, {4, 5, 1, 0}, {3, 2, 6, 7}};
        float[][] normals = {{0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}};
        for (int i = 0; i < 6; i++)
            for (int j = 0; j < 4; j++) {
                float[] v = c[faces[i][j]];
                out.vertex(m, v[0] * k, v[1] * k, v[2] * k).color(255, 255, 255, 255).uv(j == 0 || j == 3 ? u0 : u1, j < 2 ? 0 : v1)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, normals[i][0], normals[i][1], normals[i][2]).endVertex();
            }
    }

    // ------------------------------------------------------------------ the limb

    static void on(int id, int mask, int fresh, Vector3f dir) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(id) instanceof LivingEntity e)) return;
        // An archer that loses either arm loses its bow.
        ItemStack held = fresh == Limbs.ARM_R || fresh == Limbs.ARM_L && e.getMainHandItem().getItem() instanceof net.minecraft.world.item.ProjectileWeaponItem ? e.getMainHandItem().copy() : fresh == Limbs.ARM_L ? e.getOffhandItem().copy() : ItemStack.EMPTY;
        Limbs.SEEN.put(e, mask);
        e.refreshDimensions();
        if (fresh != 0) fly(mc, e, fresh, dir, held);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void fly(Minecraft mc, LivingEntity e, int limb, Vector3f dir, ItemStack held) {
        EntityRenderer r = mc.getEntityRenderDispatcher().getRenderer(e);
        if (!(r instanceof LivingEntityRenderer lr) || shape(lr.getModel()) == null) return;
        Gib g = new Gib();
        g.limb = limb;
        g.parts = parts(lr.getModel(), limb);
        g.shape = shape(lr.getModel());
        boolean beast = g.shape == Shape.HOUND || g.shape == Shape.SPIDER;
        g.skin = r.getTextureLocation(e);
        g.held = held;
        g.scale = e.isBaby() ? limb == Limbs.HEAD ? 0.75F : 0.5F : 1.0F;
        g.scale *= g.shape == Shape.HOUND ? 1.25F : g.shape == Shape.SPIDER ? 1 : Limbs.build(e);
        g.bony = Limbs.bony(e);
        g.yaw = e.yBodyRot;
        float a = e.yBodyRot * Mth.DEG_TO_RAD;
        double side = (limb & (Limbs.ARM_R | Limbs.LEG_R)) != 0 ? 1 : limb == Limbs.HEAD ? 0 : -1, out = ((limb & Limbs.ARMS) != 0 ? 0.36 : 0.12) * Limbs.build(e);
        double up = e.getBbHeight() * (limb == Limbs.HEAD ? 0.8 : (limb & Limbs.ARMS) != 0 ? 0.72 : 0.38);
        var rnd = e.getRandom();
        g.at = g.before = e.position().add(-Mth.cos(a) * side * out, up, -Mth.sin(a) * side * out);
        if (beast) {
            double on = limb == Limbs.HEAD ? 0.6 : (limb & Limbs.ARMS) != 0 ? 0.3 : -0.4;
            g.at = g.before = g.at.add(-Mth.sin(a) * on, limb == Limbs.HEAD ? 0 : e.getBbHeight() * 0.45 - up, Mth.cos(a) * on);
        }
        g.going = new Vec3(dir.x() * 0.16 - Mth.cos(a) * side * 0.07 + (rnd.nextDouble() - 0.5) * 0.08, 0.2 + rnd.nextDouble() * 0.13, dir.z() * 0.16 - Mth.sin(a) * side * 0.07 + (rnd.nextDouble() - 0.5) * 0.08);
        g.spin = (rnd.nextBoolean() ? 1 : -1) * (18 + rnd.nextFloat() * 16);
        if (gibs.size() >= 48) gibs.remove(0);
        gibs.add(g);
        if (full() && !g.bony) for (int i = 0; i < 7; i++)
            mc.level.addParticle(new DustParticleOptions(blood(e), 1.0F), g.at.x + (rnd.nextDouble() - 0.5) * 0.25, g.at.y + (rnd.nextDouble() - 0.5) * 0.25, g.at.z + (rnd.nextDouble() - 0.5) * 0.25, 0, 0, 0);
    }

    private static Vector3f blood(net.minecraft.world.entity.Entity m) {
        return Limbs.rotgut(m) ? Goo.BILE : new Vector3f(0.32F, 0.01F, 0.02F);
    }

    private static final int LIFE = 160;

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            gibs.clear();
            return;
        }
        // What bleeds out leaves a drip behind it.
        if (full() && !Limbs.SEEN.isEmpty()) for (Map.Entry<net.minecraft.world.entity.Entity, Integer> en : List.copyOf(Limbs.SEEN.entrySet())) {
            var m = en.getKey();
            if (m == null || en.getValue() == null || !Limbs.down(m, en.getValue()) && (en.getValue() & Limbs.HEAD) == 0 || !m.isAlive() || m.level() != mc.level || (m.tickCount + m.getId()) % 6 != 0 || Limbs.bony(m)) continue;
            mc.level.addParticle(new DustParticleOptions(blood(m), 0.8F), m.getX(), m.getY() + (Limbs.down(m, en.getValue()) ? 0.08 : m.getBbHeight() * 0.8), m.getZ(), 0, 0, 0);
        }
        gibs.removeIf(g -> ++g.age > LIFE || g.at.y < mc.level.getMinBuildHeight() - 16);
        for (Gib g : gibs) {
            g.before = g.at;
            g.turnBefore = g.turn;
            if (!Double.isNaN(g.floor)) {
                // Lying there, until the ground under it goes.
                if (mc.level.getBlockState(BlockPos.containing(g.at.x, g.floor - 0.05, g.at.z)).getCollisionShape(mc.level, BlockPos.containing(g.at.x, g.floor - 0.05, g.at.z)).isEmpty()) {
                    g.floor = Double.NaN;
                    g.going = Vec3.ZERO;
                }
                continue;
            }
            g.going = g.going.add(0, -0.045, 0).scale(0.98);
            Vec3 to = g.at.add(g.going);
            BlockHitResult hit = mc.level.clip(new ClipContext(g.at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, null));
            if (hit.getType() == HitResult.Type.MISS) {
                g.at = to;
                g.turn += g.spin;
            } else if (hit.getDirection() == net.minecraft.core.Direction.UP) {
                g.at = hit.getLocation().add(0, 0.01, 0);
                if (g.going.y < -0.18) {
                    g.going = new Vec3(g.going.x * 0.5, -g.going.y * 0.3, g.going.z * 0.5);
                    g.spin *= 0.5F;
                } else {
                    g.floor = hit.getLocation().y;
                    g.turn = Math.round(g.turn / 180F) * 180F + 90F;      // flat on the ground
                    g.turnBefore = g.turn;
                }
            } else g.going = new Vec3(-g.going.x * 0.3, g.going.y, -g.going.z * 0.3);
        }
    }

    /** A part by itself, at its own joint. */
    private static void bare(ModelPart p, PoseStack pose, MultiBufferSource buf, ResourceLocation skin, int light) {
        PartPose was = p.storePose();
        boolean v = p.visible;
        p.loadPose(PartPose.ZERO);
        p.visible = true;
        p.render(pose, buf.getBuffer(RenderType.entityCutoutNoCull(skin)), light, OverlayTexture.NO_OVERLAY);
        p.loadPose(was);
        p.visible = v;
    }

    /** What came off a beast: a hound's leg or head, two of a Leaper's legs. */
    private static void piece(Gib g, PoseStack pose, MultiBufferSource buf, int light, boolean head) {
        boolean hound = g.shape == Shape.HOUND;
        int s = (g.limb & (Limbs.ARM_R | Limbs.LEG_R)) != 0 ? -1 : 1;
        if (head) pose.translate(hound ? -1 / 16F : 0, 0, hound ? 1 / 16F : 4 / 16F);
        else pose.translate(hound ? -1 / 16F : -s * 7 / 16F, hound ? -4 / 16F : 0, 0);
        for (int i = 0; i < g.parts.size(); i++) {
            pose.pushPose();
            if (i > 0) {
                pose.translate(0, 0, 3 / 16F);
                pose.mulPose(Axis.YP.rotationDegrees(14));
            }
            bare(g.parts.get(i), pose, buf, g.skin, light);
            VertexConsumer out = buf.getBuffer(RenderType.entityCutoutNoCull(MEAT));
            if (head) box(pose, out, light, hound ? -1 : -2, -2, hound ? 1.9F : -0.1F, hound ? 3 : 2, 2, hound ? 2.9F : 0.9F, false);
            else if (hound) {
                box(pose, out, light, -0.3F, -1, -1.3F, 2.3F, 0.2F, 1.3F, false);
                if (full()) box(pose, out, light, 0.5F, -2.8F, -0.5F, 1.5F, -0.9F, 0.5F, true);
            } else box(pose, out, light, Math.min(-s * 0.8F, -s * 2.2F), -1.2F, -1.2F, Math.max(-s * 0.8F, -s * 2.2F), 1.2F, 1.2F, false);
            pose.popPose();
        }
    }

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || gibs.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        Vec3 cam = e.getCamera().getPosition();
        float partial = e.getPartialTick();
        PoseStack pose = e.getPoseStack();
        for (Gib g : gibs) {
            Vec3 at = g.before.lerp(g.at, partial);
            if (!e.getFrustum().isVisible(new net.minecraft.world.phys.AABB(at, at).inflate(0.8))) continue;
            int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(at.x, at.y + 0.2, at.z));
            boolean head = g.limb == Limbs.HEAD;
            float shrink = g.scale * Math.min(1.0F, (LIFE - g.age - partial + 1) / 12F);
            if (shrink <= 0) continue;
            pose.pushPose();
            pose.translate(at.x - cam.x, at.y - cam.y + (head ? 0.25 : 0.125) * g.scale, at.z - cam.z);
            pose.mulPose(Axis.YP.rotationDegrees(180 - g.yaw));
            pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partial, g.turnBefore, g.turn)));
            pose.scale(-shrink, -shrink, shrink);
            if (g.shape == Shape.HOUND || g.shape == Shape.SPIDER) {
                piece(g, pose, buf, light, head);
                pose.popPose();
                continue;
            }
            // About its own middle: an arm or leg hangs from its joint, a head sits on its neck.
            float mid = head ? 4 / 16F : (g.limb & Limbs.ARMS) != 0 ? -4 / 16F : -6 / 16F;
            pose.translate(0, mid, 0);
            bare(g.parts.get(0), pose, buf, g.skin, light);
            VertexConsumer out = buf.getBuffer(RenderType.entityCutoutNoCull(MEAT));
            float cx = g.bony ? 0 : g.limb == Limbs.ARM_R ? -1 : g.limb == Limbs.ARM_L ? 1 : 0;
            if (g.bony) {
                float top = (g.limb & Limbs.ARMS) != 0 ? -2 : 0;
                box(pose, out, light, -0.7F, top - 1.2F, -0.7F, 0.7F, top + 0.1F, 0.7F, true, DRY);
            } else if (head) box(pose, out, light, -2.5F, -0.1F, -2, 2.5F, 0.9F, 2, false);
            else {
                float top = (g.limb & Limbs.ARMS) != 0 ? -2 : 0;
                box(pose, out, light, cx - 1.7F, top - 0.8F, -1.7F, cx + 1.7F, top + 0.1F, 1.7F, false);
                if (full()) box(pose, out, light, cx - 0.7F, top - 2.6F, -0.7F, cx + 0.7F, top - 0.7F, 0.7F, true);
            }
            if (!g.held.isEmpty()) {
                pose.translate(cx / 16F, 10 / 16F, 0);
                pose.mulPose(Axis.XP.rotationDegrees(-90));
                pose.mulPose(Axis.YP.rotationDegrees(180));
                mc.getItemRenderer().renderStatic(g.held, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, light, OverlayTexture.NO_OVERLAY, pose, buf, mc.level, 0);
            }
            pose.popPose();
        }
        buf.endBatch();
    }
}
