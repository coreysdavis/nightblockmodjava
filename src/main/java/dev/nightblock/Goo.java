package dev.nightblock;

import dev.nightblock.NbConfig.Settings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.RegistryObject;
import org.joml.Vector3f;

/** What a Spitter spits (0.118.0): a glob through the air, and the puddle it leaves, which slows and stings players. */
public final class Goo {
    private Goo() {}

    static final Vector3f VIOLET = new Vector3f(0.78F, 0.36F, 1.0F), BILE = new Vector3f(0.52F, 0.86F, 0.20F);

    /** Only ever seen in flight. */
    public static final RegistryObject<Item> GLOB_ITEM = ModContent.ITEMS.register("goo_glob", () -> new Item(new Item.Properties()));
    public static final RegistryObject<EntityType<Glob>> GLOB = ModMobs.ENTITIES.register("goo_glob",
            () -> EntityType.Builder.<Glob>of(Glob::new, MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(6).updateInterval(2).noSave().build("nightblock:goo_glob"));
    public static final RegistryObject<EntityType<Puddle>> PUDDLE = ModMobs.ENTITIES.register("goo_puddle",
            () -> EntityType.Builder.<Puddle>of(Puddle::new, MobCategory.MISC).sized(1.0F, 0.2F).clientTrackingRange(6).updateInterval(40).fireImmune().noSave()
                    .build("nightblock:goo_puddle"));

    static void init() {}

    /** Lobbed so that it comes down where the target stood when it was let go: keep moving and it misses. */
    static void spit(ServerLevel level, Mob from, LivingEntity at) {
        Glob g = new Glob(GLOB.get(), from, level);
        Vec3 mouth = from.getEyePosition().add(from.getLookAngle().scale(0.4));
        g.setPos(mouth.x, mouth.y - 0.15, mouth.z);
        double dx = at.getX() - mouth.x, dy = at.getY() + 0.1 - mouth.y, dz = at.getZ() - mouth.z;
        double flat = Math.sqrt(dx * dx + dz * dz);
        double t = Math.max(12, flat / 0.55), pull = 0.04, drag = 0.99;
        // Where a glob is after t ticks, with the game's drag and gravity; solved for the throw that ends on the spot.
        double sum = (1 - Math.pow(drag, t)) / (1 - drag);
        double fall = pull * (t - sum) / (1 - drag);
        g.setDeltaMovement(dx / sum, (dy + fall) / sum, dz / sum);
        level.addFreshEntity(g);
        level.playSound(null, from.getX(), from.getY(), from.getZ(), SoundEvents.LLAMA_SPIT, SoundSource.HOSTILE, 1.8F, 0.6F);
    }

    static void puddle(ServerLevel level, Vec3 at, double radius) {
        puddle(level, at, radius, NbConfig.settings.gooTicks, false);
    }

    /** What runs out of a torn Rotgut (0.165.0): green, small and soon gone. It stings just the same. */
    static void leak(ServerLevel level, Vec3 at, double radius) {
        puddle(level, at, radius, Math.min(100, NbConfig.settings.gooTicks), true);
    }

    private static void puddle(ServerLevel level, Vec3 at, double radius, int life, boolean green) {
        Settings s = NbConfig.settings;
        // It lies on ground: over the edge there is nothing for it to lie on.
        BlockPos p = BlockPos.containing(at.x, at.y + 0.1, at.z);
        int down = 0;
        while (down < 3 && level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty()) {
            p = p.below();
            down++;
        }
        if (down >= 3 || radius <= 0 || s.gooTicks <= 0) return;
        var all = level.getEntities(PUDDLE.get(), x -> x.isAlive() && x.green() == green);
        if (all.size() >= Math.max(1, s.gooMaxPuddles)) {
            Puddle oldest = null;
            for (Puddle x : all) if (oldest == null || x.tickCount > oldest.tickCount) oldest = x;
            oldest.discard();
        }
        Puddle d = PUDDLE.get().create(level);
        if (d == null) return;
        double top = p.getY() - 1 + level.getBlockState(p.below()).getCollisionShape(level, p.below()).max(net.minecraft.core.Direction.Axis.Y);
        d.setPos(at.x, top, at.z);
        d.getEntityData().set(Puddle.RADIUS, (float) radius);
        d.getEntityData().set(Puddle.LIFE, life);
        d.getEntityData().set(Puddle.GREEN, green);
        level.addFreshEntity(d);
        level.playSound(null, at.x, top, at.z, SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, green ? 0.7F : 1.4F, green ? 0.9F : 0.6F);
    }

    public static class Glob extends ThrowableItemProjectile {
        public Glob(EntityType<? extends Glob> type, Level level) {
            super(type, level);
        }

        Glob(EntityType<? extends Glob> type, LivingEntity by, Level level) {
            super(type, by, level);
        }

        @Override
        protected Item getDefaultItem() {
            return GLOB_ITEM.get();
        }

        @Override
        protected float getGravity() {
            return 0.04F;
        }

        /** It flies over the rest of the horde. */
        @Override
        protected boolean canHitEntity(Entity e) {
            return super.canHitEntity(e) && (e instanceof ServerPlayer || !(e instanceof LivingEntity x) || Siege.machine(x));
        }

        @Override
        protected void onHitEntity(EntityHitResult hit) {
            float dmg = (float) NbConfig.settings.gooHitDamage;
            if (dmg > 0 && hit.getEntity() instanceof ServerPlayer p) p.hurt(damageSources().thrown(this, getOwner()), dmg);
            if (hit.getEntity() instanceof LivingEntity x && Siege.machine(x) && NbConfig.settings.gooMachineHit > 0)
                Wardens.hitWithoutShove(x, damageSources().thrown(this, getOwner()), (float) NbConfig.settings.gooMachineHit);
        }

        @Override
        protected void onHit(HitResult hit) {
            super.onHit(hit);
            if (!(level() instanceof ServerLevel sl)) return;
            Vec3 at = hit instanceof EntityHitResult eh ? eh.getEntity().position() : hit.getLocation();
            puddle(sl, at, NbConfig.settings.gooRadius);
            discard();
        }

        @Override
        public void tick() {
            super.tick();
            if (level().isClientSide) level().addParticle(new DustParticleOptions(VIOLET, 1.1F), getX(), getY() + 0.2, getZ(), 0, 0, 0);
            else if (tickCount > 200) discard();
        }
    }

    public static class Puddle extends Entity {
        static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(Puddle.class, EntityDataSerializers.FLOAT);
        static final EntityDataAccessor<Boolean> GREEN = SynchedEntityData.defineId(Puddle.class, EntityDataSerializers.BOOLEAN);
        static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(Puddle.class, EntityDataSerializers.INT);

        public Puddle(EntityType<? extends Puddle> type, Level level) {
            super(type, level);
            noPhysics = true;
        }

        @Override
        protected void defineSynchedData() {
            entityData.define(RADIUS, 2.2F);
            entityData.define(LIFE, 160);
            entityData.define(GREEN, false);
        }

        boolean green() {
            return entityData.get(GREEN);
        }

        float radius() {
            return entityData.get(RADIUS);
        }

        int life() {
            return entityData.get(LIFE);
        }

        @Override
        public void tick() {
            super.tick();
            float r = radius();
            if (level().isClientSide) {
                if (random.nextInt(3) == 0) {
                    double a = random.nextDouble() * Math.PI * 2, d = Math.sqrt(random.nextDouble()) * r * 0.85;
                    BlockPos under = BlockPos.containing(getX() + Math.cos(a) * d, getY() - 0.3, getZ() + Math.sin(a) * d);
                    if (!level().getBlockState(under).getCollisionShape(level(), under).isEmpty())
                        level().addParticle(new DustParticleOptions(green() ? BILE : VIOLET, 0.8F), getX() + Math.cos(a) * d, getY() + 0.12, getZ() + Math.sin(a) * d, 0, 0.02, 0);
                }
                return;
            }
            if (tickCount >= life() || !GameState.get((ServerLevel) level()).roundActive && tickCount > 40) {
                discard();
                return;
            }
            if (tickCount % 10 != 0) return;
            Settings s = NbConfig.settings;
            AABB box = new AABB(getX() - r, getY() - 0.6, getZ() - r, getX() + r, getY() + 1.1, getZ() + r);
            for (ServerPlayer p : level().getEntitiesOfClass(ServerPlayer.class, box, x -> x.isAlive() && !x.isCreative() && !x.isSpectator() && x.onGround())) {
                double dx = p.getX() - getX(), dz = p.getZ() - getZ();
                if (dx * dx + dz * dz > r * r) continue;
                if (s.gooSlow > 0) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, s.gooSlow - 1, false, false, true));
                if (tickCount % 20 == 0 && s.gooDamage > 0) p.hurt(damageSources().magic(), (float) s.gooDamage);
            }
            for (LivingEntity x : level().getEntitiesOfClass(LivingEntity.class, box, x -> x.isAlive() && Siege.machine(x))) {
                double dx = x.getX() - getX(), dz = x.getZ() - getZ();
                if (dx * dx + dz * dz > r * r) continue;
                if (x instanceof ModMobs.Sentry gun) gun.clog(20);
                // Two puddles do not eat twice as fast.
                if (s.gooMachineDamage > 0 && level().getGameTime() >= x.getPersistentData().getLong("NbGooAt")) {
                    x.getPersistentData().putLong("NbGooAt", level().getGameTime() + 20);
                    Wardens.hitWithoutShove(x, damageSources().magic(), (float) s.gooMachineDamage);
                }
            }
        }

        @Override
        protected void readAdditionalSaveData(CompoundTag tag) {}

        @Override
        protected void addAdditionalSaveData(CompoundTag tag) {}

        @Override
        public Packet<ClientGamePacketListener> getAddEntityPacket() {
            return NetworkHooks.getEntitySpawningPacket(this);
        }
    }
}
