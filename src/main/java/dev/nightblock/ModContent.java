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
    public static final DeferredRegister<net.minecraft.core.particles.ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, Nightblock.MODID);
    /** The green ghost-flames about coffin boards (0.49.0, BoardWisp). */
    public static final RegistryObject<net.minecraft.core.particles.SimpleParticleType> BOARD_WISP =
            PARTICLES.register("board_wisp", () -> new net.minecraft.core.particles.SimpleParticleType(false));

    public enum Station { MYSTERY_CRATE, ARSENAL_BENCH, PERK_SHRINE, RELIC_SHRINE, MARKET_STALL }

    public static final RegistryObject<Block> MYSTERY_CRATE = station("mystery_crate", Station.MYSTERY_CRATE, MapColor.COLOR_PURPLE, 9);
    public static final RegistryObject<Block> ARSENAL_BENCH = station("arsenal_bench", Station.ARSENAL_BENCH, MapColor.METAL, 0);
    public static final RegistryObject<Block> PERK_SHRINE = station("perk_shrine", Station.PERK_SHRINE, MapColor.COLOR_MAGENTA, 9);
    public static final RegistryObject<Block> RELIC_SHRINE = station("relic_shrine", Station.RELIC_SHRINE, MapColor.DEEPSLATE, 6);
    /** Only sky islands place these, and they cannot be mined: the stall stays on its island. */
    public static final RegistryObject<Block> MARKET_STALL = registerStation("market_stall", Station.MARKET_STALL,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(-1.0F, 3600000.0F).sound(SoundType.WOOD).lightLevel(s -> 6).noLootTable());

    /** The Coffinwright's boards (0.47.0): axe-cut, will not burn, weak; its own rot away, players' stay (see Coffinwright.Board). */
    public static final RegistryObject<Block> COFFIN_BOARD = BLOCKS.register("coffin_board", () -> new Coffinwright.Board(
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(0.6F, 1.0F).sound(SoundType.WOOD)));
    /** Road barricades (0.63.0): boards monsters pull off one by one, bullets fly through (see Gates). */
    public static final RegistryObject<Block> BARRICADE = BLOCKS.register("night_barricade", () -> new Gates.Barricade(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(-1.0F, 3600000.0F).sound(SoundType.WOOD).noOcclusion().noLootTable()
                    .isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)));
    /** Coldfire (0.50.0): Psycoke, what a furnace makes of a coffin board, and the green torches made from it. */
    /** The Night Knife (0.53.0): everyone's first weapon. See Melee. */
    public static final RegistryObject<Item> NIGHT_KNIFE = ITEMS.register("night_knife", () -> new Melee.Knife(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> PSYCOKE = ITEMS.register("psycoke", () -> new Item(new Item.Properties()));
    /** 0.113.0: only a picture - the team's keys are a count, not an item - for the map, the corner and the notices. */
    /** The Crypt's skull doors take one each (0.187.0, see KeyForge). */
    public static final RegistryObject<Item> SKULL_KEY = ITEMS.register("skull_key", () -> new Item(new Item.Properties().stacksTo(16).fireResistant()));
    public static final RegistryObject<Item> OLD_KEY = ITEMS.register("old_key", () -> new Item(new Item.Properties().stacksTo(1)));
    /** 0.181.1: only for showing: the key going into a gate's lock and turning (Grid.keyTurn), a 3D model with a wide bow. */
    public static final RegistryObject<Item> GATE_KEY_TURN = ITEMS.register("gate_key_turn", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Block> COLDFIRE_TORCH = BLOCKS.register("coldfire_torch", () -> new Coldfire.Torch(
            BlockBehaviour.Properties.of().noCollission().instabreak().lightLevel(s -> 12).sound(SoundType.WOOD)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final RegistryObject<Block> COLDFIRE_WALL_TORCH = BLOCKS.register("coldfire_wall_torch", () -> new Coldfire.WallTorch(
            BlockBehaviour.Properties.of().noCollission().instabreak().lightLevel(s -> 12).sound(SoundType.WOOD)
                    .lootFrom(COLDFIRE_TORCH).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final RegistryObject<Item> COLDFIRE_TORCH_ITEM = ITEMS.register("coldfire_torch", () -> new net.minecraft.world.item.StandingAndWallBlockItem(
            COLDFIRE_TORCH.get(), COLDFIRE_WALL_TORCH.get(), new Item.Properties(), net.minecraft.core.Direction.DOWN));
    public static final RegistryObject<Item> COFFIN_BOARD_ITEM = ITEMS.register("coffin_board", () -> new BlockItem(COFFIN_BOARD.get(), new Item.Properties()));

    /**
     * Coffinwood (0.82.0): plain building wood that looks like the coffin board, for the Cemetery's timber buildings.
     * Unlike the board it does not rot, holds players up, is as strong as planks and makes no Psycoke; it does not burn.
     */
    private static BlockBehaviour.Properties coffinwood() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(2.0F, 3.0F).sound(SoundType.WOOD)
                .instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASS);
    }
    public static final RegistryObject<Block> COFFINWOOD_PLANKS = BLOCKS.register("coffinwood_planks", () -> new Block(coffinwood()));
    public static final RegistryObject<Block> COFFINWOOD_LOG = BLOCKS.register("coffinwood_log",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(coffinwood()));
    public static final RegistryObject<Block> COFFINWOOD_SLAB = BLOCKS.register("coffinwood_slab",
            () -> new net.minecraft.world.level.block.SlabBlock(coffinwood()));
    public static final RegistryObject<Block> COFFINWOOD_STAIRS = BLOCKS.register("coffinwood_stairs",
            () -> new net.minecraft.world.level.block.StairBlock(() -> COFFINWOOD_PLANKS.get().defaultBlockState(), coffinwood()));
    public static final java.util.List<RegistryObject<Item>> COFFINWOOD_ITEMS = java.util.List.of(
            ITEMS.register("coffinwood_planks", () -> new BlockItem(COFFINWOOD_PLANKS.get(), new Item.Properties())),
            ITEMS.register("coffinwood_log", () -> new BlockItem(COFFINWOOD_LOG.get(), new Item.Properties())),
            ITEMS.register("coffinwood_stairs", () -> new BlockItem(COFFINWOOD_STAIRS.get(), new Item.Properties())),
            ITEMS.register("coffinwood_slab", () -> new BlockItem(COFFINWOOD_SLAB.get(), new Item.Properties())));

    /** Machines (see Machines): unbreakable, like the stall. Light levels follow the models' glowing parts. */
    public static final RegistryObject<Block> MACHINE_TOP = BLOCKS.register("machine_top", () -> new Machines.TopBlock(machineProps(MapColor.METAL, 0).dynamicShape()));
    /** 0.183.0: the first animated machine (Vending): drawn from its GeckoLib model, it works as every other perk machine does. */
    public static final RegistryObject<Block> PERK_VIGOR = cabinet("perk_vigor", "vigor", MapColor.COLOR_RED, 7);
    public static final RegistryObject<Block> PERK_IRONSKIN = machine("perk_ironskin", "ironskin", MapColor.METAL, 7);
    public static final RegistryObject<Block> PERK_DEADEYE = machine("perk_deadeye", "deadeye", MapColor.COLOR_BLUE, 7);
    public static final RegistryObject<Block> PERK_SWIFT = machine("perk_swift", "swift", MapColor.COLOR_YELLOW, 7);
    public static final RegistryObject<Block> PERK_SCAVENGER = machine("perk_scavenger", "scavenger", MapColor.COLOR_GREEN, 7);
    public static final RegistryObject<Block> PERK_SECOND_WIND = machine("perk_second_wind", "second_wind", MapColor.COLOR_LIGHT_BLUE, 7);
    /** 0.190.0: Quickhands, faster reloads (see mixin.tacz). */
    public static final RegistryObject<Block> PERK_QUICKHANDS = machine("perk_quickhands", "quickhands", MapColor.COLOR_BROWN, 7);
    public static final RegistryObject<Block> AMPLIFIER = machine("amplifier", null, MapColor.COLOR_PURPLE, 10);
    /** Star stands, one per permanent upgrade (settings.json metaUpgrades), and the three gun workshops. */
    static {
        for (String id : new String[]{"fortune", "vitality", "second_wind", "head_start", "provisions", "armorer", "lucky"}) {
            machine("relic_" + id, "relic:" + id, MapColor.STONE, 6);
        }
        machine("upgrade_stockpile", "workshop:stockpile", MapColor.COLOR_BROWN, 3);
        machine("upgrade_ember", "workshop:ember", MapColor.COLOR_ORANGE, 11);
        machine("upgrade_tempest", "workshop:tempest", MapColor.COLOR_CYAN, 12);
        machine("gunsmith", "gunsmith:", MapColor.WOOD, 7);
    }
    /** Sells Disco Hens, once a run to each player (0.99.0, Grenades). */
    public static final RegistryObject<Block> HEN_HOUSE = machine("hen_house", "hens:", MapColor.COLOR_RED, 10);
    /** The Foundry's coal-fired Grinder and the block it makes (0.180.0, see Grinder). */
    public static final RegistryObject<Block> GRINDER = BLOCKS.register("grinder", () -> new Grinder.Machine(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion().sound(net.minecraft.world.level.block.SoundType.NETHERITE_BLOCK)
            .lightLevel(s -> s.getValue(Grinder.LIT) ? 12 : 0)));
    public static final RegistryObject<Block> GRINDER_PART = BLOCKS.register("grinder_part", () -> new Grinder.Part(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion().sound(net.minecraft.world.level.block.SoundType.NETHERITE_BLOCK)
            .isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).isValidSpawn((s, l, p, e) -> false)));
    /** The Crypt's Cartridge Press: copper ingots into ammo (0.183.0, see Press). */
    public static final RegistryObject<Block> PRESS = BLOCKS.register("press", () -> new Press.Machine(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion().sound(net.minecraft.world.level.block.SoundType.NETHERITE_BLOCK)
            .lightLevel(s -> 10)));
    public static final RegistryObject<Block> PRESS_PART = BLOCKS.register("press_part", () -> new Press.Part(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion().sound(net.minecraft.world.level.block.SoundType.NETHERITE_BLOCK)
            .isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).isValidSpawn((s, l, p, e) -> false)));
    /** The Crypt's key machine (0.187.0, see KeyForge). */
    public static final RegistryObject<Block> KEY_FORGE = BLOCKS.register("key_forge", () -> new KeyForge.Machine(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion().sound(net.minecraft.world.level.block.SoundType.NETHERITE_BLOCK)
            .lightLevel(s -> s.getValue(KeyForge.LOADED) ? 13 : 9)));
    public static final RegistryObject<Block> KEY_FORGE_PART = BLOCKS.register("key_forge_part", () -> new KeyForge.Part(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion().sound(net.minecraft.world.level.block.SoundType.NETHERITE_BLOCK)
            .isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).isValidSpawn((s, l, p, e) -> false)));
    /** The Old Road baker's walk-in bakehouse (0.182.0, see Bakehouse): the oven, its invisible bulk, and the front door. */
    public static final RegistryObject<Block> BAKEHOUSE_OVEN = BLOCKS.register("bakehouse_oven", () -> new Bakehouse.Oven(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_RED).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion().sound(net.minecraft.world.level.block.SoundType.STONE)
            .lightLevel(s -> s.getValue(Bakehouse.OPEN) ? 13 : 7)));
    public static final RegistryObject<Block> BAKEHOUSE_PART = BLOCKS.register("bakehouse_part", () -> new Bakehouse.Part(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_RED).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion().sound(net.minecraft.world.level.block.SoundType.STONE)
            .isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).isValidSpawn((s, l, p, e) -> false)));
    public static final RegistryObject<Block> BAKEHOUSE_DOOR = BLOCKS.register("bakehouse_door", () -> new Bakehouse.Door(BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion().sound(net.minecraft.world.level.block.SoundType.WOOD)
            .isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).isValidSpawn((s, l, p, e) -> false)));
    /** The other walk-ins' doors (0.184.0): the Brewer's cask lid, the Collector's vault door. */
    public static final RegistryObject<Block> CASK_DOOR = BLOCKS.register("cask_door", () -> new Bakehouse.Door(BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion().sound(net.minecraft.world.level.block.SoundType.WOOD)
            .isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).isValidSpawn((s, l, p, e) -> false)));
    public static final RegistryObject<Block> VAULT_DOOR = BLOCKS.register("vault_door", () -> new Bakehouse.Door(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion().sound(net.minecraft.world.level.block.SoundType.NETHERITE_BLOCK)
            .isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).isValidSpawn((s, l, p, e) -> false)));
    /** What moves, or can't be built of blocks, in the Old Road's own shops (0.184.0, Shopfronts): doors that shut, and pieces that only stand there. */
    public static final RegistryObject<Block> PIE_DOOR = shopPiece("pie_door", MapColor.COLOR_ORANGE, SoundType.WOOD, false);
    public static final RegistryObject<Block> ROAD_BARRIER = shopPiece("road_barrier", MapColor.WOOD, SoundType.WOOD, false);
    public static final RegistryObject<Block> BLANK_SHEET = shopPiece("blank_sheet", MapColor.SAND, SoundType.WOOL, false);
    public static final RegistryObject<Block> MANTRAP_JAWS = shopPiece("mantrap_jaws", MapColor.METAL, SoundType.METAL, false);
    public static final RegistryObject<Block> WAGON_SIDE = shopPiece("wagon_side", MapColor.COLOR_PURPLE, SoundType.WOOD, false);
    public static final RegistryObject<Block> COACH_DOOR = shopPiece("coach_door", MapColor.COLOR_RED, SoundType.WOOD, false);
    public static final RegistryObject<Block> STONE_ROLLER = shopPiece("stone_roller", MapColor.STONE, SoundType.STONE, true);
    public static final RegistryObject<Block> ARCHERY_BUTT = shopPiece("archery_butt", MapColor.COLOR_YELLOW, SoundType.GRASS, true);
    public static final RegistryObject<Block> WALL_POSTERS = shopPiece("wall_posters", MapColor.SAND, SoundType.WOOL, true);

    /** The same, in the Sunken Garden's shops. */
    public static final RegistryObject<Block> MUSHROOM_DOOR = shopPiece("mushroom_door", MapColor.COLOR_RED, SoundType.FUNGUS, false);
    public static final RegistryObject<Block> WAX_DOOR = shopPiece("wax_door", MapColor.COLOR_ORANGE, SoundType.CORAL_BLOCK, false);
    public static final RegistryObject<Block> GLASSHOUSE_DOOR = shopPiece("glasshouse_door", MapColor.COLOR_GREEN, SoundType.GLASS, false);
    public static final RegistryObject<Block> BED_LEAVES = shopPiece("bed_leaves", MapColor.PLANT, SoundType.AZALEA_LEAVES, false);
    public static final RegistryObject<Block> WELL_LID = shopPiece("well_lid", MapColor.WOOD, SoundType.WOOD, false);
    public static final RegistryObject<Block> SHELL_DOOR = shopPiece("shell_door", MapColor.SAND, SoundType.BONE_BLOCK, false);
    public static final RegistryObject<Block> POOL_JAWS = shopPiece("pool_jaws", MapColor.SAND, SoundType.BONE_BLOCK, false);

    /** The same, in the Foundry's shops. */
    public static final RegistryObject<Block> SLAG_DOOR = shopPiece("slag_door", MapColor.METAL, SoundType.METAL, false);
    public static final RegistryObject<Block> SCRAP_GATE = shopPiece("scrap_gate", MapColor.METAL, SoundType.METAL, false);
    public static final RegistryObject<Block> PERSON_MOULD = shopPiece("person_mould", MapColor.METAL, SoundType.METAL, false);
    public static final RegistryObject<Block> BOILER_HATCH = shopPiece("boiler_hatch", MapColor.METAL, SoundType.METAL, false);
    public static final RegistryObject<Block> WALL_SHADOWS = shopPiece("wall_shadows", MapColor.COLOR_BLACK, SoundType.STONE, false);
    public static final RegistryObject<Block> STEAM_HAMMER = shopPiece("steam_hammer", MapColor.METAL, SoundType.METAL, false);
    public static final RegistryObject<Block> STILL_COILS = shopPiece("still_coils", MapColor.COLOR_ORANGE, SoundType.COPPER, false);
    public static final RegistryObject<Block> OFFICE_DOOR = shopPiece("office_door", MapColor.COLOR_GREEN, SoundType.METAL, false);
    public static final RegistryObject<Block> TOYBOX_LID = shopPiece("toybox_lid", MapColor.COLOR_BLUE, SoundType.WOOD, false);

    /** The same, in the Cemetery's shops. */
    public static final RegistryObject<Block> WAKE_TABLE = shopPiece("wake_table", MapColor.WOOL, SoundType.WOOD, false);
    public static final RegistryObject<Block> PLOT_LILIES = shopPiece("plot_lilies", MapColor.PLANT, SoundType.GRASS, false);
    public static final RegistryObject<Block> TOMB_SLAB = shopPiece("tomb_slab", MapColor.STONE, SoundType.STONE, false);
    public static final RegistryObject<Block> GIBBET_ARM = shopPiece("gibbet_arm", MapColor.WOOD, SoundType.WOOD, false);
    public static final RegistryObject<Block> GALLERY_CURTAIN = shopPiece("gallery_curtain", MapColor.COLOR_BLACK, SoundType.WOOL, false);
    public static final RegistryObject<Block> DEATH_MASKS = shopPiece("death_masks", MapColor.QUARTZ, SoundType.BONE_BLOCK, true);
    public static final RegistryObject<Block> COFFIN_RING = shopPiece("coffin_ring", MapColor.WOOD, SoundType.WOOD, false);
    public static final RegistryObject<Block> EMBALM_SHEETS = shopPiece("embalm_sheets", MapColor.WOOL, SoundType.WOOL, false);
    public static final RegistryObject<Block> DIG_BOARDS = shopPiece("dig_boards", MapColor.WOOD, SoundType.WOOD, false);
    public static final RegistryObject<Block> MOURNING_VEIL = shopPiece("mourning_veil", MapColor.COLOR_BLACK, SoundType.WOOL, false);
    /** And in the Crypt's. */
    public static final RegistryObject<Block> BURIAL_OVENS = shopPiece("burial_ovens", MapColor.STONE, SoundType.STONE, false);
    public static final RegistryObject<Block> ROOT_ARCH = shopPiece("root_arch", MapColor.WOOD, SoundType.ROOTS, false);
    public static final RegistryObject<Block> LAST_BRICKS = shopPiece("last_bricks", MapColor.STONE, SoundType.STONE, false);
    public static final RegistryObject<Block> RIB_ROOM = shopPiece("rib_room", MapColor.SAND, SoundType.BONE_BLOCK, false);
    public static final RegistryObject<Block> SAINT_SHRINE = shopPiece("saint_shrine", MapColor.GOLD, SoundType.WOOD, false);
    public static final RegistryObject<Block> FIVE_JARS = shopPiece("five_jars", MapColor.SAND, SoundType.STONE, false);
    public static final RegistryObject<Block> SKULL_WALL = shopPiece("skull_wall", MapColor.SAND, SoundType.BONE_BLOCK, false);
    // ... and the destinations' keepers' (0.185.0)
    public static final RegistryObject<Block> LIVERY_DOORS = shopPiece("livery_doors", MapColor.WOOD, SoundType.WOOD, false);
    public static final RegistryObject<Block> LAST_OX = shopPiece("last_ox", MapColor.WOOL, SoundType.WOOL, false);
    public static final RegistryObject<Block> GREAT_CASK = shopPiece("great_cask", MapColor.WOOD, SoundType.WOOD, false);
    public static final RegistryObject<Block> PASSING_BELL = shopPiece("passing_bell", MapColor.WOOD, SoundType.WOOD, false);
    public static final RegistryObject<Block> GRAVE_HILL = shopPiece("grave_hill", MapColor.DIRT, SoundType.ROOTED_DIRT, false);
    public static final RegistryObject<Block> WAX_ORGAN = shopPiece("wax_organ", MapColor.SAND, SoundType.WOOD, false);
    public static final RegistryObject<Block> KEPT_EYE = shopPiece("kept_eye", MapColor.COLOR_PINK, SoundType.SLIME_BLOCK, false);
    public static final RegistryObject<Block> FAMILY_COAT = shopPiece("family_coat", MapColor.COLOR_BLUE, SoundType.WOOL, false);
    public static final RegistryObject<Block> PLANTED_ROW = shopPiece("planted_row", MapColor.WOOD, SoundType.WOOD, false);
    public static final RegistryObject<Block> CASTOFF_HUT = shopPiece("castoff_hut", MapColor.WOOD, SoundType.WOOD, false);
    public static final RegistryObject<Block> CLIPPED_GUESTS = shopPiece("clipped_guests", MapColor.PLANT, SoundType.AZALEA_LEAVES, false);
    public static final RegistryObject<Block> NIGHT_SLUICE = shopPiece("night_sluice", MapColor.COLOR_GREEN, SoundType.METAL, false);
    public static final RegistryObject<Block> SHIFT_TIN = shopPiece("shift_tin", MapColor.METAL, SoundType.METAL, false);
    public static final RegistryObject<Block> BODY_CRIB = shopPiece("body_crib", MapColor.COLOR_GREEN, SoundType.METAL, false);
    public static final RegistryObject<Block> CUT_OFFICE = shopPiece("cut_office", MapColor.SAND, SoundType.WOOD, false);
    public static final RegistryObject<Block> IRON_RUNNER = shopPiece("iron_runner", MapColor.COLOR_BLACK, SoundType.NETHERITE_BLOCK, false);

    private static RegistryObject<Block> shopPiece(String name, MapColor colour, SoundType sound, boolean still) {
        return BLOCKS.register(name, () -> {
            BlockBehaviour.Properties p = BlockBehaviour.Properties.of().mapColor(colour).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion().sound(sound)
                    .isViewBlocking((s, l, q) -> false).isSuffocating((s, l, q) -> false).isValidSpawn((s, l, q, e) -> false);
            return still ? new Bakehouse.Still(p, !name.equals("wall_posters") && !name.equals("death_masks")) : new Bakehouse.Door(p);
        });
    }

    public static final RegistryObject<Block> GRAVECRETE = BLOCKS.register("gravecrete", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.DEEPSLATE).strength(3.0F, 12.0F).requiresCorrectToolForDrops().sound(net.minecraft.world.level.block.SoundType.DEEPSLATE_BRICKS)));
    public static final RegistryObject<Item> GRAVECRETE_ITEM = ITEMS.register("gravecrete", () -> new BlockItem(GRAVECRETE.get(), new Item.Properties()));
    /** One worn tool for getting about (0.140.0, Gear): where it is bought, the ends of a line, a launched platform's boards. */
    public static final RegistryObject<Block> GEAR_STAND = machine("gear_stand", "gear:", MapColor.COLOR_CYAN, 9);
    public static final RegistryObject<Block> ZIP_POST = BLOCKS.register("zip_post", () -> new Gear.Post(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(0.6F, 1.0F).sound(SoundType.METAL).noCollission().noOcclusion().noLootTable()
                    .lightLevel(s -> 7).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final RegistryObject<Block> GEAR_PAD = BLOCKS.register("gear_pad", () -> new Gear.Pad(
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(0.4F, 0.5F).sound(SoundType.WOOD).noOcclusion().noLootTable().lightLevel(s -> 6)));
    /** The Foam Gun's foam (0.181.1, Gear.Foam): it swells into a soft block; nothing drops from it. */
    public static final RegistryObject<Block> FOAM = BLOCKS.register("foam", () -> new Gear.Foam(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN).strength(0.3F, 0.3F).sound(SoundType.MOSS).noLootTable().noOcclusion()));
    /** The gear itself, in Gear.Kind order: real items since 0.189.0, carried like any other and put in the active or passive slot (GearSlots). */
    public static final java.util.List<RegistryObject<Item>> GEAR = java.util.Arrays.stream(Gear.Kind.values())
            .map(k -> ITEMS.register("gear_" + k.id, () -> (Item) new Gear.Tool(k))).toList();
    /** One of the Heavy Boots, for the feet. */
    public static final RegistryObject<Item> GEAR_BOOT = picture("gear_boot");
    public static final RegistryObject<Item> GEAR_CLAW = picture("gear_claw");
    public static final RegistryObject<Item> GEAR_TROLLEY = picture("gear_trolley");

    /** What a prestige can be spent on (0.142.0, Looks): only pictures too. And the Moth Wings one by one, to flap. */
    public static final java.util.Map<Looks.Look, RegistryObject<Item>> LOOKS = looks();
    public static final java.util.List<RegistryObject<Item>> LOOK_WINGS = java.util.List.of(picture("look_wing_l"), picture("look_wing_r"));

    private static java.util.Map<Looks.Look, RegistryObject<Item>> looks() {
        java.util.Map<Looks.Look, RegistryObject<Item>> m = new java.util.EnumMap<>(Looks.Look.class);
        for (Looks.Look l : Looks.Look.values()) m.put(l, picture("look_" + l.id()));
        return m;
    }

    private static RegistryObject<Item> picture(String name) {
        return ITEMS.register(name, () -> new Item(new Item.Properties().stacksTo(1)));
    }

    /** The Eclipse Nexus (Wonders): in every structure vault, and on an island late in the run. */
    public static final RegistryObject<Block> WONDER_ENGINE = machine("wonder_engine", "wonder:", MapColor.COLOR_MAGENTA, 13);
    public static final RegistryObject<Block> MYSTERY_BOX = BLOCKS.register("mystery_box", () -> new Machines.BoxBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(-1.0F, 3600000.0F).sound(SoundType.WOOD).noLootTable().noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
                    .lightLevel(s -> s.getValue(Machines.BoxBlock.OPEN) ? 12 : 4)));
    /** Free ammo, at night only, on another island every night (0.107.0, AmmoCache). */
    public static final RegistryObject<Block> AMMO_CACHE = BLOCKS.register("ammo_cache", () -> new AmmoCache.CacheBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(-1.0F, 3600000.0F).sound(SoundType.METAL).noLootTable().noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
                    .lightLevel(s -> s.getValue(Machines.BoxBlock.OPEN) ? 13 : 0)));
    /** What bosses drop (0.118.0, HallowLamp): no monster appears near it. Quick to pick up by hand; no blast breaks it. */
    public static final RegistryObject<Block> HALLOW_LAMP = BLOCKS.register("hallow_lamp", () -> new HallowLamp.LampBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.8F, 3600000.0F).sound(SoundType.LANTERN).noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK).lightLevel(s -> 13)));
    /** Gun boards, in GunBoards.KINDS order: pistol, smg, shotgun, rifle, sniper, heavy, launcher. */
    public static final java.util.List<RegistryObject<Block>> BOARDS = new java.util.ArrayList<>();
    public static final RegistryObject<Block> GUN_BOARD_POST = BLOCKS.register("gun_board_post", () -> new GunBoards.PostBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(-1.0F, 3600000.0F).sound(SoundType.WOOD).noLootTable().noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    static {
        for (String kind : GunBoards.KINDS) {
            RegistryObject<Block> b = BLOCKS.register("gun_board_" + kind, () -> new GunBoards.BoardBlock(kind,
                    BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(-1.0F, 3600000.0F).sound(SoundType.WOOD).noLootTable().noOcclusion()
                            .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
            ITEMS.register("gun_board_" + kind, () -> new BlockItem(b.get(), new Item.Properties()));
            BOARDS.add(b);
        }
    }
    static {
        ITEMS.register("mystery_box", () -> new BlockItem(MYSTERY_BOX.get(), new Item.Properties()));
        ITEMS.register("hallow_lamp", () -> new HallowLamp.LampItem(HALLOW_LAMP.get(), new Item.Properties()));
        ITEMS.register("ammo_cache", () -> new BlockItem(AMMO_CACHE.get(), new Item.Properties()));
    }

    private static BlockBehaviour.Properties machineProps(MapColor color, int light) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(-1.0F, 3600000.0F).sound(SoundType.METAL).noLootTable().noOcclusion()
                .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK).lightLevel(s -> light);
    }

    private static RegistryObject<Block> cabinet(String name, String perk, MapColor color, int light) {
        RegistryObject<Block> block = BLOCKS.register(name, () -> new Vending.Cabinet(perk, name, machineProps(color, light)));
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    private static RegistryObject<Block> machine(String name, String perk, MapColor color, int light) {
        RegistryObject<Block> block = BLOCKS.register(name, () -> new Machines.MachineBlock(perk, machineProps(color, light)));
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    /** The beam weapons supply balloons bring (see RayGun). */
    public static final RegistryObject<Item> SURVEYORS_ROD = ITEMS.register("surveyors_rod", () -> new Areas.Rod(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SPARKCASTER = ITEMS.register("sparkcaster", () -> new RayGun(RayGun.Kind.SPARK, new Item.Properties()));
    public static final RegistryObject<Item> FROSTBLOOM = ITEMS.register("frostbloom", () -> new RayGun(RayGun.Kind.FROST, new Item.Properties()));
    /** Brings the night at once (see MoonAmulet). */
    /** Opens to an attachment for one of your guns (see Gunsmith). */
    public static final RegistryObject<Item> ATTACHMENT_CASE = ITEMS.register("attachment_case", () -> new Gunsmith.CaseItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> MOON_AMULET = ITEMS.register("moon_amulet", () -> new MoonAmulet(new Item.Properties().stacksTo(16)));
    /** Tames a Night Hound, sometimes (see NightBone). */
    public static final RegistryObject<Item> NIGHT_BONE = ITEMS.register("night_bone", () -> new NightBone.BoneItem(new Item.Properties().stacksTo(16)));

    /** The power-up pickups (see Powerups): only ever seen lying in the world, large and spinning. */
    static {
        for (String id : new String[]{"full_ammo", "double", "one_shot", "shockwave", "medic"}) {
            ITEMS.register("powerup_" + id, () -> new Item(new Item.Properties().stacksTo(1)));
        }
    }

    private static RegistryObject<Block> station(String name, Station kind, MapColor color, int light) {
        return registerStation(name, kind, BlockBehaviour.Properties.of().mapColor(color).strength(2.5F, 1200.0F).sound(SoundType.METAL).lightLevel(s -> light));
    }

    private static RegistryObject<Block> registerStation(String name, Station kind, BlockBehaviour.Properties props) {
        RegistryObject<Block> block = BLOCKS.register(name, () -> new StationBlock(kind, props));
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    static {
        Props.register();
        Keepers.register();
        Charred.register();
        CryptBlocks.register();
        Moon.register();
        Wares.register();
        Meals.register();
    }

    static void creativeTab(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            e.accept(MYSTERY_CRATE);
            e.accept(SURVEYORS_ROD);
            e.accept(MOON_AMULET);
            e.accept(HALLOW_LAMP);
            e.accept(NIGHT_BONE);
            for (RegistryObject<Item> i : Wares.ALL) e.accept(i);
            e.accept(ATTACHMENT_CASE);
            e.accept(ARSENAL_BENCH);
            e.accept(PERK_SHRINE);
            e.accept(RELIC_SHRINE);
            e.accept(MARKET_STALL);
            e.accept(COFFIN_BOARD_ITEM);
            e.accept(PSYCOKE);
            e.accept(NIGHT_KNIFE);
            e.accept(EclipseTools.PICKAXE);
            e.accept(EclipseTools.AXE);
            e.accept(EclipseTools.SHOVEL);
            e.accept(EclipseTools.SWORD);
            e.accept(EclipseBows.BOW);
            e.accept(EclipseBows.CROSSBOW);
            e.accept(COLDFIRE_TORCH_ITEM);
            for (RegistryObject<Block> b : java.util.List.of(PERK_VIGOR, PERK_IRONSKIN, PERK_DEADEYE, PERK_SWIFT, PERK_SCAVENGER,
                    PERK_SECOND_WIND, PERK_QUICKHANDS, AMPLIFIER, HEN_HOUSE, GEAR_STAND, MYSTERY_BOX, AMMO_CACHE)) e.accept(b.get());
            for (RegistryObject<Block> b : BOARDS) e.accept(b.get());
            for (RegistryObject<Block> b : Props.ALL.values()) e.accept(b.get());
            for (RegistryObject<Block> b : BLOCKS.getEntries()) {
                String p = b.getId().getPath();
                if (p.startsWith("relic_") && !p.equals("relic_shrine") || p.startsWith("upgrade_")) e.accept(b.get());
            }
        }
        if (e.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            for (RegistryObject<Block> b : Charred.ALL) e.accept(b.get());
            for (RegistryObject<Block> b : CryptBlocks.ALL) e.accept(b.get());
            e.accept(Moon.ROCK.get());
            e.accept(Moon.REGOLITH.get());
            for (RegistryObject<Item> i : COFFINWOOD_ITEMS) e.accept(i);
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
                    case RELIC_SHRINE -> Relics.open(sp, true);
                    case MARKET_STALL -> Islands.openStall(sp, pos);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}
