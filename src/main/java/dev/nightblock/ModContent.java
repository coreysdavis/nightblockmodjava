package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The station blocks. They reuse vanilla textures. */
public final class ModContent {
    private ModContent() {}

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Nightblock.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Nightblock.MODID);

    public enum Station { MYSTERY_CRATE, ARSENAL_BENCH, PERK_SHRINE, RELIC_SHRINE, MARKET_STALL }

    public static final RegistryObject<Block> MYSTERY_CRATE = station("mystery_crate", Station.MYSTERY_CRATE, MapColor.COLOR_PURPLE, 9);
    public static final RegistryObject<Block> ARSENAL_BENCH = station("arsenal_bench", Station.ARSENAL_BENCH, MapColor.METAL, 0);
    public static final RegistryObject<Block> PERK_SHRINE = station("perk_shrine", Station.PERK_SHRINE, MapColor.COLOR_MAGENTA, 9);
    public static final RegistryObject<Block> RELIC_SHRINE = station("relic_shrine", Station.RELIC_SHRINE, MapColor.DEEPSLATE, 6);
    /** Only sky islands place these, and they cannot be mined: the stall stays on its island. */
    public static final RegistryObject<Block> MARKET_STALL = registerStation("market_stall", Station.MARKET_STALL,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(-1.0F, 3600000.0F).sound(SoundType.WOOD).lightLevel(s -> 6).noLootTable());

    /** The beam weapons supply balloons bring (see RayGun). */
    public static final RegistryObject<Item> SPARKCASTER = ITEMS.register("sparkcaster", () -> new RayGun(RayGun.Kind.SPARK, new Item.Properties()));
    public static final RegistryObject<Item> FROSTBLOOM = ITEMS.register("frostbloom", () -> new RayGun(RayGun.Kind.FROST, new Item.Properties()));

    private static RegistryObject<Block> station(String name, Station kind, MapColor color, int light) {
        return registerStation(name, kind, BlockBehaviour.Properties.of().mapColor(color).strength(2.5F, 1200.0F).sound(SoundType.METAL).lightLevel(s -> light));
    }

    private static RegistryObject<Block> registerStation(String name, Station kind, BlockBehaviour.Properties props) {
        RegistryObject<Block> block = BLOCKS.register(name, () -> new StationBlock(kind, props));
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    static void creativeTab(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            e.accept(MYSTERY_CRATE);
            e.accept(ARSENAL_BENCH);
            e.accept(PERK_SHRINE);
            e.accept(RELIC_SHRINE);
            e.accept(MARKET_STALL);
        }
        if (e.getTabKey() == CreativeModeTabs.COMBAT) {
            e.accept(SPARKCASTER);
            e.accept(FROSTBLOOM);
        }
    }

    public static class StationBlock extends Block {
        private final Station kind;

        public StationBlock(Station kind, Properties props) {
            super(props);
            this.kind = kind;
        }

        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                switch (kind) {
                    case MYSTERY_CRATE -> Menus.mysteryCrate(sp, pos);
                    case ARSENAL_BENCH -> Menus.arsenal(sp);
                    case PERK_SHRINE -> Menus.perks(sp);
                    case RELIC_SHRINE -> Menus.main(sp);
                    case MARKET_STALL -> Islands.openStall(sp, pos);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}
