package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerDataHolder;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.RegistryObject;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Shopkeepers: on a sky island that has a shop, a small timber booth with a keeper standing behind its counter,
 * in place of the old market-stall block. The keeper turns to watch whoever comes near, says a word when someone walks
 * up, and opens the island's shop when right-clicked. Nobody can hurt it, push it or lead it away, and monsters do not
 * go after it. The booth is a protected area for as long as the run lasts.
 * <p>
 * shopkeepers: false in settings.json builds the old stall instead. An island's keeper field picks the keeper's look
 * (a villager profession such as minecraft:fletcher); empty guesses one from the island's name.
 */
public final class Keepers {
    private Keepers() {}

    public static final String TAG = "nightblock_keeper";

    // ------------------------------------------------------------------ the booth

    /** The way the booth opens: towards home, so its counter faces whoever comes over the bridge. */
    static Direction front(BlockPos c, BlockPos home) {
        int dx = home.getX() - c.getX(), dz = home.getZ() - c.getZ();
        if (dx == 0 && dz == 0) return Direction.SOUTH;
        if (Math.abs(dx) >= Math.abs(dz)) return dx >= 0 ? Direction.EAST : Direction.WEST;
        return dz >= 0 ? Direction.SOUTH : Direction.NORTH;
    }

    /** A spot in the booth: x across (right of the counter is +), y up, f forward (out through the counter). */
    private static BlockPos at(BlockPos s, Direction front, int x, int y, int f) {
        Direction right = front.getClockWise();
        return s.offset(right.getStepX() * x + front.getStepX() * f, y, right.getStepZ() * x + front.getStepZ() * f);
    }

    /** A spot on the ground beside the booth, to its left and a step forward: where the island's chest goes. */
    static BlockPos beside(BlockPos s, Direction front) {
        return at(s, front, -2, 0, 1);
    }

    /** The protected area of that island's shop: its place (Shopfronts) if its keeper has one, else the booth. */
    static BlockPos[] box(BlockPos s, Direction front, NbConfig.IslandDef d) {
        String look = look(d.keeper, d.name);
        return Shopfronts.has(look) ? Shopfronts.box(s, front, look) : box(s, front);
    }

    /**
     * 0.184.0: the counter of a shop place is an unseen barrier as high as the keeper, and a click on it is meant for the
     * keeper: it opens the shop. So does a click on any part of the place while it is shut: that is a knock. Both sides ask
     * this; only the server answers it. True when the click was the keeper's.
     */
    static boolean over(Player p, BlockPos pos) {
        Keeper k = null;
        for (Keeper e : p.level().getEntitiesOfClass(Keeper.class, new net.minecraft.world.phys.AABB(pos).inflate(8, 8, 8)))
            if (e.placed() && (k == null || e.distanceToSqr(pos.getCenter()) < k.distanceToSqr(pos.getCenter()))) k = e;
        if (k == null) return false;
        Direction front = k.front(), right = front.getClockWise();
        BlockPos d = pos.subtract(k.blockPosition());
        int x = d.getX() * right.getStepX() + d.getZ() * right.getStepZ(), f = d.getX() * front.getStepX() + d.getZ() * front.getStepZ();
        BlockState st = p.level().getBlockState(pos);
        boolean counter = f == 1 && Math.abs(x) <= 3 && d.getY() >= -Shopfronts.keeperY(k.look()) && d.getY() <= 3;
        if (k.shut() == Shutters.SHUT && k.ownShutter()) {
            int[] g = Shopfronts.span(k.look());
            if (x < g[0] || x > g[1] || f < g[2] || f > g[3] || d.getY() < -1 - Shopfronts.keeperY(k.look()) || d.getY() > g[4]) return false;
            if (Shopfronts.walkIn(k.look()) && st.getBlock() instanceof Bakehouse.Door || st.getBlock() instanceof GunBoards.BoardBlock || st.getBlock() instanceof net.minecraft.world.level.block.ChestBlock) return false;
        } else if (!counter || !st.is(Blocks.BARRIER) && p.level().getBlockEntity(pos) == null && !st.isCollisionShapeFullBlock(p.level(), pos) && !(st.getBlock() instanceof net.minecraft.world.level.block.StairBlock)) return false;
        if (p instanceof ServerPlayer) k.mobInteract(p, InteractionHand.MAIN_HAND);
        return true;
    }

    /** Where that island's chest goes. */
    static BlockPos beside(BlockPos s, Direction front, NbConfig.IslandDef d) {
        String look = look(d.keeper, d.name);
        return Shopfronts.has(look) ? Shopfronts.chest(s, front, look) : beside(s, front);
    }

    /** How high over the shop the island's name hangs. */
    static double labelY(NbConfig.IslandDef d) {
        String look = look(d.keeper, d.name);
        return Shopfronts.has(look) ? Shopfronts.labelY(look) : 3.3;
    }

    /** The booth's two corners, floor to ridge, counter, awning and sign included: the protected area. */
    static BlockPos[] box(BlockPos s, Direction front) {
        return new BlockPos[]{at(s, front, -1, -1, -1), at(s, front, 1, NbConfig.settings.boothModel ? 4 : 3, 2)};
    }

    /**
     * Builds the booth around s (the spot just above the island's middle, where the keeper stands) and sets the keeper
     * in it. Back and side walls of planks between log posts, a counter at the front, a roof and an awning in the
     * island's awning colour, a lantern hanging at each front corner.
     */
    static void build(ServerLevel level, BlockPos s, NbConfig.IslandDef d, Direction front) {
        build(level, s, d, front, true);
    }

    /** place: false keeps the booth even for a keeper with a place of its own (a destination's shop, fitted to its spot). */
    static void build(ServerLevel level, BlockPos s, NbConfig.IslandDef d, Direction front, boolean place) {
        String shape = look(d.keeper, d.name);
        int up = 0;
        boolean own = place && Shopfronts.has(shape);
        if (own) {
            Shopfronts.build(level, s, front, shape);
            up = Shopfronts.keeperY(shape);
        } else if (NbConfig.settings.boothModel) model(level, s, d, front);
        else blocks(level, s, d, front);

        Keeper k = ModMobs.KEEPER.get().create(level);
        if (k == null) return;
        k.island = d.name;
        k.setVillagerData(k.getVillagerData().setProfession(profession(d)));
        k.getEntityData().set(Keeper.LOOK, look(d.keeper, d.name));
        k.getEntityData().set(Keeper.PLAIN, "villager".equalsIgnoreCase(NbConfig.settings.keeperLook));
        float yaw = front.toYRot();
        k.moveTo(s.getX() + 0.5, s.getY() + up, s.getZ() + 0.5, yaw, 0);
        k.setYHeadRot(yaw);
        k.setYBodyRot(yaw);
        if (own) k.getEntityData().set(Keeper.PLACE, (byte) 2);
        k.addTag(TAG);
        level.addFreshEntity(k);
    }

    /**
     * The booth as a model (the Shop Booth block: its lower half at the keeper's head, its upper half on the block
     * above, the pub sign out in front of the left front post), with unseen barriers where its walls, posts, counter
     * and roof are, so it is as solid as it looks. Three blocks tall inside since 0.34.0, so the keeper's face shows
     * under the awning.
     */
    private static void model(ServerLevel level, BlockPos s, NbConfig.IslandDef d, Direction front) {
        model(level, s, colour(d.awningBlock), front);
    }

    private static void model(ServerLevel level, BlockPos s, DyeColor colour, Direction front) {
        BlockState air = Blocks.AIR.defaultBlockState(), wall = Blocks.BARRIER.defaultBlockState();
        for (int x = -1; x <= 1; x++)
            for (int y = 0; y <= 3; y++)
                for (int f = -1; f <= 2; f++) level.setBlock(at(s, front, x, y, f), air, 3);
        for (int y = 0; y <= 2; y++) {
            for (int x = -1; x <= 1; x++) level.setBlock(at(s, front, x, y, -1), wall, 3);      // back
            for (int x = -1; x <= 1; x += 2) {
                level.setBlock(at(s, front, x, y, 0), wall, 3);                               // sides
                level.setBlock(at(s, front, x, y, 1), wall, 3);                               // front posts
            }
        }
        level.setBlock(at(s, front, 0, 0, 1), wall, 3);                                       // the counter
        for (int x = -1; x <= 1; x++)
            for (int f = -1; f <= 1; f++) level.setBlock(at(s, front, x, 3, f), wall, 3);       // the roof
        BlockState booth = BOOTH.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, front).setValue(BoothBlock.COLOR, colour);
        level.setBlock(s.above(), booth, 3);
        level.setBlock(s.above(2), booth.setValue(BoothBlock.PART, BoothPart.UPPER), 3);
        level.setBlock(at(s, front, -1, 2, 2), booth.setValue(BoothBlock.PART, BoothPart.SIGN), 3);
    }

    /**
     * Booths built before 0.34.0 were a block lower and had no upper half: rebuilt where they stand, keeper and all
     * left as they are. Cheap to call often: it only looks at one block per island.
     */
    static void upgrade(ServerLevel level, GameState gs) {
        if (!NbConfig.settings.boothModel) return;
        for (GameState.Island i : gs.islands) {
            BlockPos s = i.stall;
            if (!level.isLoaded(s.above(2))) continue;
            BlockState st = level.getBlockState(s.above());
            if (!st.is(BOOTH.get()) || st.getValue(BoothBlock.PART) != BoothPart.LOWER || level.getBlockState(s.above(2)).is(BOOTH.get())) continue;
            Direction front = st.getValue(HorizontalDirectionalBlock.FACING);
            model(level, s, st.getValue(BoothBlock.COLOR), front);
            BlockPos[] b = box(s, front);
            Areas.addRun(level.getServer(), i.name + " shop", b[0], b[1]);
            Nightblock.LOG.info("Nightblock: rebuilt the booth on {} at its 0.34.0 height", i.name);
        }
    }

    /** Which piece of the booth a Shop Booth block carries. */
    enum BoothPart implements net.minecraft.util.StringRepresentable {
        LOWER("lower"), UPPER("upper"), SIGN("sign");

        private final String name;

        BoothPart(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /** The dye a block id names ("minecraft:light_blue_wool"): red when it names none. */
    static DyeColor colour(String block) {
        String n = block == null ? "" : block.toLowerCase();
        DyeColor best = null;
        for (DyeColor c : DyeColor.values()) if (n.contains(c.getName()) && (best == null || c.getName().length() > best.getName().length())) best = c;
        return best == null ? DyeColor.RED : best;
    }

    static RegistryObject<Block> BOOTH;

    static void register() {
        BOOTH = ModContent.BLOCKS.register("shop_booth", () -> new BoothBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                .strength(-1.0F, 3600000.0F).noCollission().noOcclusion().noLootTable().lightLevel(st -> st.getValue(BoothBlock.PART) == BoothPart.SIGN ? 0 : 12).pushReaction(PushReaction.BLOCK)));
        ModContent.ITEMS.register("shop_booth", () -> new BlockItem(BOOTH.get(), new Item.Properties()));
    }

    /** Carries the booth's model. Nothing touches it: there is nothing to aim at, walk into or break. */
    static final class BoothBlock extends HorizontalDirectionalBlock {
        static final EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class);
        static final EnumProperty<BoothPart> PART = EnumProperty.create("part", BoothPart.class);

        BoothBlock(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(COLOR, DyeColor.RED).setValue(PART, BoothPart.LOWER));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, COLOR, PART);
        }

        @Override
        public VoxelShape getShape(BlockState st, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return Shapes.empty();
        }

        @Override
        public float getShadeBrightness(BlockState st, BlockGetter level, BlockPos pos) {
            return 1.0F;
        }

        @Override
        public boolean propagatesSkylightDown(BlockState st, BlockGetter level, BlockPos pos) {
            return true;
        }
    }

    /** The booth built of blocks, as it was in 0.31.0 (settings.json boothModel: false). */
    private static void blocks(ServerLevel level, BlockPos s, NbConfig.IslandDef d, Direction front) {
        Block roof = IslandDecor.block(d.awningBlock, Blocks.RED_WOOL);
        BlockState planks = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState post = Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        BlockState counter = Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        BlockState air = Blocks.AIR.defaultBlockState();
        // Clear the inside and the front first: whatever the ground grew there.
        for (int x = -1; x <= 1; x++)
            for (int y = 0; y <= 1; y++)
                for (int f = 0; f <= 2; f++) level.setBlock(at(s, front, x, y, f), air, 3);
        for (int y = 0; y <= 1; y++) {
            for (int x = -1; x <= 1; x++) level.setBlock(at(s, front, x, y, -1), Math.abs(x) == 1 ? post : planks, 3);  // back
            for (int x = -1; x <= 1; x += 2) {
                level.setBlock(at(s, front, x, y, 0), planks, 3);                                          // sides
                level.setBlock(at(s, front, x, y, 1), post, 3);                                            // front posts
            }
        }
        level.setBlock(at(s, front, 0, 0, 1), counter, 3);
        for (int x = -1; x <= 1; x++) {
            for (int f = -1; f <= 2; f++) level.setBlock(at(s, front, x, 2, f), roof.defaultBlockState(), 3);   // roof and awning
            level.setBlock(at(s, front, x, 3, 0), roof.defaultBlockState(), 3);                                // the ridge
        }
        BlockState lantern = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        level.setBlock(at(s, front, -1, 1, 2), lantern, 3);
        level.setBlock(at(s, front, 1, 1, 2), lantern, 3);
        // A light nobody sees, above the counter, so the keeper is not standing in the dark.
        level.setBlock(at(s, front, 0, 1, 0), Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 11), 3);
    }

    /** A word in an island's name, and the keeper who minds it. */
    private static final String[][] SHOPS = {{"baker", "baker"}, {"orchard", "gardener"}, {"mason", "mason"}, {"fletcher", "fletcher"},
            {"painter", "painter"}, {"smithy", "smith"}, {"brewer", "brewer"}, {"gilded", "collector"}};

    /**
     * The body a keeper has, for the trades that have one of their own: "baker", "baker_cemetery"... (tools/make_keepers.py);
     * empty is the Peddler. An island's keeper field names it ("nightblock:baker_foundry"); left empty, its name decides.
     */
    static String look(String field, String name) {
        String id = field == null ? "" : field.trim();
        if (id.startsWith("nightblock:")) return id.substring(11);
        if (!id.isEmpty() || name == null) return "";
        String n = name.toLowerCase();
        for (String[] t : SHOPS) if (n.contains(t[0])) return t[1];
        return "";
    }

    /** The keeper's look: the island's keeper field, or a guess from its name. */
    static VillagerProfession profession(NbConfig.IslandDef d) {
        String id = d.keeper == null ? "" : d.keeper.trim();
        if (id.isEmpty() || id.startsWith("nightblock:")) {
            String n = d.name == null ? "" : d.name.toLowerCase();
            id = n.contains("orchard") || n.contains("baker") || n.contains("lily") || n.contains("meadow") ? "farmer"
                    : n.contains("mason") ? "mason"
                    : n.contains("fletcher") ? "fletcher"
                    : n.contains("painter") ? "shepherd"
                    : n.contains("smith") ? "armorer"
                    : n.contains("tinker") ? "toolsmith"
                    : n.contains("brewer") || n.contains("mourner") ? "cleric"
                    : n.contains("gilded") ? "librarian"
                    : "none";
        }
        ResourceLocation rl = ResourceLocation.tryParse(id.contains(":") ? id : "minecraft:" + id);
        VillagerProfession p = rl == null ? null : BuiltInRegistries.VILLAGER_PROFESSION.get(rl);
        return p == null ? VillagerProfession.NONE : p;
    }

    // ------------------------------------------------------------------ the keeper

    /**
     * What each says to somebody who walks up: the first when they first meet, any of the others after that. Each line has a
     * sound of its own (nightblock:keeper_smith.line_2), so a recording always goes with its words: see Voices.next.
     * Read from data/nightblock/voices.json (VOICES), in the file's order.
     */
    static final Map<String, List<String>> LINES = new java.util.LinkedHashMap<>();

    /**
     * Everything the keepers say: data/nightblock/voices.json in the mod's jar, written for the designer to read and
     * edit, with notes. Read once, when this class loads (ModContent.register, at startup), the same on client and server;
     * anything wrong with it stops the game there, with what is wrong. Shutters takes its lines from here too.
     */
    static final com.google.gson.JsonObject VOICES = readVoices();

    /** Said when the shop is open but the island has nothing on sale (voices.json nothing_to_sell). */
    static final String NOTHING_TO_SELL = voiceText(VOICES, "nothing_to_sell", "");

    static {
        com.google.gson.JsonObject all = voiceSection(VOICES, "keepers", "");
        for (Map.Entry<String, com.google.gson.JsonElement> e : all.entrySet()) {
            String where = "keepers." + e.getKey() + ".";
            if (!e.getValue().isJsonObject()) throw new IllegalStateException("Nightblock: voices.json: keepers." + e.getKey() + " is not a { } section");
            com.google.gson.JsonObject k = e.getValue().getAsJsonObject();
            List<String> lines = voiceTexts(k, "lines", where);
            if (lines.size() < 2) throw new IllegalStateException("Nightblock: voices.json: " + where + "lines needs at least two lines (a greeting and one more)");
            for (String opt : new String[]{"closing", "evicted", "knocked"}) if (k.has(opt)) voiceText(k, opt, where);
            LINES.put(e.getKey(), List.copyOf(lines));
        }
        if (!LINES.containsKey("peddler")) throw new IllegalStateException("Nightblock: voices.json: keepers.peddler is missing (it speaks for every other shop)");
        com.google.gson.JsonObject knocked = voiceSection(VOICES, "knocked", "");
        for (String style : new String[]{"wood", "cloth", "gate", "roots", "steel", "boards", "slab"}) {   // Shutters.style's
            if (voiceTexts(knocked, style, "knocked.").isEmpty()) throw new IllegalStateException("Nightblock: voices.json: knocked." + style + " is empty");
        }
        for (String key : new String[]{"closing_default", "medicine_slot"}) voiceText(VOICES, key, "");
        Nightblock.LOG.info("Nightblock: read {} keepers' voices from voices.json", LINES.size());
    }

    private static com.google.gson.JsonObject readVoices() {
        String path = "/data/nightblock/voices.json";
        try (java.io.InputStream in = Keepers.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("Nightblock: " + path + " is missing from the mod jar");
            com.google.gson.stream.JsonReader r = new com.google.gson.stream.JsonReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            r.setLenient(true);                                                                     // so it may have // comments
            com.google.gson.JsonElement e = com.google.gson.JsonParser.parseReader(r);
            if (!e.isJsonObject()) throw new IllegalStateException("Nightblock: " + path + " is not one { } object");
            return e.getAsJsonObject();
        } catch (java.io.IOException | com.google.gson.JsonParseException e) {
            throw new IllegalStateException("Nightblock: could not read " + path + ": " + e.getMessage(), e);
        }
    }

    /** o's key, which must be a { } section. where: the path to o, for the message. */
    static com.google.gson.JsonObject voiceSection(com.google.gson.JsonObject o, String key, String where) {
        com.google.gson.JsonElement e = o.get(key);
        if (e == null || !e.isJsonObject()) throw new IllegalStateException("Nightblock: voices.json: " + where + key + " is missing or not a { } section");
        return e.getAsJsonObject();
    }

    /** o's key, which must be text. */
    static String voiceText(com.google.gson.JsonObject o, String key, String where) {
        com.google.gson.JsonElement e = o.get(key);
        if (e == null || !e.isJsonPrimitive() || !e.getAsJsonPrimitive().isString()) throw new IllegalStateException("Nightblock: voices.json: " + where + key + " is missing or not text in quotes");
        return e.getAsString();
    }

    /** o's key, which must be a [ ] list of text (a comma after the last one reads as an empty line, and is refused). */
    static List<String> voiceTexts(com.google.gson.JsonObject o, String key, String where) {
        com.google.gson.JsonElement e = o.get(key);
        if (e == null || !e.isJsonArray()) throw new IllegalStateException("Nightblock: voices.json: " + where + key + " is missing or not a [ ] list");
        List<String> l = new java.util.ArrayList<>();
        int n = 0;
        for (com.google.gson.JsonElement x : e.getAsJsonArray()) {
            n++;
            if (x == null || !x.isJsonPrimitive() || !x.getAsJsonPrimitive().isString())
                throw new IllegalStateException("Nightblock: voices.json: " + where + key + " item " + n + " is not text in quotes (a comma too many?)");
            l.add(x.getAsString());
        }
        return l;
    }

    /** The keeper who minds this shop, if they are near enough to answer. */
    static Keeper near(ServerPlayer p, String island) {
        for (Keeper k : p.serverLevel().getEntitiesOfClass(Keeper.class, p.getBoundingBox().inflate(8))) if (k.island.equals(island)) return k;
        return null;
    }

    public static class Keeper extends PathfinderMob implements VillagerDataHolder {
        /** Its own sound names, so a player can give this creature alone their own sounds (see Voices). */
        @Override
        public void playSound(net.minecraft.sounds.SoundEvent s, float volume, float pitch) {
            super.playSound(Voices.voice(this, s), volume, pitch);
        }

        private static final EntityDataAccessor<VillagerData> DATA = SynchedEntityData.defineId(Keeper.class, EntityDataSerializers.VILLAGER_DATA);
        /** True: drawn as a villager, not as the Peddler (settings.json keeperLook). */
        static final EntityDataAccessor<Boolean> PLAIN = SynchedEntityData.defineId(Keeper.class, EntityDataSerializers.BOOLEAN);

        /** Which body it has: see Keepers.look. */
        static final EntityDataAccessor<String> LOOK = SynchedEntityData.defineId(Keeper.class, EntityDataSerializers.STRING);

        public String look() {
            return entityData.get(LOOK);
        }

        /** 0: a booth. 1: a place of its own (Shopfronts) from before it could shut by itself. 2: one that does (Closings). */
        static final EntityDataAccessor<Byte> PLACE = SynchedEntityData.defineId(Keeper.class, EntityDataSerializers.BYTE);
        /** Server: whether its place is shut, and what the closing changed. */
        boolean closed;
        List<Closings.Kept> kept = new java.util.ArrayList<>();

        boolean placed() {
            return entityData.get(PLACE) > 0;
        }

        /** Its place does its own shutting: no shutter is drawn. */
        boolean ownShutter() {
            return entityData.get(PLACE) > 1;
        }

        /** The way it faces, over its counter. */
        Direction front() {
            return Direction.fromYRot(getYRot());
        }

        /** One from 0.182.0, before this was kept: known by the barrier over its counter, which a booth does not have. */
        private void adopt() {
            if (placed() || !Shopfronts.places(look())) return;
            int y = Shopfronts.keeperY(look());
            BlockPos s = blockPosition().below(y);
            if (!level().getBlockState(Shopfronts.at(s, front(), 0, y + 1, 1)).is(Blocks.BARRIER)) return;
            // The Brewer's and the Collector's were not rooms with doors then: they keep the shutter.
            boolean whole = !Shopfronts.walkIn(look()) || level().getBlockState(Shopfronts.at(s, front(), 0, 0, Bakehouse.DOOR_F)).getBlock() instanceof Bakehouse.Door;
            entityData.set(PLACE, (byte) (whole ? 2 : 1));
            if (whole && "baker".equals(look())) closed = !level().getBlockState(Shopfronts.at(s, front(), 0, 0, Bakehouse.DOOR_F)).getValue(Bakehouse.OPEN);
            if (closed) {                                                    // its door was shut by the door itself: this is what it opens to
                for (BlockPos q : new BlockPos[]{Shopfronts.at(s, front(), 0, 0, Bakehouse.DOOR_F), Shopfronts.at(s, front(), 0, 1, Bakehouse.DOOR_F), Shopfronts.at(s, front(), 0, 0, Bakehouse.OVEN_F)}) {
                    BlockState st = level().getBlockState(q);
                    if (st.hasProperty(Bakehouse.OPEN)) kept.add(new Closings.Kept(q, st.setValue(Bakehouse.OPEN, true)));
                }
            }
        }

        /** Its voice: what its sounds go by (Voices.KEEPERS). */
        String voice() {
            return LINES.containsKey(look()) ? look() : "peddler";
        }

        /** One of its own sounds: "trade", "yes", "no", "work", "line_1"... Nobody has recorded it: the villager's. */
        void say(String action, float volume) {
            level().playSound(null, getX(), getEyeY(), getZ(), Voices.keeper(voice(), action), getSoundSource(), volume, 1.0F);
        }

        private static final EntityDataAccessor<Byte> HOURS = SynchedEntityData.defineId(Keeper.class, EntityDataSerializers.BYTE);
        /** Server: the tick the shutter started down or the knocking began (-1: neither), how long a trade has held it up. */
        int falling = -1, knocking = -1, late;
        long knockAfter;
        private final java.util.Set<UUID> customers = new java.util.HashSet<>();
        /** Client: how far down the shutter is, how fast it goes, and how far the slot in it is open. */
        private float down, downBefore, speed, slot, slotBefore;
        private int peekUntil;

        /** Shutters.OPEN, SOON or SHUT. */
        int shut() {
            return entityData.get(HOURS);
        }

        void shut(int state) {
            entityData.set(HOURS, (byte) state);
        }

        /** Somebody has its shop open: it does not shut in their face. */
        void serving(ServerPlayer p) {
            customers.add(p.getUUID());
        }

        private int spoke;

        /** Talked to: another of its lines, never the same twice running. */
        String speak(ServerPlayer p) {
            List<String> all = LINES.get(voice());
            int n = all.size() < 2 ? 0 : 1 + random.nextInt(all.size() - 1);
            if (n == spoke && all.size() > 2) n = n % (all.size() - 1) + 1;
            spoke = n;
            greeted.put(p.getUUID(), level().getGameTime());
            say("line_" + (n + 1), 0.8F);
            return all.get(n);
        }

        /** Whether somebody still has its shop open in front of them. throwOut: it has waited long enough. */
        boolean dealing(boolean throwOut) {
            boolean any = false;
            for (java.util.Iterator<UUID> i = customers.iterator(); i.hasNext(); ) {
                Player p = level().getPlayerByUUID(i.next());
                if (p == null || !Vend.busy(p) || p.distanceToSqr(this) > 100) i.remove();
                else if (throwOut) {
                    p.closeContainer();
                    i.remove();
                } else any = true;
            }
            return any;
        }

        /** It looks out through the slot for a few seconds. */
        void peek() {
            level().broadcastEntityEvent(this, (byte) 70);
        }

        @Override
        public void handleEntityEvent(byte id) {
            if (id == 70) peekUntil = tickCount + 70;
            else super.handleEntityEvent(id);
        }

        float shutter(float partial) {
            return net.minecraft.util.Mth.lerp(partial, downBefore, down);
        }

        float slot(float partial) {
            return net.minecraft.util.Mth.lerp(partial, slotBefore, slot);
        }

        private void shutterTick() {
            downBefore = down;
            slotBefore = slot;
            float to = shut() == Shutters.SHUT ? 1 : shut() == Shutters.SOON ? 0.36F : 0;
            if (tickCount <= 3) downBefore = down = to;                       // seen for the first time: as it is
            if (down < to) {
                switch (Shutters.style(look())) {
                    case "gate" -> speed += 0.03F;                             // it is let go
                    case "roots" -> speed = 0.03F;
                    case "cloth" -> speed = 0.09F;
                    default -> speed = tickCount % 4 == 0 ? 0 : 0.11F;         // it sticks, and comes on
                }
                down = Math.min(to, down + speed);
            } else {
                speed = 0;
                if (down > to) down = Math.max(to, down - 0.06F);
            }
            slot = net.minecraft.util.Mth.clamp(slot + (peekUntil > tickCount && down > 0.95F ? 0.34F : -0.2F), 0, 1);
        }

        private float stare, stareBefore;

        /** Client: how far it has left its work to look at somebody close by, 0 to 1. */
        float stare(float partial) {
            return net.minecraft.util.Mth.lerp(net.minecraft.util.Mth.clamp(partial, 0, 1), stareBefore, stare);
        }

        /** Client: it stops working while somebody is near, and its counter smokes, burns or sheds as its zone does. */
        private void clientTick() {
            shutterTick();
            stareBefore = stare;
            boolean near = level().getNearestPlayer(this, 5.0) != null;
            stare = net.minecraft.util.Mth.clamp(stare + (near ? 0.16F : -0.05F), 0, 1);
            if (random.nextInt(9) != 0 || down > 0.5F) return;
            float yaw = getYRot() * net.minecraft.util.Mth.DEG_TO_RAD;
            double fx = -Math.sin(yaw), fz = Math.cos(yaw);         // forward; its left hand is (fz, -fx)
            double side = 0.7, out = 1.0, up = 1.2;
            net.minecraft.core.particles.ParticleOptions p = switch (look()) {
                case "baker" -> {
                    side = -0.28;
                    out = 0.9;
                    yield new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.FALLING_DUST, Blocks.BONE_BLOCK.defaultBlockState());
                }
                case "baker_cemetery" -> net.minecraft.core.particles.ParticleTypes.SOUL_FIRE_FLAME;
                case "smith_cemetery" -> {
                    side = 0;
                    out = 0.45;
                    up = 1.5;
                    yield stare > 0.6F ? net.minecraft.core.particles.ParticleTypes.SOUL_FIRE_FLAME : null;
                }
                case "mason_cemetery" -> {
                    side = -0.28;
                    yield stare > 0.3F ? null : new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, Blocks.DEEPSLATE.defaultBlockState());
                }
                case "baker_garden" -> {
                    side = 0;
                    out = 0.1;
                    up = 2.7;
                    yield net.minecraft.core.particles.ParticleTypes.MYCELIUM;
                }
                case "brewer_garden" -> {
                    side = 0;
                    out = 0.3;
                    up = 1.5;
                    yield net.minecraft.core.particles.ParticleTypes.FALLING_HONEY;
                }
                case "mason_garden" -> {
                    side = 0;
                    up = 1.3;
                    yield net.minecraft.core.particles.ParticleTypes.FALLING_WATER;
                }
                case "collector_garden" -> {
                    side = 0;
                    out = 0.2;
                    up = 1.0;
                    yield stare > 0.5F ? net.minecraft.core.particles.ParticleTypes.FALLING_WATER : null;
                }
                case "mason_foundry" -> {
                    side = 0;
                    out = 0.3;
                    up = 1.9;
                    yield stare > 0.5F ? net.minecraft.core.particles.ParticleTypes.FALLING_LAVA : net.minecraft.core.particles.ParticleTypes.SMOKE;
                }
                case "smith_foundry" -> {
                    side = 0;
                    out = 0.1;
                    up = 2.3;
                    yield stare > 0.3F ? net.minecraft.core.particles.ParticleTypes.SMOKE : net.minecraft.core.particles.ParticleTypes.SMALL_FLAME;
                }
                case "brewer_foundry" -> {
                    side = 0;
                    out = 0;
                    up = 2.6;
                    yield net.minecraft.core.particles.ParticleTypes.CLOUD;
                }
                case "painter_foundry" -> {
                    side = 0;
                    out = -0.6;
                    up = 1.6;
                    yield net.minecraft.core.particles.ParticleTypes.ASH;
                }
                case "cook_foundry" -> {
                    side = 0;
                    out = 0;
                    up = 2.5;
                    yield net.minecraft.core.particles.ParticleTypes.CLOUD;
                }
                case "tapper_foundry" -> {
                    side = 0;
                    out = 0.55;
                    up = stare > 0.7F ? 0.85 : 1.6;
                    yield stare > 0.7F ? net.minecraft.core.particles.ParticleTypes.LAVA : net.minecraft.core.particles.ParticleTypes.SMOKE;
                }
                case "pumper_garden", "ferryman_garden" -> {
                    side = 0;
                    up = 1.3;
                    yield net.minecraft.core.particles.ParticleTypes.FALLING_WATER;
                }
                case "digger_cemetery" -> {
                    side = random.nextBoolean() ? 0.6 : -0.6;
                    out = 0.8;
                    yield stare > 0.4F ? null : new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, Blocks.COARSE_DIRT.defaultBlockState());
                }
                case "coachman" -> {
                    side = 0;
                    out = 0.9;
                    up = 1.9;
                    yield stare < 0.2F && random.nextInt(3) == 0 ? net.minecraft.core.particles.ParticleTypes.CLOUD : null;
                }
                case "baker_foundry" -> net.minecraft.core.particles.ParticleTypes.SMOKE;
                case "smith" -> {
                    side = 0;
                    out = 0.15;
                    up = 2.25;
                    yield stare > 0.3F ? null : net.minecraft.core.particles.ParticleTypes.SMALL_FLAME;
                }
                case "mason" -> {
                    side = -0.28;
                    yield stare > 0.3F ? null : new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, Blocks.BRICKS.defaultBlockState());
                }
                default -> null;
            };
            if (p == null) return;
            level().addParticle(p, getX() + fx * out + fz * side + (random.nextDouble() - 0.5) * 0.3, getY() + up + random.nextDouble() * 0.15,
                    getZ() + fz * out - fx * side + (random.nextDouble() - 0.5) * 0.3, 0, 0.01, 0);
        }

        public boolean plain() {
            return entityData.get(PLAIN);
        }

        /** The island whose shop this keeper minds. */
        String island = "";
        private final Map<UUID, Long> greeted = new HashMap<>();

        public Keeper(EntityType<? extends Keeper> type, Level level) {
            super(type, level);
            setInvulnerable(true);
            setPersistenceRequired();
            setCanPickUpLoot(false);
        }

        public static AttributeSupplier.Builder attributes() {
            return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.0)
                    .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 10.0);
        }

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(DATA, new VillagerData(VillagerType.TAIGA, VillagerProfession.NONE, 1));
            entityData.define(PLAIN, false);
            entityData.define(LOOK, "");
            entityData.define(HOURS, (byte) 0);
            entityData.define(PLACE, (byte) 0);
        }

        @Override
        protected void registerGoals() {
            goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8.0F, 1.0F));
            goalSelector.addGoal(2, new RandomLookAroundGoal(this));
        }

        /** A keeper stands square to the counter: only the head turns to look at people. */
        @Override
        protected net.minecraft.world.entity.ai.control.BodyRotationControl createBodyControl() {
            return new net.minecraft.world.entity.ai.control.BodyRotationControl(this) {
                @Override
                public void clientTick() {
                    yBodyRot = getYRot();
                    yHeadRot = net.minecraft.util.Mth.rotateIfNecessary(yHeadRot, yBodyRot, 60.0F);
                }
            };
        }

        @Override
        public VillagerData getVillagerData() {
            return entityData.get(DATA);
        }

        @Override
        public void setVillagerData(VillagerData v) {
            entityData.set(DATA, v);
        }

        @Override
        protected InteractionResult mobInteract(Player p, InteractionHand hand) {
            if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (p instanceof ServerPlayer sp) {
                NbConfig.IslandDef d = Islands.selling(sp, island);
                if (shut() == Shutters.SHUT) {
                    Shutters.tried(this, sp, d);
                    return InteractionResult.CONSUME;
                }
                say("trade", 0.8F);
                Hints.done(sp, "trade");
                Talk.open(sp, this);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        @Override
        public void tick() {
            super.tick();
            if (level().isClientSide) clientTick();
            if (!level().isClientSide) Shutters.noise(this);
            if (level().isClientSide || tickCount % 10 != 0 || !(level() instanceof ServerLevel sl)) return;
            if (look().isEmpty() && tickCount % 100 == 0) {             // its place has had a keeper of its own made since it was built
                NbConfig.IslandDef d = Islands.def(island);
                if (d != null && !Keepers.look(d.keeper, d.name).isEmpty()) entityData.set(LOOK, Keepers.look(d.keeper, d.name));
            }
            if (tickCount == 10) adopt();
            Shutters.tick(this, sl);
            if (ownShutter()) Closings.tick(this, sl);
            if (placed() && tickCount % 60 == 20 && ("painter".equals(look()) || "painter_road".equals(look()))) Shopfronts.faces(this, sl);
            // The look follows the setting, also for keepers from before it was changed.
            boolean villager = "villager".equalsIgnoreCase(NbConfig.settings.keeperLook);
            if (entityData.get(PLAIN) != villager) entityData.set(PLAIN, villager);
            if (shut() == Shutters.SHUT) return;
            long now = sl.getGameTime();
            for (ServerPlayer p : sl.players()) {
                if (p.isSpectator() || p.distanceToSqr(this) > 4.5 * 4.5) continue;
                Long last = greeted.get(p.getUUID());
                if (last != null && now - last < 20 * 90) continue;
                greeted.put(p.getUUID(), now);
                List<String> all = LINES.get(voice());
                int n = last == null ? 0 : 1 + random.nextInt(all.size() - 1);
                String line = all.get(n);
                p.displayClientMessage(Component.literal(island + ": ").withStyle(ChatFormatting.GOLD)
                        .append(Component.literal(line).withStyle(ChatFormatting.WHITE)), true);
                say("line_" + (n + 1), 0.8F);
            }
            // Heard at work from a little way off; it stops when somebody comes up.
            if (random.nextInt(16) == 0 && !look().isEmpty() && level().getNearestPlayer(this, 14) != null && level().getNearestPlayer(this, 5) == null) say("work", 0.5F);
        }

        /** Nothing harms a keeper but /kill. */
        @Override
        public boolean hurt(DamageSource src, float amount) {
            return src.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(src, amount);
        }

        @Override
        public boolean isInvulnerableTo(DamageSource src) {
            return !src.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        }

        @Override
        public void thunderHit(ServerLevel level, LightningBolt bolt) {
            // A keeper stays a keeper.
        }

        @Override
        public boolean isPushable() {
            return false;
        }

        @Override
        protected void doPush(Entity e) {}

        @Override
        public void push(double x, double y, double z) {}

        @Override
        public boolean canBeLeashed(Player p) {
            return false;
        }

        @Override
        public boolean removeWhenFarAway(double d) {
            return false;
        }

        @Override
        public boolean requiresCustomPersistence() {
            return true;
        }

        @Override
        protected SoundEvent getAmbientSound() {
            return null;
        }

        @Override
        public void addAdditionalSaveData(CompoundTag t) {
            super.addAdditionalSaveData(t);
            t.putString("NbIsland", island);
            t.putString("NbBody", look());
            t.putByte("NbHours", (byte) shut());
            t.putByte("NbPlace", entityData.get(PLACE));
            t.putBoolean("NbClosed", closed);
            if (!kept.isEmpty()) t.put("NbKept", Closings.save(kept));
            ResourceLocation prof = BuiltInRegistries.VILLAGER_PROFESSION.getKey(getVillagerData().getProfession());
            if (prof != null) t.putString("NbLook", prof.toString());
        }

        @Override
        public void readAdditionalSaveData(CompoundTag t) {
            super.readAdditionalSaveData(t);
            island = t.getString("NbIsland");
            shut(t.getByte("NbHours"));
            entityData.set(PLACE, t.getByte("NbPlace"));
            closed = t.getBoolean("NbClosed");
            kept = Closings.load(t.getList("NbKept", net.minecraft.nbt.Tag.TAG_COMPOUND));
            // One from before 0.144.0 takes the body that goes with its shop.
            entityData.set(LOOK, t.contains("NbBody") ? t.getString("NbBody") : Keepers.look("", island));
            ResourceLocation rl = ResourceLocation.tryParse(t.getString("NbLook"));
            VillagerProfession p = rl == null ? null : BuiltInRegistries.VILLAGER_PROFESSION.get(rl);
            if (p != null) setVillagerData(getVillagerData().setProfession(p));
        }
    }
}
