package dev.nightblock;

import dev.nightblock.NbConfig.IslandDef;
import dev.nightblock.NbConfig.PerkDef;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.shapes.Shapes;
import java.util.Map;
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
    /** In an arena the lane through the middle is kept clear, so the usual spots run on further round the rim. */
    private static final int[][] ARENA_SLOTS = {{2, -2}, {2, 2}, {-2, 2}, {-3, 0}, {-2, -2}, {3, 0}, {-3, -3}, {3, 3}, {3, -3}, {-3, 3},
            {4, 2}, {-4, 2}, {4, -2}, {-4, -2}, {2, 4}, {-2, 4}, {2, -4}, {-2, -4}, {4, 0}, {-4, 0}, {0, 4}, {0, -4}};
    private static final int[] BOX_SLOT = {2, 0}; // in the open: not under the tree at (-2, -2)

    // ------------------------------------------------------------------ blocks

    private static final VoxelShape TALL_PART = Block.box(1, 0, 1, 15, 16, 15);

    /**
     * 0.37.0: each machine is solid only where its model is - a short star stand only as high as it is drawn, with the
     * gaps round its statue open to shots - read from the model's boxes and turned with the machine. [half][facing]:
     * half 0 the block itself, 1 the invisible top; facing as Direction.get2DDataValue. Falls back to TALL_PART.
     */
    private static final Map<String, VoxelShape[][]> SHAPES = new java.util.concurrent.ConcurrentHashMap<>();

    static VoxelShape shape(Block block, Direction facing, int half) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(block);
        if (id == null) return TALL_PART;
        VoxelShape[][] s = SHAPES.computeIfAbsent(id.getPath(), Machines::readShapes);
        return s == null ? TALL_PART : s[half][facing.get2DDataValue()];
    }

    private static VoxelShape[][] readShapes(String name) {
        try (java.io.InputStream in = Machines.class.getResourceAsStream("/assets/nightblock/models/block/" + name + ".json")) {
            if (in == null) return null;
            com.google.gson.JsonObject m = com.google.gson.JsonParser.parseReader(
                    new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            if (!m.has("elements")) return null;
            VoxelShape[][] out = new VoxelShape[2][4];
            for (int h = 0; h < 2; h++) for (int f = 0; f < 4; f++) out[h][f] = Shapes.empty();
            for (com.google.gson.JsonElement el : m.getAsJsonArray("elements")) {
                com.google.gson.JsonArray a = el.getAsJsonObject().getAsJsonArray("from"), b = el.getAsJsonObject().getAsJsonArray("to");
                double x0 = Math.min(a.get(0).getAsDouble(), b.get(0).getAsDouble()), x1 = Math.max(a.get(0).getAsDouble(), b.get(0).getAsDouble());
                double y0 = Math.min(a.get(1).getAsDouble(), b.get(1).getAsDouble()), y1 = Math.max(a.get(1).getAsDouble(), b.get(1).getAsDouble());
                double z0 = Math.min(a.get(2).getAsDouble(), b.get(2).getAsDouble()), z1 = Math.max(a.get(2).getAsDouble(), b.get(2).getAsDouble());
                x0 = Mth.clamp(x0, 0, 16); x1 = Mth.clamp(x1, 0, 16); z0 = Mth.clamp(z0, 0, 16); z1 = Mth.clamp(z1, 0, 16);
                if (x1 - x0 < 0.5 || z1 - z0 < 0.5) continue; // flat decals and hairline bits
                for (int h = 0; h < 2; h++) {
                    double lo = Mth.clamp(y0 - 16 * h, 0, 16), hi = Mth.clamp(y1 - 16 * h, 0, 16);
                    if (hi - lo < 0.5) continue;
                    for (int f = 0; f < 4; f++) {
                        // The blockstates turn the model y 0/90/180/270 for north/east/south/west: clockwise from above.
                        int turns = Direction.from2DDataValue(f) == Direction.NORTH ? 0 : Direction.from2DDataValue(f) == Direction.EAST ? 1
                                : Direction.from2DDataValue(f) == Direction.SOUTH ? 2 : 3;
                        double ax = x0, az = z0, bx = x1, bz = z1;
                        for (int t = 0; t < turns; t++) {
                            double nax = 16 - bz, nbx = 16 - az, naz = ax, nbz = bx;
                            ax = nax; bx = nbx; az = naz; bz = nbz;
                        }
                        out[h][f] = Shapes.or(out[h][f], Block.box(ax, lo, az, bx, hi, bz));
                    }
                }
            }
            for (int h = 0; h < 2; h++) for (int f = 0; f < 4; f++) out[h][f] = out[h][f].optimize();
            if (out[0][0].isEmpty()) return null;
            return out;
        } catch (Exception e) {
            Nightblock.LOG.warn("Nightblock: could not read the shape of {}: {}", name, e.toString());
            return null;
        }
    }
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
            if (level instanceof ServerLevel sl) stands(sl, pos, this);
        }

        @Override
        @SuppressWarnings("deprecation")
        public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
            if (!now.is(state.getBlock()) && level instanceof ServerLevel sl && GameState.get(sl).machines.remove(pos) != null) GameState.get(sl).setDirty();
            if (!now.is(state.getBlock()) && level.getBlockState(pos.above()).is(ModContent.MACHINE_TOP.get())) {
                level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), 3);
            }
            super.onRemove(state, level, pos, now, moved);
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return shape(this, state.getValue(FACING), 0);
        }

        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide && player instanceof ServerPlayer sp && Hold.press(sp, pos)) {
                if (perk == null) amplifier(sp);
                else if (perk.startsWith("relic:")) GunMods.relic(sp, perk.substring(6));
                else if (perk.startsWith("workshop:")) GunMods.workshop(sp, perk.substring(9));
                else if (perk.equals("gunsmith:")) Gunsmith.open(sp);
                else if (perk.equals("wonder:")) Wonders.engine(sp, pos);
                else if (perk.equals("hens:")) Grenades.henHouse(sp, pos);
                else if (perk.equals("gear:")) Gear.stand(sp, pos, hit.getLocation());
                else perkMachine(sp, perk, pos);
                Hold.after(sp);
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
            BlockState below = level.getBlockState(pos.below());
            if (below.getBlock() instanceof MachineBlock) return shape(below.getBlock(), below.getValue(MachineBlock.FACING), 1);
            return TALL_PART;
        }

        // Its shape depends on the machine below, so the game never keeps the answers to these three and works them out from
        // the shape, on the lighting thread too. Reading the world there can leave that thread and the server waiting for
        // each other for good. It lets all light through whatever its shape, so they are answered without looking.
        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
            return net.minecraft.world.phys.shapes.Shapes.empty();
        }

        @Override
        public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
            return true;
        }

        @Override
        @SuppressWarnings("deprecation")
        public int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
            return 0;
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
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl && Hold.press(sp, pos)) {
                useBox(sl, sp, pos, state);
                Hold.after(sp);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    // ------------------------------------------------------------------ menus

    /** A perk machine: use it and, if you can pay, you have the perk at once. No menu. */
    private static void perkMachine(ServerPlayer p, String id, BlockPos pos) {
        PerkDef def = NbConfig.settings.perks.get(id);
        if (def == null) {
            Game.tell(p, "This machine is switched off. (No perk \"" + id + "\" in settings.json.)", ChatFormatting.GRAY);
            return;
        }
        GameState gs = GameState.get(p.server);
        GameState.RunPlayer rp = gs.players.get(p.getUUID());
        if (rp == null) {
            refuse(p, "Join the run first.");
            return;
        }
        boolean consumable = id.equals("second_wind");
        if (consumable ? rp.selfRevives >= 2 : rp.perks.contains(id)) {
            refuse(p, consumable ? "You already hold two Second Winds, the most you can." : "You already have " + def.name + ".");
            return;
        }
        if (Game.emeralds(p) < def.cost && !p.isCreative() && !CryptWares.skull(p)) {
            refuse(p, def.name + " costs " + def.cost + " emeralds. You have " + Game.emeralds(p) + ".");
            return;
        }
        if (!Hold.ready(p, Gui.icon(def.icon, def.name))) return;
        if (!Menus.buyPerk(p, id)) {
            refuse(p, def.name + " costs " + def.cost + " emeralds. You have " + Game.emeralds(p) + ".");
            return;
        }
        if (p.level() instanceof ServerLevel sl) {
            // Not at an animated machine: the sparkles would hide its vend.
            if (!(sl.getBlockEntity(pos) instanceof Vending.Tile)) sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 15, 0.4, 0.5, 0.4, 0.1);
            Vending.vended(sl, pos);                                   // 0.183.0: an animated machine plays its vend
        }
    }

    /** The Amplifier: hold a gun and use the machine; it goes up one level at once if you can pay. */
    private static void amplifier(ServerPlayer p) {
        NbConfig.Settings s = NbConfig.settings;
        ItemStack held = p.getMainHandItem();
        NbConfig.WeaponDef def = Weapons.of(held);
        if (def == null && ToolAmp.amplify(p)) return;                        // 0.163.0: a tool or armour in hand
        if (def == null) {
            refuse(p, "Hold the gun (or tool, or armour) you want to amplify and press F (interact) on the Amplifier.");
            return;
        }
        int tier = Weapons.tier(held);
        if (tier >= s.weaponTierCosts.length) {
            refuse(p, "Your " + def.name + " is already at the top level (" + tier + ").");
            return;
        }
        int cost = s.weaponTierCosts[tier];
        if (Game.emeralds(p) < cost && !p.isCreative()) {
            refuse(p, "Amplifying the " + def.name + " costs " + cost + " emeralds. You have " + Game.emeralds(p) + ".");
            return;
        }
        if (!Hold.ready(p, held.copy())) return;
        if (!Menus.upgrade(p, p.getInventory().selected)) {
            refuse(p, "Amplifying the " + def.name + " costs " + cost + " emeralds. You have " + Game.emeralds(p) + ".");
            return;
        }
        Game.tell(p, def.name + " is now level " + (tier + 1) + ": +" + Math.round(s.tierDamageBonus * 100 * (tier + 1)) + "% damage, and full of ammo.",
                ChatFormatting.LIGHT_PURPLE);
        if (p.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 30, 0.4, 0.5, 0.4, 0.2);
            sl.playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8F, 1.4F);
        }
    }

    /** Where a machine comes from, for hints: "on Smithy Crag, which arrives after night 4". */
    static String whereIs(String machine) {
        return Islands.whereIs(machine);
    }

    /** A refusal: a line over the hotbar, with the "no" sound. */
    static void refuse(ServerPlayer p, String why) {
        Game.tell(p, why, ChatFormatting.RED);
        p.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.MASTER, 0.6F, 1.0F);
    }

    // ------------------------------------------------------------------ what you see when you look at a machine

    /**
     * Every few ticks: a player looking at a machine, board, workshop, stand or the box sees in the action bar what
     * using it will do and what it costs (for the gun in their hand where that matters), before paying anything.
     */
    static void hints(ServerLevel level, GameState gs) {
        if (level.getGameTime() % 5 != 0) return;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || p.containerMenu != p.inventoryMenu || Hold.busy(p)) continue;
            if (roll != null && roll.hit != null && roll.hit.isAlive()) {
                // Aiming at the floating gun counts as looking at the box.
                net.minecraft.world.phys.Vec3 eye = p.getEyePosition(), end = eye.add(p.getViewVector(1.0F).scale(p.isCreative() ? 5.0 : 4.5));
                if (roll.hit.getBoundingBox().clip(eye, end).isPresent()) {
                    p.displayClientMessage(net.minecraft.network.chat.Component.literal(boxHint(p)).withStyle(ChatFormatting.YELLOW), true);
                    continue;
                }
            }
            if (!(p.pick(p.isCreative() ? 5.0 : 4.5, 1.0F, false) instanceof BlockHitResult hit)) continue;
            BlockPos pos = hit.getBlockPos();
            BlockState st = level.getBlockState(pos);
            if (st.getBlock() instanceof TopBlock) {
                pos = pos.below();
                st = level.getBlockState(pos);
            }
            if (st.is(ModContent.GEAR_STAND.get())) {
                p.displayClientMessage(Gear.hint(gs, p, pos, hit.getLocation()).copy().withStyle(ChatFormatting.YELLOW), true);
                continue;
            }
            if (st.getBlock() instanceof Grinder.Machine || st.getBlock() instanceof Grinder.Part) {     // 0.180.0
                String g = Grinder.hint(gs, p);
                Grinder.ring(gs, p);
                if (g != null) p.displayClientMessage(net.minecraft.network.chat.Component.literal(g).withStyle(ChatFormatting.YELLOW), true);
                continue;
            }
            if (Press.is(st)) {                                                                        // 0.183.0
                Press.ring(p, pos);
                p.displayClientMessage(net.minecraft.network.chat.Component.literal(Press.hint(p, pos)).withStyle(ChatFormatting.YELLOW), true);
                continue;
            }
            if (KeyForge.is(st)) {                                                                     // 0.187.0
                KeyForge.ring(p, pos);
                p.displayClientMessage(net.minecraft.network.chat.Component.literal(KeyForge.hint(p, pos)).withStyle(ChatFormatting.YELLOW), true);
                continue;
            }
            String door = KeyForge.doorHint(p, pos);
            if (door != null) {
                p.displayClientMessage(net.minecraft.network.chat.Component.literal(door).withStyle(ChatFormatting.YELLOW), true);
                continue;
            }
            String text = hint(level, gs, p, pos, st);
            if (text != null) ring(gs, p, pos, st);
            if (text != null) p.displayClientMessage(net.minecraft.network.chat.Component.literal(text).withStyle(ChatFormatting.YELLOW), true);
        }
    }

    /** 0.178.0: where F has to be held, a picture of what that gets, in a ring (Hold, HoldRing). */
    private static void ring(GameState gs, ServerPlayer p, BlockPos pos, BlockState st) {
        GameState.RunPlayer rp = gs.players.get(p.getUUID());
        if (rp == null || rp.downed) return;
        NbConfig.Settings s = NbConfig.settings;
        ItemStack held = p.getMainHandItem();
        if (st.getBlock() instanceof MachineBlock m) {
            if (m.perk == null) {
                int tier = Weapons.tier(held);
                if (Weapons.of(held) != null) {
                    if (tier < s.weaponTierCosts.length) Hold.look(p, held.copy(), s.weaponTierCosts[tier]);
                } else if (ToolAmp.kind(held) != null && ToolAmp.cost(ToolAmp.level(held)) >= 0 && ToolAmp.level(held) < ToolAmp.TOP) Hold.look(p, held.copy(), ToolAmp.cost(ToolAmp.level(held)));
            } else if (m.perk.equals("wonder:")) {
                if (EclipseBows.undoable(held)) Hold.look(p, EclipseBows.turned(held), 0);
                else if (Wonders.undoable(held)) Hold.look(p, Wonders.plain(held), 0);
            } else if (m.perk.equals("hens:")) Hold.look(p, new ItemStack(Grenades.HEN.get()), Grenades.henCost(rp, pos));
            else if (m.perk.startsWith("relic:") || m.perk.startsWith("workshop:")) GunMods.ring(p, m.perk, held);
            else {
                PerkDef perk = s.perks.get(m.perk);
                if (perk != null && !(m.perk.equals("second_wind") ? rp.selfRevives >= 2 : rp.perks.contains(m.perk)))
                    Hold.look(p, Gui.icon(perk.icon, perk.name), CryptWares.skull(p) ? 0 : perk.cost);
            }
        } else if (st.getBlock() instanceof BoxBlock && !(st.getBlock() instanceof AmmoCache.CacheBlock)) {
            if (roll == null) Hold.look(p, new ItemStack(ModContent.MYSTERY_BOX.get()), s.mysteryCrateCost);
        } else if (st.getBlock() instanceof GunBoards.BoardBlock) GunBoards.ring(gs, p, pos);
        else if (st.getBlock() instanceof GunBoards.PostBlock) GunBoards.ring(gs, p, pos.above());
    }

    /** What you have is said only after a price. */
    private static String board(String hint, String have) {
        return hint.contains(" emeralds") ? hint + have : hint;
    }

    private static String hint(ServerLevel level, GameState gs, ServerPlayer p, BlockPos pos, BlockState st) {
        NbConfig.Settings s = NbConfig.settings;
        ItemStack held = p.getMainHandItem();
        NbConfig.WeaponDef def = Weapons.of(held);
        String have = "  (you have " + Game.emeralds(p) + ")";
        if (st.getBlock() instanceof MachineBlock m) {
            String k = m.perk;
            if (k == null) {
                String tool = def == null ? ToolAmp.hint(p, held) : null;      // 0.163.0: a tool or armour in hand
                if (tool != null) return tool;
                if (def == null) return "Amplifier: hold a gun, tool or armour and press F (interact) to make it stronger";
                int tier = Weapons.tier(held);
                if (tier >= s.weaponTierCosts.length) return def.name + " is at the top level";
                return "Amplifier: " + def.name + " level " + tier + " -> " + (tier + 1) + " for " + s.weaponTierCosts[tier] + " emeralds: hold F" + have;
            }
            if (k.startsWith("workshop:")) return GunMods.hint(k.substring(9), held, def) + (def != null ? have : "");
            if (k.equals("gunsmith:")) return Gunsmith.hint(held) + have;
            if (k.equals("wonder:")) return Wonders.hint(p, held) + (def != null && Wonders.of(held) == null ? have : "");
            if (k.equals("hens:")) return Grenades.henHouseHint(gs, p, pos);
            if (k.startsWith("relic:")) {
                NbConfig.UpgradeDef u = s.metaUpgrades.get(k.substring(6));
                if (u == null) return null;
                int lvl = Profiles.get(p).level(k.substring(6));
                return u.name + " " + lvl + "/" + u.maxLevel + (lvl >= u.maxLevel ? ": fully upgraded"
                        : ": next level " + u.cost(lvl) + " stars  (you have " + Profiles.get(p).shards + ")");
            }
            PerkDef perk = s.perks.get(k);
            if (perk == null) return null;
            GameState.RunPlayer rp = gs.players.get(p.getUUID());
            if (rp != null && (k.equals("second_wind") ? rp.selfRevives >= 2 : rp.perks.contains(k))) {
                return k.equals("second_wind") ? "Second Wind: you hold two, the most you can" : "You have " + perk.name + ": " + perk.desc;
            }
            if (CryptWares.skull(p)) return perk.name + ": " + perk.desc + ", the skull will pay: hold F";
            return perk.name + ": " + perk.desc + ", " + perk.cost + " emeralds: hold F" + have;
        }
        if (st.getBlock() instanceof Gear.Post) return "Zipline: press F to ride. Jump or sneak to let go.";
        if (st.getBlock() instanceof AmmoCache.CacheBlock) return AmmoCache.hint(gs, p, st);
        if (st.getBlock() instanceof BoxBlock) return boxHint(p);
        if (st.getBlock() instanceof Gates.Barricade) return Gates.hint(level, gs, pos, have);
        if (st.getBlock() instanceof GunBoards.BoardBlock) return board(GunBoards.hint(gs, p, pos), have);
        if (st.getBlock() instanceof GunBoards.PostBlock && gs.boards.containsKey(pos.above())) return board(GunBoards.hint(gs, p, pos.above()), have);
        return null;
    }

    /** Are permanent upgrades bought at the star stands (and not in /nb menu)? */
    static boolean relicStands(GameState gs) {
        NbConfig.Settings s = NbConfig.settings;
        if (s.menuUpgrades || !gs.isVoid || !s.skyIslands) return false;
        for (IslandDef d : NbConfig.islands) {
            if (d == null || d.machines == null) continue;
            // 0.98.0: it comes some nights in, so until it is here the menu sells them (or a short run could not spend any).
            for (String m : d.machines) if (m != null && m.startsWith("nightblock:relic_") && gs.islands.stream().anyMatch(i -> i.name.equals(d.name))) return true;   // not while the Coil has it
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
        Direction face = isl.faces != null ? isl.faces : facingTowards(isl.center, gs.origin);
        int[][] slots = isl.arena == null ? SLOTS : ARENA_SLOTS;
        int slot = 0;
        for (String id : d.machines) {
            Block b = block(id);
            if (b == null) continue;
            while (slot < slots.length) {
                BlockPos at = isl.center.offset(new BlockPos(slots[slot][0], 1, slots[slot][1]).rotate(isl.turn));
                slot++;
                // In an arena (0.70.0): round the sides, facing the middle, never in the way from the road to the stall.
                if (isl.arena != null && inLane(isl.arena, slots[slot - 1][0], slots[slot - 1][1])) continue;
                if (free(level, at, b instanceof MachineBlock ? 2 : 1)) {
                    put(level, at, b, isl.arena != null ? facingTowards(at, isl.center) : face);
                    names.add(b.getName().getString());
                    break;
                }
            }
        }
        return names;
    }

    /** Machines for a night whose island could not come (not a void world, or islands off, or "items" mode). */
    static void deliverWithoutIsland(ServerLevel level, GameState gs) {
        // Night-0 islands (the star stands) are left out: /nb menu sells those upgrades in worlds without islands.
        for (IslandDef d : Islands.arriving(level, gs)) {
            if (d.machines != null && !d.machines.isEmpty()) dropAtHome(level, gs, d.machines);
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
        if (!names.isEmpty()) Notices.all(level, Notices.card(block(ids.get(0)) == null ? Items.CHEST : block(ids.get(0)), ChatFormatting.AQUA, "A delivery on the block", String.join(", ", names) + ". Place it somewhere safe.", ""));
    }

    private static Block block(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id == null ? "" : id);
        if (rl == null || !ForgeRegistries.BLOCKS.containsKey(rl)) return null;
        Block b = ForgeRegistries.BLOCKS.getValue(rl);
        return b == Blocks.AIR ? null : b;
    }

    private static boolean free(ServerLevel level, BlockPos at, int height) {
        if (level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty()) return false;
        if (Areas.isProtected(level, at)) return false;   // 0.182.0: not inside a shop's place
        for (int i = 0; i < height; i++) if (!level.getBlockState(at.above(i)).canBeReplaced()) return false;
        return true;
    }

    /** True for a spot (from the island's middle) on the way between the road and an arena's stall. */
    static boolean inLane(Direction front, int dx, int dz) {
        int across = front.getAxis() == Direction.Axis.X ? dz : dx;
        return Math.abs(across) <= 1;
    }

    private static void stands(ServerLevel level, BlockPos at, Block b) {
        GameState gs = GameState.get(level);
        gs.machines.put(at.immutable(), String.valueOf(ForgeRegistries.BLOCKS.getKey(b)));
        gs.setDirty();
    }

    static void put(ServerLevel level, BlockPos at, Block b, Direction face) {
        BlockState st = b.defaultBlockState();
        if (st.hasProperty(HorizontalDirectionalBlock.FACING)) st = st.setValue(HorizontalDirectionalBlock.FACING, face);
        level.setBlock(at, st, 3);
        if (b instanceof MachineBlock) {
            level.setBlock(at.above(), ModContent.MACHINE_TOP.get().defaultBlockState(), 3);
            stands(level, at, b);
        }
        level.sendParticles(ParticleTypes.CLOUD, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 12, 0.4, 0.6, 0.4, 0.02);
    }

    static Direction facingTowards(BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ();
        if (Math.abs(dx) >= Math.abs(dz)) return dx >= 0 ? Direction.EAST : Direction.WEST;
        return dz >= 0 ? Direction.SOUTH : Direction.NORTH;
    }

    /** What a machine is for, in a line, for the map. */
    static String about(String id) {
        return switch (id) {
            case "amplifier" -> "Makes the gun, tool or armour in your hand stronger, level by level.";
            case "gunsmith" -> "Attachments for your guns.";
            case "wonder_engine" -> "Turns the gun in your hand into an Eclipse weapon.";
            case "gear_stand" -> "One thing to wear: a tool for getting about, or gear that works by itself. Change it by day.";
            case "hen_house" -> "Disco Hens: throw one and the monsters go to look. A tenth dearer every time you buy.";
            case "upgrade_stockpile" -> GunMods.desc(GunMods.STOCKPILE);
            case "upgrade_ember" -> GunMods.desc(GunMods.EMBER);
            case "upgrade_tempest" -> GunMods.desc(GunMods.TEMPEST);
            default -> "";
        };
    }

    /** Old islands from before 0.10.0 get their machines the first morning after the update. */
    static void catchUp(ServerLevel level, GameState gs) {
        for (GameState.Island isl : gs.islands) {
            IslandDef d = Islands.dressed(level, gs, isl.name);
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
        if (!NbConfig.settings.mysteryBox || gs.round < NbConfig.settings.boxAfterNight || boxHere(level, gs)) return;
        gs.box = null;
        List<Place> places = places(level, gs);
        if (places.isEmpty()) return;
        Place p = places.get(0);
        put(level, p.pos, ModContent.MYSTERY_BOX.get(), facingTowards(p.pos, gs.origin.equals(p.pos) ? p.pos.north() : gs.origin));
        gs.box = p.pos;
        gs.boxUsed = false;
        gs.setDirty();
        Notices.all(level, Notices.card(ModContent.MYSTERY_BOX.get(), ChatFormatting.LIGHT_PURPLE, "A Mystery Box!", (p.home ? "At home. " : "On " + p.where + ". ") + NbConfig.settings.mysteryCrateCost + " emeralds a go.", "").at(p.pos));
    }

    /** where: the island's name (unused for home). */
    record Place(BlockPos pos, String where, boolean home) {}

    /** Every spot the box could stand: one on each arrived island, and one on the home island if anything is built. */
    private static List<Place> places(ServerLevel level, GameState gs) {
        return places(level, gs, gs.box, BOX_SLOT);
    }

    /** now: where the thing stands at present (null: nowhere); slot: its spot, from an island's middle. */
    static List<Place> places(ServerLevel level, GameState gs, BlockPos now, int[] slot) {
        List<Place> l = new ArrayList<>();
        if (gs.isVoid) {
            for (GameState.Island isl : gs.islands) {
                if (isl.nest == 1 || isl.nest == 2) continue; // not onto a nest that has not been cleared
                BlockPos at = isl.center.offset(slot[0], 1, slot[1]);
                if ((now != null && now.equals(at)) || free(level, at, 1)) l.add(new Place(at, isl.name, false));
            }
        }
        BlockPos home = homeSpot(level, gs, now);
        if (home != null) l.add(new Place(home, "", true));
        return l;
    }

    private static BlockPos homeSpot(ServerLevel level, GameState gs, BlockPos now) {
        if (now != null && now.distSqr(gs.origin) <= 64) return now;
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

    /** A roll in progress or waiting to be taken. Not saved: a restart mid-roll just closes the box. */
    private static final class Roll {
        java.util.UUID player;
        String playerName;
        NbConfig.WeaponDef pick;
        List<NbConfig.WeaponDef> pool;
        ItemEntity shown;
        /** An unseen box round the floating gun (0.109.0): players aim at the gun to take it, not at the box below. */
        net.minecraft.world.entity.Interaction hit;
        long nextChange;
        int changes;
        long readyAt;   // 0 while still scrolling
        long expireAt;
        /** The gun in hand when the box was paid for (0.37.0): it is the one traded away, wherever it is by then. */
        NbConfig.WeaponDef stake;
        int stakeTier;
    }

    private static Roll roll;
    static final String BOX_ITEM = "nightblock_box_item";
    static final String BOX_HIT = "nightblock_box_hit";

    /** Right-click or F on the unseen box round the floating gun counts as using the Mystery Box itself. */
    static void onInteract(net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract e) {
        if (!e.getTarget().getTags().contains(BOX_HIT)) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (e.getHand() != InteractionHand.MAIN_HAND || !(e.getEntity() instanceof ServerPlayer sp) || !(sp.level() instanceof ServerLevel sl)) return;
        GameState gs = GameState.get(sl);
        if (boxHere(sl, gs)) useBox(sl, sp, gs.box, sl.getBlockState(gs.box));
    }

    /** The unseen box over an open Mystery Box: from just above the lid to well above the floating gun. */
    private static net.minecraft.world.entity.Interaction hitBox(ServerLevel level, BlockPos pos) {
        net.minecraft.world.entity.Interaction hit = net.minecraft.world.entity.EntityType.INTERACTION.create(level);
        if (hit == null) return null;
        net.minecraft.nbt.CompoundTag t = hit.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        t.putFloat("width", 0.9F);
        t.putFloat("height", 1.0F);
        t.putBoolean("response", true);
        hit.load(t);
        hit.moveTo(pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 0, 0);
        hit.addTag(BOX_HIT);
        level.addFreshEntity(hit);
        return hit;
    }
    /** Scroll steps before it stops; the gap between steps grows, so it slows down. */
    private static final int STEPS = 22;

    private static void useBox(ServerLevel level, ServerPlayer p, BlockPos pos, BlockState state) {
        GameState gs = GameState.get(level);
        NbConfig.Settings s = NbConfig.settings;
        if (roll != null && state.getValue(BoxBlock.OPEN)) {
            if (roll.readyAt == 0) {
                Game.tell(p, "Wait for it to stop...", ChatFormatting.GRAY);
            } else if (!roll.player.equals(p.getUUID())) {
                Game.tell(p, "That is " + roll.playerName + "'s roll.", ChatFormatting.GRAY);
            } else {
                take(level, gs, p);
            }
            return;
        }
        if (state.getValue(BoxBlock.OPEN)) {
            Game.tell(p, "Wait for the lid to close.", ChatFormatting.GRAY);
            return;
        }
        List<NbConfig.WeaponDef> pool = Menus.mysteryPool();
        NbConfig.WeaponDef pick = Menus.mysteryPick(p);
        if (pick == null) {
            refuse(p, "The box is empty. (No crate weapons are configured.)");
            return;
        }
        if (s.boxHenChance > 0) {
            pool.add(Grenades.BOX_HEN);
            if (Game.RNG.nextDouble() < s.boxHenChance) pick = Grenades.BOX_HEN;
        }
        if (Game.emeralds(p) >= s.mysteryCrateCost && !Hold.ready(p, new ItemStack(ModContent.MYSTERY_BOX.get()))) return;
        if (!Game.pay(p, s.mysteryCrateCost)) {
            refuse(p, "The Mystery Box costs " + s.mysteryCrateCost + " emeralds. You have " + Game.emeralds(p) + ".");
            return;
        }
        level.setBlock(pos, state.setValue(BoxBlock.OPEN, true), 3);
        if (gs.box == null || !gs.box.equals(pos)) gs.box = pos; // a box placed by hand is the box now
        gs.boxUsed = true;
        gs.setDirty();
        Roll r = new Roll();
        r.player = p.getUUID();
        r.playerName = p.getGameProfile().getName();
        r.pick = pick;
        r.pool = pool;
        r.stake = Weapons.of(p.getMainHandItem());
        r.stakeTier = r.stake == null ? 0 : Weapons.tier(p.getMainHandItem());
        r.nextChange = level.getGameTime();
        ItemEntity it = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5, boxItem(pool.get(0)));
        it.setNoGravity(true);
        it.setDeltaMovement(0, 0, 0);
        it.setPickUpDelay(Short.MAX_VALUE);
        it.setUnlimitedLifetime();
        it.setInvulnerable(true);
        it.addTag(BOX_ITEM);
        level.addFreshEntity(it);
        r.shown = it;
        r.hit = hitBox(level, pos);
        roll = r;
        level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.8F, 0.8F);
        Sfx.at(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, "box_open", 1.2F, 1.0F);
    }

    /** The roller takes the weapon: it swaps with the gun in their hand (or goes into their pockets). */
    private static void take(ServerLevel level, GameState gs, ServerPlayer p) {
        Roll r = roll;
        if (r.pick == Grenades.BOX_HEN) {
            // Not a gun, so no gun is traded for them.
            net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(p, Grenades.hens(NbConfig.settings.boxHenCount));
            Game.tell(p, "You took the Disco Hens. Throw one: monsters cannot resist her.", tierColor(r.pick));
            level.playSound(null, gs.box, SoundEvents.CHICKEN_EGG, SoundSource.BLOCKS, 1.0F, 0.8F);
            finish(level, gs);
            return;
        }
        ItemStack got = Weapons.create(r.pick);
        // The gun rolled with is the one traded, so switching to an empty slot (or another gun) before taking does
        // not keep it: it has to be in your pockets, and goes. Rolled with nothing in hand: the new gun is a gift.
        int slot = -1;
        if (r.stake != null) {
            slot = stakeSlot(p, r);
            if (slot < 0) {
                Game.tell(p, "Bring back your " + r.stake.name + " to trade it for the " + r.pick.name + ".", ChatFormatting.GRAY);
                return;
            }
        }
        ItemStack held = slot >= 0 ? p.getInventory().getItem(slot) : ItemStack.EMPTY;
        if (Weapons.of(held) != null && NbConfig.settings.boxKeepsLevel && Weapons.tier(held) > 0) {
            // The Amplifier levels you paid for come with you, so a trade is not a step down.
            got.getOrCreateTag().putInt(Weapons.TAG_TIER, Weapons.tier(held));
            Weapons.name(got);
            Weapons.refill(got);
        }
        if (Weapons.of(held) != null) {
            Gunsmith.moveParts(p, held, got);
            p.getInventory().setItem(slot, got);
            int lvl = Weapons.tier(got);
            Game.tell(p, "You swapped your " + Weapons.of(held).name + " for the " + r.pick.name
                    + (lvl > 0 ? ". It keeps your level " + lvl + "." : "."), tierColor(r.pick));
        } else {
            net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(p, got);
            Game.tell(p, "You took the " + r.pick.name + ".", tierColor(r.pick));
        }
        level.playSound(null, gs.box, SoundEvents.ARMOR_EQUIP_NETHERITE, SoundSource.BLOCKS, 0.9F, 1.0F);
        finish(level, gs);
    }

    /** Where the gun rolled with is now: the hand first, then the rest of the pockets (same gun, the same level or more). */
    private static int stakeSlot(ServerPlayer p, Roll r) {
        var inv = p.getInventory();
        if (matches(inv.getItem(inv.selected), r)) return inv.selected;
        for (int i = 0; i < inv.items.size(); i++) if (matches(inv.items.get(i), r)) return i;
        return -1;
    }

    private static boolean matches(ItemStack st, Roll r) {
        NbConfig.WeaponDef d = Weapons.of(st);
        return d != null && d.id.equals(r.stake.id) && Weapons.tier(st) >= r.stakeTier;
    }

    /** What floats over the box for a roll: the gun, or the hens. */
    private static ItemStack boxItem(NbConfig.WeaponDef d) {
        return d == Grenades.BOX_HEN ? Grenades.hens(NbConfig.settings.boxHenCount) : Weapons.create(d);
    }

    private static ChatFormatting tierColor(NbConfig.WeaponDef d) {
        return d.tier >= 4 ? ChatFormatting.GOLD : d.tier == 3 ? ChatFormatting.LIGHT_PURPLE : d.tier == 2 ? ChatFormatting.AQUA : ChatFormatting.WHITE;
    }

    /** The roll is over: the lid closes and the box may move on. */
    private static void finish(ServerLevel level, GameState gs) {
        if (roll != null && roll.shown != null) roll.shown.discard();
        if (roll != null && roll.hit != null) roll.hit.discard();
        roll = null;
        if (boxHere(level, gs)) {
            level.setBlock(gs.box, level.getBlockState(gs.box).setValue(BoxBlock.OPEN, false), 3);
            level.playSound(null, gs.box, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.8F, 0.8F);
            if (Game.RNG.nextDouble() < NbConfig.settings.boxMoveChance) move(level, gs);
        }
    }

    /** Every tick: scroll the guns above an open box, stop on the result, and take it back if nobody does. */
    static void tick(ServerLevel level, GameState gs) {
        long now = level.getGameTime();
        Roll r = roll;
        if (r == null) {
            if (now % 20 == 0) {
                // After a restart mid-roll: close the lid and clear the floating gun.
                if (boxHere(level, gs) && level.getBlockState(gs.box).getValue(BoxBlock.OPEN)) {
                    level.setBlock(gs.box, level.getBlockState(gs.box).setValue(BoxBlock.OPEN, false), 3);
                }
                if (gs.box != null) {
                    for (ItemEntity it : level.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(gs.box).inflate(2),
                            i -> i.getTags().contains(BOX_ITEM))) it.discard();
                    for (net.minecraft.world.entity.Entity h : level.getEntitiesOfClass(net.minecraft.world.entity.Interaction.class,
                            new net.minecraft.world.phys.AABB(gs.box).inflate(2), i -> i.getTags().contains(BOX_HIT))) h.discard();
                }
            }
            return;
        }
        if (!boxHere(level, gs) || r.shown == null || !r.shown.isAlive()) {
            finish(level, gs);
            return;
        }
        r.shown.setDeltaMovement(0, 0, 0);
        if (r.readyAt == 0 && now >= r.nextChange) {
            r.changes++;
            if (r.changes >= STEPS) {
                r.shown.setItem(boxItem(r.pick));
                r.readyAt = now;
                r.expireAt = now + 20L * NbConfig.settings.boxTakeSeconds;
                level.playSound(null, gs.box, r.pick.tier >= 3 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.9F, 1.0F);
                level.sendParticles(ParticleTypes.ENCHANT, gs.box.getX() + 0.5, gs.box.getY() + 1.2, gs.box.getZ() + 0.5, 30, 0.3, 0.4, 0.3, 0.5);
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(r.player);
                if (p != null) Game.tell(p, "The box stopped on: " + r.pick.name + ". Press F on the box to take it.", tierColor(r.pick));
            } else {
                NbConfig.WeaponDef d = r.pool.get(Game.RNG.nextInt(r.pool.size()));
                r.shown.setItem(boxItem(d));
                r.nextChange = now + 2 + r.changes / 4;
                level.playSound(null, gs.box, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, 0.4F, 1.6F);
            }
        }
        if (r.readyAt > 0 && now >= r.expireAt) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(r.player);
            if (p != null) Game.tell(p, "Too slow: the box kept the " + r.pick.name + ".", ChatFormatting.GRAY);
            finish(level, gs);
        }
    }

    private static String boxHint(ServerPlayer p) {
        NbConfig.Settings s = NbConfig.settings;
        Roll r = roll;
        if (r == null) return "Mystery Box: a random weapon for " + s.mysteryCrateCost + " emeralds, hold F  (you have " + Game.emeralds(p) + ")";
        if (r.readyAt == 0) return "Rolling...";
        if (!r.player.equals(p.getUUID())) return r.playerName + "'s roll: " + r.pick.name;
        NbConfig.WeaponDef held = Weapons.of(p.getMainHandItem());
        return "Take the " + r.pick.name + (held != null && r.pick != Grenades.BOX_HEN ? " (swaps with your " + held.name + "): press F" : ": use the box");
    }

    /** At dusk: a box nobody used all day moves on. */
    static void dusk(ServerLevel level, GameState gs) {
        if (boxHere(level, gs) && !gs.boxUsed && roll == null) move(level, gs);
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
        Notices.all(level, Notices.card(ModContent.MYSTERY_BOX.get(), ChatFormatting.LIGHT_PURPLE, "The Mystery Box moved", to.home ? "Back home." : "To " + to.where + ".", "").at(to.pos));
    }

    /** A new run: the old run's box goes. */
    static void clear(ServerLevel level, GameState gs) {
        if (roll != null && roll.shown != null) roll.shown.discard();
        if (roll != null && roll.hit != null) roll.hit.discard();
        roll = null;
        if (boxHere(level, gs)) level.setBlock(gs.box, Blocks.AIR.defaultBlockState(), 3);
        gs.box = null;
        gs.boxUsed = false;
        gs.boxCloseAt = 0;
        AmmoCache.clear(level, gs);
        gs.machines.clear();
    }
}
