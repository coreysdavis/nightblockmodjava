package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;

/**
 * The Grinder (0.180.0), on the Foundry's Tapping Floor. Cold until someone feeds its firebox coal (grinderCoal of it,
 * coal or charcoal); then it runs until nightfall for everyone. Hold a stack of blocks at it and it eats the stack:
 * every grinderBlocks solid blocks come back as one Gravecrete, twice as hard to blast or claw through as stone. Slabs,
 * dirt, sand and gravel count half; what is left over is kept for that player's next go. Wood it spits back out.
 */
final class Grinder {
    private Grinder() {}

    /** Half-blocks a player has put in that have not yet made a whole Gravecrete. */
    static final String OWED = "nb_grinder_owed";

    static boolean lit(GameState gs) {
        return gs.grinderDay == gs.round && !gs.roundActive;
    }

    /** What one block of this stack is worth, in half-blocks: 2 a solid block, 1 a slab or loose ground, 0 refused, -1 wood. */
    static int worth(ItemStack st) {
        if (!(st.getItem() instanceof BlockItem bi)) return 0;
        Block b = bi.getBlock();
        if (b == ModContent.GRAVECRETE.get() || b instanceof BaseEntityBlock) return 0;
        BlockState s = b.defaultBlockState();
        if (s.is(BlockTags.LOGS) || s.is(BlockTags.PLANKS) || s.is(BlockTags.WOODEN_SLABS) || s.is(BlockTags.WOODEN_STAIRS)
                || s.is(BlockTags.WOODEN_FENCES) || s.is(BlockTags.MINEABLE_WITH_AXE)) return -1;
        var id = ForgeRegistries.BLOCKS.getKey(b);
        if (id != null && id.getNamespace().equals(Nightblock.MODID) && !id.getPath().startsWith("coffinwood")) return 0;   // the mod's own machines and props
        if (b instanceof SlabBlock || s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || b == net.minecraft.world.level.block.Blocks.GRAVEL) return 1;
        if (!s.isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) return 0;
        return 2;
    }

    static boolean coal(ItemStack st) {
        return st.is(Items.COAL) || st.is(Items.CHARCOAL) || st.is(Items.COAL_BLOCK);
    }

    /** Coal in this stack, counting a coal block as nine. */
    private static int coalIn(ItemStack st) {
        return st.is(Items.COAL_BLOCK) ? st.getCount() * 9 : st.getCount();
    }

    private static int per() {
        return Math.max(1, NbConfig.settings.grinderBlocks) * 2;
    }

    private static ItemStack gravecrete(int n) {
        return new ItemStack(ModContent.GRAVECRETE.get(), n);
    }

    static void use(ServerPlayer p, BlockPos pos) {
        GameState gs = GameState.get(p.server);
        ItemStack held = p.getMainHandItem();
        NbConfig.Settings s = NbConfig.settings;
        if (!lit(gs)) {
            if (gs.roundActive) {
                Machines.refuse(p, "The Grinder's fire is out for the night. Come back by day with coal.");
                return;
            }
            int need = Math.max(1, s.grinderCoal);
            if (!coal(held)) {
                Machines.refuse(p, "The Grinder is cold. Hold " + need + " coal and press F to fire it until nightfall.");
                return;
            }
            if (coalIn(held) < need && !p.isCreative()) {
                Machines.refuse(p, "The Grinder wants " + need + " coal to fire it. You hold " + coalIn(held) + ".");
                return;
            }
            if (!Hold.ready(p, new ItemStack(Items.COAL))) return;
            if (!p.isCreative()) {
                if (held.is(Items.COAL_BLOCK)) {
                    int blocks = (need + 8) / 9;
                    held.shrink(blocks);
                    int back = blocks * 9 - need;
                    if (back > 0) ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Items.COAL, back));
                } else held.shrink(need);
            }
            gs.grinderDay = gs.round;
            gs.setDirty();
            ServerLevel level = p.serverLevel();
            level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 30, 0.4, 0.3, 0.4, 0.02);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 2.2, pos.getZ() + 0.5, 12, 0.2, 0.3, 0.2, 0.02);
            level.playSound(null, pos, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, 0.7F, 0.6F);
            level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0F, 0.5F);
            Game.tell(p, "The Grinder roars into life. It will grind until nightfall.", ChatFormatting.GOLD);
            return;
        }
        int w = worth(held);
        if (held.isEmpty() || coal(held)) {
            Machines.refuse(p, "The Grinder is running. Hold a stack of blocks and press F: every " + per() / 2 + " come back as one Gravecrete.");
            return;
        }
        if (w < 0) {
            Machines.refuse(p, "The Grinder spits the wood back out.");
            p.serverLevel().playSound(null, pos, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 0.8F, 0.6F);
            return;
        }
        if (w == 0) {
            Machines.refuse(p, "The Grinder won't take that.");
            return;
        }
        if (!Hold.ready(p, gravecrete(1))) return;
        int owed = p.getPersistentData().getInt(OWED) + w * held.getCount();
        int out = owed / per();
        owed -= out * per();
        p.getPersistentData().putInt(OWED, owed);
        held.setCount(0);
        if (out > 0) ItemHandlerHelper.giveItemToPlayer(p, gravecrete(out));
        ServerLevel level = p.serverLevel();
        level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 2.2, pos.getZ() + 0.5, 8, 0.2, 0.3, 0.2, 0.02);
        level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0F, 0.7F);
        level.playSound(null, pos, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.0F, 0.6F);
        String left = owed > 0 ? " (" + owed / 2.0 + " of " + per() / 2 + " toward the next)" : "";
        Game.tell(p, out > 0 ? "The Grinder gives you " + out + " Gravecrete." + left.replace(".0 ", " ") : "Ground up, not enough for a Gravecrete yet" + left.replace(".0 ", " ") + ".",
                ChatFormatting.GRAY);
    }

    @Nullable
    static String hint(GameState gs, ServerPlayer p) {
        ItemStack held = p.getMainHandItem();
        int need = Math.max(1, NbConfig.settings.grinderCoal);
        if (!lit(gs)) {
            if (gs.roundActive) return "Grinder: its fire is out for the night";
            return coal(held) ? "Grinder: fire it with " + need + " coal, until nightfall: hold F" : "Grinder: cold. Hold " + need + " coal and press F to fire it";
        }
        int w = worth(held);
        if (held.isEmpty() || coal(held)) return "Grinder: running. Hold blocks and press F: " + per() / 2 + " make one Gravecrete";
        if (w < 0) return "Grinder: it won't take wood";
        if (w == 0) return "Grinder: it won't take that";
        int owed = p.getPersistentData().getInt(OWED) + w * held.getCount();
        return "Grinder: " + held.getCount() + " " + held.getHoverName().getString() + " -> " + owed / per() + " Gravecrete: hold F";
    }

    static void ring(GameState gs, ServerPlayer p) {
        ItemStack held = p.getMainHandItem();
        if (!lit(gs)) {
            if (!gs.roundActive && coal(held)) Hold.look(p, new ItemStack(Items.COAL), 0);
        } else if (worth(held) > 0) Hold.look(p, gravecrete(1), 0);
    }
}
