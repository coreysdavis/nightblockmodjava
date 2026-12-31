package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * How a shop place (Shopfronts) shuts (0.184.0). In place of the booth's shutter each does one thing of its own: a door
 * swings to, the gap is bricked up, a dust sheet falls, the lights go out. The keeper runs it (Keepers.Keeper.tick):
 * when its hours change, the place is shut or opened here. Whatever is changed is kept with the keeper as it was
 * (Keeper.kept), and opening puts exactly that back, so a closing needs no opening written for it.
 * <p>
 * Anybody in the way, or in a room whose door shuts, is put out on the step first.
 */
final class Closings {
    private Closings() {}

    /** A block as it was before the place shut. */
    record Kept(BlockPos pos, BlockState was) {}

    /** Twice a second, on the server, for a keeper whose place shuts by itself. */
    static void tick(Keepers.Keeper k, ServerLevel level) {
        Direction front = k.front();
        BlockPos s = k.blockPosition().below(Shopfronts.keeperY(k.look()));
        boolean shut = k.shut() == Shutters.SHUT;
        if (shut) putOut(level, s, front, k);
        if (shut && k.closed && "fletcher_road".equals(k.look())) lane(new Shopfronts.P(level, s, front, Shopfronts.span(k.look())), k);
        if (shut == k.closed) return;
        k.closed = shut;
        Shopfronts.P p = new Shopfronts.P(level, s, front, Shopfronts.span(k.look()));
        if (shut) close(p, k);
        else open(level, k);
        if (k.tickCount > 20) sound(level, p, k, shut);
    }

    private static void open(ServerLevel level, Keepers.Keeper k) {
        for (int i = k.kept.size() - 1; i >= 0; i--) level.setBlock(k.kept.get(i).pos, k.kept.get(i).was, 2 | 16);
        k.kept.clear();
    }

    private static void close(Shopfronts.P p, Keepers.Keeper k) {
        switch (k.look()) {
            // Walk-ins: the door, and what goes with it.
            case "baker" -> {
                door(p, k);
                set(p, k, 0, 0, Bakehouse.OVEN_F, p.get(0, 0, Bakehouse.OVEN_F).setValue(Bakehouse.OPEN, false));
            }
            case "brewer", "collector", "baker_road", "baker_garden", "brewer_garden" -> door(p, k);
            case "fletcher_foundry" -> {
                dark(p, k);
                door(p, k);
            }
            // The front door, and a light in one of the rooms upstairs.
            case "innkeeper" -> {
                door(p, k);
                set(p, k, 2, 8, Bakehouse.DOOR_F, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
            }
            // The bonfire is lit under him, and fenced off.
            case "gardener_road" -> {
                for (int x = -1; x <= 1; x++) for (int f = -1; f <= 1; f++) {
                    BlockState st = p.get(x, 0, f);
                    if (st.getBlock() instanceof CampfireBlock) set(p, k, x, 0, f, st.setValue(BlockStateProperties.LIT, true));
                }
                for (int x = -1; x <= 1; x++) set(p, k, x, 0, 2, Blocks.IRON_BARS.defaultBlockState());
                for (int x = -1; x <= 1; x++) p.join(x, 0, 2);
                fence(p, k, 1, 3, 2);
            }
            // The lamps go out and the barrier comes down across the road.
            case "mason_road" -> {
                dark(p, k);
                pieces(p, k);
                fence(p, k, 0, 1, 2);
            }
            // The lane's lanterns go out one after another, nearest first (lane()).
            case "fletcher_road" -> {
                if (k.tickCount <= 20) dark(p, k);
                else lane(p, k);
            }
            // A blank sheet comes down over him.
            case "painter_road" -> {
                dark(p, k);
                pieces(p, k);
                fence(p, k, 0, 3, 1);
            }
            // The fire dies and the jaws meet.
            case "smith_road" -> {
                dark(p, k);
                pieces(p, k);
                fence(p, k, 0, 2, 3);
            }
            // The wagon's side folds up, and the lights behind the jars go out.
            case "brewer_road" -> {
                dark(p, k);
                for (int x = -2; x <= 2; x++) if (p.get(x, 2, -2).is(Blocks.SHROOMLIGHT)) set(p, k, x, 2, -2, Blocks.BROWN_WOOL.defaultBlockState());
                pieces(p, k);
            }
            // The coach door slams.
            case "collector_road" -> {
                dark(p, k);
                pieces(p, k);
            }
            // The lanterns in the trees go out; the reeds' one lamp; the lantern the Moth can't leave alone.
            case "gardener", "fletcher_garden", "painter_garden" -> dark(p, k);
            // The glass door, and the lamps.
            case "florist_garden" -> {
                dark(p, k);
                door(p, k);
            }
            // The leaves fold in over the rim.
            case "gardener_garden" -> {
                dark(p, k);
                pieces(p, k);
                fence(p, k, 0, 2, 3);
            }
            // The lid goes on; the shell's own door closes.
            case "mason_garden", "smith_garden" -> {
                dark(p, k);
                pieces(p, k);
            }
            // His light goes out, and what is under him shuts its mouth.
            case "collector_garden" -> {
                dark(p, k);
                pieces(p, k);
                fence(p, k, 0, 2, 2);
            }
            // The oven's door comes up; the garden's gate shuts.
            case "baker_foundry" -> {
                dark(p, k);
                pieces(p, k);
                fence(p, k, 0, 2, 2);
            }
            case "gardener_foundry" -> {
                dark(p, k);
                pieces(p, k);
                fence(p, k, 0, 2, 3);
            }
            // The mould shuts on her; the hammer comes down and stays down; the still goes cold; the floodlight goes out, and the shadows with it.
            case "mason_foundry", "smith_foundry", "brewer_foundry", "painter_foundry" -> {
                dark(p, k);
                pieces(p, k);
            }
            // The window's grille, and the front door.
            case "collector_foundry" -> {
                dark(p, k);
                for (int x = -1; x <= 1; x++) for (int y = 1; y <= 2; y++) set(p, k, x, y, 1, Blocks.IRON_BARS.defaultBlockState());
                for (int x = -1; x <= 1; x++) for (int y = 1; y <= 2; y++) p.join(x, y, 1);
                door(p, k);
            }
            // The candles go out; the lilies close and she lies back down; the slab runs across; his cage goes up.
            case "baker_cemetery", "gardener_cemetery", "fletcher_cemetery" -> {
                dark(p, k);
                pieces(p, k);
            }
            case "mason_cemetery" -> {
                dark(p, k);
                pieces(p, k);
                for (int x = 2; x <= 3; x++) for (int y = 0; y <= 1; y++) set(p, k, x, y, 2, Blocks.AIR.defaultBlockState());
                for (int x = -1; x <= 1; x++) for (int y = 0; y <= 2; y++) set(p, k, x, y, 2, Blocks.BARRIER.defaultBlockState());
            }
            // Black curtains at both ends.
            case "painter_cemetery" -> {
                dark(p, k);
                pieces(p, k);
                fence(p, k, 0, 3, 4);
                fence(p, k, 0, 3, -4);
            }
            // The lids close, his last.
            case "smith_cemetery" -> {
                dark(p, k);
                pieces(p, k);
            }
            // Sheets on all four sides.
            case "brewer_cemetery" -> {
                dark(p, k);
                pieces(p, k);
                fence(p, k, 0, 3, 2);
                fence(p, k, 0, 3, -3);
                for (int x : new int[]{-3, 3}) for (int f = -2; f <= 1; f++) for (int y = 0; y <= 3; y++)
                    if (p.get(x, y, f).isAir()) set(p, k, x, y, f, Blocks.BARRIER.defaultBlockState());
            }
            // Boards over his corner of the hole.
            case "collector_cemetery" -> {
                dark(p, k);
                pieces(p, k);
                for (int x = -1; x <= 1; x++) for (int f = -1; f <= 0; f++) if (p.get(x, 1, f).isAir()) set(p, k, x, 1, f, Blocks.BARRIER.defaultBlockState());
            }
            // The veil is drawn.
            case "mourner_cemetery" -> {
                dark(p, k);
                pieces(p, k);
                for (int x = -1; x <= 1; x++) for (int y = 0; y <= 2; y++) if (p.get(x, y, 1).isAir()) set(p, k, x, y, 1, Blocks.BARRIER.defaultBlockState());
            }
            // Down in the Crypt: the ovens go dark; the last bricks go in, but for a slot; the candles on the ribs, and the bow lets go;
            // the jars one after another; every eye at once.
            case "baker_crypt", "mason_crypt", "fletcher_crypt", "brewer_crypt", "collector_crypt" -> {
                dark(p, k);
                pieces(p, k);
            }
            // The roots close across the arch.
            case "gardener_crypt" -> {
                dark(p, k);
                pieces(p, k);
                fence(p, k, 0, 4, 2);
            }
            // The doors of her shrine. Her candles are left burning.
            case "painter_crypt" -> pieces(p, k);
            // The lid comes down on him.
            case "tinker_foundry" -> {
                dark(p, k);
                pieces(p, k);
                for (int x = -2; x <= 2; x++) for (int f = -2; f <= 1; f++) if (p.get(x, 1, f).isAir()) set(p, k, x, 1, f, Blocks.BARRIER.defaultBlockState());
            }
            // The upper doors drop, one after another, and his last; the ox kneels down over the Drover; the cask's end comes round.
            case "coachman", "drover", "landlord", "sexton_cemetery", "digger_cemetery", "chaplain_cemetery", "vigil_cemetery", "family_cemetery",
                    "grower_garden", "ferryman_garden", "topiary_garden", "pumper_garden",
                    "cook_foundry", "cribman_foundry", "foreman_foundry", "tapper_foundry" -> {
                dark(p, k);
                pieces(p, k);
            }
            // The gap is bricked up, but for a slot to look out of.
            case "mason" -> {
                dark(p, k);
                for (int x = -1; x <= 1; x++) for (int y = 0; y <= 2; y++)
                    set(p, k, x, y, 2, (x == 0 && y == 1 ? Blocks.STONE_BRICK_SLAB : Blocks.STONE_BRICKS).defaultBlockState());
                set(p, k, 0, 3, 2, Blocks.STONE_BRICKS.defaultBlockState());
            }
            // The basket is drawn in, and shutters stand along the rail.
            case "fletcher" -> {
                dark(p, k);
                BlockState board = Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.FACING, p.B).setValue(TrapDoorBlock.OPEN, true).setValue(TrapDoorBlock.HALF, Half.BOTTOM);
                for (int x = -2; x <= 2; x++) for (int y = 1; y <= 4; y++)
                    if (!(Math.abs(x) == 2 && y == 1) && !(x == 1 && y == 4)) set(p, k, x, y, 1, board);
            }
            // A dust sheet falls inside the gilt frame.
            case "painter" -> {
                dark(p, k);
                for (int x = -1; x <= 1; x++) for (int y = 0; y <= 3; y++) set(p, k, x, y, 1, Blocks.WHITE_WOOL.defaultBlockState());
            }
            // The hearth is banked and a gate shuts the cave.
            case "smith" -> {
                dark(p, k);
                for (int x = -2; x <= 2; x++) for (int y = 0; y <= 3; y++) if (!(x == 2 && y == 0)) set(p, k, x, y, 1, Blocks.IRON_BARS.defaultBlockState());
                for (int x = -2; x <= 2; x++) for (int y = 0; y <= 3; y++) p.join(x, y, 1);
            }
            // He lies down again (KeeperModel), and the candles are burned down to the skulls they stood on.
            case "smith_crypt" -> {
                for (int[] c : new int[][]{{2, 1}, {-2, -1}, {2, -1}})
                    set(p, k, c[0], 0, c[1], Blocks.SKELETON_SKULL.defaultBlockState()
                            .setValue(net.minecraft.world.level.block.SkullBlock.ROTATION, net.minecraft.world.level.block.state.properties.RotationSegment.convertToSegment(p.B)));
            }
            default -> {}
        }
    }

    private static void set(Shopfronts.P p, Keepers.Keeper k, int x, int y, int f, BlockState st) {
        BlockPos q = p.at(x, y, f);
        BlockState was = p.level.getBlockState(q);
        if (was == st) return;
        k.kept.add(new Kept(q, was));
        p.level.setBlock(q, st, 2 | 16);
    }

    private static void door(Shopfronts.P p, Keepers.Keeper k) {
        for (int y = 0; y <= 1; y++) {
            BlockState st = p.get(0, y, Bakehouse.DOOR_F);
            if (st.getBlock() instanceof Bakehouse.Door) set(p, k, 0, y, Bakehouse.DOOR_F, st.setValue(Bakehouse.OPEN, false));
        }
    }

    /** Whatever moves in the place (Bakehouse.Door) goes to its shut position. */
    private static void pieces(Shopfronts.P p, Keepers.Keeper k) {
        int[] g = p.span;
        for (int x = g[0]; x <= g[1]; x++) for (int f = g[2]; f <= g[3]; f++) for (int y = 0; y <= g[4]; y++) {
            BlockState st = p.get(x, y, f);
            if (st.getBlock() instanceof Bakehouse.Door && !(st.getBlock() instanceof Bakehouse.Still)) set(p, k, x, y, f, st.setValue(Bakehouse.OPEN, false));
        }
    }

    /** Nobody gets past what has shut across the front at f: unseen, and a click on it is a knock. */
    private static void fence(Shopfronts.P p, Keepers.Keeper k, int y0, int y1, int f) {
        for (int x = -2; x <= 2; x++) for (int y = y0; y <= y1; y++) if (p.get(x, y, f).isAir()) set(p, k, x, y, f, Blocks.BARRIER.defaultBlockState());
    }

    /** The Archery Green: the front-most row of lanterns still lit goes out. */
    private static void lane(Shopfronts.P p, Keepers.Keeper k) {
        for (int f = p.span[3]; f >= p.span[2]; f--) {
            int before = k.kept.size();
            dark(p, k, f, f);
            if (k.kept.size() == before) continue;
            BlockPos q = p.at(0, 1, f);
            p.level.playSound(null, q, SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.7F);
            return;
        }
    }

    /** Every light in the place goes out. */
    private static void dark(Shopfronts.P p, Keepers.Keeper k) {
        dark(p, k, p.span[2], p.span[3]);
    }

    private static void dark(Shopfronts.P p, Keepers.Keeper k, int f0, int f1) {
        int[] g = p.span;
        for (int x = g[0]; x <= g[1]; x++) for (int f = f0; f <= f1; f++) for (int y = 0; y <= g[4]; y++) {
            BlockState st = p.get(x, y, f), out = null;
            Block b = st.getBlock();
            if (b == Blocks.LANTERN || b == Blocks.SOUL_LANTERN) out = Lamplighter.LANTERN.get().defaultBlockState().setValue(LanternBlock.HANGING, st.getValue(LanternBlock.HANGING));
            else if (b == Blocks.JACK_O_LANTERN) out = Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, st.getValue(CarvedPumpkinBlock.FACING));
            else if (b == Blocks.LIGHT) out = Blocks.AIR.defaultBlockState();
            else if (b == Blocks.LAVA_CAULDRON) out = Blocks.CAULDRON.defaultBlockState();
            else if ((b instanceof CandleBlock || b instanceof AbstractFurnaceBlock || b instanceof CampfireBlock) && st.getValue(BlockStateProperties.LIT)) out = st.setValue(BlockStateProperties.LIT, false);
            if (out != null) set(p, k, x, y, f, out);
        }
    }

    private static void sound(ServerLevel level, Shopfronts.P p, Keepers.Keeper k, boolean shut) {
        BlockPos q = p.at(0, 1, Shopfronts.walkIn(k.look()) ? Bakehouse.DOOR_F : 1);
        double x = q.getX() + 0.5, y = q.getY(), z = q.getZ() + 0.5;
        if ("collector".equals(k.look())) level.playSound(null, x, y, z, shut ? SoundEvents.IRON_DOOR_CLOSE : SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.2F, 0.5F);
        else if ("baker_garden".equals(k.look())) level.playSound(null, x, y, z, shut ? SoundEvents.FUNGUS_PLACE : SoundEvents.FUNGUS_BREAK, SoundSource.BLOCKS, 1.4F, 0.5F);
        else if ("brewer_garden".equals(k.look())) {
            level.playSound(null, x, y, z, shut ? SoundEvents.HONEY_BLOCK_SLIDE : SoundEvents.HONEYCOMB_WAX_ON, SoundSource.BLOCKS, 1.4F, 0.6F);
            level.playSound(null, x, y, z, SoundEvents.BEEHIVE_ENTER, SoundSource.BLOCKS, 0.8F, 0.8F);
        } else if ("florist_garden".equals(k.look())) {
            level.playSound(null, x, y, z, shut ? SoundEvents.IRON_TRAPDOOR_CLOSE : SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.8F, 1.3F);
            level.playSound(null, x, y, z, SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 0.8F, 0.8F);
        } else if ("gardener_garden".equals(k.look())) level.playSound(null, x, y, z, SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.BLOCKS, 1.5F, shut ? 0.5F : 0.8F);
        else if ("smith_garden".equals(k.look())) level.playSound(null, x, y, z, shut ? SoundEvents.SHULKER_CLOSE : SoundEvents.SHULKER_OPEN, SoundSource.BLOCKS, 1.0F, 0.6F);
        else if ("collector_garden".equals(k.look())) {
            level.playSound(null, x, y, z, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.6F, 0.7F);
            if (shut) level.playSound(null, x, y, z, SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.BLOCKS, 0.9F, 0.6F);
        } else if ("smith_foundry".equals(k.look())) {
            level.playSound(null, x, y, z, shut ? SoundEvents.ANVIL_LAND : SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8F, 0.5F);
        } else if ("brewer_foundry".equals(k.look())) {
            level.playSound(null, x, y, z, shut ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1.0F, 0.6F);
        } else if ("painter_foundry".equals(k.look())) {
            level.playSound(null, x, y, z, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 1.2F, shut ? 0.5F : 0.8F);
        } else if ("baker_cemetery".equals(k.look())) {
            level.playSound(null, x, y, z, shut ? SoundEvents.CANDLE_EXTINGUISH : SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.2F, 0.7F);
        } else if ("gardener_cemetery".equals(k.look())) {
            level.playSound(null, x, y, z, SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.BLOCKS, 1.3F, shut ? 0.5F : 0.8F);
            level.playSound(null, x, y, z, SoundEvents.ROOTED_DIRT_PLACE, SoundSource.BLOCKS, 1.0F, 0.6F);
        } else if ("mason_cemetery".equals(k.look())) {
            level.playSound(null, x, y, z, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.8F, 0.5F);
        } else if ("fletcher_cemetery".equals(k.look())) {
            level.playSound(null, x, y, z, shut ? SoundEvents.CHAIN_PLACE : SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 1.4F, 0.6F);
        } else if ("painter_cemetery".equals(k.look()) || "brewer_cemetery".equals(k.look()) || "mourner_cemetery".equals(k.look())) {
            level.playSound(null, x, y, z, shut ? SoundEvents.WOOL_PLACE : SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 1.6F, 0.6F);
        } else if ("smith_cemetery".equals(k.look()) || "collector_cemetery".equals(k.look())) {
            level.playSound(null, x, y, z, shut ? SoundEvents.WOODEN_TRAPDOOR_CLOSE : SoundEvents.WOODEN_TRAPDOOR_OPEN, SoundSource.BLOCKS, 1.3F, 0.5F);
        } else if ("baker_crypt".equals(k.look())) {
            level.playSound(null, x, y, z, shut ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.7F, 0.5F);
        } else if ("gardener_crypt".equals(k.look())) {
            level.playSound(null, x, y, z, SoundEvents.MANGROVE_ROOTS_PLACE, SoundSource.BLOCKS, 1.5F, shut ? 0.5F : 0.8F);
            level.playSound(null, x, y, z, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 1.0F, 0.5F);
        } else if ("mason_crypt".equals(k.look())) {
            level.playSound(null, x, y, z, shut ? SoundEvents.STONE_PLACE : SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.4F, 0.6F);
            level.playSound(null, x, y, z, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.5F, 0.5F);
        } else if ("fletcher_crypt".equals(k.look())) {
            level.playSound(null, x, y, z, shut ? SoundEvents.CROSSBOW_SHOOT : SoundEvents.CROSSBOW_LOADING_MIDDLE, SoundSource.BLOCKS, 1.3F, 0.5F);
        } else if ("painter_crypt".equals(k.look())) {
            level.playSound(null, x, y, z, shut ? SoundEvents.WOODEN_DOOR_CLOSE : SoundEvents.WOODEN_DOOR_OPEN, SoundSource.BLOCKS, 1.2F, 0.5F);
            level.playSound(null, x, y, z, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 0.4F, 1.2F);
        } else if ("brewer_crypt".equals(k.look())) {
            level.playSound(null, x, y, z, shut ? SoundEvents.CANDLE_EXTINGUISH : SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.2F, 0.5F);
        } else if ("collector_crypt".equals(k.look())) {
            level.playSound(null, x, y, z, shut ? SoundEvents.SKELETON_DEATH : SoundEvents.SKELETON_AMBIENT, SoundSource.BLOCKS, 0.9F, 0.6F);
        } else if ("tinker_foundry".equals(k.look())) {
            level.playSound(null, x, y, z, shut ? SoundEvents.CHEST_CLOSE : SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 1.3F, 0.6F);
        } else if ("baker_foundry".equals(k.look()) || "gardener_foundry".equals(k.look()) || "mason_foundry".equals(k.look())) {
            level.playSound(null, x, y, z, shut ? SoundEvents.IRON_DOOR_CLOSE : SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.3F, "gardener_foundry".equals(k.look()) ? 0.8F : 0.5F);
        } else if (Shopfronts.walkIn(k.look())) {
            level.playSound(null, x, y, z, shut ? SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR : SoundEvents.WOODEN_DOOR_OPEN, SoundSource.BLOCKS, 0.8F, 0.6F);
            if (shut) level.playSound(null, x, y, z, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1.0F, 0.55F);
        } else if ("smith_road".equals(k.look())) {
            level.playSound(null, x, y, z, shut ? SoundEvents.IRON_DOOR_CLOSE : SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1.3F, 0.6F);
            if (shut) level.playSound(null, x, y, z, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.35F, 0.7F);
        } else if ("brewer_road".equals(k.look()) || "collector_road".equals(k.look()) || "mason_road".equals(k.look()) || "mason_garden".equals(k.look())) {
            level.playSound(null, x, y, z, shut ? SoundEvents.WOODEN_TRAPDOOR_CLOSE : SoundEvents.WOODEN_TRAPDOOR_OPEN, SoundSource.BLOCKS, 1.0F, 0.6F);
        } else if ("painter_road".equals(k.look())) {
            level.playSound(null, x, y, z, SoundEvents.PAINTING_PLACE, SoundSource.BLOCKS, 1.2F, shut ? 0.6F : 0.9F);
        } else if ("coachman".equals(k.look())) {                          // the doors make their own noise (Bakehouse.DoorTile.clap)
            level.playSound(null, x, y, z, SoundEvents.HORSE_BREATHE, SoundSource.BLOCKS, 1.0F, 0.6F);
        } else if ("drover".equals(k.look())) {
            level.playSound(null, x, y, z, SoundEvents.COW_AMBIENT, SoundSource.BLOCKS, 1.2F, 0.5F);
        } else if ("landlord".equals(k.look())) {
            level.playSound(null, x, y, z, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 0.7F, 1.6F);                // time, ladies and gentlemen
        } else if ("sexton_cemetery".equals(k.look())) {
            level.playSound(null, x, y, z, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1.0F, 0.5F);
        } else if ("digger_cemetery".equals(k.look())) {
            level.playSound(null, x, y, z, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 1.3F, 0.5F);
        } else if ("chaplain_cemetery".equals(k.look())) {
            level.playSound(null, x, y, z, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.BLOCKS, 1.0F, shut ? 0.5F : 0.7F);
        } else if ("vigil_cemetery".equals(k.look())) {
            level.playSound(null, x, y, z, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 1.2F, 0.5F);
        } else if ("family_cemetery".equals(k.look())) {
            level.playSound(null, x, y, z, SoundEvents.SKELETON_AMBIENT, SoundSource.BLOCKS, 0.8F, 0.6F);
        } else if ("grower_garden".equals(k.look())) {
            level.playSound(null, x, y, z, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 1.0F, 0.7F);
        } else if ("ferryman_garden".equals(k.look())) {
            level.playSound(null, x, y, z, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 1.0F, 0.5F);
        } else if ("topiary_garden".equals(k.look())) {
            level.playSound(null, x, y, z, SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.BLOCKS, 1.2F, 0.6F);
        } else if ("pumper_garden".equals(k.look())) {
            level.playSound(null, x, y, z, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1.0F, 0.6F);
        } else if ("cook_foundry".equals(k.look())) {
            level.playSound(null, x, y, z, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.7F, 1.5F);
        } else if ("cribman_foundry".equals(k.look())) {
            level.playSound(null, x, y, z, shut ? SoundEvents.CHEST_CLOSE : SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 1.0F, 0.6F);
        } else if ("foreman_foundry".equals(k.look())) {
            level.playSound(null, x, y, z, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 0.9F, 1.3F);                // stand clear
        } else if ("tapper_foundry".equals(k.look())) {
            level.playSound(null, x, y, z, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1.0F, 0.5F);
        } else if ("gardener_road".equals(k.look())) {
            level.playSound(null, x, y, z, shut ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8F, 0.8F);
        } else if ("gardener".equals(k.look()) || "smith_crypt".equals(k.look()) || "fletcher_garden".equals(k.look()) || "painter_garden".equals(k.look())) {
            level.playSound(null, x, y, z, shut ? SoundEvents.CANDLE_EXTINGUISH : SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, 0.7F);
        }
    }

    // ------------------------------------------------------------------ putting people out

    /** What has to be empty while the place is shut, in the keeper's frame: x from, to, y from, to, f from, to; and the step's f. Null: nothing. */
    private static int[] room(String look) {
        return switch (look) {
            case "baker_road", "innkeeper" -> new int[]{-3, 3, 0, 7, Shopfronts.span(look)[2] + 1, Bakehouse.DOOR_F - 1, Bakehouse.STEP_F};
            case "gardener_road" -> new int[]{-1, 1, 0, 3, 1, 2, 4};
            case "mason_road" -> new int[]{-2, 2, 0, 1, 2, 2, 3};
            case "baker_garden", "brewer_garden" -> new int[]{-3, 3, 0, 7, Shopfronts.span(look)[2] + 1, Bakehouse.DOOR_F - 1, Bakehouse.STEP_F};
            case "florist_garden" -> new int[]{-2, 2, 0, 7, Shopfronts.span(look)[2] + 1, Bakehouse.DOOR_F - 1, Bakehouse.STEP_F};
            case "fletcher_foundry", "collector_foundry" -> new int[]{-3, 3, 0, 7, Shopfronts.span(look)[2] + 1, Bakehouse.DOOR_F - 1, Bakehouse.STEP_F};
            case "baker_foundry" -> new int[]{-2, 2, 0, 2, 1, 2, 3};
            case "gardener_foundry" -> new int[]{-2, 2, 0, 3, -2, 3, 4};
            case "mason_foundry" -> new int[]{-1, 1, 0, 4, -1, 1, 3};
            case "tinker_foundry" -> new int[]{-2, 2, 0, 3, -2, 1, 3};
            case "mason_cemetery" -> new int[]{-1, 1, 0, 2, 2, 2, 3};
            case "painter_cemetery" -> new int[]{-2, 2, 0, 5, -4, 4, 5};
            case "brewer_cemetery" -> new int[]{-3, 3, 0, 3, -3, 2, 3};
            case "collector_cemetery" -> new int[]{-1, 1, 0, 2, -1, 0, 5};
            case "mourner_cemetery" -> new int[]{-1, 1, 0, 2, -1, 1, 2};
            case "gardener_garden" -> new int[]{-2, 2, 0, 2, 1, 3, 4};
            case "gardener_crypt" -> new int[]{-2, 2, 0, 4, 2, 2, 3};
            case "collector_garden" -> new int[]{-2, 2, -1, 2, 1, 2, 3};
            case "painter_road" -> new int[]{-2, 2, 0, 3, 1, 1, 2};
            case "smith_road" -> new int[]{-2, 2, 0, 2, 2, 3, 4};
            case "baker", "brewer", "collector" -> new int[]{-2, 2, 0, 7, Shopfronts.span(look)[2] + 1, Bakehouse.DOOR_F - 1, Bakehouse.STEP_F};
            case "mason" -> new int[]{-1, 1, 0, 3, 1, 2, 3};
            case "fletcher" -> new int[]{-2, 2, 1, 4, -1, 1, 3};
            case "painter" -> new int[]{-1, 1, 0, 3, 0, 1, 3};
            case "smith" -> new int[]{-2, 2, 0, 3, -2, 1, 3};
            default -> null;
        };
    }

    /** Anybody still in there is put out on the step, facing away, with a word from the keeper. */
    private static void putOut(ServerLevel level, BlockPos s, Direction front, Keepers.Keeper k) {
        int[] r = room(k.look());
        if (r == null) return;
        AABB inside = new AABB(Shopfronts.at(s, front, r[0], r[2], r[4])).minmax(new AABB(Shopfronts.at(s, front, r[1], r[3], r[5])));
        BlockPos step = Shopfronts.at(s, front, 0, 0, r[6]), beyond = Shopfronts.at(s, front, 0, -1, r[6] + 1);
        // A nudge on down the path, but only if there is ground past the step to land on.
        double push = level.getBlockState(beyond).getCollisionShape(level, beyond).isEmpty() ? 0 : 0.45;
        for (ServerPlayer p : List.copyOf(level.players())) {
            if (p.isSpectator() || p.isCreative() || !inside.contains(p.position().add(0, 0.05, 0))) continue;
            p.stopRiding();
            p.teleportTo(level, step.getX() + 0.5, step.getY(), step.getZ() + 0.5, front.toYRot(), p.getXRot());
            p.setDeltaMovement(front.getStepX() * push, push > 0 ? 0.25 : 0, front.getStepZ() * push);
            p.resetFallDistance();
            p.hurtMarked = true;
            p.displayClientMessage(Component.literal(k.island + ": ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(Shutters.evicted(k.look())).withStyle(ChatFormatting.WHITE)), true);
            level.playSound(null, step, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.BLOCKS, 0.5F, 0.8F);
        }
    }

    // ------------------------------------------------------------------ keeping it

    static ListTag save(List<Kept> l) {
        ListTag t = new ListTag();
        for (Kept e : l) {
            CompoundTag c = new CompoundTag();
            c.putLong("P", e.pos.asLong());
            c.put("S", NbtUtils.writeBlockState(e.was));
            t.add(c);
        }
        return t;
    }

    static List<Kept> load(ListTag t) {
        List<Kept> l = new ArrayList<>();
        for (int i = 0; i < t.size(); i++) {
            CompoundTag c = t.getCompound(i);
            l.add(new Kept(BlockPos.of(c.getLong("P")), NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), c.getCompound("S"))));
        }
        return l;
    }
}
