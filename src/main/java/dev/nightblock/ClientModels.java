package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.nightblock.ModMobs.Leaper;
import dev.nightblock.ModMobs.NightHound;
import dev.nightblock.ModMobs.SpecialZombie;
import net.minecraft.client.model.AbstractZombieModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.SpiderModel;
import net.minecraft.client.model.WolfModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

/** Client only: models and skins for Nightblock's own monsters. */
public final class ClientModels {
    private ClientModels() {}

    private static final String[] ZOMBIES = {"bomber", "rotgut", "wailer", "brute", "gravecaller", "risen", "juggernaut", "reaper_king"};

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, name), "main");
    }

    private static ResourceLocation skin(String name) {
        return new ResourceLocation(Nightblock.MODID, "textures/entity/" + name + ".png");
    }

    static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        for (String z : ZOMBIES) e.registerLayerDefinition(layer(z), () -> body(z));
        e.registerLayerDefinition(layer("sentry"), ClientModels::sentry);
    }

    static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        zombie(e, ModMobs.BOMBER, "bomber", 1.0F, 1.0F);
        zombie(e, ModMobs.ROTGUT, "rotgut", 1.1F, 1.0F);
        zombie(e, ModMobs.WAILER, "wailer", 0.92F, 1.12F);
        zombie(e, ModMobs.BRUTE, "brute", 1.25F, 1.25F);
        zombie(e, ModMobs.GRAVECALLER, "gravecaller", 1.0F, 1.0F);
        zombie(e, ModMobs.RISEN, "risen", 0.95F, 0.95F);
        zombie(e, ModMobs.JUGGERNAUT, "juggernaut", 2.0F, 2.0F);
        zombie(e, ModMobs.REAPER_KING, "reaper_king", 1.45F, 1.5F);
        e.registerEntityRenderer(ModMobs.SENTRY.get(), SentryRenderer::new);
        e.registerEntityRenderer(ModMobs.NIGHT_HOUND.get(), HoundRenderer::new);
        e.registerEntityRenderer(ModMobs.LEAPER.get(), LeaperRenderer::new);
    }

    private static void zombie(EntityRenderersEvent.RegisterRenderers e, RegistryObject<EntityType<SpecialZombie>> type, String name, float wide, float tall) {
        e.registerEntityRenderer(type.get(), ctx -> new ZombieRenderer(ctx, name, wide, tall));
    }

    /** The zombie body plus the extra pieces that make each special readable at a distance. */
    private static LayerDefinition body(String kind) {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.getChild("head");
        PartDefinition torso = root.getChild("body");
        PartDefinition rightArm = root.getChild("right_arm");
        PartDefinition leftArm = root.getChild("left_arm");
        PartDefinition rightLeg = root.getChild("right_leg");
        PartDefinition leftLeg = root.getChild("left_leg");
        switch (kind) {
            case "bomber" -> {
                torso.addOrReplaceChild("pack", CubeListBuilder.create().texOffs(0, 32).addBox(-4.0F, 0.0F, 2.0F, 8.0F, 10.0F, 4.0F), PartPose.ZERO);
                torso.addOrReplaceChild("chest", CubeListBuilder.create().texOffs(24, 32).addBox(-3.0F, 3.0F, -4.0F, 6.0F, 5.0F, 2.0F), PartPose.ZERO);
                torso.addOrReplaceChild("fuse", CubeListBuilder.create().texOffs(40, 32).addBox(2.0F, -4.0F, 3.5F, 1.0F, 4.0F, 1.0F), PartPose.ZERO);
            }
            case "rotgut" -> {
                torso.addOrReplaceChild("belly", CubeListBuilder.create().texOffs(0, 32).addBox(-5.0F, 4.0F, -6.0F, 10.0F, 8.0F, 5.0F), PartPose.ZERO);
                head.addOrReplaceChild("boil", CubeListBuilder.create().texOffs(30, 32).addBox(1.0F, -10.0F, -1.0F, 3.0F, 2.0F, 3.0F), PartPose.ZERO);
                torso.addOrReplaceChild("boil_back", CubeListBuilder.create().texOffs(0, 46).addBox(-3.0F, 1.0F, 2.0F, 4.0F, 4.0F, 2.0F), PartPose.ZERO);
            }
            case "wailer" -> {
                head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(0, 32).addBox(-3.0F, -1.0F, -4.5F, 6.0F, 4.0F, 2.0F), PartPose.ZERO);
                head.addOrReplaceChild("hair", CubeListBuilder.create().texOffs(16, 32).addBox(-4.0F, 0.0F, 3.2F, 8.0F, 10.0F, 1.0F), PartPose.ZERO);
            }
            case "brute" -> {
                head.addOrReplaceChild("plate_head", CubeListBuilder.create().texOffs(0, 32).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.6F)), PartPose.ZERO);
                torso.addOrReplaceChild("plate_body", CubeListBuilder.create().texOffs(32, 32).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.6F)), PartPose.ZERO);
                rightArm.addOrReplaceChild("plate_arm", CubeListBuilder.create().texOffs(0, 48).addBox(-4.0F, -3.0F, -3.0F, 5.0F, 5.0F, 6.0F), PartPose.ZERO);
                leftArm.addOrReplaceChild("plate_arm", CubeListBuilder.create().texOffs(22, 48).addBox(-1.0F, -3.0F, -3.0F, 5.0F, 5.0F, 6.0F), PartPose.ZERO);
            }
            case "gravecaller" -> {
                head.addOrReplaceChild("hood", CubeListBuilder.create().texOffs(0, 32).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.75F)), PartPose.ZERO);
                torso.addOrReplaceChild("robe", CubeListBuilder.create().texOffs(32, 32).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.5F)), PartPose.ZERO);
                rightLeg.addOrReplaceChild("skirt", CubeListBuilder.create().texOffs(0, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(0.45F)), PartPose.ZERO);
                leftLeg.addOrReplaceChild("skirt", CubeListBuilder.create().texOffs(16, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(0.45F)), PartPose.ZERO);
                rightArm.addOrReplaceChild("sleeve", CubeListBuilder.create().texOffs(32, 48).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.4F)), PartPose.ZERO);
                leftArm.addOrReplaceChild("sleeve", CubeListBuilder.create().texOffs(48, 48).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.4F)), PartPose.ZERO);
            }
            case "juggernaut" -> {
                torso.addOrReplaceChild("furnace", CubeListBuilder.create().texOffs(0, 32).addBox(-4.0F, 1.0F, -5.0F, 8.0F, 7.0F, 3.0F), PartPose.ZERO);
                head.addOrReplaceChild("plate_head", CubeListBuilder.create().texOffs(24, 32).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.6F)), PartPose.ZERO);
                rightArm.addOrReplaceChild("plate_arm", CubeListBuilder.create().texOffs(0, 48).addBox(-4.0F, -3.0F, -3.0F, 5.0F, 5.0F, 6.0F), PartPose.ZERO);
                leftArm.addOrReplaceChild("plate_arm", CubeListBuilder.create().texOffs(22, 48).addBox(-1.0F, -3.0F, -3.0F, 5.0F, 5.0F, 6.0F), PartPose.ZERO);
                torso.addOrReplaceChild("stack_right", CubeListBuilder.create().texOffs(44, 48).addBox(-3.5F, -5.0F, 2.0F, 2.0F, 7.0F, 2.0F), PartPose.ZERO);
                torso.addOrReplaceChild("stack_left", CubeListBuilder.create().texOffs(44, 48).addBox(1.5F, -4.0F, 2.0F, 2.0F, 7.0F, 2.0F), PartPose.ZERO);
            }
            case "reaper_king" -> {
                head.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(0, 32).addBox(-4.0F, -11.0F, -4.0F, 8.0F, 3.0F, 8.0F, new CubeDeformation(0.3F)), PartPose.ZERO);
                torso.addOrReplaceChild("robe", CubeListBuilder.create().texOffs(32, 32).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.5F)), PartPose.ZERO);
                rightLeg.addOrReplaceChild("skirt", CubeListBuilder.create().texOffs(0, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(0.45F)), PartPose.ZERO);
                leftLeg.addOrReplaceChild("skirt", CubeListBuilder.create().texOffs(16, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(0.45F)), PartPose.ZERO);
                rightArm.addOrReplaceChild("sleeve", CubeListBuilder.create().texOffs(32, 48).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.4F)), PartPose.ZERO);
                leftArm.addOrReplaceChild("sleeve", CubeListBuilder.create().texOffs(48, 48).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.4F)), PartPose.ZERO);
            }
            default -> { }
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** The Sentry Gun: a base plate, a post, and a head with a barrel that turns to aim. */
    private static LayerDefinition sentry() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, 22.0F, -5.0F, 10.0F, 2.0F, 10.0F), PartPose.ZERO);
        root.addOrReplaceChild("post", CubeListBuilder.create().texOffs(0, 12).addBox(-1.5F, 12.0F, -1.5F, 3.0F, 10.0F, 3.0F), PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(12, 12).addBox(-3.0F, -3.0F, -4.0F, 6.0F, 5.0F, 8.0F),
                PartPose.offset(0.0F, 10.0F, 0.0F));
        head.addOrReplaceChild("barrel", CubeListBuilder.create().texOffs(40, 0).addBox(-1.0F, -1.5F, -10.0F, 2.0F, 2.0F, 6.0F), PartPose.ZERO);
        head.addOrReplaceChild("ammo", CubeListBuilder.create().texOffs(40, 8).addBox(3.0F, -2.0F, -2.0F, 2.0F, 4.0F, 4.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static final class SentryModel extends net.minecraft.client.model.HierarchicalModel<ModMobs.Sentry> {
        private final ModelPart root;
        private final ModelPart head;

        SentryModel(ModelPart root) {
            this.root = root;
            this.head = root.getChild("head");
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(ModMobs.Sentry s, float limbSwing, float limbSwingAmount, float ageInTicks, float headYaw, float headPitch) {
            this.head.yRot = headYaw * ((float) Math.PI / 180F);
            this.head.xRot = headPitch * ((float) Math.PI / 180F);
        }
    }

    private static final class SentryRenderer extends MobRenderer<ModMobs.Sentry, SentryModel> {
        private static final ResourceLocation TEXTURE = skin("sentry");

        SentryRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new SentryModel(ctx.bakeLayer(layer("sentry"))), 0.4F);
            addLayer(new Glow<>(this, "sentry"));
        }

        @Override
        public ResourceLocation getTextureLocation(ModMobs.Sentry s) {
            return TEXTURE;
        }
    }

    private static final class ZombieModel extends AbstractZombieModel<SpecialZombie> {
        private final List<ModelPart> plates = new ArrayList<>();

        ZombieModel(ModelPart root) {
            super(root);
            if (this.head.hasChild("plate_head")) plates.add(this.head.getChild("plate_head"));
            if (this.body.hasChild("plate_body")) plates.add(this.body.getChild("plate_body"));
            if (this.rightArm.hasChild("plate_arm")) plates.add(this.rightArm.getChild("plate_arm"));
            if (this.leftArm.hasChild("plate_arm")) plates.add(this.leftArm.getChild("plate_arm"));
        }

        @Override
        public boolean isAggressive(SpecialZombie z) {
            return z.isAggressive();
        }

        @Override
        public void setupAnim(SpecialZombie z, float limbSwing, float limbSwingAmount, float ageInTicks, float headYaw, float headPitch) {
            super.setupAnim(z, limbSwing, limbSwingAmount, ageInTicks, headYaw, headPitch);
            this.hat.visible = false;
            boolean on = z.isPlated();
            for (ModelPart p : plates) p.visible = on;
        }
    }

    /** Draws the model once more, fully lit, with a texture that is blank except for the glowing bits. */
    private static final class Glow<T extends Entity, M extends EntityModel<T>> extends EyesLayer<T, M> {
        private final RenderType type;

        Glow(RenderLayerParent<T, M> parent, String name) {
            super(parent);
            this.type = RenderType.eyes(skin(name + "_eyes"));
        }

        @Override
        public RenderType renderType() {
            return type;
        }
    }

    private static final class ZombieRenderer extends HumanoidMobRenderer<SpecialZombie, ZombieModel> {
        private final ResourceLocation texture;
        private final float wide;
        private final float tall;

        ZombieRenderer(EntityRendererProvider.Context ctx, String name, float wide, float tall) {
            super(ctx, new ZombieModel(ctx.bakeLayer(layer(name))), 0.5F * wide);
            this.texture = skin(name);
            this.wide = wide;
            this.tall = tall;
            addLayer(new Glow<>(this, name));
        }

        @Override
        public ResourceLocation getTextureLocation(SpecialZombie z) {
            return texture;
        }

        @Override
        protected void scale(SpecialZombie z, PoseStack pose, float partialTick) {
            pose.scale(wide, tall, wide);
        }
    }

    private static final class HoundRenderer extends MobRenderer<NightHound, WolfModel<NightHound>> {
        private static final ResourceLocation TEXTURE = skin("night_hound");

        HoundRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new WolfModel<>(ctx.bakeLayer(ModelLayers.WOLF)), 0.6F);
            addLayer(new Glow<>(this, "night_hound"));
        }

        @Override
        protected float getBob(NightHound hound, float partialTick) {
            return hound.getTailAngle();
        }

        @Override
        public ResourceLocation getTextureLocation(NightHound hound) {
            return TEXTURE;
        }

        @Override
        protected void scale(NightHound hound, PoseStack pose, float partialTick) {
            pose.scale(1.25F, 1.25F, 1.25F);
        }
    }

    private static final class LeaperRenderer extends MobRenderer<Leaper, SpiderModel<Leaper>> {
        private static final ResourceLocation TEXTURE = skin("leaper");

        LeaperRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new SpiderModel<>(ctx.bakeLayer(ModelLayers.SPIDER)), 0.8F);
            addLayer(new Glow<>(this, "leaper"));
        }

        @Override
        protected float getFlipDegrees(Leaper leaper) {
            return 180.0F;
        }

        @Override
        public ResourceLocation getTextureLocation(Leaper leaper) {
            return TEXTURE;
        }
    }
}
