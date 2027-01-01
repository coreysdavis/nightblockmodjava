package dev.nightblock;

import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(Nightblock.MODID)
public class Nightblock {
    public static final String MODID = "nightblock";
    public static final Logger LOG = LogUtils.getLogger();

    public Nightblock() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ZoneGate.init();
        CryptDoors.init();
        Grinder.init();
        Press.init();
        KeyForge.init();
        PropMotion.init();
        Bakehouse.init();
        Vending.init();
        ModContent.BLOCKS.register(bus);
        ZoneGate.TILES.register(bus);
        ModContent.ITEMS.register(bus);
        ModContent.PARTICLES.register(bus);
        ModMobs.ENTITIES.register(bus);
        Sfx.SOUNDS.register(bus);
        bus.addListener(ModContent::creativeTab);
        bus.addListener(ModMobs::creativeTab);
        bus.addListener(ModMobs::attributes);
        MinecraftForge.EVENT_BUS.register(new Events());
        MinecraftForge.EVENT_BUS.register(new Melee());
        MinecraftForge.EVENT_BUS.register(new Purse());
        MinecraftForge.EVENT_BUS.register(new Grenades());
        MinecraftForge.EVENT_BUS.register(ChestSort.class);
        Placed.init();
        Areas.init();
        WonderForms.init();
        WonderShots.init();
        WonderMore.init();
        WonderWorks.init();
        WonderFeats.init();
        WonderTricks.init();
        WonderActs.init();
        WonderFinals.init();
        Limbs.init();
        TaczJam.init();
        TaczHeat.init();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(Machines::onInteract);
        Net.register();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            NbConfig.readOwn();
            ClientHooks.init();
            TaczUnstick.init();
            AutoReload.init();
            ClientFx.init();
            VitalsHud.init();
            CompassHud.init();
            HoldRing.init();
            Gloom.init();
            Colossus.init();
            DevourFx.init();
            GulletClient.init();
            BoardDropClient.init();
            PostRunClient.init();
            MapClient.init();
            LooksClient.init();
            LimbsClient.init();
            bus.addListener(LimbsClient::layers);
            GearClient.init();
            GearSlotsClient.init();
            FlashClient.init();
            GrenadeClient.init();
            InvSortClient.init();
            VersionTag.initClient();
            ChestSortClient.init();
            GnomeScareClient.init();
            bus.addListener(FlashClient::keys);
            bus.addListener(GrenadeClient::keys);
            bus.addListener(GearClient::keys);
            bus.addListener(GearClient::layers);
            bus.addListener(LooksClient::layers);
            NoticeHud.init();
            bus.addListener(MapClient::keys);
            WispField.init();
            FKey.init();
            MeleeClient.init();
            TaczMelee.init();
            MeleeAnims.init();
            KnifePose.init();
            Banner.init();
            OwnAudio.init(bus);
            GroundMist.init();
            bus.addListener(MoonSky::register);
            bus.addListener(GuardianSky::register);
            bus.addListener(ClientModels::layers);
            bus.addListener(ClientModels::renderers);
            bus.addListener(ClientModels::colours);
            bus.addListener(ZoneGateRenderer::models);
            bus.addListener(CryptDoorsClient::models);
            bus.addListener(PropMotionClient::models);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(PropMotionClient::onChunk);
            bus.addListener(WonderParts::models);
            WonderParts.init();
            ShotFx.init();
            WonderFx.init();
            WonderWorksFx.init();
            WonderFeatsFx.init();
            WonderTricksFx.init();
            WonderActsFx.init();
            WonderFinalsFx.init();
            bus.addListener(BoardWisp::providers);
            if (DebugBot.enabled()) {
                // Dev-only test driver; the class is not in the released jar.
                try {
                    Class.forName("dev.nightblock.devtest.ClientDriver").getMethod("init").invoke(null);
                } catch (ReflectiveOperationException ignored) {}
            }
        }
    }
}
