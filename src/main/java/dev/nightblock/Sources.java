package dev.nightblock;

import dev.nightblock.NbConfig.Loot;
import dev.nightblock.NbConfig.Phase;
import dev.nightblock.NbConfig.SourceTier;
import dev.nightblock.NbConfig.Weighted;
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
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Source tiers (0.137.0). The home block only ever gives earth and wood ("homeBlocks"). What a source block out on the
 * map gives is settled by how far from home it lies ("sourceTierList": stone near by, diamond at the far end), and by
 * its zone, which gives the plain blocks in between and its own ores oftener. Each holds "sourceBlocksEach" blocks,
 * richer the deeper it is dug, and is bedrock after that - until the Coil eats it, when it grows back whole.
 *
 * A run keeps the rules it began with (GameState.tieredSources): runs from before 0.137.0 go on as they were.
 */
final class Sources {
    private Sources() {}

    static double distance(GameState gs, BlockPos p) {
        double dx = p.getX() - gs.origin.getX(), dz = p.getZ() - gs.origin.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    static int tierIndex(double distance) {
        List<SourceTier> l = NbConfig.settings.sourceTierList;
        int r = 0;
        for (int i = 0; i < l.size(); i++) if (l.get(i).from <= distance) r = i;
        return r;
    }

    /** How many blocks it still holds, the one that is there included; -1: no end to it. */
    static int left(GameState gs, BlockPos p) {
        int each = NbConfig.settings.sourceBlocksEach;
        if (!gs.tieredSources || each <= 0) return -1;
        return gs.sourceLeft.getOrDefault(p.asLong(), each);
    }

    static boolean live(GameState gs) {
        for (long l : gs.sources) if (left(gs, BlockPos.of(l)) != 0) return true;
        return false;
    }

    /** A new source block, or one the Coil ate that grows back: whole again. */
    static void begin(ServerLevel level, GameState gs, BlockPos p) {
        gs.sourceLeft.remove(p.asLong());
        put(level, gs, p);
    }

    /** Somebody mined it: the next one, or bedrock when that was the last. */
    static void mined(ServerLevel level, GameState gs, BlockPos p) {
        int left = left(gs, p);
        if (left > 0) {
            gs.sourceLeft.put(p.asLong(), --left);
            gs.placed++;            // digging out here brings the home block's next chest nearer as well
            gs.setDirty();
        }
        if (left == 0) {
            level.setBlockAndUpdate(p, Blocks.BEDROCK.defaultBlockState());
            level.playSound(null, p, SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 1.2F, 0.5F);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.5, 12, 0.3, 0.1, 0.3, 0.02);
        } else put(level, gs, p);
        label(level, gs, p);
    }

    private static void put(ServerLevel level, GameState gs, BlockPos p) {
        SourceTier t = NbConfig.settings.sourceTierList.get(tierIndex(distance(gs, p)));
        Phase ph = chests(gs, t);
        int luck = 0;
        for (ServerPlayer pl : level.players()) luck = Math.max(luck, Profiles.get(pl).level("lucky"));
        if (ph != null && ph.chestLoot != null && !ph.chestLoot.isEmpty() && gs.sourceLeft.containsKey(p.asLong())
                && Game.RNG.nextDouble() < ph.chestChance * (1 + 0.15 * luck)) {
            OneBlock.lootChest(level, p, OneBlock.noFood(ph.chestLoot));
        } else level.setBlockAndUpdate(p, pick(level, gs, p, Game.RNG).defaultBlockState());
        level.sendParticles(ParticleTypes.END_ROD, p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.5, 3, 0.25, 0.1, 0.25, 0.01);
    }

    /** Whose chests turn up in it: its tier's phase, but never one whose night has not come yet. */
    private static Phase chests(GameState gs, SourceTier t) {
        for (int i = Math.min(t.chestPhase, NbConfig.phases.size() - 1); i >= 0; i--) if (NbConfig.phases.get(i).afterNight <= gs.round) return NbConfig.phases.get(i);
        return null;
    }

    /** What a block id is called without where it is found: deepslate_iron_ore and iron_ore are the same ore. */
    private static String plain(String id) {
        String s = id.substring(id.indexOf(':') + 1);
        return s.startsWith("deepslate_") ? s.substring(10) : s;
    }

    static boolean ore(String id) {
        String s = id.substring(id.indexOf(':') + 1);
        return s.endsWith("_ore") || s.equals("ancient_debris") || s.equals("obsidian");
    }

    static Block pick(ServerLevel level, GameState gs, BlockPos p, Random rng) {
        List<SourceTier> tiers = NbConfig.settings.sourceTierList;
        int i = tierIndex(distance(gs, p)), left = left(gs, p);
        double deep = left < 0 ? 0.5 : 1 - left / (double) NbConfig.settings.sourceBlocksEach;
        NbConfig.ZoneDef z = NbConfig.zone(Grid.zoneAt(gs, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5));
        List<Weighted> own = z == null || z.sourceBlocks == null ? List.of() : z.sourceBlocks;
        List<Weighted> from = new ArrayList<>();
        if (rng.nextDouble() < 0.4 + 0.35 * deep) {
            // 0.189.0: near the bottom of any source, now and then copper, so it can always be had (the Crypt's keys and
            // the copper press want it, and only the nearest ring has it otherwise). In the zone's own look if it has one.
            if (deep > 0.65 && rng.nextDouble() < NbConfig.settings.sourceDeepCopper) {
                for (Weighted o : own) if (plain(o.id).equals("copper_ore")) {
                    Block mine = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(net.minecraft.resources.ResourceLocation.tryParse(o.id));
                    if (mine != null && mine != Blocks.AIR) return mine;
                }
                return Blocks.COPPER_ORE;
            }
            // Near the bottom, now and then a thing of the next tier out.
            if (deep > 0.65 && i + 1 < tiers.size() && rng.nextDouble() < 0.2) i++;
            for (Weighted w : tiers.get(i).blocks) {
                Weighted same = null;
                if (ore(w.id)) for (Weighted o : own) if (plain(o.id).equals(plain(w.id))) same = o;
                // What the zone is known for comes half as often again, and looks as it does there.
                from.add(same == null ? w : Defaults.w(same.id, Math.max(w.weight + 1, w.weight * 3 / 2)));
            }
        } else {
            for (Weighted o : own) if (!ore(o.id)) from.add(o);
            if (from.isEmpty()) from.addAll(tiers.get(i).blocks);
        }
        Block b = OneBlock.pickBlock(from);
        return b instanceof FallingBlock ? Blocks.STONE : b;
    }

    // ---------------------------------------------------------------- its name and what is left

    /** 0.187.0: the day's last minute and a half, when the far sources pay double. Worked out every second (tick). */
    private static boolean dusk;

    private static boolean pays(GameState gs, BlockPos p) {
        return dusk && gs.tieredSources && tierIndex(distance(gs, p)) >= NbConfig.settings.sourceDuskTier && left(gs, p) != 0;
    }

    /** Every tick (Structures.tick): the labels of the far sources say so while it lasts, and gold glints over them. */
    static void tick(ServerLevel level, GameState gs) {
        if (level.getGameTime() % 20 != 0) return;
        NbConfig.Settings s = NbConfig.settings;
        long left = s.nightStartTime - level.getDayTime() % 24000L;
        boolean now = !gs.roundActive && !gs.over && s.sourceDuskMult > 1 && left > 0 && left <= s.sourceDuskSeconds * 20L, turned = now != dusk;
        dusk = now;
        if (!now && !turned || !gs.tieredSources) return;
        for (long l : gs.sources) {
            BlockPos p = BlockPos.of(l);
            if (!level.isLoaded(p) || left(gs, p) == 0 || tierIndex(distance(gs, p)) < s.sourceDuskTier) continue;
            if (turned) label(level, gs, p);
            if (now) level.sendParticles(ParticleTypes.WAX_ON, p.getX() + 0.5, p.getY() + 0.7, p.getZ() + 0.5, 5, 0.45, 0.4, 0.45, 0.4);
            if (now && turned) level.playSound(null, p, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 2.0F, 0.6F);
        }
    }

    /** A source block is being broken (Events.onBreak): in the day's last minutes a far one drops as much again. Chests do not. */
    static void broken(ServerPlayer p, ServerLevel level, GameState gs, BlockPos pos, BlockState st) {
        if (p.isCreative() || st.hasBlockEntity() || !Structures.isSource(gs, pos) || !pays(gs, pos)) return;
        net.minecraft.world.item.ItemStack tool = p.getMainHandItem();
        if (st.requiresCorrectToolForDrops() && !tool.isCorrectToolForDrops(st)) return;
        for (int k = 1; k < NbConfig.settings.sourceDuskMult; k++)
            for (net.minecraft.world.item.ItemStack drop : Block.getDrops(st, level, pos, null, p, tool)) Block.popResource(level, pos, drop);
        level.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 12, 0.4, 0.4, 0.4, 0.8);
    }

    static Component name(GameState gs, BlockPos p) {
        if (!gs.tieredSources) return Component.literal("Source block").withStyle(ChatFormatting.GREEN);
        int i = tierIndex(distance(gs, p)), left = left(gs, p);
        if (left == 0) return Component.literal("Bedrock: nothing left").withStyle(ChatFormatting.WHITE);
        ChatFormatting[] c = {ChatFormatting.GREEN, ChatFormatting.WHITE, ChatFormatting.GOLD, ChatFormatting.AQUA};
        // 0.181.1: only the count, in the tier's colour (mining one and watching it go down says the rest); a tier with no end keeps its name.
        return Component.literal(left < 0 ? NbConfig.settings.sourceTierList.get(i).name : String.valueOf(left)).append(pays(gs, p) ? "  x" + NbConfig.settings.sourceDuskMult : "")
                .withStyle(c[Math.min(i, c.length - 1)]);
    }

    /** 0.181.1: a source's label loaded from disk says it as labels say it now (a world from before keeps no old wording). */
    static void relabel(ServerLevel level, net.minecraft.world.entity.Entity e) {
        if (!(e instanceof ArmorStand) || !e.getTags().contains(Structures.LABEL_TAG)) return;
        GameState gs = GameState.get(level.getServer());
        if (!gs.tieredSources) return;
        for (BlockPos p : new BlockPos[]{e.blockPosition().below(), e.blockPosition()}) {
            double up = e.getY() - p.getY();                                  // where label() looks: 0.7 to 1.3 over the block
            if (up >= 0.7 && up <= 1.3 && gs.sources.contains(p.asLong())) {
                if (left(gs, p) == 0) e.discard();                            // spent: no label at all
                else e.setCustomName(name(gs, p));
                return;
            }
        }
    }

    static void label(ServerLevel level, GameState gs, BlockPos p) {
        AABB at = new AABB(p.getX() + 0.3, p.getY() + 0.7, p.getZ() + 0.3, p.getX() + 0.7, p.getY() + 1.3, p.getZ() + 0.7);
        for (ArmorStand a : level.getEntitiesOfClass(ArmorStand.class, at, a -> a.getTags().contains(Structures.LABEL_TAG))) {
            if (left(gs, p) == 0) a.discard();                                // 0.181.1: spent, it is bedrock with no label
            else a.setCustomName(name(gs, p));
        }
    }

    // ---------------------------------------------------------------- where they stand

    /**
     * An island has just drifted in: perhaps with a source block on it. Always while there is none to dig anywhere, so
     * the shop beside the home block brings the first.
     */
    static boolean island(ServerLevel level, GameState gs, BlockPos c, int r, BlockPos stall, boolean first, Random rng) {
        NbConfig.Settings s = NbConfig.settings;
        if (!gs.tieredSources || !s.sourceBlocks || !first) return false;
        if (live(gs) && rng.nextDouble() >= s.sourceIslandChance) return false;
        return somewhere(level, gs, c, r, stall, rng);
    }

    /** A source block on open ground within r of c, away from the stall, where what it drops lands on ground too. */
    static boolean somewhere(ServerLevel level, GameState gs, BlockPos c, int r, BlockPos stall, Random rng) {
        for (int tries = 0; tries < 300; tries++) {
            int dx = rng.nextInt(2 * r + 1) - r, dz = rng.nextInt(2 * r + 1) - r;
            for (int dy = 5; dy >= -4; dy--) {
                BlockPos p = c.offset(dx, dy, dz);
                if (level.getBlockState(p).isAir() && ground(level, p.below())) {
                    if (stall != null && Math.max(Math.abs(p.getX() - stall.getX()), Math.abs(p.getZ() - stall.getZ())) < 4) break;
                    if (!fits(level, gs, p)) break;
                    Structures.source(level, gs, p);
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean ground(ServerLevel level, BlockPos p) {
        BlockState st = level.getBlockState(p);
        return st.isCollisionShapeFullBlock(level, p) && !st.hasBlockEntity() && !st.is(BlockTags.LEAVES) && !st.is(BlockTags.LOGS);
    }

    private static boolean fits(ServerLevel level, GameState gs, BlockPos p) {
        for (int h = 0; h < 4; h++) if (!level.getBlockState(p.above(h)).isAir()) return false;
        if (gs.placedBlocks.contains(p.below().asLong())) return false;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos q = p.relative(d);
            if (!level.getBlockState(q).getCollisionShape(level, q).isEmpty() || !level.getBlockState(q.above()).getCollisionShape(level, q.above()).isEmpty()) return false;
            if (!ground(level, q.below())) return false;
        }
        return true;
    }

    // ---------------------------------------------------------------- debug

    static String describe(GameState gs) {
        StringBuilder b = new StringBuilder("SOURCES tiered=" + gs.tieredSources + " placed=" + gs.placed + " n=" + gs.sources.size() + ":");
        for (long l : gs.sources) {
            BlockPos p = BlockPos.of(l);
            b.append(String.format(" [%s d=%.0f %s zone=%s]", p.toShortString(), distance(gs, p), name(gs, p).getString(), Grid.zoneAt(gs, p.getX(), p.getY(), p.getZ())));
        }
        return b.toString();
    }

    /** What n blocks of a source there would be, without touching it (debug). */
    static String sample(ServerLevel level, GameState gs, BlockPos p, int n) {
        java.util.Map<String, Integer> got = new java.util.TreeMap<>();
        Integer was = gs.sourceLeft.get(p.asLong());
        int each = Math.max(1, NbConfig.settings.sourceBlocksEach);
        for (int k = 0; k < n; k++) {
            gs.sourceLeft.put(p.asLong(), each - k % each);
            ResourceLocation id = ForgeRegistries.BLOCKS.getKey(pick(level, gs, p, Game.RNG));
            got.merge(id == null ? "?" : id.getPath(), 1, Integer::sum);
        }
        if (was == null) gs.sourceLeft.remove(p.asLong());
        else gs.sourceLeft.put(p.asLong(), was);
        StringBuilder b = new StringBuilder(String.format("SAMPLE d=%.0f %s:", distance(gs, p), name(gs, p).getString()));
        got.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).forEach(x -> b.append(String.format(" %s %.1f%%", x.getKey(), x.getValue() * 100.0 / n)));
        return b.toString();
    }
}
