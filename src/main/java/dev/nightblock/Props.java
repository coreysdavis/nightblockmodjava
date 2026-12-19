package dev.nightblock;

import dev.nightblock.NbConfig.Loot;
import dev.nightblock.NbConfig.MobEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Props (PropList, drawn by tools/make_props.py). Graveyard props - headstones, crosses, an obelisk, urns, statues,
 * bones, lanterns, briars - stand about the Cemetery; the Old Road's - milestones, signposts, carts, crates, a well, a
 * stone knight - stand beside its roads and on the home islands. All of them are decoration. Break one and it is gone for good - it
 * never drops itself - but there may be a little something under it, or somebody.
 */
final class Props {
    private Props() {}

    static final Map<String, RegistryObject<Block>> ALL = new LinkedHashMap<>();
    private static final Random RNG = new Random();
    static final String TAG = "nightblock_prop";
    /** The wooden ones (and the cloth ones): they sound like wood. */
    private static final java.util.Set<String> SOFT = java.util.Set.of("briar", "coffin", "raven_post", "signpost", "broken_cart", "cart_wheel",
            "crates", "grain_sacks", "hitching_post", "toll_barrier", "inn_sign", "travelers_pack", "broken_fence", "weapon_rack");
    /** Furniture players make from coffin boards (0.47.0): it is theirs, so breaking it gives it back, nothing else. */
    static final java.util.Set<String> FURNITURE = java.util.Set.of("board_chair", "board_table", "board_bench");
    /** The Old Road's props (0.27.0), for the home islands' "roadside" decoration. */
    static final String[] ROAD = {"milestone", "signpost", "wayshrine", "broken_cart", "cart_wheel", "road_lamp", "crates", "grain_sacks",
            "old_well", "hitching_post", "toll_barrier", "inn_sign", "travelers_pack", "campfire_ring", "fallen_column", "knight_statue",
            "stone_bench", "cairn", "broken_fence", "weapon_rack"};

    static void register() {
        for (Object[] row : PropList.ALL) {
            String name = (String) row[0];
            int light = (Integer) row[1];
            float[] box = new float[6];
            for (int i = 0; i < 6; i++) box[i] = (Float) row[2 + i];
            boolean furniture = FURNITURE.contains(name), soft = furniture || SOFT.contains(name);
            RegistryObject<Block> b = ModContent.BLOCKS.register(name, () -> {
                BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                        .mapColor(soft ? MapColor.WOOD : MapColor.STONE).strength(1.2F, 3.0F).sound(soft ? SoundType.WOOD : SoundType.STONE)
                        .noOcclusion().lightLevel(s -> light).pushReaction(PushReaction.DESTROY);
                return new PropBlock(furniture ? props : props.noLootTable(), box);
            });
            ModContent.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
            ALL.put(name, b);
        }
    }

    /** The prop of that name ("obelisk"), facing that way; null when there is none. */
    static BlockState state(String name, Direction facing) {
        RegistryObject<Block> b = ALL.get(name);
        return b == null ? null : b.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing);
    }

    /** Anything that can face four ways is turned at random: props put down by the map do not all face north. */
    static BlockState dress(BlockState st, Random rng) {
        return st.hasProperty(HorizontalDirectionalBlock.FACING) ? st.setValue(HorizontalDirectionalBlock.FACING, Direction.from2DDataValue(rng.nextInt(4))) : st;
    }

    static final class PropBlock extends HorizontalDirectionalBlock {
        private final VoxelShape[] shapes = new VoxelShape[4];

        PropBlock(Properties p, float[] b) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
            // The model is turned clockwise for east, south, west; so is its box.
            shapes[Direction.NORTH.get2DDataValue()] = Block.box(b[0], b[1], b[2], b[3], b[4], b[5]);
            shapes[Direction.EAST.get2DDataValue()] = Block.box(16 - b[5], b[1], b[0], 16 - b[2], b[4], b[3]);
            shapes[Direction.SOUTH.get2DDataValue()] = Block.box(16 - b[3], b[1], 16 - b[5], 16 - b[0], b[4], 16 - b[2]);
            shapes[Direction.WEST.get2DDataValue()] = Block.box(b[2], b[1], 16 - b[3], b[5], b[4], 16 - b[0]);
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
        public VoxelShape getShape(BlockState st, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return shapes[st.getValue(FACING).get2DDataValue()];
        }
    }

    // ---------------------------------------------------------------- breaking one

    /** A player broke a prop: a monster under it, or a small find, or nothing but dust. */
    static void broken(ServerLevel level, BlockPos pos, ServerPlayer p) {
        NbConfig.Settings s = NbConfig.settings;
        double roll = RNG.nextDouble();
        level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.01);
        if (roll < s.propMonsterChance) {
            // On the ground it stood on, once the block is gone.
            level.getServer().execute(() -> monster(level, pos, p));
            return;
        }
        if (roll >= s.propMonsterChance + s.propLootChance || s.propLoot == null || s.propLoot.isEmpty()) return;
        int total = 0;
        for (Loot l : s.propLoot) total += Math.max(0, l.weight);
        if (total <= 0) return;
        int pick = RNG.nextInt(total);
        for (Loot l : s.propLoot) {
            pick -= Math.max(0, l.weight);
            if (pick >= 0) continue;
            ItemStack st = OneBlock.stack(l);
            if (!st.isEmpty()) {
                Block.popResource(level, pos, st);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 1.4F);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0);
            }
            return;
        }
    }

    /** What was under it: one of the monsters of the zone it stood in (mobs.json), a plain zombie where the zone has none. */
    private static void monster(ServerLevel level, BlockPos pos, ServerPlayer p) {
        GameState gs = GameState.get(level);
        String zone = Grid.zoneAt(gs, pos.getX(), pos.getY(), pos.getZ());
        int night = gs.round + 1;
        List<MobEntry> pool = new ArrayList<>();
        for (MobEntry e : NbConfig.mobs) {
            if (e == null || e.boss || e.special || e.pack || e.minRound > night || e.zone == null || e.zone.isEmpty()) continue;
            if (e.zone.equalsIgnoreCase(zone)) pool.add(e);
        }
        MobEntry e = pool.isEmpty() ? null : pool.get(RNG.nextInt(pool.size()));
        EntityType<?> type = e == null ? EntityType.ZOMBIE : ForgeRegistries.ENTITY_TYPES.getValue(ResourceLocation.tryParse(e.entity));
        Entity ent = type == null ? null : type.create(level);
        if (!(ent instanceof Mob mob)) {
            if (ent != null) ent.discard();
            return;
        }
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, RNG.nextFloat() * 360F, 0);
        SpawnGroupData group = mob instanceof Zombie ? new Zombie.ZombieGroupData(e != null && e.baby, false) : null;
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, group, null);
        if (e != null && e.nbt != null && !e.nbt.isEmpty()) {
            try {
                CompoundTag full = mob.saveWithoutId(new CompoundTag());
                full.merge(TagParser.parseTag(e.nbt));
                mob.load(full);
            } catch (Exception ex) {
                Nightblock.LOG.warn("Bad mob NBT for {}: {}", e.entity, e.nbt);
            }
        }
        if (e != null && e.name != null && !e.name.isEmpty()) mob.setCustomName(Component.literal(e.name));
        mob.setCanPickUpLoot(false);
        mob.addTag(TAG);
        Structures.sunproof(mob); // it does not burn up the moment it is out, by day
        level.addFreshEntityWithPassengers(mob);
        mob.setTarget(p);
        level.sendParticles(ParticleTypes.SOUL, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 14, 0.3, 0.4, 0.3, 0.02);
        level.playSound(null, pos, SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 1.6F, 0.7F);
        level.playSound(null, pos, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 1.2F, 0.6F);
        p.displayClientMessage(Component.literal("Something was under it!").withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }
}
