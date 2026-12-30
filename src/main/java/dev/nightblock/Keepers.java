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
        if (place && Shopfronts.has(shape)) {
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
     */
    static final Map<String, List<String>> LINES = new java.util.LinkedHashMap<>();

    static {
        LINES.put("baker", List.of("Come in and get warm. The oven has been lit since long before you were born.",
                "You look half-starved, and I can't abide a thin customer.",
                "The dough rises best in the dark, so I keep the door shut while it proves.",
                "Everyone who stays for supper ends up staying the night, and then they just stay.",
                "My jaw comes loose when I laugh, so please don't say anything funny.",
                "Eat while it's warm. They prefer you with a little something inside you."));
        LINES.put("gardener", List.of("Welcome to the orchard. Mind the roots; I can't step off this post to help you up.",
                "The crow does the picking now. I only stand here and point at what's ripe.",
                "Everything in these beds grew out of somebody who sat down for a rest.",
                "When my head turns over under the hat, don't turn with it. Keep your eyes on the brim.",
                "The lanterns in the trees were carved by the last people who asked me the way.",
                "Water the beds after dark, and if they ask you for more, give them more."));
        LINES.put("mason", List.of("Speak into the gap, would you? I bricked myself in, and I can't see much past it.",
                "I laid the last course from the inside, and I only noticed when the mortar dried.",
                "Good stone keeps things out. It is every bit as good at keeping things in.",
                "If you knock twice and something knocks back from lower down, it wasn't me.",
                "There's room in here for one more, if you don't mind standing very still.",
                "Walls never sleep, so I've had to learn to stay awake with them."));
        LINES.put("fletcher", List.of("Climb up and take your pick. I fletch every shaft by hand, with my one good eye.",
                "Leave the arrow where it is. I think it's the only thing holding my head together.",
                "I never saw who loosed it, so I've been up here watching the road ever since.",
                "Lean in a little. My neck stretches when I need a closer look, and I usually do.",
                "One eye is plenty to aim with. The other one only ever sees that afternoon.",
                "You have a lovely long neck yourself. It would take an arrow very cleanly."));
        LINES.put("painter", List.of("Sit down by the easel. I only need your face for an hour or two.",
                "I had a face of my own once, but it would never keep still for me.",
                "Try not to move. The portrait notices when you move, and it starts to change.",
                "Red is the only colour I never seem to run out of. I wonder where it comes from.",
                "Every one of my sitters comes out screaming, and I've never understood why.",
                "Those blank canvases are spoken for. One of them already has your shape on it."));
        LINES.put("smith", List.of("Speak up, please. Every word lands on my head like a hammer, and I'm still ringing.",
                "Keep back from the forge. The sparks go for my face, and my face is all iron.",
                "I feel every blade I make, because there's nowhere to do the hammering but here.",
                "It only hurts when the hammer stops, so I try never to let it stop.",
                "Iron remembers every blow it ever took. So do I, and I took them all on the head.",
                "Hold the tongs while I strike. No? Nobody ever will, once they see where I strike."));
        LINES.put("brewer", List.of("Keep your voice down. He's asleep in the hood, so you'll be dealing with me, in the glass.",
                "Mind the bottle when you lift it. We both live in there now.",
                "It isn't a potion so much as company. Drink it, and you'll never be alone again.",
                "He hasn't woken since the night he let me in, and I don't believe he wants to.",
                "Drink up. It has been looking at you since you came through the door.",
                "Come a little closer to the glass. I want to see what you look like from inside."));
        LINES.put("collector", List.of("Welcome to my collection. Don't worry, I've already counted you.",
                "I had two hands when I began collecting. Four more turned up along the way.",
                "Everything here has a price, and I've written yours down in the ledger.",
                "Please don't touch the cases. I'd feel it in every one of my hands at once.",
                "You're worth a little more today than yesterday. Something must be growing in you.",
                "I keep finding I need another hand, and somebody always has one to spare."));
        LINES.put("baker_cemetery", List.of("Sit and eat with us. Bread at a wake is a kindness, and I've baked enough for all of you.",
                "I grind the flour from bone meal myself. There's never any shortage of bone.",
                "Warm your hands at me if you like. The blue fire inside me never goes out.",
                "I baked for their funerals for forty years, and now I bake for them instead.",
                "The dead don't mind their bread stale. They mind it when nobody sits down to eat.",
                "They still climb up for breakfast every morning, and I always set a place for you."));
        LINES.put("gardener_cemetery", List.of("Mind where you kneel. I'm buried to the chest in this bed, and I'm not the only one.",
                "The lilies came up through my eyes, so they do the looking now. They say you seem tired.",
                "They planted me here to keep the plot tidy, and I took root before they'd finished.",
                "Dig down a little way, and somebody will reach up and take your hand.",
                "I water the flowers from underneath. It's the only direction I can manage.",
                "There's a bed turned over and ready for you, three rows down from mine."));
        LINES.put("mason_cemetery", List.of("Let me look at you properly. I can't finish a stone until I've seen whose it is.",
                "Granite lasts longer than anybody who reads it. You'll find that out in time.",
                "Your stone is already cut. We're only waiting on the date.",
                "Stand still for a moment, please. I need to measure you for the lettering.",
                "I carve every name correctly, and nobody has ever come back to complain.",
                "Yours came out beautifully. It's a pity you'll never get to read it."));
        LINES.put("fletcher_cemetery", List.of("Don't mind the cage. It's the only thing that has held me up these forty years.",
                "Come closer to the bars. I worked my arms through them long ago, and they reach.",
                "They hung me at the crossroads for the crows, and nobody ever came to cut me down.",
                "The crows left once there was nothing on me worth the picking.",
                "Stand under me a while. It's been a long time since anybody kept me company.",
                "Somebody kept the key to this cage. I could swear he had your face."));
        LINES.put("painter_cemetery", List.of("Close your eyes for me. I paint the dead from their masks, and I need yours relaxed.",
                "This isn't my face. I'm only wearing it until its owner comes back for it.",
                "Hold very still. The plaster has to set before I can lift it away.",
                "Every eye on these walls is watching you, so say something kind to them.",
                "I've already put a nail in the wall for your mask, just there, at eye level.",
                "I've worn so many faces that I can't remember which one was mine."));
        LINES.put("smith_cemetery", List.of("Come in and pull the lid shut behind you. You're letting all the cold out.",
                "I make the nails and the box they go into. The last one I closed from the inside.",
                "Every coffin I build fits its owner exactly. I take great care over that.",
                "What are you, about five foot? I'll make a note of it, just in case.",
                "The knocking you hear from the stack isn't extra. It comes free with every coffin.",
                "It's roomier inside than it looks. Climb in and see for yourself."));
        LINES.put("brewer_cemetery", List.of("Everybody takes the beak for a mask. Come in, and please don't ask me to take it off.",
                "Lie back on the table. You won't need any of that where you're going.",
                "I keep the best part of everyone in the jars along the wall.",
                "The fellow on the table was a customer once, and he still comes in every day.",
                "You would keep beautifully. I can tell from the colour of your skin.",
                "Breathe out for me, slowly. Good. Now try not to breathe back in."));
        LINES.put("collector_cemetery", List.of("Don't talk to him. He hasn't said a word since he dug me up, so I do the selling.",
                "Every ring in this shop came off a finger, and every finger came out of the ground.",
                "He's been so quiet since the night he opened my coffin. I think he regrets it.",
                "There's room in the sack for one more, if you'd care to come along.",
                "Is that ring of yours loose? He'll want to know.",
                "The last man who asked where we found all this is in the sack with the rest."));
        LINES.put("baker_garden", List.of("He isn't in at the moment, so we're minding the bakery. Do come closer.",
                "We were so small when he breathed us in, and look at how we've grown.",
                "Take a loaf, and take a deep breath while you're here. Breathe right in.",
                "It doesn't hurt once the skull opens up. Mostly it's a relief.",
                "The toad found his teeth in the mud. Please don't ask for them back.",
                "There's room for us in your head too, and it's so warm in there."));
        LINES.put("gardener_garden", List.of("Good morning. The flower says good morning too, and it says to lean in close.",
                "I used to water the plant. These days the plant waters me, through the roots in my feet.",
                "Don't admire the flower for too long. That's how I ended up in the pot.",
                "It likes visitors who wear gloves, because they take longer to finish.",
                "The fellow it caught last week was a good grower. Slow, but very good.",
                "Smell the bloom, go on. Everybody does, sooner or later."));
        LINES.put("mason_garden", List.of("Who's up there? Come to the edge of the well, so I can see you.",
                "I laid every brick of this well, and I laid the last ones from the bottom.",
                "Drop a coin down to me, and I'll send something back up on the rope.",
                "When they stopped the pump, they thought they had stopped me as well.",
                "Please lower the rope. It has been so long since anybody asked to come down.",
                "Your shadow is lovely and long. It reaches nearly all the way down to me."));
        LINES.put("fletcher_garden", List.of("Stand perfectly still, as I do. I can stand like this for days.",
                "I had a husband once. He had a straight back and very good feathers.",
                "Come closer. My eyes are made for things that are near enough to catch.",
                "You twitched just then, and that's how I knew you were fresh.",
                "My arms are folded like this because I am waiting, not because I'm praying.",
                "Hold the arrow up higher so I can see it. Higher, and tip your chin back."));
        LINES.put("painter_garden", List.of("Oh, please don't look at me. Look at the paintings instead.",
                "I didn't paint any of these. The eyes came up on the canvas while I slept.",
                "The eyes on my wings like you. They've stopped blinking so they won't miss anything.",
                "I'm sorry about the canvases. I eat them, all of them, and I can't help it.",
                "Please leave the lamp burning when you go. I need to be near it.",
                "My wings were so small when I went to sleep in the cocoon."));
        LINES.put("smith_garden", List.of("Have a look at the armour. One careful owner, and only a little of him left in the boots.",
                "The suit pinched when I first moved in, so I pinched it back until it fitted.",
                "Try the helmet on. There's still somebody in it, but don't let that stop you.",
                "The last owner never used it. He just lay at the bottom of the pool in it.",
                "I'm getting too big for this shell. What size are you, about a medium?",
                "Knock on the breastplate and listen. It's very nearly empty now."));
        LINES.put("brewer_garden", List.of("Welcome to the hive. We made all of this from flowers, mostly.",
                "He told us we could live in his hat, and we've stayed on ever since.",
                "Please speak slowly. We're taking it in turns to listen.",
                "Don't bring smoke in here. It makes us sleepy, and then nobody holds his arms up.",
                "He is still quite sweet in the middle. We're saving that part for last.",
                "You have a warm, dry head. We couldn't help noticing."));
        LINES.put("collector_garden", List.of("Hello! Hello, friend! Come and see what I've got, just a little closer!",
                "Step right up, and mind the teeth! The steps, I mean! Mind the steps!",
                "Everything must go today! Everything goes down, in the end!",
                "Please don't look behind me, friend! There's nothing behind me at all!",
                "I'm only a very small man, and I'm quite harmless, I promise you!",
                "What lovely shoes you have! It would hate to waste a good pair of shoes!"));
        LINES.put("baker_foundry", List.of("Hot bread, fresh from the slag oven. Mind the heat; it comes off me as much as the oven.",
                "Please don't lift my visor. There isn't much left behind it holding my face on.",
                "Come and stand by the fan with me. I'll share it, as long as you don't stand too close.",
                "I only climbed into the oven to fetch one loaf that had rolled to the back.",
                "You'll get used to the smell of the place before long. It's mostly me.",
                "It's cooler inside the ovens than it is out here, if you can believe it."));
        LINES.put("gardener_foundry", List.of("Don't pick anything in here. Every leaf in this garden has an edge on it.",
                "It wanted iron to grow, so I gave it all the iron I had in me.",
                "I used to prune it. Now it prunes me, a little more every night.",
                "It only opens its petals for blood or oil. You wouldn't have any oil on you?",
                "Mind your sleeves around the plants, and mind whatever arm is inside them.",
                "Anything will grow in this soil, as long as you feed it enough men."));
        LINES.put("mason_foundry", List.of("Don't open the mould yet. I haven't finished setting, and I'll run if you rush me.",
                "They were one body short for the pour, so I volunteered before anyone asked.",
                "I came out a perfect casting except for one crack, and I screamed through it for a week.",
                "Is it very bright out there? I have no eyelids to close against it.",
                "Put your hand on the iron. After that, you'd be in every brick I make.",
                "I start to run a little when people stare at me, so please look somewhere else."));
        LINES.put("fletcher_foundry", List.of("My quota was a thousand rivets a day, and I found somewhere to keep the extras.",
                "It doesn't hurt at all until somebody startles me, and then it all comes out at once.",
                "Please don't startle me. I can't promise where the rivets will go.",
                "Come round the side so I can see you. No, on second thoughts, don't do that either.",
                "Every rivet I make has a name stamped on it, and the name is always mine.",
                "I'd take my hat off to you, but somebody riveted it on years ago."));
        LINES.put("painter_foundry", List.of("I was standing right here when the flash came, and I'm standing here still.",
                "They painted over me twice, and both times I came back through the whitewash.",
                "Please don't lean on this wall. I'm spread very thin across it.",
                "You've got a shadow of your own, look, just behind you. Keep it close.",
                "The flash was so bright, I'm told. I never got to see it myself.",
                "Bring the lamp a little nearer. I grow larger when the light comes close."));
        LINES.put("smith_foundry", List.of("Hold this steady, no, here, and hit it as hard as you can. Don't mind my head.",
                "I can't hear a word you're saying. All I can hear is the ringing.",
                "Don't worry about hurting me. There's nothing soft left in my skull to hurt.",
                "I had an idea once, but somebody hammered it flat before I could say it.",
                "Hit harder than that. The last fellow wasn't nearly so ashamed of his work.",
                "Your head is the wrong shape for this line of work, but I can help with that."));
        LINES.put("brewer_foundry", List.of("I'm nearly clear now. One more boil should see me through.",
                "I only leaned in to read the pressure dial, and the lid came down.",
                "What runs out of the tap is very pure, and nearly all of it is me.",
                "Wipe the glass, would you? I'd like to see your face before I'm gone.",
                "Please don't tap on the glass. Everything is very loud from in here.",
                "Drink up, and don't worry. There's plenty more of me where that came from."));
        LINES.put("collector_foundry", List.of("You're late. Your shift started a long time before you were born.",
                "According to your card, you died at this foundry on a Tuesday.",
                "Nobody gets paid until the whole shift is back, and nobody has come back.",
                "Sign here, and here, and then press a finger into the wax. Any finger will do.",
                "We dock a day's wages for screaming on the floor, so please keep it down.",
                "Did you hear the clock tick just then? That was another hour of yours gone."));
        // Those who mind a place of their own: the destinations, and the first stalls of a zone (0.149.0).
        LINES.put("coachman", List.of("Climb in, there's room. He was going your way too, before he stopped going anywhere.",
                "Whoa there, whoa. He still says it every time we move, though he never pulls the reins.",
                "The last coach came in with nobody holding the reins, and I've been holding him since.",
                "Don't mind the driver. He only talks when the horse yawns.",
                "We stand sixteen hands high together, and four of those hands are his.",
                "Feed the horse first, and then we can talk about your change."));
        LINES.put("drover", List.of("Did you hear that bell? Good. That was me saying hello.",
                "The herd went on without me, and later the herd came back without them.",
                "If you hear the bell ringing and I'm not moving, then run, and don't look back.",
                "Count the cattle for me, would you? The bell only lets me see the ground.",
                "They hung a bell on me so I'd never stray, and now I can't stop ringing.",
                "Everybody wants to pull on the rope. Please don't; it's fastened to my head."));
        LINES.put("landlord", List.of("Pull up a stool. I'd come round the bar, but I've been in this cask since closing time.",
                "We've one of everything behind the bar, though some of it is still in somebody.",
                "There's a fellow at the bottom of the cask who owes me for three pints.",
                "Mind the lid when you reach in. It comes down hard, and it doesn't come up again.",
                "Drink up, I told them, and they did. Then it was my turn to be drunk.",
                "The next one's on the house. Or in the house. It's all the same to me now."));
        LINES.put("innkeeper", List.of("There's always a room at the Last Inn. It's quite a small room, but it's yours.",
                "Breakfast is served at seven, and so is he. Please be prompt.",
                "Our last guest never checked out. He's been very quiet ever since.",
                "You'd like the room. It's dark, it's warm, and it fits you exactly.",
                "Please don't look through the keyhole. It's rude, and I'm looking back.",
                "Sign the guest book, just your first name. That's all they'll need for the stone."));
        LINES.put("sexton_cemetery", List.of("I'd come down to greet you, but there was only the one rope in the tower.",
                "I ring the bell for everybody who's buried here. Nobody rang it for me.",
                "I keep time by the twitching now. It must be getting on for midnight.",
                "That's your size; I can tell from up here. I've had years of practice.",
                "The view from the belfry is lovely, once you get used to the neck.",
                "I toll once for every year of a life. Tell me how old you are, and I'll begin."));
        LINES.put("digger_cemetery", List.of("Come closer and let me see you. I see with my hands now, so closer than that.",
                "You're still warm. That won't do at all, not out here among my graves.",
                "I dug this one a nicer grave, and then I ate the one he'd been lying in.",
                "Hold your hand out for me, just the one. I want to feel the bones.",
                "They sound so different under the ground once they're awake.",
                "I heard your heart all the way from under the hill. It's beating very fast."));
        LINES.put("chaplain_cemetery", List.of("Come in out of the dark, but don't stand too close. I go soft when people are warm.",
                "I had a much better face this morning, before the evening service.",
                "Take a candle with you. If it won't light, take a finger instead; they burn just as well.",
                "Every candle here was lit from the one before it, and I was the first.",
                "Burning doesn't hurt in the least. I only get a little shorter every night.",
                "Blow out any candle you like, and somebody in the village stops breathing."));
        LINES.put("vigil_cemetery", List.of("I haven't closed my eyes since Tuesday, and I don't intend to start now.",
                "Don't blink while you're with me. I'll notice, because I never do.",
                "Every time I nod off for a moment, one of them sits up in its coffin.",
                "Two of these hands aren't mine, but they're a great help with the coffee.",
                "Sit with me for a while. It'll be your turn to keep watch before long.",
                "I saw you coming from a long way off. I see everything coming, and I can't stop."));
        LINES.put("family_cemetery", List.of("Good evening! Good evening. Evening! We all say it, because we all mean it.",
                "There's always room for one more in the vault, though it was only ever built for one.",
                "Mother says you're looking thin, and Father says you're looking very nice.",
                "The little one would like to hold your hand, if you'll let her.",
                "We share everything in this family. We share the coat, and we share the liver.",
                "Which of us were you asking? Never mind. All of us will answer."));
        LINES.put("mourner_cemetery", List.of("Forgive me, I haven't been myself. I haven't been anyone since the funeral.",
                "Did you know him? You have his eyes. I kept one of them myself.",
                "May I borrow your shoulder? I have something heavy that needs putting down.",
                "I cried until my eyes came out, all but one, and that one won't stop seeing.",
                "He used to hold me every night. Well, this is him, holding me now.",
                "Buy something for the pain. I tried it myself, but it takes something back."));
        LINES.put("grower_garden", List.of("Pick any head you like, but not that one. That one is my mother.",
                "The cabbages come up in neat rows, and so did all of us.",
                "Please don't pull at my leaves. I haven't finished growing yet.",
                "You're meant to eat your greens, I know. The greens would like to eat theirs, too.",
                "I was planted on Tuesday, and I'm coming along very nicely, thank you.",
                "Water me on your way out, would you? The roots get so dry at night."));
        LINES.put("ferryman_garden", List.of("Mind your head on the hull. This boat used to float, before I moved in under it.",
                "He isn't using any of this any more. I asked him, and he didn't say no.",
                "Shake my hand? No? Everyone says no, once they see what's holding it.",
                "I lived in a smaller body before this one, but I outgrew it.",
                "It's very roomy inside, once you've cleared out whatever was there before.",
                "Everything I sell came up fresh today. It's fresher than he is, anyway."));
        LINES.put("topiary_garden", List.of("Do I look even to you? Walk all the way round me, slowly, and tell me.",
                "I count nine of you standing there. No, I'm sorry, there are nine of me.",
                "They clipped me into shape every spring, so now I've started clipping back.",
                "Please don't touch my feathers. They're only leaves, but they'll blink at you.",
                "I saw you on the lawn earlier, and then on the stairs, and then asleep in your bed.",
                "Hold still for me. You have a bit sticking out that ought to be trimmed."));
        LINES.put("pumper_garden", List.of("Please don't make me laugh. I'm very full, and it all has to go somewhere.",
                "Every drop from the well comes through me now. It had to go somewhere.",
                "I've worked this handle for forty years, and I only stopped the once.",
                "Be careful with anything sharp around me, or we'll both get very wet.",
                "When I lie down at night, I can hear it moving about inside me.",
                "Have a drink, please. I'm begging you; somebody take a drink."));
        LINES.put("florist_garden", List.of("Smell the flowers, go on. You'll need to come closer than that.",
                "Cut flowers last much longer if you don't cut them all the way through.",
                "Is it for a wedding or a funeral? You don't know yet, do you? How sweet.",
                "I'm the one in the middle of the arrangement, with the ribbon round my neck.",
                "He loves me, he loves me not. He ran out of petals before he ran out of me.",
                "I'd lend you a hand, but I've already used every one of them in the display."));
        LINES.put("cook_foundry", List.of("The soup's on the stove, and I'm very nearly done myself.",
                "Don't lift the lid, please. Oh dear, now you've let all the heat out.",
                "It needs salt. If you'd cry a little into the pot, that would help.",
                "Would you like seconds? There's plenty of me left to go round.",
                "It was a slow day in the canteen, and it was a very slow boil.",
                "Everything I cook tastes a little of the job, and a little of me."));
        LINES.put("cribman_foundry", List.of("Everything here has its own drawer. If you look long enough, you'll find yours.",
                "Sign for anything you borrow. If you lose it, I keep something of yours instead.",
                "It's in the top left drawer. No, not that one; that one is watching you.",
                "I can't seem to find my tongue. Ah, there it is, in with the spanners.",
                "Nothing leaves the crib without a signature, and I certainly never have.",
                "You have lovely hands. I've a drawer that's exactly the right size for them."));
        LINES.put("foreman_foundry", List.of("You're late for the six-fifteen. So was I, and it didn't wait for me either.",
                "Mind the gap between the platform and the train. I'm what fills it now.",
                "I only looked away from the track for a second.",
                "I'm all here. Give me a moment, and I'll find where the rest of me went.",
                "Stand clear of the edge, and do exactly as I tell you. I know this line.",
                "They sent my hat home to the wife first. The rest of me took weeks."));
        LINES.put("tapper_foundry", List.of("It's hot today. It's always hot on the tapping floor, but today feels personal.",
                "Hold the bucket steady for me. This part stings a little.",
                "I only drank the iron the once, to test it, and it never came back up.",
                "Don't stand so close to me. You'll start to smell yourself cooking.",
                "There's always more iron coming. I can feel it rising in my throat.",
                "Just tell me when you've had enough, and I'll stop pouring."));
        LINES.put("tinker_foundry", List.of("Round and round the handle goes, and nobody knows when I'll come out.",
                "Pop! Did that startle you? It startles me every single time.",
                "I built myself a friend out of tin, and he made himself at home inside me.",
                "Please don't touch the handle. He likes to be asked politely first.",
                "Every spring has to go somewhere, and mine goes right up through the neck.",
                "You jumped! You did, I saw you jump! Turn the handle again!"));
        // The Crypt's own shops (0.172.0).
        LINES.put("baker_crypt", List.of("Take a loaf while it's warm. I can't tell any more whether it is.",
                "Please don't lift the shroud. Or lift it, if you must, and see that nobody's here.",
                "There was somebody under this cloth when I started kneading.",
                "I knead the dough all night, because the kneading is all that's left of me.",
                "I bake one loaf for you and one for the lid, so the dead don't go hungry.",
                "Are you hungry? I remember what hungry felt like, a little."));
        LINES.put("gardener_crypt", List.of("The roots walk much better with a skeleton inside, so we borrowed one.",
                "He didn't mind us moving in. He was only lying there.",
                "Water always runs down into the crypt, and so does everything else.",
                "Lean over the soil for us. We like a warm body close to the roots.",
                "Flowers bloom down here wherever somebody has been laid to rest.",
                "Mind where you step. Most of that floor is me."));
        LINES.put("mason_crypt", List.of("Could you pass me that brick? No, not that one; the one beside my eye.",
                "I measured the wall twice before I started, and I still ended up inside it.",
                "I can hear someone else on this side of the wall with me, breathing.",
                "It's a fine square wall with no door in it. I forgot to leave a door.",
                "It's a very good wall. I ought to know; I've been looking at it for centuries.",
                "Give me your hand. I've only managed to get the one of mine out."));
        LINES.put("fletcher_crypt", List.of("Hold still. The bow draws itself, and I can't always stop it.",
                "I took out the ribs I wasn't using and strung them into a bow.",
                "Hear that creak? That's me trying to breathe in.",
                "The bow likes you. You can tell, because it's pointing at you.",
                "Every rib has a good straight grain. I made sure of that while I was alive.",
                "I can't remember whether I've let go of the arrow yet. Have I?"));
        LINES.put("painter_crypt", List.of("Bless you, child. Come where she can see you, in the candlelight.",
                "Isn't she lovely in her gold? You'd hardly know we were living inside her.",
                "People come and pray to her, and something always hears them.",
                "Don't mind the cracks in the gilt, and please don't put your ear to them.",
                "We gave her two coats of gold leaf, and still something gets out.",
                "Smile for her. She smiles all the time, because she has to."));
        LINES.put("smith_crypt", List.of("Is it the last day already? No? Then tell me why you've woken me.",
                "I was very comfortable on my tomb until you came knocking.",
                "The masons carved me smiling, so I had them put it right.",
                "Six hundred years of lying on my back, and still it aches.",
                "Take the sword, if you have the emeralds. I only sleep on it now.",
                "Leave a flower on the lid when you go, and two emeralds beside it."));
        LINES.put("brewer_crypt", List.of("Pick any jar you like. That one holds my temper, so I'd leave it shut.",
                "My heart is the one on the counter, and I'm afraid it isn't for sale.",
                "I can see you from the top jar. That's where they put my eyes.",
                "Please don't shake me. I'll never get all of it back in.",
                "Would you hold my hand for a moment? It's in the jar on the left.",
                "They told me I'd need all of this later. It's later now, isn't it?"));
        LINES.put("collector_crypt", List.of("Good evening. Evening! Has he got money? He has. He's got money!",
                "Two emeralds! No, three! Don't listen to him, it's four at the very least!",
                "There's a gap in the bottom row of the wall, and it's just your size.",
                "She never stops talking, and neither do I. Which of us said that?",
                "Come over to the wall and be counted. We all were, in the end.",
                "Every skull on this wall was a customer once, just like you."));
        // The Old Road's own shops (0.151.0).
        LINES.put("baker_road", List.of("Fresh pie, straight from the oven. Mind the beaks when you cut into it.",
                "Four and twenty went into the pie, and a good many more came out.",
                "Please don't tap on the crust. They tap back, and they don't stop.",
                "When the pie starts singing, that's how I know it's done.",
                "I had a face once, for this line of work. The birds were very hungry.",
                "Would you like a slice? They'll want something from you in return."));
        LINES.put("gardener_road", List.of("It's been a good harvest. We put somebody in the wicker man for it.",
                "Don't mind the shouting from inside. It's only the wicker creaking.",
                "There's always room for one more in the wicker. We weave it big on purpose.",
                "We set it alight on the last night of the harvest. You'll come, won't you?",
                "The last man inside was a stranger too. He only stopped to ask the way.",
                "Pick out whatever you like, and then we'll pick out something too."));
        LINES.put("mason_road", List.of("Mind how you go along the road. I didn't, and now I'm part of it.",
                "I heard the roller coming for a long time. It's a very slow machine.",
                "Walk on me, if you like. Everybody else does.",
                "This is the smoothest mile of road in the kingdom, and every inch of it is me.",
                "The foreman told me to lie down for a minute, so I did.",
                "I'm thin enough now to slip under any door, including yours."));
        LINES.put("fletcher_road", List.of("Step up to the line and draw. No, closer than that. I like to watch you aim.",
                "They never once missed me on the range. I only blinked at the wrong moment.",
                "I've watched every arrow come in. Ask me who shot any one of them.",
                "Go on and take your aim. I'll be aiming back.",
                "One in the eye is what they pay for, and I give them what they pay for.",
                "Keep perfectly still while I count your ribs. I count everybody's."));
        LINES.put("painter_road", List.of("Have you seen this man? He stood where you're standing, not long ago.",
                "I put a new face up on the board every week, and I never run short.",
                "Hold still. I've very nearly got your likeness.",
                "This fellow was still smiling when I found him, so I painted that in.",
                "The faces peel off easily, if you wet the edges first.",
                "There's a blank poster on the board with your name already written on it."));
        LINES.put("smith_road", List.of("Don't step on the plate in front of the counter. That's how I came to work here.",
                "The trap only shuts when it's hungry, and it's nearly always hungry.",
                "I set the jaws for a wolf. It turned out to be my wolf.",
                "Listen for the click. That's the only warning you'll get.",
                "Come in under the teeth; it's perfectly safe. It's safe, I promise you.",
                "They tried to prise the trap off me once. They're round the back now."));
        LINES.put("brewer_road", List.of("Step up, step up! They won't bite you; they only latch on.",
                "I had a fever once. I had blood once as well, before the cure.",
                "One leech for a cough, and all of them for anything serious.",
                "The leeches like you. Look, they've all turned round to see you.",
                "They draw out the bad blood first, and then they draw out the rest.",
                "Hold out an arm for them, please. Any arm you're not using."));
        LINES.put("collector_road", List.of("Stand and deliver, if you please. I'll do the standing; I've no use for sitting.",
                "Hand over your money. I already know exactly what a life is worth.",
                "They took my head at the crossroads for highway robbery, and I went back for it.",
                "Down here, if you're looking for my face. I keep it under my arm.",
                "I keep my head firmly in the business. It's safer there than on my neck.",
                "That's a lovely neck you have. I'd hate to see you lose it."));
        LINES.put("peddler", PEDDLER());
    }

    private static List<String> PEDDLER() {
        return List.of(
            "Have a look at my wares. Right-click me to see what I'm carrying tonight.",
            "Come in out of the cold, and stand where my lantern can reach you.",
            "Everything in the pack is honest work, and every price is a fair one.",
            "Stay near the lamps tonight. Whatever is out there doesn't like the light.",
            "Back again? I'm glad. Not everyone who visits me comes back.",
            "Mind the edge as you go. It's a long way down, and nobody ever reaches the bottom.",
            "An emerald spends the same here as it does anywhere else in the dark.");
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
            Shutters.tick(this, sl);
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
            ResourceLocation prof = BuiltInRegistries.VILLAGER_PROFESSION.getKey(getVillagerData().getProfession());
            if (prof != null) t.putString("NbLook", prof.toString());
        }

        @Override
        public void readAdditionalSaveData(CompoundTag t) {
            super.readAdditionalSaveData(t);
            island = t.getString("NbIsland");
            shut(t.getByte("NbHours"));
            // One from before 0.144.0 takes the body that goes with its shop.
            entityData.set(LOOK, t.contains("NbBody") ? t.getString("NbBody") : Keepers.look("", island));
            ResourceLocation rl = ResourceLocation.tryParse(t.getString("NbLook"));
            VillagerProfession p = rl == null ? null : BuiltInRegistries.VILLAGER_PROFESSION.get(rl);
            if (p != null) setVillagerData(getVillagerData().setProfession(p));
        }
    }
}
