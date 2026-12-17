package dev.nightblock;

import dev.nightblock.NbConfig.IslandDef;
import dev.nightblock.NbConfig.PerkDef;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Machines: one vending machine per perk, the Amplifier (weapon upgrades) and the wandering Mystery Box.
 * By default they arrive with the sky islands (islands.json "machines"); with machinePlacement "items" they are
 * dropped at the home block instead, for players to place. Machines are two blocks tall: the lower block is the
 * machine, an invisible top block fills the space above so nothing can be built into it.
 */
final class Machines {
    private Machines() {}

    /** Where machines go on an island, relative to its centre (one above the top). The stall is at (0, 0). */
    private static final int[][] SLOTS = {{2, -2}, {2, 2}, {-2, 2}, {0, -2}, {-3, 0}, {-2, -2}, {0, 3}, {3, 0}, {-3, -3}, {3, 3}};
    private static final int[] BOX_SLOT = {2, 0}; // in the open: not under the tree at (-2, -2)

    // ------------------------------------------------------------------ blocks

    private static final VoxelShape TALL_PART = Block.box(1, 0, 1, 15, 16, 15);
    private static final VoxelShape BOX_SHAPE = Block.box(1, 0, 1, 15, 11, 15);

    /**
     * What a machine does, by its kind: a perk id (perk machine), null (the Amplifier), "relic:<upgrade id>" (a star
     * stand, permanent upgrades for shards) or "workshop:<mod>" (a gun workshop, see GunMods).
     */
    public static class MachineBlock extends HorizontalDirectionalBlock {
        final String perk;

        MachineBlock(String perk, Properties props) {
            super(props);
            this.perk = perk;
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            BlockPos up = ctx.getClickedPos().above();
            if (up.getY() >= ctx.getLevel().getMaxBuildHeight() || !ctx.getLevel().getBlockState(up).canBeReplaced(ctx)) return null;
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack stack) {
            level.setBlock(pos.above(), ModContent.MACHINE_TOP.get().defaultBlockState(), 3);
        }

        @Override
        @SuppressWarnings("deprecation")
        public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
            if (!now.is(state.getBlock()) && level.getBlockState(pos.above()).is(ModContent.MACHINE_TOP.get())) {
                level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), 3);
            }
            super.onRemove(state, level, pos, now, moved);
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return TALL_PART;
        }

        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                if (perk == null) amplifier(sp);
                else if (perk.startsWith("relic:")) GunMods.relic(sp, perk.substring(6));
                else if (perk.startsWith("workshop:")) GunMods.workshop(sp, perk.substring(9));
                else perkMachine(sp, perk);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    /** The invisible upper half of a machine: clicks go to the machine below; it goes when the machine goes. */
    public static class TopBlock extends Block {
        TopBlock(Properties props) {
            super(props);
        }

        @Override
        @SuppressWarnings("deprecation")
        public RenderShape getRenderShape(BlockState state) {
            return RenderShape.INVISIBLE;
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return TALL_PART;
        }

        @Override
        @SuppressWarnings("deprecation")
        public BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
            if (dir == Direction.DOWN && !(other.getBlock() instanceof MachineBlock)) return Blocks.AIR.defaultBlockState();
            return state;
        }

        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            BlockState below = level.getBlockState(pos.below());
            if (below.getBlock() instanceof MachineBlock) return below.use(level, player, hand, hit.withPosition(pos.below()));
            return InteractionResult.PASS;
        }

        @Override
        public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
            return level.getBlockState(pos.below()).getBlock().getCloneItemStack(level, pos.below(), level.getBlockState(pos.below()));
        }
    }

    public static class BoxBlock extends HorizontalDirectionalBlock {
        public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

        BoxBlock(Properties props) {
            super(props);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, OPEN);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return BOX_SHAPE;
        }

        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) useBox(sl, sp, pos, state);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    // ------------------------------------------------------------------ menus

    private static void perkMachine(ServerPlayer player, String id) {
        PerkDef def = NbConfig.settings.perks.get(id);
        if (def == null) {
            Game.tell(player, "This machine is switched off. (No perk \"" + id + "\" in settings.json.)", ChatFormatting.GRAY);
            return;
        }
        Gui.open(player, def.name, 3, (page, p) -> {
            GameState gs = GameState.get(p.server);
            GameState.RunPlayer rp = gs.players.get(p.getUUID());
            boolean consumable = id.equals("second_wind");
            boolean owned = rp != null && (consumable ? rp.selfRevives >= 2 : rp.perks.contains(id));
            page.set(4, Gui.icon(Items.EMERALD, Game.emeralds(p) + " emeralds", "Perks last until the run ends."), null);
            page.set(13, Gui.icon(def.icon, def.name, def.desc,
                    consumable && rp != null ? "You have: " + rp.selfRevives : null,
                    owned ? (consumable ? "You can hold two at most." : "You have it.") : "Click to buy: " + def.cost + " emeralds"),
                    pl -> Gui.click(pl, Menus.buyPerk(pl, id)));
        });
    }

    private static void amplifier(ServerPlayer player) {
        Gui.open(player, "Amplifier", 3, (page, p) -> {
            NbConfig.Settings s = NbConfig.settings;
            page.set(4, Gui.icon(Items.EMERALD, Game.emeralds(p) + " emeralds", "Click a weapon to make it stronger.",
                    "+" + (int) Math.round(s.tierDamageBonus * 100) + "% damage per level, and a full refill."), null);
            int slot = 9;
            for (int i = 0; i < p.getInventory().getContainerSize() && slot < 18; i++) {
                ItemStack st = p.getInventory().getItem(i);
                NbConfig.WeaponDef def = Weapons.of(st);
                if (def == null) continue;
                int tier = Weapons.tier(st);
                final int inv = i;
                page.set(slot++, Gui.decorate(st.copy(), def.name, "Upgrade level " + tier,
                        tier >= s.weaponTierCosts.length ? "Fully upgraded." : "Click to upgrade: " + s.weaponTierCosts[tier] + " emeralds"),
                        pl -> {
                            boolean ok = Menus.upgrade(pl, inv);
                            if (ok && pl.level() instanceof ServerLevel sl) {
                                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, pl.getX(), pl.getY() + 1, pl.getZ(), 20, 0.4, 0.5, 0.4, 0.2);
                            } else Gui.click(pl, false);
                        });
            }
            if (slot == 9) page.set(13, Gui.icon(Items.BARRIER, "No weapons", "You are not carrying a weapon."), null);
        });
    }

    /** Are permanent upgrades bought at the star stands (and not in /nb menu)? */
    static boolean relicStands(GameState gs) {
        NbConfig.Settings s = NbConfig.settings;
        if (s.menuUpgrades || !gs.isVoid || !s.skyIslands) return false;
        for (IslandDef d : NbConfig.islands) {
            if (d == null || d.machines == null) continue;
            for (String m : d.machines) if (m != null && m.startsWith("nightblock:relic_")) return true;
        }
        return false;
    }

    /** Can the Arsenal Bench still upgrade? Only when told to, or when no Amplifier can ever arrive. */
    static boolean benchUpgrades(GameState gs) {
        NbConfig.Settings s = NbConfig.settings;
        if (s.benchUpgrades) return true;
        for (IslandDef d : NbConfig.islands) {
            if (d != null && d.machines != null && d.machines.contains("nightblock:amplifier")) return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ arriving with islands

    private static boolean onIslands(GameState gs) {
        return gs.isVoid && NbConfig.settings.skyIslands && !"items".equalsIgnoreCase(NbConfig.settings.machinePlacement);
    }

    /** Builds an island's machines (and the box, if it has nowhere yet). Returns the names of what was built. */
    static List<String> furnish(ServerLevel level, GameState gs, GameState.Island isl, IslandDef d) {
        List<String> names = new ArrayList<>();
        isl.machines = true;
        gs.setDirty();
        if (d.machines == null || d.machines.isEmpty()) return names;
        if (!onIslands(gs)) {
            dropAtHome(level, gs, d.machines);
            return names;
        }
        Direction face = facingTowards(isl.center, gs.origin);
        int slot = 0;
        for (String id : d.machines) {
            Block b = block(id);
            if (b == null) continue;
            while (slot < SLOTS.length) {
                BlockPos at = isl.center.offset(SLOTS[slot][0], 1, SLOTS[slot][1]);
                slot++;
                if (free(level, at, b instanceof MachineBlock ? 2 : 1)) {
                    put(level, at, b, face);
                    names.add(b.getName().getString());
                    break;
                }
            }
        }
        return names;
    }

    /** Machines for a night whose island could not come (not a void world, or islands off, or "items" mode). */
    static void deliverWithoutIsland(ServerLevel level, GameState gs) {
        for (IslandDef d : NbConfig.islands) {
            // Night 0 (the star stands): /nb menu sells those upgrades in worlds without islands.
            if (d != null && d.afterNight > 0 && d.afterNight == gs.round && d.machines != null && !d.machines.isEmpty()) dropAtHome(level, gs, d.machines);
        }
        placeBoxIfNone(level, gs);
    }

    private static void dropAtHome(ServerLevel level, GameState gs, List<String> ids) {
        List<String> names = new ArrayList<>();
        BlockPos o = gs.origin.above();
        for (String id : ids) {
            Block b = block(id);
            if (b == null) continue;
            ItemEntity it = new ItemEntity(level, o.getX() + 0.5, o.getY() + 0.2, o.getZ() + 0.5, new ItemStack(b.asItem()));
            it.setDeltaMovement(0, 0.1, 0);
            it.setUnlimitedLifetime();
            level.addFreshEntity(it);
            names.add(b.getName().getString());
        }
        if (!names.isEmpty()) Game.broadcast(level, "A delivery on the block: " + String.join(", ", names) + ". Place it somewhere safe.", ChatFormatting.AQUA);
    }

    private static Block block(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id == null ? "" : id);
        if (rl == null || !ForgeRegistries.BLOCKS.containsKey(rl)) return null;
        Block b = ForgeRegistries.BLOCKS.getValue(rl);
        return b == Blocks.AIR ? null : b;
    }

    private static boolean free(ServerLevel level, BlockPos at, int height) {
        if (level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty()) return false;
        for (int i = 0; i < height; i++) if (!level.getBlockState(at.above(i)).canBeReplaced()) return false;
        return true;
    }

    static void put(ServerLevel level, BlockPos at, Block b, Direction face) {
        BlockState st = b.defaultBlockState();
        if (st.hasProperty(HorizontalDirectionalBlock.FACING)) st = st.setValue(HorizontalDirectionalBlock.FACING, face);
        level.setBlock(at, st, 3);
        if (b instanceof MachineBlock) level.setBlock(at.above(), ModContent.MACHINE_TOP.get().defaultBlockState(), 3);
        level.sendParticles(ParticleTypes.CLOUD, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 12, 0.4, 0.6, 0.4, 0.02);
    }

    private static Direction facingTowards(BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ();
        if (Math.abs(dx) >= Math.abs(dz)) return dx >= 0 ? Direction.EAST : Direction.WEST;
        return dz >= 0 ? Direction.SOUTH : Direction.NORTH;
    }

    /** Old islands from before 0.10.0 get their machines the first morning after the update. */
    static void catchUp(ServerLevel level, GameState gs) {
        for (GameState.Island isl : gs.islands) {
            IslandDef d = Islands.def(isl.name);
            if (!isl.machines) {
                if (d != null) furnish(level, gs, isl, d);
                else isl.machines = true;
            }
            if (!isl.guns) {
                if (d != null) GunBoards.build(level, gs, isl, d);
                else isl.guns = true;
            }
        }
        if (!gs.islands.isEmpty()) placeBoxIfNone(level, gs); // with islands, the box waits for the first one
    }

    // ------------------------------------------------------------------ the wandering mystery box

    private static boolean boxHere(ServerLevel level, GameState gs) {
        return gs.box != null && level.getBlockState(gs.box).is(ModContent.MYSTERY_BOX.get());
    }

    static void placeBoxIfNone(ServerLevel level, GameState gs) {
        if (!NbConfig.settings.mysteryBox || boxHere(level, gs)) return;
        gs.box = null;
        List<Place> places = places(level, gs);
        if (places.isEmpty()) return;
        Place p = places.get(0);
        put(level, p.pos, ModContent.MYSTERY_BOX.get(), facingTowards(p.pos, gs.origin.equals(p.pos) ? p.pos.north() : gs.origin));
        gs.box = p.pos;
        gs.boxUsed = false;
        gs.setDirty();
        Game.broadcast(level, "A Mystery Box has turned up " + (p.home ? "at home" : "on " + p.where) + ". " + NbConfig.settings.mysteryCrateCost + " emeralds a go.", ChatFormatting.LIGHT_PURPLE);
    }

    /** where: the island's name (unused for home). */
    private record Place(BlockPos pos, String where, boolean home) {}

    /** Every spot the box could stand: one on each arrived island, and one on the home island if anything is built. */
    private static List<Place> places(ServerLevel level, GameState gs) {
        List<Place> l = new ArrayList<>();
        if (gs.isVoid) {
            for (GameState.Island isl : gs.islands) {
                BlockPos at = isl.center.offset(BOX_SLOT[0], 1, BOX_SLOT[1]);
                if ((gs.box != null && gs.box.equals(at)) || free(level, at, 1)) l.add(new Place(at, isl.name, false));
            }
        }
        BlockPos home = homeSpot(level, gs);
        if (home != null) l.add(new Place(home, "", true));
        return l;
    }

    private static BlockPos homeSpot(ServerLevel level, GameState gs) {
        if (gs.box != null && gs.box.distSqr(gs.origin) <= 64) return gs.box;
        // Somewhere built beside the block, not right next to it (that is where everyone mines).
        BlockPos o = gs.origin;
        List<BlockPos> spots = new ArrayList<>();
        for (int dx = -6; dx <= 6; dx++)
            for (int dz = -6; dz <= 6; dz++) {
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) continue;
                for (int dy = -1; dy <= 2; dy++) {
                    BlockPos at = o.offset(dx, dy, dz);
                    if (free(level, at, 2) && level.getFluidState(at).isEmpty()) spots.add(at);
                }
            }
        return spots.isEmpty() ? null : spots.get(Game.RNG.nextInt(spots.size()));
    }

    private static void useBox(ServerLevel level, ServerPlayer p, BlockPos pos, BlockState state) {
        GameState gs = GameState.get(level);
        if (state.getValue(BoxBlock.OPEN)) {
            Game.tell(p, "Wait for the lid to close.", ChatFormatting.GRAY);
            return;
        }
        if (!Menus.mysteryRoll(p, pos, "box")) return;
        level.setBlock(pos, state.setValue(BoxBlock.OPEN, true), 3);
        if (gs.box == null || !gs.box.equals(pos)) gs.box = pos; // a box placed by hand is the box now
        gs.boxUsed = true;
        gs.boxCloseAt = level.getGameTime() + 50;
        gs.setDirty();
    }

    /** Every tick: close the lid after a roll, then the box wanders off. */
    static void tick(ServerLevel level, GameState gs) {
        if (gs.boxCloseAt <= 0 || level.getGameTime() < gs.boxCloseAt) return;
        gs.boxCloseAt = 0;
        gs.setDirty();
        if (boxHere(level, gs)) {
            level.setBlock(gs.box, level.getBlockState(gs.box).setValue(BoxBlock.OPEN, false), 3);
            move(level, gs);
        }
    }

    /** At dusk: a box nobody used all day moves on. */
    static void dusk(ServerLevel level, GameState gs) {
        if (boxHere(level, gs) && !gs.boxUsed && gs.boxCloseAt <= 0) move(level, gs);
        gs.boxUsed = false;
        gs.setDirty();
    }

    private static void move(ServerLevel level, GameState gs) {
        if (!boxHere(level, gs)) return;
        List<Place> places = places(level, gs);
        places.removeIf(p -> p.pos.equals(gs.box) || (p.home && gs.box.distSqr(gs.origin) <= 64));
        if (places.isEmpty()) return; // nowhere else to go: it stays
        Place to = places.get(Game.RNG.nextInt(places.size()));
        BlockPos from = gs.box;
        level.sendParticles(ParticleTypes.PORTAL, from.getX() + 0.5, from.getY() + 0.5, from.getZ() + 0.5, 40, 0.4, 0.4, 0.4, 0.3);
        level.playSound(null, from, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.8F, 1.2F);
        level.setBlock(from, Blocks.AIR.defaultBlockState(), 3);
        put(level, to.pos, ModContent.MYSTERY_BOX.get(), facingTowards(to.pos, to.home ? to.pos.north() : gs.origin));
        level.playSound(null, to.pos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.8F, 0.9F);
        gs.box = to.pos;
        gs.setDirty();
        Game.broadcast(level, "The Mystery Box has moved " + (to.home ? "back home" : "to " + to.where) + ".", ChatFormatting.LIGHT_PURPLE);
    }

    /** A new run: the old run's box goes. */
    static void clear(ServerLevel level, GameState gs) {
        if (boxHere(level, gs)) level.setBlock(gs.box, Blocks.AIR.defaultBlockState(), 3);
        gs.box = null;
        gs.boxUsed = false;
        gs.boxCloseAt = 0;
    }
}
