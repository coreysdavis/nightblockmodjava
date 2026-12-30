package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The Hallow Lamp (0.118.0): every boss drops one. Set down, no monster appears within lampRadius blocks of it. They can
 * still walk, fly or be thrown in. No blast breaks it and no monster claws it; a player picks it up by breaking it.
 */
final class HallowLamp {
    private HallowLamp() {}

    /** On a spot a monster would appear at: is a lamp keeping it clear? */
    static boolean covers(GameState gs, double x, double y, double z) {
        double r = NbConfig.settings.lampRadius;
        if (gs.lamps.isEmpty() || r <= 0) return false;
        for (BlockPos p : gs.lamps) if (p.distToCenterSqr(x, y + 0.5, z) <= r * r) return true;
        return false;
    }

    static boolean covers(GameState gs, BlockPos at) {
        return covers(gs, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
    }

    static void bossDrop(Mob boss) {
        if (Game.purging || !(boss.level() instanceof ServerLevel level) || !boss.getPersistentData().getBoolean(Game.BOSS)) return;
        int n = NbConfig.settings.bossLamps;
        if (n <= 0) return;
        double x = boss.getX(), y = boss.getY() + 0.5, z = boss.getZ();
        boolean ground = false;
        for (int i = 0; i <= 6 && !ground; i++) {
            BlockPos b = boss.blockPosition().below(i);
            ground = !level.getBlockState(b).getCollisionShape(level, b).isEmpty();
        }
        // Shot down over the void, it goes to the nearest player instead of after the boss.
        if (!ground) {
            ServerPlayer near = null;
            for (ServerPlayer p : Game.targets(level, GameState.get(level))) if (near == null || p.distanceToSqr(boss) < near.distanceToSqr(boss)) near = p;
            if (near == null) for (ServerPlayer p : level.players()) if (!p.isSpectator() && (near == null || p.distanceToSqr(boss) < near.distanceToSqr(boss))) near = p;
            if (near != null) {
                x = near.getX();
                y = near.getY() + 0.5;
                z = near.getZ();
            }
        }
        ItemEntity it = new ItemEntity(level, x, y, z, new ItemStack(ModContent.HALLOW_LAMP.get(), n), 0, 0.25, 0);
        it.setUnlimitedLifetime();
        it.setInvulnerable(true);
        it.setGlowingTag(true);
        level.addFreshEntity(it);
        level.playSound(null, x, y, z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2F, 1.4F);
        Notices.all(level, Notices.card(ModContent.HALLOW_LAMP.get(), ChatFormatting.AQUA, "Hallow Lamp",
                "The boss dropped it. No monster appears near one.", "No monster appears within " + (int) NbConfig.settings.lampRadius + " blocks of it once it is set down.").at(BlockPos.containing(x, y, z)).type(Notices.LOOT));
    }

    /** A ring of light at the edge of what it keeps clear. */
    static void ring(ServerLevel level, BlockPos p) {
        double r = NbConfig.settings.lampRadius;
        int n = (int) Math.max(24, r * 9);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            level.sendParticles(ParticleTypes.END_ROD, p.getX() + 0.5 + Math.cos(a) * r, p.getY() + 0.4, p.getZ() + 0.5 + Math.sin(a) * r, 1, 0, 0, 0, 0.0);
        }
    }

    public static class LampBlock extends Block {
        private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 15, 12);

        LampBlock(Properties props) {
            super(props);
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState st, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return SHAPE;
        }

        @Override
        @SuppressWarnings("deprecation")
        public void onPlace(BlockState st, Level level, BlockPos pos, BlockState old, boolean moving) {
            super.onPlace(st, level, pos, old, moving);
            if (!(level instanceof ServerLevel sl) || level.dimension() != Level.OVERWORLD || old.is(this)) return;
            GameState gs = GameState.get(sl);
            if (gs.lamps.add(pos.immutable())) gs.setDirty();
            ring(sl, pos);
            level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8F, 1.6F);
        }

        @Override
        @SuppressWarnings("deprecation")
        public void onRemove(BlockState st, Level level, BlockPos pos, BlockState now, boolean moving) {
            super.onRemove(st, level, pos, now, moving);
            if (!(level instanceof ServerLevel sl) || level.dimension() != Level.OVERWORLD || now.is(this)) return;
            GameState gs = GameState.get(sl);
            if (gs.lamps.remove(pos)) gs.setDirty();
        }

        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState st, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (level instanceof ServerLevel sl) {
                ring(sl, pos);
                player.displayClientMessage(Component.literal("No monster appears inside the ring").withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        public void animateTick(BlockState st, Level level, BlockPos pos, RandomSource rng) {
            level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.4 + rng.nextDouble() * 0.2, pos.getY() + 0.55, pos.getZ() + 0.4 + rng.nextDouble() * 0.2, 0, 0.006, 0);
        }
    }

    public static class LampItem extends BlockItem {
        LampItem(Block block, Properties props) {
            super(block, props);
        }

        @Override
        public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
            tip.add(Component.literal("Set it down: no monster appears near it.").withStyle(ChatFormatting.GRAY));
            tip.add(Component.literal("They can still walk in. Break it to move it.").withStyle(ChatFormatting.GRAY));
        }
    }
}
