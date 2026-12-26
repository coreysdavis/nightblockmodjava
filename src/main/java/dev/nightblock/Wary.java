package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.Field;

/**
 * Night monsters do not walk onto open trapdoors (0.140.0).
 *
 * Minecraft's pathfinding counts the air over any trapdoor as floor, open or shut, so monsters walked straight
 * into trapdoor pits and fell, and a pit could end a night with no fight. A wave monster that walks on the ground gets
 * a navigation of the same kind whose map counts the air over an open trapdoor as a wall. A trapdoor opened under
 * a monster's feet still drops it, but wave monsters take no fall damage that a player did not cause (Events).
 */
final class Wary {
    private Wary() {}

    private static Field navigation;
    private static boolean failed;

    /** Gives a wave monster that walks the trapdoor-wary navigation, once. */
    static void fit(Mob mob) {
        if (failed || mob.level().isClientSide) return;
        PathNavigation old = mob.getNavigation();
        Class<?> c = old.getClass();
        PathNavigation now;
        if (c == GroundPathNavigation.class) now = new Ground(mob, mob.level());
        else if (c == WallClimberNavigation.class) now = new Climber(mob, mob.level());
        else return;
        NodeEvaluator was = old.getNodeEvaluator(), is = now.getNodeEvaluator();
        is.setCanOpenDoors(was.canOpenDoors());
        is.setCanPassDoors(was.canPassDoors());
        is.setCanFloat(was.canFloat());
        if (was instanceof WalkNodeEvaluator w && is instanceof WalkNodeEvaluator v) v.setCanWalkOverFences(w.canWalkOverFences());
        try {
            if (navigation == null) {
                navigation = ObfuscationReflectionHelper.findField(Mob.class, "f_21344_");
                navigation.setAccessible(true);
            }
            navigation.set(mob, now);
        } catch (Exception ex) {
            failed = true;
            Nightblock.LOG.warn("Nightblock: could not give monsters trapdoor-wary paths; they may walk into trapdoor pits ({})", ex.toString());
        }
    }

    /** True for an open trapdoor: a hole, not a floor. */
    static boolean hole(BlockState st) {
        return st.is(BlockTags.TRAPDOORS) && st.hasProperty(TrapDoorBlock.OPEN) && st.getValue(TrapDoorBlock.OPEN);
    }

    static final class Floor extends WalkNodeEvaluator {
        @Override
        public BlockPathTypes getBlockPathType(BlockGetter level, int x, int y, int z) {
            BlockPathTypes t = super.getBlockPathType(level, x, y, z);
            if (t == BlockPathTypes.BLOCKED) return t;
            if (hole(level.getBlockState(new BlockPos(x, y - 1, z)))) return BlockPathTypes.BLOCKED;
            return t;
        }
    }

    static final class Ground extends GroundPathNavigation {
        Ground(Mob mob, Level level) { super(mob, level); }

        @Override
        protected PathFinder createPathFinder(int range) {
            this.nodeEvaluator = new Floor();
            this.nodeEvaluator.setCanPassDoors(true);
            return new PathFinder(this.nodeEvaluator, range);
        }
    }

    static final class Climber extends WallClimberNavigation {
        Climber(Mob mob, Level level) { super(mob, level); }

        @Override
        protected PathFinder createPathFinder(int range) {
            this.nodeEvaluator = new Floor();
            this.nodeEvaluator.setCanPassDoors(true);
            return new PathFinder(this.nodeEvaluator, range);
        }
    }
}
