package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;

/**
 * The Grinder (0.180.0), in the yard of the Foundry's Tapping Floor: one animated model three blocks by three (made in
 * Blender, tools/grinder): a lava trough and a firebox behind a grate, a housing with a brass control panel, a hopper of
 * interlocking cutter discs on top, a ram on a frame, a flywheel, a chute and two copper smokestacks. Cold, dark and still
 * until fired, its trough crusted over; then the lava runs, its shafts turn, the ram thumps and the lamp lights until nightfall. Cold until someone feeds its firebox coal (grinderCoal of it,
 * coal or charcoal); then it runs until nightfall for everyone. Hold a stack of blocks at it and it eats the stack:
 * every grinderBlocks solid blocks come back as one Gravecrete, twice as hard to blast or claw through as stone. Slabs,
 * dirt, sand and gravel count half; what is left over is kept for that player's next go. Wood it spits back out.
 */
final class Grinder {
    private Grinder() {}

    // ------------------------------------------------------------------ its blocks

    static final net.minecraft.world.level.block.state.properties.BooleanProperty LIT =
            net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
    static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING =
            net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

    /** The middle block of the bottom row: it carries the animated model (GeckoLib) and whether the Grinder runs. */
    public static class Machine extends net.minecraft.world.level.block.BaseEntityBlock {
        Machine(Properties props) {
            super(props);
            registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(LIT, false));
        }

        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, LIT);
        }

        @Override
        @SuppressWarnings("deprecation")
        public net.minecraft.world.level.block.RenderShape getRenderShape(BlockState st) {
            return net.minecraft.world.level.block.RenderShape.ENTITYBLOCK_ANIMATED;
        }

        @Override
        public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
            return new Tile(pos, st);
        }

        @Override
        @SuppressWarnings("deprecation")
        public net.minecraft.world.InteractionResult use(BlockState st, net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.world.entity.player.Player player,
                                                         net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
            return press(level, pos, player);
        }
    }

    /** The rest of its three by three by three: invisible and solid, so the model has something to bump into. */
    public static class Part extends Block {
        /** 0: nothing to draw (the front row too while the Grinder is cold); 1 to 3: a piece of the trough's lava along the front row, left to right. */
        static final net.minecraft.world.level.block.state.properties.IntegerProperty TROUGH =
                net.minecraft.world.level.block.state.properties.IntegerProperty.create("trough", 0, 3);

        Part(Properties props) {
            super(props);
            registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(TROUGH, 0));
        }

        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, TROUGH);
        }

        @Override
        @SuppressWarnings("deprecation")
        public net.minecraft.world.level.block.RenderShape getRenderShape(BlockState st) {
            return st.getValue(TROUGH) > 0 ? net.minecraft.world.level.block.RenderShape.MODEL : net.minecraft.world.level.block.RenderShape.INVISIBLE;
        }

        @Override
        @SuppressWarnings("deprecation")
        public float getShadeBrightness(BlockState st, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
            return 1.0F;
        }

        @Override
        public boolean propagatesSkylightDown(BlockState st, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
            return true;
        }

        @Override
        @SuppressWarnings("deprecation")
        public net.minecraft.world.InteractionResult use(BlockState st, net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.world.entity.player.Player player,
                                                         net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
            return press(level, pos, player);
        }
    }

    /** Touch the class so its block entity type is registered (with ZoneGate's). */
    static void init() {}

    static final net.minecraftforge.registries.RegistryObject<net.minecraft.world.level.block.entity.BlockEntityType<Tile>> TILE = ZoneGate.TILES.register("grinder",
            () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(Tile::new, ModContent.GRINDER.get()).build(null));

    private static final software.bernie.geckolib.core.animation.RawAnimation COLD = software.bernie.geckolib.core.animation.RawAnimation.begin().thenLoop("animation.grinder.cold");
    private static final software.bernie.geckolib.core.animation.RawAnimation RUNNING = software.bernie.geckolib.core.animation.RawAnimation.begin().thenLoop("animation.grinder.running");
    private static final software.bernie.geckolib.core.animation.RawAnimation GRIND = software.bernie.geckolib.core.animation.RawAnimation.begin().thenPlay("animation.grinder.grind");

    /** The Grinder's animated model: still and dark while cold; shafts turning, ram thumping and lamp lit while it runs. */
    public static class Tile extends net.minecraft.world.level.block.entity.BlockEntity implements software.bernie.geckolib.animatable.GeoBlockEntity {
        private final software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache cache = software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);

        Tile(BlockPos pos, BlockState st) {
            super(TILE.get(), pos, st);
        }

        @Override
        public void registerControllers(software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar controllers) {
            controllers.add(new software.bernie.geckolib.core.animation.AnimationController<>(this, "grinder", 5,
                    state -> state.setAndContinue(getBlockState().getValue(LIT) ? RUNNING : COLD))
                    .triggerableAnim("grind", GRIND));
        }

        @Override
        public software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
            return cache;
        }

        @Override
        public net.minecraft.world.phys.AABB getRenderBoundingBox() {
            return new net.minecraft.world.phys.AABB(worldPosition).inflate(2, 0, 2).expandTowards(0, 4, 0);
        }
    }

    private static net.minecraft.world.InteractionResult press(net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.world.entity.player.Player player) {
        if (!level.isClientSide && player instanceof ServerPlayer sp && Hold.press(sp, pos)) {
            use(sp, pos);
            Hold.after(sp);
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }

    // ------------------------------------------------------------------ the build

    /**
     * Puts the Grinder up round at (the middle of its three by three, at floor level), its front facing f: the model
     * block in the middle of the bottom row and invisible parts filling the rest of the three by three by three.
     */
    static void build(ServerLevel level, GameState gs, BlockPos at, net.minecraft.core.Direction f, String place) {
        net.minecraft.core.Direction right = f.getClockWise();
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = 0; y <= 2; y++) {
            BlockPos q = at.offset(x, y, z);
            int out = x * f.getStepX() + z * f.getStepZ(), side = x * right.getStepX() + z * right.getStepZ();
            BlockState part = ModContent.GRINDER_PART.get().defaultBlockState().setValue(FACING, f)
                    .setValue(Part.TROUGH, y == 0 && out == 1 && lit(gs) ? side + 2 : 0);   // the front row holds the trough's lava while it runs
            level.setBlock(q, x == 0 && y == 0 && z == 0 ? ModContent.GRINDER.get().defaultBlockState().setValue(FACING, f).setValue(LIT, lit(gs)) : part, 3);
        }
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {                     // stacks and frame stand above: keep it clear
            for (int y = 3; y <= 4; y++) if (!level.getBlockState(at.offset(x, y, z)).isAir()) level.setBlock(at.offset(x, y, z), Blocks.AIR.defaultBlockState(), 3);
            if (level.getBlockState(at.offset(x, -1, z)).isAir()) level.setBlock(at.offset(x, -1, z), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), 3);
        }
        Areas.addRun(level.getServer(), place + " grinder", at.offset(-1, 0, -1), at.offset(1, 4, 1));
        gs.grinders.add(at.asLong());
        gs.setDirty();
        Nightblock.LOG.info("Nightblock: the Grinder built at {} in {}, facing {}", at.toShortString(), place, f);
    }

    /** The Grinder whose three by three by three holds pos, or null. */
    @Nullable
    static BlockPos machineOf(GameState gs, BlockPos pos) {
        for (long l : gs.grinders) {
            BlockPos m = BlockPos.of(l);
            if (Math.abs(pos.getX() - m.getX()) <= 1 && Math.abs(pos.getZ() - m.getZ()) <= 1 && pos.getY() >= m.getY() && pos.getY() <= m.getY() + 2) return m;
        }
        return null;
    }

    /** Once a second: each Grinder follows whether it runs; a running one smokes from its stacks and spits from its lava. */
    static void tick(ServerLevel level, GameState gs) {
        if (gs.grinders.isEmpty() || level.getGameTime() % 20 != 0) return;
        boolean on = lit(gs);
        for (long l : gs.grinders) {
            BlockPos m = BlockPos.of(l);
            if (!level.isLoaded(m)) continue;
            BlockState st = level.getBlockState(m);
            if (!(st.getBlock() instanceof Machine)) continue;
            if (st.getValue(LIT) != on) level.setBlock(m, st.setValue(LIT, on), 3);
            net.minecraft.core.Direction f = st.getValue(FACING), right = f.getClockWise();
            for (int side = -1; side <= 1; side++) {                                     // lava while it runs; cold, the model's own slag shows
                BlockPos q = m.relative(f).relative(right, side);
                BlockState part = level.getBlockState(q);
                int lava = on ? side + 2 : 0;
                if (part.getBlock() instanceof Part && part.getValue(Part.TROUGH) != lava) level.setBlock(q, part.setValue(Part.TROUGH, lava), 3);
            }
            if (!on) continue;
            net.minecraft.world.phys.Vec3 c = net.minecraft.world.phys.Vec3.atBottomCenterOf(m);
            for (int side : new int[]{-1, 1}) {
                net.minecraft.world.phys.Vec3 top = c.add(right.getStepX() * side * 1.06 - f.getStepX() * 1.19, 3.85, right.getStepZ() * side * 1.06 - f.getStepZ() * 1.19);
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, top.x, top.y, top.z, 1, 0.05, 0.05, 0.05, 0.01);
            }
            if (level.random.nextInt(2) == 0) {
                net.minecraft.world.phys.Vec3 lava = c.add(f.getStepX() * 1.2 + right.getStepX() * (level.random.nextDouble() - 0.5) * 2, 0.5,
                        f.getStepZ() * 1.2 + right.getStepZ() * (level.random.nextDouble() - 0.5) * 2);
                level.sendParticles(ParticleTypes.LAVA, lava.x, lava.y, lava.z, 1, 0.05, 0, 0.05, 0);
            }
        }
    }

    /** When it takes a stack: the model shudders and its cutters spin (GeckoLib's triggered animation). */
    private static void shudder(ServerLevel level, BlockPos clicked) {
        BlockPos m = machineOf(GameState.get(level.getServer()), clicked);
        if (m != null && level.getBlockEntity(m) instanceof Tile t) t.triggerAnim("grinder", "grind");
    }

    // ------------------------------------------------------------------ using it

    /** Half-blocks a player has put in that have not yet made a whole Gravecrete. */
    static final String OWED = "nb_grinder_owed";

    static boolean lit(GameState gs) {
        return gs.grinderDay == gs.round && !gs.roundActive;
    }

    /** What one block of this stack is worth, in half-blocks: 2 a solid block, 1 a slab or loose ground, 0 refused, -1 wood. */
    static int worth(ItemStack st) {
        if (!(st.getItem() instanceof BlockItem bi)) return 0;
        Block b = bi.getBlock();
        if (b == ModContent.GRAVECRETE.get() || b instanceof BaseEntityBlock) return 0;
        BlockState s = b.defaultBlockState();
        if (s.is(BlockTags.LOGS) || s.is(BlockTags.PLANKS) || s.is(BlockTags.WOODEN_SLABS) || s.is(BlockTags.WOODEN_STAIRS)
                || s.is(BlockTags.WOODEN_FENCES) || s.is(BlockTags.MINEABLE_WITH_AXE)) return -1;
        var id = ForgeRegistries.BLOCKS.getKey(b);
        if (id != null && id.getNamespace().equals(Nightblock.MODID) && !id.getPath().startsWith("coffinwood")) return 0;   // the mod's own machines and props
        if (b instanceof SlabBlock || s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || b == net.minecraft.world.level.block.Blocks.GRAVEL) return 1;
        if (!s.isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) return 0;
        return 2;
    }

    static boolean coal(ItemStack st) {
        return st.is(Items.COAL) || st.is(Items.CHARCOAL) || st.is(Items.COAL_BLOCK);
    }

    /** Coal in this stack, counting a coal block as nine. */
    private static int coalIn(ItemStack st) {
        return st.is(Items.COAL_BLOCK) ? st.getCount() * 9 : st.getCount();
    }

    private static int per() {
        return Math.max(1, NbConfig.settings.grinderBlocks) * 2;
    }

    private static ItemStack gravecrete(int n) {
        return new ItemStack(ModContent.GRAVECRETE.get(), n);
    }

    static void use(ServerPlayer p, BlockPos pos) {
        GameState gs = GameState.get(p.server);
        ItemStack held = p.getMainHandItem();
        NbConfig.Settings s = NbConfig.settings;
        if (!lit(gs)) {
            if (gs.roundActive) {
                Machines.refuse(p, "The Grinder's fire is out for the night. Come back by day with coal.");
                return;
            }
            int need = Math.max(1, s.grinderCoal);
            if (!coal(held)) {
                Machines.refuse(p, "The Grinder is cold. Hold " + need + " coal and press F to fire it until nightfall.");
                return;
            }
            if (coalIn(held) < need && !p.isCreative()) {
                Machines.refuse(p, "The Grinder wants " + need + " coal to fire it. You hold " + coalIn(held) + ".");
                return;
            }
            if (!Hold.ready(p, new ItemStack(Items.COAL))) return;
            if (!p.isCreative()) {
                if (held.is(Items.COAL_BLOCK)) {
                    int blocks = (need + 8) / 9;
                    held.shrink(blocks);
                    int back = blocks * 9 - need;
                    if (back > 0) ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Items.COAL, back));
                } else held.shrink(need);
            }
            gs.grinderDay = gs.round;
            gs.setDirty();
            ServerLevel level = p.serverLevel();
            level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 30, 0.4, 0.3, 0.4, 0.02);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 2.2, pos.getZ() + 0.5, 12, 0.2, 0.3, 0.2, 0.02);
            level.playSound(null, pos, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, 0.7F, 0.6F);
            level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0F, 0.5F);
            Game.tell(p, "The Grinder roars into life. It will grind until nightfall.", ChatFormatting.GOLD);
            return;
        }
        int w = worth(held);
        if (held.isEmpty() || coal(held)) {
            Machines.refuse(p, "The Grinder is running. Hold a stack of blocks and press F: every " + per() / 2 + " come back as one Gravecrete.");
            return;
        }
        if (w < 0) {
            Machines.refuse(p, "The Grinder spits the wood back out.");
            p.serverLevel().playSound(null, pos, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 0.8F, 0.6F);
            return;
        }
        if (w == 0) {
            Machines.refuse(p, "The Grinder won't take that.");
            return;
        }
        if (!Hold.ready(p, gravecrete(1))) return;
        int owed = p.getPersistentData().getInt(OWED) + w * held.getCount();
        int out = owed / per();
        owed -= out * per();
        p.getPersistentData().putInt(OWED, owed);
        held.setCount(0);
        if (out > 0) ItemHandlerHelper.giveItemToPlayer(p, gravecrete(out));
        shudder(p.serverLevel(), pos);
        ServerLevel level = p.serverLevel();
        level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 2.2, pos.getZ() + 0.5, 8, 0.2, 0.3, 0.2, 0.02);
        level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0F, 0.7F);
        level.playSound(null, pos, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.0F, 0.6F);
        String left = owed > 0 ? " (" + owed / 2.0 + " of " + per() / 2 + " toward the next)" : "";
        Game.tell(p, out > 0 ? "The Grinder gives you " + out + " Gravecrete." + left.replace(".0 ", " ") : "Ground up, not enough for a Gravecrete yet" + left.replace(".0 ", " ") + ".",
                ChatFormatting.GRAY);
    }

    @Nullable
    static String hint(GameState gs, ServerPlayer p) {
        ItemStack held = p.getMainHandItem();
        int need = Math.max(1, NbConfig.settings.grinderCoal);
        if (!lit(gs)) {
            if (gs.roundActive) return "Grinder: its fire is out for the night";
            return coal(held) ? "Grinder: fire it with " + need + " coal, until nightfall: hold F" : "Grinder: cold. Hold " + need + " coal and press F to fire it";
        }
        int w = worth(held);
        if (held.isEmpty() || coal(held)) return "Grinder: running. Hold blocks and press F: " + per() / 2 + " make one Gravecrete";
        if (w < 0) return "Grinder: it won't take wood";
        if (w == 0) return "Grinder: it won't take that";
        int owed = p.getPersistentData().getInt(OWED) + w * held.getCount();
        return "Grinder: " + held.getCount() + " " + held.getHoverName().getString() + " -> " + owed / per() + " Gravecrete: hold F";
    }

    static void ring(GameState gs, ServerPlayer p) {
        ItemStack held = p.getMainHandItem();
        if (!lit(gs)) {
            if (!gs.roundActive && coal(held)) Hold.look(p, new ItemStack(Items.COAL), 0);
        } else if (worth(held) > 0) Hold.look(p, gravecrete(1), 0);
    }
}
