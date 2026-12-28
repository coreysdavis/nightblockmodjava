package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;
import java.util.function.Predicate;

/**
 * What the Flare Gun (Gear, 0.161.0) shoots. It sticks where it lands, in the ground or in a monster, and burns there; shot
 * into the air it comes down slowly. It harms nothing. While it burns:
 * - there is light, which is all that lets the Lamplighter be hurt, and he cannot put it out;
 * - monsters around it can be seen through walls;
 * - the night's next monsters arrive around it, as long as that is a fair distance from everybody.
 */
final class Flares {
    private Flares() {}

    static final RegistryObject<EntityType<Flare>> TYPE = ModMobs.ENTITIES.register("flare",
            () -> EntityType.Builder.<Flare>of(Flare::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(10).updateInterval(2).fireImmune()
                    .build("nightblock:flare"));
    static final RegistryObject<Block> GLOW = ModContent.BLOCKS.register("flare_glow", () -> new Glow(BlockBehaviour.Properties.of().replaceable().noCollission()
            .noOcclusion().noLootTable().instabreak().lightLevel(s -> 15).pushReaction(PushReaction.DESTROY)));

    static void init() {}

    static void shoot(ServerLevel level, ServerPlayer p) {
        Flare f = new Flare(TYPE.get(), level);
        Vec3 way = p.getViewVector(1F);
        f.setOwner(p);
        f.setPos(p.getEyePosition().add(way.scale(0.5)).add(0, -0.15, 0));
        f.setDeltaMovement(way.scale(1.7));
        level.addFreshEntity(f);
    }

    private static List<Flare> around(ServerLevel level, Vec3 at, double r, Predicate<Flare> which) {
        return level.getEntitiesOfClass(Flare.class, AABB.ofSize(at, r * 2, r * 2, r * 2), f -> f.isAlive() && f.distanceToSqr(at) <= r * r && which.test(f));
    }

    /** Whether a flare burns on it or close by. */
    static boolean lights(ServerLevel level, Entity e) {
        Vec3 mid = e.position().add(0, e.getBbHeight() / 2, 0);
        return !around(level, mid, NbConfig.settings.flareRadius, f -> true).isEmpty();
    }

    /** How many arrivals a flare has drawn (debug state). */
    static int drawn;

    /** Ground around a flare for the next monster to arrive on, or null. */
    static BlockPos arrival(ServerLevel level, GameState gs, List<ServerPlayer> targets, ServerPlayer anchor) {
        NbConfig.Settings s = NbConfig.settings;
        if (!s.flareArrivals) return null;
        Flare f = null;
        for (Flare x : around(level, anchor.position(), Math.max(24, s.spawnRadius + 8), x -> x.still())) if (f == null || x.tickCount < f.tickCount) f = x;
        if (f == null) return null;
        List<BlockPos> good = Game.scan(level, gs, targets, f.getBlockX(), f.getBlockY(), f.getBlockZ(), 7, 10);
        if (good.isEmpty()) return null;
        drawn++;
        return good.get(level.random.nextInt(good.size()));
    }

    // ------------------------------------------------------------------ the light itself

    /** Unseen, and gone by itself once no flare is near. */
    static final class Glow extends Block {
        Glow(Properties p) {
            super(p);
        }

        @Override
        public RenderShape getRenderShape(BlockState s) {
            return RenderShape.INVISIBLE;
        }

        @Override
        public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
            return Shapes.empty();
        }

        @Override
        public boolean propagatesSkylightDown(BlockState s, BlockGetter g, BlockPos p) {
            return true;
        }

        @Override
        public void onPlace(BlockState s, Level level, BlockPos pos, BlockState old, boolean moved) {
            level.scheduleTick(pos, this, 20);
        }

        @Override
        public void tick(BlockState s, ServerLevel level, BlockPos pos, RandomSource rng) {
            if (around(level, Vec3.atCenterOf(pos), 4, f -> pos.equals(f.light)).isEmpty()) level.removeBlock(pos, false);
            else level.scheduleTick(pos, this, 20);
        }
    }

    static final class Flare extends Projectile {
        private static final EntityDataAccessor<Boolean> STUCK = SynchedEntityData.defineId(Flare.class, EntityDataSerializers.BOOLEAN);
        private static final EntityDataAccessor<Integer> HOST = SynchedEntityData.defineId(Flare.class, EntityDataSerializers.INT);
        /** Which side of its host it sticks out of, against the way the host faces. */
        private static final EntityDataAccessor<Float> SIDE = SynchedEntityData.defineId(Flare.class, EntityDataSerializers.FLOAT);
        private BlockPos light;
        private int left = NbConfig.settings.flareBurn;

        Flare(EntityType<? extends Flare> type, Level level) {
            super(type, level);
        }

        @Override
        protected void defineSynchedData() {
            entityData.define(STUCK, false);
            entityData.define(HOST, 0);
            entityData.define(SIDE, 0F);
        }

        boolean still() {
            return entityData.get(STUCK);
        }

        /** Whatever it is stuck in, if that is alive. */
        private Entity host() {
            int id = entityData.get(HOST);
            return id == 0 ? null : level().getEntity(id - 1);
        }

        @Override
        protected boolean canHitEntity(Entity e) {
            return e instanceof Mob m && e.isAlive() && NightTrap.prey(m);
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }

        @Override
        public boolean shouldRenderAtSqrDistance(double d) {
            return d < 160 * 160;
        }

        @Override
        public void tick() {
            super.tick();
            Entity host = host();
            if (host != null && host.isAlive()) {
                double a = (((LivingEntity) host).yBodyRot + entityData.get(SIDE)) * Mth.DEG_TO_RAD, r = host.getBbWidth() * 0.5;
                setPos(host.getX() - Math.sin(a) * r, host.getY() + host.getBbHeight() * 0.62, host.getZ() + Math.cos(a) * r);
            }
            else {
                if (entityData.get(HOST) != 0 && !level().isClientSide) {      // it is dead: down to the ground
                    entityData.set(HOST, 0);
                    entityData.set(STUCK, false);
                    setDeltaMovement(0, -0.1, 0);
                }
                if (!still()) fly();
            }
            if (level() instanceof ServerLevel sl) burn(sl);
            else smoke();
        }

        private void fly() {
            Vec3 v = getDeltaMovement();
            if (!level().isClientSide) {
                HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
                if (hit instanceof EntityHitResult e) {
                    double yaw = Mth.atan2(v.x, -v.z) * Mth.RAD_TO_DEG;           // the side it came from
                    entityData.set(SIDE, (float) yaw - ((LivingEntity) e.getEntity()).yBodyRot);
                    entityData.set(HOST, e.getEntity().getId() + 1);
                    entityData.set(STUCK, true);
                    left = Math.min(left, NbConfig.settings.flareStuckTicks);
                    setDeltaMovement(Vec3.ZERO);
                    Sfx.at((ServerLevel) level(), getX(), getY(), getZ(), "flare_stick", 1.2F, 1);
                    return;
                }
                if (hit instanceof BlockHitResult b && hit.getType() == HitResult.Type.BLOCK) {
                    // Just outside the block, so that its light has air to stand in.
                    setPos(hit.getLocation().add(Vec3.atLowerCornerOf(b.getDirection().getNormal()).scale(0.13)));
                    setDeltaMovement(Vec3.ZERO);
                    entityData.set(STUCK, true);
                    Sfx.at((ServerLevel) level(), getX(), getY(), getZ(), "flare_stick", 1F, 1.1F);
                    return;
                }
            }
            setPos(position().add(v));
            v = v.scale(0.98).add(0, -0.035, 0);
            // A little parachute.
            if (tickCount > 14 && v.y < -0.16) v = new Vec3(v.x * 0.9, -0.16, v.z * 0.9);
            setDeltaMovement(v);
        }

        private void burn(ServerLevel level) {
            if (--left <= 0 || getY() < level.getMinBuildHeight() - 4) {
                discard();
                return;
            }
            if (tickCount % 2 == 0) {
                BlockPos at = blockPosition();
                if (!at.equals(light)) {
                    BlockPos to = level.getBlockState(at).isAir() ? at : level.getBlockState(at.above()).isAir() ? at.above() : null;
                    if (to != null && !to.equals(light) && !level.isOutsideBuildHeight(to)) {
                        dark();
                        light = to;
                        level.setBlock(to, GLOW.get().defaultBlockState(), 3);
                    }
                }
            }
            if (tickCount % 10 == 0) {
                double r = NbConfig.settings.flareRadius;
                for (Mob m : level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(r), x -> x.isAlive() && NightTrap.prey(x) && !(x instanceof Lamplighter.Boss) && x.distanceToSqr(this) <= r * r))
                    m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 25, 0, false, false));
            }
            if (tickCount % 24 == 1) Sfx.at(level, getX(), getY(), getZ(), "flare_burn", 0.7F, 0.95F + random.nextFloat() * 0.1F);
        }

        private void dark() {
            if (light != null && level().getBlockState(light).getBlock() instanceof Glow) level().removeBlock(light, false);
            light = null;
        }

        @Override
        public void remove(RemovalReason why) {
            if (!level().isClientSide) dark();
            super.remove(why);
        }

        private void smoke() {
            for (int i = 0; i < 2; i++) level().addParticle(new DustParticleOptions(new org.joml.Vector3f(1F, 0.22F + random.nextFloat() * 0.25F, 0.12F), 0.9F),
                    true, getX() + random.nextGaussian() * 0.1, getY() + 0.1 + random.nextFloat() * 0.25, getZ() + random.nextGaussian() * 0.1, 0, 0, 0);
            if (tickCount % 3 == 0) level().addParticle(still() && entityData.get(HOST) == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE, true, getX(), getY() + 0.3, getZ(), random.nextGaussian() * 0.01, 0.07, random.nextGaussian() * 0.01);
        }
    }
}
