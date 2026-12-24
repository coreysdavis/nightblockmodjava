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
        if (NbConfig.settings.boothModel) model(level, s, d, front);
        else blocks(level, s, d, front);

        Keeper k = ModMobs.KEEPER.get().create(level);
        if (k == null) return;
        k.island = d.name;
        k.setVillagerData(k.getVillagerData().setProfession(profession(d)));
        k.getEntityData().set(Keeper.PLAIN, "villager".equalsIgnoreCase(NbConfig.settings.keeperLook));
        float yaw = front.toYRot();
        k.moveTo(s.getX() + 0.5, s.getY(), s.getZ() + 0.5, yaw, 0);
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

    /** The keeper's look: the island's keeper field, or a guess from its name. */
    static VillagerProfession profession(NbConfig.IslandDef d) {
        String id = d.keeper == null ? "" : d.keeper.trim();
        if (id.isEmpty()) {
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

    private static final List<String> LINES = List.of(
            "Come in out of the cold.",
            "Have a look. Right-click me to see what I have.",
            "Good wares, fair prices.",
            "Stay near the lamps tonight.",
            "Back again? Welcome.",
            "Mind the edge, it's a long way down.",
            "Emeralds spend the same here as anywhere.");

    public static class Keeper extends PathfinderMob implements VillagerDataHolder {
        /** Its own sound names, so a player can give this creature alone their own sounds (see Voices). */
        @Override
        public void playSound(net.minecraft.sounds.SoundEvent s, float volume, float pitch) {
            super.playSound(Voices.voice(this, s), volume, pitch);
        }

        private static final EntityDataAccessor<VillagerData> DATA = SynchedEntityData.defineId(Keeper.class, EntityDataSerializers.VILLAGER_DATA);
        /** True: drawn as a villager, not as the Peddler (settings.json keeperLook). */
        static final EntityDataAccessor<Boolean> PLAIN = SynchedEntityData.defineId(Keeper.class, EntityDataSerializers.BOOLEAN);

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
                playSound(SoundEvents.VILLAGER_TRADE, 0.8F, 0.9F);
                Hints.done(sp, "trade");
                if (d != null) Menus.islandShop(sp, d);
                else Game.tell(sp, "\"Nothing to sell today, I'm afraid.\"", ChatFormatting.GRAY);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        @Override
        public void tick() {
            super.tick();
            if (level().isClientSide || tickCount % 10 != 0 || !(level() instanceof ServerLevel sl)) return;
            // The look follows the setting, also for keepers from before it was changed.
            boolean villager = "villager".equalsIgnoreCase(NbConfig.settings.keeperLook);
            if (entityData.get(PLAIN) != villager) entityData.set(PLAIN, villager);
            long now = sl.getGameTime();
            for (ServerPlayer p : sl.players()) {
                if (p.isSpectator() || p.distanceToSqr(this) > 4.5 * 4.5) continue;
                Long last = greeted.get(p.getUUID());
                if (last != null && now - last < 20 * 90) continue;
                greeted.put(p.getUUID(), now);
                String line = last == null ? LINES.get(1) : LINES.get(random.nextInt(LINES.size()));
                p.displayClientMessage(Component.literal(island + ": ").withStyle(ChatFormatting.GOLD)
                        .append(Component.literal(line).withStyle(ChatFormatting.WHITE)), true);
                playSound(SoundEvents.VILLAGER_AMBIENT, 0.6F, 0.9F);
            }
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
            ResourceLocation prof = BuiltInRegistries.VILLAGER_PROFESSION.getKey(getVillagerData().getProfession());
            if (prof != null) t.putString("NbLook", prof.toString());
        }

        @Override
        public void readAdditionalSaveData(CompoundTag t) {
            super.readAdditionalSaveData(t);
            island = t.getString("NbIsland");
            ResourceLocation rl = ResourceLocation.tryParse(t.getString("NbLook"));
            VillagerProfession p = rl == null ? null : BuiltInRegistries.VILLAGER_PROFESSION.get(rl);
            if (p != null) setVillagerData(getVillagerData().setProfession(p));
        }
    }
}
