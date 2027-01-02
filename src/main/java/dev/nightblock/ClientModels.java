package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.nightblock.ModMobs.Leaper;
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
import net.minecraft.client.renderer.entity.layers.WolfCollarLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

/** Client only: models and skins for Nightblock's own monsters. */
public final class ClientModels {
    private ClientModels() {}

    private static final String[] ZOMBIES = {"bomber", "rotgut", "wailer", "brute", "gravecaller", "risen", "juggernaut", "reaper_king",
            "spitter", "broodmother", "broodling", "lanternjaw", "hollow", "grave_knight", "rattler", "gravebow"};

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(new ResourceLocation(Nightblock.MODID, name), "main");
    }

    private static ResourceLocation skin(String name) {
        return new ResourceLocation(Nightblock.MODID, "textures/entity/" + name + ".png");
    }

    /** The Eclipse bow and crossbow are drawn, loaded and held as the game's own are (their models choose by these). */
    private static void bows() {
        net.minecraft.world.item.Item bow = EclipseBows.BOW.get(), cross = EclipseBows.CROSSBOW.get();
        ResourceLocation pull = new ResourceLocation("pull"), pulling = new ResourceLocation("pulling");
        net.minecraft.client.renderer.item.ItemProperties.register(bow, pull, (st, l, who, n) -> who == null || who.getUseItem() != st ? 0F : (st.getUseDuration() - who.getUseItemRemainingTicks()) / 20F);
        net.minecraft.client.renderer.item.ItemProperties.register(bow, pulling, (st, l, who, n) -> who != null && who.isUsingItem() && who.getUseItem() == st ? 1F : 0F);
        net.minecraft.client.renderer.item.ItemProperties.register(cross, pull, (st, l, who, n) -> who == null || net.minecraft.world.item.CrossbowItem.isCharged(st) ? 0F
                : (st.getUseDuration() - who.getUseItemRemainingTicks()) / (float) net.minecraft.world.item.CrossbowItem.getChargeDuration(st));
        net.minecraft.client.renderer.item.ItemProperties.register(cross, pulling, (st, l, who, n) -> who != null && who.isUsingItem() && who.getUseItem() == st
                && !net.minecraft.world.item.CrossbowItem.isCharged(st) ? 1F : 0F);
        net.minecraft.client.renderer.item.ItemProperties.register(cross, new ResourceLocation("charged"), (st, l, who, n) -> net.minecraft.world.item.CrossbowItem.isCharged(st) ? 1F : 0F);
    }

    static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        for (String z : ZOMBIES) e.registerLayerDefinition(layer(z), () -> body(z));
        e.registerLayerDefinition(layer("sentry"), ClientModels::sentry);
        e.registerLayerDefinition(layer("sky_balloon"), ClientModels::balloon);
        e.registerLayerDefinition(Peddler.LAYER, PeddlerMesh::create);
        for (String k : KeeperMeshes.LOOKS) e.registerLayerDefinition(KeeperModel.layer(k), () -> KeeperMeshes.create(k));
        e.registerLayerDefinition(DiscoHenModel.LAYER, DiscoHenModel::create);
        e.registerLayerDefinition(CoffinwrightModel.LAYER, CoffinwrightModel::create);
        e.registerLayerDefinition(EyeBatModel.LAYER, EyeBatModel::create);
        e.registerLayerDefinition(GnomlingModel.LAYER, GnomlingModel::create);
        e.registerLayerDefinition(PetModels.DOG, PetModels.Dog::create);
        e.registerLayerDefinition(PetModels.HAND, PetModels.Hand::create);
        e.registerLayerDefinition(PetModels.MOTH, PetModels.Moth::create);
        e.registerLayerDefinition(PetModels.HEN, PetModels.Hen::create);
        e.registerLayerDefinition(PetModels.SHEPHERD, PetModels.Shepherd::create);
        e.registerLayerDefinition(PetModels.PIT_BULL, PetModels.PitBull::create);
        e.registerLayerDefinition(GnomeScareModel.LAYER, GnomeScareModel::create);
        e.registerLayerDefinition(CarrierModel.LAYER, CarrierModel::create);
        e.registerLayerDefinition(LamplighterModel.LAYER, LamplighterModel::create);
        e.registerLayerDefinition(CrucifiedModel.LAYER, CrucifiedModel::create);
        e.registerLayerDefinition(StevedoreModel.LAYER, StevedoreModel::create);
        e.registerLayerDefinition(ChoirModel.LAYER, ChoirModel::create);
        WardenModels.layers(e);
        GuardianModels.layers(e);
        e.registerLayerDefinition(FerrymanModel.LAYER, FerrymanModel::create);
        e.registerLayerDefinition(GulletClient.BLADE, GulletClient.BladeModel::create);
    }

    /** The booth's canvas takes the colour of the island's awning. */
    static void colours(net.minecraftforge.client.event.RegisterColorHandlersEvent.Block e) {
        e.register((state, level, pos, tint) -> {
            float[] c = state.getValue(Keepers.BoothBlock.COLOR).getTextureDiffuseColors();
            return ((int) (c[0] * 255) << 16) | ((int) (c[1] * 255) << 8) | (int) (c[2] * 255);
        }, Keepers.BOOTH.get());
    }

    static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        bows();
        zombie(e, ModMobs.BOMBER, "bomber", 1.0F, 1.0F);
        zombie(e, ModMobs.ROTGUT, "rotgut", 1.1F, 1.0F);
        zombie(e, ModMobs.WAILER, "wailer", 0.92F, 1.12F);
        zombie(e, ModMobs.BRUTE, "brute", 1.25F, 1.25F);
        zombie(e, ModMobs.GRAVECALLER, "gravecaller", 1.0F, 1.0F);
        zombie(e, ModMobs.RISEN, "risen", 0.95F, 0.95F);
        zombie(e, ModMobs.JUGGERNAUT, "juggernaut", 2.0F, 2.0F);
        zombie(e, ModMobs.REAPER_KING, "reaper_king", 1.45F, 1.5F);
        zombie(e, ModMobs.SPITTER, "spitter", 1.0F, 1.0F);
        zombie(e, ModMobs.BROODMOTHER, "broodmother", 1.4F, 1.3F);
        zombie(e, ModMobs.BROODLING, "broodling", 1.0F, 1.0F);
        zombie(e, ModMobs.LANTERNJAW, "lanternjaw", 1.05F, 1.22F);
        zombie(e, ModMobs.HOLLOW, "hollow", 1.0F, 1.0F);
        zombie(e, ModMobs.GRAVE_KNIGHT, "grave_knight", 1.1F, 1.06F);
        e.registerEntityRenderer(ModMobs.RATTLER.get(), ctx -> new ArcherRenderer(ctx, "rattler", 1.0F, 0.95F));
        e.registerEntityRenderer(ModMobs.GRAVEBOW.get(), ctx -> new ArcherRenderer(ctx, "gravebow", 1.05F, 1.16F));
        e.registerEntityRenderer(Goo.GLOB.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        e.registerEntityRenderer(Goo.PUDDLE.get(), GooRenderer::new);
        e.registerEntityRenderer(ModMobs.SENTRY.get(), SentryRenderer::new);
        e.registerBlockEntityRenderer(ZoneGate.TILE.get(), ctx -> new ZoneGateRenderer());
        e.registerBlockEntityRenderer(CryptDoors.TILE.get(), ctx -> new CryptDoorsClient());
        e.registerBlockEntityRenderer(Grinder.TILE.get(), ctx -> new GrinderRenderer());
        e.registerBlockEntityRenderer(Press.TILE.get(), ctx -> new PressRenderer());
        e.registerBlockEntityRenderer(KeyForge.TILE.get(), ctx -> new KeyForgeRenderer());
        e.registerBlockEntityRenderer(PropMotion.TILE.get(), ctx -> new PropMotionClient());
        e.registerBlockEntityRenderer(Bakehouse.OVEN_TILE.get(), ctx -> new BakehouseRenderer<>("bakehouse_oven", true));
        e.registerBlockEntityRenderer(Bakehouse.DOOR_TILE.get(), ctx -> new BakehouseRenderer.Doors());
        e.registerBlockEntityRenderer(Vending.TILE.get(), ctx -> new VendingRenderer());
        e.registerEntityRenderer(NightTrap.TYPE.get(), TrapRenderer::new);
        e.registerEntityRenderer(Grenades.THROWN.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        e.registerEntityRenderer(Grenades.DISCO_HEN.get(), DiscoHenModel.Renderer::new);
        e.registerEntityRenderer(ModMobs.SKY_BALLOON.get(), BalloonRenderer::new);
        e.registerEntityRenderer(Tarot.TYPE.get(), TarotClient.Renderer::new);
        e.registerEntityRenderer(Wares.CAN.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        e.registerEntityRenderer(Shafts.SHAFT.get(), ShaftsClient.Arrows::new);
        e.registerEntityRenderer(Shafts.BIND.get(), ShaftsClient.Ropes::new);
        e.registerEntityRenderer(ModMobs.NIGHT_HOUND.get(), ctx -> new HoundRenderer(ctx, "night_hound", false));
        e.registerEntityRenderer(ModMobs.TAMED_HOUND.get(), ctx -> new HoundRenderer(ctx, "night_hound_tame", true));
        e.registerEntityRenderer(ModMobs.LEAPER.get(), LeaperRenderer::new);
        e.registerEntityRenderer(ModMobs.COFFINWRIGHT.get(), CoffinwrightModel.Renderer::new);
        e.registerEntityRenderer(ModMobs.EYE_BAT.get(), EyeBatModel.Renderer::new);
        e.registerEntityRenderer(Gnomlings.TYPE.get(), GnomlingModel.Renderer::new);
        e.registerEntityRenderer(Pets.DOG.get(), PetModels.DogRenderer::new);
        e.registerEntityRenderer(Pets.HAND.get(), PetModels.HandRenderer::new);
        e.registerEntityRenderer(Pets.MOTH.get(), PetModels.MothRenderer::new);
        e.registerEntityRenderer(Pets.HEN.get(), PetModels.HenRenderer::new);
        e.registerEntityRenderer(Pets.SHEPHERD.get(), ctx -> new PetModels.GoodDogRenderer(ctx, new PetModels.Shepherd(ctx.bakeLayer(PetModels.SHEPHERD)), "german_shepherd"));
        e.registerEntityRenderer(Pets.PIT_BULL.get(), ctx -> new PetModels.GoodDogRenderer(ctx, new PetModels.PitBull(ctx.bakeLayer(PetModels.PIT_BULL)), "pit_bull"));
        e.registerEntityRenderer(ModMobs.PALLBEARER.get(), CarrierModel.Renderer::new);
        e.registerEntityRenderer(Lamplighter.TYPE.get(), LamplighterModel.Renderer::new);
        e.registerEntityRenderer(Choir.TYPE.get(), ChoirModel.Renderer::new);
        e.registerEntityRenderer(Crucified.TYPE.get(), CrucifiedModel.Renderer::new);
        e.registerEntityRenderer(Stevedore.TYPE.get(), StevedoreModel.Renderer::new);
        e.registerEntityRenderer(Midwife.TYPE.get(), MidwifeClient.Renderer::new);
        e.registerEntityRenderer(Midwife.SACK.get(), MidwifeClient.SackRenderer::new);
        e.registerEntityRenderer(Flares.TYPE.get(), LamplighterModel.FlareRenderer::new);
        e.registerEntityRenderer(ModMobs.KEEPER.get(), KeeperRenderer::new);
        WardenModels.renderers(e);
        GuardianModels.renderers(e);
        e.registerEntityRenderer(Ferryman.TYPE.get(), FerrymanModel.Renderer::new);
        e.registerEntityRenderer(Gullet.BLADE.get(), GulletClient.BladeRenderer::new);
        e.registerEntityRenderer(Gullet.COIL.get(), GulletClient.CoilRenderer::new);
        e.registerEntityRenderer(EclipseTools.THROWN.get(), EclipseToolsClient.ThrownRenderer::new);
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
            case "spitter" -> {
                head.addOrReplaceChild("sac", CubeListBuilder.create().texOffs(0, 32).addBox(-3.5F, -2.0F, -7.0F, 7.0F, 6.0F, 5.0F), PartPose.ZERO);
                torso.addOrReplaceChild("hump", CubeListBuilder.create().texOffs(24, 32).addBox(-4.0F, 0.0F, 2.0F, 8.0F, 8.0F, 4.0F), PartPose.ZERO);
                torso.addOrReplaceChild("hump_small", CubeListBuilder.create().texOffs(48, 32).addBox(-1.0F, -3.0F, 1.0F, 4.0F, 3.0F, 4.0F), PartPose.ZERO);
            }
            case "broodmother" -> {
                torso.addOrReplaceChild("sack", CubeListBuilder.create().texOffs(0, 32).addBox(-5.5F, -1.0F, 2.0F, 11.0F, 13.0F, 8.0F), PartPose.rotation(0.12F, 0.0F, 0.0F));
                torso.addOrReplaceChild("belly", CubeListBuilder.create().texOffs(38, 32).addBox(-4.5F, 4.0F, -5.0F, 9.0F, 7.0F, 3.0F), PartPose.ZERO);
                torso.addOrReplaceChild("egg_a", CubeListBuilder.create().texOffs(0, 54).addBox(3.0F, 1.0F, 9.0F, 4.0F, 5.0F, 3.0F), PartPose.ZERO);
                torso.addOrReplaceChild("egg_b", CubeListBuilder.create().texOffs(14, 54).addBox(-6.5F, 5.0F, 8.0F, 4.0F, 5.0F, 3.0F), PartPose.ZERO);
            }
            case "lanternjaw" -> {
                head.addOrReplaceChild("hood", CubeListBuilder.create().texOffs(0, 32).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.75F)), PartPose.ZERO);
                torso.addOrReplaceChild("robe", CubeListBuilder.create().texOffs(32, 32).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.5F)), PartPose.ZERO);
                rightLeg.addOrReplaceChild("skirt", CubeListBuilder.create().texOffs(0, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 11.0F, 4.0F, new CubeDeformation(0.45F)), PartPose.ZERO);
                leftLeg.addOrReplaceChild("skirt", CubeListBuilder.create().texOffs(16, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 11.0F, 4.0F, new CubeDeformation(0.45F)), PartPose.ZERO);
                head.addOrReplaceChild("lantern", CubeListBuilder.create().texOffs(32, 48).addBox(-2.5F, -2.5F, -7.0F, 5.0F, 6.0F, 5.0F), PartPose.ZERO);
                head.addOrReplaceChild("lantern_cap", CubeListBuilder.create().texOffs(52, 48).addBox(-1.5F, 3.5F, -6.0F, 3.0F, 1.0F, 3.0F), PartPose.ZERO);
            }
            case "hollow" -> {
                head.addOrReplaceChild("brim", CubeListBuilder.create().texOffs(0, 32).addBox(-6.0F, -7.0F, -6.0F, 12.0F, 1.0F, 12.0F), PartPose.rotation(-0.06F, 0.0F, 0.05F));
                head.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(0, 45).addBox(-3.5F, -11.0F, -3.5F, 7.0F, 4.0F, 7.0F), PartPose.rotation(-0.06F, 0.0F, 0.05F));
            }
            case "grave_knight" -> {
                head.addOrReplaceChild("helm", CubeListBuilder.create().texOffs(0, 32).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.6F)), PartPose.ZERO);
                torso.addOrReplaceChild("tabard", CubeListBuilder.create().texOffs(32, 32).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.4F)), PartPose.ZERO);
                rightArm.addOrReplaceChild("pauldron", CubeListBuilder.create().texOffs(0, 48).addBox(-4.0F, -3.0F, -3.0F, 5.0F, 4.0F, 6.0F), PartPose.ZERO);
                leftArm.addOrReplaceChild("pauldron", CubeListBuilder.create().texOffs(22, 48).addBox(-1.0F, -3.0F, -3.0F, 5.0F, 4.0F, 6.0F), PartPose.ZERO);
                head.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(44, 48).addBox(-0.5F, -12.5F, -4.0F, 1.0F, 4.0F, 9.0F), PartPose.ZERO);
            }
            case "rattler", "gravebow" -> {
                // A skeleton's thin limbs.
                root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(40, 16).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.offset(-5.0F, 2.0F, 0.0F));
                root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(40, 16).mirror().addBox(-1.0F, -2.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.offset(5.0F, 2.0F, 0.0F));
                PartDefinition rl = root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 16).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.offset(-2.0F, 12.0F, 0.0F));
                PartDefinition ll = root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.offset(2.0F, 12.0F, 0.0F));
                if (kind.equals("rattler")) {
                    torso.addOrReplaceChild("rag", CubeListBuilder.create().texOffs(32, 32).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.35F)), PartPose.ZERO);
                } else {
                    head.addOrReplaceChild("hood", CubeListBuilder.create().texOffs(0, 32).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.75F)), PartPose.ZERO);
                    head.addOrReplaceChild("point", CubeListBuilder.create().texOffs(44, 0).addBox(-1.5F, -7.0F, 4.5F, 3.0F, 5.0F, 3.0F), PartPose.rotation(-0.25F, 0.0F, 0.0F));
                    torso.addOrReplaceChild("cape", CubeListBuilder.create().texOffs(32, 32).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.5F)), PartPose.ZERO);
                    torso.addOrReplaceChild("quiver", CubeListBuilder.create().texOffs(0, 48).addBox(-1.5F, -2.0F, 2.6F, 4.0F, 10.0F, 3.0F), PartPose.rotation(0.0F, 0.0F, 0.35F));
                    rl.addOrReplaceChild("skirt", CubeListBuilder.create().texOffs(16, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.3F)), PartPose.ZERO);
                    ll.addOrReplaceChild("skirt", CubeListBuilder.create().texOffs(32, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.3F)), PartPose.ZERO);
                }
            }
            default -> { }
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /**
     * Supply balloon (texture 128x192, painted by tools/make_balloon.py). Model space: y grows downwards and y=24 is the
     * entity's feet, as for mobs. Crate at the bottom, four ropes, a round striped balloon about three blocks up.
     */
    private static LayerDefinition balloon() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("crate", CubeListBuilder.create().texOffs(0, 166).addBox(-7.0F, 12.0F, -7.0F, 14.0F, 12.0F, 14.0F), PartPose.ZERO);
        CubeListBuilder ropes = CubeListBuilder.create().texOffs(116, 120)
                .addBox(-6.5F, -30.0F, -6.5F, 1.0F, 42.0F, 1.0F).addBox(5.5F, -30.0F, -6.5F, 1.0F, 42.0F, 1.0F)
                .addBox(-6.5F, -30.0F, 5.5F, 1.0F, 42.0F, 1.0F).addBox(5.5F, -30.0F, 5.5F, 1.0F, 42.0F, 1.0F);
        root.addOrReplaceChild("ropes", ropes, PartPose.ZERO);
        root.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(72, 144).addBox(-4.0F, -34.0F, -4.0F, 8.0F, 4.0F, 8.0F), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-12.0F, -66.0F, -12.0F, 24.0F, 32.0F, 24.0F), PartPose.ZERO);
        root.addOrReplaceChild("wide_x", CubeListBuilder.create().texOffs(0, 56).addBox(-14.0F, -60.0F, -10.0F, 28.0F, 20.0F, 20.0F), PartPose.ZERO);
        root.addOrReplaceChild("wide_z", CubeListBuilder.create().texOffs(0, 96).addBox(-10.0F, -60.0F, -14.0F, 20.0F, 20.0F, 28.0F), PartPose.ZERO);
        root.addOrReplaceChild("cap", CubeListBuilder.create().texOffs(0, 144).addBox(-9.0F, -70.0F, -9.0F, 18.0F, 4.0F, 18.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 192);
    }

    private static final class BalloonModel extends net.minecraft.client.model.HierarchicalModel<Balloons.SkyBalloon> {
        private final ModelPart root;

        BalloonModel(ModelPart root) {
            this.root = root;
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(Balloons.SkyBalloon b, float a, float c, float age, float yaw, float pitch) {
        }
    }

    private static final class BalloonRenderer extends net.minecraft.client.renderer.entity.EntityRenderer<Balloons.SkyBalloon> {
        private static final ResourceLocation TEXTURE = skin("sky_balloon");
        private final BalloonModel model;

        BalloonRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
            this.model = new BalloonModel(ctx.bakeLayer(layer("sky_balloon")));
            this.shadowRadius = 0.5F;
        }

        @Override
        public void render(Balloons.SkyBalloon b, float yaw, float partial, PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light) {
            pose.pushPose();
            float t = b.tickCount + partial;
            // A gentle bob and sway, drawn only: the entity itself stays put.
            pose.translate(0.0, Math.sin(t * 0.05) * 0.12, 0.0);
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180.0F - b.getYRot() + (float) Math.sin(t * 0.03) * 6.0F));
            pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees((float) Math.sin(t * 0.04) * 2.0F));
            pose.scale(-1.0F, -1.0F, 1.0F);
            pose.translate(0.0, -1.501, 0.0);
            model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light,
                    net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            pose.popPose();
            super.render(b, yaw, partial, pose, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(Balloons.SkyBalloon b) {
            return TEXTURE;
        }
    }

    /**
     * The Sentry Gun (0.42.0): three splayed legs on a hub, a short column, and a head - a dark gun body with a short
     * barrel, an amber lamp and a red ammo drum on its back - that turns to aim and rocks back when it fires. Two gauges
     * on the drum shrink as the ammo runs down. Texture 64x64, painted by tools/make_textures.py.
     */
    private static LayerDefinition sentry() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hub", CubeListBuilder.create().texOffs(0, 42).addBox(-2.5F, -1.5F, -2.5F, 5.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 13.0F, 0.0F));
        root.addOrReplaceChild("column", CubeListBuilder.create().texOffs(36, 16).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F),
                PartPose.offset(0.0F, 6.0F, 0.0F));
        for (int i = 0; i < 3; i++) {
            float yaw = (float) (Math.PI / 3.0 + i * 2.0 * Math.PI / 3.0);
            PartDefinition leg = root.addOrReplaceChild("leg" + i, CubeListBuilder.create().texOffs(48, 16).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 13.0F, 2.0F),
                    PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.55F, yaw, 0.0F));
            leg.addOrReplaceChild("foot", CubeListBuilder.create().texOffs(48, 32).addBox(-1.5F, -1.0F, -1.0F, 3.0F, 2.0F, 4.0F),
                    PartPose.offsetAndRotation(0.0F, 12.5F, 0.0F, -0.55F, 0.0F, 0.0F));
        }
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -6.0F, -4.0F, 7.0F, 7.0F, 8.0F),
                PartPose.offset(0.0F, 7.0F, 0.0F));
        head.addOrReplaceChild("barrel", CubeListBuilder.create().texOffs(32, 0).addBox(-1.5F, -4.0F, -9.0F, 3.0F, 3.0F, 5.0F), PartPose.ZERO);
        head.addOrReplaceChild("drum", CubeListBuilder.create().texOffs(0, 16).addBox(-5.0F, -9.0F, 1.0F, 10.0F, 7.0F, 7.0F), PartPose.ZERO);
        head.addOrReplaceChild("gauge_l", CubeListBuilder.create().texOffs(0, 32).addBox(-0.5F, -5.0F, -1.5F, 1.0F, 5.0F, 3.0F),
                PartPose.offset(5.2F, -3.0F, 4.5F));
        head.addOrReplaceChild("gauge_r", CubeListBuilder.create().texOffs(0, 32).addBox(-0.5F, -5.0F, -1.5F, 1.0F, 5.0F, 3.0F),
                PartPose.offset(-5.2F, -3.0F, 4.5F));
        // 0.139.0: one head piece per kind on the same body. Rattler: four thin barrels round a spindle, with two
        // green collars, that turn a step each shot.
        PartDefinition rattler = head.addOrReplaceChild("rattler", CubeListBuilder.create().texOffs(48, 0).addBox(-1.0F, -1.0F, -3.0F, 2.0F, 2.0F, 3.0F)
                .texOffs(20, 50).addBox(-2.0F, -2.0F, -6.0F, 4.0F, 4.0F, 1.0F)
                .texOffs(20, 50).addBox(-2.0F, -2.0F, -10.0F, 4.0F, 4.0F, 1.0F), PartPose.offset(0.0F, -2.5F, -4.0F));
        float[][] around = {{1.2F, 0.0F}, {-1.2F, 0.0F}, {0.0F, 1.2F}, {0.0F, -1.2F}};
        for (int i = 0; i < around.length; i++) {
            rattler.addOrReplaceChild("tube" + i, CubeListBuilder.create().texOffs(0, 50).addBox(around[i][0] - 0.5F, around[i][1] - 0.5F, -10.5F, 1.0F, 1.0F, 7.0F),
                    PartPose.ZERO);
        }
        // Thumper: one fat barrel with gold bands and a wide muzzle brake.
        head.addOrReplaceChild("thumper", CubeListBuilder.create().texOffs(36, 50).addBox(-2.0F, -2.0F, -10.0F, 4.0F, 4.0F, 10.0F)
                .texOffs(0, 58).addBox(-3.0F, -1.5F, -11.5F, 6.0F, 3.0F, 2.0F), PartPose.offset(0.0F, -2.5F, -3.5F));
        // Lobber: a short, wide blue tube tipped up at the sky.
        head.addOrReplaceChild("lobber", CubeListBuilder.create().texOffs(20, 32).addBox(-2.5F, -2.5F, -6.0F, 5.0F, 5.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, -5.0F, -1.0F, -0.9F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static final class SentryModel extends net.minecraft.client.model.HierarchicalModel<ModMobs.Sentry> {
        private final ModelPart root;
        private final ModelPart head;
        private final ModelPart barrel;
        private final ModelPart gaugeL;
        private final ModelPart gaugeR;
        private final ModelPart rattler;
        private final ModelPart thumper;
        private final ModelPart lobber;

        SentryModel(ModelPart root) {
            this.root = root;
            this.head = root.getChild("head");
            this.barrel = head.getChild("barrel");
            this.rattler = head.getChild("rattler");
            this.thumper = head.getChild("thumper");
            this.lobber = head.getChild("lobber");
            this.gaugeL = head.getChild("gauge_l");
            this.gaugeR = head.getChild("gauge_r");
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(ModMobs.Sentry s, float limbSwing, float limbSwingAmount, float ageInTicks, float headYaw, float headPitch) {
            root().getAllParts().forEach(ModelPart::resetPose);
            // The shot kicks: the head snaps back and up, then settles over a quarter of a second.
            float r = s.recoil(ageInTicks);
            int kind = s.kind();
            this.head.yRot = headYaw * ((float) Math.PI / 180F);
            this.barrel.visible = false;
            this.rattler.visible = kind == ModMobs.Sentry.RATTLER;
            this.thumper.visible = kind == ModMobs.Sentry.THUMPER;
            this.lobber.visible = kind == ModMobs.Sentry.LOBBER;
            if (kind == ModMobs.Sentry.LOBBER) {
                // The mortar keeps its tube up at the sky, and thumps down into its legs when it fires.
                this.head.xRot = -r * 0.15F;
                this.head.y += r * 1.0F;
                this.lobber.z += r * 1.0F;
            } else if (kind == ModMobs.Sentry.THUMPER) {
                this.head.xRot = headPitch * ((float) Math.PI / 180F) - r * 0.6F;
                this.head.z += r * 2.2F;
                this.thumper.z += r * 2.0F;
            } else {
                // The Rattler barely kicks; its barrels turn instead.
                this.head.xRot = headPitch * ((float) Math.PI / 180F) - r * 0.08F;
                this.head.z += r * 0.4F;
                this.rattler.zRot = s.spin(ageInTicks);
            }
            float fill = s.ammoFraction();
            for (ModelPart g : new ModelPart[]{gaugeL, gaugeR}) {
                g.visible = fill > 0.01F;
                g.yScale = Math.max(0.01F, fill);
            }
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

        /** Its light is seen even when it is not. */
        @Override
        public boolean shouldRender(SpecialZombie z, net.minecraft.client.renderer.culling.Frustum view, double x, double y, double zz) {
            return super.shouldRender(z, view, x, y, zz) || z.beam() != 0 && z.shone != null && view.isVisible(new net.minecraft.world.phys.AABB(z.getEyePosition(), z.shone));
        }

        @Override
        public void render(SpecialZombie z, float yaw, float partial, PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light) {
            super.render(z, yaw, partial, pose, buffers, light);
            if (z.beam() == 0 || z.shone == null || z.shoneBefore == null) return;
            net.minecraft.world.phys.Vec3 from = new net.minecraft.world.phys.Vec3(0, z.getEyeHeight() - 0.35, 0);
            net.minecraft.world.phys.Vec3 to = z.shoneBefore.lerp(z.shone, partial).subtract(z.getPosition(partial));
            net.minecraft.world.phys.Vec3 along = to.subtract(from);
            if (along.lengthSqr() < 0.01) return;
            net.minecraft.world.phys.Vec3 n = along.normalize();
            net.minecraft.world.phys.Vec3 a = n.cross(Math.abs(n.y) > 0.9 ? new net.minecraft.world.phys.Vec3(1, 0, 0) : new net.minecraft.world.phys.Vec3(0, 1, 0)).normalize(), b = n.cross(a);
            // Thin and amber while it looks for you, white when it holds still, and thick while it burns.
            int stage = z.beam();
            float beat = 0.85F + 0.15F * (float) Math.sin((z.tickCount + partial) * 1.7);
            com.mojang.blaze3d.vertex.VertexConsumer out = buffers.getBuffer(RenderType.lightning());
            org.joml.Matrix4f m = pose.last().pose();
            float[] core = stage == 1 ? new float[]{1.0F, 0.62F, 0.15F, 0.55F} : new float[]{1.0F, 0.93F, 0.7F, 0.9F};
            tube(out, m, from, to, a, b, (stage == 1 ? 0.02 : stage == 2 ? 0.035 : 0.13) * beat, core);
            tube(out, m, from, to, a, b, (stage == 1 ? 0.06 : stage == 2 ? 0.10 : 0.32) * beat, new float[]{1.0F, 0.5F, 0.1F, stage == 1 ? 0.18F : 0.32F});
        }

        /** Four flat sides from one point to the other, seen from inside and out. */
        private static void tube(com.mojang.blaze3d.vertex.VertexConsumer out, org.joml.Matrix4f m, net.minecraft.world.phys.Vec3 p, net.minecraft.world.phys.Vec3 q,
                                 net.minecraft.world.phys.Vec3 a, net.minecraft.world.phys.Vec3 b, double w, float[] c) {
            for (int i = 0; i < 4; i++) {
                double t0 = Math.PI / 2 * i + Math.PI / 4, t1 = t0 + Math.PI / 2;
                net.minecraft.world.phys.Vec3 u = a.scale(Math.cos(t0) * w).add(b.scale(Math.sin(t0) * w)), v = a.scale(Math.cos(t1) * w).add(b.scale(Math.sin(t1) * w));
                for (net.minecraft.world.phys.Vec3 k : new net.minecraft.world.phys.Vec3[]{p.add(u), q.add(u), q.add(v), p.add(v), p.add(v), q.add(v), q.add(u), p.add(u)})
                    out.vertex(m, (float) k.x, (float) k.y, (float) k.z).color(c[0], c[1], c[2], c[3]).endVertex();
            }
        }
    }

    /** The bone archers: a skeleton's own poses, so the bow comes up as they draw. */
    private static final class ArcherRenderer extends HumanoidMobRenderer<BoneArcher, net.minecraft.client.model.SkeletonModel<BoneArcher>> {
        private final ResourceLocation texture;
        private final float wide;
        private final float tall;

        ArcherRenderer(EntityRendererProvider.Context ctx, String name, float wide, float tall) {
            super(ctx, new net.minecraft.client.model.SkeletonModel<>(ctx.bakeLayer(layer(name))), 0.45F);
            this.model.hat.visible = false;
            this.texture = skin(name);
            this.wide = wide;
            this.tall = tall;
            addLayer(new Glow<>(this, name));
        }

        @Override
        public ResourceLocation getTextureLocation(BoneArcher z) {
            return texture;
        }

        @Override
        protected void scale(BoneArcher z, PoseStack pose, float partialTick) {
            pose.scale(wide, tall, wide);
        }
    }

    /** Night Hounds, wild and tamed: a tamed one has calm blue eyes and markings instead of embers, and wears a collar. */
    private static final class HoundRenderer extends MobRenderer<Wolf, WolfModel<Wolf>> {
        private final ResourceLocation texture;

        HoundRenderer(EntityRendererProvider.Context ctx, String name, boolean collar) {
            this(ctx, ctx.bakeLayer(ModelLayers.WOLF), name, collar);
        }

        private HoundRenderer(EntityRendererProvider.Context ctx, net.minecraft.client.model.geom.ModelPart root, String name, boolean collar) {
            super(ctx, new WolfModel<>(root), 0.6F);
            LimbsClient.roots.put(getModel(), root);
            this.texture = skin(name);
            addLayer(new Glow<>(this, name));
            if (collar) addLayer(new WolfCollarLayer(this));
        }

        @Override
        protected float getBob(Wolf hound, float partialTick) {
            return hound.getTailAngle();
        }

        @Override
        public ResourceLocation getTextureLocation(Wolf hound) {
            return texture;
        }

        @Override
        protected void scale(Wolf hound, PoseStack pose, float partialTick) {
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
