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
        LINES.put("baker", List.of("Fresh this morning. Don't ask what morning.", "You've lost weight. We'll see to that.", "It rises better in the dark.",
                "Everyone who stays for supper stays.", "Listen. The dough's still breathing.", "Eat. They like you with something on you."));
        LINES.put("gardener", List.of("Everything here grew in somebody.", "Don't mind the post. I don't, any more.", "The crow picks. I only plant.",
                "Good soil, this. It used to talk.", "Which way up are you?", "Water them after dark. They'll ask you to."));
        LINES.put("mason", List.of("Good stone. It keeps things out. Or in.", "I laid the last brick from this side.", "Knock twice. If I knock back, run.",
                "There's room for one more in here.", "Mortar's dry. It was wet when I started.", "Walls don't sleep. Nor do I."));
        LINES.put("fletcher", List.of("Straight arrows. I'd know.", "Leave it in. It's all that's holding me shut.", "I never saw who loosed it. I'm still looking.",
                "Hold still. Let me see you closer.", "One eye's enough to aim with.", "You've a good long neck yourself."));
        LINES.put("painter", List.of("Sit. I only need your face.", "I had one of my own once. It wouldn't keep still.", "Don't move. It notices when you move.",
                "The red's the only colour I never run out of.", "They all come out screaming. I can't think why.", "You'd hang so nicely."));
        LINES.put("smith", List.of("Speak up. My head's ringing.", "Hot work. Keep back from my face.", "Every blade I make, I feel it.",
                "It only hurts when I stop.", "Iron remembers who hit it.", "Hold this. No? Nobody ever does."));
        LINES.put("brewer", List.of("Drink up. It's looking at you.", "Shh. The one upstairs is asleep.", "Mind the glass. We both live here.",
                "It's not a potion. It's company.", "He hasn't woken since I let it in.", "It would like you to come closer."));
        LINES.put("collector", List.of("Count with me. One. Two. You.", "I had two hands when I started.", "Everything has a price. I've written yours down.",
                "Don't touch. I'd know. I'd feel it in all of them.", "You're worth more than you were yesterday.", "Never enough hands."));
        LINES.put("baker_cemetery", List.of("Bone meal loaf. Ground it myself.", "Warm yourself. It's only me burning.", "I baked for their funerals. Then for them.",
                "The dead don't mind it stale.", "Blue flame. Bakes them through and never lets go.", "They still come up for breakfast."));
        LINES.put("gardener_cemetery", List.of("Mind where you kneel.", "They planted me. I took.", "The lilies see you. I'm told you look tired.",
                "Dig a little. Somebody will take your hand.", "I water them from underneath.", "There's a bed made up for you."));
        LINES.put("mason_cemetery", List.of("I'll need a name for the stone. Never mind. I have it.", "Granite lasts. You'd know, in time.", "It's cut. We're only waiting on the date.",
                "Stand still. I'm measuring.", "I spell them all right. Nobody complains.", "Yours came out lovely."));
        LINES.put("fletcher_cemetery", List.of("Don't mind the cage. It's the only thing holding me up.", "Come closer. My arms go through.", "They never came to cut me down.",
                "The crows left when there was nothing in it for them.", "Stand under me a while. It's company.", "The key? One of you had it."));
        LINES.put("painter_cemetery", List.of("Close your eyes. No? Then I'll wait.", "This isn't my face. I was only minding it.", "Hold still. The plaster has to set.",
                "They're all watching you. Say something kind.", "I've a nail on the wall for you already.", "What was mine? I forget. I've tried them all."));
        LINES.put("smith_cemetery", List.of("Shut the lid. You're letting the cold in.", "I drove the last nail from in here.", "They all fit. I make sure they fit.",
                "What are you, five foot something?", "Knocking's not extra.", "It's roomier than it looks. Get in."));
        LINES.put("brewer_cemetery", List.of("Mask? What mask?", "Lie back. You won't need any of that where you're going.", "I keep the best part in the jars.",
                "He was a customer. He still is.", "You'd keep. You'd keep beautifully.", "Breathe out. Good. Now don't."));
        LINES.put("collector_cemetery", List.of("Don't talk to him. He's only carrying me.", "Everything here had a finger in it.", "He dug me up. He's been so quiet since.",
                "There's room in here for one more.", "Is that ring loose?", "I ate the last one who asked where I got it."));
        LINES.put("baker_garden", List.of("He's not in. We're minding the shop.", "We were so small when he ate us.", "Take a loaf. Take a breath.",
                "It doesn't hurt once it opens.", "The toad found those teeth. Don't ask for them back.", "There's room in yours too."));
        LINES.put("gardener_garden", List.of("It says good morning. It says lean in.", "I used to water it. Now it waters me.", "Don't admire the flower. That's how I started.",
                "It likes the ones who bring gloves. They last longer.", "He's a good grower, that one. Slow, but good.", "Smell it. Go on. Everybody does."));
        LINES.put("mason_garden", List.of("Who's up there? Come to the edge.", "I laid every brick of it. From the inside.", "Drop a coin. I'll give you something back.",
                "They stopped the pump. They thought that was me.", "Lower the rope. Please. It's so good to be asked.", "You have a lovely long shadow. It reaches."));
        LINES.put("fletcher_garden", List.of("Stand still. I do. I can do it for days.", "I had a husband. Straight back. Good feathers.", "Closer. My eyes are only for near things.",
                "You twitched. That's how I knew you were fresh.", "I'm not praying.", "Hold the arrow up. Higher. Show me your neck."));
        LINES.put("painter_garden", List.of("Oh. Don't look at me. Look at them.", "I didn't paint those.", "They like you. They've stopped blinking.",
                "I ate the canvas. I'm sorry. I eat all of it.", "Leave the lamp on. Please leave the lamp on.", "I had such small wings when I went to sleep."));
        LINES.put("smith_garden", List.of("One careful owner. Bit left in the boots.", "It pinched, at first. So I pinched back.", "Try the helmet. There's somebody in it, but try it.",
                "He never used it. He just lay there.", "I'm outgrowing this one. What are you, a medium?", "Knock on it. Hear that? Nearly empty."));
        LINES.put("brewer_garden", List.of("We made this from flowers. Mostly.", "He said we could stay in the hat.", "Speak slowly. We are taking it in turns.",
                "Smoke makes us sleepy. Then nobody holds the arms up.", "He's still sweet, in the middle.", "You have a warm dry head. We noticed."));
        LINES.put("collector_garden", List.of("Hello! Hello, friend! Come and see! Closer!", "Step right up! Mind the teeth! I said the steps!", "Everything must go! Down!",
                "Don't look behind me! Nothing's behind me!", "I am a very small man and quite harmless!", "Such nice shoes! It would hate to waste the shoes!"));
        LINES.put("baker_foundry", List.of("Hot buns. Hotter baker.", "Don't open the visor. There's not much holding it in.", "Stand by the fan. Go on. I'll share.",
                "I went in for one loaf. One.", "You get used to the smell. It's me.", "It's cooler in the ovens."));
        LINES.put("gardener_foundry", List.of("Don't pick them. They pick back.", "It wanted iron. So I gave it mine.", "Prune it? It prunes me.",
                "It only opens for blood or oil. Got any oil?", "Mind your sleeves. Mind what's in them.", "Everything grows here if you feed it enough men."));
        LINES.put("mason_foundry", List.of("Don't open me yet. I've not set.", "They needed one more for the pour.", "I was a perfect casting. There was a crack. I screamed through it.",
                "Is it very bright? I've no lids to shut.", "Touch it. Go on. You'd be in every brick I make.", "I run a little, when I'm looked at."));
        LINES.put("fletcher_foundry", List.of("Quota was a thousand a day. I found somewhere to put them.", "It doesn't hurt until I'm startled.", "Don't startle me.",
                "Come round the side. No. Don't do that either.", "Every one of them's got a name on it. Mine.", "I'd take my hat off. It's nailed."));
        LINES.put("painter_foundry", List.of("I was standing right here.", "They painted over me twice. I came through.", "Don't lean on the wall.",
                "You've one of your own, look. Behind you.", "It was so bright. You should have seen it. I didn't.", "Bring the lamp nearer. I get bigger."));
        LINES.put("smith_foundry", List.of("Hold this. No. Here. Hit it.", "I can't hear you. I can only hear the ringing.", "It's all right. There's nothing soft left in there.",
                "I had an idea once. I flattened it.", "Harder. The last one wasn't ashamed.", "Your head's the wrong shape. I can help."));
        LINES.put("brewer_foundry", List.of("Nearly clear. One more boil.", "I leaned in to read the dial.", "It's very pure, what comes out. It's mostly me.",
                "Wipe the glass. I want to see your face.", "Don't tap. It's loud in here.", "Drink up. I'll make more."));
        LINES.put("collector_foundry", List.of("You're late.", "Your card says you died here on a Tuesday.", "Nobody's paid until everybody's back. Nobody's come back.",
                "Sign here. Then here. Then a finger.", "We dock for screaming.", "Tick. That was yours."));
        // Those who mind a place of their own: the destinations, and the first stalls of a zone (0.149.0).
        LINES.put("coachman", List.of("Climb in. He was going your way too.", "Whoa. Whoa. That's what he says.", "Last coach left. I had the driver.", "Don't mind him. He only talks when I yawn.", "Sixteen hands. Four of them his.", "Feed me first. Then we'll see about change."));
        LINES.put("drover", List.of("Did you hear a bell? Good. That was me saying hello.", "They all went on without me. Then they came back without them.", "If it rings and I'm not moving, run.", "Count them for me. I can only see the ground.", "It's quiet inside. Apart from the ringing.", "Don't pull it. Everybody wants to pull it."));
        LINES.put("landlord", List.of("Shh. He's asleep. I'll serve you.", "What'll it be? We've one of everything. Somewhere.", "There's a fellow at the bottom owes me for three.", "Mind the lid.", "On the house. In the house. All the same to me.", "Drink up. Plenty of room."));
        LINES.put("innkeeper", List.of("One room left. Knock first.", "Breakfast is at seven. So is he.", "The last guest never checked out. He's very quiet.", "You'd like it. It's dark, and it fits.", "Don't look through the keyhole. It's rude, and I'm looking.", "Sign the book. Just the first name. That's all they'll need."));
        LINES.put("sexton_cemetery", List.of("Hold on. I'll come down. No. I won't.", "I ring it for everybody. Nobody rang it for me.", "Is it noon? I count by the twitching.", "That's your size. I've a good eye, from up here.", "Lovely view. You get used to the neck.", "One for each year. How old are you?"));
        LINES.put("digger_cemetery", List.of("Come closer. Let me see you. With these.", "You're warm. That won't do at all.", "I found this one a new place. Then I ate the old one.", "Hold your hand out. Just the one.", "They sound so different when they're awake.", "I heard your heart from under the hill."));
        LINES.put("chaplain_cemetery", List.of("Come in out of the dark. I'll go soft if you stand so close.", "I had a better face this morning.", "Take a light. Take a finger.", "We burn at both ends here.", "It doesn't hurt. It only gets shorter.", "Blow one out and somebody goes. Go on."));
        LINES.put("vigil_cemetery", List.of("I haven't shut them since Tuesday.", "Don't blink. I'll know. I don't.", "Every time I nod off, one of them sits up.", "These two aren't my hands. But they do help.", "Sit with me. It's your turn soon.", "I saw you coming. I see everything coming. I can't not."));
        LINES.put("family_cemetery", List.of("Good evening. Good evening. Evening!", "There's room for one more. There's always room for one more.", "Mother says you look thin. Father says you look nice.", "The little one wants to hold your hand.", "We share everything. We share the coat. We share the liver.", "Which of us did you ask? Yes. All of us."));
        LINES.put("mourner_cemetery", List.of("Forgive me. I've not been myself. I've not been anybody.", "Did you know him? You've his eyes. I have the other.", "Lend me your shoulder. I've somewhere to put it.", "I can't see for crying. I can't stop seeing, either.", "He used to hold me. Well. This is him holding me.", "Take something for the pain. I tried it. It takes something back."));
        LINES.put("grower_garden", List.of("Pick one. Not that one. That one's my mother.", "They come up in rows. So did we.", "Don't pull the leaves. I'm not finished.", "You want to eat your greens. They want to eat theirs.", "I was planted Tuesday. I'm quite pleased.", "Water me on your way out."));
        LINES.put("ferryman_garden", List.of("Mind the roof. It used to float.", "He's not using any of this. I asked.", "Shake hands? No? Everyone says that after.", "I had a smaller one before him. I grew.", "It's roomy, once you've cleared it out.", "Fresh today. Fresher than him."));
        LINES.put("topiary_garden", List.of("Do I look even? Walk round me. Slowly.", "I count nine of you. No. Nine of me.", "They clipped me every spring. I've started clipping back.", "Don't touch the feathers. They'll blink.", "I saw you on the lawn. And on the stairs. And asleep.", "Hold still. You've a bit sticking out."));
        LINES.put("pumper_garden", List.of("Don't. Make me. Laugh.", "It's all got to go somewhere.", "Forty years on this handle. I only stopped once.", "Careful with anything sharp.", "I can hear it moving, when I lie down.", "Have a drink. Please. Somebody have a drink."));
        LINES.put("florist_garden", List.of("Smell. Go on. Closer than that.", "They last much longer if you don't cut them all the way off.", "For a wedding? A funeral? You don't know yet. How sweet.", "I'm the one in the middle.", "He loves me. He loves me not. He ran out.", "I'd give you a hand, but I've used them all."));
        LINES.put("cook_foundry", List.of("Soup's on. I'm nearly done.", "Don't lift the lid. Oh. You've let the heat out.", "Needs salt. Cry a bit.", "Seconds? There's plenty of me.", "It was a slow day. It was a slow boil.", "I taste of the job."));
        LINES.put("cribman_foundry", List.of("Everything has its drawer. Keep looking.", "Sign for it. If you lose it, I keep something of yours.", "Top left. No, that one's watching you.", "I can't find my tongue. Oh, there it is.", "Nothing leaves the crib. I haven't.", "You've lovely hands. I've a drawer that size."));
        LINES.put("foreman_foundry", List.of("You're late. It wasn't.", "Mind the gap. I am one.", "I only looked round for a second.", "I'm all here. Give me a moment.", "Stand clear of the edge. Do as I say.", "They sent my hat home first."));
        LINES.put("tapper_foundry", List.of("Hot today. Ha. Hot every day.", "Hold the bucket steady. This stings.", "I only drank it the once. It stayed.", "Don't stand so close. You'll smell yourself.", "There's always more. I can feel it coming up.", "Say when."));
        LINES.put("tinker_foundry", List.of("Round and round and round it goes.", "Pop.", "I made myself a friend. He made himself at home.", "Don't touch the handle. He likes to be asked.", "Every spring goes somewhere. Mine goes in the neck.", "You jumped. You did. You jumped!"));
        // The Crypt's own shops (0.172.0).
        LINES.put("baker_crypt", List.of("Take it while it's warm. I can't tell if it is.", "Don't lift the cloth. Go on, then.", "There was somebody in here when I started.", "I knead. That's all that's left of me.", "One loaf for you. One for the lid.", "Hungry? I remember hungry."));
        LINES.put("gardener_crypt", List.of("It walks better with a skeleton in.", "He didn't mind. He was only lying there.", "Water runs down. So do we.", "Lean over. We like a warm one.", "They bloom wherever somebody lies.", "Mind the floor. That's all of me."));
        LINES.put("mason_crypt", List.of("Could you pass me that brick? No. The one by my eye.", "I measured twice.", "I can hear somebody on this side with me.", "Nice and square. No door. I forgot the door.", "It's a good wall. I should know.", "Give me your hand. I've only the one out."));
        LINES.put("fletcher_crypt", List.of("Hold still. It pulls on its own.", "I took out the ones I wasn't using.", "Hear that creak? That's me breathing in.", "It likes you. It's pointing.", "Every rib a good straight grain.", "I haven't let go yet. Have I?"));
        LINES.put("painter_crypt", List.of("Bless you, child. Come where it can see you.", "Isn't she lovely? We hardly show.", "They pray to me. Something hears.", "Don't mind the cracks. Don't put your ear to them.", "Two coats of gold. It still gets out.", "Smile. She does. She has to."));
        LINES.put("smith_crypt", List.of("Is it the last day? No? Then what do you want?", "I was comfortable.", "They carved me smiling. I had it put right.", "Six hundred years on my back. It aches.", "Take the sword. I sleep on it anyway.", "Leave a flower. Leave two emeralds."));
        LINES.put("brewer_crypt", List.of("Pick a jar. That one's my temper.", "My heart's on the counter. It's not for sale.", "I can see you. I'm in the top one.", "Don't shake me. I'll never get it all back in.", "Hold my hand a moment, would you?", "They said I'd need all this later. It's later."));
        LINES.put("collector_crypt", List.of("Good evening. Evening. He's got money. Has he?", "Two emeralds. Three. Don't listen to him. Four!", "There's a gap in the bottom row. Just your size.", "She never stops. I never stop. Who said that?", "Come and be counted.", "We were all customers once."));
        // The Old Road's own shops (0.151.0).
        LINES.put("baker_road", List.of("Fresh pie. Mind the beaks.", "Four and twenty went in. More came out.", "Don't tap the crust. They tap back.", "It's singing. That means it's done.", "I had a face for this job once. They were hungry.", "A slice? They'll want something for it."));
        LINES.put("gardener_road", List.of("Good harvest. We put somebody in for it.", "Don't mind the shouting. It's only the wicker creaking.", "There's room for one more. There's always room.", "We light it on the last night. Will you come?", "He was a stranger too. He asked for directions.", "Pick something. Then we pick something."));
        LINES.put("mason_road", List.of("Mind how you go. I didn't.", "I heard it coming. It's a slow thing, a roller.", "Walk on me. Everyone does.", "Smoothest mile on the road, that one. That's me.", "They said lie down a minute.", "I can get under your door."));
        LINES.put("fletcher_road", List.of("Stand on the line. No. Closer.", "They never missed. I only blinked.", "I've been watching every arrow. Ask me who shot it.", "Go on, take aim. I'll aim too.", "One in the eye. That's what they pay for.", "Keep still. I'm counting your ribs."));
        LINES.put("painter_road", List.of("Have you seen this one? He was here before you.", "I put up a new face every week.", "Hold still. I'm nearly at the likeness.", "This one was smiling when I found him.", "They come off easy, if you wet the edges.", "There's a blank sheet with your name on it."));
        LINES.put("smith_road", List.of("Don't touch the plate. That's what I did.", "It only shuts when it's hungry.", "I set it for a wolf. It was my wolf.", "Listen for the click. That's your warning.", "Come in under the teeth. It's safe. It's safe.", "They tried to prise it off. They're in the back."));
        LINES.put("brewer_road", List.of("Step up! They won't bite. They latch.", "I had a fever once. I had blood once.", "One drop for a cough. All of it for good.", "They like you. They've turned round to look.", "It draws out the bad. Then it draws out the rest.", "Hold out an arm. Any arm."));
        LINES.put("collector_road", List.of("Stand and deliver. I'll do the standing.", "Your money. I already know what a life's worth.", "They took it off at the crossroads. I went back for it.", "Down here. Look down here.", "I keep my head in business.", "Lovely neck you have."));
        LINES.put("peddler", PEDDLER());
    }

    private static List<String> PEDDLER() {
        return List.of(
            "Have a look. Right-click me to see what I have.",
            "Come in out of the cold.",
            "Good wares, fair prices.",
            "Stay near the lamps tonight.",
            "Back again? Welcome.",
            "Mind the edge, it's a long way down.",
            "Emeralds spend the same here as anywhere.");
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
                if (d != null) {
                    Menus.islandShop(sp, d);
                    customers.add(sp.getUUID());
                }
                else Game.tell(sp, "\"Nothing to sell today, I'm afraid.\"", ChatFormatting.GRAY);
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
