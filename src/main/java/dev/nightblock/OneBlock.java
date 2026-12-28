package dev.nightblock;

import net.minecraft.world.item.Items;
import dev.nightblock.NbConfig.Loot;
import dev.nightblock.NbConfig.Phase;
import dev.nightblock.NbConfig.Weighted;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The block at the island's origin: whenever it is gone, the next one appears. */
final class OneBlock {
    private OneBlock() {}

    static void tick(ServerLevel level, GameState gs) {
        if (!level.isLoaded(gs.origin)) return;
        if (gs.isVoid && level.getBlockState(gs.origin.below()).is(Blocks.BEDROCK)) {
            // Up to 0.5.0 a bedrock foot sat under the block. The block now refills at once instead.
            level.setBlockAndUpdate(gs.origin.below(), Blocks.AIR.defaultBlockState());
        }
        if (level.getBlockState(gs.origin).isAir() && !Devour.homeGone(level, gs)) {
            placeNext(level, gs);
            liftOut(level, gs.origin);
        } else if (gs.tieredSources && gs.phaseIdx >= 0 && level.getGameTime() % 20 == 0 && phaseIndex(gs) > gs.phaseIdx
                && !level.getBlockState(gs.origin).is(Blocks.CHEST) && !Devour.homeGone(level, gs)) {
            // Source tiers: what is dug anywhere counts, so a phase's first chest comes up by itself, dug for here or not.
            placeNext(level, gs);
            liftOut(level, gs.origin);
        }
    }

    /**
     * A source block: whenever it is gone, another is there - one of its zone's own (zones.json "sourceBlocks", 0.37.0),
     * or else of the first phase. Mining it moves no phase on.
     */
    static void regrow(ServerLevel level, GameState gs, BlockPos pos) {
        NbConfig.ZoneDef z = NbConfig.zone(Grid.zoneAt(gs, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5));
        List<Weighted> from = z != null && z.sourceBlocks != null && !z.sourceBlocks.isEmpty() ? z.sourceBlocks
                : NbConfig.phases.isEmpty() ? null : NbConfig.phases.get(0).blocks;
        if (from == null) return;
        Block b = pickBlock(from);
        level.setBlockAndUpdate(pos, b.defaultBlockState());
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 3, 0.25, 0.1, 0.25, 0.01);
    }

    /** Anyone (or anything) that dropped into the hole is put back on top of the new block. */
    private static void liftOut(ServerLevel level, BlockPos o) {
        AABB cell = new AABB(o);
        for (Entity e : level.getEntities((Entity) null, cell, e -> !e.isSpectator() && !(e instanceof ItemEntity))) {
            double top = o.getY() + 1.0;
            if (e.getY() >= top) continue;
            if (e instanceof ServerPlayer sp) sp.connection.teleport(e.getX(), top, e.getZ(), e.getYRot(), e.getXRot());
            else e.setPos(e.getX(), top, e.getZ());
            e.setDeltaMovement(e.getDeltaMovement().x, 0, e.getDeltaMovement().z);
            e.resetFallDistance();
        }
    }

    /** The phase now: enough blocks mined AND enough nights survived. */
    static int phaseIndex(GameState gs) {
        int r = 0;
        for (int i = 0; i < NbConfig.phases.size(); i++) {
            Phase p = NbConfig.phases.get(i);
            if (p.start <= gs.placed && p.afterNight <= gs.round) r = i;
        }
        return r;
    }

    static Phase phaseFor(GameState gs) {
        return NbConfig.phases.get(phaseIndex(gs));
    }

    /** What the block gives from (0.37.0): the phase picked at the block, if it has been reached, else the newest. */
    static int givingIndex(GameState gs) {
        if (gs.tieredSources) return 0;       // earth and wood for ever; the rest is out on the map (Sources)
        int reached = phaseIndex(gs);
        return gs.phaseChoice >= 0 && gs.phaseChoice <= reached ? gs.phaseChoice : reached;
    }

    /**
     * Right-click the home block with an empty hand (0.37.0): pick any phase already reached to mine from, so what an
     * earlier one gave (bookshelves, clay, melons) is not lost for good. A new phase still begins as before, and the
     * block then follows it again.
     */
    static boolean menu(ServerPlayer p, BlockPos pos) {
        if (!NbConfig.settings.phaseChoice || NbConfig.phases.isEmpty()) return false;
        GameState gs = GameState.get(p.server);
        if (!gs.initialized || gs.tieredSources || !pos.equals(gs.origin) || !p.getMainHandItem().isEmpty()) return false;
        if (p.serverLevel().getBlockState(pos).getMenuProvider(p.serverLevel(), pos) != null) return false; // a chest
        int reached = phaseIndex(gs);
        Gui.open(p, "The Block: what it gives", (reached + 11) / 9 + 1, (page, pl) -> {
            GameState g = GameState.get(pl.server);
            int now = givingIndex(g), top = phaseIndex(g);
            page.set(0, Gui.icon(net.minecraft.world.item.Items.CLOCK, (g.phaseChoice < 0 ? "> " : "") + "Follow the newest",
                    "The block gives from the newest phase", "reached: " + NbConfig.phases.get(top).name + "."), q -> choose(q, -1));
            for (int i = 0; i <= top && i + 2 < 54; i++) {
                Phase ph = NbConfig.phases.get(i);
                String icon = ph.blocks.isEmpty() ? "minecraft:stone" : ph.blocks.get(0).id;
                final int pick = i;
                page.set(i + 2, Gui.icon(icon, (g.phaseChoice == i ? "> " : "") + ph.name, i == now ? "The block gives from this phase now." : "Click to mine this phase."),
                        q -> choose(q, pick));
            }
        });
        return true;
    }

    private static void choose(ServerPlayer p, int index) {
        GameState gs = GameState.get(p.server);
        if (gs.phaseChoice == index) return;
        gs.phaseChoice = index;
        gs.setDirty();
        String name = NbConfig.phases.get(givingIndex(gs)).name;
        Notices.all(p.serverLevel(), Notices.card(Items.GRASS_BLOCK, ChatFormatting.LIGHT_PURPLE, "The block: " + name, p.getGameProfile().getName() + (index < 0 ? " set it to follow the newest." : " chose it."), ""));
        p.closeContainer();
    }

    /** Old rule (blocks only), used once for saves made before 0.9.1. */
    static int indexByBlocks(long placed) {
        int r = 0;
        for (int i = 0; i < NbConfig.phases.size(); i++) if (NbConfig.phases.get(i).start <= placed) r = i;
        return r;
    }

    private static void placeNext(ServerLevel level, GameState gs) {
        long idx = gs.placed;
        int pi = phaseIndex(gs);
        // One phase at a time: with source tiers several can fall due together, and each one's first chest matters.
        if (gs.tieredSources) pi = Math.min(pi, gs.phaseIdx + 1);
        Phase ph = NbConfig.phases.get(pi);
        BlockPos o = gs.origin;
        int luck = 0;
        for (ServerPlayer p : level.players()) luck = Math.max(luck, Profiles.get(p).level("lucky"));

        boolean newPhase = pi > gs.phaseIdx;
        if (newPhase) {
            gs.phaseIdx = pi;
            if (gs.phaseChoice >= 0 && pi > 0) Notices.all(level, Notices.card(Items.GRASS_BLOCK, ChatFormatting.GRAY, "The block follows the newest again", "Right-click it with an empty hand to pick another.", ""));
            gs.phaseChoice = -1;
            gs.setDirty();
        }
        boolean milestone = newPhase && ph.milestoneLoot != null && !ph.milestoneLoot.isEmpty();
        if (milestone) {
            List<ItemStack> items = new ArrayList<>();
            for (Loot l : pi == 0 ? ph.milestoneLoot : noFood(ph.milestoneLoot)) items.add(stack(l));
            placeChest(level, o, items);
            if (pi > 0) Notices.all(level, Notices.card(Items.GRASS_BLOCK, ChatFormatting.LIGHT_PURPLE, ph.name, gs.tieredSources ? "A chest has come up at the home block." : "The block shifts, and gives new things.", ""));
        } else if ((ph = NbConfig.phases.get(givingIndex(gs))).chestLoot != null && !ph.chestLoot.isEmpty() && Game.RNG.nextDouble() < ph.chestChance * (1 + 0.15 * luck)) {
            lootChest(level, o, givingIndex(gs) == 0 ? ph.chestLoot : noFood(ph.chestLoot));
        } else {
            List<Weighted> of = gs.tieredSources ? NbConfig.settings.homeBlocks : ph.blocks;
            Block b = pickBlock(of);
            // Sand and gravel would drop straight into the void now that nothing sits under the block.
            boolean unsupported = level.getBlockState(o.below()).getCollisionShape(level, o.below()).isEmpty();
            for (int i = 0; i < 8 && unsupported && b instanceof FallingBlock; i++) b = pickBlock(of);
            if (unsupported && b instanceof FallingBlock) b = Blocks.STONE;
            level.setBlockAndUpdate(o, b.defaultBlockState());
        }
        if (ph.mobs != null && !ph.mobs.isEmpty() && Game.RNG.nextDouble() < ph.mobChance) {
            Weighted w = pickWeighted(ph.mobs);
            ResourceLocation rl = w == null ? null : ResourceLocation.tryParse(w.id);
            BlockPos at = Game.animalSpot(level, o);
            if (rl != null && at != null && !Meals.gone(w.id) && ForgeRegistries.ENTITY_TYPES.containsKey(rl)) {
                ForgeRegistries.ENTITY_TYPES.getValue(rl).spawn(level, at, MobSpawnType.EVENT);
            }
        }
        gs.placed++;
        gs.setDirty();
        level.sendParticles(ParticleTypes.END_ROD, o.getX() + 0.5, o.getY() + 1.1, o.getZ() + 0.5, 3, 0.25, 0.1, 0.25, 0.01);
        if (milestone) level.playSound(null, o, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.7F, 1.0F);
    }

    /** A chest there with three to five things from that list in it, and no more guns than settings.json allows. */
    static void lootChest(ServerLevel level, BlockPos pos, List<Loot> from) {
        List<ItemStack> items = new ArrayList<>();
        int rolls = 3 + Game.RNG.nextInt(3);
        int guns = 0;
        for (int i = 0; i < rolls; i++) {
            Loot l = pickLoot(from);
            // Weapons are capped per chest so a solo player is not buried in guns.
            for (int retry = 0; retry < 6 && isWeapon(l) && guns >= NbConfig.settings.maxWeaponsPerChest; retry++) l = pickLoot(from);
            if (isWeapon(l)) {
                if (guns >= NbConfig.settings.maxWeaponsPerChest) continue;
                guns++;
            }
            items.add(stack(l));
        }
        placeChest(level, pos, items);
    }

    private static void placeChest(ServerLevel level, BlockPos pos, List<ItemStack> items) {
        level.setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState());
        if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity chest)) return;
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < chest.getContainerSize(); i++) slots.add(i);
        Collections.shuffle(slots, Game.RNG);
        int n = 0;
        for (ItemStack st : items) {
            if (st.isEmpty() || n >= slots.size()) continue;
            chest.setItem(slots.get(n++), st);
        }
    }

    private static boolean isWeapon(Loot l) {
        return l != null && l.weapon != null && !l.weapon.isEmpty();
    }

    /** 0.99.0: chests hold no food (settings.json foodInChests), except those of the block's first phase, where a run starts. */
    static List<Loot> noFood(List<Loot> list) {
        if (list == null || NbConfig.settings.foodInChests) return list;
        List<Loot> l = new ArrayList<>();
        for (Loot x : list) if (x != null && !isFood(x)) l.add(x);
        if (!l.isEmpty() || list.isEmpty()) return l;
        l.add(Defaults.loot("minecraft:emerald", 4, 6, 1));       // nothing but food in it: emeralds, to buy some
        return l;
    }

    private static boolean isFood(Loot l) {
        if (isWeapon(l) || l.item == null) return false;
        ResourceLocation rl = ResourceLocation.tryParse(l.item);
        var item = rl == null ? null : ForgeRegistries.ITEMS.getValue(rl);
        return item != null && (item.isEdible() || item == Items.CAKE);
    }

    static ItemStack stack(Loot l) {
        if (l == null) return ItemStack.EMPTY;
        if (l.weapon != null && !l.weapon.isEmpty()) return Weapons.create(Weapons.byId(l.weapon));
        int n = l.min + (l.max > l.min ? Game.RNG.nextInt(l.max - l.min + 1) : 0);
        return Weapons.build(l.item, l.nbt, n);
    }

    private static Loot pickLoot(List<Loot> list) {
        int total = 0;
        for (Loot l : list) total += Math.max(0, l.weight);
        if (total <= 0) return list.get(0);
        int r = Game.RNG.nextInt(total);
        for (Loot l : list) {
            r -= Math.max(0, l.weight);
            if (r < 0) return l;
        }
        return list.get(0);
    }

    private static Weighted pickWeighted(List<Weighted> list) {
        int total = 0;
        for (Weighted w : list) total += Math.max(0, w.weight);
        if (total <= 0) return null;
        int r = Game.RNG.nextInt(total);
        for (Weighted w : list) {
            r -= Math.max(0, w.weight);
            if (r < 0) return w;
        }
        return null;
    }

    static Block pickBlock(List<Weighted> list) {
        for (int attempt = 0; attempt < 8 && list != null && !list.isEmpty(); attempt++) {
            Weighted w = pickWeighted(list);
            ResourceLocation rl = w == null ? null : ResourceLocation.tryParse(w.id);
            if (rl != null && ForgeRegistries.BLOCKS.containsKey(rl)) return ForgeRegistries.BLOCKS.getValue(rl);
        }
        return Blocks.STONE;
    }
}
