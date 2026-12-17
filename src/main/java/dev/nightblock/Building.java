package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Reach-around placement: standing at an edge and aiming past it into empty air, a right-click with a block puts
 * the block against the side of the block under your feet, in the direction you face. Holding right-click while
 * walking backwards bridges out over the void. The client only asks (see ClientHooks); everything is checked here.
 */
final class Building {
    private Building() {}

    /** Generous: the target is always next to the block the player stands on. */
    private static final double MAX_REACH_SQ = 4.5 * 4.5;

    static void reachAround(ServerPlayer p, BlockPos target, Direction dir) {
        if (!NbConfig.settings.reachAroundPlacement) return;
        if (p.isSpectator() || !p.isAlive() || !p.mayBuild() || dir.getAxis().isVertical()) return;
        ItemStack stack = p.getMainHandItem();
        if (!(stack.getItem() instanceof BlockItem)) return;
        ServerLevel level = p.serverLevel();
        if (!level.isLoaded(target)) return;
        BlockPos support = target.relative(dir.getOpposite());
        // The block you place against has to be under (or right next to) your feet, and the spot has to be free.
        BlockPos feet = p.getOnPos();
        if (Math.abs(support.getX() - feet.getX()) > 1 || Math.abs(support.getZ() - feet.getZ()) > 1 || Math.abs(support.getY() - feet.getY()) > 1) return;
        BlockState supportState = level.getBlockState(support);
        if (supportState.getCollisionShape(level, support).isEmpty()) return;
        if (!level.getBlockState(target).canBeReplaced()) return;
        if (p.getEyePosition().distanceToSqr(Vec3.atCenterOf(target)) > MAX_REACH_SQ) return;
        if (!level.mayInteract(p, support) || !p.mayUseItemAt(target, dir, stack)) return;

        Vec3 face = Vec3.atCenterOf(support).add(dir.getStepX() * 0.5, 0, dir.getStepZ() * 0.5);
        BlockHitResult hit = new BlockHitResult(face, dir, support, false);
        // ItemStack.useOn goes through Forge's placement hook, so other mods' place events and protections still apply.
        InteractionResult r = stack.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, hit));
        if (!r.consumesAction()) return;
        p.swing(InteractionHand.MAIN_HAND, true);
        // Vanilla plays the place sound to everyone but the placer (whose client normally predicts it).
        BlockState placed = level.getBlockState(target);
        SoundType sound = placed.getSoundType(level, target, p);
        p.playNotifySound(sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
    }
}
