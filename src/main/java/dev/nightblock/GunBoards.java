package dev.nightblock;

import dev.nightblock.NbConfig.IslandDef;
import dev.nightblock.NbConfig.WeaponDef;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/**
 * Gun boards: chalkboards on the sky islands, each selling one gun "off the wall" (islands.json "guns").
 * Right-click to buy it; right-click while carrying it to refill its ammo. Floating over it are its name and its price in green; looking at it tells what the gun is like.
 */
final class GunBoards {
    private GunBoards() {}

    static final String LABEL_TAG = "nightblock_board";
    /** Board kinds, matching the models gun_board_<kind> and WeaponDef.board. */
    static final String[] KINDS = {"pistol", "smg", "shotgun", "rifle", "sniper", "heavy", "launcher"};
    /** Round the island's rim, relative to its centre (one above the top). */
    private static final int[][] SLOTS = {{-1, 3}, {1, -3}, {-3, 1}, {3, 1}, {-1, -3}, {1, 3}, {-3, -1}, {3, -1}, {0, 3}, {0, -3}};

    private static final VoxelShape NS = Block.box(0, 0, 6, 16, 16, 10);
    private static final VoxelShape EW = Block.box(6, 0, 0, 10, 16, 16);
    /** Flat on a wall: against the side behind the board's face (by the way it faces). */
    private static final VoxelShape[] FLAT = {
            Block.box(0, 3, 13, 16, 16, 16),    // see flat()
            Block.box(0, 3, 0, 16, 16, 3),
            Block.box(13, 3, 0, 16, 16, 16),
            Block.box(0, 3, 0, 3, 16, 16)};
    private static final VoxelShape POSTS_NS = net.minecraft.world.phys.shapes.Shapes.or(Block.box(1, 0, 7, 3, 16, 9), Block.box(13, 0, 7, 15, 16, 9));
    private static final VoxelShape POSTS_EW = net.minecraft.world.phys.shapes.Shapes.or(Block.box(7, 0, 1, 9, 16, 3), Block.box(7, 0, 13, 9, 16, 15));

    /** The shape of a board flat on a wall, facing f (its face away from the wall). */
    private static VoxelShape flat(Direction f) {
        return switch (f) {
            case NORTH -> FLAT[0];   // face north, wall to the south: z 13..16
            case SOUTH -> FLAT[1];
            case WEST -> FLAT[2];
            default -> FLAT[3];
        };
    }

    public static class BoardBlock extends HorizontalDirectionalBlock {
        /** Hung flat on the wall behind it (0.51.0), instead of standing on a post. */
        public static final net.minecraft.world.level.block.state.properties.BooleanProperty WALL =
                net.minecraft.world.level.block.state.properties.BooleanProperty.create("wall");
        final String kind;

        BoardBlock(String kind, Properties props) {
            super(props);
            this.kind = kind;
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WALL, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, WALL);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            // Put against the side of a block: flat on it. Otherwise standing, facing whoever put it there.
            Direction side = ctx.getClickedFace();
            if (side.getAxis().isHorizontal()) return defaultBlockState().setValue(FACING, side).setValue(WALL, true);
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            if (state.getValue(WALL)) return flat(state.getValue(FACING));
            return state.getValue(FACING).getAxis() == Direction.Axis.Z ? NS : EW;
        }

        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) useBoard(sl, sp, pos);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    /** The legs a standing board sits on, so its face is at eye height (0.51.0). Using it uses the board above. */
    public static class PostBlock extends HorizontalDirectionalBlock {
        PostBlock(Properties props) {
            super(props);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return state.getValue(FACING).getAxis() == Direction.Axis.Z ? POSTS_NS : POSTS_EW;
        }

        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!(level.getBlockState(pos.above()).getBlock() instanceof BoardBlock)) return InteractionResult.PASS;
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) useBoard(sl, sp, pos.above());
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    // ------------------------------------------------------------------ building

    /** Builds an island's boards. Returns the names of the guns now on sale there. */
    static List<String> build(ServerLevel level, GameState gs, GameState.Island isl, IslandDef d) {
        List<String> names = new ArrayList<>();
        isl.guns = true;
        gs.setDirty();
        if (d.guns == null) return names;
        // Where round the rim each board goes changes from run to run, as well as which guns are on them (IslandPlan).
        List<int[]> slots = new ArrayList<>(java.util.Arrays.asList(SLOTS));
        java.util.Collections.shuffle(slots, new java.util.Random(level.getSeed() * 31 + gs.run * 0x9E3779B97F4A7C15L + isl.center.asLong()));
        int slot = 0;
        // 0.184.0: in a shop you walk into, the first of them hang on the walls inside.
        List<Shopfronts.Wall> inside = Shopfronts.walls(level, isl.stall);
        for (String id : d.guns) {
            WeaponDef def = fit(level, gs, weapon(id), isl.center);
            if (def == null || !Weapons.available(def)) continue;
            boolean hung = false;
            while (!hung && !inside.isEmpty()) {
                Shopfronts.Wall w = inside.remove(0);
                hung = hang(level, gs, w.at(), w.dir(), def);
            }
            if (hung) {
                names.add(def.name);
                continue;
            }
            Block b = board(def);
            while (slot < slots.size()) {
                BlockPos at = isl.center.offset(new BlockPos(slots.get(slot)[0], 1, slots.get(slot)[1]).rotate(isl.turn));
                slot++;
                if (isl.arena != null && Machines.inLane(isl.arena, slots.get(slot - 1)[0], slots.get(slot - 1)[1])) continue;
                BlockPos face = at.above();
                Direction dir = towards(at, isl.center);
                if (!level.getBlockState(face).canBeReplaced() || Areas.isProtected(level, face)) continue;   // 0.182.0: not inside a shop's place
                BlockState wall = level.getBlockState(face.relative(dir.getOpposite()));
                if (wall.isFaceSturdy(level, face.relative(dir.getOpposite()), dir) && !(wall.getBlock() instanceof BoardBlock)) {
                    // A wall behind it at eye height: hung flat on that.
                    level.setBlock(face, b.defaultBlockState().setValue(BoardBlock.FACING, dir).setValue(BoardBlock.WALL, true), 3);
                } else if (!level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty() && level.getBlockState(at).canBeReplaced()) {
                    level.setBlock(at, ModContent.GUN_BOARD_POST.get().defaultBlockState().setValue(PostBlock.FACING, dir), 3);
                    level.setBlock(face, b.defaultBlockState().setValue(BoardBlock.FACING, dir), 3);
                } else {
                    continue;
                }
                level.sendParticles(ParticleTypes.CLOUD, face.getX() + 0.5, face.getY(), face.getZ() + 0.5, 12, 0.4, 0.8, 0.4, 0.02);
                gs.boards.put(face, def.id);
                label(level, face, def);
                if (DebugBot.enabled()) Nightblock.LOG.info("BOARD tier {} at {} blocks: {} at {} {} facing {}", def.tier, (int) Sources.distance(gs, face), def.id, face.toShortString(),
                        level.getBlockState(face).getValue(BoardBlock.WALL) ? "on a wall" : "on a post", dir);
                names.add(def.name);
                break;
            }
        }
        return names;
    }

    /** One board at a spot a destination's map marks (0.69.0): on the wall behind it if there is one, else on a post. */
    static boolean hang(ServerLevel level, GameState gs, BlockPos at, Direction dir, WeaponDef def) {
        Block b = board(def);
        BlockPos face = at.above();
        if (!level.getBlockState(face).canBeReplaced()) return false;
        BlockState wall = level.getBlockState(face.relative(dir.getOpposite()));
        if (wall.isFaceSturdy(level, face.relative(dir.getOpposite()), dir) && !(wall.getBlock() instanceof BoardBlock)) {
            level.setBlock(face, b.defaultBlockState().setValue(BoardBlock.FACING, dir).setValue(BoardBlock.WALL, true), 3);
        } else if (level.getBlockState(at).canBeReplaced()) {
            level.setBlock(at, ModContent.GUN_BOARD_POST.get().defaultBlockState().setValue(PostBlock.FACING, dir), 3);
            level.setBlock(face, b.defaultBlockState().setValue(BoardBlock.FACING, dir), 3);
        } else return false;
        gs.boards.put(face, def.id);
        label(level, face, def);
        gs.setDirty();
        return true;
    }

    /** The best tier of gun a board that far from the block may have (gunBoardFrom). */
    static int best(double distance) {
        double[] from = NbConfig.settings.gunBoardFrom;
        int t = 1;
        for (int i = 0; from != null && i < from.length; i++) if (from[i] <= distance) t = i + 1;
        return t;
    }

    /**
     * 0.178.0: the further out, the better the guns, as with source blocks. A gun too good for a board so near the block,
     * or more than one tier under what may hang so far out, makes way for one that fits and hangs nowhere yet.
     * The pistol everyone starts with hangs anywhere: its board is where its ammo is.
     */
    static WeaponDef fit(ServerLevel level, GameState gs, WeaponDef def, BlockPos at) {
        double[] from = NbConfig.settings.gunBoardFrom;
        if (def == null || from == null || from.length == 0 || def.id.equals(NbConfig.settings.starterWeapon)) return def;
        int top = best(Sources.distance(gs, at)), low = Math.max(1, top - 1);
        if (def.tier <= top && def.tier >= low) return def;
        List<WeaponDef> right = new ArrayList<>(), under = new ArrayList<>();
        for (String id : Islands.plan(level, gs).gunsByPrice) {
            WeaponDef w = weapon(id);
            if (w == null || w.tier > top || !Weapons.available(w) || gs.boards.containsValue(id)) continue;
            (w.tier >= low ? right : under).add(w);
        }
        List<WeaponDef> of = !right.isEmpty() ? right : def.tier > top ? under : List.of();
        if (of.isEmpty()) return def.tier > top ? null : def;
        return of.get(new java.util.Random(level.getSeed() * 31 + gs.run * 7919L + at.asLong() + def.id.hashCode()).nextInt(of.size()));
    }

    static WeaponDef weapon(String id) {
        for (WeaponDef w : NbConfig.weapons) if (w != null && w.id.equals(id)) return w;
        return null;
    }

    private static Block board(WeaponDef def) {
        String kind = def.board == null || def.board.isEmpty() ? "rifle" : def.board;
        return switch (kind) {
            case "pistol" -> ModContent.BOARDS.get(0).get();
            case "smg" -> ModContent.BOARDS.get(1).get();
            case "shotgun" -> ModContent.BOARDS.get(2).get();
            case "sniper" -> ModContent.BOARDS.get(4).get();
            case "heavy" -> ModContent.BOARDS.get(5).get();
            case "launcher" -> ModContent.BOARDS.get(6).get();
            default -> ModContent.BOARDS.get(3).get();
        };
    }

    private static Direction towards(BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ();
        if (Math.abs(dx) >= Math.abs(dz)) return dx >= 0 ? Direction.EAST : Direction.WEST;
        return dz >= 0 ? Direction.SOUTH : Direction.NORTH;
    }

    private static final double NAME_UP = 0.85, PRICE_UP = 0.6;

    /** The gun's name, and under it what it costs. What the gun is like is told to whoever looks at the board (hint). */
    private static void label(ServerLevel level, BlockPos at, WeaponDef def) {
        line(level, at, NAME_UP, name(def));
        line(level, at, PRICE_UP, cost(def));
    }

    private static Component name(WeaponDef def) {
        return Component.literal(def.name).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD);
    }

    private static Component cost(WeaponDef def) {
        return Component.literal(String.valueOf(price(def))).withStyle(ChatFormatting.GREEN);
    }

    /** A board hung before 0.179.0, loaded again: its two lines said name and price, and what the gun is. */
    static void relabel(ServerLevel level, net.minecraft.world.entity.Entity e) {
        if (!(e instanceof ArmorStand) || !e.getTags().contains(LABEL_TAG)) return;
        String id = GameState.get(level).boards.get(e.blockPosition());
        WeaponDef def = id == null ? null : weapon(id);
        if (def != null) e.setCustomName(e.getY() - e.getBlockY() > (NAME_UP + PRICE_UP) / 2 ? name(def) : cost(def));
    }

    private static void line(ServerLevel level, BlockPos at, double up, Component text) {
        ArmorStand label = EntityType.ARMOR_STAND.create(level);
        if (label == null) return;
        label.moveTo(at.getX() + 0.5, at.getY() + up, at.getZ() + 0.5);
        label.setInvisible(true);
        label.setNoGravity(true);
        label.setInvulnerable(true);
        label.setCustomName(text);
        label.setCustomNameVisible(true);
        net.minecraft.nbt.CompoundTag t = label.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        t.putBoolean("Marker", true);
        label.load(t);
        label.addTag(LABEL_TAG);
        level.addFreshEntity(label);
    }

    // ------------------------------------------------------------------ buying and refilling

    /** What a board asks for its gun. The starting pistol is in no price list: it costs what /nb menu asks for one. */
    static int price(WeaponDef def) {
        return def.buyCost > 0 ? def.buyCost : Math.max(1, NbConfig.settings.sidearmCost);
    }

    /** The gun in these pockets that a board has ammo for: its own - or, at the starting pistol's, whatever gun this player starts with. */
    private static ItemStack carried(ServerPlayer p, WeaponDef def) {
        String own = def.id.equals(NbConfig.settings.starterWeapon) ? Profiles.get(p).loadout : null;
        ItemStack second = null;
        for (ItemStack st : p.getInventory().items) {
            WeaponDef w = Weapons.of(st);
            if (w == null) continue;
            if (w.id.equals(def.id)) return st;
            if (second == null && w.id.equals(own)) second = st;
        }
        return second;
    }

    /** What holding F at that board gets, for the ring. */
    static void ring(GameState gs, ServerPlayer p, BlockPos pos) {
        String id = gs.boards.get(pos);
        WeaponDef def = id == null ? null : weapon(id);
        if (def == null) return;
        ItemStack carried = carried(p, def);
        if (carried == null) Hold.look(p, Weapons.create(def), price(def));
        else if (!full(carried, Weapons.of(carried))) Hold.look(p, new ItemStack(ModContent.AMMO_CACHE.get()), refillCost(Weapons.of(carried)));
    }

    static int refillCost(WeaponDef def) {
        return NbConfig.settings.ammoRefillCost * Math.max(1, def.tier);
    }

    private static void useBoard(ServerLevel level, ServerPlayer p, BlockPos pos) {
        if (!Hold.press(p, pos)) return;
        try {
            board(level, p, pos);
        } finally {
            Hold.after(p);
        }
    }

    private static void board(ServerLevel level, ServerPlayer p, BlockPos pos) {
        GameState gs = GameState.get(level);
        String id = gs.boards.get(pos);
        WeaponDef def = id == null ? null : weapon(id);
        if (def == null) {
            Game.tell(p, "Nothing is chalked up on this board.", ChatFormatting.GRAY);
            return;
        }
        ItemStack carried = carried(p, def);
        if (carried != null) {
            def = Weapons.of(carried);
            // An Eclipse weapon made from this board's gun is refilled here too, and called by its own name (0.140.0).
            String name = Weapons.displayName(carried);
            if (full(carried, def)) {
                Game.tell(p, "Your " + name + " is already full.", ChatFormatting.GRAY);
                return;
            }
            int cost = refillCost(def);
            if (Game.emeralds(p) >= cost && !Hold.ready(p, new ItemStack(ModContent.AMMO_CACHE.get()))) return;
            if (!Game.pay(p, cost)) {
                Game.tell(p, "Ammo for the " + name + " costs " + cost + " emeralds.", ChatFormatting.RED);
                return;
            }
            Weapons.refill(carried);
            Weapons.name(carried);
            Game.tell(p, name + " refilled.", ChatFormatting.GREEN);
            level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_IRON, SoundSource.BLOCKS, 0.8F, 1.0F);
            return;
        }
        if (Game.emeralds(p) >= price(def) && !Hold.ready(p, Weapons.create(def))) return;
        if (!Game.pay(p, price(def))) {
            Game.tell(p, "The " + def.name + " costs " + price(def) + " emeralds.", ChatFormatting.RED);
            return;
        }
        Weapons.give(p, def);
        Game.tell(p, "You bought the " + def.name + ". Hold F on the board again for ammo (" + refillCost(def) + " emeralds).", ChatFormatting.GREEN);
        level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_CHAIN, SoundSource.BLOCKS, 0.9F, 1.0F);
        level.sendParticles(ParticleTypes.WHITE_ASH, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 25, 0.4, 0.3, 0.4, 0.02);
    }

    /** What using the board would do (the action-bar hint). */
    static String hint(GameState gs, ServerPlayer p, BlockPos pos) {
        String id = gs.boards.get(pos);
        WeaponDef def = id == null ? null : weapon(id);
        if (def == null) return "An empty board";
        ItemStack st = carried(p, def);
        if (st != null) {
            WeaponDef w = Weapons.of(st);
            String name = Weapons.displayName(st);
            return full(st, w) ? "Your " + name + " is full" : "Refill your " + name + ": " + refillCost(w) + " emeralds, hold F";
        }
        // The sign says the name and the price, and the ring that F is held: so here is what the gun is like.
        String about = Weapons.describe(def);
        return about.isEmpty() ? "Buy the " + def.name + ": hold F" : about;
    }

    private static boolean full(ItemStack st, WeaponDef def) {
        if (st.getTag() == null || !st.getTag().contains(def.maxAmmoTag)) return false;
        return st.getTag().getInt(def.ammoTag) >= st.getTag().getInt(def.maxAmmoTag);
    }

    /** Does the bench still sell guns? Only when told to, or when no board can ever arrive. */
    static boolean benchSellsGuns(GameState gs) {
        if (NbConfig.settings.benchSellsGuns || !gs.isVoid || !NbConfig.settings.skyIslands) return true;
        for (IslandDef d : NbConfig.islands) if (d != null && d.guns != null && !d.guns.isEmpty()) return false;
        return true;
    }
}
