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
 * Right-click to buy it; right-click while carrying it to refill its ammo. A floating label says which gun and the price.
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

    public static class BoardBlock extends HorizontalDirectionalBlock {
        final String kind;

        BoardBlock(String kind, Properties props) {
            super(props);
            this.kind = kind;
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
            return state.getValue(FACING).getAxis() == Direction.Axis.Z ? NS : EW;
        }

        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) useBoard(sl, sp, pos);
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
        int slot = 0;
        for (String id : d.guns) {
            WeaponDef def = weapon(id);
            if (def == null || !Weapons.available(def)) continue;
            Block b = board(def);
            while (slot < SLOTS.length) {
                BlockPos at = isl.center.offset(SLOTS[slot][0], 1, SLOTS[slot][1]);
                slot++;
                if (!level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty() && level.getBlockState(at).canBeReplaced()) {
                    Direction face = towards(at, isl.center);
                    Machines.put(level, at, b, face);
                    gs.boards.put(at, def.id);
                    label(level, at, def);
                    names.add(def.name);
                    break;
                }
            }
        }
        return names;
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

    private static void label(ServerLevel level, BlockPos at, WeaponDef def) {
        ArmorStand label = EntityType.ARMOR_STAND.create(level);
        if (label == null) return;
        label.moveTo(at.getX() + 0.5, at.getY() + 0.75, at.getZ() + 0.5);
        label.setInvisible(true);
        label.setNoGravity(true);
        label.setInvulnerable(true);
        label.setCustomName(Component.literal(def.name).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)
                .append(Component.literal("  " + def.buyCost + " emeralds").withStyle(ChatFormatting.GREEN)));
        label.setCustomNameVisible(true);
        net.minecraft.nbt.CompoundTag t = label.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        t.putBoolean("Marker", true);
        label.load(t);
        label.addTag(LABEL_TAG);
        level.addFreshEntity(label);
    }

    // ------------------------------------------------------------------ buying and refilling

    static int refillCost(WeaponDef def) {
        return NbConfig.settings.ammoRefillCost * Math.max(1, def.tier);
    }

    private static void useBoard(ServerLevel level, ServerPlayer p, BlockPos pos) {
        GameState gs = GameState.get(level);
        String id = gs.boards.get(pos);
        WeaponDef def = id == null ? null : weapon(id);
        if (def == null) {
            Game.tell(p, "Nothing is chalked up on this board.", ChatFormatting.GRAY);
            return;
        }
        ItemStack carried = null;
        for (ItemStack st : p.getInventory().items) {
            WeaponDef w = Weapons.of(st);
            if (w != null && w.id.equals(def.id)) {
                carried = st;
                break;
            }
        }
        if (carried != null) {
            if (full(carried, def)) {
                Game.tell(p, "Your " + def.name + " is already full.", ChatFormatting.GRAY);
                return;
            }
            int cost = refillCost(def);
            if (!Game.pay(p, cost)) {
                Game.tell(p, "Ammo for the " + def.name + " costs " + cost + " emeralds.", ChatFormatting.RED);
                return;
            }
            Weapons.refill(carried);
            Game.tell(p, def.name + " refilled.", ChatFormatting.GREEN);
            level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_IRON, SoundSource.BLOCKS, 0.8F, 1.0F);
            return;
        }
        if (!Game.pay(p, def.buyCost)) {
            Game.tell(p, "The " + def.name + " costs " + def.buyCost + " emeralds.", ChatFormatting.RED);
            return;
        }
        Weapons.give(p, def);
        Game.tell(p, "You bought the " + def.name + ". Right-click the board again for ammo (" + refillCost(def) + " emeralds).", ChatFormatting.GREEN);
        level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_CHAIN, SoundSource.BLOCKS, 0.9F, 1.0F);
        level.sendParticles(ParticleTypes.WHITE_ASH, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 25, 0.4, 0.3, 0.4, 0.02);
    }

    /** What using the board would do (the action-bar hint). */
    static String hint(GameState gs, ServerPlayer p, BlockPos pos) {
        String id = gs.boards.get(pos);
        WeaponDef def = id == null ? null : weapon(id);
        if (def == null) return "An empty board";
        for (ItemStack st : p.getInventory().items) {
            WeaponDef w = Weapons.of(st);
            if (w != null && w.id.equals(def.id)) {
                return full(st, def) ? "Your " + def.name + " is full" : "Refill your " + def.name + ": " + refillCost(def) + " emeralds, press O";
            }
        }
        return "Buy the " + def.name + ": " + def.buyCost + " emeralds, press O (or right-click with empty hands)";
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
