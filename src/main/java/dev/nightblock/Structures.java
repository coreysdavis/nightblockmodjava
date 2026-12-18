package dev.nightblock;

import dev.nightblock.GameState.Structure;
import dev.nightblock.NbConfig.Loot;
import dev.nightblock.NbConfig.StructureDef;
import dev.nightblock.NbConfig.ZoneDef;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A zone's structure: a building that takes a whole cell of the map and hides a vault. The first is the Tollkeep: a
 * ruined curtain wall round a yard, a two-storey tower, and under the tower floor a vault nobody can see from above.
 * Whoever digs into the vault wakes its guardian; when the guardian and its guards are gone, the team has a key.
 *
 * Also here: source blocks (they grow back like the home block, first phase only), one in each structure's yard and
 * one at the entrance of every zone behind a gate, so that building blocks can be had far from home.
 *
 * Places are given as (a, b, h): a towards the entrance, b to its right, h up from the yard floor.
 */
final class Structures {
    private Structures() {}

    static final String TAG = "nightblock_structure";
    private static final String OF = "nightblock_structure_of";
    static final String LABEL_TAG = "nightblock_structure_label";
    /** Half the width of the foundation. */
    static final int HALF = 8;
    private static final Direction[] DIR = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    private static final Block[] WALL = {Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS,
            Blocks.MOSSY_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.COBBLESTONE};
    private static final Block[] VAULT = {Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS,
            Blocks.DEEPSLATE_TILES};

    static StructureDef def(String name) {
        for (ZoneDef z : NbConfig.zones) if (z != null && z.structure != null && name.equals(z.structure.name)) return z.structure;
        return null;
    }

    static Structure byName(GameState gs, String name) {
        for (Structure s : gs.structures) if (s.name.equals(name)) return s;
        return null;
    }

    /** The world position of (a, b, h) in a structure centred on c whose entrance faces that side. */
    static BlockPos at(BlockPos c, int side, int a, int b, int h) {
        int px = side % 2 == 0 ? 1 : 0, pz = 1 - px;
        return c.offset(Grid.DX[side] * a + px * b, h, Grid.DZ[side] * a + pz * b);
    }

    private static BlockPos at(Structure s, int a, int b, int h) {
        return at(s.center, s.side, a, b, h);
    }

    /** True when the space the structure needs is all but empty (a stray block or two of a player's bridge does not count). */
    static boolean clear(ServerLevel level, BlockPos c) {
        int solid = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = -HALF; x <= HALF; x++) for (int z = -HALF; z <= HALF; z++) for (int y = -6; y <= 13; y++) {
            m.set(c.getX() + x, c.getY() + y, c.getZ() + z);
            if (!level.getBlockState(m).isAir() && ++solid > 12) return false;
        }
        return true;
    }

    // ---------------------------------------------------------------- building

    /** Builds it with the middle of its yard floor at c and its entrance facing that side, and records it. */
    static Structure build(ServerLevel level, GameState gs, StructureDef sd, String zone, BlockPos c, int side, Random rng) {
        ZoneDef z = NbConfig.zone(zone);
        Block[] paving = blocks(z == null ? null : z.paving, new Block[]{Blocks.STONE_BRICKS});
        Block[] verge = blocks(z == null ? null : z.verge, new Block[]{Blocks.GRASS_BLOCK});
        Block[] rock = blocks(z == null ? null : z.rock, new Block[]{Blocks.STONE});
        keep(level, c, side, paving, verge, rock, rng);

        chest(level, at(c, side, -1, -2, 1), sd.chestLoot);
        chest(level, at(c, side, -6, 0, -3), sd.vaultLoot);

        Structure s = new Structure();
        s.name = sd.name;
        s.zone = zone;
        s.center = c;
        s.side = side;
        gs.structures.add(s);
        if (sd.sourceBlock && NbConfig.settings.sourceBlocks) source(level, gs, at(c, side, 4, -5, 1));
        label(level, at(c, side, -3, 0, 14), sd.name, ChatFormatting.GOLD, true, LABEL_TAG);
        gs.setDirty();
        level.playSound(null, c, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 3.0F, 0.4F);
        level.sendParticles(ParticleTypes.CLOUD, c.getX() + 0.5, c.getY() + 2, c.getZ() + 0.5, 160, HALF, 2, HALF, 0.02);
        return s;
    }

    static Block[] blocks(List<String> ids, Block[] def) {
        List<Block> out = new ArrayList<>();
        if (ids != null) for (String id : ids) {
            ResourceLocation rl = id == null ? null : ResourceLocation.tryParse(id);
            if (rl != null && ForgeRegistries.BLOCKS.containsKey(rl)) out.add(ForgeRegistries.BLOCKS.getValue(rl));
        }
        return out.isEmpty() ? def : out.toArray(new Block[0]);
    }

    private static Block pick(Block[] from, Random rng) {
        return from[rng.nextInt(from.length)];
    }

    private static void keep(ServerLevel level, BlockPos c, int side, Block[] paving, Block[] verge, Block[] rock, Random rng) {
        // The foundation: deep under the tower and the vault, thinner and ragged towards the rim.
        for (int a = -HALF; a <= HALF; a++) for (int b = -HALF; b <= HALF; b++) {
            boolean rim = Math.abs(a) == HALF || Math.abs(b) == HALF;
            boolean deep = a >= -7 && a <= 2 && Math.abs(b) <= 4;
            boolean tower = a >= -6 && a <= 0 && Math.abs(b) <= 3;
            int depth = deep ? 6 : rim ? 2 + rng.nextInt(2) : 3 + rng.nextInt(3);
            for (int layer = 0; layer < depth; layer++) {
                Block blk = layer == 0 ? (tower ? Blocks.STONE_BRICKS : rng.nextInt(4) == 0 ? pick(verge, rng) : pick(paving, rng))
                        : layer == 1 && !deep && rng.nextInt(3) == 0 ? Blocks.DIRT : pick(rock, rng);
                level.setBlock(at(c, side, a, b, -layer), blk.defaultBlockState(), 2);
            }
            if (!deep && rng.nextInt(10) == 0) level.setBlock(at(c, side, a, b, -depth), Blocks.HANGING_ROOTS.defaultBlockState(), 2);
        }

        // The vault: a lined room under the tower and the yard in front of it. Its ceiling is the floor above.
        for (int a = -7; a <= 2; a++) for (int b = -4; b <= 4; b++) {
            boolean shell = a == -7 || a == 2 || Math.abs(b) == 4;
            level.setBlock(at(c, side, a, b, -4), (shell ? pick(VAULT, rng) : Blocks.DEEPSLATE_TILES).defaultBlockState(), 2);
            for (int h = -3; h <= -1; h++) {
                level.setBlock(at(c, side, a, b, h), shell ? pick(VAULT, rng).defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
            }
        }
        // The way out: a pillar with a ladder, right under the weak spot in the tower floor.
        Direction left = side % 2 == 0 ? Direction.WEST : Direction.NORTH;
        for (int h = -3; h <= -1; h++) {
            level.setBlock(at(c, side, -3, 3, h), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2);
            level.setBlock(at(c, side, -3, 2, h), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, left), 2);
        }
        for (int[] p : new int[][]{{-6, -3}, {-6, 3}, {1, -3}, {1, 3}}) {
            level.setBlock(at(c, side, p[0], p[1], -3), Blocks.SOUL_LANTERN.defaultBlockState(), 2);
        }
        for (int[] p : new int[][]{{-5, -3}, {0, 3}, {1, -1}}) level.setBlock(at(c, side, p[0], p[1], -1), Blocks.COBWEB.defaultBlockState(), 2);
        level.setBlock(at(c, side, -5, 1, -3), Blocks.RAW_GOLD_BLOCK.defaultBlockState(), 2);
        level.setBlock(at(c, side, -6, -1, -3), Blocks.RAW_GOLD_BLOCK.defaultBlockState(), 2);

        // The curtain wall: battlements, a gateway in front, corner posts with lanterns, and stretches that have fallen.
        int breachSide = 1 + rng.nextInt(3), breachAt = -4 + rng.nextInt(9);
        for (int a = -HALF; a <= HALF; a++) for (int b = -HALF; b <= HALF; b++) {
            if (Math.abs(a) != HALF && Math.abs(b) != HALF) continue;
            boolean corner = Math.abs(a) == HALF && Math.abs(b) == HALF;
            boolean gateway = a == HALF && Math.abs(b) <= 1, jamb = a == HALF && Math.abs(b) == 2;
            int wallSide = a == HALF ? 0 : b == HALF ? 1 : a == -HALF ? 2 : 3, along = wallSide % 2 == 0 ? b : a;
            int height = corner ? 5 : jamb ? 4 : 3 + ((a + b) & 1);
            if (!corner && !jamb && !gateway) {
                if (wallSide == breachSide && Math.abs(along - breachAt) <= 1) height = rng.nextInt(2);
                else if (rng.nextInt(8) == 0) height = 1 + rng.nextInt(2);
            }
            for (int h = 1; h <= height; h++) {
                if (gateway && h <= 3) continue;
                level.setBlock(at(c, side, a, b, h), pick(WALL, rng).defaultBlockState(), 2);
            }
            if (corner || jamb) level.setBlock(at(c, side, a, b, height + 1), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false), 2);
        }

        // The tower: two storeys and a roof to stand on, a doorway facing the gateway, a ladder up the back wall.
        for (int a = -6; a <= 0; a++) for (int b = -3; b <= 3; b++) {
            boolean wall = a == -6 || a == 0 || Math.abs(b) == 3;
            for (int h = 1; h <= 12; h++) {
                BlockPos p = at(c, side, a, b, h);
                BlockState st = Blocks.AIR.defaultBlockState();
                if (wall) {
                    if (h <= 10) st = pick(WALL, rng).defaultBlockState();
                    else if (h == 11) st = Blocks.STONE_BRICKS.defaultBlockState();
                    else if (((a + b) & 1) == 0) st = Blocks.STONE_BRICK_SLAB.defaultBlockState();
                } else if (h == 5) st = Blocks.SPRUCE_PLANKS.defaultBlockState();
                else if (h == 10) st = Blocks.STONE_BRICKS.defaultBlockState();
                level.setBlock(p, st, 2);
            }
        }
        for (int h = 1; h <= 2; h++) level.setBlock(at(c, side, 0, 0, h), Blocks.AIR.defaultBlockState(), 2);
        for (int h = 1; h <= 10; h++) level.setBlock(at(c, side, -5, -2, h), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, DIR[side]), 2);
        // Window slits.
        for (int[] w : new int[][]{{-3, -3, 3}, {-3, 3, 3}, {-6, 0, 3}, {-3, -3, 7}, {-3, 3, 7}, {-6, 0, 7}, {0, 0, 7}, {0, 0, 8}}) {
            BlockPos p = at(c, side, w[0], w[1], w[2]);
            level.setBlock(p, Blocks.IRON_BARS.defaultBlockState(), 2);
            level.setBlock(p, Block.updateFromNeighbourShapes(Blocks.IRON_BARS.defaultBlockState(), level, p), 2);
        }
        level.setBlock(at(c, side, -3, 0, 4), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), 2);
        level.setBlock(at(c, side, -3, 0, 9), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), 2);
        level.setBlock(at(c, side, -1, 2, 6), Blocks.BARREL.defaultBlockState(), 2);
        level.setBlock(at(c, side, -5, 2, 6), Blocks.COBWEB.defaultBlockState(), 2);
        level.setBlock(at(c, side, -1, -2, 9), Blocks.COBWEB.defaultBlockState(), 2);
        level.setBlock(at(c, side, -5, 2, 4), Blocks.COBWEB.defaultBlockState(), 2);

        // The weak spot in the tower floor, over the vault's ladder: cracked, with moss round it.
        for (int a = -4; a <= -2; a++) for (int b = 1; b <= 2; b++) level.setBlock(at(c, side, a, b, 0), Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), 2);
        level.setBlock(at(c, side, -3, 2, 0), Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), 2);

        // The yard: a cold campfire, hay, a barrel, weeds.
        level.setBlock(at(c, side, 4, 4, 1), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false), 2);
        level.setBlock(at(c, side, 5, 6, 1), Blocks.HAY_BLOCK.defaultBlockState(), 2);
        level.setBlock(at(c, side, 3, 6, 1), Blocks.BARREL.defaultBlockState(), 2);
        level.setBlock(at(c, side, -7, 6, 1), Blocks.COBWEB.defaultBlockState(), 2);
        level.setBlock(at(c, side, -7, -6, 1), Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 2);
        for (int i = 0; i < 14; i++) {
            BlockPos p = at(c, side, -7 + rng.nextInt(15), -7 + rng.nextInt(15), 1);
            BlockState below = level.getBlockState(p.below());
            if (level.getBlockState(p).isAir() && (below.is(Blocks.GRASS_BLOCK) || below.is(Blocks.MOSS_BLOCK) || below.is(Blocks.PODZOL))) {
                level.setBlock(p, (rng.nextInt(3) == 0 ? Blocks.FERN : Blocks.GRASS).defaultBlockState(), 2);
            }
        }
    }

    private static void chest(ServerLevel level, BlockPos at, List<Loot> loot) {
        if (loot == null || loot.isEmpty()) return;
        level.setBlock(at, Blocks.CHEST.defaultBlockState(), 3);
        if (level.getBlockEntity(at) instanceof ChestBlockEntity cb) {
            int slot = 0;
            for (Loot l : loot) {
                ItemStack st = OneBlock.stack(l);
                if (!st.isEmpty() && slot * 2 < cb.getContainerSize()) cb.setItem(slot++ * 2, st);
            }
        }
    }

    static void label(ServerLevel level, BlockPos at, String text, ChatFormatting colour, boolean bold, String tag) {
        ArmorStand label = EntityType.ARMOR_STAND.create(level);
        if (label == null) return;
        label.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        label.setInvisible(true);
        label.setNoGravity(true);
        label.setInvulnerable(true);
        label.setCustomName(bold ? Component.literal(text).withStyle(colour, ChatFormatting.BOLD) : Component.literal(text).withStyle(colour));
        label.setCustomNameVisible(true);
        net.minecraft.nbt.CompoundTag tag0 = label.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        tag0.putBoolean("Marker", true);
        label.load(tag0);
        label.addTag(tag);
        level.addFreshEntity(label);
    }

    // ---------------------------------------------------------------- source blocks

    /** Puts a source block there (on whatever is under it) and remembers it. */
    static void source(ServerLevel level, GameState gs, BlockPos pos) {
        if (level.getBlockState(pos.below()).isAir()) level.setBlock(pos.below(), Blocks.STONE_BRICKS.defaultBlockState(), 2);
        gs.sources.add(pos.asLong());
        OneBlock.regrow(level, pos);
        label(level, pos.above(), "Source block", ChatFormatting.GREEN, false, LABEL_TAG);
        gs.setDirty();
    }

    static boolean isSource(GameState gs, BlockPos pos) {
        return !gs.sources.isEmpty() && gs.sources.contains(pos.asLong());
    }

    // ---------------------------------------------------------------- the vault and its guardian

    private static AABB vault(Structure s) {
        BlockPos p = at(s, -6, -3, -3), q = at(s, 1, 3, -1);
        return new AABB(Math.min(p.getX(), q.getX()), p.getY() - 0.5, Math.min(p.getZ(), q.getZ()),
                Math.max(p.getX(), q.getX()) + 1, q.getY() + 0.9, Math.max(p.getZ(), q.getZ()) + 1);
    }

    private static AABB towerFloor(Structure s) {
        BlockPos p = at(s, -5, -2, 1), q = at(s, -1, 2, 3);
        return new AABB(Math.min(p.getX(), q.getX()), p.getY(), Math.min(p.getZ(), q.getZ()),
                Math.max(p.getX(), q.getX()) + 1, q.getY() + 1, Math.max(p.getZ(), q.getZ()) + 1);
    }

    static void tick(ServerLevel level, GameState gs) {
        for (int i = 0; i < gs.sources.size(); i++) {
            BlockPos pos = BlockPos.of(gs.sources.get(i));
            if (level.isLoaded(pos) && level.getBlockState(pos).isAir()) OneBlock.regrow(level, pos);
        }
        long gt = level.getGameTime();
        if (gt % 10 != 0) return;
        for (Structure s : gs.structures) {
            if (!level.isPositionEntityTicking(s.center)) continue;
            if (s.state == 0) {
                AABB vault = vault(s), floor = towerFloor(s);
                boolean inside = false;
                for (ServerPlayer p : level.players()) {
                    if (!p.isAlive() || p.isSpectator()) continue;
                    if (vault.contains(p.position())) inside = true;
                    else if (floor.contains(p.position()) && gt >= s.hintAt) {
                        p.displayClientMessage(Component.literal("The floor sounds hollow in one corner...").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
                        s.hintAt = gt + 160;
                    }
                }
                if (gt % 40 == 0) {
                    BlockPos weak = at(s, -3, 2, 1);
                    level.sendParticles(ParticleTypes.SOUL, weak.getX() + 0.5, weak.getY() + 0.1, weak.getZ() + 0.5, 2, 0.2, 0.1, 0.2, 0.01);
                }
                if (inside) wake(level, gs, s);
            } else if (s.state == 1) {
                if (gt < s.wokeAt + 40) continue;
                List<? extends Mob> left = level.getEntities(EntityTypeTest.forClass(Mob.class),
                        m -> m.isAlive() && m.getTags().contains(TAG) && s.name.equals(m.getPersistentData().getString(OF)));
                if (left.isEmpty()) cleared(level, gs, s);
            }
        }
    }

    private static Mob spawn(ServerLevel level, Structure s, String id, BlockPos at) {
        ResourceLocation rl = ResourceLocation.tryParse(id == null ? "" : id);
        EntityType<?> type = rl != null && ForgeRegistries.ENTITY_TYPES.containsKey(rl) ? ForgeRegistries.ENTITY_TYPES.getValue(rl) : null;
        Entity e = type == null ? null : type.create(level);
        if (!(e instanceof Mob mob)) {
            if (e != null) e.discard();
            return null;
        }
        mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360F, 0);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null, null);
        mob.setPersistenceRequired();
        mob.addTag(TAG);
        mob.getPersistentData().putString(OF, s.name);
        level.addFreshEntity(mob);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 14, 0.3, 0.6, 0.3, 0.01);
        return mob;
    }

    private static void wake(ServerLevel level, GameState gs, Structure s) {
        StructureDef sd = def(s.name);
        s.state = 1;
        s.wokeAt = level.getGameTime();
        gs.setDirty();
        int n = 0;
        String who = "its guardian";
        if (sd != null) {
            Mob boss = spawn(level, s, sd.guardian, at(s, 0, 0, -3));
            if (boss != null) {
                n++;
                if (sd.guardianName != null && !sd.guardianName.isEmpty()) {
                    who = sd.guardianName;
                    boss.setCustomName(Component.literal(sd.guardianName).withStyle(ChatFormatting.GOLD));
                    boss.setCustomNameVisible(true);
                }
                AttributeInstance hp = boss.getAttribute(Attributes.MAX_HEALTH);
                double health = sd.guardianHealth + sd.guardianHealthPerNight * gs.round;
                if (hp != null && health > 0) {
                    hp.setBaseValue(health);
                    boss.setHealth((float) health);
                }
                // A moment to see it and back off before it moves.
                boss.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 5, false, false));
                boss.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, false, false));
            }
            List<String> ids = new ArrayList<>();
            if (sd.guards != null) {
                ids.addAll(sd.guards);
                if (sd.guardExtraNights > 0 && !sd.guards.isEmpty()) for (int k = gs.round / sd.guardExtraNights; k > 0; k--) ids.add(sd.guards.get(0));
            }
            int[][] yard = {{5, 0}, {4, 3}, {4, -3}, {6, 5}, {6, -5}, {2, 6}, {2, -6}, {-7, 6}};
            for (int i = 0; i < ids.size(); i++) {
                int[] p = yard[i % yard.length];
                if (spawn(level, s, ids.get(i), at(s, p[0], p[1], 1)) != null) n++;
            }
        }
        if (n == 0) {
            cleared(level, gs, s);
            return;
        }
        Game.broadcast(level, "The vault of " + s.name + " was not empty. " + who + " wakes! Clear the keep and what it guards is yours.", ChatFormatting.RED);
        level.playSound(null, s.center, SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 3.0F, 0.5F);
        level.playSound(null, at(s, 0, 0, -3), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.5F, 1.4F);
    }

    private static void cleared(ServerLevel level, GameState gs, Structure s) {
        StructureDef sd = def(s.name);
        s.state = 2;
        gs.setDirty();
        boolean key = sd == null || sd.key;
        if (key) giveKey(level, gs, s.name + " is quiet. Among the bones lies an old iron KEY - it is yours.");
        else Game.broadcast(level, s.name + " is quiet.", ChatFormatting.GREEN);
        level.playSound(null, s.center, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 2.0F, 1.0F);
    }

    /** The team gets a key; the locked gates say so from now on. */
    static void giveKey(ServerLevel level, GameState gs, String why) {
        gs.keys++;
        gs.setDirty();
        for (GameState.Tile t : gs.tiles) t.label = -1;
        Game.broadcast(level, why, ChatFormatting.GOLD);
        Game.broadcast(level, "A key opens one locked gate, and only one. Choose the gate, sneak, and right-click it.", ChatFormatting.YELLOW);
        for (ServerPlayer p : level.players()) {
            level.playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 1.0F);
        }
    }

    /**
     * True on a structure nobody is near: wave monsters do not appear there, since they could not reach anyone across
     * the gap and the night would never end.
     */
    static boolean idle(GameState gs, int x, int z, List<ServerPlayer> targets) {
        for (Structure s : gs.structures) {
            int dx = x - s.center.getX(), dz = z - s.center.getZ();
            if (Math.abs(dx) > HALF + 1 || Math.abs(dz) > HALF + 1) continue;
            for (ServerPlayer p : targets) {
                double px = p.getX() - (s.center.getX() + 0.5), pz = p.getZ() - (s.center.getZ() + 0.5);
                if (px * px + pz * pz <= (HALF + 6) * (HALF + 6)) return false;
            }
            return true;
        }
        return false;
    }

    static String debug(GameState gs) {
        StringBuilder sb = new StringBuilder("keys=" + gs.keys + " sources=" + gs.sources.size() + " zonesOpen=" + gs.zoneOpened.keySet());
        for (Structure s : gs.structures) sb.append(" | ").append(s.name).append(" at ").append(s.center.toShortString()).append(" side ").append(s.side).append(" state ").append(s.state);
        return sb.toString();
    }
}
