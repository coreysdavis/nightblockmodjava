package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

import java.util.function.Function;

/**
 * Client only. The Peddler: Nightblock's own figure for a shopkeeper - a short hooded traveller bent under a pack as
 * big as they are, a lantern swinging from a crooked staff, two warm eyes in the hood and no face.
 * The boxes and skins come from tools/make_peddler.py. It can be put on any mob: the renderer is told which skin
 * ("look") a given one wears.
 */
public final class Peddler {
    private Peddler() {}

    static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, "peddler"), "main");

    static ResourceLocation skin(String look) {
        for (String l : PeddlerMesh.LOOKS) if (l.equals(look)) return new ResourceLocation(Nightblock.MODID, "textures/entity/" + l + ".png");
        return new ResourceLocation(Nightblock.MODID, "textures/entity/peddler.png");
    }

    public static final class Model<T extends Mob> extends HierarchicalModel<T> {
        private final ModelPart root, torso, head, rightArm, leftArm, staff, lantern, pack, pot, pan, tip;

        Model(ModelPart root) {
            this.root = root;
            this.torso = root.getChild("torso");
            this.head = torso.getChild("head");
            this.tip = head.getChild("hood_tip");
            this.rightArm = torso.getChild("right_arm");
            this.staff = rightArm.getChild("staff");
            this.lantern = staff.getChild("hook").getChild("lantern");
            this.leftArm = torso.getChild("left_arm");
            this.pack = torso.getChild("pack");
            this.pot = pack.getChild("pot");
            this.pan = pack.getChild("pan");
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(T mob, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            // Every one keeps their own time, so a row of them does not breathe in step.
            float t = age + (mob.getId() * 37 % 200);
            float breath = Mth.sin(t * 0.07F);
            float walk = Mth.cos(limbSwing * 0.6662F) * limbSwingAmount;

            // Breathing: the whole top half rises and settles, and the pack rides it a beat late.
            torso.xRot += breath * 0.018F + Math.abs(walk) * 0.06F;
            torso.zRot += walk * 0.05F;
            pack.xRot += Mth.sin(t * 0.07F - 0.8F) * 0.02F;

            // The head follows whoever it is looking at, a little less than a villager's would under that hood.
            head.yRot += Mth.clamp(headYaw, -55.0F, 55.0F) * Mth.DEG_TO_RAD;
            head.xRot += Mth.clamp(headPitch, -30.0F, 35.0F) * Mth.DEG_TO_RAD * 0.8F;
            // Now and then a slow tilt, as if weighing you up.
            float weigh = Math.max(0.0F, Mth.sin(t * 0.021F) - 0.82F) / 0.18F;
            head.zRot += weigh * 0.22F;
            tip.xRot += breath * 0.05F - Math.abs(walk) * 0.3F;

            // The staff stays planted while the arm that holds it breathes; the lantern always hangs straight down
            // and swings a little, more when walking.
            float armMove = breath * 0.02F;
            rightArm.xRot += armMove;
            staff.xRot -= armMove;
            float down = -(torso.xRot + rightArm.xRot + staff.xRot);
            lantern.xRot = down + Mth.sin(t * 0.09F) * 0.10F + walk * 0.5F;
            lantern.zRot = Mth.cos(t * 0.06F) * 0.07F;

            // The free hand: mostly tucked in, and every so often it comes up and beckons twice.
            float cycle = (t % 260.0F) / 260.0F;
            float beckon = cycle > 0.80F ? Mth.sin((cycle - 0.80F) / 0.20F * Mth.PI) : 0.0F;
            leftArm.xRot += -beckon * 1.15F + Mth.sin(t * 0.07F + 1.0F) * 0.03F - walk * 0.5F;
            leftArm.zRot += -beckon * 0.25F;
            leftArm.xRot += beckon * Mth.sin(cycle * 260.0F * 0.45F) * 0.22F;

            // Things tied to the pack swing.
            pot.zRot = Mth.sin(t * 0.11F) * 0.10F + walk * 0.6F;
            pot.xRot = Mth.cos(t * 0.08F) * 0.06F;
            pan.zRot = Mth.sin(t * 0.10F + 2.0F) * 0.06F - walk * 0.4F;
        }
    }

    /** Draws the eyes and the lantern's glass again, fully lit. */
    private static final class Glow<T extends Mob> extends EyesLayer<T, Model<T>> {
        private static final RenderType TYPE = RenderType.eyes(new ResourceLocation(Nightblock.MODID, "textures/entity/peddler_eyes.png"));

        Glow(RenderLayerParent<T, Model<T>> parent) {
            super(parent);
        }

        @Override
        public RenderType renderType() {
            return TYPE;
        }
    }

    public static final class Renderer<T extends Mob> extends MobRenderer<T, Model<T>> {
        private final Function<T, String> look;

        /** @param look which skin a given mob wears: one of PeddlerMesh.LOOKS (anything else is the plain one). */
        public Renderer(EntityRendererProvider.Context ctx, Function<T, String> look) {
            super(ctx, new Model<>(ctx.bakeLayer(LAYER)), 0.55F);
            this.look = look;
            addLayer(new Glow<>(this));
        }

        @Override
        public ResourceLocation getTextureLocation(T mob) {
            return skin(look.apply(mob));
        }

        @Override
        protected void scale(T mob, PoseStack pose, float partial) {
            pose.scale(1.05F, 1.05F, 1.05F);
        }
    }
}
