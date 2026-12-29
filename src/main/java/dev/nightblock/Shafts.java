package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What a bow is for when there are guns (0.178.0): three arrows, each from one fletcher only, that do to a monster what no
 * bullet does. They hit no harder than any arrow. The Hangman's Arrow hoists the one it hits by the neck, the Chain Arrow
 * chains up to four to the spot, the Hook Arrow drags the one it hits to whoever shot it. None of them holds a guardian.
 */
final class Shafts {
    private Shafts() {}

    static final int NOOSE = 0, CHAIN = 1, HOOK = 2;
    static final int HUNG_TICKS = 120, CHAIN_TICKS = 160, HOOK_TICKS = 40, CHAINED = 4;
    static final double CHAIN_REACH = 4, LEASH = 2.4;

    static final RegistryObject<EntityType<Shaft>> SHAFT = ModMobs.ENTITIES.register("shaft",
            () -> EntityType.Builder.<Shaft>of(Shaft::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(4).updateInterval(20).noSave().build("nightblock:shaft"));
    static final RegistryObject<EntityType<Bind>> BIND = ModMobs.ENTITIES.register("bind",
            () -> EntityType.Builder.<Bind>of(Bind::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(2).fireImmune().noSave().build("nightblock:bind"));

    static final RegistryObject<Item> NOOSE_ARROW = Wares.ware("noose_arrow", () -> new Quiver(NOOSE, "What it hits is hoisted off the ground by the neck", "and hangs there for six seconds."));
    static final RegistryObject<Item> CHAIN_ARROW = Wares.ware("chain_arrow", () -> new Quiver(CHAIN, "Up to four monsters where it lands are chained", "to the spot for eight seconds."));
    static final RegistryObject<Item> HOOK_ARROW = Wares.ware("hook_arrow", () -> new Quiver(HOOK, "What it hits is dragged to you,", "over whatever lies between."));

    static void register() {}

    static final class Quiver extends ArrowItem {
        private final int kind;
        private final String[] lines;

        Quiver(int kind, String... lines) {
            super(new Item.Properties());
            this.kind = kind;
            this.lines = lines;
        }

        @Override
        public AbstractArrow createArrow(Level level, ItemStack st, LivingEntity by) {
            return new Shaft(level, by, kind);
        }

        @Override
        public boolean isInfinite(ItemStack st, ItemStack bow, net.minecraft.world.entity.player.Player p) {
            return false;
        }

        @Override
        public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> to, TooltipFlag flag) {
            Wares.say(to, lines);
            Wares.say(to, "For a bow or a crossbow. In your other hand it is shot first.", "Guardians are not held.");
        }
    }

    // ------------------------------------------------------------------ who is held

    private static final Map<Integer, Bind> HELD = new HashMap<>();

    /** Held by one of these: it is not to be fetched, moved or sent anywhere. */
    static boolean held(@Nullable Entity m) {
        if (HELD.isEmpty() || m == null) return false;
        Bind b = HELD.get(m.getId());
        if (b == null) return false;
        if (!b.isRemoved() && b.level() == m.level()) return true;
        HELD.remove(m.getId());
        return false;
    }

    /** Hanging, or on the hook: it can go for nobody. One on a chain still claws at whoever comes near. */
    static boolean helpless(@Nullable Entity m) {
        return held(m) && HELD.get(m.getId()).kind() != CHAIN;
    }

    private static boolean holds(Entity e) {
        return e instanceof Mob m && m.isAlive() && Wares.monster(m) && !Wares.big(m) && !held(m) && !m.isPassenger() && !m.isVehicle() && !m.isNoAi() && !(m instanceof Carrier.Bearer)
                && !(m instanceof Midwife.Sack) && !Stevedore.carried(m) && !WonderTricks.turned(m);
    }

    private static void bind(ServerLevel level, int kind, Vec3 at, @Nullable Entity by, List<Mob> who) {
        if (who.isEmpty()) return;
        Bind b = BIND.get().create(level);
        if (b == null) return;
        b.moveTo(at.x, at.y, at.z);
        b.getEntityData().set(Bind.KIND, (byte) kind);
        b.by = by;
        for (int i = 0; i < Math.min(who.size(), CHAINED); i++) {
            Mob m = who.get(i);
            b.who.add(m);
            b.getEntityData().set(Bind.WHO.get(i), m.getId());
            HELD.put(m.getId(), b);
            m.getNavigation().stop();
            if (kind != CHAIN) m.setTarget(null);
        }
        if (kind == HOOK && by != null) b.getEntityData().set(Bind.WHO.get(1), by.getId());
        level.addFreshEntity(b);
        switch (kind) {
            case NOOSE -> {
                level.playSound(null, b.blockPosition(), SoundEvents.LEASH_KNOT_PLACE, SoundSource.PLAYERS, 2F, 0.5F);
                level.playSound(null, b.blockPosition(), SoundEvents.BONE_BLOCK_BREAK, SoundSource.PLAYERS, 1.2F, 0.6F);
            }
            case CHAIN -> level.playSound(null, b.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 2F, 0.6F);
            default -> level.playSound(null, b.blockPosition(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 1.6F, 0.5F);
        }
    }

    // ------------------------------------------------------------------ the arrow

    static final class Shaft extends AbstractArrow {
        private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(Shaft.class, EntityDataSerializers.BYTE);

        Shaft(EntityType<? extends Shaft> type, Level level) {
            super(type, level);
        }

        Shaft(Level level, LivingEntity by, int kind) {
            super(SHAFT.get(), by, level);
            entityData.set(KIND, (byte) kind);
        }

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(KIND, (byte) 0);
        }

        int kind() {
            return entityData.get(KIND);
        }

        @Override
        protected ItemStack getPickupItem() {
            return new ItemStack(Items.ARROW);
        }

        @Override
        public void tick() {
            // It is spent once it lands: not even the shooter gets it back.
            if (pickup != Pickup.DISALLOWED) pickup = Pickup.DISALLOWED;
            super.tick();
        }

        @Override
        protected void onHitEntity(EntityHitResult hit) {
            super.onHitEntity(hit);
            if (!(level() instanceof ServerLevel level) || !(hit.getEntity() instanceof Mob m)) return;
            if (getPierceLevel() > 0 && isRemoved()) return;                 // it had gone through all it can before this one
            if (kind() == CHAIN) chain(level, m.position());
            else if (holds(m) && (kind() != HOOK || getOwner() != null)) bind(level, kind(), m.position(), getOwner(), List.of(m));
        }

        @Override
        protected void onHitBlock(BlockHitResult hit) {
            super.onHitBlock(hit);
            if (level() instanceof ServerLevel level && kind() == CHAIN) chain(level, hit.getLocation());
        }

        private boolean done;

        private void chain(ServerLevel level, Vec3 at) {
            if (done && getPierceLevel() <= 0) return;                    // the Rib Cage's goes on, and chains at every body
            List<Mob> l = new ArrayList<>(level.getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(CHAIN_REACH), m -> holds(m) && m.position().distanceTo(at) <= CHAIN_REACH));
            l.sort(java.util.Comparator.comparingDouble(m -> m.distanceToSqr(at)));
            if (l.isEmpty()) return;
            done = true;
            // The staple goes into the floor under where it struck, if there is one near.
            BlockPos p = BlockPos.containing(at.add(0, 0.1, 0));
            double y = at.y;
            for (int i = 0; i < 4; i++) if (!level.getBlockState(p.below(i)).getCollisionShape(level, p.below(i)).isEmpty()) {
                y = p.below(i).getY() + level.getBlockState(p.below(i)).getCollisionShape(level, p.below(i)).max(net.minecraft.core.Direction.Axis.Y);
                break;
            }
            bind(level, CHAIN, new Vec3(at.x, y, at.z), getOwner(), l);
        }
    }

    // ------------------------------------------------------------------ what holds them

    static final class Bind extends Entity {
        static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(Bind.class, EntityDataSerializers.BYTE);
        static final List<EntityDataAccessor<Integer>> WHO = List.of(SynchedEntityData.defineId(Bind.class, EntityDataSerializers.INT), SynchedEntityData.defineId(Bind.class, EntityDataSerializers.INT),
                SynchedEntityData.defineId(Bind.class, EntityDataSerializers.INT), SynchedEntityData.defineId(Bind.class, EntityDataSerializers.INT));

        private final List<Mob> who = new ArrayList<>();
        @Nullable
        private Entity by;

        Bind(EntityType<? extends Bind> type, Level level) {
            super(type, level);
            noPhysics = true;
        }

        int kind() {
            return entityData.get(KIND);
        }

        @Override
        protected void defineSynchedData() {
            entityData.define(KIND, (byte) 0);
            for (EntityDataAccessor<Integer> a : WHO) entityData.define(a, 0);
        }

        @Override
        protected void readAdditionalSaveData(CompoundTag t) {}

        @Override
        protected void addAdditionalSaveData(CompoundTag t) {}

        @Override
        public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getAddEntityPacket() {
            return new net.minecraft.network.protocol.game.ClientboundAddEntityPacket(this);
        }

        private void free(Mob m) {
            HELD.remove(m.getId(), this);
            m.fallDistance = 0;
            for (int i = 0; i < WHO.size(); i++) if (entityData.get(WHO.get(i)) == m.getId()) entityData.set(WHO.get(i), 0);
        }

        @Override
        public void remove(RemovalReason why) {
            if (!level().isClientSide) for (Mob m : who) HELD.remove(m.getId(), this);
            super.remove(why);
        }

        @Override
        public void tick() {
            super.tick();
            if (!(level() instanceof ServerLevel level)) return;
            int kind = kind();
            who.removeIf(m -> {
                boolean gone = !m.isAlive() || m.isRemoved() || m.level() != level;
                if (gone) free(m);
                return gone;
            });
            if (who.isEmpty() || tickCount > (kind == NOOSE ? HUNG_TICKS : kind == CHAIN ? CHAIN_TICKS : HOOK_TICKS)) {
                for (Mob m : who) free(m);
                if (!who.isEmpty() && kind != HOOK) level.playSound(null, blockPosition(), kind == CHAIN ? SoundEvents.CHAIN_BREAK : SoundEvents.LEASH_KNOT_BREAK, SoundSource.PLAYERS, 1.5F, 0.7F);
                discard();
                return;
            }
            for (Mob m : List.copyOf(who)) {
                m.fallDistance = 0;
                switch (kind) {
                    case NOOSE -> hang(level, m);
                    case CHAIN -> {
                        Vec3 off = m.position().subtract(position()).multiply(1, 0, 1);
                        double far = off.length();
                        if (far > LEASH) m.setDeltaMovement(off.scale(-0.12 * Math.min(4, far - LEASH + 1) / far).add(0, Math.min(0, m.getDeltaMovement().y), 0));
                        if (tickCount % 24 == m.getId() % 24) level.playSound(null, m.blockPosition(), SoundEvents.CHAIN_STEP, SoundSource.HOSTILE, 1F, 0.7F);
                    }
                    default -> {
                        if (by == null || !by.isAlive() || by.level() != level || m.distanceTo(by) < 2.2 + m.getBbWidth() / 2) {
                            free(m);
                            who.remove(m);
                            m.setDeltaMovement(m.getDeltaMovement().scale(0.2));
                            m.hurtMarked = true;
                            continue;
                        }
                        m.setTarget(null);
                        Vec3 way = by.position().add(0, 0.4, 0).subtract(m.position());
                        Vec3 pull = way.normalize().scale(Math.min(1.1, 0.25 + way.length() * 0.12));
                        // Against a step or a wall it is hauled up and over.
                        m.setDeltaMovement(pull.x, m.horizontalCollision ? 0.55 : pull.y + 0.06, pull.z);
                        m.hurtMarked = true;
                    }
                }
            }
        }

        private void hang(ServerLevel level, Mob m) {
            m.setTarget(null);
            m.getNavigation().stop();
            double up = Math.min(2.2, tickCount * 0.22), kick = tickCount < 80 ? Math.sin(tickCount * 0.55) * 0.05 * (1 - tickCount / 80.0) : 0;
            Vec3 to = new Vec3(getX() + kick * 4, getY() + up, getZ());
            m.setDeltaMovement(to.subtract(m.position()).scale(0.5).add(0, m.isNoGravity() ? 0 : 0.08, 0));
            m.hurtMarked = true;
            if (tickCount % 14 == 0 && tickCount < 80) level.playSound(null, m.blockPosition(), SoundEvents.LEASH_KNOT_BREAK, SoundSource.HOSTILE, 0.8F, 0.5F + random.nextFloat() * 0.2F);
        }
    }
}
