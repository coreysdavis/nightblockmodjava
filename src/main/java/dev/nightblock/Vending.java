package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.Map;

/**
 * Animated vending machines (0.182.0; the models in tools/vending). The pilot is Vigor's cabinet: idle, its heart beats on
 * the sign and something red drips from its hatch; when somebody buys, the cabinet shudders and a bottle drops behind the
 * glass into the hatch, is taken, and is back on its shelf. The machine does what it always did (Machines.MachineBlock):
 * only how it looks and sounds is new.
 */
public final class Vending {
    private Vending() {}

    /** Touch the class so its block entity type is registered. */
    static void init() {
    }

    /** A perk machine drawn from its animated model. */
    public static class Cabinet extends Machines.MachineBlock implements EntityBlock {
        final String model;

        Cabinet(String perk, String model, Properties props) {
            super(perk, props);
            this.model = model;
        }

        @Override
        @SuppressWarnings("deprecation")
        public RenderShape getRenderShape(BlockState st) {
            return RenderShape.ENTITYBLOCK_ANIMATED;
        }

        @Nullable
        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
            return new Tile(pos, st);
        }

        /** Idle, now and then: a red drop falls from the hatch's lip; a mote of the tonic's glow drifts up past the glass. */
        @Override
        public void animateTick(BlockState st, Level level, BlockPos pos, RandomSource r) {
            Direction f = st.getValue(HorizontalDirectionalBlock.FACING);
            Vec3 front = Vec3.atLowerCornerOf(f.getNormal());
            Vec3 side = Vec3.atLowerCornerOf(f.getClockWise().getNormal());
            Vec3 mid = Vec3.atBottomCenterOf(pos);
            if (r.nextInt(5) == 0) {
                Vec3 lip = mid.add(front.scale(0.36)).add(side.scale(-0.16)).add(0, 0.22, 0);
                level.addParticle(new DustParticleOptions(new Vector3f(0.45F, 0.02F, 0.04F), 0.7F), lip.x, lip.y, lip.z, 0, -0.05, 0);
            }
            if (r.nextInt(3) == 0) {
                Vec3 glass = mid.add(front.scale(0.36)).add(side.scale(-0.2 + r.nextDouble() * 0.25)).add(0, 0.6 + r.nextDouble() * 0.8, 0);
                level.addParticle(new DustParticleOptions(new Vector3f(0.9F, 0.15F, 0.18F), 0.35F), glass.x, glass.y, glass.z, 0, 0.01, 0);
            }
        }
    }

    /** Which machines are drawn this way, and from which model: perk id -> model name. */
    static final Map<String, String> MODELS = Map.of("vigor", "perk_vigor");

    static final RegistryObject<BlockEntityType<Tile>> TILE = ZoneGate.TILES.register("vending",
            () -> BlockEntityType.Builder.of(Tile::new, ModContent.PERK_VIGOR.get()).build(null));

    public static class Tile extends BlockEntity implements GeoBlockEntity {
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
        final String model;
        private final RawAnimation idle, vend;

        Tile(BlockPos pos, BlockState st) {
            super(TILE.get(), pos, st);
            model = st.getBlock() instanceof Cabinet c ? c.model : "perk_vigor";
            idle = RawAnimation.begin().thenLoop("animation." + model + ".idle");
            vend = RawAnimation.begin().thenPlay("animation." + model + ".vend");
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar c) {
            c.add(new AnimationController<>(this, "idle", 0, s -> s.setAndContinue(idle)));
            c.add(new AnimationController<>(this, "vend", 0, s -> PlayState.STOP).triggerableAnim("vend", vend));
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return cache;
        }
    }

    /**
     * Somebody bought from the machine at pos: it plays its vend, with a coin's clink, a shudder, a heartbeat, and a red
     * breath out of the hatch. Nothing for a machine still drawn flat.
     */
    static void vended(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof Tile t)) return;
        t.triggerAnim("vend", "vend");
        BlockState st = level.getBlockState(pos);
        Direction f = st.hasProperty(HorizontalDirectionalBlock.FACING) ? st.getValue(HorizontalDirectionalBlock.FACING) : Direction.NORTH;
        Vec3 hatch = Vec3.atBottomCenterOf(pos).add(Vec3.atLowerCornerOf(f.getNormal()).scale(0.45)).add(0, 0.35, 0);
        level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.8F, 1.6F);
        level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.5F, 0.6F);
        level.playSound(null, pos, SoundEvents.WARDEN_HEARTBEAT, SoundSource.BLOCKS, 1.2F, 1.0F);
        level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.7F, 0.7F);
        level.sendParticles(new DustParticleOptions(new Vector3f(0.55F, 0.03F, 0.05F), 1.2F), hatch.x, hatch.y, hatch.z, 18, 0.15, 0.1, 0.15, 0.02);
        level.sendParticles(ParticleTypes.SMOKE, hatch.x, hatch.y, hatch.z, 6, 0.1, 0.05, 0.1, 0.01);
        Vec3 sign = Vec3.atBottomCenterOf(pos).add(Vec3.atLowerCornerOf(f.getNormal()).scale(0.42)).add(0, 1.78, 0);
        level.sendParticles(new DustParticleOptions(new Vector3f(1.0F, 0.25F, 0.3F), 0.9F), sign.x, sign.y, sign.z, 10, 0.2, 0.12, 0.05, 0.01);
    }
}
