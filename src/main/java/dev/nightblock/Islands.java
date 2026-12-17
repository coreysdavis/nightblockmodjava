package dev.nightblock;

import dev.nightblock.NbConfig.IslandDef;
import dev.nightblock.NbConfig.Loot;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Sky islands: after some nights a small island drifts in at a distance, further out each time, with a market stall
 * (things the bench does not sell) and a one-time chest. Reaching it means building out to it.
 * The list is islands.json; which islands this run already has is in GameState.
 */
final class Islands {
    private Islands() {}

    static final String LABEL_TAG = "nightblock_island";
    private static final String[] COMPASS = {"east", "south-east", "south", "south-west", "west", "north-west", "north", "north-east"};

    /** After a night is survived: the next island whose night has come drifts in (one per night at most). */
    static void afterNight(ServerLevel level, GameState gs) {
        if (!NbConfig.settings.skyIslands || !gs.isVoid) {
            Machines.deliverWithoutIsland(level, gs);
            return;
        }
        Machines.catchUp(level, gs);
        // Night-0 islands (Star Isle) are always there, on top of the one island a night.
        for (IslandDef d : NbConfig.islands) {
            if (d != null && d.name != null && d.afterNight <= 0 && !has(gs, d.name)) spawn(level, gs, d);
        }
        for (IslandDef d : NbConfig.islands) {
            if (d == null || d.name == null || d.afterNight <= 0 || d.afterNight > gs.round || has(gs, d.name)) continue;
            spawn(level, gs, d);
            return;
        }
    }

    /** For /nb island: brings in the next island now, whatever the night. */
    static boolean spawnNext(ServerLevel level, GameState gs) {
        for (IslandDef d : NbConfig.islands) {
            if (d == null || d.name == null || has(gs, d.name)) continue;
            spawn(level, gs, d);
            return true;
        }
        return false;
    }

    private static boolean has(GameState gs, String name) {
        for (GameState.Island i : gs.islands) if (i.name.equals(name)) return true;
        return false;
    }

    static IslandDef def(String name) {
        for (IslandDef d : NbConfig.islands) if (d != null && name.equals(d.name)) return d;
        return null;
    }

    private static void spawn(ServerLevel level, GameState gs, IslandDef d) {
        BlockPos o = gs.origin;
        int r = Math.max(2, Math.min(6, d.radius));
        int k = gs.islands.size();
        // Spread around the home island: each island at the golden angle from the one before.
        double angle = Math.toRadians(gs.run * 53 + k * 137.5);
        BlockPos c = null;
        for (int tries = 0; tries < 8 && c == null; tries++) {
            int dist = Math.max(8, d.distance) + tries * 5;
            BlockPos at = new BlockPos(o.getX() + (int) Math.round(Math.cos(angle) * dist), o.getY() + d.height,
                    o.getZ() + (int) Math.round(Math.sin(angle) * dist));
            if (clear(level, at, r)) c = at;
        }
        if (c == null) {
            Nightblock.LOG.warn("Nightblock: no room for sky island {}", d.name);
            return;
        }
        build(level, c, r, d);
        GameState.Island isl = new GameState.Island();
        isl.name = d.name;
        isl.center = c;
        isl.radius = r;
        isl.stall = c.above();
        gs.islands.add(isl);
        gs.setDirty();
        List<String> machines = new ArrayList<>(Machines.furnish(level, gs, isl, d));
        int stands = (int) machines.stream().filter(n -> n.endsWith("Star Stand")).count();
        if (stands > 1) {
            machines.removeIf(n -> n.endsWith("Star Stand"));
            machines.add(0, stands + " star stands");
        }
        List<String> guns = GunBoards.build(level, gs, isl, d);

        int dx = c.getX() - o.getX(), dz = c.getZ() - o.getZ();
        int octant = Math.floorMod((int) Math.round(Math.atan2(dz, dx) / (Math.PI / 4)), 8);
        int dist = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
        Game.broadcast(level, d.name + " has drifted in, " + dist + " blocks to the " + COMPASS[octant] + ". " + d.desc
                + (machines.isEmpty() ? "" : " Machines: " + String.join(", ", machines) + ".")
                + (guns.isEmpty() ? "" : " Guns on the wall: " + String.join(", ", guns) + "."), ChatFormatting.AQUA);
        Machines.placeBoxIfNone(level, gs);
        level.playSound(null, c, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 2.0F, 0.7F);
        level.sendParticles(ParticleTypes.CLOUD, c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, 80, r, 1.5, r, 0.02);
    }

    private static boolean clear(ServerLevel level, BlockPos c, int r) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -r - 2; dx <= r + 2; dx++)
            for (int dz = -r - 2; dz <= r + 2; dz++)
                for (int dy = -r - 1; dy <= 6; dy++) {
                    m.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz);
                    if (!level.getBlockState(m).isAir()) return false;
                }
        return true;
    }

    private static void build(ServerLevel level, BlockPos c, int r, IslandDef d) {
        Block top = block(d.topBlock, Blocks.GRASS_BLOCK), fill = block(d.fillBlock, Blocks.DIRT), core = block(d.coreBlock, Blocks.STONE);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        // An upside-down cone: a round top, narrowing underneath.
        for (int layer = 0; layer <= r; layer++) {
            double rad = r + 0.5 - layer * 1.1;
            if (rad < 0.5) rad = 0.5;
            Block b = layer == 0 ? top : layer == 1 ? fill : core;
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dz * dz > rad * rad) continue;
                    m.set(c.getX() + dx, c.getY() - layer, c.getZ() + dz);
                    level.setBlock(m, b.defaultBlockState(), 2);
                }
        }
        // The stall: the counter, two posts and an awning.
        BlockPos s = c.above();
        if (d.stall) buildStall(level, s, d);
        else level.setBlock(c, Blocks.GLOWSTONE.defaultBlockState(), 2); // a light at the centre instead

        if (d.chestLoot != null && !d.chestLoot.isEmpty()) {
            BlockPos chest = c.offset(0, 1, 2);
            level.setBlock(chest, Blocks.CHEST.defaultBlockState(), 3);
            if (level.getBlockEntity(chest) instanceof ChestBlockEntity cb) {
                int slot = 0;
                for (Loot l : d.chestLoot) {
                    ItemStack st = OneBlock.stack(l);
                    if (!st.isEmpty() && slot < cb.getContainerSize()) cb.setItem(slot++ * 2, st);
                }
            }
        }
        if (d.tree != null && !d.tree.isEmpty()) {
            ResourceLocation id = ResourceLocation.tryParse(d.tree);
            BlockPos at = c.offset(-2, 1, -2); // clear of the stall: a tree needs free space around its trunk
            if (id != null) {
                level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                        .getHolder(ResourceKey.create(Registries.CONFIGURED_FEATURE, id))
                        .ifPresent(h -> {
                            ConfiguredFeature<?, ?> f = h.value();
                            f.place(level, level.getChunkSource().getGenerator(), level.getRandom(), at);
                        });
            }
        }
        // A name over the stall, readable from home.
        ArmorStand label = EntityType.ARMOR_STAND.create(level);
        if (label != null) {
            label.moveTo(s.getX() + 0.5, s.getY() + 2.2, s.getZ() + 0.5);
            label.setInvisible(true);
            label.setNoGravity(true);
            label.setInvulnerable(true);
            label.setCustomName(Component.literal(d.name).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            label.setCustomNameVisible(true);
            net.minecraft.nbt.CompoundTag t = label.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            t.putBoolean("Marker", true);
            label.load(t);
            label.addTag(LABEL_TAG);
            level.addFreshEntity(label);
        }
    }

    private static void buildStall(ServerLevel level, BlockPos s, IslandDef d) {
        level.setBlock(s, ModContent.MARKET_STALL.get().defaultBlockState(), 3);
        Block post = Blocks.OAK_FENCE, awning = block(d.awningBlock, Blocks.RED_WOOL);
        for (int side : new int[]{-1, 1}) {
            level.setBlock(s.offset(side, 0, 0), post.defaultBlockState(), 3);
            level.setBlock(s.offset(side, 1, 0), post.defaultBlockState(), 3);
        }
        for (int dx = -1; dx <= 1; dx++) level.setBlock(s.offset(dx, 2, 0), awning.defaultBlockState(), 3);
        level.setBlock(s.offset(0, 1, 0), Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true), 3);
    }

    private static Block block(String id, Block def) {
        ResourceLocation rl = id == null ? null : ResourceLocation.tryParse(id);
        return rl != null && ForgeRegistries.BLOCKS.containsKey(rl) ? ForgeRegistries.BLOCKS.getValue(rl) : def;
    }

    /** A market stall was used: open its island's shop. */
    static void openStall(ServerPlayer p, BlockPos pos) {
        GameState gs = GameState.get(p.server);
        for (GameState.Island i : gs.islands) {
            if (!i.stall.equals(pos)) continue;
            IslandDef d = def(i.name);
            if (d != null) {
                Menus.islandShop(p, d);
                return;
            }
        }
        Game.tell(p, "Nobody is minding this stall.", ChatFormatting.GRAY);
    }

    /**
     * True when (x, z) is on an island nobody is standing on: wave monsters do not appear there, since they could
     * not reach anyone and the night would never end.
     */
    static boolean idle(GameState gs, int x, int z, List<ServerPlayer> targets) {
        for (GameState.Island i : gs.islands) {
            int dx = x - i.center.getX(), dz = z - i.center.getZ();
            if (dx * dx + dz * dz > (i.radius + 1) * (i.radius + 1)) continue;
            for (ServerPlayer p : targets) {
                double px = p.getX() - (i.center.getX() + 0.5), pz = p.getZ() - (i.center.getZ() + 0.5);
                if (px * px + pz * pz <= (i.radius + 3) * (i.radius + 3)) return false;
            }
            return true;
        }
        return false;
    }
}
